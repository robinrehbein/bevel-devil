package com.robinrehbein.beveldevil.game

/** The intro: a boot log of the hijacked network, then Mephi, Bevel and the way down. */
object Intro {
    enum class Kind { BOOT, DAEMON, PACKET, ROOT }
    class Page(val kind: Kind, val text: T?, val mood: Mood)
    enum class Tag(val label: String) { OK("[ OK ] "), FAIL("[FAIL] "), WARN("[WARN] "), WAIT("[ .. ] "), CMD(""), NONE("") }
    class Line(val tag: Tag, val text: T)

    const val CPS = 30f
    const val LINE_T = 0.22f

    val pages = listOf(
        Page(Kind.BOOT, null, Mood.GRIN),
        Page(Kind.DAEMON, T("I'm Mephi. A daemon. Background process, devil... same thing here.", "Ich bin Mephi. Ein Daemon. Oder Dämon. Bei mir ist das dasselbe."), Mood.GRIN),
        Page(Kind.PACKET, T("All packets dropped. Except this one. It just keeps arriving. Annoying.", "Alle Pakete verworfen. Bis auf eins. Das kommt einfach immer wieder an. Nervig."), Mood.SULK),
        Page(Kind.ROOT, T("Come get me. Root is all the way down. Dress warm.", "Komm und hol mich. Root liegt ganz unten. Zieh dir was Warmes an."), Mood.LAUGH),
    )

    val boot = listOf(
        Line(Tag.OK, T("Started network.target", "network.target gestartet")),
        Line(Tag.OK, T("Reached target Multi-User System", "Multi-User-System erreicht")),
        Line(Tag.OK, T("Started Bevel packet service", "Bevel-Paketdienst gestartet")),
        Line(Tag.WARN, T("unknown process at PID 666", "Unbekannter Prozess: PID 666")),
        Line(Tag.FAIL, T("mephi.service: devil detected", "mephi.service: Teufel erkannt")),
        Line(Tag.FAIL, T("sudo: mephi is not in sudoers", "sudo: mephi steht nicht in sudoers")),
        Line(Tag.NONE, T("This incident will be reported. (To Mephi.)", "Dieser Vorfall wird gemeldet. (An Mephi.)")),
        Line(Tag.OK, T("Started hellfire.service", "hellfire.service gestartet")),
        Line(Tag.WAIT, T("Rerouting all traffic to /dev/hell", "Leite den Verkehr nach /dev/hell um")),
        Line(Tag.FAIL, T("firewall.service: he just knocked", "firewall.service: er hat einfach geklingelt")),
        Line(Tag.FAIL, T("Kernel panic: too much fun", "Kernel Panic: zu viel Spaß")),
        Line(Tag.WARN, T("4,096 packets dropped", "4.096 Pakete verworfen")),
        Line(Tag.OK, T("1 packet still alive", "1 Paket lebt noch")),
    )

    /** The ending: the kill that ends the game, typed into a terminal before the final card. */
    val ending = listOf(
        Line(Tag.CMD, T("root@hell:~# sudo halt -p", "root@hoelle:~# sudo halt -p")),
        Line(Tag.WARN, T("kill -9 & rm -rf ignored; cutting power", "kill -9 & rm -rf ignoriert; Strom aus")),
        Line(Tag.OK, T("Stopped mephi.service", "mephi.service gestoppt")),
        Line(Tag.OK, T("Reached target network.target", "network.target erreicht")),
        Line(Tag.OK, T("Delivered 1 packet: Bevel", "1 Paket zugestellt: Bevel")),
        Line(Tag.WARN, T("mephi: core dumped. Again.", "mephi: Core Dump. Schon wieder.")),
        Line(Tag.OK, T("Power cut complete. System halted.", "Strom gekappt. System angehalten.")),
        Line(Tag.NONE, T("(He restarts at next boot.)", "(Beim nächsten Start ist er zurück.)")),
    )

    const val END_LINE_T = 0.55f
    /** Seconds until the ending's terminal has typed everything and held for a moment. */
    val endDuration get() = (ending.size + 1) * END_LINE_T + 1.6f

    /** Seconds until page [i] has finished typing. */
    fun duration(i: Int): Float {
        val p = pages[i]
        if (p.kind == Kind.BOOT) return (boot.size + 2) * LINE_T + 0.4f
        val textDur = p.text.toString().length / CPS + 0.3f
        return when (p.kind) {
            Kind.PACKET -> maxOf(textDur, 3.25f)
            Kind.ROOT -> maxOf(textDur, 2.25f)
            else -> textDur
        }
    }

    /** Short mid-world story beat shown between acts (level 17 and 33 of each world). */
    class ActBeat(val world: Int, val act: Int, val header: T, val lines: List<Line>, val quip: T, val mood: Mood)

