package com.robinrehbein.beveldevil.game

/**
 * Achievements are Mephi's incident tickets about the player. The enum names are save keys: append, never rename.
 * [how] states the condition; a [hidden] ticket shows neither title nor condition until it is closed, because either
 * would give a trick away. [count] reads the progress towards [goal] from a save, so tickets an existing save has
 * already earned are closed silently at start; tickets without one are closed by [Tickets.close] when it happens.
 */
enum class Achievement(val title: T, val how: T, val goal: Int = 1, val hidden: Boolean = false, val count: (Tally) -> Int = { 0 }) {
    FIRST_DEATH(T("Hello, World", "Erstkontakt"), T("Die for the first time. Onboarding complete.", "Zum ersten Mal sterben. Willkommen im System."), count = { it.deaths }),
    FLAWLESS(T("Cannot Reproduce", "Vorführeffekt"), T("Beat a level without dying.", "Ein Level ohne Tod schaffen. Reiner Zufall."), count = { it.flawless }),
    STUBBORN(T("Retry Storm", "Beratungsresistent"), T("Die 10 times in one level. Beat it anyway.", "10 Tode in einem Level. Und es dann schaffen."), count = { it.stubborn }),
    IDLE(T("Idle Process", "Dienst nach Vorschrift"), T("Touch nothing for 30 seconds in a level.", "Im Level 30 Sekunden lang nichts anfassen.")),
    REMATCH(T("Reopened", "Wiedervorlage"), T("Win a level, rematch included.", "Ein Level samt Revanche gewinnen."), hidden = true, count = { it.rematches }),
    BLUFF(T("Phishing Test", "Nicht angeklickt"), T("Survive a bluff. Training passed.", "Einen Bluff überleben. Schulung bestanden."), hidden = true, count = { it.bluffs }),
    FAKE_WIN(T("Closed Too Early", "Zu früh gefreut"), T("Celebrate a win that was not one.", "Auf einen falschen Sieg reinfallen."), hidden = true, count = { it.fakeWins }),
    DEATHS_100(T("Load Test", "Mengenrabatt"), T("Die 100 times. Performance: stable.", "100-mal sterben. Ab jetzt wird's billiger."), 100, count = { it.deaths }),
    FLAWLESS_10(T("Suspicious Activity", "Anfangsverdacht"), T("Beat 10 levels without dying.", "10 Level ohne Tod schaffen. Das wird geprüft."), 10, count = { it.flawless }),
    ALBUM_HALF(T("Partial Backup", "Halbe Miete"), T("Find half of the devil cards.", "Die Hälfte aller Teufelskarten finden."), Card.entries.size / 2, count = { it.cards }),
    WORLD_1(T("Basement Dweller", "Kellerkind"), T("Beat every level of world 1. Skips don't count.", "Alle Level von Welt 1 schaffen. Skips zählen nicht."), World1.levels.size, count = { it.worlds[0] }),
    WORLD_2(T("Packet Delivered", "Kabelsalat"), T("Beat every level of world 2. Latency: awful.", "Alle Level von Welt 2 schaffen. Entwirrt ist nichts."), World2.levels.size, count = { it.worlds[1] }),
    WORLD_3(T("Magic Smoke", "Durchgebrannt"), T("Beat every level of world 3. Let it out.", "Alle Level von Welt 3 schaffen. Riecht verschmort."), World3.levels.size, count = { it.worlds[2] }),
    WORLD_4(T("Privilege Escalation", "Chef im Ring"), T("Beat every level of world 4. Who approved this?", "Alle Level von Welt 4 schaffen. Wer hat das erlaubt?"), World4.levels.size, count = { it.worlds[3] }),
    FINALE(T("End of Life", "Feierabend"), T("Beat the very last level.", "Das allerletzte Level schaffen."), count = { it.finale }),
    ALBUM_FULL(T("Playing With a Full Deck", "Alle Karten auf dem Tisch"), T("Find every devil card.", "Jede einzelne Teufelskarte finden."), Card.entries.size, count = { it.cards }),
    DEATHS_1000(T("Denial of Service", "Stammkunde"), T("Die 1000 times. The log is full.", "1000-mal sterben. Der Kaffee geht aufs Haus."), 1000, count = { it.deaths }),
    ENDLESS_10(T("Stack Overflow", "Fahrstuhl kaputt"), T("Clear 10 floors in one Endless run.", "10 Etagen in einem Endloslauf schaffen."), 10, count = { it.endless }),
    MEPHI_TIME(T("Race Condition", "Geblitzt"), T("Beat Mephi's time in a level. Clock must be off.", "Mephis Zeit in einem Level schlagen. Foto folgt."), count = { it.mephiTimes }),
    MEPHI_TIME_50(T("Overclocked", "Übertaktet"), T("Beat Mephi's time in 50 levels. He blames the lag.", "Mephis Zeit in 50 Leveln schlagen. Er sagt, es laggt."), 50, count = { it.mephiTimes }),
}

