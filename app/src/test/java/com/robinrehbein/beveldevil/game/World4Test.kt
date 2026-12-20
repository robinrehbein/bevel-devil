package com.robinrehbein.beveldevil.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Structure, safety, and bot-verified solutions for all 48 levels (+ rematches) of World 4 (ROOT #). */
class World4Test {
    @Test
    fun worldHas48LevelsThatParseAndRegister() {
        assertEquals(48, World4.levels.size)
        assertEquals(4, Worlds.all.size)
        val w = Worlds.get(4)
        assertEquals(48, w.size)
        assertEquals(144, w.firstLevel)
        assertEquals("4-1", Worlds.label(144))
        assertEquals("4-16", Worlds.label(159))
        assertEquals("4-32", Worlds.label(175))
        assertEquals("4-48", Worlds.label(191))
        assertEquals(192, Levels.all.size)
        World4.levels.forEach { World(it) }
    }

    @Test
    fun standingStillIsSafeForTwoSeconds() {
        World4.levels.forEach { l ->
            l.rounds.indices.forEach { r -> Bot(l, r).wait(2.2f).expect(WorldState.PLAYING) }
        }
    }

    @Test
    fun namesIntrosAndHintsAreFilledInBothLanguages() {
        val namesEn = World4.levels.map { it.name.en }
        assertEquals(namesEn.size, namesEn.toSet().size)
        assertEquals(namesEn.size, World4.levels.map { it.name.de }.toSet().size)
        World4.levels.forEach { l ->
            assertTrue(l.name.en.isNotBlank() && l.name.de.isNotBlank())
            assertTrue("${l.name.en}: name too long", l.name.en.length <= 26 && l.name.de.length <= 26)
            assertTrue(l.intro.en.isNotBlank() && l.intro.de.isNotBlank())
            assertTrue("${l.name.en}: intro too long", l.intro.en.length <= 66 && l.intro.de.length <= 66)
            assertTrue("${l.name.en}: intro must differ EN/DE", l.intro.en != l.intro.de)
            val h = l.hint
            assertTrue("${l.name.en}: missing hint", h != null && h.en.isNotBlank() && h.de.isNotBlank())
        }
    }

    @Test fun all48LevelsAndRematchesSolveCleanly() {
        for (n in 1..World4.levels.size) {
            val rounds = World4.levels[n - 1].rounds.size
            for (r in 1..rounds) World4DesignTest.play(n, r)
        }
    }
}
