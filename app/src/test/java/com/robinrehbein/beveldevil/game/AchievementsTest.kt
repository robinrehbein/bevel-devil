package com.robinrehbein.beveldevil.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Mephi's tickets: every condition, silent grants for old saves, the toast queue and the album's ticket page. */
class AchievementsTest {
    private class Prog : Progress {
        override var unlocked = 1
        override var sound = true
        override var stickScheme = false
        override var buttonSize = 1
        override var haptics = true
        override var leftHanded = false
        override var introSeen = true
        override var tiltSensor = true
        override var totalDeaths = 0
        override var endlessBestStreak = 0
        val best = HashMap<Int, Int>()
        val times = HashMap<Int, Int>()
        val skips = HashSet<Int>()
        val found = HashSet<Card>()
        val cardDeaths = HashMap<Card, Int>()
        val tickets = ArrayList<Achievement>()
        override fun bestDeaths(level: Int): Int? = best[level]
        override fun saveBest(level: Int, deaths: Int) { best[level] = deaths; skips -= level }
        override fun bestTime(level: Int): Int? = times[level]
        override fun saveBestTime(level: Int, ms: Int) { times[level] = ms }
        override fun skipped(level: Int) = level in skips
        override fun saveSkipped(level: Int) { skips += level }
        override fun cardFound(card: Card) = card in found
        override fun findCard(card: Card) { found += card }
        override fun cardDeaths(card: Card) = cardDeaths[card] ?: 0
        override fun addCardDeath(card: Card) { cardDeaths[card] = cardDeaths(card) + 1 }
        override fun achieved(a: Achievement) = a in tickets
        override fun saveAchieved(a: Achievement) { tickets += a }
    }

    private class Recorder : Audio {
        var bonus = 0
        override fun play(sound: Sound) { if (sound == Sound.BONUS) bonus++ }
    }

    private val silent = object : Audio { override fun play(sound: Sound) {} }
    private fun Game.run(seconds: Float) { var t = 0f; while (t < seconds) { update(Bot.DT); t += Bot.DT } }
    private fun Game.tapOn(h: Hit) = tap(h.x + 1f, h.y + 1f)
    private fun Game.runUntil(max: Float = 10f, done: () -> Boolean) { var t = 0f; while (!done() && t < max) { update(Bot.DT); t += Bot.DT }; assertTrue("never happened", done()) }

    private fun room(vararg traps: Trap, rematch: List<Round> = emptyList()) =
        Level(T("x", "x"), T("x", "x"), traps = traps.toList(), rematch = rematch) { border(); floor(); put(2, 14, 'P'); put(10, 14, 'D') }

    /** Walks [game] through the sandbox [room] up to the clear screen. */
    private fun win(game: Game, room: Level = room(), deaths: Int = 0) {
        game.sandbox = room
        game.startLevel(game.levelIndex)
        repeat(deaths) { game.pause(); game.tapOn(Ui.pauseRestart) }
        // held again after every round
        game.runUntil { game.input.right = true; game.screen == Screen.CLEAR }
        game.update(Bot.DT)
    }

    private fun closedBy(save: Prog.() -> Unit): Set<Achievement> = Prog().apply(save).also { Game(it, silent) }.tickets.toSet()

    // ---------- conditions read from the save ----------

    @Test
    fun aFreshSaveHasNoTickets() = assertEquals(emptySet<Achievement>(), closedBy { })

    @Test
    fun deathTickets() {
        assertEquals(setOf(Achievement.FIRST_DEATH), closedBy { totalDeaths = 99 })
        assertEquals(setOf(Achievement.FIRST_DEATH, Achievement.DEATHS_100), closedBy { totalDeaths = 999 })
        assertEquals(setOf(Achievement.FIRST_DEATH, Achievement.DEATHS_100, Achievement.DEATHS_1000), closedBy { totalDeaths = 1000 })
    }

