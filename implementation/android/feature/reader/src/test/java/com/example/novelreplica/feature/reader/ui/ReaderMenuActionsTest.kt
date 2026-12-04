package com.example.novelreplica.feature.reader.ui

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * ACC-002（P1）证据：阅读器菜单顶栏「返回 / 加入书架 / 更多」三处都**真的挂上了点击回调**。
 *
 * 验收报告旧结论来自 task-23 之前的 APK（点击 y≈95–175px 无任何响应）。
 * 本测试直接构造 [ReaderMenuView] 并 `performClick()` 到三个真实子控件：
 * - 「←」→ `onBackClick`（Activity 侧 task-24 改为先收菜单再 finish，见 `ReaderActivity.backFromReader`）；
 * - 「加入书架」→ `onAddToShelfClick`（Activity 侧走 `AddToShelfAction` 真实写库）；
 * - 「⋮」→ `onMoreClick`（Activity 侧弹真实「更多」菜单）。
 *
 * 另外覆盖「加入书架」按钮的「已在书架」态文案（点击后的可观测状态变化）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReaderMenuActionsTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun topBarBack_addToShelf_more_allInvokeTheirCallbacks() {
        val menu = ReaderMenuView(context)
        var backClicks = 0
        var addClicks = 0
        var moreClicks = 0
        menu.onBackClick = { backClicks++ }
        menu.onAddToShelfClick = { addClicks++ }
        menu.onMoreClick = { moreClicks++ }

        requireView(menu) { it.contentDescription == "返回" }.performClick()
        requireView(menu) { it is TextView && it.text?.toString() == "加入书架" }.performClick()
        requireView(menu) { it.contentDescription == "更多" }.performClick()

        assertEquals("顶栏「←」必须可点", 1, backClicks)
        assertEquals("顶栏「加入书架」必须可点", 1, addClicks)
        assertEquals("顶栏「⋮」必须可点", 1, moreClicks)
    }

    @Test
    fun setOnShelf_togglesButtonLabel() {
        val menu = ReaderMenuView(context)
        assertEquals("加入书架", menu.addToShelfLabel)
        menu.setOnShelf(true)
        assertEquals("已在书架", menu.addToShelfLabel)
        menu.setOnShelf(false)
        assertEquals("加入书架", menu.addToShelfLabel)
    }

    @Test
    fun bottomTabs_catalog_night_settings_areWired() {
        val menu = ReaderMenuView(context)
        var catalog = 0
        var night = 0
        var settings = 0
        menu.onCatalogClick = { catalog++ }
        menu.onToggleNightClick = { night++ }
        menu.onSettingsClick = { settings++ }
        // 底部三格：点击事件挂在「图标+文案」列（父容器）上，文案 TextView 本身不可点，
        // 所以这里点父容器，等价于真实触摸命中的落点。
        performClickOnLabelParent(menu, "目录")
        performClickOnLabelParent(menu, "夜间")
        performClickOnLabelParent(menu, "设置")
        assertEquals(1, catalog)
        assertEquals(1, night)
        assertEquals(1, settings)
    }

    private fun performClickOnLabelParent(root: View, label: String) {
        val text = requireView(root) { it is TextView && it.text?.toString() == label }
        val parent = text.parent as? View ?: throw AssertionError("「$label」缺少可点击父容器")
        parent.performClick()
    }

    private fun requireView(root: View, predicate: (View) -> Boolean): View {
        findView(root, predicate)?.let { return it }
        throw AssertionError("ReaderMenuView 中未找到匹配控件")
    }

    private fun findView(root: View, predicate: (View) -> Boolean): View? {
        if (predicate(root)) return root
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) {
                findView(root.getChildAt(index), predicate)?.let { return it }
            }
        }
        return null
    }
}
