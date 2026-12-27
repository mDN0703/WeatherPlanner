package com.example.weathertripplanner.domain.logic

import com.example.weathertripplanner.domain.model.Trip
import com.example.weathertripplanner.domain.model.TripList
import java.time.LocalDate

/** Бір сапардың күніне қарай жаңа тізімге ауысуы. */
data class TripMove(
    val tripId: Long,
    val cityName: String,
    val to: TripList,
)

/**
 * Күні келген сапарды қай тізімге ауыстыру керегін шешеді:
 * басталса – «Сапардамын», аяқталса – «Барып келдім».
 */
object TripListMover {

    fun moves(trips: List<Trip>, today: LocalDate): List<TripMove> =
        trips.mapNotNull { trip ->
            targetList(trip, today)?.let { TripMove(trip.id, trip.destination.city.name, it) }
        }

    /** Сапар орнында қалуы керек болса, null қайтарады. */
    fun targetList(trip: Trip, today: LocalDate): TripList? {
        // «Арман» мен «Кейінге қалдырылды» – пайдаланушының шешімі, оларға тимейміз.
        if (trip.list != TripList.PLANNED && trip.list != TripList.TRAVELLING) return null
        val target = when {
            today > trip.endDate -> TripList.VISITED
            today >= trip.startDate -> TripList.TRAVELLING
            // Сапар әлі басталған жоқ. Пайдаланушы ерте шығып кетсе де, тізімді өзгертпейміз.
            else -> return null
        }
        return target.takeIf { it != trip.list }
    }
}
