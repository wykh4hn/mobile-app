package com.wykh4hn.kh4nhhealthcare.data
import androidx.room.Entity
import androidx.room.PrimaryKey

/** The four kinds of measurement the app can track. */
enum class MetricType { HEART_RATE, STEPS, WEIGHT, SLEEP }

/** Where a reading came from: typed by the user, the phone's own sensor, or the simulated wearable. */
enum class Source { MANUAL, PHONE_SENSOR, WEARABLE_SIM }

/**
 * One row of the "readings" table.
 *
 * Room turns this data class into a SQLite table. Enums are stored as their name
 * (for example "HEART_RATE"), and [takenAt] is the time in milliseconds since 1970.
 * Units: heart rate in bpm, steps as a count, weight in kg, sleep in hours.
 */
@Entity(tableName = "readings")
data class Reading(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: MetricType,
    val value: Double,
    val source: Source,
    val takenAt: Long,
    val note: String = ""
)