package com.example.weathertripplanner.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.weathertripplanner.domain.model.TripList

/**
 * Жоспарланған сапар. Бір қалаға бірнеше сапар болуы мүмкін (бір-көп байланысы).
 * Қала жойылса, оның сапарлары да жойылады.
 */
@Entity(
    tableName = "trips",
    indices = [Index(value = ["city_id"]), Index(value = ["start_date"])],
    foreignKeys = [
        ForeignKey(
            entity = CityEntity::class,
            parentColumns = ["id"],
            childColumns = ["city_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class TripEntity(
    /** 0 мәні «Room нөмірді өзі берсін» дегенді білдіреді. */
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "city_id") val cityId: String,
    @ColumnInfo(name = "start_date") val startDate: String,
    @ColumnInfo(name = "end_date") val endDate: String,
    @ColumnInfo(name = "note") val note: String,
    /** Room enum мәнін атауымен, мәтін түрінде сақтайды. */
    @ColumnInfo(name = "list", defaultValue = "PLANNED") val list: TripList = TripList.PLANNED,
    @ColumnInfo(name = "is_favorite", defaultValue = "0") val isFavorite: Boolean = false,
)

/** Сапар, оның қаласы және сол қаланың ауа райы – бәрі бір сұраныспен алынады. */
data class TripWithCity(
    @Embedded val trip: TripEntity,
    @Relation(entity = CityEntity::class, parentColumn = "city_id", entityColumn = "id")
    val city: CityWithWeather,
)

/** Бір тізімдегі сапарлар саны. Бос тізімдер сұраныс нәтижесіне кірмейді. */
data class TripListCount(
    @ColumnInfo(name = "list") val list: TripList,
    @ColumnInfo(name = "trip_count") val count: Int,
)
