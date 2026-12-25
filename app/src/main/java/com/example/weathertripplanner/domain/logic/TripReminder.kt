package com.example.weathertripplanner.domain.logic

import com.example.weathertripplanner.domain.model.DailyForecast
import com.example.weathertripplanner.domain.model.Trip
import com.example.weathertripplanner.domain.model.TripList
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZonedDateTime

/** Сапар туралы бір еске салу. Мәтіні UI қабатында құралады. */
data class TripReminder(
    val trip: Trip,
    /** Сапар бүгін басталады: Android еске салуды түннен кейін ғана іске қосқан. */
    val startsToday: Boolean,
    val checklist: PackingChecklist,
) {
    /** Сапардың бірінші күнінің болжамы. Болжам сақталмаған болса, null. */
    val firstDay: DailyForecast?
        get() = trip.forecastDays().find { it.date == trip.startDate }

    /** Сөмкеге әлі салынбаған заттар саны. */
    val notPackedCount: Int get() = checklist.entries.size - checklist.packedCount
}

/** Қай сапарды және қашан еске салу керегін шешеді. */
object TripReminders {

    /** Кешке заттарды жинауға әлі уақыт бар. */
    val REMINDER_TIME: LocalTime = LocalTime.of(19, 0)

    /**
     * «Жоспарда» тұрған және ертең басталатын сапарлар.
     *
     * Android кешкі жұмысты түн ортасынан кейінге шегеруі мүмкін. Сондықтан түске дейін
     * бүгін басталатын сапарларды да қосамыз, әйтпесе олар еске салынбай қалар еді.
     */
    fun tripsToRemind(trips: List<Trip>, now: LocalDateTime): List<Trip> {
        val today = now.toLocalDate()
        val isMorning = now.toLocalTime() < LocalTime.NOON
        return trips
            .filter { trip ->
                trip.list == TripList.PLANNED &&
                    (trip.startDate == today.plusDays(1) || isMorning && trip.startDate == today)
            }
            .sortedBy { it.startDate }
    }

    /** Келесі 19:00: әлі ерте болса, бүгін, әйтпесе ертең. */
    fun nextRun(now: ZonedDateTime): ZonedDateTime {
        val thisEvening = now.with(REMINDER_TIME)
        return if (now < thisEvening) thisEvening else thisEvening.plusDays(1)
    }
}
