package com.example.brewlab.data

import com.example.brewlab.data.local.BrewLabDao
import com.example.brewlab.data.local.toDomain
import com.example.brewlab.data.local.toEntity
import com.example.brewlab.model.BrewLog
import com.example.brewlab.model.CoffeeBean
import com.example.brewlab.model.GrinderProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class OfflineFirstBrewRepository(
    private val dao: BrewLabDao,
) : BrewRepository {

    override fun observeBrews(): Flow<List<BrewLog>> =
        dao.observeBrews().map { entities -> entities.map { it.toDomain() } }

    override fun observeBeans(): Flow<List<CoffeeBean>> =
        dao.observeBeans().map { entities -> entities.map { it.toDomain() } }

    override fun observeGrinders(): Flow<List<GrinderProfile>> =
        dao.observeGrinders().map { entities -> entities.map { it.toDomain() } }

    override suspend fun saveBrew(brew: BrewLog) {
        dao.upsertBrew(brew.copy(isSynced = false).toEntity(isDeleted = false))
    }

    override suspend fun saveBean(bean: CoffeeBean) {
        dao.upsertBean(bean.copy(isSynced = false).toEntity())
    }

    override suspend fun saveGrinder(grinder: GrinderProfile) {
        dao.upsertGrinder(grinder.copy(isSynced = false).toEntity())
    }

    override suspend fun deleteBrew(id: Int) {
        dao.softDeleteBrew(id)
    }

    override suspend fun refresh() {
        // Option 2 (Networking & Sync) will wire Retrofit API synchronization here.
    }
}
