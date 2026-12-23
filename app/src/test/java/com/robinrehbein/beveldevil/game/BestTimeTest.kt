package com.robinrehbein.beveldevil.game

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Best times: only the won attempts of a complete campaign run count, in simulated play time. */
class BestTimeTest {
    private open class Prog : Progress {
        override var unlocked = 1
        override var sound = true
        override var stickScheme = false
        override var buttonSize = 1
        override var haptics = true
        override var leftHanded = false
        override var introSeen = true
        override var tiltSensor = true
        val best = HashMap<Int, Int>()
        val times = HashMap<Int, Int>()
        val checkpoints = HashMap<Int, Pair<Int, Int>>()
        override fun bestDeaths(level: Int): Int? = best[level]
        override fun saveBest(level: Int, deaths: Int) { best[level] = deaths }
        override fun bestTime(level: Int): Int? = times[level]
        override fun saveBestTime(level: Int, ms: Int) { times[level] = ms }
        override fun checkpoint(level: Int) = checkpoints[level] ?: (0 to 0)
        override fun saveCheckpoint(level: Int, round: Int, deaths: Int) { if (round <= 0) checkpoints.remove(level) else checkpoints[level] = round to deaths }
        override fun cardFound(card: Card) = false
        override fun findCard(card: Card) {}
        override fun cardDeaths(card: Card) = 0
        override fun addCardDeath(card: Card) {}
    }

    private val silent = object : Audio { override fun play(sound: Sound) {} }
    private val noAds = object : Monetization { override val adsRemoved = true }
    private val german = Lang.german
    @After fun language() { Lang.german = german }

    private fun Game.ticks(n: Int) = repeat(n) { update(Bot.DT) }
    private fun Game.tapOn(h: Hit) = tap(h.x + 1f, h.y + 1f)
    private fun Game.atDoor() = world!!.let { w ->
        val d = w.door.box
        w.player.box.x = d.x + d.w / 2 - w.player.box.w / 2
        w.player.box.y = d.y + d.h - w.player.box.h
    }

    /** Stands around for [ticks], then goes through the door: the attempt takes [ticks] + 1 steps. Ends once the round is over. */
    private fun Game.win(ticks: Int) {
        val w = world!!
        while (rematchAge < 1f) update(Bot.DT) // the freeze, plus a few steps, which count
        val left = ticks - (w.time / Bot.DT + 0.5f).toInt()
        assertTrue("round starts too late: $left", left >= 0)
        ticks(left)
        assertEquals(WorldState.PLAYING, w.state)
        atDoor()
        update(Bot.DT)
        assertEquals(WorldState.WON, w.state)
        while (screen == Screen.PLAY && world === w) update(Bot.DT)
    }

    private val plain = Level(T("Plain", "Schlicht"), T("Go.", "Los.")) { border(); floor(); put(2, 14, 'P'); put(29, 14, 'D') }
    private val single = 0
    /** A campaign level with rematches that lets Bevel stand at the start for a while. */
    private val double = Levels.all.indices.first { i -> Levels.all[i].rounds.size == 2 && Levels.all[i].rounds.all { r -> World(r).also { w -> repeat(150) { w.step(Bot.DT, Controls()) } }.let { w -> w.state == WorldState.PLAYING && w.fake == null } && r.traps.none { it.trigger == Trigger.AtDoor } } }

    @Test
    fun firstTimeIsNoRecordAndOnlyAFasterRunIs() {
        assertEquals(1, Levels.all[single].rounds.size)
        val p = Prog()
        val g = Game(p, silent)
        g.startLevel(single); g.win(59)
        assertEquals(Screen.CLEAR, g.screen)
        assertEquals("0.5 s, without the wait after the door", 500, g.clearTime)
        assertEquals(500, g.clearBestTime)
        assertEquals("a first time beats nothing", 0, g.clearTimeGain)
        assertEquals(500, p.times[single])

        g.startLevel(single); g.win(83)
        assertEquals(700, g.clearTime); assertEquals(500, g.clearBestTime); assertEquals(0, g.clearTimeGain)
        g.startLevel(single); g.win(59)
        assertEquals("a tie is no record", 0, g.clearTimeGain)
        g.startLevel(single); g.win(47)
        assertEquals(400, g.clearTime); assertEquals(400, g.clearBestTime); assertEquals(100, g.clearTimeGain)
        assertEquals(400, p.times[single])
    }

