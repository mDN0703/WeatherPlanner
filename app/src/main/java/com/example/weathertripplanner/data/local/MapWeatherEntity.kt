package com.example.weathertripplanner.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.weathertripplanner.domain.model.WeatherCondition

/*
 * Ауа райы картасының кестелері.
 *
 * Картадағы қалалар пайдаланушының тізіміне қосылмаған, сондықтан олардың ауа райы
 * cities кестесіне байланыспай, бөлек сақталады. Қаланың аты мен орны WorldCities ішінде.
 */

/** Картадағы бір жердің қазіргі ауа райы. */
@Entity(tableName = "map_current_weather")
data class MapCurrentEntity(
    @PrimaryKey
    @ColumnInfo(name = "place_id") val placeId: String,
    @ColumnInfo(name = "temperature") val temperature: Double,
    @ColumnInfo(name = "apparent_temperature") val apparentTemperature: Double,
    @ColumnInfo(name = "humidity") val humidity: Int,
    @ColumnInfo(name = "precipitation") val precipitation: Double,
    @ColumnInfo(name = "wind_speed") val windSpeed: Double,
    @ColumnInfo(name = "weather_condition") val weatherCondition: WeatherCondition,
    @ColumnInfo(name = "time_zone") val timeZone: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

/** Сол жердің бір күнге арналған болжамы. */
@Entity(
    tableName = "map_daily_weather",
    primaryKeys = ["place_id", "date"],
    foreignKeys = [
        ForeignKey(
            entity = MapCurrentEntity::class,
            parentColumns = ["place_id"],
            childColumns = ["place_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class MapDailyEntity(
    @ColumnInfo(name = "place_id") val placeId: String,
    @ColumnInfo(name = "date") val date: String,
    @ColumnInfo(name = "min_temperature") val minTemperature: Double,
    @ColumnInfo(name = "max_temperature") val maxTemperature: Double,
    @ColumnInfo(name = "weather_condition") val weatherCondition: WeatherCondition,
    @ColumnInfo(name = "precipitation_probability") val precipitationProbability: Int?,
    @ColumnInfo(name = "wind_speed") val windSpeed: Double,
)

/** Сұраныстың нәтижесі: жер және оның барлық күні. Бұл кесте емес. */
data class MapPlaceWeather(
    @Embedded val current: MapCurrentEntity,
    @Relation(parentColumn = "place_id", entityColumn = "place_id")
    val daily: List<MapDailyEntity>,
)
