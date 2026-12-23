package com.robinrehbein.beveldevil.game

import com.robinrehbein.beveldevil.game.Action.*
import com.robinrehbein.beveldevil.game.Trigger.*

/**
 * World 4, Act 2 ("Root Shell", levels 4-17 to 4-32): deeper into Layer 4 — ROOT #.
 * Every room is audited by [World4DesignTest] against all 9 V2 quality gates (H2, H5, H7, H8, H9, H15, H17, H19, H20).
 */
object World4Part2 {
    val levels: List<Level> = listOf(

        // 4-17 — Init 1: ceiling gravity flip with ceiling spike -> drop onto center island -> pit jump to door.
        Level(
            name = T("Init 1", "Init 1"),
            intro = T("Act 2 mounted read-only. Mind the ceiling.", "Akt 2 schreibgeschützt gemountet. Achte auf die Decke."),
            traps = listOf(
                trap(PastX(5.5f), Play(Card.UPSIDE_DOWN), Gravity(true), say("Up first. Don't get comfortable on the ceiling.", "Erst nach oben. Mach es dir dort nicht bequem.")),
                trap(PastX(15.5f), Gravity(false)),
            ),
            hint = T("Keep walking, gravity flips before the spikes. Up there hop the spike, down here the pit.", "Lauf weiter, vor den Stacheln geht es an die Decke. Oben über den Dorn, unten über die Grube."),
        ) {
            border(); floor()
            fill(8..16, 14..14, '^')
            put(13, 1, 'v')
            pit(22..24)
            spawn(3, 14); door(28, 14)
        },

        // 4-18 — Daemonize: floor portal lifts you to an upper deck with a loop-back decoy portal, collapsing mid-gap, and crumbling exit plank.
        Level(
            name = T("Daemonize", "Daemonisieren"),
            intro = T("Detaching from terminal. Mind the gap.", "Vom Terminal gelöst. Achte auf die Lücke."),
            start = listOf(
                Portal('A', from = 9 to 14, to = 12 to 8),
                Portal('B', from = 21 to 8, to = 4 to 14, twoWay = false),
            ),
            traps = listOf(
                trap(Zone(14.0f, 5f, 18.0f, 9.5f), Play(Card.COLLAPSE), Fall('a'), say("Middle plank unlinked in background.", "Mittelplanke im Hintergrund abgetrennt.")),
                trap(Touch('c'), Play(Card.CRUMBLE), Fall('c'), say("Exit shelf expires on touch.", "Ausgangssteg verfällt bei Berührung."), delay = 0.34f),
            ),
            hint = T("Take the portal up. Jump the gap, jump the second portal, then run: the last ledge drops.", "Warpe aufs Oberdeck, überspring das Loch und die Rückschleife und renn flott über das brüchige Brett."),
        ) {
            border(); floor()
            fill(11..15, 9..14)
            pit(16..17); fill(16..17, 9..9, 'a')
            fill(18..22, 9..14)
            pit(23..25); fill(23..25, 9..9, 'c')
            fill(26..30, 9..14)
            spawn(3, 14); door(28, 8)
        },

        // 4-19 — Cron Job: mid-room hanging island pad drops laser 1 (5 presses -> zero softlock!); rematch adds a reversing sprint belt + rushing spike block!
        Level(
            name = T("Cron Job", "Cron-Job"),
            intro = T("Scheduled task: firewall resets every three seconds.", "Geplanter Task: Firewall setzt alle drei Sekunden zurück."),
            legend = mapOf('W' to Glyph(spike = true, dir = Dir.LEFT)),
            start = listOf(
                Laser('L', from = 17 to 1, to = 17 to 14),
                Power('L', false),
                Laser('g', from = 24 to 1, to = 24 to 14, on = 0.85f, off = 1.65f),
                Pad('1', at = 11 to 12),
            ),
            traps = listOf(
                trap(After(0.35f), Power('L', true)),
                trap(Pressed('1'), Play(Card.SHORT_CIRCUIT), Power('L', false), say("Cron window open. Three seconds, no extensions.", "Cron-Fenster offen. Drei Sekunden, keine Verlängerung.")),
                trap(Pressed('1'), Power('L', true), delay = 3.4f),
                trap(Pressed('1', 2), Power('L', false)),
                trap(Pressed('1', 2), Power('L', true), delay = 3.4f),
                trap(Pressed('1', 3), Power('L', false)),
                trap(Pressed('1', 3), Power('L', true), delay = 3.4f),
                trap(Pressed('1', 4), Power('L', false)),
                trap(Pressed('1', 4), Power('L', true), delay = 3.4f),
                trap(Pressed('1', 5), Power('L', false)),
                trap(Pressed('1', 5), Power('L', true), delay = 3.4f),
            ),
            hint = T("Jump onto the floating island for the switch, then sprint: the first laser is off only briefly.", "Spring auf die Insel zum Schalter, dann renn: Der erste Laser ist nur kurz aus."),
            rematch = listOf(
                Round(
                    T("Cron job edited. Belt wired in reverse.", "Cron-Job geändert. Band rückwärts geschaltet."),
                    hint = T("Same switch, but the belt fights you now. After the second laser, hop the spikes.", "Gleicher Schalter, aber das Band zieht dich zurück. Nach dem zweiten Laser über die Stacheln."),
                    traps = listOf(
                        trap(After(0.35f), Power('L', true)),
                        trap(Pressed('1'), Play(Card.SHORT_CIRCUIT), Power('L', false)),
                        trap(Pressed('1'), Power('L', true), delay = 3.6f),
                        trap(Pressed('1', 2), Power('L', false)),
                        trap(Pressed('1', 2), Power('L', true), delay = 3.6f),
                        trap(Pressed('1', 3), Power('L', false)),
                        trap(Pressed('1', 3), Power('L', true), delay = 3.6f),
                        trap(Pressed('1', 4), Power('L', false)),
                        trap(Pressed('1', 4), Power('L', true), delay = 3.6f),
                        trap(Pressed('1', 5), Power('L', false)),
                        trap(Pressed('1', 5), Power('L', true), delay = 3.6f),
                        trap(PastX(14.5f), Play(Card.BACKDRAFT), Belt('b', -4.2f)),
                        trap(PastX(22.5f), Play(Card.STALKER), Chase('W', 4.4f, left = 8f, right = 0f), say("Belt jammed backward. Plus a sliding blocker.", "Band auf Rückwärtsgang. Dazu ein rutschender Block.")),
                    ),
                ) {
                    fill(14..20, 15..17, 'b')
                    put(27, 14, 'W')
                },
            ),
        ) {
            border(); floor()
            fill(10..12, 13..13)
            spawn(3, 14); door(29, 14)
        },

        // 4-20 — Core Dump: hot thermal plates + heatsink + collapsing pit + patrolling saw + collapsing exit pit!
        Level(
            name = T("Core Dump", "Core Dump"),
            intro = T("Dumping core heat directly onto your shoes.", "Leite Kernhitze direkt auf deine Schuhe."),
            start = listOf(
                Heat('h', rise = 1.9f, load = true),
                Heatsink('k', cools = "h"),
            ),
            traps = listOf(
                trap(PastX(6.5f), Play(Card.OVERCLOCKED), HeatSpike('h', 0.45f), say("Thermal budget blown before mid-room.", "Hitzebudget schon vor der Mitte gesprengt.")),
                trap(PastX(12.5f), Fall('p')),
                trap(PastX(15.5f), Play(Card.DEVIL_SAW), PathSaw(4.2f, 23f to 14.5f, 16.5f to 14.5f, r = 0.55f), say("Spinning blade dumped onto the runway.", "Kreissäge direkt auf die Bahn geworfen.")),
                trap(PastX(22.5f), Play(Card.COLLAPSE), Fall('q')),
            ),
            hint = T("Jump the hot floor to the heatsink. Then pit, saw, pit: let the saw come to you.", "Über den heißen Boden zum Kühlkörper. Danach Grube, Säge, Grube: Lass die Säge kommen."),
        ) {
            border(); floor()
            fill(6..10, 15..17, 'h')
            fill(11..13, 15..17, 'k')
            pit(14..15); fill(14..15, 15..17, 'p')
            pit(24..25); fill(24..25, 15..17, 'q')
            spawn(3, 14); door(29, 14)
        },

        // 4-21 — Zero Day: climb left stairs onto an upper gallery with a falling ceiling slab + hidden exit spike (SPIKE_SEED #1/4).
        Level(
            name = T("Zero Day", "Zero-Day"),
            intro = T("Unpatched gallery. Mind your head and feet.", "Ungepatchte Galerie. Kopf und Füße einziehen."),
            legend = mapOf('s' to Glyph(spike = true, hidden = true)),
            traps = listOf(
                trap(Zone(14.8f, 7f, 18.0f, 11.5f), Play(Card.HEADBUTT), Fall('c'), say("Zero-day drop straight from the roof.", "Zero-Day-Drop direkt vom Dach.")),
                trap(Zone(19.5f, 7f, 24.5f, 11.5f), Play(Card.SPIKE_SEED), Show('s')),
            ),
            hint = T("On the gallery, stop and let the ceiling block land, then hop it. A spike grows before the door.", "Oben stehen bleiben, bis der Deckenblock liegt, dann drüber. Vor der Tür wächst ein Stachel."),
        ) {
            border(); floor()
            fill(6..8, 13..14)
            fill(10..28, 11..14)
            fill(15..20, 1..6)
            fill(16..18, 7..8, 'c')
            put(23, 10, 's')
            spawn(3, 14); door(27, 10)
        },

        // 4-22 — Pipe Dream: upward fan lifts you to an upper deck where two staggered saws patrol.
        Level(
            name = T("Pipe Dream", "Rohrbruch"),
            intro = T("Vertical pipe pressurized. Blade waiting upstairs.", "Steigrohr unter Druck. Klinge wartet oben."),
            start = listOf(
                Fan('f', at = 10 to 15, dir = Dir.UP, reach = 10, speed = 7.5f, width = 3),
            ),
            traps = listOf(
                trap(Zone(9.5f, 5f, 13.5f, 8.5f), Play(Card.THROTTLE), FanSet('f', 9.4f)),
                trap(Zone(13.0f, 4f, 18.5f, 8.5f), Play(Card.DEVIL_SAW), PathSaw(4.4f, 21f to 7.5f, 14.5f to 7.5f, r = 0.55f), say("Upper pipe comes with rotary cutters.", "Das obere Rohr hat Kreissägen.")),
                trap(Zone(17.5f, 4f, 22.5f, 8.5f), PathSaw(4.2f, 26f to 7.5f, 20f to 7.5f, r = 0.55f)),
            ),
            hint = T("Ride the updraft, step right out of the shaft before the ceiling spikes, and hop both saws upstairs.", "Fahr im Aufwind hoch, tritt vor den Deckenstacheln nach rechts raus und überspring oben beide Sägen."),
        ) {
            border(); floor()
            fill(10..12, 1..1, 'v')
            fill(13..30, 8..14)
            spawn(3, 14); door(28, 7)
        },

        // 4-23 — Deadlock: inverted controls over a raised center bridge between two pits (distinct from 4-10!), plus a Bluff+double-Headbutt rematch!
        Level(
            name = T("Deadlock", "Deadlock"),
            intro = T("Two threads fighting over your steering.", "Zwei Threads streiten sich um deine Steuerung."),
            traps = listOf(
                trap(PastX(7.5f), Play(Card.TWISTED), Swap(true), say("Steering inverted and locked.", "Lenkung invertiert und gesperrt.")),
                trap(PastX(24.0f), Swap(false)),
            ),
            hint = T("Press left to advance rightward after the swap. Jump the pit onto the platform, then the next.", "Drück nach links für Rechtslauf. Spring über die Grube aufs Podest, dann über die nächste."),
            rematch = listOf(
                Round(
                    T("Deadlock resolved. Ceiling wasn't.", "Deadlock gelöst. Die Decke nicht."),
                    hint = T("Your keys stay normal this time. Stop for each falling block, let it land, then hop it.", "Die Tasten bleiben diesmal normal. Vor jedem Block anhalten, landen lassen, drüberspringen."),
                    traps = listOf(
                        trap(PastX(7.5f), Bluff(Card.TWISTED)),
                        trap(PastX(12.5f), Play(Card.HEADBUTT), Fall('h'), say("Controls stayed normal. The ceiling didn't.", "Steuerung blieb normal. Die Decke nicht.")),
                        trap(PastX(22.0f), Fall('k')),
                    ),
                ) {
                    fill(11..12, 15..17, '#')
                    fill(13..18, 13..14, '.')
                    fill(13..26, 1..6)
                    fill(15..16, 7..8, 'h')
                    fill(25..26, 7..8, 'k')
                },
            ),
        ) {
            border(); floor()
            pit(11..12)
            fill(13..18, 13..14)
            pit(19..20)
            spawn(3, 14); door(28, 14)
        },

        // 4-24 — Race Condition: door flees UP onto a high catwalk while a chasing wall pushes you toward the stairs (distinct from 4-14!).
        Level(
            name = T("Livelock", "Livelock"),
            intro = T("Whoever reaches the catwalk first wins.", "Wer zuerst oben auf dem Steg ist, gewinnt."),
            traps = doorTrail(
                PastX(19.5f), 25, 14, listOf(DoorTo(25, 4, 34f), DoorTo(5, 4, 34f), DoorTo(5, 10, 34f)),
                first = listOf(Play(Card.SHY_DOOR), say("Door bolted upstairs. Outrun the wall.", "Tür nach oben geflohen. Lauf der Wand davon.")),
            ) + listOf(
                trap(PastX(19.5f), Play(Card.STALKER), Chase('W', 3.4f, left = 29f, right = 0f), delay = 0.25f),
            ),
            hint = T("The door flees up left. Turn back at once, the wall is coming, and take the step in the middle.", "Die Tür flieht nach oben links. Dreh sofort um, die Wand kommt, und nimm die Stufe in der Mitte."),
        ) {
            border(); floor()
            fill(13..16, 13..13)
            fill(3..11, 11..11)
            fill(30..30, 10..14, 'W')
            spawn(3, 14); door(25, 14)
        },

        // 4-25 — Buffer Overflow: Undo rewinds you from the door while a mid-floor pit opens AND a hidden exit spike sprouts (SPIKE_SEED #2/4, distinct from 4-13!).
        Level(
            name = T("Buffer Overflow", "Überlauf"),
            intro = T("Write past the end of the hall. See what happens.", "Schreib übers Flurende hinaus. Mal sehen, was passiert."),
            legend = mapOf('s' to Glyph(spike = true, hidden = true)),
            traps = listOf(
                trap(PastX(22.0f), Play(Card.UNDO), Undo(1.4f), Fall('p'), Show('s'), say("Overflow caught. Rewound into a pit and a spike.", "Überlauf abgefangen. Zurück vor Grube und Stachel.")),
            ),
            hint = T("The rewind drops you before a new pit and a new spike. Jump the pit, then the spike.", "Das Zurückspulen setzt dich vor eine neue Grube und einen neuen Stachel: Spring über beide."),
        ) {
            border(); floor()
            pit(16..18); fill(16..18, 15..17, 'p')
            put(22, 14, 's')
            spawn(3, 14); door(28, 14)
        },

        // 4-26 — Stack Smash: gravity flip crosses the spiked trench on the ceiling, then drops you onto a patrolling floor saw!
        Level(
            name = T("Stack Smash", "Stack-Bruch"),
            intro = T("Floor occupied. Landing zone armed.", "Boden belegt. Landezone scharf."),
            traps = listOf(
                trap(PastX(7.5f), Play(Card.UPSIDE_DOWN), Gravity(true)),
                trap(PastX(18.5f), Gravity(false)),
                trap(PastX(19.0f), Play(Card.DEVIL_SAW), PathSaw(3.8f, 26f to 14.5f, 20.5f to 14.5f, r = 0.55f), say("Floor blade waiting at your landing zone.", "Unten wartet schon die Klinge auf deine Landung.")),
            ),
            hint = T("Walk upside down over the wall, hop past the ceiling spike, drop down, and jump the floor saw.", "Lauf kopfüber über die Mauer, überspring den Deckenstachel, fall runter und hüpf über die Bodensäge."),
        ) {
            border(); floor()
            fill(11..15, 7..14)
            put(13, 1, 'v')
            spawn(3, 14); door(28, 14)
        },

        // 4-27 — Rootkit: floor portal lands you on a reversing conveyor belt with two loop-back decoy portals before a collapsing pit, plus a Bluff+Spike rematch (SPIKE_SEED #3/4)!
        Level(
            name = T("Rootkit", "Rootkit"),
            intro = T("Hidden payload installed on belt two.", "Versteckte Nutzlast auf Band zwei installiert."),
            legend = mapOf('s' to Glyph(spike = true, hidden = true)),
            start = listOf(
                Portal('A', from = 8 to 14, to = 12 to 14),
                Portal('B', from = 15 to 14, to = 4 to 14, twoWay = false),
                Portal('C', from = 19 to 14, to = 4 to 14, twoWay = false),
                Belt('b', speed = 4.0f),
            ),
            traps = listOf(
                trap(PastX(14.0f), Play(Card.BACKDRAFT), Belt('b', -5.6f), say("Payload active: belt running backward.", "Nutzlast aktiv: Band läuft rückwärts.")),
                trap(PastX(21.5f), Play(Card.COLLAPSE), Fall('p')),
            ),
            hint = T("Take the first portal, then jump over the next two: they send you back. After the belt, a pit.", "Nimm das erste Portal. Über die nächsten zwei springen, die führen zurück. Dann kommt eine Grube."),
            rematch = listOf(
                Round(
                    T("Rootkit updated. Exit armed.", "Rootkit aktualisiert. Ausgang scharf."),
                    hint = T("Same portals. The pit is a bluff, so walk there and save the jump for the spike at the door.", "Gleiche Portale. Die Grube ist ein Bluff: Geh weiter und spring erst über den Stachel vor der Tür."),
                    traps = listOf(
                        trap(PastX(14.0f), Play(Card.BACKDRAFT), Belt('b', -5.6f)),
                        trap(PastX(21.5f), Bluff(Card.COLLAPSE)),
                        trap(Airborne(23.2f, 24.4f), Fall('k')),
                        trap(PastX(23.0f), Play(Card.SPIKE_SEED), Show('s'), say("Floor stayed solid. Exit got teeth.", "Boden blieb fest. Der Ausgang zeigt Zähne.")),
                    ),
                ) {
                    fill(23..24, 15..17, '#')
                    fill(23..26, 7..8, 'k')
                    put(27, 14, 's')
                },
            ),
        ) {
            border(); floor()
            fill(10..10, 1..14)
            fill(13..22, 15..17, 'b')
            pit(23..24); fill(23..24, 15..17, 'p')
            spawn(3, 14); door(29, 14)
        },

        // 4-28 — OOM Killer: left-stair balcony pad starts a repeating two-bridge circuit rhythm (distinct from 4-12 & 100% softlock-free!).
        Level(
            name = T("OOM Killer", "OOM-Killer"),
            intro = T("Out of memory. Bridges paging in and out.", "Kein Speicher mehr. Brücken lagern sich aus."),
            start = listOf(
                Circuit('w', on = true),
                Circuit('a', on = false),
                Circuit('b', on = true),
                Pad('1', at = 2 to 12),
            ),
            traps = listOf(
                trap(Pressed('1'), Play(Card.BIT_FLIP), BitFlip('w', 'a'), Clock('a', on = 4.2f, off = 60f), say("Paging enabled. Bridges on borrowed time.", "Auslagerung aktiv. Brücken auf Pump.")),
                trap(Pressed('1', 2), Clock('a', on = 4.2f, off = 60f)),
                trap(Pressed('1', 3), Clock('a', on = 4.2f, off = 60f)),
                trap(Pressed('1', 4), Clock('a', on = 4.2f, off = 60f)),
                trap(Pressed('1', 5), Clock('a', on = 4.2f, off = 60f)),
                trap(PastX(12.5f), Clock('b', on = 0.7f, off = 1.4f)),
            ),
            hint = T("Switch on the left shelf, then run. Wait on the island for the second bridge to blink back on.", "Erst der Schalter links, dann rennen. Auf der Insel warten, bis die zweite Brücke wieder da ist."),
        ) {
            border(); floor()
            fill(1..5, 13..13)
            fill(11..12, 1..14, 'w')
            pit(14..17); fill(14..17, 15..15, 'a')
            pit(20..23); fill(20..23, 15..15, 'b')
            spawn(8, 14); door(28, 14)
        },

        // 4-29 — Segfault: FakeWin clear screen moves the real door to a high left balcony via `then` (zero cheese!) reached by a wide upward Fan (distinct from 4-15!).
        Level(
            name = T("Segfault", "Segfault"),
            intro = T("Segmentation fault. Exit dumped upstairs.", "Speicherzugriffsfehler. Ausgang nach oben verlegt."),
            legend = mapOf('W' to Glyph(spike = true, dir = Dir.RIGHT)),
            start = listOf(
                Fan('f', at = 15 to 15, dir = Dir.UP, reach = 10, speed = 8.0f, width = 4),
            ),
            traps = listOf(
                trap(AtDoor, FakeWin(FakeEnd.CLEAR, null, DoorTo(4, 7, 22f), say("Segfault! Real exit rode the fan upstairs.", "Segfault! Der echte Ausgang fuhr mit dem Lüfter hoch."))),
                trap(Zone(11.0f, 4f, 15.5f, 9.0f), Play(Card.STALKER), Chase('W', 4.0f, left = 0f, right = 8f), say("Upper hall sends a blocker your way.", "Oben rutscht dir ein Block entgegen.")),
            ),
            hint = T("The door is fake, but touch it. Then fan up, off to the left, and hop the sliding spikes.", "Die Tür ist falsch, berühr sie trotzdem. Dann Lüfter hoch, links raus, über die Stacheln springen."),
        ) {
            border(); floor()
            fill(15..18, 1..1, 'v')
            fill(1..14, 8..8)
            put(8, 7, 'W')
            spawn(3, 14); door(27, 14)
        },

        // 4-30 — Privilege Drop: hot plates lead into an upward fan onto an upper ledge guarded by a patrolling saw, plus a hidden exit spike rematch (SPIKE_SEED #4/4)!
        Level(
            name = T("Privilege Drop", "Rechte-Entzug"),
            intro = T("Thermal floor below. High draft ahead.", "Heißer Boden unten. Starker Aufwind voraus."),
            legend = mapOf('s' to Glyph(spike = true, hidden = true)),
            start = listOf(
                Heat('h', rise = 1.8f, load = true),
                Heatsink('k', cools = "h"),
                Fan('f', at = 15 to 15, dir = Dir.UP, reach = 10, speed = 7.5f, width = 3),
            ),
            traps = listOf(
                trap(PastX(6.5f), Play(Card.OVERCLOCKED), HeatSpike('h', 0.4f), say("Floor hit operating temperature. Mind your soles.", "Boden auf Betriebstemperatur. Schade um die Sohlen.")),
                trap(Zone(14.5f, 5f, 18.5f, 8.5f), Play(Card.THROTTLE), FanSet('f', 9.5f), say("Fan stuck at 100%. Hope you packed a helmet.", "Lüfter klemmt auf 100 %. Ich hoffe, du hast einen Helm.")),
                trap(Zone(18.0f, 4f, 22.0f, 8.5f), Play(Card.DEVIL_SAW), PathSaw(4.4f, 24f to 7.5f, 18.5f to 7.5f, r = 0.55f)),
            ),
            hint = T("Jump the hot plates onto the heatsink, rise through the air shaft, and leap over the upper saw.", "Spring über die heißen Platten zum Kühler, schweb im Luftschacht hoch und überspring oben die Säge."),
            rematch = listOf(
                Round(
                    T("Privilege revoked at the exit.", "Rechte am Ausgang entzogen."),
                    hint = T("Same saw upstairs. But do not relax: a spike grows just before the door.", "Oben die gleiche Säge. Aber freu dich nicht zu früh: Kurz vor der Tür wächst ein Stachel."),
                    traps = listOf(
                        trap(PastX(6.5f), Play(Card.OVERCLOCKED), HeatSpike('h', 0.4f)),
                        trap(Zone(14.5f, 5f, 18.5f, 8.5f), Play(Card.THROTTLE), FanSet('f', 9.5f)),
                        trap(Zone(18.0f, 4f, 22.0f, 8.5f), Play(Card.DEVIL_SAW), PathSaw(4.4f, 24f to 7.5f, 18.5f to 7.5f, r = 0.55f)),
                        trap(Zone(21.5f, 4f, 25.0f, 8.5f), Play(Card.SPIKE_SEED), Show('s'), say("Exit clearance revoked. Watch your step.", "Ausgangsfreigabe entzogen. Pass auf deine Füße auf.")),
                    ),
                ) {
                    put(26, 7, 's')
                },
            ),
        ) {
            border(); floor()
            fill(7..11, 15..17, 'h')
            fill(12..14, 15..17, 'k')
            fill(15..17, 1..1, 'v')
            fill(18..30, 8..14)
            spawn(3, 14); door(28, 7)
        },

        // 4-31 — Sysctl -w: controls invert before a floor portal onto an upper rail with a crumbling bridge over a real pit.
        Level(
            name = T("Sysctl -w", "Sysctl -w"),
            intro = T("Runtime parameter tweaked: left equals right.", "Laufzeitparameter geändert: Links ist rechts."),
            start = listOf(
                Portal('A', from = 12 to 14, to = 15 to 6),
            ),
            traps = listOf(
                trap(PastX(6.5f), Play(Card.TWISTED), Swap(true), say("Kernel param flipped. Who needs a steering wheel?", "Kernel-Wert gekippt. Wer braucht schon ein Lenkrad?")),
                trap(Touch('c'), Play(Card.CRUMBLE), Fall('c'), say("Upper bridge isn't staying for long.", "Die obere Brücke bleibt nicht lang."), delay = 0.50f),
                trap(Zone(25.5f, 4f, 29f, 7.5f), Swap(false)),
            ),
            hint = T("With keys flipped, hold left to reach the portal, then dash straight across the crumbling upper bridge.", "Mit gedrehten Tasten nach links halten bis ins Portal, dann oben zügig über die bröckelnde Brücke laufen."),
        ) {
            border(); floor()
            fill(14..18, 7..14)
            pit(19..22); fill(19..22, 7..7, 'c')
            fill(23..30, 7..14)
            spawn(3, 14); door(28, 6)
        },

        // 4-32 — rm -rf /mephi (True Kernel Finale, 2 rooms): Room 0 gravity-flip ceiling run -> Annex into Room 1:
        // reversing conveyor belt + boss patrolling saw + cycling laser gate + final collapse pit!
        Level(
            name = T("rm -rf /mephi", "rm -rf /mephi"),
            intro = T("You found the root binary. Try deleting me.", "Du hast das Root-Binary gefunden. Lösch mich doch."),
            rooms = 2,
            start = listOf(
                Belt('b', speed = 4.2f),
                Laser('L', from = roomX(1, 21) to 1, to = roomX(1, 21) to 14, on = 0.85f, off = 1.65f),
            ),
            traps = listOf(
                trap(PastX(7.5f), Play(Card.UPSIDE_DOWN), Gravity(true), say("Gravity revoked. Try keeping your footing.", "Schwerkraft entzogen. Versuch mal, stehen zu bleiben.")),
                trap(PastX(22.0f), Gravity(false)),
                trap(AtDoor, Play(Card.GRAND_FINALE), Extend(into = 1, top = 12, bottom = 14, warn = 0.6f, door = roomX(1, 28) to 14,
                    line = T("rm: cannot remove '/mephi': Device busy.", "rm: '/mephi' kann nicht gelöscht werden: Belegt."))),
                trap(PastX(roomX(1, 8.0f)), Play(Card.BACKDRAFT), Belt('b', -5.5f)),
                trap(PastX(roomX(1, 11.5f)), Play(Card.DEVIL_SAW), PathSaw(3.6f, roomX(1, 19.5f) to 14.5f, roomX(1, 12.5f) to 14.5f, r = 0.55f), say("Boss blade online. Mind the laser ahead.", "Boss-Klinge aktiv. Achte auf den Laser.")),
                trap(PastX(roomX(1, 23.0f)), Play(Card.COLLAPSE), Fall('z'), say("Final pit. Shut me down if you can.", "Letzte Grube. Schalte mich ab, wenn du kannst.")),
            ),
            hint = T("Take the ceiling. Room two: push against the belt, jump the saw, wait out the laser, jump the pit.", "Über die Decke zur Tür. Raum zwei: gegen das Band, über die Säge, Laser abwarten, letzte Grube."),
        ) {
            border(); floor()
            room(0) {
                fill(10..19, 14..14, '^')
                put(15, 1, 'v')
                spawn(3, 14); door(28, 14)
            }
            room(1) {
                fill(4..10, 15..17, 'b')
                pit(24..25); fill(24..25, 15..17, 'z')
            }
        },
    )
}
