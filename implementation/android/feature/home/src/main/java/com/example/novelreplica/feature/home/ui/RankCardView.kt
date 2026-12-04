package com.example.novelreplica.feature.home.ui

import android.content.Context
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.RankPage
import com.example.novelreplica.core.model.RankTab
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin

/**
 * 首页推荐榜卡（`pages/01-home-recommend.md §2`、`implementation-plan T08-2`）。
 *
 * 实测几何：卡 387.8×400.4dp、圆角 8dp、白底、**无阴影**；头部 5 个榜单 tab（15sp，选中 Bold）
 * + 右侧「完整榜单 ›」；主体 **4+4 双列、左右分页**（ViewPager2），右侧窥视下一列。
 * 行高 66dp、书封 44×66dp；tab 与书卡**无 ripple/按压态**（`interaction-matrix.md §1`）。
 */
class RankCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    /** 点击榜单 tab（下标）。 */
    var onRankTabSelected: ((Int) -> Unit)? = null

    /** 点击「完整榜单 ›」。 */
    var onOpenFullRank: (() -> Unit)? = null

    /** 点击榜单书名/书封。 */
    var onBookClick: ((BookSummary) -> Unit)? = null

    /** 长按榜单行 → 负反馈理由层。 */
    var onBookLongClick: ((BookSummary) -> Unit)? = null

    private val tabRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val pager = ViewPager2(context)
    private val adapter = RankPagerAdapter(
        onBookClick = { onBookClick?.invoke(it) },
        onBookLongClick = { onBookLongClick?.invoke(it) }
    )

    init {
        orientation = VERTICAL
        background = context.roundRect(AppSkin.cardBackground(), Tokens.Dimens.RADIUS_CARD.toFloat())
        setPadding(0, context.dpInt(16), 0, context.dpInt(19))
        clipToOutline = true

        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(context.dpInt(16), 0, context.dpInt(16), 0)
        }
        // task-40 / P21（ACC-012 ⑥）：榜单 tab 行改为**横向可滚动**，并允许行高随字号增长。
        // 旧实现把 tabRow 固定 25dp 高、固定宽度塞进 header：全局字号 1.30x 时 4 个 tab
        // 的横向需求变大、行高变高，末位「新书」被裁（`269-acceptance-home-night` 记录）。
        // 1.0x 下 tabRow 仍是 25dp 高、宽度不足时才会滚动（视觉不变）。
        tabRow.minimumHeight = context.dpInt(25)
        val rankTabScroll = android.widget.HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            isFillViewport = false
            addView(
                tabRow,
                android.widget.FrameLayout.LayoutParams(
                    LayoutParams.WRAP_CONTENT,
                    LayoutParams.WRAP_CONTENT
                )
            )
        }
        header.addView(rankTabScroll, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        val fullRank = TextView(context).apply {
            text = "完整榜单 ›"
            setTextSp(14f)
            setTextColor(AppSkin.secondaryText())
            includeFontPadding = false
            isClickable = true
            setOnClickListener { onOpenFullRank?.invoke() }
        }
        header.addView(fullRank, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        addView(header, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        pager.adapter = adapter
        pager.offscreenPageLimit = 1
        // task-34 / P15：原版 010 的「第二列」是在卡片内被右缘裁切（树：右列封面 x593、书名到 x1038、
        // 卡片右缘 1049），不是「窥视下一页」。故取消 ViewPager2 内部右 padding，页内按原版列宽
        // （左列 178.3dp + 20dp 列距 + 右列 178.3dp）排版，右列超出卡片宽度的部分由 clipToOutline 裁切。
        if (PEEK_DP > 0) {
            runCatching {
                (pager.getChildAt(0) as? RecyclerView)?.apply {
                    clipToPadding = false
                    setPadding(0, 0, context.dpInt(PEEK_DP), 0)
                }
            }
        }
        addView(pager, LayoutParams(LayoutParams.MATCH_PARENT, context.dpInt(PAGER_HEIGHT_DP)).apply {
            topMargin = context.dpInt(16)
        })
    }

    /**
     * task-34 / P15：强制卡片高度 400dp。
     *
     * 原版 010 实测卡片白底 `y284–1334`＝**1050px（400dp）**；复刻此前实测只有 1007px
     * （`RecyclerView.LayoutParams` 的 400dp 在 StaggeredGrid full-span 条目下未生效，
     * dumpsys：`RankCardView 32,11-1048,1018` → 底部 19dp padding 被吃掉 44px），
     * 导致榜单卡整体矮 44px、爆款 feed 起点比原版高 43px。这里按测量结果强制高度。
     */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(
            widthMeasureSpec,
            MeasureSpec.makeMeasureSpec(
                (CARD_HEIGHT_DP * resources.displayMetrics.density).toInt(),
                MeasureSpec.EXACTLY
            )
        )
    }

    /** 绑定榜单 tab 与分页数据。 */
    fun bind(tabs: List<RankTab>, pages: List<RankPage>, selectedIndex: Int) {
        renderTabs(tabs, selectedIndex)
        adapter.submit(pages)
        pager.isVisible = pages.isNotEmpty()
    }

    /** 只换榜单分页（切 tab 时保持 tab 行不重建）。 */
    fun bindPages(pages: List<RankPage>) {
        adapter.submit(pages)
        pager.isVisible = pages.isNotEmpty()
    }

    private fun renderTabs(tabs: List<RankTab>, selectedIndex: Int) {
        tabRow.removeAllViews()
        tabs.forEachIndexed { index, tab ->
            val selected = index == selectedIndex
            val item = TextView(context).apply {
                text = tab.name
                setTextSp(if (selected) 15f else 15f)
                setTextColor(if (selected) AppSkin.primaryText() else AppSkin.secondaryText())
                if (selected) setTypeface(typeface, Typeface.BOLD) else setTypeface(Typeface.DEFAULT)
                includeFontPadding = false
                isClickable = true
                setOnClickListener { onRankTabSelected?.invoke(index) }
            }
            tabRow.addView(item, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                marginEnd = context.dpInt(14)
            })
        }
    }

    /** 榜单分页适配器：每页渲染 4+4 双列。 */
    private class RankPagerAdapter(
        private val onBookClick: (BookSummary) -> Unit,
        private val onBookLongClick: (BookSummary) -> Unit
    ) : RecyclerView.Adapter<RankPagerAdapter.PageHolder>() {

        private var pages: List<RankPage> = emptyList()

        fun submit(newPages: List<RankPage>) {
            pages = newPages
            notifyDataSetChanged()
        }

        override fun getItemCount(): Int = pages.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageHolder {
            val page = LinearLayout(parent.context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = RecyclerView.LayoutParams(
                    RecyclerView.LayoutParams.MATCH_PARENT,
                    RecyclerView.LayoutParams.MATCH_PARENT
                )
                setPadding(
                    parent.context.dpInt(16),
                    0,
                    0,
                    0
                )
            }
            val left = LinearLayout(parent.context).apply { orientation = LinearLayout.VERTICAL }
            val right = LinearLayout(parent.context).apply { orientation = LinearLayout.VERTICAL }
            page.addView(left, LinearLayout.LayoutParams(
                parent.context.dpInt(COLUMN_WIDTH_DP),
                LinearLayout.LayoutParams.MATCH_PARENT
            ))
            page.addView(right, LinearLayout.LayoutParams(
                parent.context.dpInt(COLUMN_WIDTH_DP),
                LinearLayout.LayoutParams.MATCH_PARENT
            ).apply {
                marginStart = parent.context.dpInt(COLUMN_GAP_DP)
            })
            return PageHolder(page, left, right)
        }

        override fun onBindViewHolder(holder: PageHolder, position: Int) {
            val page = pages[position]
            holder.bind(page, onBookClick, onBookLongClick)
        }

        class PageHolder(
            root: View,
            private val left: LinearLayout,
            private val right: LinearLayout
        ) : RecyclerView.ViewHolder(root) {

            fun bind(
                page: RankPage,
                onBookClick: (BookSummary) -> Unit,
                onBookLongClick: (BookSummary) -> Unit
            ) {
                val items = page.items
                bindColumn(left, items.take(RankRowView.COLUMN_ROWS), onBookClick, onBookLongClick)
                bindColumn(right, items.drop(RankRowView.COLUMN_ROWS), onBookClick, onBookLongClick)
            }

            private fun bindColumn(
                column: LinearLayout,
                items: List<com.example.novelreplica.core.model.RankItem>,
                onBookClick: (BookSummary) -> Unit,
                onBookLongClick: (BookSummary) -> Unit
            ) {
                val context = column.context
                val rowHeight = context.dpInt(Tokens.Dimens.HEIGHT_RANK_ROW)
                if (column.childCount != items.size) {
                    column.removeAllViews()
                    repeat(items.size) { index ->
                        val row = RankRowView(context)
                        row.layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            rowHeight
                        ).apply { if (index > 0) topMargin = context.dpInt(ROW_GAP_DP) }
                        column.addView(row)
                    }
                }
                items.forEachIndexed { index, item ->
                    val row = column.getChildAt(index) as RankRowView
                    row.bind(item)
                    row.setOnClickListener {
                        row.currentBook?.let(onBookClick)
                    }
                    row.setOnLongClickListener {
                        val book = row.currentBook
                        if (book != null) {
                            onBookLongClick(book)
                            true
                        } else {
                            false
                        }
                    }
                }
            }
        }
    }

    companion object {
        /** 卡片高度 400.4dp（`01-home-recommend.md §2`；原版实测 284–1334px = 1050px）。 */
        const val CARD_HEIGHT_DP: Int = 400

        /**
         * 分页区高度 312dp（task-34 / P15）。
         *
         * 原版 010 树：4 行书封 top = 433 / 638(右 652) / 857(右 871) / 1076(右 1098)，
         * 行高 173px（66dp）、行距 32–46px；复刻此前 66dp + 20dp = 226px pitch，
         * 第 2–4 行累计下移 +22/+27/+33px。改行距 16dp → pitch 215px，
         * 行 top ≈ 434/649/864/1079（与原版左列差 ≤12px、右列差 ≤7px）。
         * pager 高 = 4×173 + 3×42 = 818px ≈ 312dp。
         */
        const val PAGER_HEIGHT_DP: Int = 312

        /** 行距 16dp（task-34：原版行 pitch 205–227px 的中位数 ≈215px，行高 173px → 行距 42px）。 */
        const val ROW_GAP_DP: Int = 16

        /**
         * 列宽 178.3dp（原版树：左列行 `[73,433][541,606]`，列宽 468px = 178.3dp）。
         *
         * 原版右列从 x593 起（左列右缘 541 + 52px 列距），右列书名到 x1038、
         * 卡片右缘 1049 → 右列在卡片内被裁切。
         */
        const val COLUMN_WIDTH_DP: Int = 178

        /** 列距 20dp（原版 541→593 = 52px）。 */
        const val COLUMN_GAP_DP: Int = 20

        /** 不再用「窥视下一页」留白（原版是右列被卡片裁切，见 init 注释）。 */
        const val PEEK_DP: Int = 0
    }
}
