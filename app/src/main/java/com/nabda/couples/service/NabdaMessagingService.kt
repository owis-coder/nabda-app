package com.nabda.couples.service

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.nabda.couples.util.NotificationHelper

class NabdaMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        NotificationHelper.createChannels(this)

        val title = message.notification?.title
            ?: message.data["title"]
            ?: "نبضة ❤️"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: "لديك إشعار جديد من شريكك"

        when (message.data["type"]) {
            "reminder" -> NotificationHelper.showReminderNotification(
                context = this,
                reminderId = message.data["reminderId"] ?: System.currentTimeMillis().toString(),
                title = title,
                message = body
            )

            "status" -> NotificationHelper.showStatusNotification(
                context = this,
                title = title,
                body = body
            )

            else -> NotificationHelper.showLovePingNotification(
                context = this,
                title = title,
                body = body
            )
        }
    }
}
