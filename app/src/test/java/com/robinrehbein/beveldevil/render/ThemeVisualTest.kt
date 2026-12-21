package com.robinrehbein.beveldevil.render

import android.graphics.Bitmap
import android.graphics.Canvas
import com.robinrehbein.beveldevil.game.Action
import com.robinrehbein.beveldevil.game.Audio
import com.robinrehbein.beveldevil.game.Card
import com.robinrehbein.beveldevil.game.Dir
import com.robinrehbein.beveldevil.game.EndlessRun
import com.robinrehbein.beveldevil.game.Game
import com.robinrehbein.beveldevil.game.Hardware
import com.robinrehbein.beveldevil.game.Intro
import com.robinrehbein.beveldevil.game.Lang
import com.robinrehbein.beveldevil.game.Level
import com.robinrehbein.beveldevil.game.Levels
import com.robinrehbein.beveldevil.game.Monetization
import com.robinrehbein.beveldevil.game.Screen
import com.robinrehbein.beveldevil.game.Sound
import com.robinrehbein.beveldevil.game.T
import com.robinrehbein.beveldevil.game.Trigger
import com.robinrehbein.beveldevil.game.Ui
import com.robinrehbein.beveldevil.game.World
import com.robinrehbein.beveldevil.game.WorldState
import com.robinrehbein.beveldevil.game.Worlds
import com.robinrehbein.beveldevil.game.trap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class ThemeVisualTest {
    @Test
    fun doorStylesAndPalettesAreDistinctPerWorld() {
        assertEquals(DoorStyle.ARCH, Themes.HELL.door)
        assertEquals(DoorStyle.SERVER, Themes.DATA_CENTER.door)
        assertEquals(DoorStyle.USB, Themes.PCB_GREEN.door)
        assertEquals(DoorStyle.USB, Themes.PCB_BLUE.door)
        assertEquals(DoorStyle.KERNEL, Themes.ROOT.door)
        assertEquals(DoorStyle.KERNEL, Themes.ROOT_ZERO.door)

        assertEquals(5, Themes.ROOT.embers.size)
        assertEquals(5, Themes.ROOT_ZERO.embers.size)
        assertEquals(3, Themes.ROOT.cracks.size)
        assertEquals(3, Themes.ROOT_ZERO.cracks.size)

        assertFalse(Themes.ROOT.embers.contentEquals(Themes.HELL.embers))
        assertFalse(Themes.ROOT_ZERO.embers.contentEquals(Themes.HELL.embers))
        assertFalse(Themes.ROOT.embers.contentEquals(Themes.ROOT_ZERO.embers))
        assertFalse(Themes.ROOT.cracks.contentEquals(Themes.HELL.cracks))
        assertFalse(Themes.ROOT_ZERO.cracks.contentEquals(Themes.HELL.cracks))
        assertFalse(Themes.ROOT.cracks.contentEquals(Themes.ROOT_ZERO.cracks))
    }

    @Test
    fun kernelBackdropRendersAtGameplayAndWideSelectWidths() {
        assertEquals(PcbCenter.CPU, Pcb.GREEN.center)
        assertEquals(PcbCenter.FIRMWARE, Pcb.BLUE.center)
        assertEquals(PcbCenter.KERNEL, Pcb.CRIMSON.center)
        assertEquals(PcbCenter.KERNEL, Pcb.RING_ZERO.center)

        for (palette in listOf(Pcb.CRIMSON, Pcb.RING_ZERO)) {
            for (width in listOf(PW + 2 * WorldPainter.PARALLAX, 400)) {
                val bd = Pcb.backdrop(width, PH, palette)
                assertEquals(width, bd.bmp.width)
                assertEquals(PH, bd.bmp.height)
                assertEquals(palette.mask[0], bd.bmp.getPixel(0, 0))
                assertTrue("Expected blinking LEDs on $width wide kernel backdrop", bd.leds.isNotEmpty())
                assertEquals(0, bd.leds.size % 4)
            }
        }
    }

    @Test
    fun worldPainterRendersServerRootAndRingZeroUprightAndHangingDoors() {
        val px = Pixels(RuntimeEnvironment.getApplication())
        val l = Layout().apply { update(2400, 1080, 2.75f) }
        px.resize(l.lw, l.lh)
        val painter = WorldPainter(px)

        val level = Levels.all.first { it.name.toString().isNotEmpty() }
        val w = World(level)
        for (theme in listOf(Themes.DATA_CENTER, Themes.ROOT, Themes.ROOT_ZERO)) {
            w.door.hanging = false
            painter.draw(w, 1.25f, 0.3f, emptyList(), l, theme)
            w.door.hanging = true
            painter.draw(w, 2.5f, 0.6f, emptyList(), l, theme)
        }
    }

    @Test
    fun rendererHandlesThemedTransitionsSelectAndEndingPlaque() {
        val silent = object : Audio { override fun play(sound: Sound) {} }
        val prog = MemoryProgress().apply { introSeen = true; unlocked = Levels.all.size }
        val game = Game(prog, silent)
        val l = Layout().apply { update(2400, 1080, 2.75f) }
        val renderer = Renderer(RuntimeEnvironment.getApplication())
        val canvas = Canvas(Bitmap.createBitmap(2400, 1080, Bitmap.Config.ARGB_8888))

        for (w in Worlds.all) {
            game.showWorldIntro(w.number)
            game.update(1.0f)
            renderer.draw(canvas, game, l)
        }
        for ((worldNo, act) in listOf(2 to 2, 3 to 3, 4 to 2, 4 to 3)) {
            game.showActIntro(Intro.actBeat(worldNo, act)!!, Worlds.get(worldNo).firstLevel + (act - 1) * 16)
            game.update(1.0f)
            renderer.draw(canvas, game, l)
        }
        // Enter Screen.SELECT via back() from ACT_INTRO and verify both 20:9 phone and 4:3 tablet sizes
        game.back()
        assertEquals(Screen.SELECT, game.screen)
        game.update(0.5f)
        renderer.draw(canvas, game, l)

        val tablet = Layout().apply { update(2048, 1536, 2f) }
        val tabletCanvas = Canvas(Bitmap.createBitmap(2048, 1536, Bitmap.Config.ARGB_8888))
        renderer.draw(tabletCanvas, game, tablet)
        for (worldNo in listOf(2, 4)) {
            game.showWorldIntro(worldNo)
            game.update(1.0f)
            renderer.draw(tabletCanvas, game, tablet)
        }

        // DataCenter and World 3 PCB backdrops render cleanly at both gameplay and 4:3 tablet heights
        for ((w, h) in listOf((PW + 2 * WorldPainter.PARALLAX) to PH, 360 to 192)) {
            assertEquals(h, DataCenter.backdrop(w, h).bmp.height)
            assertEquals(h, Pcb.backdrop(w, h, Pcb.GREEN).bmp.height)
            assertEquals(h, Pcb.backdrop(w, h, Pcb.BLUE).bmp.height)
        }

        // UiPainter.floorStrip fills down to the very bottom pixel row on 2400x1080 phones (no 42px swirl gap)
        val px = Pixels(RuntimeEnvironment.getApplication())
        px.resize(l.lw, l.lh)
        val ui = UiPainter(px)
        for (theme in listOf(Themes.HELL, Themes.DATA_CENTER, Themes.ROOT_ZERO)) {
            px.lo.eraseColor(0)
            ui.floorStrip(l, theme)
            val bottomAlpha = px.lo.getPixel(l.lw / 2, l.lh - 1) ushr 24
            assertEquals("floorStrip bottom row must be opaque for ${theme.door}", 255, bottomAlpha)
        }

        game.startLevel(Levels.all.lastIndex)
        val w = game.world!!
        var guard = 0
        while (game.screen != Screen.END && guard++ < 600) {
            if (w.state == WorldState.PLAYING && w.fake == null && !w.panning && !w.door.moving) {
                val d = w.door.box
                w.player.box.x = d.x + d.w / 2 - w.player.box.w / 2
                w.player.box.y = d.y + d.h - w.player.box.h
            }
            game.update(1f / 60f)
        }
        assertEquals(Screen.END, game.screen)
        renderer.draw(canvas, game, l)
        while (game.endAge < Intro.endDuration) game.update(0.5f)
        renderer.draw(canvas, game, l)
    }

    @Test
    fun clockedTraceTelegraphDailyPbAndTitleBackdropSyCache() {
        // 1. HardwarePainter renders distinct pixels for idle vs soon telegraph and live vs warn flicker
        val app = RuntimeEnvironment.getApplication()
        val px = Pixels(app)
        px.resize(PW, PH)
        val hw = HardwarePainter(px)
        val traceLevel = Level(
            T("Trace", "Leitung"),
            T("Z.", "Z."),
            start = listOf(Action.Clock('Z', on = 1.0f, off = 1.0f)),
        ) {
            border()
            floor()
            put(2, 14, 'P')
            put(29, 14, 'D')
            fill(10..15, 12..12, 'Z')
        }
        val w = World(traceLevel)
        val c = w.circuits.getValue('Z')
        fun capture(): IntArray {
            px.lo.eraseColor(0)
            hw.under(w, 0.0f)
            val arr = IntArray(PW * PH)
            px.lo.getPixels(arr, 0, PW, 0, 0, PW, PH)
            return arr
        }
        c.group.visible = false; c.soon = false; c.warn = 0f
        val idle = capture()
        c.group.visible = false; c.soon = true; c.warn = 0f
        val soon = capture()
        assertFalse("clocked trace soon telegraph must differ visually from idle", idle.contentEquals(soon))

        c.group.visible = true; c.soon = false; c.warn = 0f
        val live = capture()
        c.group.visible = true; c.soon = false; c.warn = 0.8f
        px.lo.eraseColor(0)
        // t chosen so floor(0.8 * (4 + 6.4)) = 8 (even); use warn=0.9 -> floor(0.9 * 11.2) = 10; warn=0.75 -> floor(0.75 * 10) = 7 (odd)
        c.warn = 0.75f
        hw.under(w, 0.0f)
        val warn = IntArray(PW * PH).also { px.lo.getPixels(it, 0, PW, 0, 0, PW, PH) }
        assertFalse("clocked trace warn flicker must differ visually from steady live", live.contentEquals(warn))

        // 2. UiPainter.endlessOver shows BEST 0 (not yesterday's 8) on a new day with cleared == 0
        val prevGerman = Lang.german
        Lang.german = false
        try {
        val silent = object : Audio { override fun play(sound: Sound) {} }
        val prog = MemoryProgress().apply {
            unlocked = Levels.all.size
            dailyBestDate = "2020-01-01"
            dailyBestStreak = 8
        }
        val noAds = object : Monetization {
            override val adsRemoved = true
            override val canPurchase = false
            override val privacyOptionsRequired = false
        }
        val g = Game(prog, silent, noAds)
        g.startEndless(seed = 7L, daily = true)
        repeat(EndlessRun.START_LIVES) {
            val world = g.world!!
            world.player.box.y = world.rows + 6f
            var guard = 0
            while (g.world === world && g.screen == Screen.PLAY && guard++ < 240) g.update(1f / 120f)
        }
        assertEquals(Screen.ENDLESS_OVER, g.screen)
        val l = Layout().apply { update(2400, 1080, 2.75f) }
        px.resize(l.lw, l.lh)
        px.texts.clear()
        val ui = UiPainter(px)
        ui.endlessOver(g, l)
        val renderedTexts = px.texts.map { it.s }
        assertTrue("expected BEST 0 on new-day Floor 1 loss, got $renderedTexts", renderedTexts.any { it.contains("BEST 0") })
        assertFalse("must not show stale daily PB 8, got $renderedTexts", renderedTexts.any { it.contains("BEST 8") })

        // 3. UiPainter.title rebuilds its backdrop when l.sy changes at identical (lw, lh)
        val lA = Layout().apply { update(2400, 1080, 2.75f) }
        val lB = Layout().apply { update(2400, 1080, 2.75f, cutT = 120) }
        assertEquals(lA.lw, lB.lw)
        assertEquals(lA.lh, lB.lh)
        px.resize(lA.lw, lA.lh)
        val titleGame = Game(MemoryProgress().apply { introSeen = true }, silent)
        val uiTitle = UiPainter(px)
        uiTitle.title(titleGame, lA)
        val field = UiPainter::class.java.getDeclaredField("backdrop").apply { isAccessible = true }
        val bdA = field.get(uiTitle)
        val bdSyField = UiPainter::class.java.getDeclaredField("backdropSy").apply { isAccessible = true }
        val syA = bdSyField.getInt(uiTitle)
        // Only assert rebuild if cutT actually shifted l.sy on this geometry; otherwise construct via cutB/manual check
        if (lB.sy != lA.sy) {
            uiTitle.title(titleGame, lB)
            assertFalse("backdrop must rebuild when l.sy changes", field.get(uiTitle) === bdA)
        } else {
            bdSyField.setInt(uiTitle, syA - 10)
            uiTitle.title(titleGame, lA)
            assertFalse("backdrop must rebuild when cached backdropSy differs from l.sy", field.get(uiTitle) === bdA)
        }
        } finally {
            Lang.german = prevGerman
        }
    }

    @Test
    fun uniqueLevelNamesLocalizedGhostTagAndCompactHintBubbles() {
        // 1. All 192 campaign levels have unique EN and DE names
        val enNames = Levels.all.map { it.name.en }
        val deNames = Levels.all.map { it.name.de }
        assertEquals("duplicate EN level names: ${enNames.groupingBy { it }.eachCount().filter { it.value > 1 }}", enNames.size, enNames.toSet().size)
        assertEquals("duplicate DE level names: ${deNames.groupingBy { it }.eachCount().filter { it.value > 1 }}", deNames.size, deNames.toSet().size)

        val app = RuntimeEnvironment.getApplication()
        val px = Pixels(app)
        val silent = object : Audio { override fun play(sound: Sound) {} }
        val prevGerman = Lang.german
        try {
            // 2. TwistPainter.ghost draws localized STRG+Z in German upright, omits tag when flipped
            Lang.german = true
            val ghostLevel = Level(
                T("G", "G"),
                T(".", "."),
                traps = listOf(trap(Trigger.After(0f), Action.Ghost()), trap(Trigger.After(0.2f), Action.Flip(10f))),
            ) {
                border(); floor(); put(2, 14, 'P'); put(29, 14, 'D')
            }
            val g = Game(MemoryProgress().apply { introSeen = true }, silent)
            g.startCustom(ghostLevel)
            val w = g.world!!
            val ghostField = World::class.java.getDeclaredField("ghost").apply { isAccessible = true }
            g.update(0.1f)
            ghostField.set(w, w.player.box)
            val lOverlay = Layout().apply { update(1920, 1080, 2.75f) }
            px.resize(lOverlay.lw, lOverlay.lh)
            val ui = UiPainter(px)
            val tw = TwistPainter(px, ui)
            px.texts.clear()
            tw.inWorld(g, lOverlay, Themes.HELL)
            assertTrue("expected localized STRG+Z tag, got ${px.texts.map { it.s }}", px.texts.any { it.s == "STRG+Z" })

            repeat(30) { g.update(1f / 60f) }
            ghostField.set(w, w.player.box)
            assertTrue("expected playfield to be flipping/flipped, viewTurn=${w.viewTurn()}", w.viewTurn() > 0f)
            px.texts.clear()
            tw.inWorld(g, lOverlay, Themes.HELL)
            assertFalse("ghost tag must be hidden while playfield is flipped", px.texts.any { it.s == "STRG+Z" })

            // 3. Adaptive hint bubbles stay compact in 1920x1080 OVERLAY and within slot height in 2240x1080 SIDE
            val lSide = Layout().apply { update(2240, 1080, 2.75f) }
            val bubbleMethod = UiPainter::class.java.getDeclaredMethod("bubble", String::class.java, Float::class.java, Float::class.java, Float::class.java, Float::class.java, Boolean::class.java).apply { isAccessible = true }
            val belowMethod = UiPainter::class.java.getDeclaredMethod("bubbleBelow", String::class.java, Float::class.java, Float::class.java, com.robinrehbein.beveldevil.game.Hit::class.java).apply { isAccessible = true }
            val longestHints = Levels.all.flatMap { it.rounds }.mapNotNull { it.hint }.flatMap { listOf(it.en, it.de) }.sortedByDescending { it.length }.take(6)
            for (hint in longestHints) {
                px.resize(lOverlay.lw, lOverlay.lh)
                px.lo.eraseColor(0)
                bubbleMethod.invoke(ui, hint, 99f, lOverlay.bubble.x.toFloat(), lOverlay.bubble.y.toFloat(), lOverlay.bubble.w.toFloat(), false)
                var maxY = 0
                for (y in 0 until lOverlay.lh) {
                    var any = false
                    for (x in 0 until lOverlay.lw) if ((px.lo.getPixel(x, y) ushr 24) > 0) { any = true; break }
                    if (any) maxY = y
                }
                val height = maxY - lOverlay.bubble.y + 1
                assertTrue("OVERLAY hint bubble too tall ($height px) for: $hint", height <= 44)

                px.resize(lSide.lw, lSide.lh)
                px.lo.eraseColor(0)
                belowMethod.invoke(ui, hint, 99f, lSide.frame.x + lSide.frame.w / 2f, lSide.bubble)
                var sideMaxY = lSide.bubble.y
                for (y in lSide.bubble.y until lSide.lh) {
                    var any = false
                    for (x in lSide.bubble.x until minOf(lSide.lw, lSide.bubble.x + lSide.bubble.w)) {
                        if ((px.lo.getPixel(x, y) ushr 24) > 0) { any = true; break }
                    }
                    if (any) sideMaxY = y
                }
                val sideHeight = sideMaxY - lSide.bubble.y + 1
                assertTrue("SIDE hint bubble ($sideHeight px) overflowed slot (${lSide.bubble.h} px) for: $hint", sideHeight <= lSide.bubble.h + 4)
            }
        } finally {
            Lang.german = prevGerman
        }
    }

    @Test
    fun livingTitleBevelReactiveExpressionsAndPitEdgeDeathFxRenderCleanly() {
        val app = RuntimeEnvironment.getApplication()
        val px = Pixels(app)
        val silent = object : Audio { override fun play(sound: Sound) {} }
        val l = Layout().apply { update(2400, 1080, 2.75f) }
        px.resize(l.lw, l.lh)
        val ui = UiPainter(px)
        val titleGame = Game(MemoryProgress().apply { introSeen = true }, silent)
        // Step through patrol turnaround, leftward patrol, and mid-hop phases
        for (dt in floatArrayOf(0f, 2.8f, 5.0f, 7.2f, 10.5f, 13.0f)) {
            if (dt > 0f) titleGame.update(dt)
            ui.title(titleGame, l)
        }

        // Reactive Bevel on hot plate, inside blowing fan, and during pit-edge deathFx
        val reactiveLevel = Level(
            T("React", "Reakt"),
            T(".", "."),
            start = listOf(
                Action.Heat('h', rise = 0.5f),
                Action.Fan('f', at = 15 to 14, dir = Dir.UP, reach = 8, speed = 7f, width = 2),
            ),
        ) {
            border(); floor()
            fill(4..7, 15..15, 'h')
            put(5, 14, 'P'); put(29, 14, 'D')
        }
        val w = World(reactiveLevel)
        val wp = WorldPainter(px)
        w.heaters.getValue('h').apply { standing = true; heat = Hardware.HOT + 0.1f }
        wp.draw(w, 0.5f, 0.2f, emptyList(), l, Themes.PCB_GREEN)

        w.player.box.x = 15.5f
        w.player.box.y = 10f
        w.player.grounded = false
        w.fans[0].wind = 7f
        wp.draw(w, 0.6f, 0.2f, emptyList(), l, Themes.PCB_GREEN)

        // Pit-edge death flash (a=0.02s) and ring (a=0.12s) must render inside playfield
        World::class.java.getDeclaredField("state").apply { isAccessible = true }.set(w, WorldState.DEAD)
        World::class.java.getDeclaredField("stateTime").apply { isAccessible = true }.setFloat(w, 1.0f)
        w.player.box.y = w.rows + 6f
        px.lo.eraseColor(0)
        wp.draw(w, 1.02f, 0f, emptyList(), l, Themes.HELL)
        assertEquals("pit-edge death flash must draw white pixels at room bottom", 0xFFFFFFFF.toInt(), px.lo.getPixel(l.fx + (w.player.box.cx * TS).toInt(), l.fy + PH - 3))
        px.lo.eraseColor(0)
        wp.draw(w, 1.12f, 0f, emptyList(), l, Themes.HELL)

        // Pick an ember present at base count (heat=0), then confirm it moved strictly upward even when heat jumps/changes
        px.resize(256, 144)
        px.lo.eraseColor(0)
        Fx.embers(px, 256, 144, 120f, 0.0f)
        val probe = (0 until 256).firstNotNullOf { x ->
            val y = (40..100).firstOrNull { py -> px.lo.getPixel(x, py) != 0 && px.lo.getPixel(x, py - 1) == 0 && px.lo.getPixel(x, py - 2) == 0 }
            y?.let { x to it }
        }
        px.lo.eraseColor(0)
        Fx.embers(px, 256, 144, 120.25f, 1.0f)
        val (px0, py0) = probe
        val movedUp = ((py0 - 12)..(py0 - 1)).any { ny -> ((px0 - 3)..(px0 + 3)).any { nx -> nx in 0 until 256 && ny in 0 until 144 && px.lo.getPixel(nx, ny) != 0 } }
        assertTrue("ember at ($px0,$py0) must move upward across heat change", movedUp)

        val decoy = Icons.card(Card.DECOY)
        val red = 0xFFE2344E.toInt()
        assertEquals(red, decoy.getPixel(8, 6))
        assertEquals(red, decoy.getPixel(4, 10))
        assertEquals(red, decoy.getPixel(2, 12))
        val ink = 0xFF2A0710.toInt()
        assertTrue("DEVIL_SAW must carry dark outline contrast", (0..15).any { x -> (0..15).any { y -> Icons.card(Card.DEVIL_SAW).getPixel(x, y) == ink } })
        assertTrue("SPIKE_SEED must carry dark outline contrast", (0..15).any { x -> (0..15).any { y -> Icons.card(Card.SPIKE_SEED).getPixel(x, y) == ink } })

        // size=1 dust particle preserves cyan color instead of BONE_LO
        px.resize(PW, PH)
        px.lo.eraseColor(0)
        val drawParticles = WorldPainter::class.java.getDeclaredMethod("drawParticles", List::class.java).apply { isAccessible = true }
        val cyan = 0xFF68E8FF.toInt()
        drawParticles.invoke(wp, listOf(com.robinrehbein.beveldevil.game.Particle(4f, 4f, 0f, 0f, 0.3f, cyan, size = 1, dust = true)))
        assertEquals("warp/flip dust particle must preserve cyan color", cyan, px.lo.getPixel(32, 32))

        // pw=5 stretched player preserves 1 px mint bridge between separated eyes
        World::class.java.getDeclaredField("state").apply { isAccessible = true }.set(w, WorldState.PLAYING)
        World::class.java.getDeclaredField("spawnTime").apply { isAccessible = true }.setFloat(w, -1f)
        w.player.box.x = 6f; w.player.box.y = 10f; w.player.squash = 1.3f; w.player.grounded = false
        px.lo.eraseColor(0)
        val drawPlayer = WorldPainter::class.java.getDeclaredMethod("drawPlayer", World::class.java).apply { isAccessible = true }
        drawPlayer.invoke(wp, w)
        val ex = Math.round(w.player.box.cx * TS - 5 / 2f)
        val ey = Math.round(w.player.box.b * TS) - Math.round(7f * 1.3f) + 2
        val bridge = px.lo.getPixel(ex + 2, ey)
        assertTrue("pw=5 stretched eyes must stay separated by mint bridge, got 0x${Integer.toHexString(bridge)} at (${ex + 2}, $ey)", bridge == MINT || bridge == MINT_HI)
    }

    @Test
    fun pausedShakeIsZeroAndPlayfieldBannersFollowHudModeTop() {
        val app = RuntimeEnvironment.getApplication()
        val px = Pixels(app)
        val silent = object : Audio { override fun play(sound: Sound) {} }
        val lTop = Layout().apply { update(1200, 900, 2.0f) }
        assertTrue("expected HudMode.TOP to have sy != fy (sy=${lTop.sy}, fy=${lTop.fy})", lTop.sy != lTop.fy)
        px.resize(lTop.lw, lTop.lh)

        // 1. Renderer suppresses shake translation when game.isPaused even with game.shake = 1f
        val g = Game(MemoryProgress().apply { introSeen = true }, silent)
        g.startLevel(0)
        g.pause()
        Game::class.java.getDeclaredField("shake").apply { isAccessible = true }.setFloat(g, 1f)
        assertTrue(g.isPaused)
        val r = Renderer(app)
        var maxTranslate = 0f
        val canvas = object : android.graphics.Canvas(android.graphics.Bitmap.createBitmap(1200, 900, android.graphics.Bitmap.Config.ARGB_8888)) {
            override fun translate(dx: Float, dy: Float) {
                if (dx != 0f || dy != 0f) maxTranslate = maxOf(maxTranslate, kotlin.math.abs(dx), kotlin.math.abs(dy))
                super.translate(dx, dy)
            }
        }
        r.draw(canvas, g, lTop)
        assertEquals("paused screen must not vibrate from frozen shake", 0f, maxTranslate, 0f)

        // 2. rematchBanner draws strictly inside [l.fy, l.fy + PH] on HudMode.TOP
        val ui = UiPainter(px)
        px.lo.eraseColor(0)
        val rematchMethod = UiPainter::class.java.getDeclaredMethod("rematchBanner", Game::class.java, Layout::class.java).apply { isAccessible = true }
        rematchMethod.invoke(ui, g, lTop)
        var minY = lTop.lh
        var maxY = -1
        for (y in 0 until lTop.lh) {
            for (x in 0 until lTop.lw) {
                if ((px.lo.getPixel(x, y) ushr 24) > 0) {
                    minY = minOf(minY, y)
                    maxY = maxOf(maxY, y)
                    break
                }
            }
        }
        assertTrue("rematchBanner should draw inside playfield [${lTop.fy}..${lTop.fy + PH}], got [$minY..$maxY]", minY >= lTop.fy && maxY <= lTop.fy + PH)
    }
}
