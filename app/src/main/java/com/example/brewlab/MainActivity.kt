package com.example.brewlab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.brewlab.ui.AddBrewScreen
import com.example.brewlab.ui.BrewDetailScreen
import com.example.brewlab.ui.BrewListScreen
import com.example.brewlab.ui.BrewViewModel
import com.example.brewlab.ui.theme.BrewLabTheme
import kotlinx.serialization.Serializable

@Serializable
private data object BrewListRoute

@Serializable
private data object AddBrewRoute

@Serializable
private data class BrewDetailRoute(val brewId: Int)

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
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = BrewListRoute,
    ) {
        composable<BrewListRoute> {
            BrewListScreen(
                state = uiState,
                onFilterSelect = viewModel::setMethodFilter,
                onRefresh = viewModel::refresh,
                onDismissError = viewModel::dismissError,
                onAddClick = { navController.navigate(AddBrewRoute) },
                onBrewClick = { brewId -> navController.navigate(BrewDetailRoute(brewId)) },
            )
        }

        composable<AddBrewRoute> {
            AddBrewScreen(
                beans = uiState.beans,
                grinders = uiState.grinders,
                lastDoseForMethod = viewModel::lastDoseForMethod,
                onSaveBrew = { newLog ->
                    viewModel.saveBrew(newLog)
                    navController.popBackStack()
                },
                onSaveGrinder = viewModel::saveGrinder,
                onCancel = { navController.popBackStack() },
            )
        }

        composable<BrewDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<BrewDetailRoute>()
            val brew = uiState.brews.firstOrNull { it.id == route.brewId }
            val matchingBean = brew?.let { b ->
                uiState.beans.firstOrNull { it.name.equals(b.beanName, ignoreCase = true) }
            }

            BrewDetailScreen(
                brew = brew,
                bean = matchingBean,
                onBack = { navController.popBackStack() },
                onDelete = {
                    viewModel.deleteBrew(route.brewId)
                    navController.popBackStack()
                },
            )
        }
    }
}