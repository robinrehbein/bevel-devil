package com.robinrehbein.beveldevil.game

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Runs the real V2 quality gates from [DesignRules] against every level & round of World 4 (ROOT #):
 * H2 naive runs, H7 slop tolerance, H15 trap teeth, H8 card lint & PlayedCardsFire, H19 say lint
 * (exact + near-duplicate warnings), and H20 adjacent room variety.
 */
class World4DesignTest {
    companion object {
        val SOLUTIONS: Map<Int, List<Solution>> = mapOf(
            1 to listOf(
                {
                    hopR(9.2f, 0.35f).rightTo(13.5f)
                        .waitFor(2f) { it.group('h').oy > 4.5f && it.group('h').mode == GroupMode.IDLE }
                        .hopR(14.8f, 0.42f).landRight().hopR(21.0f, 0.36f).right(2f)
                },
                {
                    rightTo(13.5f)
                        .waitFor(2f) { it.group('h').oy > 4.5f && it.group('h').mode == GroupMode.IDLE }
                        .hopR(14.8f, 0.42f).landRight().hopR(21.0f, 0.36f).right(2f)
                },
            ),
            2 to listOf({
                hopR(4.6f, 0.34f).landRight().hopR(8.2f, 0.34f).landRight()
                    .rightTo(12.0f).waitFor(2f) { it.group('W').ox < -5.5f }
                    .hopR(12.2f, 0.42f).landRight().hopR(21.4f, 0.38f).right(1.5f)
            }),
            3 to listOf({
                rightTo(9.3f).waitFor(2f) { it.group('h').oy > 2.5f && it.group('h').mode == GroupMode.IDLE }
                    .hopR(10.0f, 0.40f).landRight().right(3.5f)
            }),
            4 to listOf({
                rightTo(7.8f).waitFor(3f) { it.saws.isNotEmpty() && it.saws.first().x < 14.5f }
                    .hopR(9.2f, 0.36f).landRight().rightTo(16.0f)
                    .waitFor(3f) { it.saws.size >= 2 && it.saws[1].x > 22.5f }
                    .rightTo(19.0f).hopR(19.8f, 0.40f).right(3f)
            }),
            5 to listOf(
                {
                    rightTo(9.5f).waitFor(1f) { it.player.box.cy < 7.5f }
                        .hopR(16.8f, 0.38f).landRight().hopR(21.0f, 0.38f).right(2f)
                },
                {
                    rightTo(9.5f).waitFor(1f) { it.player.box.cy < 7.5f }
                        .hopR(16.8f, 0.38f).landRight().hopR(23.8f, 0.36f).right(2f)
                },
            ),
            6 to listOf({
                hopR(10.2f, 0.36f).landRight().hopR(22.0f, 0.38f).right(2.5f)
            }),
            7 to listOf({
                hopL(5.5f, 0.34f).landLeft().leftTo(2.3f).rightTo(21.0f)
                    .waitFor(3f) { it.beams.none { f -> f.lit } }.right(3f)
            }),
            8 to listOf(
                {
                    hopR(5.5f, 0.40f).landRight().rightTo(13.0f)
                        .waitFor(2f) { it.group('c').oy > 4.5f && it.group('c').mode == GroupMode.IDLE }
                        .hopR(13.8f, 0.42f).landRight().hopR(20.0f, 0.40f).right(2f)
                },
                {
                    hopR(5.5f, 0.40f).landRight().rightTo(13.0f)
                        .waitFor(2f) { it.group('c').oy > 4.5f && it.group('c').mode == GroupMode.IDLE }
                        .hopR(13.8f, 0.42f).landRight().hopR(19.0f, 0.36f).landRight()
                        .hopR(23.8f, 0.36f).right(2f)
                },
            ),
            9 to listOf({
                rightTo(8.0f).waitFor(2f) { it.player.grounded }.hopR(15.2f, 0.38f).right(3.5f)
            }),
            10 to listOf({
                rightTo(7.4f).leftUntil { it.player.box.cx >= 10.3f }.leftJump(0.38f)
                    .leftUntil { it.player.box.cx >= 17.3f }.leftJump(0.38f)
                    .leftUntil { it.player.box.cx >= 24.3f }.right(2f)
            }),
            11 to listOf(
                { rightTo(12f).waitFor(3f) { it.player.box.b < 7.0f }.right(4f) },
                {
                    rightTo(12f).waitFor(3f) { it.player.box.b < 7.0f }
                        .hopR(23.0f, 0.38f).right(2f)
                },
            ),
            12 to listOf({
                hopR(9.6f, 0.36f).landRight().hopL(11.3f, 0.38f).landLeft().leftTo(7.4f).right(4.5f)
            }),
            13 to listOf({
                rightUntil { it.sprung.isNotEmpty() }.waitFor(1f) { it.player.box.cx < 14f }
                    .hopR(15.2f, 0.38f).landRight().hopR(20.2f, 0.38f).right(3f)
            }),
            14 to listOf(
                { rightTo(17.8f).left(5.5f) },
                { rightTo(17.8f).hopL(13.4f, 0.36f).left(3.5f) },
            ),
            15 to listOf({
                rightTo(26.2f).waitFor(5f) { it.fake == null }.wait(0.4f).leftTo(5.8f)
                    .hopR(6.4f, 0.36f).landRight().hopR(10.0f, 0.36f).landRight().hopR(14.0f, 0.36f).landRight()
                    .hopR(19.2f, 0.38f).right(3f)
            }),
            16 to listOf({
                rightTo(13f).waitFor(3f) { it.player.box.cy < 7.2f }.rightTo(28.5f)
                    .waitFor(4f) { it.room == 1 && !it.panning }
                    .rightTo(roomX(1, 9.0f))
                    .waitFor(3f) { it.beams.none { f -> f.lit } }
                    .rightTo(roomX(1, 13.0f))
                    .waitFor(3f) { it.saws.isNotEmpty() && it.saws.first().x < roomX(1, 17.0f) }
                    .hopR(roomX(1, 13.6f), 0.42f).landRight()
                    .hopR(roomX(1, 21.0f), 0.40f).right(3f)
            }),
            17 to listOf({
                rightTo(6.0f).waitFor(2f) { it.player.grounded }.hopR(11.4f, 0.36f)
                    .rightTo(16.0f).waitFor(2f) { it.player.grounded }
                    .hopR(21.0f, 0.38f).right(3f)
            }),
            18 to listOf({
                rightTo(9.5f).waitFor(1f) { it.player.box.cy < 9.5f }
                    .hopR(15.0f, 0.36f).landRight().hopR(19.6f, 0.36f).landRight().right(3.5f)
            }),
            19 to listOf(
                {
                    hopR(8.4f, 0.36f).landRight().rightTo(22.0f)
                        .wait(0.25f).waitFor(3f) { it.beams.none { f -> f.lit } }.right(3f)
                },
                {
                    hopR(8.4f, 0.36f).landRight().rightTo(22.0f)
                        .wait(0.25f).waitFor(3f) { it.beams.none { f -> f.lit } }
                        .hopR(24.6f, 0.42f).right(3f)
                },
            ),
            20 to listOf({
                hopR(5.5f, 0.40f).landRight().hopR(13.0f, 0.38f).landRight()
                    .rightTo(16.0f).waitFor(3f) { it.saws.isNotEmpty() && it.saws.first().x < 19.5f }
                    .hopR(16.6f, 0.42f).landRight().hopR(23.0f, 0.38f).right(2.5f)
            }),
            21 to listOf({
                hopR(4.6f, 0.34f).landRight().hopR(8.2f, 0.34f).landRight()
                    .rightTo(15.0f)
                    .waitFor(2f) { it.group('c').oy > 1.5f && it.group('c').mode == GroupMode.IDLE }
                    .hopR(15.2f, 0.42f).landRight().hopR(21.6f, 0.36f).right(2f)
            }),
            22 to listOf({
                rightTo(11f).waitFor(3f) { it.player.box.b < 7.0f }
                    .rightTo(14.2f)
                    .waitFor(3f) { it.saws.isNotEmpty() && it.saws.first().x < 18.0f }
                    .hopR(14.6f, 0.42f).landRight()
                    .rightTo(18.5f)
                    .waitFor(3f) { it.saws.size >= 2 && it.saws[1].x < 23.0f }
                    .hopR(19.6f, 0.42f).right(3f)
            }),
            23 to listOf(
                {
                    rightTo(8.0f).leftUntil { it.player.box.cx >= 10.2f }.leftJump(0.42f)
                        .leftUntil { it.player.box.cx >= 18.0f }.leftJump(0.38f)
                        .leftUntil { it.player.box.cx >= 24.1f }.right(2f)
                },
                {
                    rightTo(13.2f)
                        .waitFor(2f) { it.group('h').oy > 4.5f && it.group('h').mode == GroupMode.IDLE }
                        .hopR(14.0f, 0.42f).landRight()
                        .hopR(16.4f, 0.42f).landRight()
                        .rightTo(22.6f)
                        .waitFor(2f) { it.group('k').oy > 4.5f && it.group('k').mode == GroupMode.IDLE }
                        .hopR(23.6f, 0.42f).right(2.5f)
                },
            ),
            24 to listOf({
                rightTo(21.0f).hopL(18.2f, 0.38f).landLeft().hopL(14.4f, 0.38f).landLeft().left(3.5f)
            }),
            25 to listOf({
                rightUntil { it.sprung.isNotEmpty() }.waitFor(1f) { it.player.box.cx < 14f }
                    .hopR(15.0f, 0.38f).landRight().hopR(20.6f, 0.36f).right(3f)
            }),
            26 to listOf({
                rightTo(8.0f).waitFor(2f) { it.player.grounded }.hopR(11.4f, 0.36f)
                    .rightTo(19.2f).waitFor(2f) { it.player.grounded }
                    .waitFor(3f) { it.saws.isNotEmpty() && it.saws.first().x < 23.0f }
                    .hopR(20.6f, 0.42f).right(3f)
            }),
            27 to listOf(
                {
                    rightTo(8.5f).waitFor(1f) { it.player.box.cx > 11.0f }
                        .hopR(13.8f, 0.32f).landRight().hopR(18.6f, 0.24f).landRight()
                        .hopR(22.2f, 0.36f).right(2.5f)
                },
                {
                    rightTo(8.5f).waitFor(1f) { it.player.box.cx > 11.0f }
                        .hopR(13.8f, 0.32f).landRight().hopR(18.6f, 0.24f).landRight()
                        .hopR(25.7f, 0.36f).right(2.5f)
                },
            ),
            28 to listOf({
                hopL(7.2f, 0.36f).landLeft().leftTo(2.4f)
                    .rightTo(18.5f).wait(0.4f).waitFor(3f) { it.group('b').visible }.right(3.5f)
            }),
            29 to listOf({
                rightTo(28.5f).waitFor(5f) { it.fake == null }.wait(0.7f).leftTo(16.5f)
                    .waitFor(3f) { it.player.box.b < 5.6f }.leftTo(12.8f)
                    .waitFor(2f) { it.group('W').ox > 1.2f }
                    .hopL(12.0f, 0.42f).left(3.5f)
            }),
            30 to listOf(
                {
                    hopR(6.2f, 0.40f).landRight().rightTo(16.0f)
                        .waitFor(3f) { it.player.box.b < 7.0f }
                        .rightTo(19.0f).waitFor(3f) { it.saws.isNotEmpty() && it.saws.first().x < 22.5f }
                        .hopR(19.6f, 0.42f).right(3f)
                },
                {
                    hopR(6.2f, 0.40f).landRight().rightTo(16.0f)
                        .waitFor(3f) { it.player.box.b < 7.0f }
                        .rightTo(19.0f).waitFor(3f) { it.saws.isNotEmpty() && it.saws.first().x < 22.5f }
                        .hopR(19.6f, 0.42f).landRight()
                        .hopR(24.6f, 0.36f).right(2.5f)
                },
            ),
            31 to listOf({
                rightTo(7.4f).leftUntil { it.player.box.cy < 7.5f }
                    .leftUntil { it.player.box.cx >= 25.6f }.right(2f)
            }),
            32 to listOf({
                rightTo(8.0f).waitFor(2f) { it.player.grounded }.hopR(13.2f, 0.38f)
                    .rightTo(28.5f).waitFor(4f) { it.room == 1 && !it.panning }
                    .rightTo(roomX(1, 12.2f))
                    .waitFor(3f) { it.saws.isNotEmpty() && it.saws.first().x < roomX(1, 16.5f) }
                    .hopR(roomX(1, 12.8f), 0.42f).landRight()
                    .rightTo(roomX(1, 19.2f))
                    .waitFor(3f) { it.beams.none { f -> f.lit } }
                    .hopR(roomX(1, 23.0f), 0.38f).right(3f)
            }),
            33 to listOf({
                hopR(10.3f, 0.44f).landRight().rightTo(15.6f)
                    .waitFor(3f) { it.beams.any { f -> f.lit } }
                    .waitFor(3f) { it.beams.none { f -> f.lit } }.right(3.5f)
            }),
            34 to listOf(
                {
                    hopR(11.5f, 0.30f).landRight()
                        .rightTo(15.2f).waitFor(3f) { it.saws.isNotEmpty() && it.saws.first().x < 19.0f }
                        .hopR(15.6f, 0.40f).landRight().hopR(24.2f, 0.22f).right(2.5f)
                },
                {
                    hopR(11.5f, 0.30f).landRight()
                        .rightTo(15.2f).waitFor(3f) { it.saws.isNotEmpty() && it.saws.first().x < 19.0f }
                        .hopR(15.6f, 0.40f).landRight()
                        .rightTo(19.2f).waitFor(3f) { it.saws.size >= 2 && it.saws[1].x < 24.5f }
                        .hopR(19.6f, 0.36f).right(4.0f)
                },
            ),
            35 to listOf({
                rightTo(16.2f).waitFor(3f) { !it.group('b').visible }
                    .waitFor(3f) { it.group('b').visible && it.beams.none { f -> f.lit } }.right(4.5f)
            }),
            36 to listOf({
                hopR(6.2f, 0.36f).landRight().hopR(14.0f, 0.38f).landRight().hopR(21.0f, 0.36f).right(2.5f)
            }),
            37 to listOf(
                {
                    rightTo(6.5f).waitFor(2f) { it.player.grounded }.hopR(12.2f, 0.40f).landRight()
                        .hopR(18.2f, 0.40f).right(3.5f)
                },
                {
                    rightTo(6.5f).waitFor(2f) { it.player.grounded }.hopR(12.2f, 0.40f).landRight()
                        .rightTo(17.8f).waitFor(2f) { it.player.box.b > 14.5f && it.player.grounded }
                        .hopR(21.0f, 0.40f).right(3.5f)
                },
            ),
            38 to listOf({
                rightTo(8.5f).waitFor(1f) { it.player.box.cx > 14.0f }.rightTo(22.5f)
                    .leftTo(15.2f).waitFor(1f) { it.player.box.cx < 6.0f }
                    .rightTo(8.5f).waitFor(1f) { it.player.box.cy < 7.5f }
                    .rightTo(15.0f).waitFor(3f) { it.saws.isNotEmpty() && it.saws.first().x < 21.0f }
                    .hopR(16.0f, 0.42f).right(3.5f)
            }),
            39 to listOf({
                rightTo(10.0f).waitFor(3f) { it.player.box.b < 7.0f }
                    .rightTo(16.0f)
                    .waitFor(3f) { it.beams.any { f -> f.lit } }
                    .waitFor(3f) { it.beams.none { f -> f.lit } }
                    .hopR(21.8f, 0.42f).right(4.5f)
            }),
            40 to listOf({
                left(0.65f)
                    .rightUntil { it.player.box.cx <= 22.5f }.rightJump(0.28f).landRight()
                    .rightUntil { it.player.box.cx <= 17.2f }
                    .waitFor(3f) { it.beams.any { f -> f.lit } }
                    .waitFor(3f) { it.beams.none { f -> f.lit } }.wait(0.15f)
                    .rightUntil { it.player.box.cx <= 13.4f }.rightJump(0.24f).landRight()
                    .rightUntil { it.player.box.cx <= 7.6f }.rightJump(0.32f).landRight()
                    .right(3.0f)
            }),
            41 to listOf({
                rightUntil { it.sprung.isNotEmpty() }.waitFor(1f) { it.player.box.cx < 15.0f }
                    .hopR(15.6f, 0.36f).landRight().hopR(21.6f, 0.36f).right(3f)
            }),
            42 to listOf(
                {
                    rightTo(15.2f).waitFor(3f) { it.saws.isNotEmpty() && it.saws.first().y < 12.2f }.right(4f)
                },
                {
                    rightTo(15.2f).waitFor(3f) { it.saws.isNotEmpty() && it.saws.first().y < 12.2f }
                        .rightTo(21.2f).waitFor(3f) { it.saws.size >= 2 && it.saws[1].y < 12.2f }.right(3f)
                },
            ),
            43 to listOf({
                rightUntil { it.player.box.b > 9.5f && it.player.grounded }
                    .hopR(13.0f, 0.42f).landRight()
                    .rightUntil { it.player.box.b > 14.5f && it.player.grounded }
                    .rightTo(23.0f)
                    .waitFor(3f) { it.beams.any { f -> f.lit } }
                    .waitFor(3f) { it.beams.none { f -> f.lit } }.right(3.5f)
            }),
            44 to listOf({
                hopR(5.4f, 0.38f).landRight().hopR(10.0f, 0.38f).landRight()
                    .rightTo(14.5f).waitFor(3f) { it.beams.none { f -> f.lit } }
                    .hopR(15.2f, 0.38f).landRight().hopR(20.2f, 0.38f).right(3f)
            }),
            45 to listOf({
                rightTo(26.5f).waitFor(5f) { it.fake == null }
                    .hopL(18.6f, 0.40f).landLeft().hopL(12.2f, 0.40f).left(2.5f)
            }),
            46 to listOf({
                rightTo(7.4f).waitFor(2f) { it.player.grounded }
                    .rightTo(8.5f).rightJump(0.34f)
                    .rightTo(13.0f).waitFor(2f) { it.player.box.b > 14.5f && it.player.grounded }
                    .rightTo(17.8f).waitFor(2f) { it.player.box.cy < 2.0f && it.player.grounded }
                    .rightTo(21.2f).rightJump(0.32f)
                    .rightTo(25.2f).waitFor(2f) { it.player.box.b > 14.5f && it.player.grounded }
                    .right(3.5f)
            }),
            47 to listOf(
                {
                    rightTo(20.0f).hopR(20.2f, 0.42f).right(3f)
                },
                {
                    rightTo(22.8f).hopR(23.2f, 0.40f).right(3f)
                },
            ),
            48 to listOf({
                rightTo(15.6f)
                    .waitFor(3f) { it.beams.first().lit }
                    .waitFor(3f) { !it.beams.first().lit }.wait(0.20f)
                    .hopR(22.0f, 0.44f).rightTo(28.5f)
                    .waitFor(4f) { it.room == 1 && !it.panning }
                    .rightUntil { it.swapped }.right(0.15f)
                    .leftUntil { it.player.box.cx >= roomX(1, 9.2f) }
                    .waitFor(3f) { it.beams.last().lit }
                    .waitFor(3f) { !it.beams.last().lit }.wait(0.20f)
                    .leftUntil { it.player.box.cx >= roomX(1, 14.8f) }
                    .waitFor(3f) { it.saws.isNotEmpty() && it.saws.first().y < 11.0f }
                    .leftUntil { !it.swapped }.left(0.15f)
                    .rightTo(roomX(1, 20.8f))
                    .waitFor(3f) { it.saws.size >= 2 && it.saws[1].x < roomX(1, 25.0f) }
                    .hopR(roomX(1, 21.4f), 0.42f).right(3.5f)
            }),
        )

        fun play(n: Int, round: Int = 1) =
            DesignRules.play(World4.levels[n - 1], round - 1, SOLUTIONS.getValue(n)[round - 1]).expect(WorldState.WON)
    }

    private fun levelsMap(): Map<Int, Level> = World4.levels.indices.associate { (it + 1) to World4.levels[it] }

    @Test
    fun h2_noNaiveRunnerWins() {
        val v = World4.levels.flatMapIndexed { idx, l ->
            l.rounds.indices.flatMap { r ->
                DesignRules.holdRightWithHopsViolations(l, r).map { "4-${idx + 1} r${r + 1}: $it" }
            }
        }
        assertTrue("H2 naive runs:\n" + v.joinToString("\n"), v.isEmpty())
    }

    @Test
    fun h7_solutionsTolerateHumanSlop() {
        val v = SOLUTIONS.toSortedMap().flatMap { (n, list) ->
            val l = World4.levels[n - 1]
            list.flatMapIndexed { r, s ->
                DesignRules.slopViolations(l, r, s).map { "4-$n r${r + 1}: $it" }
            }
        }
        assertTrue("H7 slop:\n" + v.joinToString("\n"), v.isEmpty())
    }

    @Test
    fun h15_trapsHaveRealTeeth() {
        val v = SOLUTIONS.toSortedMap().flatMap { (n, list) ->
            val l = World4.levels[n - 1]
            list.flatMapIndexed { r, s ->
                DesignRules.teethViolations(l, r, s).map { "4-$n r${r + 1}: $it" }
            }
        }
        assertTrue("H15 teeth:\n" + v.joinToString("\n"), v.isEmpty())
    }

    @Test
    fun h8_cardLintAndPlayedCardsFire() {
        val v = ArrayList<String>()
        for ((n, list) in SOLUTIONS.toSortedMap()) {
            val l = World4.levels[n - 1]
            v += DesignRules.cardLintViolations(l).map { "4-$n cardLint: $it" }
            for ((r, s) in list.withIndex()) {
                val stage = l.rounds[r]
                val bot = DesignRules.play(l, r, s)
                val sprung = bot.world.sprung.map { it.trap }.toSet()
                stage.traps.filter { t -> t.actions.flatMap { it.flat() }.any { it is Action.Play } && t !in sprung }
                    .forEach { v += "4-$n r${r + 1} card trap did not fire: ${it.trigger}" }
            }
        }
        assertTrue("H8/PlayedCards:\n" + v.joinToString("\n"), v.isEmpty())
    }

    @Test
    fun h19_sayLintNoDuplicates() {
        val map = levelsMap()
        val warns = DesignRules.sayNgramWarnings(map)
        warns.forEach { println("H19 warning: $it") }
        val v = DesignRules.sayViolations(map)
        assertTrue("H19 say lint:\n" + v.joinToString("\n"), v.isEmpty())
    }

    @Test
    fun h20_adjacentRoomVariety() {
        val sigs = SOLUTIONS.toSortedMap().mapValues { (n, list) ->
            list.mapIndexed { r, s -> DesignRules.signature(World4.levels[n - 1], s, r) }
        }
        val v = DesignRules.adjacentViolations(sigs)
        assertTrue("H20 adjacent rooms:\n" + v.joinToString("\n"), v.isEmpty())
    }

    @Test
    fun h5_spikePopupQuota() {
        val v = DesignRules.spikeQuotaViolations(levelsMap())
        assertTrue("H5 spike quota:\n" + v.joinToString("\n"), v.isEmpty())
    }

    @Test
    fun h9_rematchesBeatRoundOne() {
        val v = SOLUTIONS.toSortedMap().flatMap { (n, list) ->
            DesignRules.rematchViolations(World4.levels[n - 1], list).map { "4-$n: $it" }
        }
        assertTrue("H9 rematches:\n" + v.joinToString("\n"), v.isEmpty())
    }

    @Test
    fun h17_noFillerDeaths() {
        val v = World4.levels.flatMapIndexed { idx, l ->
            l.rounds.indices.flatMap { r ->
                DesignRules.fillerDeathViolations(l, r).map { "4-${idx + 1} r${r + 1}: $it" }
            }
        }
        assertTrue("H17 filler deaths:\n" + v.joinToString("\n"), v.isEmpty())
    }
}
