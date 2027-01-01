package com.nabda.couples.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.nabda.couples.data.NabdaRepository
import com.nabda.couples.data.i18n.StringsCatalog
import com.nabda.couples.data.model.AppLanguage
import com.nabda.couples.util.NotificationHelper

/**
 * Lightweight, quiet foreground service that keeps Nabda's real-time Firestore listeners
 * and device status observer alive in the background across aggressive OEM ROMs (including Huawei Nova 3i).
 */
class BackgroundSyncService : Service() {

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val repo = NabdaRepository.getInstance(applicationContext)
        val lang = AppLanguage.fromCode(repo.state.value.profile.languageCode)
        val s = StringsCatalog.forLanguage(lang)
        val notification = NotificationHelper.buildBackgroundSyncNotification(
            context = this,
            title = s.appName,
            subtitle = when (lang) {
                AppLanguage.EN -> "Connected in background for instant partner alerts"
                AppLanguage.ID -> "Aktif di latar belakang buat notif pasangan instan"
                else -> "متصل في الخلفية لاستقبال إشعارات وحالة شريكك فوراً"
            }
        )

        runCatching {
            startForeground(NotificationHelper.BACKGROUND_SYNC_NOTIFICATION_ID, notification)
        }
        repo.refreshMyDeviceStatus()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.nabda.couples.action.START_BG_SYNC"
        const val ACTION_STOP = "com.nabda.couples.action.STOP_BG_SYNC"

        fun start(context: Context) {
            runCatching {
                val intent = Intent(context, BackgroundSyncService::class.java).apply {
                    action = ACTION_START
                }
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                val intent = Intent(context, BackgroundSyncService::class.java).apply {
                    action = ACTION_STOP
                }
                context.startService(intent)
            }
        }
    }
}
