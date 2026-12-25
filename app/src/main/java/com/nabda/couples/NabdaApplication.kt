package com.nabda.couples

import android.app.Application
import com.nabda.couples.data.NabdaRepository
import com.nabda.couples.util.NotificationHelper
import com.nabda.couples.worker.StatusSyncWorker
import org.osmdroid.config.Configuration

class NabdaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        Configuration.getInstance().userAgentValue = packageName
        NabdaRepository.getInstance(this)
        StatusSyncWorker.schedule(this)
    }
}
