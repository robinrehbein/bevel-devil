package com.robinrehbein.beveldevil.game

import java.time.LocalDate
import kotlin.random.Random

/** Gameplay modifier applied to an [EndlessStage] from floor 4 onward. */
enum class EndlessMutator(val title: T, val badge: T, val desc: T) {
    NONE(
        T("Clean", "Pur"),
        T("", ""),
        T("No modifier.", "Kein Modifikator."),
    ),
    MIRROR(
        T("Mirrored", "Gespiegelt"),
        T("MIRROR", "SPIEGEL"),
        T("Room is horizontally mirrored.", "Der Raum ist horizontal gespiegelt."),
    ),
    TURBO(
        T("Turbo", "Turbo"),
        T("TURBO", "TURBO"),
        T("Traps and clocks run faster.", "Fallen und Takte laufen schneller."),
    ),
    GHOST(
        T("Haunted", "Verfolgt"),
        T("GHOST", "GEIST"),
        T("Your last attempt chases you.", "Dein letzter Versuch jagt dich."),
    ),
    BLUFF(
        T("Bluff", "Bluff"),
        T("BLUFF", "BLUFF"),
        T("Mephi deals an extra fakeout.", "Mephi legt noch eine Finte drauf."),
    ),
    FLIP(
        T("Upside Down", "Kopfüber"),
        T("FLIP", "KOPFÜBER"),
        T("The screen turns upside down.", "Der Bildschirm dreht sich auf den Kopf."),
    ),
}

/** One floor generated for an [EndlessRun]. */
data class EndlessStage(
    val floor: Int,
    val level: Level,
    val worldNumber: Int,
    val localLevel: Int,
    val mutator: EndlessMutator,
    val isTemplate: Boolean,
)

/**
 * Portable bot steps produced alongside parameterized [EndlessTemplates] so unit tests can
 * drive [Bot] without pulling test-only classes into main sources.
 */
sealed interface TemplateStep {
    data class RightTo(val x: Float) : TemplateStep
    data class LeftTo(val x: Float) : TemplateStep
    data class HopR(val x: Float, val hold: Float = 0.35f) : TemplateStep
    data class HopL(val x: Float, val hold: Float = 0.35f) : TemplateStep
    data class Right(val seconds: Float) : TemplateStep
    data class Left(val seconds: Float) : TemplateStep
    data class Wait(val seconds: Float) : TemplateStep
    data class WaitGroupLanded(val group: Char, val minOy: Float = 1f) : TemplateStep
    data class WaitGroupRetracted(val group: Char, val peakOy: Float = 3f) : TemplateStep
    data class WaitLaserClear(val id: Char) : TemplateStep
    data class WaitCyBelow(val y: Float) : TemplateStep
    data class RightUntilCyBelow(val y: Float) : TemplateStep
    data class RightUntilGroundedBottom(val minBottom: Float = 14f) : TemplateStep
    data class LeftUntilGroundedBottom(val minBottom: Float = 14f) : TemplateStep
    data class WaitUntilSawAway(val minDist: Float) : TemplateStep
    data class WaitPowered(val id: Char) : TemplateStep
    data class WaitSawAbove(val maxY: Float) : TemplateStep
    data class WaitCooled(val group: Char) : TemplateStep
}

/** Result of instantiating one parameterized [EndlessTemplates] generator. */
data class TemplateResult(
    val level: Level,
    val worldNumber: Int,
    val steps: List<TemplateStep>,
    val localLevel: Int = 0,
)

/**
 * Fourteen parameterized 32x18 procedural trap-room templates for Endless mode.
 * Spawns and doors always stay at `row <= 14` outside touch-control regions, and every
 * template includes at least two real traps so naive runs never win and slop holds.
 */
object EndlessTemplates {
    private val hiddenSpike = Glyph(spike = true, hidden = true)
    private val ceilingSpike = Glyph(spike = true, dir = Dir.DOWN)

    val all: List<(Random) -> TemplateResult> = listOf(
        ::pitGauntlet,
        ::ceilingAmbush,
        ::twoFloorSwitchback,
        ::sawStaircase,
        ::portalBypass,
        ::circuitOrFanRun,
        ::beltFirewallSprint,
        ::thermalRelayBridge,
        ::packetLoop,
        ::heatsinkDash,
        ::kernelDoublePit,
        ::rootBitFlipRun,
        ::ringZeroWindLaser,
        ::ringZeroBlinkerSaw,
    )

    fun pitGauntlet(rng: Random): TemplateResult {
        val sx = rng.nextInt(2, 4)
        val dx = 29
        val p1 = rng.nextInt(7, 9)
        val w1 = 2
        val cX = p1 + 6
        val p2 = cX + 6
        val w2 = 2
        val targetDoorCol = p2 + 3

        val level = Level(
            name = T("Pitfall Run", "Grubenlauf"),
            intro = T("Mind the floor. All of it.", "Achte auf den Boden. Den ganzen."),
            hint = T("Let the slab drop, then chase the fleeing door.", "Lass den Block fallen, dann der fliehenden Tür nach."),
            traps = listOf(
                trap(Trigger.PastX(p1 - 1.8f), Action.Play(Card.COLLAPSE), Action.Fall('a')),
                trap(Trigger.PastX(cX - 3.6f), Action.Play(Card.HEADBUTT), Action.Fall('c')),
                trap(Trigger.PastX(p2 - 1.6f), Action.Fall('b')),
                trap(Trigger.PastX(24.5f), Action.Play(Card.SHY_DOOR), Action.DoorTo(targetDoorCol, 14, speed = 22f)),
            ),
        ) {
            border(); floor()
            fill(1..cX + 2, 1..6)
            fill(p1 until p1 + w1, 15..17, 'a')
            fill(cX..cX + 1, 7..8, 'c')
            fill(p2 until p2 + w2, 15..17, 'b')
            put(sx, 14, 'P')
            put(dx, 14, 'D')
        }

        val steps = listOf(
            TemplateStep.HopR(p1 - 1.1f, 0.36f),
            TemplateStep.RightTo(cX - 2.8f),
            TemplateStep.WaitGroupLanded('c', minOy = 4f),
            TemplateStep.HopR(cX - 1.1f, 0.42f),
            TemplateStep.HopR(p2 - 1.1f, 0.36f),
            TemplateStep.RightTo(26.2f),
            TemplateStep.LeftTo(targetDoorCol - 0.2f),
        )
        return TemplateResult(level, worldNumber = 1, steps = steps)
    }

