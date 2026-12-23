package com.robinrehbein.beveldevil.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.roundToInt

/** Every target of [MephiTimes] against the bot's real runs, so a changed level cannot keep a target that no longer fits. */
class MephiTimesTest {
    private val solutions = listOf(World1DesignTest.ALL_SOLUTIONS, World2DesignTest.SOLUTIONS, World3DesignTest.SOLUTIONS, World4DesignTest.SOLUTIONS)

    /**
     * Registered solutions that prove a round solvable but idle on the way: they wait for something that never comes
     * until the command times out (after 4, 10 or even 60 s). The same routes without that wait, by "world-level-round".
     */
    private val brisk: Map<String, Solution> = mapOf(
        "2-9-1" to {
            waitFor { it.swapped }.leftUntil { World2Rooms.sawAhead(it, 4.4f) }.leftJump(0.35f).landLeft()
                .leftUntil { !it.swapped && it.player.grounded }.leftJump(0.35f).landLeft().leftUntil { it.player.box.cx < 13.6f }.left(1f)
        },
        "4-10-1" to {
            rightUntil { it.swapped }.leftUntil { it.player.box.cx >= 10.3f }.leftJump(0.38f)
                .leftUntil { it.player.box.cx >= 17.3f }.leftJump(0.38f).leftUntil { it.player.box.cx >= 24.3f }.right(2f)
        },
        "4-16-1" to {
            rightTo(13f).waitFor(3f) { it.player.box.cy < 7.2f }.rightTo(roomX(1, 9.0f)).waitFor(3f) { it.beams.none { f -> f.lit } }
                .rightTo(roomX(1, 13.0f)).waitFor(3f) { it.saws.isNotEmpty() && it.saws.first().x < roomX(1, 17.0f) }
                .hopR(roomX(1, 13.6f), 0.42f).landRight().hopR(roomX(1, 21.0f), 0.40f).right(3f)
        },
        "4-23-1" to {
            rightUntil { it.swapped }.leftUntil { it.player.box.cx >= 10.2f }.leftJump(0.42f)
                .leftUntil { it.player.box.cx >= 18.0f }.leftJump(0.38f).leftUntil { it.player.box.cx >= 24.1f }.right(2f)
        },
        "4-31-1" to {
            rightUntil { it.swapped }.leftUntil { it.player.box.cy < 7.5f }.leftUntil { it.player.box.cx >= 25.6f }.right(2f)
        },
        "4-32-1" to {
            rightTo(8.0f).waitFor(2f) { it.player.grounded }.hopR(13.2f, 0.38f).rightTo(roomX(1, 12.2f))
                .waitFor(3f) { it.saws.isNotEmpty() && it.saws.first().x < roomX(1, 16.5f) }.hopR(roomX(1, 12.8f), 0.42f).landRight()
                .rightTo(roomX(1, 19.2f)).waitFor(3f) { it.beams.none { f -> f.lit } }.hopR(roomX(1, 23.0f), 0.38f).right(3f)
        },
        "4-48-1" to {
            rightTo(15.6f).waitFor(3f) { it.beams.first().lit }.waitFor(3f) { !it.beams.first().lit }.wait(0.20f)
                .hopR(22.0f, 0.44f).rightUntil { it.swapped }.right(0.15f)
                .leftUntil { it.player.box.cx >= roomX(1, 9.2f) }.waitFor(3f) { it.beams.last().lit }.waitFor(3f) { !it.beams.last().lit }.wait(0.20f)
                .leftUntil { it.player.box.cx >= roomX(1, 14.8f) }.waitFor(3f) { it.saws.isNotEmpty() && it.saws.first().y < 11.0f }
                .leftUntil { !it.swapped }.left(0.15f)
                .rightTo(roomX(1, 20.8f)).waitFor(3f) { it.saws.size >= 2 && it.saws[1].x < roomX(1, 25.0f) }.hopR(roomX(1, 21.2f), 0.42f).right(3f)
        },
    )

    private class Run(val won: Boolean, val time: Float, val still: Float)

    /** Plays one round. [Run.still]: the longest time Bevel did not move from the spot, whatever keys were held; a fake win is not his fault. */
    private fun play(level: Level, round: Int, solution: Solution, slop: Slop = Slop.NONE): Run {
        var x = 0f; var y = 0f; var since = 0f; var still = 0f
        val watch = Bot.Probe(Bot.Probe.Kind.WAIT, 0f) { b ->
            val w = b.world
            val p = w.player.box
            if (w.fake != null || abs(p.cx - x) > 0.02f || abs(p.cy - y) > 0.02f) { x = p.cx; y = p.cy; since = w.time }
            still = maxOf(still, w.time - since)
            false
        }
        val bot = Bot(level, round, slop, probe = watch).apply(solution)
        return Run(bot.world.state == WorldState.WON, bot.world.stateTime, still)
    }

