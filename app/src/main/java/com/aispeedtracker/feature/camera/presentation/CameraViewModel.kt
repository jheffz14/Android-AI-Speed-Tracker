package com.aispeedtracker.feature.camera.presentation

import android.app.Application
import androidx.camera.core.ImageAnalysis
import androidx.lifecycle.AndroidViewModel
import com.aispeedtracker.feature.camera.data.CameraFrameAnalyzer
import com.aispeedtracker.feature.detection.data.LiteRtObjectDetector
import com.aispeedtracker.feature.settings.data.SettingsRepository
import com.aispeedtracker.feature.settings.domain.AppSettings
import com.aispeedtracker.feature.tracking.data.IouTracker
import com.aispeedtracker.feature.tracking.domain.TrackedFrame
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository.get(application)
    val settings: StateFlow<AppSettings> = settingsRepository.settings
    private val detector = LiteRtObjectDetector(application)
    private val tracker = IouTracker()
    private val _frame = MutableStateFlow<TrackedFrame?>(null)
    val frame: StateFlow<TrackedFrame?> = _frame.asStateFlow()

    val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    val analyzer: ImageAnalysis.Analyzer = CameraFrameAnalyzer(
        detector = detector,
        tracker = tracker,
        settings = { settingsRepository.current },
    ) { result ->
        _frame.value = result
    }

    override fun onCleared() {
        analysisExecutor.shutdown()
        detector.close()
    }
}
