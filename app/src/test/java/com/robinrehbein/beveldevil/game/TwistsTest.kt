package com.robinrehbein.beveldevil.game

import com.robinrehbein.beveldevil.game.Action.DoorTo
import com.robinrehbein.beveldevil.game.Action.FakeWin
import com.robinrehbein.beveldevil.game.Action.FrameCrack
import com.robinrehbein.beveldevil.game.Action.Flip
import com.robinrehbein.beveldevil.game.Action.Ghost
import com.robinrehbein.beveldevil.game.Action.Hide
import com.robinrehbein.beveldevil.game.Action.PauseTrap
import com.robinrehbein.beveldevil.game.Action.Play
import com.robinrehbein.beveldevil.game.Action.Roll
import com.robinrehbein.beveldevil.game.Action.Say
import com.robinrehbein.beveldevil.render.MemoryProgress
import com.robinrehbein.beveldevil.game.Trigger.After
import com.robinrehbein.beveldevil.game.Trigger.AtDoor
import com.robinrehbein.beveldevil.game.Trigger.PastX
import com.robinrehbein.beveldevil.game.Trigger.Resumed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tiny demo levels for the meta twists. Test-only: the real levels live in the World*Part* files. */
object TwistDemos {
    /** The door "ends the game": credits roll, then the last lines become the stairs to the real door. */
    val credits = Level(
        name = T("Roll Credits", "Abspann"),
        intro = T("Last level. Promise.", "Letztes Level. Versprochen."),
        legend = mapOf('c' to Glyph(spike = false, hidden = true)),
        traps = listOf(trap(AtDoor, FakeWin(FakeEnd.CREDITS, 'c', DoorTo(1, 8)))),
    ) {
        border(); floor()
        fill(1..13, 9..9, 'c')
        fill(15..19, 11..11, 'c')
        fill(22..26, 13..13, 'c')
        put(2, 14, 'P'); put(28, 14, 'D')
    }

    /** A fake clear screen; afterwards the floor is gone and the door went back to the start. */
    val clear = Level(
        name = T("Too Easy", "Zu einfach"),
        intro = T("Just walk. Honestly.", "Einfach laufen. Ehrlich."),
        traps = listOf(trap(AtDoor, FakeWin(FakeEnd.CLEAR, null, Hide('f'), DoorTo(3, 14)))),
    ) {
        border(); floor()
        fill(13..16, 15..17, 'f')
        put(8, 14, 'P'); put(28, 14, 'D')
    }

    /** The pause button dodges; pausing for real opens the wall, and takes the floor with it. */
    val pause = Level(
        name = T("Coffee Break", "Kaffeepause"),
        intro = T("You look tired. Take a break.", "Du wirkst müde. Mach mal Pause."),
        traps = listOf(
            trap(After(0.3f), PauseTrap(PauseTrick.DODGE)),
            trap(Resumed(), Hide('w'), Hide('a'), Say(T("Refreshed? The floor took a break too.", "Erholt? Der Boden macht jetzt auch Pause."))),
        ),
    ) {
        border(); floor()
        fill(22..22, 1..14, 'w')
        fill(12..14, 15..17, 'a')
        put(2, 14, 'P'); put(28, 14, 'D')
    }

    /** A piece of the golden frame breaks off the ceiling and crashes onto the path. */
    val crack = Level(
        name = T("Load-Bearing Frame", "Tragender Rahmen"),
        intro = T("Nice frame, isn't it?", "Schöner Rahmen, oder?"),
        traps = listOf(trap(PastX(4f), FrameCrack(16, 0, 19, 0, warn = 0.9f), Say(T("Crack.", "Knack.")))),
    ) {
        border(); floor()
        put(2, 14, 'P'); put(29, 14, 'D')
    }

    /** The picture turns upside down over a spike pit, then the CRT loses its vertical hold. */
    val flip = Level(
        name = T("Headstand", "Kopfstand"),
        intro = T("Hold your phone properly.", "Halt dein Handy mal richtig."),
        traps = listOf(
            trap(PastX(6f), Flip(3f)),
            trap(PastX(21f), Roll(1.2f)),
        ),
    ) {
        border(); floor()
        fill(13..14, 14..14, '^')
        put(2, 14, 'P'); put(29, 14, 'D')
    }

    /** Your last attempt walks again, one second behind you. */
    val ghost = Level(
        name = T("git blame", "git blame"),
        intro = T("Replaying your last attempt.", "Ich spiele deinen letzten Versuch ab."),
        traps = listOf(trap(After(0f), Ghost(1f))),
    ) {
        border(); floor()
        fill(15..16, 14..14, '^')
        put(2, 14, 'P'); put(29, 14, 'D')
    }

    val all = listOf(credits, clear, pause, crack, flip, ghost)
}

class TwistsTest {
    private class Prog : Progress {
        override var unlocked = 1
        override var sound = true
        override var stickScheme = false
        override var buttonSize = 1
        override var haptics = true
        override var leftHanded = false
        override var introSeen = true
        override var tiltSensor = true
        val best = HashMap<Int, Int>()
        override fun bestDeaths(level: Int): Int? = best[level]
        override fun saveBest(level: Int, deaths: Int) { best[level] = deaths }
        override fun cardFound(card: Card) = false
        override fun findCard(card: Card) {}
        override fun cardDeaths(card: Card) = 0
        override fun addCardDeath(card: Card) {}
    }

    private val silent = object : Audio { override fun play(sound: Sound) {} }
    private fun Game.tapOn(h: Hit) = tap(h.x + 1f, h.y + 1f)
    private fun Game.run(seconds: Float) { var t = 0f; while (t < seconds) { update(DT); t += DT } }
    private fun sandbox(level: Level, p: Progress = Prog()) = Game(p, silent).apply { sandbox = level; startLevel(0) }

    // ---------- demo levels, solved ----------

    @Test fun demosBuild() = TwistDemos.all.forEach { World(it) }

    @Test
    fun credits() = Bot(TwistDemos.credits).right(4f)
        .also { assertNotNull(it.world.fake) }
        .waitWhile { it.fake != null }
        .also { assertTrue(it.world.group('c').visible); assertEquals('c', it.world.creditPlatforms) }
        .waitWhile(2f) { !it.player.grounded }
        .leftTo(27.6f).leftJump(0.35f).landLeft()
        .leftTo(22.4f).leftJump(0.35f).landLeft()
        .leftTo(15.4f).leftJump(0.35f).landLeft()
        .left(3f)
        .expect(WorldState.WON)

