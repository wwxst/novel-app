package com.example.novelreplica.feature.reader.ui

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.example.novelreplica.core.ui.tokens.ReaderTheme
import com.example.novelreplica.core.ui.tokens.ReaderThemePalette

/**
 * 阅读菜单层（T15 / task-23 修复 VS-P1-02 / VS-P2-08 / VS-P3-08 / VS-P3-09）。
 *
 * 结构照抄实测 `reader-spec.md §3` + 023 截图：
 * - 顶部工具条 68.2dp：高 44.2dp 内容行，`paddingStart/End=20dp`；
 *   **返回(细 chevron) … 加入书架(16sp) · 下载 · 评论 · ⋮**（原版 x752–1011 四个图标区）；
 *   复刻此前只有"加入书架 + 更多"文字，本轮补齐三个图标入口（均有真实行为）。
 * - 底部面板 124.6dp = 章节进度区 57.9dp（上一章 + **52px 胶囊轨道/白色滑块** + 下一章）
 *   + 三格图标行 46.5dp（目录 / 夜间 / 设置，24dp 自绘图标 + 11sp 文案）；
 * - **删除**了旧实现的"1/30 章"文本（原版菜单无此文本，VS-P2-08）。
 */
class ReaderMenuView(context: Context) : FrameLayout(context) {

    var onBackClick: (() -> Unit)? = null
    var onAddToShelfClick: (() -> Unit)? = null
    var onDownloadClick: (() -> Unit)? = null
    var onCommentClick: (() -> Unit)? = null
    var onMoreClick: (() -> Unit)? = null
    var onPrevChapterClick: (() -> Unit)? = null
    var onNextChapterClick: (() -> Unit)? = null
    var onChapterSeek: ((chapterIndex: Int) -> Unit)? = null
    var onCatalogClick: (() -> Unit)? = null
    var onToggleNightClick: (() -> Unit)? = null
    var onSettingsClick: (() -> Unit)? = null

    /** 封面态菜单入口（`MODE_COVER`）：搜索 / 发讨论 / 圈子 / 许愿改编。 */
    var onSearchClick: (() -> Unit)? = null
    var onDiscussClick: (() -> Unit)? = null
    var onCircleClick: (() -> Unit)? = null
    var onWishAdaptClick: (() -> Unit)? = null

    /**
     * 菜单开/合回调（task-31 / P12）：`ReaderActivity` 用它同步「听书」悬浮球可见性
     * （原版 023 菜单展开时才有球；022/024 无球）。
     */
    var onOpenStateChanged: ((Boolean) -> Unit)? = null

    var isOpen: Boolean = false
        private set

    private var palette: ReaderThemePalette = ReaderTheme.palette(ReaderTheme.DEFAULT_THEME_ID)
    private val topStrip: FrameLayout
    private val bottomPanel: LinearLayout
    private val progressBar: ReaderChapterProgressBar
    private val textViews = ArrayList<TextView>()
    private val icons = ArrayList<ReaderIconView>()
    private var totalChapters: Int = 0

    private val downloadIcon: ReaderIconView
    private val commentIcon: ReaderIconView
    private val addShelfAction: TextView

    /** 封面态才显示的入口（正文态 `GONE`，不占位、不改正文布局）。 */
    private val searchIcon: ReaderIconView
    private val coverActionRow: LinearLayout

    init {
        visibility = View.GONE
        setBackgroundColor(0x00000000)
        setOnClickListener { close() }

        topStrip = FrameLayout(context).apply {
            setOnClickListener { /* 吞掉点击，避免误关 */ }
        }
        bottomPanel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setOnClickListener { }
        }

