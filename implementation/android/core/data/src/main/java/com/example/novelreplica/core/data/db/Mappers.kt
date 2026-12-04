package com.example.novelreplica.core.data.db

import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.BookshelfItem
import com.example.novelreplica.core.model.ChapterMeta
import com.example.novelreplica.core.model.ChapterProgress
import com.example.novelreplica.core.model.ReadingHistory
import com.example.novelreplica.core.model.ReadingProgress
import com.example.novelreplica.core.model.SearchHistory

/**
 * Entity ↔ Model 映射（`data-schema.md §2`）。
 *
 * 约定：
 * - `tags` 在 DB 里是逗号分隔字符串，模型层是 `List<String>`；
 * - 时间戳全部毫秒；
 * - 缺失书籍投影时 `BookshelfItem.book` 为 null（书架仍可只显示冗余信息）。
 */

/** 模型 → `books` 行。 */
fun BookSummary.toEntity(nowMs: Long = 0L): BookEntity = BookEntity(
    bookId = bookId,
    name = name,
    author = author,
    abstraction = abstraction,
    category = category,
    tags = tags.joinToString(separator = ","),
    serialCount = serialCount,
    isFinish = isFinish,
    wordNumber = wordNumber,
    score = score,
    readCount = readCount,
    coverUrl = coverUrl,
    colorDominate = colorDominate,
    lastChapterTitle = lastChapterTitle,
    lastChapterUpdateTime = lastChapterUpdateTime,
    updatedAt = nowMs
)

/** `books` 行 → 模型。 */
fun BookEntity.toModel(): BookSummary = BookSummary(
    bookId = bookId,
    name = name,
    author = author,
    abstraction = abstraction,
    category = category,
    tags = if (tags.isBlank()) emptyList() else tags.split(",").filter { it.isNotBlank() },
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

/** 目录项 → `chapters` 行。 */
fun ChapterMeta.toEntity(bookId: String, nowMs: Long = 0L): ChapterEntity = ChapterEntity(
    bookId = bookId,
    chapterId = chapterId,
    chapterIndex = chapterIndex,
    title = title,
    wordCount = wordCount,
    updateTime = updateTime,
    updatedAt = nowMs
)

/** `chapters` 行 → 目录项。 */
fun ChapterEntity.toModel(): ChapterMeta = ChapterMeta(
    chapterId = chapterId,
    chapterIndex = chapterIndex,
    title = title,
    wordCount = wordCount,
    updateTime = updateTime
)

/** `bookshelf` 行 → 书架项（[book] 由仓库 join 填）。 */
fun BookshelfEntity.toModel(book: BookSummary? = null): BookshelfItem = BookshelfItem(
    bookId = bookId,
    addType = addType,
    addBookshelfTimeSec = addBookshelfTimeSec,
    isPinned = isPinned,
    pinnedTime = pinnedTime,
    isAsterisked = isAsterisked,
    isChasedUpdates = isChasedUpdates,
    booklistId = booklistId,
    sortIndex = sortIndex,
    lastReadTime = lastReadTime,
    book = book
)

/** `reading_history` 行 → 模型。 */
fun ReadingHistoryEntity.toModel(): ReadingHistory = ReadingHistory(
    bookId = bookId,
    bookName = bookName,
    authorName = authorName,
    coverUrl = coverUrl,
    bookType = bookType,
    resource = resource,
    pageInfoJson = pageInfoJson,
    readTime = readTime,
    isDelete = isDelete
)

/** 进度模型 → `reading_progress` 行。 */
fun ReadingProgress.toEntity(nowMs: Long = createTimestampMs): ReadingProgressEntity = ReadingProgressEntity(
    bookId = bookId,
    chapterId = chapterId,
    chapterIndex = chapterIndex,
    pageIndex = pageIndex,
    paragraphIndex = paragraphIndex,
    lineInParagraphOffset = lineInParagraphOffset,
    charOffsetInParagraph = charOffsetInParagraph,
    charOffsetInChapter = charOffsetInChapter,
    containerIndex = containerIndex,
    elementIndex = elementIndex,
    elementOffset = elementOffset,
    bookPageProgress = bookPageProgress,
    chapterProgressRate = chapterProgressRate,
    totalChapterProgressRate = totalChapterProgressRate,
    layoutFingerprint = layoutFingerprint,
    bookType = bookType,
    genreType = genreType,
    updateState = updateState,
    msTimestamp = msTimestamp,
    createTimestampMs = if (nowMs > 0) nowMs else createTimestampMs,
    updatedAt = nowMs
)

/** `reading_progress` 行 → 进度模型。 */
fun ReadingProgressEntity.toModel(): ReadingProgress = ReadingProgress(
    bookId = bookId,
    chapterId = chapterId,
    chapterIndex = chapterIndex,
    pageIndex = pageIndex,
    paragraphIndex = paragraphIndex,
    lineInParagraphOffset = lineInParagraphOffset,
    charOffsetInParagraph = charOffsetInParagraph,
    charOffsetInChapter = charOffsetInChapter,
    containerIndex = containerIndex,
    elementIndex = elementIndex,
    elementOffset = elementOffset,
    bookPageProgress = bookPageProgress,
    chapterProgressRate = chapterProgressRate,
    totalChapterProgressRate = totalChapterProgressRate,
    layoutFingerprint = layoutFingerprint,
    bookType = bookType,
    genreType = genreType,
    updateState = updateState,
    msTimestamp = msTimestamp,
    createTimestampMs = createTimestampMs
)

/** 进度模型 → `chapter_progress` 行（章读完判定 rate >= 1）。 */
fun ReadingProgress.toChapterEntity(nowMs: Long): ChapterProgressEntity = ChapterProgressEntity(
    bookId = bookId,
    chapterId = chapterId,
    chapterProgressRate = chapterProgressRate,
    isFinished = if (chapterProgressRate >= 1f) 1 else 0,
    updatedAt = nowMs
)

/** `chapter_progress` 行 → 模型。 */
fun ChapterProgressEntity.toModel(): ChapterProgress = ChapterProgress(
    bookId = bookId,
    chapterId = chapterId,
    chapterProgressRate = chapterProgressRate,
    isFinished = isFinished,
    updatedAt = updatedAt
)

/** `search_history` 行 → 模型。 */
fun SearchHistoryEntity.toModel(): SearchHistory = SearchHistory(
    keyword = keyword,
    updateTime = updateTime,
    hitCount = hitCount
)
