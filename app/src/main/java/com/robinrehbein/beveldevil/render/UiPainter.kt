package com.robinrehbein.beveldevil.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.robinrehbein.beveldevil.game.T
import com.robinrehbein.beveldevil.game.Area
import com.robinrehbein.beveldevil.game.World
import com.robinrehbein.beveldevil.game.Box
import com.robinrehbein.beveldevil.game.Card
import com.robinrehbein.beveldevil.game.CardSlot
import com.robinrehbein.beveldevil.game.EndlessMutator
import com.robinrehbein.beveldevil.game.EndlessRun
import com.robinrehbein.beveldevil.game.Game
import com.robinrehbein.beveldevil.game.Lang
import com.robinrehbein.beveldevil.game.DailyShare
import com.robinrehbein.beveldevil.game.GameMode
import com.robinrehbein.beveldevil.game.Hit
import com.robinrehbein.beveldevil.game.Levels
import com.robinrehbein.beveldevil.game.Mood
import com.robinrehbein.beveldevil.game.PauseTrick
import com.robinrehbein.beveldevil.game.Rarity
import com.robinrehbein.beveldevil.game.Screen
import com.robinrehbein.beveldevil.game.Tickets
import com.robinrehbein.beveldevil.game.Twists
import com.robinrehbein.beveldevil.game.Txt
import com.robinrehbein.beveldevil.game.Ui
import com.robinrehbein.beveldevil.game.WorldInfo
import com.robinrehbein.beveldevil.game.Worlds
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Menus (drawn on the 256×144 [Ui] stage), the in-game HUD, Mephi's frame, the speech bubble and trap cards. */
class UiPainter(px: Pixels) : Painter(px) {
    private val fill get() = px.fill
    private val text get() = px.text

    // ---------- Mephi ----------

    /** Mephi in his frame. [tell]: he is bluffing and gives himself away (darting eyes, a bead of sweat). */
    fun devilFrame(x: Float, y: Float, size: Float, mood: Mood, t: Float, spriteScale: Int = 1, tell: Boolean = false) {
        rect(x + 2, y + 2, size, size, SHADOW)
        val inner = size - 6
        for (yy in 0 until inner.toInt()) {
            // velvet darkens downward, with a line-dithered seam
            val v = yy / inner
            val dark = v > 0.66f || (v > 0.46f && yy % 2 == 0)
            rect(x + 3, y + 3 + yy, inner, 1f, if (dark) VELVET_LO else VELVET)
        }
        val blink = mood != Mood.LAUGH && (t % 3.1f) < 0.13f
        val look = if (tell) (if ((t * 7f).toInt() % 2 == 0) -1 else 1) else if (mood == Mood.GRIN) sin(t * 0.9f).roundToInt() else 0
        val bob = when (mood) {
            Mood.LAUGH -> (abs(sin(t * 14f)) * 2f).roundToInt()
            else -> (sin(t * 2.2f) * 0.6f).roundToInt()
        }
        val jit = if (mood == Mood.SHOCK) sin(t * 50f).roundToInt() else 0
        val sprite = Mephi.sprite(if (tell) Mood.GRIN else mood, blink && !tell, look)
        val n = Mephi.N * spriteScale
        lc.save()
        lc.clipRect(x + 3, y + 3, x + size - 3, y + size - 3)
        // small frames crop the suit, never the horns
        val top = if (inner < n) y + 3 else y + size - 3 - n + 2 * spriteScale
        dst.set(x + (size - n) / 2f + jit, top - bob * spriteScale, 0f, 0f)
        dst.right = dst.left + n; dst.bottom = dst.top + n
        lc.drawBitmap(sprite, null, dst, blit)
        if (tell) {
            // a bead of sweat runs down from under the right horn, again and again
            val u = spriteScale.toFloat()
            val dx = dst.left + 21 * u
            val dy = dst.top + (9 + (t * 9f) % 6f) * u
            rect(dx, dy, u, u, SWEAT_HI); rect(dx - u, dy + u, 3 * u, u, SWEAT); rect(dx - u, dy + 2 * u, 3 * u, u, SWEAT); rect(dx, dy + 3 * u, u, u, SWEAT_LO)
        }
        lc.restore()
        rect(x - 1, y - 1, size + 2, 1, INK); rect(x - 1, y + size, size + 2, 1, INK); rect(x - 1, y, 1, size, INK); rect(x + size, y, 1, size, INK)
        rect(x, y, size, 3, GOLD); rect(x, y + size - 3, size, 3, GOLD); rect(x, y, 3, size, GOLD); rect(x + size - 3, y, 3, size, GOLD)
        rect(x, y, size, 1, GOLD_HI); rect(x, y, 1, size, GOLD_HI); rect(x, y + size - 1, size, 1, GOLD_LO2); rect(x + size - 1, y, 1, size, GOLD_LO2)
        rect(x + 2, y + 2, size - 4, 1, INK); rect(x + 2, y + 2, 1, size - 4, INK)
        // corner studs and a sparkle that runs around the frame
        for (i in 0 until 4) {
            val cx = if (i % 2 == 0) x - 1 else x + size - 4
            val cy = if (i < 2) y - 1 else y + size - 4
            rect(cx, cy, 5f, 5f, INK); rect(cx + 1, cy + 1, 3f, 3f, GOLD_MID); rect(cx + 1, cy + 1, 1f, 1f, GOLD_SPARK); rect(cx + 3, cy + 3, 1f, 1f, GOLD_LO)
        }
        val per = 4 * (size - 1)
        val d = (t * 22f) % (per * 2.5f)
        if (d < per) {
            val side = (d / (size - 1)).toInt()
            val o = d % (size - 1)
            val sx = when (side) { 0 -> x + o; 1 -> x + size - 1; 2 -> x + size - 1 - o; else -> x }
            val sy = when (side) { 0 -> y; 1 -> y + o; 2 -> y + size - 1; else -> y + size - 1 - o }
            rect(sx, sy, 1f, 1f, WHITE)
        }
    }

    private var cachedBubbleMsg: String? = null
    private var cachedBubbleMaxW = 0f
    private var cachedBubbleMaxWideW = 0f
    private var cachedBubbleSize = 5.5f
    private var cachedBubbleLines: List<String> = emptyList()
    private var cachedBubbleW = 0f

    private fun refreshBubbleLayout(msg: String, maxW: Float, maxWideW: Float = maxW) {
        if (msg == cachedBubbleMsg && maxW == cachedBubbleMaxW && maxWideW == cachedBubbleMaxWideW) return
        var size = 5.5f
        var lines = wrapFine(msg, size, maxW - 10f)
        if (lines.size > 3) {
            for (step in BUBBLE_SIZES) {
                size = step
                lines = wrapFine(msg, size, maxWideW - 10f)
                if (lines.size <= 3) break
            }
        }
        cachedBubbleMsg = msg
        cachedBubbleMaxW = maxW
        cachedBubbleMaxWideW = maxWideW
        cachedBubbleSize = size
        cachedBubbleLines = lines
        cachedBubbleW = bubbleWidth(lines, size)
    }

    private fun bubbleWidth(lines: List<String>, size: Float) = lines.maxOf { max(textWidth(it, size), px.fineWidth(it, size)) } + 12f

    /** Speech bubble whose right edge (with tail) ends at [right]. Wraps cleanly, stepping down for long hints. */
    private fun bubble(text: String, age: Float, right: Float, top: Float, maxW: Float = 118f, tailLeft: Boolean = false) {
        val maxWideW = if (tailLeft) maxW else max(maxW, min(152f, right - 12f))
        refreshBubbleLayout(text, maxW, maxWideW)
        bubbleBox(cachedBubbleLines, cachedBubbleSize, cachedBubbleW, age, right, top, tailLeft)
    }

    private fun bubbleBox(lines: List<String>, size: Float, w: Float, age: Float, right: Float, top: Float, tailLeft: Boolean, alpha: Int = 255, tail: Boolean = true) {
        val lh = size * 1.27f
        val h = 6f + lines.size * lh
        // tailLeft: [right] is the bubble's left edge incl. tail (Mephi sits to its left)
        val x = if (tailLeft) right + 5 else right - 5 - w
        if (alpha < 255) lc.saveLayerAlpha(x - 6, top - 2, x + w + 8, top + h + 4, alpha)
        box(x, top, w, h, CREAM, WHITE)
        if (tailLeft) {
            rect(x - 3, top + 4, 3, 3, CREAM); rect(x - 5, top + 5, 2, 2, CREAM)
        } else if (tail) {
            rect(x + w, top + 4, 3, 3, CREAM); rect(x + w + 3, top + 5, 2, 2, CREAM)
        }
        if (alpha < 255) lc.restore()
        bubbleText(lines, age, x + 5, top + 3f + lh / 2f, size, lh, (alpha shl 24) or (INK_TEXT and 0xFFFFFF))
    }

    // ---------- where an in-game line goes ----------

    /** The line, layout and room the place below was picked for; it then stays until one of them changes. */
    private var spotMsg: String? = null
    private var spotKey = 0L
    /** False: the line hangs below Mephi in the side column instead of lying over the playfield. */
    private var spotOver = false
    private var spotLines: List<String> = emptyList()
    private var spotSize = 5.5f
    private var spotW = 0f
    private var spotH = 0f
    private var spotTop = 0f
    private var spotAvoid: Area? = null
    /** The picked place over the playfield in logical pixels (without tail), or null for the column; for tests. */
    internal var bubbleOverAt: Hit? = null
        private set
    /** 0..1: how solid the bubble is; it turns see-through while the player or the door is under it. */
    internal var veil = 1f
        private set
    private var veilTime = 0f

    private fun placeBubble(game: Game, l: Layout, msg: String) {
        var key = (game.world?.room ?: 0).toLong()
        key = key * 4099 + l.lw
        key = key * 4099 + l.lh
        key = key * 4099 + l.fx
        key = key * 4099 + l.fy * 3 + l.hud.ordinal
        key = key * 4099 + l.frame.x
        key = key * 4099 + l.controls.y.toInt()
        if (msg == spotMsg && key == spotKey) return
        spotMsg = msg
        spotKey = key
        veil = -1f
        pickSpot(game.world, l, msg)
        val x1 = l.frame.x - 4f
        val x0 = x1 - 5f - spotW
        spotAvoid = if (!spotOver) null else playfield(l, x0, spotTop, x1, spotTop + spotH + 3f)
        bubbleOverAt = if (spotOver) Hit(x0.toInt(), spotTop.toInt(), ceil(spotW).toInt(), ceil(spotH).toInt()) else null
    }

    /** A rectangle in logical pixels as the part of the playfield (tiles) it covers, or null if it misses it. */
    private fun playfield(l: Layout, x0: Float, y0: Float, x1: Float, y1: Float): Area? {
        val tx0 = ((x0 - l.fx) / TS).coerceIn(0f, PW / TS.toFloat())
        val tx1 = ((x1 - l.fx) / TS).coerceIn(0f, PW / TS.toFloat())
        val ty0 = ((y0 - l.fy) / TS).coerceIn(0f, PH / TS.toFloat())
        val ty1 = ((y1 - l.fy) / TS).coerceIn(0f, PH / TS.toFloat())
        return if (tx1 > tx0 && ty1 > ty0) Area(tx0, ty0, tx1, ty1) else null
    }

    private fun use(lines: List<String>, size: Float, top: Float) {
        spotOver = true
        spotLines = lines
        spotSize = size
        spotW = bubbleWidth(lines, size)
        spotH = 6f + lines.size * size * 1.27f
        spotTop = top
    }

    /**
     * On 16:9 and tablets the bubble stays where it always was unless that hides the player or the door; then it
     * moves down or narrows. On wide phones short lines hang below Mephi, and a long one, which that narrow column
     * would stack into a tall strip of small print, is laid over the playfield if a place there covers nothing.
     */
    private fun pickSpot(w: World?, l: Layout, msg: String) {
        val right = l.frame.x - 4f
        val side = l.hud == HudMode.SIDE
        spotOver = false
        if (side && (w == null || msg.length <= COLUMN_CHARS)) return
        val wide = max(118f, min(152f, right - 12f))
        refreshBubbleLayout(msg, 118f, wide)
        val baseSize = cachedBubbleSize
        if (!side) use(cachedBubbleLines, baseSize, l.bubble.y.toFloat())
        if (w == null) return
        val spot = BubbleSpot(w)
        fun area(width: Float, top: Float, height: Float) = playfield(l, right - 5f - width, top, right, top + height + 3f)
        if (!side && area(spotW, spotTop, spotH).let { it == null || spot.hard(it) == 0f }) return
        val first = if (side) l.fy + 4f else l.bubble.y.toFloat()
        val floor = l.controls.y - l.controls.r
        val bottom = min(l.fy + PH * 0.6f, floor / l.sc - 4f)
        var best = Float.MAX_VALUE
        for (size in if (side) SIDE_SIZES else floatArrayOf(baseSize, BUBBLE_SIZES.last())) {
            for (width in floatArrayOf(wide, 136f, 118f, 100f, 84f)) {
                if (width > wide) continue
                val lines = wrapFine(msg, size, width - 10f)
                if (lines.size > SPOT_LINES) continue
                val bw = bubbleWidth(lines, size)
                val bh = 6f + lines.size * size * 1.27f
                // on a wide phone the tail has to stay on Mephi's frame; elsewhere it may move further down, past a door
                var top = first
                val last = if (side) min(first + 24f, l.frame.y + l.frame.h - 7f) else first + 40f
                while (top <= last && top + bh <= bottom) {
                    val a = area(bw, top, bh)
                    if (a != null && spot.hard(a) == 0f) {
                        val soft = spot.soft(a)
                        if (soft < best && (!side || soft <= SIDE_BUSY)) {
                            best = soft
                            use(lines, size, top)
                        }
                        if (soft == 0f) return
                    }
                    top += 4f
                }
            }
            // a clear enough place in larger type beats an emptier one in smaller type
            if (best <= SIDE_BUSY) return
        }
    }

