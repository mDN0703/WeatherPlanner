package com.example.weathertripplanner.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.ui.components.AppTabBar
import com.example.weathertripplanner.ui.components.PackingActions
import com.example.weathertripplanner.ui.screens.AssistantScreen
import com.example.weathertripplanner.ui.screens.CitySearchScreen
import com.example.weathertripplanner.ui.screens.CompareScreen
import com.example.weathertripplanner.ui.screens.MapActions
import com.example.weathertripplanner.ui.screens.MapScreen
import com.example.weathertripplanner.ui.screens.HomeScreen
import com.example.weathertripplanner.ui.screens.SettingsScreen
import com.example.weathertripplanner.ui.screens.TripDetailsScreen
import com.example.weathertripplanner.ui.screens.TripEditScreen
import com.example.weathertripplanner.ui.screens.TripsScreen
import com.example.weathertripplanner.ui.screens.WeatherDetailsScreen
import com.example.weathertripplanner.viewmodel.AppViewModelFactory
import com.example.weathertripplanner.viewmodel.AssistantViewModel
import com.example.weathertripplanner.viewmodel.MapViewModel
import com.example.weathertripplanner.viewmodel.CitySearchViewModel
import com.example.weathertripplanner.viewmodel.CompareViewModel
import com.example.weathertripplanner.viewmodel.HomeViewModel
import com.example.weathertripplanner.viewmodel.SettingsViewModel
import com.example.weathertripplanner.viewmodel.TripDetailsViewModel
import com.example.weathertripplanner.viewmodel.TripEditViewModel
import com.example.weathertripplanner.viewmodel.TripsViewModel
import com.example.weathertripplanner.viewmodel.WeatherViewModel

/**
 * Қолданбаның негізгі қаңқасы: экрандар және төменгі мәзір.
 *
 * [tripToOpen] – хабарландыру басылса, соның сапары. Беті ашылған соң [onTripOpened] шақырылады.
 */
@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    tripToOpen: Long? = null,
    onTripOpened: () -> Unit = {},
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentTab = Tab.fromRoute(backStackEntry?.destination?.route ?: Routes.CITIES)

    // Мәзір жасырылып жатқанда да, соңғы қойынды таңдалған күйінде тұрады.
    var lastTab by rememberSaveable { mutableStateOf(Tab.CITIES) }
    LaunchedEffect(currentTab) {
        if (currentTab != null) lastTab = currentTab
    }

    // Температура бірлігі барлық экранға керек, сондықтан бұл ViewModel осы жерде жасалады.
    val settingsViewModel: SettingsViewModel = viewModel(factory = AppViewModelFactory)
    val temperatureUnit by settingsViewModel.temperatureUnit.collectAsStateWithLifecycle()

    Column(modifier = modifier) {
        val screenModifier = Modifier.weight(1f)
        AppNavHost(
            navController = navController,
            settingsViewModel = settingsViewModel,
            temperatureUnit = temperatureUnit,
            modifier = if (currentTab != null) {
                // Телефонның төменгі жолағына орынды мәзір өзі қалдырады.
                screenModifier.consumeWindowInsets(WindowInsets.navigationBars)
            } else {
                screenModifier
            },
        )
        // Мәзір тек үш негізгі экранда көрінеді.
        AnimatedVisibility(visible = currentTab != null) {
            AppTabBar(
                selected = currentTab ?: lastTab,
                onSelect = navController::openTab,
            )
        }
    }

    LaunchedEffect(tripToOpen) {
        if (tripToOpen != null) {
            // launchSingleTop мұнда жарамайды: басқа сапардың беті ашық тұрса, ол ауыспай қалады.
            navController.navigate(Routes.trip(tripToOpen))
            onTripOpened()
        }
    }
}

/**
 * Экрандарды бір-бірімен және ViewModel-дермен байланыстырады.
 *
 * Әр экран тек дерек пен функциялар алады. Ол ViewModel туралы білмейді,
 * сондықтан экрандардың коды қарапайым әрі оқуға жеңіл.
 */
