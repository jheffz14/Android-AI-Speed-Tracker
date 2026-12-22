package com.aispeedtracker.feature.camera.presentation

import android.app.Application
import androidx.camera.core.ImageAnalysis
import androidx.lifecycle.AndroidViewModel
import com.aispeedtracker.feature.camera.data.CameraFrameAnalyzer
import com.aispeedtracker.feature.detection.data.LiteRtObjectDetector
import com.aispeedtracker.feature.detection.domain.DetectedFrame
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraViewModel(application: Application) : AndroidViewModel(application) {
    private val detector = LiteRtObjectDetector(application)
    private val _frame = MutableStateFlow<DetectedFrame?>(null)
    val frame: StateFlow<DetectedFrame?> = _frame.asStateFlow()

    val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    val analyzer: ImageAnalysis.Analyzer = CameraFrameAnalyzer(detector) { result ->
        _frame.value = result
    }

    override fun onCleared() {
        analysisExecutor.shutdown()
        detector.close()
    }
}
