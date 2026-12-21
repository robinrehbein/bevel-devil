package com.robinrehbein.beveldevil.audio

import com.robinrehbein.beveldevil.game.Sound
import kotlin.math.abs
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SfxTest {
    @Test fun allSoundsSynthesizeCleanlyWithoutClippingOrBoundaryClicks() {
        for (s in Sound.entries) {
            val pcm = SfxSynth.synth(s)
            val secs = pcm.size.toFloat() / SfxSynth.RATE
            assertTrue("$s len $secs", secs in 0.02f..0.60f)
            val peak = pcm.maxOf { abs(it.toInt()) }
            assertTrue("$s clips", peak < 32767)
            assertTrue("$s too quiet: $peak", peak > 3000)
            assertTrue("$s start click ${pcm.first()}", abs(pcm.first().toInt()) < 1500)
            assertTrue("$s end click ${pcm.last()}", abs(pcm.last().toInt()) < 1500)
            assertTrue("$s start step", abs(pcm[1].toInt() - pcm[0].toInt()) < 2500)
            assertTrue("$s end step", abs(pcm[pcm.size - 1].toInt() - pcm[pcm.size - 2].toInt()) < 2500)
            assertArrayEquals("$s deterministic", pcm, SfxSynth.synth(s))
        }
    }

    @Test fun voicePoolRespectsAndroidTrackBudget() {
        val total = Sound.entries.sumOf { Sfx.poolSize(it) }
        assertTrue("pool total $total exceeds safe Android track budget (24)", total <= 24)
        for (s in listOf(Sound.JUMP, Sound.LAND, Sound.CLICK, Sound.SWITCH, Sound.BONK)) {
            assertTrue("$s poolSize < 2", Sfx.poolSize(s) >= 2)
            assertTrue("$s pitchJitter ${Sfx.pitchJitter(s)}", Sfx.pitchJitter(s) in 0.01f..0.06f)
        }
        assertEquals(2, Sfx.poolSize(Sound.CARD))
        assertEquals(2, Sfx.poolSize(Sound.ZAP))
        assertEquals(0.03f, Sfx.pitchJitter(Sound.ZAP), 0f)
        for (s in listOf(Sound.WIN, Sound.BONUS, Sound.CARD, Sound.LAUGH, Sound.DIE)) {
            assertEquals("$s pitchJitter should be 0", 0f, Sfx.pitchJitter(s), 0f)
        }
    }

    @Test fun pitchedNoiseSoundsAreDarkerThanBroadbandSizzle() {
        fun zcr(s: Sound): Double {
            val p = SfxSynth.synth(s)
            var crossings = 0
            for (i in 1 until p.size) if ((p[i - 1] < 0) != (p[i] < 0)) crossings++
            return crossings.toDouble() / p.size
        }
        val sizzleZcr = zcr(Sound.SIZZLE)
        val landZcr = zcr(Sound.LAND)
        val crashZcr = zcr(Sound.CRASH)
        assertTrue("LAND zcr ($landZcr) should be lower than SIZZLE ($sizzleZcr)", landZcr < sizzleZcr)
        assertTrue("CRASH zcr ($crashZcr) should be lower than SIZZLE ($sizzleZcr)", crashZcr < sizzleZcr)
    }
}
