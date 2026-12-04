package com.wykh4hn.kh4nhhealthcare.device

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Pretends to be a Bluetooth heart-rate band (no real hardware is available).
 * While connected, a coroutine produces a new heart rate every second on a background
 * thread, the way a real band sends a notification, and posts it to LiveData.
 */
class SimulatedWearable(private val random: Random = Random.Default) {

    private val _connected = MutableLiveData(false)
    val connected: LiveData<Boolean> = _connected

    private val _heartRate = MutableLiveData<Int?>(null)

    /** The live heart rate in bpm, or null when no band is connected. */
    val heartRate: LiveData<Int?> = _heartRate

    private var job: Job? = null
    private var current = 72

    /** Starts sending heart rates. [scope] is the ViewModel's scope, so it stops with the ViewModel. */
    fun connect(scope: CoroutineScope) {
        if (job != null) return
        _connected.value = true
        job = scope.launch(Dispatchers.Default) {
            while (isActive) {
                current = nextHeartRate(current, random)
                _heartRate.postValue(current)   // postValue is safe from a background thread
                delay(1000)
            }
        }
    }

    fun disconnect() {
        job?.cancel()
        job = null
        _connected.value = false
        _heartRate.value = null
    }

    companion object {
        const val LOWEST = 58
        const val HIGHEST = 110

        /** Random walk: moves the heart rate by -3..+3 bpm and keeps it between LOWEST and HIGHEST. */
        fun nextHeartRate(previous: Int, random: Random): Int =
            (previous + random.nextInt(-3, 4)).coerceIn(LOWEST, HIGHEST)
    }
}