package com.example.novelreplica.feature.reader.progress

import com.example.novelreplica.core.util.progress.ProgressAnchor
import com.example.novelreplica.feature.reader.data.ReadingProgressSnapshot
import com.example.novelreplica.feature.reader.engine.PaginatedChapter

/**
 * 页 ↔ 进度快照（T16）。
 *
 * 写：用当前页首行反推段落锚点（`PositionRestorer.anchorOf`）。
 * 读：把快照还原成 `ProgressAnchor`，由 `PositionRestorer` 在**当前排版**下重算页码 ——
 * 字号/行距/边距变化后旧 `pageIndex` 失效，但段落字符锚点仍然成立
 * （`reader-engine-design.md §4`）。
 */
object ReaderProgressMapper {

    /** 当前页 → 可直接持久化的快照；无分页结果时返回 null。 */
    fun snapshotOf(
        paged: PaginatedChapter,
        pageIndex: Int,
        bookId: String,
        updatedAtMs: Long
    ): ReadingProgressSnapshot? {
        val anchor = paged.anchorOf(pageIndex) ?: return null
        return ReadingProgressSnapshot(
            bookId = bookId,
            chapterId = paged.chapter.chapterId,
            chapterIndex = paged.chapter.chapterIndex,
            pageIndex = pageIndex,
            paragraphIndex = anchor.paragraphIndex,
            charOffsetInParagraph = anchor.charOffsetInParagraph,
            lineInParagraphOffset = anchor.lineInParagraphOffset,
            charOffsetInChapter = anchor.charOffsetInChapter,
            layoutFingerprint = anchor.layoutFingerprint,
            updatedAtMs = updatedAtMs,
            // 跨模块进度桥接（`:core:data ReadingProgress`）换算章/全书百分比需要。
            chapterPageCount = paged.pageCount
        )
    }

    fun toAnchor(snapshot: ReadingProgressSnapshot): ProgressAnchor = ProgressAnchor(
        chapterId = snapshot.chapterId,
        paragraphIndex = snapshot.paragraphIndex,
        charOffsetInParagraph = snapshot.charOffsetInParagraph,
        lineInParagraphOffset = snapshot.lineInParagraphOffset,
        charOffsetInChapter = snapshot.charOffsetInChapter,
        pageIndex = snapshot.pageIndex,
        layoutFingerprint = snapshot.layoutFingerprint
    )

    /**
     * 快照 → 当前排版下的页号（越界/内容变更时回退章首，不抛异常）。
     *
     * @return 页号（0 基），空章返回 0。
     */
    fun restorePage(paged: PaginatedChapter, snapshot: ReadingProgressSnapshot): Int {
        if (paged.pages.isEmpty()) return 0
        val restored = paged.positionRestorer().restore(toAnchor(snapshot), paged.fingerprint)
        return restored.pageIndex.coerceIn(0, paged.pages.lastIndex)
    }
}

/**
 * 翻页/切章进度保存的防抖聚合器（纯逻辑，可注入时钟做单测）。
 *
 * 行为对齐 task-14 验收「翻页防抖保存 + 退出保存」：
 * - 每次翻页 `record()` 只覆盖内存中的待保存快照，不立刻落库；
 * - 距最后一次变更超过 `debounceMs` 才可被 `pendingIfDue()` 取走保存；
 * - `onStop`/切章调用 `takePending()` 强制立即保存（保证退出不丢）。
 */
class ProgressAutoSaver(
    private val debounceMs: Long = DEFAULT_DEBOUNCE_MS,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private var pending: ReadingProgressSnapshot? = null
    private var lastChangedAtMs: Long = 0L

    /** 记录一次变更（翻页/切章）。 */
    fun record(snapshot: ReadingProgressSnapshot) {
        pending = snapshot
        lastChangedAtMs = clockMs()
    }

    /** 达到防抖窗口时返回待保存快照并清除；否则返回 null。 */
    fun pendingIfDue(): ReadingProgressSnapshot? {
        val candidate = pending ?: return null
        if (clockMs() - lastChangedAtMs < debounceMs) return null
        pending = null
        return candidate
    }

    /** 无条件取出待保存快照（退出/切章 flush 用）。 */
    fun takePending(): ReadingProgressSnapshot? {
        val candidate = pending ?: return null
        pending = null
        return candidate
    }

    val hasPending: Boolean get() = pending != null

    /** 当前待保存快照（只读调试/断言用）。 */
    val pendingSnapshot: ReadingProgressSnapshot? get() = pending

    companion object {
        /** 设计选择：翻页停止 800ms 后落库（原版约 21s 聚合写权威库，复刻缩短到可测窗口）。 */
        const val DEFAULT_DEBOUNCE_MS: Long = 800L
    }
}
