package com.example.brewlab.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface BrewLabDao {

    // Live UI queries
    @Query("SELECT * FROM brew_logs WHERE isDeleted = 0 ORDER BY id DESC")
    fun observeBrews(): Flow<List<BrewLogEntity>>

    @Query("SELECT * FROM coffee_beans ORDER BY name ASC")
    fun observeBeans(): Flow<List<CoffeeBeanEntity>>

    @Query("SELECT * FROM grinder_profiles ORDER BY id ASC")
    fun observeGrinders(): Flow<List<GrinderProfileEntity>>

    // Local & sync writes
    @Upsert
    suspend fun upsertBrew(brew: BrewLogEntity)

    @Upsert
    suspend fun upsertBrews(brews: List<BrewLogEntity>)

    @Upsert
    suspend fun upsertBean(bean: CoffeeBeanEntity)

    @Upsert
    suspend fun upsertBeans(beans: List<CoffeeBeanEntity>)

    @Upsert
    suspend fun upsertGrinder(grinder: GrinderProfileEntity)

    @Upsert
    suspend fun upsertGrinders(grinders: List<GrinderProfileEntity>)

    // Soft-delete tombstone so offline deletes are pushed before hard removal
    @Query("UPDATE brew_logs SET isDeleted = 1, isSynced = 0 WHERE id = :id")
    suspend fun softDeleteBrew(id: Int)

    // Sync helpers for WorkManager
    @Query("SELECT * FROM brew_logs WHERE isSynced = 0 AND isDeleted = 0")
    suspend fun getUnsyncedBrews(): List<BrewLogEntity>

    @Query("SELECT * FROM brew_logs WHERE isDeleted = 1")
    suspend fun getDeletedBrews(): List<BrewLogEntity>

    @Query("UPDATE brew_logs SET isSynced = 1 WHERE id = :id")
    suspend fun markBrewSynced(id: Int)

    @Query("DELETE FROM brew_logs WHERE id = :id")
    suspend fun hardDeleteBrew(id: Int)

    @Query("SELECT * FROM coffee_beans WHERE isSynced = 0")
    suspend fun getUnsyncedBeans(): List<CoffeeBeanEntity>

    @Query("UPDATE coffee_beans SET isSynced = 1 WHERE id = :id")
    suspend fun markBeanSynced(id: Int)

    @Query("SELECT * FROM grinder_profiles WHERE isSynced = 0")
    suspend fun getUnsyncedGrinders(): List<GrinderProfileEntity>

    @Query("UPDATE grinder_profiles SET isSynced = 1 WHERE id = :id")
    suspend fun markGrinderSynced(id: Int)

    // Used by sync when the server stores an offline-created bean/grinder under a different id:
    // the local row is removed and re-inserted with the server's id.
    @Query("DELETE FROM coffee_beans WHERE id = :id")
    suspend fun deleteBean(id: Int)

    @Query("DELETE FROM grinder_profiles WHERE id = :id")
    suspend fun deleteGrinder(id: Int)
}
