package com.robinrehbein.beveldevil.render

import android.graphics.Bitmap
import android.graphics.Canvas
import com.robinrehbein.beveldevil.game.Audio
import com.robinrehbein.beveldevil.game.Game
import com.robinrehbein.beveldevil.game.Intro
import com.robinrehbein.beveldevil.game.Levels
import com.robinrehbein.beveldevil.game.Screen
import com.robinrehbein.beveldevil.game.Sound
import com.robinrehbein.beveldevil.game.Ui
import com.robinrehbein.beveldevil.game.World
import com.robinrehbein.beveldevil.game.WorldState
import com.robinrehbein.beveldevil.game.Worlds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class ThemeVisualTest {
    @Test
    fun doorStylesAndPalettesAreDistinctPerWorld() {
        assertEquals(DoorStyle.ARCH, Themes.HELL.door)
        assertEquals(DoorStyle.SERVER, Themes.DATA_CENTER.door)
        assertEquals(DoorStyle.USB, Themes.PCB_GREEN.door)
        assertEquals(DoorStyle.USB, Themes.PCB_BLUE.door)
        assertEquals(DoorStyle.KERNEL, Themes.ROOT.door)
        assertEquals(DoorStyle.KERNEL, Themes.ROOT_ZERO.door)

        assertEquals(5, Themes.ROOT.embers.size)
        assertEquals(5, Themes.ROOT_ZERO.embers.size)
        assertEquals(3, Themes.ROOT.cracks.size)
        assertEquals(3, Themes.ROOT_ZERO.cracks.size)

        assertFalse(Themes.ROOT.embers.contentEquals(Themes.HELL.embers))
        assertFalse(Themes.ROOT_ZERO.embers.contentEquals(Themes.HELL.embers))
        assertFalse(Themes.ROOT.embers.contentEquals(Themes.ROOT_ZERO.embers))
        assertFalse(Themes.ROOT.cracks.contentEquals(Themes.HELL.cracks))
        assertFalse(Themes.ROOT_ZERO.cracks.contentEquals(Themes.HELL.cracks))
        assertFalse(Themes.ROOT.cracks.contentEquals(Themes.ROOT_ZERO.cracks))
    }

    @Test
    fun kernelBackdropRendersAtGameplayAndWideSelectWidths() {
        assertEquals(PcbCenter.CPU, Pcb.GREEN.center)
        assertEquals(PcbCenter.FIRMWARE, Pcb.BLUE.center)
        assertEquals(PcbCenter.KERNEL, Pcb.CRIMSON.center)
        assertEquals(PcbCenter.KERNEL, Pcb.RING_ZERO.center)

        for (palette in listOf(Pcb.CRIMSON, Pcb.RING_ZERO)) {
            for (width in listOf(PW + 2 * WorldPainter.PARALLAX, 400)) {
                val bd = Pcb.backdrop(width, PH, palette)
                assertEquals(width, bd.bmp.width)
                assertEquals(PH, bd.bmp.height)
                assertEquals(palette.mask[0], bd.bmp.getPixel(0, 0))
                assertTrue("Expected blinking LEDs on $width wide kernel backdrop", bd.leds.isNotEmpty())
                assertEquals(0, bd.leds.size % 4)
            }
        }
    }

    @Test
    fun worldPainterRendersServerRootAndRingZeroUprightAndHangingDoors() {
        val px = Pixels(RuntimeEnvironment.getApplication())
        val l = Layout().apply { update(2400, 1080, 2.75f) }
        px.resize(l.lw, l.lh)
        val painter = WorldPainter(px)

        val level = Levels.all.first { it.name.toString().isNotEmpty() }
        val w = World(level)
        for (theme in listOf(Themes.DATA_CENTER, Themes.ROOT, Themes.ROOT_ZERO)) {
            w.door.hanging = false
            painter.draw(w, 1.25f, 0.3f, emptyList(), l, theme)
            w.door.hanging = true
            painter.draw(w, 2.5f, 0.6f, emptyList(), l, theme)
        }
    }

    @Test
    fun rendererHandlesThemedTransitionsSelectAndEndingPlaque() {
        val silent = object : Audio { override fun play(sound: Sound) {} }
        val prog = MemoryProgress().apply { introSeen = true; unlocked = Levels.all.size }
        val game = Game(prog, silent)
        val l = Layout().apply { update(2400, 1080, 2.75f) }
        val renderer = Renderer(RuntimeEnvironment.getApplication())
        val canvas = Canvas(Bitmap.createBitmap(2400, 1080, Bitmap.Config.ARGB_8888))

        for (w in Worlds.all) {
            game.showWorldIntro(w.number)
            game.update(1.0f)
            renderer.draw(canvas, game, l)
        }
        for ((worldNo, act) in listOf(2 to 2, 3 to 3, 4 to 2, 4 to 3)) {
            game.showActIntro(Intro.actBeat(worldNo, act)!!, Worlds.get(worldNo).firstLevel + (act - 1) * 16)
            game.update(1.0f)
            renderer.draw(canvas, game, l)
        }
        // Enter Screen.SELECT via back() from ACT_INTRO and verify both 20:9 phone and 4:3 tablet sizes
        game.back()
        assertEquals(Screen.SELECT, game.screen)
        game.update(0.5f)
        renderer.draw(canvas, game, l)

        val tablet = Layout().apply { update(2048, 1536, 2f) }
        val tabletCanvas = Canvas(Bitmap.createBitmap(2048, 1536, Bitmap.Config.ARGB_8888))
        renderer.draw(tabletCanvas, game, tablet)
        for (worldNo in listOf(2, 4)) {
            game.showWorldIntro(worldNo)
            game.update(1.0f)
            renderer.draw(tabletCanvas, game, tablet)
        }

        // DataCenter and World 3 PCB backdrops render cleanly at both gameplay and 4:3 tablet heights
        for ((w, h) in listOf((PW + 2 * WorldPainter.PARALLAX) to PH, 360 to 192)) {
            assertEquals(h, DataCenter.backdrop(w, h).bmp.height)
            assertEquals(h, Pcb.backdrop(w, h, Pcb.GREEN).bmp.height)
            assertEquals(h, Pcb.backdrop(w, h, Pcb.BLUE).bmp.height)
        }

        // UiPainter.floorStrip fills down to the very bottom pixel row on 2400x1080 phones (no 42px swirl gap)
        val px = Pixels(RuntimeEnvironment.getApplication())
        px.resize(l.lw, l.lh)
        val ui = UiPainter(px)
        for (theme in listOf(Themes.HELL, Themes.DATA_CENTER, Themes.ROOT_ZERO)) {
            px.lo.eraseColor(0)
            ui.floorStrip(l, theme)
            val bottomAlpha = px.lo.getPixel(l.lw / 2, l.lh - 1) ushr 24
            assertEquals("floorStrip bottom row must be opaque for ${theme.door}", 255, bottomAlpha)
        }

        game.startLevel(Levels.all.lastIndex)
        val w = game.world!!
        var guard = 0
        while (game.screen != Screen.END && guard++ < 600) {
            if (w.state == WorldState.PLAYING && w.fake == null && !w.panning && !w.door.moving) {
                val d = w.door.box
                w.player.box.x = d.x + d.w / 2 - w.player.box.w / 2
                w.player.box.y = d.y + d.h - w.player.box.h
            }
            game.update(1f / 60f)
        }
        assertEquals(Screen.END, game.screen)
        renderer.draw(canvas, game, l)
        while (game.endAge < Intro.endDuration) game.update(0.5f)
        renderer.draw(canvas, game, l)
    }
}
