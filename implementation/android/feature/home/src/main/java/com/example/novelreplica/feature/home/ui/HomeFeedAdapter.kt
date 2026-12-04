package com.example.novelreplica.feature.home.ui

import android.content.Context
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.StaggeredGridLayoutManager
import com.example.novelreplica.core.model.RankPage
import com.example.novelreplica.core.model.RankTab
import com.example.novelreplica.feature.home.model.FeedCardModel
import com.example.novelreplica.feature.home.model.HomeCardMapper

/** 首页 feed 条目：榜单卡（整行跨 2 列）+ 爆款书卡。 */
sealed interface HomeFeedItem {
    /** 推荐榜卡（full-span header）。 */
    data class RankHeader(
        val tabs: List<RankTab>,
        val pages: List<RankPage>,
        val selectedTab: Int
    ) : HomeFeedItem

    /** 爆款书卡。 */
    data class BookCard(val model: FeedCardModel) : HomeFeedItem
}

/**
 * 首页 feed 适配器（2 列不等高瀑布）。
 *
 * - 榜单卡 = `StaggeredGridLayoutManager` 的 **full-span** 条目；
 * - 书卡 = 普通瀑布条目（卡宽 189.7dp，由 2 列 + 12dp 页边距 + 8dp 列距决定）；
 * - 「爆款」角标与 No.x 标签由 [HomeCardMapper] 决定，仅做映射不在此处拼数据。
 */
class HomeFeedAdapter(
    private val onRankTabSelected: (Int) -> Unit,
    private val onOpenFullRank: () -> Unit,
    private val onBookClick: (com.example.novelreplica.core.model.BookSummary) -> Unit,
    private val onBookLongClick: (com.example.novelreplica.core.model.BookSummary) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private var items: List<HomeFeedItem> = emptyList()
    private var booksById: Map<String, com.example.novelreplica.core.model.BookSummary> = emptyMap()

    /** 全量替换（首屏 / 刷新完成）。 */
    fun submit(newItems: List<HomeFeedItem>, books: Map<String, com.example.novelreplica.core.model.BookSummary>) {
        items = newItems
        booksById = books
        notifyDataSetChanged()
    }

    /** 只更新榜单卡分页（切榜单 tab）。 */
    fun submitRankPages(tabs: List<RankTab>, pages: List<RankPage>, selectedTab: Int) {
        val updated = items.map { item ->
            if (item is HomeFeedItem.RankHeader) {
                item.copy(tabs = tabs, pages = pages, selectedTab = selectedTab)
            } else {
                item
            }
        }
        items = updated
        notifyItemChanged(0)
    }

    override fun getItemCount(): Int = items.size

    override fun getItemViewType(position: Int): Int = when (items[position]) {
        is HomeFeedItem.RankHeader -> TYPE_RANK_HEADER
        is HomeFeedItem.BookCard -> TYPE_BOOK_CARD
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val context = parent.context
        return if (viewType == TYPE_RANK_HEADER) {
            val card = RankCardView(context)
            val lp = StaggeredGridLayoutManager.LayoutParams(
                StaggeredGridLayoutManager.LayoutParams.MATCH_PARENT,
                context.dpInt(RankCardView.CARD_HEIGHT_DP)
            ).apply { isFullSpan = true }
            card.layoutParams = lp
            card.onRankTabSelected = onRankTabSelected
            card.onOpenFullRank = onOpenFullRank
            card.onBookClick = onBookClick
            card.onBookLongClick = onBookLongClick
            RankHeaderHolder(card)
        } else {
            val card = BookFeedCardView(context)
            card.layoutParams = StaggeredGridLayoutManager.LayoutParams(
                StaggeredGridLayoutManager.LayoutParams.MATCH_PARENT,
                StaggeredGridLayoutManager.LayoutParams.WRAP_CONTENT
            )
            card.onBookClick = { id -> booksById[id]?.let(onBookClick) }
            card.onBookLongClick = { id -> booksById[id]?.let(onBookLongClick) }
            BookCardHolder(card)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is HomeFeedItem.RankHeader -> (holder as RankHeaderHolder).card.bind(
                item.tabs,
                item.pages,
                item.selectedTab
            )

            is HomeFeedItem.BookCard -> (holder as BookCardHolder).card.bind(item.model)
        }
    }

    class RankHeaderHolder(val card: RankCardView) : RecyclerView.ViewHolder(card)

    class BookCardHolder(val card: BookFeedCardView) : RecyclerView.ViewHolder(card)

    companion object {
        const val TYPE_RANK_HEADER: Int = 0
        const val TYPE_BOOK_CARD: Int = 1

        /**
         * 由书籍列表构建 feed 条目（首页爆款 feed）。
         *
         * [rankByBookId]：在榜书籍 → 排名（用于 No.x 标签；原版 feed 卡带「榜单 No.x」标签）。
         */
        fun buildItems(
            books: List<com.example.novelreplica.core.model.BookSummary>,
            rankByBookId: Map<String, Int>,
            tabs: List<RankTab>,
            pages: List<RankPage>,
            selectedTab: Int
        ): List<HomeFeedItem> {
            val items = ArrayList<HomeFeedItem>(books.size + 1)
            items += HomeFeedItem.RankHeader(tabs = tabs, pages = pages, selectedTab = selectedTab)
            books.forEach { book ->
                items += HomeFeedItem.BookCard(
                    HomeCardMapper.toFeedCard(book, rankByBookId[book.bookId], hot = true)
                )
            }
            return items
        }

        /** 首页/频道页共用的列表间距（页边距 12dp、列距 8dp、行距 12dp、榜单卡下间距 8dp）。 */
        fun feedSpacing(context: Context): FeedSpacingDecoration =
            FeedSpacingDecoration(
                edgeDp = 12,
                columnGapDp = 8,
                rowGapDp = 12,
                headerBottomDp = 8
            )
    }
}

