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
import com.aispeedtracker.ui.theme.AISpeedTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AISpeedTrackerTheme {
                var cameraOpen by rememberSaveable { mutableStateOf(false) }
                if (cameraOpen) {
                    // Back returns to the home screen before it closes the app.
                    BackHandler { cameraOpen = false }
                    CameraScreen()
                } else {
                    HomeScreen(onStartCamera = { cameraOpen = true })
                }
            }
        }
    }
}