    @Test
    fun flawlessAndStubbornTickets() {
        assertFalse(Achievement.FLAWLESS in closedBy { unlocked = 3; best[0] = 1; best[1] = 9 })
        assertFalse(Achievement.STUBBORN in closedBy { unlocked = 3; best[0] = 1; best[1] = 9 })
        assertTrue(Achievement.FLAWLESS in closedBy { unlocked = 2; best[0] = 0 })
        assertTrue(Achievement.STUBBORN in closedBy { unlocked = 2; best[0] = 10 })
        assertFalse(Achievement.FLAWLESS_10 in closedBy { unlocked = 10; for (i in 0 until 9) best[i] = 0 })
        assertTrue(Achievement.FLAWLESS_10 in closedBy { unlocked = 11; for (i in 0 until 10) best[i] = 0 })
    }

    @Test
    fun aWorldNeedsEveryLevelAndASkipIsNoWin() {
        val tickets = listOf(Achievement.WORLD_1, Achievement.WORLD_2, Achievement.WORLD_3, Achievement.WORLD_4)
        for ((k, w) in Worlds.all.withIndex()) {
            val levels = w.firstLevel until w.firstLevel + w.size
            val done = closedBy { unlocked = Levels.all.size; for (i in levels) best[i] = 1 }
            assertEquals(listOf(tickets[k]), tickets.filter { it in done })
            val skipped = closedBy { unlocked = Levels.all.size; for (i in levels) if (i == w.firstLevel + 5) skips += i else best[i] = 1 }
            assertFalse(tickets[k] in skipped)
        }
    }

    @Test
    fun scoresOfLevelsNotYetReachedDoNotCount() {
        val old = closedBy { unlocked = 10; for (i in 0 until 128) best[i] = 1 }
        assertFalse(Achievement.WORLD_1 in old)
    }

    @Test
    fun finaleEndlessAndAlbumTickets() {
        assertFalse(Achievement.FINALE in closedBy { unlocked = Levels.all.size; best[Levels.all.lastIndex - 1] = 4 })
        assertTrue(Achievement.FINALE in closedBy { unlocked = Levels.all.size; best[Levels.all.lastIndex] = 4 })
        assertFalse(Achievement.ENDLESS_10 in closedBy { endlessBestStreak = 9 })
        assertTrue(Achievement.ENDLESS_10 in closedBy { endlessBestStreak = 10 })
        assertFalse(Achievement.ALBUM_HALF in closedBy { found += Card.entries.take(10) })
        assertTrue(Achievement.ALBUM_HALF in closedBy { found += Card.entries.take(11) })
        assertFalse(Achievement.ALBUM_FULL in closedBy { found += Card.entries.drop(1) })
        assertTrue(Achievement.ALBUM_FULL in closedBy { found += Card.entries })
    }

    @Test
    fun mephiTimeTickets() {
        assertFalse("a tie", Achievement.MEPHI_TIME in closedBy { unlocked = 2; best[0] = 3; times[0] = MephiTimes.of(0) })
        assertTrue(Achievement.MEPHI_TIME in closedBy { unlocked = 2; best[0] = 3; times[0] = MephiTimes.of(0) - 10 })
        assertFalse("not unlocked", Achievement.MEPHI_TIME in closedBy { unlocked = 1; best[5] = 3; times[5] = 10 })
        assertFalse("beaten, but in an old save without times", Achievement.MEPHI_TIME in closedBy { unlocked = 100; for (i in 0 until 99) best[i] = 0 })
        fun fast(n: Int) = closedBy { unlocked = Levels.all.size; for (i in 0 until n) { best[i] = 1; times[i] = 1000 } }
        assertFalse(Achievement.MEPHI_TIME_50 in fast(49))
        assertTrue(Achievement.MEPHI_TIME_50 in fast(50))
    }

