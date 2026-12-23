package com.robinrehbein.beveldevil.game

import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Layout of the saved progress: 1 = World 1 had 128 levels, 2 = 48 (and World 2 still 128), 3 = World 2 has 48 too. */
const val SAVE_VERSION = 3

interface Progress {
    var unlocked: Int
    /** Which [SAVE_VERSION] the save was written for; in-memory saves are always current. */
    var saveVersion: Int
        get() = SAVE_VERSION
        set(_) {}
    var sound: Boolean
    /** Background music on/off (separate from [sound], the effects). */
    var music: Boolean
        get() = true
        set(_) {}
    var stickScheme: Boolean
    /** 0 = S, 1 = M, 2 = L. */
    var buttonSize: Int
    var haptics: Boolean
    var leftHanded: Boolean
    /** The story intro has been shown once. */
    var introSeen: Boolean
    /** Tilt levels read the motion sensor; off: on-screen tilt and shake buttons. */
    var tiltSensor: Boolean
    /** "Remove ads" was bought; a cache so it works offline, the store stays the authority. */
    var adsRemoved: Boolean
        get() = false
        set(_) {}
    /** Lifetime deaths across all levels and attempts; shown in the album and on the ending card. */
    var totalDeaths: Int
        get() = 0
        set(_) {}
    fun bestDeaths(level: Int): Int?
    fun saveBest(level: Int, deaths: Int)
    /** Fastest complete run of [level] in ms of simulated play; null before the first one (and in old saves). */
    fun bestTime(level: Int): Int? = null
    fun saveBestTime(level: Int, ms: Int) {}
    /** [level] was skipped through the pause menu: unlocked onwards, but without a best score. */
    fun skipped(level: Int): Boolean = false
    fun saveSkipped(level: Int) {}
    /** The rematch round reached in [level] (0 = none) and the deaths it took to get there. */
    fun checkpoint(level: Int): Pair<Int, Int> = 0 to 0
    fun saveCheckpoint(level: Int, round: Int, deaths: Int) {}
    fun cardFound(card: Card): Boolean
    fun findCard(card: Card)
    fun cardDeaths(card: Card): Int
    fun addCardDeath(card: Card)
    /** Ticket [a] of the album's ticket page is closed ([Tickets]). */
    fun achieved(a: Achievement): Boolean = false
    fun saveAchieved(a: Achievement) {}
    /** Best floor streak reached in Endless mode. */
    var endlessBestStreak: Int
        get() = 0
        set(_) {}
    /** ISO date (`YYYY-MM-DD`) of [dailyBestStreak]. */
    var dailyBestDate: String
        get() = ""
        set(_) {}
    /** Best floor streak reached in Daily Endless mode on [dailyBestDate]. */
    var dailyBestStreak: Int
        get() = 0
        set(_) {}
    /** Calendar days in a row with a cleared Daily floor, as of [dayStreakLast] (see [DayStreak]). */
    var dayStreak: Int
        get() = 0
        set(_) {}
    /** Run date (`YYYY-MM-DD`) of the last day counted into [dayStreak]; empty: none yet. */
    var dayStreakLast: String
        get() = ""
        set(_) {}
}

enum class Sound { JUMP, LAND, DIE, WIN, CARD, LAUGH, CLICK, CRASH, BONK, FLIP, SWITCH, SIZZLE, HUM, WARP, REWIND, BONUS, ZAP }

interface Audio {
    fun play(sound: Sound)
    /** What background music should play now (null = none) and whether softly, e.g. under the pause menu. */
    fun music(tune: Tune?, duck: Boolean) {}
}

enum class GameMode { CAMPAIGN, ENDLESS }

enum class Screen { TITLE, SELECT, PLAY, PAUSE, CLEAR, ALBUM, END, SETTINGS, INTRO, WORLD_INTRO, ACT_INTRO, ENDLESS_OVER }

enum class Mood { GRIN, LAUGH, SULK, SHOCK }

/** Tactile feedback categories consumed by the Android view layer (higher ordinal = stronger priority). */
enum class Haptic { TAP, CARD, WIN, REJECT }

/** A tappable rectangle in the 256×144 logical screen. */
data class Hit(val x: Int, val y: Int, val w: Int, val h: Int) {
    operator fun contains(p: Pair<Float, Float>) = p.first >= x && p.first < x + w && p.second >= y && p.second < y + h
}

/** Screen layout in logical pixels, shared by input handling and rendering. */
object Ui {
    const val W = 256
    const val H = 144
    val titlePlay = Hit(38, 92, 86, 16)
    val titleAlbum = Hit(38, 112, 86, 14)
    val titleEndless = Hit(132, 92, 86, 16)
    val titleDaily = Hit(132, 112, 86, 14)
    val endlessContinue = Hit(54, 91, 148, 16)
    val endlessAgain = Hit(54, 111, 72, 14)
    /** Daily game-over only, beside the day streak; [dailyShareLow] once the continue is used up. */
    val dailyShare = Hit(148, 77, 54, 12)
    val dailyShareLow = Hit(148, 92, 54, 13)
    val endlessTitle = Hit(130, 111, 72, 14)
    val sound = Hit(224, 6, 26, 12)
    val gear = Hit(196, 6, 24, 12)
    val pauseSettings = Hit(88, 110, 80, 16)
    val pauseSkip = Hit(88, 128, 80, 12)
    val privacy = Hit(78, 128, 100, 11)
    /** Settings: reopens the ad consent form, where the law asks for it. */
    val adChoices = Hit(6, 128, 64, 11)
    /** "No ads" purchase button on the title and the settings. */
    val noAdsTitle = Hit(6, 6, 52, 12)
    val noAdsSettings = Hit(196, 6, 54, 12)
    const val SET_ROWS = 7
    const val SET_STEP = 15
    const val SET_TOP = 22
    const val SET_H = 13
    val setCounts = intArrayOf(2, 3, 2, 2, 2, 2, 2)
    /** Option [i] of [n] in settings row [row]. */
    fun setOpt(row: Int, i: Int, n: Int): Hit {
        val w = (114 - (n - 1) * 4) / n
        return Hit(132 + i * (w + 4), SET_TOP + row * SET_STEP, w, SET_H)
    }
    val back = Hit(6, 6, 20, 12)
    val selectAlbum = Hit(196, 122, 54, 14)
    /** Album header: switches between the cards and the tickets. */
    val albumTickets = Hit(196, 6, 54, 12)
    /** Levels per page of the level select: one act, 8×2 tiles. */
    const val PAGE = 16
    /** Tile [slot] (0 until [PAGE]) of the current page. */
    fun levelTile(slot: Int) = Hit(18 + (slot % 8) * 28, 40 + (slot / 8) * 38, 24, 32)
    /** Tab of world [k] of [n], centered and clear of the back button. */
    fun worldTab(k: Int, n: Int): Hit {
        val w = minOf(58, (192 - (n - 1) * 4) / n)
        return Hit(128 - (n * w + (n - 1) * 4) / 2 + k * (w + 4), 6, w, 13)
    }
    /** Page arrows: the whole strip beside the tiles is tappable. */
    val pagePrev = Hit(0, 38, 17, 72)
    val pageNext = Hit(239, 38, 17, 72)
    /** Page pip [p] of [n], centered under the tiles. */
    fun pageDot(p: Int, n: Int) = Hit(128 - n * 5 + p * 10, 116, 10, 10)
    val hudPause = Hit(4, 3, 14, 12)
    val pauseResume = Hit(88, 50, 80, 16)
    val pauseRestart = Hit(88, 70, 80, 16)
    val pauseLevels = Hit(88, 90, 80, 16)
    val clearNext = Hit(88, 110, 80, 16)
    /** Cards per album page. */
    const val ALBUM_PAGE = 12
    /** Card [i] of the album; its slot on its page (12 per page, two rows of six). */
    fun albumCard(i: Int) = Hit(18 + (i % 6) * 38, 28 + ((i % ALBUM_PAGE) / 6) * 54, 30, 44)
    /** Previous/next tap zones on the zoomed album card's `< i/n >` browse bar. */
    val albumCardPrev = Hit(132, 108, 56, 20)
    val albumCardNext = Hit(188, 108, 58, 20)
    val endTitle = Hit(88, 102, 80, 16)
    val devilFrame = Hit(212, 4, 38, 38)
    val titleStory = Hit(160, 6, 32, 12)
    val introSkip = Hit(194, 4, 56, 12)
}

/** [size] in pixels; dust drifts and slows down instead of falling. */
class Particle(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val color: Int, val size: Int = 2, val dust: Boolean = false) {
    val life0 = life
}

/** Everything above a single attempt: screens, Mephi, cards, progress. */
class Game(private val progress: Progress, private val audio: Audio, private val ads: Monetization = NoAds, private val sharing: Sharing = NoSharing) {
    var mode = GameMode.CAMPAIGN
        private set
    var endless: EndlessRun? = null
        private set
    var endlessMutatorAge = 99f
        private set
    var endlessBonusLifeAge = 99f
        private set
    /** Seconds since the player tapped a locked Endless/Daily button on the title screen. */
    var titleLockAge = 99f
        private set
    var screen = Screen.TITLE
        private set
    var levelIndex = 0
        private set
    var world: World? = null
        private set
    val level get() = endless?.current?.level ?: sandbox ?: Levels.all[levelIndex]
    /** The round being played (0 = the level itself, then its rematches, see [Level.rounds]). */
    var round = 0
        private set
    /** The room as dealt in this round. */
    val stage get() = level.rounds[round]
    val roundCount get() = level.rounds.size
    /** Seconds since Mephi called a rematch (large when none). */
    var rematchAge = 99f
        private set
    /** Plays this level instead of the registered one (tests and screenshots of levels outside the register). */
    internal var sandbox: Level? = null
    var deaths = 0
        private set
    /** The clear screen shows a skip, not a win: no best score, no "cleared". */
    var skippedLevel = false
        private set
    /** The win just shown on [Screen.CLEAR] beat the previous record (or cleared with 0 deaths). */
    var clearNewBest = false
        private set
    /** Simulated seconds of the rounds won in this run; NaN once it resumed at a checkpoint: half a run has no time. */
    private var wonTime = 0f
    /** The run's time (ms) on the clear screen, real or fake; 0 when it has none (resumed at a checkpoint, skipped). */
    var clearTime = 0
        private set
    /** The best time (ms) next to [clearTime], this run included. */
    var clearBestTime = 0
        private set
    /** By how much (ms) this run beat an earlier best time; 0 when it didn't, or there was none to beat. */
    var clearTimeGain = 0
        private set
    /**
     * [MephiTimes]' target (ms) next to [clearTime]; 0 when it is not shown. A level's first clear never has one, so that
     * a first fake win neither gives the target away nor lacks anything the real one has. The finale has no fake twin.
     */
    var clearTarget = 0
        private set
    /** The run on the clear screen beat [clearTarget]. */
    val clearTargetBeaten get() = clearTime < clearTarget
    var time = 0f
        private set

