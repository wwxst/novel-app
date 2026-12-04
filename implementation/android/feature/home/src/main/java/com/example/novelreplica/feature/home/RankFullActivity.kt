package com.example.novelreplica.feature.home

import android.content.Context
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.RankItem
import com.example.novelreplica.core.model.RankPage
import com.example.novelreplica.core.model.RankTab
import com.example.novelreplica.core.net.api.ListKind
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin
import com.example.novelreplica.feature.home.model.RankCategoryCatalog
import com.example.novelreplica.feature.home.model.RankHeaderSpec
import com.example.novelreplica.feature.home.ui.HomeStateViews
import com.example.novelreplica.feature.home.ui.RankFullRowView
import com.example.novelreplica.feature.home.ui.RankHeaderDecorView
import com.example.novelreplica.feature.home.ui.dpInt
import com.example.novelreplica.feature.home.ui.setTextSp
import com.example.novelreplica.shell.ShellServices
import com.example.novelreplica.shell.nav.ReplicaExtras
import kotlinx.coroutines.launch

/**
 * 完整榜单页（T08-5，`pages/09-rank-full.md`）。
 *
 * 结构：顶部标题区 156dp（`#FAF5F2 → #FFFFFF` 渐变、32sp `#592D00` 大标题、14sp 副标题）
 * + 分类 Tab 行 49dp（小说/出版/短剧/漫剧/听书/短篇，小说选中 18sp Bold）
 * + 左侧榜单类型栏 80dp（11 项，选中 14sp Bold 黑 / 未选 `#999`）
 * + 右侧榜单列表（行高 86dp、排名 55dp、书封 44×62dp、书名 14sp、元信息 12sp）。
 *
 * 点击行 → 扉页（`:feature:detail`）；返回按钮/BACK → 首页。
 */
class RankFullActivity : AppCompatActivity() {

    private lateinit var titleText: TextView
    private lateinit var subtitleText: TextView
    private lateinit var sidebarColumn: LinearLayout
    private lateinit var listRecycler: RecyclerView
    private lateinit var overlay: FrameLayout

    private val adapter = RankRowsAdapter { bookId ->
        // 原版榜单行 → ReaderActivity 扉页；复刻由阅读器封面态承载。
        ShellServices.navigator.openReader(
            com.example.novelreplica.shell.nav.ReaderLaunchParams(
                bookId = bookId,
                from = "rank_full",
                source = "rank_full",
                showCover = true
            )
        )
    }
    private var rankTabs: List<RankTab> = emptyList()
    private var categoryIndex: Int = 0
    private var sidebarIndex: Int = 0
    private var requestId: Int = 0

    /** 分类榜单用的 mock 书单（首次进入非小说分类时加载一次，重载复用）。 */
    private var categoryBooks: List<BookSummary>? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(ShellServices.fontScale?.wrap(newBase) ?: newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ShellServices.theme?.apply(this)
        val root = buildRoot()
        setContentView(root)
        applyEdgeToEdge(root)
        loadTabsAndInitialRank()
    }

    // ------------------------------------------------------------------
    // 视图
    // ------------------------------------------------------------------