    @Test
    fun anOldSaveWithDeathsButNoTimeSetsAFirstTime() {
        val p = Prog().apply { saveBest(single, 0) }
        val g = Game(p, silent)
        g.startLevel(single); g.win(59)
        assertEquals(0, g.clearTimeGain); assertEquals(500, p.times[single])
    }

    @Test
    fun aRecordAlwaysShowsAsOne() {
        // one step (8.3 ms) faster can round to the same hundredth: then it is a tie, not "NEW RECORD -0.00"
        for (n in 40..60) {
            val p = Prog()
            val g = Game(p, silent)
            g.startLevel(single); g.win(n + 1)
            val before = g.clearTime
            g.startLevel(single); g.win(n)
            assertEquals(before - g.clearTime, g.clearTimeGain)
            assertEquals(0, g.clearTimeGain % 10)
            assertEquals(g.clearTimeGain > 0, Txt.clock(before) != Txt.clock(g.clearTime))
        }
    }

    @Test
    fun pauseRestartAndDeathsDoNotCount() {
        val p = Prog()
        val g = Game(p, silent)
        g.startLevel(single)
        g.ticks(20)
        g.pause(); g.ticks(300); g.tapOn(Ui.pauseResume)
        g.win(59)
        assertEquals("the pause", 500, g.clearTime)

        g.startLevel(single)
        g.ticks(40)
        g.pause(); g.ticks(50); g.tapOn(Ui.pauseRestart)
        assertEquals(1, g.deaths)
        g.win(47)
        assertEquals("the attempt before the restart", 400, g.clearTime)

        g.startLevel(single)
        g.ticks(40)
        g.world!!.player.box.y = 40f
        val dead = g.world
        while (g.world === dead) g.update(Bot.DT)
        assertEquals(1, g.deaths)
        g.win(35)
        assertEquals("the death and the respawn", 300, g.clearTime)
    }

    @Test
    fun roundsAddUpWithoutTheFreezeAndTheFailedAttempts() {
        val p = Prog()
        val g = Game(p, silent)
        g.startLevel(double); g.win(59)
        assertEquals(1, g.round)
        assertTrue("nothing recorded halfway", p.times.isEmpty())
        while (g.rematchAge < 1f) g.update(Bot.DT)
        g.pause(); g.tapOn(Ui.pauseRestart)
        assertEquals(1, g.deaths)
        g.win(119)
        assertEquals(Screen.CLEAR, g.screen)
        assertEquals(1500, g.clearTime)
        assertEquals(1500, p.times[double])

        // the next run starts from zero again
        g.startLevel(double); g.win(59); g.win(107)
        assertEquals(1400, g.clearTime); assertEquals(100, g.clearTimeGain)
    }

    @Test
    fun aRunResumedAtACheckpointHasNoTime() {
        val p = Prog().apply { saveBestTime(double, 9000) }
        Game(p, silent).apply { startLevel(double); win(59); assertEquals(1, round) }
        val g = Game(p, silent)
        g.startLevel(double)
        assertEquals(1, g.round)
        g.pause(); g.tapOn(Ui.pauseRestart)
        g.win(119)
        assertEquals(Screen.CLEAR, g.screen)
        assertEquals(0, g.clearTime); assertEquals(0, g.clearTimeGain)
        assertEquals("the old best stands", 9000, p.times[double])
        // from the start again: a whole run, a time
        g.startLevel(double); g.win(59); g.win(119)
        assertEquals(1500, g.clearTime); assertEquals(1500, p.times[double])
    }