    fun ceilingAmbush(rng: Random): TemplateResult {
        val sx = rng.nextInt(2, 4)
        val dx = rng.nextInt(28, 30)
        val x1 = rng.nextInt(8, 10)
        val x2 = x1 + 6
        val pX = x2 + 6
        val sX = pX + 5

        val level = Level(
            name = T("Ceiling Ambush", "Deckensturz"),
            intro = T("Look up. Or don't.", "Schau nach oben. Oder auch nicht."),
            hint = T("Bait the spikes, then wait for the lift back up.", "Stacheln locken, dann kurz warten."),
            legend = mapOf('C' to ceilingSpike, 'B' to hiddenSpike),
            traps = listOf(
                trap(Trigger.PastX(x1 - 4.0f), Action.Play(Card.HEADBUTT), Action.Fall('a')),
                trap(Trigger.PastX(x2 - 4.0f), Action.Move('C', 0f, 8.5f, 26f)),
                trap(Trigger.PastX(x2 - 4.0f), Action.Move('C', 0f, -8.5f, 14f), delay = 0.85f),
                trap(Trigger.PastX(pX - 1.5f), Action.Play(Card.COLLAPSE), Action.Fall('b')),
                trap(Trigger.Airborne(pX - 1.2f, pX + 2.4f), Action.Play(Card.SPIKE_SEED), Action.Show('B')),
            ),
        ) {
            border(); floor()
            fill(6..26, 1..5)
            fill(x1..x1 + 1, 4..5, 'a')
            fill(x2..x2 + 2, 3..5, 'C')
            fill(pX..pX + 1, 15..17, 'b')
            put(sX, 14, 'B')
            put(sx, 14, 'P')
            put(dx, 14, 'D')
        }

        val steps = listOf(
            TemplateStep.RightTo(x1 - 2.6f),
            TemplateStep.WaitGroupLanded('a', minOy = 7f),
            TemplateStep.HopR(x1 - 1.6f, 0.45f),
            TemplateStep.RightTo(x2 - 2.6f),
            TemplateStep.WaitGroupRetracted('C', peakOy = 3f),
            TemplateStep.HopR(pX - 1.1f, 0.36f),
            TemplateStep.HopR(sX - 1.3f, 0.36f),
            TemplateStep.RightTo(dx + 1.1f),
        )
        return TemplateResult(level, worldNumber = 1, steps = steps)
    }

    fun twoFloorSwitchback(rng: Random): TemplateResult {
        val sx = rng.nextInt(2, 4)
        val dx = rng.nextInt(3, 6)
        val p1 = rng.nextInt(8, 12)
        val uPit = rng.nextInt(15, 18)
        val cUpper = rng.nextInt(8, 10)

        val level = Level(
            name = T("Upper Switchback", "Kehrtwende"),
            intro = T("Upstairs is shorter. Allegedly.", "Obenrum ist kürzer. Angeblich."),
            hint = T("Climb the right wall, then watch the ceiling.", "Rechts hoch, dann auf die Decke achten."),
            traps = listOf(
                trap(Trigger.PastX(p1 - 1.6f), Action.Play(Card.COLLAPSE), Action.Fall('a')),
                trap(Trigger.Zone(uPit + 2.0f, 5f, uPit + 5.0f, 10f), Action.Fall('d')),
                trap(Trigger.Zone(cUpper + 2.2f, 5f, cUpper + 5.0f, 10f), Action.Play(Card.HEADBUTT), Action.Fall('e')),
            ),
        ) {
            border(); floor()
            fill(p1..p1 + 1, 15..17, 'a')
            // Gentle 1-tile stairs up right (4 tiles wide each, no overhang over 25..30)
            fill(19..22, 14..14)
            fill(23..26, 13..14)
            fill(27..30, 11..14)
            // Upper floor at row 10 (1 tile up from 27..30's y=11, gap 25..26 = 2 tiles)
            fill(1..24, 10..10)
            fill(uPit..uPit + 1, 10..10, 'd')
            fill(cUpper..cUpper + 1, 1..2, 'e')
            put(sx, 14, 'P')
            put(dx, 9, 'D')
        }

        val steps = listOf(
            TemplateStep.HopR(p1 - 1.1f, 0.34f),
            TemplateStep.HopR(17.2f, 0.34f),
            TemplateStep.HopR(21.2f, 0.34f),
            TemplateStep.HopR(25.2f, 0.42f),
            TemplateStep.HopL(28.2f, 0.40f),
            TemplateStep.HopL(uPit + 3.1f, 0.36f),
            TemplateStep.LeftTo(cUpper + 3.8f),
            TemplateStep.WaitGroupLanded('e', minOy = 5f),
            TemplateStep.HopL(cUpper + 3.4f, 0.45f),
            TemplateStep.LeftTo(dx - 0.2f),
        )
        return TemplateResult(level, worldNumber = 1, steps = steps)
    }

