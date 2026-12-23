package com.robinrehbein.beveldevil.render

import android.graphics.Bitmap
import android.graphics.Canvas
import org.robolectric.RuntimeEnvironment
import com.robinrehbein.beveldevil.game.Achievement
import com.robinrehbein.beveldevil.game.Audio
import com.robinrehbein.beveldevil.game.Action
import com.robinrehbein.beveldevil.game.AdRules
import com.robinrehbein.beveldevil.game.Monetization
import com.robinrehbein.beveldevil.game.Card
import com.robinrehbein.beveldevil.game.Demo
import com.robinrehbein.beveldevil.game.EndlessMutator
import com.robinrehbein.beveldevil.game.EndlessRun
import com.robinrehbein.beveldevil.game.Bot
import com.robinrehbein.beveldevil.game.Game
import com.robinrehbein.beveldevil.game.HardwareDemos
import com.robinrehbein.beveldevil.game.Intro
import com.robinrehbein.beveldevil.game.Lang
import com.robinrehbein.beveldevil.game.NetDemos
import com.robinrehbein.beveldevil.game.Level
import com.robinrehbein.beveldevil.game.PauseTrick
import com.robinrehbein.beveldevil.game.T
import com.robinrehbein.beveldevil.game.Trigger
import com.robinrehbein.beveldevil.game.TwistDemos
import com.robinrehbein.beveldevil.game.Twists
import com.robinrehbein.beveldevil.game.trap
import com.robinrehbein.beveldevil.game.Progress
import com.robinrehbein.beveldevil.game.Levels
import com.robinrehbein.beveldevil.game.Round
import com.robinrehbein.beveldevil.game.RoomDemos
import com.robinrehbein.beveldevil.game.Screen
import com.robinrehbein.beveldevil.game.Sound
import com.robinrehbein.beveldevil.game.Ui
import com.robinrehbein.beveldevil.game.WorldState
import com.robinrehbein.beveldevil.game.Worlds
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

class MemoryProgress : Progress {
    override var unlocked = 7
    override var sound = true
    override var stickScheme = false
    override var buttonSize = 1
    override var haptics = true
    override var leftHanded = false
    override var introSeen = true
    override var tiltSensor = true
    override var totalDeaths = 57
    private val best = mutableMapOf(0 to 3, 1 to 7, 2 to 12, 3 to 5, 4 to 21, 5 to 9)
    private val found = mutableSetOf(Card.COLLAPSE, Card.SPIKE_SEED, Card.SHY_DOOR, Card.HEADBUTT, Card.UPSIDE_DOWN, Card.TWISTED)
    private val deaths = mutableMapOf<Card, Int>(Card.COLLAPSE to 12, Card.SPIKE_SEED to 8, Card.SHY_DOOR to 3)
    override fun bestDeaths(level: Int) = best[level]
    override fun saveBest(level: Int, deaths: Int) { best[level] = deaths }
    override fun cardFound(card: Card) = card in found
    override fun findCard(card: Card) { found += card }
    override fun cardDeaths(card: Card) = deaths[card] ?: 0
    override fun addCardDeath(card: Card) { deaths[card] = cardDeaths(card) + 1 }
}

/** A save that keeps the Daily records, for the day-streak screens. */
class DailyProgress(private val base: MemoryProgress = MemoryProgress()) : Progress by base {
    override var unlocked = Levels.all.size
    override var endlessBestStreak = 0
    override var dailyBestDate = ""
    override var dailyBestStreak = 0
    override var dayStreak = 0
    override var dayStreakLast = ""
    override fun bestDeaths(level: Int): Int? = base.bestDeaths(level) ?: 0
}

