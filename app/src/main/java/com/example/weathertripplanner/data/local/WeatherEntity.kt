package com.example.weathertripplanner.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.weathertripplanner.domain.model.WeatherCondition

/**
 * The forecast of one city for one day. A 7-day forecast is 7 rows.
 *
 * The primary key is the pair (city_id, date), so the same day cannot be stored twice.
 * SQLite also builds an index for this key, which makes searching by city_id fast.
 *
 * CASCADE: when a city is deleted, SQLite deletes its forecast too.
 */
@Entity(
    tableName = "daily_weather",
    primaryKeys = ["city_id", "date"],
    foreignKeys = [
        ForeignKey(
            entity = CityEntity::class,
            parentColumns = ["id"],
            childColumns = ["city_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class WeatherEntity(
    @ColumnInfo(name = "city_id") val cityId: String,
    /** Date as text, for example "2026-01-31". Dates in this format sort correctly. */
    @ColumnInfo(name = "date") val date: String,
    @ColumnInfo(name = "min_temperature") val minTemperature: Double,
    @ColumnInfo(name = "max_temperature") val maxTemperature: Double,
    /** Room saves an enum as text, for example "RAIN". */
    @ColumnInfo(name = "weather_condition") val weatherCondition: WeatherCondition,
    @ColumnInfo(name = "precipitation_probability") val precipitationProbability: Int?,
    @ColumnInfo(name = "wind_speed") val windSpeed: Double,
)

/** The current weather of one city. There is at most one row per city. */
@Entity(
    tableName = "current_weather",
    foreignKeys = [
        ForeignKey(
            entity = CityEntity::class,
            parentColumns = ["id"],
            childColumns = ["city_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class CurrentWeatherEntity(
    @PrimaryKey
    @ColumnInfo(name = "city_id") val cityId: String,
    @ColumnInfo(name = "temperature") val temperature: Double,
    @ColumnInfo(name = "apparent_temperature") val apparentTemperature: Double,
    @ColumnInfo(name = "humidity") val humidity: Int,
    @ColumnInfo(name = "precipitation") val precipitation: Double,
    @ColumnInfo(name = "wind_speed") val windSpeed: Double,
    @ColumnInfo(name = "weather_condition") val weatherCondition: WeatherCondition,
    /** Time zone of the city, for example "Asia/Almaty". */
    @ColumnInfo(name = "time_zone") val timeZone: String,
    /** When the phone saved this forecast, in milliseconds. */
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

/** The result of a query: one city together with its saved weather. This is not a table. */
data class CityWithWeather(
    @Embedded val city: CityEntity,
    @Relation(parentColumn = "id", entityColumn = "city_id")
    val current: CurrentWeatherEntity?,
    @Relation(parentColumn = "id", entityColumn = "city_id")
    val daily: List<WeatherEntity>,
    @Relation(parentColumn = "id", entityColumn = "city_id")
    val hourly: List<HourlyWeatherEntity> = emptyList(),
)

@Entity(
    tableName = "hourly_weather",
    primaryKeys = ["city_id", "time"],
    foreignKeys = [
        ForeignKey(
            entity = CityEntity::class,
            parentColumns = ["id"],
            childColumns = ["city_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class HourlyWeatherEntity(
    @ColumnInfo(name = "city_id") val cityId: String,
    @ColumnInfo(name = "time") val time: String,
    @ColumnInfo(name = "temperature") val temperature: Double,
    @ColumnInfo(name = "weather_condition") val weatherCondition: WeatherCondition,
    @ColumnInfo(name = "precipitation_probability") val precipitationProbability: Int?,
    @ColumnInfo(name = "is_day") val isDay: Boolean,
)
