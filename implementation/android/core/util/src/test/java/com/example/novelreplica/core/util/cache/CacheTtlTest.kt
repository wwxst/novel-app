package com.example.novelreplica.core.util.cache

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T02 验收：TTL 判断（章节正文 24h / 界面 JSON survival_second / 边界）。 */
class CacheTtlTest {

    @Test
    fun expiryBoundary_isInclusive() {
        val expireAt = 1_000L
        assertEquals(CacheState.FRESH, CacheTtl.state(expireAt, 999L))
        assertEquals(CacheState.EXPIRED, CacheTtl.state(expireAt, 1_000L))
        assertEquals(CacheState.EXPIRED, CacheTtl.state(expireAt, 1_001L))
        assertTrue(CacheTtl.isExpired(expireAt, 1_000L))
        assertFalse(CacheTtl.isExpired(expireAt, 0L))
    }

    @Test
    fun chapterContentTtl_is24Hours() {
        // 原版实测信封头 `...-86400000`（data-schema.md §5.1）
        assertEquals(86_400_000L, CacheTtl.CHAPTER_CONTENT_TTL_MS)
        val writeAt = 1_795_417_848_885L
        assertEquals(writeAt + 86_400_000L, CacheTtl.expireAt(writeAt, CacheTtl.CHAPTER_CONTENT_TTL_MS))
    }

    @Test
    fun survivalSeconds_semantics() {
        assertFalse(CacheTtl.isCacheable(CacheTtl.SEARCH_SURVIVAL_SECONDS))
        assertTrue(CacheTtl.isCacheable(CacheTtl.HOME_SURVIVAL_SECONDS))
        assertTrue(CacheTtl.isCacheable(CacheTtl.RANK_SURVIVAL_SECONDS))
        assertEquals(300_000L, CacheTtl.survivalSecondsToTtlMs(CacheTtl.HOME_SURVIVAL_SECONDS))
        assertEquals(60_000L, CacheTtl.survivalSecondsToTtlMs(CacheTtl.RANK_SURVIVAL_SECONDS))
        // -1 = 永不过期（原版信封样例）
        assertEquals(Long.MAX_VALUE, CacheTtl.survivalSecondsToTtlMs(-1))
    }

    @Test
    fun freshCacheBeforeExpire() {
        val now = 1_000_000L
        val expireAt = CacheTtl.expireAt(now, CacheTtl.CHAPTER_CONTENT_TTL_MS)
        assertEquals(CacheState.FRESH, CacheTtl.state(expireAt, now + 1))
        assertEquals(CacheState.EXPIRED, CacheTtl.state(expireAt, now + CacheTtl.CHAPTER_CONTENT_TTL_MS))
    }
}
