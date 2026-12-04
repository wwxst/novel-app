package com.example.novelreplica.feature.home.ui

import android.content.Context
import android.graphics.Rect
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.ui.tokens.AppSkin
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.feature.home.model.ChannelCatalog
import com.example.novelreplica.feature.home.model.FeedCardModel
import com.example.novelreplica.feature.home.model.HomeCardMapper

/**
 * 频道书单最小页（task-24 / ACC-003：替换经典/知识/听书/看剧/视频/短篇的整页占位）。
 *
 * 结构（**推断实现**，原版频道页无 C 组实测）：
 * - 标题行：频道名 + 当前书数；
 * - 说明行：`ChannelCatalog.INFERRED_NOTICE`（明确标注推断/本地 mock，冒充实测）；
 * - 双列书卡列表（复用首页 [BookFeedCardView]，不带「爆款」角标）；点卡 → 详情。
 *
 * 数据来自首页已加载的 mock feed（[ChannelCatalog.filterBooks] 按频道关键词软匹配）。
 */
class ChannelFeedView(context: Context) : LinearLayout(context) {

    /** 点书卡（bookId）。 */
    var onBookClick: ((String) -> Unit)? = null

    private val titleView: TextView = context.textView("", 18f, AppSkin.primaryText(), bold = true)
    private val countView: TextView = context.textView("", 12f, AppSkin.secondaryText())
    private val noticeView: TextView = context.textView(
        ChannelCatalog.INFERRED_NOTICE,
        11f,
        AppSkin.tertiaryText()
    )
    private val adapter = ChannelBookAdapter { bookId -> onBookClick?.invoke(bookId) }
    private val recycler = RecyclerView(context)

    private var channelTitle: String = ""

    init {
        orientation = VERTICAL
        setBackgroundColor(AppSkin.pageBackground())

        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(context.dpInt(16), context.dpInt(12), context.dpInt(16), 0)
        }
        header.addView(titleView, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        header.addView(countView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        addView(header, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        noticeView.gravity = Gravity.CENTER
        addView(
            noticeView,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = context.dpInt(4)
                bottomMargin = context.dpInt(8)
            }
        )

        recycler.apply {
            layoutManager = GridLayoutManager(context, 2)
            adapter = this@ChannelFeedView.adapter
            itemAnimator = null
            setBackgroundColor(AppSkin.pageBackground())
            addItemDecoration(ChannelGridSpacing(edgeDp = 12, gapDp = 8, rowGapDp = 12))
        }
        addView(recycler, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
    }

    /** 绑定频道与书单（切换频道时调用）。 */
    fun bind(title: String, books: List<BookSummary>) {
        channelTitle = title
        val filtered = ChannelCatalog.filterBooks(books, title)
        titleView.text = title
        countView.text = "${filtered.size}本"
        adapter.submit(filtered)
    }

    /** 当前频道名（Robolectric/验收断言用）。 */
    val currentChannel: String get() = channelTitle

    /** 当前列表书数（验收断言用）。 */
    val bookCount: Int get() = adapter.itemCount

    /** 当前说明文案（验收断言"明确标注推断"）。 */
    val noticeText: String get() = noticeView.text?.toString().orEmpty()

    private class ChannelBookAdapter(
        private val onClick: (String) -> Unit
    ) : RecyclerView.Adapter<ChannelBookAdapter.Holder>() {

        private var cards: List<FeedCardModel> = emptyList()

        fun submit(books: List<BookSummary>) {
            cards = books.map { HomeCardMapper.toFeedCard(it, rank = null, hot = false) }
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
            holder.card.onBookClick = { bookId -> onClick(bookId) }
        }

        class Holder(val card: BookFeedCardView) : RecyclerView.ViewHolder(card)
    }

    /** 双列网格间距（与小说频道一致：页边距 12dp、列距 8dp、行距 12dp）。 */
    private class ChannelGridSpacing(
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