    fun sawStaircase(rng: Random): TemplateResult {
        val sx = rng.nextInt(2, 4)
        val dx = rng.nextInt(3, 6)
        val p1 = rng.nextInt(5, 7)
        val sawSpeed = 4.5f + rng.nextFloat() * 1.2f
        val hiddenBridge = Glyph(spike = false, hidden = true)

        val level = Level(
            name = T("Saw Staircase", "Sägentreppe"),
            intro = T("Mind the steps. And the teeth.", "Achtung, Stufen. Und Zähne."),
            hint = T("Climb right, then hop the gaps and saws going left.", "Rechts hoch, dann links über Lücke und Sägen."),
            legend = mapOf('x' to hiddenBridge),
            start = listOf(
                Action.PathSaw(sawSpeed, 20.0f to 11.4f, 20.0f to 3.5f, delay = 0.2f),
            ),
            traps = listOf(
                trap(Trigger.PastX(p1 - 1.5f), Action.Play(Card.COLLAPSE), Action.Fall('p')),
                trap(Trigger.Zone(26f, 5f, 30f, 10f), Action.Show('x')),
                trap(Trigger.Zone(26f, 5f, 30f, 10f), Action.Play(Card.DEVIL_SAW), Action.Saw(33.5f, 9.6f, -8.5f, 0f), delay = 0.3f),
                trap(Trigger.Zone(17.5f, 5f, 21.5f, 9f), Action.Fall('b')),
                trap(Trigger.Zone(10f, 5f, 13f, 9f), Action.Saw(1.5f, 8.3f, 8.5f, 0f)),
            ),
        ) {
            border(); floor()
            fill(p1..p1 + 1, 15..17, 'p')
            // Wide 1-tile stepped staircase up right
            fill(10..13, 14..14)
            fill(14..17, 13..14)
            fill(18..21, 12..14)
            fill(22..25, 11..14)
            fill(26..30, 10..14)
            // Upper walkway back left (row 9) with hidden bridge 'x'
            fill(22..24, 9..9, 'x')
            fill(16..21, 9..9)
            fill(14..14, 9..9, 'b')
            fill(2..13, 9..9)
            put(sx, 14, 'P')
            put(dx, 8, 'D')
        }

        val steps = listOf(
            TemplateStep.HopR(p1 - 1.1f, 0.34f),
            TemplateStep.HopR(8.5f, 0.34f),
            TemplateStep.HopR(12.6f, 0.34f),
            TemplateStep.RightTo(16.0f),
            TemplateStep.WaitUntilSawAway(minDist = 1.6f),
            TemplateStep.HopR(16.6f, 0.34f),
            TemplateStep.HopR(20.6f, 0.34f),
            TemplateStep.HopR(24.6f, 0.34f),
            TemplateStep.HopL(27.8f, 0.42f),
            TemplateStep.LeftTo(22.0f),
            TemplateStep.WaitUntilSawAway(minDist = 1.6f),
            TemplateStep.HopL(17.1f, 0.45f),
            TemplateStep.HopL(10.5f, 0.45f),
            TemplateStep.LeftTo(dx - 0.2f),
        )
        return TemplateResult(level, worldNumber = 1, steps = steps)
    }

    fun portalBypass(rng: Random): TemplateResult {
        val sx = rng.nextInt(2, 4)
        val dx = rng.nextInt(3, 6)
        val p1 = rng.nextInt(9, 13)
        val lX = rng.nextInt(20, 23)
        val uPit = rng.nextInt(12, 15)
        val pIn = rng.nextInt(26, 29)

        val level = Level(
            name = T("Port Redirect", "Port-Umleitung"),
            intro = T("Packet routed upstairs.", "Paket nach oben umgeleitet."),
            hint = T("Take the port, wait for the firewall, hop the hole.", "Durchs Portal, auf den Laser warten, Loch überspringen."),
            start = listOf(
                Action.Portal('a', pIn to 14, 28 to 8, twoWay = false),
            ),
            traps = listOf(
                trap(Trigger.PastX(p1 - 1.5f), Action.Play(Card.COLLAPSE), Action.Fall('f')),
                trap(
                    Trigger.Zone(24f, 5f, 29.5f, 9f),
                    Action.Laser('L', lX to 1, lX to 8, on = 0.7f, off = 1.6f, delay = 0.1f),
                ),
                trap(Trigger.Zone(uPit + 2.0f, 5f, uPit + 4.5f, 9f), Action.Fall('g')),
            ),
        ) {
            border(); floor()
            fill(p1..p1 + 1, 15..17, 'f')
            fill(2..29, 9..9)
            fill(uPit..uPit + 1, 9..9, 'g')
            put(sx, 14, 'P')
            put(dx, 8, 'D')
        }

        val steps = listOf(
            TemplateStep.HopR(p1 - 1.1f, 0.36f),
            TemplateStep.RightTo(pIn + 0.5f),
            TemplateStep.LeftTo(lX + 1.8f),
            TemplateStep.WaitLaserClear('L'),
            TemplateStep.HopL(uPit + 3.1f, 0.36f),
            TemplateStep.LeftTo(dx - 0.2f),
        )
        return TemplateResult(level, worldNumber = 2, steps = steps)
    }

    fun circuitOrFanRun(rng: Random): TemplateResult {
        val sx = 2
        val dx = 29
        val p1 = 4
        val wallX = 14
        val fanX = 10
        val padX = rng.nextInt(8, 10)
        val fanSpeed = 8.0f + rng.nextFloat() * 0.9f
        val heatRise = 1.0f + rng.nextFloat() * 0.4f
        val rX = 21
        val hX = 25

        val level = Level(
            name = T("Airflow Trace", "Lüfterbahn"),
            intro = T("Kill the trace, ride the fan, jump the short.", "Leitung trennen, hochwehen, Kurzschluss meiden."),
            hint = T("Hit the pad before the fan, then hop the dead rail.", "Erst den Schalter, dann über die tote Schiene."),
            legend = mapOf('C' to Glyph(spike = true)),
            start = listOf(
                Action.Circuit('C', on = true),
                Action.Circuit('r', on = true),
                Action.Pad('1', at = padX to 14, circuits = "C", mode = PadMode.OFF),
                Action.Fan('f', at = fanX to 15, dir = Dir.UP, reach = 12, speed = fanSpeed, width = 3),
                Action.Heat('h', rise = heatRise),
            ),
            traps = listOf(
                trap(Trigger.PastX(p1 - 1.5f), Action.Play(Card.COLLAPSE), Action.Fall('p')),
                trap(Trigger.Zone(wallX + 0.8f, 4f, wallX + 3.5f, 14.5f), Action.Play(Card.SHORT_CIRCUIT), Action.Power('r', false)),
                trap(Trigger.PastX(hX - 2.0f), Action.Play(Card.OVERCLOCKED), Action.HeatSpike('h', 1.0f)),
            ),
        ) {
            border(); floor()
            fill(p1..p1 + 1, 15..17, 'p')
            // Dividing wall with gap at rows 4..8
            fill(wallX..wallX, 1..3)
            fill(wallX..wallX, 4..8, 'C')
            fill(wallX..wallX, 9..14)
            // Elevated landing shelf behind the gap
            put(wallX + 1, 9, '#')
            // Copper rail bridge over 3-tile pit
            fill(rX..rX + 2, 15..17, '.')
            fill(rX..rX + 2, 15..15, 'r')
            // Heated floor tiles before door
            fill(hX..hX + 1, 15..17, 'h')
            put(sx, 14, 'P')
            put(dx, 14, 'D')
        }

        val steps = listOf(
            TemplateStep.HopR(p1 - 1.1f, 0.28f),
            TemplateStep.RightTo(fanX + 1.2f),
            TemplateStep.WaitCyBelow(8.2f),
            TemplateStep.RightUntilGroundedBottom(14f),
            TemplateStep.HopR(rX - 1.1f, 0.38f),
            TemplateStep.HopR(hX - 1.1f, 0.30f),
            TemplateStep.RightTo(dx + 1.1f),
        )
        return TemplateResult(level, worldNumber = 3, steps = steps)
    }