    @Test
    fun hiddenTicketsAreGrantedToSavesThatMustHaveSeenTheTrick() {
        val rematch = Levels.all.indexOfFirst { it.rematch.isNotEmpty() }
        val plain = Levels.all.indexOfFirst { it.rematch.isEmpty() }
        assertTrue(Achievement.REMATCH in closedBy { unlocked = rematch + 2; best[rematch] = 1 })
        assertFalse(Achievement.REMATCH in closedBy { unlocked = 48; best[plain] = 1 })
        assertTrue(Achievement.FAKE_WIN in closedBy { unlocked = 34; best[32] = 1 })
        assertFalse(Achievement.FAKE_WIN in closedBy { unlocked = 34; best[31] = 1 })
        assertTrue(Achievement.BLUFF in closedBy { found += Card.BLUFF })
        assertFalse("died after it", Achievement.BLUFF in closedBy { found += Card.BLUFF; cardDeaths[Card.BLUFF] = 1 })
    }

    /** Nothing asks for something the levels do not hold, and every event ticket has its trick in a level that can be played. */
    @Test
    fun everythingIsAttainable() {
        fun actions(l: Level) = l.rounds.flatMap { r -> (r.start + r.traps.flatMap { it.actions }).flatMap { it.flat() } }
        val all = Levels.all.flatMap(::actions)
        val played = all.filterIsInstance<Action.Play>().map { it.card }.toSet()
        assertEquals(Card.entries.toSet() - Card.BLUFF, played - Card.BLUFF)
        assertTrue(all.any { it is Action.Bluff })
        assertTrue(all.any { it is Action.FakeWin })
        assertTrue(Levels.all.count { it.rematch.isNotEmpty() } > 1)
        for (a in Achievement.entries) assertTrue("${a.name}: ${a.goal}", a.goal >= 1)
        // all of them at once
        val done = closedBy {
            unlocked = Levels.all.size; totalDeaths = 1000; endlessBestStreak = 10
            for (i in Levels.all.indices) { best[i] = if (i == 0) 10 else 0; times[i] = MephiTimes.of(i) - 10 }
            found += Card.entries
        }
        assertEquals("only the idle one has no trace in a save", Achievement.entries.toSet() - Achievement.IDLE, done)
    }

    // ---------- conditions met while playing ----------

    @Test
    fun levelOneAlwaysClosesATicket() {
        // beaten without a death or with one: either way there is something for it
        assertTrue(Prog().also { win(Game(it, silent)) }.tickets.contains(Achievement.FLAWLESS))
        assertTrue(Prog().also { win(Game(it, silent), deaths = 1) }.tickets.contains(Achievement.FIRST_DEATH))
    }

    @Test
    fun aRealDeathInLevelOneCounts() {
        val p = Prog()
        val g = Game(p, silent)
        g.startLevel(0)
        g.input.right = true
        g.runUntil { p.totalDeaths == 1 }
        assertNull("never a toast mid-play", g.tickets.toast)
        g.back()
        g.update(Bot.DT)
        assertEquals(listOf(Achievement.FIRST_DEATH), p.tickets)
    }

    @Test
    fun aStubbornWinCountsEvenWithABetterScoreOnRecord() {
        val p = Prog().apply { best[0] = 2 }
        val g = Game(p, silent)
        win(g, deaths = 9)
        assertFalse(Achievement.STUBBORN in p.tickets)
        win(g, deaths = 10)
        assertTrue(Achievement.STUBBORN in p.tickets)
        assertEquals(2, p.best[0])
    }

    @Test
    fun aSkipClosesNothing() {
        val p = Prog()
        val g = Game(p, silent, object : Monetization { override val adsRemoved = true })
        g.startLevel(0)
        repeat(12) { g.pause(); g.tapOn(Ui.pauseRestart) }
        g.pause(); g.tapOn(Ui.pauseSkip)
        assertEquals(Screen.CLEAR, g.screen)
        g.update(Bot.DT)
        assertEquals(listOf(Achievement.FIRST_DEATH), p.tickets)
    }

