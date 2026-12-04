package com.wykh4hn.kh4nhhealthcare.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.map
import androidx.lifecycle.viewModelScope
import com.wykh4hn.kh4nhhealthcare.data.HealthDatabase
import com.wykh4hn.kh4nhhealthcare.data.MetricType
import com.wykh4hn.kh4nhhealthcare.data.Reading
import com.wykh4hn.kh4nhhealthcare.data.ReadingRepository
import com.wykh4hn.kh4nhhealthcare.device.SimulatedWearable
import com.wykh4hn.kh4nhhealthcare.device.StepSensor
import com.wykh4hn.kh4nhhealthcare.logic.HealthRules
import com.wykh4hn.kh4nhhealthcare.logic.WeekStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * One ViewModel shared by MainActivity and all four fragments (they ask the Activity for it),
 * so every screen sees the same data and nothing is lost when the phone rotates or switches
 * to dark mode. It is the only class that talks to the repository and to the devices.
 * AndroidViewModel gives it the Application context (not an Activity), so nothing leaks.
 */
class HealthViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ReadingRepository(HealthDatabase.getInstance(application).readingDao())
    private val stepSensor = StepSensor(application)
    private val wearable = SimulatedWearable()

    // ---------- Readings (Room) ----------

    /** Every reading, newest first. Room updates it after each insert, update or delete. */
    val readings: LiveData<List<Reading>> = repository.allReadings

    private val _filter = MutableLiveData<MetricType?>(null)

    /** Type chosen with the chips on the Log screen; null means "All". */
    val filter: LiveData<MetricType?> = _filter

    /** What the Log list shows: recalculated when the data OR the filter changes. */
    val visibleReadings: LiveData<List<Reading>> = MediatorLiveData<List<Reading>>().apply {
        addSource(readings) { value = HealthRules.filterByType(it, _filter.value) }
        addSource(_filter) { value = HealthRules.filterByType(readings.value ?: emptyList(), it) }
    }

    /** 7-day numbers for the Today screen, recalculated whenever the readings change. */
    val weekStats: LiveData<WeekStats> =
        readings.map { HealthRules.weekStats(it, System.currentTimeMillis()) }

    fun setFilter(type: MetricType?) {
        _filter.value = type
    }

    fun observeReading(id: Long): LiveData<Reading?> = repository.observe(id)

    /** Create. Database work runs on the IO thread so the screen never freezes (Weeks 8–9). */
    fun addReading(reading: Reading) {
        viewModelScope.launch(Dispatchers.IO) { repository.add(reading) }
    }

    /** Update. */
    fun updateReading(reading: Reading) {
        viewModelScope.launch(Dispatchers.IO) { repository.update(reading) }
    }

    /** Delete. The Detail screen keeps a copy, so "Undo" can put it back with addReading(). */
    fun deleteReading(reading: Reading) {
        viewModelScope.launch(Dispatchers.IO) { repository.delete(reading) }
    }

    // ---------- Devices (IoT) ----------

    val steps: LiveData<Int> = stepSensor.steps
    val stepSensorAvailable: Boolean
        get() = stepSensor.isAvailable
    val heartRate: LiveData<Int?> = wearable.heartRate
    val wearableConnected: LiveData<Boolean> = wearable.connected

    fun startSensors() = stepSensor.start()
    fun stopSensors() = stepSensor.stop()
    fun connectWearable() = wearable.connect(viewModelScope)
    fun disconnectWearable() = wearable.disconnect()

    /** True when "Measure from device" can fill in this type. */
    fun canMeasure(type: MetricType): Boolean =
        type == MetricType.HEART_RATE || (type == MetricType.STEPS && stepSensorAvailable)

    /**
     * "Measure from device". Heart rate comes from the wearable: it connects first if needed
     * and waits a moment for a fresh value, like a real band. Steps come from the phone sensor.
     * Weight and sleep have no device, so the result is null.
     */
    suspend fun measure(type: MetricType): Double? = when (type) {
        MetricType.HEART_RATE -> {
            if (wearable.connected.value != true) connectWearable()
            delay(MEASURE_DELAY_MS)
            heartRate.value?.toDouble()
        }
        MetricType.STEPS -> steps.value?.toDouble()
        MetricType.WEIGHT, MetricType.SLEEP -> null
    }

    // ---------- A/B study (Investigation) ----------

    /**
     * Study switch on the Today screen. Variant A (false) hides "Measure from device", so the
     * participant types the value; variant B (true) shows it. The form logs each task's time.
     */
    var studyVariantB = true

    override fun onCleared() {
        super.onCleared()
        stepSensor.stop()
        wearable.disconnect()
    }

    companion object {
        private const val MEASURE_DELAY_MS = 1500L
    }
}