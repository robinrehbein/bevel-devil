package com.robinrehbein.beveldevil.game

import kotlin.math.abs
import kotlin.math.sign

private fun mirrorChar(c: Char): Char = when (c) {
    '<' -> '>'
    '>' -> '<'
    else -> c
}

private fun Dir.mirrored(): Dir = when (this) {
    Dir.LEFT -> Dir.RIGHT
    Dir.RIGHT -> Dir.LEFT
    Dir.UP -> Dir.UP
    Dir.DOWN -> Dir.DOWN
}

private val EN_DIR = Regex("\\b(left|right)(ward|wards)?\\b", RegexOption.IGNORE_CASE)
private val DE_DIR = Regex("\\b(links|rechts)(lauf)?\\b|\\b(linke|rechte)(n|r|s|m)?\\b", RegexOption.IGNORE_CASE)
private val PREV_WS_WORD = Regex("([a-zA-Z]+)\\s+$")
private val NEXT_WS_WORD = Regex("^\\s+([a-zA-Z]+)")
private val EN_RIGHT_IDIOMS = setOf(
    "after", "away", "before", "behind", "below", "above", "under", "over",
    "into", "in", "next", "now", "here", "there", "entry", "one", "way",
    "spot", "time", "moment", "order",
)
private val EN_LEFT_PREV_IDIOMS = setOf(
    "is", "are", "was", "were", "have", "has", "had", "nothing", "none", "still",
)
private val EN_LEFT_NEXT_IDIOMS = setOf("behind", "over", "out", "off", "a", "an")

private fun swapCase(word: String, replacement: String): String = when {
    word.all { it.isUpperCase() } -> replacement.uppercase()
    word[0].isUpperCase() -> replacement.replaceFirstChar { it.uppercase() }
    else -> replacement
}

private fun mirrorEn(s: String): String = EN_DIR.replace(s) { m ->
    val stem = m.groupValues[1]
    val suffix = m.groupValues[2]
    val lower = stem.lowercase()
    if (suffix.isEmpty()) {
        val prev = PREV_WS_WORD.find(s.substring(0, m.range.first))?.groupValues?.get(1)?.lowercase()
        val next = NEXT_WS_WORD.find(s.substring(m.range.last + 1))?.groupValues?.get(1)?.lowercase()
        if (lower == "right" && next in EN_RIGHT_IDIOMS) return@replace m.value
        if (lower == "left" && (prev in EN_LEFT_PREV_IDIOMS || next in EN_LEFT_NEXT_IDIOMS)) return@replace m.value
    }
    swapCase(stem, if (lower == "left") "right" else "left") + suffix
}

private fun mirrorDe(s: String): String = DE_DIR.replace(s) { m ->
    if (m.groupValues[1].isNotEmpty()) {
        val stem = m.groupValues[1]
        val suffix = m.groupValues[2]
        swapCase(stem, if (stem.lowercase() == "links") "rechts" else "links") + suffix
    } else {
        if (!m.value[0].isLowerCase()) return@replace m.value
        val stem = m.groupValues[3]
        val suffix = m.groupValues[4]
        (if (stem.lowercase() == "linke") "rechte" else "linke") + suffix
    }
}

private fun mirrorHint(t: T): T = T(mirrorEn(t.en), mirrorDe(t.de))

private fun Glyph.mirrored(): Glyph = copy(dir = dir.mirrored())

private fun Trigger.mirrored(cols: Int): Trigger {
    val w = cols.toFloat()
    return when (this) {
        is Trigger.PastX -> Trigger.BeforeX(w - x)
        is Trigger.BeforeX -> Trigger.PastX(w - x)
        is Trigger.Zone -> Trigger.Zone(w - x1, y0, w - x0, y1)
        is Trigger.Airborne -> Trigger.Airborne(w - x1, w - x0)
        is Trigger.Landed -> Trigger.Landed(w - x1, w - x0)
        is Trigger.Idle -> Trigger.Idle(seconds, w - x1, w - x0)
        is Trigger.Touch,
        is Trigger.After,
        Trigger.Shaken,
        Trigger.AtDoor,
        is Trigger.Resumed,
        is Trigger.Pressed,
        is Trigger.Heated -> this
    }
}