    var mood = Mood.GRIN
        private set
    private var moodTimer = 0f
    var bubble: String? = null
        private set
    var bubbleAge = 0f
        private set
    private var bubbleLife = 0f

    /** Card currently flying/showing, and its age in seconds. */
    var card: Card? = null
        private set
    var cardAge = 0f
    /** The flying card is a bluff ([Action.Bluff]): it flips over to BLUFF at [BLUFF_FLIP]. */
    var cardBluff = false
        private set
    /** Mephi gives himself away: a bluff card is flying and has not flipped yet. */
    val bluffTell get() = card != null && cardBluff && cardAge < BLUFF_FLIP
    /**
     * Where the flying card settles: -1 left, 0 stage center, 1 right, and [cardLift] tiles up (negative) or down; it
     * keeps clear of the player and of what its trap (and any trap going off while it flies) acts on, see [CardSlot].
     */
    var cardSide = 0
        private set
    var cardLift = 0f
        private set
    /** Where the card glides from (side, lift), [cardMoveAge] seconds ago, when a later trap made it move. */
    private var cardFrom = 0f to 0f
    private var cardMoveAge = CARD_GLIDE
    /** What the card keeps clear of, in tiles of the room in view. */
    private val cardAreas = ArrayList<Area>()
    /** The card keeps to a corner while the picture rolls ([World.rolling]), see [CardSlot.choose]. */
    private var cardEdge = false
    /** The picture is currently drawn upside down ([World.viewTurn] >= 0.5f), so playfield slots mirror 180°. */
    private var cardFlipped = false
    /** Playfield-tile region covered by an on-playfield HUD speech bubble (OVERLAY or TOP spillover), if any. */
    private var hudBubbleAvoid: Area? = null
    private var bubbleReported = false

    /** Side (-1..1) of the card right now: its slot, or on the way there. */
    fun cardSlotSide(): Float {
        val f = (cardMoveAge / CARD_GLIDE).coerceIn(0f, 1f)
        val e = f * f * (3f - 2f * f)
        return cardFrom.first + (cardSide - cardFrom.first) * e
    }

    /** Lift (tiles) of the card right now: its slot, or on the way there. */
    fun cardSlotLift(): Float {
        val f = (cardMoveAge / CARD_GLIDE).coerceIn(0f, 1f)
        val e = f * f * (3f - 2f * f)
        return cardFrom.second + (cardLift - cardFrom.second) * e
    }

    /** Side (-1..1) and lift (tiles) of the card right now: its slot, or on the way there. */
    fun cardSlot(): Pair<Float, Float> = cardSlotSide() to cardSlotLift()

    /** Maps a viewport-relative playfield area through the 180° screen flip when [cardFlipped] is active. */
    private fun viewArea(a: Area) = if (cardFlipped) Area(32f - a.x1, 18f - a.y1, 32f - a.x0, 18f - a.y0) else a

    /** Picks the card's slot; with [glide] it slides there from where it is now, else it flies straight to it. */
    private fun settleCard(w: World, glide: Boolean) {
        cardEdge = w.rolling
        cardFlipped = w.viewTurn() >= 0.5f
        val vx = w.player.vx
        val rawHeading = if (vx > 0.5f) 1 else if (vx < -0.5f) -1 else 0
        val heading = if (cardFlipped) -rawHeading else rawHeading
        val player = viewArea(Area.of(w.player.box).shift(-w.camX, 0f))
        val traps = if (cardFlipped) cardAreas.map(::viewArea) else cardAreas
        val avoid = hudBubbleAvoid?.let { traps + it } ?: traps
        val s = CardSlot.choose(player, avoid, cardEdge, heading)
        cardFrom = if (glide) cardSlot() else s.side.toFloat() to s.lift
        cardMoveAge = if (glide) 0f else CARD_GLIDE
        cardSide = s.side
        cardLift = s.lift
    }

    /**
     * Tells the flying card where an on-playfield HUD speech bubble sits (in playfield tiles), or null when the
     * bubble is absent or off the playfield (SIDE mode). Only re-settles if the bubble overlaps the card's current
     * slot; never yanks a settled card back when the bubble expires.
     */
    fun setBubbleAvoid(area: Area?) {
        val firstReport = !bubbleReported
        bubbleReported = true
        if (area == hudBubbleAvoid) return
        hudBubbleAvoid = area
        val w = world ?: return
        if (area != null && card != null && w.state == WorldState.PLAYING) {
            if (CardSlot.area(CardSlot.Slot(cardSide, cardLift)).overlap(area) > 0f) {
                val glide = !firstReport || (cardAge - bubbleAge) >= 0.08f
                settleCard(w, glide = glide)
            }
        }
    }
    private var survivalCheck = -1f
    /** [time] the clear screen opened. */
    private var clearAt = 0f
    /** This round's hint ([Level.hint]) has been up long enough to be read: it counts as given. */
    private var hinted = false
    /** [bubbleAge] at which the hint in the bubble counts as read; 0 when the bubble holds no unread hint. */
    private var hintReadAt = 0f
    /** Deaths (restarts included) in the current round: the hint comes on the respawn after the [HINT_DEATHS]th. */
    var roundDeaths = 0
        private set

    var shake = 0f
        private set
    /** Seconds since the background last got hot (a trap fired). */
    var heat = 0f
        private set
    val particles = ArrayList<Particle>()
    /** Strongest pending haptic cue since the last frame; cleared by the view once played. */
    var haptic: Haptic? = null

    private fun pulse(h: Haptic) {
        val cur = haptic
        if (cur == null || h.ordinal > cur.ordinal) haptic = h
    }

    private fun clearBubble() {
        bubble = null
        hintReadAt = 0f
        hudBubbleAvoid = null
        bubbleReported = false
    }
    private var deadTimer = 0f
    private var prevFacing = 1
    private var selectedAlbum = -1
    /** The album page shown (12 cards each). */
    var albumPage = 0
        private set
    fun albumPages() = (Card.entries.size + Ui.ALBUM_PAGE - 1) / Ui.ALBUM_PAGE
    val input = Controls()
    private val rng = Random(7)
    private val fx = Random(11)
    private var lastTaunt = -1
    private var lastQuip: String? = null
    /** The bubble shows a level's own [Event.Say] line, which a quip must not cover. */
    private var bubbleIsTrap = false
    private var zapAt = -1f
    private var revealSfxAt = -1f
    private var hitstop = 0f
    private var pendingBurst = false
    private var burstX = 0f
    private var burstY = 0f
    /** Set by [releaseInput] so [GameView] cancels lit touch buttons across floor/round transitions on Screen.PLAY. */
    internal var inputReset = false
    /** A rare or legendary card just found for the first time: Mephi shows it off once the bubble is free. */
    private var rareFind: Card? = null
    /** Achievements: which are closed, their toasts and the album's ticket page. */
    val tickets = Tickets(progress)
    val totalDeaths get() = progress.totalDeaths
    val endlessBestStreak get() = progress.endlessBestStreak
    val dailyBestDate get() = progress.dailyBestDate
    val dailyBestStreak get() = progress.dailyBestStreak
    private val days = DayStreak(progress)
    /** The day streak still alive on [today] (0 once lapsed). Allocation-free while nothing changes. */
    fun dayStreak(today: String) = days.shown(today)
    /** The day streak already includes [date]. */
    fun dayStreakKept(date: String) = days.kept(date)
    private var sharedAt = -SHARE_COOLDOWN
    /** Where SHARE (and the day streak) sit: they move down into the continue's place once that is gone. */
    val shareHit get() = if (endlessContinueOffered) Ui.dailyShare else Ui.dailyShareLow

    val soundOn get() = progress.sound
    fun unlocked() = progress.unlocked
    /** [time] when the pause screen last opened. */
    var pausedAt = 0f
        private set
    /** The pause screen's RESUME and LEVELS buttons have traded places ([PauseTrick.SWAP]). */
    val pauseSwapped get() = world?.pauseTrick == PauseTrick.SWAP
    /** A fake clear screen or credits roll is showing instead of the HUD. */
    val fakeShown get() = screen == Screen.PLAY && world?.fakeShown == true
    fun bestDeaths(i: Int) = progress.bestDeaths(i)
    fun skipped(i: Int) = progress.skipped(i)
    /** The best time in level [i] beats Mephi's; the level select marks it. */
    fun mephiBeaten(i: Int) = MephiTimes.beaten(i, progress.bestTime(i))
    /** Mephi's time (ms) for the pause menu; 0 until the level has really been beaten (a skip is no win), and outside the campaign. */
    val pauseTarget get() = if (mode == GameMode.CAMPAIGN && sandbox == null && progress.bestDeaths(levelIndex) != null) MephiTimes.of(levelIndex) else 0
    /** The best time (ms) next to [pauseTarget]; 0 when there is none yet. */
    val pauseBest get() = progress.bestTime(levelIndex) ?: 0
    /** The clear screen's BEST: a real best score, or this win's deaths; a skip sets no record and shows none. */
    val clearBest get() = progress.bestDeaths(levelIndex) ?: deaths.takeUnless { skippedLevel }
    fun cardFound(c: Card) = progress.cardFound(c)
    fun cardDeaths(c: Card) = progress.cardDeaths(c)
    val albumSelection get() = selectedAlbum
    val scheme get() = if (progress.stickScheme) Scheme.STICK else Scheme.BUTTONS
    val buttonSize get() = progress.buttonSize
    val haptics get() = progress.haptics
    val leftHanded get() = progress.leftHanded
    val tiltSensor get() = progress.tiltSensor
    private var settingsFrom = Screen.TITLE

    // ---------- ads ----------

