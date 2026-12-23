package com.robinrehbein.beveldevil.render

import com.robinrehbein.beveldevil.game.Area
import com.robinrehbein.beveldevil.game.World

/**
 * What a speech bubble lying over the playfield would cover. Areas are tiles of the room in view, as the picture
 * shows them (turned or rolled along with it). Used when a line starts, to pick its place.
 */
class BubbleSpot(w: World) {
    /** The player and the door: never to be covered. */
    private val keep = ArrayList<Area>()
    /** Spikes, saws, moving blocks and floors the player can stand on: better left in sight. */
    private val busy = ArrayList<Area>()

    init {
        val turned = w.viewTurn() >= 0.5f
        val roll = w.viewRoll() * w.rows
        fun add(to: MutableList<Area>, x0: Float, y0: Float, x1: Float, y1: Float) {
            var a = Area(x0 - w.camX, y0, x1 - w.camX, y1)
            if (turned) a = Area(PW / TS - a.x1, w.rows - a.y1, PW / TS - a.x0, w.rows - a.y0)
            if (roll > 0f) {
                // the picture wraps around: the part pushed out at the top comes back at the bottom
                to += a.shift(0f, -roll)
                a = a.shift(0f, w.rows - roll)
            }
            to += a
        }
        val p = w.player.box
        add(keep, p.x, p.y, p.r, p.b)
        val d = w.door.box
        add(keep, d.x, d.y, d.r, d.b)
        val solid = HashSet<Int>()
        fun key(x: Int, y: Int) = y * 1000 + x
        for (piece in w.pieces) if (piece.solid) solid += key(piece.box.x.toInt(), piece.box.y.toInt())
        for (piece in w.pieces) {
            if (!piece.visible) continue
            val b = piece.box
            val x = b.x.toInt()
            val y = b.y.toInt()
            // the ceiling and walls around the room, and the inside of a mass of wall, hide nothing
            val floor = piece.solid && y > 0 && key(x, y - 1) !in solid
            if (piece.spike || piece.group != null || floor) add(busy, b.x, b.y, b.r, b.b)
        }
        for (s in w.saws) add(busy, s.x - s.r, s.y - s.r, s.x + s.r, s.y + s.r)
    }

    /** Square tiles of the player and door under [a]. */
    fun hard(a: Area) = keep.sumOf { it.overlap(a).toDouble() }.toFloat()
    /** Square tiles of everything else worth seeing under [a]. */
    fun soft(a: Area) = busy.sumOf { it.overlap(a).toDouble() }.toFloat()
}
