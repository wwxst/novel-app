package com.example.novelreplica.core.util.time

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.TimeZone

/**
 * `ReadingTimeStat` 单测（task-38 / P19）：日切清零、负/零增量、上限截断、分钟文案。
 */
class ReadingTimeStatTest {

    /** 固定东八区，避免测试机时区影响日期键。 */
    private val zone: TimeZone = TimeZone.getTimeZone("Asia/Shanghai")

    /** 2026-11-23 20:00 +08:00。 */
    private val evening: Long = 1795435200000L

    @Test
    fun dayKey_usesLocalCalendarDay() {
        assertEquals("2026-11-23", ReadingTimeStat.dayKey(evening, zone))
        assertEquals("2026-11-24", ReadingTimeStat.dayKey(evening + 5 * 60 * 60 * 1000, zone))
    }

    @Test
    fun todaySeconds_sameDayReturnsStored() {
        assertEquals(125L, ReadingTimeStat.todaySeconds("2026-11-23", 125L, evening, zone))
    }

    @Test
    fun todaySeconds_newDayResetsToZero() {
        assertEquals(0L, ReadingTimeStat.todaySeconds("2026-11-22", 900L, evening, zone))
    }

    @Test
    fun todaySeconds_negativeStoredValueClampedToZero() {
        assertEquals(0L, ReadingTimeStat.todaySeconds("2026-11-23", -5L, evening, zone))
    }

    @Test
    fun todaySeconds_absurdValueClampedToDayMaximum() {
        assertEquals(
            ReadingTimeStat.MAX_SECONDS_PER_DAY,
            ReadingTimeStat.todaySeconds("2026-11-23", ReadingTimeStat.MAX_SECONDS_PER_DAY * 3, evening, zone)
        )
    }

    @Test
    fun accumulate_sameDayAddsUp() {
        assertEquals("2026-11-23" to 100L, ReadingTimeStat.accumulate("2026-11-23", 40L, 60L, evening, zone))
    }

    @Test
    fun accumulate_newDayStartsFromDeltaOnly() {
        assertEquals("2026-11-23" to 30L, ReadingTimeStat.accumulate("2026-11-22", 5_000L, 30L, evening, zone))
    }

    @Test
    fun accumulate_nonPositiveDeltaNeverIncreases() {
        assertEquals("2026-11-23" to 40L, ReadingTimeStat.accumulate("2026-11-23", 40L, 0L, evening, zone))
        assertEquals("2026-11-23" to 40L, ReadingTimeStat.accumulate("2026-11-23", 40L, -90L, evening, zone))
    }

    @Test
    fun accumulate_capsAtDayMaximum() {
        assertEquals(
            "2026-11-23" to ReadingTimeStat.MAX_SECONDS_PER_DAY,
            ReadingTimeStat.accumulate("2026-11-23", ReadingTimeStat.MAX_SECONDS_PER_DAY - 10, 3_600L, evening, zone)
        )
    }

    @Test
    fun minutes_floorToWholeMinutes() {
        assertEquals(0L, ReadingTimeStat.minutes(0L))
        assertEquals(0L, ReadingTimeStat.minutes(59L))
        assertEquals(1L, ReadingTimeStat.minutes(60L))
        assertEquals(2L, ReadingTimeStat.minutes(125L))
        assertEquals(0L, ReadingTimeStat.minutes(-30L))
    }

    @Test
    fun label_matchesOriginalCopyFormat() {
        assertEquals("今日已读0分钟", ReadingTimeStat.label(0L))
        assertEquals("今日已读1分钟", ReadingTimeStat.label(65L))
    }
}
