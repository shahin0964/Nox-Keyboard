package com.nox.keyboard.core.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * WorkManager foundation worker for periodic offline maintenance tasks
 * (e.g., future cache pruning, dictionary index optimization).
 */
class NoxMaintenanceWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        // Patch 01 foundation: no scheduled domain tasks registered yet.
        return Result.success()
    }

    companion object {
        const val UNIQUE_WORK_NAME: String = "nox_periodic_maintenance"
    }
}

class NoxWorkScheduler(
    private val context: Context,
) {
    fun schedulePeriodicMaintenance() {
        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<NoxMaintenanceWorker>(
            repeatInterval = 24,
            repeatIntervalTimeUnit = TimeUnit.HOURS,
        )
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            NoxMaintenanceWorker.UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }
}
