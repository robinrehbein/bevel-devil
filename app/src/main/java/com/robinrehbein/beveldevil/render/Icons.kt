package com.robinrehbein.beveldevil.render

import android.graphics.Bitmap
import com.robinrehbein.beveldevil.game.Card

/** 16×16 pixel icons for the trap cards. */
object Icons {
    private const val GOLD = 0xFFE8A84A.toInt()
    private const val GOLD_HI = 0xFFFFD98A.toInt()
    private const val GOLD_LO = 0xFF8F4F1F.toInt()
    private const val INK = 0xFF2A0710.toInt()
    private const val BONE = 0xFFFFF4EA.toInt()
    private const val MINT = 0xFF6CF2C2.toInt()
    private const val MINT_HI = 0xFFB8FFE6.toInt()
    private const val DARK = 0xFF1A0B1E.toInt()
    private const val RED = 0xFFE2344E.toInt()
    private const val STEEL = 0xFFD9DBE6.toInt()
    private const val HERO_OUT = 0xFF0D2A22.toInt()

    private val cache = HashMap<Any, Bitmap>()

    fun card(c: Card): Bitmap = cache.getOrPut(c) { make { draw(c) } }
    val back: Bitmap by lazy { make { horns() } }
    private fun makeSkull(color: Int): Bitmap {
        val rows = listOf(".####.", "######", "#..#..", "######", ".#.#.#")
        val px = IntArray(6 * 5)
        rows.forEachIndexed { y, r -> r.forEachIndexed { x, ch -> if (ch == '#') px[y * 6 + x] = color } }
        return Bitmap.createBitmap(px, 6, 5, Bitmap.Config.ARGB_8888)
    }
    val skull: Bitmap by lazy { makeSkull(BONE) }
    val skullDark: Bitmap by lazy { makeSkull(INK) }
    val lock: Bitmap by lazy {
        val rows = listOf("..##..", ".#..#.", ".#..#.", "######", "##..##", "######")
        val px = IntArray(6 * 6)
        rows.forEachIndexed { y, r -> r.forEachIndexed { x, ch -> if (ch == '#') px[y * 6 + x] = INK } }
        Bitmap.createBitmap(px, 6, 6, Bitmap.Config.ARGB_8888)
    }

    /** Mephi's stopwatch, 9×9: his time is beaten; [watchOff] still stands. */
    val watch: Bitmap by lazy { makeWatch(BONE, RED, GOLD_HI) }
    val watchOff: Bitmap by lazy { makeWatch(0xFF9A88A8.toInt(), INK, 0xFF9A88A8.toInt()) }
    private fun makeWatch(face: Int, hand: Int, knob: Int): Bitmap {
        val rows = listOf(
            "...###...",
            "..#kkk#..",
            "..#####..",
            ".#ffhff#.",
            "#fffhfff#",
            "#fffhhhf#",
            "#fffffff#",
            ".#fffff#.",
            "..#####..",
        )
        val px = IntArray(9 * 9)
        rows.forEachIndexed { y, r -> r.forEachIndexed { x, ch -> px[y * 9 + x] = when (ch) { '#' -> INK; 'k' -> knob; 'h' -> hand; 'f' -> face; else -> 0 } } }
        return Bitmap.createBitmap(px, 9, 9, Bitmap.Config.ARGB_8888)
    }

    private class Pen {
        val px = IntArray(256)
        fun p(c: Int, x: Int, y: Int, w: Int = 1, h: Int = 1) {
            for (yy in y until y + h) for (xx in x until x + w) if (xx in 0..15 && yy in 0..15) px[yy * 16 + xx] = c
        }
        fun tile(x: Int, y: Int) { p(GOLD, x, y, 5, 5); p(GOLD_HI, x, y, 5, 1); p(GOLD_HI, x, y, 1, 5); p(GOLD_LO, x, y + 4, 5, 1); p(GOLD_LO, x + 4, y, 1, 5) }
        fun hero(x: Int, y: Int, flip: Boolean = false) {
            p(HERO_OUT, x - 1, y, 8, 6); p(HERO_OUT, x, y - 1, 6, 8)
            p(MINT, x, y, 6, 6); p(MINT_HI, x, y + if (flip) 5 else 0, 6, 1)
            val ey = if (flip) y + 3 else y + 1
            p(0xFFFFFFFF.toInt(), x + 1, ey, 2, 2); p(0xFFFFFFFF.toInt(), x + 3, ey, 2, 2)
            p(DARK, x + 2, ey + 1); p(DARK, x + 4, ey + 1)
        }
        fun spike(x: Int, y: Int) {
            p(INK, x + 2, y)
            p(INK, x + 1, y + 1, 3, 1); p(BONE, x + 2, y + 1)
            p(INK, x, y + 2, 5, 2); p(BONE, x + 1, y + 2, 2, 2); p(STEEL, x + 3, y + 2, 1, 2)
        }
        fun door(x: Int, y: Int) { p(GOLD, x, y, 7, 11); p(DARK, x + 1, y + 2, 5, 9); p(GOLD, x + 1, y, 5, 2); p(GOLD_HI, x + 4, y + 6) }
        /** Draws [rows] (16 wide at most) with one color per letter; '.' is empty. */
        fun art(rows: List<String>, colors: Map<Char, Int>, x0: Int = 0, y0: Int = 0) {
            rows.forEachIndexed { y, r -> r.forEachIndexed { x, ch -> colors[ch]?.let { p(it, x0 + x, y0 + y) } } }
        }
        fun horns() { p(GOLD, 3, 2, 2, 2); p(GOLD, 4, 4, 2, 2); p(GOLD, 5, 6, 2, 3); p(GOLD, 11, 2, 2, 2); p(GOLD, 10, 4, 2, 2); p(GOLD, 9, 6, 2, 3); p(GOLD, 6, 9, 4, 3); p(GOLD, 7, 12, 2, 2) }

