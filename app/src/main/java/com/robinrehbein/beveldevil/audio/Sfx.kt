package com.robinrehbein.beveldevil.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.robinrehbein.beveldevil.game.Audio
import com.robinrehbein.beveldevil.game.Sound
import java.util.EnumMap
import kotlin.math.abs
import kotlin.math.exp
import kotlin.random.Random

/** Pure-Kotlin chiptune SFX synthesizer, kept separate from [AudioTrack] so unit tests can inspect waveforms directly. */
internal object SfxSynth {
    const val RATE = 22050
    private const val SQUARE = 0
    private const val TRI = 1
    private const val NOISE = 2

    private class Voice(val from: Float, val to: Float, val start: Float, val len: Float, val wave: Int, val vol: Float)

    fun synth(s: Sound): ShortArray {
        val v = when (s) {
            Sound.JUMP -> listOf(Voice(320f, 720f, 0f, 0.11f, SQUARE, 0.35f))
            Sound.LAND -> listOf(Voice(160f, 70f, 0f, 0.05f, NOISE, 0.25f))
            Sound.DIE -> listOf(Voice(600f, 80f, 0f, 0.35f, SQUARE, 0.4f), Voice(0f, 0f, 0f, 0.25f, NOISE, 0.35f))
            Sound.WIN -> listOf(523f, 659f, 784f, 1047f).mapIndexed { i, f -> Voice(f, f, i * 0.08f, 0.14f, SQUARE, 0.3f) }
            Sound.CARD -> listOf(Voice(900f, 250f, 0f, 0.18f, NOISE, 0.25f), Voice(440f, 880f, 0.06f, 0.12f, TRI, 0.3f))
            Sound.LAUGH -> (0..3).map { i -> Voice(330f - i * 30, 260f - i * 30, 0.15f + i * 0.10f, 0.08f, SQUARE, 0.28f) }
            Sound.CLICK -> listOf(Voice(1200f, 900f, 0f, 0.03f, SQUARE, 0.25f))
            Sound.CRASH -> listOf(Voice(120f, 40f, 0f, 0.3f, NOISE, 0.45f))
            Sound.BONK -> listOf(Voice(220f, 180f, 0f, 0.09f, SQUARE, 0.35f))
            Sound.FLIP -> listOf(Voice(200f, 900f, 0f, 0.22f, TRI, 0.35f))
            // hardware (World 3): a relay click, a fan winding up, a hot plate hissing
            Sound.SWITCH -> listOf(Voice(1800f, 1500f, 0f, 0.02f, SQUARE, 0.22f), Voice(700f, 620f, 0.035f, 0.035f, SQUARE, 0.2f))
            Sound.HUM -> listOf(Voice(70f, 160f, 0f, 0.45f, TRI, 0.4f), Voice(140f, 320f, 0f, 0.45f, SQUARE, 0.06f))
            Sound.SIZZLE -> listOf(Voice(0f, 0f, 0f, 0.4f, NOISE, 0.22f), Voice(2400f, 1800f, 0f, 0.3f, SQUARE, 0.04f))
            Sound.WARP -> listOf(Voice(520f, 1180f, 0f, 0.14f, TRI, 0.32f), Voice(780f, 1560f, 0.03f, 0.11f, SQUARE, 0.14f))
            Sound.REWIND -> listOf(Voice(920f, 260f, 0f, 0.09f, TRI, 0.3f), Voice(320f, 760f, 0.09f, 0.09f, TRI, 0.25f))
            Sound.BONUS -> listOf(587f, 784f, 1175f).mapIndexed { i, f -> Voice(f, f, i * 0.07f, 0.13f, SQUARE, 0.3f) }
            Sound.ZAP -> listOf(Voice(1400f, 380f, 0f, 0.09f, SQUARE, 0.17f), Voice(0f, 0f, 0f, 0.07f, NOISE, 0.11f))
        }
        val total = v.maxOf { it.start + it.len }
        val out = FloatArray((total * RATE).toInt() + 1)
        val rnd = Random(s.ordinal)
        for (voice in v) {
            var phase = 0.0
            val n = (voice.len * RATE).toInt()
            val off = (voice.start * RATE).toInt()
            var noise = 0f
            var lp = 0f
            for (i in 0 until n) {
                val k = i.toFloat() / n
                val f = voice.from + (voice.to - voice.from) * k
                phase += f / RATE
                val x = when (voice.wave) {
                    SQUARE -> if (phase % 1.0 < 0.5) 1f else -1f
                    TRI -> (4 * abs(phase % 1.0 - 0.5) - 1).toFloat()
                    else -> {
                        if (i % 3 == 0) noise = rnd.nextFloat() * 2 - 1
                        if (voice.from > 0f || voice.to > 0f) {
                            val alpha = (2.0 * Math.PI * f / RATE).toFloat().coerceIn(0.01f, 1f)
                            lp += alpha * (noise - lp)
                            (lp * 2.5f).coerceIn(-1f, 1f)
                        } else noise
                    }
                }
                val env = (1f - k) * (1f - exp(-i / 60f))
                out[off + i] += x * env * voice.vol
            }
        }
        return ShortArray(out.size) { (out[it].coerceIn(-1f, 1f) * 32000).toInt().toShort() }
    }
}

