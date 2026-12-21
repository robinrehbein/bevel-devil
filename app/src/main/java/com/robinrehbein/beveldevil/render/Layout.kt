package com.robinrehbein.beveldevil.render

import com.robinrehbein.beveldevil.game.Hit
import com.robinrehbein.beveldevil.game.Screen
import com.robinrehbein.beveldevil.game.Ui
import kotlin.math.max
import kotlin.math.min

/** On-screen touch buttons in screen pixels (placed by [Layout]), plus which ones are held. */
class ControlLayout {
    var r = 0f
    var leftX = 0f
    var rightX = 0f
    var jumpX = 0f
    var y = 0f
    var left = false
    var right = false
    var jump = false
    /** Settings, set by the view before [Layout.update]. */
    var stick = false
    var mirror = false
    var sizeScale = 1f
    var sc = 1
    /** Floating stick being touched (screen px). */
    var stickActive = false
    var stickX = 0f
    var stickY = 0f
    var knobX = 0f
    var stickR = 0f
    /** Tilt levels without the sensor: on-screen tilt and shake buttons, and the latched tilt (-1, 0, 1). */
    var motionButtons = false
    var tiltLatch = 0
    /** True while [World.swapped] flips left/right controls, so directional rims tint red. */
    var swapped = false
}

/** Where the HUD goes: over the playfield, in the side columns (wide phones) or in a band above it (tablets). */
enum class HudMode { OVERLAY, SIDE, TOP }

/**
 * Maps the screen onto a logical pixel canvas of [lw]×[lh] (always ≥ 256×144) shown at integer scale [sc],
 * and places the 256×144 playfield, the 256×144 menu stage ([Ui] coordinates), HUD and touch buttons in it.
 * All positions are logical canvas pixels unless noted. Shared by touch input and rendering.
 */
class Layout {
    private companion object {
        /** First ground row of the standard level, in logical px from the playfield's top. */
        const val GROUND_TOP = 15 * TS
        /** How far (dp) the move buttons and the jump button sit further in from their edge. */
        const val INWARD = 16f
    }

    var w = 0; private set
    var h = 0; private set
    var sc = 1; private set
    var lw = Ui.W; private set
    var lh = Ui.H; private set
    /** Playfield (level) origin. */
    var fx = 0; private set
    var fy = 0; private set
    /** Menu stage origin. */
    var sx = 0; private set
    var sy = 0; private set
    var hud = HudMode.OVERLAY; private set
    var pause = Ui.hudPause; private set
    /** OVERLAY/TOP: top-left of the pill row. SIDE: the column the pills stack in. */
    var pills = Hit(24, 3, 0, 12); private set
    var frame = Ui.devilFrame; private set
    /** OVERLAY/TOP: bubble's right edge (with tail), top and max width. SIDE: the box the bubble must fit in. */
    var bubble = Hit(0, 18, 118, 0); private set
    /** Tilt HUD at the bottom of the playfield: the spirit level, tilt buttons either side, then shake. */
    var tiltVial = Hit(113, 129, 30, 11); private set
    var tiltL = Hit(96, 129, 15, 11); private set
    var tiltR = Hit(145, 129, 15, 11); private set
    var shakeBtn = Hit(165, 129, 15, 11); private set
    private var shakeSolo = Hit(120, 129, 15, 11)
    val controls = ControlLayout()

    /** Where the shake button sits: right of the tilt row, or centered when the level has no tilt. */
    fun shakeHit(tilt: Boolean) = if (tilt) shakeBtn else shakeSolo

