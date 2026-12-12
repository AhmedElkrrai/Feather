package com.elkrrai.feather.domain.habit

import com.elkrrai.feather.domain.reminders.reminderMinute
import java.time.LocalDate
import java.time.LocalTime

/** Where a stage of a habit stands today. A missed stage is never a failure: it is only a stage whose time has passed. */
enum class StageState { DONE, MISSED, NOW, NEXT }

data class TodayStage(val stage: HabitStage, val state: StageState)

/** The chick beside the owl in Today's header, for the habits: not there with no habits to show, awake while one is open, asleep when all are met. */
enum class ChickState { NONE, AWAKE, ASLEEP }

/**
 * The chick for the habits of [habits] this week (starting [weekStart]) given the [rows] that show now. Any habit that is switched on for Today
 * and has a goal this week counts, even one that already rests because its week is met: the chick is then asleep, not gone. It is awake while a
 * row is still open today.
 */
fun todayChick(habits: List<HabitState>, rows: List<TodayHabit>, weekStart: LocalDate, today: LocalDate = LocalDate.now()): ChickState = when {
    habits.none { it.habit.showInToday && it.week(weekStart).goal != null && it.pauseOn(today) == null } -> ChickState.NONE
    // a row kept only to do more than the goal asks (see [TodayHabit.keepOpen]) is not something left to do
    rows.any { !it.doneToday && !it.keepOpen } -> ChickState.AWAKE
    else -> ChickState.ASLEEP
}

/** A habit as one row of Today. */
data class TodayHabit(
    val id: String,
    val name: String,
    val kind: HabitKind,
    val unit: String,
    /** The stages in order, or empty for a habit without stages. */
    val stages: List<TodayStage>,
    val mode: StageMode,
    /** The stage the row names when it shows one at a time: the one it is time for, or the next; null when none is left. */
    val current: TodayStage?,
    /** The time shown on the row: the current stage's, or the habit's own. */
    val time: DayTime,
    /** Today is finished: enough stages are done, or the day's count is reached. */
    val doneToday: Boolean,
    /**
     * The row stays though the habit counts (it is set to be kept, see [Habit.keepAfterCounted]): the day counted and parts are left, the week's amount is
     * met, or the week's goal is met and today could still be done. Such a row is a bonus: it sorts last and neither the chick nor the hint count it.
     */
    val keepOpen: Boolean = false,
    /** Stages done of stages; for a habit without stages, the count today of the times a day it needs. */
    val doneCount: Int,
    val totalCount: Int,
    /** For a habit with stages: how many of them make the day count (fewer than [totalCount] when fewer is enough); otherwise [totalCount]. */
    val neededCount: Int = totalCount,
    /** How far the week is: what counts so far of what the goal asks (days, or the amount). */
    val weekTotal: Int,
    val weekTarget: Int,
    /** Minutes since midnight the row sorts by, or null for a habit with no time. */
    val sortMinute: Int?,
    /** What was logged today (the amount for an amount habit). */
    val todayAmount: Int = 0,
    /** For a habit that counts an amount: what was logged today, one entry per log, and the amounts it is usually logged in. */
    val todayLogs: List<HabitLog> = emptyList(),
    val usualAmounts: List<Int> = emptyList(),
    /** When the habit's reminder is meant for, minutes since midnight; null when it has none. */
    val remindMinute: Int? = null,
)

/**
 * The habits that show in Today at [now], as rows: a habit it is time for right now first (the one with the "Now" badge), then the rest in the
 * order of their times (a habit without a time after those that have one), and a habit finished today, or kept only for more, after the others.
 *
 * A habit shows when it is switched on for Today, has a goal this week, and its week is not already met by other days: when the goal is met
 * the habit rests until next week, except that a habit finished today is still listed (as done) so the row can say so before it leaves. A
 * habit set to show only from its time stays out of the way until that time.
 */
fun todayHabits(habits: List<HabitState>, today: LocalDate, now: LocalTime, weekStart: LocalDate): List<TodayHabit> {
    val minute = now.hour * 60 + now.minute
    return habits.mapNotNull { todayHabit(it, today, minute, weekStart) }
        .sortedWith(compareBy<TodayHabit>({ it.doneToday || it.keepOpen }, { it.current?.state != StageState.NOW }, { it.sortMinute ?: Int.MAX_VALUE }))
}

