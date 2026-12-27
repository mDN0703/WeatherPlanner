package com.example.weathertripplanner

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.example.weathertripplanner.ui.earth.LocalEarthMap
import com.example.weathertripplanner.ui.format.KAZAKH
import com.example.weathertripplanner.ui.navigation.AppNavigation
import com.example.weathertripplanner.ui.notification.reminderTripId
import com.example.weathertripplanner.ui.theme.WeatherTripPlannerTheme
import kotlinx.coroutines.launch

/** Қолданбаның жалғыз Activity-і. Барлық экран – оның ішіндегі Compose функциялары. */
class MainActivity : ComponentActivity() {

    /** Хабарландыру арқылы ашылатын сапар. */
    private var tripToOpen by mutableStateOf<Long?>(null)

    /** Телефон тілі басқа болса да, қолданба (күнтізбені қоса) қазақша жұмыс істейді. */
    override fun attachBaseContext(newBase: Context) {
        val configuration = Configuration(newBase.resources.configuration)
        configuration.setLocale(KAZAKH)
        super.attachBaseContext(newBase.createConfigurationContext(configuration))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Қолданба әрқашан қараңғы, сондықтан сағат пен батарея белгілері ақ болады.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val container = (application as WeatherTripPlannerApp).container

        // Пайдаланушы қолданбаны ашқанда savedInstanceState null болады, экран бұрылғанда – жоқ.
        if (savedInstanceState == null) {
            container.workManagerScheduler.scheduleMorningUpdate()
            tripToOpen = intent.reminderTripId()
        }

        setContent {
            WeatherTripPlannerTheme {
                CompositionLocalProvider(LocalEarthMap provides container.earthMap) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        AppNavigation(
                            // Телефон бұрылғанда сол және оң жақты камера ойығынан
                            // және навигация батырмаларынан қорғайды.
                            modifier = Modifier.windowInsetsPadding(
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                            ),
                            tripToOpen = tripToOpen,
                            onTripOpened = { tripToOpen = null },
                        )
                    }
                }
            }
        }
    }

    /**
     * Қолданба экранға шыққан сайын күні келген сапарларды тізімдер арасында ауыстырады.
     * onCreate жеткіліксіз: қолданба түні бойы ашық тұрып, таңертең қайта көрсетілуі мүмкін.
     */
    override fun onStart() {
        super.onStart()
        val container = (application as WeatherTripPlannerApp).container
        lifecycleScope.launch { container.tripRepository.moveTripsByDate() }
    }

    /** Қолданба ашық тұрғанда хабарландыру басылды. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        tripToOpen = intent.reminderTripId()
    }
}
