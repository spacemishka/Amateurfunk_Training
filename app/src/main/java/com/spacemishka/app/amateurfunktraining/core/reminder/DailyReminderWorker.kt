package com.spacemishka.app.amateurfunktraining.core.reminder

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.spacemishka.app.amateurfunktraining.MainActivity
import com.spacemishka.app.amateurfunktraining.R
import com.spacemishka.app.amateurfunktraining.core.data.SharedPrefSettingsRepository
import com.spacemishka.app.amateurfunktraining.core.data.SqliteProgressRepository
import java.time.LocalDate

/**
 * Taegliche Erinnerung: laeuft einmal pro Tag (WorkManager) und postet eine Notification,
 * wenn die Erinnerung in den Einstellungen aktiv ist und heute noch nicht gelernt wurde.
 */
class DailyReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        // "Jetzt testen" aus den Einstellungen: Schalter/Datum ignorieren.
        val force = inputData.getBoolean(KEY_FORCE, false)

        if (!force) {
            // Schalter in den Einstellungen: aus -> nichts tun (und auch nichts planen).
            val settings = SharedPrefSettingsRepository(context).settingsFlow.value
            if (!settings.dailyReminderEnabled) return Result.success()

            val (lastPracticeDate, _) = SqliteProgressRepository(context).getStreakData()
            // Heute schon gelernt -> keine Erinnerung noetig.
            if (lastPracticeDate == LocalDate.now().toString()) return Result.success()
        }

        // Systemweit blockierte Benachrichtigungen respektieren.
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return Result.success()

        val streak = SqliteProgressRepository(context).getStreakData().second
        showNotification(context, streak, isTest = force)
        return Result.success()
    }

    companion object {
        /** Eingabeflag fuer den Test-Knopf in den Einstellungen. */
        const val KEY_FORCE = "force"
    }

    private fun showNotification(context: Context, streak: Int, isTest: Boolean = false) {
        DailyReminderScheduler.ensureChannel(context)

        val text = if (isTest) {
            "Test-Erinnerung. Deine Serie: $streak ${if (streak == 1) "Tag" else "Tage"}."
        } else if (streak > 0) {
            "Deine Serie: $streak ${if (streak == 1) "Tag" else "Tage"}. Ein paar Fragen halten sie am Leben."
        } else {
            "Ein paar Fragen heute – dann startet deine Lern-Serie."
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, DailyReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_reminder)
            .setContentTitle("Zeit für Amateurfunk-Training")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context)
            .notify(DailyReminderScheduler.NOTIFICATION_ID, notification)
    }
}
