package com.example.weathertripplanner.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.weathertripplanner.ui.screens.CitySearchScreen
import com.example.weathertripplanner.ui.screens.HomeScreen
import com.example.weathertripplanner.ui.screens.SettingsScreen
import com.example.weathertripplanner.ui.screens.WeatherDetailsScreen
import com.example.weathertripplanner.viewmodel.AppViewModelFactory
import com.example.weathertripplanner.viewmodel.CitySearchViewModel
import com.example.weathertripplanner.viewmodel.HomeViewModel
import com.example.weathertripplanner.viewmodel.SettingsViewModel
import com.example.weathertripplanner.viewmodel.WeatherViewModel

/** Addresses of the screens, like addresses of pages on a website. */
private object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val DETAILS = "details/{${WeatherViewModel.CITY_ID_KEY}}"

    fun details(cityId: String) = "details/$cityId"
}

/**
 * Connects the screens with each other and with their ViewModels.
 *
 * Every screen gets only data and functions. It does not know about ViewModels,
 * so the screens are simple and easy to read.
 */
@Composable
fun AppNavigation(modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    // Created here, outside of the screens, because all screens need the temperature unit.
    val settingsViewModel: SettingsViewModel = viewModel(factory = AppViewModelFactory)
    val temperatureUnit by settingsViewModel.temperatureUnit.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        modifier = modifier,
    ) {
        composable(Routes.HOME) {
            val viewModel: HomeViewModel = viewModel(factory = AppViewModelFactory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

            HomeScreen(
                uiState = uiState,
                isRefreshing = isRefreshing,
                temperatureUnit = temperatureUnit,
                onRefresh = viewModel::refresh,
                onCityClick = { cityId -> navController.open(Routes.details(cityId)) },
                onRemoveCity = viewModel::removeCity,
                onAddCityClick = { navController.open(Routes.SEARCH) },
                onSettingsClick = { navController.open(Routes.SETTINGS) },
            )
        }

        composable(Routes.SEARCH) {
            val viewModel: CitySearchViewModel = viewModel(factory = AppViewModelFactory)
            val cities by viewModel.cities.collectAsStateWithLifecycle()

            CitySearchScreen(
                query = viewModel.query,
                cities = cities,
                onQueryChange = viewModel::onQueryChange,
                onAddCity = viewModel::addCity,
                onRemoveCity = viewModel::removeCity,
                onBackClick = navController::goBack,
            )
        }

        composable(
            route = Routes.DETAILS,
            arguments = listOf(
                navArgument(WeatherViewModel.CITY_ID_KEY) { type = NavType.StringType },
            ),
        ) {
            val viewModel: WeatherViewModel = viewModel(factory = AppViewModelFactory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

            WeatherDetailsScreen(
                uiState = uiState,
                isRefreshing = isRefreshing,
                temperatureUnit = temperatureUnit,
                onRefresh = viewModel::refresh,
                onBackClick = navController::goBack,
            )
        }

        composable(Routes.SETTINGS) {
            val backgroundStatus by settingsViewModel.backgroundStatus
                .collectAsStateWithLifecycle()
            val lastUpdate by settingsViewModel.lastBackgroundUpdate
                .collectAsStateWithLifecycle()

            SettingsScreen(
                temperatureUnit = temperatureUnit,
                backgroundStatus = backgroundStatus,
                lastBackgroundUpdate = lastUpdate,
                onTemperatureUnitChange = settingsViewModel::setTemperatureUnit,
                onUpdateNowClick = settingsViewModel::runUpdateNow,
                onBackClick = navController::goBack,
            )
        }
    }
}

/** launchSingleTop: a fast double tap does not open the same screen twice. */
private fun NavHostController.open(route: String) {
    navigate(route) { launchSingleTop = true }
}

/** Goes back, but never closes the Home screen after a fast double tap on the back arrow. */
private fun NavHostController.goBack() {
    if (previousBackStackEntry != null) popBackStack()
}
