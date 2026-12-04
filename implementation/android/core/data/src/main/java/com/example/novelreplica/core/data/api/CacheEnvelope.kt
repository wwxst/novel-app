package com.example.novelreplica.core.data.api

import com.example.novelreplica.core.model.ChapterContent
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 界面 JSON 缓存信封（形态 A，`data-schema.md §5.2`）。
 *
 * 对应原版文件缓存实测格式 `{"json_string":"...","survival_second":N}`；
 * `survival_second` 语义见 [com.example.novelreplica.core.util.cache.CacheTtl]。
 */
@Serializable
data class CacheEnvelope(
    @SerialName("json_string") val jsonString: String,
    @SerialName("survival_second") val survivalSeconds: Int,
    val version: Int = 1
)

/**
 * 章节正文缓存信封（形态 B，`data-schema.md §5.2`）。
 *
 * 对应原版文件头 `<expireAtMs>-<ttlMs>` + 负载（实测 TTL 头 `1795417848885-86400000`）；
 * 复刻用 JSON 代替 Java 序列化（`0xACED0005`），便于测试与人工核对。
 */
@Serializable
data class ChapterContentEnvelope(
    @SerialName("expire_at_ms") val expireAtMs: Long,
    @SerialName("ttl_ms") val ttlMs: Long,
    val version: Int = 1,
    val payload: ChapterContentPayload
)

/** 章节正文负载（复刻内部模型，非原版格式；见 `data-schema.md §6.3`）。 */
@Serializable
data class ChapterContentPayload(
    @SerialName("chapter_id") val chapterId: String,
    @SerialName("book_id") val bookId: String,
    @SerialName("chapter_index") val chapterIndex: Int,
    val title: String,
    val blocks: List<ContentBlockPayload> = emptyList()
)

/** 正文块（`title` / `paragraph` / `quote` / `image`）。 */
@Serializable
data class ContentBlockPayload(
    val type: String,
    val text: String = "",
    val src: String = "",
    val alt: String = ""
)

/** 章节缓存读取结果状态（`data-schema.md §5.3`：过期保留但不当作有效缓存）。 */
enum class ChapterCacheStatus {
    /** 未写入 / 文件缺失 / 解析失败。 */
    MISSING,

    /** 命中且未过期。 */
    FRESH,

    /** 文件存在但 `expire_at_ms` 已过（保留文件，等待手动重试刷新）。 */
    EXPIRED;

    val isFresh: Boolean get() = this == FRESH
}

/** 章节缓存读取结果。 */
data class ChapterCacheRead(
    val status: ChapterCacheStatus,
    /** 过期时仍返回内容（便于「原页数/原内容」对照调试），[ChapterCacheStatus.MISSING] 时为 null。 */
    val content: ChapterContent? = null,
    val expireAtMs: Long = 0L,
    val ttlMs: Long = 0L
)

/** 章节缓存写入结果（供 DB 索引落库）。 */
data class ChapterCacheWrite(
    val expireAtMs: Long,
    val ttlMs: Long,
    val sizeBytes: Long,
    /** 相对 `filesDir` 的路径，如 `chapters/<bookId>/<chapterId>.json`。 */
    val relativePath: String
)
