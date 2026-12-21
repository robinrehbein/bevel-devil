package com.robinrehbein.beveldevil.audio

import com.robinrehbein.beveldevil.game.Audio
import com.robinrehbein.beveldevil.game.Game
import com.robinrehbein.beveldevil.game.Intro
import com.robinrehbein.beveldevil.game.Sound
import com.robinrehbein.beveldevil.game.Tune
import com.robinrehbein.beveldevil.render.MemoryProgress
import java.io.File
import kotlin.math.abs
import org.junit.Test
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

class MusicTest {
    private val pcm = Tune.entries.associateWith { Tracker.render(Songs.of(it)) }

    @Test fun lengthMatchesPatterns() {
        for ((t, p) in pcm) {
            val song = Songs.of(t)
            val expected = Math.round(song.bars * 16 * 60.0 / song.bpm / 4.0 * Tracker.RATE).toInt()
            assertEquals("$t", expected, p.size)
        }
    }

    @Test fun loopLengths() {
        for (t in Tune.entries) {
            val s = Tracker.seconds(Songs.of(t))
            if (t == Tune.TITLE) assertTrue("$t $s", s in 15f..30f) else assertTrue("$t $s", s in 30f..60f)
        }
    }

    @Test fun noClippingAndNotSilent() {
        for ((t, p) in pcm) {
            val peak = p.maxOf { abs(it.toInt()) }
            assertTrue("$t clips", peak < 32767)
            assertTrue("$t too quiet: $peak", peak > 16000)
            val rms = Math.sqrt(p.sumOf { it.toDouble() * it } / p.size)
            assertTrue("$t rms $rms", rms > 1500)
        }
    }

    @Test fun loopIsSeamless() {
        for ((t, p) in pcm) {
            val seam = abs(p[0] - p.last().toInt())
            assertTrue("$t seam jump $seam", seam < 6000)
        }
    }

    @Test fun deterministic() {
        for (t in Tune.entries) assertArrayEquals(pcm.getValue(t), Tracker.render(Songs.of(t)))
    }

    @Test fun parsesNotes() {
        assertEquals(69, Tracker.midi("A4"))
        assertEquals(61, Tracker.midi("C#4"))
        assertEquals(58, Tracker.midi("Bb3"))
    }

    @Test fun ringZeroTuneActivatesOnWorld4Act3() {
        assertEquals(Tune.WORLD1, Tune.ofLevel(1, 1))
        assertEquals(Tune.WORLD3, Tune.ofLevel(3, 48))
        assertEquals(Tune.WORLD4, Tune.ofLevel(4, 1))
        assertEquals(Tune.WORLD4, Tune.ofLevel(4, 32))
        assertEquals(Tune.RING_ZERO, Tune.ofLevel(4, 33))
        assertEquals(Tune.RING_ZERO, Tune.ofLevel(4, 48))
    }

    @Test fun gameRequestsRingZeroMusicInWorld4Act3() {
        var lastTune: Tune? = null
        val spy = object : Audio {
            override fun play(sound: Sound) {}
            override fun music(tune: Tune?, duck: Boolean) { lastTune = tune }
        }
        val game = Game(MemoryProgress().apply { unlocked = 192; music = true }, spy)
        game.startLevel(175)
        game.update(1f / 120f)
        assertEquals(Tune.WORLD4, lastTune)

        game.startLevel(176)
        game.update(1f / 120f)
        assertEquals(Tune.RING_ZERO, lastTune)

        game.startLevel(191)
        game.update(1f / 120f)
        assertEquals(Tune.RING_ZERO, lastTune)

        game.startLevel(175)
        game.showActIntro(Intro.actBeat(4, 3)!!, 176)
        game.update(1f / 120f)
        assertEquals(Tune.RING_ZERO, lastTune)
    }

    @Test fun worldIntroPlaysDestinationWorldMusicDucked() {
        var lastTune: Tune? = null
        var lastDuck = false
        val spy = object : Audio {
            override fun play(sound: Sound) {}
            override fun music(tune: Tune?, duck: Boolean) { lastTune = tune; lastDuck = duck }
        }
        val game = Game(MemoryProgress().apply { unlocked = 192; music = true }, spy)
        for ((w, expected) in listOf(2 to Tune.WORLD2, 3 to Tune.WORLD3, 4 to Tune.WORLD4)) {
            game.showWorldIntro(w)
            game.update(1f / 120f)
            assertEquals("world $w intro tune", expected, lastTune)
            assertTrue("world $w intro should duck music", lastDuck)
        }
    }