    private val actBeats = listOf(
        ActBeat(
            1, 2,
            T("PATCH 1.2: FLOOR MAINTENANCE", "PATCH 1.2: BODENWARTUNG"),
            listOf(
                Line(Tag.OK, T("Audited floor integrity (mostly optional)", "Bodenintegrität geprüft (meist optional)")),
                Line(Tag.WARN, T("Gravity ticket #404 marked \"won't fix\"", "Schwerkraft-Ticket #404: „Wird nicht behoben“")),
                Line(Tag.FAIL, T("User still alive; escalating to Act 2", "Nutzer lebt noch; eskaliere zu Akt 2")),
            ),
            T("Strictly by the book. Everything here is in the manual I deleted.", "Strikt nach Vorschrift. Alles steht im Handbuch, das ich gelöscht habe."),
            Mood.GRIN,
        ),
        ActBeat(
            1, 3,
            T("PATCH 1.3: WORKING AS INTENDED", "PATCH 1.3: WIE VORGESEHEN"),
            listOf(
                Line(Tag.OK, T("Doors upgraded with self-preservation", "Türen mit Selbsterhaltung aufgerüstet")),
                Line(Tag.WARN, T("Controls may exhibit \"creative\" mapping", "Steuerung zeigt ggf. „kreative“ Belegung")),
                Line(Tag.FAIL, T("Packet refuses to drop; deploying saws", "Paket lässt sich nicht verwerfen; starte Sägen")),
            ),
            T("You call them traps. I call them undocumented features.", "Du nennst es Fallen. Ich nenne es undokumentierte Features."),
            Mood.LAUGH,
        ),
        ActBeat(
            2, 2,
            T("SLA NOTICE: ROUTING UPDATE", "SLA-HINWEIS: ROUTING-UPDATE"),
            listOf(
                Line(Tag.OK, T("Portals aligned to nearest hazard", "Portale auf nächste Gefahr ausgerichtet")),
                Line(Tag.WARN, T("Conveyor belts now run on spite", "Förderbänder laufen jetzt aus Trotz")),
                Line(Tag.FAIL, T("1 packet bypassed 16 firewalls", "1 Paket hat 16 Firewalls umgangen")),
            ),
            T("Still here? Fine. I'm routing the next sixteen rooms personally.", "Immer noch da? Na gut. Die nächsten sechzehn Räume route ich persönlich."),
            Mood.SULK,
        ),
        ActBeat(
            2, 3,
            T("INCIDENT #503: PACKET WON'T DIE", "VORFALL #503: PAKET STIRBT NICHT"),
            listOf(
                Line(Tag.OK, T("Firewall lasers set to \"welcoming\"", "Firewall-Laser auf „einladend“ gestellt")),
                Line(Tag.WARN, T("Latency spike scheduled right under you", "Latenzspitze genau unter dir eingeplant")),
                Line(Tag.FAIL, T("Packet approaching bare metal", "Paket nähert sich der Hardware")),
            ),
            T("Zero bugs. Just aggressive packet inspection.", "Null Bugs. Nur sehr gründliche Paketprüfung."),
            Mood.GRIN,
        ),
        ActBeat(
            3, 2,
            T("THERMAL ADVISORY: 98°C", "HITZEWARNUNG: 98 °C"),
            listOf(
                Line(Tag.OK, T("Cooling fans wired in reverse (for fun)", "Lüfter rückwärts verkabelt (aus Spaß)")),
                Line(Tag.WARN, T("Heatsinks rated for 0.4 seconds", "Kühlkörper ausgelegt auf 0,4 Sekunden")),
                Line(Tag.FAIL, T("Silicon breach detected in Act 2", "Silizium-Durchbruch in Akt 2 erkannt")),
            ),
            T("If the floor glows red, that just means it's working.", "Wenn der Boden rot glüht, heißt das nur, dass er funktioniert."),
            Mood.LAUGH,
        ),
        ActBeat(
            3, 3,
            T("POST WARNING: BIOS OVERRIDE", "POST-WARNUNG: BIOS-ÜBERNAHME"),
            listOf(
                Line(Tag.OK, T("Overclocked every circuit to 999 MHz", "Jeden Stromkreis auf 999 MHz übertaktet")),
                Line(Tag.WARN, T("Thermal paste replaced with hubris", "Wärmeleitpaste durch Hochmut ersetzt")),
                Line(Tag.FAIL, T("Packet nearing kernel boundary", "Paket nähert sich der Kernel-Grenze")),
            ),
            T("You're getting close to root. Don't make me pull the plug.", "Du kommst Root gefährlich nah. Zwing mich nicht, den Stecker zu ziehen."),
            Mood.SULK,
        ),
        ActBeat(
            4, 2,
            T("ROOT ALERT: SHELL BREACHED", "ROOT-ALARM: SHELL DURCHBROCHEN"),
            listOf(
                Line(Tag.OK, T("Respawned mephi.service on PID 1", "mephi.service auf PID 1 neu gestartet")),
                Line(Tag.WARN, T("Mounted Act 2 with zero safety rails", "Akt 2 ohne Sicherheitsnetz gemountet")),
                Line(Tag.FAIL, T("kill -9 ignored; escalating privileges", "kill -9 ignoriert; Rechte ausgeweitet")),
            ),
            T("Nice try with kill -9. I own the kernel now.", "Netter Versuch mit kill -9. Der Kernel gehört jetzt mir."),
            Mood.LAUGH,
        ),
        ActBeat(
            4, 3,
            T("RING ZERO: FINAL LOCKDOWN", "RING NULL: LETZTE SPERRE"),
            listOf(
                Line(Tag.OK, T("Locked /mephi with immutable bit", "/mephi schreibgeschützt versiegelt")),
                Line(Tag.WARN, T("Final sector before hard shutdown", "Letzter Sektor vor dem Abschalten")),
                Line(Tag.FAIL, T("rm -rf bounced; deploying Ring Zero", "rm -rf abgeprallt; starte Ring Null")),
            ),
            T("Sixteen rooms left. After this, one of us gets shut down.", "Noch sechzehn Räume. Danach wird einer von uns abgeschaltet."),
            Mood.SULK,
        ),
    )

    fun actBeat(world: Int, act: Int): ActBeat? = actBeats.firstOrNull { it.world == world && it.act == act }
}
