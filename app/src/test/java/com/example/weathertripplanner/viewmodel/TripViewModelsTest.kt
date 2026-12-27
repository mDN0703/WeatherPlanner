package com.example.weathertripplanner.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.example.weathertripplanner.data.repository.OutfitRepository
import com.example.weathertripplanner.data.repository.PackingRepository
import com.example.weathertripplanner.data.repository.TripRepository
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.logic.BodyPart
import com.example.weathertripplanner.domain.logic.PackingEntry
import com.example.weathertripplanner.domain.logic.PackingItem
import com.example.weathertripplanner.domain.model.TripList
import com.example.weathertripplanner.domain.model.TripStatus
import com.example.weathertripplanner.domain.model.WeatherError
import com.example.weathertripplanner.testutil.FakePackingDao
import com.example.weathertripplanner.testutil.FakeTripDao
import com.example.weathertripplanner.testutil.FakeWeatherApi
import com.example.weathertripplanner.testutil.FakeWeatherDao
import com.example.weathertripplanner.testutil.MainDispatcherRule
import com.example.weathertripplanner.testutil.TestData
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Сапарларға қатысты үш экранның ViewModel-дерін тексереді. «Бүгін» – 2026 жылғы 10 қаңтар. */
@OptIn(ExperimentalCoroutinesApi::class)
class TripViewModelsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val almaty = TestData.almaty
    private val api = FakeWeatherApi { TestData.forecastDto() }
    private val weatherDao = FakeWeatherDao()
    private val weatherRepository = WeatherRepository(
        api = api,
        dao = weatherDao,
        ioDispatcher = mainDispatcherRule.dispatcher,
    )
    private val tripRepository = TripRepository(
        dao = FakeTripDao(weatherDao),
        ioDispatcher = mainDispatcherRule.dispatcher,
    )
    private val packingRepository = PackingRepository(
        dao = FakePackingDao(),
        tripRepository = tripRepository,
        ioDispatcher = mainDispatcherRule.dispatcher,
    )
    private val today = Clock.fixed(Instant.parse("2026-01-10T06:00:00Z"), ZoneOffset.UTC)

    /** Экран ашық тұрғандай күйді тыңдайды. */
    private fun TestScope.collect(state: StateFlow<*>) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { state.collect {} }
    }

    private suspend fun addTrip(start: String, end: String): Long =
        tripRepository.addTrip(almaty.id, LocalDate.parse(start), LocalDate.parse(end), "")

    private fun TestScope.openTrip(tripId: Long): TripDetailsViewModel {
        val viewModel = TripDetailsViewModel(
            savedStateHandle = SavedStateHandle(mapOf(TripDetailsViewModel.TRIP_ID_KEY to tripId)),
            tripRepository = tripRepository,
            weatherRepository = weatherRepository,
            outfitRepository = OutfitRepository(weatherRepository, tripRepository),
            packingRepository = packingRepository,
        )
        collect(viewModel.uiState)
        return viewModel
    }

    private fun createEditViewModel(cityId: String? = null) = TripEditViewModel(
        savedStateHandle = SavedStateHandle(mapOf(TripEditViewModel.CITY_ID_KEY to cityId)),
        weatherRepository = weatherRepository,
        tripRepository = tripRepository,
    )

    @Test
    fun `list is Loading first and Empty when there are no trips`() = runTest {
        val viewModel = TripsViewModel(tripRepository, today)
        assertEquals(TripsUiState.Loading, viewModel.uiState.value)

        collect(viewModel.uiState)
        advanceUntilIdle()

        assertEquals(TripsUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `list shows status and best day, finished trips are at the end`() = runTest {
        weatherRepository.addCity(almaty)
        weatherRepository.refreshCity(almaty.id)
        val finished = addTrip("2026-01-01", "2026-01-02")
        val soon = addTrip("2026-01-12", "2026-01-13")
        val later = addTrip("2026-03-01", "2026-03-05")
        val viewModel = TripsViewModel(tripRepository, today)
        collect(viewModel.uiState)
        advanceUntilIdle()

        val trips = (viewModel.uiState.value as TripsUiState.Success).trips

        assertEquals(listOf(soon, later, finished), trips.map { it.trip.id })
        assertEquals(TripStatus.Upcoming(daysLeft = 2), trips[0].status)
        // 13 қаңтар 12 қаңтардан сәл жылырақ, екеуі де ашық.
        assertEquals(LocalDate.of(2026, 1, 13), trips[0].bestDay?.date)
        assertNull(trips[1].bestDay)
        assertEquals(TripStatus.Finished, trips[2].status)
    }

    private fun TestScope.openTrips(): TripsViewModel {
        val viewModel = TripsViewModel(tripRepository, today)
        collect(viewModel.uiState)
        advanceUntilIdle()
        return viewModel
    }

    private fun TripsViewModel.success() = uiState.value as TripsUiState.Success

    @Test
    fun `trip that started today is in the travelling tab with a message`() = runTest {
        weatherRepository.addCity(almaty)
        val started = addTrip("2026-01-10", "2026-01-12")
        val viewModel = openTrips()

        tripRepository.moveTripsByDate(LocalDate.now(today))
        advanceUntilIdle()

        assertTrue(viewModel.success().trips.isEmpty())
        val move = viewModel.movedTrips.value.single()
        viewModel.selectTab(TripsTab.of(move.to))
        advanceUntilIdle()
        assertEquals(TripsTab.TRAVELLING, viewModel.success().selectedTab)
        assertEquals(started, viewModel.success().trips.single().trip.id)

        viewModel.dismissMovedTrips()
        assertTrue(viewModel.movedTrips.value.isEmpty())
    }

    @Test
    fun `selected tab shows only its own trips`() = runTest {
        weatherRepository.addCity(almaty)
        val planned = addTrip("2026-01-12", "2026-01-13")
        val dream = addTrip("2026-03-01", "2026-03-05")
        tripRepository.moveTrip(dream, TripList.DREAM)
        val viewModel = openTrips()

        assertEquals(TripsTab.PLANNED, viewModel.success().selectedTab)
        assertEquals(listOf(planned), viewModel.success().trips.map { it.trip.id })

        viewModel.selectTab(TripsTab.DREAM)
        advanceUntilIdle()
        assertEquals(TripsTab.DREAM, viewModel.success().selectedTab)
        assertEquals(listOf(dream), viewModel.success().trips.map { it.trip.id })

        viewModel.selectTab(TripsTab.VISITED)
        advanceUntilIdle()
        assertTrue(viewModel.success().trips.isEmpty())
    }

    @Test
    fun `moving a trip and marking it as favorite update the counters`() = runTest {
        weatherRepository.addCity(almaty)
        addTrip("2026-01-12", "2026-01-13")
        val moved = addTrip("2026-03-01", "2026-03-05")
        val viewModel = openTrips()
        assertEquals(2, viewModel.success().counts[TripsTab.PLANNED])
        assertEquals(0, viewModel.success().counts[TripsTab.FAVORITES])

        viewModel.moveTrip(moved, TripList.POSTPONED)
        viewModel.setFavorite(moved, true)
        advanceUntilIdle()

        val counts = viewModel.success().counts
        assertEquals(1, counts[TripsTab.PLANNED])
        assertEquals(1, counts[TripsTab.POSTPONED])
        assertEquals(1, counts[TripsTab.FAVORITES])

        viewModel.selectTab(TripsTab.FAVORITES)
        advanceUntilIdle()
        assertEquals(listOf(moved), viewModel.success().trips.map { it.trip.id })
    }

    @Test
    fun `finished trip is not moved until the user agrees`() = runTest {
        weatherRepository.addCity(almaty)
        val finished = addTrip("2026-01-01", "2026-01-02")
        val viewModel = openTrips()

        val item = viewModel.success().trips.single()
        assertTrue(item.suggestVisited)
        assertEquals(TripList.PLANNED, item.trip.list)

        viewModel.moveTrip(finished, TripList.VISITED)
        viewModel.selectTab(TripsTab.VISITED)
        advanceUntilIdle()

        assertFalse(viewModel.success().trips.single().suggestVisited)
    }

    @Test
    fun `new trip can be saved only with a city and dates`() = runTest {
        weatherRepository.addCity(almaty)
        weatherRepository.addCity(TestData.tokyo)
        val viewModel = createEditViewModel()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.canSave)

        viewModel.selectCity(TestData.tokyo.id)
        assertFalse(viewModel.uiState.value.canSave)

        viewModel.setDates(LocalDate.of(2026, 1, 12), LocalDate.of(2026, 1, 14))
        viewModel.setNote("  Музей  ")
        assertTrue(viewModel.uiState.value.canSave)

        viewModel.save()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isSaved)
        val trip = tripRepository.observeTrips().first().single()
        assertEquals(TestData.tokyo, trip.destination.city)
        assertEquals(LocalDate.of(2026, 1, 12), trip.startDate)
        assertEquals("Музей", trip.note)
    }

    @Test
    fun `city is selected when the screen is opened from its weather`() = runTest {
        weatherRepository.addCity(almaty)
        weatherRepository.addCity(TestData.tokyo)

        val viewModel = createEditViewModel(cityId = TestData.tokyo.id)
        advanceUntilIdle()

        assertEquals(TestData.tokyo.id, viewModel.uiState.value.selectedCityId)
    }

    @Test
    fun `trip details load the weather and prepare advice`() = runTest {
        weatherRepository.addCity(almaty)
        val viewModel = openTrip(addTrip("2026-01-10", "2026-01-11"))
        assertEquals(TripDetailsUiState.Loading, viewModel.uiState.value)

        advanceUntilIdle()

        val state = viewModel.uiState.value as TripDetailsUiState.Success
        assertEquals(1, api.requestCount)
        assertEquals(2, state.days.size)
        assertEquals(LocalDate.of(2026, 1, 11), state.bestDay?.date)
        val jacket = PackingEntry.Suggested(PackingItem.WARM_JACKET, isPacked = false)
        assertTrue(jacket in state.checklist.entries)
        assertNull(state.offlineReason)
    }

    @Test
    fun `trip clothes cover the body and do not repeat the packing list`() = runTest {
        weatherRepository.addCity(almaty)
        val viewModel = openTrip(addTrip("2026-01-10", "2026-01-11"))
        advanceUntilIdle()

        val parts = (viewModel.uiState.value as TripDetailsUiState.Success).clothes.map { it.bodyPart }

        assertTrue(parts.containsAll(listOf(BodyPart.TOP, BodyPart.BOTTOM, BodyPart.FEET)))
        assertFalse(BodyPart.EXTRA in parts)
    }

    @Test
    fun `distant trip has no clothes yet`() = runTest {
        weatherRepository.addCity(almaty)
        val viewModel = openTrip(addTrip("2026-03-01", "2026-03-05"))
        advanceUntilIdle()

        assertTrue((viewModel.uiState.value as TripDetailsUiState.Success).clothes.isEmpty())
    }

    @Test
    fun `user packs a suggestion and own item`() = runTest {
        weatherRepository.addCity(almaty)
        val viewModel = openTrip(addTrip("2026-01-10", "2026-01-11"))
        advanceUntilIdle()
        fun checklist() = (viewModel.uiState.value as TripDetailsUiState.Success).checklist
        val suggestions = checklist().entries.size

        viewModel.addPackingItem("Паспорт")
        advanceUntilIdle()
        checklist().entries.forEach { viewModel.setPacked(it, isPacked = true) }
        advanceUntilIdle()

        assertEquals(suggestions + 1, checklist().packedCount)
        assertTrue(checklist().isComplete)

        val passport = checklist().entries.last() as PackingEntry.Own
        viewModel.removePackingItem(passport.id)
        advanceUntilIdle()
        assertEquals(suggestions, checklist().entries.size)
    }

    @Test
    fun `own item can be added before the forecast is ready`() = runTest {
        weatherRepository.addCity(almaty)
        val viewModel = openTrip(addTrip("2026-03-01", "2026-03-05"))

        viewModel.addPackingItem("Билет")
        advanceUntilIdle()

        val state = viewModel.uiState.value as TripDetailsUiState.Success
        assertNull(state.bestDay)
        assertEquals("Билет", (state.checklist.entries.single() as PackingEntry.Own).name)
    }

    @Test
    fun `trip details keep saved weather when there is no internet`() = runTest {
        weatherRepository.addCity(almaty)
        weatherRepository.refreshCity(almaty.id)
        api.answer = { throw IOException() }

        val viewModel = openTrip(addTrip("2026-01-10", "2026-01-11"))
        advanceUntilIdle()

        val state = viewModel.uiState.value as TripDetailsUiState.Success
        assertEquals(WeatherError.NO_INTERNET, state.offlineReason)
        assertEquals(2, state.days.size)
    }

    @Test
    fun `deleted trip becomes NotFound`() = runTest {
        weatherRepository.addCity(almaty)
        val viewModel = openTrip(addTrip("2026-01-10", "2026-01-11"))
        advanceUntilIdle()

        viewModel.removeTrip()
        advanceUntilIdle()

        assertEquals(TripDetailsUiState.NotFound, viewModel.uiState.value)
    }
}