    /** Work handed over from other threads (ad callbacks), run on the game thread at the next update. */
    private val inbox = ConcurrentLinkedQueue<() -> Unit>()
    fun post(job: () -> Unit) { inbox.add(job) }
    private var clearsSinceAd = 0
    private var lastAdAt = -AdRules.COOLDOWN
    /** An ad is on screen; the tap that started it must not start a second one. */
    private var adShowing = false
    val adsRemoved get() = ads.adsRemoved
    /** The "NO ADS" button is offered: the store is ready and the player has not bought yet. */
    val noAdsOffered get() = ads.canPurchase && !ads.adsRemoved
    val adChoicesOffered get() = ads.privacyOptionsRequired
    /** The pause menu offers skipping this level: stuck for a while, campaign only, and not the finale or already won. */
    val skipOffered get() = mode == GameMode.CAMPAIGN && screen == Screen.PAUSE && world?.state != WorldState.WON && deaths >= AdRules.SKIP_AFTER_DEATHS && levelIndex != Levels.all.lastIndex
    /** The skip can start now: free after the purchase, otherwise needs a loaded rewarded ad. */
    val skipReady get() = !adShowing && (ads.adsRemoved || ads.rewardedReady())
    /** The skip costs watching an ad (drives the button's label). */
    val skipNeedsAd get() = !ads.adsRemoved
    /** Endless game-over offers a once-per-run continue. */
    val endlessContinueOffered get() = mode == GameMode.ENDLESS && endless?.continued == false
    /** The continue can start now: free after the purchase, otherwise needs a loaded rewarded ad. */
    val endlessContinueReady get() = !adShowing && (ads.adsRemoved || ads.rewardedReady())
    /** The continue costs watching an ad (drives the button's label). */
    val endlessContinueNeedsAd get() = !ads.adsRemoved
    /** Endless & Daily unlock once all campaign levels have been beaten (or grandfathered for returning Endless players). */
    val endlessUnlocked get() =
        progress.endlessBestStreak > 0 || progress.dailyBestStreak > 0 ||
            (progress.unlocked >= Levels.all.size && progress.bestDeaths(Levels.all.lastIndex) != null)
    private var endlessStartBest = 0
    /** True when the current Endless/Daily run strictly beat the player's prior best streak. */
    val endlessNewBest get() = endless?.let { it.cleared > 0 && it.cleared > endlessStartBest } == true

    /** Intro page and seconds on it. */
    var introPage = 0
        private set
    var introAge = 0f
        private set
    private var introFirst = false
    /** World shown on the transition screen, and seconds on it. */
    var worldInfo: WorldInfo = Worlds.get(1)
        private set
    var worldAge = 0f
        private set
    /** Inter-act story beat currently shown on [Screen.ACT_INTRO]. */
    var actBeat: Intro.ActBeat? = null
        private set
    var actLevel = 0
        private set
    var actAge = 0f
        private set
    /** Seconds on the ending: first the terminal with the kill, then the final card. */
    var endAge = 0f
        private set
    /** Seconds of CRT glitch left after Mephi played a card. */
    var glitch = 0f
        private set

    /** World and page shown on the level select. */
    var selWorld: WorldInfo = Worlds.all.first()
        private set
    var selPage = 0
        private set

    init {
        if (progress.saveVersion < SAVE_VERSION) {
            // World 1 shrank from 128 to 48 levels and World 2 followed, so an old save's global numbers point into
            // levels it never played. Clamp it to "World 1 done, World 2 level 1 open". Old best-death counts keep
            // their index and may show on other levels.
            progress.unlocked = progress.unlocked.coerceIn(1, World1.levels.size + 1)
        }
        progress.saveVersion = SAVE_VERSION
        val clampedUnlocked = progress.unlocked.coerceIn(1, Levels.all.size)
        if (progress.unlocked != clampedUnlocked) progress.unlocked = clampedUnlocked
        // saves from before a world was added: a cleared last level unlocks the next world (only that one step,
        // or stale best-death entries would chain-unlock everything behind it)
        for (w in Worlds.all.drop(1)) {
            if (w.size > 0 && progress.unlocked == w.firstLevel && progress.bestDeaths(w.firstLevel - 1) != null) progress.unlocked++
        }
        // saves from before an act was added to the last world: beating the old act finale opens the new act
        val last = Worlds.all.last { it.size > 0 }
        if (progress.unlocked in (last.firstLevel + 1) until Levels.all.size &&
            (progress.unlocked - last.firstLevel) % 16 == 0 &&
            progress.bestDeaths(progress.unlocked - 1) != null
        ) {
            progress.unlocked++
        }
        tickets.refresh(silent = true)
        if (!progress.introSeen) startIntro(first = true)
    }

    /** "2-17" for the current level. */
    val levelLabel get() = Worlds.label(levelIndex)
    /** "#2" from the first rematch on; never the total, so round 1 gives nothing away. */
    val roundTag get() = if (round > 0) "#${round + 1}" else null
    fun worldOpen(w: WorldInfo) = w.size > 0 && w.firstLevel < progress.unlocked
    /** How many levels in [w] have been legitimately beaten (not skipped). */
    fun worldCleared(w: WorldInfo) = (w.firstLevel until w.firstLevel + w.size).count { progress.bestDeaths(it) != null }
    fun pages(w: WorldInfo = selWorld) = (w.size + Ui.PAGE - 1) / Ui.PAGE
    /** Global index of the level on tile [slot] of the shown page, or -1 past the world's end. */
    fun selLevel(slot: Int): Int {
        val local = selPage * Ui.PAGE + slot
        return if (slot in 0 until Ui.PAGE && local < selWorld.size) selWorld.firstLevel + local else -1
    }

    /** Turns the level select [d] pages, clamped to the world. */
    fun page(d: Int) {
        val p = (selPage + d).coerceIn(0, maxOf(0, pages() - 1))
        if (p != selPage) { selPage = p; click() }
    }

    /** Shows world [w] on the level select, on the page with its highest unlocked level. */
    private fun selectWorld(w: WorldInfo) {
        selWorld = w
        val hi = (progress.unlocked - 1).coerceIn(w.firstLevel, w.firstLevel + maxOf(0, w.size - 1))
        selPage = (hi - w.firstLevel) / Ui.PAGE
    }

    /** Steps the selected world tab by [d] (-1 or +1) among unlocked worlds, for keyboard/gamepad L1/R1 navigation. */
    fun selectWorldStep(d: Int) {
        if (screen != Screen.SELECT) return
        val open = Worlds.all.filter(::worldOpen)
        val i = open.indexOf(selWorld)
        if (i < 0) return
        val target = open[(i + d).coerceIn(0, open.lastIndex)]
        if (target !== selWorld) { selectWorld(target); click() }
    }

    /** Opens the level select on the world of global level [i]. */
    private fun openSelect(i: Int) {
        selectWorld(Worlds.of(i))
        go(Screen.SELECT)
    }

    /** Keyboard/gamepad confirm on the level select: the highest unlocked level of the shown world. */
    fun selectConfirm() {
        if (screen != Screen.SELECT || !worldOpen(selWorld)) return
        click()
        startLevel((progress.unlocked - 1).coerceIn(selWorld.firstLevel, selWorld.firstLevel + selWorld.size - 1))
    }

    /** Keyboard/gamepad confirm across menus: triggers the primary action for the current screen. */
    fun confirm() {
        if (adShowing) return
        when (screen) {
            Screen.TITLE -> openSelect(progress.unlocked - 1)
            Screen.SELECT -> selectConfirm()
            Screen.PAUSE -> { world?.resumed(); go(Screen.PLAY) }
            Screen.CLEAR -> if (time - clearAt > CLEAR_ANYWHERE) { click(); advance() }
            Screen.END -> if (endAge < Intro.endDuration) endAge = Intro.endDuration else go(Screen.TITLE)
            Screen.ENDLESS_OVER -> when {
                endlessContinueOffered && endlessContinueReady -> continueEndless()
                else -> {
                    click()
                    if (endless?.isDaily == true) startDaily() else startEndless()
                }
            }
            Screen.INTRO -> when {
                introAge < Intro.duration(introPage) -> introAge = Intro.duration(introPage)
                introPage >= Intro.pages.lastIndex -> { click(); finishIntro() }
                else -> { click(); introPage++; introAge = 0f }
            }
            Screen.WORLD_INTRO -> if (worldAge > 0.4f) {
                if (worldInfo.size > 0) { click(); startLevel(worldInfo.firstLevel) } else openSelect(progress.unlocked - 1)
            }
            Screen.ACT_INTRO -> if (actAge > 0.4f) { click(); startLevel(actLevel) }
            Screen.ALBUM -> if (selectedAlbum >= 0) { selectedAlbum = -1; click() }
            Screen.PLAY, Screen.SETTINGS -> {}
        }
    }

    /** Turns the card album [d] pages, or steps to the next/previous found card when inspecting one. */
    fun albumPage(d: Int) {
        if (tickets.shown) { if (tickets.turn(d)) click(); return }
        if (selectedAlbum >= 0) {
            val found = Card.entries.indices.filter { progress.cardFound(Card.entries[it]) }
            val pos = found.indexOf(selectedAlbum)
            if (pos >= 0 && found.size > 1) {
                val next = found[Math.floorMod(pos + d, found.size)]
                selectedAlbum = next
                albumPage = next / Ui.ALBUM_PAGE
                click()
            }
            return
        }
        albumTo(albumPage + d)
    }

    /** Switches the album between cards and tickets (a zoomed card has to be closed first). */
    fun toggleTickets() {
        if (screen != Screen.ALBUM || selectedAlbum >= 0) return
        tickets.toggle()
        click()
    }

    /** Keyboard/gamepad: opens the album from the title or the level select, and switches to the tickets inside it. */
    fun albumKey() {
        if (screen == Screen.TITLE || screen == Screen.SELECT) go(Screen.ALBUM) else toggleTickets()
    }

    /** Keyboard/gamepad quick-restart while playing (counted as a death, matching pause-restart). */
    fun quickRestart() {
        if (screen != Screen.PLAY || fakeShown || world?.fake != null || world?.panning == true || rematchAge < REMATCH_FREEZE || world?.state == WorldState.WON) return
        restartFromPause()
    }

    private fun worldTune(): Tune {
        val run = endless
        return if (mode == GameMode.ENDLESS && run != null) {
            Tune.ofLevel(run.current.worldNumber, run.current.localLevel)
        } else if (screen == Screen.WORLD_INTRO) {
            Tune.ofLevel(worldInfo.number, 1)
        } else {
            val idx = if (screen == Screen.ACT_INTRO) actLevel else levelIndex
            Tune.ofLevel(Worlds.of(idx).number, Worlds.local(idx))
        }
    }

    /** The loop for the current screen; levels keep their world's tune across deaths, restarts, world/act beats and the pause menu. */
    private fun tune(): Tune? = when (screen) {
        Screen.PLAY, Screen.PAUSE, Screen.CLEAR, Screen.WORLD_INTRO, Screen.ACT_INTRO, Screen.ENDLESS_OVER -> worldTune()
        Screen.SETTINGS -> if (settingsFrom == Screen.PAUSE) worldTune() else Tune.TITLE
        else -> Tune.TITLE
    }

    val isPaused: Boolean get() = screen == Screen.PAUSE || (screen == Screen.SETTINGS && settingsFrom == Screen.PAUSE)

