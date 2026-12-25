package com.spacemishka.app.amateurfunktraining.core.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * Plant die taegliche Lern-Erinnerung (WorkManager) und legt den Notification-Channel an.
 *
 * Der Schalter in den Einstellungen (`AppSettings.dailyReminderEnabled`) ist die einzige
 * Quelle der Wahrheit: [sync] wird beim Start der App und beim Umschalten aufgerufen und
 * enqueued bzw. entfernt die eindeutige Periodenarbeit.
 */
object DailyReminderScheduler {

    const val WORK_NAME = "daily_learning_reminder"
    const val WORK_NAME_TEST = "daily_learning_reminder_test"
    const val CHANNEL_ID = "daily_learning_reminder"
    const val NOTIFICATION_ID = 4201

    /** Uhrzeit der Erinnerung (lokale Zeit). */
    val REMINDER_TIME: LocalTime = LocalTime.of(19, 0)

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Tägliche Lern-Erinnerung",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Erinnert einmal am Tag ans Lernen (abschaltbar in den Einstellungen)."
        }
        manager.createNotificationChannel(channel)
    }

    /** Schaltet die Erinnerung ein oder aus – passend zum Einstellungsschalter. */
    fun sync(context: Context, enabled: Boolean) {
        if (!enabled) {
            cancel(context)
            return
        }
        ensureChannel(context)
        val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delayUntilNextReminder(), TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    /** Postet die Erinnerung sofort (Test-Knopf in den Einstellungen). */
    fun runNow(context: Context) {
        ensureChannel(context)
        val request = OneTimeWorkRequestBuilder<DailyReminderWorker>()
            .setInputData(workDataOf(DailyReminderWorker.KEY_FORCE to true))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NAME_TEST,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    /** Millisekunden bis zur naechsten Erinnerung (heute [REMINDER_TIME], sonst morgen). */
    internal fun delayUntilNextReminder(now: LocalDateTime = LocalDateTime.now()): Long {
        var target = now.with(REMINDER_TIME).withSecond(0).withNano(0)
        if (!target.isAfter(now)) target = target.plusDays(1)
        return Duration.between(now, target).toMillis()
    }
}
