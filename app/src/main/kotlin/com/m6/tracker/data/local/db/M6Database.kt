package com.m6.tracker.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DailyLogEntity::class,
        StudySessionEntity::class,
        WalkSessionEntity::class,
        EarningEntryEntity::class,
        SleepSessionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class M6Database : RoomDatabase() {
    abstract fun m6Dao(): M6Dao

    companion object {
        @Volatile
        private var INSTANCE: M6Database? = null

        fun getInstance(context: Context): M6Database {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    M6Database::class.java,
                    "m6_database.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