    @Test
    fun creditLinesStopOnThePlatformRows() {
        val w = World(TwistDemos.credits)
        val lines = Twists.creditLines(w.pieces, 'c', w.cols)
        assertEquals(Twists.credits.size, lines.size)
        assertEquals(listOf(9.5f, 11.5f, 13.5f), lines.mapNotNull { it.stop })
        assertEquals(listOf(null, null, null, null), lines.take(4).map { it.stop })
        // the top platform spans tiles 1..13
        assertEquals(7.5f, lines[4].x, 0.01f)
        val len = Twists.creditsLength(lines, w.rows)
        lines.forEach { l -> assertEquals(l.stop ?: -1f, Twists.creditY(l, len, w.rows).coerceAtLeast(-1f), 0.01f) }
    }

    @Test
    fun fakeClear() = Bot(TwistDemos.clear).right(4f)
        .also { assertEquals(FakeEnd.CLEAR, it.world.fake?.end) }
        .waitWhile { it.fake != null }
        .waitWhile(2f) { !it.player.grounded || it.door.moving }
        .leftTo(18f).hopL(17.4f).left(4f)
        .expect(WorldState.WON)

    @Test
    fun fakeClearNaiveStaysOnTheFloorAndDies() = Bot(TwistDemos.clear).right(4f).waitWhile { it.fake != null }.left(4f).expect(WorldState.DEAD)

    @Test
    fun pause() = Bot(TwistDemos.pause).wait(0.5f)
        .tapPause().also { assertEquals(1, it.world.dodges); assertEquals(0, it.world.resumes) }
        .right(1f).expect(WorldState.PLAYING)

    @Test
    fun pauseSolved() = Bot(TwistDemos.pause).wait(0.5f).pauseResume().wait(0.1f)
        .also { assertFalse(it.world.group('w').visible) }
        .hopR(10.6f).right(4f)
        .expect(WorldState.WON)

    @Test
    fun wallHoldsWithoutAPause() = Bot(TwistDemos.pause).right(4f).also { assertTrue(it.world.player.box.cx < 22f) }.expect(WorldState.PLAYING)

    @Test
    fun crack() = Bot(TwistDemos.crack).rightTo(10f).wait(1.6f)
        .also { assertTrue(it.world.cracks.single().fell) }
        .hopR(14.4f).right(4f)
        .expect(WorldState.WON)

    @Test
    fun crackCrushesTheNaiveRun() = Bot(TwistDemos.crack).right(4f).expect(WorldState.DEAD)

    @Test
    fun flip() = Bot(TwistDemos.flip).rightTo(6.5f)
        .waitWhile(1f) { it.viewTurn() < 1f }
        // upside down: the right key walks left on the level, so the left key goes on to the door
        .leftKeyRightTo(11.4f).leftJump(0.35f).landLeft()
        .waitWhile(5f) { it.viewTurn() > 0f }
        .right(4f)
        .expect(WorldState.WON)

    @Test
    fun ghost() = Bot(TwistDemos.ghost).right(4f).also { it.expect(WorldState.DEAD) }
        .retry().rightTo(13.6f).rightJump(0.35f).right(4f)
        .expect(WorldState.WON)

    // ---------- fake win ----------

    @Test
    fun fakeWinUnlocksNothingAndCountsNothing() {
        val p = Prog()
        val g = sandbox(TwistDemos.credits, p)
        g.input.right = true
        while (g.world!!.fake == null && g.time < 5f) g.update(DT)
        g.input.right = false
        assertEquals(WorldState.PLAYING, g.world!!.state)
        g.run(Twists.FAKE_DELAY + 0.05f)
        assertTrue(g.fakeShown)
        assertEquals(Mood.SHOCK, g.mood)
        while (g.world!!.fake != null && g.time < 20f) g.update(DT)
        g.update(DT)
        assertFalse(g.fakeShown)
        assertEquals(Twists.nope.toString(), g.bubble)
        assertTrue(g.glitch > 0f)
        g.run(3f)
        assertEquals(Screen.PLAY, g.screen)
        assertEquals(WorldState.PLAYING, g.world!!.state)
        assertEquals(1, p.unlocked)
        assertTrue(p.best.isEmpty())
        assertEquals(0, g.deaths)
    }

    @Test
    fun theRealDoorStillWinsAfterAFake() {
        val p = Prog()
        val g = sandbox(TwistDemos.clear, p)
        val w = g.world!!
        g.input.right = true
        while (w.fake == null) g.update(DT)
        g.input.right = false
        while (w.fake != null) g.update(DT)
        g.run(1.5f)
        // put Bevel into the relocated door
        repeat(300) {
            if (w.state == WorldState.PLAYING) { w.player.box.x = w.door.box.cx - w.player.box.w / 2; w.player.box.y = w.door.box.b - w.player.box.h }
            g.update(DT)
        }
        assertEquals(Screen.CLEAR, g.screen)
        assertEquals(2, p.unlocked)
        assertEquals(0, p.best[0])
    }

    @Test
    fun undoAndUnfakeClearStaleGroundAndCoyote() {
        val undoLevel = Level(T("Undo", "Zurück"), T(".", "."), traps = listOf(trap(PastX(12f), Action.Undo(0.5f)))) {
            border(); floor(); put(2, 14, 'P'); put(29, 14, 'D')
        }
        val wu = World(undoLevel)
        // Jump into the air for 0.35s, then land and cross PastX(12f) to rewind back into mid-air
        wu.player.box.x = 9.5f
        wu.player.box.y = 10f
        wu.player.grounded = false
        repeat(10) { wu.step(DT, Controls()) }
        wu.player.box.x = 12.1f
        wu.player.box.y = 15f - wu.player.box.h
        wu.player.grounded = true
        wu.player.coyote = 0.1f
        wu.step(DT, Controls())
        assertFalse("undo into mid-air must clear grounded", wu.player.grounded)
        assertEquals(null, wu.player.ground)
        assertTrue("undo must clear coyote", wu.player.coyote <= 0f)

        val wf = World(TwistDemos.clear)
        while (wf.fake == null) wf.step(DT, Controls().apply { right = true })
        wf.player.ground = wf.pieces.first { it.solid }
        wf.player.coyote = 0.1f
        while (wf.fake != null) wf.step(DT, Controls())
        assertFalse(wf.player.grounded)
        assertEquals(null, wf.player.ground)
        assertEquals(0f, wf.player.coyote)
    }

