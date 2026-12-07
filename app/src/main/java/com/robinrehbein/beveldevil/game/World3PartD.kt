package com.robinrehbein.beveldevil.game

import com.robinrehbein.beveldevil.game.Action.Belt
import com.robinrehbein.beveldevil.game.Action.BitFlip
import com.robinrehbein.beveldevil.game.Action.Blink
import com.robinrehbein.beveldevil.game.Action.Chase
import com.robinrehbein.beveldevil.game.Action.Circuit
import com.robinrehbein.beveldevil.game.Action.Clock
import com.robinrehbein.beveldevil.game.Action.DoorTo
import com.robinrehbein.beveldevil.game.Action.Extend
import com.robinrehbein.beveldevil.game.Action.FakeWin
import com.robinrehbein.beveldevil.game.Action.Fall
import com.robinrehbein.beveldevil.game.Action.Heat
import com.robinrehbein.beveldevil.game.Action.HeatSpike
import com.robinrehbein.beveldevil.game.Action.Heatsink
import com.robinrehbein.beveldevil.game.Action.Hide
import com.robinrehbein.beveldevil.game.Action.Laser
import com.robinrehbein.beveldevil.game.Action.Move
import com.robinrehbein.beveldevil.game.Action.Pad
import com.robinrehbein.beveldevil.game.Action.PathSaw
import com.robinrehbein.beveldevil.game.Action.Play
import com.robinrehbein.beveldevil.game.Action.Power
import com.robinrehbein.beveldevil.game.Action.Saw
import com.robinrehbein.beveldevil.game.Action.Say
import com.robinrehbein.beveldevil.game.Action.Show
import com.robinrehbein.beveldevil.game.Action.Toggle
import com.robinrehbein.beveldevil.game.Trigger.After
import com.robinrehbein.beveldevil.game.Trigger.Airborne
import com.robinrehbein.beveldevil.game.Trigger.AtDoor
import com.robinrehbein.beveldevil.game.Trigger.BeforeX
import com.robinrehbein.beveldevil.game.Trigger.Heated
import com.robinrehbein.beveldevil.game.Trigger.Idle
import com.robinrehbein.beveldevil.game.Trigger.Landed
import com.robinrehbein.beveldevil.game.Trigger.PastX
import com.robinrehbein.beveldevil.game.Trigger.Pressed
import com.robinrehbein.beveldevil.game.Trigger.Touch
import com.robinrehbein.beveldevil.game.Trigger.Zone

/**
 * World 3, act 2, block D (levels 25-32: Cooling Tower, Hot Wire, Wall Socket, Break Time, Thermostat, Burn-in Test, Pit Stop,
 * Thermal Runaway), rebuilt under the V2 level design (docs/LEVEL_DESIGN_V2.md, section 8). The bot solutions are in the test sources
 * ([World3RoomsD]).
 */
