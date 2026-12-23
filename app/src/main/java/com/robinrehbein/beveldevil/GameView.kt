package com.robinrehbein.beveldevil

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.graphics.Rect
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Looper
import android.os.SystemClock
import android.view.Choreographer
import android.view.HapticFeedbackConstants
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.WindowInsets
import android.view.accessibility.AccessibilityNodeProvider
import com.robinrehbein.beveldevil.game.Game
import com.robinrehbein.beveldevil.game.Haptic
import com.robinrehbein.beveldevil.game.Hit
import com.robinrehbein.beveldevil.game.Motion
import com.robinrehbein.beveldevil.game.ShakeDetector
import com.robinrehbein.beveldevil.game.Scheme
import com.robinrehbein.beveldevil.game.Screen
import com.robinrehbein.beveldevil.game.TouchInput
import com.robinrehbein.beveldevil.game.Ui
import com.robinrehbein.beveldevil.game.World
import com.robinrehbein.beveldevil.render.Layout
import com.robinrehbein.beveldevil.render.Renderer
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** Hosts the game loop on its own thread: fixed 120 Hz simulation, render every vsync-ish frame. */
@SuppressLint("ViewConstructor")
class GameView(context: Context, private val game: Game) : SurfaceView(context), SurfaceHolder.Callback {
    private val renderer = Renderer(context)
    private val layout = Layout()
    private val controls get() = layout.controls
    private var surfaceW = 0
    private var surfaceH = 0
    private val cut = IntArray(4)
    private val lock = Any()
    @Volatile private var running = false
    @Volatile private var appPaused = false
    private val frameReady = Semaphore(0)
    private var lastScreen: Screen? = null
    private var screenOn = false
    private var axisDir = 0
    private var axisLatched = false
    private var thread: Thread? = null

