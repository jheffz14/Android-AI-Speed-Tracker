package com.aispeedtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.aispeedtracker.feature.camera.presentation.CameraScreen
import com.aispeedtracker.ui.theme.AISpeedTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AISpeedTrackerTheme {
                CameraScreen()
            }
        }
    }
}