object World3PartD {
    val levels: List<Level> = listOf(

        // 25 — a cooling tower in three floors, run down and back along belts (R10 transport, U12 the belts turn around). You start on the
        // roof on the right (the exhaust: it roasts whoever leans on its far wall) and run off its left end onto the second floor, whose plates are cooler
        // than they look until you land: one flares, so do not run on it, hop it. Off its left end you drop onto the ground belts, which wait
        // idle at a walking pace and carry you to the door; the first wakes up running the wrong way as you drop, and turns around as you reach its end and pushes you back into the spikes in the corner: hop onto the next belt, which
        // turns around too, under a ceiling of spikes you cannot hop high under. Low hops all the way to the door. Belts only push whoever stands on them.
        Level(
            name = T("Cooling Tower", "Kühlturm"),
            intro = T("Conveyor tour of the tower. Hold on to nothing.", "Förderband-Tour durch den Turm. Nichts festhalten."),
            start = listOf(Belt('c', 2f), Belt('b', 2f)),
            traps = listOf(
                trap(Landed(12f, 24f), Play(Card.OVERCLOCKED), HeatSpike('a', 0.8f), say("Floor two runs the heating. Cooling tower, I know.", "Etage zwei heizt. Ist ein Kühlturm, ich weiß.")),
                trap(Zone(1f, 10.4f, 8.5f, 12.3f), Belt('c', -4f), say("Belt one woke up on the wrong side of the bed.", "Band eins ist mit dem falschen Fuß aufgestanden."), delay = 0.35f),
                trap(Zone(9f, 9f, 10.4f, 12.3f), Belt('c', -12f), say("Belt one: change of plans. Yours.", "Band eins: Planänderung. Deine.")),
                trap(Zone(29.8f, 0f, 31f, 2.2f), HeatSpike('r', 1f), say("The roof is the exhaust. Nobody leans on the exhaust.", "Das Dach ist der Abluftschacht. An den lehnt sich keiner."), delay = 0.4f),
                trap(Zone(17f, 9f, 18.4f, 12.3f), Belt('b', -12f), say("Belt two read the memo.", "Band zwei hat das Memo gelesen.")),
            ),
            hint = T("Belts only push whoever stands on them. In the air you are your own boss, but mind the ceiling.", "Bänder schieben nur, wer auf ihnen steht. In der Luft bist du dein eigener Chef, aber Vorsicht, die Decke."),
        ) {
            border(); floor(12)
            fill(23..30, 2..3); fill(28..30, 2..2, 'r')
            fill(7..24, 6..7); fill(7..24, 6..6, 'a')
            fill(1..10, 12..12, 'c'); fill(11..30, 12..12, 'b')
            fill(1..1, 11..11, '^'); fill(16..24, 8..9, 'v')
            spawn(24, 1); door(29, 11)
        },

        // 26 — two lanes of live copper and one cable that has opinions (U13, a trap room). Lower lane: as you pass the first post a tripwire
        // arms itself ahead of you at ankle height (hop it), and as you touch down behind it the lane ahead flashes for a moment (let it).
        // Up onto the block at the far end, where a beam sweeps the top a moment after you land (do not admire the view), the hot
        // step (it is hotter than it looks) and back along the upper lane to the door in its middle: a cable hangs over the way, cold until
        // you come up, then it warms up for a moment right in front of the door (wait before it, not under it).
        Level(
            name = T("Hot Wire", "Heißer Draht"),
            intro = T("Mind the cable. It minds you.", "Achte auf das Kabel. Es achtet auf dich."),
            start = listOf(Heat('j', rise = 1.1f), Laser('c', 13 to 1, 13 to 8), Power('c', false)),
            traps = listOf(
                trap(PastX(6.5f), Laser('a', 12 to 14, 13 to 14, on = 99f, delay = 0.55f), say("Tripwire. Self-assembling.", "Stolperdraht. Selbstmontierend.")),
                trap(Landed(14.2f, 17.5f), Laser('b', 19 to 14, 22 to 14, on = 0.6f, off = 60f, delay = 0.25f), say("Landing light. It lights the way. Briefly. Wait for it.", "Landebeleuchtung. Sie leuchtet den Weg. Kurz. Warte drauf.")),
                trap(Landed(24.5f, 31f), Laser('d', 25 to 12, 30 to 12, on = 0.6f, off = 60f, delay = 0.95f), say("Rooftop scan. Please do not pose.", "Dach-Scan. Bitte nicht posieren.")),
                trap(Airborne(18.5f, 21.5f), HeatSpike('j', 0.75f), say("The step heats up while you are in the air. A hot seat.", "Die Stufe heizt, während du in der Luft bist. Ein heißer Stuhl.")),
                trap(Zone(17.5f, 7f, 20f, 9.2f), Play(Card.BIOS), Power('c', true), say("The cable is warming up. Take a seat. Not under it.", "Das Kabel läuft warm. Setz dich. Nicht darunter.")),
                trap(Zone(17.5f, 7f, 20f, 9.2f), Power('c', false), delay = 1.6f),
            ),
            hint = T("The wire only wakes up once you pass it. The cable on the upper lane takes a moment: let it.", "Der Draht wacht erst auf, wenn du vorbei bist. Das Kabel oben braucht einen Moment: gönn es ihm."),
        ) {
            border(); floor()
            fill(1..19, 9..10)
            fill(25..30, 13..14); fill(20..23, 11..11)
            fill(20..23, 11..11, 'j')
            spawn(); door(12, 8)
        },

        // 27 ★ — a breather with one gag: the floor is a power strip, and the strip has to boot. As you come up to it, Mephi pulls the plug: the first
        // two pieces go dark and boot (wait for the first). The moment you step on, the rest of the strip, lit a second ago, goes dark too and powers
        // up again piece by piece, left to right, like a runway lighting up (run with the wave; each of those pieces goes dark again behind you),
        // and the last plates before the door have been overclocked while you were busy looking down (hop them).
        Level(
            name = T("Wall Socket", "Steckdose"),
            intro = T("Surge protector: installed.", "Überspannungsschutz: eingebaut."),
            start = listOf(Heat('f', rise = 0.8f, cool = 6f)),
            traps = listOf(
                trap(PastX(21.6f), Play(Card.THROTTLE), Heat('f', rise = 0.8f, cool = 6f), HeatSpike('f', 0.85f), say("Overvoltage! It was a feature request.", "Überspannung! Das war ein Feature-Wunsch.")),
                trap(
                    PastX(3.2f),
                    Clock('a', on = 99f, off = 99f, phase = 197.4f), Clock('b', on = 99f, off = 99f, phase = 197.07f),
                    say("Power saving: the strip is off. Boot sequence: 1... 2...", "Stromsparmodus: Die Leiste ist aus. Hochfahren: 1... 2..."),
                ),
                trap(
                    Touch('a'),
                    Clock('c', on = 1.2f, off = 99f, phase = 99.7f), Clock('d', on = 1.2f, off = 99f, phase = 99.37f), Clock('e', on = 1.2f, off = 99f, phase = 99.04f),
                    say("3... 4... 5... The rest reboots as you step on. Do keep up.", "3... 4... 5... Der Rest startet neu, sobald du drauftrittst. Bleib dran."),
                ),
            ),
            hint = T("The strip boots from the left, one piece after the other. Start when the first one lights up.", "Die Leiste fährt von links hoch, Stück für Stück. Los, wenn das erste leuchtet."),
        ) {
            border(); floor()
            bridge(6..8, 'a'); bridge(9..11, 'b'); bridge(12..14, 'c'); bridge(15..16, 'd'); bridge(17..20, 'e')
            fill(23..25, 15..15, 'f')
            spawn(); door()
        },

        // 28 — the break room (U7, a trap room): you start on a shelf and drop to the floor, which has two deep dips, each a hot plate with a
        // heatsink on a step at its far end to sit on. As you land a fan blade comes in along the floor at ankle height; the dips are the one
        // place it cannot reach: sit on the heatsink while it passes overhead. The moment you sit down a second blade crawls out of the wall of
        // the dip at the height of the bench: climb out as soon as the first has gone by. The second bench is the same, with the blades coming
        // from both sides.
        // Rematch: the break is over. The benches are filled in, the dips are only three wide (hop them, a blade patrols the bottom of each)
        // and the blades from the front fly at head height now: waiting under one is fine, hopping into one is the end of you, so each hop waits
        // for the blade to be well past. The way out is a staircase of three steps instead of the floor, and a last blade comes down it at
        // whoever stops on the middle step.
        Level(
            name = T("Break Time", "Pause"),
            intro = T("Take a seat on the heatsink. Relax.", "Setz dich auf den Kühlkörper. Entspann dich."),
            start = listOf(Heat('h', rise = 1.3f), Heat('g', rise = 1.3f), Heatsink('k', cools = "hg"), Heatsink('l', cools = "hg")),
            traps = listOf(
                trap(Landed(8f, 12.9f), Play(Card.DEVIL_SAW), Saw(28.5f, 12.4f, -9f, 0f), say("A blade! It rotates. On the floor.", "Ein Blatt! Es dreht sich. Am Boden.")),
                trap(Zone(17f, 13.8f, 19f, 15.1f), PathSaw(3.2f, 11f to 14.4f, 18.4f to 14.4f), say("Fans have more than one blade.", "Lüfter haben mehr als ein Blatt.")),
                trap(Zone(25f, 13.8f, 27f, 15.1f), Saw(30.5f, 12.4f, -9f, 0f), PathSaw(2.6f, 20f to 14.4f, 26.4f to 14.4f), say("Second bench, second blades. I do the seating plan.", "Zweite Bank, zweite Blätter. Ich mache den Sitzplan.")),
                trap(Landed(26.8f, 31f), PathSaw(7f, 29.5f to 12.2f, 29.5f to 15.5f), say("And the toaster by the door. It pops when it is ready, not when you are.", "Und der Toaster an der Tür. Er springt, wenn er so weit ist, nicht wenn du es bist.")),
            ),
            hint = T("The dips are the one place the blades cannot reach. Sit on the heatsink, and do not stay.", "Die Mulden sind der einzige Ort, den die Blätter nicht erreichen. Setz dich auf den Kühlkörper, aber bleib nicht."),
            rematch = listOf(
                Round(
                    T("Break is over. The benches are decoration now.", "Pause vorbei. Die Bänke sind jetzt Deko."),
                    hint = T("Do not sit down in there. Cross the dips in the air, and let each high blade go by first.", "Setz dich da unten nicht hin. Spring über die Mulden, und lass erst das hohe Blatt vorbei."),
                    start = listOf(Heat('h', rise = 1.3f), Heat('g', rise = 1.3f)),
                    traps = listOf(
                        trap(
                            Landed(6f, 12f), Play(Card.DEVIL_SAW), Heat('h', rise = 0.5f), Heat('g', rise = 0.5f), Saw(15.5f, 10.9f, -9.5f, 0f),
                            PathSaw(3.2f, 13.2f to 14.4f, 15.4f to 14.4f),
                            say("Staff meeting in the break room. Blades only.", "Teambesprechung im Pausenraum. Nur Blätter."),
                        ),
                        trap(Landed(16f, 19f), Saw(25f, 10.9f, -9.5f, 0f), PathSaw(3.2f, 21.2f to 14.4f, 23.4f to 14.4f), say("Second shift, same height. Ergonomics is a lifestyle.", "Zweite Schicht, gleiche Höhe. Ergonomie ist ein Lebensstil.")),
                        trap(Landed(24f, 26.5f), Saw(33f, 12.4f, -8f, 0f), say("One more for the stairs. Hop, do not queue.", "Noch eins für die Treppe. Hüpf, nicht anstellen.")),
                        trap(Landed(27.6f, 30f), Saw(33f, 8.4f, -8f, 0f), say("And one down the stairs. Up is the only way past it.", "Und eins die Treppe runter. Nur nach oben kommst du dran vorbei."), delay = 0.3f),
                    ),
                ) {
                    fill(5..6, 5..6, '.')
                    fill(16..18, 13..15); fill(24..26, 13..15)
                    fill(26..27, 11..12); fill(28..29, 9..12); fill(30..30, 7..12); door(30, 6)
                },
            ),
        ) {
            border(); floor(13)
            fill(1..6, 5..6)
            pit(13..18, 13); fill(13..18, 16..17); fill(13..16, 16..16, 'h'); fill(17..18, 15..15, 'k')
            pit(21..26, 13); fill(21..26, 16..17); fill(21..24, 16..16, 'g'); fill(25..26, 15..15, 'l')
            spawn(2, 4); door(30, 12)
        },

        // 29 — a puzzle room (R2 the hold switch, U15 the help is the trap): a thermostat in three settings. You start in the middle of a crawl
        // space under a low roof; the door is up on the roof at the far left, and the crawl space under it is a dead end set to 'roast' (the
        // obvious way there is the bait). The floor heating in the crawl comes on as you pass (keep moving), and the only way up is a hatch
        // of copper in the roof at the far right that is open only while you stand on the pad beneath it: stand on it, jump straight up (the
        // copper cannot close on you in the gap); the press drops a slab through the hatch for whoever stays. On the roof the way leads back
        // left over a radiator that comes on as you come (keep moving), and the door is behind a wall of copper that a second pad opens for as
        // long as you stand on it, on a plate that is the thermostat itself: step on and walk straight off it into the wall.
        Level(
            name = T("Thermostat", "Thermostat"),
            intro = T("The wall has a thermostat. Somewhere.", "Die Wand hat ein Thermostat. Irgendwo."),
            start = listOf(
                Circuit('w'), Pad('1', at = 27 to 14, circuits = "w", mode = PadMode.HOLD),
                Circuit('n'), Pad('2', at = 5 to 12, circuits = "n", mode = PadMode.HOLD),
                Heat('c', rise = 1.5f), Heat('r', rise = 1.5f), Heat('p', rise = 1.5f), Heat('h', rise = 1.5f),
            ),
            traps = listOf(
                trap(Zone(1f, 13.5f, 5.5f, 15.2f), HeatSpike('h', 1f), say("This end of the crawl space is set to 'roast'. The door is upstairs.", "Dieses Ende des Kriechkellers steht auf 'Braten'. Die Tür ist oben."), delay = 0.3f),
                trap(Zone(19.3f, 13.5f, 23f, 15.2f), HeatSpike('c', 0.5f), say("Floor heating: on. Lingering: off.", "Fußbodenheizung: an. Herumstehen: aus.")),
                trap(Zone(13f, 11f, 15.7f, 13f), HeatSpike('r', 0.5f), say("The roof is a radiator. Of course it is.", "Das Dach ist ein Heizkörper. Natürlich.")),
                trap(Pressed('2'), HeatSpike('p', 0.8f), say("Thermostat: set to 'leave'. Step off.", "Thermostat: auf 'Geh weiter' gestellt. Runter da.")),
                trap(Pressed('1'), Play(Card.CRUMBLE), Blink('k', on = 0.45f, off = 0.6f), say("Thermostat: set to 'flicker'. The floor under the pad agrees.", "Thermostat: auf 'Flackern' gestellt. Der Boden unter dem Knopf auch."), delay = 0.1f),
            ),
            hint = T("The pad opens the hatch above it for as long as you stand on it. Jump straight up, and do not stand on anything warm.", "Der Knopf öffnet die Luke über ihm, solange du draufstehst. Spring senkrecht hoch, und bleib auf nichts Warmem stehen."),
        ) {
            border(); floor()
            fill(1..30, 13..13); fill(26..28, 13..13, 'w'); fill(28..28, 14..14)
            fill(19..22, 15..15, 'c'); fill(1..4, 15..15, 'h')
            fill(13..15, 13..13, 'r'); fill(5..6, 13..13, 'p')
            fill(3..4, 1..12, 'n')
            pit(25..27); fill(25..27, 15..15, 'k')
            spawn(14, 14); door(2, 12)
        },

        // 30 — the burn-in test (U14, a trap room: the lie is the spikes). An arch: a staircase up to a shelf, along the shelf and off its end to
        // the floor, where the way to the door leads back left underneath it. The second step sinks under you (climb on), a pin comes along the
        // shelf at you (hop it), and as you land on the floor a pin sets off behind you. Across the lane lie a pair of spikes: they are a test
        // pattern and sink after you land, and whoever hops them by reflex lands on the plate behind them, which flares for whoever is in the
        // air.
        // Rematch: the test pattern is real this time. Round 1's wait for the spikes to sink is the end of you: hop them (the plate stays cold).
        // The pattern has moved a tile, the first step sinks instead of the second, and the pin behind you does not wait.
        Level(
            name = T("Burn-in Test", "Einbrenntest"),
            intro = T("Stress test: walk to the door. Easy.", "Stresstest: lauf zur Tür. Ganz leicht."),
            legend = mapOf('Q' to Glyph(spike = true, dir = Dir.LEFT), 'R' to Glyph(spike = true, dir = Dir.LEFT)),
            start = listOf(Heat('t', rise = 0.8f, cool = 6f)),
            traps = listOf(
                trap(Landed(4.6f, 7f), Play(Card.SINKING), Move('f', 0f, 2f, 0.9f), say("Step two failed the stress test. Keep climbing.", "Stufe zwei ist durch den Stresstest gefallen. Weiterklettern.")),
                trap(Zone(15.5f, 7f, 17.5f, 9.2f), Move('Q', -15f, 0f, 5f), say("A test pin. It runs the shelf in the other direction.", "Ein Prüfstift. Er läuft das Regal in der Gegenrichtung ab.")),
                trap(Landed(25f, 30f), Move('R', -16f, 0f, 5f), say("Test pattern: spikes. Just kidding. Mostly. Also, a pin.", "Testbild: Stacheln. War ein Scherz. Fast. Und ein Stift."), delay = 0.6f),
                trap(Landed(25f, 30f), Hide('S'), delay = 1.3f),
                trap(Zone(19.6f, 11.6f, 22.6f, 13.7f), HeatSpike('t', 1f), say("Surprise! The test pattern has a second layer. A warm one.", "Überraschung! Das Testbild hat eine zweite Ebene. Eine warme.")),
            ),
            hint = T("The spikes in the lane are only a test pattern: let them sink, do not hop them. The pin behind you is slow.", "Die Stacheln in der Gasse sind nur ein Testbild: lass sie versinken, spring nicht drüber. Der Stift hinter dir ist langsam."),
            rematch = listOf(
                Round(
                    T("The test pattern is real this time. Probably.", "Diesmal ist das Testbild echt. Wahrscheinlich."),
                    hint = T("The spikes stay, and the floor before them flares: hop both from well back. The first step is the soft one.", "Die Stacheln bleiben, und der Boden davor glüht auf: spring über beides, mit Anlauf. Die erste Stufe ist die weiche."),
                    start = listOf(Heat('u', rise = 0.8f, cool = 6f)),
                    traps = listOf(
                        trap(Landed(2.6f, 5f), Play(Card.SINKING), Move('g', 0f, 2f, 0.9f), say("Round two: the first step failed too.", "Runde zwei: Die erste Stufe ist auch durchgefallen.")),
                        trap(Zone(15.5f, 7f, 17.5f, 9.2f), Move('Q', -15f, 0f, 5f), say("Same test pin. Same direction. Different test.", "Gleicher Prüfstift. Gleiche Richtung. Anderer Test.")),
                        trap(Landed(25f, 30f), Move('R', -16f, 0f, 5f), say("The pin behind you does not wait for spikes to sink.", "Der Stift hinter dir wartet nicht, bis Stacheln versinken."), delay = 0.6f),
                        trap(Zone(20.6f, 13.6f, 22.8f, 15.2f), HeatSpike('u', 1f), say("New test layer: the floor in front. Burn-in means burn-in.", "Neue Testebene: der Boden davor. Einbrennen heißt einbrennen.")),
                    ),
                ) {
                    fill(3..4, 13..14, 'g'); fill(5..6, 11..11, '#'); fill(21..22, 15..15, 'u')
                    put(19, 14, '.'); put(20, 14, 'S')
                },
            ),
        ) {
            border(); floor()
            fill(3..4, 13..14); fill(5..6, 12..14); fill(5..6, 11..11, 'f')
            fill(7..24, 9..10); fill(7..7, 11..14)
            put(23, 8, 'Q'); put(30, 14, 'R')
            fill(19..19, 14..14, 'S'); fill(16..17, 15..15, 't')
            spawn(2, 14); door(12, 14)
        },

        // 31 — a puzzle room (R11 cool the chips, R5 two floors, U3 the crane walks with you). The floor beyond a two-tile heatsink is a chip under load that
        // heats all the time. The moment you touch the heatsink the chip jumps to full heat and the crane above it starts to walk after you and comes down
        // on whoever is still there a moment later (stand just long enough to cool, then cross; running over the sink is not enough). A second crane hangs
        // over the first tile of the chip and falls on whoever stops there. Out of the chip lane, on to a step: a crane comes down on it a moment after you
        // land (keep going), back left onto a shelf, up onto a block that is the second heatsink (a second chip, a second crane that falls on whoever
        // stays), over the chip on the shelf and up one step to the door (in the middle of the room, not above the start).
        Level(
            name = T("Pit Stop", "Boxenstopp"),
            intro = T("Grab a heatsink. They're all trustworthy.", "Nimm ruhig einen Kühlkörper. Alle vertrauenswürdig."),
            start = listOf(
                Heat('c', rise = 1.3f, load = true), Heatsink('k', cools = "c"),
                Heat('d', rise = 1.0f, load = true), Heatsink('l', cools = "d"),
            ),
            traps = listOf(
                trap(Touch('k'), Play(Card.STALKER), Chase('s', 6f, left = 4f, right = 16f), HeatSpike('c', 1f), say("The crane is a stalker. Not a very good one.", "Der Kran ist ein Verfolger. Kein besonders guter.")),
                trap(Touch('k'), Move('s', 0f, 12.6f, 22f), delay = 0.9f),
                trap(Zone(12.6f, 13f, 13.6f, 15.2f), Move('y', 0f, 12.6f, 30f), say("Pit lane rule one: do not stand in the pit lane.", "Boxengassen-Regel eins: nicht in der Boxengasse stehen.")),
                trap(Landed(26f, 31f), Move('u', 0f, 11f, 22f), say("Pit crew: tyres changed, ceiling lowered.", "Boxencrew: Reifen gewechselt, Decke gesenkt."), delay = 0.5f),
                trap(Touch('l'), Move('t', 0f, 7f, 22f), say("Second heatsink. Second crane. Same warranty.", "Zweiter Kühlkörper. Zweiter Kran. Gleiche Garantie."), delay = 0.8f),
            ),
            hint = T("The heatsink cools the chip only while you stand on it. Stay just long enough: the crane follows you.", "Der Kühlkörper kühlt den Chip nur, solange du draufstehst. Bleib nur kurz: Der Kran folgt dir."),
        ) {
            border(); floor()
            fill(9..10, 15..15, 'k'); fill(12..20, 15..15, 'c')
            fill(14..24, 11..12); fill(19..22, 9..10); fill(19..22, 9..9, 'l'); fill(16..18, 11..11, 'd')
            fill(14..15, 9..10); fill(10..13, 7..8)
            fill(27..30, 13..14)
            fill(9..11, 1..1, 's'); fill(19..22, 1..1, 't'); fill(27..30, 1..1, 'u'); fill(12..13, 1..1, 'y')
            spawn(1, 14); door(14, 8)
        },

        // 32 — act finale (R11 cool the chip, R1 a pad; U17 heat, U2 the ceiling, U18 the room goes on, twice). Room one: a live wall of copper stands where the plateau
        // ends, and the way on is a chip floor. A staircase of three steps leads up to the plateau; the pad on its far edge cuts the wall, and the same press starts the
        // chip heating and lets a slab of insulation drop onto it: wait for it to land, hop it, and run across before the chip is lethal. At the door the end turns out
        // not to be one: the wall breaks open and the door slips into the next room. Room two: warm plates under a ceiling that is the next to fall (they are the
        // trigger: stop behind them, let the slab land, hop it), and at the door the wall breaks open again. Room three: a plate that is overclocked while you are in
        // the air (clear it), and the coolant pump throws its impeller along the floor at you (hop it), then the door.
        // Rematch: emergency shutdown. The plateau is gone, the roof over the way is a hot chip (no jumping under it), and the floor chip is under load from the
        // start: cool it on the heatsink under the roof, then run, and stop for the insulation that drops in front of you. In room two the ceiling falls on whoever runs
        // under it, and the last plates glow up as you take off; room three as before, with a second hot plate.
        Level(
            name = T("Thermal Runaway", "Thermische Flucht"),
            intro = T("Act two finale. Everything is hot. Including me.", "Finale, Akt zwei. Alles ist heiß. Ich auch."),
            rooms = 3,
            start = listOf(
                Circuit('W'), Pad('1', at = 10 to 11, circuits = "W"),
                Heat('g', rise = 1.3f, cool = 6f), Heat('f', rise = 0.8f, cool = 6f), Heat('h', rise = 1.3f, cool = 6f),
            ),
            traps = listOf(
                trap(Pressed('1'), Heat('c', rise = 2.6f, load = true), say("Wall cut. Core on. Everything is fine. Run.", "Wand aus. Kern an. Alles in Ordnung. Lauf.")),
                trap(Pressed('1'), Fall('r'), say("Insulation: on the house. On a timer. Mind your head.", "Dämmung: aufs Haus. Mit Zeitschaltuhr. Kopf einziehen."), delay = 0.5f),
                trap(AtDoor, Play(Card.ANNEX), Extend(into = 1, door = roomX(1, 29) to 14)),
                trap(Zone(roomX(1, 4.4f), 13f, roomX(1, 5.6f), 15.2f), Fall('q'), say("The plates are warm. The ceiling noticed.", "Die Platten sind warm. Die Decke hat es gemerkt."), delay = 1.05f),
                trap(AtDoor, Extend(into = 2, door = roomX(2, 29) to 14, line = T("Did you think the reactor was one room?", "Dachtest du, der Reaktor ist ein Raum?"))),
                trap(Airborne(roomX(2, 7.5f), roomX(2, 10.5f)), HeatSpike('f', 0.85f), say("Core temperature: yes. Measured in mid-air.", "Kerntemperatur: ja. Gemessen in der Luft.")),
                trap(Landed(roomX(2, 12.5f), roomX(2, 16f)), Saw(roomX(2, 33f), 14.4f, -9f, 0f), say("The coolant pump has thrown its impeller. It rolls your way.", "Die Kühlpumpe hat ihr Laufrad verloren. Es rollt zu dir."), delay = 0.1f),
                trap(PastX(roomX(2, 25f)), say("The exit. Finally. It is warm, too.", "Der Ausgang. Endlich. Auch der ist warm.")),
            ),
            hint = T("The pad on the plateau cuts the wall and starts the chip: run across right after it. Beyond each door there is more room.", "Der Knopf auf dem Plateau schaltet die Wand ab und startet den Chip: lauf gleich danach drüber. Hinter jeder Tür ist noch Platz."),
            rematch = listOf(
                Round(
                    T("Emergency shutdown. The roof is the hot part now.", "Notabschaltung. Das Dach ist jetzt der heiße Teil."),
                    hint = T("The roof is the chip now: do not jump under it. Wait on the heatsink until the floor chip is cold, then run.", "Das Dach ist jetzt der Chip: Spring nicht darunter. Warte auf dem Kühlkörper, bis der Bodenchip kalt ist, dann lauf."),
                    start = listOf(
                        Circuit('W'), Pad('1', at = 6 to 14, circuits = "W"),
                        Heat('c', rise = 2.2f, load = true), Heatsink('k', cools = "c"), Heat('p', rise = 1.1f, load = true),
                        Heat('g', rise = 1.3f, cool = 6f), Heat('f', rise = 0.8f, cool = 6f), Heat('e', rise = 0.8f, cool = 6f), Heat('h', rise = 1.3f, cool = 6f),
                    ),
                    traps = listOf(
                        trap(Zone(15.2f, 13f, 17f, 15.2f), Fall('r'), say("The insulation hangs lower in an emergency. And drops sooner.", "Im Notfall hängt die Dämmung tiefer. Und fällt früher.")),
                        trap(AtDoor, Play(Card.GRAND_FINALE), Extend(into = 1, warn = 1.0f, door = roomX(1, 29) to 14, line = T("Everything at once. The room included.", "Alles auf einmal. Der Raum inklusive."))),
                        trap(Zone(roomX(1, 7.0f), 13f, roomX(1, 9.8f), 15.2f), Fall('q'), say("Do not run under it. The ceiling remembers.", "Lauf nicht drunter. Die Decke merkt sich das."), delay = 0.1f),
                        trap(AtDoor, Extend(into = 2, door = roomX(2, 29) to 14, line = T("Shutdown cancelled. The reactor wants an encore.", "Abschaltung abgebrochen. Der Reaktor will eine Zugabe."))),
                        trap(Airborne(roomX(1, 19.5f), roomX(1, 21.5f)), HeatSpike('h', 0.9f), say("The last plates of the corridor glow up as you take off.", "Die letzten Platten im Gang glühen auf, sobald du abspringst.")),
                        trap(Airborne(roomX(2, 7.5f), roomX(2, 10.5f)), HeatSpike('f', 0.85f), say("Residual heat: a figure of speech. In mid-air.", "Restwärme: eine Redewendung. In der Luft.")),
                        trap(Airborne(roomX(2, 15.2f), roomX(2, 18.2f)), HeatSpike('e', 0.85f), say("And residual heat, part two.", "Und Restwärme, Teil zwei.")),
                        trap(Landed(roomX(2, 12.5f), roomX(2, 16f)), Saw(roomX(2, 33f), 14.4f, -9f, 0f), say("The impeller again. It has nowhere else to roll.", "Wieder das Laufrad. Es kann nirgends sonst hinrollen."), delay = 0.1f),
                        trap(PastX(roomX(2, 25f)), say("Door ahead. Please do not touch anything hot. Anything.", "Tür voraus. Bitte nichts Heißes anfassen. Gar nichts.")),
                    ),
                ) {
                    room(0) { fill(21..22, 15..15, '#'); fill(17..19, 1..1, '.'); fill(18..20, 9..9, 'r'); fill(4..5, 14..14, '.'); fill(6..7, 13..14, '.'); fill(8..13, 13..14, '.'); fill(8..13, 12..12, 'p'); fill(8..9, 15..15, 'k') }
                    room(1) { fill(5..5, 15..15, '#'); fill(9..9, 15..15, '#'); fill(16..19, 1..1, '.'); fill(10..13, 1..1, 'q') }
                    room(2) { fill(18..20, 15..15, 'e') }
                },
            ),
        ) {
            border(); floor()
            room(0) {
                fill(4..5, 14..14); fill(6..7, 13..14); fill(8..13, 12..14)
                fill(14..14, 1..14, 'W')
                fill(15..22, 15..15, 'c')
                fill(17..19, 1..1, 'r')
                spawn(1, 14); door(29, 14)
            }
            room(1) {
                fill(5..9, 15..15, 'g'); fill(16..19, 1..1, 'q'); fill(21..24, 15..15, 'h')
            }
            room(2) {
                fill(10..12, 15..15, 'f')
            }
        },

    )
}
