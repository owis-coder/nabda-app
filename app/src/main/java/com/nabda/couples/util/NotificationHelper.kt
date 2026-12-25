package com.nabda.couples.util

import android.Manifest
import android.app.Notification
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
import com.nabda.couples.MainActivity
import com.nabda.couples.R
import com.nabda.couples.receiver.ReminderReceiver

object NotificationHelper {
    const val CHANNEL_REMINDERS = "reminders_channel"
    const val CHANNEL_LOVE = "love_pings_channel"
    const val CHANNEL_LOCATION = "location_channel"
    const val CHANNEL_STATUS = "status_channel"

    const val LOCATION_SERVICE_NOTIFICATION_ID = 4100

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val remindersChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            context.getString(R.string.channel_reminders_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_reminders_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 250, 150, 250)
        }

        val loveChannel = NotificationChannel(
            CHANNEL_LOVE,
            context.getString(R.string.channel_love_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_love_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 180, 100, 180)
        }

        val locationChannel = NotificationChannel(
            CHANNEL_LOCATION,
            context.getString(R.string.channel_location_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_location_desc)
            setShowBadge(false)
        }

        val statusChannel = NotificationChannel(
            CHANNEL_STATUS,
            context.getString(R.string.channel_status_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_status_desc)
        }

        manager.createNotificationChannels(
            listOf(remindersChannel, loveChannel, locationChannel, statusChannel)
        )
    }

    private fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun openAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showReminderNotification(
        context: Context,
        reminderId: String,
        title: String,
        message: String
    ) {
        if (!canPostNotifications(context)) return

        val snoozeIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_SNOOZE_REMINDER
            putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminderId)
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_MESSAGE, message)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode() + 1,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val doneIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_COMPLETE_REMINDER
            putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminderId)
        }
        val donePending = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode() + 2,
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_nabda)
            .setContentTitle("⏰ $title")
            .setContentText(message.ifBlank { "حان وقت التذكير الآن" })
            .setStyle(NotificationCompat.BigTextStyle().bigText(message.ifBlank { "حان وقت التذكير الآن" }))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context))
            .addAction(0, "غفوة 10 د", snoozePending)
            .addAction(0, "تم ✓", donePending)
            .build()

        NotificationManagerCompat.from(context).notify(reminderId.hashCode(), notification)
    }

    fun showLovePingNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: Int = (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
    ) {
        if (!canPostNotifications(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_LOVE)
            .setSmallIcon(R.drawable.ic_launcher_nabda)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context))
            .build()
        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    fun showStatusNotification(
        context: Context,
        title: String,
        body: String
    ) {
        if (!canPostNotifications(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_STATUS)
            .setSmallIcon(R.drawable.ic_launcher_nabda)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context))
            .build()
        NotificationManagerCompat.from(context).notify((System.currentTimeMillis() and 0x7FFFFFFF).toInt(), notification)
    }

    fun buildLocationServiceNotification(context: Context, subtitle: String): Notification {
        return NotificationCompat.Builder(context, CHANNEL_LOCATION)
            .setSmallIcon(R.drawable.ic_launcher_nabda)
            .setContentTitle("نبضة • مشاركة الموقع نشطة")
            .setContentText(subtitle)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppPendingIntent(context))
            .build()
    }
}
