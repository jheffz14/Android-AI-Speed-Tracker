package com.aispeedtracker.feature.tracking.domain

import com.aispeedtracker.feature.detection.domain.BoundingBox
import com.aispeedtracker.feature.speed.domain.SpeedEstimate

/** One tracked object. The [id] stays the same while the object is visible. */
data class Track(
    val id: Int,
    val label: String,
    val confidence: Float,
    val box: BoundingBox,
)

/**
 * Tracks found in one camera frame. Boxes are relative to the upright image.
 * [speeds] holds the estimated speed for each track id that has enough samples.
 */
data class TrackedFrame(
    val tracks: List<Track>,
    val imageAspectRatio: Float,
    val timestampMs: Long,
    val imageWidth: Int = 1,
    val imageHeight: Int = 1,
    val speeds: Map<Int, SpeedEstimate> = emptyMap(),
)
