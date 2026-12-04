package com.stark.habitsystem.game

import com.stark.habitsystem.data.Difficulty
import com.stark.habitsystem.data.Habit
import com.stark.habitsystem.data.Player
import com.stark.habitsystem.data.Stat
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

enum class Rank(val letter: String, val minLevel: Int, val title: String) {
    E("E", 1, "Novice"),
    D("D", 5, "Initiate"),
    C("C", 10, "Adept"),
    B("B", 20, "Veteran"),
    A("A", 30, "Elite"),
    S("S", 40, "Sovereign");

    val next: Rank? get() = entries.getOrNull(ordinal + 1)

    companion object {
        fun forLevel(level: Int): Rank = entries.last { level >= it.minLevel }
    }
}

/** All tunable numbers live here. Change a value, rebuild, done. */
object GameRules {
    /** Free stat points per level-up. Kept low so earned points dominate. */
    const val POINTS_PER_LEVEL = 1
    const val CLEAR_BONUS_RATE = 0.25
    const val CLEAR_MIN_BONUS = 20
    const val CLEAR_HP = 20
    const val CLEAR_MP = 10
    const val REST_COST = 30
    const val EARLY_HOUR = 8
    const val LATE_HOUR = 22

    /** XP needed to move from [level] to level + 1. */
    fun xpForLevel(level: Int): Int = 50 + 25 * level + 5 * level * level

    fun streakMultiplier(streak: Int): Double = when {
        streak >= 100 -> 2.0
        streak >= 30 -> 1.5
        streak >= 7 -> 1.25
        else -> 1.0
    }

    fun maxHp(vit: Double): Int = 100 + (2.0 * (vit - 10.0)).coerceAtLeast(0.0).toInt()
    fun maxMp(intel: Double): Int = 50 + (2.0 * (intel - 10.0)).coerceAtLeast(0.0).toInt()

    /** SEN: +0.5% quest XP per point above 10, capped at +50%. */
    fun senXpBonus(sen: Double): Double = min(0.5, 0.005 * (sen - 10.0).coerceAtLeast(0.0))

    /** STR: +1% Daily Clear bonus per point above 10, capped at +50%. */
    fun strClearBonus(str: Double): Double = min(0.5, 0.01 * (str - 10.0).coerceAtLeast(0.0))

    /** AGI: -1% penalty damage per point above 10, capped at -50%. */
    fun agiDamageReduction(agi: Double): Double = min(0.5, 0.01 * (agi - 10.0).coerceAtLeast(0.0))

    fun questXp(difficulty: Difficulty, streakAfter: Int, sen: Double): Int =
        (difficulty.xp * streakMultiplier(streakAfter) * (1.0 + senXpBonus(sen))).roundToInt()

    /** XP the player would get for completing [habit] right now. */
    fun previewXp(habit: Habit, player: Player): Int = questXp(habit.difficulty, habit.streak + 1, player.sen)

    /**
     * Stat points earned by one clear: the difficulty's weekly gain spread over the sessions scheduled that week.
     * Gym Mon–Fri on Hard (+2/week) pays +0.4 STR per workout; 4 of 5 done = +1.6.
     */
    fun statGainPerClear(habit: Habit): Double = habit.difficulty.statGain.toDouble() / habit.sessionsPerWeek

    fun clearBonus(baseXpSum: Int, str: Double): Int =
        maxOf(CLEAR_MIN_BONUS, (baseXpSum * CLEAR_BONUS_RATE * (1.0 + strClearBonus(str))).roundToInt())

    fun damage(raw: Int, agi: Double): Int = (raw * (1.0 - agiDamageReduction(agi))).roundToInt()

    /** "0.4", "0.14", "2" — compact formatting for stat deltas. */
    fun fmtGain(value: Double): String {
        val v = abs(value)
        return when {
            v >= 10 || v == v.toLong().toDouble() -> v.toLong().toString()
            v >= 1 -> String.format(java.util.Locale.US, "%.1f", v).trimEnd('0').trimEnd('.')
            else -> String.format(java.util.Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
        }
    }

    /** Stat display with one decimal, e.g. "12.4". */
    fun fmtStat(value: Double): String = String.format(java.util.Locale.US, "%.1f", value)
}

data class TitleDef(val id: String, val name: String, val requirement: String) {
    fun isUnlocked(player: Player, habits: List<Habit>): Boolean {
        val bestStreak = habits.maxOfOrNull { it.bestStreak } ?: 0
        return when (id) {
            "awakened" -> true
            "early_bird" -> player.earlyCompletions >= 10
            "night_owl" -> player.lateCompletions >= 10
            "streak_keeper" -> bestStreak >= 7
            "iron_will" -> bestStreak >= 30
            "unbreakable" -> bestStreak >= 100
            "perfectionist" -> player.bestPerfectStreak >= 7
            "relentless" -> player.perfectDays >= 30
            "grinder" -> player.totalCompletions >= 250
            "survivor" -> player.penaltyZones >= 1
            "ascendant" -> player.level >= 20
            "monarch" -> player.level >= 40
            else -> false
        }
    }
}

object Titles {
    val all: List<TitleDef> = listOf(
        TitleDef("awakened", "Awakened", "Starting title"),
        TitleDef("early_bird", "Early Bird", "10 quests cleared before 08:00"),
        TitleDef("night_owl", "Night Owl", "10 quests cleared after 22:00"),
        TitleDef("streak_keeper", "Streak Keeper", "Any quest streak of 7"),
        TitleDef("iron_will", "Iron Will", "Any quest streak of 30"),
        TitleDef("unbreakable", "Unbreakable", "Any quest streak of 100"),
        TitleDef("perfectionist", "Perfectionist", "7 Daily Clears in a row"),
        TitleDef("relentless", "Relentless", "30 Daily Clears in total"),
        TitleDef("grinder", "Grinder", "250 quests cleared"),
        TitleDef("survivor", "Survivor", "Survive a Penalty Zone"),
        TitleDef("ascendant", "Ascendant", "Reach Level 20"),
        TitleDef("monarch", "Monarch", "Reach Level 40")
    )

