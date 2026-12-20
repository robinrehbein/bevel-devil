package com.robinrehbein.beveldevil.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test

class PolishTest {

    private class TestProgress : Progress {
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
        override var dailyBestDate = ""
        override var dailyBestStreak = 0
        private val best = HashMap<Int, Int>()
        private val found = HashSet<Card>()
        private val deaths = HashMap<Card, Int>()
        override fun bestDeaths(level: Int) = best[level]
        override fun saveBest(level: Int, deaths: Int) { best[level] = deaths }
        override fun cardFound(card: Card) = card in found
        override fun findCard(card: Card) { found += card }
        override fun cardDeaths(card: Card) = deaths[card] ?: 0
        override fun addCardDeath(card: Card) { deaths[card] = (deaths[card] ?: 0) + 1 }
    }

    private class RecordingAudio : Audio {
        val played = ArrayList<Sound>()
        override fun play(sound: Sound) { played += sound }
    }

    @Test
    fun mirrorTransformsIdleBoundsAndSayUnlessTrigger() {
        val level = Level(
            name = T("Mirror Bounds", "Spiegel-Grenzen"),
            intro = T("Test.", "Test."),
            traps = listOf(
                trap(Trigger.Idle(0.5f, x0 = 5f, x1 = 10f), Action.Fall('a')),
                trap(Trigger.Idle(0.8f), Action.Fall('b')),
                trap(
                    Trigger.PastX(8f),
                    Action.Say(
                        T("Normal", "Normal"),
                        unless = Trigger.PastX(12f),
                        otherwise = T("Late", "Spät"),
                    ),
                ),
            ),
        ) {
            border(); floor()
            fill(6..7, 15..17, 'a')
            fill(14..15, 15..17, 'b')
            put(2, 14, 'P'); put(29, 14, 'D')
        }

        val m = level.mirrored()
        val idleBounded = m.traps[0].trigger as Trigger.Idle
        assertEquals(22f, idleBounded.x0, 1e-4f)
        assertEquals(27f, idleBounded.x1, 1e-4f)

        val idleDefault = m.traps[1].trigger as Trigger.Idle
        assertEquals(Float.NEGATIVE_INFINITY, idleDefault.x0, 0f)
        assertEquals(Float.POSITIVE_INFINITY, idleDefault.x1, 0f)

        val say = m.traps[2].actions[0] as Action.Say
        val unless = say.unless as Trigger.BeforeX
        assertEquals(20f, unless.x, 1e-4f)

        // Tempo scaling also scales Action.Say.unless
        val timed = Level(
            name = T("Timed Say", "Zeit-Spruch"),
            intro = T("Test.", "Test."),
            traps = listOf(
                trap(
                    Trigger.PastX(4f),
                    Action.Say(T("Fast", "Schnell"), unless = Trigger.After(2f), otherwise = T("Slow", "Langsam")),
                ),
            ),
        ) {
            border(); floor(); put(2, 14, 'P'); put(29, 14, 'D')
        }
        val scaled = timed.tempoScaled(2f)
        val scaledSay = scaled.traps[0].actions[0] as Action.Say
        assertEquals(1f, (scaledSay.unless as Trigger.After).seconds, 1e-4f)
    }

    @Test
    fun keyboardConfirmAlbumPagingQuickRestartAndLockedBonk() {
        val prog = TestProgress()
        val audio = RecordingAudio()
        val g = Game(prog, audio)

        // Locked Endless tap plays BONK + tiny shake
        g.tap(Ui.titleEndless.x + 2f, Ui.titleEndless.y + 2f)
        assertEquals(Screen.TITLE, g.screen)
        assertTrue(audio.played.contains(Sound.BONK))
        assertTrue(g.shake > 0f)

        // Confirm on TITLE opens SELECT, confirm on SELECT starts level
        g.confirm()
        assertEquals(Screen.SELECT, g.screen)
        g.confirm()
        assertEquals(Screen.PLAY, g.screen)

        // Quick restart counts a death and creates a fresh World
        val before = g.world
        g.quickRestart()
        assertEquals(Screen.PLAY, g.screen)
        assertEquals(1, g.deaths)
        assertNotSame(before, g.world)

        // Pause -> confirm resumes
        g.back()
        assertEquals(Screen.PAUSE, g.screen)
        g.confirm()
        assertEquals(Screen.PLAY, g.screen)

        // Album keyboard paging
        g.back() // PAUSE
        g.back() // SELECT
        g.tap(Ui.selectAlbum.x + 2f, Ui.selectAlbum.y + 2f)
        assertEquals(Screen.ALBUM, g.screen)
        assertEquals(0, g.albumPage)
        if (g.albumPages() > 1) {
            g.albumPage(1)
            assertEquals(1, g.albumPage)
            g.albumPage(-1)
            assertEquals(0, g.albumPage)
        }

        // Endless over -> confirm restarts run (when continue unavailable)
        prog.unlocked = Levels.all.size
        prog.saveBest(Levels.all.lastIndex, 0)
        g.startEndless(seed = 123L)
        repeat(EndlessRun.START_LIVES) { g.quickRestart() }
        assertEquals(Screen.ENDLESS_OVER, g.screen)
        // With NoAds (adsRemoved = false, rewardedReady = false), continue is not ready -> confirm starts a new run
        g.confirm()
        assertEquals(Screen.PLAY, g.screen)
        assertEquals(GameMode.ENDLESS, g.mode)
        assertEquals(1, g.endless!!.floor)
    }

