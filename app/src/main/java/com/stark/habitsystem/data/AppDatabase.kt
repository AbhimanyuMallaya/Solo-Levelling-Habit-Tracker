package com.stark.habitsystem.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Player::class, Habit::class, Completion::class, DayRecord::class, EventLog::class],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun playerDao(): PlayerDao
    abstract fun habitDao(): HabitDao
    abstract fun completionDao(): CompletionDao
    abstract fun dayRecordDao(): DayRecordDao
    abstract fun eventDao(): EventDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "habit_system.db")
                .fallbackToDestructiveMigration()
                .build()
                .also { instance = it }
        }
    }
}