    fun beltFirewallSprint(rng: Random): TemplateResult {
        val sx = rng.nextInt(2, 4)
        val dx = 29
        val p1 = rng.nextInt(6, 8)
        val lX = p1 + 5
        val bX = lX + 2
        val p2 = bX + 5
        val cX = p2 + 5

        val level = Level(
            name = T("Bus Reversal", "Bus-Umkehr"),
            intro = T("Traffic flows both ways today.", "Heute herrscht Gegenverkehr."),
            hint = T("Clear the firewall, fight the reversed bus, bait the slab.", "Laser abwarten, gegen das Band springen, Block locken."),
            start = listOf(
                Action.Laser('L', lX to 1, lX to 14, on = 0.75f, off = 1.6f, delay = 0.15f),
                Action.Belt('b', 3.2f),
            ),
            traps = listOf(
                trap(Trigger.PastX(p1 - 1.6f), Action.Play(Card.COLLAPSE), Action.Fall('a')),
                trap(Trigger.PastX(bX + 2.0f), Action.Play(Card.BACKDRAFT), Action.Belt('b', -5.5f)),
                trap(Trigger.PastX(p2 - 1.6f), Action.Fall('p')),
                trap(Trigger.PastX(cX - 3.2f), Action.Play(Card.HEADBUTT), Action.Fall('c')),
            ),
        ) {
            border(); floor()
            fill(lX + 2..28, 1..5)
            fill(p1..p1 + 1, 15..17, 'a')
            fill(bX..bX + 4, 15..15, 'b')
            fill(p2..p2 + 1, 15..17, 'p')
            fill(cX..cX + 1, 6..7, 'c')
            put(sx, 14, 'P')
            put(dx, 14, 'D')
        }

        val steps = listOf(
            TemplateStep.HopR(p1 - 1.1f, 0.36f),
            TemplateStep.RightTo(lX - 1.8f),
            TemplateStep.WaitLaserClear('L'),
            TemplateStep.HopR(p2 - 1.1f, 0.40f),
            TemplateStep.RightTo(cX - 2.4f),
            TemplateStep.WaitGroupLanded('c', minOy = 4f),
            TemplateStep.HopR(cX - 1.1f, 0.42f),
            TemplateStep.RightTo(dx + 1.1f),
        )
        return TemplateResult(level, worldNumber = 2, steps = steps)
    }

    fun thermalRelayBridge(rng: Random): TemplateResult {
        val sx = rng.nextInt(2, 4)
        val dx = 29
        val p1 = rng.nextInt(5, 7)
        val r1 = p1 + 5
        val hX = r1 + 5
        val cX = hX + 5
        val p2 = cX + 4

        val level = Level(
            name = T("Clocked Bus", "Taktbrücke"),
            intro = T("Mind the clock cycle. And the heat.", "Achte auf den Takt. Und die Hitze."),
            hint = T("Cross on the clock, hop the hot plate, bait the ceiling block.", "Im Takt rüber, Heizplatte überspringen, Block locken."),
            start = listOf(
                Action.Circuit('a', on = true),
                Action.Clock('a', on = 1.5f, off = 1.0f, phase = 1.6f),
                Action.Heat('h', rise = 1.2f),
            ),
            traps = listOf(
                trap(Trigger.PastX(p1 - 1.5f), Action.Play(Card.COLLAPSE), Action.Fall('p')),
                trap(Trigger.PastX(hX - 2.0f), Action.Play(Card.OVERCLOCKED), Action.HeatSpike('h', 1.0f)),
                trap(Trigger.PastX(cX - 3.2f), Action.Play(Card.HEADBUTT), Action.Fall('c')),
                trap(Trigger.PastX(p2 - 1.5f), Action.Fall('b')),
            ),
        ) {
            border(); floor()
            fill(r1 + 4..28, 1..5)
            fill(p1..p1 + 1, 15..17, 'p')
            fill(r1..r1 + 2, 15..17, '.')
            fill(r1..r1 + 2, 15..15, 'a')
            fill(hX..hX + 1, 15..17, 'h')
            fill(cX..cX + 1, 6..7, 'c')
            fill(p2..p2 + 1, 15..17, 'b')
            put(sx, 14, 'P')
            put(dx, 14, 'D')
        }

        val steps = listOf(
            TemplateStep.HopR(p1 - 1.1f, 0.34f),
            TemplateStep.RightTo(r1 - 1.6f),
            TemplateStep.WaitPowered('a'),
            TemplateStep.HopR(hX - 1.1f, 0.34f),
            TemplateStep.RightTo(cX - 2.4f),
            TemplateStep.WaitGroupLanded('c', minOy = 4f),
            TemplateStep.HopR(cX - 1.1f, 0.42f),
            TemplateStep.HopR(p2 - 1.1f, 0.36f),
            TemplateStep.RightTo(dx + 1.1f),
        )
        return TemplateResult(level, worldNumber = 3, steps = steps, localLevel = 33)
    }