/** What a save says about the player, counted in one pass over the levels. A skipped level has no best score, so it never counts. */
class Tally(p: Progress) {
    val deaths = p.totalDeaths
    val endless = p.endlessBestStreak
    val cards = Card.entries.count { p.cardFound(it) }
    /** The bluff card is found either way; without a death after one, Bevel saw through it. */
    val bluffs = if (p.cardFound(Card.BLUFF) && p.cardDeaths(Card.BLUFF) == 0) 1 else 0
    var flawless = 0; private set
    var stubborn = 0; private set
    var rematches = 0; private set
    var fakeWins = 0; private set
    var finale = 0; private set
    var mephiTimes = 0; private set
    val worlds = IntArray(Worlds.all.size)

    init {
        var i = 0
        for ((k, w) in Worlds.all.withIndex()) for (level in w.levels) {
            // past the unlocked ones, a very old save may still hold scores of levels that are gone
            val best = if (i < p.unlocked) p.bestDeaths(i) else null
            if (best != null) {
                worlds[k]++
                if (best == 0) flawless++
                if (best >= Tickets.STUBBORN_DEATHS) stubborn++
                if (level.rematch.isNotEmpty()) rematches++
                if (MephiTimes.beaten(i, p.bestTime(i))) mephiTimes++
                if (FAKED[i]) fakeWins++
                if (i == Levels.all.lastIndex) finale = 1
            }
            i++
        }
    }

    private companion object {
        /** Levels whose door leads into a fake win: nobody beats them without falling for it. */
        val FAKED by lazy { BooleanArray(Levels.all.size) { i -> (Levels.all[i].traps + Levels.all[i].rematch.flatMap { it.traps }).any { t -> t.trigger == Trigger.AtDoor && t.actions.any { it is Action.FakeWin } } } }
    }
}

/**
 * The ticket desk: which [Achievement]s are closed, the toasts still to show, and the album's ticket page.
 * The save is only read when a screen opens; while playing, [update] and [idle] neither read it nor allocate.
 */
class Tickets(private val progress: Progress) {
    private val all = Achievement.entries
    private val closed = BooleanArray(all.size) { progress.achieved(all[it]) }
    private val counts = IntArray(all.size)
    // every ticket closes once, so the queue never outgrows the list
    private val queue = IntArray(all.size)
    private var head = 0
    private var tail = 0
    private var screen: Screen? = null
    private var screenAge = 0f
    private var idleTime = 0f

    /** The ticket on the toast right now, and for how many seconds. */
    var toast: Achievement? = null
        private set
    var toastAge = 0f
        private set
    /** Goes up whenever a ticket or a count may have changed, so that the painter can keep its strings. */
    var revision = 0
        private set

    /** The album shows the tickets instead of the cards. */
    var shown = false
    var page = 0
        private set
    val pages get() = (all.size + PAGE - 1) / PAGE

    fun isClosed(a: Achievement) = closed[a.ordinal]
    fun closedCount(): Int { var n = 0; for (c in closed) if (c) n++; return n }
    /** Progress towards the goal, never above it. */
    fun count(a: Achievement) = if (isClosed(a)) a.goal else counts[a.ordinal].coerceIn(0, a.goal)
    fun title(a: Achievement) = if (a.hidden && !isClosed(a)) HIDDEN_TITLE else a.title
    fun how(a: Achievement) = if (a.hidden && !isClosed(a)) HIDDEN_HOW else a.how

