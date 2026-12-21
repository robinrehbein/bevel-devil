package com.robinrehbein.beveldevil.render

import com.robinrehbein.beveldevil.game.Levels
import com.robinrehbein.beveldevil.game.World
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
        assertEquals(DoorStyle.ARCH, Themes.DATA_CENTER.door)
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
    fun worldPainterRendersRootAndRingZeroUprightAndHangingDoors() {
        val px = Pixels(RuntimeEnvironment.getApplication())
        val l = Layout().apply { update(2400, 1080, 2.75f) }
        px.resize(l.lw, l.lh)
        val painter = WorldPainter(px)

        val level = Levels.all.first { it.name.toString().isNotEmpty() }
        val w = World(level)
        for (theme in listOf(Themes.ROOT, Themes.ROOT_ZERO)) {
            w.door.hanging = false
            painter.draw(w, 1.25f, 0.3f, emptyList(), l, theme)
            w.door.hanging = true
            painter.draw(w, 2.5f, 0.6f, emptyList(), l, theme)
        }
    }
}