    /** The bubble over the playfield, see-through while the player or the door is under it. */
    private fun overBubble(game: Game, l: Layout) {
        val right = l.frame.x - 4f
        var target = 1f
        val w = game.world
        // the pause button too, when its trick hops it over the playfield
        val hidesPause = under(pauseX, pauseY, l.pause.w.toFloat(), l.pause.h.toFloat(), right)
        if (hidesPause || w != null && (covers(w, l, w.player.box, right) || covers(w, l, w.door.box, right))) target = VEIL
        val step = (game.time - veilTime).coerceIn(0f, 0.1f) * 6f
        veilTime = game.time
        veil = if (veil < 0f) target else if (veil < target) min(target, veil + step) else max(target, veil - step)
        val tail = spotTop + 7f <= l.frame.y + l.frame.h
        bubbleBox(spotLines, spotSize, spotW, game.bubbleAge, right, spotTop, false, (veil * 255f).toInt(), tail)
    }

    private fun covers(w: World, l: Layout, b: Box, right: Float): Boolean {
        var x = l.fx + (b.x - w.camX) * TS
        var y = l.fy + b.y * TS
        if (w.viewTurn() >= 0.5f) {
            x = 2 * l.fx + PW - x - b.w * TS
            y = 2 * l.fy + PH - y - b.h * TS
        }
        val roll = w.viewRoll()
        if (roll > 0f) {
            y -= roll * PH
            if (y + b.h * TS <= l.fy) y += PH
        }
        return under(x, y, b.w * TS, b.h * TS, right)
    }

    /** A rectangle in logical pixels lies under the bubble over the playfield. */
    private fun under(x: Float, y: Float, w: Float, h: Float, right: Float) =
        x < right && x + w > right - 5f - spotW && y < spotTop + spotH && y + h > spotTop

    /** Where the pause button was last drawn. */
    private var pauseX = 0f
    private var pauseY = 0f

    private var cachedBelowMsg: String? = null
    private var cachedBelowW = -1
    private var cachedBelowH = -1
    private var cachedBelowSize = 5.5f
    private var cachedBelowLines: List<String> = emptyList()
    private var cachedBelowTw = 0f

    /** Narrow bubble hanging below Mephi's frame (tail up at [tailX]), shrinking its text to fit [area]. */
    private fun bubbleBelow(text: String, age: Float, tailX: Float, area: Hit) {
        val maxTextW = (area.w - 8f).coerceAtLeast(12f)
        if (text != cachedBelowMsg || area.w != cachedBelowW || area.h != cachedBelowH) {
            val words = text.split(' ').filter { it.isNotEmpty() }
            var size = 5.5f
            // prefer shrinking so whole words fit cleanly before falling back to hyphenation
            while (size > 3.5f && words.any { max(textWidth(it, size), px.fineWidth(it, size)) > maxTextW }) size -= 0.5f
            var lines: List<String>
            while (true) {
                lines = wrapFine(text, size, maxTextW).flatMap { line ->
                    if (px.fineWidth(line, size) <= maxTextW) listOf(line) else hyphenate(line, size, maxTextW)
                }
                val fits = lines.maxOf { max(textWidth(it, size), px.fineWidth(it, size)) } <= maxTextW && 5f + lines.size * size * 1.27f <= area.h
                if (fits || size <= 2.5f) break
                size -= 0.5f
            }
            cachedBelowMsg = text
            cachedBelowW = area.w
            cachedBelowH = area.h
            cachedBelowSize = size
            cachedBelowLines = lines
            cachedBelowTw = lines.maxOf { max(textWidth(it, size), px.fineWidth(it, size)) }
        }
        val size = cachedBelowSize
        val lines = cachedBelowLines
        val tw = cachedBelowTw
        val lh = size * 1.27f
        val w = min(area.w.toFloat(), tw + 8f)
        val h = (5f + lines.size * lh).roundToInt().toFloat()
        val x = (tailX - w / 2).coerceIn(area.x.toFloat(), area.x + area.w - w).roundToInt().toFloat()
        val top = area.y.toFloat()
        box(x, top, w, h, CREAM, WHITE)
        rect(tailX - 1, top - 3, 3, 3, CREAM); rect(tailX, top - 5, 2, 2, CREAM)
        bubbleText(lines, age, x + (w - tw) / 2, top + 2.5f + lh / 2, size, lh)
    }

    private fun bubbleText(lines: List<String>, age: Float, x: Float, y: Float, size: Float, lh: Float, color: Int = INK_TEXT) {
        var left = (age * Game.BUBBLE_CPS).toInt()
        lines.forEachIndexed { i, l ->
            if (left <= 0) return@forEachIndexed
            say(l.take(left), x, y + i * lh, size, color, shadow = 0)
            left -= l.length + 1
        }
    }

    // ---------- HUD ----------

    fun hud(game: Game, l: Layout) {
        val t = game.time
        if (l.hud == HudMode.TOP) header(l)
        pauseButton(game, l)
        if (game.mode == GameMode.ENDLESS && game.endless != null) {
            if (l.hud == HudMode.SIDE) endlessSidePills(game, l.pills) else endlessPillRow(game, l)
        } else {
            if (l.hud == HudMode.SIDE) sidePills(game, l.pills) else pillRow(game, l)
        }
        val f = l.frame
        devilFrame(f.x.toFloat(), f.y.toFloat(), f.w.toFloat(), game.mood, t, tell = game.bluffTell)
        val msg = game.bubble
        if (msg == null) {
            game.setBubbleAvoid(null)
        } else {
            placeBubble(game, l, msg)
            game.setBubbleAvoid(spotAvoid)
            if (spotOver) overBubble(game, l) else bubbleBelow(msg, game.bubbleAge, f.x + f.w / 2f, l.bubble)
        }
        // the banner gives way to a trap card: never both at once
        if (game.mode == GameMode.ENDLESS && game.endless != null) {
            if (game.card == null) {
                if (game.endlessMutatorAge < ENDLESS_BANNER) endlessFloorBanner(game, l)
                else if (game.endlessBonusLifeAge < BONUS_BANNER) endlessBonusBanner(game, l)
            }
        } else if (game.rematchAge < REMATCH_BANNER && game.card == null) {
            rematchBanner(game, l)
        }
    }

    /** Floor and mutator announcement banner on entering an Endless room. */
    private fun endlessFloorBanner(game: Game, l: Layout) = px.at(l.fx, l.fy) {
        val run = game.endless ?: return@at
        val stage = run.current
        val a = game.endlessMutatorAge
        val size = if (a < 0.12f) 18f - a / 0.12f * 6f else 12f
        if (a > ENDLESS_BANNER - 0.3f && ((a * 12).toInt() % 2 == 0)) return@at
        rect(0f, 46f, 256f, 30f, 0xC0100818.toInt())
        rect(0f, 46f, 256f, 1f, GOLD); rect(0f, 75f, 256f, 1f, GOLD_LO)
        val headline = if (run.isDaily && stage.floor == 1) "${Txt.daily} · ${Txt.floor} ${stage.floor}" else "${Txt.floor} ${stage.floor}"
        say(headline, 128f, 56f, size, GOLD_HI, Paint.Align.CENTER, DEVIL_RED_LO)
        val sub = when {
            stage.mutator != EndlessMutator.NONE -> "${stage.mutator.badge}: ${stage.mutator.desc}"
            game.endlessBonusLifeAge < BONUS_BANNER -> "${Txt.bonusLife}!"
            else -> stage.level.name.toString().uppercase()
        }
        var subSize = 5f
        while (subSize > 3f && textWidth(sub, subSize) > 240f) subSize -= 0.5f
        val subColor = if (stage.mutator == EndlessMutator.NONE && game.endlessBonusLifeAge < BONUS_BANNER) MINT_HI else CREAM
        say(sub, 128f, 68f, subSize, subColor, Paint.Align.CENTER)
        if (stage.mutator != EndlessMutator.NONE && game.endlessBonusLifeAge < BONUS_BANNER) {
            endlessBonusPill(128f, 79f)
        }
    }

    private fun endlessBonusBanner(game: Game, l: Layout) = px.at(l.fx, l.fy) {
        val a = game.endlessBonusLifeAge
        if (a > BONUS_BANNER - 0.3f && ((a * 12).toInt() % 2 == 0)) return@at
        endlessBonusPill(128f, 48f)
    }

    private fun endlessBonusPill(cx: Float, y: Float) {
        val label = "${Txt.bonusLife}!"
        val w = textWidth(label, 5.5f) + 12f
        box(cx - w / 2f, y, w, 12f, MINT_LO, MINT)
        say(label, cx, y + 6.3f, 5.5f, WHITE, Paint.Align.CENTER, HERO_OUT)
    }

    /** "REMATCH!" slams in over the room for a moment when Mephi deals another round. */
    private fun rematchBanner(game: Game, l: Layout) = px.at(l.fx, l.fy) {
        val a = game.rematchAge
        // slam in big, settle, then blink out
        val size = if (a < 0.12f) 22f - a / 0.12f * 8f else 14f
        if (a > REMATCH_BANNER - 0.3f && ((a * 12).toInt() % 2 == 0)) return@at
        rect(0f, 46f, 256f, 30f, 0xC0100818.toInt())
        rect(0f, 46f, 256f, 1f, GOLD); rect(0f, 75f, 256f, 1f, GOLD_LO)
        say(Txt.rematch.toString(), 128f, 57f, size, GOLD_HI, Paint.Align.CENTER, DEVIL_RED_LO)
        say("${Txt.newHand} · ${Txt.round} ${game.round + 1}", 128f, 69f, 5f, CREAM, Paint.Align.CENTER)
    }

    /** The HUD pause button, unless a [PauseTrick] makes it dodge or grow spikes. */
    private fun pauseButton(game: Game, l: Layout) {
        val p = l.pause
        var x = p.x.toFloat()
        var y = p.y.toFloat()
        val w = game.world
        if (w != null && w.pauseTrick == PauseTrick.DODGE && w.dodges > 0) {
            val f = (w.time - w.dodgeTime) / Twists.DODGE_TIME
            if (f in 0f..1f) {
                // darts off, loiters, sneaks back
                val e = when { f < 0.18f -> f / 0.18f; f < 0.7f -> 1f; else -> (1f - f) / 0.3f }
                val (dx, dy) = DODGE_HOPS[(w.dodges - 1) % DODGE_HOPS.size]
                x = (x + dx * e).roundToInt().toFloat().coerceIn(2f, l.lw - p.w - 2f)
                y = (y + dy * e + sin(f * PI.toFloat()) * -6f).roundToInt().toFloat().coerceIn(2f, l.lh - p.h - 2f)
            }
        }
        pauseX = x
        pauseY = y
        if (w?.pauseTrick == PauseTrick.SPIKE) {
            box(x, y, p.w.toFloat(), p.h.toFloat(), DEVIL_RED_LO, RED_BTN)
            for (i in 0 until 3) {
                val sx = x + 2 + i * 4
                rect(sx + 1, y + 2, 1f, 2f, INK)
                rect(sx, y + 4, 3f, 3f, INK)
                rect(sx + 1, y + 3, 1f, 5f, BONE)
                rect(sx, y + 6, 1f, 3f, BONE); rect(sx + 2, y + 6, 1f, 3f, BONE_LO)
            }
            return
        }
        box(x, y, p.w.toFloat(), p.h.toFloat(), PLUM, PLUM_HI)
        rect(x + 4, y + 3, 2, 6, CREAM); rect(x + 8, y + 3, 2, 6, CREAM)
    }

