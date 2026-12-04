package com.example.novelreplica.core.net.mock

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * mock assets 的 JSON DTO（字段名严格对齐 `architecture/data-schema.md §6.3`）。
 * DTO 只做反序列化，不进入领域层；映射见 `MockMappers.kt`。
 */

@Serializable
data class BookSummaryDto(
    @SerialName("book_id") val bookId: String,
    val name: String,
    val author: String,
    val abstraction: String,
    val category: String,
    val tags: List<String> = emptyList(),
    @SerialName("serial_count") val serialCount: Int,
    @SerialName("is_finish") val isFinish: Int,
    @SerialName("word_number") val wordNumber: Long,
    val score: String,
    @SerialName("read_count") val readCount: Long,
    @SerialName("cover_url") val coverUrl: String,
    @SerialName("color_dominate") val colorDominate: String,
    @SerialName("last_chapter_title") val lastChapterTitle: String,
    @SerialName("last_chapter_update_time") val lastChapterUpdateTime: Long
)

@Serializable
data class CategorySchemaDto(
    @SerialName("category_id") val categoryId: Int,
    val name: String,
    val schema: String
)

@Serializable
data class CatalogSummaryDto(
    @SerialName("total_chapters") val totalChapters: Int,
    @SerialName("is_finish") val isFinish: Int
)

@Serializable
data class BookDetailDto(
    val book: BookSummaryDto,
    @SerialName("category_schema") val categorySchema: List<CategorySchemaDto> = emptyList(),
    @SerialName("catalog_summary") val catalogSummary: CatalogSummaryDto
)

@Serializable
data class ChapterMetaDto(
    @SerialName("chapter_id") val chapterId: String,
    @SerialName("chapter_index") val chapterIndex: Int,
    val title: String,
    @SerialName("word_count") val wordCount: Int,
    @SerialName("update_time") val updateTime: Long
)

@Serializable
data class CatalogDto(
    @SerialName("book_id") val bookId: String,
    @SerialName("total_chapters") val totalChapters: Int,
    val chapters: List<ChapterMetaDto> = emptyList()
)

@Serializable
data class ContentBlockDto(
    val type: String,
    val text: String = "",
    val src: String = "",
    val alt: String = ""
)

@Serializable
data class ChapterContentDto(
    @SerialName("chapter_id") val chapterId: String,
    @SerialName("book_id") val bookId: String,
    @SerialName("chapter_index") val chapterIndex: Int,
    val title: String,
    val blocks: List<ContentBlockDto> = emptyList()
)

@Serializable
data class RankTabDto(
    @SerialName("tab_id") val tabId: String,
    val name: String
)

@Serializable
data class RankItemDto(
    val rank: Int,
    @SerialName("book_id") val bookId: String,
    val heat: String = "",
    @SerialName("review_tag") val reviewTag: String = "",
    val score: String = "",
    @SerialName("history_tag") val historyTag: String = ""
)

@Serializable
data class RankPageDto(
    val page: Int,
    val items: List<RankItemDto> = emptyList()
)

@Serializable
data class RankListDto(
    @SerialName("tab_id") val tabId: String,
    @SerialName("page_size") val pageSize: Int,
    val pages: List<RankPageDto> = emptyList()
)

@Serializable
data class SearchIndexDto(
    val index: Map<String, List<String>> = emptyMap()
)
