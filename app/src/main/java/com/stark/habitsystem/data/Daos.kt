package com.stark.habitsystem.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerDao {
    @Query("SELECT * FROM player WHERE id = 1")
    fun observe(): Flow<Player?>

    @Query("SELECT * FROM player WHERE id = 1")
    suspend fun get(): Player?

    @Upsert
    suspend fun upsert(player: Player)
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE archived = 0 ORDER BY sortOrder, id")
    fun observeActive(): Flow<List<Habit>>

    @Query("SELECT * FROM habits ORDER BY sortOrder, id")
    suspend fun getAll(): List<Habit>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun getById(id: Long): Habit?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(habit: Habit): Long

    @Update
    suspend fun update(habit: Habit)

    @Delete
    suspend fun delete(habit: Habit)

    @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM habits")
    suspend fun maxSortOrder(): Int
}

@Dao
interface CompletionDao {
    @Query("SELECT * FROM completions WHERE day = :day")
    fun observeForDay(day: Long): Flow<List<Completion>>

    @Query("SELECT * FROM completions WHERE day = :day")
    suspend fun getForDay(day: Long): List<Completion>

    @Query("SELECT * FROM completions WHERE habitId = :habitId AND day = :day LIMIT 1")
    suspend fun get(habitId: Long, day: Long): Completion?

    @Upsert
    suspend fun upsert(completion: Completion)

    @Query("DELETE FROM completions WHERE habitId = :habitId")
    suspend fun deleteForHabit(habitId: Long)
}

@Dao
interface DayRecordDao {
    @Query("SELECT * FROM day_records WHERE day BETWEEN :from AND :to ORDER BY day")
    fun observeRange(from: Long, to: Long): Flow<List<DayRecord>>

    @Query("SELECT * FROM day_records WHERE day = :day")
    suspend fun get(day: Long): DayRecord?

    @Upsert
    suspend fun upsert(record: DayRecord)
}

@Dao
interface EventDao {
    @Query("SELECT * FROM events ORDER BY time DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<EventLog>>

    @Insert
    suspend fun insert(event: EventLog)
}