    private fun buildRoot(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(AppSkin.cardBackground())
        }
        root.addView(buildTitleArea(), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dpInt(RankHeaderSpec.HEIGHT_DP)
        ))
        root.addView(buildCategoryRow(), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dpInt(49)
        ))

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        sidebarColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            // task-34 / P15：原版 031 侧栏首项 ink y610–644 → 项容器顶 ≈560，即 body 顶 539 + 21px（8dp）。
            setPadding(0, dpInt(SIDEBAR_TOP_PADDING_DP), 0, 0)
        }
        val sidebarScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            setBackgroundColor(AppSkin.rankSidebarBackground())
        }
        sidebarScroll.addView(sidebarColumn, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        ))
        body.addView(sidebarScroll, LinearLayout.LayoutParams(dpInt(Tokens.Dimens.WIDTH_RANK_SIDEBAR), LinearLayout.LayoutParams.MATCH_PARENT))

        val right = FrameLayout(this)
        listRecycler = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@RankFullActivity)
            adapter = this@RankFullActivity.adapter
            itemAnimator = null
            setBackgroundColor(AppSkin.cardBackground())
            // task-34 / P15：原版 031 树里列表第 1 行顶在 body+53px（[210,539][1080,592] 为列表顶空条，
            // 第 1 名行 [210,592][1080,818]）；复刻此前首行贴 body 顶，导致整列上移 22px。
            setPadding(0, dpInt(LIST_TOP_PADDING_DP), 0, 0)
        }
        right.addView(listRecycler, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        overlay = FrameLayout(this)
        right.addView(overlay, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        body.addView(right, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        root.addView(body, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
        ))
        return root
    }

    /**
     * 顶部标题区（task-28 / V-RANK-01/02）。
     *
     * 原版 031 实测：装饰渐变/桂冠覆盖 y0–410px（=156dp，**含状态栏区**），
     * 标题 ink y231–297、副标题 ink y324–353、返回 ink y98–141（均为屏内绝对坐标）。
     * 因此本 Activity 不消费状态栏 inset（见 [applyEdgeToEdge]），标题区从 y=0 起排，
     * 下方分类行自然落在 y=410px，与原版逐行对齐。
     */
    private fun buildTitleArea(): View {
        val area = FrameLayout(this)
        // 装饰层：横向多段渐变 + 暖桃光晕 + 白弧 + 左右金桂冠（自绘，不用原版素材）。
        area.addView(
            RankHeaderDecorView(this),
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val back = TextView(this).apply {
            text = "‹"
            setTextSp(40f)
            setTextColor(AppSkin.primaryText())
            gravity = Gravity.CENTER
            isClickable = true
            setOnClickListener { finish() }
        }
        area.addView(back, FrameLayout.LayoutParams(dpInt(44), dpInt(44), Gravity.TOP or Gravity.START).apply {
            topMargin = dpInt(24)
            marginStart = 0
        })

        titleText = TextView(this).apply {
            text = "推荐榜"
            setTextSp(RankHeaderSpec.TITLE_SP)
            setTextColor(RankHeaderSpec.TITLE_INK)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            includeFontPadding = false
        }
        area.addView(titleText, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER_HORIZONTAL
        ).apply { topMargin = dpInt(79) })

        subtitleText = TextView(this).apply {
            text = "根据阅读热度排行"
            setTextSp(RankHeaderSpec.SUBTITLE_SP)
            setTextColor(AppSkin.secondaryText())
            gravity = Gravity.CENTER
            includeFontPadding = false
        }
        area.addView(subtitleText, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER_HORIZONTAL
        ).apply { topMargin = dpInt(118) })
        return area
    }

    private fun buildCategoryRow(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dpInt(16), 0, dpInt(16), 0)
        }
        CATEGORY_TABS.forEachIndexed { index, label ->
            val item = TextView(this).apply {
                text = label
                gravity = Gravity.CENTER
                isClickable = true
                setOnClickListener {
                    if (categoryIndex == index) return@setOnClickListener
                    categoryIndex = index
                    renderCategoryTabs(row)
                    // task-26 / ACC-007：非小说分类不再直接空态，改为加载该分类的本地 mock 榜单。
                    if (index == 0) {
                        loadSidebarRank(sidebarIndex)
                    } else {
                        loadCategoryRank()
                    }
                }
            }
            row.addView(item, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dpInt(CATEGORY_ITEM_GAP_DP) })
        }
        categoryRow = row
        renderCategoryTabs(row)
        return row
    }

    private lateinit var categoryRow: LinearLayout

    private fun renderCategoryTabs(row: LinearLayout) {
        for (i in 0 until row.childCount) {
            val item = row.getChildAt(i) as TextView
            val selected = i == categoryIndex
            item.setTextSp(if (selected) 18f else 16f)
            item.setTextColor(if (selected) AppSkin.primaryText() else AppSkin.secondaryText())
            item.setTypeface(
                if (selected) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
            )
        }
    }

    private fun buildSidebar() {
        sidebarColumn.removeAllViews()
        SIDEBAR_ITEMS.forEachIndexed { index, (label, _) ->
            val selected = index == sidebarIndex
            val item = TextView(this).apply {
                text = label
                setTextSp(14f)
                setTextColor(if (selected) AppSkin.primaryText() else AppSkin.secondaryText())
                setTypeface(if (selected) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT)
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dpInt(16), 0, 0, 0)
                isClickable = true
                setOnClickListener {
                    sidebarIndex = index
                    buildSidebar()
                    loadSidebarRank(index)
                }
            }
        sidebarColumn.addView(item, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpInt(SIDEBAR_ITEM_HEIGHT_DP)
            ))
        }
    }

    // ------------------------------------------------------------------
    // 数据
    // ------------------------------------------------------------------

    private fun loadTabsAndInitialRank() {
        buildSidebar()
        showLoading()
        val repository = ShellServices.data?.bookRepository
        if (repository == null) {
            showError("数据服务未就绪")
            return
        }
        lifecycleScope.launch {
            runCatching { repository.getRankTabs() }
                .onSuccess { tabs ->
                    rankTabs = tabs
                    val requested = intent?.getStringExtra(ReplicaExtras.RANK_TAB_ID)
                    val index = SIDEBAR_ITEMS.indexOfFirst { (_, tabId) -> tabId != null && tabId == requested }
                    sidebarIndex = if (index >= 0) index else 0
                    buildSidebar()
                    loadSidebarRank(sidebarIndex)
                }
                .onFailure { showError(it.message ?: "网络出错，请点击重试") }
        }
    }

    private fun loadSidebarRank(sidebar: Int) {
        // task-26 / ACC-007：分类 Tab 只对「小说」使用 assets 榜单；其余分类走本地 mock 分类榜。
        if (categoryIndex != 0) {
            loadCategoryRank()
            return
        }
        val tabId = SIDEBAR_ITEMS.getOrNull(sidebar)?.second
        val tab = rankTabs.firstOrNull { it.tabId == tabId }
        titleText.text = SIDEBAR_ITEMS.getOrNull(sidebar)?.first ?: "推荐榜"
        if (tabId == null || tab == null) {
            showEmpty("该榜单暂无 mock 数据（无实测证据）")
            return
        }
        val repository = ShellServices.data?.bookRepository
        if (repository == null) {
            showError("数据服务未就绪")
            return
        }
        val current = ++requestId
        showLoading()
        lifecycleScope.launch {
            runCatching { repository.getRank(tab.tabId) }
                .onSuccess { rank ->
                    if (current != requestId) return@onSuccess
                    val items = rank.pages.flatMap { page: RankPage -> page.items }
                    if (items.isEmpty()) {
                        showEmpty("榜单暂无数据")
                    } else {
                        showContent(items)
                    }
                }
                .onFailure { error ->
                    if (current != requestId) return@onFailure
                    showError(error.message ?: "网络出错，请点击重试")
                }
        }
    }

    // ------------------------------------------------------------------
    // 状态
    // ------------------------------------------------------------------

    /**
     * 非小说分类的本地 mock 榜单（task-26 / ACC-007）。
     *
     * 数据来源：[RankCategoryCatalog]（按分类语义排序 12 本 mock 书），左栏榜单类型切换时
     * 用确定性轮转改变顺序；空数据时显示明确空态 + 可用的「重新加载」。
     */
    private fun loadCategoryRank() {
        val label = CATEGORY_TABS.getOrNull(categoryIndex) ?: return
        titleText.text = SIDEBAR_ITEMS.getOrNull(sidebarIndex)?.first ?: "推荐榜"
        val repository = ShellServices.data?.bookRepository
        if (repository == null) {
            showError("数据服务未就绪")
            return
        }
        val current = ++requestId
        showLoading()
        lifecycleScope.launch {
            val books = categoryBooks ?: runCatching {
                repository.getBookList(ListKind.RECOMMEND)
            }.getOrNull()?.also { categoryBooks = it }
            if (current != requestId) return@launch
            if (books == null) {
                showError("网络出错，请点击重试")
                return@launch
            }
            val items = RankCategoryCatalog.rankFor(label, sidebarIndex, books)
            if (items.isEmpty()) {
                showEmpty("「$label」分类暂无 mock 榜单数据（本地 mock 未命中）")
            } else {
                showContent(items)
            }
        }
    }

    /** 当前分类/榜单类型的重载入口（空态与错误态的按钮都走这里，保证不是死按钮）。 */
    private fun reloadCurrent() {
        if (categoryIndex == 0) loadSidebarRank(sidebarIndex) else loadCategoryRank()
    }

    private fun showLoading() {
        overlay.removeAllViews()
        listRecycler.visibility = View.GONE
        overlay.addView(
            HomeStateViews.loading(this),
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
    }

    private fun showError(message: String) {
        overlay.removeAllViews()
        listRecycler.visibility = View.GONE
        overlay.addView(
            HomeStateViews.error(this, message) { reloadCurrent() },
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
    }

    private fun showEmpty(message: String) {
        overlay.removeAllViews()
        listRecycler.visibility = View.GONE
        overlay.addView(
            HomeStateViews.empty(this, message) { reloadCurrent() },
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
    }

    private fun showContent(items: List<RankItem>) {
        overlay.removeAllViews()
        listRecycler.visibility = View.VISIBLE
        adapter.submit(items)
    }

    /**
     * 沉浸式：内容延伸到系统栏（targetSdk 35 强制 edge-to-edge）。
     *
     * task-28 / V-RANK-01：原版 031 的顶部装饰（渐变/桂冠）**画到状态栏下面**，
     * 标题 ink 从 y=231px 起，分类行落在 y=410px。故顶部不消费状态栏 inset，
     * 只消费底部导航 inset；标题区内部按绝对 dp 落位。
     */
    private fun applyEdgeToEdge(root: View) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = true
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            view.setPadding(0, 0, 0, bars.bottom)
            insets
        }
        androidx.core.view.ViewCompat.requestApplyInsets(root)
    }

    /** 右侧列表适配器。 */
    private class RankRowsAdapter(private val onClick: (String) -> Unit) :
        RecyclerView.Adapter<RankRowsAdapter.Holder>() {

        private var items: List<RankItem> = emptyList()

        fun submit(newItems: List<RankItem>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun getItemCount(): Int = items.size

        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): Holder {
            val row = RankFullRowView(parent.context)
            row.layoutParams = RecyclerView.LayoutParams(
                RecyclerView.LayoutParams.MATCH_PARENT,
                RecyclerView.LayoutParams.WRAP_CONTENT
            )
            return Holder(row)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val item = items[position]
            holder.row.bind(item)
            holder.row.setOnClickListener {
                holder.row.currentBook?.let { onClick(it.bookId) }
            }
        }

        class Holder(val row: RankFullRowView) : RecyclerView.ViewHolder(row)
    }

    companion object {
        private val CATEGORY_TABS: List<String> =
            listOf("小说", "出版", "短剧", "漫剧", "听书", "短篇")

        /** 左侧榜单类型栏 11 项（实测文案），第二项为 mock tabId（无对应数据的为 null）。 */
        private val SIDEBAR_ITEMS: List<Pair<String, String?>> = listOf(
            "推荐榜" to "recommend",
            "完本榜" to "complete",
            "新书榜" to "new",
            "书友榜" to null,
            "追更榜" to null,
            "黑马榜" to null,
            "巅峰榜" to "peak",
            "书荒榜" to null,
            "礼物榜" to null,
            "阅读榜" to null,
            "作者榜" to null
        )

        /** 32sp 大标题（供验收断言/文档引用）。 */
        const val TITLE_SP: Float = 32f

        /** 左侧栏宽 80dp（实测）。 */
        const val SIDEBAR_WIDTH_DP: Int = Tokens.Dimens.WIDTH_RANK_SIDEBAR

        /** 行高 86dp（实测 86.1dp）。 */
        const val ROW_HEIGHT_DP: Int = 86

        /**
         * 顶部分类 Tab 间距 20dp（task-34 / P15：原版 031 树 `小说 [42,441][136,507]`、
         * `出版 [189,445][273,503]` → 起点间距 147px、间隙 53px = 20.2dp；此前 28dp 使
         * 第 6 项「短篇」右移 ~120px）。
         */
        const val CATEGORY_ITEM_GAP_DP: Int = 20

        /**
         * 左侧榜单类型栏项高 50dp（task-34 / P15：原版 031 侧栏 11 项 ink 行首
         * 610/741/872/1003/1135/1266/1394/1528/1660/1791 → pitch ≈131px = 49.9dp；
         * 此前 40dp 使第 11 项「作者榜」上移 260px）。
         */
        const val SIDEBAR_ITEM_HEIGHT_DP: Int = 50

        /** 侧栏顶部空隙 8dp（首项容器顶 560 = body 539 + 21px）。 */
        const val SIDEBAR_TOP_PADDING_DP: Int = 8

        /** 右侧列表顶部空隙 20dp（原版首行顶 y592 = body 539 + 53px）。 */
        const val LIST_TOP_PADDING_DP: Int = 20

        /** Intent extra key（与 `ReplicaExtras.RANK_TAB_ID` 同值）。 */
        const val EXTRA_RANK_TAB_ID: String = ReplicaExtras.RANK_TAB_ID
    }
}
