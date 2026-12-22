package com.aispeedtracker.feature.detection.data

import com.aispeedtracker.feature.detection.domain.BoundingBox
import com.aispeedtracker.feature.detection.domain.Detection

/**
 * Turns raw model outputs into detections.
 * Box edges arrive in the order top, left, bottom, right, scaled 0 to 1.
 */
internal fun decodeDetections(
    locations: FloatArray,
    categories: FloatArray,
    scores: FloatArray,
    labels: List<String>,
    confidenceThreshold: Float,
): List<Detection> {
    val count = minOf(locations.size / 4, categories.size, scores.size)
    val result = ArrayList<Detection>()
    for (i in 0 until count) {
        val score = scores[i]
        if (!score.isFinite() || score < confidenceThreshold) continue
        val top = locations[i * 4].coerceIn(0f, 1f)
        val left = locations[i * 4 + 1].coerceIn(0f, 1f)
        val bottom = locations[i * 4 + 2].coerceIn(0f, 1f)
        val right = locations[i * 4 + 3].coerceIn(0f, 1f)
        if (right <= left || bottom <= top) continue
        val label = labels.getOrNull(categories[i].toInt()) ?: continue
        if (label == "???") continue
        result += Detection(
            label = label,
            confidence = score,
            box = BoundingBox(left = left, top = top, right = right, bottom = bottom),
        )
    }
    return result.sortedByDescending { it.confidence }
}
