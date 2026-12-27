package com.example.weathertripplanner.viewmodel

import com.example.weathertripplanner.domain.model.TripList

/** «Сапарлар» экранындағы қойындылар: бес тізім және «Таңдаулы». */
enum class TripsTab(
    /** «Таңдаулы» тізім емес, бөлек белгі, сондықтан оның мәні null. */
    val list: TripList?,
) {
    PLANNED(TripList.PLANNED),
    TRAVELLING(TripList.TRAVELLING),
    VISITED(TripList.VISITED),
    DREAM(TripList.DREAM),
    POSTPONED(TripList.POSTPONED),
    FAVORITES(null);

    companion object {
        fun of(list: TripList): TripsTab = entries.first { it.list == list }
    }
}
