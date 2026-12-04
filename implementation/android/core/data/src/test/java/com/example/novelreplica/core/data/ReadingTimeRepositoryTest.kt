package com.example.novelreplica.core.data

import com.example.novelreplica.core.data.api.DataKeys
import com.example.novelreplica.core.data.kv.InMemoryKvStore
import com.example.novelreplica.core.data.repo.DefaultReadingTimeRepository
import com.example.novelreplica.core.util.time.ReadingTimeStat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * `DefaultReadingTimeRepository` 单测（task-38 / P19）：KV 往返、日切、非正增量。
 *
 * 时区说明：`ReadingTimeStat` 用 `TimeZone.getDefault()`；测试机固定东八区时，
 * 下面用「2026-11-23 20:00」与「次日 20:00」构造跨日场景。
 */
class ReadingTimeRepositoryTest {

    private val evening: Long = 1795435200000L // 2026-11-23 20:00 +08:00

    @Test
    fun freshInstall_reportsZero() {
        val repo = DefaultReadingTimeRepository(InMemoryKvStore())
        assertEquals(0L, repo.todaySeconds(evening))
    }

    @Test
    fun addSeconds_accumulatesAndPersists() {
        val kv = InMemoryKvStore()
        val repo = DefaultReadingTimeRepository(kv)
        repo.addSeconds(30L, evening)
        repo.addSeconds(45L, evening)
        assertEquals(75L, repo.todaySeconds(evening))
        // 新实例（模拟进程重启）从同一 KV 读回：本机统计跨重启保留。
        val reopened = DefaultReadingTimeRepository(kv)
        assertEquals(75L, reopened.todaySeconds(evening))
        assertEquals("2026-11-23", kv.getString(DataKeys.READING_TIME_DAY, ""))
        assertEquals(75L, kv.getLong(DataKeys.READING_TIME_SECONDS, 0L))
    }

    @Test
    fun nonPositiveDelta_neverWrites() {
        val kv = InMemoryKvStore()
        val repo = DefaultReadingTimeRepository(kv)
        repo.addSeconds(0L, evening)
        repo.addSeconds(-30L, evening)
        assertEquals(0L, repo.todaySeconds(evening))
        assertEquals("", kv.getString(DataKeys.READING_TIME_DAY, ""))
    }

    @Test
    fun newDay_resetsToZero_thenCountsFromDelta() {
        val kv = InMemoryKvStore()
        val repo = DefaultReadingTimeRepository(kv)
        repo.addSeconds(600L, evening)
        assertEquals(600L, repo.todaySeconds(evening))
        val nextDay = evening + 24L * 60 * 60 * 1000
        assertEquals(0L, repo.todaySeconds(nextDay))
        repo.addSeconds(90L, nextDay)
        assertEquals(90L, repo.todaySeconds(nextDay))
        assertEquals("2026-11-24", kv.getString(DataKeys.READING_TIME_DAY, ""))
    }

    @Test
    fun minutesLabel_usesFloorOfTodaySeconds() {
        val repo = DefaultReadingTimeRepository(InMemoryKvStore())
        repo.addSeconds(125L, evening)
        assertEquals(2L, ReadingTimeStat.minutes(repo.todaySeconds(evening)))
    }

    @Test
    fun todaySeconds_systemClockIsWithinDayRange() {
        // 不传 nowMs 时使用系统时钟：只断言结果非负且不超过日上限（不断言具体值）。
        val repo = DefaultReadingTimeRepository(InMemoryKvStore())
        assertTrue(repo.todaySeconds() in 0..ReadingTimeStat.MAX_SECONDS_PER_DAY)
    }
}
