package com.inhabit.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.inhabit.app.data.local.entity.FrozenReminderEntity
import com.inhabit.app.data.local.entity.QuietWindowEntity
import com.inhabit.app.data.local.entity.ShieldRuleEntity

@Database(
    entities = [
        HabitEntity::class,
        HabitLogEntity::class,
        HydrationEventEntity::class,
        SnoozeEventEntity::class,
        ShieldRuleEntity::class,
        FrozenReminderEntity::class,
        QuietWindowEntity::class,
    ],
    version = 7,
    exportSchema = true,
)
@TypeConverters(InhabitTypeConverters::class)
abstract class InhabitDatabase : RoomDatabase() {

    abstract fun inhabitDao(): InhabitDao

    abstract fun shieldRuleDao(): ShieldRuleDao

    abstract fun frozenReminderDao(): FrozenReminderDao

    abstract fun quietWindowDao(): QuietWindowDao

    companion object {
        @Volatile
        private var instance: InhabitDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `shield_rules` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `ruleType` TEXT NOT NULL,
                        `blockedPackagesCsv` TEXT NOT NULL,
                        `startTimeMinutes` INTEGER NOT NULL,
                        `endTimeMinutes` INTEGER NOT NULL,
                        `daysOfWeekMask` INTEGER NOT NULL,
                        `dailyLimitMinutes` INTEGER NOT NULL,
                        `linkedHabitId` INTEGER,
                        `isActive` INTEGER NOT NULL,
                        `gracePassUntilEpochMs` INTEGER NOT NULL,
                        `gracePassesUsedToday` INTEGER NOT NULL,
                        `gracePassDateKey` TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE IF EXISTS `focus_shields`")
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `frozen_reminders` (
                        `habitId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `subtitle` TEXT NOT NULL,
                        `colorTone` TEXT NOT NULL,
                        `strictness` TEXT NOT NULL,
                        `frequencyType` TEXT NOT NULL,
                        `queuedAtEpochMs` INTEGER NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `isTestTrigger` INTEGER NOT NULL,
                        PRIMARY KEY(`habitId`)
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `quiet_windows` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `iconKey` TEXT NOT NULL,
                        `startMinuteOfDay` INTEGER NOT NULL,
                        `endMinuteOfDay` INTEGER NOT NULL,
                        `daysOfWeekMask` INTEGER NOT NULL,
                        `afterWindowPolicy` TEXT NOT NULL,
                        `isEnabled` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                insertDefaultQuietWindowsV4Sql(db)
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `linkedParentHabitId` INTEGER")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `linkedDelayMinutes` INTEGER NOT NULL DEFAULT 10")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `linkedFallbackToStartTime` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `nextScheduledEpochMs` INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `routineRole` TEXT NOT NULL DEFAULT 'GENERAL'")
                db.execSQL(
                    """
                    UPDATE `habits` SET `routineRole` = CASE
                        WHEN `iconKey` = 'WATER' OR `frequencyType` = 'INTERVAL' OR LOWER(`title`) LIKE '%hydrat%' OR LOWER(`title`) LIKE '%water%' THEN 'HYDRATION'
                        WHEN LOWER(`title`) LIKE '%wake%' OR LOWER(`title`) LIKE '%morning rise%' OR LOWER(`title`) LIKE '%get up%' THEN 'WAKE_UP'
                        WHEN `iconKey` = 'SLEEP' OR LOWER(`title`) LIKE '%sleep%' OR LOWER(`title`) LIKE '%bedtime%' OR LOWER(`title`) LIKE '%wind down%' OR LOWER(`title`) LIKE '%wind-down%' THEN 'SLEEP'
                        ELSE 'GENERAL'
                    END
                    """.trimIndent(),
                )
                db.execSQL("ALTER TABLE `habit_logs` ADD COLUMN `scheduledMinuteOfDay` INTEGER")
                db.execSQL("ALTER TABLE `habit_logs` ADD COLUMN `actualCompletedEpochMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `habit_logs` ADD COLUMN `snoozeCount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `habit_logs` ADD COLUMN `driftMinutes` INTEGER")
                db.execSQL("UPDATE `habit_logs` SET `actualCompletedEpochMs` = `updatedAt` WHERE `isCompleted` = 1 AND `actualCompletedEpochMs` = 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `hydration_events` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `habitId` INTEGER NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `timestampEpochMs` INTEGER NOT NULL,
                        `snoozeCount` INTEGER NOT NULL,
                        FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_hydration_events_habitId_dateKey` ON `hydration_events` (`habitId`, `dateKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_hydration_events_dateKey` ON `hydration_events` (`dateKey`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `snooze_events` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `habitId` INTEGER NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `count` INTEGER NOT NULL,
                        `lastSnoozedEpochMs` INTEGER NOT NULL,
                        FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_snooze_events_habitId_dateKey` ON `snooze_events` (`habitId`, `dateKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_snooze_events_dateKey` ON `snooze_events` (`dateKey`)")
            }
        }

        val MIGRATION_6_7: Migration = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `quiet_windows` ADD COLUMN `sortOrder` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `quiet_windows` SET `sortOrder` = `id`")
            }
        }

        private fun insertDefaultQuietWindowsV4Sql(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                INSERT INTO `quiet_windows` (`name`, `iconKey`, `startMinuteOfDay`, `endMinuteOfDay`, `daysOfWeekMask`, `afterWindowPolicy`, `isEnabled`)
                SELECT 'Sleep', 'bedtime', 1410, 420, 127, 'DROP', 0
                WHERE NOT EXISTS (SELECT 1 FROM `quiet_windows` WHERE `name` = 'Sleep')
                """.trimIndent(),
            )
            db.execSQL(
                """
                INSERT INTO `quiet_windows` (`name`, `iconKey`, `startMinuteOfDay`, `endMinuteOfDay`, `daysOfWeekMask`, `afterWindowPolicy`, `isEnabled`)
                SELECT 'College', 'school', 540, 960, 31, 'HOLD_AND_RESUME', 0
                WHERE NOT EXISTS (SELECT 1 FROM `quiet_windows` WHERE `name` = 'College')
                """.trimIndent(),
            )
        }

        private fun insertDefaultQuietWindowsV7Sql(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                INSERT INTO `quiet_windows` (`name`, `iconKey`, `startMinuteOfDay`, `endMinuteOfDay`, `daysOfWeekMask`, `afterWindowPolicy`, `isEnabled`, `sortOrder`)
                SELECT 'Sleep', 'bedtime', 1410, 420, 127, 'DROP', 0, 0
                WHERE NOT EXISTS (SELECT 1 FROM `quiet_windows` WHERE `name` = 'Sleep')
                """.trimIndent(),
            )
            db.execSQL(
                """
                INSERT INTO `quiet_windows` (`name`, `iconKey`, `startMinuteOfDay`, `endMinuteOfDay`, `daysOfWeekMask`, `afterWindowPolicy`, `isEnabled`, `sortOrder`)
                SELECT 'College', 'school', 540, 960, 31, 'HOLD_AND_RESUME', 0, 1
                WHERE NOT EXISTS (SELECT 1 FROM `quiet_windows` WHERE `name` = 'College')
                """.trimIndent(),
            )
        }

        fun getInstance(context: Context): InhabitDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    InhabitDatabase::class.java,
                    "inhabit.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .addCallback(
                        object : Callback() {
                            override fun onCreate(db: SupportSQLiteDatabase) {
                                super.onCreate(db)
                                insertDefaultQuietWindowsV7Sql(db)
                            }
                        },
                    )
                    .build()
                    .also { instance = it }
            }
        }
    }
}
