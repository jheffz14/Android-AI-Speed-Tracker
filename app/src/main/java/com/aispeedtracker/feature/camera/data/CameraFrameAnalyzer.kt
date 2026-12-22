package com.aispeedtracker.feature.camera.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.aispeedtracker.feature.detection.domain.BoundingBox
import com.aispeedtracker.feature.detection.domain.DetectionOptions
import com.aispeedtracker.feature.detection.domain.ObjectDetector
import com.aispeedtracker.feature.settings.domain.AppSettings
import com.aispeedtracker.feature.speed.data.SpeedEstimator
import com.aispeedtracker.feature.tracking.data.IouTracker
import com.aispeedtracker.feature.tracking.domain.ObjectTracker
import com.aispeedtracker.feature.tracking.domain.TrackedFrame

/**
 * Camera frame source for detection. It turns each frame into model input,
 * runs the detector and tracker, and reports tracks in upright image coordinates.
 */
class CameraFrameAnalyzer(
    private val detector: ObjectDetector,
    private val tracker: ObjectTracker,
    private val settings: () -> AppSettings = { AppSettings() },
    private val onResult: (TrackedFrame) -> Unit,
) : ImageAnalysis.Analyzer {
    private val inputSize = detector.inputSize
    private val speedEstimator = SpeedEstimator()
    private val inputBitmap = Bitmap.createBitmap(inputSize, inputSize, Bitmap.Config.ARGB_8888)
    private val inputCanvas = Canvas(inputBitmap)
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val rotatePaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val rotateMatrix = Matrix()
    private val pixels = IntArray(inputSize * inputSize)
    private val rgb = ByteArray(inputSize * inputSize * 3)

    // Frame buffers are reused. They are new only when the camera size or rotation changes.
    private var rawBitmap: Bitmap? = null
    private var uprightBitmap: Bitmap? = null
    private var uprightCanvas: Canvas? = null
    private var uprightRotation = -1

    override fun analyze(image: ImageProxy) {
        try {
            val raw = image.toRawBitmap()
            val upright = raw.toUpright(image.imageInfo.rotationDegrees)

            // Letterbox the upright frame into the square model input and remember where it sits.
            inputCanvas.drawColor(Color.BLACK)
            val scale = minOf(
                inputSize.toFloat() / upright.width,
                inputSize.toFloat() / upright.height,
            )
            val drawWidth = upright.width * scale
            val drawHeight = upright.height * scale
            val left = (inputSize - drawWidth) / 2f
            val top = (inputSize - drawHeight) / 2f
            inputCanvas.drawBitmap(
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

            val config = settings()
            val detections = detector.detect(
                rgb = rgb,
                options = DetectionOptions(
                    confidenceThreshold = config.confidenceThreshold,
                    maxObjects = config.maxObjects,
                    duplicateOverlap = config.duplicateOverlap,
                ),
            ).map { detection ->
                detection.copy(
                    box = remapBox(detection.box, left, top, drawWidth, drawHeight, inputSize),
                )
            }
            (tracker as? IouTracker)?.configure(config.minIoU, config.maxMissedFrames)
            speedEstimator.windowSize = config.speedWindow
            val tracks = tracker.update(detections)
            val timestampMs = SystemClock.elapsedRealtime()
            val speeds = speedEstimator.update(
                tracks = tracks,
                imageWidth = upright.width,
                imageHeight = upright.height,
                timestampMs = timestampMs,
                sceneWidthMeters = config.sceneWidthMeters,
            )
            onResult(
                TrackedFrame(
                    tracks = tracks,
                    imageAspectRatio = upright.width.toFloat() / upright.height,
                    timestampMs = timestampMs,
                    imageWidth = upright.width,
                    imageHeight = upright.height,
                    speeds = speeds,
                ),
            )
        } catch (e: Exception) {
            Log.e(TAG, "Frame analysis failed", e)
        } finally {
            image.close()
        }
    }

    private fun ImageProxy.toRawBitmap(): Bitmap {
        val current = rawBitmap
        val bitmap = if (current != null && current.width == width && current.height == height) {
            current
        } else {
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { rawBitmap = it }
        }
        val buffer = planes[0].buffer
        buffer.rewind()
        bitmap.copyPixelsFromBuffer(buffer)
        return bitmap
    }

    private fun Bitmap.toUpright(rotationDegrees: Int): Bitmap {
        if (rotationDegrees == 0) return this
        val swapsSides = rotationDegrees == 90 || rotationDegrees == 270
        val uprightWidth = if (swapsSides) height else width
        val uprightHeight = if (swapsSides) width else height
        val current = uprightBitmap
        val target = if (
            current != null &&
            uprightRotation == rotationDegrees &&
            current.width == uprightWidth &&
            current.height == uprightHeight
        ) {
            current
        } else {
            Bitmap.createBitmap(uprightWidth, uprightHeight, Bitmap.Config.ARGB_8888).also {
                uprightBitmap = it
                uprightCanvas = Canvas(it)
                uprightRotation = rotationDegrees
            }
        }
        rotateMatrix.reset()
        when (rotationDegrees) {
            90 -> {
                rotateMatrix.postRotate(90f)
                rotateMatrix.postTranslate(height.toFloat(), 0f)
            }
            180 -> {
                rotateMatrix.postRotate(180f)
                rotateMatrix.postTranslate(width.toFloat(), height.toFloat())
            }
            270 -> {
                rotateMatrix.postRotate(270f)
                rotateMatrix.postTranslate(0f, width.toFloat())
            }
        }
        uprightCanvas?.drawBitmap(this, rotateMatrix, rotatePaint)
        return target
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