    fun packetLoop(rng: Random): TemplateResult {
        val sx = rng.nextInt(2, 4)
        val dx = rng.nextInt(3, 5)
        val p1 = rng.nextInt(7, 10)
        val bX = p1 + 4
        val pIn = rng.nextInt(26, 29)
        val uPit = rng.nextInt(19, 22)
        val cX = rng.nextInt(11, 13)
        val sX = 7

        val level = Level(
            name = T("Packet Loop", "Paketschleife"),
            intro = T("Express lane to the upper deck.", "Express-Spur ins Oberdeck."),
            hint = T("Ride the bus into the port, then dodge the pit, slab, and spike.", "Über Band und Portal hoch, dann Grube, Block und Stachel meiden."),
            legend = mapOf('S' to hiddenSpike),
            start = listOf(
                Action.Belt('b', 3.5f),
                Action.Portal('1', pIn to 14, 28 to 8, twoWay = false),
            ),
            traps = listOf(
                trap(Trigger.PastX(p1 - 1.6f), Action.Play(Card.COLLAPSE), Action.Fall('a')),
                trap(Trigger.Zone(uPit + 2.0f, 5f, uPit + 5.0f, 9f), Action.Play(Card.COLLAPSE), Action.Fall('g')),
                trap(Trigger.Zone(cX + 2.0f, 5f, cX + 5.5f, 9f), Action.Play(Card.HEADBUTT), Action.Fall('c')),
                trap(Trigger.Zone(cX - 2.0f, 5f, cX + 1.0f, 9f), Action.Play(Card.SPIKE_SEED), Action.Show('S')),
            ),
        ) {
            border(); floor()
            fill(p1..p1 + 1, 15..17, 'a')
            fill(bX..bX + 5, 15..15, 'b')
            fill(2..29, 9..9)
            fill(uPit..uPit + 1, 9..9, 'g')
            fill(cX..cX + 1, 1..2, 'c')
            put(sX, 8, 'S')
            put(sx, 14, 'P')
            put(dx, 8, 'D')
        }

        val steps = listOf(
            TemplateStep.HopR(p1 - 1.1f, 0.36f),
            TemplateStep.RightTo(pIn + 1.5f),
            TemplateStep.HopL(uPit + 3.1f, 0.36f),
            TemplateStep.LeftTo(cX + 3.8f),
            TemplateStep.WaitGroupLanded('c', minOy = 4f),
            TemplateStep.HopL(cX + 3.3f, 0.44f),
            TemplateStep.HopL(sX + 2.1f, 0.36f),
            TemplateStep.LeftTo(dx - 1.2f),
        )
        return TemplateResult(level, worldNumber = 2, steps = steps)
    }

    fun heatsinkDash(rng: Random): TemplateResult {
        val sx = 2
        val dx = 29
        val p1 = rng.nextInt(4, 6)
        val padX = p1 + 4
        val wallX = padX + 3
        val bX = wallX + 2
        val kX = bX + 3
        val hX = kX + 2
        val p2 = hX + 6

        val level = Level(
            name = T("Thermal Sprint", "Hitzesprint"),
            intro = T("Flip the breaker. Chill the floor.", "Schalter umlegen. Boden kühlen."),
            hint = T("Hit the pad to cut the trace and power the rail, cool the hot floor on the heatsink, then hop the exit pit.", "Schalter treten für Wand und Schiene, am Kühlkörper die heiße Platte kühlen, dann über die letzte Grube."),
            legend = mapOf('T' to Glyph(spike = true)),
            start = listOf(
                Action.Circuit('T', on = true),
                Action.Circuit('a', on = false),
                Action.Pad('1', at = padX to 14, circuits = "Ta", mode = PadMode.TOGGLE),
                Action.Heat('h', rise = 1.6f, cool = 6f),
                Action.Heatsink('k', cools = "h"),
            ),
            traps = listOf(
                trap(Trigger.PastX(p1 - 1.5f), Action.Play(Card.COLLAPSE), Action.Fall('p')),
                trap(Trigger.PastX(bX + 1.0f), Action.Play(Card.OVERCLOCKED), Action.HeatSpike('h', 1.0f)),
                trap(Trigger.PastX(p2 - 1.5f), Action.Fall('b')),
            ),
        ) {
            border(); floor()
            fill(p1..p1 + 1, 15..17, 'p')
            fill(wallX..wallX, 1..10)
            fill(wallX..wallX, 11..14, 'T')
            fill(bX..bX + 2, 15..17, '.')
            fill(bX..bX + 2, 15..15, 'a')
            fill(kX..kX + 1, 15..17, 'k')
            fill(hX..hX + 4, 15..17, 'h')
            fill(p2..p2 + 1, 15..17, 'b')
            put(sx, 14, 'P')
            put(dx, 14, 'D')
        }

        val steps = listOf(
            TemplateStep.HopR(p1 - 1.1f, 0.34f),
            TemplateStep.RightTo(kX + 1.0f),
            TemplateStep.WaitCooled('h'),
            TemplateStep.HopR(p2 - 1.1f, 0.36f),
            TemplateStep.RightTo(dx + 1.1f),
        )
        return TemplateResult(level, worldNumber = 3, steps = steps)
    }

    /** World 4 (ROOT #): double collapse + ceiling slab + reactive exit pit. */
    fun kernelDoublePit(rng: Random): TemplateResult {
        val sx = rng.nextInt(2, 4)
        val dx = 29
        val p1 = rng.nextInt(6, 9)
        val p2 = p1 + rng.nextInt(5, 7)
        val cX = p2 + 5
        val p3 = cX + 4

        val level = Level(
            name = T("Kernel Panic", "Kernel Panic"),
            intro = T("Floor warranty expired on boot.", "Bodengarantie beim Booten abgelaufen."),
            hint = T("Hop both opening pits, bait the falling ceiling block, then hop the last pit.", "Spring über beide Gruben, lock den Deckenblock und spring über die letzte Grube."),
            traps = listOf(
                trap(Trigger.PastX(p1 - 1.5f), Action.Play(Card.COLLAPSE), Action.Fall('a')),
                trap(Trigger.PastX(p2 - 1.5f), Action.Fall('b')),
                trap(Trigger.PastX(cX - 3.6f), Action.Play(Card.HEADBUTT), Action.Fall('c')),
                trap(Trigger.PastX(p3 - 1.5f), Action.Fall('d')),
            ),
        ) {
            border(); floor()
            fill(p2 + 2..28, 1..6)
            fill(p1..p1 + 1, 15..17, 'a')
            fill(p2..p2 + 1, 15..17, 'b')
            fill(cX..cX + 1, 7..8, 'c')
            fill(p3..p3 + 1, 15..17, 'd')
            put(sx, 14, 'P')
            put(dx, 14, 'D')
        }

        val steps = listOf(
            TemplateStep.HopR(p1 - 1.1f, 0.34f),
            TemplateStep.HopR(p2 - 1.1f, 0.34f),
            TemplateStep.RightTo(cX - 2.4f),
            TemplateStep.WaitGroupLanded('c', minOy = 4f),
            TemplateStep.HopR(cX - 1.1f, 0.42f),
            TemplateStep.HopR(p3 - 1.1f, 0.36f),
            TemplateStep.RightTo(dx + 1.1f),
        )
        return TemplateResult(level, worldNumber = 4, steps = steps)
    }

