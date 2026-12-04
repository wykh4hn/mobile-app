package com.wykh4hn.kh4nhhealthcare.device

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

/**
 * Reads the phone's accelerometer (Week 10) and turns it into a step count.
 * Call start() when the app comes to the front and stop() when it leaves,
 * so the sensor does not drain the battery in the background.
 */
class StepSensor(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val detector = StepDetector()

    private val _steps = MutableLiveData(0)

    /** Steps counted since the app was opened. */
    val steps: LiveData<Int> = _steps

    /** False on a device without an accelerometer. */
    val isAvailable: Boolean
        get() = accelerometer != null

    fun start() {
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val timeMs = event.timestamp / 1_000_000   // the event time is in nanoseconds
        if (detector.onSample(event.values[0], event.values[1], event.values[2], timeMs)) {
            _steps.value = detector.steps          // sensor events arrive on the main thread
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed: the step detector works with any accuracy.
    }
}