package com.example.weathertripplanner.ui.map

import com.example.weathertripplanner.domain.model.MapLayer

/** Мәнді түске айналдыратын шкала. Екі нүктенің арасындағы түс біртіндеп өзгереді. */
class ColorScale(private vararg val stops: Pair<Double, Int>) {

    val min: Double get() = stops.first().first
    val max: Double get() = stops.last().first

    /** Түс ARGB түрінде: 0xAARRGGBB. */
    fun colorAt(value: Double): Int {
        if (value <= min) return stops.first().second
        val next = stops.indexOfFirst { value <= it.first }
        if (next == -1) return stops.last().second
        val (startValue, startColor) = stops[next - 1]
        val (endValue, endColor) = stops[next]
        return mix(startColor, endColor, (value - startValue) / (endValue - startValue))
    }

    private fun mix(from: Int, to: Int, part: Double): Int =
        listOf(24, 16, 8, 0).fold(0) { color, shift ->
            val start = (from ushr shift) and 0xFF
            val end = (to ushr shift) and 0xFF
            color or ((start + (end - start) * part).toInt() shl shift)
        }
}

/** Синоптиктердің картасындағыдай: суық – күлгін мен көк, жылы – сары мен қызыл. */
private val temperatureScale = ColorScale(
    -40.0 to 0xFF7B3FB5.toInt(),
    -25.0 to 0xFF3F51C9.toInt(),
    -10.0 to 0xFF2E8BE0.toInt(),
    0.0 to 0xFF39B8D6.toInt(),
    10.0 to 0xFF3FBF8A.toInt(),
    20.0 to 0xFFB8C93A.toInt(),
    27.0 to 0xFFF5A623.toInt(),
    35.0 to 0xFFE8502F.toInt(),
    45.0 to 0xFFB31330.toInt(),
)

/** Жауын-шашын ықтималдығы, пайызбен. */
private val precipitationScale = ColorScale(
    0.0 to 0xFF5B6785.toInt(),
    30.0 to 0xFF4C8FC4.toInt(),
    60.0 to 0xFF2D6FDB.toInt(),
    100.0 to 0xFF5B36C9.toInt(),
)

/** Жел, км/сағ. */
private val windScale = ColorScale(
    0.0 to 0xFF4F7A78.toInt(),
    15.0 to 0xFF3BA384.toInt(),
    30.0 to 0xFFD9A62B.toInt(),
    50.0 to 0xFFE0552F.toInt(),
    80.0 to 0xFFA3217A.toInt(),
)

val MapLayer.colorScale: ColorScale
    get() = when (this) {
        MapLayer.TEMPERATURE -> temperatureScale
        MapLayer.PRECIPITATION -> precipitationScale
        MapLayer.WIND -> windScale
    }