    /** World 4 (ROOT #): pad bit-flips wall into bridge, then a timed laser, ceiling slab, and late pit guard the exit. */
    fun rootBitFlipRun(rng: Random): TemplateResult {
        val sx = rng.nextInt(2, 4)
        val dx = 29
        val p1 = rng.nextInt(5, 7)
        val padX = p1 + 4
        val wallX = padX + 3
        val bX = wallX + 2
        val laserX = bX + 4
        val cX = laserX + 3
        val p2 = cX + 3

        val level = Level(
            name = T("Root Escalation", "Root-Eskalation"),
            intro = T("Flip the bit. Dodge the packet filter.", "Bit kippen. Paketfilter ausweichen."),
            hint = T("Hit the pad to swap the wall and bridge, pass the laser, bait the slab, and hop the exit pit.", "Schalter treten, Laser passieren, Block locken und über die letzte Grube springen."),
            legend = mapOf('T' to Glyph(spike = true)),
            start = listOf(
                Action.Circuit('T', on = true),
                Action.Circuit('a', on = false),
                Action.Pad('1', at = padX to 14, circuits = "Ta", mode = PadMode.TOGGLE),
                Action.Laser('L', from = laserX to 1, to = laserX to 14, on = 0.85f, off = 1.4f, phase = 0.3f),
            ),
            traps = listOf(
                trap(Trigger.PastX(p1 - 1.5f), Action.Play(Card.COLLAPSE), Action.Fall('p')),
                trap(Trigger.Pressed('1'), Action.Play(Card.BIT_FLIP)),
                trap(Trigger.PastX(cX - 3.2f), Action.Play(Card.HEADBUTT), Action.Fall('c')),
                trap(Trigger.PastX(p2 - 1.5f), Action.Fall('q')),
            ),
        ) {
            border(); floor()
            fill(laserX + 1..28, 1..6)
            fill(p1..p1 + 1, 15..17, 'p')
            fill(wallX..wallX, 1..10)
            fill(wallX..wallX, 11..14, 'T')
            fill(bX..bX + 2, 15..17, '.')
            fill(bX..bX + 2, 15..15, 'a')
            fill(cX..cX + 1, 7..8, 'c')
            fill(p2..p2 + 1, 15..17, 'q')
            put(sx, 14, 'P')
            put(dx, 14, 'D')
        }

        val steps = listOf(
            TemplateStep.HopR(p1 - 1.1f, 0.34f),
            TemplateStep.RightTo(laserX - 2.0f),
            TemplateStep.WaitLaserClear('L'),
            TemplateStep.RightTo(cX - 2.1f),
            TemplateStep.WaitGroupLanded('c', minOy = 4f),
            TemplateStep.HopR(cX - 1.1f, 0.42f),
            TemplateStep.HopR(p2 - 1.1f, 0.36f),
            TemplateStep.RightTo(dx + 1.1f),
        )
        return TemplateResult(level, worldNumber = 4, steps = steps)
    }

    /** World 4 Act 3 (ROOT_ZERO): headwind fan + collapsing pit + cycling laser + ceiling slab + exit pit. */
    fun ringZeroWindLaser(rng: Random): TemplateResult {
        val sx = rng.nextInt(2, 4)
        val dx = 29
        val p1 = rng.nextInt(6, 8)
        val fanX = p1 + 5
        val laserX = fanX + 3
        val cX = laserX + 4
        val p2 = cX + 6

        val level = Level(
            name = T("Zero Draft", "Null-Wind"),
            intro = T("Ring Zero gusts ahead. Lean in.", "Ring-Null-Böen voraus. Dagegenhalten."),
            hint = T("Leap the opening pit against the gust, time the beam, bait the ceiling block, and clear the exit gap.", "Überspring die erste Grube im Wind, pass den Strahl ab, lock den Deckenblock und nimm den Schlussspalt."),
            start = listOf(
                Action.Fan('f', at = fanX to 12, dir = Dir.LEFT, reach = 10, speed = 2.0f, width = 3),
                Action.Laser('L', from = laserX to 1, to = laserX to 14, on = 0.85f, off = 1.55f),
                Action.Power('L', false),
            ),
            traps = listOf(
                trap(Trigger.PastX(p1 - 1.5f), Action.Play(Card.COLLAPSE), Action.Fall('a')),
                trap(Trigger.PastX(p1 + 1.5f), Action.Play(Card.SHORT_CIRCUIT), Action.Power('L', true), Action.FanSet('f', 2.8f)),
                trap(Trigger.PastX(cX - 3.4f), Action.Play(Card.HEADBUTT), Action.Fall('c')),
                trap(Trigger.PastX(p2 - 1.5f), Action.Fall('b')),
            ),
        ) {
            border(); floor()
            fill(laserX + 1..28, 1..6)
            fill(p1..p1 + 1, 15..17, 'a')
            fill(cX..cX + 1, 7..8, 'c')
            fill(p2..p2 + 1, 15..17, 'b')
            put(sx, 14, 'P')
            put(dx, 14, 'D')
        }

        val steps = listOf(
            TemplateStep.HopR(p1 - 1.1f, 0.44f),
            TemplateStep.RightTo(laserX - 2.0f),
            TemplateStep.WaitLaserClear('L'),
            TemplateStep.RightTo(cX - 2.4f),
            TemplateStep.WaitGroupLanded('c', minOy = 4f),
            TemplateStep.HopR(cX - 1.8f, 0.42f),
            TemplateStep.HopR(p2 - 1.3f, 0.36f),
            TemplateStep.RightTo(dx + 1.1f),
        )
        return TemplateResult(level, worldNumber = 4, steps = steps, localLevel = 33)
    }

