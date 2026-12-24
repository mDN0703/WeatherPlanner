package com.example.weathertripplanner.data

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.weathertripplanner.data.local.OwnPackingItemEntity
import com.example.weathertripplanner.data.local.TripEntity
import com.example.weathertripplanner.data.local.WeatherDatabase
import com.example.weathertripplanner.domain.model.TripList
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Қолданба жаңарғанда сақталған сапарлар өшпейтінін тексереді.
 * Ескі дерекқор app/schemas ішіндегі сызбадан жасалады, содан кейін оны Room өзі жаңартады.
 * Жаңа кестелер сызбаға сәйкес келмесе, Room қате шығарады.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class MigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @After
    fun deleteDatabase() {
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun `trips survive the update from version 5`() = checkUpdateFrom(version = 5)

    @Test
    fun `packing list works for an old trip after the update`() = runTest {
        createOldDatabase(version = 5)

        val database = WeatherDatabase.create(context)
        try {
            val dao = database.packingDao()
            assertEquals(emptyList<Any>(), dao.observeOwnItems(tripId = 7).first())
            dao.insertOwnItem(OwnPackingItemEntity(tripId = 7, name = "Паспорт"))
            assertEquals("Паспорт", dao.observeOwnItems(tripId = 7).first().single().name)
        } finally {
            database.close()
        }
    }

    @Test
    fun `trips survive the update from version 4`() = checkUpdateFrom(version = 4)

    @Test
    fun `map tables are empty after the update from version 4`() = runTest {
        createOldDatabase(version = 4)

        val database = WeatherDatabase.create(context)
        try {
            assertEquals(emptyList<Any>(), database.mapWeatherDao().observePlaces().first())
        } finally {
            database.close()
        }
    }

    @Test
    fun `trips survive the update from version 3`() = checkUpdateFrom(version = 3)

    @Test
    fun `trips survive the update from version 2`() = checkUpdateFrom(version = 2)

    private fun checkUpdateFrom(version: Int) = runTest {
        createOldDatabase(version)

        val database = WeatherDatabase.create(context)
        val trips = try {
            database.tripDao().observeTrips().first()
        } finally {
            database.close()
        }

        val expected = TripEntity(
            id = 7,
            cityId = "tokyo",
            startDate = "2026-05-01",
            endDate = "2026-05-03",
            note = "Музей",
            list = TripList.PLANNED,
            isFavorite = false,
        )
        assertEquals(expected, trips.single().trip)
        assertEquals("Tokyo", trips.single().city.city.name)
    }

    private fun createOldDatabase(version: Int) {
        val file = context.getDatabasePath(DATABASE_NAME)
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            readSchema(version).getAsJsonArray("entities").map { it.asJsonObject }.forEach { entity ->
                val table = entity["tableName"].asString
                db.execSQL(entity["createSql"].asString.replace(TABLE_PLACEHOLDER, table))
                entity.getAsJsonArray("indices")?.forEach { index ->
                    val sql = index.asJsonObject["createSql"].asString
                    db.execSQL(sql.replace(TABLE_PLACEHOLDER, table))
                }
            }
            db.execSQL(
                "INSERT INTO cities (id, name, country, latitude, longitude, added_at) " +
                    "VALUES ('tokyo', 'Tokyo', 'Japan', 35.0, 139.0, 1)",
            )
            // 4-нұсқада сапардың тізімі мен белгісі бар, ескі нұсқаларда олар әлі жоқ.
            if (version >= 4) {
                db.execSQL(
                    "INSERT INTO trips (id, city_id, start_date, end_date, note, list, is_favorite) " +
                        "VALUES (7, 'tokyo', '2026-05-01', '2026-05-03', 'Музей', 'PLANNED', 0)",
                )
                db.version = version
                return@use
            }
            db.execSQL(
                "INSERT INTO trips (id, city_id, start_date, end_date, note) " +
                    "VALUES (7, 'tokyo', '2026-05-01', '2026-05-03', 'Музей')",
            )
            db.version = version
        }
    }

    /** Тесттер app қалтасынан іске қосылады, сондықтан жол schemas сөзінен басталады. */
    private fun readSchema(version: Int): JsonObject {
        val file = File("schemas/${WeatherDatabase::class.java.name}/$version.json")
        return JsonParser.parseString(file.readText()).asJsonObject.getAsJsonObject("database")
    }

    private companion object {
        const val DATABASE_NAME = "weather_trip_planner.db"
        const val TABLE_PLACEHOLDER = "\${TABLE_NAME}"
    }
}
