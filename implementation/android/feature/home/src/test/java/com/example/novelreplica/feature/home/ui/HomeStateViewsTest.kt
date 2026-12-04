package com.example.novelreplica.feature.home.ui

import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * task-36 / ACC-010 回归：首页错误/空态文案必须**整宽显示、不被裁断**。
 *
 * 缺陷现场：`276-acceptance-mock-error-home` 中「网络出错，请点击重试」只剩「网络出」。
 * 修复口径（[HomeStateViews]）：状态视图左右各留 32dp 安全边距；文案 TextView 宽度
 * `MATCH_PARENT`、`maxLines=3`、`ellipsize=END` —— 即使 1.3x 全局字号或更长的降级文案
 * 也只会换行/末尾省略，不会从中间被截掉。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HomeStateViewsTest {

    private val context get() = RuntimeEnvironment.getApplication()

    private fun layoutAt(view: View, width: Int = 1080, height: Int = 2400) {
        view.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, width, height)
    }

    private fun textViews(root: View): List<TextView> {
        val result = ArrayList<TextView>()
        fun visit(view: View) {
            if (view is TextView) result += view
            if (view is ViewGroup) {
                for (index in 0 until view.childCount) visit(view.getChildAt(index))
            }
        }
        visit(root)
        return result
    }

    @Test
    fun errorMessage_isFullWidth_andKeepsWholeText() {
        var clicks = 0
        val view = HomeStateViews.error(context, "网络出错，请点击重试") { clicks++ }
        layoutAt(view)

        val message = textViews(view).first { it.text.toString() == "网络出错，请点击重试" }
        assertEquals(
            "错误文案必须整宽（旧实现 wrap_content 在设备上被裁成「网络出」）",
            ViewGroup.LayoutParams.MATCH_PARENT,
            message.layoutParams.width
        )
        assertTrue("错误文案至少允许 3 行", message.maxLines >= 3)
        assertTrue("文案容器必须有真实可用宽度", message.width > 0)
        assertTrue(
            "整宽文案（1080px 屏、左右各 32dp@1x）应 ≥ 900px，才可能容纳 10 个字",
            message.width >= 900
        )

        val retry = textViews(view).first { it.text.toString() == "重试" }
        retry.performClick()
        assertEquals("重试按钮必须真实可点（ACC-010 假按钮回归）", 1, clicks)
    }

    @Test
    fun blankErrorMessage_fallsBackToNetworkCopy() {
        val view = HomeStateViews.error(context, "   ") {}
        layoutAt(view)
        val labels = textViews(view).map { it.text.toString() }
        assertTrue("空白文案必须回退为网络出错文案", labels.contains("网络出错，请点击重试"))
    }

    @Test
    fun emptyState_hasFullWidthMessage_andReloadAction() {
        var clicks = 0
        val view = HomeStateViews.empty(context) { clicks++ }
        layoutAt(view)

        val message = textViews(view).first { it.text.toString() == "暂无推荐内容" }
        assertEquals(ViewGroup.LayoutParams.MATCH_PARENT, message.layoutParams.width)

        val reload = textViews(view).first { it.text.toString() == "重新加载" }
        reload.performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun longMessage_wrapsInsteadOfBeingMiddleTruncated() {
        val longCopy = "网络出错，请点击重试；当前为本地 mock 数据源，可稍后再试"
        val view = HomeStateViews.error(context, longCopy) {}
        layoutAt(view)

        val message = textViews(view).first { it.text.toString() == longCopy }
        assertEquals("长文案不得被改写", longCopy, message.text.toString())
        assertEquals(ViewGroup.LayoutParams.MATCH_PARENT, message.layoutParams.width)
        assertTrue("长文案必须允许换行而不是从中间截断", message.maxLines >= 2)
    }
}