    @Test fun lowpassIsSinglePoleAndSeamless() {
        val bar = "E2" + " .".repeat(15)
        val song = Song(120, listOf(Channel(Wave.NOISE, listOf(bar), 1f, Adsr(0f, 0f, 1f, 0f), lp = 0.05f)))
        val p = Tracker.render(song)
        val seam = abs(p[0] - p.last().toInt())
        assertTrue("lowpass noise seam jump $seam", seam < 2000)
        fun rmsRange(start: Int, count: Int) = Math.sqrt((start until start + count).sumOf { p[it].toDouble() * p[it] } / count)
        val headRms = rmsRange(0, 256)
        val midRms = rmsRange(p.size / 2, 256)
        val ratio = headRms / midRms
        assertTrue("cold-start drop-off ratio $ratio (head=$headRms mid=$midRms)", ratio in 0.45..2.2)
    }

    @Test fun loudnessIsBalancedAcrossTunes() {
        val rmsValues = pcm.mapValues { (_, p) -> Math.sqrt(p.sumOf { it.toDouble() * it } / p.size) }
        for ((t, p) in pcm) {
            val rms = rmsValues.getValue(t)
            val peak = p.maxOf { abs(it.toInt()) }
            assertTrue("$t rms $rms out of 4500..9500", rms in 4500.0..9500.0)
            assertTrue("$t peak $peak out of 20000..30000", peak in 20000..30000)
        }
        val minRms = rmsValues.values.min()
        val maxRms = rmsValues.values.max()
        assertTrue("tune RMS spread too wide: max=$maxRms min=$minRms ratio=${maxRms / minRms}", maxRms / minRms < 1.35)
    }

    @Test fun world3HasConsonantBar8BeepsAndCausalEcho() {
        fun delayedTokens(bars: List<String>, k: Int): List<String> {
            val flat = bars.flatMap { it.trim().split(Regex("\\s+")) }
            val out = (flat.takeLast(k) + flat.dropLast(k)).toMutableList()
            var i = 0
            while (i < out.size && out[i] == ".") { out[i] = "-"; i++ }
            return out.chunked(Song.STEPS) { it.joinToString(" ") }
        }
        val w3 = Songs.of(Tune.WORLD3)
        assertTrue("world3 bar 8 beep should be A5, got '${w3.channels[4].bars[8]}'", w3.channels[4].bars[8].startsWith("A5"))
        assertEquals(delayedTokens(w3.channels[2].bars, 3), w3.channels[3].bars)

        val rz = Songs.of(Tune.RING_ZERO)
        assertEquals(delayedTokens(rz.channels[2].bars, 2).drop(8), rz.channels[3].bars.drop(8))
    }

    @Test fun ringZeroSubDroneReleasesBeforeChordChanges() {
        val tri = Songs.of(Tune.RING_ZERO).channels[0]
        assertTrue("sub-drone release ${tri.adsr.r} too long", tri.adsr.r <= 0.16f)
        for ((i, bar) in tri.bars.withIndex()) {
            assertTrue("bar $i must end with '- .', got '$bar'", bar.trim().endsWith("- ."))
        }
    }

    @Test fun tunesAreDcFreeAndZeroReleaseHasNoNaN() {
        for ((t, p) in pcm) {
            val avg = p.average()
            assertTrue("$t DC offset too high: $avg", abs(avg) < 200.0)
        }
        val bar = "A4 . . . - . . . A4 . . . - . . ."
        val zeroRel = Song(120, listOf(Channel(Wave.PULSE, listOf(bar), 1f, Adsr(0f, 0f, 1f, 0f), duty = 0.25f)))
        val rendered = Tracker.render(zeroRel)
        assertTrue("zero-release render must have non-zero output", rendered.any { it.toInt() != 0 })
        assertTrue("zero-release DC offset too high: ${rendered.average()}", abs(rendered.average()) < 50.0)
    }

    /** Exports the loops for listening: build/music. */
    @Test fun exportWavs() {
        val dirs = listOf(File("build/music"))
        for (dir in dirs) {
            if (!dir.isDirectory && !dir.mkdirs()) continue
            for ((t, p) in pcm) File(dir, "${t.name.lowercase()}.wav").writeBytes(Tracker.wav(p))
        }
    }
}
