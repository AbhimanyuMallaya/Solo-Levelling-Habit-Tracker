package com.stark.habitsystem.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.DayOfWeek
import java.time.LocalDate

/** The five attributes a quest can train. */
enum class Stat(val label: String, val short: String) {
    STR("Strength", "STR"),
    VIT("Vitality", "VIT"),
    AGI("Agility", "AGI"),
    INT("Intelligence", "INT"),
    SEN("Sense", "SEN")
}

/** Difficulty drives XP, stat gain and the damage taken when the quest is missed. */
enum class Difficulty(val label: String, val xp: Int, val statGain: Int, val damage: Int) {
    EASY("Easy", 10, 1, 10),
    NORMAL("Normal", 25, 1, 15),
    HARD("Hard", 50, 2, 20),
    EXTREME("Extreme", 100, 3, 25)
}

enum class EventType { QUEST, CLEAR, LEVEL_UP, PENALTY, PENALTY_ZONE, TITLE, REST, SYSTEM }

@Entity(tableName = "player")
data class Player(
    @PrimaryKey val id: Int = 1,
    val name: String = "",
    val job: String = "None",
    val titleId: String = "awakened",
    val unlockedTitles: String = "awakened",
    val level: Int = 1,
    /** XP accumulated inside the current level. */
    val xp: Int = 0,
    val totalXp: Long = 0,
    val hp: Int = 100,
    val mp: Int = 50,
    /** Stats are fractional: each clear earns (difficulty gain ÷ sessions scheduled per week). */
    val str: Double = 10.0,
    val vit: Double = 10.0,
    val agi: Double = 10.0,
    val intel: Double = 10.0,
    val sen: Double = 10.0,
    val freePoints: Int = 0,
    val perfectDays: Int = 0,
    val perfectStreak: Int = 0,
    val bestPerfectStreak: Int = 0,
    val totalCompletions: Int = 0,
    val earlyCompletions: Int = 0,
    val lateCompletions: Int = 0,
    val penaltyZones: Int = 0,
    /** Epoch day of the last day whose misses have been settled. */
    val lastProcessedDay: Long,
    /** Hour (0-23) at which the game day rolls over. 4 means 03:59 still counts as yesterday. */
    val dayEndHour: Int = 0,
    val remindersEnabled: Boolean = true,
    val morningHour: Int = 8,
    val eveningHour: Int = 21,
    val onboarded: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun stat(s: Stat): Double = when (s) {
        Stat.STR -> str; Stat.VIT -> vit; Stat.AGI -> agi; Stat.INT -> intel; Stat.SEN -> sen
    }

    fun withStat(s: Stat, value: Double): Player = when (s) {
        Stat.STR -> copy(str = value)
        Stat.VIT -> copy(vit = value)
        Stat.AGI -> copy(agi = value)
        Stat.INT -> copy(intel = value)
        Stat.SEN -> copy(sen = value)
    }

    fun addStat(s: Stat, delta: Double): Player = withStat(s, (stat(s) + delta).coerceAtLeast(1.0))

    val unlockedTitleIds: List<String> get() = unlockedTitles.split(',').filter { it.isNotBlank() }
}

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val stat: Stat,
    val difficulty: Difficulty,
    /** How many taps complete the quest (1 for a simple checkbox, 8 for "8 glasses of water"). */
    val target: Int = 1,
    /** Bit 0 = Monday … bit 6 = Sunday. 127 = every day. */
    val daysMask: Int = 127,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val createdDay: Long,
    val archived: Boolean = false,
    val archivedDay: Long? = null,
    val sortOrder: Int = 0
) {
    fun isActiveOn(epochDay: Long): Boolean {
        if (epochDay < createdDay) return false
        if (archived && archivedDay != null && epochDay >= archivedDay) return false
        val dow = LocalDate.ofEpochDay(epochDay).dayOfWeek
        return daysMask and dayBit(dow) != 0
    }

    /** How many days a week this quest is scheduled (1..7). */
    val sessionsPerWeek: Int get() = Integer.bitCount(daysMask and EVERY_DAY).coerceAtLeast(1)

    companion object {
        fun dayBit(dow: DayOfWeek): Int = 1 shl (dow.value - 1)
        const val EVERY_DAY = 127
    }
}

@Entity(
    tableName = "completions",
    indices = [Index(value = ["habitId", "day"], unique = true), Index(value = ["day"])]
)
data class Completion(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val day: Long,
    val count: Int = 0,
    val done: Boolean = false,
    val rested: Boolean = false,
    val xpEarned: Int = 0,
    val statGained: Double = 0.0,
    val completedAt: Long? = null
) {
    val cleared: Boolean get() = done || rested
}

/** One row per settled (or cleared) day, for the history view. */
@Entity(tableName = "day_records")
data class DayRecord(
    @PrimaryKey val day: Long,
    val active: Int,
    val done: Int,
    val perfect: Boolean,
    val bonusXp: Int = 0,
    val damage: Int = 0
)

@Entity(tableName = "events", indices = [Index(value = ["time"])])
data class EventLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val time: Long,
    val type: EventType,
    val message: String,
    val xpDelta: Int = 0
)
