package com.example.novelreplica.feature.shelf

import com.example.novelreplica.core.model.BookSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

/**
 * task-43 / P24（P23-N-05）：书架空态「为你推荐」最小实现的纯逻辑回归。
 *
 * 证据（原版 014 帧）：标题「为你推荐」12sp 灰、两侧 49×3px 短线；双列书卡首行 498×697px
 * （高宽比 1.40）、页边 32px、列间距 21px；卡内 `#F7F7F7` 信息区 + 「爆款」角标 +
 * 「9.6分」白字 + 「巅峰榜No.5」双色角标。
 *
 * 口径：推荐书单来自**本机 mock 书库**；榜单名次首位（5/2）有原版像素证据，其余为推断。
 */
class ShelfRecommendTest {

    private val density = 2.625f

    private fun book(
        id: String,
        name: String,
        abstraction: String = "简介",
        score: String = "9.6",
        color: String = "#383030"
    ) = BookSummary(
        bookId = id,
        name = name,
        author = "作者",
        abstraction = abstraction,
        category = "悬疑·寻宝",
        serialCount = 30,
        isFinish = 1,
        wordNumber = 28431L,
        score = score,
        readCount = 1739125L,
        coverUrl = "mock://covers/1.webp",
        colorDominate = color,
        lastChapterTitle = "",
        lastChapterUpdateTime = 0L
    )

    @Test
    fun `cards map local mock books without inventing content`() {
        val books = (1..12).map { book("b$it", "书名$it", "简介$it", "9.$it") }
        val cards = ShelfRecommendPolicy.cards(books)
        assertEquals("最小实现 6 本 = 3 行双列", ShelfRecommendSpec.MAX_CARDS, cards.size)
        assertEquals(6, cards.size)
        cards.forEachIndexed { index, card ->
            val source = books[index]
            assertEquals(source.bookId, card.bookId)
            assertEquals("书名必须来自 mock 书，不编造", source.name, card.name)
            assertEquals("简介必须来自 mock 书", source.abstraction, card.description)
            assertEquals("${source.score}分", card.scoreText)
            assertEquals(source.colorDominate, card.coverHex)
            assertTrue("原版 014 两张可见卡均有「爆款」角标", card.showHotBadge)
        }
    }

    @Test
    fun `empty repository yields no cards instead of fake entries`() {
        assertTrue(ShelfRecommendPolicy.cards(emptyList()).isEmpty())
        assertTrue(ShelfRecommendPolicy.cards(listOf(book("b1", "书")), limit = 0).isEmpty())
    }

    @Test
    fun `score text keeps original format and stays empty when unknown`() {
        assertEquals("9.6分", ShelfRecommendPolicy.scoreText("9.6"))
        assertEquals("10分", ShelfRecommendPolicy.scoreText(" 10 "))
        assertEquals("空评分不得编造", "", ShelfRecommendPolicy.scoreText(""))
    }

    @Test
    fun `rank labels start with the two原版 evidence ranks and never repeat on one screen`() {
        // 原版 014 可见两卡：巅峰榜No.5 / 巅峰榜No.2（像素证据）。
        assertEquals("巅峰榜No.5", ShelfRecommendPolicy.rankLabel(0))
        assertEquals("巅峰榜No.2", ShelfRecommendPolicy.rankLabel(1))
        val labels = (0 until ShelfRecommendSpec.MAX_CARDS).map { ShelfRecommendPolicy.rankLabel(it) }
        assertEquals("同屏名次不得重复（推断项也不造重复）", labels.size, labels.toSet().size)
        assertTrue(labels.all { it.startsWith(ShelfRecommendSpec.RANK_PREFIX + "No.") })
    }

    @Test
    fun `geometry matches original 014 frame`() {
        assertEquals("标题文案（原版 014 帧）", "为你推荐", ShelfRecommendSpec.TITLE)
        assertEquals("标题 12sp（ink 高 31px）", 12, ShelfRecommendSpec.TITLE_SP)
        assertEquals("两侧短线 49px ≈ 19dp", 19, ShelfRecommendSpec.RULE_WIDTH_DP)
        assertEquals("短线高 3px → 1dp", 1, ShelfRecommendSpec.RULE_HEIGHT_DP)
        assertEquals("线-文间距 24px ≈ 9dp", 9, ShelfRecommendSpec.RULE_GAP_DP)
        assertEquals("页边 32px ≈ 12dp", 12, ShelfRecommendSpec.PAGE_H_DP)
        assertEquals("列间距 21px ≈ 8dp", 8, ShelfRecommendSpec.COLUMN_GAP_DP)
        assertEquals("封面高宽比 1.40（498×697px）", 1.40f, ShelfRecommendSpec.COVER_RATIO, 0.001f)
        assertEquals("信息区底色 #F7F7F7（原版 y1855–2127）", 0xFFF7F7F7.toInt(), ShelfRecommendSpec.CARD_INFO_BG_LIGHT)
        // 双列宽复算：(1080 − 12dp×2 − 8dp) / 2 = 498px（原版 32–529）。
        val page = (ShelfRecommendSpec.PAGE_H_DP * density).roundToInt()
        val gap = (ShelfRecommendSpec.COLUMN_GAP_DP * density).roundToInt()
        assertEquals(32, page)
        assertEquals(21, gap)
        assertEquals(498, ((1080 - page * 2 - gap) / 2.0).roundToInt())
        assertEquals("封面高 = 498 × 1.40 = 697px（原版 1158–1855）", 697, (498 * 1.4f).roundToInt())
        // 空态按钮底 827 → 标题行顶 ≈1037（80dp）；原版标题 ink 1048。
        assertEquals(80, ShelfRecommendSpec.SECTION_TOP_GAP_DP)
        assertFalse("推荐区块只在书架空态显示（由 Fragment 控制）", ShelfRecommendSpec.TITLE.isEmpty())
    }
}
