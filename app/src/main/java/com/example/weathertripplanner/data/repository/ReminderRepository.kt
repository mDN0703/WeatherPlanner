package com.example.weathertripplanner.data.repository

import com.example.weathertripplanner.domain.logic.TripReminder
import com.example.weathertripplanner.domain.logic.TripReminders
import java.time.LocalDateTime
import kotlinx.coroutines.flow.first

/** Еске салуға керек деректі жинайды. Бәрі телефонда сақталған, сондықтан интернет керек емес. */
class ReminderRepository(
    private val tripRepository: TripRepository,
    private val packingRepository: PackingRepository,
) {

    /** Дәл қазір еске салу керек сапарлар. Ондай сапар болмаса, тізім бос. */
    suspend fun getReminders(now: LocalDateTime): List<TripReminder> =
        TripReminders.tripsToRemind(tripRepository.observeTrips().first(), now).map { trip ->
            TripReminder(
                trip = trip,
                startsToday = trip.startDate == now.toLocalDate(),
                checklist = packingRepository.observeChecklist(trip.id).first(),
            )
        }
}