/** Renders real screens to PNGs in app/build/screenshots, for eyeballing the look without a device. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class ScreenshotTest {
    private val silent = object : Audio { override fun play(sound: Sound) {} }

    private class Size(val tag: String, val w: Int, val h: Int, val dp: Float, val cutL: Int = 0)
    private val sizes = listOf(
        Size("20x9", 2400, 1080, 2.75f),
        Size("16x9", 1920, 1080, 2.75f),
        Size("4x3", 2048, 1536, 2f),
        Size("19.5x9", 2340, 1080, 2.625f),
        Size("20x9-720p", 1600, 720, 2f),
    )

    private fun shoot(name: String, game: Game, only: List<Size> = sizes, ctl: ControlLayout.() -> Unit = {}) {
        for (s in only) shootAt(if (s === sizes[0]) name else "$name-${s.tag}", game, s, ctl)
    }

    private fun shootAt(name: String, game: Game, s: Size, ctl: ControlLayout.() -> Unit = {}) {
        val r = Renderer(RuntimeEnvironment.getApplication())
        val layout = Layout().apply { controls.ctl(); update(s.w, s.h, s.dp, cutL = s.cutL); controls.ctl() }
        val bmp = Bitmap.createBitmap(s.w, s.h, Bitmap.Config.ARGB_8888)
        r.draw(Canvas(bmp), game, layout)
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Plays the game frame by frame through one renderer, so transitions see the frames before them. */
    private class Film(val game: Game, val s: Size) {
        val r = Renderer(RuntimeEnvironment.getApplication())
        val layout = Layout().apply { update(s.w, s.h, s.dp) }
        val bmp: Bitmap = Bitmap.createBitmap(s.w, s.h, Bitmap.Config.ARGB_8888)
        fun frame() = r.draw(Canvas(bmp), game, layout)
        /** Advances [seconds] at 120 Hz, rendering at 60 fps, or until [until] holds. */
        fun play(seconds: Float, until: () -> Boolean = { false }) {
            var t = 0f
            var n = 0
            while (t < seconds && !until()) {
                game.update(1f / 120f)
                if (n++ % 2 == 0) frame()
                t += 1f / 120f
            }
        }
        fun save(name: String) {
            frame()
            val dir = File("build/screenshots").apply { mkdirs() }
            File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test
    fun animations() {
        Lang.german = true
        val big = sizes[0]
        // spawn pop-in and landing dust
        Film(Game(MemoryProgress(), silent), big).apply {
            game.startLevel(0)
            play(0.14f); save("16-spawn-pop")
            game.input.right = true
            play(0.5f)
            game.input.jumpPressed = true; game.input.jump = true
            play(0.1f)
            game.input.jump = false
            play(2f) { game.world!!.player.grounded }
            play(0.06f); save("17-land-dust")
        }
        // death shatter, then the iris wipe into the next attempt
        Film(Game(MemoryProgress(), silent), big).apply {
            game.startLevel(1)
            game.input.right = true
            play(5f) { game.world!!.state == WorldState.DEAD }
            play(0.1f); save("18-death-shatter")
            val dead = game.world
            play(2f) { game.world !== dead }
            play(0.22f); save("19-restart-iris")
        }
        // sucked into the door with a light burst
        Film(Game(MemoryProgress(), silent), big).apply {
            game.startLevel(0)
            game.input.right = true
            play(1.75f); game.input.jumpPressed = true; game.input.jump = true
            play(3f) { game.world!!.state == WorldState.WON }
            play(0.2f); save("20-win-suck")
            play(0.2f); save("21-win-burst")
        }
        // screen change: dither wipe from the title to the level select
        Film(Game(MemoryProgress(), silent), big).apply {
            play(0.5f)
            game.tap(Ui.titlePlay.x + 2f, Ui.titlePlay.y + 2f)
            play(0.16f); save("22-wipe")
        }
    }

    /** V2: the rematch banner, a trap card fading to a ghost, a pit death on the edge and the new album cards. */
    @Test
    fun v2() {
        Lang.german = true
        val big = sizes[0]
        val room = Level(
            name = T("Rematch", "Revanche"),
            intro = T("Short one.", "Kurzer Weg."),
            traps = listOf(trap(Trigger.PastX(4f), Action.Play(Card.UNDO))),
            rematch = listOf(Round(T("Again. Same table.", "Revanche. Gleicher Tisch."), traps = listOf(trap(Trigger.PastX(4f), Action.Play(Card.STALKER))))),
        ) { border(); floor(); fill(12..14, 15..17, 'a'); put(2, 14, 'P'); put(8, 14, 'D') }
        Film(Game(MemoryProgress(), silent), big).apply {
            game.sandbox = room; game.startLevel(0)
            game.input.right = true
            play(0.45f); save("60-v2-card-fly")
            play(0.7f); save("61-v2-card-ghost")
            play(3f) { game.round == 1 }
            game.input.right = false
            play(0.3f); save("62-v2-rematch-banner")
        }
        val pit = Level(T("Pit", "Grube"), T("Mind the gap.", "Vorsicht, Lücke."),
            traps = listOf(trap(Trigger.PastX(9f), Action.Fall('a')))) {
            border(); floor(); fill(10..13, 15..17, 'a'); put(2, 14, 'P'); put(28, 14, 'D')
        }
        Film(Game(MemoryProgress(), silent), big).apply {
            game.sandbox = pit; game.startLevel(0)
            game.input.right = true
            play(5f) { game.world!!.state == WorldState.DEAD }
            game.input.right = false
            play(0.08f); save("63-v2-pit-death")
        }
        val bluff = Level(T("Bluff", "Bluff"), T("Watch the floor.", "Achte auf den Boden."),
            traps = listOf(trap(Trigger.PastX(6f), Action.Bluff(Card.COLLAPSE)))) {
            border(); floor(); put(2, 14, 'P'); put(28, 14, 'D')
        }
        Film(Game(MemoryProgress(), silent), big).apply {
            game.sandbox = bluff; game.startLevel(0)
            game.input.right = true
            play(3f) { game.card != null }
            game.input.right = false
            play(0.55f); save("66-v2-bluff-tell")
            play(0.6f); save("67-v2-bluff-flipped")
        }
        // a two-digit level in its rematch round: the plaque fits "2-14" and the "#2" sticker
        val i = Levels.all.indexOfFirst { it.name.en == "127.0.0.1" }
        val resumed = object : Progress by MemoryProgress() { override fun checkpoint(level: Int) = 1 to 3 }
        Film(Game(resumed, silent), big).apply {
            game.startLevel(i)
            play(2f); save("6a-v2-round-plaque")
        }
        val all = MemoryProgress().apply { Card.entries.forEach { findCard(it) } }
        val g = Game(all, silent)
        run(g, 0.5f)
        g.tap(Ui.titleAlbum.x + 2f, Ui.titleAlbum.y + 2f); run(g, 0.6f)
        g.tap(Ui.pageNext.x + 2f, Ui.pageNext.y + 2f); run(g, 0.4f)
        check(g.screen == Screen.ALBUM)
        shoot("64-v2-album-p2", g, sizes.take(1))
        val undo = Card.entries.indexOf(Card.UNDO)
        Ui.albumCard(undo).let { g.tap(it.x + 2f, it.y + 2f) }; run(g, 0.4f)
        shoot("65-v2-card-undo", g, sizes.take(1))
        g.tap(4f, 4f); run(g, 0.3f)
        Ui.albumCard(Card.entries.indexOf(Card.BLUFF)).let { g.tap(it.x + 2f, it.y + 2f) }; run(g, 0.4f)
        shoot("68-v2-card-bluff", g, sizes.take(1))
        // the longest "what it does" line, on every aspect, to catch the panel overflowing
        g.tap(4f, 4f); run(g, 0.3f)
        g.tap(Ui.pagePrev.x + 2f, Ui.pagePrev.y + 2f); run(g, 0.4f)
        val longest = Card.entries.indices.filter { it < Ui.ALBUM_PAGE }.maxBy { Card.entries[it].how.de.length }
        Ui.albumCard(longest).let { g.tap(it.x + 2f, it.y + 2f) }; run(g, 0.4f)
        shoot("69-v2-card-longest-how", g)
    }

    private fun run(game: Game, seconds: Float, right: Boolean = false, jumpAt: Float = -1f) {
        var t = 0f
        game.input.right = right
        while (t < seconds) {
            if (jumpAt in t..(t + 1f / 120f)) { game.input.jumpPressed = true; game.input.jump = true }
            game.update(1f / 120f)
            t += 1f / 120f
        }
    }

    @Test
    fun screens() {
        Lang.german = true
        val prog = MemoryProgress()
        val g = Game(prog, silent)
        run(g, 1.3f); shoot("01-title", g)
        g.tap(Ui.titlePlay.x + 2f, Ui.titlePlay.y + 2f); run(g, 0.5f); shoot("02-select", g)
        g.startLevel(0); run(g, 0.8f); shoot("03-level1-intro", g)
        run(g, 1.6f, right = true); shoot("04-level1-trap", g)
        run(g, 0.45f, right = true); shoot("05-level1-dead", g)
        g.startLevel(2); run(g, 3.0f, right = true); shoot("06-level3-door", g)
        g.startLevel(7); run(g, 2.0f, right = true); shoot("07-level5-flip", g)
        g.startLevel(5); run(g, 1.7f, right = true); shoot("08-level7-saw", g)
        g.startLevel(10); run(g, 1.3f, right = true); shoot("09-level11-crumble", g)
        g.startLevel(0); run(g, 2.0f, right = true, jumpAt = 1.75f); run(g, 2.5f, right = true); shoot("10-clear", g)
        g.back(); g.back(); g.tap(Ui.titleAlbum.x + 2f, Ui.titleAlbum.y + 2f); run(g, 0.3f); shoot("11-album", g)
        g.tap(Ui.albumCard(0).x + 2f, Ui.albumCard(0).y + 2f); run(g, 0.1f); shoot("12-album-card", g)
        g.tap(128f, 77f); run(g, 0.1f)
        Card.entries.drop(12).forEach { prog.findCard(it) }
        g.tap(Ui.pageNext.x + 2f, Ui.pageNext.y + 2f); run(g, 0.3f); shoot("12b-album-page2", g)
        g.tap(Ui.albumCard(12).x + 2f, Ui.albumCard(12).y + 2f); run(g, 0.1f); shoot("12c-album-page2-card", g)
        g.tap(128f, 77f); run(g, 0.1f)
        g.tap(Ui.pagePrev.x + 2f, Ui.pagePrev.y + 2f); run(g, 0.1f)
        val phone = Game(MemoryProgress(), silent); phone.startLevel(3); run(phone, 1.2f, right = true)
        shoot("13-level4", phone)
        shootAt("14-level4-cutout", phone, Size("cutout", 2400, 1080, 2.75f, cutL = 110))
        g.back(); g.startLevel(1); run(g, 1.0f, right = true); g.pause(); shoot("15-pause", g)
    }

    @Test
    fun pauseMenuGerman() {
        Lang.german = true
        val g = Game(MemoryProgress(), silent); g.startLevel(1); run(g, 0.5f); g.pause()
        shoot("15-pause-de", g)
    }

    /** The clear screen's time line in both languages on every aspect: a first time, a slower run, a record, a long one, none. */
    @Test
    fun clearTimes() {
        for (de in listOf(true, false)) {
            Lang.german = de
            fun shootClear(name: String, best: Int?, only: List<Size> = sizes, level: Int = 0, idle: Float = 0f, restarts: Int = 0) {
                val prog = object : Progress by MemoryProgress() { override fun bestTime(level: Int) = best }
                val g = Game(prog, silent); g.startLevel(level)
                repeat(restarts) { run(g, 0.1f); g.pause(); g.tap(Ui.pauseRestart.x + 1f, Ui.pauseRestart.y + 1f) }
                run(g, 0.5f + idle)
                val w = g.world!!; val d = w.door.box
                w.player.box.x = d.x + d.w / 2 - w.player.box.w / 2; w.player.box.y = d.y + d.h - w.player.box.h
                while (g.screen == Screen.PLAY) g.update(1f / 120f)
                run(g, 0.6f)
                shoot("$name-${if (de) "de" else "en"}", g, only)
            }
            shootClear("230-clear-time-first", null, sizes.take(1), restarts = 4)
            shootClear("231-clear-time-slower", 4870, idle = 4.9f)
            shootClear("232-clear-time-record", 6120, idle = 4.9f)
            shootClear("233-clear-time-long-record", 5_000_000, sizes.take(1), idle = 760f, restarts = 12)
        }
        Lang.german = true
    }

    /** Mephi's time on the clear screen (beaten, missed, a tie, beaten with a record), the level select and the final card, in both languages on every aspect. */
    @Test
    fun mephiTimes() {
        for (de in listOf(true, false)) {
            Lang.german = de
            val lang = if (de) "de" else "en"
            fun doorAt(g: Game, seconds: Float) {
                while (g.world!!.time < seconds - 1.5f / 120f) g.update(1f / 120f)
                val w = g.world!!; val d = w.door.box
                w.player.box.x = d.x + d.w / 2 - w.player.box.w / 2; w.player.box.y = d.y + d.h - w.player.box.h
                while (g.screen == Screen.PLAY) g.update(1f / 120f)
            }
            fun shootClear(name: String, best: Int?, seconds: Float, first: Boolean = false, toast: Boolean = false) {
                val prog = object : Progress by MemoryProgress() {
                    override fun bestTime(level: Int) = best
                    override fun bestDeaths(level: Int) = if (first) null else 3
                }
                val g = Game(prog, silent); g.startLevel(0); doorAt(g, seconds)
                run(g, 0.6f)
                if (toast) { g.tickets.close(Achievement.WORLD_4); run(g, 0.9f); check(g.tickets.toast != null) }
                shoot("$name-$lang", g, sizes.take(3))
            }
            shootClear("240-mephi-clear-first", null, 3.6f, first = true)
            shootClear("241-mephi-clear-beaten", 3500, 3.62f)
            shootClear("242-mephi-clear-missed", 4870, 5.42f)
            shootClear("243-mephi-clear-tie", 3800, 4f)
            shootClear("244-mephi-clear-record-toast", 6120, 3.42f, toast = true)
            shootClear("245-mephi-clear-long", 5000, 760f)

            // the marks next to flawless sparkles, best deaths, a skip, a new level and locked ones
            val marks = object : Progress by MemoryProgress() {
                override var unlocked = 15
                override fun bestDeaths(level: Int) = if (level == 5 || level >= 14) null else if (level % 3 == 0) 0 else level * 9
                override fun bestTime(level: Int) = if (bestDeaths(level) == null) null else if (level % 4 < 2) 2000 else 60_000
                override fun skipped(level: Int) = level == 5
            }
            val select = Game(marks, silent); run(select, 0.5f)
            select.tap(Ui.titlePlay.x + 2f, Ui.titlePlay.y + 2f); run(select, 0.6f)
            shoot("246-mephi-select-$lang", select, sizes.take(3))

            fun shootEnd(name: String, best: Int?, seconds: Float) {
                val prog = object : Progress by MemoryProgress() { override var unlocked = 192; override fun bestTime(level: Int) = best }
                val g = Game(prog, silent); g.startLevel(191)
                var guard = 0
                while (g.screen != Screen.END && guard++ < 200_000) {
                    val w = g.world!!; val d = w.door.box
                    check(w.state != WorldState.DEAD)
                    // the first room at once, the second when the time is up
                    if (w.state == WorldState.PLAYING && !w.panning && !w.door.moving && (w.cracks.isEmpty() || w.time >= seconds)) {
                        w.player.box.x = d.x + d.w / 2 - w.player.box.w / 2; w.player.box.y = d.y + d.h - w.player.box.h
                    }
                    g.update(1f / 120f)
                }
                run(g, Intro.endDuration + 0.2f)
                shoot("$name-$lang", g, sizes.take(3))
            }
            shootEnd("247-mephi-end-beaten", 21_400, 15.4f)
            shootEnd("248-mephi-end-missed", null, 23.4f)
        }
        Lang.german = true
    }

    /** The pause menu's line of times: missed, beaten, no time yet, an unbeaten level; with and without the skip offer, and while the buttons swap. */
    @Test
    fun mephiPause() {
        val noAds = object : Monetization { override val adsRemoved = true }
        for (de in listOf(true, false)) {
            Lang.german = de
            val lang = if (de) "de" else "en"
            fun shootPause(name: String, best: Int?, skip: Boolean = false, known: Boolean = true, swapAfter: Float = -1f, level: Int = 0) {
                val prog = object : Progress by MemoryProgress() {
                    override fun bestTime(level: Int) = best
                    override fun bestDeaths(level: Int) = if (known) 3 else null
                }
                val g = Game(prog, silent, noAds); g.startLevel(level); run(g, 0.3f)
                if (skip) repeat(AdRules.SKIP_AFTER_DEATHS) { g.pause(); g.tap(Ui.pauseRestart.x + 1f, Ui.pauseRestart.y + 1f); run(g, 0.1f) }
                if (swapAfter >= 0f) com.robinrehbein.beveldevil.game.World::class.java.getDeclaredField("pauseTrick").apply { isAccessible = true }.set(g.world, PauseTrick.SWAP)
                g.pause(); run(g, if (swapAfter >= 0f) swapAfter else 0.6f)
                check(g.skipOffered == skip && g.pauseSwapped == (swapAfter >= 0f))
                shoot("$name-$lang", g, sizes.take(3))
            }
            shootPause("250-mephi-pause-missed", 4870)
            shootPause("251-mephi-pause-beaten-skip", 3500, skip = true)
            shootPause("252-mephi-pause-no-time-skip", null, skip = true)
            shootPause("253-mephi-pause-unbeaten", null, known = false)
            shootPause("254-mephi-pause-swapping", 725_430, swapAfter = 0.4f, level = 31)
        }
        Lang.german = true
    }

    /** A skip after the deaths: SKIPPED instead of CLEARED, no BEST from a skip, and the tile says so in the select. */
    @Test
    fun skippedClear() {
        val noAds = object : Monetization { override val adsRemoved = true }
        for (de in listOf(true, false)) {
            Lang.german = de
            val skips = mutableSetOf<Int>()
            val prog = object : Progress by MemoryProgress() {
                override fun skipped(level: Int) = level in skips
                override fun saveSkipped(level: Int) { skips += level }
            }
            val g = Game(prog, silent, noAds)
            g.startLevel(6); run(g, 0.5f)
            repeat(AdRules.SKIP_AFTER_DEATHS) { g.pause(); g.tap(Ui.pauseRestart.x + 1f, Ui.pauseRestart.y + 1f); run(g, 0.1f) }
            g.pause(); g.tap(Ui.pauseSkip.x + 1f, Ui.pauseSkip.y + 1f); run(g, 0.6f)
            shoot(if (de) "16-clear-skipped-de" else "16-clear-skipped-en", g, sizes.take(1))
            if (de) { g.back(); run(g, 0.6f); shoot("16b-select-skipped-de", g, sizes.take(1)) }
        }
        Lang.german = true
    }

    @Test
    fun levelSelect() {
        Lang.german = true
        val two = sizes.take(2)
        fun cleared(n: Int) = MemoryProgress().apply { unlocked = n + 1; for (i in 0 until n) saveBest(i, (i * 7) % 23) }
        fun open(p: Progress) = Game(p, silent).also { run(it, 0.5f); it.tap(Ui.titlePlay.x + 2f, Ui.titlePlay.y + 2f); run(it, 0.6f) }
        shoot("50-select-w1-p1", open(MemoryProgress()), two)
        shoot("51-select-w1-mid", open(cleared(30)), two)
        val w2 = open(cleared(48 + 20))
        shoot("52-select-w2", w2, two)
        w2.page(-1); run(w2, 0.6f)
        w2.tap(Ui.worldTab(0, Worlds.all.size).x + 2f, Ui.worldTab(0, Worlds.all.size).y + 2f); run(w2, 0.6f)
        shoot("53-select-w1-last", w2, two)
        Lang.german = false
        shoot("54-select-w1-last-en", w2, two.take(1))
        Lang.german = true
        w2.startLevel(48 + 16); run(w2, 1.2f)
        shoot("55-hud-w2", w2, sizes)
    }

    @Test
    fun story() {
        Lang.german = true
        val two = sizes.take(2)
        for (de in listOf(true, false)) {
            Lang.german = de
            val sfx = if (de) "" else "-en"
            val fresh = MemoryProgress().apply { introSeen = false }
            val g = Game(fresh, silent)
            for (page in 0 until 4) {
                // type it out fully, then show
                run(g, Intro.duration(page) + 0.1f)
                shoot("30-intro-${page + 1}$sfx", g, two)
                g.tap(100f, 100f)
            }
            run(g, 1.5f); shoot("34-world1$sfx", g, two)
        }
        Lang.german = true
        val g = Game(MemoryProgress(), silent)
        g.showWorldIntro(2); run(g, 2f); shoot("35-world2", g, two)
        g.showWorldIntro(3); run(g, 2f); shoot("36-world3", g, two)
        g.showWorldIntro(1); run(g, 0.25f); shoot("37-world1-typing", g, two)
        // mid-intro moments: terminal scrolling, the packet mid-flight
        val h = Game(MemoryProgress().apply { introSeen = false }, silent)
        run(h, 1.4f); shoot("38-terminal-mid", h, two)
        h.tap(100f, 100f); h.tap(100f, 100f); h.tap(100f, 100f); h.tap(100f, 100f); run(h, 1.6f); shoot("39-intro-packet-mid", h, two)
        // gameplay frame in the middle of a glitch
        for (s in two) {
            val f = Film(Game(MemoryProgress(), silent), s)
            f.game.startLevel(0)
            f.game.input.right = true
            f.play(5f) { f.game.card != null }
            f.play(0.07f); f.save("40-glitch-${s.tag}")
            f.play(0.1f); f.save("41-glitch-late-${s.tag}")
        }
    }

    /** The meta twists, each on its test-only demo level. */
    @Test
    fun twists() {
        Lang.german = true
        for (s in sizes.take(2)) {
            val tag = if (s === sizes[0]) "" else "-${s.tag}"
            fun film(level: Level) = Film(Game(MemoryProgress(), silent).apply { sandbox = level; startLevel(0) }, s)
            fun Film.w() = game.world!!
            film(TwistDemos.credits).apply {
                play(0.6f)
                game.input.right = true
                play(6f) { w().fake != null }
                game.input.right = false
                play(Twists.FAKE_DELAY + 2.4f); save("60-fake-credits-mid$tag")
                play(12f) { w().fake == null }
                play(0.05f); save("61-fake-nope$tag")
                play(1.2f); save("62-credits-platforms$tag")
            }
            film(TwistDemos.clear).apply {
                game.input.right = true
                play(6f) { w().fake != null }
                game.input.right = false
                play(Twists.FAKE_DELAY + 1.2f); save("63-fake-clear$tag")
            }
            film(TwistDemos.crack).apply {
                play(0.4f)
                game.input.right = true
                play(3f) { w().cracks.isNotEmpty() }
                game.input.right = false
                play(0.55f); save("64-frame-crack$tag")
                play(0.62f); save("65-frame-falling$tag")
                play(1f); save("66-frame-landed$tag")
            }
            film(TwistDemos.ghost).apply {
                play(0.5f)
                game.input.right = true
                play(6f) { w().state == WorldState.DEAD }
                game.input.right = false
                val dead = w()
                play(3f) { game.world !== dead }
                play(0.4f)
                // run ahead and stop short of the spikes; the ghost comes after you
                game.input.right = true
                play(1.1f)
                game.input.right = false
                play(0.8f); save("67-ghost$tag")
            }
            film(TwistDemos.pause).apply {
                play(0.6f)
                game.tap(Ui.hudPause.x + 1f, Ui.hudPause.y + 1f)
                play(0.3f); save("68-pause-dodge$tag")
            }
            film(Level(T("Sharp Break", "Spitze Pause"), T("Relax.", "Entspann dich."), traps = listOf(trap(Trigger.After(0.2f), Action.PauseTrap(PauseTrick.SPIKE), Action.Say(T("Go on, take a break.", "Mach ruhig Pause."))))) {
                border(); floor(); put(2, 14, 'P'); put(29, 14, 'D')
            }).apply { play(1.5f); save("69-pause-spike$tag") }
            film(Level(T("Swap", "Tausch"), T("Need a break?", "Pause gefällig?"), traps = listOf(trap(Trigger.After(0f), Action.PauseTrap(PauseTrick.SWAP)))) {
                border(); floor(); put(2, 14, 'P'); put(29, 14, 'D')
            }).apply {
                play(0.8f); game.tap(Ui.hudPause.x + 1f, Ui.hudPause.y + 1f)
                play(0.38f); save("70-pause-swap-mid$tag")
                play(1f); save("71-pause-swapped$tag")
            }
            film(TwistDemos.flip).apply {
                game.input.right = true
                play(3f) { w().viewTurn() > 0f }
                game.input.right = false
                play(0.12f); save("72-flip-mid$tag")
                play(0.6f); save("73-flip-upside$tag")
            }
            film(Level(T("Vertical Hold", "Bildlauf"), T("Nice picture, right?", "Schönes Bild, oder?"), traps = listOf(trap(Trigger.PastX(5f), Action.Roll(1.4f)))) {
                border(); floor(); fill(12..14, 12..12); put(2, 14, 'P'); put(29, 14, 'D')
            }).apply {
                game.input.right = true
                play(3f) { w().viewRoll() > 0.3f }
                save("74-roll$tag")
            }
        }
    }

    @Test
    fun mechanics() {
        Lang.german = true
        val big = sizes[0]
        // blinking bridge: solid, flickering before it goes, gone (faint outline), about to return (bright)
        Film(Game(MemoryProgress(), silent), big).apply {
            game.startCustom(Demo.blink)
            val g = game.world!!.group('a')
            play(1.0f); save("60-blink-on")
            play(1f) { g.warn > 0.55f && g.warn < 0.8f }; save("61-blink-warn")
            play(1f) { !g.visible }; play(0.2f); save("62-blink-off")
            play(1f) { g.soon }; play(0.05f); save("63-blink-soon")
        }
        // saws on paths: a pendulum and one circling a block, with their tracks dotted in
        Film(Game(MemoryProgress(), silent), big).apply {
            game.startCustom(Demo.pathSaw)
            play(2.4f); save("64-path-saw")
        }
        // tilt HUD: the sensor version, then the button fallback with a latched tilt and a shake
        val both = Level(
            T("Spirit level", "Wasserwaage"), T("Tilt the world.", "Neig die Welt."),
            traps = listOf(trap(Trigger.Shaken, Action.Hide('b'))),
            start = listOf(Action.Tilt('a', left = 0f, right = 13f, speed = 6f)),
        ) {
            border(); floor(); put(2, 14, 'P'); put(29, 14, 'D')
            fill(8..23, 15..17, '.'); fill(8..10, 15..15, 'a'); fill(26..26, 1..14, 'b')
        }
        for (s in sizes.take(2)) Film(Game(MemoryProgress(), silent), s).apply {
            game.startCustom(both)
            game.input.right = true
            play(0.8f) { game.world!!.player.box.cx > 9f }
            game.input.right = false
            play(0.3f)
            game.input.tilt = 0.45f
            play(1.2f); save("65-tilt-sensor-${s.tag}")
            layout.controls.motionButtons = true
            layout.controls.tiltLatch = 1
            game.input.tilt = 1f
            play(0.6f)
            game.input.shake = true
            play(0.1f); save("66-tilt-buttons-${s.tag}")
        }
    }

    /** U18 "Who says the room ends here?": the door that isn't the end, the breach, the pan to room 2 and back. */
    @Test
    fun roomExtension() {
        Lang.german = true
        for (s in listOf(sizes[0], sizes[2])) {
            val tag = if (s === sizes[0]) "" else "-${s.tag}"
            Film(Game(MemoryProgress(), silent).apply { startCustom(RoomDemos.annex) }, s).apply {
                fun w() = game.world!!
                play(0.5f)
                game.input.right = true
                play(3f) { w().player.box.cx > 12.4f }
                game.input.jump = true; game.input.jumpPressed = true
                play(0.45f)
                game.input.jump = false
                play(4f) { w().cracks.isNotEmpty() }
                play(0.35f); save("120-rooms-door-cracks$tag")
                game.input.right = false
                play(2f) { !w().cracks[0].group.visible }
                play(0.12f); save("121-rooms-breach-crumbles$tag")
                play(2f) { !w().door.moving }
                play(0.3f); save("122-rooms-breach-open$tag")
                game.input.right = true
                play(2f) { w().panning }
                play(0.25f); save("123-rooms-mid-pan$tag")
                play(0.3f) { !w().panning }
                play(0.12f); save("124-rooms-room2$tag")
                game.input.right = false
                play(0.6f); save("125-rooms-room2-still$tag")
                game.input.left = true
                play(3f) { w().panning }
                play(0.2f); save("126-rooms-pan-back$tag")
                game.input.left = false
            }
        }
        val g = Game(MemoryProgress().apply { findCard(Card.ANNEX) }, silent)
        run(g, 0.5f)
        g.tap(Ui.titleAlbum.x + 2f, Ui.titleAlbum.y + 2f); run(g, 0.6f)
        g.tap(Ui.pageNext.x + 2f, Ui.pageNext.y + 2f); run(g, 0.4f)
        Ui.albumCard(Card.entries.indexOf(Card.ANNEX)).let { g.tap(it.x + 2f, it.y + 2f) }; run(g, 0.4f)
        shoot("127-card-annex", g, sizes.take(1))
    }

    /** World 2's network mechanics on their test-only demo levels. */
    @Test
    fun net() {
        Lang.german = true
        for (s in sizes.take(2)) {
            val tag = if (s === sizes[0]) "" else "-${s.tag}"
            fun film(level: Level) = Film(Game(MemoryProgress(), silent).apply { startCustom(level) }, s)
            fun Film.w() = game.world!!
            film(NetDemos.portal).apply {
                play(0.5f)
                game.input.right = true
                play(3f) { w().links[0].hopTime > 0f }
                play(0.05f); save("100-portal-hop$tag")
            }
            film(NetDemos.dns).apply {
                play(0.5f)
                game.input.right = true
                play(3f) { w().links[0].rerouteTime > 0f }
                game.input.right = false
                play(0.15f); save("101-portal-reroute$tag")
            }
            film(NetDemos.belt).apply {
                play(0.5f)
                game.input.right = true
                play(3f) { w().player.box.cx > 9f }
                game.input.right = false
                play(1.2f); save("102-belt$tag")
            }
            film(NetDemos.reorder).apply {
                play(0.5f)
                game.input.right = true
                play(3f) { w().player.box.cx > 10.5f }
                play(0.3f); save("103-belt-reversed$tag")
            }
            film(NetDemos.laser).apply {
                play(0.5f)
                play(3f) { w().beams[0].warn > 0.6f }
                save("104-laser-telegraph$tag")
                play(3f) { w().beams[0].lit }
                play(0.1f); save("105-laser-on$tag")
            }
            film(NetDemos.firewall).apply {
                play(0.5f)
                play(3f) { w().beams[1].lit }
                play(0.1f); save("106-firewall$tag")
            }
        }
    }

    /** World 3's hardware mechanics on their test-only demo levels, in the game (hell look until World 3 has its theme). */
    @Test
    fun hardware() {
        Lang.german = true
        val s = sizes[0]
        fun film(level: Level) = Film(Game(MemoryProgress(), silent).apply { startCustom(level) }, s)
        fun Film.w() = game.world!!
        film(HardwareDemos.circuit).apply {
            play(0.4f); save("150-circuit-dead")
            game.input.right = true
            play(3f) { w().player.box.cx > 12f }
            game.input.right = false
            play(0.1f); save("151-circuit-powered")
        }
        film(HardwareDemos.heat).apply {
            game.input.right = true
            play(3f) { w().heaters['h']!!.heat > 0.8f }
            save("152-heat")
        }
        film(HardwareDemos.fan).apply {
            game.input.right = true
            play(3f) { w().player.box.cx > 12.6f }
            game.input.right = false
            play(0.5f); save("153-updraft")
        }
    }

    /**
     * The same mechanics, playfield only and 4× enlarged, on a dark green and a dark blue board (stand-ins for the
     * real World 3 theme), to check that copper, heat, air and danger read on both.
     */
    @Test
    fun hardwareBoards() {
        val layout = Layout().apply { update(2400, 1080, 2.75f) }
        val boards = listOf("green" to Themes.PCB_GREEN, "blue" to Themes.PCB_BLUE)
        fun at(level: Level, script: Bot.() -> Unit) = Bot(level).apply(script).world
        val scenes = listOf(
            "circuit" to at(HardwareDemos.circuit) { rightTo(13f) },
            "clock" to at(HardwareDemos.clock) { waitFor { it.circuits['a']!!.warn > 0.6f } },
            "live" to at(HardwareDemos.live) { wait(0.5f) },
            "cut" to at(HardwareDemos.cut) { rightTo(11.7f).wait(0.08f) },
            "heat" to at(HardwareDemos.heat) { rightTo(13.5f) },
            "chip" to at(HardwareDemos.chip) { rightTo(15.5f).wait(0.12f) },
            "overclock" to at(HardwareDemos.overclock) { rightTo(17.5f) },
            "fan" to at(HardwareDemos.fan) { rightTo(12.6f).wait(0.5f) },
            "wind" to at(HardwareDemos.wind) { rightTo(8.6f).rightJump(0.2f) },
        )
        val dir = File("build/screenshots").apply { mkdirs() }
        for ((name, w) in scenes) for ((board, theme) in boards) {
            val px = Pixels(RuntimeEnvironment.getApplication())
            px.resize(layout.lw, layout.lh)
            WorldPainter(px).draw(w, w.time, 0f, emptyList(), layout, theme)
            val field = Bitmap.createBitmap(px.lo, layout.fx, layout.fy, PW, PH)
            val big = Bitmap.createScaledBitmap(field, PW * 4, PH * 4, false)
            File(dir, "155-hw-$name-$board.png").outputStream().use { big.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    /** World 2, levels 11-24 (the act 1 rebuilt rooms and the act 2 puzzle rooms): each room as first seen, and at the moment its main twist has hit. */
    @Test
    fun worldTwoPuzzleRooms() {
        val layout = Layout().apply { update(2400, 1080, 2.75f) }
        val w2 = com.robinrehbein.beveldevil.game.World2.levels
        fun at(n: Int, round: Int = 0, script: Bot.() -> Bot = { wait(0.5f) }) = Bot(w2[n - 1], round).script().world
        val rooms = com.robinrehbein.beveldevil.game.World2Rooms
        val scenes = listOf(
            "11" to at(11), "11-saw" to at(11) { rightTo(8f).wait(0.9f) }, "11-r2" to at(11, 1),
            "12" to at(12), "12-pages" to at(12) { rightTo(8f).wait(0.4f) },
            "13" to at(13), "13-flipped" to at(13) { rightTo(8.3f).landRight().wait(0.6f) },
            "14" to at(14), "14-r2" to at(14, 1),
            "15" to at(15), "15-bridge" to at(15) { leftTo(10.2f).leftTo(4.2f).wait(0.5f) },
            "16" to at(16), "16-cell" to at(16) { hopR(5.6f).right(0.85f).waitFor { it.swapped }.wait(0.3f) },
            "17" to at(17), "17-packet" to at(17) { rightJump(0.35f).landRight().rightJump(0.35f).landRight().rightUntil { it.group('c').mode == com.robinrehbein.beveldevil.game.GroupMode.FALL }.wait(0.15f) },
            "17-ride" to at(17) { rooms.l17(this); this },
            "18" to at(18), "18-scan" to at(18) { rooms.l18ToPad(this).wait(1.2f) }, "18-r2" to at(18, 1),
            "18-r2-lift" to at(18, 1) { rooms.l18r2ToPad(this).wait(0.5f) }, "18-r2-top" to at(18, 1) { rooms.l18r2ToPad(this).rightUntil { it.group('k').oy < -7.9f }.wait(0.1f) },
            "19" to at(19), "19-swapped" to at(19) { rooms.l19ToShelf(this).wait(0.2f) },
            "20" to at(20), "20-scanner" to at(20) { rooms.l20ToScanner(this).wait(0.5f) }, "20-r2" to at(20, 1),
            "20-r2-ledge" to at(20, 1) { rooms.l20r2Stairs(this).wait(0.3f) },
            "21" to at(21), "21-closet" to at(21) { rooms.l21ToCloset(this).wait(0.5f) }, "21-top" to at(21) { rooms.l21ToShelf(this).wait(1.2f) },
            "22" to at(22), "22-bouncer" to at(22) { rooms.l22ToLane(this).wait(1.2f) },
            "23" to at(23), "23-lift" to at(23) { rightUntil { it.player.box.cx > 11f }.hopR(15.8f).rightTo(27f).wait(0.7f) },
            "24" to at(24), "24-gap" to at(24) { rightTo(6.6f).wait(0.4f) },
            "24-rack" to at(24) { rightTo(7.4f).waitFor { it.group('a').ox > 2.9f }.hopR(8.4f, 0.5f).rightTo(16.8f).wait(0.5f) },
        )
        val dir = File("build/screenshots").apply { mkdirs() }
        for ((name, w) in scenes) {
            val px = Pixels(RuntimeEnvironment.getApplication())
            px.resize(layout.lw, layout.lh)
            WorldPainter(px).draw(w, w.time, 0f, emptyList(), layout, Themes.DATA_CENTER)
            val field = Bitmap.createBitmap(px.lo, layout.fx, layout.fy, PW, PH)
            val big = Bitmap.createScaledBitmap(field, PW * 3, PH * 3, false)
            File(dir, "140-w2-room-$name.png").outputStream().use { big.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    /** Every level of World 1, round 1 start state, for the rollout contact sheets. */
    @Test
    fun worldOneAllLevels() {
        val layout = Layout().apply { update(2400, 1080, 2.75f) }
        val dir = File("build/screenshots").apply { mkdirs() }
        for ((i, level) in com.robinrehbein.beveldevil.game.World1.levels.withIndex()) {
            val w = Bot(level, 0).wait(0.5f).world
            val px = Pixels(RuntimeEnvironment.getApplication())
            px.resize(layout.lw, layout.lh)
            WorldPainter(px).draw(w, w.time, 0f, emptyList(), layout, Themes.HELL)
            val field = Bitmap.createBitmap(px.lo, layout.fx, layout.fy, PW, PH)
            val big = Bitmap.createScaledBitmap(field, PW * 3, PH * 3, false)
            File(dir, "150-w1-level-${i + 1}.png").outputStream().use { big.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    /** Every level of World 2 as the player first sees it (round 1, start state), for the rollout contact sheets. */
    @Test
    fun worldTwoAllLevels() {
        val layout = Layout().apply { update(2400, 1080, 2.75f) }
        val dir = File("build/screenshots").apply { mkdirs() }
        for ((i, level) in com.robinrehbein.beveldevil.game.World2.levels.withIndex()) {
            val w = Bot(level, 0).wait(0.5f).world
            val px = Pixels(RuntimeEnvironment.getApplication())
            px.resize(layout.lw, layout.lh)
            WorldPainter(px).draw(w, w.time, 0f, emptyList(), layout, Themes.DATA_CENTER)
            val field = Bitmap.createBitmap(px.lo, layout.fx, layout.fy, PW, PH)
            val big = Bitmap.createScaledBitmap(field, PW * 3, PH * 3, false)
            File(dir, "150-w2-level-${i + 1}.png").outputStream().use { big.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    /** Every level of World 3 as the player first sees it (round 1, start state), for the rollout contact sheets. */
    @Test
    fun worldThreeAllLevels() {
        val layout = Layout().apply { update(2400, 1080, 2.75f) }
        val dir = File("build/screenshots").apply { mkdirs() }
        for ((i, level) in com.robinrehbein.beveldevil.game.World3.levels.withIndex()) {
            val w = Bot(level, 0).wait(0.5f).world
            val px = Pixels(RuntimeEnvironment.getApplication())
            px.resize(layout.lw, layout.lh)
            val theme = if (i + 1 >= Themes.BLUE_FROM) Themes.PCB_BLUE else Themes.PCB_GREEN
            WorldPainter(px).draw(w, w.time, 0f, emptyList(), layout, theme)
            val field = Bitmap.createBitmap(px.lo, layout.fx, layout.fy, PW, PH)
            val big = Bitmap.createScaledBitmap(field, PW * 3, PH * 3, false)
            File(dir, "150-w3-level-${i + 1}.png").outputStream().use { big.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    /** Act 1 of World 1: every room as the player first sees it (plain and calm), and a few moments after a trap fired. */
    @Test
    fun worldOneActOne() {
        Lang.german = true
        val s = sizes[0]
        for (n in 1..16) Film(Game(MemoryProgress(), silent).apply { startLevel(n - 1) }, s).apply { play(0.6f); save("110-l%02d-plain".format(n)) }
        fun film(n: Int) = Film(Game(MemoryProgress(), silent).apply { startLevel(n - 1) }, s)
        fun Film.w() = game.world!!
        film(2).apply {
            game.input.right = true
            play(3f) { w().player.box.cx > 8f }
            game.input.jumpPressed = true; game.input.jump = true
            play(0.3f); save("111-l02-landing-spikes")
        }
        film(3).apply {
            game.input.right = true
            play(6f) { w().player.box.cx > 26.6f }
            game.input.right = false
            play(0.5f); save("112-l03-door-up")
        }
        film(4).apply {
            game.input.right = true
            play(6f) { w().player.box.cx > 13.2f }
            game.input.right = false
            play(0.5f); save("113-l04-slab-down")
        }
        film(7).apply {
            game.input.right = true
            play(6f) { w().player.box.cx > 6.4f }
            game.input.jumpPressed = true; game.input.jump = true
            play(0.3f); save("114-l07-jump")
        }
        film(8).apply {
            game.input.right = true
            play(6f) { w().player.box.cx > 10f }
            game.input.right = false
            play(0.6f); save("115-l08-flip")
        }
    }

    /** The new World 1: a look at levels of act 2 (new mechanics) and act 3 (meta twists). */
    @Test
    fun worldOneActs() {
        Lang.german = true
        for (s in sizes.take(2)) {
            val tag = if (s === sizes[0]) "" else "-${s.tag}"
            fun film(n: Int) = Film(Game(MemoryProgress(), silent).apply { startLevel(n - 1) }, s)
            fun Film.w() = game.world!!
            film(17).apply { play(1.2f); save("90-l17-blink-on$tag"); play(2f) { !w().group('a').visible }; play(0.2f); save("91-l17-blink-off$tag") }
            film(18).apply { play(2.6f); save("92-l18-pendulum$tag") }
            film(20).apply { play(1.4f); save("93-l20-lights$tag") }
            film(22).apply { play(2.0f); save("94-l22-airlock$tag") }
            film(26).apply { play(1.6f); save("95-l26-stairs$tag") }
            film(28).apply { play(0.8f); save("96-l28-rope$tag") }
            film(32).apply { play(0.9f); save("97-l32-beta$tag") }
            film(36).apply {
                game.input.right = true
                play(3f) { w().player.box.cx > 4.6f }
                game.input.right = false
                play(0.5f); save("80-l36-crack-warn$tag")
                play(1.0f); save("81-l36-crack-fell$tag")
            }
            film(38).apply {
                game.input.right = true
                play(3f) { w().player.box.cx > 6.3f }
                game.input.right = false
                play(0.6f); save("82-l38-flip$tag")
            }
            film(39).apply { play(0.6f); save("83-l39-tilt$tag") }
            film(41).apply {
                game.input.right = true
                play(3f) { w().player.box.cx > 10.3f }
                game.input.right = false
                play(0.9f); save("84-l41-roll$tag")
            }
            film(42).apply {
                game.input.right = true
                play(3f) { w().player.box.cx > 8f }
                play(0.5f); save("85-l42-panic$tag")
            }
            film(44).apply { play(0.6f); save("86-l44-shake$tag") }
            film(48).apply {
                game.input.right = true
                play(0.5f)
                play(6f) { w().fake != null }
                game.input.right = false
                play(Twists.FAKE_DELAY + 2.4f); save("87-l48-credits$tag")
                play(14f) { w().fake == null }
                play(1.5f); save("88-l48-stairs$tag")
            }
        }
    }

    @Test
    fun dataCenter() {
        Lang.german = true
        for (s in sizes.take(2)) {
            val tag = if (s === sizes[0]) "" else "-${s.tag}"
            fun film(n: Int) = Film(Game(MemoryProgress(), silent).apply { startLevel(Worlds.get(2).firstLevel + n - 1) }, s)
            film(1).apply { play(1.2f); save("110-w2-l1$tag") }
            film(5).apply { play(1.2f); save("111-w2-l5$tag") }
            film(13).apply { play(1.2f); save("112-w2-l13-flip-level$tag") }
            film(10).apply {
                game.input.right = true
                play(4f) { game.world!!.player.box.cx > 6.6f }
                game.input.right = false
                play(0.45f); save("113-w2-l10-trap$tag")
            }
        }
        Film(Game(MemoryProgress(), silent).apply { startLevel(14) }, sizes[0]).apply { play(1.2f); save("114-w1-l15-compare") }
        // long names must fit the plate in every HUD mode
        val names = com.robinrehbein.beveldevil.game.Levels.all.withIndex()
        val sandwich = names.first { it.value.name.de.startsWith("sudo mach") }.index
        val w2 = Worlds.get(2)
        val longest = (w2.firstLevel until w2.firstLevel + w2.size).maxByOrNull { com.robinrehbein.beveldevil.game.Levels.all[it].name.de.length }!!
        for (s in sizes) {
            val sfx = if (s === sizes[0]) "" else "-${s.tag}"
            Film(Game(MemoryProgress(), silent).apply { startLevel(sandwich) }, s).apply { play(0.8f); save("115-hud-sandwich$sfx") }
            Film(Game(MemoryProgress(), silent).apply { startLevel(longest) }, s).apply { play(0.8f); save("117-hud-longest-w2$sfx") }
        }
        val g = Game(MemoryProgress().apply { unlocked = 60 }, silent)
        run(g, 0.5f); g.tap(Ui.titlePlay.x + 2f, Ui.titlePlay.y + 2f); run(g, 0.6f)
        shoot("116-select", g, sizes.take(2))
    }

    /** World 3 at its real global index: a few levels per act, mid-action, on the green board (acts 1 and 2) and the blue one (act 3). */
    @Test
    fun worldThree() {
        Lang.german = true
        for (s in sizes.take(2)) {
            val tag = if (s === sizes[0]) "" else "-${s.tag}"
            fun film(n: Int) = Film(Game(MemoryProgress(), silent).apply { startLevel(Worlds.get(3).firstLevel + n - 1) }, s)
            fun Film.w() = game.world!!
            fun Film.runTo(x: Float) { game.input.right = true; play(6f) { w().player.box.cx > x }; game.input.right = false }
            // act 1: Stromkreise
            film(1).apply { runTo(12f); play(0.3f); save("140-w3-l01-first-copper$tag") }
            film(2).apply { runTo(9f); play(0.3f); save("141-w3-l02-live-wire$tag") }
            film(7).apply { play(6f) { w().circuits['Z']!!.warn > 0.6f }; save("142-w3-l07-loose-contact$tag") }
            film(10).apply { play(1.0f); save("143-w3-l10-metronome$tag") }
            film(13).apply { play(1.0f); save("144-w3-l13-fuse-box$tag") }
            film(16).apply { runTo(6f); play(0.3f); save("145-w3-l16-motherboard$tag") }
            // act 2: Überhitzung
            film(17).apply { game.input.right = true; play(4f) { w().heaters['g']!!.heat > 0.7f }; save("146-w3-l17-hot-plate$tag") }
            film(18).apply { play(1.5f); save("147-w3-l18-full-load$tag") }
            film(19).apply { play(1.0f); save("148-w3-l19-melt-fuse$tag") }
            film(22).apply { play(1.8f); save("149-w3-l22-heat-soak$tag") }
            film(24).apply { play(1.0f); save("150-w3-l24-cooling-fins$tag") }
            film(26).apply { play(2.0f); save("151-w3-l26-hot-wire$tag") }
            film(30).apply { play(1.0f); save("152-w3-l30-burn-in$tag") }
            film(32).apply { play(1.0f); save("153-w3-l32-runaway$tag") }
            // act 3: Lüfter, the blue board
            film(33).apply { runTo(12.6f); play(0.45f); save("154-w3-l33-updraft$tag") }
            film(34).apply { play(1.0f); save("155-w3-l34-tailwind$tag") }
            film(36).apply { runTo(9.5f); play(0.45f); save("156-w3-l36-air-cushion$tag") }
            film(39).apply { play(0.8f); save("157-w3-l39-downdraft$tag") }
            film(40).apply { runTo(10.5f); play(0.6f); save("158-w3-l40-reverse-thrust$tag") }
            film(41).apply { play(1.0f); save("159-w3-l41-air-bridge$tag") }
            film(44).apply { runTo(6.6f); play(0.6f); save("160-w3-l44-monitor$tag") }
            film(46).apply { play(1.0f); save("161-w3-l46-post$tag") }
            film(47).apply { play(1.0f); save("162-w3-l47-boot-order$tag") }
            film(48).apply { play(1.0f); save("163-w3-l48-bios$tag") }
        }
        // the ending: the terminal first, then the final card
        Film(Game(MemoryProgress().apply { unlocked = Levels.all.size }, silent).apply { startLevel(Levels.all.lastIndex) }, sizes[0]).apply {
            val w = game.world!!
            play(0.3f)
            var guard = 0
            while (game.screen != com.robinrehbein.beveldevil.game.Screen.END && guard++ < 600) {
                if (w.state == com.robinrehbein.beveldevil.game.WorldState.PLAYING && !w.door.moving) {
                    val d = w.door.box
                    w.player.box.x = d.x + d.w / 2 - w.player.box.w / 2; w.player.box.y = d.y + d.h - w.player.box.h
                }
                play(1f / 60f)
            }
            org.junit.Assert.assertEquals(com.robinrehbein.beveldevil.game.Screen.END, game.screen)
            play(2.4f); save("164-w3-ending-terminal")
            play(Intro.endDuration) { game.endAge >= Intro.endDuration }
            play(0.6f); save("165-w3-ending-card")
        }
    }

    /** World 3's two boards (green for acts 1–2, blue for act 3) and the level select tabs. */
    @Test
    fun circuitBoard() {
        Lang.german = true
        for (s in sizes.take(2)) {
            val tag = if (s === sizes[0]) "" else "-${s.tag}"
            for ((name, theme) in listOf("green" to Themes.PCB_GREEN, "blue" to Themes.PCB_BLUE)) {
                for ((n, idx) in listOf(1 to 2, 2 to Worlds.get(2).firstLevel + 4)) {
                    val game = Game(MemoryProgress(), silent).apply { startLevel(idx) }
                    Film(game, s).apply { r.themeOverride = theme; play(1.2f); save("130-w3-$name-$n$tag") }
                }
            }
        }
        // the door itself, up close on a level that ends in it
        Film(Game(MemoryProgress(), silent).apply { startLevel(2) }, sizes[0]).apply {
            r.themeOverride = Themes.PCB_GREEN
            game.input.right = true
            play(4f) { game.world!!.player.box.cx > 26f }
            save("131-w3-door")
        }
        val g = Game(MemoryProgress().apply { unlocked = 60 }, silent)
        run(g, 0.5f); g.tap(Ui.titlePlay.x + 2f, Ui.titlePlay.y + 2f); run(g, 0.6f)
        g.tap(Ui.worldTab(1, Worlds.all.size).x + 2f, Ui.worldTab(1, Worlds.all.size).y + 2f); run(g, 0.6f)
        shoot("132-select-w2", g, sizes.take(2))
        val w3 = Game(MemoryProgress().apply { unlocked = 60 }, silent)
        run(w3, 0.5f); w3.tap(Ui.titlePlay.x + 2f, Ui.titlePlay.y + 2f); run(w3, 0.6f)
        // the tab is locked until World 3 has levels, so show it by setting the field directly
        Game::class.java.getDeclaredField("selWorld").apply { isAccessible = true; set(w3, Worlds.get(3)) }
        run(w3, 0.3f)
        shoot("133-select-w3", w3, sizes.take(2))
    }

    /** World 2's three acts at their real global index, so the data-center theme is the real one. */
    @Test
    fun worldTwoActs() {
        Lang.german = true
        for (s in sizes.take(2)) {
            val tag = if (s === sizes[0]) "" else "-${s.tag}"
            fun film(n: Int) = Film(Game(MemoryProgress(), silent).apply { startLevel(Worlds.get(2).firstLevel + n - 1) }, s)
            fun Film.w() = game.world!!
            fun Film.runTo(x: Float) { game.input.right = true; play(6f) { w().player.box.cx > x }; game.input.right = false }
            film(2).apply { play(1.0f); save("120-w2-l02-open-port$tag") }
            film(6).apply { runTo(6.5f); play(0.25f); save("121-w2-l06-dns-rerouted$tag") }
            film(10).apply { play(1.0f); save("122-w2-l10-vpn-tunnel$tag") }
            film(17).apply { play(1.0f); save("123-w2-l17-data-bus$tag") }
            film(18).apply { play(6f) { w().beams[0].lit }; play(0.1f); save("124-w2-l18-firewall-lit$tag") }
            film(19).apply { runTo(10.5f); play(0.3f); save("125-w2-l19-belt-reversed$tag") }
            film(21).apply { play(1.0f); save("126-w2-l21-beam-ceiling$tag") }
            film(23).apply { play(1.0f); save("127-w2-l23-superhighway$tag") }
            film(24).apply { play(1.0f); save("128-w2-l24-uplink$tag") }
            film(25).apply { play(1.0f); save("129-w2-l25-load-balancer$tag") }
            film(28).apply { play(1.0f); save("130-w2-l28-split-tunnel$tag") }
            film(31).apply { play(4.8f); save("131-w2-l31-timeout-gate$tag") }
            film(34).apply { game.input.right = true; play(6f) { w().links[0].hopTime > 0f }; game.input.right = false; play(0.5f); save("132-w2-l34-reverse-proxy$tag") }
            film(35).apply { play(1.0f); save("133-w2-l35-pipeline$tag") }
            film(38).apply { runTo(5.7f); play(0.3f); save("134-w2-l38-bobby-tables$tag") }
            film(40).apply { runTo(6.3f); play(0.8f); save("135-w2-l40-lag-spike$tag") }
            film(43).apply { play(1.0f); save("136-w2-l43-rack-quake$tag") }
            film(46).apply { play(1.0f); save("137-w2-l46-escalation$tag") }
            film(48).apply { play(1.0f); save("138-w2-l48-shutdown$tag") }
            film(36).apply { play(1.0f); save("139-w2-l36-replay$tag") }
        }
    }

    @Test
    fun controls() {
        Lang.german = false
        val two = sizes.take(2)
        val g = Game(MemoryProgress(), silent)
        g.startLevel(1); run(g, 1.0f, right = true)
        shoot("20-controls-pressed", g, two) { right = true; jump = true }
        shoot("21-controls-idle", g, two)
        shoot("22-controls-lefty-large", g, two) { mirror = true; sizeScale = 1.25f; left = true }
        shoot("23-controls-small", g, two) { sizeScale = 0.8f }
        shoot("24-stick-touched", g, two) {
            stick = true; stickActive = true; stickX = 420f; stickY = 760f; knobX = 420f + 90f; stickR = 121f
        }
        shoot("25-stick-idle", g, two) { stick = true; stickR = 121f }
        val s = Game(MemoryProgress(), silent)
        run(s, 0.5f); s.tap(Ui.gear.x + 2f, Ui.gear.y + 2f); run(s, 0.3f)
        shoot("26-settings", s, two)
        s.setOption(0, 1); s.setOption(1, 2); s.setOption(4, 0); s.setOption(2, 1)
        Lang.german = true
        shoot("27-settings-de", s, two)
    }

    /** 2-22: the carpet drops out under the flying card, which moves off the hole; the carpet crumbles. */
    @Test
    fun cardDodgesTheCarpet() {
        Lang.german = false
        Film(Game(MemoryProgress(), silent).apply { startCustom(com.robinrehbein.beveldevil.game.World2.levels[21]) }, sizes[0]).apply {
            game.input.right = true
            play(6f) { game.world!!.player.box.cx > 12.6f }
            game.input.right = false
            play(0.05f); save("28-bouncer-carpet-trap")
            play(0.3f); save("28-bouncer-carpet-trap-later")
        }
    }

    @Test
    fun dailyStreak() {
        val free = object : Monetization { override val adsRemoved = true }
        val ad = object : Monetization { override fun rewardedReady() = true }
        val today = java.time.LocalDate.now()
        val aspects = listOf(sizes[0], sizes[1], sizes[2], sizes[4])

        fun die(g: Game) {
            var guard = 0
            while (g.screen != Screen.ENDLESS_OVER && guard++ < 10) {
                val w = g.world!!
                w.player.box.y = w.rows + 6f
                run(g, Game.RESPAWN + 0.25f)
            }
            check(g.screen == Screen.ENDLESS_OVER)
        }
        fun winFloor(g: Game) {
            var guard = 0
            while (g.world!!.state != WorldState.WON && guard++ < 10) {
                val w = g.world!!
                w.player.box.x = w.door.box.x + w.door.box.w / 2f - w.player.box.w / 2f
                w.player.box.y = w.door.box.y + w.door.box.h - w.player.box.h
                run(g, 0.1f)
            }
            run(g, Game.WIN_DELAY + 0.1f)
        }
        fun over(floors: Int, days: Int, lastDay: Long, m: Monetization = ad, best: Int = 0): Game {
            val p = DailyProgress().apply {
                dayStreak = days
                if (days > 0) dayStreakLast = today.minusDays(lastDay).toString()
                if (best > 0) { dailyBestDate = today.toString(); dailyBestStreak = best }
            }
            val g = Game(p, silent, m)
            g.startEndless(seed = 100L, daily = true, dateKey = today.toString())
            repeat(floors) { winFloor(g) }
            die(g)
            run(g, 1.5f)
            return g
        }

        for (de in listOf(true, false)) {
            Lang.german = de
            val lang = if (de) "de" else "en"
            // counted today, new best, CONTINUE offered
            shoot("210-daily-over-$lang", over(4, 11, 1), aspects)
            // CONTINUE used up
            val used = over(2, 2, 1, free, best = 9)
            used.tap(Ui.endlessContinue.x + 2f, Ui.endlessContinue.y + 2f)
            die(used)
            run(used, 1.5f)
            shoot("211-daily-over-used-$lang", used, aspects)
            // no floor today: the streak from yesterday is at stake
            shoot("212-daily-over-risk-$lang", over(0, 6, 1, best = 3), aspects)
            // first day, and no streak at all
            shoot("213-daily-over-first-$lang", over(1, 0, 0), aspects.take(1))
            shoot("214-daily-over-none-$lang", over(0, 0, 0), aspects.take(1))

            for ((tag, days) in listOf("215" to 12, "216" to 1)) {
                val g = Game(DailyProgress().apply {
                    dayStreak = days; dayStreakLast = today.toString()
                    endlessBestStreak = 14; dailyBestDate = today.toString(); dailyBestStreak = 8
                }, silent, ad)
                run(g, 0.8f)
                shoot("$tag-daily-title-$lang", g, aspects)
            }
        }
    }

    @Test
    fun endless() {
        val three = sizes.take(3) // 20x9 (SIDE), 16x9 (OVERLAY), 4x3 (TOP)
        val fakeAds = object : Monetization {
            override var adsRemoved = false
            override val canPurchase = true
            override val privacyOptionsRequired = false
            override fun rewardedReady() = true
            override fun showInterstitial(closed: () -> Unit) = false
            override fun showRewarded(closed: (Boolean) -> Unit) = false
            override fun purchaseRemoveAds() {}
            override fun showPrivacyOptions() {}
        }
        // Find a deterministic seed whose floor 4 has a non-NONE mutator (for banner + badge screenshots)
        var mutSeed = 100L
        while (true) {
            val probe = EndlessRun(mutSeed)
            repeat(3) { probe.onClear() }
            if (probe.current.mutator != EndlessMutator.NONE) break
            mutSeed++
        }

        fun winFloor(g: Game) {
            var guard = 0
            while (g.world!!.state != WorldState.WON && guard < 10) {
                val w = g.world!!
                w.player.box.x = w.door.box.x + w.door.box.w / 2f - w.player.box.w / 2f
                w.player.box.y = w.door.box.y + w.door.box.h - w.player.box.h
                run(g, 0.1f)
                guard++
            }
            check(g.world!!.state == WorldState.WON)
            run(g, Game.WIN_DELAY + 0.1f)
        }

        for (de in listOf(true, false)) {
            Lang.german = de
            val lang = if (de) "de" else "en"

            // 1. Title screen (unlocked Endless & Daily after beating all 144 levels)
            val unlockedProg = MemoryProgress().apply {
                unlocked = Levels.all.size
                saveBest(Levels.all.lastIndex, 0)
            }
            val titleGame = Game(unlockedProg, silent, fakeAds)
            run(titleGame, 0.8f)
            shoot("200-endless-title-$lang", titleGame, three)

            // 1b. Title screen with Endless & Daily locked + gold hint after tapping locked Endless button
            val lockedTitle = Game(MemoryProgress(), silent, fakeAds)
            run(lockedTitle, 0.8f)
            lockedTitle.tap(Ui.titleEndless.x + 2f, Ui.titleEndless.y + 2f)
            run(lockedTitle, 0.2f)
            shoot("200b-endless-title-locked-$lang", lockedTitle, three)

            // 2. Endless HUD normal (floor 1, after banner fades)
            val hudGame = Game(MemoryProgress(), silent, fakeAds).apply { startEndless(seed = 42L) }
            run(hudGame, 1.6f)
            shoot("201-endless-hud-$lang", hudGame, three)

            // 3. Endless HUD with mutator banner (t = 0.25s) and persistent mutator badge (t = 1.6s)
            val mutGame = Game(MemoryProgress(), silent, fakeAds).apply { startEndless(seed = mutSeed) }
            repeat(3) { winFloor(mutGame) }
            mutGame.endless!!.onDeath()
            run(mutGame, 0.25f)
            shoot("202-endless-mutator-banner-$lang", mutGame, three)
            run(mutGame, 1.4f)
            shoot("203-endless-mutator-hud-$lang", mutGame, three)

            // 4. ENDLESS_OVER screen with Continue button
            val overGame = Game(MemoryProgress().apply { endlessBestStreak = 7 }, silent, fakeAds).apply {
                startEndless(seed = mutSeed, daily = true)
            }
            repeat(4) { winFloor(overGame) }
            repeat(EndlessRun.MAX_LIVES) {
                val w = overGame.world!!
                w.player.box.y = w.rows + 6f
                run(overGame, Game.RESPAWN + 0.25f)
            }
            check(overGame.screen == Screen.ENDLESS_OVER)
            shoot("204-endless-over-$lang", overGame, three)
        }
    }

    @Test
    fun fakeWinCampaign() {
        for (de in listOf(true, false)) {
            Lang.german = de
            val lang = if (de) "de" else "en"
            for (s in sizes.take(2)) {
                val tag = if (s === sizes[0]) "" else "-${s.tag}"
                Film(Game(MemoryProgress(), silent).apply { startLevel(32) }, s).apply {
                    fun w() = game.world!!
                    game.input.right = true
                    play(3f) { w().player.box.cx >= 9.0f }
                    game.input.jumpPressed = true; game.input.jump = true
                    play(0.4f)
                    game.input.jump = false
                    play(2f) { w().player.grounded }
                    play(6f) { w().saws.any { it.x > w().player.box.cx && it.x - w().player.box.cx <= 4.5f } }
                    game.input.jumpPressed = true; game.input.jump = true
                    play(0.5f)
                    game.input.jump = false
                    play(2f) { w().player.grounded }
                    play(6f) { w().fake != null }
                    game.input.right = false
                    play(Twists.FAKE_DELAY + 1.2f)
                    check(game.fakeShown)
                    save("205-w1-33-fakewin-$lang$tag")
                }
            }
        }
    }

    @Test
    fun worldFourAndActStory() {
        Lang.german = false
        val one = sizes.take(1)
        // Inter-act story beat (World 1 Act 2)
        val actG = Game(MemoryProgress().apply { unlocked = 48 }, silent)
        actG.showActIntro(Intro.actBeat(1, 2)!!, 16)
        run(actG, 1.8f)
        shoot("210-act-intro-w1-a2", actG, one)

        // World 4 transition screen (4-layer depth gauge)
        val w4i = Game(MemoryProgress().apply { unlocked = 192 }, silent)
        w4i.showWorldIntro(4)
        run(w4i, 2.0f)
        shoot("211-world4-intro", w4i, one)

        // World 4 level select (4 tabs)
        val sel = Game(MemoryProgress().apply { unlocked = 192; for (i in 0 until 192) saveBest(i, i % 4) }, silent)
        run(sel, 0.5f); sel.tap(Ui.titlePlay.x + 2f, Ui.titlePlay.y + 2f); run(sel, 0.6f)
        shoot("212-select-w4", sel, one)

        // Post-root title screen (ROOT # badge + unlocked Endless/Daily)
        val title = Game(MemoryProgress().apply { unlocked = 192; for (i in 0 until 192) saveBest(i, 0) }, silent)
        run(title, 0.8f)
        shoot("213-title-post-root", title, one)

        // World 4 live level (4-1 sudo in inverted crimson kernel theme)
        val play = Game(MemoryProgress().apply { unlocked = 192 }, silent).apply { startLevel(144) }
        run(play, 1.2f)
        shoot("214-w4-l1-sudo", play, one)

        // German Act Intro check (ensures German text wraps cleanly without clipping)
        Lang.german = true
        val actDe = Game(MemoryProgress().apply { unlocked = 144 }, silent)
        actDe.showActIntro(Intro.actBeat(3, 3)!!, 128)
        run(actDe, 3.0f)
        shoot("215-act-intro-w3-a3-de", actDe, one)

        // World 4 Act 3 ("Ring Zero") German act beat
        val act43 = Game(MemoryProgress().apply { unlocked = 192 }, silent)
        act43.showActIntro(Intro.actBeat(4, 3)!!, 176)
        run(act43, 3.0f)
        shoot("216-act-intro-w4-a3-de", act43, one)

        // World 4 finale (4-48 sudo halt -p) in the ROOT_ZERO theme
        Lang.german = false
        val halt = Game(MemoryProgress().apply { unlocked = 192 }, silent).apply { startLevel(191) }
        run(halt, 1.2f)
        shoot("217-w4-l48-halt", halt, one)

        // Final ending terminal screen (EN + DE) verifying sudo halt -p / kill -9 & rm -rf payoff fits cleanly
        fun reachEnd(g: Game) {
            repeat(20000) {
                if (g.screen == Screen.END) return
                val w = g.world!!
                check(w.state != WorldState.DEAD) { "unexpected death while reaching Screen.END" }
                val d = w.door.box
                if (w.state == WorldState.PLAYING && w.fake == null && !w.panning && !w.door.moving) {
                    w.player.box.x = d.x + d.w / 2 - w.player.box.w / 2
                    w.player.box.y = d.y + d.h - w.player.box.h
                }
                g.update(1f / 120f)
            }
            check(g.screen == Screen.END) { "did not reach Screen.END" }
        }
        val endEn = Game(MemoryProgress().apply { unlocked = 192; totalDeaths = 57 }, silent).apply { startLevel(191) }
        reachEnd(endEn)
        run(endEn, Intro.endDuration - 0.5f)
        shoot("218-ending-sudo-halt", endEn, one)
        run(endEn, 0.7f)
        shoot("221-ending-card-en", endEn, one)

        Lang.german = true
        val endDe = Game(MemoryProgress().apply { unlocked = 192; totalDeaths = 57 }, silent).apply { startLevel(191) }
        reachEnd(endDe)
        run(endDe, Intro.endDuration - 0.5f)
        shoot("219-ending-sudo-halt-de", endDe, one)
        run(endDe, 0.7f)
        shoot("222-ending-card-de", endDe, one)

        // README Devil Card screenshot (2400x1080 SIDE HUD matching the other 5 README screenshots)
        Lang.german = false
        Film(Game(MemoryProgress(), silent).apply { startLevel(2) }, sizes[0]).apply {
            game.input.right = true
            play(8f) { game.card != null }
            game.input.right = false
            play(0.85f)
            check(game.world!!.state == WorldState.PLAYING && game.deaths == 0) { "expected alive on 1-3 Stairwell" }
            save("220-readme-devil-card")
        }
        Lang.german = false
    }

    /** The album's ticket page (all open, mixed, all closed) and the toast on the title, the level select and the clear screen. */
    @Test
    fun tickets() {
        fun prog(kind: String) = object : Progress by MemoryProgress() {
            override var unlocked = when (kind) { "open" -> 1; "mixed" -> 40; else -> Levels.all.size }
            override var totalDeaths = when (kind) { "open" -> 0; "mixed" -> 437; else -> 1234 }
            override var endlessBestStreak = if (kind == "all") 12 else 0
            override fun bestDeaths(level: Int) = if (kind == "open" || level >= 39 && kind == "mixed") null else if (level % 6 == 0) 0 else 11
            override fun cardFound(card: Card) = kind == "all" || kind == "mixed" && card.ordinal < 9
            override fun achieved(a: Achievement) = kind == "all"
        }
        for (de in listOf(true, false)) {
            Lang.german = de
            val lang = if (de) "de" else "en"
            for (kind in listOf("open", "mixed", "all")) {
                val g = Game(prog(kind), silent)
                g.albumKey(); g.toggleTickets()
                for (p in 1..g.tickets.pages) {
                    run(g, 0.5f)
                    shoot("210-tickets-$kind-p$p-$lang", g, if (kind == "mixed" && p == 1) sizes else sizes.take(1))
                    g.albumPage(1)
                }
            }
            // the longest title there is, on each menu that shows toasts
            val title = Game(prog("mixed"), silent)
            title.tickets.close(Achievement.ALBUM_FULL)
            run(title, 1.5f); check(title.tickets.toast != null)
            shoot("211-toast-title-$lang", title)
            val select = Game(prog("mixed"), silent)
            select.tickets.close(Achievement.WORLD_4)
            select.tap(Ui.titlePlay.x + 2f, Ui.titlePlay.y + 2f); run(select, 1.5f); check(select.tickets.toast != null)
            shoot("212-toast-select-$lang", select)
            val clear = Game(MemoryProgress(), silent)
            clear.startLevel(0); run(clear, 2f, right = true, jumpAt = 1.75f)
            var wait = 0; while (clear.tickets.toast == null && wait++ < 50) run(clear, 0.1f, right = true)
            run(clear, 1f)
            check(clear.screen == Screen.CLEAR && clear.tickets.toast == Achievement.FLAWLESS)
            shoot("213-toast-clear-$lang", clear)
        }
        Lang.german = true
    }
}