    @Test
    fun revealEmitsSparksAndSwitchWorldDustAndDeathHitstopWork() {
        val sounds = ArrayList<Sound>()
        val spy = object : Audio { override fun play(sound: Sound) { sounds += sound } }
        val hiddenSpike = Glyph(spike = true, hidden = true)
        val hiddenBlock = Glyph(spike = false, hidden = true)
        val lvl = Level(
            T("Reveal", "Zeigen"),
            T(".", "."),
            legend = mapOf('X' to hiddenSpike, 'g' to hiddenBlock),
            start = listOf(Action.Show('X')), // ticks == 0: must stay silent
            traps = listOf(
                trap(Trigger.After(0.1f), Action.Show('g')),
                trap(Trigger.After(0.2f), Action.Show('g')), // already visible: no duplicate reveal
                trap(Trigger.After(0.35f), Action.Play(Card.SPIKE_SEED), Action.Show('X')),
            ),
        ) {
            border(); floor(); put(2, 14, 'P'); put(29, 14, 'D')
            put(10, 14, 'X'); put(12, 12, 'g')
        }
        val g = Game(Prog(), spy)
        g.sandbox = lvl
        g.startLevel(0)
        assertFalse("start Show at ticks==0 must not play SWITCH", Sound.SWITCH in sounds)
        assertTrue(g.particles.isEmpty())

        g.run(0.15f)
        assertTrue("mid-run Show must emit reveal sparks", g.particles.isNotEmpty())
        assertEquals(1, sounds.count { it == Sound.SWITCH })

        sounds.clear()
        g.particles.clear()
        g.run(0.1f)
        assertFalse("repeated Show on visible group must not emit SWITCH", Sound.SWITCH in sounds)
        assertTrue(g.particles.isEmpty())

        // World 2 dust uses cool steel-blue dust color instead of Hell sand 0xFFEADCCB
        val gW2 = Game(Prog().apply { unlocked = 192 }, spy)
        gW2.startLevel(Worlds.get(2).firstLevel)
        gW2.run(0.6f)
        gW2.particles.clear()
        gW2.input.jumpPressed = true; gW2.input.jump = true
        gW2.update(DT)
        val dustColors = gW2.particles.filter { it.dust }.map { it.color }
        assertTrue("expected jump dust particles in World 2", dustColors.isNotEmpty())
        assertFalse("World 2 dust must not use hardcoded Hell sand", 0xFFEADCCB.toInt() in dustColors)

        // Death hitstop defers burst() until DEATH_HITSTOP finishes, keeping white flash unobstructed
        gW2.particles.clear()
        val w2 = gW2.world!!
        w2.player.box.y = w2.rows + 6f
        var guard = 0
        while (w2.state != WorldState.DEAD && guard++ < 120) gW2.update(DT)
        assertEquals(WorldState.DEAD, w2.state)
        assertTrue("burst() must be deferred during death hitstop", gW2.particles.isEmpty())
        gW2.run(0.06f)
        assertTrue("burst() chunks must spawn once death hitstop completes", gW2.particles.isNotEmpty())
        val snapY = gW2.particles.map { it.y }
        gW2.run(0.08f)
        assertFalse("particles must move after hitstop ends", snapY == gW2.particles.map { it.y })

        // Dir.DOWN stalactite reveal emits downward sparks; Event.Switch suppresses reveal SWITCH SFX
        val downLevel = Level(
            T("Down", "Unten"),
            T(".", "."),
            legend = mapOf('V' to Glyph(spike = true, dir = Dir.DOWN, hidden = true), 'W' to Glyph(spike = true, hidden = true)),
            start = listOf(Action.Circuit('a', on = true), Action.Pad('1', at = 3 to 14, circuits = "a", mode = PadMode.TOGGLE)),
            traps = listOf(
                trap(Trigger.After(0.1f), Action.Show('V')),
                trap(Trigger.Pressed('1'), Action.Show('W')),
            ),
        ) {
            border(); floor(); put(2, 14, 'P'); put(29, 14, 'D')
            put(10, 2, 'V'); put(12, 14, 'W'); put(20, 10, 'a')
        }
        sounds.clear()
        val gd = Game(Prog(), spy)
        gd.sandbox = downLevel
        gd.startLevel(0)
        gd.run(0.05f) // let spawn landing settle
        gd.particles.clear()
        sounds.clear()
        gd.run(0.10f)
        val spikeSparks = gd.particles.filter { !it.dust }
        assertTrue("Dir.DOWN reveal sparks must jet downward", spikeSparks.isNotEmpty() && spikeSparks.all { it.vy > 0f })
        assertEquals(1, sounds.count { it == Sound.SWITCH })
    }

    @Test
    fun doorIsLockedWhileBevelIsSpatOut() {
        val w = World(Level(T("", ""), T("", ""), traps = listOf(trap(AtDoor, FakeWin()))) { border(); floor(); put(2, 14, 'P'); put(5, 14, 'D') })
        val c = Controls().apply { right = true }
        while (w.fake == null) w.step(DT, c)
        c.right = false
        while (w.fake != null) w.step(DT, c)
        repeat((Twists.DOOR_LOCK * Twists.HZ).toInt() - 2) { w.step(DT, c); assertEquals(WorldState.PLAYING, w.state) }
    }

    // ---------- pause traps ----------

    private fun trickLevel(trick: PauseTrick) = Level(T("", ""), T("", ""), traps = listOf(trap(After(0f), PauseTrap(trick)))) {
        border(); floor(); put(2, 14, 'P'); put(29, 14, 'D')
    }

    @Test
    fun everyPauseTrickLeavesARealPause() {
        for (trick in PauseTrick.entries) {
            val g = sandbox(trickLevel(trick))
            g.run(0.2f)
            assertEquals(trick, g.world!!.pauseTrick)
            // the back button always pauses, and a tap beside the buttons always resumes
            assertTrue(g.back()); assertEquals("$trick", Screen.PAUSE, g.screen)
            g.tap(20f, 130f); assertEquals("$trick", Screen.PLAY, g.screen)
            // the app going to the background pauses too
            g.pause(); assertEquals("$trick", Screen.PAUSE, g.screen)
            g.tap(20f, 130f); assertEquals(Screen.PLAY, g.screen)
            assertEquals(WorldState.PLAYING, g.world!!.state)
            assertEquals(2, g.world!!.resumes)
        }
    }

