package com.robinrehbein.beveldevil.game

import com.robinrehbein.beveldevil.game.Action.*
import com.robinrehbein.beveldevil.game.Action.Circuit
import com.robinrehbein.beveldevil.game.Action.Laser
import com.robinrehbein.beveldevil.game.Action.Pad
import com.robinrehbein.beveldevil.game.Action.Saw
import com.robinrehbein.beveldevil.game.Trigger.*

/** World 1, levels 17-24 (block B of the V2 rebuild). */
object World1Part2B {
    private val hiddenSpike = Glyph(spike = true, hidden = true)
    private val hiddenCeilingSpike = Glyph(spike = true, dir = Dir.DOWN, hidden = true)

    val levels: List<Level> = listOf(
        // 17 — budget cuts: a gap opens in the floor ahead of you (and the ceiling over whoever stops to look at it is cut too), the landing is cut under whoever lands on it, the way up is
        // platforms over the pit, the second one gives way, the far end of the roof you climb onto is cut away under whoever runs on, and so
        // does the first piece of the upper floor on the way back to the door on management's desk. Rematch: the floor holds, but whoever
        // hops in the first stretch brings it down; the cuts have moved on to the walkers' road: a slab comes down in front of you
        // MECHANIC: Fall (floor cuts)
        Level(
            name = T("Night Shift", "Nachtschicht"),
            intro = T("Management is saving money now. On everything.", "Die Hausverwaltung spart neuerdings. An allem."),
            hint = T("Jump the first cut early, keep moving off the landing, and don't step onto the far roof terrace. The door sits up on the left.", "Spring früh über den ersten Schnitt, bleib auf der Landung nicht stehen, und betritt ganz hinten die Dachterrasse nicht. Die Tür steht oben links."),
            traps = listOf(
                trap(PastX(4f), Play(Card.CRUMBLE), Fall('a'), Move('c', 0f, 6f, 14f), Say(T("Budget cut: floor, tiles 7 to 9.", "Kürzung: Boden, Kacheln 7 bis 9."))),
                trap(Landed(10f, 13f), Fall('b'), Say(T("Landing fee: cancelled.", "Landegebühr: gestrichen.")), delay = 0.5f),
                trap(Touch('q'), Fall('q'), Say(T("Overtime is not paid. Neither is this step.", "Überstunden werden nicht bezahlt. Diese Stufe auch nicht.")), delay = 0.45f),
                trap(Touch('w'), Fall('w'), Say(T("Upper management cuts last.", "Die Chefetage kürzt zuletzt.")), delay = 0.4f),
                trap(Zone(28.6f, 7f, 30f, 9.5f), Move('z', 0f, 12f, 10f), Say(T("Roof terrace: outsourced.", "Dachterrasse: ausgelagert."))),
            ),
            rematch = listOf(
                Round(
                    T("Rematch. The cuts have been restructured.", "Revanche. Die K\u00fcrzungen wurden umstrukturiert."),
                    hint = T("Don't hop on the ground floor this time: walk until the upper slab drops in front of you, then jump it. Keep moving upstairs.", "Hüpf diesmal unten nicht: Geh weiter, bis die obere Platte vor dir fällt, dann spring drüber. Oben nicht stehen bleiben."),
                    traps = listOf(
                        trap(Airborne(3f, 8.5f), Fall('a'), Fall('b'), Say(T("Hopping is a cost centre. Cut.", "H\u00fcpfen ist eine Kostenstelle. Gestrichen."))),
                        trap(Zone(9.0f, 12f, 10.0f, 15.5f), Move('k', 0f, 5f, 20f), Say(T("Cuts go where you are going.", "Gek\u00fcrzt wird dort, wo du hinwillst."))),
                        trap(Touch('p'), Move('p', -3f, 0f, 12f), Say(T("This one is on probation.", "Diese hier ist in der Probezeit.")), delay = 0.2f),
                        trap(Touch('x'), Play(Card.SINKING), Fall('x'), Say(T("The ladder to management is short.", "Die Karriereleiter ist kurz.")), delay = 0.4f),
                        trap(Touch('w'), Fall('w'), Say(T("Upper management cuts last.", "Die Chefetage k\u00fcrzt zuletzt.")), delay = 0.4f),
                        trap(Zone(28.6f, 7f, 30f, 9.5f), Move('z', 0f, 12f, 10f), Say(T("The roof terrace is still outsourced.", "Die Dachterrasse ist immer noch ausgelagert."))),
                    ),
                ) { fill(11..13, 9..9, 'k'); fill(16..17, 7..7, 'x') },
            ),
        ) {
            border(); floor(); pit(16..30)
            fill(7..9, 15..17, 'a'); fill(10..12, 15..17, 'b'); fill(3..5, 8..8, 'c')
            fill(18..20, 13..13, 'p'); fill(23..24, 11..11, 'q'); fill(25..28, 9..14); fill(29..30, 9..9, 'z')
            fill(21..22, 7..7, 'w'); fill(2..20, 7..7); put(7, 6, '#')
            put(2, 14, 'P'); put(7, 5, 'D')
        },

        // 18 — the hour strikes: two saws roll in along the upper floor, the second one makes you leap off its end, down on the ground
        // floor the floor opens up ahead as you land, and the weight of the clock drops in front of the door in the middle.
        // Rematch: the hours come from behind, the keys turn, and at midnight they turn back
        // MECHANIC: Saw (chimes)
        Level(
            name = T("On the Hour", "Stundenschlag"),
            intro = T("Be right back. Just getting coffee.", "Bin gleich zurück. Nur kurz Kaffee holen."),
            hint = T("Hop both saws upstairs, jump the gap on the ground floor, and wait for the third saw to drop before the door.", "Spring oben über beide Sägen, unten über die Lücke und warte vor der Tür, bis das dritte Blatt gefallen ist."),
            traps = listOf(
                trap(PastX(5f), Play(Card.DEVIL_SAW), Saw(33f, 7.4f, -7f, 0f, 0.62f), Say(T("Ding. One o'clock.", "Ding. Ein Uhr."))),
                trap(Airborne(19.9f, 24f), Saw(33f, 7.4f, -8f, 0f, 0.62f), Say(T("Ding. Two o'clock. Punctual people leave early.", "Ding. Zwei Uhr. Pünktliche gehen früher."))),
                trap(Zone(18f, 12f, 20f, 15.5f), Saw(16f, 9.6f, 0f, 9f, 0.62f), Say(T("Three o'clock. The weight drops.", "Drei Uhr. Das Gewicht fällt."))),
                trap(Landed(27f, 31f), Move('g', 0f, 5f, 12f), Say(T("Lunch break. For the floor.", "Mittagspause. Für den Boden."))),
            ),
            rematch = listOf(
                Round(
                    T("Rematch. The clock runs backwards now.", "Revanche. Die Uhr läuft jetzt rückwärts."),
                    hint = T("First saw from the front, second from behind. Downstairs your keys flip and a fast saw rushes from the right until midnight.", "Die erste Säge kommt von vorn, die zweite von hinten. Unten drehen sich die Tasten und eine schnelle Säge rast von rechts, bis Mitternacht schlägt."),
                    traps = listOf(
                        trap(PastX(5f), Saw(33f, 7.4f, -10f, 0f, 0.62f), Say(T("Ding. Time zone: behind you.", "Ding. Zeitzone: hinter dir."))),
                        trap(Landed(14f, 25f), Saw(8f, 7.4f, 17f, 0f, 0.62f), Say(T("The cuckoo came out the back.", "Der Kuckuck kam hinten raus."))),
                        trap(Landed(27.5f, 31f), Play(Card.TWISTED), Swap(true), Say(T("Daylight saving: left is right.", "Zeitumstellung: links ist rechts."))),
                        trap(Landed(27.5f, 31f), Saw(33f, 14.4f, -17f, 0f, 0.62f), Say(T("Quarter past. From the other side.", "Viertel nach. Von der anderen Seite.")), delay = 0.5f),
                        trap(Zone(16.5f, 12f, 19f, 15.5f), Swap(false), Say(T("Midnight. The clock resets. So do your keys.", "Mitternacht. Die Uhr springt zurück. Deine Tasten auch."))),
                    ),
                ),
            ),
        ) {
            border(); floor(); fill(1..26, 8..8)
            fill(21..23, 15..17, 'g')
            put(2, 7, 'P'); put(13, 14, 'D')
        },

        // 19 — a hold pad under a trapdoor: the hatch above the pad is open only while somebody stands on it, so you jump straight up
        // through it (it waits while you are inside); pressing the pad also sends a slab down from the ceiling of the room above, where
        // you land, a second one comes down in front of whoever hurries on, and over the last stretch to the door in the middle of the
        // upper floor the ceiling lowers itself onto whoever waits
        // MECHANIC: hold pad (R2)
        Level(
            name = T("Waiting Room", "Wartezimmer"),
            intro = T("Have a seat for a second. I'll fetch the door.", "Setz dich kurz. Ich hole die Tür."),
            hint = T("Jump the two floor gaps, step on the pad and leap straight up through the hatch. Wait for each falling slab before you pass.", "Spring über die beiden Bodenlücken, tritt auf den Schalter und hüpf direkt durch die Luke nach oben. Warte vor jeder fallenden Platte, bevor du vorbeigehst."),
            start = listOf(Circuit('w'), Pad('1', at = 26 to 12, circuits = "w", mode = PadMode.HOLD)),
            traps = listOf(
                trap(PastX(7.6f), Fall('a'), Say(T("Please mind the gap. I dug it myself.", "Bitte Abstand halten. Ich habe ihn selbst gegraben."))),
                trap(PastX(13.8f), Fall('b'), Say(T("Another gap. Waiting rooms have a lot of those.", "Noch eine Lücke. Wartezimmer haben viele davon."))),
                trap(Pressed('1'), Play(Card.HEADBUTT), Move('x', 0f, 10f, 18f), Say(T("Next, please! ... Not you.", "Der Nächste, bitte! ... Nicht du.")), delay = 0.35f),
                trap(Zone(21.6f, 1f, 23.4f, 11f), Move('y', 0f, 8f, 18f), Say(T("Please wait to be called.", "Bitte warten, bis Sie aufgerufen werden."))),
                trap(Zone(15f, 1f, 17f, 11f), Move('l', 0f, 7.5f, 4.5f), Say(T("The ceiling is fully booked. Come back lower.", "Die Decke ist ausgebucht. Komm tiefer wieder."))),
            ),
        ) {
            border(); floor()
            fill(1..30, 11..11); fill(23..26, 11..11, 'w')
            fill(9..10, 15..17, 'a'); fill(15..16, 15..17, 'b')
            fill(19..21, 14..14); fill(22..27, 13..14)
            fill(25..26, 1..2, 'x'); fill(18..19, 1..2, 'y'); fill(12..16, 1..2, 'l')
            put(27, 12, '#')
            put(2, 14, 'P'); put(12, 10, 'D')
        },

        // 20 — disco: stones over the pit light up in turns, the way up is a stair (the dance floor behind it collapses as you land on
        // top), and the way back along the top is three more stones under a ceiling of spikes that comes down on whoever dances too long;
        // the exit is up on the DJ booth
        // MECHANIC: Blink (running light)
        Level(
            name = T("Disco Night", "Discoabend"),
            intro = T("Disco tonight. You're not invited.", "Heute Abend ist Disco. Du hast keine Einladung."),
            hint = T("The first stones vanish for good; the wide ones blink. Keep hopping across and back upstairs before the spiked ceiling catches you.", "Die schmalen Steine sind dauerhaft weg, die breiten blinken. Hüpf ohne Pause hinüber und oben zurück, bevor dich die Stacheldecke einholt."),
            legend = mapOf('C' to Glyph(spike = true, dir = Dir.DOWN)),
            traps = listOf(
                trap(PastX(3.5f), Blink('p', on = 0.05f, off = 60f), Blink('q', on = 0.05f, off = 60f), Blink('r', on = 0.05f, off = 60f), Blink('s', on = 0.05f, off = 60f),
                    Say(T("House lights off. Floor too.", "Saallicht aus. Der Boden auch."))),
                trap(Landed(9f, 12f), Blink('a', on = 1.8f, off = 0.9f), Say(T("Lights! ... Sometimes.", "Licht! ... Manchmal."))),
                trap(Landed(14f, 17f), Blink('b', on = 1.8f, off = 0.9f), Say(T("Next song. Same floor. Worse.", "Nächstes Lied. Gleicher Boden. Schlechter."))),
                trap(Landed(19f, 22f), Blink('c', on = 1.8f, off = 0.9f)),
                trap(Landed(28f, 31f), Play(Card.COLLAPSE), Move('C', 0f, 6.4f, 1.1f), Move('y', 0f, 4f, 6f), Say(T("Last dance. The ceiling joins in, the dance floor leaves.", "Letzter Tanz. Die Decke tanzt mit, die Tanzfläche geht."))),
                trap(Zone(22.5f, 5f, 26f, 9.5f), Blink('f', on = 1.8f, off = 0.9f)),
                trap(Zone(17.5f, 5f, 21f, 9.5f), Blink('g', on = 1.8f, off = 0.9f)),
                trap(Zone(12.5f, 5f, 16f, 9.5f), Blink('h', on = 1.8f, off = 0.9f)),
                trap(Zone(9f, 5f, 11f, 9.5f), Blink('z', on = 1.8f, off = 0.9f), Say(T("The exit has stage fright.", "Der Ausgang hat Lampenfieber."))),
            ),
        ) {
            border(); floor(); pit(8..23)
            fill(8..8, 15..17, 'p'); fill(12..13, 15..17, 'q'); fill(17..18, 15..17, 'r'); fill(22..23, 15..17, 's')
            fill(9..11, 15..17, 'a'); fill(14..16, 15..17, 'b'); fill(19..21, 15..17, 'c')
            fill(26..27, 13..14); fill(28..30, 11..14)
            fill(23..25, 9..9, 'f'); fill(18..20, 9..9, 'g'); fill(13..15, 9..9, 'h')
            fill(4..8, 9..9); fill(9..10, 9..9, 'z'); put(8, 8, '#'); put(7, 7, '#'); fill(4..6, 6..6)
            fill(9..27, 1..1, 'C')
            fill(24..25, 16..17, '.'); fill(24..25, 15..15, 'y')
            put(2, 14, 'P'); put(6, 5, 'D')
        },

        // 21 — the door is high up at the end of the left platform and there is no way up. A strip of the floor sinks as you come,
        // spikes grow after the hop; on the far bank sits the one slab that is different: step on it and slabs of concrete come down
        // from the ceiling and build the stairs, and the last bucket comes down on whoever is still standing on the slab. Rematch:
        // concrete only sets while you stand still, and whoever pushes on meets rebar
        // MECHANIC: Move (the room rebuilds itself)
        Level(
            name = T("Foundation", "Fundament"),
            intro = T("Concrete. Two inches. Fully inspected.", "Beton. Fünf Zentimeter. Alles geprüft."),
            hint = T("Jump the sinking strip and the spikes ahead, step onto the far bank to pour the stairs, then dodge the last bucket and climb quickly.", "Spring über den sinkenden Streifen und die Stacheln davor, tritt hinten aufs Ufer, um die Treppe zu gießen, weich dem letzten Eimer aus und klettere schnell hoch."),
            legend = mapOf('A' to Glyph(spike = true, hidden = true), 'B' to Glyph(spike = true, hidden = true)),
            traps = listOf(
                trap(PastX(8.0f), Move('f', 0f, 4f, 12f), Say(T("Floor strip 9 to 11: collected for recycling.", "Bodenstreifen 9 bis 11: wird recycelt."))),
                trap(Airborne(15f, 18.5f), Play(Card.SPIKE_SEED), Show('A'), Say(T("Rebar. Included in the price.", "Bewehrung. Im Preis inbegriffen."))),
                trap(Zone(27.2f, 13.2f, 31f, 14.0f), Move('s', 0f, 12f, 22f), Move('t', 0f, 10f, 22f), Move('u', 0f, 8f, 22f),
                    Say(T("Pour the stairs. Mind your head.", "Treppe gießen. Kopf einziehen."))),
                trap(Zone(27.2f, 13.2f, 31f, 14.0f), Move('x', 0f, 11f, 16f), Say(T("Last bucket. Whoever waits gets it.", "Letzter Eimer. Wer wartet, kriegt ihn ab.")), delay = 0.9f),
                trap(Touch('s'), Move('s', 0f, 12f, 12f), Say(T("The first step has set. Elsewhere.", "Die erste Stufe ist abgebunden. Woanders.")), delay = 1.0f),
                trap(Touch('t'), Move('t', 0f, 12f, 12f), Say(T("Second step: also on its way out.", "Zweite Stufe: ebenfalls auf dem Weg nach draußen.")), delay = 1.0f),
                trap(Touch('u'), Move('u', 0f, 12f, 12f), delay = 1.0f),
            ),
            rematch = listOf(
                Round(
                    T("Rematch. The concrete needs to cure.", "Revanche. Der Beton muss abbinden."),
                    hint = T("Walk, don't hop, across the ground floor this time. On the far bank, stop short of the corner and wait for the stairs to set.", "Geh unten diesmal, ohne zu hüpfen. Auf dem Ufer hinten bleib vor der Ecke stehen und warte, bis die Treppe gegossen ist."),
                    traps = listOf(
                        trap(Airborne(6.8f, 12.4f), Move('g', 0f, 4f, 14f), Say(T("Landing gear: removed. Nobody hops on my site.", "Fahrwerk: ausgebaut. Auf meiner Baustelle wird nicht gehüpft."))),
                        trap(Touch('f'), Move('f', 0f, 4f, 12f), Say(T("Walk, don't hop. The strip is still on its break.", "Gehen, nicht hüpfen. Der Streifen hat noch Pause.")), delay = 0.5f),
                        trap(Touch('b'), Bluff(Card.SPIKE_SEED), Move('b', 0f, 4f, 12f), Say(T("Rebar? ... Never mind. The plank is the problem.", "Bewehrung? ... Egal. Das Brett ist das Problem.")), delay = 0.5f),
                        trap(Zone(27.2f, 13.2f, 29.8f, 14.0f), Move('s', 0f, 12f, 26f), Move('t', 0f, 10f, 26f), Move('u', 0f, 8f, 26f),
                            Say(T("Stand still. Let it cure. Then leave.", "Stillhalten. Abbinden lassen. Dann gehen.")), delay = 0.65f),
                        trap(Zone(27.2f, 13.2f, 29.8f, 14.0f), Show('B'), Say(T("Rebar for whoever pushes on.", "Bewehrung für alle, die drängeln."))),
                        trap(Zone(27.2f, 13.2f, 29.8f, 14.0f), Move('k', 0f, 1.6f, 4f), delay = 2.1f),
                        trap(Touch('s'), Move('s', 0f, 12f, 12f), delay = 0.8f),
                        trap(Touch('t'), Move('t', 0f, 12f, 12f), delay = 0.8f),
                        trap(Touch('u'), Move('u', 0f, 12f, 12f), delay = 0.8f),
                    ),
                ) { fill(12..14, 15..17, 'g'); fill(15..16, 15..17, 'b'); put(22, 14, '.'); put(23, 14, '.'); put(30, 14, 'B') },
            ),
        ) {
            border(); floor(); pit(9..11)
            fill(9..11, 15..15, 'f')
            pit(15..16)
            put(22, 14, 'A'); put(23, 14, 'A')
            fill(27..30, 14..14, 'k'); fill(27..30, 1..2, 'x')
            fill(20..26, 1..1, 's'); fill(16..19, 1..1, 't'); fill(12..15, 1..1, 'u')
            fill(1..11, 9..9)
            put(1, 14, 'P'); put(11, 8, 'D')
        },

        // 22 — the airlock: along the upper floor through a pulsing beam, past a scanner that flashes on whoever lingers, to the pad,
        // which cuts the lock on the ground floor; the cycle fails and Mephi rewinds you a second, to just before the scanner, and the
        // scan runs again: whoever runs on at once walks into it (wait for the flash, then the pad is still pressed). Then you drop to the
        // ground floor and the next beam pulses on the way back to the door in the middle of the room
        // MECHANIC: laser gate (R1 switch + door cage)
        Level(
            name = T("Airlock", "Schleuse"),
            intro = T("Cycle time: a few seconds. Survivors: variable.", "Zykluszeit: wenige Sekunden. Überlebende: variabel."),
            hint = T("Cross the first beam when dark and dash straight to the pad. After the rewind, wait for the scanner flash to fade before dropping down for the last beam.", "Lauf bei Dunkelheit durch den ersten Strahl direkt zum Schalter. Nach dem Zurückspulen warte den kurzen Scan-Blitz ab, dann lass dich fallen und pass den letzten Strahl ab."),
            start = listOf(Circuit('w'), Pad('1', at = 22 to 7, circuits = "w", mode = PadMode.OFF)),
            traps = listOf(
                trap(PastX(6f), Laser('A', 12 to 1, 12 to 7, on = 0.9f, off = 1.5f, delay = 0.2f), Say(T("Outer door: pulsing. Please wait for the green.", "Außentür: pulsiert. Bitte auf Grün warten."))),
                trap(Zone(17.1f, 4f, 18.5f, 8.5f), Laser('C', 17 to 1, 17 to 8, on = 0.35f, off = 60f, delay = 0.45f), Say(T("Body scan. Hold still. Or don't.", "Körperscan. Stillhalten. Oder lieber nicht."))),
                trap(Pressed('1'), Play(Card.UNDO), Undo(0.9f), Laser('S', 17 to 1, 17 to 8, on = 0.35f, off = 60f, delay = 0.15f),
                    Say(T("Pressure test failed. Rewinding to the scan. Please be scanned again.", "Drucktest fehlgeschlagen. Zurück zum Scan. Bitte erneut scannen lassen."))),
                trap(Landed(21.8f, 31f), Laser('B', 20 to 9, 20 to 14, on = 0.6f, off = 1.5f), Say(T("Inner door: also pulsing. It is catching.", "Innentür: pulsiert auch. Das ist ansteckend.")), delay = 0.25f),
            ),
        ) {
            border(); floor(); fill(1..23, 8..8)
            fill(15..16, 9..14, 'w')
            put(2, 7, 'P'); put(12, 14, 'D')
        },

        // 23 — a sawmill on three floors: a saw bobs through the top plank, a log lies across it, and the knot over the log is a hidden
        // block: whoever hops the log butts it and sets a second saw rolling along the plank behind him; the drop to the middle floor
        // meets a saw from behind, and the ground floor has two more bobbing saws, the first one coming up through the middle floor
        // MECHANIC: PathSaw + Saw
        Level(
            name = T("Carpentry", "Zimmerei"),
            intro = T("Everything here is still handmade.", "Hier ist noch alles Handarbeit."),
            hint = T("Slip under the first saw, hop the log without dawdling, and drop to the middle floor. Jump the saw there, drop off the left end, and time the two blades below.", "Schlüpf unter der ersten Säge durch, hüpf zügig über den Klotz und fall ins Mittelgeschoss. Spring dort über das Blatt, lass dich links fallen und pass unten die zwei Sägen ab."),
            legend = mapOf('b' to Glyph(spike = false, hidden = true, bonk = true)),
            traps = listOf(
                trap(PastX(3.5f), PathSaw(6f, 8f to 4.4f, 8f to 0.7f, delay = 0.5f), Say(T("Measure twice. Cut once. Mind the first cut.", "Zweimal messen. Einmal sägen. Vorsicht beim ersten Schnitt."))),
                trap(Touch('b'), Play(Card.GHOST_BLOCK), Saw(-1.5f, 4.4f, 9f, 0f, 0.62f), Say(T("A knot! Nobody told you? Mind your head.", "Ein Ast! Hat dir keiner gesagt? Kopf einziehen."))),
                trap(Landed(14f, 31f), Saw(5.5f, 9.4f, 10f, 0f, 0.62f), Say(T("Sawdust everywhere. Mostly on you.", "Sägemehl überall. Vor allem auf dir.")), delay = 0.1f),
                trap(Zone(8.0f, 9f, 9.5f, 11f), PathSaw(6f, 9f to 14.4f, 9f to 7.4f, delay = 0.3f), Say(T("The foreman cuts in at the end of the shift.", "Der Vorarbeiter sägt mit, kurz vor Feierabend."))),
                trap(Zone(12.5f, 12f, 14.5f, 15.5f), PathSaw(6f, 17f to 14.4f, 17f to 7.4f, delay = 0.45f), Say(T("And a piece for the road.", "Und ein Stück für den Heimweg."))),
            ),
        ) {
            border(); floor()
            fill(1..13, 5..5); fill(6..26, 10..10)
            put(11, 4, '#'); fill(10..12, 1..1, 'b')
            put(2, 4, 'P'); put(24, 14, 'D')
        },

        // 24 — merge conflict: HEAD walks after you along the ground floor, the stairs lead up (the stash over the top step pops onto
        // whoever stays) and back along the top floor, and there the other branch comes the other way and has to be jumped; the door
        // is in the middle of the top floor. Rematch: no stairs, a lift that
        // goes too far, and two branches in a row
        // MECHANIC: Chase (two branches)
        Level(
            name = T("Merge Conflict", "Merge-Konflikt"),
            intro = T("<<<<<<< HEAD  Commit message: 'minor changes'.", "<<<<<<< HEAD  Commit-Nachricht: 'kleine Änderungen'."),
            hint = T("Jump the first gap ahead of the wall, let the upper block drop and hop it, climb the stairs quickly, and leap over the branch coming down the top floor.", "Spring vor der Wand über das erste Loch, lass den Block von oben fallen und hüpf drüber, nimm schnell die Treppe und spring oben über den entgegenkommenden Branch."),
            legend = mapOf('C' to Glyph(spike = true, dir = Dir.DOWN)),
            traps = listOf(
                trap(PastX(6f), Fall('a'), Say(T("Conflict in floor.txt. Resolving by deleting.", "Konflikt in boden.txt. Wird durch Löschen gelöst."))),
                trap(PastX(7.5f), Play(Card.STALKER), Chase('h', 6f, left = 0f, right = 26f), Say(T("HEAD is right behind you. Rebase onto me.", "HEAD ist direkt hinter dir. Rebase auf mich."))),
                trap(PastX(17f), Move('b', 0f, 4f, 12f), Say(T("Another conflict. This one from upstream.", "Noch ein Konflikt. Diesmal von oben."))),
                trap(Zone(28f, 10f, 31f, 11.2f), Move('q', 0f, 7f, 14f), Say(T("Stash pop. On your head.", "Stash pop. Auf deinen Kopf.")), delay = 0.45f),
                trap(Zone(20f, 6f, 25f, 9f), Chase('F', 2.5f, left = 0f, right = 16f), Say(T(">>>>>>> feature/squash-bevel", ">>>>>>> feature/bevel-plattmachen"))),
            ),
            rematch = listOf(
                Round(
                    T("Rematch. Rebased onto your mistakes.", "Revanche. Auf deine Fehler rebased."),
                    hint = T("Step off the rising lift as soon as you reach the top floor, before the ceiling spikes. Upstairs, two branches come at you now.", "Steig vom Aufzug ab, sobald du oben ankommst, bevor du in die Deckenstacheln fährst. Auf dem Dach kommen dir diesmal zwei Branches entgegen."),
                    traps = listOf(
                        trap(PastX(6f), Fall('a'), Say(T("Conflict in floor.txt. Again. Merging it away.", "Konflikt in boden.txt. Schon wieder. Wegmergen."))),
                        trap(PastX(7.5f), Play(Card.GRAND_FINALE), Chase('h', 6f, left = 0f, right = 26f), Say(T("Every branch at once. Squash everything.", "Alle Branches auf einmal. Alles zusammendrücken."))),
                        trap(PastX(17f), Move('b', 0f, 4f, 12f)),
                        trap(Landed(27f, 31f), Move('l', 0f, -12f, 5f), Say(T("Cherry-pick: straight to the top.", "Cherry-pick: direkt nach oben.")), delay = 0.15f),
                        trap(Zone(20f, 6f, 25f, 9f), Chase('F', 2.5f, left = 0f, right = 16f), Chase('G', 2.5f, left = 0f, right = 16f), Say(T("Two branches. One door.", "Zwei Branches. Eine Tür."))),
                    ),
                ) { fill(28..30, 1..3, '.'); fill(26..27, 13..14, '.'); fill(28..30, 11..14, '.'); fill(27..30, 14..14, 'l'); fill(27..30, 1..1, 'C'); put(8, 8, '.'); put(7, 8, 'F'); put(18, 8, 'G') },
            ),
        ) {
            border(); floor(); pit(9..10)
            fill(9..10, 15..17, 'a'); fill(19..20, 10..10, 'b')
            fill(1..2, 12..14, 'h')
            fill(26..27, 13..14); fill(28..30, 11..14)
            fill(4..25, 9..9); fill(8..8, 8..8, 'F'); fill(28..30, 1..3, 'q')
            put(4, 14, 'P'); put(14, 8, 'D')
        },

    )
}
