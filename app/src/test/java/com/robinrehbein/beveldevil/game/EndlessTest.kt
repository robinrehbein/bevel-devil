package com.robinrehbein.beveldevil.game

import com.robinrehbein.beveldevil.render.Layout
import com.robinrehbein.beveldevil.render.TS
import java.time.LocalDate
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EndlessTest {
    private fun TemplateResult.toSolution(): Solution = {
        for (step in steps) {
            when (step) {
                is TemplateStep.RightTo -> rightTo(step.x)
                is TemplateStep.LeftTo -> leftTo(step.x)
                is TemplateStep.HopR -> hopR(step.x, step.hold)
                is TemplateStep.HopL -> hopL(step.x, step.hold)
                is TemplateStep.Right -> right(step.seconds)
                is TemplateStep.Left -> left(step.seconds)
                is TemplateStep.Wait -> wait(step.seconds)
                is TemplateStep.WaitGroupLanded -> waitFor { w ->
                    w.group(step.group).let { it.mode == GroupMode.IDLE && it.oy > step.minOy }
                }
                is TemplateStep.WaitGroupRetracted -> {
                    waitFor { w -> w.group(step.group).oy > step.peakOy }
                    waitFor { w -> w.group(step.group).oy < 0.5f }
                }
                is TemplateStep.WaitLaserClear -> {
                    wait(0.05f)
                    waitFor(cond = World2Rooms.clear(step.id))
                }
                is TemplateStep.WaitCyBelow -> waitFor { it.player.box.cy < step.y }
                is TemplateStep.RightUntilCyBelow -> rightUntil { it.player.box.cy < step.y }
                is TemplateStep.RightUntilGroundedBottom -> rightUntil {
                    it.player.grounded && it.player.box.b > step.minBottom
                }
                is TemplateStep.LeftUntilGroundedBottom -> leftUntil {
                    it.player.grounded && it.player.box.b > step.minBottom
                }
                is TemplateStep.WaitUntilSawAway -> waitFor { w ->
                    w.saws.none { it.path != null && it.y >= 4.5f }
                }
                is TemplateStep.WaitPowered -> waitPowered(step.id)
                is TemplateStep.WaitSawAbove -> waitFor { w -> w.saws.isNotEmpty() && w.saws.all { it.y <= step.maxY } }
                is TemplateStep.WaitCooled -> waitCooled(step.group)
            }
        }
    }

    /** Exact replica of LayoutTest's touch-button overlap check. */
    private fun coveredByTouchControls(l: Layout, col: Int, row: Int, tall: Float): Boolean {
        val c = l.controls
        val pad = 3f * l.sc
        val xs = if (c.stick) listOf(c.jumpX) else listOf(c.leftX, c.rightX, c.jumpX)
        val x0 = (l.fx + col * TS) * l.sc.toFloat()
        val x1 = x0 + TS * l.sc
        val y1 = (l.fy + (row + 1) * TS) * l.sc.toFloat()
        val y0 = y1 - tall * TS * l.sc
        return xs.any { x0 < it + c.r + pad && x1 > it - c.r - pad && y0 < c.y + c.r + pad && y1 > c.y - c.r - pad }
    }

    private fun assertSpawnAndDoorClearOfControls(level: Level, label: String) {
        val spots = ArrayList<Triple<String, Int, Int>>()
        for (y in 0 until level.rows) for (x in 0 until level.cols) when (level.map.grid[y][x]) {
            'P' -> spots += Triple("spawn", x, y)
            'D' -> spots += Triple("door", x, y)
        }
        val actions = level.traps.flatMap { it.actions }.flatMap { it.flat() }
        actions.filterIsInstance<Action.DoorTo>().filter { it.row <= 14 }.forEach {
            spots += Triple("doorTo", it.col, it.row)
        }
        assertTrue("$label must have spawn and door", spots.any { it.first == "spawn" } && spots.any { it.first == "door" })
        for ((w, h) in listOf(1920 to 1080, 2400 to 1080, 2340 to 1080, 2560 to 1080)) {
            for (mirror in listOf(false, true)) {
                val l = Layout()
                l.controls.mirror = mirror
                l.update(w, h, 2.75f)
                for ((what, cx, cy) in spots) {
                    assertTrue("$label $what ($cx,$cy) must have row <= 14", cy <= 14)
                    assertFalse(
                        "$label $what ($cx,$cy) under controls at ${w}x$h mirror=$mirror",
                        coveredByTouchControls(l, Math.floorMod(cx, ROOM_COLS), cy, if (what == "spawn") 1f else 1.6f),
                    )
                }
            }
        }
    }

    @Test
    fun endlessRunIsDeterministicAndRespectsPoolRules() {
        val a = EndlessRun(seed = 123456L, isDaily = false, allowMotion = false)
        val b = EndlessRun(seed = 123456L, isDaily = false, allowMotion = false)
        val c = EndlessRun(seed = 987654L, isDaily = false, allowMotion = false)

        val seenFloorsA = ArrayList<String>()
        var sawDifference = false
        for (floor in 1..20) {
            assertEquals(floor, a.current.floor)
            assertEquals(a.current.floor, b.current.floor)
            assertEquals(a.current.worldNumber, b.current.worldNumber)
            assertEquals(a.current.localLevel, b.current.localLevel)
            assertEquals(a.current.mutator, b.current.mutator)
            assertEquals(a.current.isTemplate, b.current.isTemplate)
            assertEquals(a.current.level.name.en, b.current.level.name.en)
            assertEquals(a.current.level.map.ascii(), b.current.level.map.ascii())
            assertEquals(1, a.current.level.rooms)
            assertFalse("motion disallowed when allowMotion=false", a.current.level.usesMotion)
            val hasPauseTrap = (a.current.level.start + a.current.level.traps.flatMap { it.actions })
                .flatMap { it.flat() }.any { it is Action.PauseTrap }
            assertFalse("no PauseTrap in Endless", hasPauseTrap)
            if (floor <= 3) assertEquals(EndlessMutator.NONE, a.current.mutator)
            if (a.current.level.name.en != c.current.level.name.en || a.current.mutator != c.current.mutator) {
                sawDifference = true
            }
            if (!a.current.isTemplate) {
                seenFloorsA += "${a.current.worldNumber}-${a.current.localLevel}-${a.current.level.intro.en}"
            }
            a.onClear()
            b.onClear()
            c.onClear()
        }
        assertTrue("different seeds must diverge", sawDifference)
        // Anti-repeat window >= 12 among campaign levels
        for (i in seenFloorsA.indices) {
            for (j in (i + 1) until minOf(i + 12, seenFloorsA.size)) {
                assertNotEquals("campaign level repeated within 12 floors at $i and $j", seenFloorsA[i], seenFloorsA[j])
            }
        }
    }

    @Test
    fun dailySeedAndDateKeyAreStable() {
        val d1 = LocalDate.of(2026, 12, 7)
        val d2 = LocalDate.of(2026, 12, 8)
        assertEquals(EndlessRun.dailySeed(d1), EndlessRun.dailySeed(d1))
        assertNotEquals(EndlessRun.dailySeed(d1), EndlessRun.dailySeed(d2))
        assertEquals("2026-12-07", EndlessRun.dailyDateKey(d1))
        assertEquals("2026-12-08", EndlessRun.dailyDateKey(d2))

        val r1 = EndlessRun(EndlessRun.dailySeed(d1), isDaily = true)
        val r2 = EndlessRun(EndlessRun.dailySeed(d1), isDaily = true)
        for (i in 1..10) {
            assertEquals(r1.current.level.map.ascii(), r2.current.level.map.ascii())
            assertEquals(r1.current.mutator, r2.current.mutator)
            r1.onClear()
            r2.onClear()
        }
    }

    @Test
    fun livesBonusAndContinueWork() {
        val run = EndlessRun(seed = 42L)
        assertEquals(EndlessRun.START_LIVES, run.lives)
        assertFalse(run.dead)

        // Lose 2 lives -> 3 left
        assertTrue(run.onDeath())
        assertTrue(run.onDeath())
        assertEquals(3, run.lives)

        // Clear 4 times -> no bonus yet; 5th clear -> +1 life (4)
        repeat(4) { assertFalse(run.onClear()) }
        assertEquals(3, run.lives)
        assertTrue(run.onClear())
        assertEquals(4, run.lives)
        assertEquals(5, run.cleared)

        // Cannot exceed MAX_LIVES
        repeat(5) { run.onClear() }
        assertEquals(EndlessRun.MAX_LIVES, run.lives)
        assertFalse(run.onClear())

        // Lose all lives -> dead
        repeat(EndlessRun.MAX_LIVES - 1) { assertTrue(run.onDeath()) }
        assertFalse(run.onDeath())
        assertTrue(run.dead)
        assertEquals(0, run.lives)

        // Continue works once
        assertTrue(run.applyContinue())
        assertTrue(run.continued)
        assertFalse(run.dead)
        assertEquals(1, run.lives)

        // Cannot continue twice
        assertFalse(run.onDeath())
        assertTrue(run.dead)
        assertFalse(run.applyContinue())
    }

    @Test
    fun mirroredRepresentativeLevelsFromAllWorldsWin() {
        // W1-3 (DoorTo, Move, Fall)
        Bot(World1.levels[2].mirrored(), 0).apply {
            hopL(32f - 21.2f).leftTo(32f - 26.5f).rightTo(32f - 24.3f).rightJump(0.35f).landRight()
                .leftTo(32f - 21.3f).leftJump(0.35f).landLeft()
                .leftTo(32f - 25.6f).leftJump(0.35f).landLeft().rightTo(32f - 23f).left(4f)
        }.expect(WorldState.WON)

        // W1-11 (PathSaw, Fall)
        Bot(World1.levels[10].mirrored(), 0).apply {
            rightTo(32f - 12.6f).rightJump(0.5f).landRight().right(1.0f).landRight().leftTo(32f - 2.3f)
                .waitFor { w ->
                    w.saws.any { s -> s.path != null && s.y in 15.6f..16.4f }
                }
                .leftJump(0.3f).landLeft().leftTo(32f - 8.4f).leftJump(0.45f).landLeft()
                .leftTo(32f - 13.6f).leftJump(0.5f).landLeft().left(1.5f)
        }.expect(WorldState.WON)

        // W2-2 (Portal, Reroute, Power, Show)
        Bot(World2.levels[1].mirrored(), 0).apply {
            hopL(32f - 15.0f, 0.5f).hopL(32f - 21.9f).leftJump(0.4f).landLeft()
                .leftUntil { it.player.box.cy < 11.5f }.rightUntil { it.player.box.cx > 32f - 20.4f }
                .waitFor { w -> w.links.first { it.id == 'g' }.on }.rightUntil { it.player.box.cx > 32f - 5f }
                .leftJump(0.4f).landLeft().leftJump(0.4f).landLeft().leftJump(0.4f).landLeft().leftJump(0.4f).landLeft().left(1f)
        }.expect(WorldState.WON)

        // W2-3 (DoorTo trail, Saw)
        Bot(World2.levels[2].mirrored(), 0).apply {
            hopL(32f - 7.2f).hopL(32f - 12.8f).hopL(32f - 17.2f).leftUntil { it.player.box.cy > 12.5f }
                .rightUntil { World2Rooms.sawAhead(it, 4.4f) }
                .rightJump(0.35f).landRight().right(3f)
        }.expect(WorldState.WON)

        // W2-17 (Belt, Touch, Fall)
        Bot(World2.levels[16].mirrored(), 0).apply {
            leftJump(0.35f).landLeft().leftJump(0.35f).landLeft()
                .leftUntil { it.group('c').mode == GroupMode.FALL }
                .waitFor { it.group('c').let { g -> g.mode == GroupMode.IDLE && g.oy > 1f } }
                .leftJump(0.35f).landLeft().leftTo(32f - 17.4f).leftJump(0.4f).landLeft()
                .wait(0.12f).rightJump(0.4f).landRight().hopR(32f - 15.2f)
                .rightTo(32f - 8.2f).waitFor { it.group('k').let { g -> g.mode == GroupMode.IDLE && g.oy > 1f } }
                .hopR(32f - 7.8f).rightTo(32f - 2.6f).waitFor { it.player.grounded && it.player.box.b > 13.9f }
                .leftJump(0.35f).landLeft().leftTo(32f - 23.5f).leftJump(0.35f).landLeft().left(1.5f)
        }.expect(WorldState.WON)

        // W2-18 (Laser, Pad, Power, Move)
        Bot(World2.levels[17].mirrored(), 0).apply {
            hopL(32f - 15.6f).leftTo(32f - 21.3f).wait(0.05f).waitFor(cond = World2Rooms.clear('G'))
                .leftTo(32f - 23.1f).leftJump(0.24f).landLeft().rightTo(32f - 26.3f)
                .rightTo(32f - 17.0f).rightJump(0.24f).landRight().rightTo(32f - 13.6f).rightJump(0.24f).landRight()
                .rightTo(32f - 9.6f).rightJump(0.24f).landRight().rightTo(32f - 5.6f).rightJump(0.24f)
                .landRight().wait(0.3f).leftJump(0.45f).landLeft().left(1f)
        }.expect(WorldState.WON)

        // W3-1 (Circuit, Pad)
        Bot(World3.levels[0].mirrored(), 0).apply {
            rightTo(32f - 23.8f).rightJump(0.4f).landRight().rightUntil { it.player.box.b > 8f }.landRight()
                .leftTo(32f - 25.0f).leftJump(0.55f).landLeft()
                .rightTo(32f - 27.7f).rightJump(0.55f).landRight().rightTo(32f - 19.3f).right(0.5f)
        }.expect(WorldState.WON)

        // W3-17 (Heat, Heatsink)
        Bot(World3.levels[16].mirrored(), 0).apply {
            leftTo(32f - 6.3f).waitCooled('g').leftTo(32f - 24.8f).landLeft()
                .rightTo(32f - 19.9f).rightTo(32f - 17.8f).rightJump(0.55f).landRight().rightTo(32f - 12.4f).right(0.5f)
        }.expect(WorldState.WON)

        // W3-33 (Fan)
        Bot(World3.levels[32].mirrored(), 0).apply {
            leftTo(32f - 6.6f).leftUntil { it.player.grounded && it.player.box.cx < 32f - 12.3f }
                .leftTo(32f - 15.3f).leftJump(0.5f).landLeft()
                .leftTo(32f - 24.6f).leftUntil { it.fans[1].wind < 1f }.rightUntil { it.player.grounded }
                .waitFor { it.fans[1].wind > 8.5f }.leftUntil { it.player.box.cx < 32f - 29.3f }
        }.expect(WorldState.WON)

        // W4-1 (sudo: Fall, Headbutt)
        Bot(World4.levels[0].mirrored(), 0).apply {
            hopL(32f - 9.2f, 0.35f).landLeft().leftTo(32f - 13.5f)
                .waitFor(2f) { it.group('h').oy > 4.5f && it.group('h').mode == GroupMode.IDLE }
                .hopL(32f - 14.8f, 0.42f).landLeft().hopL(32f - 21.0f, 0.36f).left(2f)
        }.expect(WorldState.WON)

        // W4-33 (Ring Zero: Fan Dir.LEFT->Dir.RIGHT, Laser, Fall)
        Bot(World4.levels[32].mirrored(), 0).apply {
            hopL(32f - 10.3f, 0.44f).landLeft().leftTo(32f - 15.6f)
                .waitFor(3f) { it.beams.any { f -> f.lit } }
                .waitFor(3f) { it.beams.none { f -> f.lit } }.left(3.5f)
        }.expect(WorldState.WON)

        // W4-37 (Ceiling Door: preserves DoorTo.hanging across mirror)
        val m37 = World4.levels[36].mirrored()
        assertTrue((m37.start.single() as Action.DoorTo).hanging)
        Bot(m37, 0).apply {
            leftTo(32f - 6.5f).waitFor(2f) { it.player.grounded }.hopL(32f - 12.2f, 0.40f).landLeft()
                .hopL(32f - 18.2f, 0.40f).left(3.5f)
        }.expect(WorldState.WON)

        // FrameCrack + Chase + Blink + Tilt sanity via mirrored Demo & synthetic FrameCrack
        Bot(Demo.blink.mirrored(), 0).apply {
            leftTo(32f - 10.2f).waitFor { !it.group('a').visible }.waitFor { it.group('a').visible }.leftTo(32f - 29f)
        }.expect(WorldState.WON)

        val crackLevel = Level(
            name = T("Crack", "Riss"),
            intro = T("Test", "Test"),
            traps = listOf(trap(Trigger.PastX(5f), Action.FrameCrack(10, 0, 12, 0, warn = 0.4f))),
        ) {
            border(); floor()
            put(2, 14, 'P'); put(29, 14, 'D')
        }.mirrored()
        val crackAction = crackLevel.traps.single().actions.single() as Action.FrameCrack
        assertEquals(32 - 1 - 12, crackAction.x0)
        assertEquals(32 - 1 - 10, crackAction.x1)
        assertTrue(crackLevel.traps.single().trigger is Trigger.BeforeX)
    }

    @Test
    fun tempoScaledModifiesCyclesSpeedsDelaysAndHeatSafely() {
        val level = Level(
            name = T("Timing", "Takt"),
            intro = T("Fast", "Schnell"),
            start = listOf(
                Action.Blink('a', on = 1.6f, off = 1.2f, phase = 0.4f),
                Action.Clock('b', on = 2.0f, off = 1.0f, phase = 0.2f),
                Action.Laser('L', 10 to 1, 10 to 14, on = 1.0f, off = 1.6f, delay = 0.8f),
                Action.Heat('h', rise = 1.6f, cool = 1.6f),
            ),
            traps = listOf(
                trap(Trigger.After(1.0f), Action.Move('a', 4f, 0f, speed = 5f), delay = 0.8f),
            ),
        ) {
            border(); floor()
            fill(5..8, 15..15, 'a')
            fill(12..14, 15..15, 'b')
            fill(16..18, 15..15, 'h')
            put(2, 14, 'P'); put(29, 14, 'D')
        }
        val scaled = level.tempoScaled(2.0f)
        val blink = scaled.start[0] as Action.Blink
        val clock = scaled.start[1] as Action.Clock
        val laser = scaled.start[2] as Action.Laser
        val heat = scaled.start[3] as Action.Heat
        val trap = scaled.traps[0]
        val move = trap.actions[0] as Action.Move

        assertEquals(0.8f, blink.on, 1e-4f)
        assertEquals(0.6f, blink.off, 1e-4f)
        assertEquals(1.0f, clock.on, 1e-4f)
        assertEquals(0.5f, clock.off, 1e-4f)
        assertEquals(0.5f, laser.on, 1e-4f)
        assertEquals(0.8f, laser.off, 1e-4f)
        assertEquals(0.4f, laser.delay, 1e-4f)
        assertEquals(0.8f, heat.rise, 1e-4f)
        assertEquals(0.4f, trap.delay, 1e-4f)
        assertEquals(0.5f, (trap.trigger as Trigger.After).seconds, 1e-4f)
        assertEquals(10f, move.speed, 1e-4f)
    }

    @Test
    fun allTemplatesPassAcrossSeeds() {
        val templates = EndlessTemplates.all
        assertTrue("need >= 14 templates", templates.size >= 14)
        val seedsPerTemplate = 40 // 14 * 40 = 560 total runs

        val failures = ArrayList<String>()
        templates.forEachIndexed { tIdx, gen ->
            for (s in 0 until seedsPerTemplate) {
                val seed = (tIdx + 1) * 10000L + s * 7919L
                val result = gen(Random(seed))
                val label = "template[$tIdx] seed=$seed (${result.level.name.en})"
                val solution = result.toSolution()

                val clean = DesignRules.play(result.level, 0, solution)
                if (clean.world.state != WorldState.WON) {
                    failures += "$label clean run state=${clean.world.state} x=%.1f t=%.1f".format(clean.world.player.box.cx, clean.world.time)
                    break
                }

                val slopV = DesignRules.slopViolations(result.level, 0, solution)
                if (slopV.isNotEmpty()) {
                    failures += "$label slop: ${slopV.joinToString()}"
                    break
                }

                val naiveV = DesignRules.holdRightWithHopsViolations(result.level, 0)
                if (naiveV.isNotEmpty()) {
                    failures += "$label naive: ${naiveV.joinToString()}"
                    break
                }

                val realTraps = DesignRules.ablation(result.level, 0, solution).real
                if (realTraps.size < 2) {
                    failures += "$label realTraps=${realTraps.size}"
                    break
                }

                assertSpawnAndDoorClearOfControls(result.level, label)
            }
        }
        assertTrue("template failures (${failures.size}):\n${failures.joinToString("\n")}", failures.isEmpty())
    }

    // ---------- Part 2: Game Endless mode integration ----------

    private class EndlessMemoryProgress : Progress {
        override var unlocked = 1
        override var sound = true
        override var stickScheme = false
        override var buttonSize = 1
        override var haptics = true
        override var leftHanded = false
        override var introSeen = true
        override var tiltSensor = true
        override var endlessBestStreak = 0
        override var dailyBestDate = ""
        override var dailyBestStreak = 0
        private val best = mutableMapOf<Int, Int>()
        override fun bestDeaths(level: Int): Int? = best[level]
        override fun saveBest(level: Int, deaths: Int) { best[level] = deaths }
        override fun cardFound(card: Card) = false
        override fun findCard(card: Card) {}
        override fun cardDeaths(card: Card) = 0
        override fun addCardDeath(card: Card) {}
    }

    private class EndlessFakeAds : Monetization {
        override var adsRemoved = false
        override var canPurchase = true
        override var privacyOptionsRequired = false
        var rewardedLoaded = true
        var interstitialLoaded = true
        var interstitials = 0
        var rewardeds = 0
        private var closeRewarded: ((Boolean) -> Unit)? = null
        override fun rewardedReady() = rewardedLoaded
        override fun showInterstitial(closed: () -> Unit): Boolean {
            if (!interstitialLoaded) return false
            interstitials++
            closed()
            return true
        }
        override fun showRewarded(closed: (Boolean) -> Unit): Boolean {
            if (!rewardedLoaded) return false
            rewardeds++
            closeRewarded = closed
            return true
        }
        override fun purchaseRemoveAds() {}
        override fun showPrivacyOptions() {}
        fun finishRewarded(earned: Boolean) = closeRewarded!!.invoke(earned)
    }

    private val endlessSilent = object : Audio { override fun play(sound: Sound) {} }

    private fun Game.stepFor(seconds: Float) {
        var t = 0f
        while (t < seconds) {
            update(Bot.DT)
            t += Bot.DT
        }
    }

    private fun Game.killCurrentWorld() {
        val w = world!!
        w.player.box.y = w.rows + 6f
        stepFor(Game.RESPAWN + 0.25f)
    }

    private fun Game.winCurrentFloor() {
        val startFloor = endless!!.floor
        var guard = 0
        while (world!!.state != WorldState.WON && guard < 2000) {
            val w = world!!
            assertNotEquals("unexpected death on floor $startFloor", WorldState.DEAD, w.state)
            if (w.state == WorldState.PLAYING && w.fake == null && !w.panning && !w.door.moving) {
                w.player.box.x = w.door.box.x + w.door.box.w / 2f - w.player.box.w / 2f
                w.player.box.y = w.door.box.y + w.door.box.h - w.player.box.h
            }
            update(Bot.DT)
            guard++
        }
        assertEquals(WorldState.WON, world!!.state)
        var winGuard = 0
        while (endless!!.floor == startFloor && winGuard < 200) {
            update(Bot.DT)
            winGuard++
        }
        assertEquals(startFloor + 1, endless!!.floor)
    }

    @Test
    fun endlessRequiresCompletingAllCampaignLevels() {
        val prog = EndlessMemoryProgress()
        val ads = EndlessFakeAds()
        val g = Game(prog, endlessSilent, ads)

        // 1. Fresh save (unlocked = 1): Endless & Daily are locked and do not open Select
        assertFalse(g.endlessUnlocked)
        g.tap(Ui.titleEndless.x + 2f, Ui.titleEndless.y + 2f)
        assertEquals(Screen.TITLE, g.screen)
        assertEquals(GameMode.CAMPAIGN, g.mode)
        assertEquals(null, g.endless)
        assertTrue(g.titleLockAge < 0.2f)

        g.stepFor(3.0f)
        assertTrue(g.titleLockAge > 2.6f)
        g.tap(Ui.titleDaily.x + 2f, Ui.titleDaily.y + 2f)
        assertEquals(Screen.TITLE, g.screen)
        assertEquals(GameMode.CAMPAIGN, g.mode)
        assertEquals(null, g.endless)
        assertTrue(g.titleLockAge < 0.2f)

        // 2. Last campaign level unlocked but not yet beaten -> still locked
        prog.unlocked = Levels.all.size
        assertFalse(g.endlessUnlocked)
        g.tap(Ui.titleEndless.x + 2f, Ui.titleEndless.y + 2f)
        assertEquals(Screen.TITLE, g.screen)
        assertEquals(GameMode.CAMPAIGN, g.mode)

        // 3. Beat all rounds of the final campaign level -> Screen.END & unlocked!
        g.startLevel(Levels.all.lastIndex)
        for (step in 0 until 20000) {
            val w = g.world!!
            val d = w.door.box
            if (w.state == WorldState.PLAYING && !w.panning && !w.door.moving) {
                w.player.box.x = d.x + d.w / 2f - w.player.box.w / 2f
                w.player.box.y = d.y + d.h - w.player.box.h
            } else if (w.state == WorldState.PLAYING && !w.panning && w.door.moving && w.cracks.any { it.crumble }) {
                w.player.box.x = w.door.tx + d.w / 2f - w.player.box.w / 2f
                w.player.box.y = w.door.ty + d.h - w.player.box.h
            }
            g.update(Bot.DT)
            if (g.screen != Screen.PLAY) break
        }
        assertEquals(Screen.END, g.screen)
        assertTrue(g.endlessUnlocked)

        // Advance ending sequence & tap TITLE -> now Endless & Daily launch from Title
        g.stepFor(Intro.endDuration + 0.5f)
        g.tap(Ui.endTitle.x + 2f, Ui.endTitle.y + 2f)
        assertEquals(Screen.TITLE, g.screen)

        g.tap(Ui.titleEndless.x + 2f, Ui.titleEndless.y + 2f)
        assertEquals(Screen.PLAY, g.screen)
        assertEquals(GameMode.ENDLESS, g.mode)
        assertFalse(g.endless!!.isDaily)

        g.tap(Ui.hudPause.x + 1f, Ui.hudPause.y + 1f)
        g.tap(Ui.pauseLevels.x + 1f, Ui.pauseLevels.y + 1f)
        assertEquals(Screen.TITLE, g.screen)

        g.tap(Ui.titleDaily.x + 2f, Ui.titleDaily.y + 2f)
        assertEquals(Screen.PLAY, g.screen)
        assertEquals(GameMode.ENDLESS, g.mode)
        assertTrue(g.endless!!.isDaily)
    }

    @Test
    fun endlessGameFlowLivesBonusContinueDailyAndNoInterstitials() {
        val prog = EndlessMemoryProgress().apply {
            unlocked = Levels.all.size
            saveBest(Levels.all.lastIndex, 0)
        }
        val ads = EndlessFakeAds()
        val g = Game(prog, endlessSilent, ads)

        // Start endless from Title button
        g.tap(Ui.titleEndless.x + 2f, Ui.titleEndless.y + 2f)
        assertEquals(GameMode.ENDLESS, g.mode)
        assertEquals(Screen.PLAY, g.screen)
        assertEquals(1, g.endless!!.floor)
        assertEquals(EndlessRun.START_LIVES, g.endless!!.lives)
        assertTrue(g.endlessMutatorAge < 0.2f)

        // Pause menu in Endless never offers campaign Skip
        g.tap(Ui.hudPause.x + 1f, Ui.hudPause.y + 1f)
        assertEquals(Screen.PAUSE, g.screen)
        assertFalse(g.skipOffered)
        g.tap(Ui.pauseResume.x + 1f, Ui.pauseResume.y + 1f)
        assertEquals(Screen.PLAY, g.screen)

        // Die 4 times -> stays on floor 1 with 1 life remaining
        repeat(4) { i ->
            g.stepFor(0.1f)
            val prevWorld = g.world!!
            g.killCurrentWorld()
            assertEquals(Screen.PLAY, g.screen)
            assertEquals(1, g.endless!!.floor)
            assertEquals(EndlessRun.START_LIVES - 1 - i, g.endless!!.lives)
            assertTrue("new World instance on respawn", g.world !== prevWorld)
        }
        assertEquals(1, g.endless!!.lives)

        // Clear 5 floors directly in PLAY (no Screen.CLEAR, 0 interstitials) and earn +1 life at 5th clear
        for (expectedCleared in 1..5) {
            g.winCurrentFloor()
            assertEquals(Screen.PLAY, g.screen)
            assertEquals(expectedCleared, g.endless!!.cleared)
            assertEquals(expectedCleared + 1, g.endless!!.floor)
            assertEquals(expectedCleared, prog.endlessBestStreak)
            assertTrue(g.endlessMutatorAge < 0.2f)
        }
        assertEquals(2, g.endless!!.lives)
        assertTrue(g.endlessBonusLifeAge < 0.2f)
        assertEquals(0, ads.interstitials)

        // Earn 3 more bonus lives (up to MAX_LIVES = 5) and verify cap at 5
        repeat(20) { g.winCurrentFloor() }
        assertEquals(25, g.endless!!.cleared)
        assertEquals(EndlessRun.MAX_LIVES, g.endless!!.lives)
        assertEquals(25, prog.endlessBestStreak)
        assertEquals(0, ads.interstitials)

        // Lose all 5 lives -> transitions to Screen.ENDLESS_OVER
        repeat(EndlessRun.MAX_LIVES - 1) {
            g.killCurrentWorld()
            assertEquals(Screen.PLAY, g.screen)
        }
        g.killCurrentWorld()
        assertEquals(Screen.ENDLESS_OVER, g.screen)
        assertEquals(0, g.endless!!.lives)
        assertTrue(g.endlessContinueOffered)
        assertTrue(g.endlessContinueReady)

        // Continue via mocked rewarded ad (declined first -> stays on ENDLESS_OVER, accepted -> resumes with 1 life)
        g.tap(Ui.endlessContinue.x + 2f, Ui.endlessContinue.y + 2f)
        assertEquals(1, ads.rewardeds)
        assertEquals(Screen.ENDLESS_OVER, g.screen)
        ads.finishRewarded(false)
        g.update(Bot.DT)
        assertEquals(Screen.ENDLESS_OVER, g.screen)
        assertTrue(g.endlessContinueOffered)

        g.tap(Ui.endlessContinue.x + 2f, Ui.endlessContinue.y + 2f)
        assertEquals(2, ads.rewardeds)
        ads.finishRewarded(true)
        g.update(Bot.DT)
        assertEquals(Screen.PLAY, g.screen)
        assertEquals(1, g.endless!!.lives)
        assertTrue(g.endless!!.continued)
        assertEquals(26, g.endless!!.floor)

        // 2nd death does not re-offer Continue
        g.killCurrentWorld()
        assertEquals(Screen.ENDLESS_OVER, g.screen)
        assertFalse(g.endlessContinueOffered)

        // Exit to Title and verify Daily run + adsRemoved instant Continue + pauseRestart death
        g.tap(Ui.endlessTitle.x + 2f, Ui.endlessTitle.y + 2f)
        assertEquals(Screen.TITLE, g.screen)
        assertEquals(GameMode.CAMPAIGN, g.mode)
        assertEquals(null, g.endless)

        ads.adsRemoved = true
        g.tap(Ui.titleDaily.x + 2f, Ui.titleDaily.y + 2f)
        assertEquals(GameMode.ENDLESS, g.mode)
        assertTrue(g.endless!!.isDaily)
        repeat(2) { g.winCurrentFloor() }
        assertEquals(2, prog.dailyBestStreak)
        assertEquals(EndlessRun.dailyDateKey(), prog.dailyBestDate)

        // Lose all lives via pauseRestart -> ENDLESS_OVER
        repeat(EndlessRun.MAX_LIVES) {
            g.tap(Ui.hudPause.x + 1f, Ui.hudPause.y + 1f)
            assertEquals(Screen.PAUSE, g.screen)
            g.tap(Ui.pauseRestart.x + 1f, Ui.pauseRestart.y + 1f)
        }
        assertEquals(Screen.ENDLESS_OVER, g.screen)
        assertTrue(g.endlessContinueOffered)

        // Free Continue when adsRemoved = true (no rewarded ad requested)
        val rewardedsBefore = ads.rewardeds
        g.tap(Ui.endlessContinue.x + 2f, Ui.endlessContinue.y + 2f)
        assertEquals(rewardedsBefore, ads.rewardeds)
        assertEquals(Screen.PLAY, g.screen)
        assertEquals(1, g.endless!!.lives)

        // Pause -> Title exits cleanly, and startLevel resets to CAMPAIGN
        g.tap(Ui.hudPause.x + 1f, Ui.hudPause.y + 1f)
        g.tap(Ui.pauseLevels.x + 1f, Ui.pauseLevels.y + 1f)
        assertEquals(Screen.TITLE, g.screen)
        assertEquals(GameMode.CAMPAIGN, g.mode)

        g.startEndless(seed = 77L)
        assertEquals(GameMode.ENDLESS, g.mode)
        g.startLevel(0)
        assertEquals(GameMode.CAMPAIGN, g.mode)
        assertEquals(null, g.endless)

        // Verify Ghost mutator preserves trail across respawn in Endless
        var ghostSeed = 1L
        while (true) {
            val probe = EndlessRun(ghostSeed)
            var found = false
            for (f in 1..10) {
                if (probe.current.mutator == EndlessMutator.GHOST) { found = true; break }
                probe.onClear()
            }
            if (found) break
            ghostSeed++
        }
        g.startEndless(seed = ghostSeed)
        while (g.endless!!.current.mutator != EndlessMutator.GHOST) g.winCurrentFloor()
        g.stepFor(0.2f)
        val ghostPrev = g.world!!
        g.killCurrentWorld()
        assertTrue("Ghost floor records trail", ghostPrev.trail.size > 0)
        g.stepFor(1.0f)
        assertTrue("Ghost spawns from preserved trail", g.world!!.ghost != null)
    }

    @Test
    fun endlessInstantHeartDropNoDoubleDeathDailySafetyTruePbAndBluffDelay() {
        // 1. Instant heart drop on Event.Died + no double-death when pause-restarting while DEAD
        val prog = EndlessMemoryProgress().apply {
            unlocked = Levels.all.size
            saveBest(Levels.all.lastIndex, 0)
        }
        val g = Game(prog, endlessSilent, EndlessFakeAds())
        g.startEndless(seed = 10L)
        assertEquals(EndlessRun.START_LIVES, g.endless!!.lives)
        val w0 = g.world!!
        w0.player.box.y = w0.rows + 6f
        var ticks = 0
        while (w0.state != WorldState.DEAD && ticks++ < 120) g.update(Bot.DT)
        assertEquals(WorldState.DEAD, w0.state)
        assertEquals("life drops immediately on death frame, before respawn timer", EndlessRun.START_LIVES - 1, g.endless!!.lives)
        val deathsAfterDie = g.deaths
        g.tap(Ui.hudPause.x + 1f, Ui.hudPause.y + 1f)
        g.tap(Ui.pauseRestart.x + 1f, Ui.pauseRestart.y + 1f)
        assertEquals("pause-restart while DEAD must not double-decrement lives", EndlessRun.START_LIVES - 1, g.endless!!.lives)
        assertEquals("pause-restart while DEAD must not double-count deaths", deathsAfterDie, g.deaths)

        // 2. Bonus life (+1 LIFE) pulses Haptic.WIN and clears skippedLevel/clearNewBest on startEndless
        g.startEndless(seed = 20L)
        assertFalse(g.skippedLevel)
        assertFalse(g.clearNewBest)
        repeat(EndlessRun.BONUS_EVERY) {
            g.haptic = null
            g.winCurrentFloor()
        }
        assertEquals(Haptic.WIN, g.haptic)

        // 3. True PB: beating prior best sets endlessNewBest = true; tying sets false
        assertTrue(g.endlessNewBest)
        g.startEndless(seed = 21L)
        repeat(EndlessRun.BONUS_EVERY) { g.winCurrentFloor() }
        assertFalse("tying previous best must not flag endlessNewBest", g.endlessNewBest)

        // 4. Grandfathered player dying on Floor 1 of a new day keeps dailyBestStreak & endlessUnlocked
        val gfProg = EndlessMemoryProgress().apply {
            unlocked = 1
            dailyBestDate = "2020-01-01"
            dailyBestStreak = 4
        }
        val gf = Game(gfProg, endlessSilent, EndlessFakeAds())
        assertTrue(gf.endlessUnlocked)
        gf.startEndless(seed = 30L, daily = true)
        repeat(EndlessRun.START_LIVES) { gf.killCurrentWorld() }
        assertEquals(Screen.ENDLESS_OVER, gf.screen)
        assertEquals(4, gfProg.dailyBestStreak)
        assertEquals("2020-01-01", gfProg.dailyBestDate)
        assertTrue(gf.endlessUnlocked)

        // 5. EndlessMutator.BLUFF trigger waits >= 1.4s so the floor banner clears cleanly first
        var bluffSeed = 1L
        var bluffDelay = -1f
        while (bluffDelay < 0f && bluffSeed < 500L) {
            val probe = EndlessRun(bluffSeed++)
            for (f in 1..12) {
                if (probe.current.mutator == EndlessMutator.BLUFF) {
                    val t = probe.current.level.traps.firstOrNull { tr ->
                        tr.actions.any { it is Action.Bluff } && tr.trigger is Trigger.After
                    }?.trigger as? Trigger.After
                    if (t != null) { bluffDelay = t.seconds; break }
                }
                probe.onClear()
            }
        }
        assertTrue("expected to find BLUFF mutator trap delay, got $bluffDelay", bluffDelay >= 1.4f)
    }

    @Test
    fun worldStateWonIgnoresPauseAndQuickRestartAndSkipSetsClearAt() {
        val prog = EndlessMemoryProgress().apply {
            unlocked = Levels.all.size
            saveBest(Levels.all.lastIndex, 0)
        }
        val g = Game(prog, endlessSilent, EndlessFakeAds().apply { adsRemoved = true })
        g.startEndless(seed = 50L)
        val w = g.world!!
        val livesBefore = g.endless!!.lives
        val deathsBefore = g.deaths
        // Walk Bevel to the door so World enters WON
        val d = w.door.box
        w.player.box.x = d.x + d.w / 2f - w.player.box.w / 2f
        w.player.box.y = d.y + d.h - w.player.box.h
        var guard = 0
        while (w.state != WorldState.WON && guard++ < 60) g.update(Bot.DT)
        assertEquals(WorldState.WON, w.state)

        // Pause tap, back(), quickRestart(), and Activity pause() during WON must all be ignored
        g.tap(Ui.hudPause.x + 1f, Ui.hudPause.y + 1f)
        assertEquals(Screen.PLAY, g.screen)
        assertTrue(g.back())
        assertEquals(Screen.PLAY, g.screen)
        g.quickRestart()
        assertEquals(Screen.PLAY, g.screen)
        g.pause()
        assertEquals(Screen.PLAY, g.screen)
        assertFalse(g.skipOffered)
        assertEquals(livesBefore, g.endless!!.lives)
        assertEquals(deathsBefore, g.deaths)
        assertEquals(WorldState.WON, w.state)

        // Floor clear completes cleanly
        var clearGuard = 0
        while (g.endless!!.cleared == 0 && clearGuard++ < 120) g.update(Bot.DT)
        assertEquals(1, g.endless!!.cleared)
        assertEquals(livesBefore, g.endless!!.lives)

        // Skip sets clearAt so an immediate stray tap outside clearNext does not skip Screen.CLEAR
        val cg = Game(EndlessMemoryProgress().apply { unlocked = 10 }, endlessSilent, EndlessFakeAds().apply { adsRemoved = true })
        cg.startLevel(0)
        cg.stepFor(2f)
        repeat(AdRules.SKIP_AFTER_DEATHS) { cg.killCurrentWorld() }
        cg.tap(Ui.hudPause.x + 1f, Ui.hudPause.y + 1f)
        assertEquals(Screen.PAUSE, cg.screen)
        cg.tap(Ui.pauseSkip.x + 1f, Ui.pauseSkip.y + 1f)
        assertEquals(Screen.CLEAR, cg.screen)
        cg.tap(10f, 10f)
        assertEquals("stray tap right after skip must not leave CLEAR", Screen.CLEAR, cg.screen)
        cg.stepFor(Game.CLEAR_ANYWHERE + 0.1f)
        cg.tap(10f, 10f)
        assertEquals(Screen.PLAY, cg.screen)
    }

    @Test
    fun audit11EndlessCraftTurboChaseCapMirrorHintsFlipDurationFloorRampAndWorldBluff() {
        // 1. Action.Chase capped <= Physics.RUN - 0.8f under TURBO, and 4-47 (Chase + Belt) rejected
        val chaseLvl = Level(
            T("Chase", "Jagt"),
            T(".", "."),
            traps = listOf(trap(Trigger.PastX(5f), Action.Chase('W', 7.5f, left = 0f, right = 20f))),
        ) {
            border(); floor(); fill(2..3, 12..14, 'W'); put(4, 14, 'P'); put(28, 14, 'D')
        }
        val scaledChase = chaseLvl.tempoScaled(1.22f).traps.single().actions.single() as Action.Chase
        assertTrue("scaled chase ${scaledChase.speed} exceeds safe cap", scaledChase.speed <= Physics.RUN - 0.8f + 1e-4f)

        val isEligible = EndlessRun::class.java.getDeclaredMethod("isMutatorEligible", EndlessMutator::class.java, Level::class.java).apply { isAccessible = true }
        val probeRun = EndlessRun(seed = 1L)
        assertFalse("4-47 Chase+Belt must not get TURBO", isEligible.invoke(probeRun, EndlessMutator.TURBO, World4.levels[46]) as Boolean)

        // 2. Idiom-safe directional hint mirroring across EN & DE
        val sw = EndlessTemplates.twoFloorSwitchback(Random(1L)).level.mirrored()
        assertEquals("Climb the left wall, then watch the ceiling.", sw.hint!!.en)
        assertEquals("Links hoch, dann auf die Decke achten.", sw.hint!!.de)
        val stair = EndlessTemplates.sawStaircase(Random(1L)).level.mirrored()
        assertEquals("Climb left, then hop the gaps and saws going right.", stair.hint!!.en)
        assertEquals("Links hoch, dann rechts über Lücke und Sägen.", stair.hint!!.de)
        val l410 = World4.levels[9].mirrored()
        assertTrue("expected swapped direction in 4-10 hint: ${l410.hint!!.en}", l410.hint!!.en.contains("hold right to move left", ignoreCase = true))
        val idiomLvl = Level(
            T("Idioms", "Idiome"),
            T(".", "."),
            hint = T("The right entry is right before the right one, right after you are left with the left wall.", "Die linke Tür, dann rechts."),
        ) {
            border(); floor(); put(3, 14, 'P'); put(28, 14, 'D')
        }.mirrored()
        assertEquals("The right entry is right before the right one, right after you are left with the right wall.", idiomLvl.hint!!.en)
        assertEquals("Die rechte Tür, dann links.", idiomLvl.hint!!.de)
        assertFalse(EndlessMutator.MIRROR.desc.en.contains("right to left", ignoreCase = true))

        // Audit #12: turbo must NOT mirror hints; mirrorEn/mirrorDe handle 4-22, 4-23, 1-11, punctuation, nouns;
        // 3-21 Chase>=RUN rejected by TURBO; Belt cap preserves mag in (7.7, 8.5); GHOST rejects FakeWin/Undo
        val swTurbo = EndlessTemplates.twoFloorSwitchback(Random(1L)).level.let { it to it.tempoScaled(1.22f) }
        assertEquals("TURBO must not mirror EN hint", swTurbo.first.hint!!.en, swTurbo.second.hint!!.en)
        assertEquals("TURBO must not mirror DE hint", swTurbo.first.hint!!.de, swTurbo.second.hint!!.de)

        val l422m = World4.levels[21].mirrored()
        assertTrue("4-22 EN step right out -> step left out: ${l422m.hint!!.en}", l422m.hint!!.en.contains("step left out", ignoreCase = true))
        val l423m = World4.levels[22].mirrored()
        assertTrue("4-23 EN rightward -> leftward: ${l423m.hint!!.en}", l423m.hint!!.en.contains("Press right to advance leftward", ignoreCase = true))
        assertTrue("4-23 DE Rechtslauf -> Linkslauf: ${l423m.hint!!.de}", l423m.hint!!.de.contains("nach rechts für Linkslauf", ignoreCase = true))
        val l111m = World1.levels[6].mirrored()
        assertTrue("1-11 EN 'fell left a hole' must stay untouched: ${l111m.hint!!.en}", l111m.hint!!.en.contains("fell left a hole.", ignoreCase = true))
        val punctLvl = Level(
            T("Punct", "Punkt"),
            T(".", "."),
            hint = T("Go right, after the pit.", "Root-Rechte bleiben."),
        ) { border(); floor(); put(3, 14, 'P'); put(28, 14, 'D') }.mirrored()
        assertEquals("Go left, after the pit.", punctLvl.hint!!.en)
        assertEquals("Root-Rechte bleiben.", punctLvl.hint!!.de)

        assertFalse("3-21 Chase>=RUN must not get TURBO", isEligible.invoke(probeRun, EndlessMutator.TURBO, World3.levels[20]) as Boolean)
        val fastChase = Level(
            T("FastChase", "Jagt"),
            T(".", "."),
            start = listOf(Action.Belt('b', 8.0f)),
            traps = listOf(trap(Trigger.PastX(5f), Action.Chase('W', 9.0f, left = 0f, right = 20f))),
        ) { border(); floor(); fill(2..3, 12..14, 'W'); fill(8..12, 15..15, 'b'); put(4, 14, 'P'); put(28, 14, 'D') }.tempoScaled(1.22f)
        assertEquals(9.0f, (fastChase.traps.single().actions.single() as Action.Chase).speed, 1e-4f)
        assertEquals(8.0f, (fastChase.start.single() as Action.Belt).speed, 1e-4f)

        val undoLvl = Level(T("U", "U"), T(".", "."), traps = listOf(trap(Trigger.PastX(5f), Action.Undo(1f)))) {
            border(); floor(); put(3, 14, 'P'); put(28, 14, 'D')
        }
        assertFalse("Undo level must not get GHOST", isEligible.invoke(probeRun, EndlessMutator.GHOST, undoLvl) as Boolean)

        // 3. Full-floor FLIP (>= 900f) and excluded for Action.Swap / Action.FakeWin
        val swapLvl = Level(T("S", "S"), T(".", "."), traps = listOf(trap(Trigger.PastX(5f), Action.Swap(true)))) {
            border(); floor(); put(3, 14, 'P'); put(28, 14, 'D')
        }
        val fakeLvl = Level(T("F", "F"), T(".", "."), traps = listOf(trap(Trigger.AtDoor, Action.FakeWin(FakeEnd.CLEAR, null)))) {
            border(); floor(); put(3, 14, 'P'); put(28, 14, 'D')
        }
        assertFalse("FakeWin level must not get GHOST", isEligible.invoke(probeRun, EndlessMutator.GHOST, fakeLvl) as Boolean)
        assertFalse("Swap level must not get FLIP", isEligible.invoke(probeRun, EndlessMutator.FLIP, swapLvl) as Boolean)
        assertFalse("FakeWin level must not get FLIP", isEligible.invoke(probeRun, EndlessMutator.FLIP, fakeLvl) as Boolean)

        // 4. Heatsink template has real Heatsink, PCB_BLUE template has localLevel == 33, unique Switchback name
        val hs = EndlessTemplates.heatsinkDash(Random(1L)).level
        assertTrue("heatsinkDash must contain Action.Heatsink", hs.start.any { it is Action.Heatsink })
        assertEquals(33, EndlessTemplates.thermalRelayBridge(Random(1L)).localLevel)
        val campaignNames = Levels.all.map { it.name.en }.toSet()
        assertFalse("twoFloorSwitchback EN name must not duplicate campaign level", EndlessTemplates.twoFloorSwitchback(Random(1L)).level.name.en in campaignNames)

        // 5. Floor-tier ramp, FLIP duration, and world-scoped BLUFF cards across 30 seeds
        val w1Cards = setOf(Card.COLLAPSE, Card.SPIKE_SEED, Card.SHY_DOOR, Card.HEADBUTT, Card.DEVIL_SAW, Card.CRUMBLE)
        var sawFlip = false
        var sawBluffW1 = false
        for (seed in 1L..30L) {
            val r = EndlessRun(seed)
            for (f in 1..18) {
                val st = r.current
                if (f <= 3) assertTrue("floor $f seed $seed got W${st.worldNumber}", st.worldNumber <= 2)
                if (f <= 6) assertTrue("floor $f seed $seed got W${st.worldNumber}", st.worldNumber <= 3)
                if (st.mutator == EndlessMutator.FLIP) {
                    val fl = st.level.traps.flatMap { it.actions }.filterIsInstance<Action.Flip>().single()
                    assertTrue("FLIP duration ${fl.seconds} should span entire floor", fl.seconds >= 900f)
                    sawFlip = true
                }
                if (st.mutator == EndlessMutator.BLUFF && st.worldNumber == 1) {
                    val b = st.level.traps.flatMap { it.actions }.filterIsInstance<Action.Bluff>().last()
                    assertTrue("W1 BLUFF dealt non-W1 card ${b.card}", b.card in w1Cards)
                    sawBluffW1 = true
                }
                r.onClear()
            }
        }
        assertTrue("expected to sample FLIP mutator", sawFlip)
        assertTrue("expected to sample W1 BLUFF mutator", sawBluffW1)
    }
}
