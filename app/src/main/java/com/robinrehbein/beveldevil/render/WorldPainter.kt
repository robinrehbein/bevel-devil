package com.robinrehbein.beveldevil.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import com.robinrehbein.beveldevil.game.Action
import com.robinrehbein.beveldevil.game.Blower
import com.robinrehbein.beveldevil.game.Dir
import com.robinrehbein.beveldevil.game.Game
import com.robinrehbein.beveldevil.game.Group
import com.robinrehbein.beveldevil.game.GroupMode
import com.robinrehbein.beveldevil.game.Hardware
import com.robinrehbein.beveldevil.game.Level
import com.robinrehbein.beveldevil.game.Particle
import com.robinrehbein.beveldevil.game.ROOM_COLS
import com.robinrehbein.beveldevil.game.World
import com.robinrehbein.beveldevil.game.WorldState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The level: hell rock around the playfield, a parallax backdrop, autotiled masonry, spikes, door,
 * saws, the hero and particles.
 *
 * Trap safety: every solid piece that rests at its home position (static or a group that has not
 * moved) is baked into one tile layer with one shadow layer, so a trap is pixel-identical to plain
 * level geometry until it fires. Only groups that are moving or displaced are drawn on their own.
 */
class WorldPainter(px: Pixels) : Painter(px) {
    // the level's layers, one room (PW × PH) wide per room of the level
    private var tileW = PW
    private var tileBmp = Bitmap.createBitmap(PW, PH, Bitmap.Config.ARGB_8888)
    private var tilePx = IntArray(PW * PH)
    private var shadowBmp = Bitmap.createBitmap(PW + 2, PH + 2, Bitmap.Config.ARGB_8888)
    private var shadowC = Canvas(shadowBmp)
    private var frameShadow = Bitmap.createBitmap(PW + 2, PH + 2, Bitmap.Config.ARGB_8888)
    private var frameShadowC = Canvas(frameShadow)
    /** Left edge of the view in level pixels (the camera, see [World.camX]). */
    private var cam = 0
    private val silhouette = Paint().apply { colorFilter = PorterDuffColorFilter(Color.BLACK, PorterDuff.Mode.SRC_IN) }
    private val shadowPaint = Paint().apply { alpha = Color.alpha(SHADOW) }
    private val glowPaint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD) }
    private val net = NetPainter(px)
    private val hw = HardwarePainter(px)

    private var world: World? = null
    private var baked: World? = null
    private var groupsFor: Level? = null
    private val groups = ArrayList<Group>()
    private var groupBmp = arrayOfNulls<Bitmap>(0)
    /** Dashed outline of each group, shown where a blinking platform is about to be. */
    private var ghostBmp = arrayOfNulls<Bitmap>(0)
    private var look = IntArray(0)
    private val ghostPaint = Paint()
    private val warnPaint = Paint().apply { colorFilter = PorterDuffColorFilter(0xFFFF6A3C.toInt(), PorterDuff.Mode.SRC_IN) }
    private var groupCol = IntArray(0)
    private var groupRow = IntArray(0)
    private var resting = BooleanArray(0)
    private var cells = IntArray(0)

    /** Forces a theme regardless of the level (screenshot tests, previews). */
    var themeOverride: Theme? = null
    private var theme = Themes.HELL
    private val doorHalo by lazy { Fx.halo(26, 0xFFFF9A48.toInt(), 0x58, 0x30) }
    private val doorHaloServer by lazy { Fx.halo(26, 0xFF42C8FF.toInt(), 0x52, 0x2B) }
    private val doorHaloCool by lazy { Fx.halo(26, 0xFF48E8C8.toInt(), 0x50, 0x2A) }
    private val doorHaloKernel by lazy { Fx.halo(26, 0xFFFFD068.toInt(), 0x54, 0x2C) }
    private val door by lazy { buildDoor() }
    private val doorFlipped by lazy { flipped(door) }
    private val serverDoor by lazy { buildServerDoor() }
    private val serverDoorFlipped by lazy { flipped(serverDoor) }
    private val usbDoor by lazy { buildUsbDoor() }
    private val usbDoorFlipped by lazy { flipped(usbDoor) }
    private val kernelDoor by lazy { buildKernelDoor() }
    private val kernelDoorFlipped by lazy { flipped(kernelDoor) }
    private val sawCache = HashMap<Int, Array<Bitmap>>()
    private fun flipped(b: Bitmap) = Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { setScale(1f, -1f) }, false)

    private var rockBmp: Bitmap? = null
    private var rockFor = IntArray(4)
    private val open = BooleanArray(2 * 32 + 2 * 18)
    private val rockOpen = BooleanArray(open.size)
    /** Glowing cracks in the rock: canvas x, y and phase per pixel. */
    private val cracks = IntArray(3 * 600)
    private var crackCount = 0

    fun draw(game: Game, l: Layout) {
        val w = game.world ?: return
        val theme = themeOverride
            ?: game.endless?.current?.let { Themes.of(it.worldNumber, it.localLevel) }
            ?: Themes.forLevel(game.levelIndex)
        draw(w, game.time, game.heat, game.particles, l, theme)
    }

    fun draw(w: World, t: Float, heat: Float, particles: List<Particle>, l: Layout, theme: Theme = Themes.HELL) {
        if (theme !== this.theme) {
            this.theme = theme
            world = null; groupsFor = null; rockBmp = null
        }
        surroundings(w, l, t, heat)
        px.at(l.fx, l.fy) { backdrop(w, t) }
        if (theme.fire) Fx.embers(px, l.lw, l.lh, t, heat, theme.embers)
        // the level is drawn in its own pixels, shifted so the camera's room fills the playfield
        cam = camPx(w)
        px.at(l.fx - cam, l.fy) { drawWorld(w, t, particles) }
        px.at(l.fx, l.fy) { panCue(w) }
    }

    /** A short whoosh of chevrons along the edge the camera just moved away from, so the move reads as one. */
    private fun panCue(w: World) {
        if (w.panDir == 0) return
        // in world time the pan is frozen, so the cue runs on the pan clock and a beat after it
        val a = if (w.panning) w.panAge / World.PAN else 1f + (w.time - w.panTime) / CUE_TAIL
        if (a >= 2f) return
        val fade = if (a <= 1f) 1f else 2f - a
        val alpha = (fade * 255).toInt().coerceIn(0, 255)
        val dir = w.panDir
        // chevrons sweep across the playfield in the direction of travel, against the moving picture
        val x0 = if (dir > 0) PW - 10 else 6
        for (k in 0 until 3) {
            val x = x0 - dir * (k * 6 + ((a * 18f).toInt() % 6))
            val c = (alpha shl 24) or ((if (k == 0) GOLD_HI else GOLD) and 0xFFFFFF)
            for (i in 0..3) {
                rect(x + dir * i, PH / 2 - 4 + i, 1, 1, c)
                rect(x + dir * i, PH / 2 + 4 - i, 1, 1, c)
            }
        }
    }

    private fun camPx(w: World) = (w.camX * TS).roundToInt()

    // ---------- surroundings ----------

    /**
     * Rock everywhere outside the playfield, except where the edge of the room in view is open: there the pit
     * continues. (A room of a wider level counts on its own; during a pan, the room it goes to, with closed sides.)
     */
    private fun surroundings(w: World, l: Layout, t: Float, heat: Float) {
        if (l.lw == PW && l.lh == PH) return
        val cols = ROOM_COLS
        val rows = w.rows
        val left = w.room * ROOM_COLS
        open.fill(true)
        for (i in 0 until w.pieces.size) {
            val p = w.pieces[i]
            if (!p.visible) continue
            val cx = (p.box.x + 0.5f).toInt() - left
            val cy = (p.box.y + 0.5f).toInt()
            if (cx !in 0 until cols || cy !in 0 until rows) continue
            if (cy == 0) open[cx] = false
            if (cy == rows - 1) open[32 + cx] = false
            if (cx == 0) open[64 + cy] = false
            if (cx == cols - 1) open[82 + cy] = false
        }
        // mid-pan the picture slides between two rooms: the side rock stays closed until the camera rests
        if (w.panning) open.fill(false, 64, 100)
        if (rockBmp == null || rockFor[0] != l.lw || rockFor[1] != l.lh || rockFor[2] != l.fx || rockFor[3] != l.fy || !open.contentEquals(rockOpen)) {
            buildRock(l, cols, rows)
            rockFor[0] = l.lw; rockFor[1] = l.lh; rockFor[2] = l.fx; rockFor[3] = l.fy
            open.copyInto(rockOpen)
        }
        if (theme !== Themes.HELL) {
            val p = theme.pit
            rect(0, 0, l.lw, l.lh, Color.rgb((p[0] * 2 + 4).coerceAtMost(255), (p[1] * 2 + 4).coerceAtMost(255), (p[2] * 2 + 6).coerceAtMost(255)))
        }
        lc.drawBitmap(rockBmp!!, 0f, 0f, null)
        val cc = theme.cracks
        for (i in 0 until crackCount) {
            val x = cracks[3 * i]
            val y = cracks[3 * i + 1]
            val v = sin(t * 2.3f + cracks[3 * i + 2] * 0.7f) + heat * 1.5f
            rect(x, y, 1, 1, if (v > 0.9f) cc[2] else if (v > -0.2f) cc[1] else cc[0])
        }
    }

    private fun isOpen(col: Int, row: Int, cols: Int, rows: Int): Boolean = when {
        row in 0 until rows && col < 0 -> open[64 + row]
        row in 0 until rows && col >= cols -> open[82 + row]
        col in 0 until cols && row < 0 -> open[col]
        col in 0 until cols && row >= rows -> open[32 + col]
        else -> false
    }

    private fun buildRock(l: Layout, cols: Int, rows: Int) {
        val bmp = rockBmp?.takeIf { it.width == l.lw && it.height == l.lh } ?: Bitmap.createBitmap(l.lw, l.lh, Bitmap.Config.ARGB_8888)
        val c0 = -((l.fx + TS - 1) / TS)
        val r0 = -((l.fy + TS - 1) / TS)
        val c1 = (l.lw - l.fx + TS - 1) / TS
        val r1 = (l.lh - l.fy + TS - 1) / TS
        val gw = c1 - c0
        val gh = r1 - r0
        val grid = IntArray(gw * gh)
        for (row in r0 until r1) for (col in c0 until c1) {
            grid[(row - r0) * gw + col - c0] = when {
                col in 0 until cols && row in 0 until rows -> 2
                isOpen(col, row, cols, rows) -> 0
                else -> 1
            }
        }
        val out = IntArray(l.lw * l.lh)
        val ox = l.fx + c0 * TS
        val oy = l.fy + r0 * TS
        Masonry.bake(out, l.lw, l.lh, ox, oy, grid, gw, gh, c0, r0, true, theme.rock)
        crackCount = 0
        for (row in r0 until r1) for (col in c0 until c1) {
            val x = ox + (col - c0) * TS
            val y = oy + (row - r0) * TS
            val v = grid[(row - r0) * gw + col - c0]
            if (v == 0) {
                // the pit keeps going: darkens with depth over the world's void
                val d = when {
                    col < 0 -> -col; col >= cols -> col - cols + 1
                    row < 0 -> -row; else -> row - rows + 1
                }
                val a = minOf(230, d * 70 - 20)
                for (yy in y until y + TS) for (xx in x until x + TS) {
                    if (xx in 0 until l.lw && yy in 0 until l.lh) out[yy * l.lw + xx] = Color.argb(if (bayer(xx, yy) < 0.5f) a else max(0, a - 40), theme.pit[0], theme.pit[1], theme.pit[2])
                }
                continue
            }
            if (v != 1 || !theme.fire) continue
            val h = Masonry.hash(col * 5 + 11, row * 3 - 7)
            if (Math.floorMod(h, 10) != 0) continue
            // a jagged fissure; its pixels glow per frame
            var cx = x + 2 + (h ushr 4 and 3)
            var cy = y + 1
            val len = 4 + (h ushr 7 and 1)
            for (s in 0 until len) {
                if (cx in 0 until l.lw && cy in 0 until l.lh && crackCount < cracks.size / 3) {
                    out[cy * l.lw + cx] = theme.cracks[0]
                    cracks[3 * crackCount] = cx; cracks[3 * crackCount + 1] = cy; cracks[3 * crackCount + 2] = h ushr 9 and 15
                    crackCount++
                }
                cy++
                if ((h ushr (10 + s)) and 1 == 0) cx += if (h and 1 == 0) 1 else -1
            }
        }
        bmp.setPixels(out, 0, l.lw, 0, 0, l.lw, l.lh)
        rockBmp = bmp
    }

    // ---------- backdrop ----------

    private fun backdrop(w: World, t: Float) {
        lc.save()
        lc.clipRect(0, 0, PW, PH)
        val shift = ((ROOM_COLS / 2f - (w.player.box.cx - w.camX)) * 0.7f).roundToInt().coerceIn(-PARALLAX, PARALLAX)
        val bd = theme.backdrop
        lc.drawBitmap(bd.bmp, (shift - PARALLAX).toFloat(), 0f, null)
        blinkLeds(bd.leds, shift - PARALLAX, t)
        lc.restore()
    }

    /** Status lights in the backdrop: slow, each on about two thirds of a long cycle. */
    private fun blinkLeds(leds: IntArray, dx: Int, t: Float) {
        for (i in 0 until leds.size / 4) {
            if (frac(t * 0.22f + leds[4 * i + 3] / 256f) > 0.66f) continue
            rect(leds[4 * i] + dx, leds[4 * i + 1], 1, 1, leds[4 * i + 2])
        }
    }

    // ---------- level layers ----------

    private fun rests(g: Group) = g.visible && g.mode == GroupMode.IDLE && g.ox == 0f && g.oy == 0f && g.blink == null && g.tilt == null && g.circuit == null

    private fun newWorld(w: World) {
        world = w
        baked = null
        if (groupsFor === w.level && groups.size == w.groups.size) {
            // same level again (a restart): the group masses look the same, only the objects are new
            var i = 0
            for (g in w.groups.values) groups[i++] = g
        } else {
            groupsFor = w.level
            groups.clear()
            groups.addAll(w.groups.values)
            resting = BooleanArray(groups.size)
            groupCol = IntArray(groups.size)
            groupRow = IntArray(groups.size)
            groupBmp = Array(groups.size) { bakeGroup(it) }
            ghostBmp = Array(groups.size) { bakeGhost(it) }
            look = IntArray(groups.size)
        }
        if (cells.size != w.cols * w.rows) cells = IntArray(w.cols * w.rows)
        val lw = w.cols * TS
        if (lw != tileW) {
            tileW = lw
            tileBmp = Bitmap.createBitmap(lw, PH, Bitmap.Config.ARGB_8888)
            tilePx = IntArray(lw * PH)
            shadowBmp = Bitmap.createBitmap(lw + 2, PH + 2, Bitmap.Config.ARGB_8888)
            shadowC = Canvas(shadowBmp)
            frameShadow = Bitmap.createBitmap(lw + 2, PH + 2, Bitmap.Config.ARGB_8888)
            frameShadowC = Canvas(frameShadow)
        }
    }

    /** A group on its own, as a mass of just its own pieces, for when it moves. */
    private fun bakeGroup(i: Int): Bitmap {
        val g = groups[i]
        var c0 = Int.MAX_VALUE; var r0 = Int.MAX_VALUE; var c1 = Int.MIN_VALUE; var r1 = Int.MIN_VALUE
        for (p in g.pieces) {
            c0 = min(c0, p.hx.toInt()); r0 = min(r0, p.hy.toInt()); c1 = max(c1, p.hx.toInt()); r1 = max(r1, p.hy.toInt())
        }
        val gw = c1 - c0 + 1
        val gh = r1 - r0 + 1
        val grid = IntArray(gw * gh)
        for (p in g.pieces) if (!p.spike) grid[(p.hy.toInt() - r0) * gw + p.hx.toInt() - c0] = 1
        val out = IntArray(gw * TS * gh * TS)
        Masonry.bake(out, gw * TS, gh * TS, 0, 0, grid, gw, gh, c0, r0, false, theme.stone)
        for (p in g.pieces) if (p.spike) Masonry.spike(out, gw * TS, gh * TS, (p.hx.toInt() - c0) * TS, (p.hy.toInt() - r0) * TS, p.dir, theme.spike)
        groupCol[i] = c0
        groupRow[i] = r0
        return Bitmap.createBitmap(out, gw * TS, gh * TS, Bitmap.Config.ARGB_8888)
    }

    /** The group's outline as dashes, 1 px inside its edge. */
    private fun bakeGhost(i: Int): Bitmap {
        val b = groupBmp[i]!!
        val w = b.width
        val h = b.height
        val col = groupCol[i]
        val row = groupRow[i]
        val gw = w / TS
        val grid = BooleanArray(gw * (h / TS))
        for (p in groups[i].pieces) if (!p.spike) grid[(p.hy.toInt() - row) * gw + p.hx.toInt() - col] = true
        fun inside(x: Int, y: Int) = x in 0 until w && y in 0 until h && grid[(y / TS) * gw + x / TS]
        val out = IntArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            if (!inside(x, y)) continue
            val edge = !inside(x - 1, y) || !inside(x + 1, y) || !inside(x, y - 1) || !inside(x, y + 1)
            val inner = !edge && (!inside(x - 2, y) || !inside(x + 2, y) || !inside(x, y - 2) || !inside(x, y + 2))
            if (edge && (x + y) and 3 != 3) out[y * w + x] = theme.stone.hi
            else if (inner && (x + y) and 3 == 1) out[y * w + x] = theme.stone.lo2
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    /**
     * How a group that does not rest is drawn this frame: 0 not at all, 1 solid, 2 faint outline, 3 bright outline.
     * A blinking group flickers ever faster before it vanishes, and its outline brightens just before it returns.
     */
    private fun lookOf(g: Group): Int {
        // circuits are all copper, drawn by the hardware painter
        if (g.circuit != null) return 0
        if (g.blink == null) return if (g.visible) 1 else 0
        if (!g.visible) return if (g.soon) 3 else 2
        if (g.warn <= 0f) return 1
        return if (floor(g.warn * (4f + 8f * g.warn)).toInt() and 1 == 1) 3 else 1
    }

    /** Bakes everything resting into the tile layer and its shadow. Runs on level start and when a trap fires. */
    private fun bakeLevel(w: World) {
        cells.fill(0)
        tilePx.fill(0)
        for (p in w.pieces) {
            if (p.spike || !restingPiece(p.group)) continue
            val c = p.hx.toInt()
            val r = p.hy.toInt()
            if (c in 0 until w.cols && r in 0 until w.rows) cells[r * w.cols + c] = 1
        }
        if (w.rooms == 1) Masonry.bake(tilePx, tileW, PH, 0, 0, cells, w.cols, w.rows, 0, 0, false, theme.stone)
        else {
            // each room is masonry of its own, so its frame looks exactly like a one-room level's (and a breach
            // between two rooms opens into empty space, not into a wall that carries on)
            val one = IntArray(ROOM_COLS * w.rows)
            for (room in 0 until w.rooms) {
                for (r in 0 until w.rows) System.arraycopy(cells, r * w.cols + room * ROOM_COLS, one, r * ROOM_COLS, ROOM_COLS)
                Masonry.bake(tilePx, tileW, PH, room * PW, 0, one, ROOM_COLS, w.rows, room * ROOM_COLS, 0, false, theme.stone)
            }
        }
        for (p in w.pieces) if (p.spike && restingPiece(p.group)) Masonry.spike(tilePx, tileW, PH, p.hx.toInt() * TS, p.hy.toInt() * TS, p.dir, theme.spike)
        tileBmp.setPixels(tilePx, 0, tileW, 0, 0, tileW, PH)
        shadowBmp.eraseColor(Color.TRANSPARENT)
        shadowC.drawBitmap(tileBmp, 2f, 2f, silhouette)
        baked = w
    }

    private fun restingPiece(g: Group?): Boolean = g == null || resting[groups.indexOf(g)]

    private fun groupX(i: Int, t: Float): Int {
        val g = groups[i]
        val jitter = if (g.mode == GroupMode.FALL || g.warn > 0f) (sin(t * 60f) * 0.8f).roundToInt() else 0
        return ((groupCol[i] + g.ox) * TS).roundToInt() + jitter
    }

    private fun groupY(i: Int) = ((groupRow[i] + groups[i].oy) * TS).roundToInt()

    private fun drawWorld(w: World, t: Float, particles: List<Particle>) {
        if (world !== w) newWorld(w)
        var dirty = baked !== w
        var moving = false
        for (i in 0 until groups.size) {
            val r = rests(groups[i])
            if (r != resting[i]) { resting[i] = r; dirty = true }
            look[i] = if (r) 0 else lookOf(groups[i])
            if (look[i] == 1) moving = true
        }
        if (dirty) bakeLevel(w)

        lc.save()
        lc.clipRect(cam, 0, cam + PW, PH)
        drawHalo(w, t)
        lc.restore()
        // one shadow pass for everything solid, then all tiles on top
        val shadow = if (!moving) shadowBmp else {
            frameShadow.eraseColor(Color.TRANSPARENT)
            frameShadowC.drawBitmap(shadowBmp, 0f, 0f, null)
            for (i in 0 until groups.size) {
                if (look[i] != 1) continue
                frameShadowC.drawBitmap(groupBmp[i]!!, groupX(i, t) + 2f, groupY(i) + 2f, silhouette)
            }
            frameShadow
        }
        lc.save()
        lc.clipRect(cam, 0, cam + PW + 2, PH + 2)
        lc.drawBitmap(shadow, 0f, 0f, shadowPaint)
        hw.shadow(w)
        lc.restore()
        lc.save()
        lc.clipRect(cam, 0, cam + PW, PH)
        lc.drawBitmap(tileBmp, 0f, 0f, null)
        for (i in 0 until groups.size) {
            when (look[i]) {
                1 -> {
                    lc.drawBitmap(groupBmp[i]!!, groupX(i, t).toFloat(), groupY(i).toFloat(), null)
                    if (groups[i].tilt != null) vial(i, w.tilt)
                    // about to vanish: its edge lights up in dashes, brighter the closer it gets
                    if (groups[i].warn > 0f) {
                        warnPaint.alpha = (140 + 115 * groups[i].warn).toInt()
                        lc.drawBitmap(ghostBmp[i]!!, groupX(i, t).toFloat(), groupY(i).toFloat(), warnPaint)
                    }
                }
                2, 3 -> {
                    ghostPaint.alpha = if (look[i] == 3) 235 else 95
                    lc.drawBitmap(ghostBmp[i]!!, groupX(i, t).toFloat(), groupY(i).toFloat(), ghostPaint)
                }
            }
        }
        spikeGleams(w, t)
        hw.under(w, t)
        net.under(w, t)
        drawDoor(w, t)
        for (i in 0 until w.saws.size) w.saws[i].path?.let { pathDots(it) }
        for (i in 0 until w.saws.size) { val s = w.saws[i]; drawSaw(s.x * TS, s.y * TS, s.r * TS, s.angle) }
        when (w.state) {
            WorldState.PLAYING -> { if (w.fake != null) winFx(w); drawPlayer(w) }
            WorldState.DEAD -> deathFx(w)
            WorldState.WON -> { winFx(w); drawPlayer(w) }
        }
        net.over(w)
        drawParticles(particles)
        lc.restore()
    }

    /** A glint that sweeps along every visible spike, left to right. */
    private fun spikeGleams(w: World, t: Float) {
        for (i in 0 until w.pieces.size) {
            val p = w.pieces[i]
            if (!p.spike || !p.visible || p.group?.circuit != null) continue
            val ph = frac(t * 0.4f - p.box.x * 0.03f - p.box.y * 0.011f)
            if (ph > 0.12f) continue
            val y = TS - 1 - (ph / 0.12f * 6.99f).toInt()
            val x = 4 - (y + 1) / 2 + 1
            val bx = (p.box.x * TS).roundToInt()
            val by = (p.box.y * TS).roundToInt()
            rect(bx + Masonry.spikeX(x, y, p.dir), by + Masonry.spikeY(x, y, p.dir), 1, 1, WHITE)
        }
    }

    // ---------- door ----------

    private fun buildDoor(): Bitmap {
        val w = 10
        val h = 13
        fun shape(x: Int, y: Int): Boolean {
            if (x !in 0 until w || y !in 0 until h) return false
            return !((y == 0 && (x <= 1 || x >= w - 2)) || (y == 1 && (x == 0 || x == w - 1)))
        }
        fun inside(x: Int, y: Int) = x in 2..7 && y in 3 until h && !(y == 3 && (x == 2 || x == 7))
        val out = IntArray((w + 2) * (h + 2))
        for (y in -1..h) for (x in -1..w) {
            val c = when {
                !shape(x, y) -> if (shape(x - 1, y) || shape(x + 1, y) || shape(x, y - 1) || shape(x, y + 1)) INK else 0
                inside(x, y) -> when {
                    x == 6 && y == 8 -> GOLD_HI
                    x == 6 && y == 9 -> GOLD_LO2
                    y == 3 || (y == 4 && (x == 2 || x == 7)) -> 0xFF120714.toInt()
                    else -> DOOR_DARK
                }
                x == 4 && y == 1 -> GOLD_SPARK
                x == 5 && y == 1 -> GOLD_HI
                !shape(x - 1, y) || !shape(x, y - 1) -> GOLD_HI
                !shape(x + 1, y) -> GOLD_LO2
                inside(x + 1, y) || inside(x, y + 1) -> GOLD_LO2
                inside(x - 1, y) -> GOLD_MID
                y == h - 1 -> GOLD_LO2
                else -> GOLD
            }
            out[(y + 1) * (w + 2) + x + 1] = c
        }
        return Bitmap.createBitmap(out, w + 2, h + 2, Bitmap.Config.ARGB_8888)
    }

    /** World 2's exit gate: brushed blue-steel server rack bulkhead with rack ticks and centered uplink LED housing. */
    private fun buildServerDoor(): Bitmap {
        val w = 10
        val h = 13
        fun shape(x: Int, y: Int) = x in 0 until w && y in 0 until h
        fun inside(x: Int, y: Int) = x in 2..7 && y in 3 until h
        val hi = 0xFFBCCAE2.toInt()
        val mid = 0xFF6B7A94.toInt()
        val shell = 0xFF3E4B64.toInt()
        val lo = 0xFF1A2338.toInt()
        val trim = 0xFF8898B4.toInt()
        val out = IntArray((w + 2) * (h + 2))
        for (y in -1..h) for (x in -1..w) {
            val c = when {
                !shape(x, y) -> if (shape(x - 1, y) || shape(x + 1, y) || shape(x, y - 1) || shape(x, y + 1)) INK else 0
                inside(x, y) -> when {
                    y == 3 -> 0xFF03050C.toInt()
                    x == 3 || x == 6 -> 0xFF111B30.toInt()
                    else -> 0xFF060B16.toInt()
                }
                (x == 1 || x == 8) && (y == 3 || y == 6 || y == 9) -> trim
                y == 1 && x == 3 -> hi
                y == 1 && x == 6 -> mid
                y == 1 && (x == 4 || x == 5) -> lo
                !shape(x - 1, y) || !shape(x, y - 1) -> hi
                !shape(x + 1, y) -> lo
                inside(x + 1, y) || inside(x, y + 1) -> lo
                inside(x - 1, y) -> mid
                y == h - 1 -> lo
                else -> shell
            }
            out[(y + 1) * (w + 2) + x + 1] = c
        }
        return Bitmap.createBitmap(out, w + 2, h + 2, Bitmap.Config.ARGB_8888)
    }

    /** World 3's door: a USB-C socket set upright in the board, silver shell, dark mouth, a contact tongue inside. */
    private fun buildUsbDoor(): Bitmap {
        val w = 10
        val h = 13
        fun shape(x: Int, y: Int): Boolean {
            if (x !in 0 until w || y !in 0 until h) return false
            return !((y == 0 && (x <= 1 || x >= w - 2)) || (y == 1 && (x == 0 || x == w - 1)))
        }
        fun inside(x: Int, y: Int) = x in 2..7 && y in 3 until h && !(y == 3 && (x == 2 || x == 7))
        val hi = 0xFFEEF3FA.toInt()
        val mid = 0xFFB4BFD0.toInt()
        val shell = 0xFF8C98AE.toInt()
        val lo = 0xFF596479.toInt()
        val out = IntArray((w + 2) * (h + 2))
        for (y in -1..h) for (x in -1..w) {
            val c = when {
                !shape(x, y) -> if (shape(x - 1, y) || shape(x + 1, y) || shape(x, y - 1) || shape(x, y + 1)) INK else 0
                inside(x, y) -> when {
                    y == 3 || (y == 4 && (x == 2 || x == 7)) -> 0xFF03060C.toInt()
                    // the tongue down the middle, with gold contacts on both sides of it
                    x == 4 || x == 5 -> if (y >= 5) 0xFF2C3650.toInt() else 0xFF0A0E18.toInt()
                    (x == 3 || x == 6) && y in 5 until h - 1 && y % 2 == 1 -> 0xFFE0A84A.toInt()
                    else -> 0xFF0A0E18.toInt()
                }
                x == 4 && y == 1 -> WHITE
                x == 5 && y == 1 -> hi
                !shape(x - 1, y) || !shape(x, y - 1) -> hi
                !shape(x + 1, y) -> lo
                inside(x + 1, y) || inside(x, y + 1) -> lo
                inside(x - 1, y) -> mid
                y == h - 1 -> lo
                else -> shell
            }
            out[(y + 1) * (w + 2) + x + 1] = c
        }
        return Bitmap.createBitmap(out, w + 2, h + 2, Bitmap.Config.ARGB_8888)
    }

    /** World 4's exit gate: chamfered obsidian-slate bulkhead with gilded rivets, framed lintel housing, and recessed threshold. */
    private fun buildKernelDoor(): Bitmap {
        val w = 10
        val h = 13
        fun shape(x: Int, y: Int): Boolean {
            if (x !in 0 until w || y !in 0 until h) return false
            return !(y == 0 && (x == 0 || x == w - 1))
        }
        fun inside(x: Int, y: Int) = x in 2..7 && y in 3 until h
        val hi = 0xFF88769C.toInt()
        val mid = 0xFF564868.toInt()
        val shell = 0xFF3A2F48.toInt()
        val lo = 0xFF20182C.toInt()
        val rivet = 0xFFFFE096.toInt()
        val lintel = 0xFFD9A648.toInt()
        val lintelHi = 0xFFFFF4CC.toInt()
        val out = IntArray((w + 2) * (h + 2))
        for (y in -1..h) for (x in -1..w) {
            val c = when {
                !shape(x, y) -> if (shape(x - 1, y) || shape(x + 1, y) || shape(x, y - 1) || shape(x, y + 1)) INK else 0
                inside(x, y) -> when {
                    y == 3 -> 0xFF050208.toInt()
                    x == 4 || x == 5 -> 0xFF1A1228.toInt()
                    else -> 0xFF0A0610.toInt()
                }
                (x == 1 || x == 8) && (y == 1 || y == 11) -> rivet
                y == 1 && x == 3 -> lintelHi
                y == 1 && x == 6 -> lintel
                y == 1 && (x == 4 || x == 5) -> lo
                !shape(x - 1, y) || !shape(x, y - 1) -> hi
                !shape(x + 1, y) -> lo
                inside(x + 1, y) || inside(x, y + 1) -> lo
                inside(x - 1, y) -> mid
                y == h - 1 -> lo
                else -> shell
            }
            out[(y + 1) * (w + 2) + x + 1] = c
        }
        return Bitmap.createBitmap(out, w + 2, h + 2, Bitmap.Config.ARGB_8888)
    }

    private fun doorX(w: World) = (w.door.box.x * TS).roundToInt() + 1
    private fun doorTop(w: World) = if (w.door.hanging) (w.door.box.y * TS).roundToInt() else (w.door.box.b * TS).roundToInt() - 13
    /** Seconds since Bevel reached the door, for a real win or a fake one alike; -1 otherwise. */
    private fun winAge(w: World) = when {
        w.state == WorldState.WON -> w.time - w.stateTime
        w.fake != null -> w.time - w.fakeTime
        else -> -1f
    }

    private fun drawHalo(w: World, t: Float) {
        val won = winAge(w)
        val a = if (won >= 0f) min(1f, 0.7f + won * 2f) else 0.62f + 0.18f * sin(t * 2.6f) + 0.06f * sin(t * 11f)
        glowPaint.alpha = (a * 255).toInt()
        val cx = doorX(w) + 5
        val cy = doorTop(w) + 7
        val halo = when (theme.door) {
            DoorStyle.ARCH -> doorHalo
            DoorStyle.SERVER -> doorHaloServer
            DoorStyle.USB -> doorHaloCool
            DoorStyle.KERNEL -> doorHaloKernel
        }
        lc.drawBitmap(halo, (cx - halo.width / 2).toFloat(), (cy - halo.height / 2).toFloat(), glowPaint)
    }

    private fun drawDoor(w: World, t: Float) {
        val flip = w.door.hanging
        val x = doorX(w)
        val top = doorTop(w)
        rect(x + 2, top + 2, 10, 13, SHADOW)
        val bmp = when (theme.door) {
            DoorStyle.ARCH -> if (flip) doorFlipped else door
            DoorStyle.SERVER -> if (flip) serverDoorFlipped else serverDoor
            DoorStyle.USB -> if (flip) usbDoorFlipped else usbDoor
            DoorStyle.KERNEL -> if (flip) kernelDoorFlipped else kernelDoor
        }
        lc.drawBitmap(bmp, x - 1f, top - 1f, null)
        val won = winAge(w)
        val glow = if (won >= 0f) min(1f, 0.5f + won * 3f) else 0.62f + 0.22f * sin(t * 5f)
        val wash: Int
        val warm: Int
        val hot: Int
        when (theme.door) {
            DoorStyle.ARCH -> {
                wash = Color.argb((glow * 90).toInt(), 220, 80, 50)
                warm = Color.argb((glow * 170).toInt(), 255, 150, 60)
                hot = Color.argb((glow * 220).toInt(), 255, 214, 130)
            }
            DoorStyle.SERVER -> {
                wash = Color.argb((glow * 90).toInt(), 28, 120, 195)
                warm = Color.argb((glow * 175).toInt(), 66, 200, 255)
                hot = Color.argb((glow * 225).toInt(), 200, 245, 255)
            }
            DoorStyle.USB -> {
                wash = Color.argb((glow * 90).toInt(), 40, 170, 150)
                warm = Color.argb((glow * 170).toInt(), 60, 220, 190)
                hot = Color.argb((glow * 220).toInt(), 190, 255, 236)
            }
            DoorStyle.KERNEL -> {
                wash = Color.argb((glow * 92).toInt(), 180, 118, 42)
                warm = Color.argb((glow * 175).toInt(), 255, 200, 96)
                hot = Color.argb((glow * 225).toInt(), 255, 242, 186)
            }
        }
        // light pools at the threshold and fades toward the lintel
        val y0 = if (flip) top else top + 4
        rect(x + 2, y0, 6, 9, wash)
        rect(x + 2, if (flip) top else top + 9, 6, 4, warm)
        rect(x + 3, if (flip) top else top + 11, 4, 2, hot)
        when (theme.door) {
            DoorStyle.ARCH -> if (won < 0f) rect(x + 6, if (flip) top + 4 else top + 8, 1, 1, GOLD_HI)
            DoorStyle.SERVER -> {
                val led = when {
                    won >= 0f -> WHITE
                    (t * 2.5f).toInt() % 2 == 0 -> 0xFF42D8FF.toInt()
                    else -> 0xFF1A5E82.toInt()
                }
                rect(x + 4, if (flip) top + 11 else top + 1, 2, 1, led)
            }
            DoorStyle.USB -> rect(x + 8, if (flip) top + 10 else top + 2, 1, 1, if (won >= 0f || (t * 2.5f).toInt() % 2 == 0) MINT_HI else TEAL)
            DoorStyle.KERNEL -> {
                val led = when {
                    won >= 0f -> WHITE
                    (t * 2.5f).toInt() % 2 == 0 -> 0xFF5CFF8A.toInt()
                    else -> 0xFF28784A.toInt()
                }
                rect(x + 4, if (flip) top + 11 else top + 1, 2, 1, led)
            }
        }
    }

    /** A spirit level set into the top of a tilt group; its bead rolls with the tilt. */
    private fun vial(i: Int, tilt: Float) {
        val cx = groupX(i, 0f) + groupBmp[i]!!.width / 2
        val y = groupY(i) + 2
        rect(cx - 6, y, 13, 4, INK)
        rect(cx - 5, y + 1, 11, 2, TEAL)
        rect(cx - 5, y + 1, 11, 1, 0xFF6FD6CC.toInt())
        rect(cx, y, 1, 1, GOLD_LO2); rect(cx, y + 3, 1, 1, GOLD_LO2)
        val bx = cx + (tilt * 4f).roundToInt()
        rect(bx - 1, y + 1, 3, 2, MINT_HI)
        rect(bx - 1, y + 1, 1, 1, WHITE)
    }

    // ---------- saws ----------

    /** Faint dots along a saw's track, brighter at the turning points. */
    private fun pathDots(p: Action.PathSaw) {
        val pts = p.points
        val n = if (p.loop) pts.size else pts.size - 1
        for (k in 0 until n) {
            val (x0, y0) = pts[k]
            val (x1, y1) = pts[(k + 1) % pts.size]
            val len = hypot(x1 - x0, y1 - y0) * TS
            val steps = max(1, (len / 4f).roundToInt())
            for (s in 0 until steps) {
                val f = s / steps.toFloat()
                rect((x0 + (x1 - x0) * f) * TS, (y0 + (y1 - y0) * f) * TS, 1f, 1f, PATH_DOT)
            }
        }
        for ((x, y) in pts) { rect(x * TS - 1, y * TS - 1, 3f, 3f, PATH_DOT); rect(x * TS, y * TS, 1f, 1f, STEEL_LO) }
    }

    private fun sawFrames(r: Float): Array<Bitmap> {
        val key = (r * 10f).roundToInt()
        return sawCache.getOrPut(key) {
            val ri = r.roundToInt() + 2
            val size = ri * 2 + 1
            Array(SAW_FRAMES) { frame ->
                val ang = frame * (2f * PI.toFloat() / 5f) / SAW_FRAMES
                val out = IntArray(size * size)
                for (y in -ri..ri) for (x in -ri..ri) {
                    val d = sqrt((x * x + y * y).toFloat())
                    if (d > r + 1f) continue
                    val a = atan2(y.toFloat(), x.toFloat()) + ang
                    val tooth = d > r - 1.6f && (floor(a / (PI.toFloat() / 5f)).toInt() and 1) == 0
                    val color = when {
                        d > r -> if (tooth) 0 else INK
                        d < 1.5f -> RED_BTN
                        tooth -> INK
                        d > r - 1.6f -> STEEL_LO
                        x + y < -1 && d < r - 2.5f -> WHITE
                        else -> STEEL
                    }
                    if (color != 0) out[(y + ri) * size + (x + ri)] = color
                }
                Bitmap.createBitmap(out, size, size, Bitmap.Config.ARGB_8888)
            }
        }
    }

    private fun drawSaw(cx: Float, cy: Float, r: Float, angle: Float) {
        val frames = sawFrames(r)
        val period = 2f * PI.toFloat() / 5f
        val idx = Math.floorMod(floor((angle / period) * SAW_FRAMES).toInt(), SAW_FRAMES)
        val bmp = frames[idx]
        val half = bmp.width / 2
        lc.drawBitmap(bmp, (cx - half).roundToInt().toFloat(), (cy - half).roundToInt().toFloat(), null)
    }

    // ---------- hero ----------

    private fun drawPlayer(w: World) {
        val p = w.player
        val flip = w.gravity < 0
        var cx = p.box.cx * TS
        var feet = (if (flip) p.box.y else p.box.b) * TS
        val age = w.time - w.spawnTime
        var k = if (age < POP) popScale(age / POP) else 1f
        val won = winAge(w)
        if (won >= 0f) {
            // sucked into the door
            val f = min(1f, won / SUCK)
            if (f >= 1f) return
            val e = f * f
            cx += ((doorX(w) + 5) - cx) * e
            feet += ((doorTop(w) + 7) + (if (flip) -3.5f else 3.5f) - feet) * e
            k = 1f - e
        }
        val playing = w.state == WorldState.PLAYING
        val pw = max(1, (6 / sqrt(p.squash) * k).roundToInt())
        val ph = max(1, (7 * p.squash * k).roundToInt())
        val running = playing && p.grounded && abs(p.vx) > 1.5f
        val bob = if (running && sin(w.time * 26f) > 0.2f) 1 else 0
        val x = (cx - pw / 2f).roundToInt()
        val y = if (flip) feet.roundToInt() + bob else feet.roundToInt() - ph - bob
        rect(x + 2, y + 2, pw, ph, SHADOW)
        if (playing && abs(p.vx) > 6f) {
            // speed lines trailing behind
            val back = if (p.vx > 0) x - 3 else x + pw + 2
            val step = if (p.vx > 0) -2 else 2
            rect(back, y + 1, 1, ph - 2, 0x806CF2C2.toInt())
            rect(back + step, y + 2, 1, max(1, ph - 4), 0x406CF2C2)
        }
        rect(x - 1, y, pw + 2, ph, HERO_OUT); rect(x, y - 1, pw, ph + 2, HERO_OUT)
        rect(x, y, pw, ph, MINT)
        rect(x, y, pw, 1, MINT_HI); rect(x, y, 1, ph, MINT_HI)
        rect(x, y + ph - 1, pw, 1, MINT_LO); rect(x + pw - 1, y + 1, 1, ph - 1, MINT_LO)
        var hot = false
        if (playing && winAge(w) < 0f && w.heaters.isNotEmpty()) {
            for (h in w.heaters.values) {
                if (!h.melted && h.standing && h.heat >= Hardware.HOT) { hot = true; break }
            }
        }
        var gust: Blower? = null
        if (playing && winAge(w) < 0f && !p.grounded && w.fans.isNotEmpty()) {
            for (i in 0 until w.fans.size) {
                val f = w.fans[i]
                if (f.blows(p.box)) { gust = f; break }
            }
        }
        if (gust != null) {
            val phase = (w.time * 18f).toInt() and 3
            val dir = gust.fan.dir
            val rev = gust.wind < 0f
            val vertical = dir == Dir.UP || dir == Dir.DOWN
            if (vertical) {
                val side = if (p.facing > 0) x - 2 else x + pw + 1
                rect(side, y + 1 + phase, 1, 2, 0x70E6FAFF)
            } else {
                val blowsRight = (dir == Dir.RIGHT) != rev
                val wx = if (blowsRight) x - 3 else x + pw + 1
                rect(wx, y + 1 + phase, 2, 1, 0x70E6FAFF)
            }
        }
        if (pw > 4 && ph > 4) {
            if (ph > 5) rect(x, y, 1, 1, WHITE)
            val ey = if (flip) y + ph - 4 else y + 2
            val ex = x
            if (!hot && playing && (w.time + 1.3f) % 3.4f < 0.12f) {
                if (pw <= 5) {
                    rect(ex + 1, ey + 1, 1, 1, HERO_OUT); rect(ex + 3, ey + 1, 1, 1, HERO_OUT)
                } else {
                    rect(ex + 1, ey + 1, 2, 1, HERO_OUT); rect(ex + pw - 3, ey + 1, 2, 1, HERO_OUT)
                }
            } else {
                val look = if (hot) ((w.time * 16f).toInt() and 1) else if (p.facing > 0) 1 else 0
                val up = if (flip) (if (p.vy > 5f) 1 else 0) else (if (p.vy < -5f) 0 else 1)
                if (pw <= 5) {
                    rect(ex + 1, ey, 1, 2, WHITE); rect(ex + 3, ey, 1, 2, WHITE)
                    rect(ex + 1, ey + up, 1, 1, DOOR_DARK); rect(ex + 3, ey + up, 1, 1, DOOR_DARK)
                } else {
                    rect(ex + 1, ey, 2, 2, WHITE); rect(ex + pw - 3, ey, 2, 2, WHITE)
                    rect(ex + 1 + look, ey + up, 1, 1, DOOR_DARK); rect(ex + pw - 3 + look, ey + up, 1, 1, DOOR_DARK)
                }
            }
        }
        if (hot && ((w.time * 24f).toInt() and 1 == 0)) {
            rect(x + 1 + ((w.time * 14f).toInt() % max(1, pw - 2)), if (flip) y - 1 else y + ph, 1, 1, GOLD_HI)
        }
        if (playing && w.swapped && winAge(w) < 0f) {
            val hy = if (flip) y + ph + 2 else y - 3
            val ox1 = (cos(w.time * 9f) * 4f).roundToInt()
            rect(cx.roundToInt() + ox1, hy, 1, 1, GOLD_HI)
            rect(cx.roundToInt() - ox1, hy, 1, 1, DEVIL_RED)
        }
    }

    private fun deathFx(w: World) {
        val a = w.time - w.stateTime
        val b = w.player.box
        val cx = b.cx * TS
        val cy = b.cy.coerceIn(0.6f, w.rows - 0.6f) * TS
        val by = (b.y.coerceIn(0.2f, w.rows - 1.0f)) * TS
        if (a < Game.DEATH_HITSTOP) rect(b.x * TS - 1, by - 1, b.w * TS + 2, b.h * TS + 2, WHITE)
        else if (a < 0.36f) {
            val fa = a - Game.DEATH_HITSTOP
            val r = 3f + fa * 58f
            for (i in 0 until 20) {
                if (fa > 0.17f && i % 2 == 1) continue
                val ang = i * (PI.toFloat() / 10f) + fa * 2f
                rect(cx + cos(ang) * r, cy + sin(ang) * r, 1f, 1f, if (fa < 0.12f) WHITE else MINT_HI)
            }
        }
    }

    private fun winFx(w: World) {
        val a = winAge(w)
        val cx = doorX(w) + 5f
        val cy = doorTop(w) + 7f
        val burst = a - SUCK * 0.8f
        if (burst < 0f || burst > 0.42f) return
        val f = burst / 0.42f
        val len = 6f + 40f * sqrt(f)
        val start = 5f + 20f * f * f
        val rayIn: Int
        val rayOut: Int
        when (theme.door) {
            DoorStyle.ARCH -> { rayIn = GOLD_SPARK; rayOut = GOLD_HI }
            DoorStyle.SERVER -> { rayIn = 0xFFC8F4FF.toInt(); rayOut = 0xFF42C8FF.toInt() }
            DoorStyle.USB -> { rayIn = 0xFFB8FFE8.toInt(); rayOut = 0xFF48E8C8.toInt() }
            DoorStyle.KERNEL -> { rayIn = 0xFFFFF4CC.toInt(); rayOut = 0xFFFFD068.toInt() }
        }
        for (i in 0 until 12) {
            val ang = i * (PI.toFloat() / 6f) + 0.2f + burst * 0.8f
            val ca = cos(ang)
            val sa = sin(ang)
            var d = start
            while (d < len) {
                rect(cx + ca * d, cy + sa * d * 0.85f, 1f, 1f, if (d < len - 6f) rayIn else rayOut)
                d += if (i % 2 == 0) 2f else 3f
            }
        }
        if (burst < 0.2f) {
            val r = 3f + burst * 70f
            for (i in 0 until 24) {
                val ang = i * (PI.toFloat() / 12f)
                rect(cx + cos(ang) * r, cy + sin(ang) * r * 0.85f, 1f, 1f, WHITE)
            }
        }
    }

    private fun drawParticles(particles: List<Particle>) {
        for (i in 0 until particles.size) {
            val p = particles[i]
            val x = p.x * TS
            val y = p.y * TS
            when {
                p.dust -> {
                    val s = (p.size * p.life / p.life0 + 0.6f).toInt()
                    when {
                        s >= 4 -> rect(x - 1, y - 1, 3f, 3f, p.color)
                        s == 3 -> { rect(x - 1, y, 3f, 1f, p.color); rect(x, y - 1, 1f, 3f, p.color) }
                        s == 2 -> rect(x, y, 2f, 1f, p.color)
                        s == 1 -> rect(x, y, 1f, 1f, p.color)
                    }
                }
                p.size >= 3 -> { rect(x - 1, y - 1, 4f, 4f, HERO_OUT); rect(x, y, 2f, 2f, p.color) }
                else -> rect(x, y, p.size.toFloat(), p.size.toFloat(), p.color)
            }
        }
    }

    companion object {
        /** How far the backdrop slides, in pixels. */
        const val PARALLAX = 20
        /** Seconds the pan cue lingers after the pan. */
        private const val CUE_TAIL = 0.35f
        const val POP = 0.32f
        const val SUCK = 0.42f
        private const val SAW_FRAMES = 8
        private const val PATH_DOT = 0x8CD9DBE6.toInt()

        /** Grows from nothing with a little overshoot. */
        fun popScale(f: Float): Float {
            val u = f - 1f
            return 1f + 2.4f * u * u * u + 1.4f * u * u
        }

        private fun frac(v: Float) = v - floor(v)
    }
}
