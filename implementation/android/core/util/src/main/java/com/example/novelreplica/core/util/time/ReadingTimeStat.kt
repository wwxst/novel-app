package com.example.novelreplica.core.util.time

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * 「今日已读 N 分钟」统计（task-38 / P19，`issues/VS-visual.md §3` VS-P2-11）。
 *
 * 证据：原版 014 书架未登录态在登录条下方有胶囊「今日已读0分钟」
 * （`design-spec/original/pages/04-tab-bookshelf.md §1/§2`，y≈300–390）。
 * 复刻此前完全没有该区块；本对象把它落成**可单测的本地统计口径**：
 *
 * - 数据源 = 本机阅读会话秒数（`ReaderActivity` 前后台切换时累计，见 `:core:data`
 *   `ReadingTimeRepository`），**不接服务端、不伪造数字**；
 * - 按本地自然日滚动：跨日自动清零（原版为本地统计，未采集跨日行为 → 取「当日累计」的
 *   最小语义并显式登记为推断）；
 * - 展示单位分钟：不足 60s 显示 0 分钟（原版 014 即「今日已读0分钟」）。
 *
 * 纯 Kotlin（无 Android 依赖），JVM 单测覆盖日切、负增量、文案。
 */
object ReadingTimeStat {

    /** 存储/展示的日期键格式（本地时区自然日）。 */
    private const val DAY_PATTERN: String = "yyyy-MM-dd"

    /** 一天秒数上限（防御异常大的累计值，避免 UI 展示天文数字）。 */
    const val MAX_SECONDS_PER_DAY: Long = 24L * 60L * 60L

    /** 本地自然日键（如 `2026-11-23`）。 */
    fun dayKey(nowMs: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val format = SimpleDateFormat(DAY_PATTERN, Locale.ROOT)
        format.timeZone = timeZone
        return format.format(Date(nowMs))
    }

    /**
     * 今日已读秒数：存储日 != 今日 → 0（跨日清零）；否则取存储值并按 [MAX_SECONDS_PER_DAY] 截断。
     */
    fun todaySeconds(
        storedDay: String,
        storedSeconds: Long,
        nowMs: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        if (storedDay != dayKey(nowMs, timeZone)) return 0L
        return storedSeconds.coerceIn(0L, MAX_SECONDS_PER_DAY)
    }

    /**
     * 累加本次阅读秒数，返回新的（日期键, 秒数）。
     *
     * - [deltaSeconds] ≤ 0 不产生累加（只回显当日有效值）；
     * - 跨日先清零再累加；
     * - 结果上限 [MAX_SECONDS_PER_DAY]。
     */
    fun accumulate(
        storedDay: String,
        storedSeconds: Long,
        deltaSeconds: Long,
        nowMs: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Pair<String, Long> {
        val today = dayKey(nowMs, timeZone)
        val base = if (storedDay == today) storedSeconds.coerceIn(0L, MAX_SECONDS_PER_DAY) else 0L
        if (deltaSeconds <= 0L) return today to base
        return today to (base + deltaSeconds).coerceAtMost(MAX_SECONDS_PER_DAY)
    }

    /** 秒 → 分钟（向下取整；原版 014 未读时显示 0 分钟）。 */
    fun minutes(seconds: Long): Long = (seconds.coerceAtLeast(0L) / 60L)

    /** 展示文案（原版 014 实测格式「今日已读0分钟」）。 */
    fun label(seconds: Long): String = "今日已读${minutes(seconds)}分钟"
}