private fun todayHabit(state: HabitState, today: LocalDate, minute: Int, weekStart: LocalDate): TodayHabit? {
    val habit = state.habit
    if (!habit.showInToday || state.pauseOn(today) != null) return null
    val progress = state.week(weekStart)
    val goal = progress.goal ?: return null
    val remindMinute = state.reminderMinute(weekStart)

    if (habit.kind == HabitKind.AMOUNT) {
        // met by the other days: it rests. Met by what was logged today: it is listed, done, so the row can celebrate before it leaves.
        if (progress.met && (state.entries[today] ?: 0) == 0 && !habit.keepAfterCounted) return null
        return TodayHabit(
            id = habit.id, name = habit.name, kind = habit.kind, unit = habit.unit, remindMinute = remindMinute,
            stages = emptyList(), mode = StageMode.NONE, current = null, time = habit.time,
            doneToday = progress.met, keepOpen = progress.met && habit.keepAfterCounted,
            doneCount = progress.total, totalCount = progress.target,
            weekTotal = progress.total, weekTarget = progress.target,
            sortMinute = habit.time.start(),
            todayAmount = state.entries[today] ?: 0,
            todayLogs = state.logs[today].orEmpty(),
            usualAmounts = state.usualAmounts(),
        )
    }

    val stages = state.stagesFor(weekStart)
    val doneIds = state.stagesDoneOn(today)
    val needed = goal.dailyTarget.coerceAtLeast(1)
    val doneStages = stages.count { it.id in doneIds }
    val doneToday = if (stages.isNotEmpty()) doneStages >= needed.coerceAtMost(stages.size) else (state.entries[today] ?: 0) >= needed
    // the week is met by other days: it rests, unless it is kept so that today can still be done
    if (progress.met && !doneToday && !habit.keepAfterCounted) return null
    val keepOpen = habit.keepAfterCounted &&
        (if (doneToday) stages.isNotEmpty() && doneStages < stages.size else progress.met)

    // From its time: out of the way until the earliest time of the habit starts.
    val earliest = (if (stages.isNotEmpty()) stages.mapNotNull { it.time.start() } else listOfNotNull(habit.time.start())).minOrNull()
    if (habit.todayFromStart && earliest != null && minute < earliest && !doneToday) return null

    if (stages.isEmpty()) {
        return TodayHabit(
            id = habit.id, name = habit.name, kind = habit.kind, unit = habit.unit, remindMinute = remindMinute,
            stages = emptyList(), mode = StageMode.NONE, current = null, time = habit.time,
            doneToday = doneToday, keepOpen = keepOpen, doneCount = state.entries[today] ?: 0, totalCount = needed,
            weekTotal = progress.total, weekTarget = progress.target,
            sortMinute = habit.time.start(),
            todayAmount = state.entries[today] ?: 0,
        )
    }

    val states = stageStates(stages, doneIds, minute)
    val rows = stages.mapIndexed { i, stage -> TodayStage(stage, states[i]) }
    val current = rows.firstOrNull { it.state == StageState.NOW }
        ?: rows.filter { it.state == StageState.NEXT }.minByOrNull { it.stage.time.start() ?: Int.MAX_VALUE }
    return TodayHabit(
        id = habit.id, name = habit.name, kind = habit.kind, unit = habit.unit, remindMinute = remindMinute,
        stages = rows, mode = habit.stageMode.takeIf { it != StageMode.NONE } ?: StageMode.ORDERED, current = current,
        time = current?.stage?.time ?: DayTime(),
        doneToday = doneToday, keepOpen = keepOpen, doneCount = doneStages, totalCount = stages.size, neededCount = needed.coerceAtMost(stages.size),
        weekTotal = progress.total, weekTarget = progress.target,
        sortMinute = (current?.stage?.time ?: stages.first().time).start(),
        todayAmount = state.entries[today] ?: 0,
    )
}

/**
 * The state of each stage at [minute]. A stage that is done is done. One whose time has not come is next, as is one with no time. A window that has
 * ended is missed. Of the stages that are due (their time has come and a window is not over) only the latest is the one it is time for; the earlier
 * ones are missed.
 */
internal fun stageStates(stages: List<HabitStage>, doneIds: Set<String>, minute: Int): List<StageState> {
    val raw = stages.map { stage ->
        val time = stage.time
        val start = time.startMinute
        when {
            stage.id in doneIds -> StageState.DONE
            !time.isSet || start == null || minute < start -> StageState.NEXT
            time.mode == TimeMode.WINDOW && time.endMinute != null && minute > time.endMinute -> StageState.MISSED
            else -> StageState.NOW
        }
    }
    val latestDue = stages.indices.filter { raw[it] == StageState.NOW }.maxByOrNull { stages[it].time.startMinute ?: 0 }
    return raw.mapIndexed { i, state -> if (state == StageState.NOW && i != latestDue) StageState.MISSED else state }
}

/** The start of the time in minutes since midnight, or null when no time is set. */
private fun DayTime.start(): Int? = if (isSet) startMinute else null
