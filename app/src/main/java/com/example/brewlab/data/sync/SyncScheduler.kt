package com.example.brewlab.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * What the repository needs from the scheduler. It is an interface so the repository unit tests
 * can pass a fake one and never touch the real WorkManager.
 */
interface SyncScheduler {
    /** Sync as soon as there is internet (called after every local save/delete). */
    fun enqueueImmediateSync()

    /** Keep a background sync running every 15 minutes, even if the app is closed. */
    fun schedulePeriodicSync()
}

class WorkManagerSyncScheduler(context: Context) : SyncScheduler {

    private val workManager = WorkManager.getInstance(context.applicationContext)

    /** The job waits (it is not lost) while the phone is offline, and starts when internet returns. */
    private val onlyWithInternet = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    override fun enqueueImmediateSync() {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(onlyWithInternet)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()
        // Unique name = never two queued "immediate" syncs fighting each other. APPEND_OR_REPLACE
        // queues this one after a sync that is already running, so a change made mid-sync still
        // gets uploaded, and replaces the chain if the previous one failed.
        workManager.enqueueUniqueWork(IMMEDIATE_SYNC, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }

    override fun schedulePeriodicSync() {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES) // 15 min = Android's minimum
            .setConstraints(onlyWithInternet)
            .build()
        // KEEP: calling this on every app start does not reset the 15-minute timer.
        workManager.enqueueUniquePeriodicWork(PERIODIC_SYNC, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    private companion object {
        const val IMMEDIATE_SYNC = "brewlab-immediate-sync"
        const val PERIODIC_SYNC = "brewlab-periodic-sync"
    }
}
