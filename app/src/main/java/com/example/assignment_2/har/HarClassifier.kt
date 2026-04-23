package com.example.assignment_2.har

import android.content.Context
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class HarPrediction(
    val label: String,
    val confidence: Float,
    val index: Int
)

class HarClassifier(
    context: Context,
    modelFileName: String = "activity_recognition_model.tflite",
    labelFileName: String = "activity_labels.txt"
) : Closeable {
    private val labels: List<String> = context.assets.open(labelFileName)
        .bufferedReader()
        .useLines { lines ->
            lines.map { it.trim() }.filter { it.isNotEmpty() }.toList()
        }

    private val modelBuffer: ByteBuffer = context.assets.open(modelFileName).use { input ->
        val bytes = input.readBytes()
        ByteBuffer.allocateDirect(bytes.size).apply {
            order(ByteOrder.nativeOrder())
            put(bytes)
            rewind()
        }
    }

    private val interpreter = Interpreter(
        modelBuffer,
        Interpreter.Options().apply { setNumThreads(2) }
    )

    fun predict(windowValues: FloatArray): HarPrediction {
        require(windowValues.size == WINDOW_VALUE_COUNT) {
            "HAR input must have $WINDOW_VALUE_COUNT values, but got ${windowValues.size}"
        }

        val inputBuffer = ByteBuffer.allocateDirect(WINDOW_VALUE_COUNT * Float.SIZE_BYTES).apply {
            order(ByteOrder.nativeOrder())
        }
        for (value in windowValues) {
            inputBuffer.putFloat(value)
        }
        inputBuffer.rewind()

        val output = Array(1) { FloatArray(CLASS_COUNT) }
        interpreter.run(inputBuffer, output)

        val scores = output[0]
        var bestIndex = 0
        var bestScore = Float.NEGATIVE_INFINITY
        for (i in scores.indices) {
            val score = scores[i]
            if (score > bestScore) {
                bestScore = score
                bestIndex = i
            }
        }

        val label = labels.getOrElse(bestIndex) { "class_$bestIndex" }
        return HarPrediction(
            label = label,
            confidence = bestScore,
            index = bestIndex
        )
    }

    override fun close() {
        interpreter.close()
    }

    companion object {
        private const val WINDOW_VALUE_COUNT = 90 * 3
        private const val CLASS_COUNT = 6
    }
}