    private var cachedPillLabel = ""
    private var cachedPillRound: String? = null
    private var cachedPillRaw = ""
    private var cachedPillMaxW = -1f
    private var cachedPillName = ""
    private var cachedPillSize = 5f
    private var cachedPillW = 0f

    /** TOP/OVERLAY: level plate and death counter in one row; the name shrinks to fit left of the devil frame. */
    private fun pillRow(game: Game, l: Layout) {
        val x = l.pills.x.toFloat()
        val y = l.pills.y.toFloat()
        val lvlLabel = game.levelLabel
        val rTag = game.roundTag
        val raw = game.level.name.toString()
        val dLabel = game.deaths.toString()
        val dw = textWidth(dLabel, 5f) + 18
        val maxW = l.frame.x - 4 - x - 6 - dw
        if (lvlLabel != cachedPillLabel || rTag != cachedPillRound || raw != cachedPillRaw || maxW != cachedPillMaxW) {
            cachedPillLabel = lvlLabel; cachedPillRound = rTag; cachedPillRaw = raw; cachedPillMaxW = maxW
            val name = "$lvlLabel · ${rTag?.let { "$it · " } ?: ""}${raw.uppercase()}"
            var size = 5f
            while (size > 2.5f && px.fineWidth(name, size) + 10 > maxW) size -= 0.5f
            cachedPillName = name
            cachedPillSize = size
            cachedPillW = px.fineWidth(name, size) + 10
        }
        box(x, y, cachedPillW, 12f, PLUM, PLUM_HI)
        say(cachedPillName, x + 5, y + 6.3f, cachedPillSize)
        val dx = x + cachedPillW + 6
        box(dx, y, dw, 12f, RED_BTN, RED_BTN_HI)
        lc.drawBitmap(Icons.skull, dx + 4, y + 3.5f, null)
        say(dLabel, dx + 13, y + 6.3f, 5f)
    }

    private var cachedSideRaw: String? = null
    private var cachedSideMaxW = -1f
    private var cachedSideSize = 4f
    private var cachedSideLines: List<String> = emptyList()

    private fun refreshSideTitle(rawName: String, maxW: Float) {
        if ((rawName === cachedSideRaw || rawName == cachedSideRaw) && maxW == cachedSideMaxW) return
        val name = rawName.uppercase()
        var size = 4f
        while (size > 2.5f && name.split(' ').any { px.fineWidth(it, size) > maxW }) size -= 0.5f
        // a word too long even at the smallest size breaks with a hyphen
        val lines = wrapFine(name, size, maxW).flatMap { line -> if (px.fineWidth(line, size) <= maxW) listOf(line) else hyphenate(line, size, maxW) }
        cachedSideRaw = rawName
        cachedSideMaxW = maxW
        cachedSideSize = size
        cachedSideLines = lines
    }

    /** Level plaque and death counter stacked in a narrow side column. */
    private fun sidePills(game: Game, col: Hit) {
        val x = col.x.toFloat()
        val w = col.w.toFloat()
        val cx = x + w / 2
        val maxW = w - 8
        refreshSideTitle(game.level.name.toString(), maxW)
        val size = cachedSideSize
        val lines = cachedSideLines
        val lh = size * 1.3f
        // a rematch round gets its own line under the name, so the level number keeps its full width
        val roundLine = if (game.round > 0) "${Txt.round} ${game.round + 1}" else null
        val bh = (17f + lines.size * lh + 3 + (if (roundLine != null) 7 else 0)).roundToInt().toFloat()
        var y = col.y.toFloat()
        plaque(x, y, w, bh)
        // little horns on top of the plaque
        val hx = cx.roundToInt().toFloat()
        rect(hx - 6, y - 3, 2f, 3f, INK); rect(hx - 5, y - 4, 1f, 2f, INK); rect(hx - 5, y - 2, 1f, 2f, BONE)
        rect(hx + 4, y - 3, 2f, 3f, INK); rect(hx + 4, y - 4, 1f, 2f, INK); rect(hx + 4, y - 2, 1f, 2f, BONE)
        val label = game.levelLabel
        var ls = 9f
        while (ls > 6f && textWidth(label, ls) > w - 6) ls -= 0.5f
        say(label, cx, y + 8.5f, ls, GOLD_HI, Paint.Align.CENTER, GOLD_LO)
        rect(x + 5, y + 15, w - 10, 1f, GOLD_LO2)
        lines.forEachIndexed { i, s -> say(s, cx, y + 17.5f + lh / 2 + i * lh, size, CREAM, Paint.Align.CENTER) }
        roundLine?.let { say(it, cx, y + 17.5f + lines.size * lh + 3, 3.5f, DEVIL_RED, Paint.Align.CENTER) }
        y += bh + 6
        val dLabel = game.deaths.toString()
        val cw = 9 + textWidth(dLabel, 5f)
        val dx = (cx - cw / 2).roundToInt().toFloat()
        box(x, y, w, 12f, RED_BTN, RED_BTN_HI)
        rect(x, y + 11, w, 1f, DEVIL_RED_LO)
        lc.drawBitmap(Icons.skull, dx, y + 3.5f, null)
        say(dLabel, dx + 9, y + 6.3f, 5f)
    }

    private fun infinityIcon(x: Float, y: Float, color: Int) {
        for (r in INFINITY.indices) {
            val row = INFINITY[r]
            for (c in row.indices) if (row[c] == '#') rect(x + c, y + r, 1f, 1f, color)
        }
    }

    private fun heartIcon(x: Float, y: Float, filled: Boolean, pulse: Boolean = false) {
        val color = when {
            !filled -> VELVET_LO
            pulse -> RED_BTN_HI
            else -> DEVIL_RED
        }
        val yy = if (filled && pulse) y - 1f else y
        for (r in HEART.indices) {
            val row = HEART[r]
            for (c in row.indices) if (row[c] == '#') rect(x + c, yy + r, 1f, 1f, color)
        }
        if (filled) rect(x + 1, yy + 1, 1f, 1f, WHITE)
    }

    private fun fitFine(s: String, size: Float, maxW: Float): String {
        if (px.fineWidth(s, size) <= maxW) return s
        var n = s.length - 1
        while (n > 1 && px.fineWidth(s.take(n) + "..", size) > maxW) n--
        return if (n > 1) s.take(n) + ".." else s.take(1)
    }

    private var cachedEPillFloor = -1
    private var cachedEPillRaw = ""
    private var cachedEPillMaxW = -1f
    private var cachedEPillShown = ""
    private var cachedEPillSize = 5f
    private var cachedEPillW = 0f

    /** TOP/OVERLAY Endless HUD: floor + level name pill, 5 life hearts, and active mutator badge. */
    private fun endlessPillRow(game: Game, l: Layout) {
        val run = game.endless ?: return
        val stage = run.current
        val x = l.pills.x.toFloat()
        val y = l.pills.y.toFloat()
        val livesW = 37f
        val hasMutator = stage.mutator != EndlessMutator.NONE
        val badge = if (hasMutator) stage.mutator.badge.toString() else ""
        val badgeW = if (hasMutator) px.fineWidth(badge, 4.5f) + 8f else 0f
        val rightSpace = livesW + 4f + if (hasMutator) badgeW + 4f else 0f
        val maxFloorW = (l.frame.x - 4f - x - rightSpace).coerceAtLeast(32f)
        val rawName = stage.level.name.toString()
        if (stage.floor != cachedEPillFloor || rawName != cachedEPillRaw || maxFloorW != cachedEPillMaxW) {
            cachedEPillFloor = stage.floor; cachedEPillRaw = rawName; cachedEPillMaxW = maxFloorW
            val raw = "${stage.floor} · ${rawName.uppercase()}"
            var size = 5f
            while (size > 2.5f && 15f + px.fineWidth(raw, size) + 4f > maxFloorW) size -= 0.5f
            val textMaxW = (maxFloorW - 19f).coerceAtLeast(10f)
            val shown = fitFine(raw, size, textMaxW)
            cachedEPillShown = shown
            cachedEPillSize = size
            cachedEPillW = (15f + px.fineWidth(shown, size) + 4f).coerceAtMost(maxFloorW)
        }
        box(x, y, cachedEPillW, 12f, PLUM, PLUM_HI)
        infinityIcon(x + 4f, y + 3.5f, GOLD_HI)
        say(cachedEPillShown, x + 15f, y + 6.3f, cachedEPillSize)

        val lx = x + cachedEPillW + 4f
        val lowPulse = run.lives == 1 && ((game.time * 5f).toInt() and 1 == 0)
        box(lx, y, livesW, 12f, PLUM, PLUM_HI)
        for (i in 0 until EndlessRun.MAX_LIVES) heartIcon(lx + 4f + i * 6f, y + 3.5f, i < run.lives, lowPulse && i == 0)

        if (hasMutator) {
            val mx = lx + livesW + 4f
            box(mx, y, badgeW, 12f, GOLD_LO2, GOLD)
            say(badge, mx + badgeW / 2f, y + 6.3f, 4.5f, CREAM, Paint.Align.CENTER)
        }
    }

    /** SIDE Endless HUD: floor plaque, life hearts, and optional mutator badge in the left column. */
    private fun endlessSidePills(game: Game, col: Hit) {
        val run = game.endless ?: return
        val stage = run.current
        val x = col.x.toFloat()
        val w = col.w.toFloat()
        val cx = x + w / 2f
        val maxW = w - 8
        refreshSideTitle(stage.level.name.toString(), maxW)
        val size = cachedSideSize
        val lines = cachedSideLines
        val lh = size * 1.3f
        val dailyTag = if (run.isDaily) Txt.daily.toString().uppercase() else null
        val bh = (17f + lines.size * lh + 3 + (if (dailyTag != null) 7 else 0)).roundToInt().toFloat()
        var y = col.y.toFloat()
        plaque(x, y, w, bh)
        val hx = cx.roundToInt().toFloat()
        rect(hx - 6, y - 3, 2f, 3f, INK); rect(hx - 5, y - 4, 1f, 2f, INK); rect(hx - 5, y - 2, 1f, 2f, BONE)
        rect(hx + 4, y - 3, 2f, 3f, INK); rect(hx + 4, y - 4, 1f, 2f, INK); rect(hx + 4, y - 2, 1f, 2f, BONE)
        val floorStr = stage.floor.toString()
        var ls = 8.5f
        while (ls > 5.5f && 11f + textWidth(floorStr, ls) > w - 6f) ls -= 0.5f
        val headerW = 11f + textWidth(floorStr, ls)
        val hx0 = (cx - headerW / 2f).roundToInt().toFloat()
        infinityIcon(hx0, y + 6f, GOLD_HI)
        say(floorStr, hx0 + 11f, y + 8.5f, ls, GOLD_HI, Paint.Align.LEFT, GOLD_LO)
        rect(x + 5, y + 15, w - 10, 1f, GOLD_LO2)
        lines.forEachIndexed { i, s -> say(s, cx, y + 17.5f + lh / 2 + i * lh, size, CREAM, Paint.Align.CENTER) }
        dailyTag?.let {
            var ds = 3.5f
            while (ds > 2.5f && px.fineWidth(it, ds) > maxW) ds -= 0.5f
            say(it, cx, y + 17.5f + lines.size * lh + 3, ds, GOLD_HI, Paint.Align.CENTER)
        }
        y += bh + 5f

        val lowPulse = run.lives == 1 && ((game.time * 5f).toInt() and 1 == 0)
        box(x, y, w, 12f, PLUM, PLUM_HI)
        if (w >= 33f) {
            val startX = (cx - 14.5f).roundToInt().toFloat()
            for (i in 0 until EndlessRun.MAX_LIVES) heartIcon(startX + i * 6f, y + 3.5f, i < run.lives, lowPulse && i == 0)
        } else {
            val lText = "${run.lives}/${EndlessRun.MAX_LIVES}"
            val lw = 7f + textWidth(lText, 4.5f)
            val lx0 = (cx - lw / 2f).roundToInt().toFloat()
            heartIcon(lx0, y + 3.5f, run.lives > 0, lowPulse)
            say(lText, lx0 + 7f, y + 6.3f, 4.5f, CREAM)
        }
        y += 16f

        if (stage.mutator != EndlessMutator.NONE) {
            val badge = stage.mutator.badge.toString()
            var bs = 4.5f
            while (bs > 2.5f && px.fineWidth(badge, bs) > w - 4f) bs -= 0.5f
            box(x, y, w, 12f, GOLD_LO2, GOLD)
            say(badge, cx, y + 6.3f, bs, CREAM, Paint.Align.CENTER)
        }
    }

