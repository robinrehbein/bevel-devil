package com.robinrehbein.beveldevil.render

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.sqrt

/** The far-back centerpiece painted on a [PcbPalette] backdrop. */
enum class PcbCenter { CPU, FIRMWARE, KERNEL }

/** Colors of one circuit-board or kernel-space variant: the mask, its traces, and the parts on it. */
class PcbPalette(
    /** Solder mask or void gradient, top to bottom (4 bands, dithered into each other). */
    val mask: IntArray,
    val trace: Int,
    val via: Int,
    val hole: Int,
    val pad: Int,
    val chip: Int,
    val chipRim: Int,
    val pin: Int,
    val cap: Int,
    val ledColors: IntArray,
    /** The far-back centerpiece: CPU (World 3 Acts 1–2), firmware flash chip (World 3 Act 3), or privilege rings (World 4). */
    val center: PcbCenter,
)

/**
 * World 3's circuit board and World 4's concentric privilege-ring kernel space seen from above.
 * Everything stays within a few steps of the mask color so the playfield reads clearly in front of it;
 * only the status LEDs are bright, and they blink slowly.
 */
object Pcb {
    val GREEN = PcbPalette(
        intArrayOf(0xFF0A1F19.toInt(), 0xFF0B231C.toInt(), 0xFF0D271F.toInt(), 0xFF0F2B22.toInt()),
        0xFF16392C.toInt(), 0xFF24584A.toInt(), 0xFF040F0A.toInt(), 0xFF6E5A30.toInt(),
        0xFF141C22.toInt(), 0xFF26313A.toInt(), 0xFF5A6258.toInt(), 0xFF2A3A52.toInt(),
        intArrayOf(0xFF49E8A0.toInt(), 0xFF49E8A0.toInt(), 0xFFE8B84A.toInt(), 0xFFE2344E.toInt()),
        PcbCenter.CPU,
    )
    val BLUE = PcbPalette(
        intArrayOf(0xFF09152C.toInt(), 0xFF0A1932.toInt(), 0xFF0C1D39.toInt(), 0xFF0E2140.toInt()),
        0xFF17315C.toInt(), 0xFF27508A.toInt(), 0xFF030A1A.toInt(), 0xFF5A6070.toInt(),
        0xFF121A2A.toInt(), 0xFF26324A.toInt(), 0xFF6A7488.toInt(), 0xFF2A3A5A.toInt(),
        intArrayOf(0xFF6CE8FF.toInt(), 0xFF6CE8FF.toInt(), 0xFFB8F4FF.toInt(), 0xFFE2344E.toInt()),
        PcbCenter.FIRMWARE,
    )
    /** World 4 (ROOT #): crimson-obsidian kernel space with panic-red and terminal-mint LEDs. */
    val CRIMSON = PcbPalette(
        intArrayOf(0xFF18060E.toInt(), 0xFF1D0711.toInt(), 0xFF230914.toInt(), 0xFF290B18.toInt()),
        0xFF3E1224.toInt(), 0xFF681E38.toInt(), 0xFF090205.toInt(), 0xFF7A5A3A.toInt(),
        0xFF1A0D16.toInt(), 0xFF3A1A2C.toInt(), 0xFF8C6A7A.toInt(), 0xFF3C1628.toInt(),
        intArrayOf(0xFFFF4E5E.toInt(), 0xFFFF4E5E.toInt(), 0xFF5CFF8A.toInt(), 0xFFFFD98A.toInt()),
        PcbCenter.KERNEL,
    )
    /** World 4, act 3 ("Ring Zero", 4-33 to 4-48): deep obsidian-violet void with gilded traces and gold/crimson/mint LEDs. */
    val RING_ZERO = PcbPalette(
        intArrayOf(0xFF0A0614.toInt(), 0xFF0D0819.toInt(), 0xFF100A1F.toInt(), 0xFF140D26.toInt()),
        0xFF281C44.toInt(), 0xFF4A3472.toInt(), 0xFF040208.toInt(), 0xFF564428.toInt(),
        0xFF120E20.toInt(), 0xFF342652.toInt(), 0xFF5E5246.toInt(), 0xFF2B1C42.toInt(),
        intArrayOf(0xFFFFD98A.toInt(), 0xFFFF4E5E.toInt(), 0xFF5CFF8A.toInt(), 0xFFFFF4CC.toInt()),
        PcbCenter.KERNEL,
    )

