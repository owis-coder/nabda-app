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
import com.nabda.couples.data.model.AppLanguage
import com.nabda.couples.receiver.ReminderReceiver

object NotificationHelper {
    const val CHANNEL_REMINDERS = "reminders_channel"
    const val CHANNEL_LOVE = "love_pings_channel"
    const val CHANNEL_LOCATION = "location_channel"
    const val CHANNEL_STATUS = "status_channel"
    const val CHANNEL_BG_SYNC = "bg_sync_channel"

    const val LOCATION_SERVICE_NOTIFICATION_ID = 4100
    const val BACKGROUND_SYNC_NOTIFICATION_ID = 4101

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

        val bgSyncChannel = NotificationChannel(
            CHANNEL_BG_SYNC,
            "المزامنة الفورية في الخلفية",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "يحافظ على اتصال نبضة في الخلفية دون إزعاج"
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
            listOf(remindersChannel, loveChannel, locationChannel, bgSyncChannel, statusChannel)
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
        message: String,
        lang: AppLanguage = AppLanguage.AR_GULF
    ) {
        if (!canPostNotifications(context)) return

        val snoozeLabel = when (lang) {
            AppLanguage.EN -> "Snooze 10m"
            AppLanguage.ID -> "Tunda 10m"
            else -> "غفوة 10 د"
        }
        val doneLabel = when (lang) {
            AppLanguage.EN -> "Done ✓"
            AppLanguage.ID -> "Selesai ✓"
            else -> "تم ✓"
        }
        val fallbackBody = when (lang) {
            AppLanguage.EN -> "It's time for your reminder now"
            AppLanguage.ID -> "Waktunya pengingat kamu sekarang"
            else -> "حان وقت التذكير الآن"
        }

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
            .setContentText(message.ifBlank { fallbackBody })
            .setStyle(NotificationCompat.BigTextStyle().bigText(message.ifBlank { fallbackBody }))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context))
            .addAction(0, snoozeLabel, snoozePending)
            .addAction(0, doneLabel, donePending)
            .build()

        NotificationManagerCompat.from(context).notify(reminderId.hashCode(), notification)
    }

    /**
     * Displays a partner ping notification localized in the RECEIVER's phone language,
     * showing the exact small timestamp subtitle (`قبل 5 دقائق`, `قبل 20 ساعة`, `أمس`, `قبل أمس`, or date)
     * and sets `setWhen(sentAtMs)` so delayed notifications NEVER claim "Now" falsely!
     */
    fun showLovePingNotification(
        context: Context,
        title: String,
        body: String,
        sentAtMs: Long = System.currentTimeMillis(),
        lang: AppLanguage = AppLanguage.AR_GULF,
        notificationId: Int = ((sentAtMs xor title.hashCode().toLong()) and 0x7FFFFFFF).toInt()
    ) {
        if (!canPostNotifications(context)) return
        val timeText = TimeUtils.formatRelative(sentAtMs, lang)
        val expandedText = "$body\n🕒 $timeText"

        val notification = NotificationCompat.Builder(context, CHANNEL_LOVE)
            .setSmallIcon(R.drawable.ic_launcher_nabda)
            .setContentTitle(title)
            .setContentText(body)
            .setSubText(timeText)
            .setWhen(sentAtMs)
            .setShowWhen(true)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(expandedText)
                    .setSummaryText(timeText)
            )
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

    fun buildBackgroundSyncNotification(context: Context, title: String, subtitle: String): Notification {
        return NotificationCompat.Builder(context, CHANNEL_BG_SYNC)
            .setSmallIcon(R.drawable.ic_launcher_nabda)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setSilent(true)
            .setContentIntent(openAppPendingIntent(context))
            .build()
    }
}
