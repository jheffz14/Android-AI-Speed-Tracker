package com.aispeedtracker.feature.detection.domain

/** Box edges from 0 to 1, in image coordinates (top-left corner is 0,0). */
data class BoundingBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

data class Detection(
    val label: String,
    val confidence: Float,
    val box: BoundingBox,
)

/** Limits for one detection pass. */
data class DetectionOptions(
    val confidenceThreshold: Float = 0.35f,
    val maxObjects: Int = 10,
    val duplicateOverlap: Float = 0.5f,
)
