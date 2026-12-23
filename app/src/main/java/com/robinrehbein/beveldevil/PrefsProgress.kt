package com.robinrehbein.beveldevil

import android.content.Context
import com.robinrehbein.beveldevil.game.Achievement
import com.robinrehbein.beveldevil.game.Card
import com.robinrehbein.beveldevil.game.Progress
import com.robinrehbein.beveldevil.game.SAVE_VERSION

/** Progress stored in SharedPreferences. */
class PrefsProgress(context: Context) : Progress {
    private val prefs = context.getSharedPreferences("progress", Context.MODE_PRIVATE)

    override var unlocked: Int
        get() = prefs.getInt("unlocked", 1).coerceAtLeast(1)
        set(v) {
            val e = prefs.edit().putInt("unlocked", v.coerceAtLeast(1))
            if (!prefs.contains("save_version")) e.putInt("save_version", SAVE_VERSION)
            e.apply()
        }

    // a save without a version that already has progress is from the 128-level World 1 (version 1)
    override var saveVersion: Int
        get() = prefs.getInt("save_version", if (prefs.contains("unlocked")) 1 else SAVE_VERSION)
        set(v) = prefs.edit().putInt("save_version", v).apply()

    override var sound: Boolean
        get() = prefs.getBoolean("sound", true)
        set(v) = prefs.edit().putBoolean("sound", v).apply()

    override var music: Boolean
        get() = prefs.getBoolean("music", true)
        set(v) = prefs.edit().putBoolean("music", v).apply()

    override var stickScheme: Boolean
        get() = prefs.getBoolean("stick", false)
        set(v) = prefs.edit().putBoolean("stick", v).apply()

    override var buttonSize: Int
        get() = prefs.getInt("button_size", 1).coerceIn(0, 2)
        set(v) = prefs.edit().putInt("button_size", v.coerceIn(0, 2)).apply()

    override var haptics: Boolean
        get() = prefs.getBoolean("haptics", true)
        set(v) = prefs.edit().putBoolean("haptics", v).apply()

    override var leftHanded: Boolean
        get() = prefs.getBoolean("left_handed", false)
        set(v) = prefs.edit().putBoolean("left_handed", v).apply()

    override var introSeen: Boolean
        get() = prefs.getBoolean("intro_seen", false)
        set(v) = prefs.edit().putBoolean("intro_seen", v).apply()

    override var tiltSensor: Boolean
        get() = prefs.getBoolean("tilt_sensor", true)
        set(v) = prefs.edit().putBoolean("tilt_sensor", v).apply()

    override var adsRemoved: Boolean
        get() = prefs.getBoolean("ads_removed", false)
        set(v) = prefs.edit().putBoolean("ads_removed", v).apply()

    override fun checkpoint(level: Int): Pair<Int, Int> =
        prefs.getInt("cp_round_$level", 0).coerceAtLeast(0) to prefs.getInt("cp_deaths_$level", 0).coerceAtLeast(0)

    override fun saveCheckpoint(level: Int, round: Int, deaths: Int) {
        if (round <= 0) prefs.edit().remove("cp_round_$level").remove("cp_deaths_$level").apply()
        else prefs.edit().putInt("cp_round_$level", round).putInt("cp_deaths_$level", deaths.coerceAtLeast(0)).apply()
    }

    override var totalDeaths: Int
        get() = prefs.getInt("total_deaths", 0).coerceAtLeast(0)
        set(v) = prefs.edit().putInt("total_deaths", v.coerceAtLeast(0)).apply()

    override fun bestDeaths(level: Int): Int? = prefs.getInt("best_$level", -1).takeIf { it >= 0 }
    override fun saveBest(level: Int, deaths: Int) =
        prefs.edit().putInt("best_$level", deaths.coerceAtLeast(0)).remove("skipped_$level").apply()
    override fun bestTime(level: Int): Int? = prefs.getInt("best_time_$level", 0).takeIf { it > 0 }
    override fun saveBestTime(level: Int, ms: Int) = prefs.edit().putInt("best_time_$level", ms.coerceAtLeast(1)).apply()
    override fun skipped(level: Int) = prefs.getBoolean("skipped_$level", false)
    override fun saveSkipped(level: Int) = prefs.edit().putBoolean("skipped_$level", true).apply()
    override fun cardFound(card: Card) = prefs.getBoolean("card_${card.name}", false)
    override fun findCard(card: Card) = prefs.edit().putBoolean("card_${card.name}", true).apply()
    override fun cardDeaths(card: Card) = prefs.getInt("card_deaths_${card.name}", 0).coerceAtLeast(0)
    override fun addCardDeath(card: Card) {
        val cur = cardDeaths(card)
        val next = if (cur < Int.MAX_VALUE) cur + 1 else cur
        prefs.edit().putInt("card_deaths_${card.name}", next).apply()
    }

    override fun achieved(a: Achievement) = prefs.getBoolean("ticket_${a.name}", false)
    override fun saveAchieved(a: Achievement) = prefs.edit().putBoolean("ticket_${a.name}", true).apply()

    override var endlessBestStreak: Int
        get() = prefs.getInt("endless_best", 0).coerceAtLeast(0)
        set(v) = prefs.edit().putInt("endless_best", v.coerceAtLeast(0)).apply()

    override var dailyBestDate: String
        get() = prefs.getString("daily_best_date", "") ?: ""
        set(v) = prefs.edit().putString("daily_best_date", v).apply()

    override var dailyBestStreak: Int
        get() = prefs.getInt("daily_best", 0).coerceAtLeast(0)
        set(v) = prefs.edit().putInt("daily_best", v.coerceAtLeast(0)).apply()

    override var dayStreak: Int
        get() = prefs.getInt("day_streak", 0).coerceAtLeast(0)
        set(v) = prefs.edit().putInt("day_streak", v.coerceAtLeast(0)).apply()

    override var dayStreakLast: String
        get() = prefs.getString("day_streak_last", "") ?: ""
        set(v) = prefs.edit().putString("day_streak_last", v).apply()
}
