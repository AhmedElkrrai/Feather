package com.elkrrai.feather.data.db

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Schema history: the app's database was started again at version 1 before the first release, with
 * everything the earlier versions had (tasks, tags and their links, reminders, completion history,
 * the counter columns, habits). The old migrations were dropped with them: there is no data from before
 * to carry over. From the first release on, every change is a new version with a migration, and
 * migrations never destroy what the person made. Exported schemas live in `app/schemas`.
 *
 * Version 2 adds the times and the Today settings of a habit (columns with defaults) and three tables for the stages of a habit (`habit_stages`,
 * `habit_goal_stages`, `habit_stage_log`); the automatic migration keeps every habit as it was.
 *
 * Version 3 gives each habit the look of its weekly leaf (a column with a default: the habits of version 2 get theirs when the app first lists them).
 *
 * Version 4 adds `habit_logs`, the single things logged for a habit that counts an amount (a new table; the amounts of version 3 become one log each when
 * the app first lists the habits).
 *
 * Version 5 adds `keepAfterCounted` to the habits (a column with a default: every habit leaves Today once it counts, as before).
 *
 * [ListEntity] stays: every task is kept in the Inbox list, see [INBOX_LIST_ID].
 *
 * Version 6 adds `habit_pauses`, the times a habit was paused or marked complete (a new table).
 */
@Database(
    entities = [
        TaskEntity::class,
        ListEntity::class,
        TagEntity::class,
        TaskTagCrossRef::class,
        ReminderEntity::class,
        CompletionEntity::class,
        HabitEntity::class,
        HabitGoalEntity::class,
        HabitEntryEntity::class,
        HabitStageEntity::class,
        HabitGoalStageEntity::class,
        HabitStageLogEntity::class,
        HabitLogEntity::class,
        HabitPauseEntity::class,
    ],
    version = 6,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4), AutoMigration(from = 4, to = 5), AutoMigration(from = 5, to = 6)],
)
abstract class FeatherDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun listDao(): ListDao
    abstract fun tagDao(): TagDao
    abstract fun reminderDao(): ReminderDao
    abstract fun completionDao(): CompletionDao
    abstract fun backupDao(): BackupDao
    abstract fun habitDao(): HabitDao

    companion object {
        const val NAME = "feather.db"
    }
}