    internal fun hyphenate(word: String, size: Float, maxW: Float): List<String> {
        val out = ArrayList<String>()
        var rest = word
        fun isVowel(c: Char) = c.lowercaseChar() in "aeiouyäöü"
        fun isConsonant(c: Char) = c.isLetter() && !isVowel(c)
        fun inseparable(i: Int): Boolean {
            if (i <= 0 || i >= rest.length) return false
            if (i >= 2 && rest.substring(i - 2, i + 1).lowercase() == "sch") return true
            if (i + 2 <= rest.length && rest.substring(i - 1, i + 2).lowercase() == "sch") return true
            return rest.substring(i - 1, i + 1).lowercase() in DIGRAPHS
        }
        while (px.fineWidth(rest, size) > maxW && rest.length > 2) {
            var n = rest.length - 1
            while (n > 1 && px.fineWidth(rest.take(n) + "-", size) > maxW) n--
            // If rest[n] is already a hyphen, break right after it with no extra '-' (width already checked for n + '-')
            if (n >= 1 && n + 1 < rest.length && rest[n] == '-') {
                out += rest.take(n + 1)
                rest = rest.drop(n + 1)
                continue
            }
            val trail = rest.takeLastWhile { !it.isLetter() }.length
            val letterLimit = min(n, rest.length - trail - 2).coerceAtLeast(1)
            // Existing hyphen inside 2..letterLimit (never split a leading '-' alone)
            val existing = if (letterLimit >= 2) (2..letterLimit).lastOrNull { rest[it - 1] == '-' } else null
            if (existing != null) {
                out += rest.take(existing)
                rest = rest.drop(existing)
                continue
            }
            val lo = max(2, n - 4)
            var ccCut = -1
            var cvCut = -1
            for (i in letterLimit downTo lo) {
                if (inseparable(i)) continue
                if (ccCut < 0 && isConsonant(rest[i - 1]) && isConsonant(rest[i])) ccCut = i
                if (cvCut < 0 && isVowel(rest[i - 1]) && isConsonant(rest[i]) && i + 1 < rest.length && isVowel(rest[i + 1])) cvCut = i
            }
            var cut = when {
                ccCut >= 0 -> ccCut
                cvCut >= 0 -> cvCut
                n >= rest.length - trail - 1 && n > 2 -> (rest.length - trail - 2).coerceIn(2, n)
                else -> n
            }
            while (cut > 2 && (inseparable(cut) || !rest[cut - 1].isLetter())) cut--
            out += rest.take(cut) + "-"
            rest = rest.drop(cut)
        }
        out += rest
        return out
    }

    /** Velvet panel in a beveled gold frame. */
    private fun plaque(x: Float, y: Float, w: Float, h: Float) {
        rect(x + 2, y + 2, w, h, SHADOW)
        rect(x - 1, y, w + 2, h, INK); rect(x, y - 1, w, h + 2, INK)
        rect(x, y, w, h, GOLD); rect(x, y, w, 1f, GOLD_HI); rect(x, y, 1f, h, GOLD_HI)
        rect(x, y + h - 1, w, 1f, GOLD_LO); rect(x + w - 1, y, 1f, h, GOLD_LO)
        rect(x + 2, y + 2, w - 4, h - 4, VELVET)
        rect(x + 2, y + 2, w - 4, 1f, INK); rect(x + 2, y + 2, 1f, h - 4, INK)
        rect(x + 2, y + h * 0.6f, w - 4, h * 0.4f - 2, VELVET_LO)
        rect(x + 1, y + 1, 1f, 1f, GOLD_SPARK)
    }

    private var headerBmp: Bitmap? = null
    private var headerLw = -1
    private var headerFy = -1
    private var headerFx = -1

    /** TOP mode: the band above the playfield is a croupier's table edge: velvet with a diamond weave and a gold rail. */
    private fun header(l: Layout) {
        if (headerBmp == null || headerLw != l.lw || headerFy != l.fy || headerFx != l.fx) {
            val w = l.lw
            val h = l.fy
            val out = IntArray(w * h)
            for (y in 0 until h) for (x in 0 until w) {
                val v = y / h.toFloat()
                var c = if (v * 1.3f > bayer(x shr 1, y shr 1)) VELVET else VELVET_LO
                val dx = Math.floorMod(x - l.fx, 12)
                val dy = Math.floorMod(y, 12)
                if (dx == dy || dx == 12 - dy) c = if (c == VELVET) 0xFF4A1636.toInt() else VELVET
                if (dx == 0 && dy == 0) c = GOLD_LO2
                val r = h - 1 - y
                c = when (r) {
                    0 -> INK; 1 -> GOLD_LO; 2 -> GOLD; 3 -> GOLD_HI; 4 -> INK
                    5, 6 -> if ((x + r) % 2 == 0) INK else c
                    else -> c
                }
                if (r in 1..3 && Math.floorMod(x - l.fx, 16) == 8) c = if (r == 3) GOLD_SPARK else if (r == 2) GOLD_HI else GOLD_LO2
                out[y * w + x] = c
            }
            headerBmp = Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
            headerLw = l.lw
            headerFy = l.fy
            headerFx = l.fx
        }
        lc.drawBitmap(headerBmp!!, 0f, 0f, null)
    }

    // ---------- trap card (screen pixels) ----------

    fun flyingCard(canvas: Canvas, game: Game, card: Card, l: Layout) {
        val sc = l.sc.toFloat()
        val age = game.cardAge
        val f = min(1f, age / 0.55f)
        // a bluff stays a little longer: it turns over at BLUFF_FLIP and the BLUFF side gets its moment
        val life = Game.CARD_LIFE + if (game.cardBluff) Game.BLUFF_FLIP else 0f
        val out = age > life - 0.4f
        val fade = if (out) max(0f, (life - age) / 0.4f) else 1f
        val fr = l.frame
        val sx = fr.x + fr.w / 2f
        val sy = fr.y + fr.h / 2f
        // settle high and to the side of the player, then fade to a ghost: the trap below must stay readable
        val side = game.cardSlotSide()
        val lift = game.cardSlotLift()
        val tx = l.fx + 128f + side * CardSlot.SIDE * TS
        val ty = l.fy + 52f + lift * TS
        val k = min(1f, f * 1.4f)
        val cx = (sx + (tx - sx) * k) * sc
        val cy = (sy + (ty - sy) * k - sin(k * PI.toFloat()) * 18f) * sc
        // the flip in: back to front; a bluff flips once more, front to back, at BLUFF_FLIP
        val turn = if (game.cardBluff) ((age - Game.BLUFF_FLIP) / FLIP_TIME).coerceIn(0f, 1f) else 0f
        val angle = PI.toFloat() * (1 - f) + PI.toFloat() * turn
        val front = angle < PI.toFloat() / 2
        val revealed = turn >= 0.5f
        val s = (if (out) 1f + (1f - fade) * 0.3f else 0.4f + 0.6f * k) * CARD_SCALE
        val solid = if (game.cardBluff) Game.BLUFF_FLIP + FLIP_TIME + 0.5f else CARD_SOLID
        val ghost = if (age < solid) 1f else max(CARD_GHOST, 1f - (age - solid) / CARD_FADE * (1f - CARD_GHOST))
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(((sin(game.time * 2.4f) * 0.05f - 0.05f + (1 - f) * 0.6f) * 180f / PI.toFloat()))
        canvas.scale(max(0.03f, abs(cos(angle))) * s, s)
        drawCardFace(canvas, sc, card, front, (fade * ghost * 255).toInt(), game.cardDeaths(card), compact = true, stamp = if (revealed) Txt.bluff.toString() else null)
        canvas.restore()
    }

    fun bigCard(canvas: Canvas, game: Game, card: Card, l: Layout) {
        val sc = l.sc.toFloat()
        fill.color = 0xB0000000.toInt()
        canvas.drawRect(0f, 0f, l.lw * sc, l.lh * sc, fill)
        // the card moves left; the panel on its right says plainly what the trap does
        canvas.save()
        canvas.translate((l.sx + 80f) * sc, (l.sy + 72f) * sc)
        canvas.scale(1.9f, 1.9f)
        drawCardFace(canvas, sc, card, true, 255, game.cardDeaths(card), compact = false)
        canvas.restore()
        howPanel(canvas, sc, card, l.sx + 132f, l.sy + 72f)
        val found = Card.entries.filter { game.cardFound(it) }
        if (found.size > 1) {
            val idx = found.indexOf(card) + 1
            val px0 = (l.sx + 146f) * sc
            val px1 = (l.sx + 230f) * sc
            val py0 = (l.sy + 111f) * sc
            val py1 = (l.sy + 125f) * sc
            fill.color = INK
            canvas.drawRoundRect(px0 - sc, py0 - sc, px1 + sc, py1 + sc, 3 * sc, 3 * sc, fill)
            fill.color = PLUM
            canvas.drawRoundRect(px0, py0, px1, py1, 2 * sc, 2 * sc, fill)
            fill.color = GOLD
            canvas.drawRect(px0 + 2 * sc, py0, px1 - 2 * sc, py0 + sc, fill)
            fill.color = GOLD_LO2
            canvas.drawRect(px0 + 2 * sc, py1 - sc, px1 - 2 * sc, py1, fill)
            val cx = (px0 + px1) / 2f
            val cy = (py0 + py1) / 2f + 1.6f * sc
            text.textSize = 4.8f * sc
            text.textAlign = Paint.Align.CENTER
            text.color = GOLD_HI
            canvas.drawText("<", px0 + 11f * sc, cy, text)
            canvas.drawText(">", px1 - 11f * sc, cy, text)
            text.color = CREAM
            canvas.drawText("$idx/${found.size}", cx, cy, text)
        }
    }

    /** [Card.how] wrapped to the album panel, in the current language. */
    internal fun howLines(card: Card): List<String> = wrapFine(card.how.toString(), HOW_SIZE, HOW_W - 12f)

    /** Flavor text wrapped to the zoomed card's inner border (34 logical px), stepping down from 3.1 to 2.6 if needed. */
    internal fun flavorLayout(raw: String): Pair<Float, List<String>> {
        var fs = 3.1f
        var lines = wrapFine(raw, fs, 34f)
        if (lines.size > 2 || lines.any { px.fineWidth(it, fs) > 34f }) {
            fs = 2.6f
            lines = wrapFine(raw, fs, 34f)
        }
        return fs to lines
    }

    /** Dark plate, [HOW_W] wide and centered on [cy], with the card's [Card.how] line in big type. */
    private fun howPanel(canvas: Canvas, sc: Float, card: Card, x: Float, cy: Float) {
        val lines = howLines(card)
        val lh = HOW_SIZE * 1.35f
        val h = 18f + lines.size * lh
        val y = (cy - h / 2).roundToInt().toFloat()
        fill.color = INK
        canvas.drawRoundRect((x - 1) * sc, (y - 1) * sc, (x + HOW_W + 1) * sc, (y + h + 1) * sc, 3 * sc, 3 * sc, fill)
        fill.color = PLUM
        canvas.drawRoundRect(x * sc, y * sc, (x + HOW_W) * sc, (y + h) * sc, 2 * sc, 2 * sc, fill)
        fill.color = GOLD_LO2
        canvas.drawRect((x + 6) * sc, (y + 11) * sc, (x + HOW_W - 6) * sc, (y + 12) * sc, fill)
        text.textAlign = Paint.Align.CENTER
        text.color = GOLD_HI; text.textSize = 4.5f * sc
        canvas.drawText(Txt.cardHow.toString(), (x + HOW_W / 2) * sc, (y + 7.6f) * sc, text)
        text.color = CREAM; text.textSize = HOW_SIZE * sc
        lines.forEachIndexed { i, s -> canvas.drawText(s, (x + HOW_W / 2) * sc, (y + 15f + lh * 0.7f + i * lh) * sc, text) }
    }

