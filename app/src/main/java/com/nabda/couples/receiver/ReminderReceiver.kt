package com.nabda.couples.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.nabda.couples.data.NabdaRepository
import com.nabda.couples.util.NotificationHelper
import com.nabda.couples.util.ReminderScheduler

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        NotificationHelper.createChannels(context)
        val reminderId = intent.getStringExtra(EXTRA_REMINDER_ID) ?: return
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "تذكير نبضة"
        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: "حان وقت التذكير الآن"

        when (intent.action) {
            ACTION_TRIGGER_REMINDER -> {
                NotificationHelper.showReminderNotification(
                    context = context,
                    reminderId = reminderId,
                    title = title,
                    message = message
                )
                NabdaRepository.getInstance(context).onReminderFired(reminderId)
            }

            ACTION_SNOOZE_REMINDER -> {
                NotificationManagerCompat.from(context).cancel(reminderId.hashCode())
                ReminderScheduler.scheduleSnooze(context, reminderId, title, message, minutes = 10)
            }

            ACTION_COMPLETE_REMINDER -> {
                NotificationManagerCompat.from(context).cancel(reminderId.hashCode())
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_REMINDER = "com.nabda.couples.ACTION_TRIGGER_REMINDER"
        const val ACTION_SNOOZE_REMINDER = "com.nabda.couples.ACTION_SNOOZE_REMINDER"
        const val ACTION_COMPLETE_REMINDER = "com.nabda.couples.ACTION_COMPLETE_REMINDER"

        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
    }
}