        fun draw(c: Card) = when (c) {
            Card.COLLAPSE -> { tile(0, 11); tile(11, 11); tile(5, 13); p(INK, 6, 8, 1, 3); p(INK, 9, 7, 1, 4); p(INK, 7, 5, 1, 2) }
            Card.SPIKE_SEED -> { tile(0, 11); tile(5, 11); tile(10, 11); spike(0, 7); spike(5, 7); spike(10, 7) }
            Card.SHY_DOOR -> { door(7, 3); for (y in listOf(5, 8, 11)) p(INK, 1, y, 4, 1) }
            Card.HEADBUTT -> { p(GOLD, 3, 0, 10, 5); p(GOLD_HI, 3, 0, 10, 1); p(GOLD_LO, 3, 4, 10, 1); p(INK, 5, 6, 1, 2); p(INK, 10, 6, 1, 2); hero(5, 9) }
            Card.UPSIDE_DOWN -> { p(GOLD, 0, 0, 16, 3); hero(5, 3, flip = true); p(INK, 7, 11, 2, 4); p(INK, 6, 12, 4, 1); p(INK, 5, 13, 6, 1) }
            Card.TWISTED -> { p(INK, 2, 4, 12, 1); p(INK, 3, 3, 1, 3); p(INK, 2, 4); p(INK, 2, 11, 12, 1); p(INK, 12, 10, 1, 3); hero(5, 5) }
            Card.DEVIL_SAW -> { for (y in 0..15) for (x in 0..15) { val dx = x - 7.5f; val dy = y - 7.5f; val d = dx * dx + dy * dy; if (d < 45f) p(if (d >= 31f || ((x + y) % 4 == 0 && d > 25f)) INK else STEEL, x, y) }; p(INK, 5, 5, 6, 6); p(RED, 6, 6, 4, 4) }
            Card.GHOST_BLOCK -> { for (i in 2..13 step 2) { p(GOLD, i, 2); p(GOLD, i, 13); p(GOLD, 2, i); p(GOLD, 13, i) }; p(INK, 7, 5, 2, 1); p(INK, 9, 6, 1, 2); p(INK, 8, 8, 1, 1); p(INK, 8, 10, 1, 1) }
            Card.SINKING -> { tile(0, 3); tile(5, 3); tile(10, 3); p(INK, 7, 9, 2, 4); p(INK, 5, 11, 6, 1); p(INK, 6, 12, 4, 1); p(INK, 7, 13, 2, 1) }
            Card.DECOY -> {
                door(4, 2)
                for (k in 0..4) {
                    p(RED, 2 + k * 2, 4 + k * 2, 2, 2)
                    p(RED, 10 - k * 2, 4 + k * 2, 2, 2)
                }
            }
            Card.CRUMBLE -> { tile(0, 6); tile(5, 8); tile(10, 11); p(INK, 2, 7, 1, 3); p(INK, 7, 9, 1, 2); p(INK, 12, 12, 1, 2) }
            Card.SHORT_CIRCUIT -> {
                val bolt = listOf("..........##....", ".........###....", "........###.....", ".......###......", "......#####.....", ".......#####....", ".........###....", "........###.....", ".......###......", ".......##.......")
                art(bolt, mapOf('#' to INK), 1, 1)
                art(bolt, mapOf('#' to INK), -1, 0)
                art(bolt, mapOf('#' to GOLD), 0, 0)
                p(GOLD_HI, 10, 1); p(GOLD_HI, 9, 2); p(GOLD_HI, 8, 3); p(GOLD_HI, 7, 4)
                p(INK, 0, 14, 5, 1); p(INK, 11, 14, 5, 1); p(RED, 5, 13, 1, 2); p(RED, 10, 13, 1, 2); p(GOLD_HI, 7, 12, 2, 1); p(GOLD_HI, 6, 11); p(GOLD_HI, 9, 11)
            }
            Card.OVERCLOCKED -> {
                for (i in listOf(4, 7, 10)) { p(STEEL, i, 2, 2, 2); p(STEEL, i, 12, 2, 2); p(STEEL, 2, i, 2, 2); p(STEEL, 12, i, 2, 2) }
                p(INK, 3, 3, 10, 10); p(RED, 4, 4, 8, 8); p(GOLD, 5, 5, 6, 6); p(GOLD_HI, 6, 6, 4, 4); p(BONE, 7, 7, 2, 2)
            }
            Card.BIT_FLIP -> {
                art(listOf("###", "#.#", "#.#", "#.#", "###"), mapOf('#' to MINT), 1, 5)
                art(listOf(".#.", "##.", ".#.", ".#.", "###"), mapOf('#' to RED), 11, 5)
                p(INK, 6, 4, 4, 1); p(INK, 9, 3); p(INK, 9, 5); p(INK, 6, 11, 4, 1); p(INK, 6, 10); p(INK, 6, 12)
            }
            Card.BACKDRAFT -> {
                hero(1, 5)
                for (y in listOf(3, 8, 13)) {
                    p(INK, 8, y, 7, 1); p(INK, 9, y - 1); p(INK, 9, y + 1)
                    p(STEEL, 11, y - 1, 4, 1)
                }
                p(STEEL, 10, 5, 4, 1); p(STEEL, 9, 10, 4, 1)
            }
            Card.THROTTLE -> {
                p(INK, 5, 1, 6, 10); p(BONE, 6, 2, 4, 9); p(INK, 3, 9, 10, 6); p(RED, 4, 10, 8, 4); p(RED, 7, 4, 2, 6); p(GOLD_HI, 4, 10, 2, 1)
                for (y in listOf(3, 5, 7)) p(INK, 11, y, 3, 1)
            }
            Card.BIOS -> {
                p(GOLD, 0, 1, 16, 11); p(GOLD_HI, 0, 1, 16, 1); p(DARK, 1, 2, 14, 9)
                p(MINT, 3, 4, 6, 1); p(MINT, 3, 6, 9, 1); p(MINT, 3, 8, 4, 1); p(MINT_HI, 8, 8, 2, 2)
                p(GOLD_LO, 6, 12, 4, 2); p(GOLD, 3, 14, 10, 1)
            }
            Card.UNDO -> {
                // a counter-clockwise arrow around a little Bevel
                val arrow = listOf(
                    "....xxxxxx......",
                    "..xx......xx....",
                    ".x..........x...",
                    "x............x..",
                    "x.............x.",
                    "x.............x.",
                    ".x............x.",
                    "xxx...........x.",
                    ".x...........x..",
                )
                art(arrow, mapOf('x' to INK), 0, 2)
                art(arrow, mapOf('x' to INK), 1, 1)
                art(arrow, mapOf('x' to GOLD), 0, 1)
                hero(5, 9)
            }
            Card.STALKER -> {
                tile(10, 10)
                p(INK, 10, 6); p(INK, 9, 7, 3, 3); p(BONE, 10, 7, 1, 3)
                p(INK, 14, 6); p(INK, 13, 7, 3, 3); p(BONE, 14, 7, 1, 3)
                p(RED, 11, 12); p(RED, 13, 12)
                hero(1, 9); p(INK, 8, 11); p(INK, 8, 13)
                p(GOLD_LO, 0, 15, 16, 1)
            }
            Card.BLUFF -> {
                // a card back with a red stamp across it
                p(INK, 3, 1, 10, 14); p(0xFF46295F.toInt(), 4, 2, 8, 12); p(GOLD, 5, 3, 6, 10); p(0xFF46295F.toInt(), 6, 4, 4, 8)
                for (i in 0 until 14) p(RED, 1 + i, 10 - i / 2, 1, 2)
            }
            Card.ANNEX -> {
                // the end wall broken open, Bevel stepping through, an arrow on into the next room
                p(GOLD, 7, 0, 3, 5); p(GOLD_HI, 7, 0, 1, 5); p(GOLD_LO, 7, 4, 3, 1); p(INK, 8, 3); p(INK, 9, 4)
                p(GOLD, 7, 13, 3, 2); p(GOLD_HI, 7, 13, 3, 1); p(GOLD_LO, 9, 13, 1, 2)
                p(GOLD_LO, 6, 12); p(GOLD, 10, 11); p(GOLD_LO, 11, 12)
                hero(1, 8)
                p(INK, 10, 9, 5, 1); p(INK, 13, 7); p(INK, 14, 8); p(INK, 15, 9); p(INK, 14, 10); p(INK, 13, 11)
                p(GOLD_LO, 0, 15, 16, 1)
            }
            Card.GRAND_FINALE -> {
                p(INK, 2, 1, 4, 4); p(INK, 3, 3, 4, 4); p(INK, 4, 5, 4, 5)
                p(INK, 10, 1, 4, 4); p(INK, 9, 3, 4, 4); p(INK, 8, 5, 4, 5)
                p(INK, 5, 8, 6, 5); p(INK, 6, 11, 4, 4)
                horns(); p(RED, 6, 9, 4, 3); p(GOLD_HI, 7, 10, 2, 1)
            }
        }
    }

    private fun make(block: Pen.() -> Unit): Bitmap {
        val pen = Pen().apply(block)
        return Bitmap.createBitmap(pen.px, 16, 16, Bitmap.Config.ARGB_8888)
    }
}
