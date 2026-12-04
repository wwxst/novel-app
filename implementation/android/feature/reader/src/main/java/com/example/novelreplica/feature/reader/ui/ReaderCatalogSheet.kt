package com.example.novelreplica.feature.reader.ui

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.novelreplica.core.model.BookDetail
import com.example.novelreplica.core.model.Catalog
import com.example.novelreplica.core.model.ChapterMeta
import com.example.novelreplica.core.ui.tokens.ReaderTheme
import com.example.novelreplica.core.ui.tokens.ReaderThemePalette
import com.example.novelreplica.feature.detail.ui.DetailCoverView
import com.example.novelreplica.feature.reader.model.CatalogDisplayOptions
import com.example.novelreplica.feature.reader.model.CatalogListBuilder
import com.example.novelreplica.feature.reader.model.CatalogTab

/**
 * 阅读目录面板（T15 / task-23 升级，修复 VS-P1-04 / VS-CAT-01~04）。
 *
 * 原版 024 实测（`reader-spec.md §5`）：
 * - **全屏面板**：y=115 起（顶栏下），顶角 16.8dp，底到 2226；
 * - 书籍头部 225px：封面 115×173 + 书名 + 作者/头像 + 「关注」胶囊 + 「搜全文」；
 * - Tab：详情 / 目录 / 笔记（当前=目录，40dp 高）；
 * - 统计行「共566章 已完结」+ 工具「精简」「倒序」；
 * - 列表项 74.7dp，当前章左侧 42px 图标 + 高亮色 + 「读到 X%」。
 *
 * 复刻此前是半屏底部弹层（仅书名 + 共N章 + ×），本轮恢复为上述结构；
 * 数据仍走 mock（章数/字数/进度为内容差异，不修）。所有按钮均有真实行为：
 * 关注=切换本地关注态；搜全文=本地章节标题过滤；精简/倒序=列表变换；详情/笔记=切换子页。
 */
class ReaderCatalogSheet(context: Context) : FrameLayout(context) {

    var onSelectChapter: ((chapterIndex: Int) -> Unit)? = null
    var onClose: (() -> Unit)? = null

    private var palette: ReaderThemePalette = ReaderTheme.palette(ReaderTheme.DEFAULT_THEME_ID)
    private var catalog: Catalog? = null
    private var currentIndex: Int = 0
    private var currentPercent: Int = 0
    private var options: CatalogDisplayOptions = CatalogDisplayOptions()
    private var selectedTab: CatalogTab = CatalogTab.CATALOG
    private var searchQuery: String = ""
    private var searchMode: Boolean = false
    private var following: Boolean = false

    private val panel: LinearLayout = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

