package com.example.novel.core.data.api

/**
 * 本机阅读时长统计（书架「今日已读 N 分钟」）。
 *
 * 证据与口径：
 * - 设计稿 014 书架未登录态在登录条下方有胶囊「今日已读0分钟」
 *   （§2`）；
 * - 本实现**没有服务端账号**（范围外），因此只做**本机**统计：阅读器前后台切换时
 *   累计前台秒数，跨本地自然日清零（`ReadingTimeStat` 纯函数负责日切/上限）；
 * - 不伪造数字：全新安装/未阅读时为 0 分钟（与设计稿 014 帧一致）。
 */
interface ReadingTimeRepository {

    /** 累加本机阅读秒数（[deltaSeconds] ≤ 0 不产生累加）。 */
    fun addSeconds(deltaSeconds: Long, nowMs: Long = System.currentTimeMillis())

    /** 今日已读秒数（跨日自动按 0 处理，不自动写库）。 */
    fun todaySeconds(nowMs: Long = System.currentTimeMillis()): Long

    companion object {
        /** key 前缀（`reading_time.xml`，本实现自建；设计稿无对应本地键）。 */
        const val PREFS_NAME: String = "reading_time"
    }
}
