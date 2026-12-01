package com.elkrrai.feather.data.nest

import com.elkrrai.feather.domain.habit.overview
import com.elkrrai.feather.domain.habit.weekStartOf
import com.elkrrai.feather.domain.nest.BUNTING_WEEKS
import com.elkrrai.feather.domain.nest.NestFacts
import com.elkrrai.feather.domain.nest.NestItem
import com.elkrrai.feather.domain.nest.earnedNestItems
import com.elkrrai.feather.domain.repository.HabitRepository
import com.elkrrai.feather.domain.repository.TagRepository
import com.elkrrai.feather.domain.repository.TaskRepository
import com.elkrrai.feather.domain.rhythm.RhythmRepository
import com.elkrrai.feather.domain.settings.AppSettings
import com.elkrrai.feather.domain.settings.SettingsRepository
import java.time.Clock
import com.elkrrai.feather.domain.time.FIRST_DAY_OF_WEEK
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Keeps score for the bird's nest. It works out what has been done (tasks finished, habits kept, a backup made,
 * tags and reminders) and, whenever that earns something new, saves it: an earned item stays for
 * good, even if the tags or reminders that earned it are deleted later. Nothing here is ever
 * time-limited, random or paid.
 */
@Singleton
class NestTracker @Inject constructor(
    private val rhythm: RhythmRepository,
    private val tasks: TaskRepository,
    private val tagRepository: TagRepository,
    private val settings: SettingsRepository,
    private val habits: HabitRepository,
    private val clock: Clock,
) {
    /** What has been done so far, updated as the data changes. */
    fun facts(firstDay: DayOfWeek = FIRST_DAY_OF_WEEK): Flow<NestFacts> = combine(
        rhythm.observeCompletions(),
        tasks.observeTasks(),
        tagRepository.observeTags(),
        settings.settings,
        habits.observeHabits(),
    ) { records, openAndDone, allTags, current, allHabits ->
        val thisWeek = weekStartOf(LocalDate.now(clock.withZone(ZoneId.systemDefault())), firstDay)
        val habitDates = allHabits.flatMap { habit -> habit.entries.filterValues { it > 0 }.keys }.toSet()
        val finishedDates = records.map { it.completedAt.atZone(ZoneId.systemDefault()).toLocalDate() }
        NestFacts(
            tasksFinished = records.size,
            backedUp = current.backedUp || current.lastBackupAt != null,
            habitKeptFourWeeks = allHabits.any { it.overview(thisWeek, firstDay).inARow >= BUNTING_WEEKS },
            remindersSet = openAndDone.sumOf { it.reminders.size },
            tagsMade = allTags.size,
            voiceUsed = current.voiceUsed,
            habitWeeksMet = allHabits.maxOfOrNull { it.overview(thisWeek, firstDay).weeksMet } ?: 0,
            habitDays = habitDates.size,
            activeWeeks = (habitDates + finishedDates).map { weekStartOf(it, firstDay) }.toSet().size,
            subtasksDone = openAndDone.sumOf { task -> task.subtasks.count { it.isCompleted } },
        )
    }.distinctUntilChanged()

    /** Starts saving what gets earned. Called once, when the app starts. */
    fun start(scope: CoroutineScope) {
        scope.launch {
            combine(facts(), settings.settings) { facts, current -> facts to current }
                .collect { (facts, current) -> saveNew(facts, current) }
        }
    }

    private suspend fun saveNew(facts: NestFacts, current: AppSettings) {
        val earned = earnedNestItems(facts).map(NestItem::id).toSet()
        if (!current.nestUnlocked.containsAll(earned)) {
            settings.setNestUnlocked(current.nestUnlocked + earned)
        }
    }
}