    /** Card centered at the origin, 44×60 logical pixels. */
    private fun drawCardFace(canvas: Canvas, sc: Float, card: Card, front: Boolean, alpha: Int, deaths: Int, compact: Boolean, stamp: String? = null) {
        val cw = 44 * sc
        val ch = 60 * sc
        fun r(x: Float, y: Float, w: Float, h: Float, color: Int, rad: Float = 0f) {
            fill.color = color; fill.alpha = (Color.alpha(color) * alpha / 255)
            if (rad > 0) canvas.drawRoundRect(x, y, x + w, y + h, rad, rad, fill) else canvas.drawRect(x, y, x + w, y + h, fill)
        }
        r(-cw / 2 + 4 * sc, -ch / 2 + 5 * sc, cw, ch, 0x99000000.toInt(), 4 * sc)
        r(-cw / 2 - sc, -ch / 2 - sc, cw + 2 * sc, ch + 2 * sc, INK, 5 * sc)
        blit.alpha = alpha
        if (front) {
            r(-cw / 2, -ch / 2, cw, ch, if (card.rarity == Rarity.LEGENDARY) CARD_GOLD else CARD_CREAM, 4 * sc)
            val border = when (card.rarity) { Rarity.COMMON -> CARD_EDGE; Rarity.RARE -> TEAL; Rarity.LEGENDARY -> GOLD }
            fill.style = Paint.Style.STROKE; fill.strokeWidth = sc
            r(-cw / 2 + 3 * sc, -ch / 2 + 3 * sc, cw - 6 * sc, ch - 6 * sc, border)
            fill.style = Paint.Style.FILL
            r(-cw / 2 + 5 * sc, -ch / 2 + 5 * sc, cw - 10 * sc, 8 * sc, if (card.rarity == Rarity.LEGENDARY) RED_BTN else INK)
            text.textAlign = Paint.Align.CENTER
            text.color = CARD_CREAM; text.alpha = alpha; text.textSize = 4.2f * sc
            canvas.drawText(if (compact) Txt.trap.toString() else card.rarity.label.toString().uppercase(), 0f, -ch / 2 + 10.6f * sc, text)
            if (compact) {
                dst.set(-11 * sc, -15 * sc, 11 * sc, 7 * sc)
                canvas.drawBitmap(Icons.card(card), null, dst, blit)
                val title = card.title.toString().uppercase()
                var ts = 5f
                while (ts > 3.2f && px.fineWidth(title, ts) > 36f) ts -= 0.3f
                text.color = INK; text.alpha = alpha; text.textSize = ts * sc
                canvas.drawText(title, 0f, 13.5f * sc, text)
            } else {
                dst.set(-10 * sc, -15.5f * sc, 10 * sc, 4.5f * sc)
                canvas.drawBitmap(Icons.card(card), null, dst, blit)
                val title = card.title.toString().uppercase()
                var ts = 5f
                while (ts > 3.2f && px.fineWidth(title, ts) > 36f) ts -= 0.3f
                text.color = INK; text.alpha = alpha; text.textSize = ts * sc
                canvas.drawText(title, 0f, 10.6f * sc, text)
                val (fs, flavorLines) = flavorLayout(card.flavor.toString())
                val step = if (flavorLines.size > 2) 3.2f else 3.7f
                val startY = if (flavorLines.size > 2) 14.3f else 15.0f
                text.textSize = fs * sc
                flavorLines.forEachIndexed { i, l -> canvas.drawText(l, 0f, (startY + i * step) * sc, text) }
            }
            text.textSize = 3.2f * sc
            text.alpha = (alpha * 0.7f).toInt()
            canvas.drawText(Txt.caught.toString().replace("%d", deaths.toString()), 0f, ch / 2 - 4.8f * sc, text)
        } else {
            r(-cw / 2, -ch / 2, cw, ch, CARD_BACK, 4 * sc)
            fill.style = Paint.Style.STROKE; fill.strokeWidth = 2 * sc
            r(-cw / 2 + 4 * sc, -ch / 2 + 4 * sc, cw - 8 * sc, ch - 8 * sc, GOLD)
            fill.style = Paint.Style.FILL
            dst.set(-10 * sc, -10 * sc, 10 * sc, 10 * sc)
            canvas.drawBitmap(Icons.back, null, dst, blit)
            if (stamp != null) {
                // a red rubber stamp across the back
                canvas.save()
                canvas.rotate(-14f)
                r(-cw / 2 - 2 * sc, -6 * sc, cw + 4 * sc, 12 * sc, INK)
                r(-cw / 2 - 1 * sc, -5 * sc, cw + 2 * sc, 10 * sc, RED_BTN)
                text.textAlign = Paint.Align.CENTER
                text.color = CARD_CREAM; text.alpha = alpha; text.textSize = 8f * sc
                canvas.drawText(stamp, 0f, 3f * sc, text)
                canvas.restore()
            }
        }
        blit.alpha = 255
        text.alpha = 255
    }

    // ---------- screens (stage coordinates) ----------

    private var stripBmp: Bitmap? = null
    private var stripTheme: Theme? = null
    private val stripFor = IntArray(4)

    /** Gold floor strip at the stage bottom, stretched across the canvas, with rock below it. */
    fun floorStrip(l: Layout, theme: Theme = Themes.HELL) {
        if (stripBmp == null || stripTheme !== theme || stripFor[0] != l.lw || stripFor[1] != l.lh || stripFor[2] != l.sx || stripFor[3] != l.sy) {
            val c0 = -((l.sx + TS - 1) / TS) - 1
            val gw = (l.lw - l.sx) / TS + 2 - c0
            val ox = l.sx + c0 * TS
            val y = l.sy + 136
            val out = IntArray(l.lw * l.lh)
            Masonry.bake(out, l.lw, l.lh, ox, y, IntArray(gw) { 1 }, gw, 1, c0, 17, false, theme.stone)
            val rockH = l.lh - (y + TS)
            if (rockH > 0) {
                val rh = (rockH + TS - 1) / TS
                Masonry.bake(out, l.lw, l.lh, ox, y + TS, IntArray(gw * rh) { 1 }, gw, rh, c0, 18, true, theme.rock)
            }
            stripTheme = theme
            stripBmp = Bitmap.createBitmap(out, l.lw, l.lh, Bitmap.Config.ARGB_8888)
            stripFor[0] = l.lw; stripFor[1] = l.lh; stripFor[2] = l.sx; stripFor[3] = l.sy
        }
        lc.drawBitmap(stripBmp!!, 0f, 0f, null)
    }

    private inline fun stage(l: Layout, s: Screen, block: () -> Unit) = px.at(l.stageX(s), l.stageY(s), block)

    private var backdrop: Bitmap? = null
    private var backdropSy = Int.MIN_VALUE
    private var cachedDayKey = ""
    private var cachedDayCheckMs = 0L
    private fun todayKey(): String {
        val now = System.currentTimeMillis()
        if (cachedDayKey.isEmpty() || now - cachedDayCheckMs > 30_000L) {
            cachedDayKey = EndlessRun.dailyDateKey()
            cachedDayCheckMs = now
        }
        return cachedDayKey
    }
    private var chipDays = 0
    private var chipGerman = false
    private var chipText = ""
    /** The running day streak, as a small tag right of the DAILY button. */
    private fun titleDayChip(days: Int) {
        if (days <= 0) return
        if (days != chipDays || Lang.german != chipGerman) {
            chipDays = days; chipGerman = Lang.german
            chipText = if (days == 1) Txt.titleDayOne.toString() else Txt.titleDays.toString().replace("%d", days.toString())
        }
        val x = Ui.titleDaily.x + Ui.titleDaily.w + 4f
        val y = Ui.titleDaily.y + 2f
        val w = px.fineWidth(chipText, 4f).roundToInt() + 6f
        rect(x - 1f, y - 1f, w + 2f, 12f, INK)
        rect(x, y, w, 10f, PLUM)
        rect(x, y, w, 1f, GOLD)
        say(chipText, x + w / 2f, y + 5.5f, 4f, GOLD_HI, Paint.Align.CENTER)
    }

    private var dayDays = -1
    private var dayKept = false
    private var dayGerman = false
    private var dayText = ""
    /** Daily game-over: the day streak (with what's at stake while today isn't counted) and SHARE. */
    private fun dailyRow(game: Game, date: String) {
        val days = game.dayStreak(date)
        val kept = game.dayStreakKept(date)
        if (days != dayDays || kept != dayKept || Lang.german != dayGerman) {
            dayDays = days; dayKept = kept; dayGerman = Lang.german
            dayText = if (days > 0) DailyShare.dayLine(days) else ""
        }
        val cx = 112f
        val hit = game.shareHit
        val cy = hit.y + hit.h / 2f + 0.5f
        if (days > 0) {
            if (kept) say(dayText, cx, cy, 4.5f, GOLD_HI, Paint.Align.CENTER, INK)
            else {
                say(dayText, cx, cy - 3f, 4.5f, GOLD_HI, Paint.Align.CENTER, INK)
                say(Txt.dayAtRisk.toString(), cx, cy + 3.5f, 3.5f, CREAM, Paint.Align.CENTER, INK)
            }
        }
        button(hit, Txt.share.toString(), false)
    }

    private val mephiLogo by lazy { Logo(px, "MEPHI", GOLD, GOLD_MID, GOLD_HI, GOLD_LO2, GOLD_LO, 0xFF5A2A10.toInt()) }
    private val daemonLogo by lazy { Logo(px, "DAEMON", DEVIL_RED, 0xFFFF5E74.toInt(), 0xFFFF9DAA.toInt(), 0xFFA8203A.toInt(), DEVIL_RED_LO, 0xFF420814.toInt()) }

    fun title(game: Game, l: Layout) {
        val t = game.time
        val bdW = l.lw + 2 * WorldPainter.PARALLAX
        val bd = backdrop?.takeIf { it.width == bdW && it.height == l.lh && backdropSy == l.sy }
            ?: Fx.backdrop(bdW, l.lh, l.sy + 136).also { backdrop = it; backdropSy = l.sy }
        lc.drawBitmap(bd, (-WorldPainter.PARALLAX + sin(t * 0.21f) * 12f).roundToInt().toFloat(), 0f, null)
        floorStrip(l)
        stage(l, Screen.TITLE) {
            val lockHint = !game.endlessUnlocked && game.titleLockAge < TITLE_LOCK_HINT
            mephiLogo.draw(lc, 16f, 21f + (sin(t * 1.7f) * 0.7f).roundToInt(), t)
            say("THE", 18f, 46.5f, 4f, CREAM)
            daemonLogo.draw(lc, 16f, 52f + (sin(t * 1.7f + 1.4f) * 0.7f).roundToInt(), t - 0.6f)
            val subText = when {
                lockHint -> Txt.endlessLockedHint.toString().replace("%d", Levels.all.size.toString())
                game.endlessUnlocked -> "ROOT # · ${Txt.tap}"
                else -> Txt.tap.toString()
            }
            var subSize = 5.5f
            while (subSize > 4f && textWidth(subText, subSize) > 144f) subSize -= 0.5f
            val subColor = when {
                lockHint -> GOLD_HI
                game.endlessUnlocked -> if ((t * 2).toInt() % 2 == 0) MINT else CREAM
                else -> if ((t * 2).toInt() % 2 == 0) CREAM else 0xFFB9A6CF.toInt()
            }
            say(subText, 20f, 82f, subSize, subColor)
            devilFrame(175f, 25f, 62f, if ((t % 6f) < 1.2f || lockHint) Mood.LAUGH else Mood.GRIN, t, spriteScale = 2)
            button(Ui.titlePlay, Txt.play.toString(), true)
            if (game.endlessUnlocked) {
                val eLabel = if (game.endlessBestStreak > 0) "${Txt.endless} · ${game.endlessBestStreak}" else Txt.endless.toString()
                button(Ui.titleEndless, eLabel, false)
            } else lockedButton(Ui.titleEndless, Txt.endless.toString())
            button(Ui.titleAlbum, "${Txt.album} ${Card.entries.count { game.cardFound(it) }}/${Card.entries.size}", false)
            if (game.endlessUnlocked) {
                val todayBest = if (game.dailyBestDate == todayKey()) game.dailyBestStreak else 0
                val dLabel = if (todayBest > 0) "${Txt.daily} · $todayBest" else Txt.daily.toString()
                button(Ui.titleDaily, dLabel, false)
            } else lockedButton(Ui.titleDaily, Txt.daily.toString())
            if (game.endlessUnlocked) titleDayChip(game.dayStreak(todayKey()))
            box(Ui.sound, PLUM, PLUM_HI)
            val sLabel = if (game.soundOn) Txt.soundOn.toString() else Txt.soundOff.toString()
            var ss = 4f
            while (ss > 3f && px.fineWidth(sLabel, ss) > Ui.sound.w - 4f) ss -= 0.5f
            say(sLabel, Ui.sound.x + Ui.sound.w / 2f, Ui.sound.y + 6.3f, ss, CREAM, Paint.Align.CENTER)
            // Bevel patrols back and forth with brief edge look-arounds and an occasional cheerful hop
            val span = 200f
            val pause = 10f
            val leg = span + 2f * pause
            val phase = (t * 18f + 40f) % (2f * leg)
            val goingRight = phase < leg
            val raw = if (goingRight) phase - pause else 2f * leg - phase - pause
            val idling = raw < 0f || raw > span
            val bx = (24f + raw.coerceIn(0f, span)).roundToInt().toFloat()
            val hopCycle = t % 4.6f
            val airborne = !idling && hopCycle in 2.6f..3.02f
            val squashed = !idling && hopCycle in 3.02f..3.12f
            val hopF = if (airborne) (hopCycle - 2.6f) / 0.42f else 0f
            val hopY = if (airborne) (4f * hopF * (1f - hopF) * 7f).roundToInt() else 0
            val bob = if (!idling && !airborne && sin(t * 16f) > 0.2f) 1 else 0
            val pw = when { airborne -> 5f; squashed -> 7f; else -> 6f }
            val ph = when { airborne -> 8f; squashed -> 6f; else -> 7f }
            val drawX = (bx + (6f - pw) / 2f).roundToInt().toFloat()
            val by = (136f - ph - hopY - bob).roundToInt().toFloat()
            rect(drawX + 2, by + 2, pw, ph, SHADOW)
            rect(drawX - 1, by, pw + 2, ph, HERO_OUT); rect(drawX, by - 1, pw, ph + 2, HERO_OUT)
            rect(drawX, by, pw, ph, MINT); rect(drawX, by, pw, 1f, MINT_HI); rect(drawX, by, 1f, ph, MINT_HI)
            rect(drawX, by + ph - 1, pw, 1f, MINT_LO); rect(drawX + pw - 1, by + 1, 1f, ph - 1, MINT_LO); rect(drawX, by, 1f, 1f, WHITE)
            if ((t + 0.4f) % 2.9f < 0.12f) {
                if (pw <= 5f) {
                    rect(drawX + 1, by + 3, 1f, 1f, HERO_OUT); rect(drawX + 3, by + 3, 1f, 1f, HERO_OUT)
                } else {
                    rect(drawX + 1, by + 3, 2f, 1f, HERO_OUT); rect(drawX + pw - 3, by + 3, 2f, 1f, HERO_OUT)
                }
            } else {
                val look = if (idling) ((t * 2.5f).toInt() and 1) else if (goingRight) 1 else 0
                val up = if (airborne && hopF < 0.5f) 0 else 1
                if (pw <= 5f) {
                    rect(drawX + 1, by + 2, 1f, 2f, WHITE); rect(drawX + 3, by + 2, 1f, 2f, WHITE)
                    rect(drawX + 1, by + 2 + up, 1f, 1f, DOOR_DARK); rect(drawX + 3, by + 2 + up, 1f, 1f, DOOR_DARK)
                } else {
                    rect(drawX + 1, by + 2, 2f, 2f, WHITE); rect(drawX + pw - 3, by + 2, 2f, 2f, WHITE)
                    rect(drawX + 1 + look, by + 2 + up, 1f, 1f, DOOR_DARK); rect(drawX + pw - 3 + look, by + 2 + up, 1f, 1f, DOOR_DARK)
                }
            }
        }
    }

