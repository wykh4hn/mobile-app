package com.wykh4hn.kh4nhhealthcare.device

import kotlin.math.sqrt

/**
 * Counts steps from accelerometer readings (plain Kotlin, so it can be unit tested).
 *
 * The phone measures about 9.8 m/s² when still (gravity). Each step makes the total
 * acceleration jump above [upper] and then fall back below [lower]. A step is counted
 * when the signal rises above [upper] after having been below [lower], and at least
 * [minGapMs] after the previous step, so shaking or one long push is not counted many times.
 */
class StepDetector(
    private val upper: Float = 11.5f,
    private val lower: Float = 10.5f,
    private val minGapMs: Long = 250
) {
    var steps = 0
        private set

    private var armed = true               // true once the signal has dropped below [lower]
    private var lastStepAt = -1_000_000L   // time of the last counted step, in milliseconds

    /** Gives the detector one accelerometer sample. Returns true when it counts a new step. */
    fun onSample(x: Float, y: Float, z: Float, timeMs: Long): Boolean {
        val magnitude = sqrt(x * x + y * y + z * z)
        if (magnitude < lower) armed = true
        if (armed && magnitude > upper && timeMs - lastStepAt >= minGapMs) {
            armed = false
            lastStepAt = timeMs
            steps++
            return true
        }
        return false
    }

    fun reset() {
        steps = 0
        armed = true
        lastStepAt = -1_000_000L
    }
}