package com.robinrehbein.beveldevil.game

import com.robinrehbein.beveldevil.game.Action.*
import com.robinrehbein.beveldevil.game.Trigger.*

/**
 * World 4, Act 3 ("Ring Zero", levels 4-33 to 4-48): 16 handcrafted Ring-Zero set-pieces concluding Layer 4 — ROOT #.
 * Every room is audited by [World4DesignTest] against all 9 V2 quality gates (H2, H5, H7, H8, H9, H15, H17, H19, H20).
 */
object World4Part3 {
    private val ghost = Glyph(spike = false, hidden = true, bonk = true)

    val levels: List<Level> = listOf(

        // 4-33 — Ring Zero: horizontal headwind fan across an opening pit into a wind-shadow laser gate.
        Level(
            name = T("Ring Zero", "Ring Null"),
            intro = T("Ring zero unlocked. Hope you like headwind.", "Ring Null offen. Ich hoffe, du magst Gegenwind."),
            start = listOf(
                Fan('f', at = 15 to 12, dir = Dir.LEFT, reach = 14, speed = 3.0f, width = 3),
                Laser('L', from = 18 to 1, to = 18 to 14, on = 1.0f, off = 1.4f),
                Power('L', false),
            ),
            traps = listOf(
                trap(PastX(8.5f), Play(Card.COLLAPSE), Fall('a'), say("Floor dropped. Wind says go back.", "Boden weg. Der Wind schickt dich zurück.")),
                trap(PastX(12.0f), Play(Card.SHORT_CIRCUIT), Power('L', true), Play(Card.THROTTLE), FanSet('f', 3.4f)),
            ),
            hint = T("Push against the headwind, jump pit one, reach calm air past the fan, wait out the laser, and sprint home.", "Stemm dich gegen den Gegenwind, spring über die Grube bis hinter den Lüfter, pass den Laser ab und lauf ins Ziel."),
        ) {
            border(); floor()
            pit(11..11); fill(11..11, 15..17, 'a')
            spawn(3, 14); door(28, 14)
        },

        // 4-34 — Ghost Block: truly hidden bonk block at row 11 directly over a popping floor spike forces a real short-hop, followed by a patrolling saw + exit spike; rematch adds a second saw.
        Level(
            name = T("Ghost Block", "Geisterblock"),
            intro = T("Undefined memory right above your jump arc.", "Undefinierter Speicher direkt über deinem Sprung."),
            legend = mapOf('g' to ghost, 's' to Glyph(spike = true, hidden = true)),
            traps = listOf(
                trap(PastX(8.5f), Play(Card.SPIKE_SEED), Show('s'), say("Solid air above the spike. Watch your forehead.", "Feste Luft über dem Stachel. Kopf einziehen.")),
                trap(PastX(14.5f), Play(Card.DEVIL_SAW), PathSaw(3.2f, 20f to 14.5f, 16f to 14.5f, r = 0.5f)),
            ),
            hint = T("Tap a tiny hop over spike one beneath the invisible ceiling block, then vault the blade and final thorn.", "Tipp unter dem unsichtbaren Deckenblock nur kurz an, dann überspring Klinge und letzten Stachel."),
            rematch = listOf(
                Round(
                    T("Memory remapped. Second blade live.", "Speicher neu belegt. Zweite Klinge aktiv."),
                    hint = T("Short-hop the first spike under the hidden block as before, then jump both patrolling saws to reach the door.", "Spring wie zuvor flach unter dem Block über den Stachel und überspring dann beide patrouillierenden Sägen bis zur Tür."),
                    traps = listOf(
                        trap(PastX(8.5f), Play(Card.SPIKE_SEED), Show('s')),
                        trap(PastX(14.5f), Play(Card.DEVIL_SAW), PathSaw(3.2f, 20f to 14.5f, 16f to 14.5f, r = 0.5f)),
                        trap(PastX(16.5f), PathSaw(3.2f, 25f to 14.5f, 21f to 14.5f, r = 0.5f), say("Second blade mapped to your landing.", "Zweite Klinge auf deine Landung gelegt.")),
                    ),
                ) {
                    put(26, 14, '.')
                },
            ),
        ) {
            border(); floor()
            fill(12..14, 11..11, 'g')
            put(13, 14, 's')
            put(26, 14, 's')
            spawn(3, 14); door(29, 14)
        },

        // 4-35 — Interrupt: blinking stepping-stone bridges + cycling mid-chasm laser gate under a low tunnel.
        Level(
            name = T("Interrupt", "Interrupt"),
            intro = T("Floor scheduled on a blinking clock.", "Der Boden läuft im Blinktakt."),
            start = listOf(
                Laser('L', from = 18 to 1, to = 18 to 14, on = 0.85f, off = 1.65f),
            ),
            traps = listOf(
                trap(PastX(7.5f), Play(Card.CRUMBLE), Blink('a', on = 1.8f, off = 1.2f), say("Bridge one is on an interrupt timer.", "Brücke eins hängt am Interrupt-Takt.")),
                trap(PastX(15.5f), Blink('b', on = 1.4f, off = 1.6f, phase = 1.4f)),
            ),
            hint = T("Cross blinking bridge one, pause mid-room until laser and bridge two line up, then run through.", "Überquere die erste Blinkbrücke, warte in der Mitte bis Laser und Brücke zwei passen, und lauf durch."),
        ) {
            border(); floor()
            pit(10..14); fill(10..14, 15..15, 'a')
            fill(19..23, 1..13)
            pit(20..22); fill(20..22, 15..15, 'b')
            spawn(3, 14); door(28, 14)
        },

        // 4-36 — Overheat: tailwind fan kicks in on PastX(6.5f) and shoves you fast across hot thermal plates toward floor spikes + opening pit.
        Level(
            name = T("Overheat", "Überhitzung"),
            intro = T("Tailwind at full blast. Don't overshoot.", "Rückenwind auf Vollgas. Nicht übers Ziel schießen."),
            start = listOf(
                Heat('h', rise = 1.9f, load = true),
                Heatsink('k', cools = "h"),
                Fan('f', at = 2 to 12, dir = Dir.RIGHT, reach = 22, speed = 4.2f, width = 3),
                Power('f', false),
            ),
            traps = listOf(
                trap(PastX(6.5f), Play(Card.OVERCLOCKED), HeatSpike('h', 0.45f), Power('f', true)),
                trap(PastX(13.0f), Play(Card.THROTTLE), FanSet('f', 6.4f), say("Tailwind cranked up. Brakes sold separately.", "Rückenwind hochgedreht. Bremsen gibt's extra.")),
                trap(PastX(20.0f), Play(Card.COLLAPSE), Fall('q')),
            ),
            hint = T("Jump the hot plates onto the cooler, ride the gust over the floor spikes, and clear the last pit.", "Überspring die heißen Platten zum Kühler, nutz den Rückenwind über die Bodenspitzen und setz über den letzten Spalt."),
        ) {
            border(); floor()
            fill(7..11, 15..17, 'h')
            fill(12..14, 15..17, 'k')
            fill(15..18, 14..14, '^')
            pit(22..23); fill(22..23, 15..17, 'q')
            spawn(3, 14); door(28, 14)
        },

        // 4-37 — Ceiling Door: true hanging upside-down ceiling door at (28, 1); rematch drops you early into a one-way floor return portal.
        Level(
            name = T("Ceiling Door", "Deckentür"),
            intro = T("Exit mounted upside down. Keep your head up.", "Ausgang über Kopf montiert. Kopf hoch."),
            start = listOf(
                DoorTo(28, 1, speed = 999f, hanging = true),
            ),
            traps = listOf(
                trap(PastX(6.0f), Play(Card.UPSIDE_DOWN), Gravity(true), say("Ceiling door only. Floor is deprecated.", "Nur Deckentür. Der Boden ist abgeschafft.")),
            ),
            hint = T("Invert onto the roof, clear two hanging thorns, and step straight into the upside-down exit.", "Kopf voran an die Decke, zwei hängende Spitzen überspringen und direkt ins gedrehte Tor gehen."),
            rematch = listOf(
                Round(
                    T("Gravity restored early. Long way back up.", "Schwerkraft zu früh zurück. Weiter Weg nach oben."),
                    hint = T("Hop the first ceiling spike as before; gravity drops you early, so jump the pit into the one-way floor portal to warp back up.", "Spring wieder über den ersten Deckenstachel; du fällst vorzeitig runter — spring über die Grube ins Bodenportal zurück nach oben."),
                    start = listOf(
                        DoorTo(28, 1, speed = 999f, hanging = true),
                        Portal('A', from = 26 to 14, to = 26 to 2, twoWay = false),
                    ),
                    traps = listOf(
                        trap(PastX(6.0f), Play(Card.UPSIDE_DOWN), Gravity(true)),
                        trap(PastX(17.5f), Gravity(false), say("Ceiling subscription expired.", "Decken-Abo abgelaufen.")),
                        trap(Zone(25.0f, 1f, 27.5f, 4.0f), Gravity(true)),
                    ),
                ) {
                    fill(15..21, 14..14, '.')
                    pit(22..23)
                },
            ),
        ) {
            border(); floor()
            fill(9..19, 14..14, '^')
            put(14, 1, 'v')
            put(20, 1, 'v')
            spawn(3, 14); door(28, 2)
        },

        // 4-38 — Signal 11: Portal A warps to a lower pad alcove that reroutes Portal A to the upper deck (return via Portal B, guarded by a saw).
        Level(
            name = T("Signal 11", "Signal 11"),
            intro = T("Bad pointer. Patch the portal target first.", "Falscher Zeiger. Patch erst das Portalziel."),
            start = listOf(
                Portal('A', from = 8 to 14, to = 17 to 14, twoWay = false),
                Portal('B', from = 15 to 14, to = 4 to 14, twoWay = false),
                Pad('1', at = 22 to 14),
            ),
            traps = listOf(
                trap(Pressed('1'), Play(Card.DECOY), Reroute('A', 14 to 6), say("Pointer patched. Hope you kept a breadcrumb.", "Zeiger gepatcht. Hoffentlich hast du dir den Rückweg gemerkt.")),
                trap(Zone(13.5f, 4f, 18.0f, 7.5f), Play(Card.DEVIL_SAW), PathSaw(4.0f, 25f to 6.5f, 18f to 6.5f, r = 0.55f)),
            ),
            hint = T("Take Portal A into the lower room, press the pad to reroute it, return through Portal B, take Portal A to the upper deck, and jump the saw.", "Nimm Portal A nach unten, drück den Schalter zum Umleiten, geh durch Portal B zurück, nimm Portal A aufs Oberdeck und überspring die Säge."),
        ) {
            border(); floor()
            fill(11..12, 7..14)
            fill(13..29, 7..7)
            fill(25..29, 8..14)
            spawn(3, 14); door(28, 6)
        },

        // 4-39 — Vortex: dual-fan chimney — upward fan lifts to upper deck where a laser gate + headwind fan over a spike gap wait.
        Level(
            name = T("Vortex", "Luftwirbel"),
            intro = T("Updraft below, headwind above. Bad weather forecast.", "Aufwind unten, Gegenwind oben. Schlechte Wetterlage."),
            start = listOf(
                Fan('f', at = 9 to 15, dir = Dir.UP, reach = 10, speed = 7.6f, width = 3),
                Fan('w', at = 29 to 5, dir = Dir.LEFT, reach = 10, speed = 2.4f, width = 3),
                Laser('L', from = 18 to 1, to = 18 to 7, on = 1.1f, off = 1.3f),
                Power('L', false),
            ),
            traps = listOf(
                trap(Zone(8.5f, 5f, 12.5f, 8.5f), Play(Card.THROTTLE), FanSet('f', 9.4f)),
                trap(Zone(12.5f, 4f, 18.0f, 8.5f), Play(Card.SHORT_CIRCUIT), Power('L', true), say("Laser gate plus headwind. Classic.", "Laser-Tor plus Gegenwind. Klassiker.")),
            ),
            hint = T("Float upstairs via the vertical stream, pause for the beam to blink off, push through the breeze, and leap the gap.", "Schweb im Aufwind hinauf, warte auf die Strahlenpause, kämpf gegen den Luftzug an und überquer den Spalt."),
        ) {
            border(); floor()
            fill(9..11, 1..1, 'v')
            fill(12..22, 8..14)
            fill(24..30, 8..14)
            put(23, 14, '^')
            spawn(3, 14); door(28, 7)
        },

        // 4-40 — Flip Bit: right-to-left reverse room with inverted controls, a cycling mid-room laser gate, and a collapsing exit pit.
        Level(
            name = T("Flip Bit", "Bit-Wechsel"),
            intro = T("Endianness reversed. Everything runs right to left.", "Byte-Reihenfolge gedreht. Alles läuft von rechts nach links."),
            start = listOf(
                Laser('L', from = 14 to 1, to = 14 to 14, on = 1.0f, off = 1.4f),
            ),
            traps = listOf(
                trap(BeforeX(23.5f), Play(Card.TWISTED), Swap(true), say("Wrong endianness. Steering inverted.", "Falsche Byte-Reihenfolge. Lenkung invertiert.")),
                trap(BeforeX(9.0f), Play(Card.COLLAPSE), Fall('q')),
            ),
            hint = T("Run left from spawn; once keys flip, hold right to hop pit one, time the beam, and jump both remaining pits.", "Lauf nach links los; nach dem Tausch nach rechts halten, über Grube eins springen, Strahl abpassen und beide letzten Löcher überspringen."),
        ) {
            border(); floor()
            pit(20..20)
            pit(11..11)
            pit(5..5); fill(5..5, 15..17, 'q')
            spawn(27, 14); door(2, 14)
        },

        // 4-41 — Ghost Process: Undo rewinds you right in front of a fast chasing wall W while two hidden spikes sprout ahead.
        Level(
            name = T("Ghost Process", "Geisterprozess"),
            intro = T("Idle process behind you. Until you get near the door.", "Schlafender Prozess hinter dir. Bis du fast am Ziel bist."),
            legend = mapOf('s' to Glyph(spike = true, hidden = true)),
            traps = listOf(
                trap(PastX(22.0f), Play(Card.UNDO), Undo(1.3f), Play(Card.STALKER), Chase('W', 7.0f, left = 0f, right = 18f), Play(Card.SPIKE_SEED), Show('s'), say("Rewound right in front of the chasing wall.", "Direkt vor die Verfolger-Wand zurückgespult.")),
            ),
            hint = T("Nearing the door rewinds you in front of a rushing wall: sprint right and hop both newly sprouted spikes.", "Vor dem Tor wirst du vor eine heranrasende Wand zurückgespult: Sprinte nach rechts und spring über beide frischen Stacheln."),
        ) {
            border(); floor()
            fill(5..7, 10..14, 'W')
            put(17, 14, 's')
            put(23, 14, 's')
            spawn(9, 14); door(28, 14)
        },

        // 4-42 — Watchdog: blinking catwalk + vertical bobbing saw; rematch adds a second vertical saw.
        Level(
            name = T("Watchdog", "Watchdog"),
            intro = T("Vertical blade patrolling past the blinking catwalk.", "Vertikale Klinge patrouilliert hinter dem blinkenden Steg."),
            traps = listOf(
                trap(PastX(7.5f), Play(Card.CRUMBLE), Blink('a', on = 1.8f, off = 1.1f), say("Watchdog keeps cutting the power.", "Der Watchdog kappt ständig den Strom.")),
                trap(PastX(11.0f), Play(Card.DEVIL_SAW), PathSaw(4.2f, 17f to 11.5f, 17f to 14.5f, r = 0.55f)),
            ),
            hint = T("Time the blinking bridge and run under the vertical saw as it rises to reach the door.", "Pass die blinkende Brücke ab und lauf unter der vertikalen Säge durch, sobald sie hochfährt."),
            rematch = listOf(
                Round(
                    T("Second watchdog thread spawned.", "Zweiter Watchdog-Thread gestartet."),
                    hint = T("Pass under the first vertical saw as before, then time the second vertical saw guarding the exit.", "Lauf wie zuvor unter der ersten Säge durch und pass danach die zweite vertikale Säge vor der Tür ab."),
                    traps = listOf(
                        trap(PastX(7.5f), Play(Card.CRUMBLE), Blink('a', on = 1.8f, off = 1.1f)),
                        trap(PastX(11.0f), Play(Card.DEVIL_SAW), PathSaw(4.2f, 17f to 11.5f, 17f to 14.5f, r = 0.55f)),
                        trap(PastX(17.5f), PathSaw(4.2f, 23f to 11.5f, 23f to 14.5f, r = 0.55f), say("Two vertical blades. Double the uptime.", "Zwei vertikale Klingen. Doppelte Betriebszeit.")),
                    ),
                ) {},
            ),
        ) {
            border(); floor()
            pit(10..14); fill(10..14, 15..15, 'a')
            spawn(3, 14); door(28, 14)
        },

        // 4-43 — Null Pointer: top-to-bottom 3-tier descent past a split reversing belt over floor spikes and a bottom-tier laser gate.
        Level(
            name = T("Null Pointer", "Nullzeiger"),
            intro = T("Falling straight down the call stack.", "Freier Fall durch den Call-Stack."),
            start = listOf(
                Belt('b', speed = 4.2f),
                Laser('L', from = 25 to 11, to = 25 to 14, on = 1.5f, off = 1.1f),
                Power('L', false),
            ),
            traps = listOf(
                trap(Zone(12.0f, 6f, 19.5f, 10.5f), Play(Card.BACKDRAFT), Belt('b', -5.4f), Play(Card.SHORT_CIRCUIT), Power('L', true), say("Mid-tier belt flipped, bottom laser armed.", "Mittleres Band gedreht, Laser unten scharf.")),
            ),
            hint = T("Drop onto the mid belt, jump the gap over the spikes against the reversal, fall below, and time the bottom laser.", "Lass dich aufs mittlere Band fallen, spring gegen den Rückwärtslauf über Lücke und Stacheln, fall runter und pass unten den Laser ab."),
        ) {
            border(); floor()
            fill(1..12, 5..5)
            fill(11..13, 10..10, 'b')
            fill(16..19, 10..10, 'b')
            fill(8..16, 14..14, '^')
            spawn(3, 4); door(28, 14)
        },

        // 4-44 — Thermal Runaway: hot plates + suspended heatsink island + hot island over pit + cycling laser.
        Level(
            name = T("Thermal Runaway", "Hitzestau"),
            intro = T("Hot islands over nothing. Cool off on the middle ledge.", "Heiße Inseln über dem Nichts. Abkühlung gibt's in der Mitte."),
            start = listOf(
                Heat('h', rise = 1.9f, load = true),
                Heatsink('k', cools = "hm"),
                Heat('m', rise = 1.9f, load = true),
                Laser('L', from = 22 to 1, to = 22 to 14, on = 0.85f, off = 1.65f),
            ),
            traps = listOf(
                trap(PastX(5.5f), Play(Card.OVERCLOCKED), HeatSpike('h', 0.55f), say("First bank glowing hot. Smells like burnt pixels.", "Erste Bank glüht schon. Riecht nach verbrannten Pixeln.")),
                trap(PastX(9.5f), Fall('p')),
                trap(PastX(16.0f), HeatSpike('m', 0.45f)),
            ),
            hint = T("Leap the scorching bank onto the cool middle island, wait for the beam, then clear the second hot ledge.", "Spring über die erste heiße Zone auf die kühle Mittelinsel, warte den Strahl ab und überspring dann die zweite heiße Platte."),
        ) {
            border(); floor()
            fill(6..10, 15..17, 'h')
            pit(11..25)
            fill(11..12, 15..17, 'p')
            fill(13..15, 14..14, 'k')
            fill(18..20, 14..14, 'm')
            fill(23..25, 14..14)
            spawn(3, 14); door(28, 14)
        },

        // 4-45 — False Positive: FakeWin clear screen sends the real door back to spawn (4, 14), unleashes a brisk chasing saw, and pops two hidden spikes.
        Level(
            name = T("False Positive", "Fehlalarm"),
            intro = T("Ticket resolved. Or maybe bounced back.", "Ticket gelöst. Oder zurückgeschickt."),
            legend = mapOf('s' to Glyph(spike = true, hidden = true)),
            traps = listOf(
                trap(AtDoor, FakeWin(FakeEnd.CLEAR, null, DoorTo(4, 14, 40f), Play(Card.SPIKE_SEED), Show('s'), Play(Card.DEVIL_SAW), PathSaw(4.8f, 30f to 14.5f, 6f to 14.5f, r = 0.55f), say("False positive. Real door bounced back to spawn.", "Fehlalarm. Die echte Tür liegt wieder am Start."))),
            ),
            hint = T("Tag the decoy door on the right, outrun the blade back to the left, and jump both revealed spikes to finish.", "Berühr die Attrappe rechts, lauf der Klinge zurück nach links davon und überspring beide aufgetauchten Stacheln."),
        ) {
            border(); floor()
            put(16, 14, 's')
            put(10, 14, 's')
            spawn(3, 14); door(26, 14)
        },

        // 4-46 — Panic Mode: alternating-gravity gauntlet — flip up over spikes, drop to a safe center island, flip up again into a real ceiling headwind, drop to the door.
        Level(
            name = T("Panic Mode", "Panikmodus"),
            intro = T("Gravity toggling in a wind tunnel.", "Schwerkraft im Windkanal außer Kontrolle."),
            start = listOf(
                Fan('f', at = 29 to 1, dir = Dir.LEFT, reach = 14, speed = 1.8f, width = 3),
            ),
            traps = listOf(
                trap(PastX(6.0f), Play(Card.UPSIDE_DOWN), Gravity(true), say("Inverted wind tunnel. Mind your hair.", "Invertierter Windkanal. Frisur im Eimer.")),
                trap(PastX(12.8f), Gravity(false)),
                trap(PastX(17.5f), Gravity(true), Play(Card.THROTTLE), FanSet('f', 2.4f)),
                trap(PastX(23.0f), Gravity(false)),
            ),
            hint = T("Flip up above the opening spikes, touch down at center, flip up against the wind, hop the ceiling spike, and drop to exit.", "An die Decke über die ersten Spitzen, mittig landen, wieder hoch gegen den Wind, den Deckenstachel überspringen und zur Tür fallen."),
        ) {
            border(); floor()
            fill(8..11, 14..14, '^')
            fill(10..11, 1..1, 'v')
            fill(15..16, 1..1, 'v')
            fill(21..24, 14..14, '^')
            put(23, 1, 'v')
            spawn(3, 14); door(28, 14)
        },

        // 4-47 — Bus Error: low-ceiling tunnel sprint chased by wall W across a crumbling bridge + backward brake belt + collapsing exit pit; rematch bluffs pit + pops exit spike.
        Level(
            name = T("Bus Error", "Busfehler"),
            intro = T("Bus compressed from behind. Don't stall.", "Bus von hinten gequetscht. Nicht trödeln."),
            legend = mapOf('s' to Glyph(spike = true, hidden = true)),
            start = listOf(
                Belt('b', speed = -3.8f),
            ),
            traps = listOf(
                trap(PastX(5.5f), Play(Card.STALKER), Chase('W', 7.2f, left = 0f, right = 23f), say("Bus bandwidth shrinking. You're the bottleneck.", "Bandbreite schrumpft. Du bist der Flaschenhals.")),
                trap(Touch('c'), Play(Card.CRUMBLE), Fall('c'), delay = 0.45f),
                trap(PastX(14.5f), Play(Card.COLLAPSE), Fall('q')),
            ),
            hint = T("Stay ahead of the sliding wall over the fragile bridge and brake belt, then leap the last collapsing pit.", "Bleib vor der schiebenden Wand, renn über den brüchigen Steg und das Bremsband und spring über die letzte Grube."),
            rematch = listOf(
                Round(
                    T("Bus error escalated. Exit spike armed.", "Busfehler eskaliert. Ausgangs-Stachel scharf."),
                    hint = T("Outrun the chasing wall as before; the pit card is a bluff, so save your jump for the hidden spike right before the door.", "Lauf der Wand wie zuvor davon; die Gruben-Karte ist ein Bluff, spar dir den Sprung für den versteckten Stachel vor der Tür."),
                    traps = listOf(
                        trap(PastX(5.5f), Play(Card.STALKER), Chase('W', 7.2f, left = 0f, right = 23f)),
                        trap(Touch('c'), Play(Card.CRUMBLE), Fall('c'), delay = 0.45f),
                        trap(PastX(14.5f), Bluff(Card.COLLAPSE)),
                        trap(PastX(20.5f), Play(Card.SPIKE_SEED), Show('s'), say("Floor held. The exit didn't.", "Boden hielt. Der Ausgang nicht.")),
                    ),
                ) {
                    fill(21..23, 15..17, '#')
                    put(25, 14, 's')
                },
            ),
        ) {
            border(); floor()
            fill(1..3, 10..14, 'W')
            fill(10..18, 1..13)
            pit(14..16); fill(14..16, 15..17, 'c')
            fill(17..19, 15..17, 'b')
            pit(21..23); fill(21..23, 15..17, 'q')
            spawn(4, 14); door(28, 14)
        },

        // 4-48 — sudo halt -p (192-Level Grand Finale, 2 bespoke gauntlet rooms):
        // Room 0: Blinking bridge + active headwind fan -> cycling laser gate -> collapsing 2-tile pit -> Extend(into = 1).
        // Room 1: Inverted controls past a cycling laser gate + vertical bobbing saw -> restore controls -> horizontal boss saw guarding the final halt door.
        Level(
            name = T("sudo halt -p", "sudo halt -p"),
            intro = T("sudo halt -p. Bold of you to assume I have a power button.", "sudo halt -p. Mutig, zu glauben, ich hätte einen Ausschalter."),
            rooms = 2,
            start = listOf(
                Fan('f', at = 13 to 12, dir = Dir.LEFT, reach = 11, speed = 2.2f, width = 3),
                Fan('g', at = 30 to 12, dir = Dir.LEFT, reach = 11, speed = 2.0f, width = 3),
                Laser('L', from = 18 to 1, to = 18 to 14, on = 0.8f, off = 1.8f),
                Laser('M', from = roomX(1, 11) to 1, to = roomX(1, 11) to 14, on = 0.8f, off = 1.8f),
            ),
            traps = listOf(
                trap(PastX(7.5f), Play(Card.CRUMBLE), Blink('a', on = 1.6f, off = 1.2f), say("Blinking bridge in a headwind. I saved the good stuff.", "Blinkende Brücke im Gegenwind. Das Beste hab ich mir aufgehoben.")),
                trap(PastX(19.5f), Play(Card.COLLAPSE), Fall('p')),
                trap(AtDoor, Play(Card.GRAND_FINALE), Power('g', false), Extend(into = 1, top = 12, bottom = 14, warn = 0.6f, door = roomX(1, 28) to 14,
                    line = T("halt: permission denied. One more room.", "halt: Zugriff verweigert. Noch ein Raum."))),
                trap(PastX(roomX(1, 5.5f)), Play(Card.TWISTED), Swap(true), say("Room two, keys backwards. Don't panic on the home stretch.", "Raum zwei, Tasten verkehrt. Bloß keine Panik auf den letzten Metern.")),
                trap(PastX(roomX(1, 10.5f)), Play(Card.DEVIL_SAW), PathSaw(2.4f, roomX(1, 17f) to 10.5f, roomX(1, 17f) to 14.5f, r = 0.5f)),
                trap(PastX(roomX(1, 19.5f)), Swap(false)),
                trap(PastX(roomX(1, 20.5f)), PathSaw(4.4f, roomX(1, 27f) to 14.5f, roomX(1, 21f) to 14.5f, r = 0.55f), say("One last saw. Pull my plug if you can.", "Noch eine letzte Säge. Zieh mir den Stecker, wenn du kannst.")),
            ),
            hint = T("Clear the blinking bridge, beam, and pit against the wind; in room two dodge beam and vertical blade with flipped keys, then jump the final saw.", "Erst Blinkbrücke, Laser und Loch gegen den Wind meistern; in Raum zwei Strahl und Vertikalsäge mit gedrehter Steuerung passieren, zuletzt über die Boss-Säge springen."),
        ) {
            border(); floor()
            room(0) {
                pit(10..13); fill(10..13, 15..15, 'a')
                pit(23..24); fill(23..24, 15..17, 'p')
                spawn(3, 14); door(28, 14)
            }
            room(1) {
            }
        },
    )
}