        // ===== 顶部工具条：返回 / 加入书架 / 下载 / 评论 / ⋮ =====
        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), 0, dp(20), 0)
        }
        val back = iconButton(ReaderIcon.BACK, "返回") { onBackClick?.invoke() }
        addShelfAction = actionText("加入书架", 16).apply {
            setPadding(dp(4), dp(8), dp(4), dp(8))
            contentDescription = "加入书架"
            onTap { onAddToShelfClick?.invoke() }
        }
        downloadIcon = iconButton(ReaderIcon.DOWNLOAD, "下载") { onDownloadClick?.invoke() }
        commentIcon = iconButton(ReaderIcon.COMMENT, "评论") { onCommentClick?.invoke() }
        searchIcon = iconButton(ReaderIcon.SEARCH, "搜索") { onSearchClick?.invoke() }
        val more = iconButton(ReaderIcon.MORE_VERTICAL, "更多") { onMoreClick?.invoke() }

        topRow.addView(back, LinearLayout.LayoutParams(dp(44), dp(44)))
        topRow.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        topRow.addView(addShelfAction, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)))
        topRow.addView(downloadIcon, LinearLayout.LayoutParams(dp(44), dp(44)))
        topRow.addView(commentIcon, LinearLayout.LayoutParams(dp(44), dp(44)))
        topRow.addView(searchIcon, LinearLayout.LayoutParams(dp(44), dp(44)))
        topRow.addView(more, LinearLayout.LayoutParams(dp(44), dp(44)))
        topStrip.addView(
            topRow,
            LayoutParams(LayoutParams.MATCH_PARENT, dp(44.2f)).apply {
                gravity = Gravity.BOTTOM
                bottomMargin = dp(7)
            }
        )
        addView(
            topStrip,
            LayoutParams(LayoutParams.MATCH_PARENT, dp(68.2f)).apply { gravity = Gravity.TOP }
        )

        // ===== 底部面板：上一章 / 胶囊进度条 / 下一章 + 三格图标 =====
        val progressRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(24), 0, dp(24), 0)
        }
        val prevChapter = actionText("上一章", 14).apply {
            setPadding(dp(4), dp(8), dp(12), dp(8))
            onTap { onPrevChapterClick?.invoke() }
        }
        val nextChapter = actionText("下一章", 14).apply {
            setPadding(dp(12), dp(8), dp(4), dp(8))
            onTap { onNextChapterClick?.invoke() }
        }
        progressBar = ReaderChapterProgressBar(context).apply {
            onSeekFinished = { progress ->
                if (totalChapters > 0) {
                    onChapterSeek?.invoke(progress.coerceIn(0, totalChapters - 1))
                }
            }
        }
        progressRow.addView(prevChapter, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(57.9f)))
        progressRow.addView(progressBar, LinearLayout.LayoutParams(0, dp(57.9f), 1f))
        progressRow.addView(nextChapter, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(57.9f)))
        bottomPanel.addView(progressRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(57.9f)))

        val iconRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        iconRow.addView(
            iconCell(ReaderIcon.CATALOG, "目录") { onCatalogClick?.invoke() },
            LinearLayout.LayoutParams(0, dp(46.5f), 1f)
        )
        iconRow.addView(
            iconCell(ReaderIcon.NIGHT, "夜间") { onToggleNightClick?.invoke() },
            LinearLayout.LayoutParams(0, dp(46.5f), 1f)
        )
        iconRow.addView(
            iconCell(ReaderIcon.SETTINGS, "设置") { onSettingsClick?.invoke() },
            LinearLayout.LayoutParams(0, dp(46.5f), 1f)
        )
        bottomPanel.addView(iconRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46.5f)))

        // ===== 封面态附加行：发讨论 / 圈子 / 许愿改编（仅 MODE_COVER 可见）=====
        coverActionRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            visibility = View.GONE
        }
        coverActionRow.addView(
            iconCell(ReaderIcon.DISCUSS, "发讨论") { onDiscussClick?.invoke() },
            LinearLayout.LayoutParams(0, dp(46.5f), 1f)
        )
        coverActionRow.addView(
            iconCell(ReaderIcon.CIRCLE, "圈子") { onCircleClick?.invoke() },
            LinearLayout.LayoutParams(0, dp(46.5f), 1f)
        )
        coverActionRow.addView(
            iconCell(ReaderIcon.WISH, "许愿改编") { onWishAdaptClick?.invoke() },
            LinearLayout.LayoutParams(0, dp(46.5f), 1f)
        )
        bottomPanel.addView(
            coverActionRow,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46.5f))
        )

        addView(
            bottomPanel,
            LayoutParams(LayoutParams.MATCH_PARENT, dp(124.6f)).apply { gravity = Gravity.BOTTOM }
        )

        applyTheme(palette)
    }

    /**
     * 菜单形态：正文态（默认）或封面态（`MODE_COVER`）。
     *
     * 只切换**入口可见性**，不改动任何已有入口的实现与样式：
     * - 封面态：顶栏多一个「搜索」，底栏多一行「发讨论 / 圈子 / 许愿改编」；
     * - 正文态：上述入口 `GONE`，布局与改动前逐像素一致。
     */
    fun setCoverMode(enabled: Boolean) {
        if (coverMode == enabled) return
        coverMode = enabled
        searchIcon.visibility = if (enabled) View.VISIBLE else View.GONE
        coverActionRow.visibility = if (enabled) View.VISIBLE else View.GONE
        // 底栏面板高度随附加行增减（正文态回到原来的 124.6dp）。
        (bottomPanel.layoutParams as? LayoutParams)?.let { params ->
            params.height = dp(if (enabled) COVER_BOTTOM_PANEL_DP else BODY_BOTTOM_PANEL_DP)
            bottomPanel.layoutParams = params
        }
    }

    /** 当前是否封面态（验收断言用）。 */
    var coverMode: Boolean = false
        private set

    private fun actionText(label: String, sp: Number): TextView {
        val view = context.textView(label, sp, palette.text)
        textViews += view
        return view
    }

    private fun iconButton(icon: ReaderIcon, description: String, action: () -> Unit): ReaderIconView {
        val view = ReaderIconView(context, icon).apply {
            contentDescription = description
            setPadding(dp(10), dp(10), dp(10), dp(10))
            onTap { action() }
        }
        icons += view
        return view
    }

    private fun iconCell(icon: ReaderIcon, label: String, action: () -> Unit): LinearLayout {
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            onTap { action() }
        }
        val iconView = ReaderIconView(context, icon)
        icons += iconView
        val text = context.textView(label, 11, palette.text).apply { gravity = Gravity.CENTER }
        textViews += text
        column.addView(iconView, LinearLayout.LayoutParams(dp(24), dp(24)))
        column.addView(
            text,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2) }
        )
        return column
    }

    fun applyTheme(newPalette: ReaderThemePalette) {
        palette = newPalette
        topStrip.applyPaperBackground(newPalette)
        bottomPanel.applyPaperBackground(newPalette)
        textViews.forEach { it.setTextColor(newPalette.text) }
        icons.forEach { it.setTint(newPalette.text) }
        progressBar.setTint(newPalette)
        applyDownloadState()
    }

    /** 下载入口状态：已缓存 → 高亮色（视觉可辨，非假按钮）。 */
    private var downloaded: Boolean = false

    private fun applyDownloadState() {
        val tint = if (downloaded) {
            if (ReaderTheme.isNightTheme(palette.id)) 0xFFF2C58A.toInt() else palette.highlight
        } else {
            palette.text
        }
        downloadIcon.setTint(tint)
        downloadIcon.contentDescription = if (downloaded) "已缓存（点击重新缓存）" else "下载"
    }

    /** 标记整本已缓存（Activity 在打开菜单时查询本地下载目录）。 */
    fun setDownloaded(value: Boolean) {
        downloaded = value
        applyDownloadState()
    }

    /** 评论入口开关态（设置·其他·评论设置）。 */
    fun setCommentEnabled(enabled: Boolean) {
        commentIcon.alpha = if (enabled) 1f else 0.4f
        commentIcon.contentDescription = if (enabled) "评论" else "评论（已在设置中关闭）"
    }

    /**
     * 「加入书架」按钮态（task-24 / ACC-001）：已在架时文案改「已在书架」，
     * 让用户看到点击后的真实状态变化（而非只闪一条 tip）。
     */
    fun setOnShelf(onShelf: Boolean) {
        addShelfAction.text = if (onShelf) "已在书架" else "加入书架"
        addShelfAction.contentDescription = addShelfAction.text
        addShelfAction.alpha = if (onShelf) 0.6f else 1f
    }

    /** 当前「加入书架」按钮文案（Robolectric/验收断言用）。 */
    val addToShelfLabel: String get() = addShelfAction.text?.toString().orEmpty()

    /** 进度条绑定当前章位置（按章跳转：max = 总章数 - 1）。 */
    fun bindChapters(chapterIndex: Int, totalChapters: Int) {
        this.totalChapters = totalChapters
        if (totalChapters <= 0) return
        progressBar.setMax((totalChapters - 1).coerceAtLeast(1))
        progressBar.setProgress(chapterIndex.coerceIn(0, (totalChapters - 1).coerceAtLeast(0)))
    }

    /** 当前进度条数值（验收断言用）。 */
    val progressValue: Int get() = progressBar.progress

    /** 当前进度条满量程（验收断言用）。 */
    val progressMax: Int get() = progressBar.max

    fun open(animated: Boolean = true) {
        if (isOpen) return
        isOpen = true
        visibility = View.VISIBLE
        onOpenStateChanged?.invoke(true)
        if (!animated) {
            topStrip.translationY = 0f
            bottomPanel.translationY = 0f
            return
        }
        topStrip.translationY = -topStrip.height.toFloat()
        bottomPanel.translationY = bottomPanel.height.toFloat()
        topStrip.animate().translationY(0f).setDuration(180L).start()
        bottomPanel.animate().translationY(0f).setDuration(180L).start()
    }

    fun close(animated: Boolean = true) {
        if (!isOpen) return
        isOpen = false
        // 先隐藏听书球（与菜单收起同步），避免动画期间悬浮球悬空残留。
        onOpenStateChanged?.invoke(false)
        if (!animated) {
            visibility = View.GONE
            return
        }
        topStrip.animate().translationY(-topStrip.height.toFloat()).setDuration(150L).start()
        bottomPanel.animate().translationY(bottomPanel.height.toFloat()).setDuration(150L)
            .withEndAction { if (!isOpen) visibility = View.GONE }
            .start()
    }

    companion object {
        /** 进度条等分满量程（保留旧常量以避免外部引用破坏；实际 max = 总章数 - 1）。 */
        const val SEEK_MAX: Int = 1000

        /** 正文态底栏面板高（原有值，不得改）。 */
        private const val BODY_BOTTOM_PANEL_DP = 124.6f

        /** 封面态底栏面板高 = 正文态 + 附加行 46.5dp。 */
        private const val COVER_BOTTOM_PANEL_DP = 171.1f
    }
}
