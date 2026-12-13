package com.example.fairhome.reminders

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
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.WorkManager
import com.example.fairhome.MainActivity
import com.example.fairhome.data.FairHomeDatabase
import com.example.fairhome.logic.ChorePlanner
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class ReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        return try {
        if (!ReminderScheduler.isEnabled(applicationContext)) return Result.success()
        val db = FairHomeDatabase.get(applicationContext)
        ChorePlanner.plan(db)
        val tasks = db.dao().unfinishedToday(LocalDate.now().toEpochDay())
        if (tasks.isNotEmpty()) {
            ReminderScheduler.createChannel(applicationContext)
            if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
                    applicationContext, Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED) {
                val intent = Intent(applicationContext, MainActivity::class.java)
                val pendingIntent = PendingIntent.getActivity(
                    applicationContext, 0, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val message = if (tasks.size == 1) tasks[0].title
                    else "Máte ${tasks.size} nesplnených úloh na dnes."
                val notification = NotificationCompat.Builder(applicationContext, "fairhome_reminders")
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle("FairHome – dnešné úlohy")
                    .setContentText(message)
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true)
                    .build()
                NotificationManagerCompat.from(applicationContext).notify(1001, notification)
            }
        }
        Result.success()
        } catch (ex: Exception) {
            Result.retry()
        }
    }
}

object ReminderScheduler {
    private const val PREF = "fairhome_settings"
    private const val ENABLED = "notifications_enabled"

    fun isEnabled(context: Context): Boolean = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        .getBoolean(ENABLED, false)

    fun change(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean(ENABLED, enabled).apply()
        if (enabled) schedule(context) else WorkManager.getInstance(context).cancelUniqueWork("fairhome_daily")
    }

    fun schedule(context: Context) {
        if (!isEnabled(context)) return
        createChannel(context)
        val now = LocalDateTime.now()
        var next = LocalDateTime.of(LocalDate.now(), LocalTime.of(9, 0))
        if (!next.isAfter(now)) next = next.plusDays(1)
        val delay = Duration.between(now, next).toMillis()
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "fairhome_daily", ExistingPeriodicWorkPolicy.KEEP, request
        )
    }

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "fairhome_reminders", "Pripomienky FairHome", NotificationManager.IMPORTANCE_DEFAULT
            )
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
