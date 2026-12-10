package com.example.brewlab.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.brewlab.data.BrewRepository
import com.example.brewlab.model.BrewLog
import com.example.brewlab.model.CoffeeBean
import com.example.brewlab.model.GrinderProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BrewViewModel(
    private val repository: BrewRepository,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        BrewUiState(
            selectedMethodFilter = savedStateHandle[KEY_METHOD_FILTER] ?: "All",
        )
    )
    val uiState: StateFlow<BrewUiState> = _uiState.asStateFlow()

    init {viewModelScope.launch {
        combine (repository.observeBrews(), repository.observeBeans(), repository.observeGrinders(),) { brews, beans, grinders ->
            Triple(brews, beans, grinders)
            }.collect { (brews, beans, grinders) ->
                _uiState.update { current ->
                    current.copy(
                            brews = brews,
                            beans = beans,
                            grinders = grinders,
                            )
                }
            }
    }}

    fun setMethodFilter(method: String) {
        savedStateHandle[KEY_METHOD_FILTER] = method
        _uiState.update { it.copy(selectedMethodFilter = method) }
    }

    fun saveBrew(brew: BrewLog) {
        viewModelScope.launch {
            val isNewBean = _uiState.value.beans.none {
                it.name.equals(brew.beanName, ignoreCase = true)
            }
            if (isNewBean) {
                val seed = brew.beanName.trim().lowercase().replace(" ", "-")
                repository.saveBean(
                    CoffeeBean(
                        id = 0,
                        name = brew.beanName,
                        roastLevel = brew.roastLevel,
                        baselineMicrons = brew.grindMicrons,
                        imageUrl = "https://picsum.photos/seed/$seed/600/300",
                        isSynced = false,
                    )
                )
            }
            repository.saveBrew(brew)
        }
    }

    fun saveBean(bean: CoffeeBean) {
        viewModelScope.launch {
            repository.saveBean(bean)
        }
    }

    fun saveGrinder(grinder: GrinderProfile) {
        viewModelScope.launch {
            repository.saveGrinder(grinder)
        }
    }

    fun deleteBrew(id: Int) {
        viewModelScope.launch {
            repository.deleteBrew(id)
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                repository.refresh()
                _uiState.update { it.copy(isLoading = false) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Unable to sync with server",
                    )
                }
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun lastDoseForMethod(brewMethod: String): Double? =
        _uiState.value.brews.lastOrNull { it.brewMethod == brewMethod }?.doseGrams

    companion object {
        const val KEY_METHOD_FILTER = "selected_method_filter"

        fun factory(repository: BrewRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                BrewViewModel(
                    repository = repository,
                    savedStateHandle = createSavedStateHandle(),
                )
            }
        }
    }
}