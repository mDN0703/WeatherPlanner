package com.example.weathertripplanner.ui.format

import com.example.weathertripplanner.domain.model.TemperatureUnit
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/*
 * Деректі экрандағы мәтінге айналдыратын шағын функциялар.
 * Мұнда Compose жоқ, сондықтан оларды unit тестпен тексеруге болады.
 */

/** Қолданба қазақ тілінде, сондықтан күндер мен айлар да қазақша жазылады. */
val KAZAKH: Locale = Locale.forLanguageTag("kk")

/** Мысалы: Цельсиймен -3.4 -> "−3°". */
fun formatTemperature(celsius: Double, unit: TemperatureUnit): String {
    val degrees = unit.fromCelsius(celsius).roundToInt()
    return if (degrees < 0) "−${-degrees}°" else "$degrees°"
}

/** Қазақстанда жел м/с өлшемімен айтылады, ал Open-Meteo км/сағ жібереді. 1 м/с = 3.6 км/сағ. */
fun windSpeedMetersPerSecond(kmh: Double): Int = (kmh / 3.6).roundToInt()

private val shortWeekday = DateTimeFormatter.ofPattern("EEE", KAZAKH)
private val fullWeekday = DateTimeFormatter.ofPattern("EEEE", KAZAKH)
private val shortDay = DateTimeFormatter.ofPattern("d MMM", KAZAKH)
private val fullDay = DateTimeFormatter.ofPattern("d MMMM", KAZAKH)
private val hourFormat = DateTimeFormatter.ofPattern("HH:mm", KAZAKH)
private val dateTimeFormat = DateTimeFormatter.ofPattern("d MMM, HH:mm", KAZAKH)

private fun String.capitalized(): String = replaceFirstChar { it.titlecase(KAZAKH) }

/** Мысалы: "Сб" */
fun formatWeekday(date: LocalDate): String = shortWeekday.format(date).capitalized()

/** Мысалы: "19 жел." */
fun formatDay(date: LocalDate): String = shortDay.format(date)

/** Мысалы: "Сенбі, 19 желтоқсан" */
fun formatFullDay(date: LocalDate): String =
    "${fullWeekday.format(date).capitalized()}, ${fullDay.format(date)}"

/** Мысалы: "18–21 желтоқсан" немесе "30 желтоқсан – 4 қаңтар". */
fun formatDateRange(start: LocalDate, end: LocalDate): String = when {
    start == end -> fullDay.format(start)
    YearMonth.from(start) == YearMonth.from(end) -> "${start.dayOfMonth}–${fullDay.format(end)}"
    else -> "${fullDay.format(start)} – ${fullDay.format(end)}"
}

/** Мысалы: "14:00" */
fun formatHour(time: LocalDateTime): String = hourFormat.format(time)

/** Мысалы: "16 жел., 07:02", телефонның уақыт белдеуімен. */
fun formatDateTime(time: Instant, zone: ZoneId = ZoneId.systemDefault()): String =
    dateTimeFormat.format(time.atZone(zone))
