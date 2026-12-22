package com.aispeedtracker.feature.detection.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.aispeedtracker.R
import com.aispeedtracker.feature.tracking.domain.TrackedFrame
import kotlin.math.roundToInt

// Overlay colors must stay readable over any video pixel, so they do not follow the app theme.
private val BoxColor = Color(0xFF00E5FF)
private val LabelBackground = Color(0xCC000000)
private val LabelColor = Color.White

/**
 * Draws boxes, labels and speed over the preview. The preview uses center crop (fill center),
 * so the image is scaled to cover the canvas and the box coordinates are mapped with it.
 * The mode banner always shows the current unit, so the user knows if values are estimates.
 */
@Composable
fun DetectionOverlay(
    frame: TrackedFrame?,
    calibrated: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = LabelColor)
    val modeText = stringResource(
        if (calibrated) R.string.overlay_calibrated_mode else R.string.overlay_pixel_mode,
    )
    val currentFrame = frame
    val speedTexts: Map<Int, String> = if (currentFrame == null) {
        emptyMap()
    } else {
        currentFrame.tracks.associate { track ->
            val speed = currentFrame.speeds[track.id]
            val kmh = speed?.kmh
            track.id to when {
                speed == null -> ""
                kmh != null -> context.getString(
                    R.string.overlay_calibrated_estimate,
                    speed.pxPerSec.roundToInt(),
                    kmh,
                )
                else -> context.getString(
                    R.string.overlay_pixel_estimate,
                    speed.pxPerSec.roundToInt(),
                )
            }
        }
    }

    Box(modifier = modifier) {
        if (frame != null && frame.tracks.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val aspect = frame.imageAspectRatio
                val displayWidth = maxOf(size.width, size.height * aspect)
                val displayHeight = displayWidth / aspect
                val offsetX = (size.width - displayWidth) / 2f
                val offsetY = (size.height - displayHeight) / 2f
                val strokeWidth = 2.dp.toPx()
                val padX = 4.dp.toPx()
                val padY = 2.dp.toPx()

                frame.tracks.forEach { track ->
                    val box = track.box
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

                    val speedText = speedTexts[track.id].orEmpty()
                    val distanceMeters = currentFrame.speeds[track.id]?.distanceMeters ?: 0f
                    val label = buildString {
                        append("${track.label} #${track.id} ${(track.confidence * 100).roundToInt()}%")
                        if (speedText.isNotEmpty()) {
                            append('\n')
                            append(speedText)
                        }
                        if (distanceMeters > 0f) {
                            append('\n')
                            append("distance ${distanceMeters.roundToInt()} m")
                        }
                    }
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
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .safeDrawingPadding()
                .padding(12.dp),
            color = LabelBackground,
            shape = MaterialTheme.shapes.small,
        ) {
            Text(
                text = modeText,
                style = labelStyle,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}