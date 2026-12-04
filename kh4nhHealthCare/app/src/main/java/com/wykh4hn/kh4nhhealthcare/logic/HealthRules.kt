package com.wykh4hn.kh4nhhealthcare.logic

import com.wykh4hn.kh4nhhealthcare.data.MetricType
import com.wykh4hn.kh4nhhealthcare.data.Reading
import java.util.Locale
import kotlin.collections.filter
import kotlin.math.abs
import kotlin.math.roundToInt



/** Label shown next to a reading. */
enum class Status { NORMAL, LOW, HIGH }

/** Why a typed value was refused; the screen turns it into a message. */
enum class ValueError { REQUIRED, NOT_A_NUMBER, OUT_OF_RANGE }

/** Part of the day, used to pick "Good morning / afternoon / evening". */
enum class Greeting { MORNING, AFTERNOON, EVENING }

/** A lower and an upper limit, both included. */
data class Limits(val min: Double, val max: Double) {
    operator fun contains(value: Double): Boolean = value in min..max
}

/** How one reading compares with the average of the same type over the 7 days before it. */
data class Comparison(val kind: Kind, val difference: Double, val average: Double) {
    enum class Kind { FIRST, CLOSE, ABOVE, BELOW }
}

/** Summary for the Today screen. Heart-rate values are null when there is no heart-rate reading. */
data class WeekStats(
    val averageHeart: Int?,
    val highestHeart: Int?,
    val lowestHeart: Int?,
    val totalSteps: Int
)

/**
 * The app's rules in plain Kotlin (no Android classes), so JUnit can test them in seconds.
 * The ranges are general adult guidelines for self-tracking, not medical advice.
 */
object HealthRules {

    const val NOTE_MAX = 140
    const val STEP_GOAL = 8000
    private const val DAY_MS = 24 * 60 * 60 * 1000L
    const val WEEK_MS = 7 * DAY_MS

    /** What the user may type for each type; anything outside is treated as a typing mistake. */
    fun inputLimits(type: MetricType): Limits = when (type) {
        MetricType.HEART_RATE -> Limits(30.0, 220.0)
        MetricType.STEPS -> Limits(0.0, 100_000.0)
        MetricType.WEIGHT -> Limits(20.0, 300.0)
        MetricType.SLEEP -> Limits(0.0, 24.0)
    }

    /**
     * The usual range used for the status label: below it is LOW, above it is HIGH.
     * Weight has no single healthy number without the person's height, so it gets no label.
     */
    fun usualRange(type: MetricType): Limits? = when (type) {
        MetricType.HEART_RATE -> Limits(60.0, 100.0)          // resting adult heart rate
        MetricType.STEPS -> Limits(5_000.0, Double.MAX_VALUE) // under 5,000 a day = low activity
        MetricType.SLEEP -> Limits(7.0, 9.0)                  // adults: 7 to 9 hours a night
        MetricType.WEIGHT -> null
    }

    /** NORMAL, LOW or HIGH for a value; null for types without a usual range. */
    fun statusOf(type: MetricType, value: Double): Status? {
        val range = usualRange(type) ?: return null
        return when {
            value < range.min -> Status.LOW
            value > range.max -> Status.HIGH
            else -> Status.NORMAL
        }
    }

    /** Heart rate and steps are whole numbers; weight and sleep keep one decimal place. */
    fun decimalsFor(type: MetricType): Int = when (type) {
        MetricType.HEART_RATE, MetricType.STEPS -> 0
        MetricType.WEIGHT, MetricType.SLEEP -> 1
    }

    /** Turns the typed text into a number; null if it is not one (for example "52,4"). */
    fun parseNumber(text: String): Double? = text.trim().toDoubleOrNull()

    /** Checks the text typed in the Value box. Returns null when it is fine. */
    fun checkValue(type: MetricType, text: String): ValueError? {
        if (text.isBlank()) return ValueError.REQUIRED
        val number = parseNumber(text) ?: return ValueError.NOT_A_NUMBER
        return if (number in inputLimits(type)) null else ValueError.OUT_OF_RANGE
    }

    /** Rounds a value to the number of decimals its type uses, just before it is saved. */
    fun clean(type: MetricType, value: Double): Double =
        if (decimalsFor(type) == 0) value.roundToInt().toDouble()
        else (value * 10).roundToInt() / 10.0

    /** Text for a value: "72", "6,482", "52.4". Locale.US keeps the dot as the decimal point. */
    fun format(type: MetricType, value: Double): String =
        String.format(Locale.US, "%,.${decimalsFor(type)}f", value)

    fun isNoteValid(note: String): Boolean = note.length <= NOTE_MAX

    /** Readings for the filter chips on the Log screen; null means "All". */
    fun filterByType(readings: List<Reading>, type: MetricType?): List<Reading> =
        if (type == null) readings else readings.filter { it.type == type }

    /** The newest reading of one type, for the big card on the Log screen. */
    fun latest(readings: List<Reading>, type: MetricType): Reading? =
        readings.filter { it.type == type }.maxByOrNull { it.takenAt }

    /** Readings of one type taken in the 7 days up to [end]. */
    fun lastWeek(readings: List<Reading>, type: MetricType, end: Long): List<Reading> =
        readings.filter { it.type == type && it.takenAt > end - WEEK_MS && it.takenAt <= end }

    /** Average, highest and lowest heart rate and total steps over the last 7 days. */
    fun weekStats(readings: List<Reading>, now: Long): WeekStats {
        val hearts = lastWeek(readings, MetricType.HEART_RATE, now).map { it.value }
        val steps = lastWeek(readings, MetricType.STEPS, now).sumOf { it.value }
        return WeekStats(
            averageHeart = if (hearts.isEmpty()) null else hearts.average().roundToInt(),
            highestHeart = hearts.maxOrNull()?.roundToInt(),
            lowestHeart = hearts.minOrNull()?.roundToInt(),
            totalSteps = steps.roundToInt()
        )
    }

    /** How close to the average still counts as "within your usual range". */
    fun closeEnough(type: MetricType): Double = when (type) {
        MetricType.HEART_RATE -> 10.0
        MetricType.STEPS -> 1_000.0
        MetricType.WEIGHT -> 0.5
        MetricType.SLEEP -> 0.5
    }

    /**
     * Compares [reading] with the average of the OTHER readings of the same type
     * taken in the 7 days before it. Used on the Detail screen.
     */
    fun compareWithWeek(reading: Reading, all: List<Reading>): Comparison {
        val others = lastWeek(all, reading.type, reading.takenAt).filter { it.id != reading.id }
        if (others.isEmpty()) return Comparison(Comparison.Kind.FIRST, 0.0, 0.0)
        val average = others.map { it.value }.average()
        val difference = reading.value - average
        val kind = when {
            abs(difference) <= closeEnough(reading.type) -> Comparison.Kind.CLOSE
            difference > 0 -> Comparison.Kind.ABOVE
            else -> Comparison.Kind.BELOW
        }
        return Comparison(kind, abs(difference), average)
    }

    /** Percentage of the daily step goal, 0 to 100, for the progress ring. */
    fun goalPercent(steps: Int, goal: Int = STEP_GOAL): Int {
        if (goal <= 0) return 0
        return (steps * 100 / goal).coerceIn(0, 100)
    }

    /** Morning 5:00–11:59, afternoon 12:00–17:59, evening the rest of the time. */
    fun greetingFor(hour: Int): Greeting = when (hour) {
        in 5..11 -> Greeting.MORNING
        in 12..17 -> Greeting.AFTERNOON
        else -> Greeting.EVENING
    }
}