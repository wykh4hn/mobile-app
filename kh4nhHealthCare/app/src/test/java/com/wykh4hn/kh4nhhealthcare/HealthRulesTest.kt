package com.wykh4hn.kh4nhhealthcare


import com.wykh4hn.kh4nhhealthcare.data.MetricType
import com.wykh4hn.kh4nhhealthcare.data.Reading
import com.wykh4hn.kh4nhhealthcare.data.SampleData
import com.wykh4hn.kh4nhhealthcare.data.Source
import com.wykh4hn.kh4nhhealthcare.logic.Comparison
import com.wykh4hn.kh4nhhealthcare.logic.Greeting
import com.wykh4hn.kh4nhhealthcare.logic.HealthRules
import com.wykh4hn.kh4nhhealthcare.logic.Status
import com.wykh4hn.kh4nhhealthcare.logic.ValueError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test




/** Unit tests for HealthRules. They run on the computer in a few seconds (no emulator needed). */
class HealthRulesTest {

    private val now = 1_800_000_000_000L

    // The 11 sample readings with ids 1..11, as they would come back from the database.
    private val sample = SampleData.readings(now).mapIndexed { i, r -> r.copy(id = i + 1L) }

    @Test
    fun heartRateStatus_boundariesAre60And100() {
        assertEquals(Status.LOW, HealthRules.statusOf(MetricType.HEART_RATE, 59.0))
        assertEquals(Status.NORMAL, HealthRules.statusOf(MetricType.HEART_RATE, 60.0))
        assertEquals(Status.NORMAL, HealthRules.statusOf(MetricType.HEART_RATE, 100.0))
        assertEquals(Status.HIGH, HealthRules.statusOf(MetricType.HEART_RATE, 101.0))
    }

    @Test
    fun sleepAndStepsStatus() {
        assertEquals(Status.LOW, HealthRules.statusOf(MetricType.SLEEP, 6.7))
        assertEquals(Status.NORMAL, HealthRules.statusOf(MetricType.SLEEP, 7.5))
        assertEquals(Status.LOW, HealthRules.statusOf(MetricType.STEPS, 4_999.0))
        assertEquals(Status.NORMAL, HealthRules.statusOf(MetricType.STEPS, 20_000.0))
    }

    @Test
    fun weight_hasNoStatus() {
        assertNull(HealthRules.statusOf(MetricType.WEIGHT, 52.4))
    }

    @Test
    fun checkValue_findsEachKindOfMistake() {
        assertEquals(ValueError.REQUIRED, HealthRules.checkValue(MetricType.HEART_RATE, "  "))
        assertEquals(ValueError.NOT_A_NUMBER, HealthRules.checkValue(MetricType.WEIGHT, "52,4"))
        assertEquals(ValueError.OUT_OF_RANGE, HealthRules.checkValue(MetricType.HEART_RATE, "300"))
        assertEquals(ValueError.OUT_OF_RANGE, HealthRules.checkValue(MetricType.SLEEP, "25"))
        assertNull(HealthRules.checkValue(MetricType.HEART_RATE, "72"))
        assertNull(HealthRules.checkValue(MetricType.WEIGHT, " 52.4 "))
    }

    @Test
    fun clean_roundsToEachTypesDecimals() {
        assertEquals(73.0, HealthRules.clean(MetricType.HEART_RATE, 72.6), 0.0)
        assertEquals(52.5, HealthRules.clean(MetricType.WEIGHT, 52.46), 0.0)
    }

    @Test
    fun format_addsThousandSeparatorAndDecimals() {
        assertEquals("6,482", HealthRules.format(MetricType.STEPS, 6482.0))
        assertEquals("52.4", HealthRules.format(MetricType.WEIGHT, 52.4))
        assertEquals("72", HealthRules.format(MetricType.HEART_RATE, 72.0))
    }

    @Test
    fun note_limitIs140Characters() {
        assertTrue(HealthRules.isNoteValid("a".repeat(140)))
        assertFalse(HealthRules.isNoteValid("a".repeat(141)))
    }

    @Test
    fun weekStats_fromSampleData() {
        val stats = HealthRules.weekStats(sample, now)
        assertEquals(76, stats.averageHeart)      // (72 + 108 + 58 + 66) / 4
        assertEquals(108, stats.highestHeart)
        assertEquals(58, stats.lowestHeart)
        assertEquals(24_052, stats.totalSteps)    // 6,482 + 9,120 + 8,450
    }

    @Test
    fun weekStats_ignoresReadingsOlderThan7Days() {
        val old = Reading(
            type = MetricType.HEART_RATE, value = 150.0, source = Source.MANUAL,
            takenAt = now - 8 * 24 * 60 * 60 * 1000L
        )
        val stats = HealthRules.weekStats(listOf(old), now)
        assertNull(stats.averageHeart)
        assertNull(stats.highestHeart)
        assertEquals(0, stats.totalSteps)
    }

    @Test
    fun compareWithWeek_highHeartRateIsAboveAverage() {
        val high = sample.first { it.value == 108.0 }
        val result = HealthRules.compareWithWeek(high, sample)
        assertEquals(Comparison.Kind.ABOVE, result.kind)
        assertEquals(62.0, result.average, 0.001)     // (58 + 66) / 2
        assertEquals(46.0, result.difference, 0.001)
    }

    @Test
    fun compareWithWeek_closeAndFirst() {
        val latestHeart = sample.first { it.value == 72.0 }
        assertEquals(Comparison.Kind.CLOSE, HealthRules.compareWithWeek(latestHeart, sample).kind)
        val oldestWeight = sample.first { it.value == 52.8 }
        assertEquals(Comparison.Kind.FIRST, HealthRules.compareWithWeek(oldestWeight, sample).kind)
    }

    @Test
    fun goalPercent_isCappedAt100() {
        assertEquals(81, HealthRules.goalPercent(6482))
        assertEquals(100, HealthRules.goalPercent(9000))
        assertEquals(0, HealthRules.goalPercent(500, goal = 0))
    }

    @Test
    fun greeting_changesWithTheHour() {
        assertEquals(Greeting.MORNING, HealthRules.greetingFor(7))
        assertEquals(Greeting.AFTERNOON, HealthRules.greetingFor(12))
        assertEquals(Greeting.EVENING, HealthRules.greetingFor(18))
        assertEquals(Greeting.EVENING, HealthRules.greetingFor(2))
    }

    @Test
    fun latestAndFilter() {
        assertEquals(72.0, HealthRules.latest(sample, MetricType.HEART_RATE)!!.value, 0.0)
        assertEquals(11, HealthRules.filterByType(sample, null).size)
        assertEquals(3, HealthRules.filterByType(sample, MetricType.STEPS).size)
    }
}