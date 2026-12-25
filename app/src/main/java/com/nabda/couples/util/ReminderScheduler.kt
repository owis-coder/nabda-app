package com.nabda.couples.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.nabda.couples.data.model.ReminderItem
import com.nabda.couples.data.model.RepeatType
import com.nabda.couples.receiver.ReminderReceiver
import java.util.Calendar

object ReminderScheduler {

    fun computeNextTrigger(reminder: ReminderItem, fromTimeMs: Long = System.currentTimeMillis()): Long {
        val now = Calendar.getInstance().apply { timeInMillis = fromTimeMs }
        return when (reminder.repeatType) {
            RepeatType.ONCE -> {
                val target = Calendar.getInstance().apply {
                    timeInMillis = fromTimeMs
                    set(Calendar.HOUR_OF_DAY, reminder.hour)
                    set(Calendar.MINUTE, reminder.minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (target.timeInMillis <= fromTimeMs) {
                    target.add(Calendar.DAY_OF_YEAR, 1)
                }
                target.timeInMillis
            }

            RepeatType.INTERVAL -> {
                val intervalMs = reminder.intervalMinutes.coerceAtLeast(1) * 60_000L
                val anchor = Calendar.getInstance().apply {
                    timeInMillis = fromTimeMs
                    set(Calendar.HOUR_OF_DAY, reminder.hour)
                    set(Calendar.MINUTE, reminder.minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                var next = anchor.timeInMillis
                if (next > fromTimeMs) {
                    while (next - intervalMs > fromTimeMs) {
                        next -= intervalMs
                    }
                } else {
                    while (next <= fromTimeMs) {
                        next += intervalMs
                    }
                }
                next
            }

            RepeatType.DAILY -> {
                val target = Calendar.getInstance().apply {
                    timeInMillis = fromTimeMs
                    set(Calendar.HOUR_OF_DAY, reminder.hour)
                    set(Calendar.MINUTE, reminder.minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (target.timeInMillis <= fromTimeMs) {
                    target.add(Calendar.DAY_OF_YEAR, 1)
                }
                target.timeInMillis
            }

            RepeatType.CUSTOM_DAYS -> {
                val days = reminder.daysOfWeek.ifEmpty { listOf(1, 2, 3, 4, 5, 6, 7) }
                for (offset in 0..7) {
                    val candidate = Calendar.getInstance().apply {
                        timeInMillis = now.timeInMillis
                        add(Calendar.DAY_OF_YEAR, offset)
                        set(Calendar.HOUR_OF_DAY, reminder.hour)
                        set(Calendar.MINUTE, reminder.minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val dayOfWeek = candidate.get(Calendar.DAY_OF_WEEK)
                    if (days.contains(dayOfWeek) && candidate.timeInMillis > fromTimeMs) {
                        return candidate.timeInMillis
                    }
                }
                fromTimeMs + 24L * 60L * 60L * 1000L
            }
        }
    }

    fun schedule(context: Context, reminder: ReminderItem) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (!reminder.isEnabled) {
            cancel(context, reminder.id)
            return
        }

        val triggerAt = if (reminder.nextTriggerAt > System.currentTimeMillis()) {
            reminder.nextTriggerAt
        } else {
            computeNextTrigger(reminder)
        }

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_TRIGGER_REMINDER
            putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminder.id)
            putExtra(ReminderReceiver.EXTRA_TITLE, reminder.title)
            putExtra(ReminderReceiver.EXTRA_MESSAGE, reminder.message)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminder.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canScheduleExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canScheduleExact) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent
            )
        }
    }

    fun scheduleSnooze(context: Context, reminderId: String, title: String, message: String, minutes: Int = 10) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_TRIGGER_REMINDER
            putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminderId)
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_MESSAGE, message)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode() + 99,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
    }

    fun cancel(context: Context, reminderId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_TRIGGER_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}
