package com.robinrehbein.beveldevil.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The round's hint stays in the bubble long enough to be read, whatever else Mephi wants to say. */
class HintBubbleTest {
    private class Prog : Progress {
        override var unlocked = 99
        override var sound = true
        override var stickScheme = false
        override var buttonSize = 1
        override var haptics = true
        override var leftHanded = false
        override var introSeen = true
        override var tiltSensor = true
        override fun bestDeaths(level: Int): Int? = null
        override fun saveBest(level: Int, deaths: Int) {}
        override fun cardFound(card: Card) = false
        override fun findCard(card: Card) {}
        override fun cardDeaths(card: Card) = 0
        override fun addCardDeath(card: Card) {}
    }

    private val silent = object : Audio { override fun play(sound: Sound) {} }

    private fun Game.run(seconds: Float) { var t = 0f; while (t < seconds) { update(Bot.DT); t += Bot.DT } }
    /** Dies at once (the pause menu's restart, without its wait) or by the clock. */
    private fun Game.restart() { run(Game.REMATCH_FREEZE); quickRestart() }
    private fun Game.readTime() = bubble!!.length / Game.BUBBLE_CPS + Game.HINT_READ

    private fun level(n: Int) = Game(Prog(), silent).apply { startLevel(n - 1) }

    /** Restarts twice: the hint is in the bubble, not typed yet. */
    private fun hinted(n: Int): Pair<Game, String> {
        val g = level(n)
        g.restart(); g.restart()
        val hint = Levels.all[n - 1].hint.toString()
        assertEquals("1-$n", hint, g.bubble)
        return g to hint
    }

    /** Every Say line of the level's traps, as the running world would emit it. */
    private fun Game.trapSays() {
        for (s in Levels.all[levelIndex].traps.flatMap { it.actions }.filterIsInstance<Action.Say>()) {
            world!!.events.add(Event.Say(s.text))
            update(Bot.DT)
        }
    }

    @Test
    fun theFirstLevelTellsThatAHeldJumpGoesHigher() {
        val (_, hint) = hinted(1)
        assertEquals(World1.levels[0].hint.toString(), hint)
    }

    @Test
    fun theHintOutlivesEveryTrapLineUntilItIsRead() {
        for (n in listOf(10, 20)) {
            val (g, hint) = hinted(n)
            val read = g.readTime()
            g.trapSays()
            assertEquals("1-$n", hint, g.bubble)
            // playing on from the respawn, the real traps talk too
            g.input.right = true
            while (g.bubbleAge < read - 0.1f) {
                g.update(Bot.DT)
                assertEquals("1-$n at ${g.bubbleAge}", hint, g.bubble)
            }
            // read: the next line may take the bubble
            g.input.right = false
            g.run(0.2f)
            if (g.world?.state == WorldState.PLAYING) {
                g.trapSays()
                assertNotEquals("1-$n", hint, g.bubble)
            }
        }
    }

    @Test
    fun deathsFasterThanReadingDoNotStartItOver() {
        val (g, hint) = hinted(20)
        var age = g.bubbleAge
        repeat(3) {
            g.restart()
            assertEquals(hint, g.bubble)
            assertTrue("kept typing", g.bubbleAge > age)
            age = g.bubbleAge
        }
        // once it could be read it counts as given
        g.run(g.readTime())
        g.restart()
        assertNotEquals(hint, g.bubble)
        repeat(3) { g.restart(); assertNotEquals(hint, g.bubble) }
    }

    @Test
    fun aRealDeathKeepsTheHintAndDropsTheTaunt() {
        val l = Level(T("x", "x"), T("Hi.", "Hi."), hint = T("Try the ceiling, it is much friendlier than the floor.", "Probier die Decke.")) {
            border(); floor(); put(4, 14, '^'); put(2, 14, 'P'); put(29, 14, 'D')
        }
        val g = Game(Prog(), silent).apply { sandbox = l; startLevel(0) }
        g.restart(); g.restart()
        g.input.right = true
        while (g.world?.state == WorldState.PLAYING) g.update(Bot.DT)
        assertEquals(l.hint.toString(), g.bubble)
        g.input.right = false
        g.run(Game.RESPAWN + 0.1f)
        assertEquals(l.hint.toString(), g.bubble)
    }

    @Test
    fun theBluffSulkDoesNotCoverIt() {
        val (g, hint) = hinted(10)
        g.world!!.events.add(Event.Played(Card.COLLAPSE, true, null))
        g.run(Game.BLUFF_FLIP + 0.1f)
        assertEquals(hint, g.bubble)
    }

    /** A door two tiles right of the spawn, behind [traps]; restarted twice, then run into the door. */
    private fun atDoor(vararg traps: Trap): Game {
        val l = Level(T("x", "x"), T("Hi.", "Hi."), hint = LONG, traps = traps.toList()) { border(); floor(); put(6, 14, 'P'); put(8, 14, 'D') }
        val g = Game(Prog(), silent).apply { sandbox = l; startLevel(0) }
        g.restart(); g.restart()
        assertEquals(LONG.toString(), g.bubble)
        g.input.right = true
        var t = 0f
        while (g.bubble == LONG.toString() && t < 1.5f) { g.update(Bot.DT); t += Bot.DT }
        g.input.right = false
        return g
    }

    @Test
    fun aWinTakesTheBubble() {
        val g = atDoor()
        assertEquals(WorldState.WON, g.world?.state)
        assertNotEquals(LONG.toString(), g.bubble)
    }

    @Test
    fun aFakeWinLooksLikeAWinAndTheUnreadHintComesBack() {
        val g = atDoor(Trap(Trigger.AtDoor, listOf(Action.FakeWin(FakeEnd.CLEAR, null, Action.DoorTo(3, 14)))))
        assertTrue(g.world?.fake != null)
        assertTrue(g.bubble, (Game.FLAWLESS_WIN_LINES + Game.WIN_LINES).any { it.toString() == g.bubble })
        g.run(12f)
        assertEquals(null, g.world?.fake)
        g.restart()
        assertEquals(LONG.toString(), g.bubble)
    }

    @Test
    fun pauseHoldsItAndALevelChangeClearsIt() {
        val (g, hint) = hinted(10)
        g.pause()
        g.run(30f)
        g.confirm()
        assertEquals(hint, g.bubble)
        g.startLevel(10)
        assertNotEquals(hint, g.bubble)
        g.restart()
        // and the old hint leaves no hold behind
        g.trapSays()
        assertNotEquals(hint, g.bubble)
    }

    @Test
    fun aNewRoundClearsIt() {
        val l = Level(T("x", "x"), T("Hi.", "Hi."), hint = LONG, rematch = listOf(Round(T("Again.", "Nochmal.")))) {
            border(); floor(); put(6, 14, 'P'); put(8, 14, 'D')
        }
        val g = Game(Prog(), silent).apply { sandbox = l; startLevel(0) }
        g.restart(); g.restart()
        g.input.right = true
        var t = 0f
        while (g.round == 0 && t < 3f) { g.update(Bot.DT); t += Bot.DT }
        assertEquals(1, g.round)
        assertEquals(l.rematch[0].intro.toString(), g.bubble)
    }

    private companion object {
        val LONG = T("Try the ceiling, it is much friendlier than the floor. Honestly, much friendlier.", "Probier die Decke.")
    }
}