    /** [w]×[h] surface in screen px, [density] px per dp, cutout insets in screen px. */
    fun update(w: Int, h: Int, density: Float, cutL: Int = 0, cutT: Int = 0, cutR: Int = 0, cutB: Int = 0) {
        this.w = w; this.h = h
        sc = max(1, min(w / Ui.W, h / Ui.H))
        lw = max(Ui.W, ceil(w, sc)); lh = max(Ui.H, ceil(h, sc))
        // fully visible part; the last partial logical pixel may be cropped
        val vw = max(Ui.W, w / sc); val vh = max(Ui.H, h / sc)
        val il = ceil(cutL, sc); val it = ceil(cutT, sc); val ir = ceil(cutR, sc); val ib = ceil(cutB, sc)
        sx = center(il, ir, Ui.W, vw); sy = center(it, ib, Ui.H, vh)
        fx = sx; fy = sy
        val left = fx - il
        val right = vw - ir - fx - Ui.W
        val band = min(vh - it - ib - Ui.H, 48)
        hud = when {
            left >= 28 && right >= 32 -> HudMode.SIDE
            band >= 40 -> HudMode.TOP
            else -> HudMode.OVERLAY
        }
        when (hud) {
            HudMode.OVERLAY -> {
                pause = Hit(fx + Ui.hudPause.x, fy + Ui.hudPause.y, Ui.hudPause.w, Ui.hudPause.h)
                pills = Hit(fx + 24, fy + 3, 0, 12)
                frame = Hit(fx + Ui.devilFrame.x, fy + Ui.devilFrame.y, Ui.devilFrame.w, Ui.devilFrame.h)
                bubble = Hit(frame.x - 4, fy + 18, 118, 0)
            }
            HudMode.TOP -> {
                fy = it + band
                pause = Hit(fx + 4, it + 4, 14, 12)
                pills = Hit(fx + 24, it + 4, 0, 12)
                val fs = min(38, band - 6)
                frame = Hit(fx + Ui.W - 4 - fs, it + (band - fs) / 2, fs, fs)
                bubble = Hit(frame.x - 4, it + 20, 118, 0)
            }
            HudMode.SIDE -> {
                pause = Hit(il + (left - 14) / 2, fy + 4, 14, 12)
                pills = Hit(il + 2, fy + 22, left - 4, 0)
                val fs = (right - 2).coerceIn(30, 38)
                frame = Hit(min(fx + Ui.W + (right - fs) / 2, vw - ir - fs - 1), fy + 4, fs, fs)
            }
        }
        placeControls(density, cutL, cutR, cutB)
        var my = fy + Ui.H - 15
        val c = controls
        if (c.r > 0f) {
            val x0 = fx + 95f
            val x1 = fx + 181f
            var liftTop = Float.POSITIVE_INFINITY
            fun checkRect(cxPx: Float, hwPx: Float, hhPx: Float) {
                val top = (c.y - hhPx) / sc
                val bot = (c.y + hhPx) / sc
                val bl = (cxPx - hwPx) / sc
                val br = (cxPx + hwPx) / sc
                if (my + 11f > top && my < bot && x1 > bl && x0 < br && top < liftTop) liftTop = top
            }
            val jR = c.r + sc
            checkRect(c.jumpX, jR, jR)
            if (c.stick) {
                val hh = c.r * 0.6875f + 2f * sc
                val hw = c.stickR + hh
                checkRect((c.leftX + c.rightX) / 2f, hw, hh)
            } else {
                checkRect(c.leftX, jR, jR)
                checkRect(c.rightX, jR, jR)
            }
            if (liftTop < Float.POSITIVE_INFINITY) {
                my = min(my, liftTop.toInt() - 14).coerceAtLeast(fy + 16)
            }
        }
        tiltVial = Hit(fx + Ui.W / 2 - 15, my, 30, 11)
        tiltL = Hit(tiltVial.x - 17, my, 15, 11)
        tiltR = Hit(tiltVial.x + tiltVial.w + 2, my, 15, 11)
        shakeBtn = Hit(tiltR.x + tiltR.w + 5, my, 15, 11)
        shakeSolo = Hit(fx + Ui.W / 2 - 8, my, 15, 11)
        if (hud == HudMode.SIDE) {
            val top = frame.y + frame.h + 6
            val bottom = ((controls.y - controls.r) / sc).toInt() - 6
            bubble = Hit(fx + Ui.W + 2, top, vw - ir - 2 - (fx + Ui.W + 2), bottom - top)
        }
    }

