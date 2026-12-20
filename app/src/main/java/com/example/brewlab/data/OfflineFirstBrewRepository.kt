package com.example.brewlab.data

import com.example.brewlab.data.local.BrewLabDao
import com.example.brewlab.data.local.toDomain
import com.example.brewlab.data.local.toEntity
import com.example.brewlab.data.remote.BrewLabApiService
import com.example.brewlab.data.sync.BrewSyncer
import com.example.brewlab.data.sync.SyncScheduler
import com.example.brewlab.model.BrewLog
import com.example.brewlab.model.CoffeeBean
import com.example.brewlab.model.GrinderProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Offline-first: the UI only ever reads Room. Writes go to Room immediately (so they work offline)
 * and then ask WorkManager to upload them when there is internet.
 *
 * [api] and [syncScheduler] are optional so the Room-only unit tests can build the repository
 * with just a DAO; the real app always passes both (see AppGraph).
 */
class OfflineFirstBrewRepository(
    private val dao: BrewLabDao,
    api: BrewLabApiService? = null,
    private val syncScheduler: SyncScheduler? = null,
) : BrewRepository {

    private val syncer: BrewSyncer? = api?.let { BrewSyncer(dao, it) }

    override fun observeBrews(): Flow<List<BrewLog>> =
        dao.observeBrews().map { entities -> entities.map { it.toDomain() } }

    override fun observeBeans(): Flow<List<CoffeeBean>> =
        dao.observeBeans().map { entities -> entities.map { it.toDomain() } }

    override fun observeGrinders(): Flow<List<GrinderProfile>> =
        dao.observeGrinders().map { entities -> entities.map { it.toDomain() } }

    override suspend fun saveBrew(brew: BrewLog) {
        dao.upsertBrew(brew.copy(isSynced = false).toEntity(isDeleted = false))
        syncScheduler?.enqueueImmediateSync()
    }

    override suspend fun saveBean(bean: CoffeeBean) {
        dao.upsertBean(bean.copy(isSynced = false).toEntity())
        syncScheduler?.enqueueImmediateSync()
    }

    override suspend fun saveGrinder(grinder: GrinderProfile) {
        dao.upsertGrinder(grinder.copy(isSynced = false).toEntity())
        syncScheduler?.enqueueImmediateSync()
    }

    override suspend fun deleteBrew(id: Int) {
        dao.softDeleteBrew(id)
        syncScheduler?.enqueueImmediateSync()
    }

    /**
     * Manual "Sync" button. Deliberately no try/catch: an IOException/HttpException reaches
     * BrewViewModel.refresh(), which shows the red error banner while Room data stays visible.
     */
    override suspend fun refresh() {
        syncer?.sync()
    }
}
