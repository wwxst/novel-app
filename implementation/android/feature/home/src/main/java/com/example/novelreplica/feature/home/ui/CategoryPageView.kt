package com.example.novelreplica.feature.home.ui

import android.content.Context
import android.graphics.Rect
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin
import com.example.novelreplica.feature.home.model.CategoryCatalog
import com.example.novelreplica.feature.home.model.CategoryGroup
import com.example.novelreplica.feature.home.model.CategoryItem
import com.example.novelreplica.feature.home.model.FeedCardModel
import com.example.novelreplica.feature.home.model.HomeCardMapper

/**
 * 分类页内容视图（task-23 / VS-P1-06：占位页 → 真实页面）。
 *
 * 结构为**推断实现**（原版分类页无实测截图，见 `design-spec/original/visual-spec.md §9`）：
 * - 一级页：标题「分类」+ 三个一级分组 chips（男生/女生/出版）+ 二级分类宫格（名称 + 书数）；
 * - 二级页：返回 + 分类名 + 「N 本」+ 双列书卡（复用首页 [BookFeedCardView]）；
 * - 点书卡 → 详情页（与原版书卡跳转一致）；
 * - 底部标注「分类结构为推断实现（mock）」——口径透明，避免被当成实测还原。
 *
 * 数据来自 [CategoryCatalog]（自写 mock 分类树）+ `BookRepository.getBookList()`。
 */
class CategoryPageView(context: Context) : FrameLayout(context) {

    /** 点书卡（bookId）。 */
    var onBookClick: ((String) -> Unit)? = null

    private val books = ArrayList<BookSummary>()
    private var selectedGroup: CategoryGroup = CategoryCatalog.GROUPS.first()
    private var openedCategory: CategoryItem? = null

    private val root = FrameLayout(context)

