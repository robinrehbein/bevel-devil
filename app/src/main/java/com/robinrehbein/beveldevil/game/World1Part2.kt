package com.robinrehbein.beveldevil.game

import com.robinrehbein.beveldevil.game.Action.*
import com.robinrehbein.beveldevil.game.Action.Circuit
import com.robinrehbein.beveldevil.game.Action.Laser
import com.robinrehbein.beveldevil.game.Action.Pad
import com.robinrehbein.beveldevil.game.Action.Saw
import com.robinrehbein.beveldevil.game.Trigger.*

/**
 * World 1, levels 17-32. Act 2, "Neue Regeln": blinking platforms, path saws and the Idle trigger. Levels 17-24 are block B of the
 * V2 rebuild (World1Part2B), levels 25-32 block C (here): every room chains two to four traps, each of which punishes the
 * habit the one before taught. Levels with saws in `start` would show them in the plain-room check, so saws come with a trap.
 */
object World1Part2 {
    private val hiddenSpike = Glyph(spike = true, hidden = true)
    private val ceilingSpike = Glyph(spike = true, dir = Dir.DOWN)

    /**
     * The door runs from you in several hops (up, across, down), so it never flies through the player. The hops are chained
     * with delays from their flight times; [first] runs with the first hop.
     */
    private fun flee(trigger: Trigger, fromCol: Int, fromRow: Int, first: List<Action>, vararg hops: DoorTo): List<Trap> {
        var x = fromCol - 0.1f
        var y = fromRow + 1f - 1.6f
        var t = 0f
        return hops.mapIndexed { i, h ->
            val trap = Trap(trigger, (if (i == 0) first else emptyList()) + h, delay = t)
            val nx = h.col - 0.1f
            val ny = h.row + 1f - 1.6f
            t += kotlin.math.hypot(nx - x, ny - y) / h.speed + 0.03f
            x = nx; y = ny
            trap
        }
    }

