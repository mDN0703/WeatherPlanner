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
 * NASA-ның екі үлкен картасы: күндізгі Жер және түнгі қала шамдары (8192 × 4096 пиксель).
 *
 * Бүкіл картаны ашсақ, әрқайсысы 134 МБ жад алар еді. Сондықтан [BitmapRegionDecoder]
 * тек керек қаланың айналасын ғана ашады. Дайын суреттер [pictures] ішінде сақталады.
 * Карталар қолданбаның ішінде, сондықтан бәрі интернетсіз де жұмыс істейді.
 */
class EarthMap(private val resources: Resources) {

    private val pictureMutex = Mutex()
    private val globeMutex = Mutex()
    private val pictures = LruCache<EarthPicture, Bitmap>(MAX_PICTURES)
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

    private fun decode(picture: EarthPicture): Bitmap {
        val decoder = if (picture.isDay) {
            dayDecoder ?: openDecoder(R.raw.earth_day).also { dayDecoder = it }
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

    /** Глобусқа төрт есе кішірейтілген карта (2048 × 1024) жеткілікті. */
    private fun readTexture(@RawRes mapRes: Int): EarthTexture {
        val options = BitmapFactory.Options().apply { inSampleSize = 4 }
        val bitmap = checkNotNull(
            resources.openRawResource(mapRes).use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            },
        )
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        bitmap.recycle()
        return EarthTexture(width, height, pixels)
    }

    private companion object {
        const val MAX_PICTURES = 30
        const val GLOBE_SIZE = 600
    }
}
