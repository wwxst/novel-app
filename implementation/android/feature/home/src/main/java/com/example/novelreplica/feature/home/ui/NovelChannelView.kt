package com.example.novelreplica.feature.home.ui

import android.content.Context
import android.graphics.Rect
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin
import com.example.novelreplica.feature.home.model.FeedCardModel
import com.example.novelreplica.feature.home.model.HomeCardMapper
import com.example.novelreplica.feature.home.model.NovelFilters

/**
 * 小说频道页（`pages/02-channel-novel.md`）。
 *
 * 实测：顶部与首页共用搜索行 + 频道行（由 [com.example.novelreplica.shell.ui.HomeChromeLayout] 提供），
 * 其下为**筛选 chips 行**（完结 / 一年内上架 / 200万字以上 / 男生 / 展开箭头，14sp、浅灰底）
 * 与**双列书卡 feed**（封面 2:3、左下评分、书名 2 行、描述 2 行灰、金色标签）。
 *
 * 筛选点击后的选中态**无实测证据**（`02-channel-novel.md §4`），这里按"品牌橙 10% 底 + 橙字"
 * 实现并登记为推断；展开箭头暂不展开更多筛选项（证据缺口）。
 */
class NovelChannelView @JvmOverloads constructor(
    context: Context,
    attrs: android.util.AttributeSet? = null
) : LinearLayout(context, attrs) {

    var onBookClick: ((BookSummary) -> Unit)? = null
    var onBookLongClick: ((BookSummary) -> Unit)? = null

    private val chipViews = mutableListOf<TextView>()
    private var selectedFilter: Int = NovelFilters.INITIAL_SELECTED
    private val adapter = NovelAdapter(
        onClick = { onBookClick?.invoke(it) },
        onLongClick = { onBookLongClick?.invoke(it) }
    )
    private val recycler = RecyclerView(context)

    init {
        orientation = VERTICAL
        setBackgroundColor(AppSkin.pageBackground())
        addView(buildFilterRow(), LayoutParams(LayoutParams.MATCH_PARENT, context.dpInt(38)))
        recycler.apply {
            layoutManager = GridLayoutManager(context, 2)
            adapter = this@NovelChannelView.adapter
            itemAnimator = null
            addItemDecoration(NovelGridSpacing(edgeDp = 12, gapDp = 8, rowGapDp = 12))
            setBackgroundColor(AppSkin.pageBackground())
        }
        addView(recycler, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
    }

    /** 绑定小说频道书卡数据（使用推荐 mock 投影，演示双列卡样式）。 */
    fun bindBooks(books: List<BookSummary>) {
        adapter.registerBooks(books)
        adapter.submit(books.map { HomeCardMapper.toFeedCard(it, rank = null, hot = false) })
    }

    private fun buildFilterRow(): View {
        val scroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
        }
        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(context.dpInt(12), 0, context.dpInt(12), 0)
        }
        NovelFilters.LABELS.forEachIndexed { index, label ->
            val chip = TextView(context).apply {
                text = label
                setTextSp(14f)
                gravity = Gravity.CENTER
                setPadding(context.dpInt(12), 0, context.dpInt(12), 0)
                background = context.roundRect(UiColors.FILTER_CHIP_BG, 15f)
                isClickable = true
                setOnClickListener {
                    selectedFilter = if (selectedFilter == index) NovelFilters.INITIAL_SELECTED else index
                    renderFilterSelection()
                }
            }
            chipViews += chip
            row.addView(chip, LayoutParams(LayoutParams.WRAP_CONTENT, context.dpInt(30)).apply {
                marginEnd = context.dpInt(8)
            })
        }
        row.addView(
            TextView(context).apply {
                text = NovelFilters.EXPAND_LABEL
                setTextSp(14f)
                setTextColor(AppSkin.secondaryText())
                gravity = Gravity.CENTER
                setPadding(context.dpInt(8), 0, context.dpInt(8), 0)
            },
            LayoutParams(context.dpInt(28), LayoutParams.MATCH_PARENT)
        )
        scroll.addView(row, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        renderFilterSelection()
        return scroll
    }

    private fun renderFilterSelection() {
        chipViews.forEachIndexed { index, chip ->
            val selected = index == selectedFilter
            chip.setTextColor(if (selected) Tokens.Colors.BRAND_ORANGE else AppSkin.primaryText())
            chip.background = context.roundRect(
                if (selected) Tokens.Colors.BRAND_ORANGE_10 else UiColors.FILTER_CHIP_BG,
                15f
            )
        }
    }

    /** 小说频道双列卡适配器（复用爆款卡布局，去掉「爆款」角标）。 */
    private class NovelAdapter(
        private val onClick: (BookSummary) -> Unit,
        private val onLongClick: (BookSummary) -> Unit
    ) : RecyclerView.Adapter<NovelAdapter.Holder>() {

        private var cards: List<FeedCardModel> = emptyList()
        private val booksById = mutableMapOf<String, BookSummary>()

        fun submit(newCards: List<FeedCardModel>) {
            cards = newCards
            notifyDataSetChanged()
        }

        override fun getItemCount(): Int = cards.size

        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): Holder {
            val card = BookFeedCardView(parent.context)
            card.layoutParams = RecyclerView.LayoutParams(
                RecyclerView.LayoutParams.MATCH_PARENT,
                RecyclerView.LayoutParams.WRAP_CONTENT
            )
            return Holder(card)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val model = cards[position]
            holder.card.bind(model)
            holder.card.onBookClick = { id -> booksById[id]?.let(onClick) }
            holder.card.onBookLongClick = { id -> booksById[id]?.let(onLongClick) }
        }

        /** 供 Fragment 注册"id → BookSummary"映射（卡片回调只带 id）。 */
        fun registerBooks(books: List<BookSummary>) {
            booksById.clear()
            books.forEach { booksById[it.bookId] = it }
        }

        class Holder(val card: BookFeedCardView) : RecyclerView.ViewHolder(card)
    }

    /** 双列网格间距（页边距 12dp、列距 8dp、行距 12dp）。 */
    private class NovelGridSpacing(
        private val edgeDp: Int,
        private val gapDp: Int,
        private val rowGapDp: Int
    ) : RecyclerView.ItemDecoration() {
        override fun getItemOffsets(
            outRect: Rect,
            view: View,
            parent: RecyclerView,
            state: RecyclerView.State
        ) {
            val context = parent.context
            val position = parent.getChildAdapterPosition(view)
            if (position == RecyclerView.NO_POSITION) return
            val spanIndex = position % 2
            val halfGap = context.dpInt(gapDp) / 2
            outRect.left = if (spanIndex == 0) context.dpInt(edgeDp) else halfGap
            outRect.right = if (spanIndex == 0) halfGap else context.dpInt(edgeDp)
            outRect.top = if (position < 2) context.dpInt(4) else 0
            outRect.bottom = context.dpInt(rowGapDp)
        }
    }
}