    val levels: List<Level> = World1Part2B.levels + listOf(
        // 25 — rush hour: the door waits on the far platform behind a bridge of stones over the void. Step on a half and it starts to blink,
        // each half on its own timetable;
        // reach for the door and it leaves for the middle of the first platform; come back over the bridge for it and it leaves again,
        // back to the far end it came from: rush hour, the train left from the other platform. Over the bridge once more, in its rhythm
        // MECHANIC: Blink (the bridge) + the one fleeing door of the act
        Level(
            name = T("Rush Hour", "Stoßzeit"),
            intro = T("Hurry! The door closes soon.", "Schnell, schnell! Die Tür schließt gleich."),
            hint = T("The door is not where it was. The bridge is on a timetable.", "Die Tür ist nicht mehr da. Die Brücke hat einen Fahrplan."),
            traps = listOf(
                trap(Touch('a'), Blink('a', on = 1.8f, off = 0.8f), Say(T("The bridge runs on the hour. The hour is short.", "Die Brücke fährt zur vollen Stunde. Die Stunde ist kurz."))),
                trap(Touch('b'), Blink('b', on = 1.8f, off = 0.8f), Say(T("Second half: its own timetable.", "Zweite Hälfte: eigener Fahrplan."))),
            ) + flee(PastX(26.2f), 29, 7, listOf(Play(Card.SHY_DOOR), Say(T("This door is out of service. Next stop: back there.", "Diese Tür ist außer Betrieb. Nächster Halt: da hinten."))),
                DoorTo(29, 3, speed = 14f), DoorTo(15, 3, speed = 14f), DoorTo(15, 7, speed = 14f)) +
                flee(Landed(18.5f, 22.9f), 15, 7, listOf(Say(T("Oh, you came back? I'm off to where I was.", "Du kommst zurück? Ich fahre dahin, wo ich war."))),
                    DoorTo(15, 3, speed = 16f), DoorTo(29, 3, speed = 16f), DoorTo(29, 7, speed = 16f)),
        ) {
            border()
            fill(9..22, 8..8); fill(27..30, 8..8)
            fill(23..24, 9..9, 'a'); fill(25..26, 9..9, 'b')
            put(10, 7, 'P'); put(29, 7, 'D')
        },

        // 26 — skyscraper: two flights of stairs and a roof run back along the top to the door in its middle, and the crane follows you
        // up, hanging over your head. It doesn't mind a runner, it minds a stand-still (it drops its load), and under it you cannot
        // jump. A panel of the second floor sinks into the shaft where you land, and a guard slides at you on the roof: you have to
        // outrun the crane before you can jump him
        // MECHANIC: Chase (the crane overhead, the guards on the floors)
        Level(
            name = T("Skyscraper", "Hochhaus"),
            intro = T("Top floor. The air is better up there.", "Oberste Etage. Da oben ist die Luft besser."),
            hint = T("The crane hates standing still. Don't jump under it: outrun it first.", "Der Kran hasst Stillstand. Spring nicht unter ihm: lauf ihm erst davon."),
            legend = mapOf('S' to ceilingSpike),
            traps = listOf(
                trap(PastX(4f), Chase('S', 5.5f, left = 9f, right = 26f), Say(T("The crane operator likes you. He follows you home.", "Der Kranführer mag dich. Er begleitet dich bis nach oben."))),
                trap(Landed(16f, 19.5f), Play(Card.SINKING), Move('p', 0f, 10f, 9f), Say(T("Second floor: show flat. The floor is a sample.", "Zweiter Stock: Musterwohnung. Der Boden ist ein Muster.")), delay = 0.3f),
                trap(Zone(21f, 3f, 26.5f, 5.6f), Chase('T', 3.2f, left = 0f, right = 12f), Say(T("Night watch on the roof. Very thorough.", "Nachtwache auf dem Dach. Sehr gründlich."))),
                trap(Idle(0.6f), Move('S', 0f, 11f, 30f), Say(T("I said keep moving. It's a crane, not a bench.", "Ich sagte: in Bewegung bleiben. Das ist ein Kran, keine Bank."))),
            ),
        ) {
            border(); floor()
            fill(4..9, 13..14); fill(10..15, 11..14); fill(16..30, 9..14); fill(27..30, 7..8)
            fill(2..26, 5..5)
            fill(9..11, 1..2, 'S')
            fill(20..21, 9..17, 'p')
            fill(14..15, 4..4, 'T')
            put(2, 14, 'P'); put(12, 4, 'D')
        },

        // 27 — the answer: 0b101010. A cosmic ray flips bits in the floor: the floor ahead goes 111111 -> 101010, and as you come down on
        // the third cell it flips again, so the pits fill in and the cells you trusted are gone; the last cell goes with a final flip
        // EASTER EGG: 42 / Hitchhiker's Guide / binary 101010 / bit flip (cosmic ray)
        Level(
            name = T("42", "42"),
            intro = T("The answer to everything. I forgot the question.", "Die Antwort auf alles. Die Frage habe ich vergessen."),
            hint = T("Ones become zeroes and zeroes become ones: jump the new gaps, not the old ones. And keep moving.", "Aus Einsen werden Nullen und umgekehrt: Spring über die neuen Löcher, nicht die alten. Und bleib in Bewegung."),
            traps = listOf(
                trap(PastX(4.5f), Shake(0.5f)),
                trap(PastX(4.5f), Play(Card.CRUMBLE), Hide('b'), Hide('d'), Hide('f'), Say(T("Bit flip! Cosmic ray. Not my fault.", "Bit gekippt! Kosmische Strahlung. Nicht meine Schuld.")), delay = 0.3f),
                trap(Airborne(11.2f, 13.5f), Hide('e'), Show('b'), Show('d'), Show('f'), Shake(0.5f), Say(T("And back. Zero is one now.", "Und zurück. Null ist jetzt eins."))),
                trap(Airborne(16.5f, 19.5f), Hide('c')),
                trap(Landed(20f, 22.99f), Hide('f'), Say(T("Six times nine, in base 13.", "Sechs mal neun, zur Basis 13.")), delay = 0.45f),
            ),
        ) {
            border(); floor(); pit(5..22)
            fill(5..7, 15..17, 'a'); fill(8..10, 15..17, 'b'); fill(11..13, 15..17, 'c')
            fill(14..16, 15..17, 'd'); fill(17..19, 15..17, 'e'); fill(20..22, 15..17, 'f')
            art(14, 3, "#.#", "#.#", "###", "..#", "..#")   // 4
            art(18, 3, "###", "..#", "###", "#..", "###")   // 2
            put(2, 14, 'P'); put(29, 14, 'D')
        },

        // 28 — gym class: the pommel horse (a saw runs laps around it, the top of the horse is the only safe spot and the dismount is the
        // trap), the jump rope (a saw swings up and down across the lane), the wall bars (a saw rolls in from behind as you land on the
        // first step: don't linger), then the cool-down lap back along the balcony, where a saw patrols and turns round in front of you.
        // Rematch: the horse is hot (the saw passes at head height: wait for it, then mount), the balcony has a gap and two saws
        // MECHANIC: PathSaw (lap, rope, patrol) + Saw (wall bars)
        Level(
            name = T("Gym Class", "Turnstunde"),
            intro = T("Mephi is training for a marathon. Don't disturb him.", "Mephi trainiert für den Marathon. Stör ihn nicht."),
            hint = T("Stand on the horse. Wait for the rope to go up. Don't linger on the wall bars. The balcony saw turns round.", "Steig aufs Pferd. Warte, bis das Seil oben ist. Bleib nicht an der Sprossenwand stehen. Die Säge auf dem Balkon dreht um."),
            traps = listOf(
                trap(PastX(2f), Play(Card.DEVIL_SAW), PathSaw(5.5f, 11f to 14.4f, 5f to 14.4f, 5f to 10.8f, 11f to 10.8f, loop = true), Say(T("Pommel horse. The saw does the laps.", "Pauschenpferd. Die Säge dreht die Runden."))),
                trap(PastX(12f), PathSaw(7f, 17f to 14.4f, 17f to 10.6f, delay = 0.9f), Say(T("Jump rope. You skip, the saw does not.", "Seilspringen. Du hüpfst, die Säge nicht."))),
                trap(Landed(22f, 25.9f), Saw(-1.5f, 12.4f, 14f, 0f, 0.62f), Say(T("Wall bars. Somebody is right behind you.", "Sprossenwand. Hinter dir steht schon einer."))),
                trap(Zone(17f, 6f, 25.9f, 9f), PathSaw(8f, 6f to 8.4f, 16f to 8.4f), Say(T("Cool-down lap. The saw cools down too. Eventually.", "Auslaufen. Die Säge läuft sich auch aus. Irgendwann."))),
            ),
            rematch = listOf(
                Round(
                    T("Rematch. Evening class: the horse is hot now.", "Revanche. Abendkurs: Das Pferd ist jetzt heiß."),
                    hint = T("Let the saw pass before you mount. The rope is a beam now: go when it's dark. The balcony has a gap.", "Erst die Säge vorbeilassen, dann aufs Pferd. Beim Strahl auf Dunkel warten. Und der Balkon hat eine Lücke."),
                    traps = listOf(
                        trap(PastX(3.2f), Play(Card.DEVIL_SAW), PathSaw(5.5f, 5f to 11.9f, 11f to 11.9f, 11f to 14.4f, 5f to 14.4f, loop = true), Say(T("Evening class. Same horse, sharper lap.", "Abendkurs. Gleiches Pferd, schärfere Runde."))),
                        trap(PastX(12f), Laser('A', 17 to 10, 17 to 14, on = 0.9f, off = 1.6f, delay = 0.2f), Say(T("Motion sensor installed. Please do not exercise.", "Bewegungsmelder installiert. Bitte nicht bewegen."))),
                        trap(Landed(22f, 25.9f), Saw(-1.5f, 12.4f, 14f, 0f, 0.62f)),
                        trap(Zone(17f, 6f, 25.9f, 9f), PathSaw(8f, 16f to 8.4f, 22f to 8.4f), PathSaw(8f, 3f to 8.4f, 7f to 8.4f),
                            Say(T("Two saws on the balcony. Plus a skylight.", "Zwei Sägen auf dem Balkon. Plus Dachluke."))),
                    ),
                ) { fill(14..15, 9..9, '.') },
            ),
        ) {
            border(); floor()
            fill(7..9, 13..14)
            fill(22..25, 13..14); fill(26..30, 11..14)
            fill(2..25, 9..9)
            put(1, 14, 'P'); put(12, 8, 'D')
        },

        // 29 — hike: a treadmill takes you the wrong way through the mountain, the trail behind you caves in and a rock follows you along the tunnel, the belt speeds up twice
        // (the low roof keeps you from hopping over the problem), and at the end the stepping stones are pulled away from you one after the other
        // MECHANIC: Belt (the treadmill) + Move (the rock, the stones pulled away)
        Level(
            name = T("Hike", "Bergtour"),
            intro = T("The journey is the destination. Allegedly.", "Der Weg ist das Ziel. Angeblich."),
            hint = T("The belt runs against you, and faster the further you go. The stones at the end run away: jump from the very edge.", "Das Band läuft gegen dich, und weiter hinten schneller. Die Steine am Ende laufen weg: spring ganz vom Rand."),
            legend = mapOf('W' to Glyph(spike = true, dir = Dir.RIGHT)),
            start = listOf(Belt('b', -4.5f)),
            traps = listOf(
                trap(PastX(7f), Play(Card.COLLAPSE), Move('W', 28f, 0f, 1.5f), Move('f', 0f, 12f, 6f), Say(T("A rock follows you. The way back is closed. Not a big rock. Yet.", "Ein Fels folgt dir. Der Rückweg ist zu. Kein großer Fels. Noch nicht."))),
                trap(PastX(10.5f), Belt('b', -5.6f), Say(T("Treadmill, level two. Don't mind the incline.", "Laufband, Stufe zwei. Die Steigung ignorierst du einfach."))),
                trap(PastX(15.5f), Belt('b', -6.0f), Say(T("Level three. The mountain is slightly steeper here.", "Stufe drei. Der Berg ist hier etwas steiler."))),
                trap(PastX(18.8f), Move('p', 1f, 0f, 6f), Say(T("The first stone leaves. It has a train to catch.", "Der erste Stein verabschiedet sich. Er hat einen Zug."))),
                trap(Landed(22f, 25f), Move('q', 3.5f, 0f, 7f), Say(T("The summit is a bit further. About three tiles.", "Der Gipfel ist etwas weiter weg. Etwa drei Kacheln."))),
            ),
        ) {
            border()
            fill(1..3, 15..17, 'f'); fill(4..5, 15..17); fill(29..30, 15..17)
            fill(6..19, 15..15, 'b'); fill(21..23, 15..15, 'p'); fill(26..28, 15..15, 'q')
            fill(8..17, 1..13)
            put(1, 14, 'W')
            put(2, 14, 'P'); put(30, 14, 'D')
        },

        // 30 — tetrominoes drop from the ceiling one after the other as you reach each step and build the stairs to the ledge; a runner
        // gets the next piece on his head, so you wait for every stack to land before you climb it, and you do not stay on one either: the
        // next piece is already on its way down to it. On the last step Mephi swaps your keys:
        // player two is on the controller
        // EASTER EGG: Tetris (O-pieces stack up, "Line clear!")
        Level(
            name = T("Arcade", "Spielhalle"),
            intro = T("I'm about to play something. Go on ahead.", "Ich spiele gleich was. Geh ruhig schon vor."),
            hint = T("Let every stack land before you climb it. On the last step the keys swap.", "Lass jeden Stapel erst landen, bevor du hochkletterst. Auf der letzten Stufe tauschen die Tasten."),
            traps = listOf(
                trap(PastX(8f), Fall('a'), Say(T("Next piece: staircase.", "Nächster Stein: Treppe."))),
                trap(PastX(8f), Fall('g'), Say(T("Next piece: you. Keep stacking.", "Nächster Stein: du. Weiterstapeln.")), delay = 1.3f),
                trap(Landed(11f, 15f), Fall('b'), Say(T("That doesn't fit. Dropping it anyway.", "Das passt nicht. Ich lasse ihn trotzdem fallen."))),
                trap(Landed(11f, 15f), Fall('c'), delay = 0.4f),
                trap(Landed(15f, 19f), Fall('d'), Say(T("Level up. Gravity doubled.", "Level up. Schwerkraft verdoppelt."))),
                trap(Landed(15f, 19f), Fall('e'), delay = 0.4f),
                trap(Landed(15f, 19f), Fall('f'), delay = 0.8f),
                trap(Landed(15f, 19f), Fall('h'), Say(T("T-piece incoming. Don't stand where it fits.", "T-Stein im Anflug. Steh nicht da, wo er passt.")), delay = 1.3f),
                trap(Landed(19f, 23f), Play(Card.TWISTED), Swap(true), Say(T("Player two joins. Player one's keys are now player two's.", "Spieler zwei steigt ein. Die Tasten von Spieler eins gehören jetzt ihm."))),
            ),
        ) {
            border(); floor()
            fill(11..14, 1..2, 'a'); fill(7..9, 1..2, 'g')
            fill(15..18, 5..6, 'b'); fill(15..18, 3..4, 'c'); fill(15..17, 1..2, 'h'); fill(18..18, 1..2)
            fill(19..22, 5..6, 'd'); fill(19..22, 3..4, 'e'); fill(19..22, 1..2, 'f')
            fill(24..30, 8..14)
            put(27, 7, '#'); put(1, 14, 'P'); put(30, 7, 'D')
        },

        // 31 — meadow, and the door is on the left: the short way is the river, the island in the middle looks like a picnic spot, and the
        // moment you head for the bank mowers start to bob up and down in the water. The way is the long one, up the stairs and along the
        // upper meadow, where a mower swings down across the first gap, a beehive drops on whoever stops on the middle stretch, and a
        // second swing waits at the last gap
        // MECHANIC: PathSaw (the mowers in the river, the swings on the upper meadow)
        Level(
            name = T("Meadow", "Wiesengrund"),
            intro = T("Sunny day. Birds singing. Nothing with teeth.", "Sonniger Tag. Vögel zwitschern. Nichts mit Zähnen."),
            hint = T("The river is for mowers: take the stairs. Wait for each swing to pass, but not on the short middle piece.", "Der Fluss gehört den Mähern: Nimm die Treppe. Lass jede Schaukel vorbei, aber nicht auf dem kurzen Mittelstück."),
            traps = listOf(
                trap(Zone(19f, 13.5f, 24.9f, 15.5f), PathSaw(7f, 20f to 17.4f, 20f to 12.6f), PathSaw(7f, 12f to 17.4f, 12f to 12.6f, delay = 0.5f),
                    Say(T("Sunbathers, please leave the water. The mowers are in.", "Sonnenanbeter bitte das Wasser verlassen. Die Mäher sind drin."))),
                trap(Touch('i'), Move('i', 0f, 6f, 14f), Say(T("Picnic is over. The blanket too.", "Das Picknick ist vorbei. Die Decke auch.")), delay = 0.9f),
                trap(Touch('k'), Move('k', 0f, 6f, 14f), Say(T("The far bank is a lawn on loan.", "Das andere Ufer ist ein Rasen auf Pump.")), delay = 0.6f),
                trap(BeforeX(20.5f), PathSaw(8f, 16.5f to 2.0f, 16.5f to 8.8f), Say(T("Swing set. Please take turns.", "Schaukel. Bitte der Reihe nach."))),
                trap(Landed(12.5f, 16.5f), Play(Card.HEADBUTT), Move('h', 0f, 4f, 14f), Say(T("A beehive. Organic, local, falling.", "Ein Bienenstock. Bio, regional, fallend."))),
                trap(BeforeX(11.5f), PathSaw(12f, 6f to 12.5f, 6f to 2.0f), Say(T("Second swing. Same rules.", "Zweite Schaukel. Gleiche Regeln."))),
            ),
        ) {
            border(); floor(); pit(1..22)
            fill(16..18, 15..15, 'i')
            fill(27..28, 13..14); fill(25..26, 11..14); fill(23..24, 9..14); fill(21..22, 7..14)
            fill(17..20, 7..7); fill(13..15, 7..7, 'u'); fill(1..10, 7..7); fill(6..7, 15..17, 'k'); fill(14..15, 1..2, 'h')
            put(30, 14, 'P'); put(2, 6, 'D')
        },

        // 32 — the act finale: an island that gives way, a blinking bridge, a switch that opens the wall to the door and a saw that rolls in when
        // you press it. As you come up to the door the build patches itself: the wall behind it breaks open, the door slips into a second
        // room before you get there, and there a bridge blinks, a piece of floor gives way and a second saw rolls in as you step on the bridge
        // MECHANIC: Blink + Pad + Saw + Fall + Extend
        Level(
            name = T("Beta Test", "Betaversion"),
            intro = T("Please send feedback via the form. There is none.", "Bitte Feedback über das Formular senden. Es gibt keins."),
            hint = T("Bridges blink, floors give way, the switch wakes the saw. The room is bigger than it looks.", "Brücken blinken, Böden geben nach, der Schalter weckt die Säge. Der Raum ist größer, als er aussieht."),
            rooms = 2,
            start = listOf(
                Circuit('w'), Pad('1', at = 20 to 14, circuits = "w", mode = PadMode.OFF),
                Blink('b', on = 2f, off = 1.6f, phase = 2.4f), Blink('d', on = 2f, off = 1.6f, phase = 1.2f), Blink('c', on = 2f, off = 1.6f, phase = 2.4f),
            ),
            traps = listOf(
                trap(Touch('f'), Fall('f'), Say(T("You stood on it. That's a regression.", "Du standest drauf. Das ist ein Rückschritt.")), delay = 1.2f),
                trap(Pressed('1'), Saw(31.5f, 14.4f, -8f, 0f, 0.62f), Say(T("Switch accepted. Known issue: the saw.", "Schalter angenommen. Bekanntes Problem: die Säge."))),
                trap(PastX(26f), Play(Card.ANNEX), Extend(into = 1, warn = 0.95f, door = roomX(1, 28) to 14, line = T("Patch released: the level is bigger now.", "Patch veröffentlicht: Das Level ist jetzt größer."))),
                trap(Touch('g'), Fall('g'), Say(T("Stable build. Not.", "Stabiler Build. Nicht.")), delay = 1.1f),
                trap(Touch('e'), Fall('e'), Say(T("Hotfix: the floor.", "Hotfix: der Boden.")), delay = 1.0f),
                trap(Touch('c'), Saw(roomX(1, 31.5f), 14.4f, -5f, 0f, 0.62f), Say(T("Second room, second build. Same bugs.", "Zweiter Raum, zweiter Build. Dieselben Fehler."))),
            ),
        ) {
            border(); floor()
            room(0) {
                pit(14..18); fill(10..13, 15..17, 'f'); fill(14..18, 15..15, 'b')
                fill(22..23, 1..14, 'w')
                put(2, 14, 'P'); put(29, 14, 'D')
            }
            room(1) { fill(2..4, 15..17, 'g'); pit(6..9); fill(6..9, 15..15, 'd'); fill(10..12, 15..17, 'e'); pit(15..19); fill(15..19, 15..15, 'c') }
        },

    )
}
