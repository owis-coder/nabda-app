package com.nabda.couples.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.nabda.couples.data.NabdaRepository
import java.util.concurrent.TimeUnit

class StatusSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repo = NabdaRepository.getInstance(applicationContext)
        repo.refreshMyDeviceStatus()
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "nabda_status_sync_worker"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<StatusSyncWorker>(15, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
