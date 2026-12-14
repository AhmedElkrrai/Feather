package com.elkrrai.feather.data.repository

import com.elkrrai.feather.domain.habit.nextLeaf
import kotlinx.coroutines.flow.onStart
import com.elkrrai.feather.data.db.HabitDao
import com.elkrrai.feather.data.db.HabitEntity
import com.elkrrai.feather.data.db.HabitEntryEntity
import com.elkrrai.feather.data.db.HabitGoalEntity
import com.elkrrai.feather.data.db.HabitGoalStageEntity
import com.elkrrai.feather.data.db.HabitLogEntity
import com.elkrrai.feather.data.db.HabitPauseEntity
import com.elkrrai.feather.data.db.HabitStageEntity
import com.elkrrai.feather.data.db.HabitStageLogEntity
import com.elkrrai.feather.data.db.TransactionRunner
import com.elkrrai.feather.domain.habit.DAYS_IN_WEEK
import com.elkrrai.feather.domain.habit.DayTime
import com.elkrrai.feather.domain.habit.Habit
import com.elkrrai.feather.domain.habit.HabitDraft
import com.elkrrai.feather.domain.habit.HabitGoal
import com.elkrrai.feather.domain.habit.HabitKind
import com.elkrrai.feather.domain.habit.HabitLog
import com.elkrrai.feather.domain.habit.HabitPause
import com.elkrrai.feather.domain.habit.HabitStage
import com.elkrrai.feather.domain.habit.HabitState
import com.elkrrai.feather.domain.habit.MAX_DAILY_TARGET
import com.elkrrai.feather.domain.habit.MAX_HABIT_TARGET
import com.elkrrai.feather.domain.habit.MAX_STAGES
import com.elkrrai.feather.domain.habit.StageMode
import com.elkrrai.feather.domain.habit.TimeMode
import com.elkrrai.feather.domain.habit.forWeek
import com.elkrrai.feather.domain.habit.queuedAfter
import com.elkrrai.feather.domain.repository.HabitRepository
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class HabitRepositoryImpl @Inject constructor(
    private val dao: HabitDao,
    private val tx: TransactionRunner,
    private val clock: Clock,
    private val logs: HabitLogs,
) : HabitRepository {

    override fun observeHabits(): Flow<List<HabitState>> {
        val base = combine(dao.observeHabits(), dao.observeGoals(), dao.observeEntries()) { habits, goals, entries ->
            Triple(habits, goals, entries)
        }
        val staging = combine(dao.observeStages(), dao.observeGoalStages(), dao.observeStageLog(), dao.observeLogs()) { stages, goalStages, log, amounts ->
            Staging(stages, goalStages, log, amounts)
        }
        val written = combine(base, staging) { (habits, goals, entries), (stages, goalStages, log, amounts) ->
            val goalsByHabit = goals.groupBy { it.habitId }
            val entriesByHabit = entries.groupBy { it.habitId }
            val stagesByHabit = stages.groupBy { it.habitId }
            val stageIdsByGoal = goalStages.groupBy { it.habitId to it.effectiveFrom }
            val logByHabit = log.groupBy { it.habitId }
            val amountsByHabit = amounts.groupBy { it.habitId }
            habits.map { habit ->
                HabitState(
                    habit = habit.toDomain(),
                    goals = goalsByHabit[habit.id].orEmpty().map { goal ->
                        val ids = stageIdsByGoal[habit.id to goal.effectiveFrom].orEmpty().sortedBy { it.position }.map { it.stageId }
                        goal.toDomain(ids)
                    },
                    entries = entriesByHabit[habit.id].orEmpty().associate { LocalDate.parse(it.date) to it.amount },
                    stages = stagesByHabit[habit.id].orEmpty().associate { it.id to it.toDomain() },
                    stageLog = logByHabit[habit.id].orEmpty()
                        .groupBy({ LocalDate.parse(it.date) }, { it.stageId })
                        .mapValues { it.value.toSet() },
                    logs = amountsByHabit[habit.id].orEmpty()
                        .groupBy({ LocalDate.parse(it.date) }, { HabitLog(it.id, it.amount, it.loggedAt?.let(Instant::ofEpochMilli)) }),
                )
            }
        }
        val states = combine(written, dao.observePauses()) { list, pauses ->
            val pausesByHabit = pauses.groupBy { it.habitId }
            list.map { state -> state.copy(pauses = pausesByHabit[state.habit.id].orEmpty().map { it.toDomain() }) }
        }
        // the habits of an older version have no leaf look yet: they are dealt theirs, in the order they were made
        return states.onStart {
            assignMissingLeaves()
            logs.reconcile()
        }
    }

    private data class Staging(
        val stages: List<HabitStageEntity>,
        val goalStages: List<HabitGoalStageEntity>,
        val stageLog: List<HabitStageLogEntity>,
        val logs: List<HabitLogEntity>,
    )

    private suspend fun assignMissingLeaves() {
        tx.run {
            val missing = dao.habitsWithoutLeaf()
            if (missing.isEmpty()) return@run
            val used = dao.assignedLeaves().toMutableList()
            missing.forEach { habit ->
                val leaf = nextLeaf(used)
                dao.setLeaf(habit.id, leaf)
                used += leaf
            }
        }
    }

    override suspend fun saveHabit(id: String?, draft: HabitDraft, thisWeekStart: LocalDate): Habit {
        require(draft.name.isNotBlank()) { "Habit name must not be blank" }
        val now = clock.millis()
        val kind = draft.kind
        val existing = id?.let { dao.getHabit(it) }
        require(id == null || existing != null) { "There is no habit $id" }
        val habitId = existing?.id ?: UUID.randomUUID().toString()

        // A stage that comes with an id this habit knows keeps it; any other gets a new one.
        val knownStages = if (existing == null) emptySet() else dao.stagesOf(habitId).map { it.id }.toSet()
        val stages = if (kind == HabitKind.DAYS) draft.stages.filter { it.name.isNotBlank() }.take(MAX_STAGES) else emptyList()
        val stageIds = stages.map { stage -> stage.id?.takeIf { it in knownStages } ?: UUID.randomUUID().toString() }
        val staged = stageIds.isNotEmpty()

        // With stages each has its own time; the habit's own time is for a habit without them.
        val time = if (staged) DayTime() else draft.time.normalized()
        val stageMode = if (staged) draft.stageMode.takeIf { it != StageMode.NONE } ?: StageMode.ORDERED else StageMode.NONE
        val entity = HabitEntity(
            id = habitId,
            name = draft.name.trim(),
            kind = kind.code,
            unit = if (kind == HabitKind.AMOUNT) draft.unit.trim() else "",
            sortOrder = existing?.sortOrder ?: now,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            deletedAt = existing?.deletedAt,
            showInToday = draft.showInToday,
            timeMode = time.mode.code,
            startMinute = time.startMinute,
            endMinute = time.endMinute,
            stageMode = stageMode.code,
            todayFromStart = draft.todayFromStart,
            keepAfterCounted = draft.keepAfterCounted,
            remind = draft.remind,
            closeRemindMinutes = draft.closeRemindMinutes,
            // a new habit is dealt a look; an edited one keeps its own (or none yet, which listing the habits deals)
            leaf = existing?.leaf ?: nextLeaf(dao.assignedLeaves()),
        )
        val stageEntities = stages.mapIndexed { index, stage ->
            val stageTime = stage.time.normalized()
            HabitStageEntity(
                id = stageIds[index],
                habitId = habitId,
                name = stage.name.trim(),
                timeMode = stageTime.mode.code,
                startMinute = stageTime.startMinute,
                endMinute = stageTime.endMinute,
                updatedAt = now,
            )
        }
        val target = if (kind == HabitKind.DAYS) draft.target.coerceIn(1, DAYS_IN_WEEK) else draft.target.coerceIn(1, MAX_HABIT_TARGET)
        val dailyTarget = when {
            kind != HabitKind.DAYS -> 1
            staged -> draft.dailyTarget.coerceIn(1, stageIds.size)
            else -> draft.dailyTarget.coerceIn(1, MAX_DAILY_TARGET)
        }

        tx.run {
            dao.upsertHabit(entity)
            if (stageEntities.isNotEmpty()) dao.upsertStages(stageEntities)
            if (existing == null) {
                writeGoal(habitId, thisWeekStart, target, dailyTarget, stageIds, now)
            } else {
                // The goal in force (or the one already waiting) is compared with what the form says; only a change is queued.
                val goals = dao.goalsOf(habitId).map { it.toDomain(emptyList()) }
                val shown = goals.queuedAfter(thisWeekStart) ?: goals.forWeek(thisWeekStart)
                val shownStageIds = shown?.let { dao.goalStageIds(habitId, it.effectiveFrom.toString()) }.orEmpty()
                val changed = shown == null || shown.target != target || shown.dailyTarget != dailyTarget || shownStageIds != stageIds
                if (changed) writeGoal(habitId, thisWeekStart.plusWeeks(1), target, dailyTarget, stageIds, now)
            }
        }
        return entity.toDomain()
    }

    /** A goal and its stage list for the week that starts on [from]; a goal already written for that week is replaced. */
    private suspend fun writeGoal(habitId: String, from: LocalDate, target: Int, dailyTarget: Int, stageIds: List<String>, now: Long) {
        dao.upsertGoal(HabitGoalEntity(habitId, from.toString(), target, dailyTarget, now))
        dao.deleteGoalStages(habitId, from.toString())
        if (stageIds.isNotEmpty()) {
            dao.upsertGoalStages(stageIds.mapIndexed { position, stageId -> HabitGoalStageEntity(habitId, from.toString(), stageId, position, now) })
        }
    }

    override suspend fun reorderHabits(orderedIds: List<String>) {
        tx.run {
            val rows = orderedIds.distinct().mapNotNull { dao.getHabit(it) }
            // The slots are the habits' own sort values, strictly increasing so two habits never tie.
            val slots = rows.map { it.sortOrder }.sorted().toMutableList()
            for (i in 1 until slots.size) if (slots[i] <= slots[i - 1]) slots[i] = slots[i - 1] + 1
            val now = clock.millis()
            rows.forEachIndexed { index, row ->
                if (row.sortOrder != slots[index]) dao.setSortOrder(row.id, slots[index], now)
            }
        }
    }

    override suspend fun setAmount(id: String, date: LocalDate, amount: Int) {
        val habit = dao.getHabit(id) ?: return
        val wanted = amount.coerceIn(0, MAX_HABIT_TARGET)
        if (habit.kind != HabitKind.AMOUNT.code) {
            dao.upsertEntry(HabitEntryEntity(id, date.toString(), wanted, clock.millis()))
            return
        }
        val day = date.toString()
        tx.run {
            logs.ensureLogs(id, day)
            var total = dao.logTotal(id, day)
            if (wanted > total) {
                insertLog(id, date, wanted - total)
            } else {
                // cut the newest logs down until the day fits
                for (log in dao.logsOn(id, day).asReversed()) {
                    if (total <= wanted) break
                    val excess = total - wanted
                    if (log.amount <= excess) {
                        dao.deleteLog(log.id)
                        total -= log.amount
                    } else {
                        dao.upsertLog(log.copy(amount = log.amount - excess, updatedAt = clock.millis()))
                        total -= excess
                    }
                }
            }
            syncDay(id, day)
        }
    }

    override suspend fun addLog(habitId: String, date: LocalDate, amount: Int) {
        if (dao.getHabit(habitId)?.kind != HabitKind.AMOUNT.code) return
        val day = date.toString()
        tx.run {
            logs.ensureLogs(habitId, day)
            insertLog(habitId, date, amount.coerceIn(1, MAX_HABIT_TARGET))
            syncDay(habitId, day)
        }
    }

    override suspend fun changeLog(habitId: String, logId: String, amount: Int) {
        tx.run {
            val log = dao.getLog(habitId, logId) ?: return@run
            if (amount <= 0) {
                dao.deleteLog(log.id)
            } else {
                dao.upsertLog(log.copy(amount = amount.coerceAtMost(MAX_HABIT_TARGET), updatedAt = clock.millis()))
            }
            syncDay(habitId, log.date)
        }
    }

    override suspend fun deleteLog(habitId: String, logId: String) {
        tx.run {
            val log = dao.getLog(habitId, logId) ?: return@run
            dao.deleteLog(log.id)
            syncDay(habitId, log.date)
        }
    }

    /** A log made now. One for an earlier day has no time: it was not logged then. */
    private suspend fun insertLog(habitId: String, date: LocalDate, amount: Int) {
        val now = clock.millis()
        val today = LocalDate.now(clock.withZone(ZoneId.systemDefault()))
        dao.upsertLog(HabitLogEntity(UUID.randomUUID().toString(), habitId, date.toString(), amount, now.takeIf { date == today }, now))
    }

    /** The day's amount is the sum of its logs (capped), which is what the week, the tree and the rhythm read. */
    private suspend fun syncDay(habitId: String, day: String) {
        dao.upsertEntry(HabitEntryEntity(habitId, day, dao.logTotal(habitId, day).coerceIn(0, MAX_HABIT_TARGET), clock.millis()))
    }

    override suspend fun setStageDone(habitId: String, date: LocalDate, stageId: String, done: Boolean) {
        if (dao.getHabit(habitId) == null || dao.getStage(stageId)?.habitId != habitId) return
        val day = date.toString()
        val now = clock.millis()
        tx.run {
            dao.upsertStageLog(HabitStageLogEntity(habitId, day, stageId, done, now))
            dao.upsertEntry(HabitEntryEntity(habitId, day, dao.doneStageCount(habitId, day).coerceIn(0, MAX_HABIT_TARGET), now))
        }
    }

    override suspend fun setStagesDone(habitId: String, date: LocalDate, stageIds: Set<String>) {
        if (dao.getHabit(habitId) == null) return
        val day = date.toString()
        val now = clock.millis()
        tx.run {
            val known = dao.stagesOf(habitId).map { it.id }.toSet()
            val wanted = stageIds.filter { it in known }.toSet()
            val current = dao.doneStageIds(habitId, day).toSet()
            (wanted - current).forEach { dao.upsertStageLog(HabitStageLogEntity(habitId, day, it, true, now)) }
            (current - wanted).forEach { dao.upsertStageLog(HabitStageLogEntity(habitId, day, it, false, now)) }
            dao.upsertEntry(HabitEntryEntity(habitId, day, dao.doneStageCount(habitId, day).coerceIn(0, MAX_HABIT_TARGET), now))
        }
    }

    override suspend fun pause(id: String, today: LocalDate, until: LocalDate?) {
        require(until == null || until.isAfter(today)) { "A pause ends after the day it begins" }
        rest(id, today, until, completed = false)
    }

    override suspend fun complete(id: String, today: LocalDate) = rest(id, today, until = null, completed = true)

    /** Ends the stretch the habit is resting in, if any, and begins this one. */
    private suspend fun rest(id: String, today: LocalDate, until: LocalDate?, completed: Boolean) {
        if (dao.getHabit(id) == null) return
        tx.run {
            endRest(id, today)
            dao.upsertPause(HabitPauseEntity(id, today.toString(), until?.toString(), completed, clock.millis()))
        }
    }

    override suspend fun resume(id: String, today: LocalDate) {
        tx.run { endRest(id, today) }
    }

    private suspend fun endRest(id: String, today: LocalDate) {
        dao.pausesOf(id)
            .filter { it.toDomain().covers(today) }
            .forEach { dao.upsertPause(it.copy(untilDate = today.toString(), updatedAt = clock.millis())) }
    }

    override suspend fun delete(id: String) {
        dao.softDelete(id, clock.millis())
    }
}

private fun HabitEntity.toDomain() = Habit(
    id = id,
    name = name,
    kind = HabitKind.fromCode(kind),
    unit = unit,
    sortOrder = sortOrder,
    createdAt = Instant.ofEpochMilli(createdAt),
    updatedAt = Instant.ofEpochMilli(updatedAt),
    showInToday = showInToday,
    time = DayTime(TimeMode.fromCode(timeMode), startMinute, endMinute),
    stageMode = StageMode.fromCode(stageMode),
    todayFromStart = todayFromStart,
    keepAfterCounted = keepAfterCounted,
    remind = remind,
    closeRemindMinutes = closeRemindMinutes,
    leaf = leaf,
)

private fun HabitGoalEntity.toDomain(stageIds: List<String>) = HabitGoal(LocalDate.parse(effectiveFrom), target, dailyTarget, stageIds)

private fun HabitPauseEntity.toDomain() = HabitPause(LocalDate.parse(fromDate), untilDate?.let(LocalDate::parse), completed)

private fun HabitStageEntity.toDomain() = HabitStage(id, name, DayTime(TimeMode.fromCode(timeMode), startMinute, endMinute))