    @Test
    fun dodgingPauseGivesUpAfterThreeTaps() {
        val g = sandbox(trickLevel(PauseTrick.DODGE))
        g.run(0.2f)
        repeat(Twists.DODGES) {
            g.tapOn(Ui.hudPause); assertEquals(Screen.PLAY, g.screen)
            // taps while it is away don't count
            g.tapOn(Ui.hudPause); assertEquals(Screen.PLAY, g.screen)
            g.run(Twists.DODGE_TIME + 0.05f)
        }
        assertEquals(Twists.DODGES, g.world!!.dodges)
        g.tapOn(Ui.hudPause); assertEquals(Screen.PAUSE, g.screen)
    }

    @Test
    fun spikyPauseKillsButBackStillPauses() {
        val g = sandbox(trickLevel(PauseTrick.SPIKE))
        g.run(0.2f)
        g.tapOn(Ui.hudPause)
        assertEquals(Screen.PLAY, g.screen)
        g.run(0.05f)
        assertEquals(WorldState.DEAD, g.world!!.state)
        assertEquals(1, g.deaths)
        g.run(1.2f)
        assertEquals(WorldState.PLAYING, g.world!!.state)
        // a new attempt starts honest until the trap fires again, and back works regardless
        g.back(); assertEquals(Screen.PAUSE, g.screen)
    }

    @Test
    fun swappedPauseButtonsFollowTheirLabels() {
        val g = sandbox(trickLevel(PauseTrick.SWAP))
        g.run(0.2f)
        g.tapOn(Ui.hudPause); assertEquals(Screen.PAUSE, g.screen)
        assertTrue(g.pauseSwapped)
        // RESUME now sits where LEVELS was
        g.tapOn(Ui.pauseLevels); assertEquals(Screen.PLAY, g.screen)
        g.tapOn(Ui.hudPause); g.tapOn(Ui.pauseResume); assertEquals(Screen.SELECT, g.screen)
    }

    @Test
    fun restartFromPauseIsAnInstantCountedRetry() {
        val g = sandbox(Level(T("", ""), T("", ""), traps = listOf(trap(After(0.3f), Hide('w')))) {
            border(); floor(); put(2, 14, 'P'); put(29, 14, 'D'); put(10, 13, 'w')
        })
        g.input.right = true
        g.run(0.6f)
        g.input.right = false
        val old = g.world!!
        assertFalse(old.group('w').visible)
        assertTrue(old.player.box.cx > 4f)
        g.tapOn(Ui.hudPause); assertEquals(Screen.PAUSE, g.screen)
        g.tapOn(Ui.pauseRestart)
        assertEquals(Screen.PLAY, g.screen)
        assertEquals(1, g.deaths)
        assertNotSame(old, g.world)
        assertEquals(WorldState.PLAYING, g.world!!.state)
        assertTrue(g.world!!.group('w').visible)
        assertTrue(g.world!!.player.box.cx < 3f)
        assertEquals(0, g.world!!.resumes)
        // no death animation delay: Bevel moves right away
        g.input.right = true; g.run(0.2f)
        assertTrue(g.world!!.player.box.cx > 2.5f)
        g.input.right = false
        g.tapOn(Ui.hudPause); g.tapOn(Ui.pauseRestart)
        assertEquals(2, g.deaths)
    }

    @Test
    fun restartFromEveryPauseTrapPauseJustRestarts() {
        for (trick in PauseTrick.entries) {
            val lvl = Level(T("", ""), T("", ""), traps = listOf(trap(After(0f), PauseTrap(trick)), trap(Resumed(), Hide('w')))) {
                border(); floor(); put(2, 14, 'P'); put(29, 14, 'D'); put(10, 13, 'w')
            }
            val g = sandbox(lvl)
            g.run(0.2f)
            g.back(); assertEquals("$trick", Screen.PAUSE, g.screen)
            g.tapOn(Ui.pauseRestart)
            assertEquals("$trick", Screen.PLAY, g.screen)
            assertEquals("$trick", 1, g.deaths)
            assertEquals("$trick", 0, g.world!!.resumes)
            g.run(0.2f)
            assertTrue("$trick", g.world!!.group('w').visible)
            assertEquals("$trick", trick, g.world!!.pauseTrick)
        }
    }

    @Test
    fun resumingFiresResumedTraps() {
        val g = sandbox(TwistDemos.pause)
        g.run(0.5f)
        assertTrue(g.world!!.group('w').visible)
        g.back(); g.run(0.3f); g.tap(20f, 130f); g.run(0.05f)
        assertFalse(g.world!!.group('w').visible)
        assertFalse(g.world!!.group('a').visible)
    }

    // ---------- camera ----------

    @Test
    fun flipTurnsBackAndControlsFollowTheScreen() {
        val w = World(TwistDemos.flip)
        val c = Controls().apply { right = true }
        while (w.player.box.cx < 6.2f) w.step(DT, c)
        c.right = false
        repeat((Twists.TURN * Twists.HZ).toInt() + 2) { w.step(DT, c) }
        assertEquals(1f, w.viewTurn(), 0f)
        // pressing right walks left on the level: right on the upside-down screen
        val x = w.player.box.cx
        c.right = true
        repeat(30) { w.step(DT, c) }
        assertTrue(w.player.box.cx < x)
        c.right = false
        repeat(((3f + Twists.TURN) * Twists.HZ).toInt()) { w.step(DT, c) }
        assertEquals(0f, w.viewTurn(), 0f)
        val y = w.player.box.cx
        c.right = true
        repeat(30) { w.step(DT, c) }
        assertTrue(w.player.box.cx > y)
    }

    @Test
    fun rollRestores() {
        val w = World(TwistDemos.flip)
        val c = Controls()
        repeat(10) { w.step(DT, c) }
        assertEquals(0f, w.viewRoll(), 0f)
        val lvl = Level(T("", ""), T("", ""), traps = listOf(trap(After(0f), Roll(1f, 2)))) { border(); floor(); put(2, 14, 'P'); put(29, 14, 'D') }
        val r = World(lvl)
        var moved = false
        repeat(Twists.HZ) { r.step(DT, c); if (r.viewRoll() > 0.1f) moved = true }
        assertTrue(moved)
        repeat(3) { r.step(DT, c) }
        assertEquals(0f, r.viewRoll(), 0f)
    }

