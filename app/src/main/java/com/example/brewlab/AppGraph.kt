package com.example.brewlab

import android.content.Context
import com.example.brewlab.data.BrewRepository
import com.example.brewlab.data.OfflineFirstBrewRepository
import com.example.brewlab.data.local.BrewLabDatabase
import com.example.brewlab.data.remote.RetrofitClient
import com.example.brewlab.data.sync.WorkManagerSyncScheduler

/** Manual dependency wiring (Hilt is M3). Initialized once from [BrewLabApplication.onCreate]. */
object AppGraph {

    lateinit var repository: BrewRepository
        private set

    fun init(context: Context) {
        if (::repository.isInitialized) return
        val appContext = context.applicationContext
        val db = BrewLabDatabase.getInstance(appContext)
        val syncScheduler = WorkManagerSyncScheduler(appContext)

        repository = OfflineFirstBrewRepository(
            dao = db.brewLabDao(),
            api = RetrofitClient.api,
            syncScheduler = syncScheduler,
        )

        syncScheduler.schedulePeriodicSync()
        // Pull the bean catalog (and push anything left over) as soon as the app starts online.
        syncScheduler.enqueueImmediateSync()
    }
}
