package com.example.novelreplica.feature.search

import android.graphics.Typeface
import android.text.TextUtils
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin

/**
 * 搜索结果列表适配器（`pages/06-search.md §3` 结果页 / `implementation-plan.md T09` 验收 1）。
 *
 * 每行：封面 68dp 方形 + 书名（关键词品牌橙高亮）+ 作者 12sp `#999` + 分类/状态/字数元信息，
 * 整卡白底、圆角 8dp、无阴影（`visual-spec.md §4` 口径）。
 * 点击 → `openDetail(bookId)`（T09 验收 5：搜到书先进详情页）。
 */
internal class SearchResultAdapter(
    private val onBookClick: (BookSummary) -> Unit
) : RecyclerView.Adapter<SearchResultAdapter.Holder>() {

    private val items = mutableListOf<BookSummary>()
    private var keyword: String = ""

    fun submit(books: List<BookSummary>, keyword: String) {
        items.clear()
        items.addAll(books)
        this.keyword = keyword
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val context = parent.context
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPaddingDp(12)
            background = context.rounded(AppSkin.cardBackground(), Tokens.Dimens.RADIUS_CARD)
            layoutParams = RecyclerView.LayoutParams(
                RecyclerView.LayoutParams.MATCH_PARENT,
                RecyclerView.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = context.dp(8) }
        }
        val cover = FrameLayout(context).apply {
            background = context.rounded(AppSkin.pageBackground(), Tokens.Dimens.RADIUS_COVER)
        }
        val coverLabel = context.textView("", Tokens.TypeSizes.SIZE_16, Tokens.Colors.BADGE_HOT_TEXT, bold = true).apply {
            gravity = Gravity.CENTER
        }
        cover.addView(
            coverLabel,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        card.addView(cover, LinearLayout.LayoutParams(context.dp(SearchMetrics.RESULT_COVER_SIZE_DP), context.dp(SearchMetrics.RESULT_COVER_SIZE_DP)))

        val info = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val name = context.textView("", Tokens.TypeSizes.SIZE_14, AppSkin.primaryText()).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            typeface = Typeface.DEFAULT_BOLD
        }
        val author = context.textView("", Tokens.TypeSizes.SIZE_12, AppSkin.secondaryText()).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val meta = context.textView("", Tokens.TypeSizes.SIZE_12, AppSkin.secondaryText()).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val description = context.textView("", Tokens.TypeSizes.SIZE_12, AppSkin.tertiaryText()).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val wrapParams = { top: Int ->
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = context.dp(top) }
        }
        info.addView(name, wrapParams(0))
        info.addView(author, wrapParams(4))
        info.addView(meta, wrapParams(4))
        info.addView(description, wrapParams(4))
        card.addView(
            info,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = context.dp(12)
            }
        )
        return Holder(card, cover, coverLabel, name, author, meta, description)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(items[position], keyword, onBookClick)
    }

    override fun getItemCount(): Int = items.size

    class Holder(
        private val card: LinearLayout,
        private val cover: FrameLayout,
        private val coverLabel: TextView,
        private val name: TextView,
        private val author: TextView,
        private val meta: TextView,
        private val description: TextView
    ) : RecyclerView.ViewHolder(card) {

        fun bind(book: BookSummary, keyword: String, onBookClick: (BookSummary) -> Unit) {
            val context = card.context
            val coverColor = parseColorOrNull(book.colorDominate) ?: AppSkin.pageBackground()
            cover.background = context.rounded(coverColor, Tokens.Dimens.RADIUS_COVER)
            coverLabel.text = book.name.take(2)
            name.text = highlightKeyword(book.name, keyword)
            author.text = book.author
            meta.text = buildString {
                append(metaLine(book))
                if (book.score.isNotBlank()) append(" · ").append(book.score).append("分")
            }
            description.text = book.abstraction
            card.isClickable = true
            card.setOnClickListener { onBookClick(book) }
        }
    }
}
