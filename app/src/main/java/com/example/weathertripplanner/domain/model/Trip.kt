package com.example.weathertripplanner.domain.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Жоспарланған сапар: қайда, қай күннен қай күнге дейін. */
data class Trip(
    val id: Long,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val note: String,
    /** Баратын қала және оның сақталған ауа райы. */
    val destination: CityWeather,
    /** Сапар қай тізімде тұр. */
    val list: TripList = TripList.PLANNED,
    /** «Таңдаулы» белгісі тізімге байланысты емес. */
    val isFavorite: Boolean = false,
) {
    /** Сапар күндеріне сәйкес келетін болжам. Болжам әлі шықпаса, тізім бос болады. */
    fun forecastDays(): List<DailyForecast> =
        destination.forecast?.daily.orEmpty().filter { it.date in startDate..endDate }

    fun status(today: LocalDate): TripStatus = when {
        today < startDate -> TripStatus.Upcoming(ChronoUnit.DAYS.between(today, startDate).toInt())
        today > endDate -> TripStatus.Finished
        else -> TripStatus.Ongoing
    }

    /**
     * Сапар бітті, бірақ әлі «Жоспарда» тұр. Мұндайда «Барып келдім» тізіміне жылжытуды ұсынамыз.
     * Әдетте сапарды TripListMover өзі ауыстырады. Ұсыныс қолданба ашық тұрғанда,
     * келесі тексеруге дейін керек.
     */
    fun shouldSuggestVisited(today: LocalDate): Boolean =
        list == TripList.PLANNED && today > endDate

    /** Болжам 7 күнге ғана беріледі. Сапардың бірінші күні болжамға осы күні кіреді. */
    fun forecastAvailableFrom(): LocalDate = startDate.minusDays(FORECAST_DAYS - 1L)

    companion object {
        const val FORECAST_DAYS = 7
    }
}

sealed interface TripStatus {
    data class Upcoming(val daysLeft: Int) : TripStatus
    data object Ongoing : TripStatus
    data object Finished : TripStatus
}
