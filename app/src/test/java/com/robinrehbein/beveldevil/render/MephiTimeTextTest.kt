package com.robinrehbein.beveldevil.render

import com.robinrehbein.beveldevil.game.Lang
import com.robinrehbein.beveldevil.game.Levels
import com.robinrehbein.beveldevil.game.MephiTimes
import com.robinrehbein.beveldevil.game.Txt
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The line with Mephi's time fits the clear screen, and its two columns the final card, whatever the run took. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class MephiTimeTextTest {
    private val german = Lang.german
    @After fun language() { Lang.german = german }

    @Test
    fun timesFitTheClearScreenAndTheFinalCard() {
        val px = Pixels(RuntimeEnvironment.getApplication())
        fun fits(s: String, size: Float, room: Float) = assertTrue("'$s' is ${px.fineWidth(s, size)} wide, room for $room", px.fineWidth(s, size) <= room)
        for (de in listOf(true, false)) {
            Lang.german = de
            val verdicts = listOf(Txt.mephiBeaten.toString(), Txt.mephiTie.toString(), "+${Txt.clock(5_999_990)}")
            val longest = Txt.clock(Levels.all.indices.maxOf { MephiTimes.of(it) })
            for (v in verdicts) fits("${Txt.mephiTime} $longest$v", 5.5f, 200f - 18f)
            // the pause menu, in one line
            fits("${Txt.bestTime} ${Txt.clock(5_999_990)}${Txt.mephiTime} $longest", 5.5f, 240f - 20f)
            // the final card: from the plaque's inner edge to Mephi's frame, on both sides
            val column = 78f
            fits("${Txt.mephiTime} ${Txt.clock(MephiTimes.of(Levels.all.lastIndex))}", 5f, column)
            for (v in verdicts) fits(v, 5f, column - 11f)
            for (t in listOf(Txt.time, Txt.bestTime)) fits("$t ${Txt.clock(5_999_990)}", 5f, column)
            fits(Txt.newBestTime.toString(), 4.5f, column - 8f)
        }
    }
}
