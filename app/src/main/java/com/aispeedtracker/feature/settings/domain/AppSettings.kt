package com.aispeedtracker.feature.settings.domain

/**
 * User settings for detection, tracking and speed.
 * [sceneWidthMeters] is the real width of the camera view in meters.
 * A value of 0 means no calibration: the app shows pixel speed only.
 */
data class AppSettings(
    val confidenceThreshold: Float = 0.35f,
    val maxObjects: Int = 10,
    val duplicateOverlap: Float = 0.5f,
    val minIoU: Float = 0.3f,
    val maxMissedFrames: Int = 5,
    val speedWindow: Int = 5,
    val sceneWidthMeters: Float = 0f,
)
