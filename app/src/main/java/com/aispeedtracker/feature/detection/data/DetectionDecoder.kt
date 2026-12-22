package com.aispeedtracker.feature.detection.data

import com.aispeedtracker.feature.detection.domain.BoundingBox
import com.aispeedtracker.feature.detection.domain.Detection

private const val DEFAULT_MAX_OBJECTS = 25
private const val DEFAULT_DUPLICATE_OVERLAP = 0.5f
private const val MIN_BOX_AREA_FRACTION = 0.002f

/**
 * Turns raw model outputs into detections.
 * Box edges arrive in the order top, left, bottom, right, scaled 0 to 1.
 * A box that overlaps a stronger box by at least [duplicateOverlap] is dropped,
 * so the same object does not show two boxes with different labels.
 * Duplicates are removed before [maxObjects] is applied, so the cap counts real objects.
 */
internal fun decodeDetections(
    locations: FloatArray,
    categories: FloatArray,
    scores: FloatArray,
    labels: List<String>,
    confidenceThreshold: Float,
    maxObjects: Int = DEFAULT_MAX_OBJECTS,
    duplicateOverlap: Float = DEFAULT_DUPLICATE_OVERLAP,
): List<Detection> {
    val count = minOf(locations.size / 4, categories.size, scores.size)
    val candidates = ArrayList<Detection>()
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
        candidates += Detection(
            label = label,
            confidence = score,
            box = BoundingBox(left = left, top = top, right = right, bottom = bottom),
        )
    }

    // Drop duplicates first, then apply the cap. Otherwise the cap can take a slot
    // that later becomes a duplicate and drops it. The user would then see fewer
    // real objects than [maxObjects] allows.
    val unique = ArrayList<Detection>()
    for (candidate in candidates.sortedByDescending { it.confidence }) {
        if (unique.size >= maxObjects) break
        val width = candidate.box.right - candidate.box.left
        val height = candidate.box.bottom - candidate.box.top
        if (width * height < MIN_BOX_AREA_FRACTION) continue
        if (unique.any { overlap(it.box, candidate.box) >= duplicateOverlap }) continue
        unique += candidate
    }
    return unique
}

/** Intersection over union of two boxes, from 0 (no overlap) to 1 (same box). */
private fun overlap(a: BoundingBox, b: BoundingBox): Float {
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
