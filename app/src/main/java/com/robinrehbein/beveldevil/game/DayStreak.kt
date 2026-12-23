package com.robinrehbein.beveldevil.game

import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit

/**
 * Calendar days in a row with a cleared Daily floor, counted by the run's date key. A clock set back a little
 * (time zones) changes nothing; a date more than [SLACK] days before the last counted one means that one came
 * from a wrong clock, and the count starts over instead of staying stuck.
 */
class DayStreak(private val progress: Progress) {
    /** Counts [date]; a second run on the same day adds nothing. */
    fun record(date: String) {
        val gap = daysSinceLast(date)
        val next = when {
            gap == null -> if (parse(date) == null) return else 1
            gap == 1L -> count().coerceIn(0, Int.MAX_VALUE - 1) + 1
            gap > 1L || gap < -SLACK -> 1
            else -> return
        }
        progress.dayStreak = next
        progress.dayStreakLast = date
    }

    private var forDate = ""
    private var forLast = ""
    private var forCount = -1
    private var cached = 0

    /** The streak as of [today]: 0 once the last counted day is older than yesterday. */
    fun shown(today: String): Int {
        val last = last()
        val count = count()
        if (today != forDate || last != forLast || count != forCount) {
            forDate = today; forLast = last; forCount = count
            val gap = daysSinceLast(today)
            cached = if (gap != null && gap >= -SLACK && gap <= 1L) count else 0
        }
        return cached
    }

    fun kept(date: String) = last() == date

    /** A save from before the streak knows one day: that of its Daily best. */
    private fun legacy() = progress.dayStreakLast.isEmpty() && progress.dailyBestStreak > 0
    private fun last() = if (legacy()) progress.dailyBestDate else progress.dayStreakLast
    private fun count() = if (legacy()) 1 else progress.dayStreak

    private fun daysSinceLast(date: String): Long? {
        val from = parse(last()) ?: return null
        val to = parse(date) ?: return null
        return ChronoUnit.DAYS.between(from, to)
    }

    private fun parse(key: String): LocalDate? =
        if (key.isEmpty()) null else try { LocalDate.parse(key) } catch (_: DateTimeParseException) { null }

    private companion object {
        const val SLACK = 2L
    }
}