    /** Closes [a] for good (no effect the second time); [silent] skips the toast. */
    fun close(a: Achievement, silent: Boolean = false) {
        if (closed[a.ordinal]) return
        closed[a.ordinal] = true
        revision++
        progress.saveAchieved(a)
        if (!silent) queue[tail++] = a.ordinal
    }

    /** Closes everything the save has earned. */
    fun refresh(silent: Boolean = false) {
        val tally = Tally(progress)
        for (a in all) {
            counts[a.ordinal] = a.count(tally)
            if (counts[a.ordinal] >= a.goal) close(a, silent)
        }
        revision++
    }

    /** A level was beaten after [deaths] deaths (a later, better score would hide a stubborn win). */
    fun beaten(deaths: Int) { if (deaths >= STUBBORN_DEATHS) close(Achievement.STUBBORN) }

    /** Counts the seconds without any input while [playing]. */
    fun idle(dt: Float, input: Controls, playing: Boolean) {
        if (!playing || input.left || input.right || input.jump || input.jumpPressed || input.shake) { idleTime = 0f; return }
        idleTime += dt
        if (idleTime >= IDLE_SECONDS) close(Achievement.IDLE)
    }

    /**
     * Runs the toasts on [now], the current screen. They only show on [TOAST_SCREENS], never while playing, so neither
     * a level nor a fake win ever has one. Returns true when a new toast pops up.
     */
    fun update(dt: Float, now: Screen): Boolean {
        val before = screen
        if (now != before) {
            screen = now
            if (now != Screen.PLAY) refresh()
            if (before !in TOAST_SCREENS) screenAge = 0f
        }
        if (now !in TOAST_SCREENS) {
            // cut short: one that was barely there comes back on the next menu
            if (toast != null) { if (toastAge >= SEEN) head++; toast = null }
            return false
        }
        screenAge += dt
        if (toast != null) {
            toastAge += dt
            if (toastAge >= LIFE) { toast = null; head++; screenAge = DELAY - GAP }
            return false
        }
        if (head == tail || screenAge < DELAY) return false
        toast = all[queue[head]]
        toastAge = 0f
        return true
    }

    /** The toast to draw on [now]: a tap may have left the menu since the last [update]. */
    fun toastOn(now: Screen) = if (now in TOAST_SCREENS) toast else null

    /** Shows or leaves the ticket page; it always opens on its first page. */
    fun toggle() { shown = !shown; page = 0 }

    /** Turns [d] pages; false at either end. */
    fun turn(d: Int): Boolean {
        val p = (page + d).coerceIn(0, pages - 1)
        if (p == page) return false
        page = p
        return true
    }

    companion object {
        /** Tickets per page. */
        const val PAGE = 6
        const val STUBBORN_DEATHS = 10
        const val IDLE_SECONDS = 30f
        /** Seconds a toast stays, the wait for the screen's own entrance, and the gap between two toasts. */
        const val LIFE = 2.8f
        const val DELAY = 0.45f
        const val GAP = 0.25f
        /** A toast up for this long counts as seen when the player moves on. */
        const val SEEN = 1.2f
        val TOAST_SCREENS: Set<Screen> = java.util.EnumSet.of(Screen.TITLE, Screen.SELECT, Screen.CLEAR)

        val TITLE = T("TICKETS", "TICKETS")
        val CARDS = T("CARDS", "KARTEN")
        val TOAST = T("TICKET CLOSED", "TICKET ERLEDIGT")
        val OPEN = T("OPEN", "OFFEN")
        val CLOSED = T("CLOSED", "ERLEDIGT")
        val FOOTER = T("Reporter: Mephi. Root cause: you.", "Gemeldet von: Mephi. Ursache: du.")
        val HIDDEN_TITLE = T("[redacted]", "[geschwärzt]")
        val HIDDEN_HOW = T("Classified. You'll know when it hurts.", "Verschlusssache. Du merkst es dann schon.")

        /** The box of ticket [i] of the album, on its page. */
        fun row(i: Int) = Hit(20, 25 + (i % PAGE) * 17, 216, 15)
        /** The toast, below everything the title, the level select and the clear screen have to tap or read. */
        val toastBox = Hit(62, 129, 130, 14)
    }
}
