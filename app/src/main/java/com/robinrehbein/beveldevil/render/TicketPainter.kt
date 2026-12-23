package com.robinrehbein.beveldevil.render

import android.graphics.Bitmap
import android.graphics.Paint
import com.robinrehbein.beveldevil.game.Achievement
import com.robinrehbein.beveldevil.game.Game
import com.robinrehbein.beveldevil.game.Hit
import com.robinrehbein.beveldevil.game.Lang
import com.robinrehbein.beveldevil.game.Screen
import com.robinrehbein.beveldevil.game.Tickets
import com.robinrehbein.beveldevil.game.Ui
import kotlin.math.roundToInt

/** Mephi's tickets ([Tickets]): the album's ticket page and the toast. Strings are only built when a ticket, the page or the language changes. */
class TicketPainter(px: Pixels, private val ui: UiPainter) : Painter(px) {
    private val titles = Array(Tickets.PAGE) { "" }
    private val hows = Array(Tickets.PAGE) { "" }
    private val states = Array(Tickets.PAGE) { "" }
    private val numbers = Array(Tickets.PAGE) { "" }
    private var header = ""
    private var textsOf: Tickets? = null
    private var textsRevision = -1
    private var textsPage = -1
    private var textsGerman = false

    private fun refreshTexts(t: Tickets) {
        if (textsOf === t && textsRevision == t.revision && textsPage == t.page && textsGerman == Lang.german) return
        textsOf = t; textsRevision = t.revision; textsPage = t.page; textsGerman = Lang.german
        header = "${Tickets.TITLE} ${t.closedCount()}/${Achievement.entries.size}"
        for (slot in 0 until Tickets.PAGE) {
            val a = Achievement.entries.getOrNull(t.page * Tickets.PAGE + slot) ?: continue
            titles[slot] = t.title(a).toString().uppercase()
            hows[slot] = t.how(a).toString()
            numbers[slot] = "#" + (a.ordinal + 1).toString().padStart(2, '0')
            states[slot] = when {
                t.isClosed(a) -> Tickets.CLOSED.toString()
                a.goal > 1 -> "${t.count(a)}/${a.goal}"
                else -> Tickets.OPEN.toString()
            }
        }
    }

    fun page(game: Game, l: Layout) {
        val t = game.tickets
        refreshTexts(t)
        ui.floorStrip(l)
        px.at(l.stageX(Screen.ALBUM), l.stageY(Screen.ALBUM)) {
            button(Ui.back, "<", false)
            say(header, 128f, 14f, 7f, GOLD_HI, Paint.Align.CENTER, GOLD_LO)
            button(Ui.albumTickets, Tickets.CARDS.toString(), false)
            ui.pageArrow(Ui.pagePrev, -1, t.page > 0, game.time)
            ui.pageArrow(Ui.pageNext, 1, t.page < t.pages - 1, game.time)
            for (p in 0 until t.pages) rect(128 - t.pages * 5 + p * 10 + 2, 3, 6, 3, if (p == t.page) GOLD else ROCK)
            for (slot in 0 until Tickets.PAGE) {
                val i = t.page * Tickets.PAGE + slot
                if (i < Achievement.entries.size) row(t, Achievement.entries[i], slot, Tickets.row(i))
            }
            say(Tickets.FOOTER.toString(), 128f, 133f, 4.5f, CREAM, Paint.Align.CENTER)
        }
    }

