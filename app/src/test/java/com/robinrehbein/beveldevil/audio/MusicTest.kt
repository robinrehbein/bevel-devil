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

    /** Exports the loops for listening: build/music. */
    @Test fun exportWavs() {
        val dirs = listOf(File("build/music"))
        for (dir in dirs) {
            if (!dir.isDirectory && !dir.mkdirs()) continue
            for ((t, p) in pcm) File(dir, "${t.name.lowercase()}.wav").writeBytes(Tracker.wav(p))
        }
    }
}