/**
 * 首页 feed 间距装饰：页边距 12dp、双列间距 8dp、行距 12dp（`visual-spec.md §3`）。
 *
 * task-34 / P15：[headerBottomDp] 为榜单卡（full-span）下间距。原版 010 实测
 * 榜单卡底 y1334 → 爆款卡顶 y1356 = **22px（8.4dp）**；此前复用 12dp 行距会让
 * feed 整体下移 9px，与顶部的 10px 偏差叠加后错位。
 */
class FeedSpacingDecoration(
    private val edgeDp: Int = 12,
    private val columnGapDp: Int = 8,
    private val rowGapDp: Int = 12,
    private val headerBottomDp: Int = 8
) : RecyclerView.ItemDecoration() {

    override fun getItemOffsets(
        outRect: android.graphics.Rect,
        view: android.view.View,
        parent: RecyclerView,
        state: RecyclerView.State
    ) {
        val context = parent.context
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return
        val lp = view.layoutParams
        val isFullSpan = lp is StaggeredGridLayoutManager.LayoutParams && lp.isFullSpan
        if (isFullSpan) {
            outRect.left = context.dpInt(edgeDp)
            outRect.right = context.dpInt(edgeDp)
            outRect.top = if (position == 0) context.dpInt(4) else context.dpInt(rowGapDp)
            outRect.bottom = context.dpInt(headerBottomDp)
            return
        }
        val spanIndex = (lp as? StaggeredGridLayoutManager.LayoutParams)?.spanIndex ?: (position % 2)
        val halfGap = context.dpInt(columnGapDp) / 2
        outRect.left = if (spanIndex == 0) context.dpInt(edgeDp) else halfGap
        outRect.right = if (spanIndex == 0) halfGap else context.dpInt(edgeDp)
        outRect.top = 0
        outRect.bottom = context.dpInt(rowGapDp)
    }
}
