package com.example.brewlab

import androidx.lifecycle.SavedStateHandle
import com.example.brewlab.data.FakeBrewRepository
import com.example.brewlab.model.BrewLog
import com.example.brewlab.ui.BrewViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BrewViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_exposesRepositoryData() = runTest {
        val repo = FakeBrewRepository()
        val vm = BrewViewModel(repo)

        val state = vm.uiState.value
        assertEquals(5, state.brews.size)
        assertEquals(5, state.beans.size)
        assertEquals(3, state.grinders.size)
        assertEquals("All", state.selectedMethodFilter)
        assertEquals(2, state.pendingSyncCount)
    }

    @Test
    fun setMethodFilter_filtersVisibleBrews_andSurvivesProcessDeath() = runTest {
        val repo = FakeBrewRepository()
        val savedState = SavedStateHandle()
        val vm = BrewViewModel(repo, savedState)

        vm.setMethodFilter("V60")
        assertEquals(2, vm.uiState.value.visibleBrews.size)
        assertTrue(vm.uiState.value.visibleBrews.all { it.brewMethod == "V60" })

        // Simulate process death by creating a brand-new ViewModel with the restored SavedStateHandle
        val restoredVm = BrewViewModel(repo, savedState)
        assertEquals("V60", restoredVm.uiState.value.selectedMethodFilter)
        assertEquals(2, restoredVm.uiState.value.visibleBrews.size)
    }

    @Test
    fun saveBrew_updatesObservedBrewsList_andAddsUnknownBeanToCatalog() = runTest {
        val repo = FakeBrewRepository()
        val vm = BrewViewModel(repo)

        vm.saveBrew(
            BrewLog(
                id = 0,
                beanName = "Etolia Espresso",
                roastLevel = "Medium",
                brewMethod = "Moka Pot",
                grindClicks = 11,
                doseGrams = 16.0,
                brewTimeSeconds = 195,
                tasteProfile = "Balanced",
                rating = 5,
                isSynced = false,
            )
        )

        assertEquals(6, vm.uiState.value.brews.size)
        assertEquals("Etolia Espresso", vm.uiState.value.brews.last().beanName)
        assertEquals(3, vm.uiState.value.pendingSyncCount)
        assertEquals(6, vm.uiState.value.beans.size)
        assertEquals("Etolia Espresso", vm.uiState.value.beans.last().name)
        assertFalse(vm.uiState.value.beans.last().isSynced)
    }

    @Test
    fun refresh_onSuccess_marksBrewsSyncedAndClearsError() = runTest {
        val repo = FakeBrewRepository()
        val vm = BrewViewModel(repo)

        vm.refresh()

        assertFalse(vm.uiState.value.isLoading)
        assertNull(vm.uiState.value.errorMessage)
        assertEquals(0, vm.uiState.value.pendingSyncCount)
    }

    @Test
    fun refresh_onFailure_setsErrorMessageAndKeepsCachedBrews() = runTest {
        val repo = FakeBrewRepository().apply { shouldFailRefresh = true }
        val vm = BrewViewModel(repo)

        vm.refresh()

        assertFalse(vm.uiState.value.isLoading)
        assertNotNull(vm.uiState.value.errorMessage)
        assertEquals(5, vm.uiState.value.brews.size)
    }

    @Test
    fun deleteBrew_removesMatchingBrewFromState() = runTest {
        val repo = FakeBrewRepository()
        val vm = BrewViewModel(repo)
        val idToDelete = vm.uiState.value.brews.first().id

        vm.deleteBrew(idToDelete)

        assertEquals(4, vm.uiState.value.brews.size)
        assertTrue(vm.uiState.value.brews.none { it.id == idToDelete })
    }
}