    private var selTheme: Theme? = null
    private var selBackdrop: Backdrop? = null

    /** Draws a world's drifting far scenery and blinking LEDs at full canvas height (reused by Select and World Intro). */
    fun drawWorldBackdrop(theme: Theme, t: Float, l: Layout) {
        if (theme === Themes.HELL) return
        val width = l.lw + 2 * WorldPainter.PARALLAX
        val bd = selBackdrop?.takeIf { selTheme === theme && it.bmp.width == width && it.bmp.height == l.lh }
            ?: theme.build(width, l.lh).also { selBackdrop = it; selTheme = theme }
        val dx = (-WorldPainter.PARALLAX + sin(t * 0.21f) * 12f).roundToInt()
        lc.drawBitmap(bd.bmp, dx.toFloat(), 0f, null)
        val leds = bd.leds
        for (i in 0 until leds.size / 4) {
            if (((t * 0.22f + leds[4 * i + 3] / 256f) % 1f) > 0.66f) continue
            rect((leds[4 * i] + dx).toFloat(), leds[4 * i + 1].toFloat(), 1f, 1f, leds[4 * i + 2])
        }
    }

    /** The shown world's far scenery behind the level select, drifting like the title's; hell keeps the swirl. */
    private fun worldBackdrop(game: Game, l: Layout) {
        val theme = Themes.of(game.selWorld.number, game.selPage * Ui.PAGE + 1)
        if (theme === Themes.HELL) return
        drawWorldBackdrop(theme, game.time, l)
        if (theme.fire) Fx.embers(px, l.lw, l.lh, game.time, 0f, theme.embers)
    }

    fun select(game: Game, l: Layout) {
        worldBackdrop(game, l)
        floorStrip(l, Themes.of(game.selWorld.number, game.selPage * Ui.PAGE + 1))
        stage(l, Screen.SELECT) {
            val t = game.time
            button(Ui.back, "<", false)
            val n = Worlds.all.size
            Worlds.all.forEachIndexed { k, w -> worldTab(game, w, Ui.worldTab(k, n), t) }
            val sw = game.selWorld
            val act = sw.acts.getOrNull(game.selPage)?.toString()
            val name = if (act != null) "${sw.name.toString().uppercase()} · ${act.uppercase()}" else sw.name.toString().uppercase()
            var size = 7f
            while (size > 4f && px.fineWidth(name, size) > 210f) size -= 0.5f
            say(name, 128f, 29f, size, GOLD_HI, Paint.Align.CENTER, GOLD_LO)
            for (slot in 0 until Ui.PAGE) {
                val i = game.selLevel(slot)
                if (i >= 0) levelTile(game, i, Ui.levelTile(slot), t)
            }
            val pages = game.pages()
            if (pages > 1) {
                pageArrow(Ui.pagePrev, -1, game.selPage > 0, t)
                pageArrow(Ui.pageNext, 1, game.selPage < pages - 1, t)
                for (p in 0 until pages) pip(game, sw, p, Ui.pageDot(p, pages))
            }
            if (sw.size > 0) {
                val done = game.worldCleared(sw)
                val full = done >= sw.size
                say("$done/${sw.size}", 18f, 129f, 5f, if (full) MINT else GOLD_HI, Paint.Align.LEFT)
            }
            button(Ui.selectAlbum, "${Txt.album} ${Card.entries.count { game.cardFound(it) }}/${Card.entries.size}", false)
        }
    }

    /** World tab: gold when shown, plum when open, rock with a lock until its first level unlocks. */
    private fun worldTab(game: Game, w: WorldInfo, h: Hit, t: Float) {
        val x = h.x.toFloat()
        val y = h.y.toFloat()
        val cx = x + h.w / 2f
        val label = Txt.worldNo.toString().replace("%d", w.number.toString())
        when {
            w === game.selWorld -> {
                bevelGold(x, y, h.w.toFloat(), h.h.toFloat())
                say(label, cx, y + 7f, 5.5f, INK_TEXT, Paint.Align.CENTER, GOLD_HI)
                // a notch points down at the page
                val bob = if ((t * 2f).toInt() % 2 == 0) 0f else 1f
                rect(cx - 3, y + h.h + 1 + bob, 7f, 1f, GOLD); rect(cx - 2, y + h.h + 2 + bob, 5f, 1f, GOLD); rect(cx - 1, y + h.h + 3 + bob, 3f, 1f, GOLD_LO)
            }
            game.worldOpen(w) -> {
                box(h, PLUM, PLUM_HI)
                say(label, cx, y + 7f, 5.5f, CREAM, Paint.Align.CENTER)
            }
            else -> {
                box(h, ROCK, ROCK_HI)
                rect(x, y + h.h - 1, h.w.toFloat(), 1f, ROCK_LO)
                val s = if (w.size == 0) Txt.soon.toString() else label
                var fs = 5f
                while (fs > 3.5f && textWidth(s, fs) + 14f > h.w) fs -= 0.5f
                val tw = textWidth(s, fs)
                val boxX = (cx - (10f + 2f + tw) / 2f).roundToInt().toFloat()
                rect(boxX, y + 2, 10f, 10f, INK); rect(boxX + 1, y + 3, 8f, 8f, LOCKED_HI); rect(boxX + 1, y + 10, 8f, 1f, LOCKED)
                lc.drawBitmap(Icons.lock, boxX + 2, y + 4, null)
                say(s, boxX + 12f, y + 7f, fs, LOCKED_HI, Paint.Align.LEFT, ROCK_LO)
            }
        }
    }

    /** Beveled gold slab, the face of open level tiles and the shown world's tab. */
    private fun bevelGold(x: Float, y: Float, w: Float, hh: Float) {
        rect(x + 2, y + 2, w, hh, SHADOW)
        rect(x - 1, y, w + 2, hh, INK); rect(x, y - 1, w, hh + 2, INK)
        rect(x, y, w, hh, GOLD)
        rect(x, y, w, 1f, GOLD_HI); rect(x, y, 1f, hh, GOLD_HI); rect(x + 1, y + 1, w - 2, 1f, GOLD_MID); rect(x + 1, y + 1, 1f, hh - 2, GOLD_MID)
        rect(x, y + hh - 1, w, 1f, GOLD_LO); rect(x + w - 1, y, 1f, hh, GOLD_LO); rect(x + 1, y + hh - 2, w - 2, 1f, GOLD_LO2); rect(x + w - 2, y + 1, 1f, hh - 2, GOLD_LO2)
        rect(x + 1, y + 1, 1f, 1f, GOLD_SPARK)
    }

    /** Tile of global level [i]: its number within the world, best deaths, locked or open. */
    private fun levelTile(game: Game, i: Int, h: Hit, t: Float) {
        val open = i < game.unlocked()
        val x = h.x.toFloat()
        val y = h.y.toFloat()
        val w = h.w.toFloat()
        val hh = h.h.toFloat()
        val num = Worlds.local(i).toString()
        var ns = 11f
        while (ns > 7f && textWidth(num, ns) > w - 10) ns -= 0.5f
        if (open) {
            bevelGold(x, y, w, hh)
            // engraved number plate
            rect(x + 3, y + 4, w - 6, 15f, 0xFFD9963F.toInt())
            rect(x + 3, y + 4, w - 6, 1f, GOLD_LO2); rect(x + 3, y + 4, 1f, 15f, GOLD_LO2)
            rect(x + 3, y + 18, w - 6, 1f, GOLD_MID); rect(x + w - 4, y + 4, 1f, 15f, GOLD_MID)
            say(num, x + w / 2f, y + 12f, ns, INK_TEXT, Paint.Align.CENTER, GOLD_HI)
            val best = game.bestDeaths(i)
            if (best == null) say((if (game.skipped(i)) Txt.skippedMark else Txt.new).toString(), x + w / 2f, y + 25f, 4f, INK_TEXT, Paint.Align.CENTER, 0)
            else {
                lc.drawBitmap(Icons.skullDark, x + 3f, y + 23f, null)
                say(best.toString(), x + 16f, y + 25.5f, 4.5f, INK_TEXT, Paint.Align.CENTER, 0)
                if (best == 0) {
                    // flawless 0-death clear: a tiny mint-and-white gem in the top-right corner
                    rect(x + w - 5, y + 2, 3f, 1f, MINT_LO); rect(x + w - 4, y + 1, 1f, 3f, MINT_LO); rect(x + w - 4, y + 2, 1f, 1f, WHITE)
                }
                // faster than Mephi: his stopwatch, pinned to the top-left corner
                if (game.mephiBeaten(i)) lc.drawBitmap(Icons.watch, x - 2f, y - 3f, null)
            }
            if (i == game.unlocked() - 1 && best == null) {
                val a = ((sin(t * 5f) + 1) * 0.5f * 255).toInt()
                val c = Color.argb(a, 108, 242, 194)
                rect(x - 3, y - 3, w + 6, 1f, c); rect(x - 3, y + hh + 2, w + 6, 1f, c)
                rect(x - 3, y - 3, 1f, hh + 6, c); rect(x + w + 2, y - 3, 1f, hh + 6, c)
                // a sparkle hops around the next level
                val k = ((t * 3f).toInt() % 4)
                rect(if (k % 2 == 0) x - 3 else x + w + 2, if (k < 2) y - 3 else y + hh + 2, 1f, 1f, WHITE)
            }
        } else {
            rect(x + 2, y + 2, w, hh, SHADOW)
            rect(x - 1, y, w + 2, hh, INK); rect(x, y - 1, w, hh + 2, INK)
            rect(x, y, w, hh, ROCK)
            rect(x, y, w, 1f, ROCK_HI); rect(x, y, 1f, hh, ROCK_HI)
            rect(x, y + hh - 1, w, 1f, ROCK_LO); rect(x + w - 1, y, 1f, hh, ROCK_LO)
            rect(x + 3, y + hh - 6, 1f, 2f, ROCK_LO); rect(x + 4, y + hh - 4, 1f, 2f, ROCK_LO)
            say(num, x + w / 2f, y + 12f, ns, LOCKED_HI, Paint.Align.CENTER, ROCK_LO)
            val lx = x + (w - 10) / 2
            rect(lx, y + 19, 10f, 10f, INK); rect(lx + 1, y + 20, 8f, 8f, LOCKED_HI); rect(lx + 1, y + 27, 8f, 1f, LOCKED)
            lc.drawBitmap(Icons.lock, lx + 2, y + 21f, null)
        }
    }