private fun Action.mirrored(cols: Int): Action {
    val w = cols.toFloat()
    return when (this) {
        is Action.Fall,
        is Action.Show,
        is Action.Hide,
        is Action.Gravity,
        is Action.Swap,
        is Action.Shake,
        is Action.Play,
        is Action.Bluff,
        is Action.Undo,
        is Action.Blink,
        is Action.Power,
        is Action.Circuit,
        is Action.Clock,
        is Action.Toggle,
        is Action.BitFlip,
        is Action.Heat,
        is Action.Heatsink,
        is Action.HeatSpike,
        is Action.FanSet,
        is Action.Slope,
        is Action.PauseTrap,
        is Action.Flip,
        is Action.Roll,
        is Action.Ghost -> this

        is Action.Move -> copy(dx = -dx)
        is Action.Say -> if (unless == null) this else copy(unless = unless.mirrored(cols))
        is Action.DoorTo -> copy(col = cols - 1 - col)
        is Action.Saw -> copy(x = w - x, vx = -vx)
        is Action.Chase -> copy(left = right, right = left)
        is Action.PathSaw -> Action.PathSaw(
            points = points.map { (px, py) -> (w - px) to py },
            speed = speed,
            loop = loop,
            delay = delay,
            r = r,
        )
        is Action.Portal -> copy(
            from = (cols - 1 - from.first) to from.second,
            to = (cols - 1 - to.first) to to.second,
        )
        is Action.Reroute -> copy(to = (cols - 1 - to.first) to to.second)
        is Action.Belt -> copy(speed = -speed)
        is Action.Laser -> copy(
            from = (cols - 1 - from.first) to from.second,
            to = (cols - 1 - to.first) to to.second,
        )
        is Action.Pad -> copy(at = (cols - 1 - at.first) to at.second)
        is Action.Fan -> {
            val newDir = dir.mirrored()
            val newCol = when (dir) {
                Dir.LEFT, Dir.RIGHT -> cols - 1 - at.first
                Dir.UP, Dir.DOWN -> cols - at.first - width
            }
            copy(at = newCol to at.second, dir = newDir)
        }
        is Action.Tilt -> copy(left = right, right = left)
        is Action.FakeWin -> Action.FakeWin(end, platforms, then.map { it.mirrored(cols) })
        is Action.FrameCrack -> copy(x0 = cols - 1 - x1, x1 = cols - 1 - x0)
        is Action.Extend -> copy(
            into = if (cols > ROOM_COLS) (cols / ROOM_COLS - into).coerceAtLeast(1) else into,
            door = door?.let { (dx, dy) -> (cols - 1 - dx) to dy },
        )
    }
}

private fun Trap.mirrored(cols: Int): Trap =
    Trap(trigger.mirrored(cols), actions.map { it.mirrored(cols) }, delay)

/**
 * Returns a horizontally mirrored copy of this level across all [cols] columns:
 * map tiles (`<` <-> `>`), legend spike directions, triggers, and all actions
 * (including nested [Action.FakeWin.then] and [rematch] rounds).
 */
fun Level.mirrored(): Level {
    val c = cols
    val srcGrid = map.grid
    val mirroredRematch = rematch.mapIndexed { idx, r ->
        val rGrid = rounds[idx + 1].map.grid
        Round(
            intro = r.intro,
            traps = r.traps.map { it.mirrored(c) },
            start = r.start?.map { it.mirrored(c) },
            legend = r.legend.mapValues { (_, g) -> g.mirrored() },
            hint = r.hint?.let(::mirrorHint),
        ) {
            for (y in rGrid.indices) {
                for (x in rGrid[y].indices) {
                    grid[y][c - 1 - x] = mirrorChar(rGrid[y][x])
                }
            }
        }
    }
    return Level(
        name = name,
        intro = intro,
        legend = legend.mapValues { (_, g) -> g.mirrored() },
        traps = traps.map { it.mirrored(c) },
        start = start.map { it.mirrored(c) },
        rematch = mirroredRematch,
        hint = hint?.let(::mirrorHint),
        rooms = rooms,
    ) {
        for (y in srcGrid.indices) {
            for (x in srcGrid[y].indices) {
                grid[y][c - 1 - x] = mirrorChar(srcGrid[y][x])
            }
        }
    }
}

private fun Trigger.tempoScaled(inv: Float): Trigger = when (this) {
    is Trigger.After -> Trigger.After(seconds * inv)
    is Trigger.Idle -> Trigger.Idle(seconds * inv)
    else -> this
}

