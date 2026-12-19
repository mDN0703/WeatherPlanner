package com.example.weathertripplanner.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A city that the user saved. The primary key makes it impossible to save the same city twice.
 * The index on added_at helps SQLite to sort the list of cities.
 */
@Entity(
    tableName = "cities",
    indices = [Index(value = ["added_at"])],
)
data class CityEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "country") val country: String,
    @ColumnInfo(name = "region") val region: String? = null,
    @ColumnInfo(name = "latitude") val latitude: Double,
    @ColumnInfo(name = "longitude") val longitude: Double,
    /** Time in milliseconds. Used to show cities in the order the user added them. */
    @ColumnInfo(name = "added_at") val addedAt: Long,
)
