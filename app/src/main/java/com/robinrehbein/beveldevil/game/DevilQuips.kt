package com.robinrehbein.beveldevil.game

/** Mephi's remarks after the 3rd, 6th and 10th death in one level: teasing, mock sympathy, grudging respect. */
object DevilQuips {
    /** Deaths in one level that earn a quip. */
    val milestones = listOf(3, 6, 10)
    /** Longest line that still fits the speech bubble on two lines. */
    const val MAX_LEN = 56

    /** Per world, per tier (3 / 6 / 10 deaths): three lines each. */
    val pools: List<List<List<T>>> = listOf(
        listOf( // world 1: hell's cellar
            listOf(
                T("Three already? The cellar is warming up.", "Schon drei? Der Keller wird gerade warm."),
                T("Hell has a welcome mat. You found the spikes.", "Die Hölle hat einen Fußabtreter. Du fandest die Stacheln."),
                T("Three deaths. I've seen sinners do worse.", "Drei Tode. Da hab ich schon Schlimmeres gesehen."),
            ),
            listOf(
                T("Six! Don't worry, I'll keep your spot warm.", "Sechs! Keine Sorge, dein Platz bleibt warm."),
                T("There, there. The floor didn't mean it.", "Na na. Der Boden meint's nicht böse."),
                T("Six deaths. I'm touched. Truly. Ahem.", "Sechs Tode. Ich bin gerührt. Wirklich. Hüstel."),
            ),
            listOf(
                T("Ten! I'm almost impressed. Almost.", "Zehn! Ich bin fast beeindruckt. Fast."),
                T("Ten deaths. You'd make a fine demon.", "Zehn Tode. Aus dir wird noch ein feiner Dämon."),
                T("Ten times! Stubborn. I like that.", "Zehnmal! Stur. Das mag ich an dir."),
            ),
        ),
        listOf( // world 2: hell data center (servers, portals, firewalls)
            listOf(
                T("Three portals, three exits. None survivable.", "Drei Portale, drei Ausgänge. Keiner überlebbar."),
                T("The racks hum. The firewall grins. You fall.", "Die Racks brummen. Die Firewall grinst. Du fällst."),
                T("Packet loss: you. Again.", "Paketverlust: du. Schon wieder."),
            ),
            listOf(
                T("Six! Even the portals feel sorry now.", "Sechs! Sogar die Portale haben Mitleid."),
                T("Six! That firewall has your MAC address memorized.", "Sechs! Die Firewall kennt deine MAC-Adresse auswendig."),
                T("Ping: timeout. Pong: you, again.", "Ping: Timeout. Pong: du, schon wieder."),
            ),
            listOf(
                T("Ten! Still retrying? Respect the uptime.", "Zehn! Immer noch dran? Respekt für die Laufzeit."),
                T("Ten portal trips. I'm proud. Ish.", "Zehn Reisen durchs Portal. Ich bin stolz. Ungefähr."),
                T("Ten! You outlasted three backup drives.", "Zehn! Du hast drei Backups überlebt."),
            ),
        ),
        listOf( // world 3: circuit board, hacker terminal
            listOf(
                T("segfault #3. It'll work any second now.", "segfault #3. Gleich klappt's bestimmt."),
                T("sudo survive. Permission denied.", "sudo überleben. Zugriff verweigert."),
                T("Three crashes. Tried a reboot?", "Drei Abstürze. Schon mal neu gebootet?"),
            ),
            listOf(
                T("segfault #6. Not you. The silicon.", "segfault #6. Liegt nicht an dir. Silizium."),
                T("Six short circuits. I'd hug you. Sparks.", "Sechs Kurzschlüsse. Ich würd dich drücken. Funken."),
                T("Error 6: pity not found. Kidding. Mostly.", "Fehler 6: Mitleid nicht gefunden. Scherz. Fast."),
            ),
            listOf(
                T("segfault #10. Okay, that's some uptime.", "segfault #10. Okay, das ist Durchhaltevermögen."),
                T("Ten crashes, no rage quit. Respect.exe.", "Zehn Abstürze, kein Ragequit. Respekt.exe."),
                T("Ten! You debug like a true daemon.", "Zehn! Du debuggst wie ein echter Daemon."),
            ),
        ),
        listOf( // world 4: ROOT # (kernel space)
            listOf(
                T("Three root faults. The floor sends its regards.", "Drei Root-Fehler. Der Boden lässt grüßen."),
                T("Ring 0 has no guardrails. You noticed.", "Ring 0 hat kein Geländer. Hast du gemerkt."),
                T("Three tries. Still no root shell for you.", "Drei Versuche. Immer noch keine Root-Shell."),
            ),
            listOf(
                T("Six! Root privileges clearly not included.", "Sechs! Root-Rechte sind offenbar nicht inklusive."),
                T("Six kernel oopses. Did you read the manpage?", "Sechs Kernel-Oops. Mal die Manpage gelesen?"),
                T("Six times! Most packets give up in userspace.", "Sechsmal! Andere Pakete geben im Userspace auf."),
            ),
            listOf(
                T("Ten! Fine. Maybe you earned root access.", "Zehn! Na gut. Vielleicht verdienst du Root."),
                T("Ten deaths in ring 0. Stubborn little packet.", "Zehn Tode in Ring 0. Ziemlich stures Paket."),
                T("Ten! Even PID 666 is sweating a little.", "Zehn! Sogar PID 666 schwitzt ein bisschen."),
            ),
        ),
    )

    /** The tier (0..2) for the [deaths]th death, or null when it is no milestone. */
    fun tier(deaths: Int): Int? = milestones.indexOf(deaths).takeIf { it >= 0 }

    /** The quip for [deaths] in level [levelIndex], seeded by level and tier, never equal to [last]; null if no milestone. */
    fun pick(levelIndex: Int, deaths: Int, last: String? = null): String? {
        val tier = tier(deaths) ?: return null
        val lines = pools[(Worlds.of(levelIndex).number - 1).coerceIn(0, pools.lastIndex)][tier]
        var i = java.util.Random(levelIndex * 31L + tier).nextInt(lines.size)
        repeat(lines.size) {
            if (lines[i].toString() != last) return lines[i].toString()
            i = (i + 1) % lines.size
        }
        return lines[i].toString()
    }
}
