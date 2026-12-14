package com.example.brewlab

import com.example.brewlab.data.OfflineFirstBrewRepository
import com.example.brewlab.data.local.BrewLabDao
import com.example.brewlab.data.local.BrewLogEntity
import com.example.brewlab.data.local.CoffeeBeanEntity
import com.example.brewlab.data.local.GrinderProfileEntity
import com.example.brewlab.data.local.toDomain
import com.example.brewlab.data.local.toEntity
import com.example.brewlab.model.BrewLog
import com.example.brewlab.model.CoffeeBean
import com.example.brewlab.model.GrinderProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineFirstBrewRepositoryTest {

    @Test
    fun brewLog_roundTripMapping_preservesAllFieldsAndDefaultsIsDeletedFalse() {
        val domain = BrewLog(
            id = 7,
            beanName = "Ethiopia Yirgacheffe",
            roastLevel = "Light",
            brewMethod = "V60",
            grindClicks = 24,
            doseGrams = 15.0,
            brewTimeSeconds = 185,
            tasteProfile = "Balanced",
            rating = 5,
            isSynced = false,
            grinderModel = "Comandante C40",
            grindMicrons = 720,
        )

        val entity = domain.toEntity()
        assertFalse(entity.isDeleted)
        assertEquals(domain, entity.toDomain())
    }

    @Test
    fun coffeeBean_roundTripMapping_preservesAllFields() {
        val domain = CoffeeBean(
            id = 3,
            name = "Colombia Huila",
            roastLevel = "Medium",
            baselineMicrons = 680,
            imageUrl = "https://example.com/huila.jpg",
            isSynced = false,
        )

        val entity = domain.toEntity()
        assertEquals(domain, entity.toDomain())
    }

    @Test
    fun grinderProfile_roundTripMapping_preservesAllFields() {
        val domain = GrinderProfile(
            id = 2,
            modelName = "1Zpresso K-Ultra",
            micronsPerClick = 20,
            isSynced = true,
        )

        val entity = domain.toEntity()
        assertEquals(domain, entity.toDomain())
    }

    @Test
    fun saveBrew_insertsWithGeneratedIdAndMarksUnsynced() = runTest {
        val dao = InMemoryBrewLabDao()
        val repo = OfflineFirstBrewRepository(dao)

        repo.saveBrew(
            BrewLog(
                id = 0,
                beanName = "Kenya AA",
                roastLevel = "Medium",
                brewMethod = "Espresso",
                grindClicks = 8,
                doseGrams = 18.5,
                brewTimeSeconds = 28,
                tasteProfile = "Balanced",
                rating = 5,
                isSynced = true,
            )
        )

        val brews = repo.observeBrews().first()
        assertEquals(1, brews.size)
        assertEquals(1, brews.first().id)
        assertFalse(brews.first().isSynced)
    }

    @Test
    fun saveBrew_existingId_updatesRowWithoutDuplicating() = runTest {
        val dao = InMemoryBrewLabDao()
        val repo = OfflineFirstBrewRepository(dao)

        repo.saveBrew(
            BrewLog(
                id = 0,
                beanName = "Brazil Santos",
                roastLevel = "Dark",
                brewMethod = "Moka Pot",
                grindClicks = 10,
                doseGrams = 18.0,
                brewTimeSeconds = 240,
                tasteProfile = "Bitter",
                rating = 2,
                isSynced = false,
            )
        )
        val created = repo.observeBrews().first().single()

        repo.saveBrew(created.copy(tasteProfile = "Balanced", rating = 4, isSynced = true))

        val brews = repo.observeBrews().first()
        assertEquals(1, brews.size)
        assertEquals(created.id, brews.single().id)
        assertEquals("Balanced", brews.single().tasteProfile)
        assertEquals(4, brews.single().rating)
        assertFalse(brews.single().isSynced)
    }

    @Test
    fun deleteBrew_softDeletesRow_hidesFromObserveBrews_andTracksInDeletedBrews() = runTest {
        val dao = InMemoryBrewLabDao()
        val repo = OfflineFirstBrewRepository(dao)

        repo.saveBrew(
            BrewLog(
                id = 0,
                beanName = "Guatemala Antigua",
                roastLevel = "Medium",
                brewMethod = "Moka Pot",
                grindClicks = 12,
                doseGrams = 17.0,
                brewTimeSeconds = 225,
                tasteProfile = "Balanced",
                rating = 4,
                isSynced = false,
            )
        )
        val savedId = repo.observeBrews().first().single().id
        dao.markBrewSynced(savedId)

        repo.deleteBrew(savedId)

        assertTrue(repo.observeBrews().first().isEmpty())
        val deleted = dao.getDeletedBrews()
        assertEquals(1, deleted.size)
        assertEquals(savedId, deleted.single().id)
        assertTrue(deleted.single().isDeleted)
        assertFalse(deleted.single().isSynced)
    }

    @Test
    fun saveBean_and_saveGrinder_markUnsyncedAndExposeViaObserveFlows() = runTest {
        val dao = InMemoryBrewLabDao()
        val repo = OfflineFirstBrewRepository(dao)

        repo.saveBean(
            CoffeeBean(
                id = 0,
                name = "Etolia Sidamo",
                roastLevel = "Light",
                baselineMicrons = 700,
                imageUrl = "",
                isSynced = true,
            )
        )
        repo.saveGrinder(
            GrinderProfile(
                id = 0,
                modelName = "Timemore C3",
                micronsPerClick = 30,
                isSynced = true,
            )
        )

        val beans = repo.observeBeans().first()
        val grinders = repo.observeGrinders().first()

        assertEquals(1, beans.size)
        assertEquals("Etolia Sidamo", beans.single().name)
        assertFalse(beans.single().isSynced)

        assertEquals(1, grinders.size)
        assertEquals("Timemore C3", grinders.single().modelName)
        assertFalse(grinders.single().isSynced)
    }
}

private class InMemoryBrewLabDao : BrewLabDao {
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
}