    fun byId(id: String): TitleDef = all.firstOrNull { it.id == id } ?: all.first()
}

/** The System speaks in short, flat, certain sentences. Original lines; pick deterministically by level or day. */
object SystemVoice {
    private val levelLines = listOf(
        "The System does not reward intention. Only action.",
        "Most people quit here. You did not.",
        "Yesterday's version of you would not recognize this number.",
        "Strength you earn cannot be taken from you.",
        "A level is a receipt, not a gift.",
        "You were not chosen. You showed up.",
        "Talent waits for a mood. You did not wait.",
        "Nobody is watching. You trained anyway. That is the whole point.",
        "The gap between you and who you were is now measurable.",
        "Discipline is just remembering what you want.",
        "One more day. That is all it has ever been.",
        "You are becoming difficult to stop.",
        "The weak version of you is gone. It did not leave a note.",
        "This is not luck. Luck does not compound.",
        "Rest if you must. Do not retreat.",
        "Your streaks are the only honest biography you have.",
        "Every clear was a vote. The count is in.",
        "Hard things are quieter now. That is what levels feel like.",
        "Keep the promise you made to yourself at midnight.",
        "The System has updated its estimate of you."
    )

    private val rankLines = mapOf(
        Rank.E to "You have been awakened. Everything from here is earned.",
        Rank.D to "You are no longer the weakest in the room.",
        Rank.C to "Consistency is now your weapon.",
        Rank.B to "Others start. You continue.",
        Rank.A to "Few reach this far. Fewer stay.",
        Rank.S to "There is no one left to compare yourself to."
    )

    private val clearLines = listOf(
        "Every quest cleared. The day belongs to you.",
        "A perfect day. Stack another tomorrow.",
        "Zero misses. The System has nothing to deduct.",
        "You finished what you started. Rare.",
        "Full clear. Your future self just got stronger."
    )

    private val penaltyLines = listOf(
        "The System forgives nothing and forgets nothing. Begin again.",
        "A missed day is data. Act on it.",
        "Damage taken. Still standing. Clear today's quests."
    )

    fun forLevel(level: Int): String = levelLines[(level * 7) % levelLines.size]
    fun forRank(rank: Rank): String = rankLines[rank] ?: rankLines.getValue(Rank.E)
    fun forClear(day: Long): String = clearLines[(day % clearLines.size).toInt()]
    fun forPenalty(seed: Int): String = penaltyLines[seed.mod(penaltyLines.size)]
}

/** Starter quests offered during onboarding. The user picks any subset. */
data class PresetQuest(val name: String, val stat: Stat, val difficulty: Difficulty, val target: Int = 1)

object Presets {
    val all: List<PresetQuest> = listOf(
        PresetQuest("Gym / workout", Stat.STR, Difficulty.HARD),
        PresetQuest("Run or walk 5 km", Stat.AGI, Difficulty.NORMAL),
        PresetQuest("Drink water", Stat.VIT, Difficulty.EASY, target = 8),
        PresetQuest("Read 20 pages", Stat.INT, Difficulty.NORMAL),
        PresetQuest("Deep work 1 hour", Stat.INT, Difficulty.HARD),
        PresetQuest("Meditate 10 min", Stat.SEN, Difficulty.EASY),
        PresetQuest("Journal", Stat.SEN, Difficulty.EASY),
        PresetQuest("Sleep by 11 PM", Stat.VIT, Difficulty.NORMAL),
        PresetQuest("No junk food", Stat.VIT, Difficulty.HARD),
        PresetQuest("Stretch 10 min", Stat.AGI, Difficulty.EASY),
        PresetQuest("Cold shower", Stat.STR, Difficulty.HARD),
        PresetQuest("Learn something new", Stat.INT, Difficulty.NORMAL)
    )
}
