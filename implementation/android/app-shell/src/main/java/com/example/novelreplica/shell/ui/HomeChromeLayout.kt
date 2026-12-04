package com.example.novelreplica.shell.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin
import kotlin.math.roundToInt

/**
 * 首页容器（T07 验收 2 + task-23 外壳修复，`visual-spec.md §6`）。
 *
 * 三段式 + 吸顶：
 * ```
 * 状态栏区（spacer；宿主已消费 inset 时可关闭）
 * 搜索行 38dp（搜索胶囊 + 右侧「分类」白胶囊：宫格图标 + N分类）
 * 频道行 38dp（8 个文案，横向可滑；选中 18sp Bold / 未选 16sp #999）
 * 内容区（FrameLayout，由 feature 填充；本容器 header 固定即"吸顶"）
 * ```
 *
 * task-23 修复（VS-P2-01 / VS-P2-02 / VS-P3-01 / VS-P3-02 / VS-P3-03）：
 * - 顶部（状态栏 + 搜索行 + 频道行）改为原版实测的**浅绿白渐变**：`#EDF6EB` → `#F4F6F1`
 *   （原版 010：(540,50)=#EDF6EB、(540,220)=#F0F5EE、(540,280)=#F4F6F1）；复刻此前是
 *   `#F6F6F6`；
 * - 搜索行高 38dp（原版搜索胶囊 y63–163 = 100px），复刻此前 48dp 导致整段下移 12–15px；
 * - 「分类」入口补回**白胶囊 64×38dp + 宫格图标 + 计数**（原版 [880,63]–[1047,161]）；
 * - 搜索胶囊与分类胶囊之间留 10dp（原版间距 26px，否则搜索胶囊被拉宽 26px）。
 */