    @Test
    fun crackedFrameIsPlainFrameUntilItBreaks() {
        val w = World(TwistDemos.crack)
        val g = w.groups.values.single()
        assertEquals(4, g.pieces.size)
        assertTrue(g.pieces.all { it.hy == 0f && it.hx in 16f..19f && !it.spike })
        assertTrue(g.visible)
    }

    // ---------- ghost ----------

    @Test
    fun ghostReplaysTheLastAttemptExactly() {
        val first = Bot(TwistDemos.ghost).right(0.6f).left(0.3f).rightJump(0.3f).right(4f)
        first.expect(WorldState.DEAD)
        val trail = first.world.trail
        assertTrue(trail.size > 100)
        val w = World(TwistDemos.ghost, trail)
        val c = Controls().apply { right = true }
        var seen = 0
        while (w.state == WorldState.PLAYING && w.time < 6f) {
            w.step(DT, c)
            if (w.player.box.cx > 12f) c.jumpPressed = true.also { c.jump = true }
            val i = w.ghostFrame
            if (i < 0) continue
            assertEquals(trail.x(i), w.ghost!!.x, 0f)
            assertEquals(trail.y(i), w.ghost!!.y, 0f)
            seen++
        }
        // the ghost starts one second in
        assertTrue(seen > 50)
        // and the first frame it showed was the old spawn
        val again = World(TwistDemos.ghost, trail)
        while (again.ghost == null) again.step(DT, Controls())
        assertEquals(Twists.HZ + 1, again.ticks)
        assertEquals(trail.x(0), again.ghost!!.x, 0f)
    }

    @Test
    fun ghostKillsOnContact() {
        val b = Bot(TwistDemos.ghost).wait(3f).retry()
        // the last attempt idled at the spawn: its ghost appears right on top of Bevel
        b.wait(0.9f).expect(WorldState.PLAYING)
        b.wait(0.3f).expect(WorldState.DEAD)
    }

    @Test
    fun noGhostOnTheFirstAttemptOrWithoutTheAction() {
        assertNull(Bot(TwistDemos.ghost).wait(2f).world.ghost)
        val w = World(TwistDemos.crack)
        repeat(100) { w.step(DT, Controls()) }
        assertEquals(0, w.trail.size)
    }

    @Test
    fun gameHandsTheTrailToTheNextAttempt() {
        val g = sandbox(TwistDemos.ghost)
        g.run(1.5f)
        val old = g.world!!.trail
        g.input.right = true
        while (g.world!!.state != WorldState.DEAD) g.update(DT)
        g.input.right = false
        val dead = g.world
        while (g.world === dead) g.update(DT)
        g.run(1.05f)
        assertNotNull(g.world!!.ghost)
        assertTrue(old.size > 0)
    }

    @Test
    fun fakeWinThenSayBeatsNopeAndResetsClearNewBestAndPulsesWin() {
        val punchline = T("Custom punchline.", "Eigene Pointe.")
        val withSay = Level(
            name = T("Custom Fake", "Eigener Fake"),
            intro = T("Go.", "Los."),
            traps = listOf(trap(AtDoor, FakeWin(FakeEnd.CLEAR, null, Say(punchline)))),
        ) {
            border(); floor()
            put(26, 14, 'P'); put(28, 14, 'D')
        }
        val g1 = sandbox(withSay)
        g1.input.right = true
        var ticks = 0
        while (g1.world!!.fake == null && ticks++ < 180) g1.update(DT)
        g1.input.right = false
        assertNotNull(g1.world!!.fake)
        assertEquals(Haptic.WIN, g1.haptic)
        while (g1.world!!.fake != null) g1.update(DT)
        assertEquals(punchline.toString(), g1.bubble)

        // Without Action.Say in FakeWin.then, Event.Unfaked speaks Twists.nope
        val g2 = sandbox(TwistDemos.clear)
        g2.input.right = true
        ticks = 0
        while (g2.world!!.fake == null && ticks++ < 360) g2.update(DT)
        g2.input.right = false
        assertNotNull(g2.world!!.fake)
        while (g2.world!!.fake != null) g2.update(DT)
        assertEquals(Twists.nope.toString(), g2.bubble)

        // Clearing a level faster than its prior best sets clearNewBest, and starting another level resets it to false
        val prog = Prog().apply { unlocked = 2; best[0] = 5 }
        val g3 = sandbox(TwistDemos.clear, prog)
        val winLevel = Level(name = T("Real Win", "Echter Sieg"), intro = T("Win.", "Sieg.")) {
            border(); floor()
            put(26, 14, 'P'); put(28, 14, 'D')
        }
        g3.sandbox = winLevel
        g3.startLevel(0)
        g3.input.right = true
        ticks = 0
        while (g3.screen != Screen.CLEAR && ticks++ < 240) g3.update(DT)
        g3.input.right = false
        assertEquals(Screen.CLEAR, g3.screen)
        assertTrue(g3.clearNewBest)
        g3.startLevel(0)
        assertFalse(g3.clearNewBest)
    }

