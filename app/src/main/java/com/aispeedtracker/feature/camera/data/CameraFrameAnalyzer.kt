package com.aispeedtracker.feature.camera.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.aispeedtracker.feature.detection.domain.BoundingBox
import com.aispeedtracker.feature.detection.domain.DetectedFrame
import com.aispeedtracker.feature.detection.domain.ObjectDetector

/**
 * Camera frame source for detection. It turns each frame into model input,
 * runs the detector and reports boxes in upright image coordinates.
 */
class CameraFrameAnalyzer(
    private val detector: ObjectDetector,
    private val onResult: (DetectedFrame) -> Unit,
) : ImageAnalysis.Analyzer {
    private val inputSize = detector.inputSize
    private val inputBitmap = Bitmap.createBitmap(inputSize, inputSize, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(inputBitmap)
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val pixels = IntArray(inputSize * inputSize)
    private val rgb = ByteArray(inputSize * inputSize * 3)

    override fun analyze(image: ImageProxy) {
        try {
            // shortcut: allocates bitmaps per frame; reuse buffers in the optimization phase.
            val raw = image.toRgbaBitmap()
            val upright = raw.toUpright(image.imageInfo.rotationDegrees)

            // Letterbox the upright frame into the square model input and remember where it sits.
            canvas.drawColor(Color.BLACK)
            val scale = minOf(
                inputSize.toFloat() / upright.width,
                inputSize.toFloat() / upright.height,
            )
            val drawWidth = upright.width * scale
            val drawHeight = upright.height * scale
            val left = (inputSize - drawWidth) / 2f
            val top = (inputSize - drawHeight) / 2f
            canvas.drawBitmap(
                upright,
                null,
                RectF(left, top, left + drawWidth, top + drawHeight),
                paint,
            )

            inputBitmap.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
            var index = 0
            for (pixel in pixels) {
                rgb[index++] = ((pixel shr 16) and 0xFF).toByte()
                rgb[index++] = ((pixel shr 8) and 0xFF).toByte()
                rgb[index++] = (pixel and 0xFF).toByte()
            }

            val detections = detector.detect(rgb).map { detection ->
                detection.copy(
                    box = remapBox(detection.box, left, top, drawWidth, drawHeight, inputSize),
                )
            }
            onResult(
                DetectedFrame(
                    detections = detections,
                    imageAspectRatio = upright.width.toFloat() / upright.height,
                ),
            )
        } catch (e: Exception) {
            Log.e(TAG, "Frame analysis failed", e)
        } finally {
            image.close()
        }
    }

    private fun ImageProxy.toRgbaBitmap(): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val buffer = planes[0].buffer
        buffer.rewind()
        bitmap.copyPixelsFromBuffer(buffer)
        return bitmap
    }

    private fun Bitmap.toUpright(rotationDegrees: Int): Bitmap {
        if (rotationDegrees == 0) return this
        val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
        return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
    }

    companion object {
        private const val TAG = "CameraFrameAnalyzer"
    }
}

/** Maps a box from the letterboxed model input back to the upright image. */
internal fun remapBox(
    box: BoundingBox,
    left: Float,
    top: Float,
    drawWidth: Float,
    drawHeight: Float,
    inputSize: Int,
): BoundingBox = BoundingBox(
    left = ((box.left * inputSize - left) / drawWidth).coerceIn(0f, 1f),
    top = ((box.top * inputSize - top) / drawHeight).coerceIn(0f, 1f),
    right = ((box.right * inputSize - left) / drawWidth).coerceIn(0f, 1f),
    bottom = ((box.bottom * inputSize - top) / drawHeight).coerceIn(0f, 1f),
)