class HomeChromeLayout(
    context: Context,
    /** 宿主已消费状态栏 inset 时传 false，避免 24dp 双计。 */
    includeStatusBarSpacer: Boolean = true
) : LinearLayout(context) {

    /** 搜索行点击。 */
    var onSearchClick: (() -> Unit)? = null

    /** 右上「分类」点击。 */
    var onCategoryClick: (() -> Unit)? = null

    /** 频道点击（下标）。 */
    var onChannelSelected: ((Int) -> Unit)? = null

    /** 内容区（feature 首页把列表加到这里）。 */
    val contentContainer: FrameLayout = FrameLayout(context)

    /** 顶部渐变当前起止色（验收/Robolectric 断言用；task-24 / ACC-005 夜间断言）。 */
    private var appliedTopColors: IntArray = intArrayOf(
        AppSkin.homeTopColor(top = true),
        AppSkin.homeTopColor(top = false)
    )

    /** 顶部渐变容器（状态栏 spacer + 搜索行 + 频道行）。 */
    private val header: LinearLayout = LinearLayout(context).apply {
        orientation = VERTICAL
        background = topGradient()
    }

    private val channelBar: LinearLayout = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    private val channelViews = mutableListOf<TextView>()

    /** 「分类」入口（白胶囊 + 宫格图标 + 计数文本）。 */
    private val categoryEntry = CategoryEntryView(context).apply {
        setOnClickListener { onCategoryClick?.invoke() }
    }

    var selectedChannelIndex: Int = 0
        private set

    init {
        orientation = VERTICAL
        setBackgroundColor(AppSkin.pageBackground())

        if (includeStatusBarSpacer) {
            header.addView(View(context).apply {
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(STATUS_BAR_HEIGHT_DP))
            })
        }
        header.addView(buildSearchRow())
        header.addView(buildChannelRow())
        addView(header, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(
            contentContainer,
            LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        )
        setChannels(DEFAULT_CHANNELS)
    }

    /** 顶部渐变：日间 `#EDF6EB → #F4F6F1`（原版 010 实测）/ 夜间深色板（task-24 / ACC-005）。 */
    private fun topGradient(): GradientDrawable {
        appliedTopColors = intArrayOf(
            AppSkin.homeTopColor(top = true),
            AppSkin.homeTopColor(top = false)
        )
        return GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            appliedTopColors
        )
    }

    private fun buildSearchRow(): View {
        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(SEARCH_ROW_HEIGHT_DP))
            setPadding(dp(Tokens.Dimens.SPACE_PAGE_H), 0, dp(Tokens.Dimens.SPACE_PAGE_H), 0)
        }
        val searchPill = TextView(context).apply {
            text = SEARCH_HINT
            gravity = Gravity.CENTER_VERTICAL
            setTextSize(TypedValue.COMPLEX_UNIT_SP, Tokens.TypeSizes.SIZE_14.toFloat())
            setTextColor(AppSkin.secondaryText())
            setPadding(dp(Tokens.Dimens.SPACE_16), 0, dp(Tokens.Dimens.SPACE_16), 0)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(19).toFloat()
                setColor(AppSkin.cardBackground())
            }
            isClickable = true
            setOnClickListener { onSearchClick?.invoke() }
            layoutParams = LayoutParams(0, dp(SEARCH_PILL_HEIGHT_DP), 1f)
        }
        row.addView(searchPill)
        // task-43 / P24（P23-N-03）：分类胶囊改 WRAP_CONTENT + 最小宽 64dp——
        // 1.0x 下内容（18dp 宫格 + 4dp 间距 + 「22分类」12sp≈98px）仍小于 168px，几何不变；
        // 1.30x 下标签变宽（≈127px）时胶囊按内容自适应加宽，不再把「22分类」压成两行。
        categoryEntry.layoutParams = LayoutParams(
            LayoutParams.WRAP_CONTENT,
            dp(SEARCH_PILL_HEIGHT_DP)
        ).apply {
            marginStart = dp(CATEGORY_GAP_DP)
        }
        // 注意：minimumWidth 必须设在分类胶囊自身（View）上；写在 LayoutParams.apply 里会被
        // Kotlin 解析到外层 HomeChromeLayout 的 minimumWidth（编译通过但语义错误）。
        categoryEntry.minimumWidth = dp(CATEGORY_ENTRY_WIDTH_DP)
        row.addView(categoryEntry)
        return row
    }

    private fun buildChannelRow(): View {
        val scroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(CHANNEL_ROW_HEIGHT_DP))
            setPadding(dp(Tokens.Dimens.SPACE_PAGE_H), 0, dp(Tokens.Dimens.SPACE_PAGE_H), 0)
        }
        scroll.addView(
            channelBar,
            FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT)
        )
        return scroll
    }

    /** 设置频道文案与选中项。 */
    fun setChannels(titles: List<String>, selectedIndex: Int = 0) {
        channelBar.removeAllViews()
        channelViews.clear()
        val barHeight = dp(CHANNEL_ROW_HEIGHT_DP)
        titles.forEachIndexed { index, title ->
            val item = TextView(context).apply {
                text = title
                gravity = Gravity.CENTER
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, barHeight).apply {
                    marginEnd = dp(Tokens.Dimens.SPACE_16)
                }
                isClickable = true
                setOnClickListener { selectChannel(index, notify = true) }
            }
            channelBar.addView(item)
            channelViews += item
        }
        selectChannel(selectedIndex.coerceIn(0, (titles.size - 1).coerceAtLeast(0)), notify = false)
    }

    /** 「分类」入口计数（由 feature:home 用本地 mock 分类树算出；默认 0 表示未提供）。 */
    fun setCategoryCount(count: Int) {
        categoryEntry.setCount(count)
    }

    /** 当前分类入口计数（验收断言用）。 */
    val categoryCount: Int get() = categoryEntry.count

    /** 顶部渐变是否已应用（验收断言用）。 */
    val topBackgroundKind: String
        get() = if (header.background is GradientDrawable) "gradient" else "none"

    /** 顶部渐变起止色（验收/Robolectric 断言用；task-24 / ACC-005 夜间断言）。 */
    val topGradientColors: IntArray
        get() = appliedTopColors.copyOf()

    private fun selectChannel(index: Int, notify: Boolean) {
        if (channelViews.isEmpty()) return
        selectedChannelIndex = index.coerceIn(0, channelViews.lastIndex)
        channelViews.forEachIndexed { i, item ->
            val selected = i == selectedChannelIndex
            item.typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            item.setTextColor(if (selected) AppSkin.primaryText() else AppSkin.secondaryText())
            item.setTextSize(
                TypedValue.COMPLEX_UNIT_SP,
                (if (selected) Tokens.TypeSizes.SIZE_18 else Tokens.TypeSizes.SIZE_16).toFloat()
            )
        }
        if (notify) onChannelSelected?.invoke(selectedChannelIndex)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    /**
     * 「分类」白胶囊（原版 168×99px ≈ 64×38dp）：宫格图标 + 「N分类」。
     *
     * 复刻此前只有文字"分类"，丢了白胶囊、宫格图标与计数（VS-P2-02）。
     */
    private class CategoryEntryView(context: Context) : LinearLayout(context) {

        var count: Int = 0
            private set

        private val gridView = GridIconView(context)
        private val label: TextView = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, Tokens.TypeSizes.SIZE_12.toFloat())
            setTextColor(AppSkin.primaryText())
            includeFontPadding = false
            // task-43 / P24（P23-N-03）：1.30x 字号下「22分类」不得换行——
            // 胶囊由父行 WRAP_CONTENT + 最小宽 64dp 自适应加宽（见 buildSearchRow）。
            isSingleLine = true
            maxLines = 1
        }

        init {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp19()
                setColor(AppSkin.cardBackground())
            }
            isClickable = true
            contentDescription = "分类"
            addView(gridView, LayoutParams(dp(CATEGORY_ICON_DP), dp(CATEGORY_ICON_DP)))
            addView(label, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                marginStart = dp(CATEGORY_LABEL_GAP_DP)
            })
            setCount(0)
        }

        fun setCount(value: Int) {
            count = value.coerceAtLeast(0)
            label.text = if (count > 0) "${count}分类" else "分类"
        }

        private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

        private fun dp19(): Float = 19f * resources.displayMetrics.density
    }

    /** 宫格图标（2×2 圆角方块，自绘；对应原版首页「分类」宫格图标）。 */
    private class GridIconView(context: Context) : View(context) {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AppSkin.primaryText()
            style = Paint.Style.STROKE
        }
        private val rect = RectF()

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (width <= 0 || height <= 0) return
            paint.strokeWidth = width * 0.09f
            val gap = width * 0.12f
            val cell = (width - gap) / 2f
            val radius = width * 0.12f
            for (row in 0..1) {
                for (col in 0..1) {
                    val left = col * (cell + gap)
                    val top = row * (cell + gap)
                    rect.set(left, top, left + cell, top + cell)
                    canvas.drawRoundRect(rect, radius, radius, paint)
                }
            }
        }
    }

    companion object {
        /** 状态栏 24dp（`visual-spec.md §6`）。 */
        const val STATUS_BAR_HEIGHT_DP: Int = 24

        /** 搜索行高 38dp（原版 010 实测搜索胶囊 y63–163 = 100px）。 */
        const val SEARCH_ROW_HEIGHT_DP: Int = 38

        /**
         * 频道行高 42dp（task-34 / P15）。
         *
         * 原版 010 UI 树：`app_bar=[0,63][1080,273]`（210px=80dp）、
         * `tool_bar=[0,163][1080,273]`（110px=41.9dp）、频道文字 ink y198–242。
         * 复刻此前频道行 38dp（100px）→ 顶部两行合计 200px，内容区比原版高 10px、
         * 频道 ink 比原版高 5.5px（192–237 vs 198–242）。改 42dp 后：搜索行 100 +
         * 频道行 110 = 210px，ink 198–243、内容区顶 273，与原版逐行对齐。
         */
        const val CHANNEL_ROW_HEIGHT_DP: Int = 42

        /** 搜索胶囊高 38dp（实测 313.1×38.1dp）。 */
        const val SEARCH_PILL_HEIGHT_DP: Int = 38

        /** 「分类」入口宽 64dp（实测 168×99px）。 */
        const val CATEGORY_ENTRY_WIDTH_DP: Int = 64

        /** 分类胶囊内宫格图标 18dp（原版宫格 icon ≈47px）。 */
        const val CATEGORY_ICON_DP: Int = 18

        /** 分类胶囊内宫格图标与计数文案间距 4dp。 */
        const val CATEGORY_LABEL_GAP_DP: Int = 4

        /**
         * 分类胶囊宽度策略（task-43 / P24，P23-N-03 纯函数便于单测）。
         *
         * 胶囊布局为 `WRAP_CONTENT` + `minimumWidth = 64dp`：宽度取「内容宽」与「64dp」的较大者。
         * - 1.0x：「22分类」12sp 实测 ≈98px，内容 47+10+98=155px < 168px → 保持原版 64dp 几何；
         * - 1.30x：标签 ≈127px，内容 ≈184px > 168px → 胶囊自适应加宽，不把「22分类」压成两行。
         *
         * @param density 屏幕密度（420dpi = 2.625）
         * @param labelWidthPx 计数文案实测宽 px（`Paint.measureText`）
         */
        fun categoryEntryPillWidthPx(density: Float, labelWidthPx: Float): Int {
            val content = ((CATEGORY_ICON_DP + CATEGORY_LABEL_GAP_DP) * density + labelWidthPx).roundToInt()
            return maxOf((CATEGORY_ENTRY_WIDTH_DP * density).roundToInt(), content)
        }

        /** 搜索胶囊与分类胶囊间距 10dp（实测 26px）。 */
        const val CATEGORY_GAP_DP: Int = 10

        /** 顶部渐变起止色（原版 010 实测 `(540,50)=#EDF6EB` / `(540,280)=#F4F6F1`）。 */
        const val TOP_BG_TOP: Int = 0xFFEDF6EB.toInt()
        const val TOP_BG_BOTTOM: Int = 0xFFF4F6F1.toInt()

        /** 频道文案（C 组实测 8 个，横向可滑）。 */
        val DEFAULT_CHANNELS: List<String> =
            listOf("推荐", "小说", "经典", "知识", "听书", "看剧", "视频", "短篇")

        const val SEARCH_HINT: String = "搜索书名/作者"
        const val CATEGORY_LABEL: String = "分类"
    }
}
