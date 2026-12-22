package com.aispeedtracker.feature.detection.data

import android.content.Context
import com.aispeedtracker.feature.detection.domain.Detection
import com.aispeedtracker.feature.detection.domain.DetectionOptions
import com.aispeedtracker.feature.detection.domain.ObjectDetector
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.FloatBuffer

/** EfficientDet-Lite2 (COCO labels, Apache 2.0) run on the CPU with the LiteRT Interpreter. */
class LiteRtObjectDetector(context: Context) : ObjectDetector {
    override val inputSize: Int = INPUT_SIZE
    private val modelBuffer: ByteBuffer
    private val interpreter: Interpreter
    private val labels: List<String>
    private val inputBuffer: ByteBuffer
    private val locations: FloatArray
    private val categories: FloatArray
    private val scores: FloatArray

    init {
        val modelBytes = context.assets.open(MODEL_FILE).use { it.readBytes() }
        modelBuffer = ByteBuffer.allocateDirect(modelBytes.size).apply {
            put(modelBytes)
            rewind()
        }
        labels = context.assets.open(LABELS_FILE).bufferedReader().use { it.readLines() }
        interpreter = Interpreter(modelBuffer, Interpreter.Options().apply { numThreads = 4 })
        interpreter.allocateTensors()
        val shape = interpreter.getOutputTensor(0).shape()
        val maxDetections = if (shape.size >= 2) shape[1] else DEFAULT_MAX_DETECTIONS
        inputBuffer = ByteBuffer.allocateDirect(INPUT_SIZE * INPUT_SIZE * 3)
        locations = FloatArray(maxDetections * 4)
        categories = FloatArray(maxDetections)
        scores = FloatArray(maxDetections)
    }

    override fun detect(rgb: ByteArray, options: DetectionOptions): List<Detection> {
        inputBuffer.rewind()
        inputBuffer.put(rgb)
        inputBuffer.rewind()
        interpreter.runForMultipleInputsOutputs(
            arrayOf<Any>(inputBuffer),
            mapOf(
                0 to FloatBuffer.wrap(locations),
                1 to FloatBuffer.wrap(categories),
                2 to FloatBuffer.wrap(scores),
            ),
        )
        return decodeDetections(
            locations = locations,
            categories = categories,
            scores = scores,
            labels = labels,
            confidenceThreshold = options.confidenceThreshold,
            maxObjects = options.maxObjects,
            duplicateOverlap = options.duplicateOverlap,
        )
    }

    override fun close() {
        interpreter.close()
    }

    companion object {
        private const val MODEL_FILE = "efficientdet_lite2.tflite"
        private const val LABELS_FILE = "labels.txt"
        private const val INPUT_SIZE = 448
        private const val DEFAULT_MAX_DETECTIONS = 25
    }
}
