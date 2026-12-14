package com.elkrrai.feather.data.db

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Schema history: the database was started again at version 1 for the first release, with everything the earlier versions had, in a new
 * file (see [FeatherDatabase.NAME]) so that an older one, restored by the phone's own backup, is left alone. From this release on,
 * every change is a new version with a migration, and migrations never destroy what the person made. Exported schemas live in
 * `app/schemas`.
 *
 * [ListEntity] stays: every task is kept in the Inbox list, see [INBOX_LIST_ID].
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
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
    exportSchema = true,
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
        const val NAME = "feather-1.db"
    }
}
