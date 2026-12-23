package com.robinrehbein.beveldevil.render

import com.robinrehbein.beveldevil.game.Achievement
import com.robinrehbein.beveldevil.game.T
import com.robinrehbein.beveldevil.game.Tickets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.nio.ByteBuffer

/** Every ticket text fits its box in both languages, and the pixel font can draw all of it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class TicketTextTest {
    private fun T.both() = listOf(en, de)

    @Test
    fun textsFitTheTicketAndTheToast() {
        val px = Pixels(RuntimeEnvironment.getApplication())
        fun fits(s: String, size: Float, room: Int) = assertTrue("'$s' is ${px.fineWidth(s, size)} wide, room for $room", px.fineWidth(s, size) <= room)
        for (t in Achievement.entries.map { it.title } + Tickets.HIDDEN_TITLE) for (s in t.both()) fits(s.uppercase(), TicketPainter.TITLE_SIZE, TicketPainter.textWidth)
        for (t in Achievement.entries.map { it.how } + Tickets.HIDDEN_HOW) for (s in t.both()) fits(s, TicketPainter.HOW_SIZE, TicketPainter.textWidth)
        for (a in Achievement.entries) for (s in a.title.both()) fits(s.uppercase(), 5f, TicketPainter.toastWidth)
        for (s in Tickets.TOAST.both()) fits(s, 3.6f, TicketPainter.toastWidth)
        for (s in Tickets.OPEN.both() + Tickets.CLOSED.both() + "1000/1000") fits(s, 4f, TicketPainter.STATE_W - 4)
        // the header stays clear of the back and the toggle button
        for (s in Tickets.TITLE.both()) fits("$s ${Achievement.entries.size}/${Achievement.entries.size}", 7f, 2 * (196 - 128) - 8)
    }

    /** The font's own character map: Paint.hasGlyph would also accept a fallback font. */
    private fun glyphs(): Set<Int> {
        val file = listOf(File("src/main/res/font/silkscreen.ttf"), File("app/src/main/res/font/silkscreen.ttf")).first { it.exists() }
        val b = ByteBuffer.wrap(file.readBytes())
        fun u16(at: Int) = b.getShort(at).toInt() and 0xFFFF
        val cmap = (0 until u16(4)).map { 12 + 16 * it }.first { b.getInt(it) == 0x636D6170 }.let { b.getInt(it + 8) }
        val table = (0 until u16(cmap + 2)).map { cmap + b.getInt(cmap + 8 + 8 * it) }.first { u16(it) == 4 }
        val segs = u16(table + 6) / 2
        val out = HashSet<Int>()
        for (i in 0 until segs) {
            val end = u16(table + 14 + 2 * i)
            val start = u16(table + 16 + 2 * segs + 2 * i)
            val delta = u16(table + 16 + 4 * segs + 2 * i)
            val at = table + 16 + 6 * segs + 2 * i
            for (c in start..end) {
                val g = if (u16(at) == 0) c + delta else u16(at + u16(at) + 2 * (c - start)).let { if (it == 0) 0 else it + delta }
                if (g and 0xFFFF != 0) out += c
            }
        }
        return out
    }

    @Test
    fun thePixelFontHasEveryGlyph() {
        val has = glyphs()
        assertTrue('A'.code in has && 0x4E00 !in has)
        val texts = Achievement.entries.flatMap { it.title.both() + it.how.both() } +
            listOf(Tickets.TITLE, Tickets.CARDS, Tickets.TOAST, Tickets.OPEN, Tickets.CLOSED, Tickets.FOOTER, Tickets.HIDDEN_TITLE, Tickets.HIDDEN_HOW).flatMap { it.both() } + "#0123456789/"
        val missing = texts.flatMap { s -> (s + s.uppercase()).filter { it != ' ' && it.code !in has }.toList() }.toSet()
        assertEquals(emptySet<Char>(), missing)
        assertTrue("ASCII hyphens only", texts.none { '\u2014' in it || '\u2013' in it })
    }
}
