package com.robinrehbein.beveldevil.game

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Audits Mephi hints across all three worlds (docs/LEVEL_DESIGN_V2.md §2 H19 & §7):
 * - Every level from W1-7 through W3-48 has a non-blank EN and DE [Level.hint].
 * - Every rematch round ([Level.rematch]) has its own explicit non-blank EN and DE [Round.hint] distinct from Round 1's
 *   hint, so no rematch silently inherits Round 1's hint via `r.hint ?: hint`.
 * - H19 Say-lint across all acts including every [Round.hint] (since [DesignRules.lines] only checks [Level.hint]).
 */
class HintsAuditTest {

    private fun worlds(): List<Pair<Int, List<Level>>> = listOf(
        1 to World1.levels,
        2 to World2.levels,
        3 to World3.levels,
        4 to World4.levels,
    )

    @Test
    fun everyLevelFromW1_7ThroughW3_48HasEnAndDeHint() {
        val missing = mutableListOf<String>()
        for ((w, levels) in worlds()) {
            val start = if (w == 1) 7 else 1
            for (n in start..levels.size) {
                val lvl = levels[n - 1]
                val h = lvl.hint
                if (h == null || h.en.isBlank() || h.de.isBlank()) {
                    missing += "W$w-$n (${lvl.name.en}): missing or blank hint (en=${h?.en?.isNotBlank()}, de=${h?.de?.isNotBlank()})"
                }
            }
        }
        assertTrue("Missing level hints:\n" + missing.joinToString("\n"), missing.isEmpty())
    }

    @Test
    fun everyRematchRoundHasExplicitDistinctEnAndDeHint() {
        val problems = mutableListOf<String>()
        for ((w, levels) in worlds()) {
            for ((idx, lvl) in levels.withIndex()) {
                val n = idx + 1
                for ((rIdx, round) in lvl.rematch.withIndex()) {
                    val rNum = rIdx + 2
                    val rh = round.hint
                    if (rh == null || rh.en.isBlank() || rh.de.isBlank()) {
                        problems += "W$w-$n r$rNum (${lvl.name.en}): missing or blank Round.hint"
                        continue
                    }
                    val base = lvl.hint
                    if (base != null) {
                        if (DesignRules.sayKey(rh.en) == DesignRules.sayKey(base.en)) {
                            problems += "W$w-$n r$rNum (${lvl.name.en}): Round.hint EN matches Round 1 hint"
                        }
                        if (DesignRules.sayKey(rh.de) == DesignRules.sayKey(base.de)) {
                            problems += "W$w-$n r$rNum (${lvl.name.en}): Round.hint DE matches Round 1 hint"
                        }
                    }
                }
            }
        }
        assertTrue("Rematch hint audit failures:\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun noRepeatedHintOrLineInAnyActIncludingRematches() {
        val violations = mutableListOf<String>()
        for ((w, levels) in worlds()) {
            val byAct = levels.indices.groupBy { (it / 16) + 1 }
            for ((act, indices) in byAct) {
                for ((lang, pick) in listOf("EN" to { t: T -> t.en }, "DE" to { t: T -> t.de })) {
                    val seen = LinkedHashMap<String, MutableMap<Int, MutableSet<String>>>()
                    val first = HashMap<String, String>()
                    for (idx in indices) {
                        val n = idx + 1
                        val lvl = levels[idx]
                        val allLines = DesignRules.lines(lvl).toMutableList()
                        lvl.rematch.forEachIndexed { rIdx, round ->
                            round.hint?.let { allLines += DesignRules.Line("hint (round ${rIdx + 2})", it) }
                        }
                        for (line in allLines) {
                            val raw = pick(line.text).trim()
                            val key = DesignRules.sayKey(raw).ifEmpty { raw.lowercase() }
                            if (key.isEmpty()) continue
                            first.putIfAbsent(key, raw)
                            seen.getOrPut(key) { LinkedHashMap() }.getOrPut(n) { LinkedHashSet() } += line.source
                        }
                    }
                    for ((key, at) in seen) {
                        if (at.size > 1) {
                            violations += "W$w act $act $lang: \"${first.getValue(key)}\" in levels ${at.entries.joinToString { "${it.key} (${it.value.joinToString()})" }}"
                        }
                    }
                }
            }
        }
        assertTrue("H19 say-lint violations (including rematch hints):\n" + violations.joinToString("\n"), violations.isEmpty())
    }
}