    @Test
    fun aRealRematchIsWon() {
        val i = Levels.all.indexOfFirst { it.rematch.isNotEmpty() }
        val p = Prog().apply { unlocked = i + 1 }
        val g = Game(p, silent)
        g.startLevel(i)
        win(g, room(rematch = listOf(Round(T("y", "y")))))
        // the sandbox stands in for level [i], which has a rematch of its own
        assertTrue(g.levelIndex == i && Achievement.REMATCH in p.tickets)
    }

    @Test
    fun aBluffIsSurvivedOnlyAlive() {
        val p = Prog()
        val g = Game(p, silent)
        g.sandbox = room(trap(Trigger.PastX(3f), Action.Bluff(Card.COLLAPSE)))
        g.startLevel(0)
        g.input.right = true
        g.runUntil { g.card != null }
        g.input.right = false
        assertFalse(Achievement.BLUFF in p.tickets)
        g.run(Game.BLUFF_FLIP + 0.1f)
        assertTrue(Achievement.BLUFF in p.tickets)
        assertNull(g.tickets.toast)

        val q = Prog()
        val spikes = Level(T("x", "x"), T("x", "x"), traps = listOf(trap(Trigger.PastX(3f), Action.Bluff(Card.COLLAPSE)))) { border(); floor(); put(2, 14, 'P'); put(5, 14, '^'); put(20, 14, 'D') }
        val h = Game(q, silent)
        h.sandbox = spikes; h.startLevel(0); h.input.right = true
        h.runUntil { q.totalDeaths == 1 }
        h.input.right = false
        h.run(1.5f)
        assertTrue(q.cardFound(Card.BLUFF))
        assertFalse(Achievement.BLUFF in q.tickets)
    }

    @Test
    fun leavingALevelWithABluffInTheAirIsNotSurvivingIt() {
        val p = Prog()
        val g = Game(p, silent)
        g.sandbox = room(trap(Trigger.PastX(3f), Action.Bluff(Card.COLLAPSE)))
        g.startLevel(0)
        g.input.right = true
        g.runUntil { g.card != null }
        g.input.right = false
        g.back()
        g.back()
        assertEquals(Screen.SELECT, g.screen)
        g.run(Game.BLUFF_FLIP + 3f)
        assertFalse(p.cardFound(Card.BLUFF))
        assertFalse(Achievement.BLUFF in p.tickets)
    }

    @Test
    fun aFakeWinIsOnlyLoggedOnceItIsExposedAndNeverShowsAToast() {
        val p = Prog().apply { totalDeaths = 99 }
        val audio = Recorder()
        val g = Game(p, audio)
        g.sandbox = room(trap(Trigger.AtDoor, Action.FakeWin(FakeEnd.CLEAR, null, Action.DoorTo(28, 14, 40f))))
        g.startLevel(0)
        // something is already waiting for the next real menu
        g.pause(); g.tapOn(Ui.pauseRestart)
        g.input.right = true
        g.runUntil { g.world!!.fake != null }
        g.input.right = false
        while (g.world!!.fake != null) {
            assertNull(g.tickets.toastOn(g.screen))
            assertFalse(Achievement.FAKE_WIN in p.tickets)
            g.update(Bot.DT)
        }
        g.run(1f)
        assertTrue(Achievement.FAKE_WIN in p.tickets)
        assertNull(g.tickets.toast)
        assertEquals(0, audio.bonus)
    }

    @Test
    fun idlingInTheRealFirstLevelWorks() {
        val p = Prog()
        val g = Game(p, silent)
        g.startLevel(0)
        g.run(Tickets.IDLE_SECONDS - 1f)
        g.input.jump = true; g.run(0.1f); g.input.jump = false
        g.run(Tickets.IDLE_SECONDS - 1f)
        assertFalse("any input starts over", Achievement.IDLE in p.tickets)
        g.pause(); g.run(5f); g.confirm()
        assertFalse("a pause is no idling", Achievement.IDLE in p.tickets)
        g.run(1.5f)
        assertEquals(listOf(Achievement.IDLE), p.tickets)
        assertEquals(0, p.totalDeaths)
    }

