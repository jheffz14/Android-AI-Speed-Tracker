package com.aispeedtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.aispeedtracker.feature.camera.presentation.CameraScreen
import com.aispeedtracker.feature.home.presentation.HomeScreen
import com.aispeedtracker.feature.settings.presentation.SettingsScreen
import com.aispeedtracker.ui.theme.AISpeedTrackerTheme

private const val SCREEN_HOME = 0
private const val SCREEN_CAMERA = 1
private const val SCREEN_SETTINGS = 2

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AISpeedTrackerTheme {
                var screen by rememberSaveable { mutableStateOf(SCREEN_HOME) }
                when (screen) {
                    // Back returns to the home screen before it closes the app.
                    SCREEN_CAMERA -> {
                        BackHandler { screen = SCREEN_HOME }
                        CameraScreen()
                    }
                    SCREEN_SETTINGS -> {
                        BackHandler { screen = SCREEN_HOME }
                        SettingsScreen(onBack = { screen = SCREEN_HOME })
                    }
                    else -> HomeScreen(
                        onStartCamera = { screen = SCREEN_CAMERA },
                        onOpenSettings = { screen = SCREEN_SETTINGS },
                    )
                }
            }
        }
    }
}
