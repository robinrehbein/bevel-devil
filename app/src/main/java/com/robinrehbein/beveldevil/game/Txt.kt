package com.robinrehbein.beveldevil.game

/** UI strings. */
object Txt {
    val play = T("PLAY", "SPIELEN")
    val album = T("ALBUM", "ALBUM")
    val soundOn = T("SOUND ON", "TON AN")
    val soundOff = T("SOUND OFF", "TON AUS")
    val tap = T("Tap to boot", "Tippen zum Booten")
    val soon = T("SOON", "BALD")
    val new = T("new", "neu")
    val pause = T("PAUSE", "PAUSE")
    val resume = T("RESUME", "WEITER")
    val restart = T("RESTART", "NEU STARTEN")
    val levels = T("LEVELS", "LEVELS")
    val cleared = T("CLEARED!", "GESCHAFFT!")
    /** The clear screen after a skip; [skippedMark] marks such a level in the select. */
    val skippedTitle = T("SKIPPED.", "ÜBERSPRUNGEN.")
    val skippedMark = T("skip", "skip")
    val skippedQuip = T("Giving up suits you.", "Aufgeben steht dir.")
    val next = T("NEXT", "WEITER")
    /** Banner when Mephi deals another round in the same room. */
    val rematch = T("REMATCH!", "REVANCHE!")
    val newHand = T("NEW HAND", "NEUES BLATT")
    val round = T("ROUND", "RUNDE")
    val deaths = T("DEATHS", "TODE")
    val best = T("BEST", "BESTWERT")
    val time = T("TIME", "ZEIT")
    val bestTime = T("BEST", "BESTZEIT")
    val newBestTime = T("NEW RECORD", "NEUE BESTZEIT")
    /** The target of [MephiTimes], and how a run did against it; [mephiTie] is a miss, too. */
    val mephiTime = T("MEPHI'S TIME", "MEPHIS ZEIT")
    val mephiBeaten = T("BEATEN", "GESCHLAGEN")
    val mephiTie = T("TIE. MY WIN.", "PATT. MEIN SIEG.")
    private val minute = T("minute", "Minute")
    private val minutes = T("minutes", "Minuten")
    private val seconds = T("seconds", "Sekunden")
    val trap = T("TRAP", "FALLE")
    val bluff = T("BLUFF", "BLUFF")
    val albumTitle = T("DEVIL CARDS", "TEUFELSKARTEN")
    /** A card's death count: deaths after Mephi played it, not proof the card did it (a bluff does nothing and still collects). */
    val caught = T("%d× died after", "%d× danach tot")
    val cardHow = T("WHAT IT DOES", "WAS SIE TUT")
    val soulsSacrificed = T("SOULS SACRIFICED", "SEELEN GEOPFERT")
    val tapCard = T("Tap a card to inspect it.", "Tippe eine Karte an.")
    val endTitle = T("PROCESS KILLED.", "PROZESS BEENDET.")
    val endSub = T("Bevel pulled the plug. The net is back.", "Bevel zog den Stecker. Das Netz lebt.")
    val endQuote = T("Restart scheduled for next boot.", "Neustart beim nächsten Booten.")
    val endDeaths = T("Total deaths: %d", "Tode insgesamt: %d")
    val toTitle = T("TITLE", "ZUM TITEL")
    val settings = T("SETTINGS", "EINSTELLUNGEN")
    val controls = T("CONTROLS", "STEUERUNG")
    val schemeButtons = T("BUTTONS", "TASTEN")
    val schemeStick = T("STICK", "STICK")
    val btnSize = T("BUTTON SIZE", "TASTENGRÖSSE")
    val haptics = T("HAPTICS", "VIBRATION")
    val sound = T("SOUND", "TON")
    val music = T("MUSIC", "MUSIK")
    val leftHanded = T("LEFT-HANDED", "LINKSHÄNDER")
    val tilt = T("TILT SENSOR", "NEIGUNG")
    val on = T("ON", "AN")
    val off = T("OFF", "AUS")
    val skip = T("SKIP", "ÜBERSPRINGEN")
    val story = T("STORY", "STORY")
    val tapContinue = T("Tap to continue", "Tippen: weiter")
    val tapDescend = T("Tap to descend", "Tippen zum Absteigen")
    val noAds = T("NO ADS", "OHNE WERBUNG")
    val skipLevel = T("SKIP LEVEL", "LEVEL ÜBERSPRINGEN")
    val skipAd = T("SKIP: WATCH AD", "ÜBERSPR.: WERBUNG")
    val adLoading = T("AD LOADING...", "WERBUNG LÄDT...")
    val adChoices = T("AD CHOICES", "ANZEIGEN")
    val worldNo = T("WORLD %d", "WELT %d")
    val endless = T("ENDLESS", "ENDLOS")
    val daily = T("DAILY", "TAGESLAUF")
    val endlessOver = T("RUN TERMINATED.", "LAUF BEENDET.")
    // days in a row with a cleared Daily floor ([streak] is floors in a row)
    val dayOne = T("DAY ONE IN A ROW", "TAG EINS AM STÜCK")
    val daysInARow = T("%d DAYS IN A ROW", "%d TAGE AM STÜCK")
    val dayAtRisk = T("ONE FLOOR KEEPS IT", "EINE ETAGE HÄLT SIE")
    val titleDayOne = T("1 DAY", "1 TAG")
    val titleDays = T("%d DAYS", "%d TAGE")
    val share = T("SHARE", "TEILEN")
    val shareFloors = T("Floors", "Etagen")
    val shareNewBest = T("New best!", "Neuer Rekord!")
    val shareZero = T("I barely woke up.", "Dafür bin ich kaum aufgewacht.")
    val shareQuips = listOf(
        T("I let him have those.", "Die habe ich ihm geschenkt."),
        T("Beat it. I have all night.", "Mach's besser. Ich hab Zeit."),
        T("The next floor was lying too.", "Die nächste Etage lügt auch."),
    )
    val streak = T("STREAK", "SERIE")
    val bestStreak = T("BEST", "REKORD")
    val floor = T("FLOOR", "ETAGE")
    val lives = T("LIVES", "LEBEN")
    val bonusLife = T("+1 LIFE", "+1 LEBEN")
    val again = T("AGAIN", "NOCHMAL")
    val continueRun = T("CONTINUE", "WEITER")
    val continueAd = T("CONTINUE: AD", "WEITER: WERBUNG")
    val endlessLockedHint = T("Beat all %d levels!", "Schaffe alle %d Level!")
    val endlessUnlocked = T("ENDLESS & DAILY UNLOCKED!", "ENDLOS & TAGESLAUF FREIGESCHALTET!")

