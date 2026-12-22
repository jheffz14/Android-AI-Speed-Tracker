package com.aispeedtracker.feature.detection.domain

interface ObjectDetector : AutoCloseable {
    /** Side length in pixels of the square RGB image the detector expects. */
    val inputSize: Int

    /** Finds objects in an RGB image of [inputSize] x [inputSize], 3 bytes per pixel. */
    fun detect(rgb: ByteArray, options: DetectionOptions = DetectionOptions()): List<Detection>
}
