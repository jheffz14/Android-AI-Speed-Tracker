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

/** Detections found in one camera frame. Boxes are relative to the upright image. */
data class DetectedFrame(
    val detections: List<Detection>,
    val imageAspectRatio: Float,
)
