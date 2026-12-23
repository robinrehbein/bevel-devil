package com.robinrehbein.beveldevil.game

/**
 * The share sheet as the game logic sees it; the Android side is `ShareSheet.kt`. Called from the game thread,
 * only after the player asked for it.
 */
interface Sharing {
    fun share(text: String)
}

/** Builds without a share sheet (tests, screenshots). */
object NoSharing : Sharing {
    override fun share(text: String) {}
}

/** The text of a Daily result: only what the game-over screen shows, never the seed or a room. */
object DailyShare {
    const val URL = "robinrehbein.de/work/mephi"

    fun text(date: String, floors: Int, newBest: Boolean, days: Int): String = buildString {
        append("Mephi the Daemon · ").append(Txt.daily).append(' ').append(date).append('\n')
        append(Txt.shareFloors).append(": ").append(floors)
        if (newBest) append(" · ").append(Txt.shareNewBest)
        append('\n')
        if (days > 0) append(dayLine(days)).append('\n')
        append('"').append(if (floors == 0) Txt.shareZero else Txt.shareQuips[floors % Txt.shareQuips.size]).append("\"\n")
        append(URL)
    }

    fun dayLine(days: Int): String =
        if (days == 1) Txt.dayOne.toString() else Txt.daysInARow.toString().replace("%d", days.toString())
}