    @Test
    fun distinctAudioAndParticlesForWarpFlipAndRewind() {
        val prog = TestProgress()
        val audio = RecordingAudio()
        val g = Game(prog, audio)
        val level = Level(
            name = T("Effects", "Effekte"),
            intro = T("", ""),
            start = listOf(Action.Portal('a', 5 to 14, 15 to 14)),
            traps = listOf(
                trap(Trigger.PastX(16f), Action.Gravity(true)),
                trap(Trigger.After(0.6f), Action.Undo(0.3f)),
            ),
        ) {
            border(); floor(); put(2, 14, 'P'); put(29, 14, 'D')
        }
        g.startCustom(level)
        g.input.right = true
        repeat(120) { g.update(Bot.DT) }
        g.input.right = false

        assertTrue("Portal plays WARP", Sound.WARP in audio.played)
        assertTrue("Gravity plays FLIP", Sound.FLIP in audio.played)
        assertTrue("Undo plays REWIND", Sound.REWIND in audio.played)
        assertTrue("Events emit particles", g.particles.isNotEmpty())
    }

    @Test
    fun worldClearedCountAndClearNewBestFlag() {
        val prog = TestProgress()
        val g = Game(prog, RecordingAudio())
        val w1 = Worlds.get(1)
        assertEquals(0, g.worldCleared(w1))
        prog.saveBest(0, 3)
        prog.saveBest(1, 0)
        assertEquals(2, g.worldCleared(w1))

        // First replay beats previous best (3 -> 0) => clearNewBest == true
        val simple = Level(name = T("Easy", "Leicht"), intro = T("", "")) {
            border(); floor(); put(2, 14, 'P'); put(5, 14, 'D')
        }
        g.startCustom(simple)
        g.input.right = true
        repeat(240) { g.update(Bot.DT) }
        g.input.right = false
        assertEquals(Screen.CLEAR, g.screen)
        assertTrue("Beating prior best sets clearNewBest", g.clearNewBest)

        // Locked world tab and locked level tile play BONK + shake
        val audio2 = RecordingAudio()
        val g2 = Game(TestProgress(), audio2)
        g2.confirm() // TITLE -> SELECT
        assertEquals(Screen.SELECT, g2.screen)
        val w2Tab = Ui.worldTab(1, Worlds.all.size)
        g2.tap(w2Tab.x + 2f, w2Tab.y + 2f)
        assertEquals(Screen.SELECT, g2.screen)
        assertTrue("Locked world tab plays BONK", Sound.BONK in audio2.played)
        assertTrue(g2.shake > 0f)

        audio2.played.clear()
        val lockedTile = Ui.levelTile(1) // level 2 is locked when unlocked == 1
        g2.tap(lockedTile.x + 2f, lockedTile.y + 2f)
        assertEquals(Screen.SELECT, g2.screen)
        assertTrue("Locked level tile plays BONK", Sound.BONK in audio2.played)
    }

    @Test
    fun albumBackClosesCardAndLeftRightStepsFoundCards() {
        val prog = TestProgress().apply {
            findCard(Card.entries[0])
            findCard(Card.entries[2])
        }
        val g = Game(prog, RecordingAudio())
        g.tap(Ui.titleAlbum.x + 2f, Ui.titleAlbum.y + 2f)
        assertEquals(Screen.ALBUM, g.screen)
        assertEquals(-1, g.albumSelection)

        // Tap first card to inspect it
        val c0 = Ui.albumCard(0)
        g.tap(c0.x + 2f, c0.y + 2f)
        assertEquals(0, g.albumSelection)

        // Left/Right steps to next found card (index 2) and back
        g.albumPage(1)
        assertEquals(2, g.albumSelection)
        g.albumPage(-1)
        assertEquals(0, g.albumSelection)

        // Tapping < / > on the zoomed card steps between found cards; tapping empty area dismisses
        g.tap(Ui.albumCardNext.x + 2f, Ui.albumCardNext.y + 2f)
        assertEquals(2, g.albumSelection)
        g.tap(Ui.albumCardPrev.x + 2f, Ui.albumCardPrev.y + 2f)
        assertEquals(0, g.albumSelection)
        g.tap(128f, 10f)
        assertEquals(-1, g.albumSelection)

        // Re-open card 0, then Back closes the inspected card instead of exiting the album
        g.tap(c0.x + 2f, c0.y + 2f)
        assertEquals(0, g.albumSelection)
        g.back()
        assertEquals(Screen.ALBUM, g.screen)
        assertEquals(-1, g.albumSelection)

        // Second Back exits the album to TITLE
        g.back()
        assertEquals(Screen.TITLE, g.screen)
    }

