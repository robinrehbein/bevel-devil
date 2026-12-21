package com.robinrehbein.beveldevil.render

import android.graphics.Canvas
import android.graphics.Paint
import com.robinrehbein.beveldevil.game.Dir
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** On-screen touch controls, drawn in screen pixels on a grid of logical pixels ([ControlLayout.sc]). */
class ControlsPainter {
    private val p = Paint()

    private fun rect(c: Canvas, x0: Float, y0: Float, x1: Float, y1: Float, color: Int, alpha: Int = 255) {
        p.color = color; p.alpha = alpha
        c.drawRect(x0, y0, x1, y1, p)
    }

    fun draw(canvas: Canvas, c: ControlLayout) {
        if (c.stick) stick(canvas, c) else {
            btn(canvas, c, c.leftX, Dir.LEFT, c.left)
            btn(canvas, c, c.rightX, Dir.RIGHT, c.right)
        }
        btn(canvas, c, c.jumpX, Dir.UP, c.jump)
    }

    private fun btn(canvas: Canvas, c: ControlLayout, cx: Float, dir: Dir, pressed: Boolean) {
        val s = c.sc.toFloat()
        val r = (c.r / s).roundToInt() * s
        val x0 = (cx / s).roundToInt() * s - r
        val x1 = x0 + 2 * r
        val y0 = (c.y / s).roundToInt() * s - r + if (pressed) s else 0f
        val y1 = y0 + 2 * r
        val a = if (pressed) 240 else 135
        val flip = c.swapped && (dir == Dir.LEFT || dir == Dir.RIGHT)
        val rim = if (flip) DEVIL_RED else GOLD
        val rimHi = if (flip) RED_BTN_HI else GOLD_HI
        val rimLo = if (flip) DEVIL_RED_LO else GOLD_LO
        if (pressed) for (k in 3 downTo 1) rect(canvas, x0 - k * 2 * s, y0 - k * 2 * s, x1 + k * 2 * s, y1 + k * 2 * s, if (flip) DEVIL_RED else GOLD_HI, 16 + (4 - k) * 6)
        else rect(canvas, x0 + s, y0 + 2 * s, x1 + 2 * s, y1 + 2 * s, INK, 110)
        rect(canvas, x0 - s, y0 - s, x1 + s, y1 + s, INK, a)
        rect(canvas, x0, y0, x1, y1, rim, a)
        rect(canvas, x0, y0, x1, y0 + s, rimHi, a); rect(canvas, x0, y0, x0 + s, y1, rimHi, a)
        rect(canvas, x0, y1 - s, x1, y1, rimLo, a); rect(canvas, x1 - s, y0, x1, y1, rimLo, a)
        rect(canvas, x0 + 2 * s, y0 + 2 * s, x1 - 2 * s, y1 - 2 * s, INK, a)
        rect(canvas, x0 + 2 * s, y0 + 2 * s, x1 - 2 * s, y1 - 2 * s, if (pressed) PLUM_HI else PLUM, if (pressed) 245 else 150)
        rect(canvas, x0 + 2 * s, y0 + 2 * s, x1 - 2 * s, y0 + 3 * s, PLUM_HI, if (pressed) 0 else 200)
        arrow(canvas, (x0 + x1) / 2, (y0 + y1) / 2, r, dir, pressed)
    }

    /** 9×9 cell pixel arrow, apex first. */
    private fun arrow(canvas: Canvas, cx: Float, cy: Float, r: Float, dir: Dir, pressed: Boolean) {
        val cell = maxOf(1, (r * 1.3f / 9f).toInt()).toFloat()
        val o = cell * 4.5f
        val a = if (pressed) 255 else 215
        for (pass in 0..1) for (row in 0 until 9) for (col in 0 until 9) {
            if (!ARROW[row][col]) continue
            val u = when (dir) {
                Dir.UP -> col
                Dir.LEFT -> row
                Dir.RIGHT -> 8 - row
                Dir.DOWN -> col
            }
            val v = when (dir) {
                Dir.UP -> row
                Dir.LEFT -> col
                Dir.RIGHT -> col
                Dir.DOWN -> 8 - row
            }
            val x = cx - o + u * cell + if (pass == 0) cell * 0.5f else 0f
            val y = cy - o + v * cell + if (pass == 0) cell * 0.5f else 0f
            if (pass == 0) rect(canvas, x, y, x + cell, y + cell, INK, 150)
            else rect(canvas, x, y, x + cell, y + cell, if (pressed) WHITE else CREAM, a)
        }
    }

