package com.aispeedtracker.feature.detection.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.aispeedtracker.feature.detection.domain.DetectedFrame
import kotlin.math.roundToInt

// Overlay colors must stay readable over any video pixel, so they do not follow the app theme.
private val BoxColor = Color(0xFF00E5FF)
private val LabelBackground = Color(0xCC000000)
private val LabelColor = Color.White

/**
 * Draws boxes and labels over the preview. The preview uses center crop (fill center),
 * so the image is scaled to cover the canvas and the box coordinates are mapped with it.
 */
@Composable
fun DetectionOverlay(frame: DetectedFrame?, modifier: Modifier = Modifier) {
    if (frame == null || frame.detections.isEmpty()) return
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = LabelColor)

    Canvas(modifier = modifier) {
        val aspect = frame.imageAspectRatio
        val displayWidth = maxOf(size.width, size.height * aspect)
        val displayHeight = displayWidth / aspect
        val offsetX = (size.width - displayWidth) / 2f
        val offsetY = (size.height - displayHeight) / 2f
        val strokeWidth = 2.dp.toPx()
        val padX = 4.dp.toPx()
        val padY = 2.dp.toPx()

        frame.detections.forEach { detection ->
            val box = detection.box
            val left = offsetX + box.left * displayWidth
            val top = offsetY + box.top * displayHeight
            val right = offsetX + box.right * displayWidth
            val bottom = offsetY + box.bottom * displayHeight
            drawRect(
                color = BoxColor,
                topLeft = Offset(left, top),
                size = Size(right - left, bottom - top),
                style = Stroke(width = strokeWidth),
            )

            val label = "${detection.label} ${(detection.confidence * 100).roundToInt()}%"
            val layout = textMeasurer.measure(text = label, style = labelStyle, density = this)
            val labelWidth = layout.size.width + padX * 2
            val labelHeight = layout.size.height + padY * 2
            val labelTop = if (top - labelHeight >= 0f) top - labelHeight else top
            drawRect(
                color = LabelBackground,
                topLeft = Offset(left, labelTop),
                size = Size(labelWidth, labelHeight),
            )
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(left + padX, labelTop + padY),
            )
        }
    }
}
