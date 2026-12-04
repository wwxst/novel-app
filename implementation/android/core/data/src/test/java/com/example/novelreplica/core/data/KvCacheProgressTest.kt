package com.example.novelreplica.core.data

import com.example.novelreplica.core.data.api.ChapterCacheStatus
import com.example.novelreplica.core.data.cache.ChapterContentCodec
import com.example.novelreplica.core.data.cache.ChapterFileCache
import com.example.novelreplica.core.data.kv.InMemoryKvStore
import com.example.novelreplica.core.data.progress.ProgressAggregator
import com.example.novelreplica.core.model.ContentBlock
import com.example.novelreplica.core.util.time.Clock
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicLong

/** KV 封装（`data-schema.md §4`）：默认值/读写/清除/类型回退。 */
class InMemoryKvStoreTest {

    @Test
    fun `empty store returns provided defaults`() {
        val kv = InMemoryKvStore()
        assertEquals(24, kv.getInt("missing", 24))
        assertEquals("x", kv.getString("missing", "x"))
        assertFalse(kv.getBoolean("missing", false))
        assertEquals(1.5f, kv.getFloat("missing", 1.5f), 0f)
        assertEquals(9L, kv.getLong("missing", 9L))
    }

    @Test
    fun `all primitive types round trip`() {
        val kv = InMemoryKvStore()
        kv.putInt("i", 7)
        kv.putLong("l", 8L)
        kv.putFloat("f", 2.5f)
        kv.putBoolean("b", true)
        kv.putString("s", "值")
        assertEquals(7, kv.getInt("i", 0))
        assertEquals(8L, kv.getLong("l", 0L))
        assertEquals(2.5f, kv.getFloat("f", 0f), 0f)
        assertTrue(kv.getBoolean("b", false))
        assertEquals("值", kv.getString("s", ""))
    }

    @Test
    fun `contains remove and clear`() {
        val kv = InMemoryKvStore(mapOf("k" to 1))
        assertTrue(kv.contains("k"))
        kv.remove("k")
        assertFalse(kv.contains("k"))
        kv.putInt("a", 1)
        kv.clear()
        assertTrue(kv.snapshot().isEmpty())
    }

    @Test
    fun `type mismatch falls back to default like SharedPreferences`() {
        val kv = InMemoryKvStore()
        kv.putString("k", "not-an-int")
        assertEquals(42, kv.getInt("k", 42))
    }

    @Test
    fun `initial values are visible`() {
        val kv = InMemoryKvStore(mapOf("reader_font_dp_size" to 27, "key_skin_mode" to "DARK"))
        assertEquals(27, kv.getInt("reader_font_dp_size", 24))
        assertEquals("DARK", kv.getString("key_skin_mode", "LIGHT"))
    }
}

/** 章节正文缓存信封（形态 B）：编码/解码/过期判定/损坏容错。 */
class ChapterContentCodecTest {

    @Test
    fun `round trip keeps all block types`() {
        val content = TestData.chapter()
        val raw = ChapterContentCodec.encode(content, expireAtMs = 2_000L, ttlMs = 1_000L)
        val decoded = ChapterContentCodec.decode(raw, nowMs = 1_000L)!!
        assertEquals(content.chapterId, decoded.content.chapterId)
        assertEquals(content.blocks.size, decoded.content.blocks.size)
        assertTrue(decoded.content.blocks[1] is ContentBlock.Paragraph)
        assertTrue(decoded.content.blocks[3] is ContentBlock.Quote)
        assertTrue(decoded.content.blocks[4] is ContentBlock.Image)
    }

    @Test
    fun `envelope keeps ttl fields`() {
        val raw = ChapterContentCodec.encode(TestData.chapter(), expireAtMs = 86_400_000L, ttlMs = 86_400_000L)
        val decoded = ChapterContentCodec.decode(raw, nowMs = 0L)!!
        assertEquals(86_400_000L, decoded.read.expireAtMs)
        assertEquals(86_400_000L, decoded.read.ttlMs)
        assertEquals(ChapterCacheStatus.FRESH, decoded.read.status)
    }

    @Test
    fun `expire_at boundary marks expired`() {
        val raw = ChapterContentCodec.encode(TestData.chapter(), expireAtMs = 1_000L, ttlMs = 500L)
        assertEquals(ChapterCacheStatus.FRESH, ChapterContentCodec.decode(raw, nowMs = 999L)!!.read.status)
        assertEquals(ChapterCacheStatus.EXPIRED, ChapterContentCodec.decode(raw, nowMs = 1_000L)!!.read.status)
    }

    @Test
    fun `malformed json returns null`() {
        assertNull(ChapterContentCodec.decode("{not json", nowMs = 0L))
        assertNull(ChapterContentCodec.decode("", nowMs = 0L))
    }
}

/** 章节文件缓存（`data-schema.md §2.3/§5`）：TTL/命中/按书清理/容量统计。 */
class ChapterFileCacheTest {

    private val now = AtomicLong(1_000_000L)
    private val clock = Clock { now.get() }
    private lateinit var rootDir: File
    private lateinit var cache: ChapterFileCache

