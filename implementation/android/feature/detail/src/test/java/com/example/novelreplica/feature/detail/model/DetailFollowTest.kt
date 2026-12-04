package com.example.novelreplica.feature.detail.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * task-36 / ACC-011：详情扉页「+ 关注」纯逻辑（文案切换 / 取反 / 提示）。
 *
 * 覆盖缺陷报告的关键断言：点击后**必须有可见变化**（文案从「+ 关注」变成「已关注」），
 * 再次点击回到「+ 关注」。
 */
class DetailFollowTest {

    @Test
    fun label_switchesBetweenFollowAndFollowing() {
        assertEquals("+ 关注", DetailFollow.LABEL_FOLLOW)
        assertEquals("已关注", DetailFollow.LABEL_FOLLOWING)
        assertEquals("+ 关注", DetailFollow.label(following = false))
        assertEquals("已关注", DetailFollow.label(following = true))
        assertNotEquals("两次点击的可见文案必须不同（旧缺陷：点击无变化）", DetailFollow.label(false), DetailFollow.label(true))
    }

    @Test
    fun toggle_flipsBothWays() {
        assertTrue(DetailFollow.toggle(false))
        assertFalse(DetailFollow.toggle(true))
    }

    @Test
    fun toast_distinguishesFollowAndUnfollow() {
        assertTrue("关注提示必须出现" , DetailFollow.toast(true).isNotBlank())
        assertTrue(DetailFollow.toast(false).isNotBlank())
        assertNotEquals(DetailFollow.toast(true), DetailFollow.toast(false))
        assertTrue("提示需说明是本机状态，避免冒充账号关注", DetailFollow.toast(true).contains("本机"))
    }

    @Test
    fun introMoreCopy_declaresScopeDifferenceInsteadOfSilence() {
        assertTrue(DetailIntroSheetCopy.TITLE.isNotBlank())
        assertTrue(DetailIntroSheetCopy.CLOSE.isNotBlank())
        assertTrue(
            "「更多」弹层必须明确说明原版行为与复刻范围差异",
            DetailIntroSheetCopy.FOOTER_NOTE.contains("原版") &&
                DetailIntroSheetCopy.FOOTER_NOTE.contains("未复刻")
        )
    }
}
