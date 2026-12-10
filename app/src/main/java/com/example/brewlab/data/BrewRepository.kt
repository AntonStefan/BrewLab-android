package com.example.brewlab.data

import com.example.brewlab.model.BrewLog
import com.example.brewlab.model.CoffeeBean
import com.example.brewlab.model.GrinderProfile
import kotlinx.coroutines.flow.Flow

interface BrewRepository {
    fun observeBrews(): Flow<List<BrewLog>>
    fun observeBeans(): Flow<List<CoffeeBean>>
    fun observeGrinders(): Flow<List<GrinderProfile>>

    suspend fun saveBrew(brew: BrewLog)
    suspend fun saveBean(bean: CoffeeBean)
    suspend fun saveGrinder(grinder: GrinderProfile)

    suspend fun deleteBrew(id: Int)

    suspend fun refresh()
}