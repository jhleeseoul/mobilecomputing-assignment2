package com.example.assignment_2.classification

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class ImagePrediction(
    val label: String,
    val confidence: Float,
    val index: Int
)

class ImageClassifier(
    context: Context,
    modelFileName: String = "classification_model.tflite",
    labelFileName: String = "imagenet_labels.txt"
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

    fun predict(bitmap: Bitmap): ImagePrediction {
        val resizedBitmap = Bitmap.createScaledBitmap(bitmap, INPUT_SIZE, INPUT_SIZE, true)

        val inputBuffer = ByteBuffer.allocateDirect(
            BATCH_SIZE * INPUT_SIZE * INPUT_SIZE * CHANNEL_COUNT * Float.SIZE_BYTES
        ).apply {
            order(ByteOrder.nativeOrder())
        }

        for (y in 0 until INPUT_SIZE) {
            for (x in 0 until INPUT_SIZE) {
                val pixel = resizedBitmap.getPixel(x, y)
                inputBuffer.putFloat(((pixel shr 16 and 0xFF) / 127.5f) - 1f)
                inputBuffer.putFloat(((pixel shr 8 and 0xFF) / 127.5f) - 1f)
                inputBuffer.putFloat(((pixel and 0xFF) / 127.5f) - 1f)
            }
        }
        inputBuffer.rewind()

        val output = Array(1) { FloatArray(CLASS_COUNT) }
        interpreter.run(inputBuffer, output)

        var bestIndex = 0
        var bestScore = Float.NEGATIVE_INFINITY
        for (index in output[0].indices) {
            val score = output[0][index]
            if (score > bestScore) {
                bestScore = score
                bestIndex = index
            }
        }

        val label = labels.getOrElse(bestIndex) { "class_$bestIndex" }
        return ImagePrediction(
            label = label,
            confidence = bestScore,
            index = bestIndex
        )
    }

    override fun close() {
        interpreter.close()
    }

    companion object {
        private const val BATCH_SIZE = 1
        private const val INPUT_SIZE = 224
        private const val CHANNEL_COUNT = 3
        private const val CLASS_COUNT = 1000
    }
}
