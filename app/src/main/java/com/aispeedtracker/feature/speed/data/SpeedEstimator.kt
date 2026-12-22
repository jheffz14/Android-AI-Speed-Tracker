package com.aispeedtracker.feature.speed.data

import com.aispeedtracker.feature.speed.domain.SpeedEstimate
import com.aispeedtracker.feature.tracking.domain.Track
import kotlin.math.sqrt

/**
 * Estimates the speed of each track from the movement of its box center.
 * It keeps the last [windowSize] samples per track, so a longer window gives
 * smoother values but reacts slower. Speed is always in pixels per second.
 * When [sceneWidthMeters] is above 0, it also gives km/h.
 */
class SpeedEstimator {
    private data class Sample(val x: Float, val y: Float, val timeMs: Long)

    private val samplesByTrack = HashMap<Int, ArrayDeque<Sample>>()

    var windowSize: Int = DEFAULT_WINDOW_SIZE

    fun update(
        tracks: List<Track>,
        imageWidth: Int,
        imageHeight: Int,
        timestampMs: Long,
        sceneWidthMeters: Float,
    ): Map<Int, SpeedEstimate> {
        val aliveIds = tracks.map { it.id }.toSet()
        samplesByTrack.keys.retainAll(aliveIds)
        val window = windowSize.coerceAtLeast(2)
        val result = HashMap<Int, SpeedEstimate>()

        for (track in tracks) {
            val centerX = (track.box.left + track.box.right) / 2f
            val centerY = (track.box.top + track.box.bottom) / 2f
            val samples = samplesByTrack.getOrPut(track.id) { ArrayDeque() }
            samples.addLast(Sample(centerX, centerY, timestampMs))
            while (samples.size > window) samples.removeFirst()
            if (samples.size < 2) continue

            val first = samples.first()
            val last = samples.last()
            val seconds = (last.timeMs - first.timeMs) / 1000f
            if (seconds <= 0f) continue

            val deltaX = last.x - first.x
            val deltaY = last.y - first.y
            val pixelX = deltaX * imageWidth
            val pixelY = deltaY * imageHeight
            val pxPerSec = sqrt(pixelX * pixelX + pixelY * pixelY) / seconds

            val kmh = if (sceneWidthMeters > 0f && imageWidth > 0) {
                // The scene width covers the full image width. The height uses the same scale.
                val metersX = deltaX * sceneWidthMeters
                val metersY = deltaY * sceneWidthMeters * imageHeight / imageWidth
                sqrt(metersX * metersX + metersY * metersY) / seconds * 3.6f
            } else {
                null
            }
            result[track.id] = SpeedEstimate(pxPerSec = pxPerSec, kmh = kmh)
        }
        return result
    }

    companion object {
        private const val DEFAULT_WINDOW_SIZE = 5
    }
}
