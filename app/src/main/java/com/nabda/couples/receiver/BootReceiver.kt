package com.nabda.couples.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nabda.couples.data.NabdaRepository
import com.nabda.couples.service.BackgroundSyncService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val repo = NabdaRepository.getInstance(context)
            repo.rescheduleAllReminders()
            if (repo.state.value.profile.isPairedWithCloud) {
                BackgroundSyncService.start(context)
            }
        }
    }
}