    private const val MAX_LEDS = 12

    fun backdrop(w: Int, h: Int, p: PcbPalette): Backdrop {
        val out = IntArray(w * h)
        val leds = ArrayList<Int>()
        mask(out, w, h, p)
        if (p.center == PcbCenter.KERNEL) {
            kernelBackdrop(out, leds, w, h, p)
            return Backdrop(Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888), leds.toIntArray())
        }
        val ox = maxOf(0, (w - (PW + 2 * WorldPainter.PARALLAX)) / 2)
        val oy = maxOf(0, (h - PH) / 2)
        pour(out, w, h, w * 0.14f, h * 0.34f, 34, 20, p)
        pour(out, w, h, w * 0.70f, h * 0.22f, 40, 14, p)
        // routed buses: long runs with one 45° jog, far-back and faint (ox/oy keep tall & wide screens framed)
        bus(out, w, h, 0, 24 + oy, 3, 130 + ox, 6, p.trace)
        bus(out, w, h, 150 + ox, 58 + oy, 4, 140 + ox, -8, p.trace)
        bus(out, w, h, 60 + ox, 92 + oy, 3, 160 + ox, 7, p.trace)
        bus(out, w, h, -20, 112 + oy, 3, 120 + ox, -6, p.trace)
        busV(out, w, h, 30 + ox, 0, 3, 60 + oy, 6, p.trace)
        busV(out, w, h, 232 + ox, 40 + oy, 4, 70 + oy, -6, p.trace)
        // the centerpiece
        if (p.center == PcbCenter.FIRMWARE) firmwareChip(out, w, h, 132 + ox, 44 + oy, p) else cpu(out, w, h, 176 + ox, 26 + oy, p)
        // small parts
        for (i in 0 until 16) {
            val k = Masonry.hash(i, 303)
            val x = 6 + Math.floorMod(k, w - 14)
            val y = 10 + Math.floorMod(k ushr 9, h - 40)
            when (i % 4) {
                0, 1 -> resistor(out, w, h, x, y, i % 2 == 0, p)
                2 -> mlcc(out, w, h, x, y, p)
                else -> soic(out, w, h, x, y, 12, 8, p)
            }
        }
        can(out, w, h, 58 + ox, 38 + oy, 6, p)
        can(out, w, h, 214 + ox, 24 + oy, 5, p)
        qfp(out, w, h, 20 + ox, 62 + oy, 22, p)
        if (p.center == PcbCenter.FIRMWARE) crystal(out, w, h, 186 + ox, 100 + oy, p) else soic(out, w, h, 196 + ox, 96 + oy, 16, 10, p)
        // vias, scattered on grid points
        for (i in 0 until 46) {
            val k = Masonry.hash(i, 505)
            via(out, w, h, 4 + Math.floorMod(k, (w - 8) / 6) * 6, 6 + Math.floorMod(k ushr 10, (h - 14) / 6) * 6, p)
        }
        // status lights next to parts
        val spots = listOf(
            (40 + ox) to (14 + oy), (96 + ox) to (30 + oy), (246 + ox) to (60 + oy), (176 + ox) to (18 + oy),
            (12 + ox) to (100 + oy), (226 + ox) to (86 + oy), (100 + ox) to (72 + oy), (270 + ox) to (26 + oy),
        )
        for ((i, s) in spots.withIndex()) {
            if (leds.size >= 4 * MAX_LEDS || s.first !in 4 until w - 4 || s.second !in 4 until h - 4) continue
            val k = Masonry.hash(i, 909)
            val col = p.ledColors[Math.floorMod(k, p.ledColors.size)]
            led(out, w, h, s.first, s.second, col, p.chip)
            leds.add(s.first); leds.add(s.second); leds.add(col); leds.add(k ushr 8 and 255)
        }
        return Backdrop(Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888), leds.toIntArray())
    }

    /** World 4's symmetric kernel-space scenery: concentric privilege rings, `#` core, cardinal buses and registers. */
    private fun kernelBackdrop(out: IntArray, leds: ArrayList<Int>, w: Int, h: Int, p: PcbPalette) {
        val cx = w / 2
        val cy = h / 2 + 4
        pour(out, w, h, w * 0.16f, cy.toFloat(), 36, 28, p)
        pour(out, w, h, w * 0.84f, cy.toFloat(), 36, 28, p)
        // cardinal kernel bus lanes: center lane reaches Ring 0 (±17), outer lanes stop at Ring 1 (±28)
        for (lane in -1..1) {
            val o = lane * 3
            val end = if (lane == 0) 17 else 28
            for (x in 0..cx - end) put(out, w, h, x, cy + o, p.trace)
            for (x in cx + end until w) put(out, w, h, x, cy + o, p.trace)
            for (y in 0..cy - end) put(out, w, h, cx + o, y, p.trace)
            for (y in cy + end until h) put(out, w, h, cx + o, y, p.trace)
        }
        // symmetric 45° fan-out buses branching off the cardinal bus outside Ring 3 to frame wide screens
        if (cx > 110) {
            for (dx in 0..20) {
                for (sign in intArrayOf(-1, 1)) {
                    put(out, w, h, cx - 66 - dx, cy + sign * (3 + dx), p.trace)
                    put(out, w, h, cx + 66 + dx, cy + sign * (3 + dx), p.trace)
                }
            }
            for (x in 0..cx - 86) {
                for (sign in intArrayOf(-1, 1)) put(out, w, h, x, cy + sign * 23, p.trace)
            }
            for (x in cx + 86 until w) {
                for (sign in intArrayOf(-1, 1)) put(out, w, h, x, cy + sign * 23, p.trace)
            }
        }
        // concentric privilege rings and central # vault
        kernelCore(out, w, h, cx, cy, p)
        // subtle terminal dots capping the outer cardinal bus lanes at Ring 1
        for (o in intArrayOf(-3, 3)) {
            put(out, w, h, cx - 28, cy + o, p.via)
            put(out, w, h, cx + 28, cy + o, p.via)
            put(out, w, h, cx + o, cy - 28, p.via)
            put(out, w, h, cx + o, cy + 28, p.via)
        }
        // flanking register / page-table blocks outside Ring 3 (odd sizes for exact bilateral symmetry)
        val qfpSize = 19
        if (cx - 105 in 4..(w - qfpSize - 4)) qfp(out, w, h, cx - 105, cy - 9, qfpSize, p)
        if (cx + 87 in 4..(w - qfpSize - 4)) qfp(out, w, h, cx + 87, cy - 9, qfpSize, p)
        val regSpots = listOf(
            (cx - 89) to (cy - 44),
            (cx + 77) to (cy - 44),
            (cx - 89) to (cy + 36),
            (cx + 77) to (cy + 36),
        )
        for ((rx, ry) in regSpots) {
            if (rx in 4..(w - 17) && ry in 4..(h - 13)) soic(out, w, h, rx, ry, 13, 9, p)
        }
        // quiet symmetric outer register pair on wide select canvases
        if (w >= 340) {
            for (rx in intArrayOf(cx - 154, cx + 144)) {
                if (rx in 4..(w - 15)) soic(out, w, h, rx, cy - 4, 11, 9, p)
            }
        }
        // calm grid vias strictly outside Ring 3 and off existing traces/packages
        val viaCount = maxOf(40, w / 6)
        for (i in 0 until viaCount) {
            val k = Masonry.hash(i, 719)
            val vx = 6 + Math.floorMod(k, (w - 12) / 8) * 8
            val vy = 6 + Math.floorMod(k ushr 10, (h - 12) / 8) * 8
            val dx = vx - cx
            val dy = vy - cy
            if (dx * dx + dy * dy <= 60 * 60) continue
            if (!viaClear(out, w, h, vx, vy, p)) continue
            via(out, w, h, vx, vy, p)
        }
        // symmetric status lights on ring/bus junctions
        val spots = listOf(
            (cx - 42) to (cy - 28),
            (cx + 42) to (cy - 28),
            (cx - 42) to (cy + 28),
            (cx + 42) to (cy + 28),
            (cx - 72) to (cy - 9),
            (cx + 72) to (cy + 9),
            (cx - 98) to (cy - 30),
            (cx + 98) to (cy + 30),
        )
        for ((i, s) in spots.withIndex()) {
            if (leds.size >= 4 * MAX_LEDS || s.first !in 4 until w - 4 || s.second !in 4 until h - 4) continue
            val k = Masonry.hash(i, 947)
            val col = p.ledColors[Math.floorMod(k, p.ledColors.size)]
            led(out, w, h, s.first, s.second, col, p.chip)
            leds.add(s.first); leds.add(s.second); leds.add(col); leds.add(k ushr 8 and 255)
        }
    }

    // ---------- helpers ----------

    private fun put(out: IntArray, w: Int, h: Int, x: Int, y: Int, c: Int) {
        if (x in 0 until w && y in 0 until h) out[y * w + x] = c
    }

    private fun fill(out: IntArray, w: Int, h: Int, x: Int, y: Int, rw: Int, rh: Int, c: Int) {
        for (yy in y until y + rh) for (xx in x until x + rw) put(out, w, h, xx, yy, c)
    }

    /** Solder mask: four bands dithered into one another, with the odd brighter speck. */
    private fun mask(out: IntArray, w: Int, h: Int, p: PcbPalette) {
        for (y in 0 until h) {
            val f = y / (h - 1f) * 3f
            val band = f.toInt().coerceIn(0, 2)
            val frac = f - band
            for (x in 0 until w) {
                val hi = frac > bayer(x, y)
                var c = p.mask[if (hi) band + 1 else band]
                if ((x != 0 || (y != 0 && y != h - 1)) && Masonry.hash(x, y) and 63 == 0) c = Fx.blend(c, 0x10FFFFFF)
                out[y * w + x] = c
            }
        }
    }

    /** A ground-pour patch: checker hatch a hair lighter than the mask, soft at the rim. */
    private fun pour(out: IntArray, w: Int, h: Int, cx: Float, cy: Float, rx: Int, ry: Int, p: PcbPalette) {
        for (y in (cy - ry).toInt()..(cy + ry).toInt()) for (x in (cx - rx).toInt()..(cx + rx).toInt()) {
            if (x !in 0 until w || y !in 0 until h) continue
            val dx = (x - cx) / rx
            val dy = (y - cy) / ry
            if (dx * dx + dy * dy > 1f) continue
            if ((x + y) and 1 == 0) out[y * w + x] = Fx.blend(out[y * w + x], (0x10 shl 24) or (p.via and 0xFFFFFF))
        }
    }

    /** [n] parallel lanes [gap] px apart, running [len] px right from ([x0], [y0]), jogging [jog] px up/down by 45° mid-way. */
    private fun bus(out: IntArray, w: Int, h: Int, x0: Int, y0: Int, n: Int, len: Int, jog: Int, c: Int) {
        val a = len / 2 - Math.abs(jog) / 2
        for (lane in 0 until n) {
            val y = y0 + lane * 4
            var yy = y
            for (dx in 0..len + Math.abs(jog)) {
                val x = x0 + dx
                if (dx in a until a + Math.abs(jog)) yy += if (jog > 0) 1 else -1
                put(out, w, h, x, yy, c)
                if (dx in a until a + Math.abs(jog)) put(out, w, h, x, yy - 1, c)
            }
            // pad at the lane's end
            fill(out, w, h, x0 + len + Math.abs(jog), yy - 1, 2, 3, c)
        }
    }

    private fun busV(out: IntArray, w: Int, h: Int, x0: Int, y0: Int, n: Int, len: Int, jog: Int, c: Int) {
        val a = len / 2 - Math.abs(jog) / 2
        for (lane in 0 until n) {
            var xx = x0 + lane * 4
            for (dy in 0..len + Math.abs(jog)) {
                if (dy in a until a + Math.abs(jog)) xx += if (jog > 0) 1 else -1
                put(out, w, h, xx, y0 + dy, c)
            }
        }
    }

    private fun via(out: IntArray, w: Int, h: Int, x: Int, y: Int, p: PcbPalette) {
        for (dy in -1..1) for (dx in -1..1) if (dx != 0 || dy != 0) put(out, w, h, x + dx, y + dy, p.trace)
        put(out, w, h, x, y, p.hole)
    }

    private fun resistor(out: IntArray, w: Int, h: Int, x: Int, y: Int, horiz: Boolean, p: PcbPalette) {
        val bw = if (horiz) 6 else 3
        val bh = if (horiz) 3 else 6
        fill(out, w, h, x, y, bw, bh, p.chip)
        if (horiz) { fill(out, w, h, x, y, 1, 3, p.pad); fill(out, w, h, x + 5, y, 1, 3, p.pad) }
        else { fill(out, w, h, x, y, 3, 1, p.pad); fill(out, w, h, x, y + 5, 3, 1, p.pad) }
    }

    private fun mlcc(out: IntArray, w: Int, h: Int, x: Int, y: Int, p: PcbPalette) {
        fill(out, w, h, x, y, 4, 3, p.cap)
        fill(out, w, h, x, y, 1, 3, p.pad); fill(out, w, h, x + 3, y, 1, 3, p.pad)
    }

    /** A small IC seen from above: dark body, light rim, pin ticks on the long sides, pin-1 dot. */
    private fun soic(out: IntArray, w: Int, h: Int, x: Int, y: Int, bw: Int, bh: Int, p: PcbPalette) {
        for (px in x + 1 until x + bw - 1) if ((px - x) % 2 == 1) { put(out, w, h, px, y - 1, p.pad); put(out, w, h, px, y + bh, p.pad) }
        fill(out, w, h, x, y, bw, bh, p.chipRim)
        fill(out, w, h, x + 1, y + 1, bw - 2, bh - 2, p.chip)
        put(out, w, h, x + 2, y + 2, p.chipRim)
    }

    private fun qfp(out: IntArray, w: Int, h: Int, x: Int, y: Int, s: Int, p: PcbPalette) {
        for (i in 2 until s - 2 step 2) {
            for (e in listOf(-1, s)) {
                put(out, w, h, x + i, y + e, p.pad); put(out, w, h, x + e, y + i, p.pad)
            }
        }
        fill(out, w, h, x, y, s, s, p.chipRim)
        fill(out, w, h, x + 1, y + 1, s - 2, s - 2, p.chip)
        fill(out, w, h, x + 4, y + 4, 2, 2, p.chipRim)
    }

    /** Electrolytic can from above: a dark disc with a lighter cap ring and a polarity notch. */
    private fun can(out: IntArray, w: Int, h: Int, cx: Int, cy: Int, r: Int, p: PcbPalette) {
        for (dy in -r..r) for (dx in -r..r) {
            val d = dx * dx + dy * dy
            if (d > r * r + 1) continue
            put(out, w, h, cx + dx, cy + dy, if (d >= (r - 1) * (r - 1)) p.chipRim else p.chip)
        }
        fill(out, w, h, cx - 1, cy - 1, 3, 3, p.chipRim)
        for (dx in 0 until r) put(out, w, h, cx + r - dx - 1, cy + r - 1, p.cap)
    }

    private fun crystal(out: IntArray, w: Int, h: Int, x: Int, y: Int, p: PcbPalette) {
        fill(out, w, h, x + 1, y, 10, 5, p.chipRim)
        fill(out, w, h, x, y + 1, 12, 3, p.chipRim)
        fill(out, w, h, x + 2, y + 1, 8, 3, p.chip)
        fill(out, w, h, x + 1, y + 5, 2, 2, p.pad); fill(out, w, h, x + 9, y + 5, 2, 2, p.pad)
    }

    /** The big CPU far back: heat-spreader square, die window, pin rows all round. */
    private fun cpu(out: IntArray, w: Int, h: Int, x: Int, y: Int, p: PcbPalette) {
        val s = 64
        for (i in 2 until s - 1 step 3) {
            for (e in 1..2) {
                put(out, w, h, x + i, y - e, p.trace); put(out, w, h, x + i, y + s - 1 + e, p.trace)
                put(out, w, h, x - e, y + i, p.trace); put(out, w, h, x + s - 1 + e, y + i, p.trace)
            }
        }
        fill(out, w, h, x, y, s, s, p.chipRim)
        fill(out, w, h, x + 2, y + 2, s - 4, s - 4, p.chip)
        fill(out, w, h, x + 16, y + 16, 32, 32, p.chipRim)
        fill(out, w, h, x + 18, y + 18, 28, 28, p.mask[1])
        // die grid
        for (i in 0 until 28 step 7) { fill(out, w, h, x + 18 + i, y + 18, 1, 28, p.chip); fill(out, w, h, x + 18, y + 18 + i, 28, 1, p.chip) }
        fill(out, w, h, x + 4, y + 4, 3, 3, p.chipRim)
    }

    /** Blue board: a flash chip with a label sticker, and its coin cell beside it. */
    private fun firmwareChip(out: IntArray, w: Int, h: Int, x: Int, y: Int, p: PcbPalette) {
        val bw = 48
        val bh = 30
        for (i in 3 until bw - 2 step 4) { fill(out, w, h, x + i, y - 3, 2, 3, p.pin); fill(out, w, h, x + i, y + bh, 2, 3, p.pin) }
        fill(out, w, h, x, y, bw, bh, p.chipRim)
        fill(out, w, h, x + 1, y + 1, bw - 2, bh - 2, p.chip)
        // label sticker with a few rows of "text"
        fill(out, w, h, x + 6, y + 7, bw - 12, bh - 14, p.chipRim)
        for (row in 0 until 3) fill(out, w, h, x + 9, y + 10 + row * 3, 14 + (row * 7) % 11, 1, p.chip)
        put(out, w, h, x + 3, y + 3, p.chipRim)
        put(out, w, h, x + 4, y + 3, p.chipRim)
        // coin cell
        val cx = x + bw + 26
        val cy = y + 14
        for (dy in -14..14) for (dx in -14..14) {
            val d = dx * dx + dy * dy
            if (d > 196) continue
            put(out, w, h, cx + dx, cy + dy, if (d >= 169) p.chipRim else if (d >= 140) p.chip else p.mask[3])
        }
        for (dy in -12..12) for (dx in -12..12) if (dx * dx + dy * dy <= 100 && (dx + dy) % 6 == 0) put(out, w, h, cx + dx, cy + dy, p.chipRim)
        fill(out, w, h, cx - 2, cy - 2, 5, 5, p.chipRim)
    }

    private fun viaClear(out: IntArray, w: Int, h: Int, vx: Int, vy: Int, p: PcbPalette): Boolean {
        for (dy in -1..1) for (dx in -1..1) {
            val x = vx + dx
            val y = vy + dy
            if (x !in 0 until w || y !in 0 until h) return false
            val c = out[y * w + x]
            if (c == p.trace || c == p.chip || c == p.chipRim || c == p.pad || c == p.hole) return false
        }
        return true
    }

    /** World 4 centerpiece: four concentric privilege rings (3..0) around a dark `#` vault and diagonal guard vias. */
    private fun kernelCore(out: IntArray, w: Int, h: Int, cx: Int, cy: Int, p: PcbPalette) {
        val rings = intArrayOf(56, 42, 28, 16)
        val ringColors = intArrayOf(p.trace, p.trace, p.chipRim, p.chipRim)
        for (ri in rings.indices) {
            val r = rings[ri]
            val col = ringColors[ri]
            val notch = ri < 3
            for (dy in -r - 1..r + 1) for (dx in -r - 1..r + 1) {
                if (notch && (abs(dx) <= 4 || abs(dy) <= 4)) continue
                val dist = sqrt((dx * dx + dy * dy).toFloat())
                if (abs(dist - r) <= 0.55f) put(out, w, h, cx + dx, cy + dy, col)
            }
        }
        // dark Ring 0 vault disc with a subtle dithered inner chamber
        for (dy in -14..14) for (dx in -14..14) {
            val d2 = dx * dx + dy * dy
            if (d2 > 14 * 14) continue
            val c = if (d2 <= 11 * 11 && (cx + dx + cy + dy) and 1 == 0) p.mask[0] else p.chip
            put(out, w, h, cx + dx, cy + dy, c)
        }
        // etched 9×9 `#` root glyph centered in Ring 0
        for (i in -4..4) {
            put(out, w, h, cx - 2, cy + i, p.chipRim)
            put(out, w, h, cx + 2, cy + i, p.chipRim)
            put(out, w, h, cx + i, cy - 2, p.chipRim)
            put(out, w, h, cx + i, cy + 2, p.chipRim)
        }
        put(out, w, h, cx - 2, cy - 2, p.via)
        put(out, w, h, cx + 2, cy - 2, p.via)
        put(out, w, h, cx - 2, cy + 2, p.via)
        put(out, w, h, cx + 2, cy + 2, p.via)
        // diagonal guard vias on Ring 1 (gilded/copper pad) and Ring 2
        for (sy in intArrayOf(-1, 1)) for (sx in intArrayOf(-1, 1)) {
            fill(out, w, h, cx + sx * 20 - 1, cy + sy * 20 - 1, 3, 3, p.chipRim)
            put(out, w, h, cx + sx * 20, cy + sy * 20, p.pad)
            via(out, w, h, cx + sx * 30, cy + sy * 30, p)
        }
    }

    private fun led(out: IntArray, w: Int, h: Int, x: Int, y: Int, col: Int, body: Int) {
        // the dark package; the blinking light itself is drawn by the world painter
        put(out, w, h, x, y, Fx.blend(body, (0x70 shl 24) or (col and 0xFFFFFF)))
        put(out, w, h, x - 1, y, body); put(out, w, h, x + 1, y, body)
    }
}
