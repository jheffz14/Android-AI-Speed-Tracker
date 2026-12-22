package com.aispeedtracker.feature.tracking.domain

import com.aispeedtracker.feature.detection.domain.Detection

interface ObjectTracker {
    /** Matches the detections of one frame to existing tracks and returns the active tracks. */
    fun update(detections: List<Detection>): List<Track>
}
