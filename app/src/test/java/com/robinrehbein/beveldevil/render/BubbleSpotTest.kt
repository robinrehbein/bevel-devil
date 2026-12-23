package com.robinrehbein.beveldevil.render

import com.robinrehbein.beveldevil.game.Area
import com.robinrehbein.beveldevil.game.Audio
import com.robinrehbein.beveldevil.game.Game
import com.robinrehbein.beveldevil.game.Hit
import com.robinrehbein.beveldevil.game.Lang
import com.robinrehbein.beveldevil.game.Level
import com.robinrehbein.beveldevil.game.Levels
import com.robinrehbein.beveldevil.game.Sound
import com.robinrehbein.beveldevil.game.T
import com.robinrehbein.beveldevil.game.World
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Where the in-game bubble goes: large and clear of what matters, or else where it always was. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class BubbleSpotTest {
    private val silent = object : Audio { override fun play(sound: Sound) {} }

    private class Screen(val tag: String, val w: Int, val h: Int, val dp: Float)
    private val screens = listOf(
        Screen("20x9", 2400, 1080, 2.75f),
        Screen("19.5x9", 2340, 1080, 2.625f),
        Screen("20x9-720p", 1600, 720, 2f),
        Screen("16x9", 1920, 1080, 2.75f),
        Screen("4x3", 2048, 1536, 2f),
    )

    /** Left-handed, stick and the button sizes (tilt levels add their own buttons at the bottom). */
    private val controls: List<ControlLayout.() -> Unit> = listOf(
        {}, { mirror = true }, { stick = true }, { sizeScale = 1.25f }, { sizeScale = 0.8f; mirror = true; stick = true },
    )

    private fun layout(s: Screen, set: ControlLayout.() -> Unit = {}) = Layout().apply { controls.set(); update(s.w, s.h, s.dp) }

    @After
    fun english() { Lang.german = false }

    private fun Game.run(seconds: Float) { var t = 0f; while (t < seconds) { update(1f / 120f); t += 1f / 120f } }

    /** [level] restarted until its hint is in the bubble. */
    private fun hinted(index: Int, level: Level? = null): Game {
        val g = Game(MemoryProgress().apply { unlocked = Levels.all.size }, silent)
        g.sandbox = level
        g.startLevel(index)
        repeat(Game.HINT_DEATHS) { g.run(Game.REMATCH_FREEZE); g.quickRestart() }
        return g
    }

    private fun hud(ui: UiPainter, px: Pixels, g: Game, l: Layout) {
        px.resize(l.lw, l.lh)
        px.texts.clear()
        ui.hud(g, l)
    }

    private fun tiles(l: Layout, r: Hit) = Area((r.x - l.fx) / 8f, (r.y - l.fy) / 8f, (r.x + r.w - l.fx) / 8f, (r.y + r.h - l.fy) / 8f)
    private fun area(x0: Float, y0: Float, x1: Float, y1: Float, camX: Float) = Area(x0 - camX, y0, x1 - camX, y1)
    private fun door(w: World) = w.door.box.let { area(it.x, it.y, it.r, it.b, w.camX) }
    private fun player(w: World) = w.player.box.let { area(it.x, it.y, it.r, it.b, w.camX) }

    @Test
    fun everyCampaignHintKeepsClearOfTheDoorTheSpawnAndTheControls() {
        val px = Pixels(RuntimeEnvironment.getApplication())
        val over = HashMap<String, Int>()
        val covered = ArrayList<String>()
        var hints = 0
        var long = 0
        for (german in listOf(false, true)) {
            Lang.german = german
            for ((i, level) in Levels.all.withIndex()) {
                val hint = level.hint?.toString() ?: continue
                val g = hinted(i)
                val w = g.world!!
                assertEquals(hint, g.bubble)
                hints++
                if (hint.length > 60) long++
                for (s in screens) for ((c, set) in controls.withIndex()) {
                    val l = layout(s, set)
                    val ui = UiPainter(px)
                    hud(ui, px, g, l)
                    val r = ui.bubbleOverAt
                    val tag = "level $i ${if (german) "de" else "en"} ${s.tag} controls $c"
                    if (l.hud != HudMode.SIDE) assertNotNull(tag, r)
                    if (r == null) continue
                    if (c == 0) over.merge(s.tag, 1, Int::plus)
                    val controlsTop = (l.controls.y - l.controls.r) / l.sc
                    assertTrue("$tag: $r reaches the buttons at $controlsTop", r.y + r.h <= controlsTop)
                    assertTrue("$tag: $r off screen", r.x >= 0 && r.y >= 0 && r.x + r.w + 5 <= l.lw)
                    assertTrue("$tag: $r covers Mephi ${l.frame}", r.x + r.w + 4 <= l.frame.x)
                    val a = tiles(l, r)
                    if (a.overlap(door(w)) > 0.1f || a.overlap(player(w)) > 0.1f) covered += tag
                }
            }
        }
        println("$hints hints ($long long), over the playfield: $over; covering: ${covered.size} $covered")
        assertEquals("door or spawn covered", emptyList<String>(), covered)
        // most long hints find a place on a wide phone
        for (s in screens.take(3)) assertTrue("${s.tag}: ${over[s.tag]} of $long", (over[s.tag] ?: 0) >= long / 2)
    }

    @Test
    fun aShortLineStaysWhereItWas() {
        val px = Pixels(RuntimeEnvironment.getApplication())
        val g = Game(MemoryProgress(), silent).apply { startLevel(0) }
        for (s in screens) {
            val l = layout(s)
            val ui = UiPainter(px)
            hud(ui, px, g, l)
            val r = ui.bubbleOverAt
            if (l.hud == HudMode.SIDE) assertNull(s.tag, r)
            else {
                assertEquals(s.tag, l.bubble.y, r!!.y)
                assertTrue(s.tag, l.bubble.x - 5 - (r.x + r.w) in -1..1)
            }
        }
    }

    /** The door high up on the right, right where the bubble would otherwise lie. */
    private val doorUnderIt = Level(T("x", "x"), T("Hi.", "Hi."), hint = LONG) {
        border(); floor(); put(2, 14, 'P'); put(24, 4, 'D'); fill(22..27, 5..5)
    }

    @Test
    fun itMakesWayForTheDoorAndStaysPutWhileTypingAndPlaying() {
        val px = Pixels(RuntimeEnvironment.getApplication())
        for (s in screens) {
            val g = hinted(0, doorUnderIt)
            val l = layout(s)
            val ui = UiPainter(px)
            hud(ui, px, g, l)
            val at = ui.bubbleOverAt
            if (at != null) assertEquals(s.tag, 0f, tiles(l, at).overlap(door(g.world!!)), 0.1f)
            else assertEquals(s.tag, HudMode.SIDE, l.hud)
            g.input.right = true
            repeat(30) {
                g.run(0.1f)
                hud(ui, px, g, l)
                assertEquals(s.tag, at, ui.bubbleOverAt)
            }
        }
    }

    @Test
    fun itTurnsSeeThroughOverThePlayerWithoutMoving() {
        val px = Pixels(RuntimeEnvironment.getApplication())
        val l = layout(screens.first())
        val g = hinted(19)
        val ui = UiPainter(px)
        hud(ui, px, g, l)
        val at = ui.bubbleOverAt!!
        assertEquals(1f, ui.veil, 0f)
        val box = g.world!!.player.box
        box.x = (at.x + at.w / 2 - l.fx) / 8f
        box.y = (at.y + at.h / 2 - l.fy) / 8f
        repeat(30) { g.run(1f / 120f); box.y = (at.y + at.h / 2 - l.fy) / 8f; hud(ui, px, g, l) }
        assertTrue("${ui.veil}", ui.veil < 0.5f)
        assertEquals(at, ui.bubbleOverAt)
    }

    private companion object {
        val LONG = T(
            "The door is up there on the right, and Mephi would love to hide it behind his own words. He may not.",
            "Die Tür ist da oben rechts, und Mephi würde sie gern hinter seinen Worten verstecken. Er darf nicht.",
        )
    }
}
