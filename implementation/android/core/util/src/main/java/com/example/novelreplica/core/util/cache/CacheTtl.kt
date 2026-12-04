package com.example.novelreplica.core.util.cache

/** 缓存新鲜度。 */
enum class CacheState { FRESH, EXPIRED }

/**
 * 缓存 TTL 判定（纯逻辑，可直接 JVM 单测）。
 *
 * 取值依据 `data-schema.md §5.1`：
 * - 章节正文 TTL = 24h（原版实测信封头 `...-86400000`）；
 * - 界面 JSON 由信封 `survival_second` 决定：首页 300s / 榜单 60s / 搜索 0（不缓存）。
 *
 * 过期语义（`data-schema.md §5.3`）：`now >= expireAt` 即过期；过期文件保留但不当作有效缓存。
 */
object CacheTtl {
    /** 章节正文默认 TTL：24h（毫秒）。 */
    const val CHAPTER_CONTENT_TTL_MS: Long = 86_400_000L

    /** 首页界面 JSON 的 `survival_second`（设计选择）。 */
    const val HOME_SURVIVAL_SECONDS: Int = 300

    /** 榜单界面 JSON 的 `survival_second`（C 组实测 14 分钟内重排 → 给 60s）。 */
    const val RANK_SURVIVAL_SECONDS: Int = 60

    /** 搜索结果不缓存（`survival_second = 0`）。 */
    const val SEARCH_SURVIVAL_SECONDS: Int = 0

    /** 写入时刻 + TTL → 过期时刻（epoch 毫秒）。 */
    fun expireAt(writeAtMs: Long, ttlMs: Long): Long = writeAtMs + ttlMs

    /** 判断缓存状态：当前时刻 >= 过期时刻即为过期。 */
    fun state(expireAtMs: Long, nowMs: Long): CacheState =
        if (nowMs >= expireAtMs) CacheState.EXPIRED else CacheState.FRESH

    /** 等价布尔判定，供读路径短路。 */
    fun isExpired(expireAtMs: Long, nowMs: Long): Boolean = state(expireAtMs, nowMs) == CacheState.EXPIRED

    /** `survival_second` 语义：>0 才缓存；0 表示不缓存；-1 表示"永不过期"（原版样例）。 */
    fun isCacheable(survivalSeconds: Int): Boolean = survivalSeconds != 0

    /** 秒 → 毫秒；负数（如 -1）返回 [Long.MAX_VALUE] 表示永不过期。 */
    fun survivalSecondsToTtlMs(survivalSeconds: Int): Long =
        if (survivalSeconds < 0) Long.MAX_VALUE else survivalSeconds.toLong() * 1000L
}
