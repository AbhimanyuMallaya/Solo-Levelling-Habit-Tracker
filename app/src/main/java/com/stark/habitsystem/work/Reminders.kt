package com.stark.habitsystem.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.stark.habitsystem.MainActivity
import com.stark.habitsystem.R
import com.stark.habitsystem.data.AppDatabase
import com.stark.habitsystem.game.GameEngine
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object Reminders {
    const val CHANNEL_ID = "daily_quests"
    const val KIND_MORNING = "morning"
    const val KIND_EVENING = "evening"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL_ID, "Daily quests", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Morning briefing and evening warning about open quests"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Reads the player's settings and (re)schedules both reminders. Safe to call on every app open. */
    suspend fun scheduleAll(context: Context) {
        val player = AppDatabase.get(context).playerDao().get() ?: return
        val wm = WorkManager.getInstance(context)
        if (!player.remindersEnabled || !player.onboarded) {
            wm.cancelUniqueWork(workName(KIND_MORNING))
            wm.cancelUniqueWork(workName(KIND_EVENING))
            return
        }
        scheduleOne(context, KIND_MORNING, player.morningHour)
        scheduleOne(context, KIND_EVENING, player.eveningHour)
    }

    fun scheduleOne(context: Context, kind: String, hour: Int) {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayUntil(hour), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf("kind" to kind, "hour" to hour))
            .addTag("reminder")
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(workName(kind), ExistingWorkPolicy.REPLACE, request)
    }

    private fun workName(kind: String) = "reminder_$kind"

    /** Milliseconds until the next occurrence of [hour]:00 local time (always at least one minute away). */
    private fun delayUntil(hour: Int): Long {
        val now = LocalDateTime.now()
        var target = now.toLocalDate().atTime(LocalTime.of(hour.coerceIn(0, 23), 0))
        if (!target.isAfter(now.plusMinutes(1))) target = target.plusDays(1)
        return Duration.between(now, target).toMillis()
    }

    fun canNotify(context: Context): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }
}

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val kind = inputData.getString("kind") ?: Reminders.KIND_EVENING
        val hour = inputData.getInt("hour", if (kind == Reminders.KIND_MORNING) 8 else 21)

        val db = AppDatabase.get(ctx)
        val engine = GameEngine(db)
        engine.settle()

        val player = db.playerDao().get()
        if (player != null && player.remindersEnabled && player.onboarded) {
            val today = engine.currentDay(player.dayEndHour)
            val active = db.habitDao().getAll().filter { !it.archived && it.isActiveOn(today) }
            val comps = db.completionDao().getForDay(today)
            val remaining = active.count { h -> comps.none { it.habitId == h.id && it.cleared } }

            val (title, text) = if (kind == Reminders.KIND_MORNING) {
                "Daily quests have arrived" to when (active.size) {
                    0 -> "No quests scheduled today. Add one to keep levelling."
                    1 -> "1 quest awaits you today, ${player.name}."
                    else -> "${active.size} quests await you today, ${player.name}."
                }
            } else {
                val endLabel = "%02d:00".format(player.dayEndHour)
                when (remaining) {
                    0 -> "Daily quest cleared" to "Nothing left open. See you tomorrow."
                    1 -> "1 quest remaining" to "Clear it before $endLabel or take damage."
                    else -> "$remaining quests remaining" to "Clear them before $endLabel or take damage."
                }
            }
            if (kind == Reminders.KIND_MORNING || remaining > 0) notify(ctx, kind, title, text)
        }

        // Re-arm for tomorrow.
        Reminders.scheduleOne(ctx, kind, hour)
        return Result.success()
    }

    private fun notify(ctx: Context, kind: String, title: String, text: String) {
        if (!Reminders.canNotify(ctx)) return
        val intent = Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(ctx, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(ctx, Reminders.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setColor(0xFF4FA3FF.toInt())
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(if (kind == Reminders.KIND_MORNING) 1 else 2, notification)
        } catch (e: SecurityException) {
            // Permission revoked between the check and the call; nothing to do.
        }
    }
}
