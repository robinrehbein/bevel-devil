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
            hint = T("Flip to the ceiling over the floor spikes, hop the ceiling spike, drop onto the center island, and jump the exit pit.", "Dreh dich über die Bodenstacheln an die Decke, spring über den Deckenstachel, lande auf der Insel und spring über die Grube."),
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
            hint = T("Take the floor portal onto the upper deck, jump the collapsing gap, hop over the loop-back portal, and sprint across the crumbling exit.", "Nimm das Bodenportal aufs obere Deck, spring über die Lücke und das Rückschleifen-Portal und renn über die bröckelnde Planke."),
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
                trap(Pressed('1'), Play(Card.SHORT_CIRCUIT), Power('L', false), say("Cron window open. Three seconds to clear.", "Cron-Fenster offen. Drei Sekunden zum Durchsprinten.")),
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
            hint = T("Hop onto the hanging island ahead to press the pad, sprint through the first laser, and time the second cycling laser.", "Spring auf die schwebende Insel zum Schalter, sprinte durch den ersten Laser und pass den zweiten Laser ab."),
            rematch = listOf(
                Round(
                    T("Cron job edited. Belt wired in reverse.", "Cron-Job geändert. Band rückwärts geschaltet."),
                    hint = T("Hit the hanging island pad as before, fight the reversing belt past both lasers, and hop the sliding spike block before the door.", "Drück den Inselschalter wie zuvor, lauf gegen das rückwärts laufende Band durch beide Laser und spring vor der Tür über den Stachelblock."),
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
                        trap(PastX(22.5f), Play(Card.STALKER), Chase('W', 4.4f, left = 8f, right = 0f), say("Added a headwind and a sliding blocker.", "Gegenwind und rutschenden Block ergänzt.")),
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
            hint = T("Hop over the hot plates onto the heatsink, jump the opening pit, hop over the patrolling saw, and jump the exit pit.", "Spring über die heißen Platten auf den Kühlkörper, über die erste Grube, über die Säge und über die letzte Grube."),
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
            hint = T("Climb the left stairs to the gallery, pause for the falling ceiling block, hop over it, and jump the hidden spike before the door.", "Steig links die Treppe hoch, warte kurz auf den Deckenblock, hüpf drüber und spring vor der Tür über den Stachel."),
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
            hint = T("Ride the fan up, step right before the ceiling spikes, and hop cleanly over both patrolling saws on the upper deck.", "Fahr mit dem Lüfter hoch, tritt rechtzeitig nach rechts aus dem Schacht und überspring oben beide Sägen."),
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
            hint = T("Hold left to move right once controls invert, hop up onto the raised center bridge, and jump across the second pit.", "Halte links zum Rechtslaufen nach der Umkehr, spring auf die erhöhte Mittelbrücke und über die zweite Grube."),
            rematch = listOf(
                Round(
                    T("Deadlock resolved. Ceiling wasn't.", "Deadlock gelöst. Die Decke nicht."),
                    hint = T("The swap card is a bluff: controls stay normal, so run right, bait both falling ceiling blocks, and hop the pit.", "Die Tausch-Karte ist ein Bluff: Die Steuerung bleibt normal, lock beide Deckenblöcke und spring über die Grube."),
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
            name = T("Race Condition", "Wettlauf"),
            intro = T("Whoever reaches the catwalk first wins.", "Wer zuerst oben auf dem Steg ist, gewinnt."),
            traps = doorTrail(
                PastX(19.5f), 25, 14, listOf(DoorTo(25, 4, 34f), DoorTo(5, 4, 34f), DoorTo(5, 10, 34f)),
                first = listOf(Play(Card.SHY_DOOR), say("Door bolted upstairs. Outrun the wall.", "Tür nach oben geflohen. Lauf der Wand davon.")),
            ) + listOf(
                trap(PastX(19.5f), Play(Card.STALKER), Chase('W', 3.4f, left = 29f, right = 0f), delay = 0.25f),
            ),
            hint = T("Scare the door onto the upper catwalk, turn left before the chasing wall, climb the center stairs, and sprint left to the exit.", "Scheuche die Tür aufs Obergeschoss, dreh vor der Verfolger-Wand um, steig die Stufen hoch und sprinte links zur Tür."),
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
            hint = T("Approaching the door rewinds you, opens a floor pit, and reveals an exit spike: jump both cleanly on the second pass.", "Kurz vor der Tür wirst du zurückgespult, eine Grube öffnet sich und ein Stachel erscheint: Spring beim zweiten Anlauf über beide."),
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
                trap(PastX(19.0f), Play(Card.DEVIL_SAW), PathSaw(3.8f, 26f to 20.5f, r = 0.55f), say("Floor blade waiting at your landing zone.", "Unten wartet schon die Klinge auf deine Landung.")),
            ),
            hint = T("Flip onto the ceiling over the floor wall, hop the ceiling spike, drop back down, and jump over the saw guarding the door.", "Dreh dich über die Mauer an die Decke, spring über den Deckenstachel, falle runter und überspring die Säge vor der Tür."),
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
            hint = T("Take the portal past the wall onto the belt, hop both loop-back portals against the reversal, and jump the opening exit pit.", "Nimm das Portal hinter die Wand aufs Band, spring gegen die Umkehr über beide Rückschleifen-Portale und über die Grube."),
            rematch = listOf(
                Round(
                    T("Rootkit updated. Exit armed.", "Rootkit aktualisiert. Ausgang scharf."),
                    hint = T("Clear both decoy portals on the reversing belt as before; the pit card is a bluff, so save your jump for the spike right before the door.", "Spring wie zuvor über beide Rückschleifen-Portale auf dem Band; die Gruben-Karte ist ein Bluff, spar dir den Sprung für den Stachel vor der Tür."),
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
                trap(Pressed('1'), Play(Card.BIT_FLIP), BitFlip('w', 'a'), Clock('a', on = 4.2f, off = 60f), say("Paging started. Time both blinking bridges.", "Auslagerung aktiv. Pass beide Blink-Brücken ab.")),
                trap(Pressed('1', 2), Clock('a', on = 4.2f, off = 60f)),
                trap(Pressed('1', 3), Clock('a', on = 4.2f, off = 60f)),
                trap(Pressed('1', 4), Clock('a', on = 4.2f, off = 60f)),
                trap(Pressed('1', 5), Clock('a', on = 4.2f, off = 60f)),
                trap(PastX(12.5f), Clock('b', on = 0.7f, off = 1.4f)),
            ),
            hint = T("Hop left onto the shelf to press the pad, cross the first bridge, pause on the middle island, and sprint across the second bridge.", "Spring links auf den Sims zum Schalter, überquere die erste Brücke, warte kurz auf der Insel und sprinte über die zweite Brücke."),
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
                trap(AtDoor, FakeWin(FakeEnd.CLEAR, null, DoorTo(4, 7, 22f), say("Segfault! Real exit rode the fan upstairs.", "Segfault! Der echte Ausgang liegt oben links."))),
                trap(Zone(11.0f, 4f, 15.5f, 9.0f), Play(Card.STALKER), Chase('W', 4.0f, left = 0f, right = 8f), say("Upper hall sends a blocker your way.", "Oben rutscht dir ein Block entgegen.")),
            ),
            hint = T("Touch the decoy door, ride the center fan up once it spits you out, step left onto the balcony, and hop the sliding spike block.", "Berühr die falsche Tür, fahr danach mit dem Lüfter hoch, tritt links auf den Balkon und spring über den heranrutschenden Block."),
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
                trap(PastX(6.5f), Play(Card.OVERCLOCKED), HeatSpike('h', 0.4f), say("Floor heating up. Aim for the fan.", "Boden heizt auf. Kurs auf den Lüfter.")),
                trap(Zone(14.5f, 5f, 18.5f, 8.5f), Play(Card.THROTTLE), FanSet('f', 9.5f), say("Updraft maxed. Step onto the ledge fast.", "Aufwind auf Maximum. Schnell auf den Sims.")),
                trap(Zone(18.0f, 4f, 22.0f, 8.5f), Play(Card.DEVIL_SAW), PathSaw(4.4f, 24f to 7.5f, 18.5f to 7.5f, r = 0.55f)),
            ),
            hint = T("Hop over the hot plates onto the heatsink, ride the fan up, and jump over the patrolling saw on the upper ledge.", "Spring über die heißen Platten auf den Kühlkörper, fahr mit dem Lüfter hoch und spring oben über die Säge."),
            rematch = listOf(
                Round(
                    T("Privilege revoked at the exit.", "Rechte am Ausgang entzogen."),
                    hint = T("Hop over the patrolling saw upstairs as before, then jump immediately over the hidden spike right before the door.", "Spring oben wie zuvor über die Säge und direkt danach über den versteckten Stachel vor der Tür."),
                    traps = listOf(
                        trap(PastX(6.5f), Play(Card.OVERCLOCKED), HeatSpike('h', 0.4f)),
                        trap(Zone(14.5f, 5f, 18.5f, 8.5f), Play(Card.THROTTLE), FanSet('f', 9.5f)),
                        trap(Zone(18.0f, 4f, 22.0f, 8.5f), Play(Card.DEVIL_SAW), PathSaw(4.4f, 24f to 7.5f, 18.5f to 7.5f, r = 0.55f)),
                        trap(Zone(21.5f, 4f, 25.0f, 8.5f), Play(Card.SPIKE_SEED), Show('s'), say("Exit clearance denied. Jump it.", "Ausgangsfreigabe verweigert. Drüberspringen.")),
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
                trap(PastX(6.5f), Play(Card.TWISTED), Swap(true), say("Kernel param flipped. Hold left to reach the portal.", "Kernel-Wert gekippt. Links halten fürs Portal.")),
                trap(Touch('c'), Play(Card.CRUMBLE), Fall('c'), say("Upper bridge isn't staying for long.", "Die obere Brücke bleibt nicht lang."), delay = 0.50f),
                trap(Zone(25.5f, 4f, 29f, 7.5f), Swap(false)),
            ),
            hint = T("Hold left to move right into the floor portal, then keep holding left to sprint across the crumbling upper bridge.", "Halte links, um nach rechts ins Portal zu laufen, und sprinte oben weiter über die bröckelnde Brücke."),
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
            hint = T("Flip onto the ceiling to reach the first door, fight the reversing belt in room two, hop the boss saw, time the laser, and clear the final pit.", "Dreh dich an die Decke bis zur ersten Tür, lauf in Raum zwei gegen das Band, spring über die Säge, pass den Laser ab und spring über die letzte Grube."),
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
