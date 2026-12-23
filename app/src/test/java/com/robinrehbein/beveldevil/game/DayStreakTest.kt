package com.robinrehbein.beveldevil.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DayStreakTest {
    private class Prog : Progress {
        override var unlocked = 1
        override var sound = true
        override var stickScheme = false
        override var buttonSize = 1
        override var haptics = false
        override var leftHanded = false
        override var introSeen = true
        override var tiltSensor = false
        override var endlessBestStreak = 0
        override var dailyBestDate = ""
        override var dailyBestStreak = 0
        override var dayStreak = 0
        override var dayStreakLast = ""
        override fun bestDeaths(level: Int): Int? = null
        override fun saveBest(level: Int, deaths: Int) {}
        override fun cardFound(card: Card) = false
        override fun findCard(card: Card) {}
        override fun cardDeaths(card: Card) = 0
        override fun addCardDeath(card: Card) {}
    }

    private val silent = object : Audio { override fun play(sound: Sound) {} }
    private val shared = mutableListOf<String>()
    private val sheet = object : Sharing { override fun share(text: String) { shared += text } }

    private fun after(vararg days: String) = Prog().also { p -> val s = DayStreak(p); days.forEach(s::record) }

    @Test
    fun countsDaysAcrossMonthsAndYearsAndOncePerDay() {
        assertEquals(1, after("2026-12-23").dayStreak)
        assertEquals(1, after("2026-12-23", "2026-12-23").dayStreak)
        assertEquals(3, after("2026-11-30", "2026-12-01", "2026-12-02").dayStreak)
        assertEquals(3, after("2026-12-30", "2026-12-31", "2027-01-01").dayStreak)
        assertEquals(2, after("2028-02-28", "2028-02-29").dayStreak)
    }

    @Test
    fun aGapRestartsAndALapsedStreakIsHidden() {
        assertEquals(1, after("2026-12-01", "2026-12-02", "2026-12-04").dayStreak)
        val s = DayStreak(after("2026-12-01", "2026-12-02"))
        assertEquals(2, s.shown("2026-12-02"))
        assertEquals(2, s.shown("2026-12-03"))
        assertEquals(0, s.shown("2026-12-04"))
    }

    @Test
    fun aClockSetBackwardsNeitherInflatesNorCrashes() {
        val p = after("2026-12-09", "2026-12-10", "2026-12-09", "2026-12-10", "2026-12-08")
        assertEquals(2, p.dayStreak)
        assertEquals("2026-12-10", p.dayStreakLast)
        assertEquals(2, DayStreak(p).shown("2026-12-09"))
        // a date from a wrong clock far ahead does not stay stuck, and only ever costs the streak
        val far = after("2030-01-01")
        assertEquals(0, DayStreak(far).shown("2026-12-10"))
        DayStreak(far).record("2026-12-10")
        assertEquals(1, far.dayStreak)
        assertEquals("2026-12-10", far.dayStreakLast)
    }

    @Test
    fun brokenDatesAreIgnored() {
        assertEquals(0, after("", "nonsense").dayStreak)
        val p = Prog().apply { dayStreak = 4; dayStreakLast = "??" }
        assertEquals(0, DayStreak(p).shown("2026-12-10"))
        DayStreak(p).record("2026-12-10")
        assertEquals(1, p.dayStreak)
    }

    @Test
    fun anOldSaveStartsAtOneDayFromItsDailyBest() {
        val p = Prog().apply { dailyBestDate = "2026-12-09"; dailyBestStreak = 4 }
        assertEquals(1, DayStreak(p).shown("2026-12-10"))
        assertEquals(0, DayStreak(p).shown("2026-12-11"))
        // through the game: the run must not overwrite the old date before it was counted
        val g = Game(p, silent)
        g.startEndless(seed = 3L, daily = true, dateKey = "2026-12-10")
        winFloor(g)
        assertEquals(2, p.dayStreak)
        assertEquals("2026-12-10", p.dayStreakLast)
    }

    @Test
    fun aRunCountsForItsOwnDateAndOnlyOnceAFloorIsCleared() {
        val p = Prog()
        val g = Game(p, silent)
        g.startEndless(seed = 3L, daily = true, dateKey = "2026-12-31")
        die(g)
        assertEquals(0, p.dayStreak)
        // started before midnight, finished whenever
        g.startEndless(seed = 3L, daily = true, dateKey = "2026-12-31")
        winFloor(g); winFloor(g); die(g)
        assertEquals(1, p.dayStreak)
        assertEquals("2026-12-31", p.dayStreakLast)
        g.startEndless(seed = 4L, daily = true, dateKey = "2027-01-01")
        winFloor(g)
        assertEquals(2, g.dayStreak("2027-01-01"))
        // endless runs never count
        g.startEndless(seed = 5L)
        winFloor(g)
        assertEquals(2, p.dayStreak)
    }

    @Test
    fun shareOnlyFromTheDailyGameOverAndNotTwiceInARow() {
        val g = Game(Prog(), silent, sharing = sheet)
        g.startEndless(seed = 918273645L, daily = true, dateKey = "2026-12-23")
        g.share()
        winFloor(g); die(g)
        assertTrue(shared.isEmpty())
        g.tap(g.shareHit.x + 2f, g.shareHit.y + 2f)
        g.tap(g.shareHit.x + 2f, g.shareHit.y + 2f)
        assertEquals(Screen.ENDLESS_OVER, g.screen)
        assertEquals(1, shared.size)
        val text = shared[0]
        listOf("Mephi the Daemon", "2026-12-23", ": 1", Txt.shareNewBest.toString(), Txt.dayOne.toString(), DailyShare.URL)
            .forEach { assertTrue("$it in $text", it in text) }
        assertFalse("918273645" in text)
        run(g, Game.SHARE_COOLDOWN + 0.1f)
        g.share()
        assertEquals(2, shared.size)

        g.startEndless(seed = 1L)
        die(g)
        run(g, Game.SHARE_COOLDOWN + 0.1f)
        g.share()
        assertEquals(2, shared.size)
    }

    @Test
    fun theShareTextReadsInBothLanguages() {
        val was = Lang.german
        try {
            Lang.german = false
            val en = DailyShare.text("2026-12-23", 0, false, 0)
            assertFalse(Txt.shareNewBest.toString() in en)
            assertFalse("IN A ROW" in en)
            Lang.german = true
            val de = DailyShare.text("2026-12-23", 4, true, 3)
            assertTrue("3 TAGE AM STÜCK" in de)
            assertNotEquals(en, de)
        } finally { Lang.german = was }
    }

    private fun run(g: Game, seconds: Float) {
        var t = 0f
        while (t < seconds) { g.update(1f / 120f); t += 1f / 120f }
    }

    private fun winFloor(g: Game) {
        val floor = g.endless!!.cleared
        var guard = 0
        while (g.world!!.state != WorldState.WON && guard++ < 10) {
            val w = g.world!!
            w.player.box.x = w.door.box.x + w.door.box.w / 2f - w.player.box.w / 2f
            w.player.box.y = w.door.box.y + w.door.box.h - w.player.box.h
            run(g, 0.1f)
        }
        run(g, Game.WIN_DELAY + 0.1f)
        assertEquals(floor + 1, g.endless!!.cleared)
    }

    private fun die(g: Game) {
        var guard = 0
        while (g.screen != Screen.ENDLESS_OVER && guard++ < 10) {
            val w = g.world!!
            w.player.box.y = w.rows + 6f
            run(g, Game.RESPAWN + 0.25f)
        }
        assertEquals(Screen.ENDLESS_OVER, g.screen)
    }
}
