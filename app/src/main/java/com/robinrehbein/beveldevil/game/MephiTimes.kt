package com.robinrehbein.beveldevil.game

/**
 * "Mephi's time": the time to beat in each campaign level, a second goal once the level itself is beaten.
 *
 * The numbers are measured, not guessed. The bot that proves every round solvable plays the level with the real
 * physics, and the target is its time over all rounds (as `Game.timeRun` counts it) + 15 % for hands that are less
 * exact than a script + 0.5 s per round to get going, rounded to half a second. `MephiTimesTest` plays all of it again
 * and prints the new number when a changed level no longer fits its target.
 */
object MephiTimes {
    /** Tenths of a second, one row per act. */
    private val TENTHS = intArrayOf(
        // world 1
        40, 40, 80, 145, 75, 90, 80, 115, 90, 75, 80, 85, 75, 70, 190, 155,
        140, 140, 75, 80, 155, 85, 100, 140, 65, 75, 40, 185, 75, 75, 75, 120,
        215, 75, 60, 80, 125, 110, 75, 85, 75, 220, 70, 80, 65, 185, 150, 265,
        // world 2
        80, 80, 60, 200, 105, 70, 145, 55, 60, 80, 200, 110, 85, 175, 70, 125,
        105, 165, 70, 170, 80, 80, 75, 75, 125, 165, 85, 85, 150, 80, 75, 140,
        125, 160, 70, 75, 85, 75, 80, 60, 145, 165, 80, 160, 55, 130, 95, 120,
        // world 3
        185, 70, 60, 70, 180, 70, 120, 40, 75, 65, 100, 120, 70, 70, 140, 125,
        140, 75, 40, 65, 130, 90, 65, 65, 75, 85, 45, 135, 60, 150, 75, 310,
        185, 50, 205, 85, 85, 80, 70, 140, 155, 175, 80, 75, 55, 105, 70, 120,
        // world 4
        85, 50, 45, 45, 65, 60, 55, 90, 45, 40, 100, 60, 55, 80, 140, 110,
        45, 35, 105, 45, 45, 60, 90, 55, 55, 55, 70, 70, 135, 105, 35, 115,
        60, 85, 60, 30, 100, 65, 70, 65, 45, 105, 50, 40, 105, 65, 80, 170,
    )

    val size get() = TENTHS.size

    /** The time to beat (ms) in campaign level [level]. */
    fun of(level: Int) = TENTHS[level] * 100

    /** [ms] beats Mephi in [level]. As with records, a tie is not enough; null (no time yet) beats nobody. */
    fun beaten(level: Int, ms: Int?) = ms != null && ms < of(level)
}
