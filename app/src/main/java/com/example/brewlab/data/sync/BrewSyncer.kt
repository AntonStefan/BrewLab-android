package com.example.brewlab.data.sync

import com.example.brewlab.data.local.BrewLabDao
import com.example.brewlab.data.remote.BrewLabApiService
import com.example.brewlab.data.remote.toDto
import com.example.brewlab.data.remote.toEntity
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException

/**
 * One full synchronization between Room (the single source of truth for the UI) and the server.
 *
 * Used in two places: by [SyncWorker] in the background, and by `OfflineFirstBrewRepository.refresh()`
 * when the user taps Sync. It never catches network errors: they propagate to the caller, which
 * decides what to do (the worker retries later, the ViewModel shows the red error banner).
 *
 * Order matters: push first, then pull. Otherwise the pull could overwrite an offline edit
 * with the older server copy before that edit was uploaded.
 */
class BrewSyncer(
    private val dao: BrewLabDao,
    private val api: BrewLabApiService,
) {

    /** Runs push + pull and returns how many local changes were uploaded (used for the notification). */
    suspend fun sync(): Int = syncLock.withLock {
        val pushed = pushBeans() + pushGrinders() + pushBrews() + pushDeletedBrews()
        pullAll()
        pushed
    }

    private suspend fun pushBeans(): Int {
        val pending = dao.getUnsyncedBeans()
        for (local in pending) {
            val stored = api.upsertBean(local.toDto())
            // The server matches beans by name and may keep them under another id
            // (e.g. a bean created offline as id 1 while the catalog already has an id 1).
            if (stored.id != local.id) dao.deleteBean(local.id)
            dao.upsertBean(stored.toEntity())
        }
        return pending.size
    }

    private suspend fun pushGrinders(): Int {
        val pending = dao.getUnsyncedGrinders()
        for (local in pending) {
            val stored = api.upsertGrinder(local.toDto())
            if (stored.id != local.id) dao.deleteGrinder(local.id)
            dao.upsertGrinder(stored.toEntity())
        }
        return pending.size
    }

    private suspend fun pushBrews(): Int {
        val pending = dao.getUnsyncedBrews()
        for (local in pending) {
            api.putBrew(local.id, local.toDto())
            dao.markBrewSynced(local.id)
        }
        return pending.size
    }

    /** Soft-deleted brews: tell the server first, remove the tombstone only after it confirms. */
    private suspend fun pushDeletedBrews(): Int {
        val tombstones = dao.getDeletedBrews()
        for (brew in tombstones) {
            val response = api.deleteBrew(brew.id)
            // 404 = the server never had it (created and deleted while offline): also fine.
            if (!response.isSuccessful && response.code() != 404) throw HttpException(response)
            dao.hardDeleteBrew(brew.id)
        }
        return tombstones.size
    }

    /**
     * Downloads the server state into Room. Rows the user changed locally while this sync was
     * running (still unsynced) and brews waiting to be deleted are skipped, so the server copy
     * never overwrites an offline edit or brings a deleted brew back as a "zombie".
     */
    private suspend fun pullAll() {
        val localBeanEdits = dao.getUnsyncedBeans().map { it.id }.toSet()
        dao.upsertBeans(api.getBeans().filter { it.id !in localBeanEdits }.map { it.toEntity() })

        val localGrinderEdits = dao.getUnsyncedGrinders().map { it.id }.toSet()
        dao.upsertGrinders(api.getGrinders().filter { it.id !in localGrinderEdits }.map { it.toEntity() })

        val protectedBrewIds = (dao.getUnsyncedBrews() + dao.getDeletedBrews()).map { it.id }.toSet()
        dao.upsertBrews(api.getBrews().filter { it.id !in protectedBrewIds }.map { it.toEntity() })
    }

    private companion object {
        /** Process-wide lock: the worker and a manual refresh must never sync at the same time. */
        val syncLock = Mutex()
    }
}
