package com.elkrrai.feather.domain.reminders

import com.elkrrai.feather.domain.habit.DayTime
import com.elkrrai.feather.domain.habit.Habit
import com.elkrrai.feather.domain.habit.HabitKind
import com.elkrrai.feather.domain.habit.HabitStage
import com.elkrrai.feather.domain.habit.HabitState
import com.elkrrai.feather.domain.habit.TimeMode
import com.elkrrai.feather.domain.habit.forWeek
import com.elkrrai.feather.domain.habit.isDayDone
import com.elkrrai.feather.domain.habit.pauseOn
import com.elkrrai.feather.domain.habit.stagesDoneOn
import com.elkrrai.feather.domain.habit.stagesFor
import com.elkrrai.feather.domain.habit.week
import com.elkrrai.feather.domain.habit.weekStartOf
import com.elkrrai.feather.domain.time.FIRST_DAY_OF_WEEK
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * How long after its time a habit reminder that was missed (phone off, app killed) is still shown. Much shorter than for a task: a prayer
 * reminder that comes hours late is noise, not help.
 */
val HABIT_CATCH_UP: Duration = Duration.ofHours(2)

/** A habit reminder that is ready: the stage it is for (null for a habit without stages) and the moment it was meant for. */
data class PendingHabitReminder(
    val habit: Habit,
    val stage: HabitStage?,
    val date: LocalDate,
    val trigger: Instant,
    /** For the reminder before a window closes: the minute of the day it closes; null for the reminder at the start. */
    val closesAtMinute: Int? = null,
    /** How long was left until it closes when this was planned. */
    val minutesLeft: Int = 0,
) {
    /** What marks it as shown, so the same reminder of the same stage on the same day is shown once. */
    val key: String get() = habitReminderKey(habit.id, stage?.id, date, closing = closesAtMinute != null)
}

/** What to show now and when to wake up next for habits, like [ReminderPlan] for tasks. */
data class HabitReminderPlan(
    val due: List<PendingHabitReminder>,
    val next: Instant?,
)

/** The date stays last: old keys are cleared out by it. */
fun habitReminderKey(habitId: String, stageId: String?, date: LocalDate, closing: Boolean = false): String =
    "$habitId|${stageId ?: "-"}|${if (closing) "close|" else ""}$date"

/** The minute of the day [before] minutes ahead of the close of [time]'s window, never before it opens; null when [time] is not a window. */
fun closeReminderMinute(time: DayTime, before: Int): Int? {
    val window = time.normalized()
    if (window.mode != TimeMode.WINDOW) return null
    val start = window.startMinute ?: return null
    val end = window.endMinute ?: return null
    return (end - before).coerceAtLeast(start)
}

/**
 * The minute of the day of the habit's first reminder in the week of [weekStart], or null when it reminds of nothing: it does not count days,
 * both reminders are off, or there is no time to go by.
 */
fun HabitState.reminderMinute(weekStart: LocalDate): Int? {
    if (habit.kind != HabitKind.DAYS) return null
    val stages = stagesFor(weekStart)
    val times = if (stages.isNotEmpty()) stages.map { it.time } else listOf(habit.time)
    return times.filter { it.isSet }
        .flatMap { time ->
            listOfNotNull(
                time.startMinute.takeIf { habit.remind },
                habit.closeRemindMinutes?.let { closeReminderMinute(time, it) },
            )
        }
        .minOrNull()
}

/**
 * The habit reminders to show at [now] and the next moment to wake up. A reminder comes at the start of a stage's time (or of the habit's own
 * time when it has no stages) when "Remind me" is on, and ahead of the close of its window when that is asked for, today and tomorrow, for a
 * habit that counts days. The one before the close is dropped once the window has closed. Nothing comes for a stage that is
 * already done, for a day that is already finished, for a week whose goal is met by other days (the habit rests), or for what was [shown] already.
 * One that is more than [catchUp] late is dropped. [shown] holds the keys of [habitReminderKey].
 */
fun planHabitReminders(
    habits: List<HabitState>,
    now: Instant,
    zone: ZoneId,
    shown: Set<String>,
    catchUp: Duration = HABIT_CATCH_UP,
    tolerance: Duration = DUE_TOLERANCE,
): HabitReminderPlan {
    val today = now.atZone(zone).toLocalDate()
    val due = mutableListOf<PendingHabitReminder>()
    var next: Instant? = null

    for (state in habits) {
        val habit = state.habit
        if ((!habit.remind && habit.closeRemindMinutes == null) || habit.kind != HabitKind.DAYS) continue
        for (date in listOf(today, today.plusDays(1))) {
            val weekStart = weekStartOf(date, FIRST_DAY_OF_WEEK)
            if (state.goals.forWeek(weekStart) == null || state.pauseOn(date) != null) continue
            if (state.isDayDone(date, weekStart)) continue
            // the week's goal is met by other days: the habit rests
            if (state.week(weekStart).met) continue

            val stages = state.stagesFor(weekStart)
            val parts: List<Pair<HabitStage?, DayTime>> = if (stages.isNotEmpty()) {
                val done = state.stagesDoneOn(date)
                stages.filter { it.id !in done }.map { it to it.time }
            } else {
                listOf(null to habit.time)
            }
            fun momentOf(minute: Int): Instant = LocalDateTime.of(date, java.time.LocalTime.of(minute / 60, minute % 60)).atZone(zone).toInstant()
            for ((stage, time) in parts) {
                if (!time.isSet) continue
                val atStart = time.startMinute?.takeIf { habit.remind }?.let { PendingHabitReminder(habit, stage, date, momentOf(it)) }
                val end = time.endMinute
                val closing = habit.closeRemindMinutes?.let { closeReminderMinute(time, it) }
                val beforeClose = if (closing != null && end != null) {
                    val left = ((Duration.between(now, momentOf(end)).seconds + 30) / 60).toInt()
                    PendingHabitReminder(habit, stage, date, momentOf(closing), closesAtMinute = end, minutesLeft = left.coerceAtLeast(1))
                } else {
                    null
                }
                for (pending in listOfNotNull(atStart, beforeClose)) {
                    if (pending.key in shown) continue
                    if (pending.trigger.isAfter(now.plus(tolerance))) {
                        if (next == null || pending.trigger.isBefore(next)) next = pending.trigger
                        continue
                    }
                    val close = pending.closesAtMinute
                    val stillUseful = if (close != null) now.isBefore(momentOf(close)) else Duration.between(pending.trigger, now) <= catchUp
                    if (stillUseful) due += pending
                }
            }
        }
    }
    return HabitReminderPlan(due = due.sortedBy { it.trigger }, next = next)
}
