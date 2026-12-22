package com.aispeedtracker.feature.tracking.data

import com.aispeedtracker.feature.detection.domain.BoundingBox
import com.aispeedtracker.feature.detection.domain.Detection
import com.aispeedtracker.feature.tracking.domain.ObjectTracker
import com.aispeedtracker.feature.tracking.domain.Track

/**
 * Matches detections to existing tracks by overlap (IoU). A track keeps its id while
 * the object stays visible and is dropped after [maxMissedFrames] frames without a match.
 */
class IouTracker(
    private val minIou: Float = DEFAULT_MIN_IOU,
    private val maxMissedFrames: Int = DEFAULT_MAX_MISSED_FRAMES,
) : ObjectTracker {
    private class State(
        val id: Int,
        var label: String,
        var confidence: Float,
        var box: BoundingBox,
        var missedFrames: Int = 0,
    )

    private val states = mutableListOf<State>()
    private var nextId = 1

    override fun update(detections: List<Detection>): List<Track> {
        // Find all track/detection pairs that overlap enough and share a label.
        val pairs = ArrayList<Pair<Int, Int>>()
        states.forEachIndexed { trackIndex, state ->
            detections.forEachIndexed { detectionIndex, detection ->
                if (detection.label != state.label) return@forEachIndexed
                if (iou(state.box, detection.box) >= minIou) {
                    pairs += trackIndex to detectionIndex
                }
            }
        }
        pairs.sortByDescending { (trackIndex, detectionIndex) ->
            iou(states[trackIndex].box, detections[detectionIndex].box)
        }

        val matchedTracks = BooleanArray(states.size)
        val matchedDetections = BooleanArray(detections.size)
        for ((trackIndex, detectionIndex) in pairs) {
            if (matchedTracks[trackIndex] || matchedDetections[detectionIndex]) continue
            val state = states[trackIndex]
            val detection = detections[detectionIndex]
            state.label = detection.label
            state.confidence = detection.confidence
            state.box = detection.box
            state.missedFrames = 0
            matchedTracks[trackIndex] = true
            matchedDetections[detectionIndex] = true
        }

        for (i in states.indices) {
            if (!matchedTracks[i]) states[i].missedFrames++
        }
        states.removeAll { it.missedFrames > maxMissedFrames }

        // Each unmatched detection starts a new track.
        detections.forEachIndexed { index, detection ->
            if (!matchedDetections[index]) {
                states += State(
                    id = nextId++,
                    label = detection.label,
                    confidence = detection.confidence,
                    box = detection.box,
                )
            }
        }

        return states.map { Track(it.id, it.label, it.confidence, it.box) }
    }

    companion object {
        private const val DEFAULT_MIN_IOU = 0.3f
        private const val DEFAULT_MAX_MISSED_FRAMES = 5
    }
}

/** Intersection over union of two boxes, from 0 (no overlap) to 1 (same box). */
internal fun iou(a: BoundingBox, b: BoundingBox): Float {
    val left = maxOf(a.left, b.left)
    val top = maxOf(a.top, b.top)
    val right = minOf(a.right, b.right)
    val bottom = minOf(a.bottom, b.bottom)
    val intersection = (right - left).coerceAtLeast(0f) * (bottom - top).coerceAtLeast(0f)
    if (intersection <= 0f) return 0f
    val areaA = (a.right - a.left) * (a.bottom - a.top)
    val areaB = (b.right - b.left) * (b.bottom - b.top)
    val union = areaA + areaB - intersection
    return if (union <= 0f) 0f else intersection / union
}
