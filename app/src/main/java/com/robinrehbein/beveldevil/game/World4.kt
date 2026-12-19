package com.robinrehbein.beveldevil.game

/**
 * World 4, "ROOT #" (Kernel Space): Layer 4 — the promised bottom of `/dev/hell` from the intro stack diagram.
 * Act 1 "Kernel Panic" (4-1 to 4-16): high-contrast inverted palette, combining the sharpest tricks of Worlds 1-3
 * in teach-then-break style, ending with `kill -9 mephi`.
 */
object World4 {
    val name = T("Root #", "Root #")

    val levels: List<Level> = World4Part1.levels
}
