package com.example.novelreplica.feature.shelf

import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.novelreplica.core.model.BookshelfItem
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin

/**
 * 书架 3 列网格适配器（`pages/04-tab-bookshelf.md`、`interaction-matrix.md §2.2`）。
 *
 * 每格：2:3 封面（主色块占位，复刻无封面图缓存，见 WAVE1-STATUS §8-11）+ 书名 12sp 两行 +
 * 阅读进度 11sp `#999`。
 * 多选态：封面右下角橙色实心圆 + 白勾（`#FA6725`，24dp）。
 */
internal class ShelfGridAdapter(
    private val onItemClick: (BookshelfItem) -> Unit,
    private val onItemLongClick: (BookshelfItem) -> Unit
) : RecyclerView.Adapter<ShelfGridAdapter.Holder>() {

    private val items = mutableListOf<BookshelfItem>()
    private var editMode: Boolean = false
    private var selectedIds: Set<String> = emptySet()
    private var progressByBook: Map<String, Float> = emptyMap()

    fun submit(
        newItems: List<BookshelfItem>,
        editMode: Boolean,
        selectedIds: Set<String>,
        progressByBook: Map<String, Float>
    ) {
        items.clear()
        items.addAll(newItems)
        this.editMode = editMode
        this.selectedIds = selectedIds
        this.progressByBook = progressByBook
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val context = parent.context
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            // task-34 / P15：原版 053 三列封面 x49–332 / 393–676 / 737–1020；
            // 卡内左右各留 11dp（29px）→ 封面宽 286px（原版 284px）、列间空隙 58px（原版 61px）。
            setPaddingDp(left = ShelfMetrics.GRID_ITEM_PADDING_DP, right = ShelfMetrics.GRID_ITEM_PADDING_DP)
            layoutParams = RecyclerView.LayoutParams(
                RecyclerView.LayoutParams.MATCH_PARENT,
                RecyclerView.LayoutParams.WRAP_CONTENT
            )
        }
        val cover = AspectRatioFrameLayout(context)
        val coverLabel = context.textView("", Tokens.TypeSizes.SIZE_14, Tokens.Colors.BADGE_HOT_TEXT, bold = true).apply {
            gravity = Gravity.CENTER
        }
        cover.addView(
            coverLabel,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        val check = context.textView("✓", Tokens.TypeSizes.SIZE_14, Tokens.Colors.BADGE_HOT_TEXT, bold = true).apply {
            gravity = Gravity.CENTER
            background = context.rounded(Tokens.Colors.BRAND_ORANGE, ShelfMetrics.CHECK_SIZE_DP / 2)
            visibility = View.GONE
        }
        cover.addView(
            check,
            FrameLayout.LayoutParams(
                context.dp(ShelfMetrics.CHECK_SIZE_DP),
                context.dp(ShelfMetrics.CHECK_SIZE_DP),
                Gravity.BOTTOM or Gravity.END
            ).apply { marginEnd = context.dp(4); bottomMargin = context.dp(4) }
        )
        root.addView(
            cover,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )
        val name = context.textView("", Tokens.TypeSizes.SIZE_12, AppSkin.primaryText()).apply {
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setPaddingDp(top = 6)
        }
        val progress = context.textView("", Tokens.TypeSizes.SIZE_11, AppSkin.secondaryText()).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPaddingDp(top = 2)
        }
        root.addView(name, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        root.addView(progress, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        return Holder(root, cover, coverLabel, check, name, progress)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(
            item = items[position],
            editMode = editMode,
            selected = items[position].bookId in selectedIds,
            progressRate = progressByBook[items[position].bookId],
            onClick = onItemClick,
            onLongClick = onItemLongClick
        )
    }

    override fun getItemCount(): Int = items.size

    class Holder(
        private val root: LinearLayout,
        private val cover: FrameLayout,
        private val coverLabel: TextView,
        private val check: TextView,
        private val name: TextView,
        private val progress: TextView
    ) : RecyclerView.ViewHolder(root) {

        fun bind(
            item: BookshelfItem,
            editMode: Boolean,
            selected: Boolean,
            progressRate: Float?,
            onClick: (BookshelfItem) -> Unit,
            onLongClick: (BookshelfItem) -> Unit
        ) {
            val context = root.context
            val book = item.book
            val coverColor = book?.colorDominate?.let { raw ->
                runCatching { android.graphics.Color.parseColor(raw.trim()) }.getOrNull()
            } ?: AppSkin.pageBackground()
            cover.background = context.rounded(coverColor, Tokens.Dimens.RADIUS_COVER)
            coverLabel.text = book?.name?.take(2) ?: "书"
            check.visibility = if (editMode && selected) View.VISIBLE else View.GONE
            name.text = book?.name ?: item.bookId
            progress.text = ShelfStrings.progressLabel(progressRate)
            root.isClickable = true
            root.isLongClickable = true
            root.setOnClickListener { onClick(item) }
            root.setOnLongClickListener {
                onLongClick(item)
                true
            }
        }
    }
}