    /** [ms] in the UI's language, whatever the device locale: "5.43 s" / "5,43 s", from a minute on "1:05.43". */
    fun clock(ms: Int): String =
        if (ms < 60_000) "${decimal(ms)} s" else "${ms / 60_000}:${decimal(ms % 60_000).padStart(5, '0')}"

    /** [ms] as TalkBack should say it: "1 minute 5.43 seconds". */
    fun spokenTime(ms: Int): String {
        val m = ms / 60_000
        return (if (m > 0) "$m ${if (m == 1) minute else minutes} " else "") + "${decimal(ms % 60_000)} $seconds"
    }

    private fun decimal(ms: Int) = "${ms / 1000}${if (Lang.german) ',' else '.'}${(ms % 1000 / 10).toString().padStart(2, '0')}"

    val endlessQuips = listOf(
        T("Out of lives. Back to square one.", "Keine Leben mehr. Zurück auf Los."),
        T("Process out of memory. Run killed.", "Speicher voll. Lauf beendet."),
        T("Nice streak. Shame about the spikes.", "Nette Serie. Schade um die Stacheln."),
        T("Same time tomorrow? Wait, don't.", "Morgen wieder? Nein, lass gut sein."),
        T("Exit code 137. Cleanly terminated.", "Exit-Code 137. Sauber beendet."),
        T("Infinite rooms, finite patience.", "Unendlich Räume, endliche Geduld."),
        T("Your uptime record has been archived.", "Deine Laufzeit wurde archiviert."),
        T("Connection reset by peer. By me.", "Verbindung getrennt. Von mir."),
    )
    val endlessRecordQuips = listOf(
        T("New record? The RNG is clearly broken.", "Neuer Rekord? Der Zufallsgenerator spinnt wohl."),
        T("A personal best? I'm patching that floor.", "Persönlicher Rekord? Die Etage patche ich raus."),
        T("Enjoy the record. Next seed won't be polite.", "Genieß den Rekord. Der nächste Seed wird unhöflich."),
    )
}
