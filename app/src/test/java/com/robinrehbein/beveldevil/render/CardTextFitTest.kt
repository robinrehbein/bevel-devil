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
        for (c in Card.entries) {
            for (raw in listOf(c.flavor.en, c.flavor.de)) {
                var fs = 3.1f
                var lines = px.wrapFine(raw, fs, 34f)
                if (lines.size > 2 || lines.any { px.fineWidth(it, fs) > 34f }) {
                    fs = 2.6f
                    lines = px.wrapFine(raw, fs, 34f)
                }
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
}
