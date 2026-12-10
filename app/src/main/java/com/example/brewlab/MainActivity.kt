package com.example.brewlab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.brewlab.ui.AddBrewScreen
import com.example.brewlab.ui.BrewListScreen
import com.example.brewlab.ui.BrewViewModel
import com.example.brewlab.ui.theme.BrewLabTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BrewLabTheme {
                BrewLabApp()
            }
        }
    }
}

@Composable
fun BrewLabApp(
    viewModel: BrewViewModel = viewModel(factory = BrewViewModel.factory(AppGraph.repository)),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddScreen by rememberSaveable { mutableStateOf(false) }

    if (showAddScreen) {
        AddBrewScreen(
            beans = uiState.beans,
            grinders = uiState.grinders,
            lastDoseForMethod = viewModel::lastDoseForMethod,
            onSaveBrew = { newLog ->
                viewModel.saveBrew(newLog)
                showAddScreen = false
            },

            onCancel = { showAddScreen = false },
        )
    } else {
        BrewListScreen(
            state = uiState,
            onFilterSelect = viewModel::setMethodFilter,
            onRefresh = viewModel::refresh,
            onDismissError = viewModel::dismissError,
            onAddClick = { showAddScreen = true },
        )
    }
}
