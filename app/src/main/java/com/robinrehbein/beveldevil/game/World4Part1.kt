package com.robinrehbein.beveldevil.game

import com.robinrehbein.beveldevil.game.Action.*
import com.robinrehbein.beveldevil.game.Trigger.*

/**
 * World 4, Act 1 ("Kernel Panic", levels 4-1 to 4-16): Layer 4 — ROOT #.
 * Every room is audited by [World4DesignTest] against the V2 quality gates (H2 naive runs, H7 slop,
 * H15 trap teeth, H8 card lint & PlayedCardsFire, H19 say lint, H20 adjacent room variety).
 */
object World4Part1 {
    val levels: List<Level> = listOf(

        // 4-1 — sudo: two collapsing pits separated by a dropping ceiling slab (bait it, then hop), plus a Bluff rematch!
        Level(
            name = T("sudo", "sudo"),
            intro = T("Root shell opened. Mind the floor.", "Root-Shell offen. Achte auf den Boden."),
            traps = listOf(
                trap(PastX(9.5f), Play(Card.COLLAPSE), Fall('a'), say("First pit is complimentary.", "Die erste Grube geht aufs Haus.")),
                trap(PastX(13.0f), Play(Card.HEADBUTT), Fall('h'), say("The ceiling drops right after you land.", "Die Decke fällt direkt nach deiner Landung.")),
                trap(PastX(21.5f), Fall('b'), say("Second pit. Same contract.", "Zweite Grube. Gleicher Vertrag.")),
            ),
            hint = T("Jump the first pit, then stop: let the ceiling slab land before you hop over it.", "Über die erste Grube, dann stopp: Lass den Block landen, bevor du drüberspringst."),
            rematch = listOf(
                Round(
                    T("Same shell. Different permissions.", "Gleiche Shell. Andere Rechte."),
                    hint = T("The first card is a bluff: jump there and the ceiling drops. Walk, then let the slab land.", "Die erste Karte blufft: Wer springt, kriegt die Decke ab. Lauf drüber, dann Block abwarten."),
                    traps = listOf(
                        trap(PastX(9.0f), Bluff(Card.COLLAPSE), say("Floor holds this time. Go ahead, jump anyway.", "Der Boden hält diesmal. Spring ruhig trotzdem.")),
                        trap(Airborne(7.0f, 14.0f), Fall('k'), say("Reflex jump detected. Ceiling deployed.", "Reflexsprung erkannt. Decke ausgelöst.")),
                        trap(PastX(13.0f), Play(Card.HEADBUTT), Fall('h'), say("This block, however, is still very real.", "Dieser Block hier ist allerdings sehr echt.")),
                        trap(PastX(21.5f), Fall('b'), say("And so is the exit pit.", "Und die letzte Grube auch.")),
                    ),
                ) {
                    fill(10..12, 15..17, '#')
                    fill(9..14, 7..8, 'k')
                },
            ),
        ) {
            border(); floor()
            fill(14..20, 1..6)
            pit(10..12); fill(10..12, 15..17, 'a')
            fill(16..17, 7..8, 'h')
            pit(22..23); fill(22..23, 15..17, 'b')
            spawn(3, 14); door(28, 14)
        },

        // 4-2 — Permissions: upper shelf with a horizontal sliding spiked barrier + reactive landing spikes (zero drop traps -> H20 distinct).
        Level(
            name = T("Permissions", "Rechte"),
            intro = T("Read, write, execute. Mostly execute.", "Lesen, schreiben, ausführen. Meist ausführen."),
            legend = mapOf('s' to Glyph(spike = true, hidden = true), 'W' to Glyph(spike = true, dir = Dir.LEFT)),
            traps = listOf(
                trap(Zone(10.5f, 8f, 14f, 11.5f), Play(Card.STALKER), Chase('W', 5.0f, left = 10f, right = 0f), say("Write lock sliding in from the right.", "Schreibsperre rutscht von rechts rein.")),
                trap(PastX(21f), Play(Card.SPIKE_SEED), Show('s'), say("Execute bit set ahead of you.", "Execute-Bit direkt vor dir gesetzt.")),
            ),
            hint = T("Upstairs, hop the spikes sliding at you. One more grows just before the door.", "Oben über die Stacheln springen, die auf dich zurutschen. Kurz vor der Tür wächst noch einer."),
        ) {
            border(); floor()
            fill(6..8, 13..14)
            fill(10..27, 11..14)
            put(20, 10, 'W')
            put(23, 10, 's')
            spawn(3, 14); door(26, 10)
        },

        // 4-3 — Chmod 000: tight low tunnel with immediate ceiling crush (real teeth!) + crumbling exit bridge.
        Level(
            name = T("Chmod 000", "Chmod 000"),
            intro = T("Access denied. Also the headroom.", "Zugriff verweigert. Die Kopffreiheit auch."),
            traps = listOf(
                trap(PastX(9.0f), Play(Card.HEADBUTT), Fall('h'), say("Low clearance. Now zero clearance.", "Niedrige Decke. Jetzt gar keine mehr.")),
                trap(Touch('c'), Play(Card.CRUMBLE), Fall('c'), say("Temporary bridge unlinked.", "Temporäre Brücke ausgehängt."), delay = 0.50f),
            ),
            hint = T("Step into the tunnel and stop: the slab lands ahead of you. Climb it, then sprint the planks.", "Im Tunnel gleich stehen bleiben: Der Block fällt vor dir. Rüberklettern, am Steg rennen."),
        ) {
            border(); floor()
            fill(8..19, 1..9)
            fill(11..13, 10..11, 'h')
            pit(20..22); fill(20..22, 15..17, 'c')
            spawn(3, 14); door(28, 14)
        },

        // 4-4 — Fork Bomb: two-tier saw arena where both saws fork in as traps (passes H17 + H2!).
        Level(
            name = T("Fork Bomb", "Fork-Bombe"),
            intro = T("One process was plenty. Here are two.", "Ein Prozess reichte völlig. Hier sind zwei."),
            traps = listOf(
                trap(PastX(7.5f), Play(Card.DEVIL_SAW), PathSaw(4.2f, 17f to 14.5f, 9f to 14.5f, r = 0.55f), say("Process spawned. Take the high ground.", "Prozess gestartet. Ab auf den Sims.")),
                trap(PastX(14.5f), PathSaw(4.2f, 26f to 14.5f, 19f to 14.5f, r = 0.55f), say("Forked a child process. It wants a hug.", "Kindprozess geforkt. Er will kuscheln.")),
            ),
            hint = T("Let the first saw roll under the middle shelf while you stand on it. Jump the second.", "Stell dich auf den mittleren Sims, die erste Säge rollt drunter durch. Über die zweite springen."),
        ) {
            border(); floor()
            fill(11..18, 13..13)
            spawn(3, 14); door(29, 14)
        },

        // 4-5 — Symlink: walled-off ground forces the floor portal onto an upper rail with a loop-back trap portal + 3-tile exit pit, plus a Bluff rematch!
        Level(
            name = T("Symlink", "Symlink"),
            intro = T("Shortcut. Straight to the upper rail.", "Abkürzung. Direkt aufs obere Gleis."),
            legend = mapOf('s' to Glyph(spike = true, hidden = true)),
            start = listOf(
                Portal('A', from = 9 to 14, to = 14 to 6),
                Portal('B', from = 18 to 6, to = 4 to 14, twoWay = false),
            ),
            traps = listOf(
                trap(Zone(20.5f, 4f, 24f, 7.5f), Play(Card.COLLAPSE), Fall('p'), say("Target missing on the upper rail.", "Ziel auf dem oberen Gleis fehlt.")),
            ),
            hint = T("The portal takes you up. The next one only sends you back: jump over it. And the pit after it.", "Das Portal bringt dich hoch. Das nächste nur zurück: Spring drüber. Und über die Grube danach."),
            rematch = listOf(
                Round(
                    T("Symlink repointed. Check the landing.", "Symlink umgebogen. Achte auf die Landung."),
                    hint = T("The pit is a bluff: keep walking. Save the jump for the spike just before the door.", "Die Grube ist ein Bluff: Lauf weiter. Spar dir den Sprung für den Stachel kurz vor der Tür."),
                    traps = listOf(
                        trap(Zone(20.5f, 4f, 24f, 7.5f), Bluff(Card.COLLAPSE)),
                        trap(Zone(21.5f, 4f, 25f, 7.5f), Play(Card.SPIKE_SEED), Show('s'), say("Bluff worked. Spike's three tiles right.", "Bluff geglückt. Stachel drei Felder weiter.")),
                    ),
                ) {
                    fill(22..24, 7..7, '#')
                    put(25, 6, 's')
                },
            ),
        ) {
            border(); floor()
            fill(11..30, 8..14)
            fill(14..29, 7..7)
            fill(22..24, 7..7, 'p')
            spawn(3, 14); door(28, 6)
        },

        // 4-6 — Redirect: belt speeds you toward a hidden collapsing pit, then reverses hard while an exit pit opens!
        Level(
            name = T("Redirect", "Umleitung"),
            intro = T("Standard output goes left. Yours too.", "Standardausgabe geht nach links. Du auch."),
            start = listOf(
                Belt('a', speed = 5.5f),
                Belt('b', speed = 4.5f),
            ),
            traps = listOf(
                trap(PastX(8.5f), Fall('p')),
                trap(PastX(15.5f), Play(Card.BACKDRAFT), Belt('b', -6.2f), say("Stream redirected straight back into the pit.", "Datenstrom direkt zurück in die Grube umgeleitet.")),
                trap(PastX(21.5f), Play(Card.COLLAPSE), Fall('q'), say("And the exit floor just dropped out.", "Und der Ausgangsboden ist auch weg.")),
            ),
            hint = T("Jump the pit, then keep pushing right when the second belt turns. One more pit before the door.", "Über die Grube, dann weiter nach rechts, auch wenn das Band umdreht. Vor der Tür kommt noch eine."),
        ) {
            border(); floor()
            fill(5..10, 15..17, 'a')
            pit(11..13); fill(11..13, 15..17, 'p')
            fill(14..21, 15..17, 'b')
            pit(23..25); fill(23..25, 15..17, 'q')
            spawn(3, 14); door(29, 14)
        },

        // 4-7 — Firewall Root: first laser snaps on as you approach; pad behind spawn drops it for 3.5s, then time the second laser gate.
        Level(
            name = T("Firewall Root", "Root-Firewall"),
            intro = T("Packet filter: drop all.", "Paketfilter: Alles verwerfen."),
            start = listOf(
                Laser('f', from = 16 to 1, to = 16 to 14),
                Power('f', false),
                Laser('g', from = 23 to 1, to = 23 to 14, on = 0.9f, off = 1.6f),
                Pad('1', at = 2 to 12),
            ),
            traps = listOf(
                trap(After(0.35f), Power('f', true)),
                trap(Pressed('1'), Play(Card.SHORT_CIRCUIT), Power('f', false), say("Port 443 briefly unblocked. Hurry.", "Port 443 kurz offen. Beeilung.")),
                trap(Pressed('1'), Power('f', true), delay = 3.5f),
                trap(Pressed('1', 2), Power('f', false)),
                trap(Pressed('1', 2), Power('f', true), delay = 3.5f),
                trap(Pressed('1', 3), Power('f', false)),
                trap(Pressed('1', 3), Power('f', true), delay = 3.5f),
            ),
            hint = T("Jump back onto the left ledge to drop laser one, dash through, and wait out the pulsing second beam.", "Spring links hoch auf den Sims, schalt den ersten Laser ab, lauf durch und pass den zweiten Strahl ab."),
        ) {
            border(); floor()
            fill(1..4, 13..13)
            spawn(7, 14); door(28, 14)
        },

        // 4-8 — Overclock Max: thermal banks + dropping ceiling slab over the heatsink + Rematch with hidden exit spikes!
        Level(
            name = T("Overclock Max", "Übertaktung Max"),
            intro = T("Thermal throttling disabled. Wear oven mitts.", "Thermische Drosselung aus. Topflappen einpacken."),
            start = listOf(
                Heat('h', rise = 1.8f, load = true),
                Heatsink('k', cools = "hm"),
                Heat('m', rise = 1.8f, load = true),
            ),
            traps = listOf(
                trap(PastX(6f), Play(Card.OVERCLOCKED), HeatSpike('h', 0.4f), say("Core temperature climbing fast.", "Kerntemperatur steigt rapide.")),
                trap(PastX(12.5f), Play(Card.HEADBUTT), Fall('c'), say("Heat spreader dropping right onto the sink.", "Deckenblock fällt direkt auf den Kühlkörper.")),
                trap(PastX(17f), HeatSpike('m', 0.4f), say("Second bank is even warmer.", "Die zweite Bank ist noch wärmer.")),
            ),
            hint = T("Jump the hot plates, then stop short of the heatsink until the block has landed. Then over it.", "Über die heißen Platten, dann vor dem Kühlkörper halten, bis der Block liegt. Dann drüber."),
            rematch = listOf(
                Round(
                    T("Same heat. Sharper finish.", "Gleiche Hitze. Schärferes Ende."),
                    hint = T("Let the block land as before. Then keep one jump ready: spikes grow just before the door.", "Lass den Block wieder erst landen. Und heb dir einen Sprung auf: Vor der Tür wachsen Stacheln."),
                    traps = listOf(
                        trap(PastX(6f), Play(Card.OVERCLOCKED), HeatSpike('h', 0.4f), say("Still hot. Still not my problem.", "Immer noch heiß. Immer noch nicht mein Problem.")),
                        trap(PastX(12.5f), Play(Card.HEADBUTT), Fall('c')),
                        trap(PastX(17f), HeatSpike('m', 0.4f)),
                        trap(PastX(20.5f), Play(Card.SPIKE_SEED), Show('s'), say("Bonus pins at the finish line.", "Zusatz-Pins an der Ziellinie.")),
                    ),
                ) {
                    put(25, 14, 's')
                },
            ),
            legend = mapOf('s' to Glyph(spike = true, hidden = true)),
        ) {
            border(); floor()
            fill(13..19, 1..6)
            fill(15..16, 7..8, 'c')
            fill(6..11, 15..17, 'h')
            fill(14..16, 15..17, 'k')
            fill(17..23, 15..17, 'm')
            spawn(3, 14); door(28, 14)
        },

        // 4-9 — Inverted Stack: gravity flips to ceiling to clear a spiked trench & wall, then flips back cleanly.
        Level(
            name = T("Inverted Stack", "Stack auf dem Kopf"),
            intro = T("Stack pointer inverted. Watch the ceiling.", "Stack-Pointer invertiert. Achte auf die Decke."),
            traps = listOf(
                trap(PastX(7.5f), Play(Card.UPSIDE_DOWN), Gravity(true), say("Heap and stack swapped. Mind your head.", "Heap und Stack getauscht. Kopf einziehen.")),
                trap(PastX(21.5f), Gravity(false), say("Stack restored. Gravity back online.", "Stack wiederhergestellt. Schwerkraft zurück.")),
            ),
            hint = T("Just walk on: before the spikes, gravity flips. On the ceiling, hop the one spike past the wall.", "Geh einfach weiter, vor den Stacheln kippt alles. An der Decke dann über den Stachel springen."),
        ) {
            border(); floor()
            fill(10..12, 14..14, '^')
            fill(13..16, 6..14)
            put(17, 1, 'v')
            spawn(3, 14); door(28, 14)
        },

        // 4-10 — Keymap: inverted left/right controls across two clean pits.
        Level(
            name = T("Keymap", "Tastenbelegung"),
            intro = T("Keyboard layout updated to Dvorak-Hell.", "Tastaturlayout auf Dvorak-Hölle geändert."),
            traps = listOf(
                trap(PastX(7f), Play(Card.TWISTED), Swap(true), say("Left is right now. Muscle memory? Overrated.", "Links ist jetzt rechts. Muskelgedächtnis wird überschätzt.")),
                trap(PastX(24f), Swap(false), say("Layout restored. Just in time.", "Layout zurückgesetzt. Gerade rechtzeitig.")),
            ),
            hint = T("Controls invert after you start moving: hold left to move right and hop both pits cleanly.", "Gleich nach dem Start sind die Tasten vertauscht: Halt links, um nach rechts zu laufen."),
        ) {
            border(); floor()
            pit(11..13)
            pit(18..20)
            spawn(3, 14); door(28, 14)
        },

        // 4-11 — Vent Shaft: vertical fan lifts you to an upper ledge whose bridge crumbles, plus a Bluff+Collapse rematch!
        Level(
            name = T("Vent Shaft", "Luftschacht"),
            intro = T("Fan curve set to aggressive.", "Lüfterkurve auf aggressiv gestellt."),
            start = listOf(
                Fan('f', at = 11 to 15, dir = Dir.UP, reach = 10, speed = 7.5f, width = 3),
            ),
            traps = listOf(
                trap(Zone(10.5f, 5f, 14.5f, 8.5f), Play(Card.THROTTLE), FanSet('f', 9.5f), say("RPM spike. Step off the shaft fast.", "Drehzahlspitze. Schnell aus dem Schacht.")),
                trap(Touch('b'), Play(Card.CRUMBLE), Fall('b'), say("Shelf integrity: deprecated.", "Steg-Integrität: veraltet."), delay = 0.55f),
            ),
            hint = T("Ride the fan up, step off to the right at once, and keep running: the planks crumble.", "Fahr mit dem Lüfter hoch, sofort rechts raus und weiterrennen: Die Planken bröckeln."),
            rematch = listOf(
                Round(
                    T("Fan curve patched. Floor warranty void.", "Lüfterkurve gepatcht. Bodengarantie erloschen."),
                    hint = T("The bridge holds this time. The floor just before the door does not: jump there.", "Die Brücke hält diesmal. Der Boden kurz vor der Tür nicht: Dort springen."),
                    traps = listOf(
                        trap(Zone(10.5f, 5f, 14.5f, 8.5f), Play(Card.THROTTLE), FanSet('f', 9.5f)),
                        trap(Touch('b'), Bluff(Card.CRUMBLE)),
                        trap(Zone(21.5f, 4f, 25f, 8.5f), Play(Card.COLLAPSE), Fall('p'), say("Bridge held. The landing did not.", "Brücke hielt. Die Landung nicht.")),
                    ),
                ) {
                    pit(24..25)
                    fill(24..25, 8..17, 'p')
                },
            ),
        ) {
            border(); floor()
            fill(14..18, 8..8)
            fill(19..21, 8..8, 'b')
            fill(22..30, 8..14)
            fill(11..13, 1..1, 'v')
            spawn(3, 14); door(28, 7)
        },

        // 4-12 — Bit Rot: two-tier switchback balcony pad flips the wall off and powers the bridge on a 4.2s clock (distinct from 4-7!).
        Level(
            name = T("Bit Rot", "Bit-Fäule"),
            intro = T("Memory corruption: 100% intentional.", "Speicherfehler: 100 % Absicht."),
            start = listOf(
                Circuit('w', on = true),
                Circuit('b', on = false),
                Pad('1', at = 7 to 10),
            ),
            traps = listOf(
                trap(Pressed('1'), Play(Card.BIT_FLIP), BitFlip('w', 'b'), Clock('b', on = 4.2f, off = 60f), say("Bit flipped. Bridge holds for four seconds.", "Bit gekippt. Die Brücke hält vier Sekunden.")),
                trap(Pressed('1', 2), Clock('b', on = 4.2f, off = 60f)),
                trap(Pressed('1', 3), Clock('b', on = 4.2f, off = 60f)),
            ),
            hint = T("From the step by the wall, jump left up to the balcony switch. Then sprint: the bridge is timed.", "Von der Stufe vor der Wand links hoch zum Schalter. Dann rennen: Die Brücke hält nur kurz."),
        ) {
            border(); floor()
            fill(11..12, 13..13)
            fill(6..9, 11..11)
            fill(14..15, 1..14, 'w')
            pit(17..22); fill(17..22, 15..15, 'b')
            spawn(3, 14); door(28, 14)
        },

        // 4-13 — Rollback: Ctrl+Z rewinds you near the door while two spiked gates slide down onto the runway.
        Level(
            name = T("Rollback", "Rollback"),
            intro = T("Git revert: your progress.", "Git Revert: dein Fortschritt."),
            legend = mapOf('c' to Glyph(spike = true, dir = Dir.UP)),
            traps = listOf(
                trap(PastX(22.5f), Play(Card.UNDO), Undo(1.4f), Move('c', 0f, 7f, 16f), say("Reverted to previous commit. Mind the merge conflicts.", "Auf alten Commit zurückgesetzt. Vorsicht, Merge-Konflikte.")),
            ),
            hint = T("Near the door you get rewound and two spikes drop in. Second time round, hop both.", "Vor der Tür wirst du zurückgespult, und zwei Stacheln kommen runter. Dann spring über beide."),
        ) {
            border(); floor()
            fill(15..24, 1..6)
            put(17, 7, 'c'); put(22, 7, 'c')
            spawn(3, 14); door(28, 14)
        },

        // 4-14 — Runaway Daemon: door flees overhead to the far left while a pit opens and a wall chases you, plus a return-pit rematch!
        Level(
            name = T("Runaway Daemon", "Ausreißer"),
            intro = T("The exit has root privileges now.", "Der Ausgang hat jetzt Root-Rechte."),
            traps = doorTrail(
                PastX(17.5f), 25, 14, listOf(DoorTo(25, 4, 34f), DoorTo(3, 4, 34f), DoorTo(3, 14, 34f)),
                first = listOf(Play(Card.SHY_DOOR), Fall('p'), say("Daemon relocated to /tmp. Turn around.", "Daemon nach /tmp verschoben. Dreh um.")),
            ) + listOf(
                trap(PastX(17.5f), Play(Card.STALKER), Chase('W', 3.4f, left = 30f, right = 0f), delay = 0.25f),
            ),
            hint = T("Run at the door until it flees, brake before the pit, and run back left ahead of the wall.", "Lauf auf die Tür zu, bis sie flieht, brems vor der Grube und renn vor der Wand nach links zurück."),
            rematch = listOf(
                Round(
                    T("Daemon patched your escape route.", "Der Daemon hat deinen Fluchtweg gepatcht."),
                    hint = T("The door flees as before, but now a pit opens on your way back: run left and jump it.", "Scheuche die Tür wie zuvor nach links und spring auf der Flucht vor der Wand über die neue Grube."),
                    traps = doorTrail(
                        PastX(17.5f), 25, 14, listOf(DoorTo(25, 4, 34f), DoorTo(3, 4, 34f), DoorTo(3, 14, 34f)),
                        first = listOf(Play(Card.SHY_DOOR), Fall('p')),
                    ) + listOf(
                        trap(PastX(17.5f), Play(Card.STALKER), Chase('W', 3.4f, left = 30f, right = 0f), delay = 0.25f),
                        trap(PastX(17.5f), Play(Card.COLLAPSE), Fall('q'), say("Shortcut back? Unmounted.", "Rückweg? Ausgehängt."), delay = 0.30f),
                    ),
                ) {
                    pit(11..12); fill(11..12, 15..17, 'q')
                },
            ),
        ) {
            border(); floor()
            pit(19..21); fill(19..21, 15..17, 'p')
            fill(30..30, 10..14, 'W')
            spawn(7, 14); door(25, 14)
        },

        // 4-15 — Not A Troll: deadpan FakeWin clear screen spits you out while the real door flies upstairs, guarded by a surprise spike!
        Level(
            name = T("Not A Troll", "Kein Troll-Spiel"),
            intro = T("Ticket closed. Nothing to see here.", "Ticket geschlossen. Hier gibt es nichts zu sehen."),
            legend = mapOf('s' to Glyph(spike = true, hidden = true)),
            traps = listOf(
                trap(AtDoor, FakeWin(FakeEnd.CLEAR, null, DoorTo(26, 8, 18f), say("Congratulations! Just kidding. Real exit upstairs.", "Glückwunsch! Nur Spaß. Echter Ausgang oben."))),
                trap(Zone(15.5f, 4f, 22f, 9.5f), Play(Card.SPIKE_SEED), Show('s'), say("And one last pin on the upper floor.", "Und noch ein Stachel im Obergeschoss.")),
            ),
            hint = T("The first door is fake. Go back to the steps on the left, climb up, and hop the spike upstairs.", "Die erste Tür ist falsch. Zurück zu den Stufen links, dann hoch. Oben über den Stachel springen."),
        ) {
            border(); floor()
            fill(8..10, 13..13)
            fill(12..14, 11..11)
            fill(16..28, 9..9)
            put(21, 8, 's')
            spawn(3, 14); door(26, 14)
        },

        // 4-16 — kill -9 mephi (True Root Finale, 2 rooms): Room 0 fan climbs under spiked ceiling to the fake root door -> Annex into Room 1:
        // laser gate + boss patrolling saw + final collapse pit!
        Level(
            name = T("kill -9 mephi", "kill -9 mephi"),
            intro = T("You reached PID 666. Try stopping me.", "Du hast PID 666 erreicht. Versuch, mich zu stoppen."),
            rooms = 2,
            start = listOf(
                Fan('f', at = 12 to 15, dir = Dir.UP, reach = 9, speed = 7.5f, width = 3),
                Laser('L', from = roomX(1, 11) to 1, to = roomX(1, 11) to 14, on = 0.9f, off = 1.6f),
            ),
            traps = listOf(
                trap(Zone(11.5f, 6f, 15.5f, 9f), Play(Card.BACKDRAFT), FanSet('f', 9.5f), say("RPM limit removed. Say hi to the ceiling.", "Drehzahllimit aus. Grüß die Decke von mir.")),
                trap(AtDoor, Play(Card.GRAND_FINALE), Extend(into = 1, top = 6, bottom = 7, warn = 0.6f, door = roomX(1, 28) to 14,
                    line = T("sudo: wrong password. Next room.", "sudo: Falsches Passwort. Nächster Raum."))),
                trap(PastX(roomX(1, 12.0f)), Play(Card.DEVIL_SAW), PathSaw(3.6f, roomX(1, 20.5f) to 14.5f, roomX(1, 13.5f) to 14.5f, r = 0.55f), say("Kernel panic: deploying root saw.", "Kernel Panic: Root-Säge aktiviert.")),
                trap(PastX(roomX(1, 21.0f)), Play(Card.COLLAPSE), Fall('z'), say("Last trap. No, really this time.", "Letzte Falle. Nein, diesmal wirklich.")),
            ),
            hint = T("Fan up, then out to the right fast. Next room: wait for the laser, jump the saw, then the pit.", "Mit dem Lüfter hoch und schnell rechts raus. Nebenan: Laser abwarten, über Säge und Grube."),
        ) {
            border(); floor()
            room(0) {
                fill(12..14, 1..1, 'v')
                fill(15..30, 8..14)
                spawn(3, 14); door(28, 7)
            }
            room(1) {
                fill(1..6, 8..14)
                pit(22..23); fill(22..23, 15..17, 'z')
            }
        },
    )
}
