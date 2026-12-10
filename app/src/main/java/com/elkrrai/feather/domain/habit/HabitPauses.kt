package com.elkrrai.feather.domain.habit

import java.time.LocalDate

/**
 * A stretch in which a habit rests: from [from] up to, but not including, [until] (null: until the person comes back). A habit that was marked
 * complete is a stretch with [completed] set and no end; "Start again" gives it one. A habit is not in Today and sends no reminders on a day
 * that is in such a stretch.
 */
data class HabitPause(val from: LocalDate, val until: LocalDate?, val completed: Boolean = false) {
    fun covers(date: LocalDate): Boolean = !date.isBefore(from) && (until == null || date.isBefore(until))
}

/** The stretch the habit is resting in on [date], or null when it is active. */
fun HabitState.pauseOn(date: LocalDate): HabitPause? = pauses.firstOrNull { it.covers(date) }

/** Whether any day of the week that starts on [weekStart] was a resting day. */
fun HabitState.pausedIn(weekStart: LocalDate): Boolean {
    val weekEnd = weekStart.plusDays(DAYS_IN_WEEK.toLong())
    return pauses.any { pause ->
        // a stretch ended on the day it began has no days in it
        (pause.until == null || pause.until.isAfter(pause.from)) &&
            pause.from.isBefore(weekEnd) && (pause.until == null || pause.until.isAfter(weekStart))
    }
}
