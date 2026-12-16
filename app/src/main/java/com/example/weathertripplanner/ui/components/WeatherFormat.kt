package com.example.weathertripplanner.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Brush
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.domain.model.WeatherCondition
import com.example.weathertripplanner.domain.model.WeatherCondition.CLEAR
import com.example.weathertripplanner.domain.model.WeatherCondition.DRIZZLE
import com.example.weathertripplanner.domain.model.WeatherCondition.FOG
import com.example.weathertripplanner.domain.model.WeatherCondition.FREEZING_DRIZZLE
import com.example.weathertripplanner.domain.model.WeatherCondition.FREEZING_RAIN
import com.example.weathertripplanner.domain.model.WeatherCondition.MAINLY_CLEAR
import com.example.weathertripplanner.domain.model.WeatherCondition.OVERCAST
import com.example.weathertripplanner.domain.model.WeatherCondition.PARTLY_CLOUDY
import com.example.weathertripplanner.domain.model.WeatherCondition.RAIN
import com.example.weathertripplanner.domain.model.WeatherCondition.RAIN_SHOWERS
import com.example.weathertripplanner.domain.model.WeatherCondition.SNOW
import com.example.weathertripplanner.domain.model.WeatherCondition.SNOW_SHOWERS
import com.example.weathertripplanner.domain.model.WeatherCondition.THUNDERSTORM
import com.example.weathertripplanner.domain.model.WeatherCondition.THUNDERSTORM_WITH_HAIL
import com.example.weathertripplanner.domain.model.WeatherCondition.UNKNOWN
import com.example.weathertripplanner.ui.theme.SkyClear
import com.example.weathertripplanner.ui.theme.SkyCloudy
import com.example.weathertripplanner.ui.theme.SkyFog
import com.example.weathertripplanner.ui.theme.SkyRain
import com.example.weathertripplanner.ui.theme.SkySnow
import com.example.weathertripplanner.ui.theme.SkyStorm
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/*
 * Small helpers that turn weather data into things the user can see:
 * text, icons and colors.
 */

@get:StringRes
val WeatherCondition.labelRes: Int
    get() = when (this) {
        CLEAR -> R.string.condition_clear
        MAINLY_CLEAR -> R.string.condition_mainly_clear
        PARTLY_CLOUDY -> R.string.condition_partly_cloudy
        OVERCAST -> R.string.condition_overcast
        FOG -> R.string.condition_fog
        DRIZZLE -> R.string.condition_drizzle
        FREEZING_DRIZZLE -> R.string.condition_freezing_drizzle
        RAIN -> R.string.condition_rain
        FREEZING_RAIN -> R.string.condition_freezing_rain
        SNOW -> R.string.condition_snow
        RAIN_SHOWERS -> R.string.condition_rain_showers
        SNOW_SHOWERS -> R.string.condition_snow_showers
        THUNDERSTORM -> R.string.condition_thunderstorm
        THUNDERSTORM_WITH_HAIL -> R.string.condition_thunderstorm_hail
        UNKNOWN -> R.string.condition_unknown
    }

@get:DrawableRes
val WeatherCondition.iconRes: Int
    get() = when (this) {
        CLEAR -> R.drawable.ic_weather_sunny
        MAINLY_CLEAR -> R.drawable.ic_weather_mostly_sunny
        PARTLY_CLOUDY -> R.drawable.ic_weather_partly_cloudy
        OVERCAST -> R.drawable.ic_weather_cloudy
        FOG -> R.drawable.ic_weather_fog
        DRIZZLE -> R.drawable.ic_weather_drizzle
        RAIN, RAIN_SHOWERS -> R.drawable.ic_weather_rain
        FREEZING_DRIZZLE, FREEZING_RAIN -> R.drawable.ic_weather_sleet
        SNOW, SNOW_SHOWERS -> R.drawable.ic_weather_snow
        THUNDERSTORM, THUNDERSTORM_WITH_HAIL -> R.drawable.ic_weather_thunderstorm
        UNKNOWN -> R.drawable.ic_weather_unknown
    }

/** The "sky" behind the weather icon. */
val WeatherCondition.skyBrush: Brush
    get() = Brush.linearGradient(
        when (this) {
            CLEAR, MAINLY_CLEAR -> SkyClear
            PARTLY_CLOUDY, OVERCAST, UNKNOWN -> SkyCloudy
            FOG -> SkyFog
            DRIZZLE, RAIN, RAIN_SHOWERS, FREEZING_DRIZZLE, FREEZING_RAIN -> SkyRain
            SNOW, SNOW_SHOWERS -> SkySnow
            THUNDERSTORM, THUNDERSTORM_WITH_HAIL -> SkyStorm
        },
    )

/** Example: -3.4 in Celsius becomes "-3°". */
fun formatTemperature(celsius: Double, unit: TemperatureUnit): String =
    "${unit.fromCelsius(celsius).roundToInt()}°"

// The texts of the app are in English, so dates must be in English too.
private val weekdayFormat = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)
private val dayFormat = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val dateTimeFormat = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.ENGLISH)

/** Example: "Wed" */
fun formatWeekday(date: LocalDate): String = weekdayFormat.format(date)

/** Example: "16 Dec" */
fun formatDay(date: LocalDate): String = dayFormat.format(date)

/** Example: "16 Dec, 07:02" in the time zone of the phone. */
fun formatDateTime(time: Instant): String =
    dateTimeFormat.format(time.atZone(ZoneId.systemDefault()))
