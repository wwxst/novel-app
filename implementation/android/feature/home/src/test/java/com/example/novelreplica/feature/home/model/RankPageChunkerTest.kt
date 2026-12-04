package com.example.novelreplica.feature.home.model

import com.example.novelreplica.core.model.RankItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 首页 Adapter 数据映射单测：榜单 4+4 分页/分列、卡片投影、封面主色解析。
 */
class RankPageChunkerTest {

    @Test
    fun `eight items become one page with two columns of four`() {
        val items = (1..8).map { rankItem(it) }
        val pages = RankPageChunker.toPages(items)
        assertEquals(1, pages.size)
        assertEquals(4, RankPageChunker.leftColumn(pages[0]).size)
        assertEquals(4, RankPageChunker.rightColumn(pages[0]).size)
        assertEquals(1, RankPageChunker.leftColumn(pages[0]).first().rank)
        assertEquals(5, RankPageChunker.rightColumn(pages[0]).first().rank)
    }

    @Test
    fun `ten items become two pages with remainder in second page`() {
        val pages = RankPageChunker.toPages((1..10).map { rankItem(it) })
        assertEquals(2, pages.size)
        assertEquals(8, pages[0].size)
        assertEquals(2, pages[1].size)
    }

    @Test
    fun `empty items produce no pages`() {
        assertTrue(RankPageChunker.toPages(emptyList()).isEmpty())
    }

    @Test
    fun `page size fallback coerces invalid values`() {
        val pages = RankPageChunker.toPages((1..3).map { rankItem(it) }, pageSize = 0)
        assertEquals(3, pages.size)
    }

    private fun rankItem(rank: Int) = RankItem(rank = rank, bookId = "b$rank", heat = "100万热度", book = null)
}

/** 卡片投影 + 封面主色解析。 */
class HomeCardMapperTest {

    @Test
    fun `feed card maps book fields and adds score unit`() {
        val book = com.example.novelreplica.core.model.BookSummary(
            bookId = "b1",
            name = "山海旧闻",
            author = "林间客",
            abstraction = "旧地图上多出一条不存在的路",
            category = "悬疑·寻宝",
            tags = listOf("悬疑", "寻宝"),
            serialCount = 30,
            isFinish = 1,
            wordNumber = 28415,
            score = "9.6",
            readCount = 1739125,
            coverUrl = "mock://covers/1.webp",
            colorDominate = "#383030",
            lastChapterTitle = "第30章 窄门",
            lastChapterUpdateTime = 0L
        )
        val card = HomeCardMapper.toFeedCard(book, rank = 1, hot = true)
        assertEquals("b1", card.bookId)
        assertEquals("山海旧闻", card.name)
        assertEquals("9.6分", card.scoreText)
        assertEquals("No.1", card.rankLabel)
        assertTrue(card.badgeHot)
        assertEquals("悬疑·寻宝", card.category)
    }

    @Test
    fun `channel card hides hot badge and rank label`() {
        val book = book(score = "")
        val card = HomeCardMapper.toFeedCard(book, rank = null, hot = false)
        assertEquals(false, card.badgeHot)
        assertNull(card.rankLabel)
        assertEquals("", card.scoreText)
    }

    @Test
    fun `cover color parses six and eight digit hex`() {
        assertEquals(0xFF383030.toInt(), HomeCardMapper.parseCoverColor("#383030"))
        assertEquals(0x80383030.toInt(), HomeCardMapper.parseCoverColor("#80383030"))
        assertEquals(0xFFCCCCCC.toInt(), HomeCardMapper.parseCoverColor(null))
        assertEquals(0xFFCCCCCC.toInt(), HomeCardMapper.parseCoverColor("#GGGGGG"))
    }

    @Test
    fun `rank label helper`() {
        assertEquals("No.3", HomeCardMapper.rankLabel(3))
        assertNull(HomeCardMapper.rankLabel(null))
    }

    private fun book(score: String) = com.example.novelreplica.core.model.BookSummary(
        bookId = "b2",
        name = "长夜灯火",
        author = "沈砚",
        abstraction = "一间通宵亮灯的便利店",
        category = "都市",
        tags = listOf("都市"),
        serialCount = 30,
        isFinish = 0,
        wordNumber = 28540,
        score = score,
        readCount = 982310,
        coverUrl = "mock://covers/2.webp",
        colorDominate = "#2E3A46",
        lastChapterTitle = "第30章",
        lastChapterUpdateTime = 0L
    )
}