    @Test
    fun firewallLaserZapsOnIgnitionAndCrumbleColorsMatchWorld() {
        val played = ArrayList<Sound>()
        val recAudio = object : Audio { override fun play(sound: Sound) { played += sound } }
        val prog = Prog().apply { unlocked = Levels.all.size }

        // Start-lit laser (delay = 0f): must NOT emit Sound.ZAP on room entry
        val startLit = Level(
            name = T("Lit Start", "Sofort an"),
            intro = T(".", "."),
            start = listOf(Action.Laser('L', 20 to 1, 20 to 8, on = 2f, off = 2f, delay = 0f)),
        ) {
            border(); floor()
            put(3, 14, 'P'); put(28, 14, 'D')
        }
        val gLit = Game(prog, recAudio).apply { sandbox = startLit; startLevel(48) }
        repeat(10) { gLit.update(DT) }
        assertFalse("start-lit laser must not zap on entry", Sound.ZAP in played)

        // Delayed laser (delay = 0.25f): ignites after tick 1 and emits Sound.ZAP
        played.clear()
        val delayed = Level(
            name = T("Delayed Zap", "Verzögert"),
            intro = T(".", "."),
            start = listOf(Action.Laser('L', 20 to 1, 20 to 8, on = 1f, off = 1f, delay = 0.25f)),
        ) {
            border(); floor()
            put(3, 14, 'P'); put(28, 14, 'D')
        }
        val gZap = Game(prog, recAudio).apply { sandbox = delayed; startLevel(48) }
        repeat(40) { gZap.update(DT) }
        assertTrue("expected Sound.ZAP when delayed laser ignites", Sound.ZAP in played)

        // Offscreen laser in room 1 must NOT zap while player is in room 0
        played.clear()
        val offscreen = Level(
            name = T("Offscreen Beam", "Fernstrahl"),
            intro = T(".", "."),
            rooms = 2,
            start = listOf(Action.Laser('L', roomX(1, 10) to 1, roomX(1, 10) to 8, on = 1f, off = 1f, delay = 0.2f)),
        ) {
            border(); floor()
            room(0) { put(3, 14, 'P') }
            room(1) { put(28, 14, 'D') }
        }
        val gOff = Game(prog, recAudio).apply { sandbox = offscreen; startLevel(48) }
        repeat(40) { gOff.update(DT) }
        assertFalse("offscreen room 1 laser must not zap in room 0", Sound.ZAP in played)

        // Laser igniting while DEAD must NOT zap
        played.clear()
        val deadBeam = Level(
            name = T("Dead Beam", "Totstrahl"),
            intro = T(".", "."),
            start = listOf(Action.Laser('L', 20 to 1, 20 to 8, on = 1f, off = 1f, delay = 0.3f)),
        ) {
            border(); floor()
            put(3, 14, 'P'); put(4, 14, '^'); put(28, 14, 'D')
        }
        val gDead = Game(prog, recAudio).apply { sandbox = deadBeam; startLevel(48) }
        gDead.input.right = true
        repeat(35) { gDead.update(DT) }
        assertFalse("laser must not zap during death animation", Sound.ZAP in played)

        // Dynamic trap laser with delay = 0f DOES zap immediately on ignition
        played.clear()
        val dynBeam = Level(
            name = T("Dyn Beam", "Dynamisch"),
            intro = T(".", "."),
            traps = listOf(trap(After(0.15f), Action.Laser('L', 20 to 1, 20 to 8, on = 1f, off = 1f, delay = 0f))),
        ) {
            border(); floor()
            put(3, 14, 'P'); put(28, 14, 'D')
        }
        val gDyn = Game(prog, recAudio).apply { sandbox = dynBeam; startLevel(48) }
        repeat(20) { gDyn.update(DT) }
        assertTrue("dynamic delay=0 laser must zap when spawned", Sound.ZAP in played)

        // releaseInput() sets inputReset so GameView cancels lit touch buttons across transitions
        gDyn.inputReset = false
        gDyn.startLevel(48)
        assertTrue("startLevel should signal inputReset", gDyn.inputReset)

        // Interstitial callback is a no-op if player left Screen.CLEAR via back() before callback fired
        var doneCb: (() -> Unit)? = null
        val fakeAds = object : Monetization {
            override fun showInterstitial(closed: () -> Unit): Boolean { doneCb = closed; return true }
        }
        val gAd = Game(Prog().apply { unlocked = 10 }, silent, fakeAds)
        val winEasy = Level(name = T("Win", "Sieg"), intro = T(".", ".")) {
            border(); floor(); put(26, 14, 'P'); put(28, 14, 'D')
        }
        // Trigger interstitial due on level >= 6 after 3 clears and > 2 min elapsed
        gAd.sandbox = winEasy
        for (i in 0 until 3) {
            gAd.startLevel(7 + i)
            gAd.input.right = true
            var t = 0
            while (gAd.screen != Screen.CLEAR && t++ < 240) gAd.update(DT)
            gAd.input.right = false
            if (i < 2) { gAd.update(2f); gAd.tapOn(Ui.clearNext) }
        }
        assertEquals(Screen.CLEAR, gAd.screen)
        gAd.update(130f)
        gAd.tapOn(Ui.clearNext)
        assertNotNull("expected interstitial to trigger on 3rd clear", doneCb)
        gAd.back()
        assertEquals(Screen.SELECT, gAd.screen)
        doneCb!!()
        gAd.update(DT)
        assertEquals("stale interstitial callback must not yank off SELECT", Screen.SELECT, gAd.screen)

        // Crumble debris colors differ across World 1 (gold), World 2 (steel), and World 4 Ring Zero (champagne)
        val crumbleLevel = Level(
            name = T("Crumble Palette", "Trümmer"),
            intro = T(".", "."),
            traps = listOf(trap(After(0.05f), Hide('a'))),
        ) {
            border(); floor()
            fill(12..14, 8..8, 'a')
            put(3, 14, 'P'); put(28, 14, 'D')
        }
        fun crumbleColors(idx: Int): Set<Int> {
            val g = Game(prog, silent).apply { sandbox = crumbleLevel; startLevel(idx) }
            repeat(8) { g.update(DT) }
            return g.particles.filter { !it.dust }.map { it.color }.toSet()
        }
        val w1 = crumbleColors(0)
        val w2 = crumbleColors(48)
        val w4z = crumbleColors(176)
        assertTrue(w1.isNotEmpty() && w2.isNotEmpty() && w4z.isNotEmpty())
        assertTrue("W1 and W2 crumble palettes should differ", w1 != w2)
        assertTrue("W2 and W4 Ring Zero crumble palettes should differ", w2 != w4z)
        assertTrue("W1 and W4 Ring Zero crumble palettes should differ", w1 != w4z)
    }