    @Test
    fun actIntroBeatsCoverAllWorldsAndFlowCleanly() {
        for (w in 1..3) {
            for (act in listOf(2, 3)) {
                val beat = Intro.actBeat(w, act)
                assertNotNull("World $w Act $act should have a story beat", beat)
                assertTrue(beat!!.lines.size >= 3)
            }
        }
        val g = Game(TestProgress().apply { unlocked = 48 }, RecordingAudio())
        val beat = Intro.actBeat(1, 2)!!
        g.showActIntro(beat, 16)
        assertEquals(Screen.ACT_INTRO, g.screen)
        g.update(0.1f)
        g.tap(100f, 100f) // too early, ignored
        assertEquals(Screen.ACT_INTRO, g.screen)
        g.update(0.5f)
        g.tap(100f, 100f)
        assertEquals(Screen.PLAY, g.screen)
        assertEquals(16, g.levelIndex)

        // Back from ACT_INTRO returns to SELECT on that level's page
        g.showActIntro(beat, 16)
        assertTrue(g.back())
        assertEquals(Screen.SELECT, g.screen)
    }

    @Test
    fun worldStepHapticsAndClearConfirmGuard() {
        val prog = TestProgress().apply { unlocked = 192 }
        val g = Game(prog, RecordingAudio())
        // TAP on menu confirm
        g.confirm() // TITLE -> SELECT
        assertEquals(Screen.SELECT, g.screen)
        assertEquals(Haptic.TAP, g.haptic)
        g.haptic = null

        // selectWorldStep cycles across unlocked worlds
        assertEquals(4, g.selWorld.number)
        g.selectWorldStep(-1)
        assertEquals(3, g.selWorld.number)
        assertEquals(Haptic.TAP, g.haptic)
        g.selectWorldStep(1)
        assertEquals(4, g.selWorld.number)
        g.haptic = null

        // REJECT on locked Endless tap
        val locked = Game(TestProgress(), RecordingAudio())
        locked.tap(Ui.titleEndless.x + 2f, Ui.titleEndless.y + 2f)
        assertEquals(Haptic.REJECT, locked.haptic)

        // CARD on trap play, REJECT on death
        val trapRoom = Level(
            name = T("Trap", "Falle"), intro = T("", ""),
            traps = listOf(trap(Trigger.PastX(4f), Action.Play(Card.COLLAPSE), Action.Fall('a'))),
        ) {
            border(); floor(); fill(8..10, 15..17, 'a'); put(2, 14, 'P'); put(29, 14, 'D')
        }
        g.startCustom(trapRoom)
        g.haptic = null
        g.input.right = true
        while (g.card == null) g.update(Bot.DT)
        assertEquals(Haptic.CARD, g.haptic)
        g.haptic = null
        var guard = 0
        while (g.world!!.state != WorldState.DEAD && guard < 400) { g.update(Bot.DT); guard++ }
        assertEquals(Haptic.REJECT, g.haptic)

        // WIN on level clear + confirm() CLEAR debounce guard
        val shortRoom = Level(name = T("Win", "Sieg"), intro = T("", "")) {
            border(); floor(); put(2, 14, 'P'); put(5, 14, 'D')
        }
        g.startCustom(shortRoom)
        g.haptic = null
        g.input.right = true
        guard = 0
        while (g.screen != Screen.CLEAR && guard < 400) { g.update(Bot.DT); guard++ }
        g.input.right = false
        assertEquals(Screen.CLEAR, g.screen)
        assertEquals(Haptic.WIN, g.haptic)
        // Too soon after entering CLEAR -> confirm() must not skip it
        g.confirm()
        assertEquals(Screen.CLEAR, g.screen)
        repeat((0.8f / Bot.DT).toInt()) { g.update(Bot.DT) }
        g.confirm()
        assertEquals(Screen.PLAY, g.screen)
    }
}
