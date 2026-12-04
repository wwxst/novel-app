package com.example.novelreplica.feature.reader.data

import com.example.novelreplica.core.model.BookDetail
import com.example.novelreplica.core.model.Catalog
import com.example.novelreplica.core.model.ChapterContent

/**
 * 阅读器数据入口（章节/目录/书籍详情）。
 *
 * 运行时默认实现是 [MockApiReaderRepository]（只读 `assets/mock/`，不发真实网络请求）。
 * 待 `:core:data` 的 Repository 稳定后，把本接口实现改为委托它即可，UI 无需改动。
 * **TODO(T06/主控)**：`BookRepository` / `ChapterRepository` 就绪后替换 [MockApiReaderRepository]。
 */
interface ReaderRepository {
    suspend fun getBookDetail(bookId: String): BookDetail

    suspend fun getCatalog(bookId: String): Catalog

    suspend fun getChapter(bookId: String, chapterId: String): ChapterContent
}

/**
 * 阅读进度快照。字段对齐 `data-schema.md §3.4` / `reader-mechanics.md §4.1`：
 * 恢复位置以**段落锚点**为主（`paragraphIndex` + `charOffsetInParagraph`），
 * `pageIndex` 只在 `layoutFingerprint` 相同时用于快路径。
 */
data class ReadingProgressSnapshot(
    val bookId: String,
    val chapterId: String,
    /** 章下标（0 基）。 */
    val chapterIndex: Int,
    /** 页号（0 基，章内）。 */
    val pageIndex: Int,
    /** 段（块）下标，0 基。 */
    val paragraphIndex: Int,
    /** 段内字符偏移（主锚点）。 */
    val charOffsetInParagraph: Int,
    /** 段内行偏移（兜底）。 */
    val lineInParagraphOffset: Int = 0,
    /** 章内字符偏移（跨段落兜底）。 */
    val charOffsetInChapter: Int = 0,
    /** 排版参数指纹（见 `core:util LayoutFingerprint`）。 */
    val layoutFingerprint: String = "",
    /** 更新时间（毫秒），用于与 `:core:data` 的 `ms_timestamp` 对齐。 */
    val updatedAtMs: Long = 0L,
    /**
     * 当前章总页数（0 = 未知）。
     *
     * Q2 P0-01：映射到 `:core:data ReadingProgress.chapterProgressRate` /
     * `totalChapterProgressRate` 时需要它；跨模块进度桥接测试据此断言同一 page。
     */
    val chapterPageCount: Int = 0
) {
    /** 章内已读百分比（0..100），目录"读到 X%"与底栏百分比口径用。 */
    fun chapterPercent(chapterPageCount: Int): Int {
        if (chapterPageCount <= 0) return 0
        val percent = ((pageIndex + 1) * 100) / chapterPageCount
        return percent.coerceIn(0, 100)
    }
}

/**
 * 进度仓库。
 *
 * **唯一真相源（Q2 P0-01 修复）**：运行时实现为
 * [CoreDataReadingProgressRepository]（委托 `:core:data ProgressRepository` → Room），
 * 因此阅读器写入的进度与书架/首页读取的是**同一份数据**；
 * [PrefsReadingProgressRepository] 仅在 `ShellServices` 未装配（预览/孤立单测）时兜底。
 */
interface ReadingProgressRepository {
    suspend fun load(bookId: String): ReadingProgressSnapshot?

    /** 翻页：只更新内存聚合器（供 `:core:data` 的 20s `flushIfDue` 循环落库）。 */
    fun record(snapshot: ReadingProgressSnapshot) {
        // 默认 no-op：Prefs 兜底实现没有内存聚合层。
    }

    /** 立即保存（切章 / onStop / 退出）：必须能被子书架读到。 */
    suspend fun save(snapshot: ReadingProgressSnapshot)
}
