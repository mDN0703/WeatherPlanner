package com.example.weathertripplanner.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.weathertripplanner.WeatherTripPlannerApp
import com.example.weathertripplanner.data.repository.RefreshResult
import com.example.weathertripplanner.domain.model.WeatherError
import java.time.Instant
import kotlinx.coroutines.CancellationException

/** Updates the weather of all saved cities in the background, even when the app is closed. */
class WeatherUpdateWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as WeatherTripPlannerApp).container

        val decision = try {
            val results = container.weatherRepository.refreshAllCities()
            decideUpdateOutcome(results.values, runAttemptCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // For example, the database could not be opened. Never crash in the background.
            Log.w(TAG, "Background update failed", e)
            if (runAttemptCount < MAX_RETRIES) UpdateOutcome.RETRY else UpdateOutcome.GIVE_UP
        }

        if (decision == UpdateOutcome.SUCCESS) {
            container.settingsRepository.setLastBackgroundUpdate(Instant.now())
        }
        if (decision == UpdateOutcome.RETRY) {
            return Result.retry()
        }

        // This run is finished, so plan the next one for tomorrow morning.
        // Without this line every run would start 24 hours after the previous run ENDED,
        // and the update would slowly move from 07:00 to a later time.
        // The manual "Update now" job does not touch the morning plan.
        if (TAG_MORNING in tags) container.workManagerScheduler.scheduleMorningUpdate()

        return if (decision == UpdateOutcome.SUCCESS) Result.success() else Result.failure()
    }

    companion object {
        const val TAG_MORNING = "morning-update"
        const val MAX_RETRIES = 3
        private const val TAG = "WeatherUpdateWorker"
    }
}

enum class UpdateOutcome { SUCCESS, RETRY, GIVE_UP }

/**
 * Decides what the worker should do after it tried to update every city.
 *
 * - Every city was updated (or the list is empty): SUCCESS.
 * - Something failed: RETRY, but not more than [WeatherUpdateWorker.MAX_RETRIES] times.
 * - A city was deleted during the update: this is normal and is not a failure.
 */
fun decideUpdateOutcome(results: Collection<RefreshResult>, runAttemptCount: Int): UpdateOutcome {
    val hasFailure = results.any { result ->
        result is RefreshResult.Failure && result.error != WeatherError.CITY_NOT_SAVED
    }
    return when {
        !hasFailure -> UpdateOutcome.SUCCESS
        runAttemptCount < WeatherUpdateWorker.MAX_RETRIES -> UpdateOutcome.RETRY
        else -> UpdateOutcome.GIVE_UP
    }
}
