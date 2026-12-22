package com.aispeedtracker.feature.speed.domain

/**
 * Speed of one tracked object. [kmh] is null until the scene width is calibrated.
 * [distanceMeters] is the path length the object covered since the tracking started
 * and [distancePx] is the same path in pixels.
 */
data class SpeedEstimate(
    val distancePx: Float = 0f,
    val distanceMeters: Float = 0f,
    val pxPerSec: Float,
    val kmh: Float?,
)
