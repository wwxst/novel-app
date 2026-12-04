package com.example.novelreplica.core.data.cache

import com.example.novelreplica.core.data.api.ChapterCacheRead
import com.example.novelreplica.core.data.api.ChapterCacheStatus
import com.example.novelreplica.core.data.api.ChapterContentEnvelope
import com.example.novelreplica.core.data.api.ChapterContentPayload
import com.example.novelreplica.core.data.api.ContentBlockPayload
import com.example.novelreplica.core.model.ChapterContent
import com.example.novelreplica.core.model.ContentBlock
import kotlinx.serialization.json.Json

/**
 * 章节正文缓存信封编解码（`data-schema.md §5.2 形态 B`）。
 *
 * 纯 Kotlin / kotlinx.serialization，可 JVM 单测；文件 IO 在 [ChapterFileCache]。
 */
object ChapterContentCodec {

    /** 复刻内部模型 → 信封负载（题型收敛为 4 种块）。 */
    fun toPayload(content: ChapterContent): ChapterContentPayload = ChapterContentPayload(
        chapterId = content.chapterId,
        bookId = content.bookId,
        chapterIndex = content.chapterIndex,
        title = content.title,
        blocks = content.blocks.map { block ->
            when (block) {
                is ContentBlock.Title -> ContentBlockPayload(type = TYPE_TITLE, text = block.text)
                is ContentBlock.Paragraph -> ContentBlockPayload(type = TYPE_PARAGRAPH, text = block.text)
                is ContentBlock.Quote -> ContentBlockPayload(type = TYPE_QUOTE, text = block.text)
                is ContentBlock.Image -> ContentBlockPayload(type = TYPE_IMAGE, src = block.src, alt = block.alt)
            }
        }
    )

    /** 信封负载 → 复刻内部模型；未知块类型被丢弃（向前兼容）。 */
    fun toContent(payload: ChapterContentPayload): ChapterContent = ChapterContent(
        chapterId = payload.chapterId,
        bookId = payload.bookId,
        chapterIndex = payload.chapterIndex,
        title = payload.title,
        blocks = payload.blocks.mapNotNull { block ->
            when (block.type) {
                TYPE_TITLE -> ContentBlock.Title(block.text)
                TYPE_PARAGRAPH -> ContentBlock.Paragraph(block.text)
                TYPE_QUOTE -> ContentBlock.Quote(block.text)
                TYPE_IMAGE -> ContentBlock.Image(src = block.src, alt = block.alt)
                else -> null
            }
        }
    )

    private val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    /** 编码为文件内容（含 TTL 信封）。 */
    fun encode(content: ChapterContent, expireAtMs: Long, ttlMs: Long): String =
        json.encodeToString(
            ChapterContentEnvelope.serializer(),
            ChapterContentEnvelope(
                expireAtMs = expireAtMs,
                ttlMs = ttlMs,
                payload = toPayload(content)
            )
        )

    /** 解码；格式损坏返回 null（调用方按 MISSING 处理，不崩溃）。 */
    fun decode(raw: String, nowMs: Long): DecodedChapter? {
        val envelope = try {
            json.decodeFromString(ChapterContentEnvelope.serializer(), raw)
        } catch (e: Exception) {
            return null
        }
        val status = when {
            envelope.expireAtMs <= 0L -> ChapterCacheStatus.MISSING
            nowMs >= envelope.expireAtMs -> ChapterCacheStatus.EXPIRED
            else -> ChapterCacheStatus.FRESH
        }
        return DecodedChapter(
            content = toContent(envelope.payload),
            read = ChapterCacheRead(
                status = status,
                content = toContent(envelope.payload),
                expireAtMs = envelope.expireAtMs,
                ttlMs = envelope.ttlMs
            )
        )
    }

    /** 解码结果（content + 缓存状态）。 */
    data class DecodedChapter(
        val content: ChapterContent,
        val read: ChapterCacheRead
    )

    const val TYPE_TITLE: String = "title"
    const val TYPE_PARAGRAPH: String = "paragraph"
    const val TYPE_QUOTE: String = "quote"
    const val TYPE_IMAGE: String = "image"
}
