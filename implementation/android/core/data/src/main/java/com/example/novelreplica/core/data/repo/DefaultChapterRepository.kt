package com.example.novelreplica.core.data.repo

import com.example.novelreplica.core.data.api.ChapterRepository
import com.example.novelreplica.core.data.cache.CacheConfig
import com.example.novelreplica.core.data.cache.ChapterFileCache
import com.example.novelreplica.core.data.db.ChapterContentCacheDao
import com.example.novelreplica.core.data.db.ChapterContentCacheEntity
import com.example.novelreplica.core.data.db.ChapterDao
import com.example.novelreplica.core.data.db.toEntity
import com.example.novelreplica.core.data.db.toModel
import com.example.novelreplica.core.model.Catalog
import com.example.novelreplica.core.model.ChapterContent
import com.example.novelreplica.core.net.api.MockApi
import com.example.novelreplica.core.util.time.Clock
import com.example.novelreplica.core.util.time.SystemWallClock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * [ChapterRepository] 默认实现：目录进 Room、正文走文件缓存（`data-schema.md §2.2/§2.3`）。
 *
 * 读路径（`data-schema.md §5.3`）：
 * 内存（调用方）→ 文件缓存（校验 `expire_at_ms`）→ MockApi，无自动降级刷新。
 */
class DefaultChapterRepository(
    private val api: MockApi,
    private val chapterDao: ChapterDao,
    private val cacheDao: ChapterContentCacheDao,
    private val cache: ChapterFileCache,
    private val clock: Clock = SystemWallClock,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val maxCacheBytes: Long = CacheConfig.MAX_BYTES
) : ChapterRepository {

    override suspend fun getCatalog(bookId: String, forceRefresh: Boolean): Catalog = withContext(io) {
        val now = clock.nowMs()
        val cached = chapterDao.getCatalog(bookId)
        val lastUpdatedAt = chapterDao.lastUpdatedAt(bookId) ?: 0L
        val fresh = cached.isNotEmpty() && (now - lastUpdatedAt) < CacheConfig.CATALOG_TTL_MS
        val chapters = if (!forceRefresh && fresh) {
            cached
        } else {
            val remote = api.getCatalog(bookId)
            if (remote.chapters.isNotEmpty()) {
                chapterDao.upsertAll(remote.chapters.map { it.toEntity(bookId, now) })
            }
            chapterDao.getCatalog(bookId)
        }
        Catalog(
            bookId = bookId,
            // 以目录实际条数为准（0 章空书 total_chapters=0，与 mock 的 total_chapters 一致）。
            totalChapters = chapters.size,
            chapters = chapters.map { it.toModel() }
        )
    }

    override suspend fun getChapter(
        bookId: String,
        chapterId: String,
        forceRefresh: Boolean
    ): ChapterContent = withContext(io) {
        val now = clock.nowMs()
        if (!forceRefresh) {
            val read = cache.read(bookId, chapterId, now)
            val content = read.content
            if (read.status.isFresh && content != null) {
                // 命中：刷新 LRU 访问时间；索引缺失时补写（缓存文件可能是旧版本遗留）。
                if (cacheDao.get(bookId, chapterId) == null) {
                    cacheDao.upsert(
                        ChapterContentCacheEntity(
                            bookId = bookId,
                            chapterId = chapterId,
                            filePath = cache.relativePath(bookId, chapterId),
                            expireAtMs = read.expireAtMs,
                            ttlMs = read.ttlMs,
                            sizeBytes = 0L,
                            lastAccessMs = now
                        )
                    )
                } else {
                    cacheDao.touch(bookId, chapterId, now)
                }
                return@withContext content
            }
            if (read.status == com.example.novelreplica.core.data.api.ChapterCacheStatus.MISSING) {
                // 索引指向的文件已丢失 → 清索引，避免"清理缓存"统计虚高。
                cacheDao.delete(bookId, chapterId)
            }
        }

        val content = api.getChapter(bookId, chapterId)
        val write = cache.write(bookId, content, now)
        cacheDao.upsert(
            ChapterContentCacheEntity(
                bookId = bookId,
                chapterId = chapterId,
                filePath = write.relativePath,
                expireAtMs = write.expireAtMs,
                ttlMs = write.ttlMs,
                sizeBytes = write.sizeBytes,
                lastAccessMs = now
            )
        )
        evictLruIfNeededInternal()
        content
    }

    override suspend fun clearBookCache(bookId: String) = withContext(io) {
        cache.deleteBook(bookId)
        cacheDao.deleteByBook(bookId)
        chapterDao.deleteByBook(bookId)
    }

    override suspend fun cacheSizeBytes(): Long = withContext(io) {
        cacheDao.totalSizeBytes()
    }

    override suspend fun evictLruIfNeeded(): Int = withContext(io) {
        evictLruIfNeededInternal()
    }

    /** LRU 上限 100MB（`data-schema.md §5.3`）：超限按 `last_access_ms` 淘汰文件 + 索引。 */
    private suspend fun evictLruIfNeededInternal(): Int {
        var evicted = 0
        var total = cacheDao.totalSizeBytes()
        while (total > maxCacheBytes) {
            val oldest = cacheDao.getLru(1).firstOrNull() ?: break
            cache.delete(oldest.bookId, oldest.chapterId)
            cacheDao.delete(oldest.bookId, oldest.chapterId)
            total -= oldest.sizeBytes
            evicted++
        }
        return evicted
    }
}