/**
 * Chiptune sound effects synthesized on a background thread at startup, so the app ships no audio files and never
 * blocks launch. Frequent tactile cues use a 2-track round-robin pool with subtle pitch jitter so rapid repeats
 * don't pop mid-waveform (24 tracks total, leaving comfortable headroom under Android's 32-track process limit).
 */
class Sfx(private val enabled: () -> Boolean) : Audio {
    private class Pool(val tracks: Array<AudioTrack>) { var next = 0 }

    private val lock = Any()
    private val pools = EnumMap<Sound, Pool>(Sound::class.java)
    private val jitterRnd = Random(31)
    @Volatile private var released = false

    init {
        Thread({
            for (s in Sound.entries) {
                if (released) break
                val pcm = SfxSynth.synth(s)
                val built = ArrayList<AudioTrack>(poolSize(s))
                for (k in 0 until poolSize(s)) {
                    if (released) break
                    val t = runCatching { track(pcm) }.getOrNull() ?: break
                    if (t.state == AudioTrack.STATE_INITIALIZED) built += t
                    else runCatching { t.release() }
                }
                if (built.isEmpty()) continue
                synchronized(lock) {
                    if (released) built.forEach { runCatching { it.release() } }
                    else pools[s] = Pool(built.toTypedArray())
                }
            }
        }, "sfx-init").start()
    }

    override fun play(sound: Sound) {
        if (released || !enabled()) return
        synchronized(lock) {
            if (released) return
            val pool = pools[sound] ?: return
            val t = pool.tracks[pool.next]
            pool.next = (pool.next + 1) % pool.tracks.size
            runCatching {
                if (t.playState == AudioTrack.PLAYSTATE_PLAYING) t.stop()
                t.reloadStaticData()
                val j = pitchJitter(sound)
                if (j > 0f) {
                    val factor = 1f + (jitterRnd.nextFloat() * 2f - 1f) * j
                    t.setPlaybackRate((SfxSynth.RATE * factor).toInt())
                }
                t.play()
            }
        }
    }

    fun release() {
        synchronized(lock) {
            released = true
            pools.values.forEach { pool -> pool.tracks.forEach { runCatching { it.release() } } }
            pools.clear()
        }
    }

    private fun track(pcm: ShortArray): AudioTrack {
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(SfxSynth.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        t.write(pcm, 0, pcm.size)
        return t
    }

    companion object {
        private fun isRapidTactile(s: Sound) = when (s) {
            Sound.JUMP, Sound.LAND, Sound.CLICK, Sound.SWITCH, Sound.BONK -> true
            else -> false
        }

        internal fun poolSize(s: Sound): Int = if (isRapidTactile(s) || s == Sound.CARD || s == Sound.ZAP) 2 else 1

        internal fun pitchJitter(s: Sound): Float = when {
            isRapidTactile(s) -> 0.04f
            s == Sound.ZAP -> 0.03f
            else -> 0f
        }
    }
}