    // ---------- toasts ----------

    @Test
    fun oldSavesAreGrantedSilentlyAndOnlyOnce() {
        val p = Prog().apply { unlocked = 60; totalDeaths = 5000; for (i in 0 until 59) best[i] = 0; found += Card.entries }
        val audio = Recorder()
        val g = Game(p, audio)
        val n = p.tickets.size
        assertTrue(n >= 8)
        repeat(1000) { g.update(Bot.DT); assertNull(g.tickets.toast) }
        g.tapOn(Ui.titlePlay); g.run(1f); g.back(); g.run(1f)
        assertEquals(0, audio.bonus)
        assertEquals("saved once each", n, p.tickets.size)
        // and a new start neither forgets nor repeats them
        Game(p, audio).run(2f)
        assertEquals(n, p.tickets.size)
    }

    @Test
    fun severalToastsQueueUpWithSoundAndHaptic() {
        val p = Prog().apply { totalDeaths = 99 }
        val audio = Recorder()
        val g = Game(p, audio)
        g.run(0.5f)
        win(g, deaths = 10)
        assertNull("the screen gets its entrance first", g.tickets.toast)
        val seen = ArrayList<Achievement>()
        g.haptic = null
        repeat(2) {
            g.runUntil(1f) { g.tickets.toast != null }
            assertEquals(Haptic.WIN, g.haptic)
            g.haptic = null
            seen += g.tickets.toast!!
            g.run(Tickets.LIFE - 0.1f)
            assertEquals(seen.last(), g.tickets.toast)
            g.runUntil(0.3f) { g.tickets.toast == null }
        }
        assertEquals("the first death is old news", setOf(Achievement.DEATHS_100, Achievement.STUBBORN), seen.toSet())
        g.run(3f)
        assertNull(g.tickets.toast)
        assertEquals(2, audio.bonus)
    }

    @Test
    fun aToastNeverBlocksATapAndComesBackWhenCutShort() {
        val g = Game(Prog(), silent)
        win(g)
        g.runUntil { g.tickets.toast != null }
        g.run(0.2f)
        // a tap right on it is a tap on the clear screen: on to the next level
        g.tapOn(Tickets.toastBox)
        assertEquals(Screen.PLAY, g.screen)
        assertNull("gone before the next frame", g.tickets.toastOn(g.screen))
        g.run(0.2f)
        assertNull(g.tickets.toast)
        g.back(); g.back()
        assertEquals(Screen.SELECT, g.screen)
        g.runUntil { g.tickets.toast == Achievement.FLAWLESS }
        g.run(Tickets.SEEN + 0.1f)
        // seen long enough: it stays up from one menu to the next, but does not come back after a level
        g.back()
        assertEquals(Screen.TITLE, g.screen)
        g.update(Bot.DT)
        assertEquals(Achievement.FLAWLESS, g.tickets.toast)
        g.startLevel(0); g.run(0.1f); g.back(); g.back(); g.run(2f)
        assertNull(g.tickets.toast)
    }

    @Test
    fun theToastCoversNothingToTap() {
        fun apart(a: Hit, b: Hit) = a.x + a.w <= b.x || b.x + b.w <= a.x || a.y + a.h <= b.y || b.y + b.h <= a.y
        val menus = listOf(Ui.titlePlay, Ui.titleAlbum, Ui.titleEndless, Ui.titleDaily, Ui.selectAlbum, Ui.back, Ui.clearNext) +
            (0 until Ui.PAGE).map(Ui::levelTile) + (0 until 3).map { Ui.pageDot(it, 3) }
        for (h in menus) assertTrue("$h", apart(h, Tickets.toastBox))
        assertTrue(Tickets.toastBox.y + Tickets.toastBox.h <= Ui.H)
        assertEquals(setOf(Screen.TITLE, Screen.SELECT, Screen.CLEAR), Tickets.TOAST_SCREENS)
    }