    /** One ticket: cream paper with a stamp once closed, dark stone with its progress while open. */
    private fun row(t: Tickets, a: Achievement, slot: Int, h: Hit) {
        val done = t.isClosed(a)
        val right = h.x + h.w
        box(h, if (done) CARD_CREAM else ROCK_LO2, if (done) WHITE else ROCK_HI)
        rect(h.x, h.y + h.h - 1, h.w, 1, if (done) CARD_EDGE else ROCK_LO)
        rect(h.x + 1, h.y + 1, STUB - 2, h.h - 2, if (done) CARD_GOLD else ROCK)
        // the stub is perforated and notched at either end
        val perf = h.x + STUB
        for (y in h.y + 3 until h.y + h.h - 2 step 3) rect(perf, y, 1, 2, if (done) CARD_EDGE else ROCK_HI)
        rect(perf - 1, h.y - 1, 3, 2, INK)
        rect(perf - 1, h.y + h.h - 1, 3, 2, INK)
        say(numbers[slot], h.x + STUB / 2f, h.y + h.h / 2f + 0.3f, 4.5f, if (done) GOLD_LO else LOCKED_HI, Paint.Align.CENTER, 0)
        val x = h.x + STUB + 5f
        say(titles[slot], x, h.y + 4.9f, TITLE_SIZE, if (done) INK_TEXT else BONE_LO, shadow = 0)
        say(hows[slot], x, h.y + 10.9f, HOW_SIZE, if (done) PAPER_TEXT else HOW_OPEN, shadow = 0)
        val cx = right - STATE_W / 2f - 3f
        if (done) {
            val sx = right - STATE_W - 3
            rect(sx, h.y + 3, STATE_W, 9, DEVIL_RED)
            rect(sx + 1, h.y + 4, STATE_W - 2, 7, CARD_CREAM)
            say(states[slot], cx, h.y + 7.8f, 4f, DEVIL_RED, Paint.Align.CENTER, 0)
        } else if (a.goal > 1) {
            say(states[slot], cx, h.y + 5.4f, 4f, GOLD_HI, Paint.Align.CENTER, 0)
            val w = STATE_W - 4
            rect(right - STATE_W - 1, h.y + 10, w, 2, INK)
            rect(right - STATE_W - 1, h.y + 10, w * t.count(a) / a.goal, 2, GOLD)
        } else say(states[slot], cx, h.y + 7.8f, 4f, HOW_OPEN, Paint.Align.CENTER, 0)
    }

    private var toastOf: Achievement? = null
    private var toastGerman = false
    private var toastTitle = ""

    /** The toast slides up from the bottom edge, under everything there is to tap or read. */
    fun toast(game: Game, l: Layout) {
        val a = game.tickets.toastOn(game.screen) ?: return
        if (toastOf !== a || toastGerman != Lang.german) {
            toastOf = a; toastGerman = Lang.german
            toastTitle = a.title.toString().uppercase()
        }
        val age = game.tickets.toastAge
        val f = (minOf(age, Tickets.LIFE - age) / SLIDE).coerceIn(0f, 1f)
        val h = Tickets.toastBox
        val sy = l.stageY(game.screen)
        val hiddenBy = l.lh - sy - h.y
        val dy = ((1f - f) * (1f - f) * hiddenBy).roundToInt()
        px.at(l.stageX(game.screen), sy + dy) {
            box(h, GOLD, GOLD_HI)
            rect(h.x, h.y + h.h - 1, h.w, 1, GOLD_LO)
            rect(h.x + 1, h.y + 1, h.w - 2, h.h - 2, VELVET)
            rect(h.x + 1, h.y + 7, h.w - 2, h.h - 8, VELVET_LO)
            lc.drawBitmap(icon, h.x + 4f, h.y + 2f, null)
            say(Tickets.TOAST.toString(), h.x + 20f, h.y + 4.2f, 3.6f, GOLD_HI)
            say(toastTitle, h.x + 20f, h.y + 9.9f, 5f, CREAM)
        }
    }

    /** A little torn-off ticket with a red tick. */
    private val icon: Bitmap by lazy {
        val rows = arrayOf(
            "############",
            "#cccccccccc#",
            "#ccccccccrc#",
            ".#cccccrrc#.",
            ".#rrccrrcc#.",
            ".#crrrrccc#.",
            "#cccrrccccc#",
            "#cccccccccc#",
            "############",
        )
        val out = IntArray(12 * rows.size)
        rows.forEachIndexed { y, r -> r.forEachIndexed { x, ch -> out[y * 12 + x] = when (ch) { '#' -> INK; 'c' -> CARD_CREAM; 'r' -> DEVIL_RED; else -> 0 } } }
        Bitmap.createBitmap(out, 12, rows.size, Bitmap.Config.ARGB_8888)
    }

    internal companion object {
        /** Width of the numbered stub and of the state column. */
        const val STUB = 21
        const val STATE_W = 35
        const val TITLE_SIZE = 5f
        const val HOW_SIZE = 4f
        /** Room for title and condition, and for the toast's title. */
        val textWidth = Tickets.row(0).w - STUB - 5 - STATE_W - 6
        val toastWidth = Tickets.toastBox.w - 24
        private const val SLIDE = 0.3f
        private const val PAPER_TEXT = 0xFF6B4636.toInt()
        private const val HOW_OPEN = 0xFF9C8296.toInt()
    }
}
