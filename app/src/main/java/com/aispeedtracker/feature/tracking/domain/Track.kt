package com.aispeedtracker.feature.tracking.domain

import com.aispeedtracker.feature.detection.domain.BoundingBox

/** One tracked object. The [id] stays the same while the object is visible. */
data class Track(
    val id: Int,
    val label: String,
    val confidence: Float,
    val box: BoundingBox,
)

/** Tracks found in one camera frame. Boxes are relative to the upright image. */
data class TrackedFrame(
    val tracks: List<Track>,
    val imageAspectRatio: Float,
    val timestampMs: Long,
)
