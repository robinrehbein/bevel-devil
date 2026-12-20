package com.robinrehbein.beveldevil.render

import com.robinrehbein.beveldevil.game.Card
import com.robinrehbein.beveldevil.game.Txt
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The death count and titles of every card stay inside the card's border in both languages. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class CardTextFitTest {
    @Test
    fun theDeathCountFitsTheCard() {
        val px = Pixels(RuntimeEnvironment.getApplication())
        // as drawCardFace draws it: the count put in for %d, at size 3.2; 36 is the width the flavor text wraps at
        for (s in listOf(Txt.caught.en, Txt.caught.de)) {
            val line = s.replace("%d", "999")
            assertTrue(line, line.contains("999"))
            assertTrue("$line is ${px.fineWidth(line, 3.2f)} wide", px.fineWidth(line, 3.2f) <= 36f)
        }
    }

    @Test
    fun allCardTitlesFitBigAndSmallFrames() {
        val px = Pixels(RuntimeEnvironment.getApplication())
        for (c in Card.entries) {
            for (raw in listOf(c.title.en, c.title.de)) {
                val title = raw.uppercase()
                var bigTs = 5f
                while (bigTs > 3.2f && px.fineWidth(title, bigTs) > 36f) bigTs -= 0.3f
                assertTrue("big card title '$title' width=${px.fineWidth(title, bigTs)}", px.fineWidth(title, bigTs) <= 36f)

                var smallTs = 3.2f
                while (smallTs > 2.2f && px.fineWidth(title, smallTs) > 24f) smallTs -= 0.2f
                assertTrue("small card title '$title' width=${px.fineWidth(title, smallTs)}", px.fineWidth(title, smallTs) <= 24f)
            }
        }
    }

    @Test
    fun allCardFlavorsFitAboveDeathCount() {
        val px = Pixels(RuntimeEnvironment.getApplication())
        val ui = UiPainter(px)
        for (c in Card.entries) {
            for (raw in listOf(c.flavor.en, c.flavor.de)) {
                val (fs, lines) = ui.flavorLayout(raw)
                val step = if (lines.size > 2) 3.2f else 3.7f
                val startY = if (lines.size > 2) 14.3f else 15.0f
                val lastBaseline = startY + (lines.size - 1) * step
                assertTrue("${c.name} '$raw' wrapped to ${lines.size} lines", lines.size <= 3)
                assertTrue("${c.name} '$raw' lastBaseline=$lastBaseline > 21.5f", lastBaseline <= 21.5f)
                lines.forEach { line ->
                    assertTrue("${c.name} line '$line' width=${px.fineWidth(line, fs)} > 34f", px.fineWidth(line, fs) <= 34f)
                }
            }
        }
    }

    @Test
    fun hyphenationPrefersNaturalGermanBreaks() {
        val px = Pixels(RuntimeEnvironment.getApplication())
        val ui = UiPainter(px)
        val boden = ui.hyphenate("BODENMUSTER", 3.5f, 24f)
        assertTrue("expected BODEN- / MUSTER, got $boden", boden == listOf("BODEN-", "MUSTER"))
        boden.forEach { assertTrue("chunk '$it' width=${px.fineWidth(it, 3.5f)} > 24f", px.fineWidth(it, 3.5f) <= 24f) }

        val unverk = ui.hyphenate("UNVERKÄUFLICH", 3.5f, 24f)
        unverk.dropLast(1).forEach { chunk ->
            val stem = chunk.removeSuffix("-")
            assertTrue("bad break in $unverk", !stem.endsWith("C") && !stem.endsWith("SC"))
        }
        assertTrue("1-char tail in $unverk", unverk.last().length >= 2)
        unverk.forEach { assertTrue("chunk '$it' width=${px.fineWidth(it, 3.5f)} > 24f", px.fineWidth(it, 3.5f) <= 24f) }

        val schalt = ui.hyphenate("SCHALTKREIS", 3.5f, 24f)
        schalt.dropLast(1).forEach { chunk ->
            val stem = chunk.removeSuffix("-")
            assertTrue("split SCH in $schalt", !stem.endsWith("S") && !stem.endsWith("SC"))
        }
        schalt.forEach { assertTrue("chunk '$it' width=${px.fineWidth(it, 3.5f)} > 24f", px.fineWidth(it, 3.5f) <= 24f) }

        for (w in listOf("BILDSCHIRM", "KURZSCHLUSS")) {
            val parts = ui.hyphenate(w, 3.5f, 24f)
            for (i in 0 until parts.lastIndex) {
                val left = parts[i].removeSuffix("-")
                val right = parts[i + 1]
                assertTrue("split S-CH in $w -> $parts", !(left.endsWith("S") && right.startsWith("CH")))
                assertTrue("split SC-H in $w -> $parts", !(left.endsWith("SC") && right.startsWith("H")))
            }
            parts.forEach { assertTrue("chunk '$it' width=${px.fineWidth(it, 3.5f)} > 24f", px.fineWidth(it, 3.5f) <= 24f) }
        }

        for ((w, head) in listOf("ROOT-ZUGRIFF" to "ROOT-", "BIT-WECHSEL" to "BIT-")) {
            val parts = ui.hyphenate(w, 3.5f, 24f)
            assertTrue("expected first chunk '$head' for $w, got $parts", parts.first() == head)
            assertTrue("double hyphen or lone '-' in $w -> $parts", parts.none { it == "-" || it.contains("--") })
            parts.forEach { assertTrue("chunk '$it' width=${px.fineWidth(it, 3.5f)} > 24f", px.fineWidth(it, 3.5f) <= 24f) }
        }

        val bodenDot = ui.hyphenate("BODENMUSTER.", 3.5f, 24f)
        assertTrue("expected BODEN- / MUSTER., got $bodenDot", bodenDot == listOf("BODEN-", "MUSTER."))
        bodenDot.forEach { assertTrue("chunk '$it' width=${px.fineWidth(it, 3.5f)} > 24f", px.fineWidth(it, 3.5f) <= 24f) }

        val waitDots = ui.hyphenate("WAIT...", 3.5f, 20f)
        assertTrue("bad punctuation hyphen in $waitDots", waitDots.none { it.endsWith(".-") })
    }
}