    @Test
    fun pauseFreezesCardsBubblesAndFxAndDeduplicatesUnfakedCardSfx() {
        val played = ArrayList<Sound>()
        val recorder = object : Audio { override fun play(sound: Sound) { played += sound } }
        val fakeWinLevel = Level(
            name = T("FakeWin Dedup", "Dedup"),
            intro = T(".", "."),
            traps = listOf(
                trap(After(0.05f), Play(Card.COLLAPSE), Say(T("Wait!", "Warte!"))),
                trap(AtDoor, FakeWin(FakeEnd.CLEAR, null, Play(Card.DEVIL_SAW), DoorTo(4, 14, 40f))),
            ),
        ) {
            border(); floor(); put(3, 14, 'P'); put(28, 14, 'D')
        }
        val g = Game(MemoryProgress().apply { introSeen = true }, recorder).apply {
            sandbox = fakeWinLevel
            startLevel(0)
        }
        repeat(6) { g.update(DT) }
        assertNotNull("card should be visible", g.card)
        assertNotNull("bubble should be visible", g.bubble)
        g.pause()
        assertEquals(Screen.PAUSE, g.screen)
        val cAge = g.cardAge
        val bAge = g.bubbleAge
        val shake0 = g.shake
        val p0 = g.particles.map { it.x to it.y }
        repeat(60) { g.update(DT) }
        assertEquals("cardAge must freeze while paused", cAge, g.cardAge, 0f)
        assertEquals("bubbleAge must freeze while paused", bAge, g.bubbleAge, 0f)
        assertEquals("shake must freeze while paused", shake0, g.shake, 0f)
        assertEquals("particles must freeze while paused", p0, g.particles.map { it.x to it.y })

        // Resume and trigger FakeWin whose .then includes Action.Play: Sound.CARD must fire only once on Unfaked
        val fakeOnly = Level(
            name = T("FakeOnly", "Fake"),
            intro = T(".", "."),
            traps = listOf(
                trap(AtDoor, FakeWin(FakeEnd.CLEAR, null, Play(Card.DEVIL_SAW), DoorTo(4, 14, 40f))),
            ),
        ) {
            border(); floor(); put(24, 14, 'P'); put(26, 14, 'D')
        }
        played.clear()
        val g2 = Game(MemoryProgress().apply { introSeen = true }, recorder).apply {
            sandbox = fakeOnly
            startLevel(0)
            input.right = true
        }
        g2.run(4.5f)
        assertNull("FakeWin should have unfaked within 4.5s", g2.world?.fake)
        assertEquals("Unfaked + Play must play Sound.CARD once", 1, played.count { it == Sound.CARD })
    }

