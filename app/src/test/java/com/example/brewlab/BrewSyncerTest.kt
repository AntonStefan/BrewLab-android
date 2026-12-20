package com.example.brewlab

import com.example.brewlab.data.OfflineFirstBrewRepository
import com.example.brewlab.data.local.BrewLogEntity
import com.example.brewlab.data.local.CoffeeBeanEntity
import com.example.brewlab.data.remote.BrewLogDto
import com.example.brewlab.data.remote.CoffeeBeanDto
import com.example.brewlab.data.remote.GrinderProfileDto
import com.example.brewlab.data.sync.BrewSyncer
import com.example.brewlab.data.sync.SyncScheduler
import com.example.brewlab.model.BrewLog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import java.io.IOException

class BrewSyncerTest {

    private val dao = InMemoryBrewLabDao()
    private val api = FakeBrewLabApi()
    private val syncer = BrewSyncer(dao, api)

    private fun brew(id: Int, isSynced: Boolean = false) = BrewLogEntity(
        id = id,
        beanName = "Lavazza Qualità Rossa",
        roastLevel = "Medium",
        brewMethod = "Moka Pot",
        grindClicks = 12,
        doseGrams = 17.0,
        brewTimeSeconds = 225,
        tasteProfile = "Balanced",
        rating = 4,
        isSynced = isSynced,
    )

    @Test
    fun sync_uploadsOfflineBrew_marksItSynced_andReportsOneChange() = runTest {
        dao.upsertBrew(brew(id = 0))

        val pushed = syncer.sync()

        assertEquals(1, pushed)
        assertEquals(listOf(1), api.brews.map { it.id })
        assertTrue(dao.getUnsyncedBrews().isEmpty())
        assertTrue(dao.observeBrews().first().single().isSynced)
    }

    @Test
    fun sync_softDeletedBrew_isDeletedOnServerFirst_thenRemovedFromRoom() = runTest {
        dao.upsertBrew(brew(id = 5, isSynced = true))
        api.brews += BrewLogDto(5, "Lavazza Qualità Rossa", "Medium", "Moka Pot", 12, 17.0, 225, "Balanced", 4)
        dao.softDeleteBrew(5)

        syncer.sync()

        assertEquals(listOf(5), api.deleteRequests)
        assertTrue(api.brews.isEmpty())
        assertTrue(dao.getDeletedBrews().isEmpty()) // tombstone gone only after server confirmed
        assertTrue(dao.observeBrews().first().isEmpty()) // and the pull did not resurrect it
    }

    @Test
    fun sync_brewCreatedAndDeletedOffline_serverAnswers404_tombstoneStillRemoved() = runTest {
        dao.upsertBrew(brew(id = 0))
        dao.softDeleteBrew(1)

        syncer.sync()

        assertEquals(listOf(1), api.deleteRequests)
        assertTrue(dao.getDeletedBrews().isEmpty())
    }

    @Test
    fun sync_serverErrorOnDelete_throws_andKeepsTombstoneForNextAttempt() = runTest {
        dao.upsertBrew(brew(id = 3, isSynced = true))
        dao.softDeleteBrew(3)
        api.deleteStatusOverride = 500

        val error = runCatching { syncer.sync() }.exceptionOrNull()
        assertTrue("expected HttpException, got $error", error is HttpException)

        assertEquals(listOf(3), dao.getDeletedBrews().map { it.id })
    }

    @Test
    fun sync_offline_throwsIOException_andKeepsEveryChangePending() = runTest {
        dao.upsertBrew(brew(id = 0))
        api.offline = true

        val error = runCatching { syncer.sync() }.exceptionOrNull()
        assertTrue("expected IOException, got $error", error is IOException)

        assertEquals(1, dao.getUnsyncedBrews().size)
        assertFalse(dao.observeBrews().first().single().isSynced)
    }

    @Test
    fun sync_pullsCatalog_andRemapsOfflineBeanWhoseIdCollidesWithServerBean() = runTest {
        api.beans += CoffeeBeanDto(1, "Etolia Ethiopia Yirgacheffe", "Light", 720, "https://example.com/etolia.jpg")
        api.grinders += GrinderProfileDto(1, "KINGrinder P2", 33)
        // Fresh offline install: the user's own bean got local id 1, same as the server's first bean.
        dao.upsertBean(CoffeeBeanEntity(id = 0, name = "My Home Roast", roastLevel = "Dark", baselineMicrons = 400, imageUrl = "", isSynced = false))

        syncer.sync()

        val beans = dao.observeBeans().first()
        assertEquals(listOf("Etolia Ethiopia Yirgacheffe", "My Home Roast"), beans.map { it.name })
        assertEquals(2, beans.first { it.name == "My Home Roast" }.id) // server's id, not the local 1
        assertTrue(beans.all { it.isSynced })
        assertEquals("KINGrinder P2", dao.observeGrinders().first().single().modelName)
    }
}

class OfflineFirstBrewRepositorySyncTest {

    private class CountingSyncScheduler : SyncScheduler {
        var immediateRequests = 0
        override fun enqueueImmediateSync() {
            immediateRequests++
        }
        override fun schedulePeriodicSync() = Unit
    }

    private val newBrew = BrewLog(
        id = 0,
        beanName = "illy Classico Espresso",
        roastLevel = "Medium",
        brewMethod = "Espresso",
        grindClicks = 8,
        doseGrams = 18.0,
        brewTimeSeconds = 28,
        tasteProfile = "Balanced",
        rating = 5,
        isSynced = false,
    )

    @Test
    fun localWrites_eachAskWorkManagerForAnImmediateSync() = runTest {
        val scheduler = CountingSyncScheduler()
        val repo = OfflineFirstBrewRepository(InMemoryBrewLabDao(), FakeBrewLabApi(), scheduler)

        repo.saveBrew(newBrew)
        repo.deleteBrew(1)

        assertEquals(2, scheduler.immediateRequests)
    }

    @Test
    fun refresh_offline_letsIOExceptionReachTheViewModel_andKeepsCachedBrews() = runTest {
        val api = FakeBrewLabApi().apply { offline = true }
        val repo = OfflineFirstBrewRepository(InMemoryBrewLabDao(), api, CountingSyncScheduler())
        repo.saveBrew(newBrew)

        val error = runCatching { repo.refresh() }.exceptionOrNull()
        assertTrue("expected IOException, got $error", error is IOException)

        val cached = repo.observeBrews().first()
        assertEquals(1, cached.size)
        assertFalse(cached.single().isSynced) // UI shows "Offline (Pending)"
    }
}