    private val cover: DetailCoverView = DetailCoverView(context)
    private val titleView: TextView = context.textView("", 17, palette.text, bold = true)
    private val authorView: TextView = context.textView("", 12, palette.textSecondary)
    private val followPill: TextView = context.textView("+ 关注", 12, palette.text).apply {
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(4), dp(12), dp(4))
        onTap { toggleFollow() }
    }
    private val searchFullPill: TextView = context.textView("搜全文", 12, palette.text).apply {
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(4), dp(12), dp(4))
        onTap { toggleSearchMode() }
    }
    private val tabs = LinkedHashMap<CatalogTab, TextView>()
    private val tabIndicator: View = View(context)
    private val statsView: TextView = context.textView("", 13, palette.text)
    private val compactView: TextView = context.textView("", 12, palette.text).apply {
        gravity = Gravity.CENTER
        setPadding(dp(10), dp(4), dp(10), dp(4))
        onTap {
            options = options.copy(compact = !options.compact)
            rebindList()
        }
    }
    private val sortView: TextView = context.textView("", 12, palette.text).apply {
        gravity = Gravity.CENTER
        setPadding(dp(10), dp(4), dp(10), dp(4))
        onTap {
            options = options.copy(reversed = !options.reversed)
            rebindList()
        }
    }
    private val closeView: TextView = context.textView("×", 22, palette.text).apply {
        gravity = Gravity.CENTER
        onTap { close() }
    }
    private val searchInput: EditText = EditText(context).apply {
        setSingleLine(true)
        hint = "搜索章节标题"
        textSize = 13f
    }
    private val searchRow: LinearLayout = LinearLayout(context)
    private val detailLabel: TextView = context.textView("简介", 15, palette.text, bold = true)
    private val detailText: TextView = context.textView("", 13, palette.text).apply { maxLines = 12 }
    private val detailTags: TextView = context.textView("", 12, palette.textSecondary)
    private val notesEmpty: TextView =
        context.textView("还没有笔记\n在正文中长按选中文字即可添加想法", 13, palette.textSecondary).apply {
            gravity = Gravity.CENTER
        }
    private val catalogPane: LinearLayout = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val detailPane: LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(16), dp(20), dp(16))
    }
    private val notesPane: LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
    }
    private val recycler: RecyclerView = RecyclerView(context).apply {
        layoutManager = LinearLayoutManager(context)
        overScrollMode = View.OVER_SCROLL_NEVER
    }
    private val adapter = ChapterAdapter()

    init {
        visibility = View.GONE

        // ===== 书籍头部（原版 y115–340 / 225px）=====
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(12), dp(10))
        }
        header.addView(cover, LinearLayout.LayoutParams(dp(44), dp(66)))
        val titleColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        titleColumn.addView(titleView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        val authorRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val avatar = View(context)
        authorRow.addView(avatar, LinearLayout.LayoutParams(dp(16), dp(16)))
        authorRow.addView(authorView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = dp(5) })
        authorRow.addView(followPill, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            dp(24)
        ).apply { marginStart = dp(8) })
        titleColumn.addView(authorRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(6) })
        header.addView(titleColumn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(searchFullPill, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(26)))
        header.addView(closeView, LinearLayout.LayoutParams(dp(36), dp(36)))
        panel.addView(header, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        // ===== Tab 行（详情 / 目录 / 笔记，40dp）=====
        val tabRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(20), 0, dp(20), 0)
        }
        CatalogTab.entries.forEach { tab ->
            val tabView = context.textView(tab.label, 15, palette.textSecondary).apply {
                gravity = Gravity.CENTER
                onTap { selectTab(tab) }
            }
            tabs[tab] = tabView
            tabRow.addView(tabView, LinearLayout.LayoutParams(0, dp(40), 1f))
        }
        val tabContainer = FrameLayout(context)
        tabContainer.addView(tabRow, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            dp(40)
        ))
        tabIndicator.setBackgroundColor(palette.highlight)
        tabContainer.addView(tabIndicator, FrameLayout.LayoutParams(dp(28), dp(2)).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        })
        panel.addView(tabContainer, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(40)
        ))

        // ===== 目录子页：统计行 + 精简/倒序 + 列表 =====
        val statsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(8), dp(12), dp(4))
        }
        statsRow.addView(statsView, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        statsRow.addView(compactView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(26)))
        statsRow.addView(sortView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(26)).apply {
            marginStart = dp(4)
        })
        catalogPane.addView(statsRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        // 搜全文：本地章节标题过滤（真实行为，不接服务）
        searchRow.orientation = LinearLayout.HORIZONTAL
        searchRow.gravity = Gravity.CENTER_VERTICAL
        searchRow.setPadding(dp(20), 0, dp(12), dp(6))
        searchRow.addView(searchInput, LinearLayout.LayoutParams(0, dp(36), 1f))
        val searchClose = context.textView("取消", 12, palette.textSecondary).apply {
            gravity = Gravity.CENTER
            setPadding(dp(8), 0, dp(8), 0)
            onTap { toggleSearchMode() }
        }
        searchRow.addView(searchClose, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(36)))
        searchRow.visibility = View.GONE
        catalogPane.addView(searchRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        recycler.adapter = adapter
        catalogPane.addView(recycler, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        panel.addView(catalogPane, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        // ===== 详情子页 =====
        detailPane.addView(detailLabel)
        detailPane.addView(detailText, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8) })
        detailPane.addView(detailTags, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(10) })
        panel.addView(detailPane, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        // ===== 笔记子页（空态，无假按钮）=====
        notesPane.addView(notesEmpty)
        panel.addView(notesPane, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        searchInput.doAfterTextChanged { text ->
            searchQuery = text?.toString().orEmpty()
            rebindList(scrollToCurrent = false)
        }

        addView(panel, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT).apply {
            topMargin = dp(44.2f)
        })
        applyTheme(palette)
        selectTab(CatalogTab.CATALOG)
    }


    // ------------------------------------------------------------------
    // 绑定
    // ------------------------------------------------------------------

    /** 绑定书籍详情 + 目录 + 当前章（Activity 打开面板时调用）。 */
    fun bind(
        book: BookDetail?,
        newCatalog: Catalog,
        currentChapterIndex: Int,
        currentChapterPercent: Int
    ) {
        catalog = newCatalog
        currentIndex = currentChapterIndex
        this.currentPercent = currentChapterPercent
        book?.let { detail ->
            cover.render(detail.book)
            titleView.text = detail.book.name
            authorView.text = detail.book.author
            detailText.text = detail.book.abstraction
            val tags = detail.categorySchema.map { it.name }.ifEmpty { detail.book.tags }
            detailTags.text = tags.joinToString(" · ")
            statsView.text = buildString {
                append("共${newCatalog.totalChapters}章 ")
                append(if (detail.book.isFinished) "已完结" else "连载中")
            }
        } ?: run {
            titleView.text = ""
            statsView.text = "共${newCatalog.totalChapters}章"
        }
        bindFollow()
        updateToolLabels()
        selectedTab = CatalogTab.CATALOG
        selectTab(CatalogTab.CATALOG)
        rebindList(scrollToCurrent = true)
    }

    private fun bindFollow() {
        followPill.text = if (following) "已关注" else "+ 关注"
        followPill.background = context.roundedDrawable(
            color = if (following) palette.cardBackground else palette.controlBackground,
            radiusDp = 12
        )
        followPill.setTextColor(palette.text)
    }

    private fun toggleFollow() {
        following = !following
        bindFollow()
    }

    private fun updateToolLabels() {
        compactView.text = CatalogListBuilder.compactLabel(options.compact)
        sortView.text = CatalogListBuilder.sortLabel(options.reversed)
        compactView.background = context.roundedDrawable(
            color = if (options.compact) palette.cardBackground else palette.controlBackground,
            radiusDp = 13
        )
        sortView.background = context.roundedDrawable(
            color = if (options.reversed) palette.cardBackground else palette.controlBackground,
            radiusDp = 13
        )
        compactView.setTextColor(palette.text)
        sortView.setTextColor(palette.text)
    }

    /**
     * 外部直接进入「搜全文」态（封面页顶栏「搜索」入口复用本面板，不另做搜索页）。
     *
     * 面板打开后调用即可；重复调用不会关闭搜索框（幂等）。
     */
    fun startFullTextSearch() {
        if (searchMode) {
            searchInput.requestFocus()
            return
        }
        toggleSearchMode()
    }

    private fun toggleSearchMode() {
        searchMode = !searchMode
        searchRow.visibility = if (searchMode) View.VISIBLE else View.GONE
        if (searchMode) {
            searchInput.requestFocus()
        } else {
            searchInput.setText("")
            searchQuery = ""
        }
        rebindList()
    }

    private fun selectTab(tab: CatalogTab) {
        selectedTab = tab
        tabs.forEach { (candidate, view) ->
            view.setTextColor(if (candidate == tab) palette.highlight else palette.textSecondary)
            view.setTypeface(
                view.typeface,
                if (candidate == tab) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL
            )
        }
        catalogPane.visibility = if (tab == CatalogTab.CATALOG) View.VISIBLE else View.GONE
        detailPane.visibility = if (tab == CatalogTab.DETAIL) View.VISIBLE else View.GONE
        notesPane.visibility = if (tab == CatalogTab.NOTES) View.VISIBLE else View.GONE
        if (tab == CatalogTab.CATALOG) rebindList()
    }

    private fun rebindList(scrollToCurrent: Boolean = true) {
        val source = catalog ?: return
        val base = when (searchMode) {
            true -> source.chapters.filter { searchQuery.isBlank() || it.title.contains(searchQuery, ignoreCase = true) }
            false -> source.chapters
        }
        val display = CatalogListBuilder.build(base, options)
        adapter.submit(display, currentIndex, currentPercent, palette)
        updateToolLabels()
        if (scrollToCurrent) {
            val position = display.indexOfFirst { it.chapterIndex == currentIndex }
            if (position >= 0) recycler.scrollToPosition(position)
        }
    }

    // ------------------------------------------------------------------
    // 主题 / 显隐
    // ------------------------------------------------------------------

    fun applyTheme(newPalette: ReaderThemePalette) {
        palette = newPalette
        applyPanelBackground()
        titleView.setTextColor(newPalette.text)
        authorView.setTextColor(newPalette.textSecondary)
        statsView.setTextColor(newPalette.text)
        closeView.setTextColor(newPalette.text)
        detailText.setTextColor(newPalette.text)
        detailTags.setTextColor(newPalette.textSecondary)
        notesEmpty.setTextColor(newPalette.textSecondary)
        followPill.setTextColor(newPalette.text)
        searchFullPill.setTextColor(newPalette.text)
        tabIndicator.setBackgroundColor(newPalette.highlight)
        detailLabel.setTextColor(newPalette.text)
        adapter.refreshColors(newPalette)
        bindFollow()
        updateToolLabels()
        tabs.forEach { (tab, view) ->
            view.setTextColor(if (tab == selectedTab) newPalette.highlight else newPalette.textSecondary)
        }
    }

    private fun applyPanelBackground() {
        val radius = dp(16).toFloat()
        panel.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(palette.menuBackground)
            cornerRadii = floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f)
        }
        panel.clipToOutline = true
    }

    fun open() {
        if (visibility == View.VISIBLE) return
        visibility = View.VISIBLE
        panel.translationY = resources.displayMetrics.heightPixels.toFloat()
        panel.animate().translationY(0f).setDuration(220L).start()
        rebindList()
    }

    fun close() {
        if (visibility != View.VISIBLE) return
        panel.animate().translationY(panel.height.toFloat()).setDuration(160L)
            .withEndAction { visibility = View.GONE }
            .start()
        onClose?.invoke()
    }

    fun isOpen(): Boolean = visibility == View.VISIBLE

    /** 当前选中的 Tab（验收断言用）。 */
    val activeTab: CatalogTab get() = selectedTab

    /** 当前是否处于倒序（验收断言用）。 */
    val isReversed: Boolean get() = options.reversed

    /** 当前是否处于精简（验收断言用）。 */
    val isCompact: Boolean get() = options.compact

    // ------------------------------------------------------------------
    // 章节列表
    // ------------------------------------------------------------------

    private inner class ChapterAdapter : RecyclerView.Adapter<ChapterAdapter.Holder>() {

        private var items: List<ChapterMeta> = emptyList()
        private var current: Int = 0
        private var percent: Int = 0
        private var colors: ReaderThemePalette = palette

        fun submit(
            list: List<ChapterMeta>,
            currentIndex: Int,
            currentPercent: Int,
            palette: ReaderThemePalette
        ) {
            items = list
            current = currentIndex
            percent = currentPercent
            colors = palette
            notifyDataSetChanged()
        }

        fun refreshColors(palette: ReaderThemePalette) {
            colors = palette
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val ctx = parent.context
            val root = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(ctx.dp(24), 0, ctx.dp(24), 0)
            }
            val marker = ReaderIconView(ctx, ReaderIcon.CATALOG).apply { visibility = View.INVISIBLE }
            val name = ctx.textView("", 16, colors.text)
            val sub = ctx.textView("", 12, colors.textSecondary)
            val nameColumn = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(ctx.dp(4), 0, 0, 0)
            }
            nameColumn.addView(name)
            nameColumn.addView(sub)
            val progress = ctx.textView("", 12, colors.textSecondary).apply {
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
            }
            root.addView(marker, LinearLayout.LayoutParams(ctx.dp(38), ctx.dp(24)))
            root.addView(nameColumn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            root.addView(progress, LinearLayout.LayoutParams(ctx.dp(84), LinearLayout.LayoutParams.MATCH_PARENT))
            return Holder(ctx, root, marker, name, sub, progress)
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val item = items[position]
            val isCurrent = item.chapterIndex == current
            holder.marker.visibility = if (isCurrent) View.VISIBLE else View.INVISIBLE
            val markerColor = colors.highlight
            holder.marker.setTint(markerColor)
            holder.name.text = item.title
            holder.name.setTextColor(if (isCurrent) colors.highlight else colors.text)
            holder.sub.text = "${item.wordCount}字"
            holder.sub.setTextColor(colors.textSecondary)
            holder.progress.text = if (isCurrent && percent > 0) "读到$percent%" else ""
            holder.progress.setTextColor(colors.highlight)
            holder.root.onTap {
                onSelectChapter?.invoke(item.chapterIndex)
                close()
            }
        }

        inner class Holder(
            ctx: Context,
            val root: LinearLayout,
            val marker: ReaderIconView,
            val name: TextView,
            val sub: TextView,
            val progress: TextView
        ) : RecyclerView.ViewHolder(root) {
            init {
                root.layoutParams = RecyclerView.LayoutParams(
                    RecyclerView.LayoutParams.MATCH_PARENT,
                    ctx.dp(74.7f)
                )
            }
        }
    }
}