    private fun setUp() {
        rootDir = Files.createTempDirectory("chapter-cache-test").toFile()
        cache = ChapterFileCache(rootDir, clock)
    }

    @After
    fun tearDown() {
        if (::rootDir.isInitialized) rootDir.deleteRecursively()
    }

    @Test
    fun `write then readFresh hits`() {
        setUp()
        val content = TestData.chapter()
        val write = cache.write(TestData.BOOK_ID, content)
        assertEquals("chapters/${TestData.BOOK_ID}/${content.chapterId}.json", write.relativePath)
        assertTrue(write.sizeBytes > 0)
        val read = cache.read(TestData.BOOK_ID, content.chapterId)
        assertEquals(ChapterCacheStatus.FRESH, read.status)
        assertEquals(content.blocks.size, read.content!!.blocks.size)
        assertNotNull(cache.readFresh(TestData.BOOK_ID, content.chapterId))
    }

    @Test
    fun `ttl envelope is 24h from write time`() {
        setUp()
        val write = cache.write(TestData.BOOK_ID, TestData.chapter())
        assertEquals(now.get() + 86_400_000L, write.expireAtMs)
        assertEquals(86_400_000L, write.ttlMs)
    }

    @Test
    fun `expired cache is kept but not fresh`() {
        setUp()
        cache.write(TestData.BOOK_ID, TestData.chapter())
        now.addAndGet(86_400_001L)
        val read = cache.read(TestData.BOOK_ID, TestData.CHAPTER_ID)
        assertEquals(ChapterCacheStatus.EXPIRED, read.status)
        // 过期文件保留（便于对照调试），但读路径不作为有效缓存。
        assertNotNull(read.content)
        assertNull(cache.readFresh(TestData.BOOK_ID, TestData.CHAPTER_ID))
        assertTrue(cache.fileFor(TestData.BOOK_ID, TestData.CHAPTER_ID).isFile)
    }

    @Test
    fun `missing file returns MISSING`() {
        setUp()
        assertEquals(ChapterCacheStatus.MISSING, cache.read(TestData.BOOK_ID, "nope").status)
        assertNull(cache.readFresh(TestData.BOOK_ID, "nope"))
    }

    @Test
    fun `deleteBook and totalSizeBytes`() {
        setUp()
        cache.write(TestData.BOOK_ID, TestData.chapter())
        cache.write(TestData.BOOK_ID_2, TestData.chapter(bookId = TestData.BOOK_ID_2))
        assertTrue(cache.totalSizeBytes() > 0L)
        assertTrue(cache.deleteBook(TestData.BOOK_ID))
        assertNull(cache.readFresh(TestData.BOOK_ID, TestData.CHAPTER_ID))
        assertTrue(cache.totalSizeBytes() > 0L)
        assertTrue(cache.deleteBook(TestData.BOOK_ID_2))
        assertEquals(0L, cache.totalSizeBytes())
    }
}

/** 进度内存聚合器（`data-schema.md §3.5`）：20s 窗口/脏标记/状态迁移。 */
class ProgressAggregatorTest {

    private val now = AtomicLong(10_000L)
    private val clock = Clock { now.get() }

    @Test
    fun `update keeps data in memory and marks raw`() {
        val aggregator = ProgressAggregator(clock)
        aggregator.update(TestData.progress(pageIndex = 5))
        assertEquals(5, aggregator.current.value!!.pageIndex)
        assertEquals(ProgressAggregator.UPDATE_STATE_RAW, aggregator.current.value!!.updateState)
        assertTrue(aggregator.isDirty)
    }

    @Test
    fun `shouldFlush only after 20s window`() {
        val aggregator = ProgressAggregator(clock)
        aggregator.update(TestData.progress())
        assertFalse(aggregator.shouldFlush(now.get()))
        assertFalse(aggregator.shouldFlush(now.get() + 19_999L))
        assertTrue(aggregator.shouldFlush(now.get() + 20_000L))
    }

    @Test
    fun `markFlushed clears dirty and marks aggregated`() {
        val aggregator = ProgressAggregator(clock)
        aggregator.update(TestData.progress())
        aggregator.markFlushed(20_000L)
        assertFalse(aggregator.isDirty)
        assertEquals(20_000L, aggregator.lastFlushAtMs)
        assertEquals(ProgressAggregator.UPDATE_STATE_AGGREGATED, aggregator.current.value!!.updateState)
        assertFalse(aggregator.shouldFlush(20_000L))
    }

    @Test
    fun `multiple updates keep the latest`() {
        val aggregator = ProgressAggregator(clock)
        aggregator.update(TestData.progress(pageIndex = 1))
        aggregator.update(TestData.progress(pageIndex = 2))
        aggregator.update(TestData.progress(pageIndex = 7))
        assertEquals(7, aggregator.current.value!!.pageIndex)
    }

    @Test
    fun `reset clears memory`() {
        val aggregator = ProgressAggregator(clock)
        aggregator.update(TestData.progress())
        aggregator.reset()
        assertNull(aggregator.current.value)
        assertFalse(aggregator.isDirty)
        assertEquals(now.get(), aggregator.lastFlushAtMs)
    }
}
