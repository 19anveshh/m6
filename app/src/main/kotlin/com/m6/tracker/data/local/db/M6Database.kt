package com.m6.tracker.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        DailyLogEntity::class,
        StudySessionEntity::class,
        WalkSessionEntity::class,
        EarningEntryEntity::class,
        SleepSessionEntity::class,
        ChecklistTemplateEntity::class,
        DailyTickEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class M6Database : RoomDatabase() {
    abstract fun m6Dao(): M6Dao

    companion object {
        @Volatile
        private var INSTANCE: M6Database? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `checklist_templates` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `isArchived` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_ticks` (
                        `logicalDate` TEXT NOT NULL,
                        `tickKey` TEXT NOT NULL,
                        `completed` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`logicalDate`, `tickKey`),
                        FOREIGN KEY(`logicalDate`) REFERENCES `daily_logs`(`logicalDate`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_daily_ticks_logicalDate` ON `daily_ticks` (`logicalDate`)"
                )
            }
        }

        fun getInstance(context: Context): M6Database {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    M6Database::class.java,
                    "m6_database.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