    // ---------- floating stick ----------

    private fun disc(canvas: Canvas, cx: Float, cy: Float, rad: Float, s: Float, color: Int, alpha: Int) {
        val n = (rad / s).toInt()
        for (i in -n..n) {
            val hw = sqrt(maxOf(0f, rad * rad - (i * s) * (i * s)))
            val w = (hw / s).toInt() * s
            if (w > 0f) rect(canvas, cx - w, cy + (i - 0.5f) * s, cx + w, cy + (i + 0.5f) * s, color, alpha)
        }
    }

    private fun capsule(canvas: Canvas, bx: Float, by: Float, rr: Float, rad: Float, s: Float, color: Int, alpha: Int) {
        val n = (rad / s).toInt()
        for (i in -n..n) {
            val hw = sqrt(maxOf(0f, rad * rad - (i * s) * (i * s)))
            val w = (hw / s).toInt() * s
            rect(canvas, bx - rr - w, by + (i - 0.5f) * s, bx + rr + w, by + (i + 0.5f) * s, color, alpha)
        }
    }

    private fun stick(canvas: Canvas, c: ControlLayout) {
        val s = c.sc.toFloat()
        val active = c.stickActive
        val bx = if (active) c.stickX else (c.leftX + c.rightX) / 2
        val by = if (active) c.stickY else c.y
        val k = if (active) 1f else 0.55f
        val a = if (active) 150 else 55
        val rr = c.stickR
        val kr = c.r * 0.55f
        val h = kr * 1.25f
        // capsule track: ink outline, gold rim, plum fill (single non-overlapping scanline pass per layer)
        val rim = if (c.swapped) DEVIL_RED else GOLD
        if (active) capsule(canvas, bx, by, rr, h + 3 * s, s, if (c.swapped) DEVIL_RED else GOLD_HI, 24)
        capsule(canvas, bx, by, rr, h + 2 * s, s, INK, (a * k + 40).toInt().coerceAtMost(200))
        capsule(canvas, bx, by, rr, h + s, s, rim, (a * k + 60).toInt().coerceAtMost(220))
        capsule(canvas, bx, by, rr, h, s, if (active) PLUM else INK, if (active) 170 else 90)
        for (k in 0..1) { // small direction chevrons
            val d = if (k == 0) -1 else 1
            val ax = bx + d * (rr + h * 0.35f)
            for (i in 0 until 4) {
                val x = ax - d * i * s * 2
                rect(canvas, x - 0.5f * s, by - (i + 0.5f) * s, x + 0.5f * s, by + (i + 0.5f) * s, CREAM, if (active) 200 else 90)
            }
        }
        val kx = if (active) c.knobX else bx
        disc(canvas, kx + s, by + 2 * s, kr, s, INK, if (active) 120 else 50)
        disc(canvas, kx, by, kr + s, s, INK, if (active) 230 else 90)
        disc(canvas, kx, by, kr, s, rim, if (active) 255 else 110)
        disc(canvas, kx, by, kr - 2 * s, s, if (active) PLUM_HI else PLUM, if (active) 255 else 120)
        if (active) disc(canvas, kx - s, by - s, kr * 0.35f, s, if (c.swapped) RED_BTN_HI else GOLD_HI, 230)
    }

    companion object {
        private val ARROW = arrayOf(
            "....#....", "...###...", "..#####..", ".#######.", "#########",
            "...###...", "...###...", "...###...", "...###...",
        ).map { row -> BooleanArray(9) { row[it] == '#' } }
    }
}
