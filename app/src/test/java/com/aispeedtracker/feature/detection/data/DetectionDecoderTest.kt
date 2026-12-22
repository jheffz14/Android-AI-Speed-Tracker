package com.aispeedtracker.feature.detection.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectionDecoderTest {
    private val labels = listOf("person", "bicycle", "car", "???", "dog")

    // Each box is top, left, bottom, right.
    @Test
    fun keepsOnlyConfidentDetectionsAndSortsByScore() {
        val locations = floatArrayOf(
            0.1f, 0.2f, 0.5f, 0.6f,
            0.0f, 0.0f, 0.9f, 0.9f,
            0.3f, 0.3f, 0.4f, 0.4f,
            0.3f, 0.3f, 0.4f, 0.4f,
            0.5f, 0.5f, 0.5f, 0.6f,
        )
        val categories = floatArrayOf(0f, 2f, 4f, 3f, 1f)
        val scores = floatArrayOf(0.7f, 0.9f, 0.2f, 0.95f, 0.8f)

        val result = decodeDetections(locations, categories, scores, labels, 0.5f)

        assertEquals(2, result.size)
        assertEquals("car", result[0].label)
        assertEquals(0.9f, result[0].confidence, 0.0001f)
        assertEquals("person", result[1].label)
        assertEquals(0.2f, result[1].box.left, 0.0001f)
        assertEquals(0.1f, result[1].box.top, 0.0001f)
        assertEquals(0.6f, result[1].box.right, 0.0001f)
        assertEquals(0.5f, result[1].box.bottom, 0.0001f)
    }

    @Test
    fun dropsBoxThatOverlapsStrongerBoxInSameArea() {
        val locations = floatArrayOf(
            0.1f, 0.1f, 0.5f, 0.5f,
            0.12f, 0.12f, 0.5f, 0.5f,
        )
        val categories = floatArrayOf(0f, 1f)
        val scores = floatArrayOf(0.6f, 0.9f)

        val result = decodeDetections(
            locations = locations,
            categories = categories,
            scores = scores,
            labels = labels,
            confidenceThreshold = 0.5f,
            maxObjects = 10,
            duplicateOverlap = 0.5f,
        )

        assertEquals(1, result.size)
        assertEquals("bicycle", result[0].label)
    }

    @Test
    fun keepsRealObjectsWhenDuplicatesNeedToBeDropped() {
        // Two boxes for one object, then a car and a person that are far apart.
        val locations = floatArrayOf(
            0.10f, 0.10f, 0.40f, 0.40f,
            0.11f, 0.11f, 0.41f, 0.41f,
            0.50f, 0.50f, 0.90f, 0.90f,
            0.20f, 0.55f, 0.35f, 0.95f,
        )
        val categories = floatArrayOf(0f, 0f, 2f, 0f)
        val scores = floatArrayOf(0.90f, 0.70f, 0.60f, 0.55f)

        val result = decodeDetections(
            locations = locations,
            categories = categories,
            scores = scores,
            labels = labels,
            confidenceThreshold = 0.5f,
            maxObjects = 2,
            duplicateOverlap = 0.5f,
        )

        // Both duplicates must be gone before the cap is applied, so the car and
        // the person stay and the two boxes of one object take no room.
        assertEquals(2, result.size)
        assertEquals("person", result[0].label)
        assertEquals("car", result[1].label)
    }

    @Test
    fun skipsUnknownCategoryIndex() {
        val result = decodeDetections(
            locations = floatArrayOf(0f, 0f, 1f, 1f),
            categories = floatArrayOf(99f),
            scores = floatArrayOf(0.9f),
            labels = labels,
            confidenceThreshold = 0.5f,
        )
        assertTrue(result.isEmpty())
    }
}