    @Test
    fun allCampaignPathSawsHaveValidPathsAndTrapsHaveAtMostOneCard() {
        val problems = ArrayList<String>()
        fun checkActions(tag: String, actions: List<Action>) {
            val cards = actions.count { it is Action.Play || it is Action.Bluff }
            if (cards > 1) problems += "$tag has $cards Play/Bluff actions"
            for (a in actions) {
                if (a is Action.PathSaw) {
                    if (a.points.size < 2) problems += "$tag PathSaw has only ${a.points.size} waypoint(s): ${a.points}"
                    if (a.points.none { it.second in 0f..17.5f }) problems += "$tag PathSaw has no in-bounds waypoint: ${a.points}"
                }
                if (a is Action.FakeWin) checkActions("$tag.then", a.then)
            }
        }
        Levels.all.forEachIndexed { li, lvl ->
            val label = Worlds.label(li)
            lvl.rounds.forEachIndexed { ri, r ->
                checkActions("$label r${ri + 1} start", r.start)
                r.traps.forEachIndexed { ti, t -> checkActions("$label r${ri + 1} trap#$ti", t.actions) }
            }
        }
        assertTrue("Campaign PathSaw/Card violations:\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun fakeWinFreezesTrailGhostStartAndPushPlayer() {
        val lvl = Level(
            name = T("FakeFreeze", "Freeze"),
            intro = T(".", "."),
            traps = listOf(
                trap(After(0f), Action.Move('m', 0f, 10f, 12f)),
                trap(AtDoor, FakeWin(FakeEnd.CLEAR, null, DoorTo(4, 14, 40f))),
            ),
        ) {
            border(); floor()
            fill(25..27, 6..6, 'm')
            put(24, 14, 'P'); put(26, 14, 'D')
        }
        val prevTrail = Trail().apply { repeat(20) { add(24f, 14f) } }
        val w = World(lvl, past = prevTrail)
        val c = Controls().apply { right = true }
        var entered = false
        repeat(60) {
            w.step(DT, c)
            if (w.fake != null) { entered = true; return@repeat }
        }
        assertTrue("expected FakeWin to trigger", entered)
        val trailBefore = w.trail.size
        val ghostStartField = World::class.java.getDeclaredField("ghostStart").apply { isAccessible = true }
        val gsBefore = ghostStartField.getInt(w)
        assertEquals(Int.MAX_VALUE, gsBefore)
        // Step through moving crusher + FakeWin ticks: trail stays frozen, ghostStart never overflows, player stays alive
        repeat(90) { w.step(DT, c) }
        assertEquals("trail must not record while fake != null", trailBefore, w.trail.size)
        assertEquals("ghostStart must not overflow Int.MAX_VALUE", Int.MAX_VALUE, ghostStartField.getInt(w))
        assertEquals("pushPlayer must not crush player during FakeWin", WorldState.PLAYING, w.state)

        // When ghostStart is active (< Int.MAX_VALUE), it increments while fake != null so the ghost pauses too
        ghostStartField.setInt(w, 10)
        w.step(DT, c)
        assertEquals(11, ghostStartField.getInt(w))
    }

    @Test
    fun ringZeroDoesNotSoftlockPlayerAgainstLeftWallInHeadwind() {
        val w = World(World4Part3.levels[0])
        val idle = Controls()
        repeat((1.0f / DT).toInt()) { w.step(DT, idle) }
        val runRight = Controls().apply { right = true }
        repeat((1.2f / DT).toInt()) { w.step(DT, runRight) }
        assertTrue("Bevel should escape left wall against headwind (got cx=${w.player.box.cx})", w.player.box.cx > 5.0f)
    }

    @Test
    fun unfakePreservesLongerDoorLockAndEmitsThenCardArea() {
        val lvl = Level(
            name = T("UnfakeMeta", "UnfakeMeta"),
            intro = T(".", "."),
            traps = listOf(
                trap(AtDoor, FakeWin(FakeEnd.CLEAR, null, Hide('f'), Play(Card.COLLAPSE))),
            ),
        ) {
            border(); floor()
            fill(12..14, 15..17, 'f')
            put(24, 14, 'P'); put(26, 14, 'D')
        }
        val w = World(lvl)
        val c = Controls().apply { right = true }
        repeat(60) {
            w.step(DT, c)
            if (w.fake != null) return@repeat
        }
        assertNotNull("expected FakeWin to trigger", w.fake)
        val doorLockField = World::class.java.getDeclaredField("doorLock").apply { isAccessible = true }
        val farLock = w.time + 10f
        doorLockField.setFloat(w, farLock)
        var cardArea: Area? = null
        repeat(480) {
            w.step(DT, idleControls())
            w.events.filterIsInstance<Event.Played>().firstOrNull()?.let { cardArea = it.area }
            w.events.clear()
            if (w.fake == null) return@repeat
        }
        assertNull("expected FakeWin to unfake", w.fake)
        assertNotNull("FakeWin.then card must carry footprint area", cardArea)
        assertTrue("area should cover hidden floor x=12..15", cardArea!!.x0 <= 12f && cardArea!!.x1 >= 15f)
        assertTrue("unfake must not shorten an existing doorLock", doorLockField.getFloat(w) >= farLock - 0.01f)
    }

    private fun idleControls() = Controls()

    @Test
    fun hiddenBonkBlockOnlyTriggersFromUndersideAndPortalSkipsBlockedExit() {
        val bonkLvl = Level(
            name = T("BonkSide", "BonkSide"),
            intro = T(".", "."),
            legend = mapOf('g' to Glyph(spike = false, hidden = true, bonk = true)),
        ) {
            border(); floor()
            put(10, 12, 'g')
            put(2, 14, 'P'); put(28, 14, 'D')
        }
        val bw = World(bonkLvl)
        // Starting inside the hidden block rising upward must NOT bonk it
        bw.player.box.x = 10.1f; bw.player.box.y = 12.1f; bw.player.vy = -8f
        bw.step(DT, idleControls())
        assertFalse("rising from inside hidden block must not trigger bonk", bw.group('g').visible)
        // Jumping cleanly from underneath triggers bonk and reveals the block
        bw.player.box.x = 10.1f; bw.player.box.y = 13.05f; bw.player.vy = -14f
        var bonked = false
        repeat(20) {
            bw.step(DT, idleControls())
            if (Event.Bonk in bw.events) bonked = true
            bw.events.clear()
        }
        assertTrue("jumping from underneath must reveal hidden bonk block", bw.group('g').visible && bonked)

        val portalLvl = Level(
            name = T("BlockedPortal", "BlockedPortal"),
            intro = T(".", "."),
            start = listOf(Action.Portal('p', from = 5 to 14, to = 12 to 14, twoWay = false)),
        ) {
            border(); floor()
            put(12, 13, 'b')
            put(3, 14, 'P'); put(28, 14, 'D')
        }
        val pw = World(portalLvl)
        pw.group('b').let { g -> g.oy = 1f; g.pieces.forEach { it.sync() } }
        val right = Controls().apply { right = true }
        repeat(40) { pw.step(DT, right) }
        assertTrue("portal must not teleport player into a solid block (cx=${pw.player.box.cx})", pw.player.box.cx < 10f)
    }

    @Test
    fun adShowingBlocksInputsAndFakeWinAndRematchBlockQuickRestartAndPause() {
        var rewardCb: ((Boolean) -> Unit)? = null
        val ads = object : Monetization {
            override val adsRemoved = false
            override val canPurchase = false
            override val privacyOptionsRequired = false
            override fun rewardedReady() = true
            override fun showInterstitial(closed: () -> Unit) = false
            override fun showRewarded(closed: (earned: Boolean) -> Unit): Boolean {
                rewardCb = closed
                return true
            }
            override fun purchaseRemoveAds() {}
            override fun showPrivacyOptions() {}
        }
        val g = Game(MemoryProgress().apply { introSeen = true; unlocked = Levels.all.size }, silent, ads)
        g.startEndless(seed = 42L)
        val runBefore = g.endless!!
        EndlessRun::class.java.getDeclaredField("lives").apply { isAccessible = true }.setInt(runBefore, 0)
        Game::class.java.getDeclaredField("screen").apply { isAccessible = true }.set(g, Screen.ENDLESS_OVER)

        // First confirm starts rewarded ad; second confirm, AGAIN tap, and back must all be ignored while adShowing
        g.confirm()
        assertNotNull("expected rewarded ad to launch", rewardCb)
        g.confirm()
        assertSame("double confirm must not reset Endless run", runBefore, g.endless)
        assertEquals(Screen.ENDLESS_OVER, g.screen)
        g.tap(Ui.endlessAgain.x + 2f, Ui.endlessAgain.y + 2f)
        assertSame("AGAIN tap must be ignored while adShowing", runBefore, g.endless)
        assertTrue("back must be consumed while adShowing", g.back())
        assertEquals(Screen.ENDLESS_OVER, g.screen)
        rewardCb!!.invoke(true)
        g.update(DT)
        assertSame("earned continue must resume original run", runBefore, g.endless)
        assertEquals(Screen.PLAY, g.screen)

        // FakeWin (even before fakeShown) blocks quickRestart, pause tap, and back
        val fakeLvl = Level(
            name = T("FakeGuard", "FakeGuard"),
            intro = T(".", "."),
            traps = listOf(trap(AtDoor, FakeWin(FakeEnd.CLEAR, null, DoorTo(4, 14, 40f)))),
        ) {
            border(); floor()
            put(24, 14, 'P'); put(26, 14, 'D')
        }
        g.sandbox = fakeLvl
        g.startLevel(0)
        g.input.right = true
        repeat(60) {
            g.update(DT)
            if (g.world?.fake != null) return@repeat
        }
        val fakeWorld = g.world!!
        assertNotNull("expected FakeWin to trigger", fakeWorld.fake)
        assertFalse("test should check pre-fakeShown FakeWin window", g.fakeShown)
        g.quickRestart()
        assertSame("quickRestart must be ignored during FakeWin", fakeWorld, g.world)
        g.tap(Ui.hudPause.x + 1f, Ui.hudPause.y + 1f)
        assertEquals("pause tap must be ignored during FakeWin", Screen.PLAY, g.screen)
        g.back()
        assertEquals("back must not open PAUSE during FakeWin", Screen.PLAY, g.screen)

        // Rematch freeze blocks quickRestart without charging a death or replacing world
        g.sandbox = null
        g.startLevel(0)
        val playWorld = g.world!!
        Game::class.java.getDeclaredField("rematchAge").apply { isAccessible = true }.setFloat(g, 0.1f)
        g.quickRestart()
        assertSame("quickRestart must be ignored during rematch freeze", playWorld, g.world)
        assertEquals(0, g.deaths)
    }

    private fun assertSame(msg: String, expected: Any?, actual: Any?) = org.junit.Assert.assertSame(msg, expected, actual)

    private companion object {
        const val DT = Bot.DT
    }
}
