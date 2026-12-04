package com.stark.habitsystem.game

import androidx.room.withTransaction
import com.stark.habitsystem.data.AppDatabase
import com.stark.habitsystem.data.Completion
import com.stark.habitsystem.data.DayRecord
import com.stark.habitsystem.data.EventLog
import com.stark.habitsystem.data.EventType
import com.stark.habitsystem.data.Habit
import com.stark.habitsystem.data.Player
import com.stark.habitsystem.data.Stat
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.max

/** Things the UI should celebrate (or mourn) with an overlay. */
sealed class GameEvent {
    data class LevelUp(val from: Int, val to: Int, val newRank: Rank, val rankUp: Boolean, val pointsGained: Int) : GameEvent()
    data class DailyClear(val bonusXp: Int) : GameEvent()
    data class TitleUnlocked(val title: TitleDef) : GameEvent()
    data class Settled(val daysProcessed: Int, val missed: Int, val damage: Int) : GameEvent()
    data class PenaltyZone(val newLevel: Int) : GameEvent()
}

/**
 * All game logic. Every public function runs in one Room transaction so the player,
 * quest and completion rows can never disagree.
 */
class GameEngine(
    private val db: AppDatabase,
    /** Injectable for tests; production uses the device clock. */
    private val clock: () -> LocalDateTime = { LocalDateTime.now() }
) {

    private val players get() = db.playerDao()
    private val habits get() = db.habitDao()
    private val completions get() = db.completionDao()
    private val records get() = db.dayRecordDao()
    private val events get() = db.eventDao()

    // ---------------------------------------------------------------- time

    fun currentDay(dayEndHour: Int, now: LocalDateTime = clock()): Long =
        now.minusHours(dayEndHour.toLong()).toLocalDate().toEpochDay()

    private fun hourOf(millis: Long): Int =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).hour

    // ---------------------------------------------------------------- player

    suspend fun ensurePlayer(): Player = db.withTransaction {
        players.get() ?: Player(lastProcessedDay = currentDay(0) - 1).also { players.upsert(it) }
    }

    suspend fun completeOnboarding(name: String, job: String, presets: List<PresetQuest>) = db.withTransaction {
        val p = players.get() ?: return@withTransaction
        val today = currentDay(p.dayEndHour)
        players.upsert(p.copy(name = name.trim().ifBlank { "Player" }, job = job.trim().ifBlank { "None" }, onboarded = true, lastProcessedDay = today - 1))
        var order = habits.maxSortOrder()
        presets.forEach { preset ->
            order += 1
            habits.insert(Habit(name = preset.name, stat = preset.stat, difficulty = preset.difficulty, target = preset.target, createdDay = today, sortOrder = order))
        }
        log(today, EventType.SYSTEM, "You have been awakened. Daily quests are now active.")
    }

    suspend fun updateProfile(name: String, job: String, titleId: String) = db.withTransaction {
        val p = players.get() ?: return@withTransaction
        val title = if (titleId in p.unlockedTitleIds) titleId else p.titleId
        players.upsert(p.copy(name = name.trim().ifBlank { p.name }, job = job.trim().ifBlank { "None" }, titleId = title))
    }

    suspend fun updateSettings(dayEndHour: Int, remindersEnabled: Boolean, morningHour: Int, eveningHour: Int) = db.withTransaction {
        val p = players.get() ?: return@withTransaction
        players.upsert(p.copy(dayEndHour = dayEndHour.coerceIn(0, 12), remindersEnabled = remindersEnabled, morningHour = morningHour.coerceIn(0, 23), eveningHour = eveningHour.coerceIn(0, 23)))
    }

    suspend fun allocatePoint(stat: Stat) = db.withTransaction {
        val p = players.get() ?: return@withTransaction
        if (p.freePoints <= 0) return@withTransaction
        players.upsert(p.addStat(stat, 1.0).copy(freePoints = p.freePoints - 1))
    }

    // ---------------------------------------------------------------- quests

    suspend fun saveHabit(habit: Habit): Long = db.withTransaction {
        if (habit.id == 0L) {
            habits.insert(habit.copy(sortOrder = habits.maxSortOrder() + 1))
        } else {
            habits.update(habit)
            habit.id
        }
    }

    suspend fun archiveHabit(id: Long) = db.withTransaction {
        val h = habits.getById(id) ?: return@withTransaction
        val p = players.get() ?: return@withTransaction
        habits.update(h.copy(archived = true, archivedDay = currentDay(p.dayEndHour)))
    }

    suspend fun deleteHabit(id: Long) = db.withTransaction {
        val h = habits.getById(id) ?: return@withTransaction
        completions.deleteForHabit(id)
        habits.delete(h)
    }

    /** One tap on a quest. Returns the events to show. */
    suspend fun increment(habitId: Long): List<GameEvent> = db.withTransaction {
        val out = mutableListOf<GameEvent>()
        settleUnsettledDays(out)
        var p = players.get() ?: return@withTransaction out
        val h = habits.getById(habitId) ?: return@withTransaction out
        val today = currentDay(p.dayEndHour)
        val c = completions.get(habitId, today) ?: Completion(habitId = habitId, day = today)
        if (c.cleared) return@withTransaction out

        val newCount = c.count + 1
        if (newCount < h.target) {
            completions.upsert(c.copy(count = newCount))
            return@withTransaction out
        }

        // Quest cleared.
        val now = System.currentTimeMillis()
        val streakAfter = h.streak + 1
        val xp = GameRules.questXp(h.difficulty, streakAfter, p.sen)
        val gain = GameRules.statGainPerClear(h)
        completions.upsert(c.copy(count = newCount, done = true, xpEarned = xp, statGained = gain, completedAt = now))
        habits.update(h.copy(streak = streakAfter, bestStreak = max(h.bestStreak, streakAfter)))

        val hour = hourOf(now)
        p = p.addStat(h.stat, gain).copy(
            totalCompletions = p.totalCompletions + 1,
            earlyCompletions = p.earlyCompletions + if (hour < GameRules.EARLY_HOUR) 1 else 0,
            lateCompletions = p.lateCompletions + if (hour >= GameRules.LATE_HOUR) 1 else 0
        )
        p = addXp(p, xp, out)
        log(today, EventType.QUEST, "${h.name} cleared · +${GameRules.fmtGain(gain)} ${h.stat.short}", xp)

        p = maybeAwardClear(p, today, out)
        p = checkTitles(p, out)
        players.upsert(p)
        out
    }

    /** Un-tap a quest (same day only). Reverses XP, stat gain and the clear bonus if needed. */
    suspend fun decrement(habitId: Long): List<GameEvent> = db.withTransaction {
        val out = mutableListOf<GameEvent>()
        settleUnsettledDays(out)
        var p = players.get() ?: return@withTransaction out
        val h = habits.getById(habitId) ?: return@withTransaction out
        val today = currentDay(p.dayEndHour)
        val c = completions.get(habitId, today) ?: return@withTransaction out
        if (c.rested) return@withTransaction out

        if (c.done) {
            p = revertClearIfNeeded(p, today)
            p = removeXp(p, c.xpEarned).addStat(h.stat, -c.statGained).copy(totalCompletions = (p.totalCompletions - 1).coerceAtLeast(0))
            habits.update(h.copy(streak = (h.streak - 1).coerceAtLeast(0)))
            completions.upsert(c.copy(count = (h.target - 1).coerceAtLeast(0), done = false, xpEarned = 0, statGained = 0.0, completedAt = null))
            log(today, EventType.QUEST, "${h.name} un-cleared", -c.xpEarned)
            players.upsert(p)
        } else if (c.count > 0) {
            completions.upsert(c.copy(count = c.count - 1))
        }
        out
    }

    /** Spend MP to rest a quest today (keeps the streak, no XP). Tapping again refunds. */
    suspend fun toggleRest(habitId: Long): List<GameEvent> = db.withTransaction {
        val out = mutableListOf<GameEvent>()
        settleUnsettledDays(out)
        var p = players.get() ?: return@withTransaction out
        val h = habits.getById(habitId) ?: return@withTransaction out
        val today = currentDay(p.dayEndHour)
        val c = completions.get(habitId, today) ?: Completion(habitId = habitId, day = today)
        if (c.done) return@withTransaction out

        if (c.rested) {
            p = revertClearIfNeeded(p, today)
            completions.upsert(c.copy(rested = false))
            p = p.copy(mp = (p.mp + GameRules.REST_COST).coerceAtMost(GameRules.maxMp(p.intel)))
            log(today, EventType.REST, "Rest cancelled on ${h.name} · +${GameRules.REST_COST} MP")
        } else {
            if (p.mp < GameRules.REST_COST) return@withTransaction out
            completions.upsert(c.copy(rested = true))
            p = p.copy(mp = p.mp - GameRules.REST_COST)
            log(today, EventType.REST, "Rested ${h.name} · −${GameRules.REST_COST} MP · streak kept")
            p = maybeAwardClear(p, today, out)
        }
        players.upsert(p)
        out
    }

    // ---------------------------------------------------------------- day settlement

    /** Settles every day between the last processed one and yesterday. Call on app open and from workers. */
    suspend fun settle(): List<GameEvent> = db.withTransaction {
        val out = mutableListOf<GameEvent>()
        settleUnsettledDays(out)
        out
    }

    /** Must run inside a transaction. Every quest action calls this first so past days are closed before today changes. */
    private suspend fun settleUnsettledDays(out: MutableList<GameEvent>) {
        var p = players.get() ?: return
        val today = currentDay(p.dayEndHour)
        if (p.lastProcessedDay >= today - 1) return

        val allHabits = habits.getAll().associateBy { it.id }.toMutableMap()
        var missedTotal = 0
        var damageTotal = 0
        var days = 0

        var day = p.lastProcessedDay + 1
        while (day < today) {
            val active = allHabits.values.filter { it.isActiveOn(day) }
            val existing = records.get(day)
            if (active.isEmpty()) {
                records.upsert(existing ?: DayRecord(day, 0, 0, false))
                day++
                continue
            }
            val comps = completions.getForDay(day).associateBy { it.habitId }
            var done = 0
            var rawDamage = 0
            var missed = 0
            active.forEach { h ->
                val c = comps[h.id]
                if (c != null && c.cleared) {
                    done++
                } else {
                    missed++
                    rawDamage += h.difficulty.damage
                    if (h.streak != 0) {
                        val reset = h.copy(streak = 0)
                        habits.update(reset)
                        allHabits[h.id] = reset
                    }
                }
            }
            val perfect = existing?.perfect ?: false
            if (!perfect) p = p.copy(perfectStreak = 0)

            val dmg = GameRules.damage(rawDamage, p.agi)
            if (dmg > 0) {
                p = p.copy(hp = p.hp - dmg)
                log(day, EventType.PENALTY, "$missed quest${if (missed == 1) "" else "s"} missed · −$dmg HP")
                if (p.hp <= 0) {
                    val newLevel = max(1, p.level - 1)
                    p = p.copy(level = newLevel, xp = 0, hp = GameRules.maxHp(p.vit), penaltyZones = p.penaltyZones + 1)
                    out += GameEvent.PenaltyZone(newLevel)
                    log(day, EventType.PENALTY_ZONE, "HP reached 0. Penalty Zone: level reduced to $newLevel.")
                }
            }
            records.upsert(DayRecord(day, active.size, done, perfect, existing?.bonusXp ?: 0, dmg))
            missedTotal += missed
            damageTotal += dmg
            days++
            day++
        }

        p = p.copy(lastProcessedDay = today - 1)
        p = checkTitles(p, out)
        players.upsert(p)
        if (days > 0 && (missedTotal > 0 || out.isNotEmpty())) out.add(0, GameEvent.Settled(days, missedTotal, damageTotal))
    }

    // ---------------------------------------------------------------- helpers

    private suspend fun activeHabitsOn(day: Long): List<Habit> = habits.getAll().filter { it.isActiveOn(day) }

    private suspend fun maybeAwardClear(player: Player, today: Long, out: MutableList<GameEvent>): Player {
        var p = player
        val active = activeHabitsOn(today)
        if (active.isEmpty()) return p
        val comps = completions.getForDay(today).associateBy { it.habitId }
        val allCleared = active.all { comps[it.id]?.cleared == true }
        val existing = records.get(today)
        if (!allCleared || existing?.perfect == true) {
            records.upsert(DayRecord(today, active.size, active.count { comps[it.id]?.cleared == true }, existing?.perfect ?: false, existing?.bonusXp ?: 0))
            return p
        }
        val baseSum = active.filter { comps[it.id]?.done == true }.sumOf { it.difficulty.xp }
        val bonus = GameRules.clearBonus(baseSum, p.str)
        p = addXp(p, bonus, out)
        val streak = p.perfectStreak + 1
        p = p.copy(
            perfectDays = p.perfectDays + 1,
            perfectStreak = streak,
            bestPerfectStreak = max(p.bestPerfectStreak, streak),
            hp = (p.hp + GameRules.CLEAR_HP).coerceAtMost(GameRules.maxHp(p.vit)),
            mp = (p.mp + GameRules.CLEAR_MP).coerceAtMost(GameRules.maxMp(p.intel))
        )
        records.upsert(DayRecord(today, active.size, active.size, true, bonus))
        out += GameEvent.DailyClear(bonus)
        log(today, EventType.CLEAR, "Daily Quest cleared · +${GameRules.CLEAR_HP} HP · +${GameRules.CLEAR_MP} MP", bonus)
        return p
    }

    private suspend fun revertClearIfNeeded(player: Player, today: Long): Player {
        val rec = records.get(today) ?: return player
        if (!rec.perfect) return player
        records.upsert(rec.copy(perfect = false, bonusXp = 0, done = (rec.done - 1).coerceAtLeast(0)))
        log(today, EventType.CLEAR, "Daily Clear revoked", -rec.bonusXp)
        return removeXp(player, rec.bonusXp).copy(
            perfectDays = (player.perfectDays - 1).coerceAtLeast(0),
            perfectStreak = (player.perfectStreak - 1).coerceAtLeast(0),
            hp = (player.hp - GameRules.CLEAR_HP).coerceAtLeast(1),
            mp = (player.mp - GameRules.CLEAR_MP).coerceAtLeast(0)
        )
    }

    private suspend fun addXp(player: Player, delta: Int, out: MutableList<GameEvent>): Player {
        if (delta <= 0) return player
        var xp = player.xp + delta
        var level = player.level
        var points = player.freePoints
        val from = level
        while (xp >= GameRules.xpForLevel(level)) {
            xp -= GameRules.xpForLevel(level)
            level++
            points += GameRules.POINTS_PER_LEVEL
        }
        if (level > from) {
            val newRank = Rank.forLevel(level)
            out += GameEvent.LevelUp(from, level, newRank, newRank != Rank.forLevel(from), (level - from) * GameRules.POINTS_PER_LEVEL)
            log(currentDay(player.dayEndHour), EventType.LEVEL_UP, "Level $from → $level · +${(level - from) * GameRules.POINTS_PER_LEVEL} stat points")
        }
        return player.copy(xp = xp, level = level, freePoints = points, totalXp = player.totalXp + delta)
    }

    private fun removeXp(player: Player, delta: Int): Player {
        if (delta <= 0) return player
        var xp = player.xp - delta
        var level = player.level
        var points = player.freePoints
        while (xp < 0 && level > 1) {
            level--
            xp += GameRules.xpForLevel(level)
            points -= GameRules.POINTS_PER_LEVEL
        }
        return player.copy(xp = xp.coerceAtLeast(0), level = level, freePoints = points.coerceAtLeast(0), totalXp = (player.totalXp - delta).coerceAtLeast(0))
    }

    private suspend fun checkTitles(player: Player, out: MutableList<GameEvent>): Player {
        val all = habits.getAll()
        val unlocked = player.unlockedTitleIds.toMutableList()
        Titles.all.forEach { t ->
            if (t.id !in unlocked && t.isUnlocked(player, all)) {
                unlocked += t.id
                out += GameEvent.TitleUnlocked(t)
                log(currentDay(player.dayEndHour), EventType.TITLE, "Title acquired: ${t.name}")
            }
        }
        return player.copy(unlockedTitles = unlocked.joinToString(","))
    }

    private suspend fun log(day: Long, type: EventType, message: String, xpDelta: Int = 0) {
        events.insert(EventLog(day = day, time = System.currentTimeMillis(), type = type, message = message, xpDelta = xpDelta))
    }
}
