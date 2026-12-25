package com.example.weathertripplanner.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.weathertripplanner.domain.logic.TripReminders
import java.time.Instant
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** What the Settings screen shows about background updates. */
data class BackgroundUpdateStatus(
    val isRunning: Boolean = false,
    /** The "Update now" job is planned, but it waits for internet or for the next attempt. */
    val isWaiting: Boolean = false,
    /** Null if the next run is not planned. */
    val nextRun: Instant? = null,
)

/** Plans background work. Android decides the exact moment when the work really starts. */
class WorkManagerScheduler(context: Context) {

    private val workManager = WorkManager.getInstance(context.applicationContext)

    /** The worker waits until the phone has internet. */
    private val needsInternet = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    /**
     * Plans an update every 24 hours, starting at the next 07:00.
     *
     * It is safe to call this function many times. The work has a unique name, and the UPDATE
     * policy changes the existing work instead of creating a second one.
     */
    fun scheduleMorningUpdate() {
        val nextMorning = nextMorningRun(ZonedDateTime.now())

        val request = PeriodicWorkRequestBuilder<WeatherUpdateWorker>(24, TimeUnit.HOURS)
            .setNextScheduleTimeOverride(nextMorning.toInstant().toEpochMilli())
            .setConstraints(needsInternet)
            // After a failure wait 15 minutes, then 30 minutes, then 60 minutes.
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .addTag(WeatherUpdateWorker.TAG_MORNING)
            .build()

        workManager.enqueueUniquePeriodicWork(
            MORNING_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    /** Runs the same worker once, as soon as there is internet. Useful for a demonstration. */
    fun runUpdateNow() {
        val request = OneTimeWorkRequestBuilder<WeatherUpdateWorker>()
            .setConstraints(needsInternet)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .build()

        workManager.enqueueUniqueWork(MANUAL_WORK_NAME, ExistingWorkPolicy.KEEP, request)
    }

    /**
     * Plans a check of tomorrow's trips every 24 hours, starting at the next 19:00.
     * It needs no internet: trips and forecasts are saved on the phone.
     */
    fun scheduleTripReminders() {
        val nextEvening = TripReminders.nextRun(ZonedDateTime.now())

        val request = PeriodicWorkRequestBuilder<TripReminderWorker>(24, TimeUnit.HOURS)
            .setNextScheduleTimeOverride(nextEvening.toInstant().toEpochMilli())
            .addTag(TripReminderWorker.TAG_EVENING)
            .build()

        workManager.enqueueUniquePeriodicWork(
            REMINDER_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun cancelTripReminders() {
        workManager.cancelUniqueWork(REMINDER_WORK_NAME)
    }

    /** Checks tomorrow's trips right now. Useful for a demonstration. */
    fun checkTripRemindersNow() {
        workManager.enqueueUniqueWork(
            MANUAL_REMINDER_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<TripReminderWorker>().build(),
        )
    }

    fun observeStatus(): Flow<BackgroundUpdateStatus> = combine(
        workManager.getWorkInfosForUniqueWorkFlow(MORNING_WORK_NAME),
        workManager.getWorkInfosForUniqueWorkFlow(MANUAL_WORK_NAME),
    ) { morning, manual ->
        BackgroundUpdateStatus(
            isRunning = (morning + manual).any { it.state == WorkInfo.State.RUNNING },
            isWaiting = manual.any { it.state == WorkInfo.State.ENQUEUED },
            nextRun = morning.firstOrNull { it.state == WorkInfo.State.ENQUEUED }
                ?.let { Instant.ofEpochMilli(it.nextScheduleTimeMillis) },
        )
    }

    private companion object {
        const val MORNING_WORK_NAME = "morning-weather-update"
        const val MANUAL_WORK_NAME = "manual-weather-update"
        const val REMINDER_WORK_NAME = "evening-trip-reminder"
        const val MANUAL_REMINDER_WORK_NAME = "manual-trip-reminder"
    }
}

/** The time when the user wants to have fresh weather. */
val MORNING_TIME: LocalTime = LocalTime.of(7, 0)

/** Returns the next 07:00 after [now]: today if it is still early, otherwise tomorrow. */
fun nextMorningRun(now: ZonedDateTime): ZonedDateTime {
    val todayMorning = now.with(MORNING_TIME)
    return if (now < todayMorning) todayMorning else todayMorning.plusDays(1)
}
