package com.robinrehbein.beveldevil

import android.os.Looper
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeProvider
import com.robinrehbein.beveldevil.game.Audio
import com.robinrehbein.beveldevil.game.Game
import com.robinrehbein.beveldevil.game.Screen
import com.robinrehbein.beveldevil.game.Sound
import com.robinrehbein.beveldevil.game.Txt
import com.robinrehbein.beveldevil.render.MemoryProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.Shadows

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class GameViewTest {
    private val silent = object : Audio { override fun play(sound: Sound) {} }

    private fun makeView(unlocked: Int = 48): Pair<Game, GameView> {
        val game = Game(MemoryProgress().apply { introSeen = true; this.unlocked = unlocked }, silent)
        val view = GameView(RuntimeEnvironment.getApplication(), game)
        view.surfaceChanged(view.holder, 0, 1920, 1080)
        return game to view
    }

    private fun findNodeByLabel(view: GameView, label: String): Int? =
        view.a11y.nodes().firstOrNull { it.label == label }?.id

    @Test
    fun accessibilityNodesExposeButtonsAndActivatePlay() {
        val (game, view) = makeView()
        val provider = view.accessibilityNodeProvider
        assertNotNull(provider)
        val host = provider!!.createAccessibilityNodeInfo(AccessibilityNodeProvider.HOST_VIEW_ID)
        assertNotNull(host)
        assertTrue("expected >= 6 title nodes, got ${host!!.childCount}", host.childCount >= 6)

        // Focus Sound node, toggle it on the same screen, and verify findFocus preserves focus
        val soundId = findNodeByLabel(view, Txt.soundOn.toString())
        assertNotNull("SOUND ON node missing on TITLE", soundId)
        assertTrue(provider.performAction(soundId!!, AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null))
        assertNotNull(provider.findFocus(AccessibilityNodeInfo.FOCUS_ACCESSIBILITY))
        assertTrue(provider.performAction(soundId, AccessibilityNodeInfo.ACTION_CLICK, null))
        assertNotNull("focus should remain after same-screen toggle", provider.findFocus(AccessibilityNodeInfo.FOCUS_ACCESSIBILITY))

        val playId = findNodeByLabel(view, Txt.play.toString())
        assertNotNull("PLAY node missing on TITLE", playId)
        assertTrue(provider.performAction(playId!!, AccessibilityNodeInfo.ACTION_CLICK, null))
        assertEquals(Screen.SELECT, game.screen)

        val selectHost = provider.createAccessibilityNodeInfo(AccessibilityNodeProvider.HOST_VIEW_ID)!!
        assertTrue("expected unlocked tabs + tiles on SELECT, got ${selectHost.childCount}", selectHost.childCount >= 18)

        game.startLevel(0)
        val pauseId = findNodeByLabel(view, Txt.pause.toString())
        assertNotNull("PAUSE node missing on PLAY", pauseId)
        assertTrue(provider.performAction(pauseId!!, AccessibilityNodeInfo.ACTION_CLICK, null))
        assertEquals(Screen.PAUSE, game.screen)
    }

    @Test
    fun gamepadAndKeyboardNavigationAndMotionAxesWork() {
        val (game, view) = makeView()
        view.onKeyDown(KeyEvent.KEYCODE_BUTTON_A, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_A))
        view.onKeyUp(KeyEvent.KEYCODE_BUTTON_A, KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BUTTON_A))
        assertEquals(Screen.SELECT, game.screen)
        assertFalse(game.input.jump)

        view.onKeyDown(KeyEvent.KEYCODE_BUTTON_A, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_A))
        view.onKeyUp(KeyEvent.KEYCODE_BUTTON_A, KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BUTTON_A))
        assertEquals(Screen.PLAY, game.screen)
        assertFalse("confirming into PLAY must not hold jump", game.input.jump)

        view.onKeyDown(KeyEvent.KEYCODE_ESCAPE, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ESCAPE))
        assertEquals(Screen.PAUSE, game.screen)
        view.onKeyDown(KeyEvent.KEYCODE_ESCAPE, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ESCAPE))
        assertEquals(Screen.PLAY, game.screen)

        val props = arrayOf(MotionEvent.PointerProperties().apply { id = 0; toolType = MotionEvent.TOOL_TYPE_UNKNOWN })
        val right = arrayOf(MotionEvent.PointerCoords().apply { setAxisValue(MotionEvent.AXIS_X, 1.0f) })
        val neutral = arrayOf(MotionEvent.PointerCoords().apply { setAxisValue(MotionEvent.AXIS_X, 0.0f) })
        val evRight = MotionEvent.obtain(0L, 10L, MotionEvent.ACTION_MOVE, 1, props, right, 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_GAMEPAD, 0)
        val evNeutral = MotionEvent.obtain(0L, 20L, MotionEvent.ACTION_MOVE, 1, props, neutral, 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_GAMEPAD, 0)
        assertTrue(view.onGenericMotionEvent(evRight))
        assertTrue(game.input.right)
        assertTrue(view.onGenericMotionEvent(evNeutral))
        assertFalse(game.input.right)
        evRight.recycle()
        evNeutral.recycle()
    }

    @Test
    fun pauseAndResumeAppRepeatedlyDoesNotCrash() {
        val (_, view) = makeView()
        view.onPauseApp()
        view.onResumeApp()
        view.onResumeApp()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }
}
