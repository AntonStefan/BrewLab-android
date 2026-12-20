package com.example.brewlab

import com.example.brewlab.data.local.BrewLabDao
import com.example.brewlab.data.local.BrewLogEntity
import com.example.brewlab.data.local.CoffeeBeanEntity
import com.example.brewlab.data.local.GrinderProfileEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory BrewLabDao fake (mirrors the Room queries) shared by the JVM unit tests. */
internal class InMemoryBrewLabDao : BrewLabDao {
    private val brews = MutableStateFlow<List<BrewLogEntity>>(emptyList())
    private val beans = MutableStateFlow<List<CoffeeBeanEntity>>(emptyList())
    private val grinders = MutableStateFlow<List<GrinderProfileEntity>>(emptyList())

    override fun observeBrews(): Flow<List<BrewLogEntity>> =
        brews.map { list -> list.filterNot { it.isDeleted }.sortedByDescending { it.id } }

    override fun observeBeans(): Flow<List<CoffeeBeanEntity>> =
        beans.map { list -> list.sortedBy { it.name } }

    override fun observeGrinders(): Flow<List<GrinderProfileEntity>> =
        grinders.map { list -> list.sortedBy { it.id } }

    override suspend fun upsertBrew(brew: BrewLogEntity) {
        brews.update { current ->
            val id = if (brew.id == 0) (current.maxOfOrNull { it.id } ?: 0) + 1 else brew.id
            current.filterNot { it.id == id } + brew.copy(id = id)
        }
    }

    override suspend fun upsertBrews(brews: List<BrewLogEntity>) {
        brews.forEach { upsertBrew(it) }
    }

    override suspend fun upsertBean(bean: CoffeeBeanEntity) {
        beans.update { current ->
            val id = if (bean.id == 0) (current.maxOfOrNull { it.id } ?: 0) + 1 else bean.id
            current.filterNot { it.id == id } + bean.copy(id = id)
        }
    }

    override suspend fun upsertBeans(beans: List<CoffeeBeanEntity>) {
        beans.forEach { upsertBean(it) }
    }

    override suspend fun upsertGrinder(grinder: GrinderProfileEntity) {
        grinders.update { current ->
            val id = if (grinder.id == 0) (current.maxOfOrNull { it.id } ?: 0) + 1 else grinder.id
            current.filterNot { it.id == id } + grinder.copy(id = id)
        }
    }

    override suspend fun upsertGrinders(grinders: List<GrinderProfileEntity>) {
        grinders.forEach { upsertGrinder(it) }
    }

    override suspend fun softDeleteBrew(id: Int) {
        brews.update { current ->
            current.map { if (it.id == id) it.copy(isDeleted = true, isSynced = false) else it }
        }
    }

    override suspend fun getUnsyncedBrews(): List<BrewLogEntity> =
        brews.value.filter { !it.isSynced && !it.isDeleted }

    override suspend fun getDeletedBrews(): List<BrewLogEntity> =
        brews.value.filter { it.isDeleted }

    override suspend fun markBrewSynced(id: Int) {
        brews.update { current ->
            current.map { if (it.id == id) it.copy(isSynced = true) else it }
        }
    }

    override suspend fun hardDeleteBrew(id: Int) {
        brews.update { current -> current.filterNot { it.id == id } }
    }

    override suspend fun getUnsyncedBeans(): List<CoffeeBeanEntity> =
        beans.value.filter { !it.isSynced }

    override suspend fun markBeanSynced(id: Int) {
        beans.update { current ->
            current.map { if (it.id == id) it.copy(isSynced = true) else it }
        }
    }

    override suspend fun getUnsyncedGrinders(): List<GrinderProfileEntity> =
        grinders.value.filter { !it.isSynced }

    override suspend fun markGrinderSynced(id: Int) {
        grinders.update { current ->
            current.map { if (it.id == id) it.copy(isSynced = true) else it }
        }
    }

    override suspend fun deleteBean(id: Int) {
        beans.update { current -> current.filterNot { it.id == id } }
    }

    override suspend fun deleteGrinder(id: Int) {
        grinders.update { current -> current.filterNot { it.id == id } }
    }
}
