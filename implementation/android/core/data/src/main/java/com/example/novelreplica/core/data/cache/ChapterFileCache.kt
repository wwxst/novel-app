package com.example.novelreplica.core.data.cache

import com.example.novelreplica.core.data.api.ChapterCacheRead
import com.example.novelreplica.core.data.api.ChapterCacheStatus
import com.example.novelreplica.core.data.api.ChapterCacheWrite
import com.example.novelreplica.core.model.ChapterContent
import com.example.novelreplica.core.util.cache.CacheTtl
import com.example.novelreplica.core.util.time.Clock
import com.example.novelreplica.core.util.time.SystemWallClock
import java.io.File

/**
 * 章节正文文件缓存（`data-schema.md §2.3/§5`）。
 *
 * - 目录：`files/chapters/<bookId>/<chapterId>.json`（原版是每书一目录 + TTL 头）；
 * - 信封：形态 B（`expire_at_ms` / `ttl_ms` / `version` / `payload`）；
 * - TTL：默认 24h（原版实测 86400000）；
 * - 过期语义：过期文件**保留**但读路径视为无效（`data-schema.md §5.3`）。
 *
 * 纯 Kotlin 文件 IO，可在 JVM 单测里用临时目录直接跑（不需要 Robolectric）。
 */
class ChapterFileCache(
    /** 缓存根目录，等价 `files/chapters`。 */
    private val rootDir: File,
    private val clock: Clock = SystemWallClock,
    private val ttlMs: Long = CacheConfig.CHAPTER_CONTENT_TTL_MS
) {

    /** 等价 `filesDir` 下的相对路径（写入 DB `chapter_content_cache.file_path`）。 */
    fun relativePath(bookId: String, chapterId: String): String = "$ROOT_SEGMENT/$bookId/$chapterId.json"

    /** 章节缓存文件（不保证存在）。 */
    fun fileFor(bookId: String, chapterId: String): File = File(rootDir, "$bookId/$chapterId.json")

    /**
     * 写入章节正文（覆盖写），返回 TTL 信封信息供 DB 索引落库。
     * 注意：书目录不存在时自动创建。
     */
    fun write(bookId: String, content: ChapterContent, nowMs: Long = clock.nowMs()): ChapterCacheWrite {
        val expireAtMs = CacheTtl.expireAt(writeAtMs = nowMs, ttlMs = ttlMs)
        val raw = ChapterContentCodec.encode(content, expireAtMs, ttlMs)
        val file = fileFor(bookId, content.chapterId)
        file.parentFile?.mkdirs()
        file.writeText(raw, Charsets.UTF_8)
        return ChapterCacheWrite(
            expireAtMs = expireAtMs,
            ttlMs = ttlMs,
            sizeBytes = file.length(),
            relativePath = relativePath(bookId, content.chapterId)
        )
    }

    /**
     * 读取章节缓存（含过期判定）。
     * 文件缺失/损坏 → [ChapterCacheStatus.MISSING]；过期 → [ChapterCacheStatus.EXPIRED]（仍带 content，供调试对照）。
     */
    fun read(bookId: String, chapterId: String, nowMs: Long = clock.nowMs()): ChapterCacheRead {
        val file = fileFor(bookId, chapterId)
        if (!file.isFile) {
            return ChapterCacheRead(status = ChapterCacheStatus.MISSING)
        }
        val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
            ?: return ChapterCacheRead(status = ChapterCacheStatus.MISSING)
        val decoded = ChapterContentCodec.decode(raw, nowMs)
            ?: return ChapterCacheRead(status = ChapterCacheStatus.MISSING)
        return decoded.read
    }

    /** 只返回未过期的正文；过期/缺失 → null（读路径主入口）。 */
    fun readFresh(bookId: String, chapterId: String, nowMs: Long = clock.nowMs()): ChapterContent? =
        read(bookId, chapterId, nowMs).takeIf { it.status == ChapterCacheStatus.FRESH }?.content

    /** 按书清理（设置页「清理缓存」按书粒度，原版同粒度 `[G:data-models.md §5.5]`）。@return 是否删除了内容 */
    fun deleteBook(bookId: String): Boolean {
        val dir = File(rootDir, bookId)
        if (!dir.exists()) return false
        return dir.deleteRecursively()
    }

    /** 删除单章文件。 */
    fun delete(bookId: String, chapterId: String): Boolean = fileFor(bookId, chapterId).delete()

    /** 缓存总大小（字节）。 */
    fun totalSizeBytes(): Long {
        if (!rootDir.exists()) return 0L
        var total = 0L
        rootDir.walkTopDown().forEach { file ->
            if (file.isFile) total += file.length()
        }
        return total
    }

    /** 清空全部章节缓存（debug / 重置用）。 */
    fun clearAll(): Boolean = rootDir.exists() && rootDir.deleteRecursively()

    companion object {
        /** 与 `filesDir` 相对路径的第一段（`data-schema.md §2.3`）。 */
        const val ROOT_SEGMENT: String = "chapters"
    }
}

/**
 * 缓存配置（`data-schema.md §5.3`；上限为设计选择，集中于此便于调整）。
 */
object CacheConfig {
    /** 章节正文 TTL：24h（原版实测信封头 86400000）。 */
    const val CHAPTER_CONTENT_TTL_MS: Long = CacheTtl.CHAPTER_CONTENT_TTL_MS

    /** 目录缓存 TTL：24h（设计选择，同正文）。 */
    const val CATALOG_TTL_MS: Long = 86_400_000L

    /** 总缓存上限：100MB（设计选择）。 */
    const val MAX_BYTES: Long = 100L * 1024L * 1024L
}
