package com.example.novelreplica.core.data.repo

import com.example.novelreplica.core.data.api.DataKeys
import com.example.novelreplica.core.data.api.KvStore
import com.example.novelreplica.core.data.api.ReadingTimeRepository
import com.example.novelreplica.core.util.time.ReadingTimeStat

/**
 * [ReadingTimeRepository] 默认实现：`reading_time.xml` 存「日期键 + 秒数」。
 *
 * 日切/上限/分钟取整均为 [ReadingTimeStat] 的纯函数（JVM 单测覆盖），本类只做 KV 读写。
 */
class DefaultReadingTimeRepository(
    private val kv: KvStore
) : ReadingTimeRepository {

    override fun addSeconds(deltaSeconds: Long, nowMs: Long) {
        if (deltaSeconds <= 0L) return
        val (day, seconds) = ReadingTimeStat.accumulate(
            storedDay = kv.getString(DataKeys.READING_TIME_DAY, ""),
            storedSeconds = kv.getLong(DataKeys.READING_TIME_SECONDS, 0L),
            deltaSeconds = deltaSeconds,
            nowMs = nowMs
        )
        kv.putString(DataKeys.READING_TIME_DAY, day)
        kv.putLong(DataKeys.READING_TIME_SECONDS, seconds)
    }

    override fun todaySeconds(nowMs: Long): Long = ReadingTimeStat.todaySeconds(
        storedDay = kv.getString(DataKeys.READING_TIME_DAY, ""),
        storedSeconds = kv.getLong(DataKeys.READING_TIME_SECONDS, 0L),
        nowMs = nowMs
    )
}
