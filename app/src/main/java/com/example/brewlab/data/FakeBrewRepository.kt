package com.example.brewlab.data

import com.example.brewlab.model.BrewLog
import com.example.brewlab.model.CoffeeBean
import com.example.brewlab.model.GrinderProfile
import com.example.brewlab.model.sampleBrewLogs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.IOException

class FakeBrewRepository(
    initialBrews: List<BrewLog> = sampleBrewLogs,
    initialBeans: List<CoffeeBean> = sampleBeans,
    initialGrinders: List<GrinderProfile> = sampleGrinders,
) : BrewRepository {

    var shouldFailRefresh: Boolean = false

    private val _brews = MutableStateFlow(initialBrews)
    private val _beans = MutableStateFlow(initialBeans)
    private val _grinders = MutableStateFlow(initialGrinders)

    override fun observeBrews(): Flow<List<BrewLog>> = _brews.asStateFlow()
    override fun observeBeans(): Flow<List<CoffeeBean>> = _beans.asStateFlow()
    override fun observeGrinders(): Flow<List<GrinderProfile>> = _grinders.asStateFlow()

    override suspend fun saveBrew(brew: BrewLog) {
        _brews.update { current ->
            val assignedId = if (brew.id == 0) (current.maxOfOrNull { it.id } ?: 0) + 1 else brew.id
            val saved = brew.copy(id = assignedId)
            current.filterNot { it.id == assignedId } + saved
        }
    }

    override suspend fun saveBean(bean: CoffeeBean) {
        _beans.update { current ->
            val assignedId = if (bean.id == 0) (current.maxOfOrNull { it.id } ?: 0) + 1 else bean.id
            val saved = bean.copy(id = assignedId)
            current.filterNot { it.id == assignedId } + saved
        }
    }

    override suspend fun saveGrinder(grinder: GrinderProfile) {
        _grinders.update { current ->
            val assignedId =
                if (grinder.id == 0) (current.maxOfOrNull { it.id } ?: 0) + 1 else grinder.id
            val saved = grinder.copy(id = assignedId)
            current.filterNot { it.id == assignedId } + saved
        }
    }

    override suspend fun deleteBrew(id: Int) {
        _brews.update { current -> current.filterNot { it.id == id } }
    }

    override suspend fun refresh() {
        if (shouldFailRefresh) throw IOException("Simulated offline network failure")
        _brews.update { current -> current.map { it.copy(isSynced = true) } }
    }
}

val sampleBeans: List<CoffeeBean> = listOf(
    CoffeeBean(1, "Ethiopia Yirgacheffe", "Light", 720, "https://picsum.photos/seed/ethiopia/600/300"),
    CoffeeBean(2, "Colombia Huila", "Medium", 680, "https://picsum.photos/seed/colombia/600/300"),
    CoffeeBean(3, "Brazil Santos", "Dark", 500, "https://picsum.photos/seed/brazil/600/300"),
    CoffeeBean(4, "Guatemala Antigua", "Medium", 560, "https://picsum.photos/seed/guatemala/600/300"),
    CoffeeBean(5, "Kenya AA", "Medium", 300, "https://picsum.photos/seed/kenya/600/300"),
)

val sampleGrinders: List<GrinderProfile> = listOf(
    GrinderProfile(1, "KINGrinder P2", micronsPerClick = 33),
    GrinderProfile(2, "Comandante C40", micronsPerClick = 30),
    GrinderProfile(3, "Timemore C2", micronsPerClick = 38),
)