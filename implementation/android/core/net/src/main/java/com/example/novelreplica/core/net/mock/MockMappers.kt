package com.example.novelreplica.core.net.mock

import com.example.novelreplica.core.model.BookDetail
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.Catalog
import com.example.novelreplica.core.model.CatalogSummary
import com.example.novelreplica.core.model.CategorySchema
import com.example.novelreplica.core.model.ChapterContent
import com.example.novelreplica.core.model.ChapterMeta
import com.example.novelreplica.core.model.ContentBlock
import com.example.novelreplica.core.model.RankItem
import com.example.novelreplica.core.model.RankList
import com.example.novelreplica.core.model.RankPage
import com.example.novelreplica.core.model.RankTab
import com.example.novelreplica.core.model.SearchResult

/** DTO → 领域模型映射（core:net 内部，领域层不认识 JSON）。 */

internal fun BookSummaryDto.toModel(): BookSummary = BookSummary(
    bookId = bookId,
    name = name,
    author = author,
    abstraction = abstraction,
    category = category,
    tags = tags,
    serialCount = serialCount,
    isFinish = isFinish,
    wordNumber = wordNumber,
    score = score,
    readCount = readCount,
    coverUrl = coverUrl,
    colorDominate = colorDominate,
    lastChapterTitle = lastChapterTitle,
    lastChapterUpdateTime = lastChapterUpdateTime
)

internal fun BookDetailDto.toModel(): BookDetail = BookDetail(
    book = book.toModel(),
    categorySchema = categorySchema.map {
        CategorySchema(categoryId = it.categoryId, name = it.name, schema = it.schema)
    },
    catalogSummary = CatalogSummary(
        totalChapters = catalogSummary.totalChapters,
        isFinish = catalogSummary.isFinish
    )
)

internal fun CatalogDto.toModel(): Catalog = Catalog(
    bookId = bookId,
    totalChapters = totalChapters,
    chapters = chapters.map {
        ChapterMeta(
            chapterId = it.chapterId,
            chapterIndex = it.chapterIndex,
            title = it.title,
            wordCount = it.wordCount,
            updateTime = it.updateTime
        )
    }
)

internal fun ChapterContentDto.toModel(): ChapterContent = ChapterContent(
    chapterId = chapterId,
    bookId = bookId,
    chapterIndex = chapterIndex,
    title = title,
    blocks = blocks.map { block ->
        when (block.type.lowercase()) {
            "title" -> ContentBlock.Title(block.text)
            "quote" -> ContentBlock.Quote(block.text)
            "image" -> ContentBlock.Image(src = block.src, alt = block.alt)
            else -> ContentBlock.Paragraph(block.text)
        }
    }
)

internal fun RankTabDto.toModel(): RankTab = RankTab(tabId = tabId, name = name)

internal fun RankListDto.toModel(booksById: Map<String, BookSummary>): RankList = RankList(
    tabId = tabId,
    pageSize = pageSize,
    pages = pages.map { page ->
        RankPage(
            page = page.page,
            items = page.items.map { item ->
                RankItem(
                    rank = item.rank,
                    bookId = item.bookId,
                    heat = item.heat,
                    reviewTag = item.reviewTag,
                    score = item.score,
                    historyTag = item.historyTag,
                    book = booksById[item.bookId]
                )
            }
        )
    }
)

internal fun List<BookSummary>.toSearchResult(keyword: String): SearchResult =
    SearchResult(keyword = keyword, books = this)
