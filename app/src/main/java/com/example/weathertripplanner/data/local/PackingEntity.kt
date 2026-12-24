package com.example.weathertripplanner.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.weathertripplanner.domain.logic.PackingItem

/*
 * Жинау тізімінің кестелері. Сапар жойылса, оның тізімі де жойылады (CASCADE).
 */

/**
 * Сөмкеге салынған ұсыныс. Жол бар болса – зат салынған, жоқ болса – әлі салынбаған.
 * Ұсыныстың өзі сақталмайды: оны қолданба болжамнан әр жолы қайта есептейді.
 */
@Entity(
    tableName = "packed_suggestions",
    primaryKeys = ["trip_id", "item"],
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["trip_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class PackedSuggestionEntity(
    @ColumnInfo(name = "trip_id") val tripId: Long,
    @ColumnInfo(name = "item") val item: PackingItem,
)

/** Пайдаланушы өзі қосқан зат. */
@Entity(
    tableName = "own_packing_items",
    indices = [Index(value = ["trip_id"])],
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["trip_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class OwnPackingItemEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "trip_id") val tripId: Long,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "is_packed") val isPacked: Boolean = false,
)