    @Test
    fun quittingInRoundOneAndComingBackIsAFreshRun() {
        val p = Prog()
        val g = Game(p, silent)
        g.startLevel(double); g.ticks(100)
        g.pause(); g.tapOn(Ui.pauseLevels)
        assertEquals(Screen.SELECT, g.screen)
        g.startLevel(double); g.win(59); g.win(119)
        assertEquals(1500, g.clearTime)
    }

    @Test
    fun aSkipRecordsAndShowsNoTime() {
        val p = Prog()
        val g = Game(p, silent, noAds)
        g.startLevel(single); g.win(59)
        g.startLevel(single)
        repeat(AdRules.SKIP_AFTER_DEATHS) { g.pause(); g.tapOn(Ui.pauseRestart); g.update(Bot.DT) }
        g.pause(); g.tapOn(Ui.pauseSkip)
        assertEquals(Screen.CLEAR, g.screen); assertTrue(g.skippedLevel)
        assertEquals(0, g.clearTime)
        assertEquals(500, p.times[single])
    }

    @Test
    fun aFakeWinShowsATimeButSavesNone() {
        val i = Levels.all.indices.first { l -> Levels.all[l].traps.any { t -> t.trigger == Trigger.AtDoor && t.actions.any { it is Action.FakeWin && it.end == FakeEnd.CLEAR } } }
        val p = Prog().apply { saveBestTime(i, 9000) }
        val g = Game(p, silent)
        g.startLevel(i)
        g.ticks(59); g.atDoor(); g.update(Bot.DT)
        assertNotNull(g.world!!.fake)
        while (!g.fakeShown) g.update(Bot.DT)
        assertEquals("as convincing as a real one", 500, g.clearTime)
        assertEquals(8500, g.clearTimeGain)
        assertEquals(9000, p.times[i])
        assertTrue(p.best.isEmpty())
        // the lie goes on in the same attempt; giving up on it leaves the best alone
        g.pause(); g.tapOn(Ui.pauseLevels)
        assertEquals(9000, p.times[i])
    }

    @Test
    fun sandboxLevelsWriteNoTime() {
        val p = Prog().apply { saveBestTime(0, 9000) }
        val g = Game(p, silent)
        g.startCustom(plain); g.win(59)
        assertEquals(500, g.clearTime)
        assertEquals("not measured against the campaign level behind it", 0, g.clearTimeGain)
        assertEquals(500, g.clearBestTime)
        assertEquals(9000, p.times[0])
    }

    @Test
    fun progressWithoutTimesStillPlays() {
        val inner = Prog()
        val old = object : Progress by inner {
            override fun bestTime(level: Int): Int? = null
            override fun saveBestTime(level: Int, ms: Int) {}
        }
        val g = Game(old, silent)
        g.startLevel(single); g.win(59)
        assertEquals(500, g.clearTime)
        assertNull(old.bestTime(single))
    }

    @Test
    fun timesReadNativelyInBothLanguages() {
        Lang.german = false
        assertEquals("5.43 s", Txt.clock(5430)); assertEquals("0.05 s", Txt.clock(50)); assertEquals("59.99 s", Txt.clock(59_990))
        assertEquals("1:05.03", Txt.clock(65_030))
        assertEquals("1 minute 5.03 seconds", Txt.spokenTime(65_030)); assertEquals("5.43 seconds", Txt.spokenTime(5430))
        Lang.german = true
        assertEquals("5,43 s", Txt.clock(5430)); assertEquals("12:00,00", Txt.clock(720_000))
        assertEquals("2 Minuten 5,40 Sekunden", Txt.spokenTime(125_400))
        val device = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("ar-EG"))
            assertEquals("the UI language decides, not the device", "5,43 s", Txt.clock(5430))
        } finally { java.util.Locale.setDefault(device) }
    }
}
