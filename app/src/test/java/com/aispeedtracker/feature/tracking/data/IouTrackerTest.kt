package com.aispeedtracker.feature.tracking.data

import com.aispeedtracker.feature.detection.domain.BoundingBox
import com.aispeedtracker.feature.detection.domain.Detection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IouTrackerTest {
    private fun detection(label: String, left: Float, top: Float, right: Float, bottom: Float) =
        Detection(label = label, confidence = 0.9f, box = BoundingBox(left, top, right, bottom))

    @Test
    fun sameObjectKeepsIdWhenBoxMovesSlightly() {
        val tracker = IouTracker()
        val first = tracker.update(listOf(detection("person", 0.1f, 0.1f, 0.4f, 0.6f)))
        val second = tracker.update(listOf(detection("person", 0.12f, 0.1f, 0.42f, 0.6f)))

        assertEquals(1, first.size)
        assertEquals(first[0].id, second[0].id)
        assertEquals(0.12f, second[0].box.left, 0.0001f)
    }

    @Test
    fun farObjectsGetDifferentIds() {
        val tracker = IouTracker()
        val result = tracker.update(
            listOf(
                detection("person", 0.0f, 0.0f, 0.2f, 0.3f),
                detection("car", 0.7f, 0.7f, 0.95f, 0.95f),
            ),
        )

        assertEquals(2, result.size)
        assertNotEquals(result[0].id, result[1].id)
    }

    @Test
    fun labelChangeKeepsTrackIdAndFirstLabel() {
        val tracker = IouTracker()
        val first = tracker.update(listOf(detection("bottle", 0.1f, 0.1f, 0.4f, 0.6f)))
        val second = tracker.update(listOf(detection("cup", 0.12f, 0.1f, 0.42f, 0.6f)))

        assertEquals(1, second.size)
        assertEquals(first[0].id, second[0].id)
        assertEquals("bottle", second[0].label)
    }

    @Test
    fun trackIsDroppedAfterMaxMissedFrames() {
        val tracker = IouTracker(maxMissedFrames = 2)
        tracker.update(listOf(detection("person", 0.1f, 0.1f, 0.4f, 0.6f)))
        tracker.update(emptyList())
        tracker.update(emptyList())
        val afterLimit = tracker.update(emptyList())

        assertTrue(afterLimit.isEmpty())
    }
}
