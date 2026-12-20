package com.example.brewlab.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.brewlab.data.local.BrewLabDatabase
import com.example.brewlab.data.remote.RetrofitClient
import retrofit2.HttpException
import java.io.IOException

/**
 * Background sync job run by WorkManager (Lab 7). WorkManager starts it only when there is
 * internet (see [WorkManagerSyncScheduler]) and keeps it scheduled even if the app is closed.
 */
class SyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val dao = BrewLabDatabase.getInstance(applicationContext).brewLabDao()
        val syncer = BrewSyncer(dao, RetrofitClient.api)

        return try {
            val pushedChanges = syncer.sync()
            if (pushedChanges > 0) SyncNotifications.showSyncComplete(applicationContext, pushedChanges)
            Result.success()
        } catch (e: IOException) {
            // No connection, timeout, server down: try again later with exponential backoff.
            Result.retry()
        } catch (e: HttpException) {
            // 5xx = temporary server problem, retry. 4xx = our request is wrong, retrying won't help.
            if (e.code() >= 500) Result.retry() else Result.failure()
        }
    }
}
