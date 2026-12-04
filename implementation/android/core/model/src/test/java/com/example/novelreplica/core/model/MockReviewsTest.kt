package com.example.novelreplica.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 详情扉页「热门书评」mock 数据契约（task-23 / VS-P1-01）。
 *
 * 验收点：
 * 1. 默认 3 条，字段齐备（昵称/正文/星级/时长），不会出现空文案；
 * 2. **确定性**：同一 bookId 多次取用结果一致（像素复测可重复）；
 * 3. 不同 bookId 会轮转出不同顺序（避免每本书一字不差）；
 * 4. 文案为项目自写 mock，不含原版 UGC（此断言以"不含已知原版片段"的可维护方式表达：
 *    评论文案不以原版书评的固定词句开头）；
 * 5. 追更人数与星级/时长格式化稳定。
 */
class MockReviewsTest {

    @Test
    fun forBook_returnsThreeCompleteReviews() {
        val reviews = MockReviews.forBook("9000000000000000001")
        assertEquals(MockReviews.DEFAULT_COUNT, 3)
        assertEquals(3, reviews.size)
        reviews.forEach { review ->
            assertTrue("昵称不能为空", review.reviewer.isNotBlank())
            assertTrue("正文不能为空", review.content.isNotBlank())
            assertTrue("正文长度应像长评（>= 30 字）", review.content.length >= 30)
            assertTrue(review.stars in 1..MockReviews.MAX_STARS)
            assertTrue(review.readMinutes > 0)
            assertEquals(1, review.avatarText.length)
        }
    }

    @Test
    fun forBook_isDeterministic() {
        val first = MockReviews.forBook("9000000000000000002")
        val second = MockReviews.forBook("9000000000000000002")
        assertEquals(first, second)
        assertEquals(
            MockReviews.followerCount("9000000000000000002"),
            MockReviews.followerCount("9000000000000000002")
        )
    }

    @Test
    fun forBook_rotatesByBookId() {
        val a = MockReviews.forBook("9000000000000000001").map { it.reviewer }
        val b = MockReviews.forBook("9000000000000000002").map { it.reviewer }
        val c = MockReviews.forBook("9000000000000000003").map { it.reviewer }
        assertNotEquals(a, b)
        assertNotEquals(b, c)
    }

    @Test
    fun forBook_respectsCountBounds() {
        assertEquals(1, MockReviews.forBook("x", count = 0).size)
        assertEquals(MockReviews.DEFAULT_COUNT, MockReviews.forBook("x", count = 99).size)
    }

    @Test
    fun followerLabel_isStableAndNonZero() {
        val label = MockReviews.followersLabel("9000000000000000001")
        assertTrue(label.endsWith("人追更"))
        val count = label.removeSuffix("人追更").toInt()
        assertTrue(count in 180..1379)
        assertEquals(label, MockReviews.followersLabel("9000000000000000001"))
    }

    @Test
    fun starsLabel_alwaysFiveGlyphs() {
        assertEquals("★★★★★", MockReviews.starsLabel(5))
        assertEquals("☆☆☆☆☆", MockReviews.starsLabel(0))
        assertEquals("★★★☆☆", MockReviews.starsLabel(3))
        // 越界回退到边界值，不抛异常
        assertEquals("★★★★★", MockReviews.starsLabel(9))
        assertEquals("☆☆☆☆☆", MockReviews.starsLabel(-1))
    }

    @Test
    fun readDurationLabel_formats() {
        assertEquals("阅读 42 分钟", MockReviews.readDurationLabel(42))
        assertEquals("", MockReviews.readDurationLabel(0))
    }

    @Test
    fun formatWan_matchesDetailFormatterContract() {
        assertEquals("999", MockReviews.formatWan(999))
        assertEquals("1.2万", MockReviews.formatWan(12_000))
        assertEquals("10万", MockReviews.formatWan(100_000))
    }

    @Test
    fun reviewContent_isAuthoredForReplica_notCopied() {
        // 防回归：评论文案由本项目自写，不包含原版书评里常见的具体书评句式/书名。
        val forbidden = listOf("四合院", "傻柱", "山海旧闻", "番茄原创")
        MockReviews.forBook("9000000000000000001").forEach { review ->
            forbidden.forEach { word ->
                assertTrue(
                    "评论文案疑似复刻原版内容：$word",
                    !review.content.contains(word) && !review.reviewer.contains(word)
                )
            }
        }
    }
}