private fun scaleWindow(v: Float, inv: Float, floor: Float = 0.25f): Float =
    if (v <= 0f) v else (v * inv).coerceAtLeast(minOf(v, floor))

private fun Action.tempoScaled(factor: Float, inv: Float): Action = when (this) {
    is Action.Move -> copy(speed = speed * factor)
    is Action.DoorTo -> copy(speed = speed * factor)
    is Action.Saw -> copy(vx = vx * factor, vy = vy * factor)
    is Action.Chase -> copy(
        speed = if (speed < Physics.RUN) minOf(speed * factor, maxOf(speed, Physics.RUN - 0.8f)) else speed,
    )
    is Action.Blink -> copy(
        on = scaleWindow(on, inv, 0.35f),
        off = scaleWindow(off, inv, 0.35f),
        phase = phase * inv,
    )
    is Action.PathSaw -> Action.PathSaw(
        points = points,
        speed = speed * factor,
        loop = loop,
        delay = delay * inv,
        r = r,
    )
    is Action.Belt -> {
        val mag = abs(speed)
        val scaledMag = if (mag < Physics.RUN) minOf(mag * factor, maxOf(mag, Physics.RUN - 0.8f)) else mag * factor
        copy(speed = sign(speed) * scaledMag)
    }
    is Action.Laser -> copy(
        on = scaleWindow(on, inv, 0.15f),
        off = if (off > 0f) scaleWindow(off, inv, 0.25f) else 0f,
        phase = phase * inv,
        delay = delay * inv,
    )
    is Action.Clock -> copy(
        on = scaleWindow(on, inv, 0.35f),
        off = scaleWindow(off, inv, 0.35f),
        phase = phase * inv,
    )
    is Action.Heat -> copy(
        rise = scaleWindow(rise, inv, 0.2f),
        cool = scaleWindow(cool, inv, 0.2f),
    )
    is Action.Fan -> copy(
        on = if (on > 0f) scaleWindow(on, inv, 0.3f) else 0f,
        off = if (off > 0f) scaleWindow(off, inv, 0.3f) else 0f,
        phase = phase * inv,
    )
    is Action.Tilt -> copy(speed = speed * factor)
    is Action.FakeWin -> Action.FakeWin(end, platforms, then.map { it.tempoScaled(factor, inv) })
    is Action.FrameCrack -> copy(warn = warn * inv)
    is Action.Extend -> copy(warn = warn * inv, doorSpeed = doorSpeed * factor)
    is Action.Flip -> copy(seconds = seconds * inv)
    is Action.Roll -> copy(seconds = seconds * inv)
    is Action.Ghost -> copy(delay = delay * inv)
    is Action.Say -> if (unless == null) this else copy(unless = unless.tempoScaled(inv))
    else -> this
}

private fun Trap.tempoScaled(factor: Float, inv: Float): Trap =
    Trap(trigger.tempoScaled(inv), actions.map { it.tempoScaled(factor, inv) }, delay * inv)

/**
 * Scales trap delays, cycle times, heat rise/cool (`1/factor`), and speeds (`* factor`)
 * safely so timed obstacles speed up without becoming impossible or degenerate.
 */
fun Level.tempoScaled(factor: Float): Level {
    require(factor > 0f) { "tempo factor must be positive: $factor" }
    if (factor == 1f) return this
    val inv = 1f / factor
    val srcGrid = map.grid
    val scaledRematch = rematch.mapIndexed { idx, r ->
        val rGrid = rounds[idx + 1].map.grid
        Round(
            intro = r.intro,
            traps = r.traps.map { it.tempoScaled(factor, inv) },
            start = r.start?.map { it.tempoScaled(factor, inv) },
            legend = r.legend,
            hint = r.hint,
        ) {
            for (y in rGrid.indices) {
                for (x in rGrid[y].indices) grid[y][x] = rGrid[y][x]
            }
        }
    }
    return Level(
        name = name,
        intro = intro,
        legend = legend,
        traps = traps.map { it.tempoScaled(factor, inv) },
        start = start.map { it.tempoScaled(factor, inv) },
        rematch = scaledRematch,
        hint = hint,
        rooms = rooms,
    ) {
        for (y in srcGrid.indices) {
            for (x in srcGrid[y].indices) grid[y][x] = srcGrid[y][x]
        }
    }
}
