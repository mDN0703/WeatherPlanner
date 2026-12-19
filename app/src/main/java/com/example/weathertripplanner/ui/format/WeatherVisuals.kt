package com.example.weathertripplanner.ui.format

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.logic.PackingItem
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
import com.example.weathertripplanner.domain.model.WeatherError

/* Ауа райы түрін, қатені және затты мәтінге, иконкаға және түске айналдырады. */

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

/** Түнде күннің орнына ай көрсетіледі. */
@DrawableRes
fun WeatherCondition.iconRes(isDay: Boolean = true): Int = when (this) {
    CLEAR -> if (isDay) R.drawable.ic_weather_sunny else R.drawable.ic_weather_night
    MAINLY_CLEAR ->
        if (isDay) R.drawable.ic_weather_mostly_sunny else R.drawable.ic_weather_night_cloudy
    PARTLY_CLOUDY ->
        if (isDay) R.drawable.ic_weather_partly_cloudy else R.drawable.ic_weather_night_cloudy
    OVERCAST -> R.drawable.ic_weather_cloudy
    FOG -> R.drawable.ic_weather_fog
    DRIZZLE -> R.drawable.ic_weather_drizzle
    RAIN, RAIN_SHOWERS -> R.drawable.ic_weather_rain
    FREEZING_DRIZZLE, FREEZING_RAIN -> R.drawable.ic_weather_sleet
    SNOW, SNOW_SHOWERS -> R.drawable.ic_weather_snow
    THUNDERSTORM, THUNDERSTORM_WITH_HAIL -> R.drawable.ic_weather_thunderstorm
    UNKNOWN -> R.drawable.ic_weather_unknown
}

/** Ауа райына сай NASA фотосы. Фотолардың толық тізімі README.md файлында. */
@DrawableRes
fun WeatherCondition.photoRes(isDay: Boolean = true): Int = when (this) {
    CLEAR, MAINLY_CLEAR, PARTLY_CLOUDY ->
        if (isDay) R.drawable.sky_clear else R.drawable.sky_night
    OVERCAST, UNKNOWN -> R.drawable.sky_clouds
    FOG -> R.drawable.sky_fog
    DRIZZLE, RAIN, RAIN_SHOWERS, FREEZING_DRIZZLE, FREEZING_RAIN -> R.drawable.sky_rain
    SNOW, SNOW_SHOWERS -> R.drawable.sky_snow
    THUNDERSTORM, THUNDERSTORM_WITH_HAIL -> R.drawable.sky_clouds
}

@get:StringRes
val WeatherError.titleRes: Int
    get() = when (this) {
        WeatherError.NO_INTERNET -> R.string.error_no_internet_title
        WeatherError.TIMEOUT -> R.string.error_timeout_title
        WeatherError.SERVER -> R.string.error_server_title
        WeatherError.INVALID_DATA -> R.string.error_invalid_data_title
        WeatherError.CITY_NOT_SAVED -> R.string.error_city_not_saved_title
        WeatherError.UNKNOWN -> R.string.error_unknown_title
    }

@get:StringRes
val WeatherError.messageRes: Int
    get() = when (this) {
        WeatherError.NO_INTERNET -> R.string.error_no_internet_message
        WeatherError.TIMEOUT -> R.string.error_timeout_message
        WeatherError.SERVER -> R.string.error_server_message
        WeatherError.INVALID_DATA -> R.string.error_invalid_data_message
        WeatherError.CITY_NOT_SAVED -> R.string.error_city_not_saved_message
        WeatherError.UNKNOWN -> R.string.error_unknown_message
    }

/** Сөмкеге салатын заттың атауы, себебі және иконкасы. */
class PackingItemVisuals(
    @StringRes val titleRes: Int,
    @StringRes val reasonRes: Int,
    @DrawableRes val iconRes: Int,
)

val PackingItem.visuals: PackingItemVisuals
    get() = when (this) {
        PackingItem.WARM_JACKET -> PackingItemVisuals(
            R.string.packing_warm_jacket,
            R.string.packing_warm_jacket_reason,
            R.drawable.ic_jacket,
        )
        PackingItem.LIGHT_JACKET -> PackingItemVisuals(
            R.string.packing_light_jacket,
            R.string.packing_light_jacket_reason,
            R.drawable.ic_jacket,
        )
        PackingItem.HAT_AND_GLOVES -> PackingItemVisuals(
            R.string.packing_hat,
            R.string.packing_hat_reason,
            R.drawable.ic_hat,
        )
        PackingItem.UMBRELLA -> PackingItemVisuals(
            R.string.packing_umbrella,
            R.string.packing_umbrella_reason,
            R.drawable.ic_umbrella,
        )
        PackingItem.WATERPROOF_SHOES -> PackingItemVisuals(
            R.string.packing_shoes,
            R.string.packing_shoes_reason,
            R.drawable.ic_boots,
        )
        PackingItem.WINDBREAKER -> PackingItemVisuals(
            R.string.packing_windbreaker,
            R.string.packing_windbreaker_reason,
            R.drawable.ic_wind,
        )
        PackingItem.SUNGLASSES -> PackingItemVisuals(
            R.string.packing_sunglasses,
            R.string.packing_sunglasses_reason,
            R.drawable.ic_sunglasses,
        )
        PackingItem.WATER_BOTTLE -> PackingItemVisuals(
            R.string.packing_water,
            R.string.packing_water_reason,
            R.drawable.ic_bottle,
        )
    }