    /** World 4 Act 3 (ROOT_ZERO): clocked copper rail straight into a vertical bobbing saw and exit pit. */
    fun ringZeroBlinkerSaw(rng: Random): TemplateResult {
        val sx = rng.nextInt(2, 4)
        val dx = 29
        val p1 = rng.nextInt(5, 7)
        val bX = p1 + 5
        val sawX = bX + 7
        val p2 = sawX + 5

        val level = Level(
            name = T("Zero Pendulum", "Null-Pendel"),
            intro = T("Clocked rail straight into a vertical blade.", "Getakteter Steg direkt in eine Pendelklinge."),
            hint = T("Clear the first hole, time the copper rail, dash under the rising saw, and leap the final pit.", "Nimm das erste Loch, pass die Kupferschiene ab, schlüpf unter der steigenden Säge durch und spring über die Schlussgrube."),
            start = listOf(
                Action.Circuit('r', on = true),
                Action.Clock('r', on = 1.6f, off = 1.0f, phase = 1.6f),
            ),
            traps = listOf(
                trap(Trigger.PastX(p1 - 1.5f), Action.Play(Card.COLLAPSE), Action.Fall('a')),
                trap(Trigger.PastX(sawX - 4.2f), Action.Play(Card.DEVIL_SAW), Action.PathSaw(2.4f, (sawX + 0.5f) to 14.5f, (sawX + 0.5f) to 11.8f, delay = 1.1f, r = 0.50f)),
                trap(Trigger.PastX(p2 - 1.6f), Action.Fall('q')),
            ),
        ) {
            border(); floor()
            fill(p1..p1 + 1, 15..17, 'a')
            fill(bX..bX + 2, 15..17, '.')
            fill(bX..bX + 2, 15..15, 'r')
            fill(sawX - 1..sawX + 1, 1..13)
            fill(sawX..sawX, 11..13, '.')
            fill(p2..p2 + 1, 15..17, 'q')
            put(sx, 14, 'P')
            put(dx, 14, 'D')
        }

        val steps = listOf(
            TemplateStep.HopR(p1 - 1.1f, 0.34f),
            TemplateStep.RightTo(bX - 1.6f),
            TemplateStep.WaitPowered('r'),
            TemplateStep.RightTo(sawX - 2.2f),
            TemplateStep.WaitSawAbove(12.2f),
            TemplateStep.HopR(p2 - 1.3f, 0.36f),
            TemplateStep.RightTo(dx + 1.1f),
        )
        return TemplateResult(level, worldNumber = 4, steps = steps, localLevel = 33)
    }
}

/**
 * Stateful generator and progression tracker for one Endless (or Daily) run.
 * Deterministic for a given [seed], [isDaily], and [allowMotion].
 */