    fun update(dt: Float) {
        while (true) (inbox.poll() ?: break)()
        val paused = isPaused
        audio.music(if (progress.music) tune() else null, paused || screen == Screen.WORLD_INTRO || screen == Screen.ACT_INTRO)
        time += dt
        titleLockAge += dt
        introAge += dt
        worldAge += dt
        actAge += dt
        endAge += dt
        if (tickets.update(dt, screen)) { audio.play(Sound.BONUS); pulse(Haptic.WIN) }
        if (!paused) {
            shake = (shake - dt * 3f).coerceAtLeast(0f)
            heat = (heat - dt * 0.8f).coerceAtLeast(0f)
            glitch = (glitch - dt).coerceAtLeast(0f)
            rematchAge += dt
            endlessMutatorAge += dt
            endlessBonusLifeAge += dt
            bubbleAge += dt
            if (hintReadAt > 0f && screen == Screen.PLAY && bubbleAge >= hintReadAt) {
                hintReadAt = 0f
                hinted = true
            }
            if (bubble != null && bubbleAge > bubbleLife) clearBubble()
            if (moodTimer > 0f) {
                moodTimer -= dt
                if (moodTimer <= 0f) mood = Mood.GRIN
            }
            if (card != null) {
                val before = cardAge
                cardAge += dt
                cardMoveAge += dt
                if (cardBluff && before < BLUFF_FLIP && cardAge >= BLUFF_FLIP) bluffRevealed()
                if (cardAge > CARD_LIFE + (if (cardBluff) BLUFF_FLIP else 0f)) card = null
            }
            if (screen == Screen.PLAY && hitstop > 0f) {
                hitstop = (hitstop - dt).coerceAtLeast(0f)
                if (hitstop <= 0f && pendingBurst) {
                    pendingBurst = false
                    burst(burstX, burstY)
                }
            } else {
                updateParticles(dt)
            }
        }
        if (screen != Screen.PLAY) return

        val w = world ?: return
        // a new round holds still under the banner: the player sees the room again before anything moves
        if (rematchAge < REMATCH_FREEZE) {
            input.jumpPressed = false
            input.shake = false
            return
        }
        val wasGrounded = w.player.grounded
        val preVx = w.player.vx
        tickets.idle(dt, input, w.state == WorldState.PLAYING && w.fake == null)
        w.step(dt, input)
        if (w.state == WorldState.PLAYING && wasGrounded && w.player.grounded && w.player.facing != prevFacing && abs(preVx) > 4.5f) {
            dust(w, 2, 2.2f)
        }
        prevFacing = w.player.facing
        handleEvents(w)
        // once Mephi has nothing else to say, and never into a fake win (that would give it away)
        if (w.state == WorldState.PLAYING && w.fake == null && bubble == null) rareFind?.let { showOff(it) }
        // the picture starts to roll under a card in the air: it gets out of the middle, the roll stays
        if (card != null && w.rolling && !cardEdge && w.state == WorldState.PLAYING) settleCard(w, glide = true)
        if (card != null && (w.viewTurn() >= 0.5f) != cardFlipped && w.state == WorldState.PLAYING) settleCard(w, glide = true)
        if (survivalCheck >= 0f) {
            survivalCheck -= dt
            if (survivalCheck < 0f && w.state == WorldState.PLAYING) setMood(Mood.SULK, 1.6f)
        }
        when (w.state) {
            WorldState.DEAD -> {
                deadTimer += dt
                if (deadTimer > RESPAWN) {
                    val run = endless
                    if (mode == GameMode.ENDLESS && run != null) {
                        if (!run.dead) restartAttempt()
                        else {
                            saveEndlessBest(run)
                            releaseInput()
                            screen = Screen.ENDLESS_OVER
                        }
                    } else restartAttempt()
                }
            }
            WorldState.WON -> {
                deadTimer += dt
                if (deadTimer > WIN_DELAY) {
                    val run = endless
                    if (mode == GameMode.ENDLESS && run != null) finishEndlessFloor(run)
                    else if (round < level.rounds.lastIndex) nextRound()
                    else finishLevel()
                }
            }
            WorldState.PLAYING -> {}
        }
    }

    private fun handleEvents(w: World) {
        val hasRevealAudio = w.events.any { it is Event.Played || it is Event.Switch || it is Event.Unfaked }
        var cardSfx = false
        var laughSfx = false
        for (e in w.events) when (e) {
            Event.Jump -> { audio.play(Sound.JUMP); dust(w, 3, 2.5f) }
            Event.Land -> { audio.play(Sound.LAND); dust(w, 5, 4f) }
            Event.Bonk -> { audio.play(Sound.BONK); pulse(Haptic.CARD); shake = maxOf(shake, 0.4f) }
            Event.Flip -> { audio.play(Sound.FLIP); pulse(Haptic.CARD); flipBurst(w) }
            Event.Crash -> { audio.play(Sound.CRASH); pulse(Haptic.CARD) }
            Event.Hop -> { audio.play(Sound.WARP); pulse(Haptic.TAP); warpBurst(w) }
            Event.Rewind -> { audio.play(Sound.REWIND); pulse(Haptic.CARD); spark(w, 0xFFFFD98A.toInt(), 8); glitch = maxOf(glitch, GLITCH_TIME * 1.5f) }
            Event.Switch -> { audio.play(Sound.SWITCH); pulse(Haptic.TAP); spark(w, 0xFFFFD98A.toInt(), 5, atFeet = true) }
            Event.Sizzle -> { audio.play(Sound.SIZZLE); pulse(Haptic.TAP); spark(w, 0xFFFF6A3C.toInt(), 6, atFeet = true) }
            Event.Hum -> audio.play(Sound.HUM)
            Event.Zap -> if (time - zapAt >= 0.15f) { zapAt = time; audio.play(Sound.ZAP) }
            Event.Extended -> {
                if (!laughSfx) { laughSfx = true; audio.play(Sound.LAUGH) }
                pulse(Haptic.CARD)
                setMood(Mood.LAUGH, 1.8f)
                heat = 1f
            }
            is Event.Breach -> rubble(e)
            is Event.Crumble -> debris(e)
            is Event.Reveal -> {
                revealSparks(e)
                if (!hasRevealAudio && time - revealSfxAt >= 0.12f) {
                    revealSfxAt = time
                    audio.play(Sound.SWITCH)
                }
            }
            is Event.Target -> if (card != null) {
                // a later trap went off under the card still in the air: it moves out of the way, if it covers it
                val a = e.area.shift(-w.camX, 0f)
                cardAreas += a
                if (CardSlot.area(CardSlot.Slot(cardSide, cardLift)).overlap(viewArea(a)) > 0f) settleCard(w, glide = true)
            }
            is Event.Pan -> audio.play(Sound.FLIP)
            is Event.Shake -> shake = maxOf(shake, e.amount)
            is Event.Say -> { say(e.text.toString(), 2.6f); bubbleIsTrap = hintReadAt == 0f && bubble != null }
            is Event.Played -> {
                card = e.card
                cardBluff = e.bluff
                cardAge = 0f
                // out of the player's way and off what the trap does
                cardAreas.clear()
                e.area?.let { cardAreas += it.shift(-w.camX, 0f) }
                settleCard(w, glide = false)
                heat = 1f
                glitch = GLITCH_TIME
                if (!e.bluff) find(e.card)
                if (!cardSfx) { cardSfx = true; audio.play(Sound.CARD) }
                pulse(Haptic.CARD)
                setMood(Mood.LAUGH, 1.2f)
                survivalCheck = 2.2f
            }
            is Event.Died -> {
                // fell for it: the bluff shows at once, Mephi's laugh says the rest
                if (card != null && cardBluff && cardAge < BLUFF_FLIP) { cardAge = BLUFF_FLIP; progress.findCard(Card.BLUFF) }
                countDeath()
                if (mode == GameMode.ENDLESS) endless?.onDeath()
                // the card Mephi played last, not the hazard that hit: the album says "died after", not "killed by"
                w.lastCard?.let { progress.addCardDeath(it) }
                survivalCheck = -1f
                // a fall out of the room still shatters where it can be seen: on the edge it left through
                val rows = (world?.rows ?: 18).toFloat()
                val offscreen = e.y > rows - 0.6f || e.y < 0.6f
                pendingBurst = true
                burstX = e.x
                burstY = e.y.coerceIn(0.6f, rows - 0.6f)
                if (offscreen) shake = maxOf(shake, 1f)
                audio.play(Sound.DIE)
                if (!laughSfx) { laughSfx = true; audio.play(Sound.LAUGH) }
                setMood(Mood.LAUGH, 1.6f)
                val rare = rareFind
                val quip = if (rare != null || (bubbleIsTrap && bubble != null)) null else quip()
                // a card just found for the album is worth more than any taunt (the death laugh is already playing)
                if (rare != null) showOff(rare, laugh = false) else if (quip != null) say(quip, QUIP_LIFE) else say(taunt(), 1.8f)
                haptic = Haptic.REJECT
                hitstop = DEATH_HITSTOP
                deadTimer = 0f
            }
            Event.FakeWon -> {
                if (mode == GameMode.CAMPAIGN) timeRun(w.fakeTime)
                audio.play(Sound.WIN)
                pulse(Haptic.WIN)
                setMood(Mood.SHOCK, 99f)
                val line = if (mode == GameMode.CAMPAIGN && deaths == 0) FLAWLESS_WIN_LINES[rng.nextInt(FLAWLESS_WIN_LINES.size)] else WIN_LINES[rng.nextInt(WIN_LINES.size)]
                say(line.toString(), 3f)
            }
            Event.Unfaked -> {
                tickets.close(Achievement.FAKE_WIN)
                glitch = GLITCH_TIME * 1.6f
                heat = 1f
                shake = maxOf(shake, 0.8f)
                if (!cardSfx && w.events.none { it is Event.Played }) { cardSfx = true; audio.play(Sound.CARD) }
                if (!laughSfx) { laughSfx = true; audio.play(Sound.LAUGH) }
                setMood(Mood.LAUGH, 1.6f)
                say(Twists.nope.toString(), 1.6f)
            }
            Event.Won -> {
                audio.play(Sound.WIN)
                pulse(Haptic.WIN)
                setMood(Mood.SHOCK, 99f)
                // through the door with a card not yet bragged about: Mephi, shocked, still has to point it out
                val rare = rareFind
                when {
                    rare != null -> brag(rare, 3f)
                    mode == GameMode.CAMPAIGN && deaths == 0 -> say(FLAWLESS_WIN_LINES[rng.nextInt(FLAWLESS_WIN_LINES.size)].toString(), 3f)
                    else -> say(WIN_LINES[rng.nextInt(WIN_LINES.size)].toString(), 3f)
                }
                deadTimer = 0f
            }
        }
        w.events.clear()
    }

