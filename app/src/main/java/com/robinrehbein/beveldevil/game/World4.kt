package com.robinrehbein.beveldevil.game

/**
 * World 4, "ROOT #" (Kernel Space): Layer 4 — the full 48-level bottom of `/dev/hell` from the intro stack diagram.
 * - Act 1 "Kernel Panic" (4-1 to 4-16): high-contrast inverted palette, ending with `kill -9 mephi`.
 * - Act 2 "Root Shell" (4-17 to 4-32): deeper kernel gauntlet with 4 rematches, ending with `rm -rf /mephi`.
 * - Act 3 "Ring Zero" (4-33 to 4-48): final 16 kernel rooms with 4 rematches, ending with `sudo halt -p`.
 */
object World4 {
    val name = T("Root #", "Root #")

    val levels: List<Level> = World4Part1.levels + World4Part2.levels + World4Part3.levels
}
