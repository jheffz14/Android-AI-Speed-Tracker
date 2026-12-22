package com.aispeedtracker.feature.speed.data

import com.aispeedtracker.feature.detection.domain.BoundingBox
import com.aispeedtracker.feature.tracking.domain.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedEstimatorTest {
    private fun track(id: Int, centerX: Float, centerY: Float = 0.5f) = Track(
        id = id,
        label = "bottle",
        confidence = 0.9f,
        box = BoundingBox(
            left = centerX - 0.05f,
            top = centerY - 0.05f,
            right = centerX + 0.05f,
            bottom = centerY + 0.05f,
        ),
    )

    @Test
    fun givesPixelSpeedAndNoKmhWithoutCalibration() {
        val estimator = SpeedEstimator()
        estimator.windowSize = 2
        estimator.update(listOf(track(1, 0.2f)), 1000, 500, 0L, 0f)
        val result = estimator.update(listOf(track(1, 0.4f)), 1000, 500, 1000L, 0f)

        val speed = result.getValue(1)
        assertEquals(200f, speed.pxPerSec, 0.5f)
        assertNull(speed.kmh)
    }

    @Test
    fun givesKmhWhenSceneWidthIsSet() {
        val estimator = SpeedEstimator()
        estimator.windowSize = 2
        estimator.update(listOf(track(1, 0.2f)), 1000, 500, 0L, 1f)
        val result = estimator.update(listOf(track(1, 0.4f)), 1000, 500, 1000L, 1f)

        // 0.2 of a 1 meter wide view in 1 second is 0.2 m/s = 0.72 km/h.
        val speed = result.getValue(1)
        assertEquals(0.72f, speed.kmh!!, 0.01f)
    }

    @Test
    fun needsTwoSamplesBeforeItReportsSpeed() {
        val estimator = SpeedEstimator()
        val result = estimator.update(listOf(track(1, 0.2f)), 1000, 500, 0L, 0f)

        assertTrue(result.isEmpty())
    }

    @Test
    fun forgetsTracksThatAreGone() {
        val estimator = SpeedEstimator()
        estimator.windowSize = 2
        estimator.update(listOf(track(1, 0.2f)), 1000, 500, 0L, 0f)
        estimator.update(emptyList(), 1000, 500, 1000L, 0f)
        val result = estimator.update(listOf(track(1, 0.2f)), 1000, 500, 2000L, 0f)

        // The old sample was removed, so the track starts again and has no speed yet.
        assertTrue(result.isEmpty())
    }

    @Test
    fun countsPathInPixelsAndMeters() {
        val estimator = SpeedEstimator()
        estimator.windowSize = 2
        estimator.update(listOf(track(1, 0.2f)), 1000, 500, 0L, 1f)
        val result = estimator.update(listOf(track(1, 0.4f)), 1000, 500, 1000L, 1f)

        // A shift of 0.2 of a 1000 pixel wide view is 200 px. With a 1 m scene
        // width that is 0.2 m.
        val speed = result.getValue(1)
        assertEquals(200f, speed.distancePx, 0.5f)
        assertEquals(0.2f, speed.distanceMeters, 0.01f)
    }

    @Test
    fun countsZeroMetersWithoutCalibration() {
        val estimator = SpeedEstimator()
        estimator.windowSize = 2
        estimator.update(listOf(track(1, 0.2f)), 1000, 500, 0L, 0f)
        val result = estimator.update(listOf(track(1, 0.4f)), 1000, 500, 1000L, 0f)

        val speed = result.getValue(1)
        assertEquals(200f, speed.distancePx, 0.5f)
        assertEquals(0f, speed.distanceMeters, 0.001f)
    }
}