    // ---- 一级页 ----
    private val levelOne = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val groupChips = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(context.dpInt(12), context.dpInt(6), context.dpInt(12), context.dpInt(6))
    }
    private val categoryAdapter = CategoryGridAdapter { item -> openCategory(item) }
    private val categoryRecycler = RecyclerView(context).apply {
        layoutManager = GridLayoutManager(context, 3)
        adapter = categoryAdapter
        itemAnimator = null
        addItemDecoration(GridSpacing(edgeDp = 12, gapDp = 8, rowGapDp = 8))
        setBackgroundColor(AppSkin.pageBackground())
    }

    // ---- 二级页 ----
    private val levelTwo = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        visibility = View.GONE
    }
    private val levelTwoTitle = context.textView("", 16f, AppSkin.primaryText(), bold = true)
    private val levelTwoCount = context.textView("", 12f, AppSkin.secondaryText())
    private val bookAdapter = CategoryBookAdapter { bookId -> onBookClick?.invoke(bookId) }
    private val bookRecycler = RecyclerView(context).apply {
        layoutManager = GridLayoutManager(context, 2)
        adapter = bookAdapter
        itemAnimator = null
        addItemDecoration(GridSpacing(edgeDp = 12, gapDp = 8, rowGapDp = 12))
        setBackgroundColor(AppSkin.pageBackground())
    }

    init {
        setBackgroundColor(AppSkin.pageBackground())
        buildLevelOne()
        buildLevelTwo()
        root.addView(levelOne, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        root.addView(levelTwo, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(root, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        renderGroups()
        showLevelOne()
    }

    private fun buildLevelOne() {
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(context.dpInt(16), context.dpInt(10), context.dpInt(16), context.dpInt(2))
        }
        header.addView(
            context.textView("分类", 20f, AppSkin.primaryText(), bold = true),
            LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        )
        header.addView(
            context.textView("${CategoryCatalog.totalCategoryCount()}个分类", 12f, AppSkin.secondaryText()),
            LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
        )
        levelOne.addView(header, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        levelOne.addView(groupChips, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        levelOne.addView(categoryRecycler, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
        ))
        val footer = context.textView(
            "分类结构为推断实现（原版分类页无实测证据，数据为本地 mock）",
            11f,
            AppSkin.tertiaryText()
        ).apply {
            gravity = Gravity.CENTER
            setPadding(0, context.dpInt(4), 0, context.dpInt(8))
        }
        levelOne.addView(footer, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
    }

    private fun buildLevelTwo() {
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(context.dpInt(12), context.dpInt(10), context.dpInt(16), context.dpInt(2))
        }
        val back = context.textView("‹", 22f, AppSkin.primaryText()).apply {
            gravity = Gravity.CENTER
            isClickable = true
            setOnClickListener { showLevelOne() }
        }
        header.addView(back, LinearLayout.LayoutParams(context.dpInt(36), context.dpInt(36)))
        header.addView(levelTwoTitle, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = context.dpInt(4) })
        header.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        header.addView(levelTwoCount)
        levelTwo.addView(header, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        levelTwo.addView(bookRecycler, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
        ))
    }

    /** 绑定书籍数据（由 Fragment 加载后调用）。 */
    fun bindBooks(newBooks: List<BookSummary>) {
        books.clear()
        books.addAll(newBooks)
        // task-26 / ACC-new-005：一级宫格书数改为与二级列表同源的实际 mock 命中数。
        categoryAdapter.countProvider = { item -> CategoryCatalog.visibleCount(books, item) }
        categoryAdapter.submit(selectedGroup.categories)
        openedCategory?.let { renderLevelTwo(it) }
    }

    private fun renderGroups() {
        groupChips.removeAllViews()
        CategoryCatalog.GROUPS.forEach { group ->
            val selected = group.id == selectedGroup.id
            val chip = context.textView(group.name, 14f, AppSkin.primaryText(), bold = selected).apply {
                gravity = Gravity.CENTER
                setPadding(context.dpInt(14), 0, context.dpInt(14), 0)
                background = context.roundRect(
                    if (selected) Tokens.Colors.BRAND_ORANGE_10 else AppSkin.cardBackground(),
                    15f
                )
                isClickable = true
                setOnClickListener {
                    selectedGroup = group
                    renderGroups()
                    categoryAdapter.submit(group.categories)
                }
            }
            groupChips.addView(chip, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                context.dpInt(30)
            ).apply { marginEnd = context.dpInt(8) })
        }
    }

    private fun openCategory(item: CategoryItem) {
        openedCategory = item
        renderLevelTwo(item)
        levelOne.visibility = View.GONE
        levelTwo.visibility = View.VISIBLE
    }

    private fun renderLevelTwo(item: CategoryItem) {
        levelTwoTitle.text = item.name
        val filtered = CategoryCatalog.filterBooks(books, item)
        // task-26 / ACC-new-005：只展示实际列表条数，避免与一级「1.2万本」出现两个不同源数字。
        levelTwoCount.text = "${filtered.size}本"
        bookAdapter.submit(filtered)
    }

    /** 返回一级分类宫格。 */
    fun showLevelOne() {
        openedCategory = null
        levelTwo.visibility = View.GONE
        levelOne.visibility = View.VISIBLE
    }

    /** 当前是否在二级分类列表（验收断言用）。 */
    val isLevelTwo: Boolean get() = openedCategory != null && levelTwo.visibility == View.VISIBLE

    /** 当前打开的二级分类名（验收断言用）。 */
    val openedCategoryName: String? get() = openedCategory?.name

    // ------------------------------------------------------------------
    // 适配器
    // ------------------------------------------------------------------

    private class CategoryGridAdapter(
        private val onClick: (CategoryItem) -> Unit
    ) : RecyclerView.Adapter<CategoryGridAdapter.Holder>() {

        private var items: List<CategoryItem> = emptyList()

        /** 书数取自实际书单（book 未加载时为 null → 回退 mock 统计常量）。 */
        var countProvider: ((CategoryItem) -> Int)? = null

        fun submit(list: List<CategoryItem>) {
            items = list
            notifyDataSetChanged()
        }

        override fun getItemCount(): Int = items.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val ctx = parent.context
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = ctx.roundRect(AppSkin.cardBackground(), 8f)
            }
            val name = ctx.textView("", 14f, AppSkin.primaryText(), bold = true)
            val count = ctx.textView("", 11f, AppSkin.secondaryText())
            card.addView(name)
            card.addView(count, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = ctx.dpInt(2) })
            card.layoutParams = RecyclerView.LayoutParams(
                RecyclerView.LayoutParams.MATCH_PARENT,
                ctx.dpInt(56)
            )
            return Holder(card, name, count)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val item = items[position]
            holder.name.text = item.name
            val count = countProvider?.invoke(item) ?: item.bookCount
            holder.count.text = CategoryCatalog.bookCountLabel(count)
            holder.itemView.setOnClickListener { onClick(item) }
        }

        class Holder(
            root: View,
            val name: TextView,
            val count: TextView
        ) : RecyclerView.ViewHolder(root)
    }

    private class CategoryBookAdapter(
        private val onClick: (String) -> Unit
    ) : RecyclerView.Adapter<CategoryBookAdapter.Holder>() {

        private var cards: List<FeedCardModel> = emptyList()

        fun submit(books: List<BookSummary>) {
            cards = books.map { HomeCardMapper.toFeedCard(it, rank = null, hot = false) }
            notifyDataSetChanged()
        }

        override fun getItemCount(): Int = cards.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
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

    /** 网格间距（页边距 12dp、列距 8dp、行距 8/12dp）。 */
    private class GridSpacing(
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
            val isThreeColumns = (parent.layoutManager as? GridLayoutManager)?.spanCount == 3
            if (isThreeColumns) {
                val threeSpanIndex = position % 3
                outRect.left = if (threeSpanIndex == 0) context.dpInt(edgeDp) else halfGap
                outRect.right = if (threeSpanIndex == 2) context.dpInt(edgeDp) else halfGap
            } else {
                outRect.left = if (spanIndex == 0) context.dpInt(edgeDp) else halfGap
                outRect.right = if (spanIndex == 0) halfGap else context.dpInt(edgeDp)
            }
            outRect.top = context.dpInt(4)
            outRect.bottom = context.dpInt(rowGapDp)
        }
    }
}
