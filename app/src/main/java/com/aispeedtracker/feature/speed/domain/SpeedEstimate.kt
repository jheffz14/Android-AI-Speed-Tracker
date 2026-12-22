package com.aispeedtracker.feature.speed.domain

/** Speed of one tracked object. [kmh] is null until the scene width is calibrated. */
data class SpeedEstimate(
    val pxPerSec: Float,
    val kmh: Float?,
)
