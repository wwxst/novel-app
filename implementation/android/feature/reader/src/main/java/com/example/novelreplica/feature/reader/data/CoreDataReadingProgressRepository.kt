package com.example.novelreplica.feature.reader.data

import com.example.novelreplica.core.data.api.ProgressRepository
import com.example.novelreplica.core.model.ReadingProgress

/**
 * 阅读器进度 → `:core:data ProgressRepository` 的跨模块适配器（**Q2 P0-01 修复**）。
 *
 * 背景：修复前 reader 写 `SharedPreferences("reader_progress")`，而书架/首页读
 * `:core:data` 的 Room `reading_progress`，两套数据互不相通 → 书架进度恒 0%。
 *
 * 行为：
 * - [load]：读 Room（`:core:data` → `ProgressRepository.load`）；
 * - [record]：翻页只更新内存聚合器（`update`），让应用级 20s `flushIfDue` 循环有脏数据可写；
 * - [save]：切章/onStop 立即 `saveNow`（事务写 `reading_progress` + `chapter_progress` + SP 快速键），
 *   保证返回书架时 `ProgressRepository.load(bookId)` 立刻读到同一 chapter/page/anchor。
 *
 * 字段一一对应（`ReaderRepository.kt` 快照 ↔ `core:model ReadingProgress`），
 * 进度率按章/全书换算，供书架「已读 N%」使用。
 */
class CoreDataReadingProgressRepository(
    private val core: ProgressRepository,
    private val totalChaptersProvider: () -> Int = { 0 }
) : ReadingProgressRepository {

    override suspend fun load(bookId: String): ReadingProgressSnapshot? =
        core.load(bookId)?.toSnapshot()

    override fun record(snapshot: ReadingProgressSnapshot) {
        core.update(snapshot.toReadingProgress(totalChaptersProvider()))
    }

    override suspend fun save(snapshot: ReadingProgressSnapshot) {
        core.saveNow(snapshot.toReadingProgress(totalChaptersProvider()))
    }
}

/** `:core:data` 进度模型 → 阅读器快照（读路径）。 */
fun ReadingProgress.toSnapshot(): ReadingProgressSnapshot = ReadingProgressSnapshot(
    bookId = bookId,
    chapterId = chapterId,
    chapterIndex = chapterIndex,
    pageIndex = pageIndex,
    paragraphIndex = paragraphIndex,
    charOffsetInParagraph = charOffsetInParagraph,
    lineInParagraphOffset = lineInParagraphOffset,
    charOffsetInChapter = charOffsetInChapter,
    layoutFingerprint = layoutFingerprint,
    updatedAtMs = if (msTimestamp > 0) msTimestamp else createTimestampMs,
    // DB 只存进度率，不存章内总页数；读回时按「章内百分比」反推不可行，
    // 所以恢复页数在 reader 里由当前排版重算（PositionRestorer），此处只作占位。
    chapterPageCount = 0
)

/**
 * 阅读器快照 → `:core:data` 进度模型（写路径）。
 *
 * @param totalChapters 全书总章数（0 = 未知 → `totalChapterProgressRate` 记 0，
 *   不猜测，避免书架显示错误百分比）。由 `ReaderActivity` 用当前目录注入。
 */
fun ReadingProgressSnapshot.toReadingProgress(totalChapters: Int): ReadingProgress {
    val chapterRate = if (chapterPageCount > 0) {
        ((pageIndex + 1).toFloat() / chapterPageCount).coerceIn(0f, 1f)
    } else {
        0f
    }
    val totalRate = if (totalChapters > 0) {
        ((chapterIndex + chapterRate) / totalChapters).coerceIn(0f, 1f)
    } else {
        0f
    }
    return ReadingProgress(
        bookId = bookId,
        chapterId = chapterId,
        chapterIndex = chapterIndex,
        pageIndex = pageIndex,
        paragraphIndex = paragraphIndex,
        lineInParagraphOffset = lineInParagraphOffset,
        charOffsetInParagraph = charOffsetInParagraph,
        charOffsetInChapter = charOffsetInChapter,
        // 原版三字段：复刻写入与 paragraph/char 相同值（data-schema.md §2.6）。
        containerIndex = paragraphIndex,
        elementIndex = paragraphIndex,
        elementOffset = charOffsetInParagraph,
        bookPageProgress = chapterRate,
        chapterProgressRate = chapterRate,
        totalChapterProgressRate = totalRate,
        layoutFingerprint = layoutFingerprint,
        bookType = "READ",
        genreType = "NOVEL",
        updateState = 1,
        msTimestamp = updatedAtMs
    )
}
