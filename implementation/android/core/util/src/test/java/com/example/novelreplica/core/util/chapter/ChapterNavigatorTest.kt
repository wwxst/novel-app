package com.example.novelreplica.core.util.chapter

import org.junit.Assert.assertEquals
import org.junit.Test

/** T02 验收：章节边界与翻页边界行为（对齐 reader-engine-design.md §3.3）。 */
class ChapterNavigatorTest {

    @Test
    fun withinChapter_movesPageOnly() {
        assertEquals(PageTurnResult.SameChapter(3), ChapterNavigator.turn(TurnDirection.NEXT, 0, 2, 5, 3))
        assertEquals(PageTurnResult.SameChapter(1), ChapterNavigator.turn(TurnDirection.PREV, 0, 2, 5, 3))
    }

    @Test
    fun lastPageNext_entersNextChapterFromFirstPage() {
        assertEquals(PageTurnResult.NextChapter(1, 0), ChapterNavigator.turn(TurnDirection.NEXT, 0, 4, 5, 3))
    }

    @Test
    fun firstPagePrev_entersPreviousChapterLastPage() {
        assertEquals(PageTurnResult.PreviousChapter(0, -1), ChapterNavigator.turn(TurnDirection.PREV, 1, 0, 5, 3))
    }

    @Test
    fun bookBoundaries_returnBoundaryMessages() {
        assertEquals(
            PageTurnResult.Boundary(ChapterNavigator.MESSAGE_FIRST_PAGE),
            ChapterNavigator.turn(TurnDirection.PREV, 0, 0, 5, 3)
        )
        assertEquals(
            PageTurnResult.Boundary(ChapterNavigator.MESSAGE_LAST_PAGE),
            ChapterNavigator.turn(TurnDirection.NEXT, 2, 4, 5, 3)
        )
    }

    @Test
    fun emptyChapter_skipsToNeighbourChapter() {
        // pageCount=0（空章/分页失败）：NEXT 进入下一章
        assertEquals(PageTurnResult.NextChapter(1, 0), ChapterNavigator.turn(TurnDirection.NEXT, 0, 0, 0, 2))
        // 空书的无效状态不崩溃
        assertEquals(
            PageTurnResult.Boundary(ChapterNavigator.MESSAGE_FIRST_PAGE),
            ChapterNavigator.turn(TurnDirection.NEXT, 0, 0, 5, 0)
        )
    }
}