    private val vsync = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running || appPaused) return
            if (frameReady.availablePermits() == 0) frameReady.release()
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private val touch = TouchInput()
    private var cfg = -1
    private var keyLeft = false
    private var keyRight = false
    private var keyJump = false
    /** Level select: taps fire on release, so a horizontal swipe can turn the page instead. */
    private var swipeId = -1
    private var swipeX = 0f
    private var swipeY = 0f

    // motion: sensors only while a tilt/shake level is being played
    private val sensors = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val gravitySensor = sensors?.getDefaultSensor(Sensor.TYPE_GRAVITY)
    private val accelSensor = sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val hasTiltSensor = accelSensor != null || gravitySensor != null
    private val hasShakeSensor = accelSensor != null
    @Volatile private var listening = false
    @Volatile private var wantKeepOnState = false
    @Volatile private var wantSensorState = false
    @Volatile private var sensorTilt = 0f
    @Volatile private var shook = false
    private val shakes = ShakeDetector()
    private val lowPass = FloatArray(3)
    private var keyTiltL = false
    private var keyTiltR = false
    private var motionWorld: World? = null

    private val motionListener = object : SensorEventListener {
        override fun onSensorChanged(e: SensorEvent) {
            val v = e.values
            val rot = display?.rotation ?: 0
            if (e.sensor.type == Sensor.TYPE_GRAVITY) sensorTilt = Motion.tilt(v[0], v[1], v[2], rot)
            else {
                if (shakes.feed(v[0], v[1], v[2], e.timestamp / 1e9)) shook = true
                if (gravitySensor == null) {
                    for (i in 0..2) lowPass[i] += (v[i] - lowPass[i]) * 0.15f
                    sensorTilt = Motion.tilt(lowPass[0], lowPass[1], lowPass[2], rot)
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {}
    }

    internal val a11y = GameA11y(this, game, layout, lock) { action ->
        synchronized(lock) {
            when (action) {
                is NodeAction.StageTap -> game.tap(action.x, action.y)
                NodeAction.HudPause -> {
                    game.tap(Ui.hudPause.x + 1f, Ui.hudPause.y + 1f)
                    if (game.screen != Screen.PLAY) touch.cancel()
                }
                NodeAction.TiltLeft -> controls.tiltLatch = if (controls.tiltLatch == -1) 0 else -1
                NodeAction.TiltCenter -> controls.tiltLatch = 0
                NodeAction.TiltRight -> controls.tiltLatch = if (controls.tiltLatch == 1) 0 else 1
                NodeAction.Shake -> game.input.shake = true
                NodeAction.Privacy -> post(::openPrivacy)
            }
            applyInput()
        }
        syncTitleOnMain()
    }

    init {
        holder.addCallback(this)
        isFocusable = true
        isFocusableInTouchMode = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    override fun getAccessibilityNodeProvider(): AccessibilityNodeProvider = a11y

    override fun dispatchHoverEvent(event: MotionEvent): Boolean = a11y.dispatchHover(event) || super.dispatchHoverEvent(event)

    override fun surfaceCreated(holder: SurfaceHolder) = start()
    override fun surfaceDestroyed(holder: SurfaceHolder) = stop()

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        synchronized(lock) {
            surfaceW = width; surfaceH = height
            relayout()
        }
    }

    var onTitleChanged: ((Boolean) -> Unit)? = null
    private var wasOnTitle: Boolean? = null

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        var c0 = 0; var c1 = 0; var c2 = 0; var c3 = 0
        if (Build.VERSION.SDK_INT >= 28) insets.displayCutout?.let { c ->
            c0 = c.safeInsetLeft; c1 = c.safeInsetTop
            c2 = c.safeInsetRight; c3 = c.safeInsetBottom
        }
        if (Build.VERSION.SDK_INT >= 30) {
            val caption = insets.getInsets(WindowInsets.Type.captionBar())
            c0 = max(c0, caption.left); c1 = max(c1, caption.top)
            c2 = max(c2, caption.right); c3 = max(c3, caption.bottom)
            if ((context as? Activity)?.isInMultiWindowMode == true) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                c0 = max(c0, bars.left); c1 = max(c1, bars.top)
                c2 = max(c2, bars.right); c3 = max(c3, bars.bottom)
            }
        }
        synchronized(lock) {
            cut[0] = c0; cut[1] = c1; cut[2] = c2; cut[3] = c3
            relayout()
        }
        return super.onApplyWindowInsets(insets)
    }

    private fun relayout() = synchronized(lock) {
        val c = controls
        c.stick = game.scheme == Scheme.STICK
        c.mirror = game.leftHanded
        c.sizeScale = SIZES[game.buttonSize.coerceIn(0, 2)]
        cfg = config()
        if (surfaceW == 0) return@synchronized
        val d = resources.displayMetrics.density
        layout.update(surfaceW, surfaceH, d, cut[0], cut[1], cut[2], cut[3])
        touch.width = surfaceW.toFloat(); touch.density = d
        touch.splitX = (c.leftX + c.rightX) / 2
        touch.scheme = game.scheme; touch.leftHanded = game.leftHanded
        touch.cancel()
        applyInput()
        val rects = exclusionRects(d)
        if (Build.VERSION.SDK_INT >= 29) post { systemGestureExclusionRects = rects }
        post { a11y.notifyContentChanged(resetFocus = false) }
    }

    private fun config() = (if (game.scheme == Scheme.STICK) 1 else 0) + game.buttonSize * 2 + (if (game.leftHanded) 8 else 0)

    /** Control areas at the bottom of each edge (Android caps exclusion at 200dp per edge). */
    private fun exclusionRects(d: Float): List<Rect> {
        val c = controls
        val top = max(0, surfaceH - (200 * d).toInt())
        val pad = (6 * d).toInt()
        val jumpFromEdge = if (c.mirror) 0 else (c.jumpX - c.r).toInt() - pad
        val mvEdge = if (c.stick) (150 * d).toInt() else (if (c.mirror) 0 else (c.rightX + c.r).toInt() + pad)
        val list = ArrayList<Rect>(2)
        val w = surfaceW
        if (c.mirror) {
            list += Rect(if (c.stick) w - mvEdge else (c.leftX - c.r).toInt() - pad, top, w, surfaceH)
            list += Rect(0, top, (c.jumpX + c.r).toInt() + pad, surfaceH)
        } else {
            list += Rect(0, top, mvEdge, surfaceH)
            list += Rect(jumpFromEdge, top, w, surfaceH)
        }
        return list
    }

    private fun scheduleVsync() {
        Choreographer.getInstance().removeFrameCallback(vsync)
        if (running && !appPaused) Choreographer.getInstance().postFrameCallback(vsync)
    }

    private fun start() {
        if (running) return
        running = true
        thread = Thread(::loop, "game").also { it.start() }
        post(::scheduleVsync)
    }

    private fun removeVsync() {
        if (Looper.myLooper() == Looper.getMainLooper()) Choreographer.getInstance().removeFrameCallback(vsync)
        else post { Choreographer.getInstance().removeFrameCallback(vsync) }
    }

    private fun stop() {
        running = false
        frameReady.release()
        removeVsync()
        thread?.join(500)
        thread = null
        listen(false)
    }

    fun onPauseApp() {
        appPaused = true
        removeVsync()
        post { keepScreenOn = false }
        synchronized(lock) {
            screenOn = false
            wantKeepOnState = false
            wantSensorState = false
            game.pause()
            touch.cancel()
            swipeId = -1
            keyLeft = false; keyRight = false; keyJump = false; keyTiltL = false; keyTiltR = false; axisDir = 0; axisLatched = false
            applyInput()
        }
        listen(false)
    }

    fun onResumeApp() {
        appPaused = false
        post(::scheduleVsync)
        frameReady.release()
    }

    /** Main thread only. */
    private fun listen(on: Boolean) {
        val sm = sensors ?: return
        if (on == listening) return
        listening = on
        if (on) {
            lowPass.fill(0f)
            gravitySensor?.let { sm.registerListener(motionListener, it, SensorManager.SENSOR_DELAY_GAME) }
            accelSensor?.let { sm.registerListener(motionListener, it, SensorManager.SENSOR_DELAY_GAME) }
        } else {
            sm.unregisterListener(motionListener)
            sensorTilt = 0f
            shook = false
        }
    }

    /** Before each simulation batch: tilt and shake from keys, the on-screen buttons or the sensor. */
    private fun motionInput(): Boolean {
        val w = game.world
        val level = w?.level
        val active = game.screen == Screen.PLAY && level != null && level.usesMotion
        val c = controls
        if (w !== motionWorld) { motionWorld = w; c.tiltLatch = 0 }
        val useTiltSensor = active && game.tiltSensor && level.usesTilt && hasTiltSensor
        val useShakeSensor = active && game.tiltSensor && level.usesShake && hasShakeSensor
        val sensor = useTiltSensor || useShakeSensor
        val needButtons = active && ((level.usesTilt && !useTiltSensor) || (level.usesShake && !useShakeSensor))
        c.motionButtons = needButtons
        val keys = (if (keyTiltR) 1f else 0f) - (if (keyTiltL) 1f else 0f)
        game.input.tilt = when {
            !active -> 0f
            keys != 0f -> keys
            c.motionButtons && (!useTiltSensor || c.tiltLatch != 0) -> c.tiltLatch.toFloat()
            else -> sensorTilt
        }
        if (shook) { shook = false; if (active) game.input.shake = true }
        return sensor
    }

    /** A tap on the on-screen tilt/shake buttons (or passive HUD indicators); true if consumed. */
    private fun motionTap(lx: Float, ly: Float): Boolean {
        val c = controls
        val level = game.world?.level ?: return false
        if (!level.usesMotion) return false
        fun near(h: Hit) = lx >= h.x - 1 && lx < h.x + h.w + 1 && ly >= h.y - 4 && ly < h.y + h.h + 4
        if (!c.motionButtons) {
            val sx = lx * layout.sc
            val sy = ly * layout.sc
            fun inBtn(bx: Float) = c.r > 0f && abs(sx - bx) <= c.r && abs(sy - c.y) <= c.r
            if (c.stick && c.r > 0f) {
                val bx = (c.leftX + c.rightX) / 2f
                val hh = c.r * 0.6875f + 2f * layout.sc
                val hw = c.stickR + hh
                if (abs(sx - bx) <= hw && abs(sy - c.y) <= hh) return false
            } else if (!c.stick && (inBtn(c.leftX) || inBtn(c.rightX))) return false
            if (inBtn(c.jumpX)) return false
            return (level.usesTilt && (near(layout.tiltVial) || near(layout.tiltL))) ||
                (level.usesShake && near(layout.shakeHit(level.usesTilt)))
        }
        when {
            level.usesTilt && near(layout.tiltL) -> c.tiltLatch = if (c.tiltLatch == -1) 0 else -1
            level.usesTilt && near(layout.tiltVial) -> c.tiltLatch = 0
            level.usesTilt && near(layout.tiltR) -> c.tiltLatch = if (c.tiltLatch == 1) 0 else 1
            level.usesShake && near(layout.shakeHit(level.usesTilt)) -> game.input.shake = true
            else -> return false
        }
        if (game.haptics) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        return true
    }

    private fun syncTitleOnMain() {
        val onTitle = synchronized(lock) {
            val isTitle = game.screen == Screen.TITLE
            if (isTitle != wasOnTitle) { wasOnTitle = isTitle; isTitle } else null
        } ?: return
        if (Looper.myLooper() == Looper.getMainLooper()) onTitleChanged?.invoke(onTitle)
        else post { onTitleChanged?.invoke(synchronized(lock) { game.screen == Screen.TITLE }) }
    }

    fun back(): Boolean {
        val handled = synchronized(lock) {
            val wasPlay = game.screen == Screen.PLAY
            val h = game.back()
            if (wasPlay && game.screen != Screen.PLAY) resetPlayInput()
            h
        }
        syncTitleOnMain()
        return handled
    }

    private fun fireHaptic(h: Haptic) {
        val constant = when (h) {
            Haptic.WIN -> if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
            Haptic.REJECT -> if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
            Haptic.CARD -> HapticFeedbackConstants.CONTEXT_CLICK
            Haptic.TAP -> HapticFeedbackConstants.CLOCK_TICK
        }
        performHapticFeedback(constant)
    }

    private fun loop() {
        val step = 1f / 120f
        var last = System.nanoTime()
        var acc = 0f
        while (running) {
            frameReady.tryAcquire(32L, TimeUnit.MILLISECONDS)
            if (!running) break
            if (appPaused) {
                last = System.nanoTime()
                acc = 0f
                continue
            }
            frameReady.drainPermits()
            val frameStart = System.nanoTime()
            acc += min(0.1f, (frameStart - last) / 1e9f)
            last = frameStart
            var cue: Haptic? = null
            var sensor: Boolean
            var wantKeepOn: Boolean
            var a11yChanged: Boolean
            var a11yReset: Boolean
            var titleChanged = false
            var postKeepOn = false
            var postListen = false
            var hasSurface = false
            synchronized(lock) {
                if (config() != cfg) relayout()
                if (game.inputReset || (lastScreen == Screen.PLAY && game.screen != Screen.PLAY)) {
                    game.inputReset = false; resetPlayInput()
                }
                sensor = motionInput()
                while (acc >= step) {
                    game.update(step)
                    acc -= step
                }
                if (game.inputReset || (lastScreen == Screen.PLAY && game.screen != Screen.PLAY)) {
                    game.inputReset = false; resetPlayInput()
                }
                lastScreen = game.screen
                val isTitle = game.screen == Screen.TITLE
                if (isTitle != wasOnTitle) { wasOnTitle = isTitle; titleChanged = true }
                val poll = a11y.pollChange()
                a11yChanged = poll != 0
                a11yReset = poll == 2
                cue = game.haptic
                game.haptic = null
                wantKeepOn = game.screen == Screen.PLAY || game.screen == Screen.INTRO || game.screen == Screen.END
                val keep = wantKeepOn && !appPaused
                wantKeepOnState = keep
                wantSensorState = sensor && !appPaused
                if (keep != screenOn) { screenOn = keep; postKeepOn = true }
                if (sensor != listening) postListen = true
                hasSurface = surfaceW != 0 && surfaceH != 0
            }
            val h = cue
            if (h != null && game.haptics) post { fireHaptic(h) }
            if (a11yChanged) post { a11y.notifyContentChanged(resetFocus = a11yReset) }
            if (titleChanged) post { onTitleChanged?.invoke(synchronized(lock) { game.screen == Screen.TITLE }) }
            if (postKeepOn) post { keepScreenOn = wantKeepOnState && running && !appPaused }
            if (postListen) post { listen(wantSensorState && running && !appPaused) }
            if (!hasSurface) continue
            val canvas = try { holder.lockHardwareCanvas() } catch (_: Exception) { null }
            if (canvas == null) {
                try { Thread.sleep(16) } catch (_: InterruptedException) {}
                continue
            }
            try {
                synchronized(lock) { renderer.draw(canvas, game, layout) }
            } finally {
                runCatching { holder.unlockCanvasAndPost(canvas) }
            }
        }
    }

    // ---------- touch ----------

    private fun openPrivacy() {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://robinrehbein.github.io/bevel-devil/privacy.html")))
        } catch (_: ActivityNotFoundException) {
            // Devices without a browser can still read the bundled policy.
            android.app.AlertDialog.Builder(context)
                .setTitle("Mephi the Daemon — Privacy / Datenschutz")
                .setMessage(context.assets.open("privacy.txt").bufferedReader().use { it.readText() })
                .setPositiveButton(android.R.string.ok, null).show()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        var openPrivacySheet = false
        synchronized(lock) {
            val i = e.actionIndex
            val id = e.getPointerId(i)
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                    val lx = layout.lx(e.getX(i))
                    val ly = layout.ly(e.getY(i))
                    if (game.screen == Screen.SELECT || game.screen == Screen.ALBUM) {
                        if (swipeId < 0) { swipeId = id; swipeX = lx; swipeY = ly }
                    } else if (game.screen != Screen.PLAY) {
                        val point = (lx - layout.stageX(game.screen)) to (ly - layout.stageY(game.screen))
                        if (game.screen == Screen.SETTINGS && point in Ui.privacy) openPrivacySheet = true
                        else game.tap(point.first, point.second)
                    } else if (!game.fakeShown && layout.pause.let { lx >= it.x - 4 && lx < it.x + it.w + 4 && ly >= it.y - 4 && ly < it.y + it.h + 4 }) {
                        game.tap(Ui.hudPause.x + 1f, Ui.hudPause.y + 1f)
                        if (game.screen != Screen.PLAY) touch.cancel()
                    } else if (!game.fakeShown && !motionTap(lx, ly)) {
                        touch.down(id, e.getX(i), e.getY(i))
                    }
                }
                MotionEvent.ACTION_MOVE -> for (p in 0 until e.pointerCount) touch.move(e.getPointerId(p), e.getX(p))
                MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                    touch.up(id)
                    if (id == swipeId && (game.screen == Screen.SELECT || game.screen == Screen.ALBUM)) {
                        val dx = layout.lx(e.getX(i)) - swipeX
                        val dy = layout.ly(e.getY(i)) - swipeY
                        if (abs(dx) > SWIPE && abs(dx) > abs(dy) * 1.5f) {
                            val dir = if (dx < 0) 1 else -1
                            if (game.screen == Screen.SELECT) game.page(dir) else game.albumPage(dir)
                        } else if (hypot(dx, dy) <= SWIPE) {
                            game.tap(swipeX - layout.stageX(game.screen), swipeY - layout.stageY(game.screen))
                        }
                    }
                    if (id == swipeId) swipeId = -1
                }
                MotionEvent.ACTION_CANCEL -> { touch.cancel(); swipeId = -1 }
            }
            applyInput()
        }
        if (openPrivacySheet) openPrivacy()
        syncTitleOnMain()
        return true
    }

    private fun syncControlVisuals() {
        val c = controls
        c.left = touch.left; c.right = touch.right; c.jump = touch.jump
        c.stickActive = touch.stickActive; c.stickX = touch.stickX; c.stickY = touch.stickY; c.knobX = touch.knobX
    }

    private fun resetPlayInput() {
        touch.cancel()
        keyLeft = false; keyRight = false; keyJump = false; keyTiltL = false; keyTiltR = false
        if (axisDir != 0) axisLatched = true
        syncControlVisuals()
        game.input.left = false; game.input.right = false; game.input.jump = false; game.input.jumpPressed = false; game.input.tilt = 0f; game.input.shake = false
    }

    internal fun consumeInputResetForTest() = synchronized(lock) {
        if (game.inputReset) {
            game.inputReset = false
            resetPlayInput()
        }
    }

    internal fun setMotionButtonsForTest(on: Boolean) = synchronized(lock) { controls.motionButtons = on }
    internal fun tiltLatchForTest(): Int = synchronized(lock) { controls.tiltLatch }
    internal fun motionTapForTest(lx: Float, ly: Float): Boolean = synchronized(lock) { motionTap(lx, ly) }

    private fun confirmFromPause() {
        game.confirm()
        if (game.screen == Screen.PLAY && axisDir != 0) axisLatched = true
    }

    private fun applyInput() {
        if (touch.jumpPressed) {
            touch.jumpPressed = false
            game.input.jumpPressed = true
            if (game.haptics) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        syncControlVisuals()
        val activeAxis = if (axisLatched) 0 else axisDir
        game.input.left = touch.left || keyLeft || activeAxis < 0
        game.input.right = touch.right || keyRight || activeAxis > 0
        game.input.jump = touch.jump || keyJump
    }

    // ---------- keyboard / gamepad ----------

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val handled = key(keyCode, true, event.repeatCount == 0)
        syncTitleOnMain()
        return handled || super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        val handled = key(keyCode, false, false)
        return handled || super.onKeyUp(keyCode, event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        val src = event.source
        val isController = (src and InputDevice.SOURCE_JOYSTICK) != 0 ||
            (src and InputDevice.SOURCE_GAMEPAD) != 0 ||
            (src and InputDevice.SOURCE_DPAD) != 0
        if (!isController || event.action != MotionEvent.ACTION_MOVE) return super.onGenericMotionEvent(event)
        val ax = event.getAxisValue(MotionEvent.AXIS_X)
        val hx = event.getAxisValue(MotionEvent.AXIS_HAT_X)
        val x = if (abs(hx) > abs(ax)) hx else ax
        val dir = if (x < -0.5f) -1 else if (x > 0.5f) 1 else 0
        synchronized(lock) {
            if (dir != axisDir) {
                axisLatched = false
                axisDir = dir
                if (dir != 0) {
                    if (game.screen == Screen.SELECT) game.page(dir)
                    else if (game.screen == Screen.ALBUM) game.albumPage(dir)
                }
                applyInput()
            }
        }
        return true
    }

    private fun key(code: Int, down: Boolean, first: Boolean): Boolean = synchronized(lock) {
        if (down && !first) {
            return@synchronized when (code) {
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A,
                KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D,
                KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_BUTTON_A,
                KeyEvent.KEYCODE_Q, KeyEvent.KEYCODE_BUTTON_L1,
                KeyEvent.KEYCODE_E, KeyEvent.KEYCODE_BUTTON_R1,
                KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_BUTTON_Y,
                KeyEvent.KEYCODE_R, KeyEvent.KEYCODE_BUTTON_X,
                KeyEvent.KEYCODE_P, KeyEvent.KEYCODE_BUTTON_START,
                KeyEvent.KEYCODE_ESCAPE,
                KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_BUTTON_B -> true
                else -> false
            }
        }
        when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> {
                keyLeft = down
                if (down && first) {
                    if (game.screen == Screen.SELECT) game.page(-1)
                    else if (game.screen == Screen.ALBUM) game.albumPage(-1)
                }
            }
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> {
                keyRight = down
                if (down && first) {
                    if (game.screen == Screen.SELECT) game.page(1)
                    else if (game.screen == Screen.ALBUM) game.albumPage(1)
                }
            }
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_BUTTON_A -> {
                if (game.screen == Screen.PLAY) {
                    keyJump = down
                    if (down && first) game.input.jumpPressed = true
                } else {
                    if (!down) keyJump = false
                    if (down && first && (code == KeyEvent.KEYCODE_SPACE || code == KeyEvent.KEYCODE_BUTTON_A)) {
                        if (game.screen == Screen.PAUSE) confirmFromPause() else game.confirm()
                    }
                }
            }
            KeyEvent.KEYCODE_Q, KeyEvent.KEYCODE_BUTTON_L1 -> {
                keyTiltL = down
                if (down && first) if (game.screen == Screen.SELECT) game.selectWorldStep(-1) else game.toggleTickets()
            }
            KeyEvent.KEYCODE_E, KeyEvent.KEYCODE_BUTTON_R1 -> {
                keyTiltR = down
                if (down && first) if (game.screen == Screen.SELECT) game.selectWorldStep(1) else game.toggleTickets()
            }
            KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_BUTTON_Y -> if (down && first) {
                when (game.screen) {
                    Screen.PLAY -> game.input.shake = true
                    Screen.ENDLESS_OVER -> game.share()
                    else -> game.albumKey()
                }
            }
            KeyEvent.KEYCODE_R, KeyEvent.KEYCODE_BUTTON_X -> if (down && first) game.quickRestart()
            KeyEvent.KEYCODE_P, KeyEvent.KEYCODE_BUTTON_START -> if (down && first) {
                if (game.screen == Screen.PLAY) {
                    game.back()
                    if (game.screen != Screen.PLAY) { resetPlayInput(); return@synchronized true }
                } else if (game.screen == Screen.PAUSE) confirmFromPause()
            }
            KeyEvent.KEYCODE_ESCAPE -> if (down && first) {
                if (game.screen == Screen.PAUSE) confirmFromPause()
                else if (game.screen != Screen.TITLE) {
                    val wasPlay = game.screen == Screen.PLAY
                    game.back()
                    if (wasPlay && game.screen != Screen.PLAY) { resetPlayInput(); return@synchronized true }
                }
            }
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_DPAD_CENTER -> if (down && first && game.screen != Screen.PLAY) {
                if (game.screen == Screen.PAUSE) confirmFromPause() else game.confirm()
            }
            KeyEvent.KEYCODE_BUTTON_B -> if (down && first) {
                if (game.screen == Screen.PAUSE) confirmFromPause()
                else if (game.screen != Screen.TITLE) {
                    val wasPlay = game.screen == Screen.PLAY
                    game.back()
                    if (wasPlay && game.screen != Screen.PLAY) { resetPlayInput(); return@synchronized true }
                }
            }
            else -> return false
        }
        applyInput()
        true
    }

    private companion object {
        val SIZES = floatArrayOf(0.8f, 1f, 1.25f)
        /** Logical px a finger must travel sideways to turn a level-select page. */
        const val SWIPE = 24f
    }
}