    private fun placeControls(dp: Float, cutL: Int, cutR: Int, cutB: Int) {
        val c = controls
        val margin = 18f * dp
        val pad = 3f * sc
        // the buttons stay below the ground line of the playfield where the screen has room for it: spawn, door and
        // the rows the player walks on (up to row 14) are never under a thumb; only the ground is
        val free = h - cutB - (fy + GROUND_TOP) * sc - pad
        val cap = max(22f * dp, (free - 10f * dp) / 2)
        val minR = min(26f * dp, cap)
        var r = min(min(34f * dp, h * 0.14f), cap)
        val pair = 2.3f
        val colL0 = cutL.toFloat(); val colL1 = fx * sc.toFloat()
        val colR0 = (fx + Ui.W) * sc.toFloat(); val colR1 = (w - cutR).toFloat()
        val (m0, m1) = if (c.mirror) colR0 to colR1 else colL0 to colL1
        val (j0, j1) = if (c.mirror) colL0 to colL1 else colR0 to colR1
        r = if (hud == HudMode.SIDE) max(min(r, min((m1 - m0 - 2 * pad) / 4.3f, (j1 - j0 - 2 * pad) / 2f)), minR) else max(r, minR)
        // the size setting scales the fitted size (M), so S/M/L differ on phones too: never below 22dp, never above
        // the ground line, but L may reach past the side columns
        r = min(max(r * c.sizeScale, min(22f * dp, r)), max(22f * dp, (free - 4f * dp) / 2))
        var mv: Float // x of the left arrow
        var jx: Float
        if (hud == HudMode.SIDE) {
            // too narrow a column: the buttons may reach into the playfield, but stay on screen
            mv = if (c.mirror) min((m0 + m1) / 2 + 1.15f * r, m1 - r - pad) - pair * r else max((m0 + m1) / 2 - 1.15f * r, m0 + r + pad)
            jx = if (c.mirror) max((j0 + j1) / 2, j0 + r + pad) else min((j0 + j1) / 2, j1 - r - pad)
        } else {
            mv = if (c.mirror) w - cutR - margin - r - pair * r else cutL + margin + r
            jx = if (c.mirror) cutL + margin + r else w - cutR - margin - r
        }
        // pulled a little toward the middle: thumbs rest further in than the screen edge
        val inward = INWARD * dp
        val dir = if (c.mirror) -1f else 1f
        // only where the screen has room for it (never pushes a button off screen)
        val mvIn = mv + dir * inward
        if (mvIn - r - pad >= cutL && mvIn + pair * r + r + pad <= w - cutR) mv = mvIn
        val jxIn = jx - dir * inward
        if (jxIn - r - pad >= cutL && jxIn + r + pad <= w - cutR) jx = jxIn
        c.r = r
        c.leftX = mv
        c.rightX = mv + pair * r
        c.jumpX = jx
        c.y = h - cutB - min(margin, max(free - 2 * r, 4f * dp)) - r
        c.sc = sc
        c.stickR = 44f * dp
    }

    /** Menus shown over a level (pause, clear, end, endless over) sit on the playfield, the rest on the centered stage. */
    fun overWorld(s: Screen) = s == Screen.PAUSE || s == Screen.CLEAR || s == Screen.END || s == Screen.ENDLESS_OVER
    fun stageX(s: Screen) = if (overWorld(s)) fx else sx
    fun stageY(s: Screen) = if (overWorld(s)) fy else sy

    /** Screen px → logical canvas px. */
    fun lx(x: Float) = x / sc
    fun ly(y: Float) = y / sc

    private fun ceil(a: Int, b: Int) = (a + b - 1) / b
    private fun center(lo: Int, hi: Int, size: Int, total: Int) = (lo + (total - lo - hi - size) / 2).coerceIn(0, total - size)
}
