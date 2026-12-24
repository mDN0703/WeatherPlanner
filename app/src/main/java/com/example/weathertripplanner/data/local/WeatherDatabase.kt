package com.example.weathertripplanner.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** The local database of the app. It is a file on the phone, so it works without internet. */
@Database(
    entities = [
        CityEntity::class,
        WeatherEntity::class,
        CurrentWeatherEntity::class,
        TripEntity::class,
        HourlyWeatherEntity::class,
        MapCurrentEntity::class,
        MapDailyEntity::class,
        PackedSuggestionEntity::class,
        OwnPackingItemEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
abstract class WeatherDatabase : RoomDatabase() {

    abstract fun weatherDao(): WeatherDao
    abstract fun tripDao(): TripDao
    abstract fun mapWeatherDao(): MapWeatherDao
    abstract fun packingDao(): PackingDao

    companion object {
        /** Жинау тізімінің екі жаңа кестесін қосады. Сапарлар сол күйінде қалады. */
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `packed_suggestions` (" +
                        "`trip_id` INTEGER NOT NULL, " +
                        "`item` TEXT NOT NULL, " +
                        "PRIMARY KEY(`trip_id`, `item`), " +
                        "FOREIGN KEY(`trip_id`) REFERENCES `trips`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `own_packing_items` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`trip_id` INTEGER NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`is_packed` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`trip_id`) REFERENCES `trips`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_own_packing_items_trip_id` " +
                        "ON `own_packing_items` (`trip_id`)",
                )
            }
        }

        /**
         * Ауа райы картасының екі жаңа кестесін қосады. Бұрынғы кестелерге тиіспейді,
         * сондықтан қалалар мен сапарлар сол күйінде қалады.
         */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `map_current_weather` (" +
                        "`place_id` TEXT NOT NULL, " +
                        "`temperature` REAL NOT NULL, " +
                        "`apparent_temperature` REAL NOT NULL, " +
                        "`humidity` INTEGER NOT NULL, " +
                        "`precipitation` REAL NOT NULL, " +
                        "`wind_speed` REAL NOT NULL, " +
                        "`weather_condition` TEXT NOT NULL, " +
                        "`time_zone` TEXT NOT NULL, " +
                        "`updated_at` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`place_id`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `map_daily_weather` (" +
                        "`place_id` TEXT NOT NULL, " +
                        "`date` TEXT NOT NULL, " +
                        "`min_temperature` REAL NOT NULL, " +
                        "`max_temperature` REAL NOT NULL, " +
                        "`weather_condition` TEXT NOT NULL, " +
                        "`precipitation_probability` INTEGER, " +
                        "`wind_speed` REAL NOT NULL, " +
                        "PRIMARY KEY(`place_id`, `date`), " +
                        "FOREIGN KEY(`place_id`) REFERENCES `map_current_weather`(`place_id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
            }
        }
        /** Сапарларға тізім мен «Таңдаулы» белгісін қосады. Ескі сапарлар өшпейді, «Жоспарда» тұрады. */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trips ADD COLUMN list TEXT NOT NULL DEFAULT 'PLANNED'")
                db.execSQL("ALTER TABLE trips ADD COLUMN is_favorite INTEGER NOT NULL DEFAULT 0")
            }
        }
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cities ADD COLUMN region TEXT")
                db.execSQL("CREATE TABLE IF NOT EXISTS hourly_weather (city_id TEXT NOT NULL, time TEXT NOT NULL, temperature REAL NOT NULL, weather_condition TEXT NOT NULL, precipitation_probability INTEGER, is_day INTEGER NOT NULL, PRIMARY KEY(city_id, time), FOREIGN KEY(city_id) REFERENCES cities(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
            }
        }
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `trips` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `city_id` TEXT NOT NULL, `start_date` TEXT NOT NULL, `end_date` TEXT NOT NULL, `note` TEXT NOT NULL, FOREIGN KEY(`city_id`) REFERENCES `cities`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trips_city_id` ON `trips` (`city_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trips_start_date` ON `trips` (`start_date`)")
            }
        }
        /** Called only once, from AppContainer, so the app has exactly one database object. */
        fun create(context: Context): WeatherDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                WeatherDatabase::class.java,
                "weather_trip_planner.db",
            ).addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
            ).build()
    }
}