    private fun solution(i: Int, round: Int): Solution? {
        val w = Worlds.of(i)
        return brisk["${Worlds.label(i)}-${round + 1}"] ?: solutions[w.number - 1][Worlds.local(i)]?.getOrNull(round)
    }

    private fun runs(i: Int, slop: Slop = Slop.NONE) =
        Levels.all[i].rounds.indices.map { r -> play(Levels.all[i], r, solution(i, r) ?: error("${Worlds.label(i)} round ${r + 1} has no bot solution"), slop) }

    private val measured by lazy { Levels.all.indices.map(::runs) }

    /** Milliseconds over all rounds, rounded like the game rounds a run. */
    private fun ms(runs: List<Run>): Int { var t = 0f; for (r in runs) t += r.time; return (t * 100f).roundToInt() * 10 }

    /** The rule every target follows; see [MephiTimes]. */
    private fun target(runs: List<Run>) = ((ms(runs) * 1.15f + 500f * runs.size) / 500f).roundToInt() * 500

    @Test
    fun everyLevelHasATargetThatFitsTheBotsRun() {
        val wrong = ArrayList<String>()
        for ((i, runs) in measured.withIndex()) {
            val label = Worlds.label(i)
            if (runs.any { !it.won }) { wrong += "$label: the bot no longer wins"; continue }
            val now = if (i < MephiTimes.size) MephiTimes.of(i) else 0
            val bot = ms(runs)
            if (now != target(runs)) wrong += "$label: target ${now / 100} should be ${target(runs) / 100} (tenths), the bot needs $bot ms"
            // whatever the rule above says: within reach, and not a gift
            if (target(runs) < bot * 1.1f) wrong += "$label: ${target(runs)} ms leaves no room above the bot's $bot ms"
            if (target(runs) > bot * 1.5f) wrong += "$label: ${target(runs)} ms is a gift, the bot needs $bot ms"
        }
        val table = measured.indices.chunked(16).joinToString("\n") { row -> row.joinToString(", ", postfix = ",") { (target(measured[it]) / 100).toString() } }
        assertTrue(wrong.joinToString("\n") + "\nthe whole table now:\n" + table, wrong.isEmpty())
        assertEquals("one target per campaign level", Levels.all.size, MephiTimes.size)
    }

    /** A solution that waits out a timeout makes a round look slow and its target a gift. */
    @Test
    fun noMeasuredRunStandsAroundForNothing() {
        val idle = measured.flatMapIndexed { i, runs -> runs.mapIndexedNotNull { r, run -> "${Worlds.label(i)}-${r + 1} stands still for %.2f s".format(run.still).takeIf { run.still > MAX_STILL } } }
        assertTrue("add a route without the wait to `brisk`:\n" + idle.joinToString("\n"), idle.isEmpty())
        for (key in brisk.keys) {
            val (world, n, round) = key.split('-').map { it.toInt() }
            val i = Worlds.get(world).firstLevel + n - 1
            val registered = play(Levels.all[i], round - 1, solutions[world - 1].getValue(n)[round - 1])
            assertTrue("$key: the registered solution is just as fast now, drop this one", registered.time > measured[i][round - 1].time + 1f)
        }
    }

    /** Fair for hands: a player who reacts a tenth of a second late every single time (and survives it) still beats Mephi. */
    @Test
    fun aLateReactionStillBeatsAlmostEveryTarget() {
        val late = Levels.all.indices.map { it to runs(it, Slop(time = 0.1f)) }.filter { (_, r) -> r.all { it.won } }
        val slow = late.filter { (i, r) -> !MephiTimes.beaten(i, ms(r)) }.map { (i, r) -> "${Worlds.label(i)} ${ms(r)}>=${MephiTimes.of(i)}" }
        println("late bot: ${late.size} levels survived, too slow in $slow")
        assertTrue("only ${late.size} levels survived", late.size > 140)
        assertTrue("too slow in $slow", slow.size * 50 <= late.size)
    }

    @Test
    fun onlyAFasterTimeBeatsMephi() {
        val target = MephiTimes.of(0)
        assertTrue(MephiTimes.beaten(0, target - 10))
        assertFalse("a tie", MephiTimes.beaten(0, target))
        assertFalse(MephiTimes.beaten(0, target + 10))
        assertFalse("no time yet", MephiTimes.beaten(0, null))
    }

    private companion object {
        /** Longer than any beam, saw or press cycle a round really makes the bot wait for. */
        const val MAX_STILL = 2.75f
    }
}
