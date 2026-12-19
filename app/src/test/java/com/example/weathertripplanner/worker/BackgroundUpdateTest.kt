package com.example.weathertripplanner.worker

import com.example.weathertripplanner.data.repository.RefreshResult
import com.example.weathertripplanner.domain.model.WeatherError
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class BackgroundUpdateTest {

    private val success = RefreshResult.Success
    private val noInternet = RefreshResult.Failure(WeatherError.NO_INTERNET)
    private val cityRemoved = RefreshResult.Failure(WeatherError.CITY_NOT_SAVED)

    @Test
    fun `before 7 in the morning the update is planned for today`() {
        val now = ZonedDateTime.parse("2026-01-10T05:30:00+05:00[Asia/Almaty]")

        assertEquals(
            ZonedDateTime.parse("2026-01-10T07:00:00+05:00[Asia/Almaty]"),
            nextMorningRun(now),
        )
    }

    @Test
    fun `at 7 or later the update is planned for tomorrow`() {
        val tomorrow = ZonedDateTime.parse("2026-02-01T07:00:00+05:00[Asia/Almaty]")

        listOf("07:00:00", "07:00:01", "23:59:59").forEach { time ->
            val now = ZonedDateTime.parse("2026-01-31T$time+05:00[Asia/Almaty]")
            assertEquals(time, tomorrow, nextMorningRun(now))
        }
    }

    @Test
    fun `it stays 7 in the morning when the clocks change in London`() {
        // In the night to 29 March 2026 the clocks in London go forward by one hour.
        val now = ZonedDateTime.parse("2026-03-28T12:00:00+00:00[Europe/London]")

        assertEquals(
            ZonedDateTime.parse("2026-03-29T07:00:00+01:00[Europe/London]"),
            nextMorningRun(now),
        )
    }

    @Test
    fun `worker succeeds when every city is updated or the list is empty`() {
        assertEquals(UpdateOutcome.SUCCESS, decideUpdateOutcome(listOf(success, success), 0))
        assertEquals(UpdateOutcome.SUCCESS, decideUpdateOutcome(emptyList(), 0))
    }

    @Test
    fun `worker tries again 3 times and then gives up`() {
        val results = listOf(success, noInternet)

        assertEquals(UpdateOutcome.RETRY, decideUpdateOutcome(results, runAttemptCount = 0))
        assertEquals(UpdateOutcome.RETRY, decideUpdateOutcome(results, runAttemptCount = 2))
        assertEquals(UpdateOutcome.GIVE_UP, decideUpdateOutcome(results, runAttemptCount = 3))
    }

    @Test
    fun `a city removed during the update is not a failure`() {
        assertEquals(UpdateOutcome.SUCCESS, decideUpdateOutcome(listOf(success, cityRemoved), 0))
    }
}
