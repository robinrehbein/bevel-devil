package com.robinrehbein.beveldevil.game

/** Background music selection; one synthesized loop per entry. */
enum class Tune {
    TITLE, WORLD1, WORLD2, WORLD3, WORLD4, RING_ZERO;

    companion object {
        fun ofWorld(n: Int) = when (n) { 2 -> WORLD2; 3 -> WORLD3; 4 -> WORLD4; else -> WORLD1 }

        /** World (1-based) and local level within that world (1-based): World 4 Act 3 ("Ring Zero") has its own finale loop. */
        fun ofLevel(world: Int, localLevel: Int) =
            if (world == 4 && localLevel >= 33) RING_ZERO else ofWorld(world)
    }
}
