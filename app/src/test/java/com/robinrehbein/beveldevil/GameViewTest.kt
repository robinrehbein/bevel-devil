package com.robinrehbein.beveldevil

import android.content.Context
import android.os.Looper
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeProvider
import com.robinrehbein.beveldevil.game.Achievement
import com.robinrehbein.beveldevil.game.Audio
import com.robinrehbein.beveldevil.game.Card
import com.robinrehbein.beveldevil.game.Game
import com.robinrehbein.beveldevil.game.Intro
import com.robinrehbein.beveldevil.game.Lang
import com.robinrehbein.beveldevil.game.WorldState
import com.robinrehbein.beveldevil.game.Progress
import com.robinrehbein.beveldevil.game.MephiTimes
import com.robinrehbein.beveldevil.game.Levels
import com.robinrehbein.beveldevil.game.SAVE_VERSION
import com.robinrehbein.beveldevil.game.Screen
import com.robinrehbein.beveldevil.game.Sound
import com.robinrehbein.beveldevil.game.Tickets
import com.robinrehbein.beveldevil.game.Txt
import com.robinrehbein.beveldevil.game.Ui
import com.robinrehbein.beveldevil.render.Layout
import com.robinrehbein.beveldevil.render.MemoryProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

    private fun GameView.press(code: Int) {
        onKeyDown(code, KeyEvent(KeyEvent.ACTION_DOWN, code))
        onKeyUp(code, KeyEvent(KeyEvent.ACTION_UP, code))
    }

    @Test
    fun keyboardAndGamepadReachTheTickets() {
        val (game, view) = makeView()
        for (open in listOf(KeyEvent.KEYCODE_BUTTON_Y, KeyEvent.KEYCODE_S)) {
            view.press(open)
            assertEquals(Screen.ALBUM, game.screen)
            assertFalse(game.tickets.shown)
            view.press(open)
            assertTrue(game.tickets.shown)
            view.press(KeyEvent.KEYCODE_DPAD_RIGHT)
            assertEquals(1, game.tickets.page)
            view.press(KeyEvent.KEYCODE_DPAD_LEFT)
            assertEquals(0, game.tickets.page)
            view.press(KeyEvent.KEYCODE_BUTTON_L1)
            assertFalse(game.tickets.shown)
            view.press(KeyEvent.KEYCODE_BUTTON_R1)
            assertTrue(game.tickets.shown)
            view.press(KeyEvent.KEYCODE_BUTTON_B)
            assertEquals(Screen.ALBUM, game.screen)
            assertFalse(game.tickets.shown)
            view.press(KeyEvent.KEYCODE_ESCAPE)
            assertEquals(Screen.TITLE, game.screen)
        }
        view.press(KeyEvent.KEYCODE_BUTTON_A)
        view.press(KeyEvent.KEYCODE_BUTTON_Y)
        assertEquals("from the level select too", Screen.ALBUM, game.screen)
    }

    @Test
    fun touchTogglesSwipesAndLeavesTheTickets() {
        val (game, view) = makeView()
        val layout = Layout().apply { update(1920, 1080, RuntimeEnvironment.getApplication().resources.displayMetrics.density) }
        fun swipe(x0: Float, y0: Float, x1: Float) {
            fun send(action: Int, x: Float) = MotionEvent.obtain(0L, 0L, action, (x + layout.sx) * layout.sc, (y0 + layout.sy) * layout.sc, 0).let { view.onTouchEvent(it); it.recycle() }
            send(MotionEvent.ACTION_DOWN, x0); send(MotionEvent.ACTION_UP, x1)
        }
        game.albumKey()
        swipe(Ui.albumTickets.x + 20f, Ui.albumTickets.y + 5f, Ui.albumTickets.x + 20f)
        assertTrue(game.tickets.shown)
        swipe(160f, 70f, 90f)
        assertEquals(1, game.tickets.page)
        swipe(90f, 70f, 160f)
        assertEquals(0, game.tickets.page)
        assertTrue(view.back())
        assertFalse(game.tickets.shown)
        assertEquals(Screen.ALBUM, game.screen)
    }

    @Test
    fun talkBackReadsTheTicketsAndTheToast() {
        val (game, view) = makeView()
        val provider = view.accessibilityNodeProvider!!
        fun click(label: String) = provider.performAction(findNodeByLabel(view, label)!!, AccessibilityNodeInfo.ACTION_CLICK, null)
        assertTrue(click(Txt.album.toString()))
        assertTrue(click(Tickets.TITLE.toString()))
        assertTrue(game.tickets.shown)
        val seen = ArrayList<String>()
        for (page in 0 until game.tickets.pages) {
            val rows = view.a11y.nodes().filter { it.action == null }
            assertEquals(minOf(Tickets.PAGE, Achievement.entries.size - page * Tickets.PAGE), rows.size)
            seen += rows.map { it.label }
            val info = provider.createAccessibilityNodeInfo(rows[0].id)!!
            assertFalse("read out, not a button", info.isClickable)
            assertTrue(info.isEnabled)
            assertFalse(provider.performAction(rows[0].id, AccessibilityNodeInfo.ACTION_CLICK, null))
            assertTrue(provider.performAction(rows[0].id, AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null))
            val key = view.a11y.stateKey()
            if (page < game.tickets.pages - 1) {
                game.albumPage(1)
                assertNotEquals(key, view.a11y.stateKey())
            }
        }
        val deaths = seen[Achievement.DEATHS_100.ordinal]
        assertTrue(deaths, Achievement.DEATHS_100.title.toString() in deaths && "57" in deaths && "100" in deaths)
        assertTrue(Tickets.CLOSED.toString() in seen[Achievement.FIRST_DEATH.ordinal])
        assertTrue("no spoilers", seen.none { Achievement.FAKE_WIN.title.toString() in it || Achievement.FAKE_WIN.how.toString() in it })
        assertTrue(click(Tickets.CARDS.toString()))
        assertFalse(game.tickets.shown)

        game.back()
        val quiet = view.a11y.stateKey()
        game.tickets.close(Achievement.IDLE)
        repeat(120) { game.update(1f / 120f) }
        assertNotEquals(quiet, view.a11y.stateKey())
        val toast = view.a11y.nodes().single { it.action == null }
        assertEquals("${Tickets.TOAST}: ${Achievement.IDLE.title}", toast.label)
    }

    @Test
    fun closedTicketsSurviveARelaunch() {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("progress", Context.MODE_PRIVATE).edit().clear().commit()
        val first = PrefsProgress(app).apply { introSeen = true }
        assertTrue(Achievement.entries.none { first.achieved(it) })
        Game(first, silent).tickets.close(Achievement.IDLE)
        val again = PrefsProgress(app)
        assertEquals(listOf(Achievement.IDLE), Achievement.entries.filter { again.achieved(it) })
        val game = Game(again, silent)
        assertTrue(game.tickets.isClosed(Achievement.IDLE))
        repeat(240) { game.update(1f / 120f) }
        assertNull(game.tickets.toast)
    }

    @Test
    fun pauseAndResumeAppRepeatedlyDoesNotCrash() {
        val (_, view) = makeView()
        view.onPauseApp()
        view.onResumeApp()
        view.onResumeApp()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun a11yEnforcesDisabledStateTracksKeysAndPrunesStaleFocus() {
        val prog = MemoryProgress().apply {
            introSeen = true
            unlocked = Levels.all.size
            findCard(Card.COLLAPSE)
            findCard(Card.SPIKE_SEED)
        }
        // First test locked Endless button on TITLE when campaign is incomplete
        val (lockedGame, lockedView) = makeView(unlocked = 48)
        val lockedProvider = lockedView.accessibilityNodeProvider!!
        val endlessNode = lockedView.a11y.nodes().first { it.label.startsWith(Txt.endless.toString()) }
        assertFalse(endlessNode.enabled)
        val endlessInfo = lockedProvider.createAccessibilityNodeInfo(endlessNode.id)!!
        assertFalse(endlessInfo.isClickable)
        assertFalse(endlessInfo.actionList.contains(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK))
        assertFalse(lockedProvider.performAction(endlessNode.id, AccessibilityNodeInfo.ACTION_CLICK, null))
        assertEquals(Screen.TITLE, lockedGame.screen)

        // WORLD_INTRO and ACT_INTRO stateKey changes once age > 0.4f unlocks the button
        lockedGame.showWorldIntro(2)
        val kWorldLocked = lockedView.a11y.stateKey()
        repeat(30) { lockedGame.update(1f / 60f) }
        assertNotEquals(kWorldLocked, lockedView.a11y.stateKey())
        assertTrue(lockedView.a11y.nodes().single().enabled)

        lockedGame.showActIntro(Intro.actBeat(2, 2)!!, 48 + 16)
        val kActLocked = lockedView.a11y.stateKey()
        repeat(30) { lockedGame.update(1f / 60f) }
        assertNotEquals(kActLocked, lockedView.a11y.stateKey())
        assertTrue(lockedView.a11y.nodes().single().enabled)

        // albumSelection stepping updates stateKey()
        val game = Game(prog, silent)
        val view = GameView(RuntimeEnvironment.getApplication(), game)
        view.surfaceChanged(view.holder, 0, 1920, 1080)
        game.tap(Ui.titleAlbum.x + 1f, Ui.titleAlbum.y + 1f)
        assertEquals(Screen.ALBUM, game.screen)
        game.tap(Ui.albumCard(0).x + 1f, Ui.albumCard(0).y + 1f)
        val kCard0 = view.a11y.stateKey()
        val cardNode = view.a11y.nodes().first { it.id and 0xFF == 129 }
        val expectedSc = Layout().apply { update(1920, 1080, view.resources.displayMetrics.density) }.sc
        assertTrue("zoomed card bounds should cover full howPanel", cardNode.boundsPx.width() >= (206 * expectedSc) - 2)
        game.tap(188f, 118f)
        assertEquals(1, game.albumSelection)
        assertNotEquals(kCard0, view.a11y.stateKey())

        // Same-screen node swap on Screen.END prunes stale focusedId when crossing Intro.endDuration
        game.startLevel(Levels.all.lastIndex)
        val w = game.world!!
        var guard = 0
        while (game.screen != Screen.END && guard++ < 480) {
            if (w.state == com.robinrehbein.beveldevil.game.WorldState.PLAYING && !w.door.moving) {
                val d = w.door.box
                w.player.box.x = d.x + d.w / 2 - w.player.box.w / 2
                w.player.box.y = d.y + d.h - w.player.box.h
            }
            game.update(1f / 60f)
        }
        assertEquals(Screen.END, game.screen)
        val provider = view.accessibilityNodeProvider!!
        val skipEndNode = view.a11y.nodes().single()
        assertTrue(provider.performAction(skipEndNode.id, AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null))
        assertNotNull(provider.findFocus(AccessibilityNodeInfo.FOCUS_ACCESSIBILITY))
        while (game.endAge < Intro.endDuration) game.update(0.25f)
        view.a11y.notifyContentChanged(resetFocus = false)
        assertNull("stale END skip focus must be cleared once endTitle replaces it", provider.findFocus(AccessibilityNodeInfo.FOCUS_ACCESSIBILITY))
    }

    @Test
    fun inputResetClearsHeldKeysIgnoresRepeatsAndSteadyStickJitter() {
        val (game, view) = makeView()
        game.startLevel(0)
        // Consume initial reset from startLevel()
        view.consumeInputResetForTest()

        // Hold right via keyboard
        view.onKeyDown(KeyEvent.KEYCODE_D, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_D))
        assertTrue(game.input.right)

        // Floor/round transition triggers inputReset
        game.inputReset = true
        view.consumeInputResetForTest()
        assertFalse("inputReset must clear held keyboard right", game.input.right)

        // OS key repeat must NOT resurrect held right
        assertTrue(view.onKeyDown(KeyEvent.KEYCODE_D, KeyEvent(0L, 50L, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_D, 1)))
        assertFalse("OS key repeat must not re-engage movement after inputReset", game.input.right)

        // Releasing and pressing fresh re-engages movement
        view.onKeyUp(KeyEvent.KEYCODE_D, KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_D))
        view.onKeyDown(KeyEvent.KEYCODE_D, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_D))
        assertTrue(game.input.right)

        // Gamepad steady-state axis jitter AND jump press must NOT resurrect movement after inputReset
        val props = arrayOf(MotionEvent.PointerProperties().apply { id = 0; toolType = MotionEvent.TOOL_TYPE_UNKNOWN })
        val right1 = arrayOf(MotionEvent.PointerCoords().apply { setAxisValue(MotionEvent.AXIS_X, 0.9f) })
        val right2 = arrayOf(MotionEvent.PointerCoords().apply { setAxisValue(MotionEvent.AXIS_X, 0.95f) })
        val neutral = arrayOf(MotionEvent.PointerCoords().apply { setAxisValue(MotionEvent.AXIS_X, 0f) })
        val evR1 = MotionEvent.obtain(0L, 10L, MotionEvent.ACTION_MOVE, 1, props, right1, 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_GAMEPAD, 0)
        val evR2 = MotionEvent.obtain(0L, 20L, MotionEvent.ACTION_MOVE, 1, props, right2, 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_GAMEPAD, 0)
        val evN = MotionEvent.obtain(0L, 30L, MotionEvent.ACTION_MOVE, 1, props, neutral, 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_GAMEPAD, 0)
        view.onKeyUp(KeyEvent.KEYCODE_D, KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_D))
        view.onGenericMotionEvent(evR1)
        assertTrue(game.input.right)
        // Hold tilt L1 too and ensure inputReset clears it
        view.onKeyDown(KeyEvent.KEYCODE_BUTTON_L1, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_L1))
        game.inputReset = true
        view.consumeInputResetForTest()
        assertFalse(game.input.right)
        view.onGenericMotionEvent(evR2)
        assertFalse("unchanged stick direction must not resurrect movement after inputReset", game.input.right)
        view.onKeyDown(KeyEvent.KEYCODE_BUTTON_A, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_A))
        view.onKeyUp(KeyEvent.KEYCODE_BUTTON_A, KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BUTTON_A))
        assertFalse("pressing jump while stick is still latched must not resurrect movement", game.input.right)
        view.onGenericMotionEvent(evN)
        view.onGenericMotionEvent(evR1)
        assertTrue(game.input.right)
        // Pause via KEYCODE_P resets held keys immediately
        view.onKeyDown(KeyEvent.KEYCODE_D, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_D))
        view.onKeyDown(KeyEvent.KEYCODE_P, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_P))
        assertEquals(Screen.PAUSE, game.screen)
        assertFalse("KEYCODE_P pause must immediately clear held keys and axis", game.input.right)
        evR1.recycle()
        evR2.recycle()
        evN.recycle()
    }

    @Test
    fun motionA11yExposesControlsVialNeutralizesAndButtonBResumesPause() {
        val (game, view) = makeView(unlocked = 192)
        val motionLvl = com.robinrehbein.beveldevil.game.Level(
            com.robinrehbein.beveldevil.game.T("M", "M"),
            com.robinrehbein.beveldevil.game.T(".", "."),
            start = listOf(com.robinrehbein.beveldevil.game.Action.Slope(4f)),
            traps = listOf(com.robinrehbein.beveldevil.game.trap(com.robinrehbein.beveldevil.game.Trigger.Shaken, com.robinrehbein.beveldevil.game.Action.Shake(0.2f))),
        ) { border(); floor(); put(2, 14, 'P'); put(29, 14, 'D') }
        game.startCustom(motionLvl)
        view.setMotionButtonsForTest(true)
        val provider = view.accessibilityNodeProvider!!
        val playNodes = view.a11y.nodes()
        assertEquals(5, playNodes.size) // Pause + TiltL + TiltCenter + TiltRight + Shake
        val tiltLId = playNodes.first { it.action == NodeAction.TiltLeft }.id
        val tiltCId = playNodes.first { it.action == NodeAction.TiltCenter }.id
        assertTrue(provider.performAction(tiltLId, AccessibilityNodeInfo.ACTION_CLICK, null))
        assertEquals(-1, view.tiltLatchForTest())
        assertTrue(provider.performAction(tiltCId, AccessibilityNodeInfo.ACTION_CLICK, null))
        assertEquals(0, view.tiltLatchForTest())

        // Tapping tiltVial directly neutralizes tiltLatch without firing a jump
        val l = Layout().apply { update(1920, 1080, view.resources.displayMetrics.density) }
        assertTrue(view.motionTapForTest(l.tiltL.x + 2f, l.tiltL.y + 2f))
        assertEquals(-1, view.tiltLatchForTest())
        assertTrue(view.motionTapForTest(l.tiltVial.x + 4f, l.tiltVial.y + 4f))
        assertEquals(0, view.tiltLatchForTest())
        assertFalse(game.input.jumpPressed)

        // BUTTON_B on PAUSE resumes instead of abandoning Endless run
        game.startEndless(seed = 1L)
        view.onKeyDown(KeyEvent.KEYCODE_ESCAPE, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ESCAPE))
        assertEquals(Screen.PAUSE, game.screen)
        view.onKeyDown(KeyEvent.KEYCODE_BUTTON_B, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_B))
        assertEquals("BUTTON_B on PAUSE must resume instead of abandoning Endless", Screen.PLAY, game.screen)
    }

    @Test
    fun freshInstallPersistsSaveVersionAcrossColdRelaunchAndHardensCorruptPrefs() {
        val ctx = RuntimeEnvironment.getApplication()
        val prefs = ctx.getSharedPreferences("progress", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val p1 = PrefsProgress(ctx)
        Game(p1, silent)
        assertEquals(SAVE_VERSION, prefs.getInt("save_version", -1))
        p1.unlocked = 120
        val p2 = PrefsProgress(ctx)
        Game(p2, silent)
        assertEquals("fresh install progress must survive cold relaunch", 120, p2.unlocked)
        assertEquals(SAVE_VERSION, p2.saveVersion)

        // Legacy v1 save (unlocked present, save_version absent) migrates to World1+1 and stamps SAVE_VERSION
        prefs.edit().clear().putInt("unlocked", 80).commit()
        val legacy = PrefsProgress(ctx)
        Game(legacy, silent)
        assertEquals(49, legacy.unlocked)
        assertEquals(SAVE_VERSION, prefs.getInt("save_version", -1))

        // Corrupt negative values clamp safely, overflow saturates, and saveBest clears skipped flag
        prefs.edit()
            .putInt("unlocked", -5)
            .putInt("total_deaths", -3)
            .putInt("cp_round_4", -1)
            .putInt("cp_deaths_4", -2)
            .putInt("card_deaths_${Card.COLLAPSE.name}", Int.MAX_VALUE)
            .putInt("endless_best", -4)
            .putInt("daily_best", -7)
            .putBoolean("skipped_4", true)
            .commit()
        val hardened = PrefsProgress(ctx)
        assertEquals(1, hardened.unlocked)
        assertEquals(0, hardened.totalDeaths)
        assertEquals(0 to 0, hardened.checkpoint(4))
        hardened.addCardDeath(Card.COLLAPSE)
        assertEquals(Int.MAX_VALUE, hardened.cardDeaths(Card.COLLAPSE))
        assertEquals(0, hardened.endlessBestStreak)
        assertEquals(0, hardened.dailyBestStreak)
        assertTrue(hardened.skipped(4))
        hardened.saveBest(4, 2)
        assertFalse("saveBest must clear stale skipped flag", hardened.skipped(4))
        assertEquals(2, hardened.bestDeaths(4))
    }

    @Test
    fun bestTimesPersistAndOldOrBrokenSavesHaveNone() {
        val ctx = RuntimeEnvironment.getApplication()
        val prefs = ctx.getSharedPreferences("progress", Context.MODE_PRIVATE)
        prefs.edit().clear().putInt("unlocked", 5).putInt("best_3", 2).putInt("best_time_4", -8).commit()
        val p = PrefsProgress(ctx)
        assertNull(p.bestTime(3))
        assertNull(p.bestTime(4))
        p.saveBestTime(3, 5430)
        assertEquals(5430, PrefsProgress(ctx).bestTime(3))
        assertEquals("the deaths are kept apart", 2, p.bestDeaths(3))
    }

    @Test
    fun clearScreenSpeaksTheTime() {
        val german = Lang.german
        try {
            Lang.german = false
            val (game, view) = makeView()
            fun clear(ticks: Int) {
                game.startLevel(0)
                repeat(ticks) { game.update(1f / 120f) }
                val w = game.world!!
                val d = w.door.box
                w.player.box.x = d.x + d.w / 2 - w.player.box.w / 2
                w.player.box.y = d.y + d.h - w.player.box.h
                while (game.screen == Screen.PLAY) game.update(1f / 120f)
                assertEquals(Screen.CLEAR, game.screen)
            }
            clear(59)
            val node = view.a11y.nodes().first()
            assertEquals("CLEARED! TIME 0.50 seconds. BEST 0.50 seconds.", node.label)
            val info = view.accessibilityNodeProvider!!.createAccessibilityNodeInfo(node.id)!!
            assertFalse("plain text, not a button", info.isClickable)
            assertFalse(view.accessibilityNodeProvider!!.performAction(node.id, AccessibilityNodeInfo.ACTION_CLICK, null))
            assertEquals(Screen.CLEAR, game.screen)
            assertNotNull(findNodeByLabel(view, Txt.next.toString()))
            Lang.german = true
            assertEquals("GESCHAFFT! ZEIT 0,50 Sekunden. BESTZEIT 0,50 Sekunden.", view.a11y.nodes().first().label)
        } finally { Lang.german = german }
    }

    @Test
    fun talkBackSpeaksMephisTime() {
        val german = Lang.german
        try {
            Lang.german = false
            val (game, view) = makeView(unlocked = 192)
            fun labels() = view.a11y.nodes().map { it.label }
            fun clear(level: Int, seconds: Float) {
                game.startLevel(level)
                while (game.screen == Screen.PLAY) {
                    val w = game.world!!
                    if (w.time >= seconds - 0.012f && w.state == WorldState.PLAYING && !w.panning && !w.door.moving) {
                        val d = w.door.box
                        w.player.box.x = d.x + d.w / 2 - w.player.box.w / 2
                        w.player.box.y = d.y + d.h - w.player.box.h
                    }
                    game.update(1f / 120f)
                }
            }
            clear(0, 4.5f)
            assertTrue(labels().toString(), labels().any { it == "MEPHI'S TIME 4.00 seconds, +0.50 seconds." })
            clear(0, 1f)
            assertTrue(labels().toString(), "MEPHI'S TIME 4.00 seconds, BEATEN." in labels())
            Lang.german = true
            assertTrue("MEPHIS ZEIT 4,00 Sekunden, GESCHLAGEN." in labels())

            clear(191, 0.5f)
            assertEquals(Screen.END, game.screen)
            assertTrue("the terminal is still typing", labels().none { Txt.mephiTime.toString() in it || Txt.time.toString() in it })
            game.confirm()
            assertTrue(labels().toString(), labels().any { it.startsWith("${Txt.endTitle} ${Txt.time}") })
            assertTrue(labels().any { it.startsWith("MEPHIS ZEIT 17,00 Sekunden") })
        } finally { Lang.german = german }
    }

    @Test
    fun talkBackReadsMephisTimeInThePauseMenu() {
        val german = Lang.german
        try {
            Lang.german = false
            val best = HashMap<Int, Int>()
            val times = object : Progress by MemoryProgress() { override fun bestTime(level: Int): Int? = best[level] }
            val game = Game(times, silent)
            val view = GameView(RuntimeEnvironment.getApplication(), game)
            view.surfaceChanged(view.holder, 0, 1920, 1080)
            fun texts() = view.a11y.nodes().filter { it.action == null }.map { it.label }
            game.startLevel(0); game.pause()
            assertEquals(listOf("MEPHI'S TIME 4.00 seconds."), texts())
            best[0] = 4870
            assertEquals(listOf("BEST 4.87 seconds. MEPHI'S TIME 4.00 seconds."), texts())
            best[0] = 3500
            Lang.german = true
            assertEquals(listOf("BESTZEIT 3,50 Sekunden. MEPHIS ZEIT 4,00 Sekunden, GESCHLAGEN."), texts())
            // level 7 has not been beaten yet
            game.startLevel(6); game.pause()
            assertEquals(emptyList<String>(), texts())
        } finally { Lang.german = german }
    }

    @Test
    fun talkBackNamesTheMarkInTheLevelSelect() {
        val german = Lang.german
        try {
            Lang.german = false
            val times = object : Progress by MemoryProgress() {
                // level 1 beats Mephi, level 2 ties with him, level 9 is still locked
                override fun bestTime(level: Int): Int? = when (level) { 0, 8 -> 10; 1 -> MephiTimes.of(1); else -> null }
            }
            val game = Game(times, silent)
            val view = GameView(RuntimeEnvironment.getApplication(), game)
            view.surfaceChanged(view.holder, 0, 1920, 1080)
            game.tap(Ui.titlePlay.x + 2f, Ui.titlePlay.y + 2f)
            val named = view.a11y.nodes().map { it.label }.filter { Txt.mephiTime.toString() in it }
            assertEquals(listOf("1-1 ${Levels.all[0].name}, MEPHI'S TIME BEATEN"), named)
        } finally { Lang.german = german }
    }

    @Test
    fun mixedSensorDeviceStillReadsTiltSensorOnDualMotionLevel() {
        val (game, view) = makeView(unlocked = 192)
        val dualLevel = com.robinrehbein.beveldevil.game.Level(
            com.robinrehbein.beveldevil.game.T("Dual", "Dual"),
            com.robinrehbein.beveldevil.game.T(".", "."),
            start = listOf(com.robinrehbein.beveldevil.game.Action.Tilt('t', -1f, 1f, 4f)),
            traps = listOf(com.robinrehbein.beveldevil.game.trap(com.robinrehbein.beveldevil.game.Trigger.Shaken, com.robinrehbein.beveldevil.game.Action.Hide('t'))),
        ) {
            border(); floor(); fill(10..14, 12..12, 't'); put(3, 14, 'P'); put(28, 14, 'D')
        }
        game.sandbox = dualLevel
        game.startLevel(0)
        GameView::class.java.getDeclaredField("hasTiltSensor").apply { isAccessible = true }.setBoolean(view, true)
        GameView::class.java.getDeclaredField("hasShakeSensor").apply { isAccessible = true }.setBoolean(view, false)
        GameView::class.java.getDeclaredField("sensorTilt").apply { isAccessible = true }.setFloat(view, 0.7f)
        val motionInput = GameView::class.java.getDeclaredMethod("motionInput").apply { isAccessible = true }
        val sensorActive = motionInput.invoke(view) as Boolean
        assertTrue("tilt sensor should stay active even when shake sensor is absent", sensorActive)
        assertEquals(0.7f, game.input.tilt, 0.001f)

        // Manual button latch overrides sensorTilt when tapped
        val layout = GameView::class.java.getDeclaredField("layout").apply { isAccessible = true }.get(view) as Layout
        layout.controls.tiltLatch = -1
        motionInput.invoke(view)
        assertEquals(-1f, game.input.tilt, 0.001f)
    }

    @Test
    fun motionTapAdjacentButtonsNeverOverlapAndSensorModeDoesNotSwallowDrawnButton() {
        val (game, view) = makeView(unlocked = 192)
        val dualLevel = com.robinrehbein.beveldevil.game.Level(
            com.robinrehbein.beveldevil.game.T("Dual", "Dual"),
            com.robinrehbein.beveldevil.game.T(".", "."),
            start = listOf(com.robinrehbein.beveldevil.game.Action.Tilt('t', -1f, 1f, 4f)),
            traps = listOf(com.robinrehbein.beveldevil.game.trap(com.robinrehbein.beveldevil.game.Trigger.Shaken, com.robinrehbein.beveldevil.game.Action.Hide('t'))),
        ) {
            border(); floor(); fill(10..14, 12..12, 't'); put(3, 14, 'P'); put(28, 14, 'D')
        }
        game.sandbox = dualLevel
        game.startLevel(0)
        val layout = GameView::class.java.getDeclaredField("layout").apply { isAccessible = true }.get(view) as Layout
        // In button mode, tapping boundary between tiltL and tiltVial hits only tiltVial (latch resets to 0)
        view.setMotionButtonsForTest(true)
        assertTrue(view.motionTapForTest(layout.tiltL.x + 2f, layout.tiltL.y + 5f))
        assertEquals(-1, view.tiltLatchForTest())
        val boundary = layout.tiltL.x + layout.tiltL.w + 1f
        assertTrue(view.motionTapForTest(boundary, layout.tiltL.y + 5f))
        assertEquals("boundary should activate tiltVial (0), not tiltL (-1)", 0, view.tiltLatchForTest())

        // On 4:3 left-handed with L button size, tilt row lifts above overlapping touch buttons
        val tablet = Layout().apply {
            controls.mirror = true
            controls.sizeScale = 1.25f
            update(1024, 768, 1.5f)
        }
        val btnTop = ((tablet.controls.y - tablet.controls.r) / tablet.sc).toInt()
        val overlapsDefault = tablet.controls.let { c ->
            val my = tablet.fy + Ui.H - 15
            my + 11 > btnTop && my < ((c.y + c.r) / tablet.sc).toInt() &&
                listOf(c.leftX, c.rightX, c.jumpX).any { bx ->
                    tablet.fx + 181 > (bx - c.r) / tablet.sc && tablet.fx + 95 < (bx + c.r) / tablet.sc
                }
        }
        if (overlapsDefault) {
            assertTrue("tilt HUD row must lift above overlapping touch buttons", tablet.tiltVial.y + tablet.tiltVial.h <= btnTop)
        }

        // In sensor mode, taps inside a drawn touch button must NOT be swallowed by passive motion indicator
        view.setMotionButtonsForTest(false)
        layout.controls.r = 30f
        layout.controls.leftX = (layout.tiltL.x + 4) * layout.sc.toFloat()
        layout.controls.rightX = layout.controls.leftX + 100f
        layout.controls.jumpX = 1800f
        layout.controls.y = (layout.tiltL.y + 5) * layout.sc.toFloat()
        layout.controls.stick = false
        assertFalse("sensor-mode passive indicator must not swallow drawn touch button taps",
            view.motionTapForTest(layout.tiltL.x + 4f, layout.tiltL.y + 5f))
    }

    @Test
    fun stickModeCapsuleOverlappingMotionHudLiftsTiltRow() {
        val rightHandedStick = Layout().apply {
            controls.stick = true
            controls.mirror = false
            update(1080, 640, 3.0f)
        }
        val rhCapsuleTop = ((rightHandedStick.controls.y - (rightHandedStick.controls.r * 0.6875f + 2f * rightHandedStick.sc)) / rightHandedStick.sc).toInt()
        assertTrue("right-handed STICK tilt row must lift above idle stick capsule (vial.b=${rightHandedStick.tiltVial.y + rightHandedStick.tiltVial.h}, capTop=$rhCapsuleTop)",
            rightHandedStick.tiltVial.y + rightHandedStick.tiltVial.h <= rhCapsuleTop)

        val leftHandedStick = Layout().apply {
            controls.stick = true
            controls.mirror = true
            update(1200, 640, 3.0f)
        }
        val lhCapsuleTop = ((leftHandedStick.controls.y - (leftHandedStick.controls.r * 0.6875f + 2f * leftHandedStick.sc)) / leftHandedStick.sc).toInt()
        assertTrue("left-handed STICK tilt row must lift above idle stick capsule (vial.b=${leftHandedStick.tiltVial.y + leftHandedStick.tiltVial.h}, capTop=$lhCapsuleTop)",
            leftHandedStick.tiltVial.y + leftHandedStick.tiltVial.h <= lhCapsuleTop)

        // Sensor-mode motionTap must not swallow taps inside an overlapping idle stick capsule
        val (game, view) = makeView(unlocked = 192)
        val dualLevel = com.robinrehbein.beveldevil.game.Level(
            com.robinrehbein.beveldevil.game.T("DualStick", "DualStick"),
            com.robinrehbein.beveldevil.game.T(".", "."),
            start = listOf(com.robinrehbein.beveldevil.game.Action.Tilt('t', -1f, 1f, 4f)),
            traps = listOf(com.robinrehbein.beveldevil.game.trap(com.robinrehbein.beveldevil.game.Trigger.Shaken, com.robinrehbein.beveldevil.game.Action.Hide('t'))),
        ) {
            border(); floor(); fill(10..14, 12..12, 't'); put(3, 14, 'P'); put(28, 14, 'D')
        }
        game.sandbox = dualLevel
        game.startLevel(0)
        val layout = GameView::class.java.getDeclaredField("layout").apply { isAccessible = true }.get(view) as Layout
        view.setMotionButtonsForTest(false)
        layout.controls.stick = true
        layout.controls.r = 10f * layout.sc
        layout.controls.stickR = 30f * layout.sc
        layout.controls.leftX = (layout.tiltL.x - 10) * layout.sc.toFloat()
        layout.controls.rightX = layout.controls.leftX + 10f
        layout.controls.jumpX = 1800f
        layout.controls.y = (layout.tiltL.y + 5) * layout.sc.toFloat()
        assertFalse("sensor-mode passive indicator must not swallow idle stick capsule taps",
            view.motionTapForTest(layout.tiltL.x + 4f, layout.tiltL.y + 5f))
    }

    @Test
    fun theDailyResultIsSharedByGamepadTalkBackAndTouchThroughTheShareSheet() {
        val activity = org.robolectric.Robolectric.buildActivity(android.app.Activity::class.java).setup().get()
        val game = Game(MemoryProgress().apply { introSeen = true }, silent, sharing = ShareSheet(activity))
        val view = GameView(activity, game)
        view.surfaceChanged(view.holder, 0, 1920, 1080)
        game.startEndless(seed = 11L, daily = true, dateKey = "2026-12-23")
        var guard = 0
        while (game.screen != Screen.ENDLESS_OVER && guard++ < 10) {
            game.world!!.player.box.y = game.world!!.rows + 6f
            repeat(240) { game.update(1f / 120f) }
        }
        assertEquals(Screen.ENDLESS_OVER, game.screen)
        val shadow = Shadows.shadowOf(activity)
        assertNull(shadow.nextStartedActivity)

        fun chooserText(): String {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            val chooser = shadow.nextStartedActivity
            assertNotNull("no share sheet", chooser)
            assertEquals(android.content.Intent.ACTION_CHOOSER, chooser.action)
            @Suppress("DEPRECATION")
            val send = chooser.getParcelableExtra<android.content.Intent>(android.content.Intent.EXTRA_INTENT)!!
            assertEquals(android.content.Intent.ACTION_SEND, send.action)
            assertEquals("text/plain", send.type)
            return send.getStringExtra(android.content.Intent.EXTRA_TEXT)!!
        }
        fun later() {
            repeat(240) { game.update(1f / 120f) }
            org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofSeconds(2))
        }

        view.onKeyDown(KeyEvent.KEYCODE_BUTTON_Y, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_Y))
        assertTrue("2026-12-23" in chooserText())
        later()
        val node = view.a11y.nodes().first { it.label.startsWith(Txt.share.toString()) }
        assertTrue(view.accessibilityNodeProvider.performAction(node.id, AccessibilityNodeInfo.ACTION_CLICK, null))
        chooserText()
        later()
        game.tap(game.shareHit.x + 2f, game.shareHit.y + 2f)
        chooserText()

        // the sheet itself drops a second request right behind the first
        val sheet = ShareSheet(activity)
        sheet.share("a")
        sheet.share("b")
        assertEquals("a", chooserText())
        assertNull(shadow.nextStartedActivity)
    }
}