    /** The cube shatters: a 3×3 grid of chunks flies apart, plus fine sparks. */
    private fun burst(x: Float, y: Float) {
        val up = -6f * (world?.gravity ?: 1f)
        for (i in 0 until 9) {
            val gx = i % 3 - 1
            val gy = i / 3 - 1
            val s = 5f + fx.nextFloat() * 5f
            val color = when (gy) { -1 -> 0xFFB8FFE6.toInt(); 0 -> 0xFF6CF2C2.toInt(); else -> 0xFF2AA97F.toInt() }
            particles += Particle(x + gx * 0.25f, y + gy * 0.25f, gx * s + fx.nextFloat() * 2f - 1f, gy * s * 0.6f + up, 0.7f + fx.nextFloat() * 0.4f, color, size = 3)
        }
        repeat(14) {
            val a = fx.nextFloat() * 6.283f
            val s = 8f + fx.nextFloat() * 12f
            particles += Particle(x, y, cos(a) * s, sin(a) * s + up, 0.3f + fx.nextFloat() * 0.35f, if (it % 2 == 0) 0xFFFFFFFF.toInt() else 0xFFB8FFE6.toInt(), size = 1)
        }
    }

    /** `[hi, mid, lo, dust]` stone/debris colors matching the active world and act. */
    private fun masonryPalette(): IntArray {
        val worldNo = endless?.current?.worldNumber ?: Worlds.of(levelIndex).number
        val local = endless?.current?.localLevel ?: Worlds.local(levelIndex)
        return when (worldNo) {
            2 -> PAL_W2
            3 -> if (local >= 33) PAL_W3_BIOS else PAL_W3
            4 -> if (local >= 33) PAL_W4_ZERO else PAL_W4
            else -> PAL_W1
        }
    }

    /** The breach crumbles: stone chunks tumble out of the wall and dust hangs where it stood. */
    private fun rubble(b: Event.Breach) {
        val pal = masonryPalette()
        val w = b.x1 - b.x0
        val h = b.y1 - b.y0
        repeat(16) {
            val x = b.x0 + fx.nextFloat() * w
            val y = b.y0 + fx.nextFloat() * h
            val side = if (fx.nextBoolean()) 1f else -1f
            particles += Particle(x, y, side * (2f + fx.nextFloat() * 5f), -4f - fx.nextFloat() * 6f, 0.5f + fx.nextFloat() * 0.4f,
                if (it % 3 == 0) pal[0] else pal[2], size = if (it % 2 == 0) 2 else 1)
        }
        repeat(10) {
            particles += Particle(b.x0 + fx.nextFloat() * w, b.y0 + fx.nextFloat() * h, (fx.nextFloat() - 0.5f) * 3f, -0.5f - fx.nextFloat(),
                0.5f + fx.nextFloat() * 0.3f, pal[3], size = 4, dust = true)
        }
    }

    /**
     * Tiles that vanished ([Action.Hide]) crumble: a few stone chunks per tile drop out of where each one was and fall
     * away with gravity, with a puff of dust. Only the look: the tiles were gone at once.
     */
    private fun debris(c: Event.Crumble) {
        val pal = masonryPalette()
        val per = (DEBRIS_MAX / c.tiles.size).coerceIn(1, 4)
        for ((i, t) in c.tiles.withIndex()) {
            val (x, y) = t
            if (i * per >= DEBRIS_MAX) break
            repeat(per) { k ->
                val cx = x + (k % 2) * 0.5f + 0.1f + fx.nextFloat() * 0.3f
                val cy = y + (k / 2) * 0.5f + 0.1f + fx.nextFloat() * 0.3f
                particles += Particle(cx, cy, (fx.nextFloat() - 0.5f) * 2.5f, 0.5f + fx.nextFloat() * 2.5f, 0.55f + fx.nextFloat() * 0.35f,
                    when ((k + i) % 3) { 0 -> pal[1]; 1 -> pal[2]; else -> pal[0] }, size = if (k % 2 == 0) 3 else 2)
            }
            if (i % 2 == 0) particles += Particle(x + 0.5f, y + 0.3f, (fx.nextFloat() - 0.5f) * 2f, -0.3f - fx.nextFloat() * 0.5f,
                0.4f + fx.nextFloat() * 0.3f, pal[3], size = 4, dust = true)
        }
    }

    /** Localized pop sparks when hidden spikes or ghost blocks appear mid-attempt ([Action.Show]). */
    private fun revealSparks(r: Event.Reveal) {
        val pal = masonryPalette()
        val per = (REVEAL_MAX / r.tiles.size).coerceIn(1, 3)
        var emitted = 0
        for ((x, y) in r.tiles) {
            if (emitted >= REVEAL_MAX) break
            repeat(per) { k ->
                if (emitted >= REVEAL_MAX) return
                val a = fx.nextFloat() * 6.283f
                val s = if (r.spike) 5f + fx.nextFloat() * 6f else 2.5f + fx.nextFloat() * 3.5f
                if (r.spike) {
                    val col = when ((k + emitted) % 3) { 0 -> 0xFFFFF4EA.toInt(); 1 -> 0xFFFF6A5A.toInt(); else -> 0xFFFFFFFF.toInt() }
                    val svx = when (r.dir) {
                        Dir.LEFT -> -abs(cos(a)) * s - 2f
                        Dir.RIGHT -> abs(cos(a)) * s + 2f
                        else -> cos(a) * s
                    }
                    val svy = when (r.dir) {
                        Dir.DOWN -> abs(sin(a)) * s + 2f
                        Dir.UP -> -abs(sin(a)) * s - 2f
                        else -> sin(a) * s - 1f
                    }
                    val sy = when (r.dir) { Dir.DOWN -> y + 0.35f; Dir.UP -> y + 0.65f; else -> y + 0.5f }
                    particles += Particle(x + 0.5f, sy, svx, svy, 0.22f + fx.nextFloat() * 0.12f, col, size = 1)
                } else {
                    val col = if ((k + emitted) % 2 == 0) pal[0] else pal[3]
                    particles += Particle(x + 0.5f, y + 0.5f, cos(a) * s, sin(a) * s - 1f, 0.24f + fx.nextFloat() * 0.14f, col, size = if (k % 2 == 0) 2 else 1, dust = k % 2 == 0)
                }
                emitted++
            }
        }
    }

    /** Puffs at the player's feet (their head, when gravity is flipped), colored to match the active world. */
    private fun dust(w: World, n: Int, spread: Float) {
        val b = w.player.box
        val feet = if (w.gravity < 0) b.y else b.b
        val col = masonryPalette()[3]
        repeat(n) {
            val side = if (it % 2 == 0) 1f else -1f
            val s = spread * (0.4f + fx.nextFloat() * 0.6f)
            particles += Particle(b.cx + side * (0.3f + fx.nextFloat() * 0.2f), feet - 0.1f * w.gravity, side * s, -w.gravity * (0.4f + fx.nextFloat() * 0.8f), 0.3f + fx.nextFloat() * 0.2f, col, size = 4, dust = true)
        }
    }

    /** Expanding cyan/mint ring sparks when Bevel exits a portal. */
    private fun warpBurst(w: World) {
        val b = w.player.box
        repeat(8) { i ->
            val a = i * 0.7854f + fx.nextFloat() * 0.2f
            val s = 5f + fx.nextFloat() * 4f
            particles += Particle(b.cx, b.cy, cos(a) * s, sin(a) * s, 0.25f + fx.nextFloat() * 0.15f, if (i % 2 == 0) 0xFF6CF2C2.toInt() else 0xFF68E8FF.toInt(), size = 1, dust = true)
        }
    }

    /** Vertical streaks in the new gravity direction on a gravity flip. */
    private fun flipBurst(w: World) {
        val b = w.player.box
        repeat(6) { i ->
            val ox = (fx.nextFloat() - 0.5f) * 0.8f
            particles += Particle(b.cx + ox, b.cy, ox * 2f, w.gravity * (6f + fx.nextFloat() * 5f), 0.28f + fx.nextFloat() * 0.15f, if (i % 2 == 0) 0xFFB8FFE6.toInt() else 0xFF6CF2C2.toInt(), size = 1, dust = true)
        }
    }

    /** Small colored sparks around Bevel (switch, sizzle, rewind). */
    private fun spark(w: World, color: Int, n: Int, atFeet: Boolean = false) {
        val b = w.player.box
        val y = if (atFeet) (if (w.gravity < 0) b.y else b.b) else b.cy
        repeat(n) { i ->
            val a = fx.nextFloat() * 6.283f
            val s = 4f + fx.nextFloat() * 6f
            particles += Particle(b.cx, y, cos(a) * s, sin(a) * s - 2f * w.gravity, 0.24f + fx.nextFloat() * 0.18f, if (i % 3 == 0) 0xFFFFFFFF.toInt() else color, size = 1)
        }
    }