class EndlessRun(
    val seed: Long,
    val isDaily: Boolean = false,
    val allowMotion: Boolean = false,
    /** Starting ISO date key for Daily runs (captured once so midnight rollovers keep the run's date). */
    val dateKey: String = if (isDaily) dailyDateKey() else "",
) {
    private data class PoolEntry(
        val id: String,
        val worldNumber: Int,
        val localLevel: Int,
        val level: Level,
    )

    private val rng = Random(seed)
    private val campaignPool: List<PoolEntry> = buildCampaignPool()
    private val recentIds = ArrayDeque<String>()
    private val recentTemplates = ArrayDeque<Int>()

    var floor: Int = 1
        private set
    var cleared: Int = 0
        private set
    var lives: Int = START_LIVES
        private set
    var continued: Boolean = false
        private set
    val dead: Boolean get() = lives <= 0
    var current: EndlessStage
        private set

    init {
        current = generateStage(1)
    }

    /** Decrements lives on death; returns true if lives remain (can respawn), false when run is over. */
    fun onDeath(): Boolean {
        if (lives > 0) lives--
        return !dead
    }

    /**
     * Advances to the next floor on stage clear. Grants +1 life up to [MAX_LIVES] every
     * [BONUS_EVERY] clears and returns true if a bonus life was earned.
     */
    fun onClear(): Boolean {
        if (dead) return false
        cleared++
        val bonus = cleared % BONUS_EVERY == 0 && lives < MAX_LIVES
        if (bonus) lives++
        floor++
        current = generateStage(floor)
        return bonus
    }

    /** Uses the once-per-run continue when dead; sets [continued] = true and [lives] = 1. */
    fun applyContinue(): Boolean {
        if (!dead || continued) return false
        continued = true
        lives = 1
        return true
    }

    private fun generateStage(targetFloor: Int): EndlessStage {
        val maxWorld = when {
            targetFloor <= 3 -> 2
            targetFloor <= 6 -> 3
            else -> 4
        }
        val useTemplate = targetFloor % TEMPLATE_INTERVAL == 0
        val baseEntry: PoolEntry
        val isTemplate: Boolean
        if (useTemplate) {
            val tiered = EndlessTemplates.all.indices.filter { TEMPLATE_WORLDS[it] <= maxWorld && it !in recentTemplates }
            val candidates = tiered.ifEmpty { EndlessTemplates.all.indices.filter { it !in recentTemplates } }
            val idx = candidates[rng.nextInt(candidates.size)]
            recentTemplates.addLast(idx)
            while (recentTemplates.size > TEMPLATE_COOLDOWN) recentTemplates.removeFirst()
            val tpl = EndlessTemplates.all[idx](rng)
            baseEntry = PoolEntry("T-$idx", tpl.worldNumber, tpl.localLevel, tpl.level)
            isTemplate = true
        } else {
            val tiered = campaignPool.filter { it.worldNumber <= maxWorld && it.id !in recentIds }
            val pool = tiered.ifEmpty { campaignPool.filter { it.id !in recentIds } }.ifEmpty { campaignPool }
            baseEntry = pool[rng.nextInt(pool.size)]
            recentIds.addLast(baseEntry.id)
            while (recentIds.size > ANTI_REPEAT_WINDOW) recentIds.removeFirst()
            isTemplate = false
        }

        val mutator = pickMutator(targetFloor, baseEntry.level)
        val mutatedLevel = applyMutator(baseEntry.level, mutator, baseEntry.worldNumber)
        return EndlessStage(
            floor = targetFloor,
            level = mutatedLevel,
            worldNumber = baseEntry.worldNumber,
            localLevel = baseEntry.localLevel,
            mutator = mutator,
            isTemplate = isTemplate,
        )
    }

    private fun pickMutator(targetFloor: Int, level: Level): EndlessMutator {
        if (targetFloor < MUTATOR_START_FLOOR) return EndlessMutator.NONE
        val chance = when {
            targetFloor <= 6 -> 0.50f
            targetFloor <= 10 -> 0.70f
            targetFloor <= 14 -> 0.85f
            else -> 1.0f
        }
        if (rng.nextFloat() >= chance) return EndlessMutator.NONE

        val tierPool = when {
            targetFloor <= 6 -> listOf(EndlessMutator.MIRROR, EndlessMutator.BLUFF)
            targetFloor <= 10 -> listOf(EndlessMutator.MIRROR, EndlessMutator.BLUFF, EndlessMutator.TURBO, EndlessMutator.GHOST)
            else -> listOf(EndlessMutator.MIRROR, EndlessMutator.BLUFF, EndlessMutator.TURBO, EndlessMutator.GHOST, EndlessMutator.FLIP)
        }
        val eligible = tierPool.filter { m -> isMutatorEligible(m, level) }
        return if (eligible.isEmpty()) EndlessMutator.NONE else eligible[rng.nextInt(eligible.size)]
    }

    private fun isMutatorEligible(m: EndlessMutator, level: Level): Boolean {
        val actions = allActions(level)
        return when (m) {
            EndlessMutator.NONE -> true
            EndlessMutator.MIRROR -> true
            EndlessMutator.TURBO -> isTurboSafe(actions)
            EndlessMutator.GHOST -> actions.none { it is Action.Ghost || it is Action.FakeWin || it is Action.Undo }
            EndlessMutator.BLUFF -> actions.none { it is Action.Bluff }
            EndlessMutator.FLIP -> actions.none {
                it is Action.Gravity || it is Action.Flip || it is Action.Roll || it is Action.Swap || it is Action.FakeWin
            }
        }
    }

    private fun isTurboSafe(actions: List<Action>): Boolean {
        val fastChase = actions.any { it is Action.Chase && it.speed >= 6.5f }
        if (fastChase && actions.any { it is Action.Belt }) return false
        if (actions.any { it is Action.Chase && it.speed >= Physics.RUN }) return false
        return actions.none { a ->
            when (a) {
                is Action.Blink -> a.on < 0.7f || a.off < 0.7f
                is Action.Clock -> a.on < 0.7f || a.off < 0.7f
                is Action.Laser -> a.off > 0f && a.off < 10f && (a.on < 0.7f || a.off < 0.7f)
                else -> false
            }
        }
    }

    private fun applyMutator(level: Level, mutator: EndlessMutator, worldNumber: Int): Level = when (mutator) {
        EndlessMutator.NONE -> level
        EndlessMutator.MIRROR -> level.mirrored()
        EndlessMutator.TURBO -> level.tempoScaled(TURBO_FACTOR)
        EndlessMutator.GHOST -> withExtraTrap(
            level,
            Trap(Trigger.After(0.05f), listOf(Action.Ghost(delay = 0.8f))),
        )
        EndlessMutator.BLUFF -> {
            val cards = when (worldNumber) {
                1 -> listOf(Card.COLLAPSE, Card.SPIKE_SEED, Card.SHY_DOOR, Card.HEADBUTT, Card.DEVIL_SAW, Card.CRUMBLE)
                2 -> listOf(Card.COLLAPSE, Card.SPIKE_SEED, Card.SHY_DOOR, Card.HEADBUTT, Card.DEVIL_SAW, Card.CRUMBLE, Card.BACKDRAFT)
                3 -> listOf(Card.COLLAPSE, Card.SPIKE_SEED, Card.HEADBUTT, Card.SHORT_CIRCUIT, Card.OVERCLOCKED, Card.BACKDRAFT, Card.THROTTLE)
                else -> listOf(Card.COLLAPSE, Card.SPIKE_SEED, Card.HEADBUTT, Card.DEVIL_SAW, Card.SHORT_CIRCUIT, Card.OVERCLOCKED, Card.BACKDRAFT, Card.UNDO, Card.STALKER)
            }
            val card = cards[rng.nextInt(cards.size)]
            withExtraTrap(level, Trap(Trigger.After(1.45f), listOf(Action.Bluff(card))))
        }
        EndlessMutator.FLIP -> withExtraTrap(
            level,
            Trap(Trigger.After(0.75f), listOf(Action.Flip(seconds = 999f))),
        )
    }

    private fun withExtraTrap(level: Level, extra: Trap): Level {
        val srcGrid = level.map.grid
        return Level(
            name = level.name,
            intro = level.intro,
            legend = level.legend,
            traps = level.traps + extra,
            start = level.start,
            hint = level.hint,
            rooms = level.rooms,
        ) {
            for (y in srcGrid.indices) {
                for (x in srcGrid[y].indices) grid[y][x] = srcGrid[y][x]
            }
        }
    }

    private fun buildCampaignPool(): List<PoolEntry> {
        val out = ArrayList<PoolEntry>()
        for (worldInfo in Worlds.all) {
            worldInfo.levels.forEachIndexed { idx, base ->
                val localLevel = idx + 1
                if (worldInfo.number == 1 && localLevel <= 2) return@forEachIndexed
                base.rounds.forEachIndexed { rIdx, round ->
                    if (round.rooms != 1) return@forEachIndexed
                    if (!allowMotion && round.usesMotion) return@forEachIndexed
                    if (allActions(round).any { it is Action.PauseTrap }) return@forEachIndexed
                    out += PoolEntry(
                        id = "C-${worldInfo.number}-$localLevel-$rIdx",
                        worldNumber = worldInfo.number,
                        localLevel = localLevel,
                        level = round,
                    )
                }
            }
        }
        return out
    }

    private fun allActions(level: Level): List<Action> =
        (level.start + level.traps.flatMap { it.actions }).flatMap { it.flat() }

    companion object {
        const val START_LIVES = 5
        const val MAX_LIVES = 5
        const val BONUS_EVERY = 5
        private const val ANTI_REPEAT_WINDOW = 12
        private const val TEMPLATE_INTERVAL = 3
        private const val TEMPLATE_COOLDOWN = 5
        private const val MUTATOR_START_FLOOR = 4
        private const val TURBO_FACTOR = 1.22f
        private val TEMPLATE_WORLDS = intArrayOf(1, 1, 1, 1, 2, 3, 2, 3, 2, 3, 4, 4, 4, 4)

        fun dailySeed(date: LocalDate = LocalDate.now()): Long {
            var z = date.toEpochDay() * -0x61c8864680b583ebL + 0x424556454C444556L
            z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
            z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
            return z xor (z ushr 31)
        }

        fun dailyDateKey(date: LocalDate = LocalDate.now()): String = date.toString()
    }
}
