package com.examready.app.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.examready.app.data.local.UserPreferencesDataStore
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object NotificationChannels {
    const val STUDY_CHANNEL_ID = "examready_study_reminders"

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                STUDY_CHANNEL_ID,
                "Study & Exam Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily study plan reminders, upcoming tests, and spaced-repetition checks."
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }
}

class StudyReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val prefs = UserPreferencesDataStore(applicationContext).preferences.first()
        if (!prefs.studyReminderEnabled) return Result.success()

        // Respect Quiet Hours (10 PM – 7 AM)
        val hour = LocalTime.now().hour
        if (prefs.quietHoursEnabled && (hour >= 22 || hour < 7)) {
            return Result.success()
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }

        NotificationChannels.ensureCreated(applicationContext)
        val notification = NotificationCompat.Builder(applicationContext, NotificationChannels.STUDY_CHANNEL_ID)
            .setSmallIcon(com.examready.app.R.drawable.ic_stat_examready)
            .setContentTitle("Time for your ExamReady session")
            .setContentText("Your next high-priority chapter is ready in your study plan.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(1001, notification)
        return Result.success()
    }
}

object ReminderScheduler {
    private const val WORK_NAME = "examready_daily_reminder"

    fun scheduleDaily(context: Context) {
        val request = PeriodicWorkRequestBuilder<StudyReminderWorker>(24, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    private const val RECALL_WORK_NAME = "examready_quick_recall"

    fun scheduleRecall(context: Context) {
        val request = PeriodicWorkRequestBuilder<RecallReminderWorker>(4, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            RECALL_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}

/** Background "pop-up": a notification asking the user to test what they remember. */
class RecallReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val prefs = UserPreferencesDataStore(applicationContext).preferences.first()
        if (!prefs.quickRecallEnabled) return Result.success()

        val hour = LocalTime.now().hour
        if (prefs.quietHoursEnabled && (hour >= 22 || hour < 7)) return Result.success()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return Result.success()

        // Respect the user's daily maximum
        val store = applicationContext.getSharedPreferences("recall_state", Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        val count = if (store.getString("notif_day", "") == today) store.getInt("notif_count", 0) else 0
        if (count >= prefs.quickRecallDailyMax) return Result.success()
        store.edit().putString("notif_day", today).putInt("notif_count", count + 1).apply()

        val intent = Intent(applicationContext, com.examready.app.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_recall", true)
        }
        val pending = PendingIntent.getActivity(
            applicationContext, 2002, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        NotificationChannels.ensureCreated(applicationContext)
        val notification = NotificationCompat.Builder(applicationContext, NotificationChannels.STUDY_CHANNEL_ID)
            .setSmallIcon(com.examready.app.R.drawable.ic_stat_examready)
            .setContentTitle("Quick Recall check")
            .setContentText("How much do you remember? Tap to answer a quick question.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(applicationContext).notify(1002, notification)
        return Result.success()
    }
}
