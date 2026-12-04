package com.example.novelreplica.feature.detail.model

import com.example.novelreplica.core.model.MockReviews
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P12 / task-31：详情扉页「热门书评」版式规格回归（纯 JVM）。
 *
 * 证据：原版 028 实测评论行是**纸面平铺**（无暖白圆角卡片）、20dp 头像、14sp 两行正文、
 * 深灰星标 `#544E3E` + 灰时长；header 有暖白橙字胶囊 + 蓝色「更多书评」。
 * 复刻旧实现用暖白卡片包裹 → 评论区 changed_gt8 62.67%，去卡片后预计收敛约 17pp。
 */
class DetailReviewLayoutTest {

    @Test
    fun reviewRows_areFlatOnPaper_notCards() {
        assertFalse("原版 028 评论行无卡片底色", DetailReviewLayout.usesCardBackground())
        assertEquals("头像 20dp", 20, DetailReviewLayout.AVATAR_SIZE_DP)
        assertEquals("头像与正文间距 8dp", 8, DetailReviewLayout.AVATAR_GAP_DP)
        assertEquals("正文 14sp", 14f, DetailReviewLayout.CONTENT_SP, 0.01f)
        assertEquals("正文行距 1.55", 1.55f, DetailReviewLayout.CONTENT_LINE_SPACING, 0.001f)
        assertTrue("行间距 14dp（无卡片靠留白分隔）", DetailReviewLayout.ROW_GAP_DP >= 12)
    }

    @Test
    fun metaColors_matchOriginal028() {
        assertEquals("星标深灰 #544E3E（原版非金色）", 0xFF544E3E.toInt(), DetailReviewLayout.STAR_COLOR)
        assertEquals("时长灰 #938E7C", 0xFF938E7C.toInt(), DetailReviewLayout.META_COLOR)
        assertEquals("header 胶囊暖白", 0xFFFAF2DE.toInt(), DetailReviewLayout.HEADER_PILL_BG)
        assertEquals("header 胶囊橙字", 0xFFFA6725.toInt(), DetailReviewLayout.HEADER_PILL_TEXT)
        assertEquals("更多书评蓝色链接", 0xFF1367C8.toInt(), DetailReviewLayout.MORE_LINK_COLOR)
        assertEquals("更多书评", DetailReviewLayout.MORE_LINK_LABEL)
    }

    @Test
    fun headerPill_usesMockFollowerLabel() {
        val label = MockReviews.followersLabel("9000000000000000001")
        assertTrue("追更人数文案来自确定性 mock", label.endsWith("人追更"))
        assertEquals(label, DetailReviewLayout.headerPillLabel(label))
        assertEquals(3, MockReviews.DEFAULT_COUNT)
    }

    @Test
    fun metaSpAndGap_alignWithOriginalRate() {
        assertEquals(12f, DetailReviewLayout.META_SP, 0.01f)
        assertEquals(4, DetailReviewLayout.META_GAP_DP)
    }
}
