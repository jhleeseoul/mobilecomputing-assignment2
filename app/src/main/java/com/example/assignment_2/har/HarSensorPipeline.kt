package com.example.assignment_2.har

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

data class AccelSample(
    val timestampNanos: Long,
    val x: Float,
    val y: Float,
    val z: Float
)

class HarSensorPipeline(context: Context) {
    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val windowBuffer = ArrayDeque<AccelSample>(WINDOW_SIZE)
    private var sensorListener: SensorEventListener? = null

    val isRunning: Boolean
        get() = sensorListener != null

    fun start(
        onSample: (AccelSample) -> Unit,
        onWindowReady: (FloatArray) -> Unit,
        onError: (String) -> Unit
    ): Boolean {
        if (isRunning) return true

        val sensor = accelerometer ?: run {
            onError("Accelerometer is not available on this device.")
            return false
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

                val sample = AccelSample(
                    timestampNanos = event.timestamp,
                    x = event.values[0],
                    y = event.values[1],
                    z = event.values[2]
                )
                onSample(sample)
                appendSample(sample, onWindowReady)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val isRegistered = sensorManager.registerListener(
            listener,
            sensor,
            SensorManager.SENSOR_DELAY_UI
        )

        if (!isRegistered) {
            onError("Failed to register accelerometer listener.")
            return false
        }

        windowBuffer.clear()
        sensorListener = listener
        return true
    }

    fun stop() {
        sensorListener?.let(sensorManager::unregisterListener)
        sensorListener = null
        windowBuffer.clear()
    }

    private fun appendSample(sample: AccelSample, onWindowReady: (FloatArray) -> Unit) {
        windowBuffer.addLast(sample)
        if (windowBuffer.size < WINDOW_SIZE) return

        val windowValues = FloatArray(WINDOW_SIZE * AXIS_COUNT)
        var index = 0
        for (item in windowBuffer) {
            windowValues[index++] = item.x
            windowValues[index++] = item.y
            windowValues[index++] = item.z
        }
        onWindowReady(windowValues)

        repeat(HOP_SIZE) { windowBuffer.removeFirst() }
    }

    companion object {
        const val WINDOW_SIZE = 90
        const val HOP_SIZE = 45
        private const val AXIS_COUNT = 3
    }
}
