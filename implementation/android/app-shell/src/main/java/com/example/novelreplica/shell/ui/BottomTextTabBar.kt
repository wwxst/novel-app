package com.example.novelreplica.shell.ui

import android.content.Context
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin
import kotlin.math.roundToInt

/**
 * 底部主 Tab 栏（T07 验收 2；`visual-spec.md §5`：**纯文字、无图标、无分割线**）。
 *
 * - 高 44dp；
 * - 选中：16sp Bold、近黑 `text.primary`；未选：16sp Regular、`#999`；
 * - Tab 数量可配（3/4，见 [com.example.novelreplica.shell.nav.ShellTabs]）。
 *
 * 所有数值取自 [Tokens]，禁止硬编码（ARCHITECTURE §8.2 质量门 3）。
 */
class BottomTextTabBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    private val tabViews = mutableListOf<TextView>()

    /** 点击回调（仅在用户点击时触发；程序化 [select] 默认不触发）。 */
    var onTabSelected: ((Int) -> Unit)? = null

    var selectedIndex: Int = 0
        private set

    val tabCount: Int get() = tabViews.size

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        // task-26 / ACC-009：原版底栏 `#FAFAFA`（与页面底 #F6F6F6 区分）；夜间保持深色页面底。
        setBackgroundColor(AppSkin.tabBarBackground())
    }

    /** 重新生成 tab 文本（每项等宽、高 44dp）。 */
    fun setTabs(titles: List<String>, selected: Int = 0) {
        removeAllViews()
        tabViews.clear()
        setBackgroundColor(AppSkin.tabBarBackground())
        val heightPx = dp(Tokens.Dimens.HEIGHT_BOTTOM_TAB)
        titles.forEachIndexed { index, title ->
            val item = TextView(context).apply {
                text = title
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                layoutParams = LayoutParams(0, heightPx, 1f)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, Tokens.TypeSizes.SIZE_16.toFloat())
                setOnClickListener { select(index) }
            }
            addView(item)
            tabViews += item
        }
        updateStyles()
        select(selected.coerceIn(0, (tabViews.size - 1).coerceAtLeast(0)), notify = false)
    }

    /** 程序化选中（Tab 切换不重复触发点击回调）。 */
    fun select(index: Int, notify: Boolean = true) {
        if (tabViews.isEmpty()) return
        selectedIndex = index.coerceIn(0, tabViews.lastIndex)
        updateStyles()
        if (notify) onTabSelected?.invoke(selectedIndex)
    }

    /** 当前 tab 文本（测试/调试用）。 */
    fun titleAt(index: Int): String? = tabViews.getOrNull(index)?.text?.toString()

    private fun updateStyles() {
        tabViews.forEachIndexed { index, item ->
            val selected = index == selectedIndex
            item.typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            item.setTextColor(if (selected) AppSkin.primaryText() else AppSkin.secondaryText())
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()
}