@Composable
private fun AppNavHost(
    navController: NavHostController,
    settingsViewModel: SettingsViewModel,
    temperatureUnit: TemperatureUnit,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = Routes.CITIES,
        modifier = modifier,
        // iPhone-дағыдай: жаңа экран оң жақтан сырғып шығады, артқа қайтқанда оңға кетеді.
        // Қойындылар арасында экран жай ғана ауысады.
        enterTransition = {
            if (targetState.isTab()) fadeIn() else slideInHorizontally { width -> width }
        },
        exitTransition = {
            if (targetState.isTab()) fadeOut() else slideOutHorizontally { width -> -width / 4 }
        },
        popEnterTransition = {
            if (initialState.isTab()) fadeIn() else slideInHorizontally { width -> -width / 4 }
        },
        popExitTransition = {
            if (initialState.isTab()) fadeOut() else slideOutHorizontally { width -> width }
        },
    ) {
        composable(Routes.CITIES) {
            val viewModel: HomeViewModel = viewModel(factory = AppViewModelFactory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

            HomeScreen(
                uiState = uiState,
                isRefreshing = isRefreshing,
                temperatureUnit = temperatureUnit,
                onRefresh = viewModel::refresh,
                onCityClick = { cityId -> navController.open(Routes.weather(cityId)) },
                onRemoveCity = viewModel::removeCity,
                onAddCityClick = { navController.open(Routes.SEARCH) },
                onCompareClick = { navController.open(Routes.COMPARE) },
            )
        }

        composable(Routes.COMPARE) {
            val viewModel: CompareViewModel = viewModel(factory = AppViewModelFactory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            CompareScreen(
                uiState = uiState,
                temperatureUnit = temperatureUnit,
                onPeriodSelect = viewModel::selectPeriod,
                onCityClick = { cityId -> navController.open(Routes.weather(cityId)) },
                onBackClick = navController::goBack,
            )
        }

        composable(Routes.TRIPS) {
            val viewModel: TripsViewModel = viewModel(factory = AppViewModelFactory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val movedTrips by viewModel.movedTrips.collectAsStateWithLifecycle()

            TripsScreen(
                uiState = uiState,
                movedTrips = movedTrips,
                onTripClick = { tripId -> navController.open(Routes.trip(tripId)) },
                onAddTripClick = { navController.open(Routes.newTrip()) },
                onTabSelect = viewModel::selectTab,
                onMovedTripsDismiss = viewModel::dismissMovedTrips,
                onMoveTrip = viewModel::moveTrip,
                onFavoriteChange = viewModel::setFavorite,
            )
        }

        composable(Routes.MAP) {
            val viewModel: MapViewModel = viewModel(factory = AppViewModelFactory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val searchState by viewModel.searchState.collectAsStateWithLifecycle()

            MapScreen(
                uiState = uiState,
                query = viewModel.query,
                searchState = searchState,
                temperatureUnit = temperatureUnit,
                actions = MapActions(
                    onQueryChange = viewModel::onQueryChange,
                    onLayerSelect = viewModel::selectLayer,
                    onDaySelect = viewModel::selectDay,
                    onCitySelect = viewModel::selectPlace,
                    onPointSelect = viewModel::selectPoint,
                    onPlaceClose = viewModel::closePlace,
                    onSaveCity = viewModel::saveSelectedCity,
                    onOpenForecast = { cityId -> navController.open(Routes.weather(cityId)) },
                    onPlanTrip = { cityId -> navController.open(Routes.newTrip(cityId)) },
                    onRefresh = viewModel::refresh,
                ),
            )
        }

        composable(Routes.ASSISTANT) {
            val viewModel: AssistantViewModel = viewModel(factory = AppViewModelFactory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            AssistantScreen(
                uiState = uiState,
                temperatureUnit = temperatureUnit,
                onCitySelect = viewModel::selectCity,
                onSend = viewModel::send,
                onClearChat = viewModel::clearChat,
            )
        }

        composable(Routes.SETTINGS) {
            val backgroundStatus by settingsViewModel.backgroundStatus
                .collectAsStateWithLifecycle()
            val lastUpdate by settingsViewModel.lastBackgroundUpdate
                .collectAsStateWithLifecycle()
            val areRemindersEnabled by settingsViewModel.areTripRemindersEnabled
                .collectAsStateWithLifecycle()

            SettingsScreen(
                temperatureUnit = temperatureUnit,
                backgroundStatus = backgroundStatus,
                lastBackgroundUpdate = lastUpdate,
                areTripRemindersEnabled = areRemindersEnabled,
                onTemperatureUnitChange = settingsViewModel::setTemperatureUnit,
                onUpdateNowClick = settingsViewModel::runUpdateNow,
                onTripRemindersChange = settingsViewModel::setTripRemindersEnabled,
                onCheckRemindersClick = settingsViewModel::checkTripRemindersNow,
            )
        }

        composable(Routes.SEARCH) {
            val viewModel: CitySearchViewModel = viewModel(factory = AppViewModelFactory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            CitySearchScreen(
                query = viewModel.query,
                uiState = uiState,
                onQueryChange = viewModel::onQueryChange,
                onAddCity = viewModel::addCity,
                onRemoveCity = viewModel::removeCity,
                onBackClick = navController::goBack,
            )
        }

        composable(
            route = Routes.WEATHER,
            arguments = listOf(
                navArgument(WeatherViewModel.CITY_ID_KEY) { type = NavType.StringType },
            ),
        ) { entry ->
            val viewModel: WeatherViewModel = viewModel(factory = AppViewModelFactory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
            val outfit by viewModel.outfit.collectAsStateWithLifecycle()
            val cityId = entry.arguments?.getString(WeatherViewModel.CITY_ID_KEY)

            WeatherDetailsScreen(
                uiState = uiState,
                outfit = outfit,
                isRefreshing = isRefreshing,
                temperatureUnit = temperatureUnit,
                onRefresh = viewModel::refresh,
                onPlanTripClick = { navController.open(Routes.newTrip(cityId)) },
                onBackClick = navController::goBack,
            )
        }

        composable(
            route = Routes.TRIP,
            arguments = listOf(
                navArgument(TripDetailsViewModel.TRIP_ID_KEY) { type = NavType.LongType },
            ),
        ) {
            val viewModel: TripDetailsViewModel = viewModel(factory = AppViewModelFactory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            TripDetailsScreen(
                uiState = uiState,
                temperatureUnit = temperatureUnit,
                packingActions = PackingActions(
                    onPackedChange = viewModel::setPacked,
                    onAddItem = viewModel::addPackingItem,
                    onRemoveItem = viewModel::removePackingItem,
                ),
                onDeleteTrip = viewModel::removeTrip,
                onBackClick = navController::goBack,
            )
        }

        composable(
            route = Routes.TRIP_EDIT,
            arguments = listOf(
                navArgument(TripEditViewModel.CITY_ID_KEY) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) {
            val viewModel: TripEditViewModel = viewModel(factory = AppViewModelFactory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            TripEditScreen(
                uiState = uiState,
                onCitySelect = viewModel::selectCity,
                onDatesSelect = viewModel::setDates,
                onNoteChange = viewModel::setNote,
                onSaveClick = viewModel::save,
                onAddCityClick = { navController.open(Routes.SEARCH) },
                onClose = navController::goBack,
            )
        }
    }
}

private fun NavBackStackEntry.isTab(): Boolean = Tab.fromRoute(destination.route) != null

/** launchSingleTop: екі рет жылдам басылса, бірдей экран екі рет ашылмайды. */
private fun NavHostController.open(route: String) {
    navigate(route) { launchSingleTop = true }
}

/** Қойындыны ашады. Басқа қойындылардың күйі сақталады, ал «Қалалар» әрқашан ең төменде тұрады. */
private fun NavHostController.openTab(tab: Tab) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Артқа қайтады, бірақ бірінші экранды ешқашан жаппайды. */
private fun NavHostController.goBack() {
    if (previousBackStackEntry != null) popBackStack()
}