    /** Slim page button centered in the tappable strip [h]; [dir] -1 = back. Dimmed at the first/last page. */
    internal fun pageArrow(h: Hit, dir: Int, enabled: Boolean, t: Float) {
        val bw = 12f
        val bh = 30f
        val x = (h.x + (h.w - bw) / 2).roundToInt().toFloat()
        val y = (h.y + (h.h - bh) / 2).roundToInt().toFloat()
        if (enabled) box(x, y, bw, bh, PLUM, PLUM_HI) else { box(x, y, bw, bh, ROCK_LO2, ROCK_MID); rect(x, y + bh - 1, bw, 1f, ROCK_LO) }
        val nudge = if (enabled && (t % 1.6f) < 0.2f) dir.toFloat() else 0f
        val c = if (enabled) CREAM else ROCK_HI
        val cx = x + 4 + nudge
        val cy = y + bh / 2 - 4
        // a chunky 4×7 chevron
        for (r in 0 until 7) {
            val len = 4 - abs(r - 3)
            rect(if (dir < 0) cx + 4 - len else cx, cy + r, len.toFloat(), 1f, c)
        }
        if (!enabled) return
        rect(if (dir < 0) cx + 3 else cx, cy, 1f, 1f, WHITE)
    }

    /** Page pip: gold for the shown page, mint when all its levels are cleared, plum when playable, rock when locked. */
    private fun pip(game: Game, w: WorldInfo, p: Int, h: Hit) {
        val first = w.firstLevel + p * Ui.PAGE
        val last = minOf(w.firstLevel + w.size, first + Ui.PAGE) - 1
        val cur = p == game.selPage
        val c = when {
            cur -> GOLD
            (first..last).all { game.bestDeaths(it) != null } -> MINT_LO
            first < game.unlocked() -> PLUM_HI
            else -> ROCK
        }
        val pw = if (cur) 8f else 6f
        val ph = if (cur) 6f else 4f
        val x = h.x + (h.w - pw) / 2
        val y = h.y + (h.h - ph) / 2
        rect(x + 1, y + 1, pw, ph, SHADOW)
        rect(x - 1, y, pw + 2, ph, INK); rect(x, y - 1, pw, ph + 2, INK)
        rect(x, y, pw, ph, c)
        rect(x, y, pw, 1f, if (cur) GOLD_HI else if (c == MINT_LO) MINT else if (c == PLUM_HI) 0xFF6A4A88.toInt() else ROCK_HI)
    }

    fun album(game: Game, l: Layout) {
        floorStrip(l)
        stage(l, Screen.ALBUM) {
            button(Ui.back, "<", false)
            val found = Card.entries.count { game.cardFound(it) }
            say("${Txt.albumTitle} $found/${Card.entries.size}", 128f, 14f, 7f, GOLD_HI, Paint.Align.CENTER, GOLD_LO)
            button(Ui.albumTickets, Tickets.TITLE.toString(), false)
            val pages = game.albumPages()
            val first = game.albumPage * Ui.ALBUM_PAGE
            if (pages > 1) {
                pageArrow(Ui.pagePrev, -1, game.albumPage > 0, game.time)
                pageArrow(Ui.pageNext, 1, game.albumPage < pages - 1, game.time)
                for (p in 0 until pages) {
                    val cur = p == game.albumPage
                    rect(128f - pages * 5 + p * 10 + 2, 3f, 6f, 3f, if (cur) GOLD else ROCK)
                }
            }
            Card.entries.forEachIndexed { i, c ->
                if (i < first || i >= first + Ui.ALBUM_PAGE) return@forEachIndexed
                val h = Ui.albumCard(i)
                val bob = (sin(game.time * 2f + i) * 1.2f).roundToInt()
                val x = h.x.toFloat()
                val y = h.y.toFloat() + bob
                val w = h.w.toFloat()
                val hh = h.h.toFloat()
                rect(x + 2, y + 2 - bob, w, hh, SHADOW)
                rect(x - 1, y, w + 2, hh, INK); rect(x, y - 1, w, hh + 2, INK)
                if (game.cardFound(c)) {
                    rect(x, y, w, hh, if (c.rarity == Rarity.LEGENDARY) CARD_GOLD else CARD_CREAM)
                    rect(x, y, w, 1f, WHITE); rect(x, y + hh - 1, w, 1f, CARD_EDGE)
                    val edge = when (c.rarity) { Rarity.COMMON -> CARD_EDGE; Rarity.RARE -> TEAL; Rarity.LEGENDARY -> GOLD }
                    rect(x + 2, y + 2, w - 4, 1f, edge); rect(x + 2, y + hh - 3, w - 4, 1f, edge); rect(x + 2, y + 2, 1f, hh - 4, edge); rect(x + w - 3, y + 2, 1f, hh - 4, edge)
                    // rarity gem in the corner
                    if (c.rarity != Rarity.COMMON) {
                        rect(x + w - 7, y + 4, 3f, 1f, edge); rect(x + w - 6, y + 3, 1f, 3f, edge); rect(x + w - 6, y + 4, 1f, 1f, WHITE)
                    }
                    lc.drawBitmap(Icons.card(c), x + 7, y + 8, null)
                    val title = c.title.toString().uppercase()
                    var ts = 3.2f
                    while (ts > 2.2f && px.fineWidth(title, ts) > w - 6f) ts -= 0.2f
                    say(title, x + w / 2f, y + 31f, ts, INK_TEXT, Paint.Align.CENTER, 0)
                    lc.drawBitmap(Icons.skullDark, x + 6, y + 36f, null)
                    say(game.cardDeaths(c).toString(), x + 19f, y + 38.5f, 3.6f, INK_TEXT, Paint.Align.CENTER, 0)
                    // a shine sweeps over the card now and then
                    val ph = (game.time * 0.35f + i * 0.17f) % 1f
                    if (ph < 0.25f) {
                        val d = (ph / 0.25f * (w + hh)).toInt()
                        for (yy in 1 until hh.toInt() - 1) {
                            val xx = d - yy / 2
                            if (xx in 1 until w.toInt() - 1) rect(x + xx, y + yy, 1f, 1f, 0x90FFFFFF.toInt())
                        }
                    }
                } else {
                    rect(x, y, w, hh, CARD_BACK)
                    for (yy in 4 until hh.toInt() - 4 step 2) for (xx in 4 until w.toInt() - 4 step 2) {
                        if ((xx / 2 + yy / 2) % 2 == 0) rect(x + xx, y + yy, 1f, 1f, 0xFF751424.toInt())
                    }
                    rect(x + 3, y + 3, w - 6, 1f, GOLD); rect(x + 3, y + hh - 4, w - 6, 1f, GOLD); rect(x + 3, y + 3, 1f, hh - 6, GOLD); rect(x + w - 4, y + 3, 1f, hh - 6, GOLD)
                    rect(x, y, w, 1f, 0xFFB8384A.toInt())
                    lc.drawBitmap(Icons.back, x + (w - 16) / 2, y + (hh - 16) / 2, null)
                }
            }
            say(Txt.tapCard.toString(), 128f, 136f - 3f, 4.5f, CREAM, Paint.Align.CENTER)
            // lifetime deaths, bottom right under the cards (clear of the page arrows)
            say("${Txt.soulsSacrificed} ${game.totalDeaths}", 250f, 136f - 3f, 4.5f, GOLD_HI, Paint.Align.RIGHT)
        }
    }

    private fun dim(l: Layout) = rect(0, 0, l.lw, l.lh, 0xB0100818.toInt())

    private var pauseOf = -1
    private var pauseBest = -1
    private var pauseGerman = false
    private var pauseTargetText = ""
    private var pauseBestText = ""
    /** What there is to beat in a level already won, between the title and the buttons (which only ever move sideways and down): the best and Mephi's time. */
    private fun pauseTimes(game: Game, target: Int) {
        val best = game.pauseBest
        if (pauseOf != target || pauseBest != best || pauseGerman != Lang.german) {
            pauseOf = target; pauseBest = best; pauseGerman = Lang.german
            pauseTargetText = "${Txt.mephiTime} ${Txt.clock(target)}"
            pauseBestText = if (best > 0) "${Txt.bestTime} ${Txt.clock(best)}" else ""
        }
        val won = game.mephiBeaten(game.levelIndex)
        val bestW = if (best > 0) px.fineWidth(pauseBestText, 5.5f) + 8f else 0f
        val x = (128f - (bestW + 12f + px.fineWidth(pauseTargetText, 5.5f)) / 2f).roundToInt().toFloat()
        if (best > 0) say(pauseBestText, x, PAUSE_TIMES_Y, 5.5f, CREAM)
        val wx = (x + bestW).roundToInt().toFloat()
        lc.drawBitmap(if (won) Icons.watch else Icons.watchOff, wx, PAUSE_TIMES_Y - 5f, null)
        say(pauseTargetText, wx + 12f, PAUSE_TIMES_Y, 5.5f, if (won) MINT else CREAM)
    }

    fun pause(game: Game, l: Layout) {
        dim(l)
        stage(l, Screen.PAUSE) {
            say(Txt.pause.toString(), 128f, 32f, 14f, GOLD_HI, Paint.Align.CENTER, GOLD_LO)
            val target = game.pauseTarget
            if (target > 0) pauseTimes(game, target)
            val exitLabel = if (game.mode == GameMode.ENDLESS) Txt.toTitle.toString() else Txt.levels.toString()
            if (game.pauseSwapped) {
                // the two buttons trade places in front of you, swinging out to either side
                val f = ((game.time - game.pausedAt - 0.15f) / 0.5f).coerceIn(0f, 1f)
                val e = f * f * (3 - 2 * f)
                val dy = ((Ui.pauseLevels.y - Ui.pauseResume.y) * e).roundToInt()
                val dx = (sin(e * PI.toFloat()) * 46f).roundToInt()
                val r = Ui.pauseResume
                button(Hit(r.x - dx, r.y + dy, r.w, r.h), Txt.resume.toString(), true)
                button(Hit(r.x + dx, Ui.pauseLevels.y - dy, r.w, r.h), exitLabel, false)
                button(Ui.pauseRestart, Txt.restart.toString(), false)
            } else {
                button(Ui.pauseResume, Txt.resume.toString(), true)
                button(Ui.pauseRestart, Txt.restart.toString(), false)
                button(Ui.pauseLevels, exitLabel, false)
            }
        }
    }

    fun endlessOver(game: Game, l: Layout) {
        val run = game.endless ?: return
        dim(l)
        stage(l, Screen.ENDLESS_OVER) {
            plaque(28f, 10f, 200f, 124f)
            // the Daily screen sits tighter to make room for the day streak row
            val up = if (run.isDaily) 3f else 0f
            say(Txt.endlessOver.toString(), 128f, 22f - up / 3f, 9f, DEVIL_RED, Paint.Align.CENTER, INK)
            if (run.isDaily) {
                say("${Txt.daily} · ${run.dateKey}", 128f, 32f - up * 2f / 3f, 4.5f, GOLD_HI, Paint.Align.CENTER)
            }
            val savedDaily = if (game.dailyBestDate == run.dateKey) game.dailyBestStreak else 0
            val best = if (run.isDaily) maxOf(run.cleared, savedDaily) else maxOf(run.cleared, game.endlessBestStreak)
            val newBest = game.endlessNewBest
            val streakPart = "${Txt.streak} ${run.cleared}"
            val bestPart = "${Txt.bestStreak} $best"
            if (newBest) {
                val gap = "   "
                val totalW = px.fineWidth("$streakPart$gap$bestPart", 5.5f)
                val sx = 128f - totalW / 2f
                say(streakPart, sx, 43f - up, 5.5f, CREAM, Paint.Align.LEFT)
                say(bestPart, sx + px.fineWidth("$streakPart$gap", 5.5f), 43f - up, 5.5f, GOLD_HI, Paint.Align.LEFT, GOLD_LO)
            } else {
                say("$streakPart   $bestPart", 128f, 43f - up, 5.5f, CREAM, Paint.Align.CENTER)
            }
            devilFrame(42f, 52f - up * 2f, 34f, if (newBest) Mood.SULK else Mood.LAUGH, game.time)
            val quips = if (newBest) Txt.endlessRecordQuips else Txt.endlessQuips
            val quip = quips[Math.floorMod(run.seed.toInt() + run.cleared, quips.size)].toString()
            bubble(quip, 10f, 78f, 55f - up * 2f, 136f, tailLeft = true)
            if (run.isDaily) dailyRow(game, run.dateKey)
            if (game.endlessContinueOffered) {
                val ready = game.endlessContinueReady
                val label = when {
                    !game.endlessContinueNeedsAd -> Txt.continueRun
                    ready -> Txt.continueAd
                    else -> Txt.adLoading
                }
                box(Ui.endlessContinue, if (ready) RED_BTN else PLUM, if (ready) RED_BTN_HI else PLUM_HI)
                say(label.toString(), Ui.endlessContinue.x + Ui.endlessContinue.w / 2f, Ui.endlessContinue.y + Ui.endlessContinue.h / 2f + 0.5f, 6f, if (ready) CREAM else 0xFFB9A6CF.toInt(), Paint.Align.CENTER)
                button(Ui.endlessAgain, Txt.again.toString(), false)
                button(Ui.endlessTitle, Txt.toTitle.toString(), false)
            } else {
                button(Ui.endlessAgain, Txt.again.toString(), true)
                button(Ui.endlessTitle, Txt.toTitle.toString(), false)
            }
        }
    }

