package com.abemedia.pawrelief.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.abemedia.pawrelief.MainActivity
import com.abemedia.pawrelief.R
import java.time.Instant
import java.util.concurrent.TimeUnit

object ReminderNotification {

    private const val CHANNEL_ID = "paw_relief_reminders"
    private const val CHANNEL_NAME = "Reminders"
    private const val CHANNEL_DESC = "Medication, treatment, and appointment reminders"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = CHANNEL_DESC
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    fun scheduleReminder(
        context: Context,
        reminderId: String,
        title: String,
        body: String,
        triggerAtIso: String?
    ) {
        val triggerAt = try {
            triggerAtIso?.let { Instant.parse(it).toEpochMilli() }
        } catch (e: Exception) { null } ?: return

        val delay = triggerAt - System.currentTimeMillis()
        if (delay <= 0) return

        val data = workDataOf(
            "reminder_id" to reminderId,
            "title" to title,
            "body" to body
        )

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .addTag("reminder_$reminderId")
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork("reminder_$reminderId", ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelReminder(context: Context, reminderId: String) {
        WorkManager.getInstance(context).cancelUniqueWork("reminder_$reminderId")
    }

    fun show(context: Context, id: Int, title: String, body: String) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(id, notification)
    }
}

class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : Worker(context, params) {

    override fun doWork(): Result {
        val title = inputData.getString("title") ?: "Paw Relief Reminder"
        val body = inputData.getString("body") ?: "You have a reminder"
        val id = inputData.getString("reminder_id")?.hashCode() ?: System.currentTimeMillis().toInt()

        ReminderNotification.show(applicationContext, id, title, body)
        return Result.success()
    }
}