    private fun updateParticles(dt: Float) {
        val g = 40f * (world?.gravity ?: 1f)
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0f) { it.remove(); continue }
            if (p.dust) { p.vx *= 1f - dt * 6f; p.vy *= 1f - dt * 4f } else p.vy += g * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
        }
    }

    private fun taunt(): String {
        var i: Int
        do i = rng.nextInt(TAUNTS.size) while (i == lastTaunt && TAUNTS.size > 1)
        lastTaunt = i
        return TAUNTS[i].toString().replace("%d", deaths.toString())
    }

    /** Puts [c] into the album; the first rare or legendary one is a moment Mephi won't let pass ([showOff]). */
    private fun find(c: Card) {
        if (c.rarity != Rarity.COMMON && !progress.cardFound(c)) rareFind = c
        progress.findCard(c)
    }

    /** Mephi brags about the rare card [c] just found: a line of its own and a longer laugh ([laugh]: heard too). Once per card, ever. */
    private fun showOff(c: Card, laugh: Boolean = true) {
        brag(c, 2f)
        setMood(Mood.LAUGH, 2.2f)
        if (laugh) audio.play(Sound.LAUGH)
    }

    /** Just the line of [showOff], for [life] seconds. */
    private fun brag(c: Card, life: Float) {
        rareFind = null
        val lines = if (c.rarity == Rarity.LEGENDARY) LEGENDARY_LINES else RARE_LINES
        say(lines[rng.nextInt(lines.size)].toString().replace("%s", c.title.toString()), life)
    }

    private fun countDeath() {
        deaths++
        roundDeaths++
        if (progress.totalDeaths < Int.MAX_VALUE) progress.totalDeaths = progress.totalDeaths + 1
    }

    /** Mephi's quip for the death just counted when it is the 3rd, 6th or 10th in this level; never in the finale. */
    private fun quip(): String? {
        if (mode == GameMode.ENDLESS) {
            val run = endless ?: return null
            if (run.lives == 1) {
                var i = rng.nextInt(ENDLESS_LAST_LIFE.size)
                repeat(ENDLESS_LAST_LIFE.size) {
                    val candidate = ENDLESS_LAST_LIFE[i].toString()
                    if (candidate != lastQuip) { lastQuip = candidate; return candidate }
                    i = (i + 1) % ENDLESS_LAST_LIFE.size
                }
            }
            if (deaths == 3) {
                val line = T("Floor %d is holding strong.", "Etage %d hält stand.").toString().replace("%d", run.current.floor.toString())
                lastQuip = line
                return line
            }
            return null
        }
        if (sandbox == null && levelIndex == Levels.all.lastIndex) return null
        val line = DevilQuips.pick(levelIndex, deaths, lastQuip) ?: return null
        lastQuip = line
        return line
    }

    private fun say(text: String, life: Float) {
        // an unread hint keeps the bubble while the round is played, deaths included; other lines are dropped. A win
        // (a fake one too, which must look like any other) takes it
        val w = world
        if (hintReadAt > 0f && screen == Screen.PLAY && w?.state != WorldState.WON && w?.fake == null) return
        hintReadAt = 0f
        bubbleIsTrap = false
        // an empty line is Mephi saying nothing: no bubble (the layout can't wrap "")
        if (text.isBlank()) { clearBubble(); return }
        bubble = text
        bubbleAge = 0f
        bubbleLife = life + text.length / 28f
        hudBubbleAvoid = null
        bubbleReported = false
    }

    private fun setMood(m: Mood, seconds: Float) {
        mood = m
        moodTimer = seconds
    }

    // ---------- flow ----------

    fun startLevel(i: Int) {
        mode = GameMode.CAMPAIGN
        endless = null
        endlessMutatorAge = 99f
        endlessBonusLifeAge = 99f
        levelIndex = i
        skippedLevel = false
        clearNewBest = false
        zapAt = -1f
        revealSfxAt = -1f
        hitstop = 0f
        pendingBurst = false
        particles.clear()
        // a rematch round reached before (app closed, back to the level select) is where the level picks up again
        val (cpRound, cpDeaths) = if (sandbox == null) progress.checkpoint(i) else 0 to 0
        round = cpRound.coerceIn(0, level.rounds.lastIndex)
        deaths = if (round > 0) cpDeaths else 0
        wonTime = if (round > 0) Float.NaN else 0f
        clearTime = 0
        clearTarget = 0
        rematchAge = if (round > 0) 0f else 99f
        newHint()
        rareFind = null
        // deaths of a round reached before (checkpoint) count for the level, not toward this session's hint
        roundDeaths = 0
        world = World(stage)
        deadTimer = 0f
        hitstop = 0f
        pendingBurst = false
        card = null
        survivalCheck = -1f
        releaseInput()
        setMood(Mood.GRIN, 0f)
        say((if (round > 0) stage.intro else level.intro).toString(), 2.8f)
        screen = Screen.PLAY
    }

    private fun releaseInput() {
        input.left = false; input.right = false; input.jump = false; input.jumpPressed = false; input.shake = false
        inputReset = true
    }

    /** Plays [l] as if it were level [levelIndex]; for tests and demos. */
    fun startCustom(l: Level) {
        sandbox = l
        startLevel(levelIndex)
    }

    private fun startDaily() {
        val today = java.time.LocalDate.now()
        startEndless(seed = EndlessRun.dailySeed(today), daily = true, dateKey = EndlessRun.dailyDateKey(today))
    }

    /** Starts an Endless (or Daily) run with the given [seed]. */
    fun startEndless(seed: Long = System.currentTimeMillis(), daily: Boolean = false, dateKey: String? = null) {
        mode = GameMode.ENDLESS
        sandbox = null
        val run = EndlessRun(seed, daily, allowMotion = false, dateKey = dateKey ?: if (daily) EndlessRun.dailyDateKey() else "")
        endless = run
        skippedLevel = false
        clearNewBest = false
        rareFind = null
        endlessStartBest = if (daily) {
            if (progress.dailyBestDate == run.dateKey) progress.dailyBestStreak else 0
        } else progress.endlessBestStreak
        zapAt = -1f
        revealSfxAt = -1f
        hitstop = 0f
        pendingBurst = false
        particles.clear()
        round = 0
        deaths = 0
        roundDeaths = 0
        newHint()
        rematchAge = 99f
        endlessMutatorAge = 0f
        endlessBonusLifeAge = 99f
        world = World(run.current.level)
        deadTimer = 0f
        hitstop = 0f
        pendingBurst = false
        card = null
        survivalCheck = -1f
        releaseInput()
        setMood(Mood.GRIN, 0f)
        say(run.current.level.intro.toString(), 2.8f)
        screen = Screen.PLAY
    }

    private fun restartAttempt() {
        world = World(stage, world?.trail)
        rareFind = null
        deadTimer = 0f
        hitstop = 0f
        pendingBurst = false
        card = null
        survivalCheck = -1f
        input.jumpPressed = false
        input.shake = false
        hintIfStuck()
    }

    /** A new round, level or floor: its hint is still to come, and an old one in the bubble gives way. */
    private fun newHint() {
        hinted = false
        hintReadAt = 0f
    }

    /**
     * Died [HINT_DEATHS] times in this round: on the respawn Mephi can't resist the round's hint. Deaths don't stop it
     * typing; if something else cut it off before it was read, it comes back on the next respawn.
     */
    private fun hintIfStuck() {
        val hint = stage.hint ?: return
        if (hinted || hintReadAt > 0f || roundDeaths < HINT_DEATHS) return
        val line = hint.toString()
        say(line, 3.5f)
        hintReadAt = line.length / BUBBLE_CPS + HINT_READ
        setMood(Mood.SULK, 1.5f)
    }

    /** The pause menu's RESTART: a fresh attempt like after a death, counted as one, but instant and without resuming traps. */
    private fun restartFromPause() {
        if (world?.state == WorldState.WON) return
        val alreadyDead = world?.state == WorldState.DEAD
        if (!alreadyDead) countDeath()
        particles.clear()
        setMood(Mood.GRIN, 0f)
        // an unread hint types on through the restart
        if (hintReadAt == 0f) clearBubble()
        val run = endless
        if (mode == GameMode.ENDLESS && run != null) {
            if (!alreadyDead) run.onDeath()
            if (!run.dead) {
                restartAttempt()
                go(Screen.PLAY)
            } else {
                saveEndlessBest(run)
                releaseInput()
                go(Screen.ENDLESS_OVER)
            }
            return
        }
        restartAttempt()
        go(Screen.PLAY)
    }

    /** The bluff card turned over while Bevel is still alive: he didn't fall for it, and Mephi takes it badly. */
    private fun bluffRevealed() {
        // left the level with the card still in the air: nobody saw it turn over
        val w = world ?: return
        if (w.state == WorldState.PLAYING && screen != Screen.PLAY) return
        progress.findCard(Card.BLUFF)
        if (w.state != WorldState.DEAD) tickets.close(Achievement.BLUFF)
        if (w.state != WorldState.PLAYING) return
        setMood(Mood.SULK, 1.4f)
        // a level's own line (a hint, say) wins over the sulking
        if (!(bubbleIsTrap && bubble != null)) say(BLUFF_LINES[rng.nextInt(BLUFF_LINES.size)].toString(), 1.6f)
    }

    /** Through the door, but Mephi deals another hand in the same room: the next round. */
    private fun nextRound() {
        wonTime += world?.stateTime ?: 0f
        round++
        if (sandbox == null) progress.saveCheckpoint(levelIndex, round, deaths)
        newHint()
        rareFind = null
        roundDeaths = 0
        releaseInput()
        world = World(stage)
        deadTimer = 0f
        hitstop = 0f
        pendingBurst = false
        card = null
        survivalCheck = -1f
        particles.clear()
        rematchAge = 0f
        glitch = GLITCH_TIME * 1.4f
        heat = 1f
        shake = maxOf(shake, 0.6f)
        audio.play(Sound.CARD)
        audio.play(Sound.LAUGH)
        setMood(Mood.LAUGH, 1.6f)
        say(stage.intro.toString(), 2.8f)
    }

    private fun finishEndlessFloor(run: EndlessRun) {
        val bonus = run.onClear()
        saveEndlessBest(run)
        if (bonus) { endlessBonusLifeAge = 0f; audio.play(Sound.BONUS); pulse(Haptic.WIN) }
        endlessMutatorAge = 0f
        rareFind = null
        newHint()
        round = 0
        roundDeaths = 0
        deaths = 0
        releaseInput()
        world = World(run.current.level)
        deadTimer = 0f
        hitstop = 0f
        pendingBurst = false
        card = null
        survivalCheck = -1f
        particles.clear()
        setMood(Mood.GRIN, 0f)
        say(run.current.level.intro.toString(), 2.8f)
    }

    private fun saveEndlessBest(run: EndlessRun) {
        if (run.cleared > progress.endlessBestStreak) progress.endlessBestStreak = run.cleared
        // first, so an old save's dailyBestDate is read before this run overwrites it
        if (run.isDaily && run.cleared > 0) days.record(run.dateKey)
        if (run.isDaily && run.cleared > 0 && (progress.dailyBestDate != run.dateKey || run.cleared > progress.dailyBestStreak)) {
            progress.dailyBestDate = run.dateKey
            progress.dailyBestStreak = run.cleared
        }
    }

    /** Hands the Daily result to the share sheet; only from its game-over screen, and not twice in a row. */
    fun share() {
        val run = endless ?: return
        if (adShowing || screen != Screen.ENDLESS_OVER || !run.isDaily || time - sharedAt < SHARE_COOLDOWN) return
        sharedAt = time
        click()
        sharing.share(DailyShare.text(run.dateKey, run.cleared, endlessNewBest, dayStreak(run.dateKey)))
    }

    private fun continueEndless() {
        val run = endless ?: return
        if (!endlessContinueOffered || !endlessContinueReady || adShowing) return
        if (ads.adsRemoved) {
            resumeEndlessContinue(run)
            return
        }
        if (ads.showRewarded { earned -> post { adShowing = false; if (earned) resumeEndlessContinue(run) } }) adShowing = true
    }

    private fun resumeEndlessContinue(run: EndlessRun) {
        if (screen != Screen.ENDLESS_OVER || mode != GameMode.ENDLESS || run !== endless) return
        if (!run.applyContinue()) return
        particles.clear()
        setMood(Mood.GRIN, 0f)
        clearBubble()
        releaseInput()
        restartAttempt()
        go(Screen.PLAY)
    }

    private fun exitEndlessToTitle() {
        mode = GameMode.CAMPAIGN
        endless = null
        world = null
        endlessMutatorAge = 99f
        endlessBonusLifeAge = 99f
        go(Screen.TITLE)
    }

    /**
     * Times the run for the clear screen: the rounds won before plus [attempt] seconds of the current one. Saves nothing,
     * a fake win uses it too. Full hundredths, as shown: a record is always a visible one.
     */
    private fun timeRun(attempt: Float) {
        val total = wonTime + attempt
        clearTime = if (total.isNaN()) 0 else (total * 100f).roundToInt().coerceIn(1, MAX_TIME) * 10
        val best = if (sandbox == null) progress.bestTime(levelIndex) else null
        clearBestTime = minOf(best ?: clearTime, clearTime)
        clearTimeGain = if (best == null || clearTime == 0) 0 else (best - clearTime).coerceAtLeast(0)
        val known = progress.bestDeaths(levelIndex) != null || levelIndex == Levels.all.lastIndex
        clearTarget = if (sandbox == null && clearTime > 0 && known) MephiTimes.of(levelIndex) else 0
    }

    private fun finishLevel() {
        timeRun(world?.stateTime ?: Float.NaN)
        if (sandbox == null && clearTime > 0 && (clearTimeGain > 0 || progress.bestTime(levelIndex) == null)) progress.saveBestTime(levelIndex, clearTime)
        if (sandbox == null) progress.saveCheckpoint(levelIndex, 0, 0)
        val best = progress.bestDeaths(levelIndex)
        clearNewBest = best != null && deaths < best
        if (best == null || deaths < best) progress.saveBest(levelIndex, deaths)
        tickets.beaten(deaths)
        skippedLevel = false
        clearsSinceAd++
        if (progress.unlocked < levelIndex + 2) progress.unlocked = minOf(Levels.all.size, levelIndex + 2)
        if (levelIndex == Levels.all.lastIndex) endAge = 0f
        screen = if (levelIndex == Levels.all.lastIndex) Screen.END else Screen.CLEAR
        clearAt = time
    }

    /** The clear screen's NEXT: an interstitial first when one is due, then [next]. */
    private fun advance() {
        if (adShowing) return
        val due = !ads.adsRemoved && AdRules.interstitialDue(levelIndex, clearsSinceAd, time - lastAdAt)
        if (due && ads.showInterstitial { post { adShowing = false; if (screen == Screen.CLEAR) next() } }) {
            adShowing = true
            clearsSinceAd = 0
            lastAdAt = time
        } else next()
    }

    /** The pause menu's SKIP: the level counts as cleared (without a best score) after a rewarded ad, or at once with "no ads". */
    private fun skip() {
        if (!skipOffered || adShowing) return
        if (ads.adsRemoved) { skipLevel(); return }
        if (ads.showRewarded { earned -> post { adShowing = false; if (earned) skipLevel() } }) adShowing = true
    }

    private fun skipLevel() {
        if (screen != Screen.PAUSE) return
        if (progress.unlocked < levelIndex + 2) progress.unlocked = minOf(Levels.all.size, levelIndex + 2)
        progress.saveSkipped(levelIndex)
        if (sandbox == null) progress.saveCheckpoint(levelIndex, 0, 0)
        clearsSinceAd = 0
        skippedLevel = true
        clearTime = 0
        clearTarget = 0
        lastAdAt = time
        go(Screen.CLEAR)
        clearAt = time
        setMood(Mood.GRIN, 0f)
        say(Txt.skippedQuip.toString(), 2.8f)
    }

    /** From the clear screen: the next level, or first a world/act transition screen. */
    private fun next() {
        val n = levelIndex + 1
        val w = Worlds.of(n)
        if (n == w.firstLevel) { showWorldIntro(w.number); return }
        val local = n - w.firstLevel + 1
        val beat = if (local == Ui.PAGE + 1) Intro.actBeat(w.number, 2) else if (local == Ui.PAGE * 2 + 1) Intro.actBeat(w.number, 3) else null
        if (beat != null) showActIntro(beat, n) else startLevel(n)
    }

    /** Shows an inter-act story beat; a tap continues into [targetLevel]. */
    fun showActIntro(beat: Intro.ActBeat, targetLevel: Int) {
        actBeat = beat
        actLevel = targetLevel
        actAge = 0f
        setMood(beat.mood, 0f)
        screen = Screen.ACT_INTRO
    }

    /** Starts the story. [first] is the automatic run on first start: it leads on to world 1. */
    fun startIntro(first: Boolean = false) {
        introPage = 0
        introAge = 0f
        introFirst = first
        setMood(Mood.GRIN, 0f)
        screen = Screen.INTRO
    }

    private fun finishIntro() {
        progress.introSeen = true
        if (introFirst) { introFirst = false; showWorldIntro(1) } else go(Screen.TITLE)
    }

    /** Shows the transition screen of world [n]; a tap continues into its first level. */
    fun showWorldIntro(n: Int) {
        worldInfo = Worlds.get(n)
        worldAge = 0f
        setMood(Mood.GRIN, 0f)
        screen = Screen.WORLD_INTRO
    }

    fun totalBestDeaths() = Levels.all.indices.sumOf { progress.bestDeaths(it) ?: 0 }

    /** Handles a tap in logical coordinates. */
    fun tap(x: Float, y: Float) {
        if (adShowing) return
        val p = x to y
        when (screen) {
            Screen.TITLE -> when {
                p in Ui.sound -> { progress.sound = !progress.sound; click() }
                p in Ui.gear -> openSettings()
                p in Ui.noAdsTitle && noAdsOffered -> ads.purchaseRemoveAds()
                p in Ui.titleStory -> { click(); startIntro() }
                p in Ui.titleAlbum -> go(Screen.ALBUM)
                p in Ui.titleEndless -> if (endlessUnlocked) { click(); startEndless() } else { audio.play(Sound.BONK); pulse(Haptic.REJECT); shake = maxOf(shake, 0.25f); titleLockAge = 0f }
                p in Ui.titleDaily -> if (endlessUnlocked) { click(); startDaily() } else { audio.play(Sound.BONK); pulse(Haptic.REJECT); shake = maxOf(shake, 0.25f); titleLockAge = 0f }
                else -> openSelect(progress.unlocked - 1)
            }
            Screen.SELECT -> tapSelect(p)
            Screen.PLAY -> if (p in Ui.hudPause && world?.state != WorldState.WON && world?.fake == null && world?.pausePressed() != false) go(Screen.PAUSE)
            Screen.PAUSE -> when {
                p in (if (pauseSwapped) Ui.pauseResume else Ui.pauseLevels) ->
                    if (mode == GameMode.ENDLESS) exitEndlessToTitle() else openSelect(levelIndex)
                p in Ui.pauseRestart -> restartFromPause()
                p in Ui.pauseSettings -> openSettings()
                p in Ui.pauseSkip && skipOffered -> if (skipReady) skip()
                else -> { world?.resumed(); go(Screen.PLAY) }
            }
            Screen.SETTINGS -> if (p in Ui.back) go(settingsFrom)
            else if (p in Ui.noAdsSettings && noAdsOffered) ads.purchaseRemoveAds()
            else if (p in Ui.adChoices && adChoicesOffered) ads.showPrivacyOptions()
            else {
                for (row in 0 until Ui.SET_ROWS) for (i in 0 until Ui.setCounts[row]) if (p in Ui.setOpt(row, i, Ui.setCounts[row])) { setOption(row, i); click() }
            }
            Screen.INTRO -> when {
                p in Ui.introSkip -> finishIntro()
                introAge < Intro.duration(introPage) -> introAge = Intro.duration(introPage)
                introPage >= Intro.pages.lastIndex -> { click(); finishIntro() }
                else -> { click(); introPage++; introAge = 0f }
            }
            Screen.WORLD_INTRO -> if (worldAge > 0.4f) {
                if (worldInfo.size > 0) { click(); startLevel(worldInfo.firstLevel) } else openSelect(progress.unlocked - 1)
            }
            Screen.ACT_INTRO -> if (actAge > 0.4f) { click(); startLevel(actLevel) }
            // after a beat, a tap anywhere moves on (a jump still mashed from the win must not skip the screen)
            Screen.CLEAR -> if (p in Ui.clearNext || time - clearAt > CLEAR_ANYWHERE) { click(); advance() }
            Screen.ALBUM -> {
                if (selectedAlbum >= 0) {
                    val canBrowse = Card.entries.count { progress.cardFound(it) } > 1
                    when {
                        canBrowse && p in Ui.albumCardPrev -> albumPage(-1)
                        canBrowse && p in Ui.albumCardNext -> albumPage(1)
                        else -> { selectedAlbum = -1; click() }
                    }
                    return
                }
                val first = albumPage * Ui.ALBUM_PAGE
                when {
                    p in Ui.albumTickets -> toggleTickets()
                    tickets.shown -> if (p in Ui.back) toggleTickets() else if (p in Ui.pagePrev) albumPage(-1) else if (p in Ui.pageNext) albumPage(1)
                    p in Ui.back -> go(Screen.TITLE)
                    p in Ui.pagePrev && albumPages() > 1 -> albumTo(albumPage - 1)
                    p in Ui.pageNext && albumPages() > 1 -> albumTo(albumPage + 1)
                    else -> {
                        val hit = (first until minOf(Card.entries.size, first + Ui.ALBUM_PAGE))
                            .firstOrNull { p in Ui.albumCard(it) && progress.cardFound(Card.entries[it]) }
                        if (hit != null) { selectedAlbum = hit; click() }
                    }
                }
            }
            Screen.END -> when {
                endAge < Intro.endDuration -> endAge = Intro.endDuration
                p in Ui.endTitle -> go(Screen.TITLE)
            }
            Screen.ENDLESS_OVER -> when {
                p in Ui.endlessContinue && endlessContinueOffered -> if (endlessContinueReady) continueEndless()
                p in Ui.endlessAgain -> {
                    click()
                    if (endless?.isDaily == true) startDaily() else startEndless()
                }
                p in Ui.endlessTitle -> exitEndlessToTitle()
                p in shareHit -> share()
            }
        }
    }

    private fun tapSelect(p: Pair<Float, Float>) {
        val n = Worlds.all.size
        val pages = pages()
        when {
            p in Ui.back -> go(Screen.TITLE)
            p in Ui.selectAlbum -> go(Screen.ALBUM)
            p in Ui.pagePrev -> page(-1)
            p in Ui.pageNext -> page(1)
            else -> {
                val tab = (0 until n).firstOrNull { p in Ui.worldTab(it, n) }
                if (tab != null) {
                    val w = Worlds.all[tab]
                    if (worldOpen(w)) { if (w !== selWorld) { selectWorld(w); click() } }
                    else { audio.play(Sound.BONK); pulse(Haptic.REJECT); shake = maxOf(shake, 0.2f) }
                    return
                }
                val dot = (0 until pages).firstOrNull { p in Ui.pageDot(it, pages) }
                if (dot != null) { page(dot - selPage); return }
                val i = (0 until Ui.PAGE).firstOrNull { p in Ui.levelTile(it) }?.let { selLevel(it) } ?: -1
                if (i >= 0) {
                    if (i < progress.unlocked) { click(); startLevel(i) }
                    else { audio.play(Sound.BONK); pulse(Haptic.REJECT); shake = maxOf(shake, 0.2f) }
                }
            }
        }
    }

    private fun openSettings() {
        settingsFrom = screen
        go(Screen.SETTINGS)
    }

    fun setOption(row: Int, i: Int) {
        when (row) {
            0 -> progress.stickScheme = i == 1
            1 -> progress.buttonSize = i
            2 -> { progress.haptics = i == 0; if (i == 0) pulse(Haptic.TAP) }
            3 -> progress.sound = i == 0
            4 -> progress.music = i == 0
            5 -> progress.leftHanded = i == 0
            6 -> progress.tiltSensor = i == 0
        }
    }

    /** Which option of settings [row] is active. */
    fun optionOf(row: Int) = when (row) {
        0 -> if (progress.stickScheme) 1 else 0
        1 -> progress.buttonSize
        2 -> if (progress.haptics) 0 else 1
        3 -> if (progress.sound) 0 else 1
        4 -> if (progress.music) 0 else 1
        5 -> if (progress.leftHanded) 0 else 1
        else -> if (progress.tiltSensor) 0 else 1
    }

    private fun click() { audio.play(Sound.CLICK); pulse(Haptic.TAP) }

    private fun albumTo(page: Int) {
        val p = page.coerceIn(0, albumPages() - 1)
        if (p != albumPage) { albumPage = p; selectedAlbum = -1; click() }
    }

    private fun go(s: Screen) {
        click()
        if (s == Screen.ALBUM) { selectedAlbum = -1; albumPage = 0; tickets.shown = false }
        if (s == Screen.TITLE || s == Screen.SELECT) setMood(Mood.GRIN, 0f)
        if (s != Screen.TITLE) titleLockAge = 99f
        if (s == Screen.PAUSE && screen == Screen.PLAY) pausedAt = time
        screen = s
    }

    /** Android back button. Returns false when the app should close. */
    fun back(): Boolean {
        if (adShowing && (screen == Screen.ENDLESS_OVER || screen == Screen.PAUSE)) return true
        when (screen) {
            Screen.TITLE -> return false
            Screen.SELECT, Screen.END -> go(Screen.TITLE)
            Screen.ALBUM -> if (selectedAlbum >= 0) { selectedAlbum = -1; click() } else if (tickets.shown) toggleTickets() else go(Screen.TITLE)
            Screen.PLAY -> if (world?.state != WorldState.WON && world?.fake == null) go(Screen.PAUSE)
            Screen.SETTINGS -> go(settingsFrom)
            Screen.INTRO -> finishIntro()
            Screen.WORLD_INTRO -> openSelect(if (worldInfo.size > 0) worldInfo.firstLevel else progress.unlocked - 1)
            Screen.ACT_INTRO -> openSelect(actLevel)
            Screen.PAUSE -> if (mode == GameMode.ENDLESS) exitEndlessToTitle() else openSelect(levelIndex)
            // after a world's last level, back shows the world just opened
            Screen.CLEAR -> openSelect(levelIndex + 1)
            Screen.ENDLESS_OVER -> exitEndlessToTitle()
        }
        return true
    }

    /** App went to background. */
    fun pause() {
        if (screen == Screen.PLAY && world?.state != WorldState.WON) { screen = Screen.PAUSE; pausedAt = time }
        input.left = false; input.right = false; input.jump = false; input.jumpPressed = false; input.shake = false
    }

    companion object {
        const val CARD_LIFE = 2.2f
        const val SHARE_COOLDOWN = 1.5f
        /** Seconds the card takes to glide to another slot when a later trap goes off under it. */
        const val CARD_GLIDE = 0.3f
        /** Most chunks a crumbling floor ([Event.Crumble]) throws, however big it is. */
        const val DEBRIS_MAX = 48
        /** Most sparks a mid-run tile reveal ([Event.Reveal]) emits. */
        const val REVEAL_MAX = 24
        /** Brief impact freeze on death before chunks disperse (keeps [RESPAWN] unchanged). */
        const val DEATH_HITSTOP = 0.045f
        private val PAL_W1 = intArrayOf(0xFFFFD98A.toInt(), 0xFFE6A548.toInt(), 0xFFB8702E.toInt(), 0xFFEADCCB.toInt())
        private val PAL_W2 = intArrayOf(0xFFBCCAE2.toInt(), 0xFF6B7A94.toInt(), 0xFF333F57.toInt(), 0xFFC8D6E8.toInt())
        private val PAL_W3 = intArrayOf(0xFFE0A84A.toInt(), 0xFF4A5368.toInt(), 0xFF20242F.toInt(), 0xFF9AB4AC.toInt())
        private val PAL_W3_BIOS = intArrayOf(0xFFCCD6E4.toInt(), 0xFF46516C.toInt(), 0xFF1D212E.toInt(), 0xFFA4B6D0.toInt())
        private val PAL_W4 = intArrayOf(0xFFFFF4EE.toInt(), 0xFFD8C6C0.toInt(), 0xFF683644.toInt(), 0xFFE8D0D4.toInt())
        private val PAL_W4_ZERO = intArrayOf(0xFFFFFAE6.toInt(), 0xFFE6D6A8.toInt(), 0xFF6B5330.toInt(), 0xFFF2E6C4.toInt())
        /** Base life of a devil quip; [say] adds reading time, so it hangs about two seconds. */
        const val QUIP_LIFE = 0.4f
        /** Length of the CRT glitch when Mephi plays a card. */
        const val GLITCH_TIME = 0.2f
        /** Seconds between touching the door and the clear screen, for the win animation. */
        const val WIN_DELAY = 0.8f
        /** Seconds until a bluff card flips over and shows BLUFF. */
        const val BLUFF_FLIP = 0.9f
        /** Mephi when a bluff didn't work. */
        val BLUFF_LINES = listOf(
            T("Pff. Lucky.", "Pff. Glück gehabt."),
            T("I was bluffing. Obviously.", "War natürlich ein Bluff."),
            T("Poker face: offline.", "Pokerface: offline."),
        )
        /** Seconds a new rematch round stays frozen under its banner. */
        const val REMATCH_FREEZE = 0.8f
        /** Seconds from a death to the next attempt. */
        const val RESPAWN = 0.7f
        /** Deaths in one round before Mephi gives its [Level.hint], on the next respawn. */
        const val HINT_DEATHS = 2
        /** Letters per second the speech bubble types. */
        const val BUBBLE_CPS = 30f
        /** Seconds a fully typed hint stays safe from other lines, to be read. */
        const val HINT_READ = 1.5f
        /** Seconds before a tap anywhere leaves the clear screen. */
        const val CLEAR_ANYWHERE = 0.5f
        /** Longest run time shown, in hundredths: 99:59.99. */
        const val MAX_TIME = 599_999

        val TAUNTS = listOf(
            T("Segmentation fault. Yours.", "Segmentation Fault. Deiner."),
            T("Have you tried turning it off and on again? Oh, you just did.", "Schon mal neu gestartet? Ach, machst du ja gerade."),
            T("Death number %d. Logged.", "Tod Nummer %d. Steht im Log."),
            T("Error 404: survival not found.", "Fehler 404: Überleben nicht gefunden."),
            T("That's not a bug. That's a feature.", "Das ist kein Bug. Das ist ein Feature."),
            T("Ticket closed. Reason: user error.", "Ticket geschlossen. Grund: Benutzerfehler."),
            T("Uptime: 3 seconds. Impressive.", "Laufzeit: 3 Sekunden. Beeindruckend."),
            T("Undo? Only when I press it.", "Rückgängig? Nur wenn ich drücke."),
            T("Permission denied.", "Zugriff verweigert."),
            T("Did you save? Oh. Right.", "Hast du gespeichert? Ach nein."),
        )
        /** Mephi when a rare card goes into the album for the first time; %s is the card. */
        val RARE_LINES = listOf(
            T("%s! Rare. Frame it.", "%s! Selten. Rahm sie ein."),
            T("Rare card: %s. Lucky you. Not.", "Seltene Karte: %s. Glückwunsch. Nicht."),
        )
        /** The same for a legendary card. [Card.BLUFF] has its own moment ([BLUFF_LINES]) and none of these. */
        val LEGENDARY_LINES = listOf(
            T("%s. Legendary. Feel honored.", "%s. Legendär. Fühl dich geehrt."),
            T("Legendary pull: %s. Mint, unlike you.", "Legendär: %s. Druckfrisch, anders als du."),
        )
        /** Mephi stunned when the player clears a campaign level with 0 deaths. */
        val FLAWLESS_WIN_LINES = listOf(
            T("Zero deaths? Check the hitboxes.", "Null Tode? Prüf mal die Hitboxen."),
            T("Flawless? Definitely a glitch.", "Fehlerlos? Sicher ein Glitch."),
            T("Not even one? I'm filing a bug.", "Kein einziger? Ich meld einen Bug."),
            T("Clean run. Don't let it go to your cube.", "Sauberer Lauf. Bild dir bloß nichts ein."),
        )
        val ENDLESS_LAST_LIFE = listOf(
            T("Last life. No pressure. Actually, plenty.", "Letztes Leben. Kein Druck. Naja, schon."),
            T("One heart left. My favorite part.", "Noch ein Herz. Mein Lieblingsteil."),
            T("Down to one life. Make it dramatic.", "Runter auf ein Leben. Mach's spannend."),
        )
        val WIN_LINES = listOf(
            T("Access granted. Ugh.", "Zugriff gewährt. Widerwillig."),
            T("Who gave you the password?!", "Wer hat dir das Passwort gegeben?!"),
            T("A security hole. I'll patch that.", "Eine Sicherheitslücke. Die patche ich noch."),
            T("Must be a caching issue.", "Muss ein Cache-Problem sein."),
            T("Wait for the next level. I'm deploying a patch.", "Na warte. Ich spiele gleich ein Update ein."),
        )
    }
}
