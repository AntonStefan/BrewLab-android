package com.example.brewlab

import com.example.brewlab.data.OfflineFirstBrewRepository
import com.example.brewlab.data.local.toDomain
import com.example.brewlab.data.local.toEntity
import com.example.brewlab.model.BrewLog
import com.example.brewlab.model.CoffeeBean
import com.example.brewlab.model.GrinderProfile
import kotlinx.coroutines.flow.first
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
