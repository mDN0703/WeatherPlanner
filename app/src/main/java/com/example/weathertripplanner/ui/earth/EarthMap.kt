package com.example.weathertripplanner.ui.earth

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.os.Build
import android.util.LruCache
import androidx.annotation.RawRes
import com.example.weathertripplanner.R
import com.example.weathertripplanner.ui.map.Borders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Қажетті сурет: қай жер, күндіз бе, қанша градус және қандай пішін. */
data class EarthPicture(
    val latitude: Double,
    val longitude: Double,
    val isDay: Boolean,
    val degreesWide: Double,
    val aspectRatio: Double,
)

/**
 * Үлкен картаның бір бөлігі. Бүкіл карта 8 × 4 бөлікке бөлінген, әрқайсысы 45° × 45°.
 * Ауа райы картасы жақындағанда тек экрандағы бөліктер ғана ашылады.
 */
data class EarthTile(val column: Int, val row: Int) {
    val west: Double get() = column * DEGREES - 180.0
    val east: Double get() = west + DEGREES
    val north: Double get() = 90.0 - row * DEGREES
    val south: Double get() = north - DEGREES

    companion object {
        const val COLUMNS = 8
        const val ROWS = 4
        const val DEGREES = 45.0
    }
}

/**
 * NASA-ның екі үлкен картасы: күндізгі Жер және түнгі қала шамдары (8192 × 4096 пиксель).
 *
 * Бүкіл картаны ашсақ, әрқайсысы 134 МБ жад алар еді. Сондықтан [BitmapRegionDecoder]
 * тек керек қаланың айналасын ғана ашады. Дайын суреттер [pictures] ішінде сақталады.
 * Карталар қолданбаның ішінде, сондықтан бәрі интернетсіз де жұмыс істейді.
 */
class EarthMap(private val resources: Resources) {

    private val pictureMutex = Mutex()
    private val globeMutex = Mutex()
    private val worldMutex = Mutex()
    private val pictures = LruCache<EarthPicture, Bitmap>(MAX_PICTURES)
    private val tiles = LruCache<EarthTile, Bitmap>(MAX_TILES)
    private var worldMap: Bitmap? = null
    private var borders: Borders? = null
    private var dayDecoder: BitmapRegionDecoder? = null
    private var nightDecoder: BitmapRegionDecoder? = null
    private var globeRenderer: GlobeRenderer? = null

    /** Бұрын ашылған сурет. Әлі ашылмаған болса, null. */
    fun cachedPicture(picture: EarthPicture): Bitmap? = pictures.get(picture)

    suspend fun loadPicture(picture: EarthPicture): Bitmap = withContext(Dispatchers.IO) {
        // Mutex: екі карта бір уақытта сұраса да, дешифратор бір-бірлеп жұмыс істейді.
        pictureMutex.withLock {
            pictures.get(picture) ?: decode(picture).also { pictures.put(picture, it) }
        }
    }

    /** Айналатын глобус. Ол бірінші рет сұралғанда ғана жасалады. */
    suspend fun loadGlobe(): GlobeRenderer = withContext(Dispatchers.Default) {
        globeMutex.withLock {
            globeRenderer ?: GlobeRenderer(
                size = GLOBE_SIZE,
                day = readTexture(R.raw.earth_day),
                night = readTexture(R.raw.earth_night),
            ).also { globeRenderer = it }
        }
    }

    /** Бүкіл Жер, төрт есе кішірейтілген (2048 × 1024). Ауа райы картасының фоны. */
    suspend fun loadWorldMap(): Bitmap = withContext(Dispatchers.IO) {
        worldMutex.withLock {
            worldMap ?: readBitmap(R.raw.earth_day).also { worldMap = it }
        }
    }

    /** Картаның бір бөлігі толық сапада. Карта жақындағанда фон бұлдырап кетпеуі үшін керек. */
    suspend fun loadTile(tile: EarthTile): Bitmap = withContext(Dispatchers.IO) {
        pictureMutex.withLock {
            tiles.get(tile) ?: decode(tile).also { tiles.put(tile, it) }
        }
    }

    private fun decode(tile: EarthTile): Bitmap {
        val decoder = dayDecoder()
        val width = decoder.width / EarthTile.COLUMNS
        val height = decoder.height / EarthTile.ROWS
        val left = tile.column * width
        val top = tile.row * height
        // RGB_565: бір пиксельге 4 емес, 2 байт. Бір бөлік 2 МБ жад алады.
        val options = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val area = Rect(left, top, left + width, top + height)
        return checkNotNull(decoder.decodeRegion(area, options))
    }

    private fun dayDecoder(): BitmapRegionDecoder =
        dayDecoder ?: openDecoder(R.raw.earth_day).also { dayDecoder = it }

    private fun decode(picture: EarthPicture): Bitmap {
        val decoder = if (picture.isDay) {
            dayDecoder()
        } else {
            nightDecoder ?: openDecoder(R.raw.earth_night).also { nightDecoder = it }
        }
        val crop = EarthCrop.around(
            latitude = picture.latitude,
            longitude = picture.longitude,
            degreesWide = picture.degreesWide,
            aspectRatio = picture.aspectRatio,
            mapWidth = decoder.width,
            mapHeight = decoder.height,
        )
        val area = Rect(crop.left, crop.top, crop.right, crop.bottom)
        return checkNotNull(decoder.decodeRegion(area, BitmapFactory.Options()))
    }

    /** Мемлекеттік шекаралар. */
    suspend fun loadBorders(): Borders = withContext(Dispatchers.IO) {
        worldMutex.withLock {
            borders ?: Borders.read(resources.openRawResource(R.raw.borders)).also { borders = it }
        }
    }

    private fun openDecoder(@RawRes mapRes: Int): BitmapRegionDecoder =
        resources.openRawResource(mapRes).use { stream ->
            val decoder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                BitmapRegionDecoder.newInstance(stream)
            } else {
                // Android 12-ден ескі телефондарда тек осы нұсқасы бар.
                @Suppress("DEPRECATION")
                BitmapRegionDecoder.newInstance(stream, false)
            }
            checkNotNull(decoder)
        }

    /** Төрт есе кішірейтілген карта (2048 × 1024). */
    private fun readBitmap(@RawRes mapRes: Int): Bitmap {
        val options = BitmapFactory.Options().apply { inSampleSize = 4 }
        return checkNotNull(
            resources.openRawResource(mapRes).use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            },
        )
    }

    /** Глобусқа кішірейтілген карта жеткілікті. */
    private fun readTexture(@RawRes mapRes: Int): EarthTexture {
        val bitmap = readBitmap(mapRes)
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        bitmap.recycle()
        return EarthTexture(width, height, pixels)
    }

    private companion object {
        const val MAX_PICTURES = 30
        const val MAX_TILES = 8
        const val GLOBE_SIZE = 600
    }
}