    // ---------- the album's ticket page ----------

    @Test
    fun theAlbumTogglesToTheTicketsAndBack() {
        val g = Game(Prog(), silent)
        g.tapOn(Ui.titleAlbum)
        assertFalse(g.tickets.shown)
        g.tapOn(Ui.albumTickets)
        assertTrue(g.tickets.shown)
        assertEquals(4, g.tickets.pages)
        g.tapOn(Ui.pagePrev); assertEquals(0, g.tickets.page)
        g.tapOn(Ui.pageNext); assertEquals(1, g.tickets.page)
        g.albumPage(1); g.albumPage(1); assertEquals(3, g.tickets.page)
        g.albumPage(1); assertEquals("the last page", 3, g.tickets.page)
        assertEquals("the cards stay on their page", 0, g.albumPage)
        g.tapOn(Tickets.row(0)); assertEquals(-1, g.albumSelection)
        // back: tickets, cards, title
        assertTrue(g.back()); assertEquals(Screen.ALBUM, g.screen); assertFalse(g.tickets.shown)
        assertTrue(g.back()); assertEquals(Screen.TITLE, g.screen)
        // the same with the on-screen button, and the header button works both ways
        g.tapOn(Ui.titleAlbum); g.tapOn(Ui.albumTickets); assertEquals(0, g.tickets.page)
        g.tapOn(Ui.back); assertFalse(g.tickets.shown); assertEquals(Screen.ALBUM, g.screen)
        g.tapOn(Ui.albumTickets); g.tapOn(Ui.albumTickets); assertFalse(g.tickets.shown)
    }

    @Test
    fun aZoomedCardComesFirst() {
        val g = Game(Prog().apply { found += Card.entries }, silent)
        g.tapOn(Ui.titleAlbum); g.tapOn(Ui.albumCard(0))
        g.toggleTickets()
        assertFalse(g.tickets.shown)
        g.tapOn(Ui.albumTickets)
        assertEquals(-1, g.albumSelection)
        assertFalse(g.tickets.shown)
    }

    @Test
    fun progressIsCountedAndCapped() {
        val g = Game(Prog().apply { totalDeaths = 137; unlocked = 5; for (i in 0 until 4) best[i] = 0 }, silent)
        assertEquals(100, g.tickets.count(Achievement.DEATHS_100))
        assertEquals(137, g.tickets.count(Achievement.DEATHS_1000))
        assertEquals(4, g.tickets.count(Achievement.FLAWLESS_10))
        assertEquals(4, g.tickets.count(Achievement.WORLD_1))
        assertEquals(0, g.tickets.count(Achievement.WORLD_2))
    }

    // ---------- texts ----------

    @Test
    fun hiddenTicketsGiveNothingAway() {
        val spoilers = setOf(Achievement.REMATCH, Achievement.BLUFF, Achievement.FAKE_WIN)
        assertEquals(spoilers, Achievement.entries.filter { it.hidden }.toSet())
        val t = Tickets(Prog())
        for (a in spoilers) {
            assertEquals(Tickets.HIDDEN_TITLE, t.title(a))
            assertEquals(Tickets.HIDDEN_HOW, t.how(a))
            t.close(a)
            assertEquals(a.title, t.title(a))
            assertEquals(a.how, t.how(a))
        }
    }

    @Test
    fun saveKeysStay() = assertEquals(
        listOf("FIRST_DEATH", "FLAWLESS", "STUBBORN", "IDLE", "REMATCH", "BLUFF", "FAKE_WIN", "DEATHS_100", "FLAWLESS_10", "ALBUM_HALF", "WORLD_1",
            "WORLD_2", "WORLD_3", "WORLD_4", "FINALE", "ALBUM_FULL", "DEATHS_1000", "ENDLESS_10", "MEPHI_TIME", "MEPHI_TIME_50"),
        Achievement.entries.map { it.name },
    )
}