    fun clear(game: Game, l: Layout) {
        dim(l)
        stage(l, Screen.CLEAR) {
            val run = game.endless
            if (game.mode == GameMode.ENDLESS && run != null) {
                say(Txt.cleared.toString(), 128f, 22f, 16f, MINT, Paint.Align.CENTER, MINT_LO)
                say("${Txt.floor} ${run.current.floor}   ${Txt.streak} ${run.cleared + 1}", 128f, 40f, 5.5f, CREAM, Paint.Align.CENTER)
            } else {
                if (game.skippedLevel) say(Txt.skippedTitle.toString(), 128f, 22f, 12f, GOLD_HI, Paint.Align.CENTER, GOLD_LO)
                else say(Txt.cleared.toString(), 128f, 22f, 16f, MINT, Paint.Align.CENTER, MINT_LO)
                // the time gets a line of its own, so the deaths move up a little
                val y = if (game.clearTime > 0) 36f else 40f
                // a skip sets no record, so only a real best from an earlier win is shown
                val best = game.clearBest
                val leftPart = "${game.levelLabel}   ${Txt.deaths} ${game.deaths}"
                val bestPart = best?.let { "${Txt.best} $it" }
                if (bestPart != null && !game.skippedLevel && (game.deaths == 0 || game.clearNewBest)) {
                    val gap = "   "
                    val totalW = px.fineWidth("$leftPart$gap$bestPart", 5.5f)
                    val sx = 128f - totalW / 2f
                    say(leftPart, sx, y, 5.5f, CREAM, Paint.Align.LEFT)
                    val hi = if (game.deaths == 0) MINT else GOLD_HI
                    val sh = if (game.deaths == 0) MINT_LO else GOLD_LO
                    say(bestPart, sx + px.fineWidth("$leftPart$gap", 5.5f), y, 5.5f, hi, Paint.Align.LEFT, sh)
                } else {
                    say(leftPart + (bestPart?.let { "   $it" } ?: ""), 128f, y, 5.5f, CREAM, Paint.Align.CENTER)
                }
                if (game.clearTime > 0) runTime(game, 45f)
            }
            // a win shocks Mephi; a skip is his win
            devilFrame(70f, 52f, 44f, if (game.skippedLevel) Mood.GRIN else Mood.SHOCK, game.time)
            game.bubble?.let { bubble(it, game.bubbleAge + 10f, 114f, 64f, 110f, tailLeft = true) }
            if (game.clearTarget > 0) mephiTime(game, 103f)
            button(Ui.clearNext, Txt.next.toString(), true)
        }
    }

    /** The clear screen's time line, centered on [y]: this run and the best; for a record a gold plate and the gain instead. */
    private fun runTime(game: Game, y: Float) {
        val time = "${Txt.time} ${Txt.clock(game.clearTime)}"
        if (game.clearTimeGain == 0) {
            say("$time   ${Txt.bestTime} ${Txt.clock(game.clearBestTime)}", 128f, y, 5.5f, CREAM, Paint.Align.CENTER)
            return
        }
        val record = Txt.newBestTime.toString()
        val gain = "-${Txt.clock(game.clearTimeGain)}"
        val timeW = px.fineWidth(time, 5.5f)
        val plateW = ceil(px.fineWidth(record, 5f)) + 8f
        val x = (128f - (timeW + 6f + plateW + 6f + px.fineWidth(gain, 5.5f)) / 2f).roundToInt().toFloat()
        val plateX = ceil(x + timeW + 6f)
        say(time, x, y, 5.5f, GOLD_HI)
        box(plateX, y - 3f, plateW, 7f, GOLD, GOLD_HI)
        say(record, plateX + plateW / 2f, y + 0.5f, 5f, INK_TEXT, Paint.Align.CENTER, 0)
        say(gain, plateX + plateW + 6f, y, 5.5f, GOLD_HI)
    }

    private var targetRun = -1
    private var targetOf = -1
    private var targetGerman = false
    private var targetText = ""
    private var targetVerdict = ""
    private fun refreshTarget(game: Game) {
        if (targetRun == game.clearTime && targetOf == game.clearTarget && targetGerman == Lang.german) return
        targetRun = game.clearTime; targetOf = game.clearTarget; targetGerman = Lang.german
        targetText = "${Txt.mephiTime} ${Txt.clock(targetOf)}"
        targetVerdict = when {
            game.clearTargetBeaten -> Txt.mephiBeaten.toString()
            targetRun == targetOf -> Txt.mephiTie.toString()
            else -> "+${Txt.clock(targetRun - targetOf)}"
        }
    }

    /** Mephi's time under his portrait, centered on [y]: the stopwatch of the level select, the target, and how this run did. */
    private fun mephiTime(game: Game, y: Float) {
        refreshTarget(game)
        val won = game.clearTargetBeaten
        val textW = px.fineWidth(targetText, 5.5f)
        val x = (128f - (12f + textW + 6f + px.fineWidth(targetVerdict, 5.5f)) / 2f).roundToInt().toFloat()
        lc.drawBitmap(if (won) Icons.watch else Icons.watchOff, x, y - 5f, null)
        say(targetText, x + 12f, y, 5.5f, if (won) MINT else CREAM)
        say(targetVerdict, x + 18f + textW, y, 5.5f, if (won) MINT else DEVIL_RED)
    }

    private var endRun = -1
    private var endBest = -1
    private var endGerman = false
    private var endTime = ""
    private var endBestText = ""
    /** The finale's run on the final card, left and right of Mephi: this run and the best, his time and the verdict. */
    private fun endTimes(game: Game) {
        if (endRun != game.clearTime || endBest != game.clearBestTime || endGerman != Lang.german) {
            endRun = game.clearTime; endBest = game.clearBestTime; endGerman = Lang.german
            endTime = "${Txt.time} ${Txt.clock(endRun)}"
            endBestText = "${Txt.bestTime} ${Txt.clock(endBest)}"
        }
        val record = game.clearTimeGain > 0
        say(endTime, 68f, 54f, 5f, if (record) GOLD_HI else CREAM, Paint.Align.CENTER)
        if (record) {
            val s = Txt.newBestTime.toString()
            val w = ceil(px.fineWidth(s, 4.5f)) + 8f
            val x = (68f - w / 2f).roundToInt().toFloat()
            box(x, 61f, w, 7f, GOLD, GOLD_HI)
            say(s, x + w / 2f, 64.5f, 4.5f, INK_TEXT, Paint.Align.CENTER, 0)
        } else say(endBestText, 68f, 64.5f, 5f, CREAM, Paint.Align.CENTER)
        if (game.clearTarget == 0) return
        refreshTarget(game)
        val won = game.clearTargetBeaten
        say(targetText, 188f, 54f, 5f, if (won) MINT else CREAM, Paint.Align.CENTER)
        val x = (188f - (11f + px.fineWidth(targetVerdict, 5f)) / 2f).roundToInt().toFloat()
        lc.drawBitmap(if (won) Icons.watch else Icons.watchOff, x, 60f, null)
        say(targetVerdict, x + 11f, 64.5f, 5f, if (won) MINT else DEVIL_RED)
    }

    fun end(game: Game, l: Layout) {
        dim(l)
        stage(l, Screen.END) {
            plaque(24f, 8f, 208f, 128f)
            say(Txt.endTitle.toString(), 128f, 22f, 11f, GOLD_HI, Paint.Align.CENTER, GOLD_LO)
            val sub = Txt.endSub.toString()
            var ss = 6f
            while (ss > 4f && px.fineWidth(sub, ss) > 196f) ss -= 0.5f
            say(sub, 128f, 34f, ss, DEVIL_RED, Paint.Align.CENTER)
            devilFrame(110f, 41f, 36f, Mood.SULK, game.time)
            if (game.clearTime > 0) endTimes(game)
            val quote = Txt.endQuote.toString()
            var qs = 4.5f
            while (qs > 3.5f && px.fineWidth(quote, qs) > 196f) qs -= 0.5f
            say(quote, 128f, 84f, qs, DEVIL_RED, Paint.Align.CENTER)
            val total = maxOf(game.totalDeaths, game.totalBestDeaths())
            say(Txt.endDeaths.toString().replace("%d", total.toString()), 128f, 94f, 5.5f, CREAM, Paint.Align.CENTER)
            button(Ui.endTitle, Txt.toTitle.toString(), true)
            val unlockedMsg = Txt.endlessUnlocked.toString()
            var us = 5f
            while (us > 3.5f && px.fineWidth(unlockedMsg, us) > 196f) us -= 0.5f
            say(unlockedMsg, 128f, 127f, us, GOLD_HI, Paint.Align.CENTER, GOLD_LO)
        }
    }

    /** Stone-locked menu button with a padlock badge, matching locked world tabs. */
    private fun lockedButton(h: Hit, label: String) {
        val x = h.x.toFloat()
        val y = h.y.toFloat()
        val w = h.w.toFloat()
        val hh = h.h.toFloat()
        box(h, ROCK, ROCK_HI)
        rect(x, y + hh - 1f, w, 1f, ROCK_LO)
        var size = 6f
        while (size > 4.5f && textWidth(label, size) + 12f > w - 8f) size -= 0.5f
        val tw = textWidth(label, size)
        val lx = (x + (w - (tw + 12f)) / 2f).roundToInt().toFloat()
        val ly = (y + (hh - 10f) / 2f).roundToInt().toFloat()
        rect(lx - 1f, ly, 10f, 10f, INK)
        rect(lx, ly + 1f, 8f, 8f, LOCKED_HI)
        rect(lx, ly + 8f, 8f, 1f, LOCKED)
        lc.drawBitmap(Icons.lock, lx + 1f, ly + 2f, null)
        say(label, lx + 12f, y + hh / 2f + 0.5f, size, LOCKED_HI, Paint.Align.LEFT, ROCK_LO)
    }

    private companion object {
        /** The pause menu's line of times: under the title, above RESUME. */
        const val PAUSE_TIMES_Y = 44f
        val DIGRAPHS = setOf("ch", "ck", "ph", "th", "qu", "st", "sp")
        val BUBBLE_SIZES = floatArrayOf(5.0f, 4.5f, 4.0f)
        /** Wide phones: the longest line that still hangs below Mephi; longer ones may lie over the playfield. */
        const val COLUMN_CHARS = 60
        val SIDE_SIZES = floatArrayOf(5.5f, 5.0f, 4.5f)
        const val SPOT_LINES = 6
        /** Square tiles of floors and spikes a wide phone's bubble may cover before it stays in the column. */
        const val SIDE_BUSY = 2f
        /** How solid the bubble stays over the player or the door. */
        const val VEIL = 0.25f
        /** Seconds the locked Endless/Daily hint stays visible after tapping a locked button on Title. */
        const val TITLE_LOCK_HINT = 2.6f
        /** Where the dodging pause button hops to, in logical pixels from home. */
        val DODGE_HOPS = listOf(64f to 4f, 26f to 70f, 150f to 22f)
        /** Seconds the rematch banner stays up. */
        const val REMATCH_BANNER = 1.2f
        /** Seconds the Endless floor/mutator banner stays up. */
        const val ENDLESS_BANNER = 1.3f
        /** Seconds the Endless +1 life banner stays up. */
        const val BONUS_BANNER = 1.5f
        private val INFINITY = arrayOf(
            ".##...##.",
            "#..#.#..#",
            "#...#...#",
            "#..#.#..#",
            ".##...##.",
        )
        private val HEART = arrayOf(
            ".#.#.",
            "#####",
            "#####",
            ".###.",
            "..#..",
        )
        /** The flying trap card's size; after [CARD_SOLID] seconds it fades over [CARD_FADE] seconds to the alpha [CARD_GHOST]. */
        const val CARD_SCALE = 0.8f
        const val CARD_SOLID = 1.2f
        const val CARD_GHOST = 0.5f
        const val CARD_FADE = 0.4f
        /** Seconds a bluff card takes to turn over. */
        const val FLIP_TIME = 0.22f
        /** The album's "what it does" panel: width and text size, in logical pixels. */
        const val HOW_W = 112f
        const val HOW_SIZE = 6f
        const val SWEAT = 0xFF8FD8FF.toInt()
        const val SWEAT_HI = 0xFFE6F8FF.toInt()
        const val SWEAT_LO = 0xFF4A9BD0.toInt()
    }
}
