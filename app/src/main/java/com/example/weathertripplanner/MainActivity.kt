package com.example.weathertripplanner

import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.compose.ui.Modifier
import com.example.weathertripplanner.ui.navigation.AppNavigation
import com.example.weathertripplanner.ui.theme.WeatherTripPlannerTheme

/** The only Activity of the app. All screens are Compose functions inside it. */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // savedInstanceState is null when the user opens the app, and not null after a rotation.
        if (savedInstanceState == null) {
            (application as WeatherTripPlannerApp).container.workManagerScheduler
                .scheduleMorningUpdate()
        }

        setContent {
            WeatherTripPlannerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    AppNavigation(
                        // Protects the left and right sides from the camera cutout
                        // and from navigation buttons when the phone is rotated.
                        modifier = Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                        ),
                    )
                }
            }
        }
    }
}
