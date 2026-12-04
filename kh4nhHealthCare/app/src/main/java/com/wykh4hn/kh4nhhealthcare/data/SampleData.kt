package com.wykh4hn.kh4nhhealthcare.data
import com.wykh4hn.kh4nhhealthcare.data.MetricType
import com.wykh4hn.kh4nhhealthcare.data.Reading
import com.wykh4hn.kh4nhhealthcare.data.Source

/**
 * Example readings written into the database the first time it is created,
 * so every screen has something to show. Times are counted back from [now].
 */
object SampleData {

    private const val HOUR = 60 * 60 * 1000L
    private const val DAY = 24 * HOUR

    fun readings(now: Long): List<Reading> = listOf(
        Reading(
            type = MetricType.HEART_RATE, value = 72.0, source = Source.WEARABLE_SIM,
            takenAt = now - HOUR, note = "Resting, after breakfast."
        ),
        Reading(
            type = MetricType.STEPS, value = 6482.0, source = Source.PHONE_SENSOR,
            takenAt = now - 3 * HOUR
        ),
        Reading(
            type = MetricType.WEIGHT, value = 52.4, source = Source.MANUAL,
            takenAt = now - DAY
        ),
        Reading(
            type = MetricType.SLEEP, value = 6.7, source = Source.MANUAL,
            takenAt = now - DAY - 2 * HOUR, note = "Woke up twice."
        ),
        Reading(
            type = MetricType.HEART_RATE, value = 108.0, source = Source.WEARABLE_SIM,
            takenAt = now - 2 * DAY, note = "After climbing the stairs."
        ),
        Reading(
            type = MetricType.STEPS, value = 9120.0, source = Source.PHONE_SENSOR,
            takenAt = now - 2 * DAY - 3 * HOUR
        ),
        Reading(
            type = MetricType.HEART_RATE, value = 58.0, source = Source.MANUAL,
            takenAt = now - 3 * DAY, note = "Just woke up."
        ),
        Reading(
            type = MetricType.SLEEP, value = 7.5, source = Source.MANUAL,
            takenAt = now - 3 * DAY - HOUR
        ),
        Reading(
            type = MetricType.STEPS, value = 8450.0, source = Source.PHONE_SENSOR,
            takenAt = now - 4 * DAY
        ),
        Reading(
            type = MetricType.HEART_RATE, value = 66.0, source = Source.WEARABLE_SIM,
            takenAt = now - 5 * DAY
        ),
        Reading(
            type = MetricType.WEIGHT, value = 52.8, source = Source.MANUAL,
            takenAt = now - 6 * DAY
        )
    )
}