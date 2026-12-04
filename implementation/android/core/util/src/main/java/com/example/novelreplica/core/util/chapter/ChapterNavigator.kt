package com.example.novelreplica.core.util.chapter

/** 翻页方向。 */
enum class TurnDirection { PREV, NEXT }

/**
 * 一次翻页请求的结果（章节边界行为对齐 `reader-engine-design.md §3.3`）：
 * - 章内翻页 → [SameChapter]；
 * - 本章末页再往后 → [NextChapter]（从第 1 页开始）；
 * - 本章第 1 页再往前 → [PreviousChapter]（显示上一章最后一页）；
 * - 全书首页/末页 → [Boundary]，提示文案复用原版 "已到第一页"/"已到最后一页"。
 */
sealed interface PageTurnResult {
    data class SameChapter(val pageIndex: Int) : PageTurnResult

    /** 进入下一章，从第 1 页（pageIndex=0）开始。 */
    data class NextChapter(val chapterIndex: Int, val pageIndex: Int = 0) : PageTurnResult

    /**
     * 进入上一章。pageIndex = -1 表示"上一章最后一页"，
     * 由调用方在该章分页完成后取 `pages.lastIndex`（不预分页全书）。
     */
    data class PreviousChapter(val chapterIndex: Int, val pageIndex: Int = -1) : PageTurnResult

    /** 翻页越界提示。 */
    data class Boundary(val message: String) : PageTurnResult
}

/** 章节/页码边界计算（纯逻辑，无 Android 依赖）。 */
object ChapterNavigator {
    const val MESSAGE_FIRST_PAGE: String = "已到第一页"
    const val MESSAGE_LAST_PAGE: String = "已到最后一页"

    /**
     * @param direction 翻页方向。
     * @param currentChapterIndex 当前章下标（0 基）。
     * @param currentPageIndex 当前页下标（0 基）。
     * @param pageCount 当前章总页数。
     * @param totalChapters 全书总章数。
     */
    fun turn(
        direction: TurnDirection,
        currentChapterIndex: Int,
        currentPageIndex: Int,
        pageCount: Int,
        totalChapters: Int
    ): PageTurnResult {
        if (totalChapters <= 0 || currentChapterIndex !in 0 until totalChapters) {
            return PageTurnResult.Boundary(MESSAGE_FIRST_PAGE)
        }
        if (pageCount <= 0 || currentPageIndex !in 0 until pageCount) {
            // 无效分页结果（空章）：按章边界处理，避免越界崩溃
            return if (direction == TurnDirection.NEXT) {
                if (currentChapterIndex + 1 < totalChapters) {
                    PageTurnResult.NextChapter(currentChapterIndex + 1)
                } else {
                    PageTurnResult.Boundary(MESSAGE_LAST_PAGE)
                }
            } else {
                if (currentChapterIndex - 1 >= 0) {
                    PageTurnResult.PreviousChapter(currentChapterIndex - 1)
                } else {
                    PageTurnResult.Boundary(MESSAGE_FIRST_PAGE)
                }
            }
        }
        return when (direction) {
            TurnDirection.NEXT -> when {
                currentPageIndex + 1 < pageCount -> PageTurnResult.SameChapter(currentPageIndex + 1)
                currentChapterIndex + 1 < totalChapters -> PageTurnResult.NextChapter(currentChapterIndex + 1)
                else -> PageTurnResult.Boundary(MESSAGE_LAST_PAGE)
            }

            TurnDirection.PREV -> when {
                currentPageIndex - 1 >= 0 -> PageTurnResult.SameChapter(currentPageIndex - 1)
                currentChapterIndex - 1 >= 0 -> PageTurnResult.PreviousChapter(currentChapterIndex - 1)
                else -> PageTurnResult.Boundary(MESSAGE_FIRST_PAGE)
            }
        }
    }
}
