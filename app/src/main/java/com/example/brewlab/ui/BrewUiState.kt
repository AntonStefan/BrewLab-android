package com.example.brewlab.ui

import com.example.brewlab.model.BrewLog
import com.example.brewlab.model.CoffeeBean
import com.example.brewlab.model.GrinderProfile

data class BrewUiState(
    val brews: List<BrewLog> = emptyList(),
    val beans: List<CoffeeBean> = emptyList(),
    val grinders: List<GrinderProfile> = emptyList(),
    val selectedMethodFilter: String = "All",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
) {
    val visibleBrews: List<BrewLog>
        get() = if (selectedMethodFilter == "All") {
            brews
        } else {
            brews.filter { it.brewMethod == selectedMethodFilter }
        }

    val pendingSyncCount: Int
        get() = brews.count { !it.isSynced }
}