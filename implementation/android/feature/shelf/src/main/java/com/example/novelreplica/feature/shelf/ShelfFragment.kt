package com.example.novelreplica.feature.shelf

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.novelreplica.core.data.api.ShelfRepository
import com.example.novelreplica.core.model.BookshelfItem
import com.example.novelreplica.core.net.api.ListKind
import com.example.novelreplica.core.net.api.MockScenario
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin
import com.example.novelreplica.core.util.feedback.LoadingFeedback
import com.example.novelreplica.core.util.time.ReadingTimeStat
import com.example.novelreplica.shell.ShellServices
import com.example.novelreplica.shell.nav.ReaderLaunchParams
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * 书架 Tab 内容（T10；`pages/04-tab-bookshelf.md`）。
 *
 * 结构（task-38 / P19 增补）：
 * - header 常规 79dp：4 个子 Tab `书架/历史/收藏/圈子`（选中文案 18sp Bold、其余 16sp `#999`，
 *   真实切换，不再是 toast）+ 搜索 + 筛选；chips 行（全部/阅读/听书/短剧 + 筛选|编辑）；
 * - **登录条**（50dp，`#F3F4EC`）+ **今日已读胶囊**（原版 014 未登录态实测）：只在「书架」子 Tab 显示；
 *   点登录条 → **登录占位弹窗**（明确「账号体系未复刻（D-05）」，不是假按钮）；
 * - 子 Tab 内容：
 *   - 书架：3 列封面网格 + 三态 + 多选编辑（既有能力）；
 *   - 历史：本机 `reading_history` 投影成同一网格（原版 053 历史态即网格），点继续阅读；
 *   - 收藏：本机关注（`FollowRepository`）→ 网格，点进详情；
 *   - 圈子：**范围说明**（原版社区数据属服务端内容，范围外 D-03），不渲染假列表。
 * - 错误态：文案整宽多行（对齐 ACC-010 口径），重试走 `LoadingFeedback` 最短 400ms 可见
 *   （mock error 场景用于验收故障注入，正常数据源是本地 Room）。
 *
 * 数据：`ShellServices.data.shelfRepository`（shelf Flow + getHistory）、`bookRepository`
 * （历史/收藏的 books 投影）、`followRepository`（本机关注）、`readingTimeRepository`（今日已读）。
 */
class ShelfFragment : Fragment() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var shelfJob: Job? = null
    private var tabJob: Job? = null
    private var repository: ShelfRepository? = null

    private var items: List<BookshelfItem> = emptyList()
    private var progressByBook: Map<String, Float> = emptyMap()
    private val selection = ShelfSelectionState()
    private var editMode: Boolean = false
    private var loading: Boolean = true
    private var hasError: Boolean = false

    /** loading 开始时间（ACC-010/P19：重试/首帧 loading 最短可见 400ms）。 */
    private var loadingShownAtMs: Long = 0L

    /** 当前筛选 chip（task-28 / V-SHELF-03；默认「全部」）。 */
    private var filter: ShelfFilter = ShelfFilter.ALL
    private val filterViews = LinkedHashMap<ShelfFilter, TextView>()

    /** 当前子 Tab（task-38 / P19）。 */
    private var currentTab: ShelfTab = ShelfTab.SHELF
    private val tabViews = LinkedHashMap<ShelfTab, TextView>()

    /** 历史子 Tab 数据（本机阅读历史投影）。 */
    private var historyItems: List<BookshelfItem> = emptyList()

    /** 收藏子 Tab 数据（本机关注投影）。 */
    private var favoriteItems: List<BookshelfItem> = emptyList()

    /** 历史/收藏子 Tab 的 loading/error（与书架 Flow 分离）。 */
    private var tabLoading: Boolean = false
    private var tabError: Boolean = false

    private lateinit var headerContainer: FrameLayout
    private lateinit var normalHeader: View
    private lateinit var editHeader: View
    private lateinit var chipsRow: View
    private lateinit var selectAllLabel: TextView
    private lateinit var selectedCountLabel: TextView
    private lateinit var grid: RecyclerView
    private lateinit var adapter: ShelfGridAdapter
    private lateinit var emptyView: View
    private lateinit var emptyColumn: LinearLayout
    private lateinit var emptyHintLabel: TextView
    private lateinit var errorView: View
    private lateinit var loadingView: View
    private lateinit var bottomBar: View
    private lateinit var auxContainer: LinearLayout
    private lateinit var loginBar: View
    private lateinit var todayRow: View
    private lateinit var todayLabel: TextView
    private lateinit var circleView: View

    /** 空态「为你推荐」区块（task-43 / P24，P23-N-05 最小实现）。 */
    private lateinit var recommendView: ShelfRecommendView
    private var recommendCards: List<ShelfRecommendCard> = emptyList()
    private var recommendJob: Job? = null

    /** 当前子 Tab 对应的网格数据（书架=筛选后；历史=历史投影；收藏=关注投影）。 */
    private val adapterItems: List<BookshelfItem>
        get() = when (currentTab) {
            ShelfTab.SHELF -> displayedShelfItems
            ShelfTab.HISTORY -> if (filter == ShelfFilter.ALL || filter == ShelfFilter.READING) historyItems else emptyList()
            ShelfTab.FAVORITE -> favoriteItems
            ShelfTab.CIRCLE -> emptyList()
        }

    /** 当前筛选后的书架列表（网格/空态/全选都以此为准）。 */
    private val displayedShelfItems: List<BookshelfItem>
        get() = ShelfFilterPolicy.apply(items, filter)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = ShellServices.data?.shelfRepository
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val context = requireContext()
        val root = FrameLayout(context).apply { setBackgroundColor(AppSkin.shelfPageBackground()) }
        val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

        headerContainer = FrameLayout(context)
        normalHeader = buildNormalHeader(context)
        editHeader = buildEditHeader(context)
        editHeader.visibility = View.GONE
        headerContainer.addView(
            normalHeader,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )
        headerContainer.addView(
            editHeader,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )
        column.addView(
            headerContainer,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                context.dp(ShelfMetrics.HEADER_HEIGHT_NORMAL_DP)
            )
        )

        // 登录条 + 今日已读（原版 014 未登录态；只在「书架」子 Tab 显示）。
        auxContainer = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        loginBar = buildLoginBar(context)
        todayRow = buildTodayRow(context)
        auxContainer.addView(
            loginBar,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                context.dp(ShelfMetrics.LOGIN_BAR_HEIGHT_DP)
            ).apply { topMargin = context.dp(ShelfMetrics.LOGIN_BAR_TOP_GAP_DP) }
        )
        auxContainer.addView(
            todayRow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                context.dp(ShelfMetrics.TODAY_READ_ROW_DP)
            )
        )
        column.addView(auxContainer)

        val body = FrameLayout(context)
        adapter = ShelfGridAdapter(
            onItemClick = ::onItemClick,
            onItemLongClick = ::onItemLongClick
        )
        grid = RecyclerView(context).apply {
            layoutManager = GridLayoutManager(context, ShelfMetrics.GRID_COLUMNS)
            this.adapter = this@ShelfFragment.adapter
            // task-26 / ACC-009：书架页底色对齐原版实测 #FFFFFF（V-SHELF-01）。
            setBackgroundColor(AppSkin.shelfPageBackground())
            clipToPadding = false
            setPaddingDp(
                ShelfMetrics.GRID_PAGE_H_DP,
                ShelfMetrics.ITEM_GAP_DP,
                ShelfMetrics.GRID_PAGE_H_DP,
                Tokens.Dimens.SPACE_16
            )
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        body.addView(grid)
        loadingView = buildLoadingView(context)
        emptyView = buildEmptyView(context)
        errorView = buildErrorView(context)
        circleView = buildCircleView(context)
        body.addView(loadingView)
        body.addView(emptyView)
        body.addView(errorView)
        body.addView(circleView)
        column.addView(body, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        bottomBar = buildBottomBar(context)
        bottomBar.visibility = View.GONE
        column.addView(
            bottomBar,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, context.dp(ShelfMetrics.BOTTOM_BAR_HEIGHT_DP))
        )
        root.addView(column)
        return root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (repository == null) {
            loading = false
            hasError = true
            render()
            return
        }
        render()
        observeShelf()
    }

    override fun onResume() {
        super.onResume()
        refreshTodayRead()
        // 从阅读器返回后，历史子 Tab 需要刷新（本机 reading_history 已更新）。
        if (currentTab == ShelfTab.HISTORY) loadHistory()
        if (currentTab == ShelfTab.FAVORITE) loadFavorites()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        // 离开书架 Tab 时必须恢复外壳底栏，否则多选态隐藏后切走会「无底栏可用」。
        if (hidden) {
            ShellServices.setBottomBarVisible(true)
        } else if (editMode && currentTab == ShelfTab.SHELF) {
            ShellServices.setBottomBarVisible(false)
        }
    }

    override fun onDestroyView() {
        // 离开书架（或宿主销毁）时恢复外壳底栏可见性（ACC-012 ⑦）。
        ShellServices.setBottomBarVisible(true)
        shelfJob?.cancel()
        shelfJob = null
        tabJob?.cancel()
        tabJob = null
        recommendJob?.cancel()
        recommendJob = null
        super.onDestroyView()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    // ---------------------------------------------------------------------
    // header / 状态视图
    // ---------------------------------------------------------------------

    /**
     * 常规 header（task-28 / V-SHELF-03 + task-38 / P19 + task-40 / P21）：标题子 Tab 行 30dp
     * + 筛选 chips 行 49dp。
     *
     * 原版 014/053 实测：`书架 历史 收藏 圈子` 行 + 右侧**搜索图标 + ⋮** +
     * `全部 阅读 听书 短剧 … 筛选 | 编辑` 行。
     * - P19 把 3 个子 Tab 改为真实切换；
     * - P21（B-08 / VS-P3-10 收口）：子 Tab 文本去掉 12dp 内边距、改为 16dp 间隔（原版
     *   x42/178/304/430、pitch 126px），右侧「搜索 / 筛选∨」文字替换为
     *   **搜索图标 24dp + ⋮ 24dp**（原版 `iv_bookshelf_search [880,79][943,142]`、
     *   `iv_bookshelf_more [964,79][1027,142]`）；筛选/编辑仍保留在 chips 行。
     */
    private fun buildNormalHeader(context: Context): View {
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPaddingDp(ShelfHeaderSpec.TAB_START_PADDING_DP, 0, ShelfHeaderSpec.ICON_RIGHT_MARGIN_DP, 0)
            background = headerGradient()
        }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        ShelfTab.DISPLAY_ORDER.forEach { tab ->
            val label = context.textView(
                tab.label,
                Tokens.TypeSizes.SIZE_16,
                AppSkin.secondaryText()
            ).apply {
                isClickable = true
                setOnClickListener { selectTab(tab) }
            }
            tabViews[tab] = label
            row.addView(
                label,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.MATCH_PARENT
                ).apply { marginEnd = context.dp(ShelfHeaderSpec.TAB_GAP_DP) }
            )
        }
        row.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        val searchIcon = ShelfSearchIconView(context).apply {
            isClickable = true
            contentDescription = ShelfStrings.SEARCH
            setOnClickListener { ShellServices.navigator.openSearch(from = "shelf") }
        }
        row.addView(
            searchIcon,
            LinearLayout.LayoutParams(
                context.dp(ShelfHeaderSpec.ICON_SIZE_DP),
                context.dp(ShelfHeaderSpec.ICON_SIZE_DP)
            ).apply {
                marginEnd = context.dp(ShelfHeaderSpec.ICON_GAP_DP)
                // 原版图标 ink 中心 y107.5，比子 Tab 文本中心 y100 低 7.5px（014 帧实测）→ 下移 4dp。
                topMargin = context.dp(ShelfHeaderSpec.ICON_TOP_OFFSET_DP)
            }
        )
        val moreIcon = ShelfMoreIconView(context).apply {
            isClickable = true
            contentDescription = ShelfStrings.MORE_MENU_TITLE
            setOnClickListener { showMoreMenu() }
        }
        row.addView(
            moreIcon,
            LinearLayout.LayoutParams(
                context.dp(ShelfHeaderSpec.ICON_SIZE_DP),
                context.dp(ShelfHeaderSpec.ICON_SIZE_DP)
            ).apply { topMargin = context.dp(ShelfHeaderSpec.ICON_TOP_OFFSET_DP) }
        )
        column.addView(
            row,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                context.dp(ShelfMetrics.HEADER_TITLE_ROW_DP)
            )
        )
        chipsRow = buildChipsRow(context)
        column.addView(
            chipsRow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                context.dp(ShelfMetrics.HEADER_CHIPS_ROW_DP)
            )
        )
        return column
    }

    /**
     * 标题行「⋮」溢出菜单（task-40 / P21，B-08 / VS-P3-10）。
     *
     * 原版 ⋮ 的菜单内容未采集（`research` 无展开帧）→ 只放**真实可用**的两项：
     * - 编辑（多选）：进入既有长按多选态（真实）；
     * - 筛选：与 chips 行「筛选」同一说明（展开态未采集，明确提示不假做）。
     */
    private fun showMoreMenu() {
        val context = context ?: return
        AlertDialog.Builder(context)
            .setTitle(ShelfStrings.MORE_MENU_TITLE)
            .setItems(
                arrayOf(ShelfStrings.MORE_MENU_EDIT, ShelfStrings.MORE_MENU_FILTER)
            ) { _, which ->
                when (which) {
                    0 -> {
                        if (!editMode) {
                            editMode = true
                            selection.enter(null)
                            render()
                        }
                    }
                    else -> context.toast(ShelfStrings.FILTER_UNIMPLEMENTED)
                }
            }
            .show()
    }

    /**
     * 登录条（task-38 / P19，原版 014 未登录态实测）：
     * 淡绿底 `#F3F4EC` + 人像图标 + 「登录即可永久保存书架和浏览历史」+ 橙色「去登录 ›」。
     *
     * 行为：点击 → **登录占位弹窗**（原版登录需服务端账号，范围外 D-05），明确说明不可真正登录，
     * 本机数据照常使用 —— 不是假按钮。
     */
    private fun buildLoginBar(context: Context): View {
        val bar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = context.rounded(AppSkin.bannerLogin(), 8)
            setPaddingDp(12, 0, 12, 0)
            isClickable = true
            setOnClickListener { showLoginPlaceholder() }
        }
        bar.addView(
            ShelfPersonIconView(context),
            LinearLayout.LayoutParams(context.dp(20), context.dp(20))
        )
        bar.addView(
            context.textView(ShelfStrings.LOGIN_BAR_TEXT, Tokens.TypeSizes.SIZE_14, AppSkin.primaryText()).apply {
                setPaddingDp(left = 8)
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        val action = context.textView(
            "${ShelfStrings.LOGIN_ACTION} ›",
            Tokens.TypeSizes.SIZE_16,
            Tokens.Colors.BRAND_ORANGE,
            bold = true
        ).apply {
            isClickable = true
            setOnClickListener { showLoginPlaceholder() }
        }
        bar.addView(action)
        // 左右各留 16dp 页边距（与标题行对齐）。
        return FrameLayout(context).apply {
            setPaddingDp(ShelfMetrics.PAGE_H_DP, 0, ShelfMetrics.PAGE_H_DP, 0)
            addView(
                bar,
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            )
        }
    }

    /** 今日已读行（原版 014「今日已读0分钟」浅灰胶囊 + 右侧「筛选∨」；复刻筛选已在 chips 行）。 */
    private fun buildTodayRow(context: Context): View {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPaddingDp(ShelfMetrics.PAGE_H_DP, 0, ShelfMetrics.PAGE_H_DP, 0)
        }
        todayLabel = context.textView(
            ShelfTabPolicy.todayReadLabel(0),
            Tokens.TypeSizes.SIZE_12,
            AppSkin.secondaryText()
        ).apply {
            gravity = Gravity.CENTER
            setPaddingDp(10, 0, 10, 0)
            background = context.rounded(AppSkin.neutralIconBoxBackground(), ShelfMetrics.TODAY_READ_HEIGHT_DP / 2)
        }
        val pillWrap = FrameLayout(context).apply {
            addView(
                todayLabel,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    context.dp(ShelfMetrics.TODAY_READ_HEIGHT_DP)
                )
            )
        }
        row.addView(
            pillWrap,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT)
        )
        return row
    }

    /**
     * 常规 header 背景：浅绿白竖向渐变（task-34 / P15）。
     *
     * 原版 053/014 实测 `x=540` 竖扫：y0 `#F6FCF2` → y140 `#F5FEF3` → y260 `#F9FFF9`，
     * 到网格顶（y≈282）收成白色；即状态栏/标题行/chips 行共享同一「页面顶部浅绿渐变」
     * （`AppSkin.shellTopColor("SHELF")` = `#F4FEF2`）。夜间保持单色页面底。
     */
    private fun headerGradient(): GradientDrawable {
        val colors = if (AppSkin.isDark()) {
            intArrayOf(AppSkin.pageBackground(), AppSkin.pageBackground())
        } else {
            intArrayOf(AppSkin.shellTopColor("SHELF"), AppSkin.shelfPageBackground())
        }
        return GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors)
    }

    /** 筛选 chips 行：全部/阅读/听书/短剧（选中橙字 + `#FEEBDB` 底）+ 右侧「筛选 | 编辑」。 */
    private fun buildChipsRow(context: Context): View {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        ShelfFilter.DISPLAY_ORDER.forEach { item ->
            val chip = context.textView(
                item.label,
                Tokens.TypeSizes.SIZE_14,
                AppSkin.primaryText()
            ).apply {
                gravity = Gravity.CENTER
                isClickable = true
                setPaddingDp(left = 14, right = 14)
                setOnClickListener {
                    if (filter == item) return@setOnClickListener
                    filter = item
                    render()
                }
            }
            filterViews[item] = chip
            row.addView(
                chip,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    context.dp(ShelfMetrics.CHIP_HEIGHT_DP)
                ).apply { marginEnd = context.dp(8) }
            )
        }
        row.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        row.addView(
            context.textView("筛选", Tokens.TypeSizes.SIZE_14, AppSkin.secondaryText()).apply {
                isClickable = true
                setOnClickListener { context.toast(ShelfStrings.FILTER_UNIMPLEMENTED) }
            }
        )
        row.addView(
            context.textView("｜", Tokens.TypeSizes.SIZE_14, AppSkin.tertiaryText()).apply {
                setPaddingDp(left = 8, right = 8)
            }
        )
        row.addView(
            context.textView("编辑", Tokens.TypeSizes.SIZE_14, AppSkin.primaryText()).apply {
                isClickable = true
                setOnClickListener {
                    // 编辑 = 进入既有长按多选态（真实可用；无选中时与长按一致）。
                    if (!editMode) {
                        editMode = true
                        selection.enter(null)
                        render()
                    }
                }
            }
        )
        return row
    }

    /** 刷新 chips 选中态（选中橙字 + 橙浅底胶囊）。 */
    private fun renderChips() {
        val context = context ?: return
        filterViews.forEach { (item, view) ->
            val selected = item == filter
            view.setTextColor(if (selected) Tokens.Colors.BRAND_ORANGE else AppSkin.primaryText())
            view.setTypeface(
                if (selected) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
            )
            view.background = if (selected) {
                context.rounded(AppSkin.shelfChipSelectedBackground(), ShelfMetrics.CHIP_HEIGHT_DP / 2)
            } else {
                context.rounded(AppSkin.pageBackground(), ShelfMetrics.CHIP_HEIGHT_DP / 2)
            }
        }
    }

    /** 刷新子 Tab 选中态（原版 014：选中文案 18sp Bold 主色，其余 16sp `#999`）。 */
    private fun renderTabs() {
        tabViews.forEach { (tab, view) ->
            val selected = tab == currentTab
            view.setTextColor(if (selected) AppSkin.primaryText() else AppSkin.secondaryText())
            view.setTextSize(
                android.util.TypedValue.COMPLEX_UNIT_SP,
                if (selected) Tokens.TypeSizes.SIZE_18.toFloat() else Tokens.TypeSizes.SIZE_16.toFloat()
            )
            view.setTypeface(
                if (selected) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
            )
        }
    }

    private fun buildEditHeader(context: Context): View {
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPaddingDp(ShelfMetrics.PAGE_H_DP, 0, ShelfMetrics.PAGE_H_DP, 0)
        }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        selectAllLabel = context.textView(
            ShelfStrings.SELECT_ALL,
            Tokens.TypeSizes.SIZE_14,
            AppSkin.primaryText()
        ).apply {
            setPaddingDp(top = 12, bottom = 12)
            isClickable = true
            setOnClickListener { toggleSelectAll() }
        }
        row.addView(selectAllLabel)
        row.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        val done = context.textView(ShelfStrings.DONE, Tokens.TypeSizes.SIZE_14, Tokens.Colors.BRAND_ORANGE).apply {
            setPaddingDp(top = 12, bottom = 12)
            isClickable = true
            setOnClickListener { exitEditMode() }
        }
        row.addView(done)
        column.addView(
            row,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, context.dp(44))
        )
        selectedCountLabel = context.textView(
            ShelfStrings.selectedCount(0),
            Tokens.TypeSizes.SIZE_14,
            AppSkin.secondaryText()
        )
        column.addView(
            selectedCountLabel,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, context.dp(34))
        )
        return column
    }

    private fun buildLoadingView(context: Context): View {
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        column.addView(ProgressBar(context), LinearLayout.LayoutParams(context.dp(32), context.dp(32)))
        column.addView(
            context.textView(ShelfStrings.LOADING, Tokens.TypeSizes.SIZE_14, AppSkin.secondaryText()).apply {
                gravity = Gravity.CENTER
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = context.dp(12)
            }
        )
        return column
    }

    /**
     * 空态（task-40 / P21，VS-P3-11 / B-09；原版 014 实测）。
     *
     * 原版：文字「书架暂无书籍」y639–673 + 两枚 268×95px 胶囊按钮 [244,733][512,828] /
     * [568,733][836,828]（「从本机导入」浅灰底黑字 / 「去书城找书」品牌橙底白字）。
     * 复刻此前：整块垂直居中（文字落 y1158，下移 519px）、仅一个 40dp 按钮。
     *
     * 现实现：外层 [emptyView] 铺满内容区，内层 [emptyColumn] 在「书架」子 Tab 锚定到内容区顶
     * （[ShelfEmptySpec.CONTENT_TOP_OFFSET_DP]），历史/收藏/圈子空态仍居中（原版未采集）。
     * 两枚按钮均**不是假按钮**：去书城真实跳书城；从本机导入给明确的 D-10 范围说明。
     */
    private fun buildEmptyView(context: Context): View {
        emptyColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        emptyHintLabel = context.textView(
            ShelfStrings.EMPTY_HINT,
            Tokens.TypeSizes.SIZE_14,
            AppSkin.secondaryText()
        ).apply {
            gravity = Gravity.CENTER
        }
        emptyColumn.addView(emptyHintLabel)
        val buttons = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val importButton = context.textView(
            ShelfStrings.IMPORT_LOCAL,
            Tokens.TypeSizes.SIZE_14,
            AppSkin.primaryText()
        ).apply {
            gravity = Gravity.CENTER
            background = context.rounded(0xFFF2F2F2.toInt(), ShelfEmptySpec.BUTTON_HEIGHT_DP / 2)
            isClickable = true
            setOnClickListener { context.toast(ShelfStrings.IMPORT_LOCAL_UNIMPLEMENTED) }
        }
        buttons.addView(
            importButton,
            LinearLayout.LayoutParams(
                context.dp(ShelfEmptySpec.BUTTON_WIDTH_DP),
                context.dp(ShelfEmptySpec.BUTTON_HEIGHT_DP)
            ).apply { marginEnd = context.dp(ShelfEmptySpec.BUTTON_GAP_DP) }
        )
        val storeButton = context.textView(
            ShelfStrings.GO_BOOKSTORE,
            Tokens.TypeSizes.SIZE_14,
            Tokens.Colors.BADGE_HOT_TEXT,
            bold = true
        ).apply {
            gravity = Gravity.CENTER
            background = context.rounded(
                Tokens.Colors.BRAND_ORANGE,
                ShelfEmptySpec.BUTTON_HEIGHT_DP / 2
            )
            isClickable = true
            setOnClickListener { ShellServices.navigator.openHome() }
        }
        buttons.addView(
            storeButton,
            LinearLayout.LayoutParams(
                // P23-N-04 更正：原版橙按钮**帧像素** 281px（107dp），不是 UI 树口径的 268px。
                context.dp(ShelfEmptySpec.ORANGE_BUTTON_WIDTH_DP),
                context.dp(ShelfEmptySpec.BUTTON_HEIGHT_DP)
            )
        )
        emptyColumn.addView(
            buttons,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = context.dp(ShelfEmptySpec.TEXT_BUTTON_GAP_DP) }
        )
        // task-43 / P24（P23-N-05）：空态外层改为可滚动容器——书架空态下方接「为你推荐」双列
        // feed（原版 014 可滚动）；内容至少铺满视口，历史/收藏/圈子空态仍按居中口径。
        val content = FrameLayout(context).apply {
            addView(emptyColumn)
            recommendView = ShelfRecommendView(context).apply { visibility = View.GONE }
            addView(
                recommendView,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL }
            )
        }
        if (recommendCards.isNotEmpty()) bindRecommendCards()
        emptyView = object : ScrollView(context) {
            override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
                super.onSizeChanged(w, h, oldw, oldh)
                // 空态居中口径：内容最小高度 = 视口高度（否则 CENTER 重力在 wrap 容器里失效）。
                content.minimumHeight = h
            }
        }.apply {
            visibility = View.GONE
            isFillViewport = true
            // 原版 014 书架空态滚动时无可见滚动条（设备帧 x1069–1079 无深色条）。
            isVerticalScrollBarEnabled = false
            addView(
                content,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }
        return emptyView
    }

    /**
     * 空态定位：书架子 Tab 锚定内容区顶（原版 014 空态在登录条/今日已读之后，y639）；
     * 历史/收藏/圈子保持居中（原版未采集，不臆造）。
     *
     * task-43 / P24：书架空态还要把「为你推荐」区块放在空态列下方
     * （原版按钮行底 827 → 标题行顶 ≈1037，间距 80dp，见 [ShelfRecommendSpec.SECTION_TOP_GAP_DP]）。
     */
    private fun layoutEmptyView() {
        if (!::emptyColumn.isInitialized || !::recommendView.isInitialized) return
        val context = context ?: return
        val params = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        )
        if (currentTab == ShelfTab.SHELF && !editMode) {
            params.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            params.topMargin = context.dp(ShelfEmptySpec.CONTENT_TOP_OFFSET_DP)
        } else {
            params.gravity = Gravity.CENTER
        }
        emptyColumn.layoutParams = params
        emptyColumn.requestLayout()
        // 推荐区块的 topMargin 依赖空态列的实测高度（字体缩放下高度不同），layout 后再定位。
        emptyColumn.post {
            if (!isAdded || recommendView.visibility != View.VISIBLE) return@post
            val recParams = recommendView.layoutParams as? FrameLayout.LayoutParams ?: return@post
            val top = context.dp(ShelfEmptySpec.CONTENT_TOP_OFFSET_DP) +
                emptyColumn.height +
                context.dp(ShelfRecommendSpec.SECTION_TOP_GAP_DP)
            if (recParams.topMargin != top) {
                recParams.topMargin = top
                recommendView.layoutParams = recParams
            }
        }
    }

    /**
     * 空态「为你推荐」：读**本机 mock 书库**（`BookRepository.getBookList(RECOMMEND)`，
     * 12 本 assets 书）→ 6 张双列卡片；点击进详情（真实路由）。
     *
     * 不接原服务、不复制原版封面素材；榜单名次、「爆款」角标为推断项，见 [ShelfRecommendSpec]。
     * 只加载一次（本地 mock）；为空则保持区块隐藏，不编造条目。
     */
    private fun loadRecommendations() {
        if (recommendCards.isNotEmpty()) {
            bindRecommendCards()
            return
        }
        if (recommendJob?.isActive == true) return
        val repository = ShellServices.data?.bookRepository ?: return
        recommendJob = scope.launch {
            val books = runCatching { repository.getBookList(ListKind.RECOMMEND) }
                .getOrNull()
                .orEmpty()
            recommendCards = ShelfRecommendPolicy.cards(books)
            if (recommendCards.isNotEmpty() && isAdded) {
                bindRecommendCards()
                layoutEmptyView()
            }
        }
    }

    /** 把已加载的推荐卡片绑定到区块（视图重建后也可直接复用缓存数据）。 */
    private fun bindRecommendCards() {
        if (!::recommendView.isInitialized || recommendCards.isEmpty()) return
        recommendView.bind(recommendCards) { bookId ->
            // 推荐位点书 → 阅读器封面态（与首页/榜单/搜索同一入口语义）。
            ShellServices.navigator.openReader(
                ReaderLaunchParams(
                    bookId = bookId,
                    from = "shelf_recommend",
                    source = "shelf_recommend",
                    showCover = true
                )
            )
        }
    }

    /**
     * 错误态（task-38 / P19，对齐 ACC-010 口径）：文案**整宽 + 最多 3 行**（不再被 WRAP_CONTENT
     * 压窄裁切），重试按钮品牌橙底白字；点重试 → loading 至少可见 400ms（`LoadingFeedback`）。
     */
    private fun buildErrorView(context: Context): View {
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPaddingDp(32, 0, 32, 0)
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        column.addView(
            context.textView(ShelfStrings.ERROR_HINT_FULL, Tokens.TypeSizes.SIZE_14, AppSkin.secondaryText()).apply {
                gravity = Gravity.CENTER
                maxLines = 3
                ellipsize = android.text.TextUtils.TruncateAt.END
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )
        column.addView(
            context.solidOrangePill(ShelfStrings.RETRY) { retryActiveTab() },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = context.dp(20)
            }
        )
        return column
    }

    /** 圈子子 Tab：范围说明（不渲染假列表/假按钮）。 */
    private fun buildCircleView(context: Context): View {
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPaddingDp(32, 0, 32, 0)
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        column.addView(
            context.textView(ShelfStrings.CIRCLE_NOTICE, Tokens.TypeSizes.SIZE_14, AppSkin.secondaryText()).apply {
                gravity = Gravity.CENTER
                maxLines = 6
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )
        return column
    }

    private fun buildBottomBar(context: Context): View {
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(AppSkin.cardBackground())
        }
        column.addView(
            View(context).apply { setBackgroundColor(AppSkin.divider()) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, context.dp(0.5f))
        )
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val add = context.textView(ShelfStrings.ADD_TO_SHELF, Tokens.TypeSizes.SIZE_14, AppSkin.primaryText()).apply {
            gravity = Gravity.CENTER
            isClickable = true
            setOnClickListener { addSelectedToShelf() }
        }
        val delete = context.textView(ShelfStrings.DELETE, Tokens.TypeSizes.SIZE_14, 0xFFF64623.toInt()).apply {
            gravity = Gravity.CENTER
            isClickable = true
            setOnClickListener { confirmDelete() }
        }
        row.addView(add, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        row.addView(delete, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        column.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        return column
    }

    /** 登录占位弹窗（明示「未复刻」，不提供任何假登录流程）。 */
    private fun showLoginPlaceholder() {
        val context = context ?: return
        AlertDialog.Builder(context)
            .setTitle(ShelfStrings.LOGIN_DIALOG_TITLE)
            .setMessage(ShelfStrings.LOGIN_DIALOG_MESSAGE)
            .setPositiveButton(ShelfStrings.LOGIN_DIALOG_CONFIRM, null)
            .show()
    }

    // ---------------------------------------------------------------------
    // 数据
    // ---------------------------------------------------------------------

    private fun observeShelf() {
        val repo = repository ?: return
        shelfJob?.cancel()
        shelfJob = scope.launch {
            loading = true
            hasError = false
            loadingShownAtMs = SystemClock.uptimeMillis()
            render()
            try {
                // mock error 场景（验收故障注入）：书架数据源本是本地 Room，正常不会失败；
                // 为验证错误态与重试反馈，沿用项目既有 `key_mock_scenario=error` 约定。
                if (mockErrorEnabled()) {
                    delay(LoadingFeedback.remainingVisibleMs(SystemClock.uptimeMillis() - loadingShownAtMs))
                    loading = false
                    hasError = true
                    render()
                    return@launch
                }
                repo.shelf.collect { list ->
                    items = list
                    loading = false
                    hasError = false
                    pruneSelection()
                    render()
                    loadProgress(displayedShelfItems)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                delay(LoadingFeedback.remainingVisibleMs(SystemClock.uptimeMillis() - loadingShownAtMs))
                loading = false
                hasError = true
                render()
            }
        }
    }

    /** 删除/移出后清理已不存在的选中项；选空则退出多选态恢复常规 header。 */
    private fun pruneSelection() {
        if (!editMode) return
        val existing = items.map { it.bookId }.toSet()
        selection.selectedIds.filterNot { it in existing }.forEach { selection.toggle(it) }
        if (selection.count == 0) {
            editMode = false
            selection.exit()
        }
    }

    /**
     * 历史子 Tab：本机 `reading_history` → 网格（原版 053 历史态即 3 列封面网格）。
     * 书籍投影从 Room `books` 缓存 join（拿真实书名/主色）；缺失时用历史行冗余字段。
     */
    private fun loadHistory() {
        val repo = repository ?: return
        tabJob?.cancel()
        tabJob = scope.launch {
            tabLoading = true
            tabError = false
            loadingShownAtMs = SystemClock.uptimeMillis()
            render()
            try {
                val history = repo.getHistory(HISTORY_LIMIT)
                val cached = cachedBooks(history.map { it.bookId })
                historyItems = ShelfTabItems.fromHistory(history, cached)
                tabLoading = false
                render()
                loadProgress(adapterItems)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                delay(LoadingFeedback.remainingVisibleMs(SystemClock.uptimeMillis() - loadingShownAtMs))
                tabLoading = false
                tabError = true
                render()
            }
        }
    }

    /** 收藏子 Tab：本机关注 id → `books` 缓存投影 → 网格；点进详情。 */
    private fun loadFavorites() {
        tabJob?.cancel()
        tabJob = scope.launch {
            tabLoading = true
            tabError = false
            loadingShownAtMs = SystemClock.uptimeMillis()
            render()
            try {
                val ids = ShellServices.followRepository?.followedBookIds().orEmpty()
                val cached = cachedBooks(ids.toList())
                favoriteItems = ShelfTabItems.fromFavorites(ids, cached)
                tabLoading = false
                render()
                loadProgress(adapterItems)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                delay(LoadingFeedback.remainingVisibleMs(SystemClock.uptimeMillis() - loadingShownAtMs))
                tabLoading = false
                tabError = true
                render()
            }
        }
    }

    /** 批量取 `books` 投影（保持顺序，缺失项跳过）。 */
    private suspend fun cachedBooks(bookIds: List<String>): Map<String, com.example.novelreplica.core.model.BookSummary> {
        if (bookIds.isEmpty()) return emptyMap()
        val repo = ShellServices.data?.bookRepository ?: return emptyMap()
        val books = runCatching { repo.getCachedBooks(bookIds) }.getOrDefault(emptyList())
        return books.associateBy { it.bookId }
    }

    private fun refreshTodayRead() {
        val seconds = ShellServices.readingTimeRepository?.todaySeconds() ?: 0L
        if (::todayLabel.isInitialized) {
            todayLabel.text = ShelfTabPolicy.todayReadLabel(ReadingTimeStat.minutes(seconds))
        }
    }

    private fun loadProgress(list: List<BookshelfItem>) {
        val progressRepository = ShellServices.data?.progressRepository ?: return
        scope.launch {
            val map = LinkedHashMap<String, Float>()
            list.take(MAX_PROGRESS_BOOKS).forEach { item ->
                runCatching { progressRepository.load(item.bookId) }
                    .getOrNull()
                    ?.let { progress -> map[item.bookId] = progress.totalChapterProgressRate }
            }
            progressByBook = map
            submitAdapter()
        }
    }

    private fun submitAdapter() {
        adapter.submit(
            adapterItems,
            editMode = editMode && currentTab == ShelfTab.SHELF,
            selectedIds = selection.selectedIds.toSet(),
            progressByBook = progressByBook
        )
    }

    /** 点错误态「重试」：按当前子 Tab 重新加载，并保证 loading 至少可见 400ms。 */
    private fun retryActiveTab() {
        when (currentTab) {
            ShelfTab.SHELF -> {
                loading = true
                hasError = false
                render()
                observeShelf()
            }

            ShelfTab.HISTORY -> loadHistory()
            ShelfTab.FAVORITE -> loadFavorites()
            ShelfTab.CIRCLE -> Unit
        }
    }

    /** 是否处于 mock error 验收场景（`app_settings.key_mock_scenario=error`）。 */
    private fun mockErrorEnabled(): Boolean =
        ShellServices.appSettings?.mockScenario?.value == MockScenario.ERROR

    // ---------------------------------------------------------------------
    // 交互
    // ---------------------------------------------------------------------

    /** 切换子 Tab（真实切换；首次进入历史/收藏时懒加载本机数据）。 */
    private fun selectTab(tab: ShelfTab) {
        if (currentTab == tab && !editMode) return
        if (editMode) exitEditMode()
        currentTab = tab
        render()
        when (tab) {
            ShelfTab.SHELF -> refreshTodayRead()
            ShelfTab.HISTORY -> if (historyItems.isEmpty()) loadHistory() else Unit
            ShelfTab.FAVORITE -> loadFavorites()
            ShelfTab.CIRCLE -> Unit
        }
    }

    private fun onItemClick(item: BookshelfItem) {
        if (editMode && currentTab == ShelfTab.SHELF) {
            selection.toggle(item.bookId)
            render()
            return
        }
        when (currentTab) {
            // 收藏子 Tab 点书 → 阅读器封面态（与书架/历史「继续阅读」直入正文区分）。
            ShelfTab.FAVORITE -> ShellServices.navigator.openReader(
                ReaderLaunchParams(
                    bookId = item.bookId,
                    bookName = item.book?.name.orEmpty(),
                    bookCover = item.book?.coverUrl.orEmpty(),
                    from = "shelf_favorite",
                    source = "shelf_favorite",
                    showCover = true
                )
            )
            else -> {
                // 书架/历史点书 = 继续阅读（直入正文，对齐「继续阅读」语义）。
                ShellServices.navigator.openReader(
                    ReaderLaunchParams(
                        bookId = item.bookId,
                        bookName = item.book?.name.orEmpty(),
                        bookCover = item.book?.coverUrl.orEmpty(),
                        from = if (currentTab == ShelfTab.HISTORY) "history" else "shelf",
                        source = if (currentTab == ShelfTab.HISTORY) "history" else "shelf",
                        showCover = false
                    )
                )
            }
        }
    }

    private fun onItemLongClick(item: BookshelfItem) {
        // 历史/收藏不提供多选（原版未采集多选语义）→ 不进入编辑态。
        if (currentTab != ShelfTab.SHELF) return
        if (!editMode) {
            editMode = true
            selection.enter(item.bookId)
        } else {
            selection.toggle(item.bookId)
        }
        render()
    }

    private fun toggleSelectAll() {
        if (!editMode) return
        val ids = displayedShelfItems.map { it.bookId }
        if (selection.isAllSelected(ids)) {
            selection.clearSelection()
        } else {
            selection.selectAll(ids)
        }
        render()
    }

    private fun exitEditMode() {
        editMode = false
        selection.exit()
        render()
    }

    private fun confirmDelete() {
        if (selection.count == 0) {
            context?.toast(ShelfStrings.PICK_FIRST)
            return
        }
        val pending = selection.selectedIds
        ShelfDeleteDialog(requireContext()) {
            performDelete(pending)
        }.show()
    }

    private fun performDelete(selectedIds: List<String>) {
        val repo = repository ?: return
        val plan = ShelfBatchOps.deletionPlan(selectedIds, items.map { it.bookId })
        if (plan.isEmpty) {
            exitEditMode()
            return
        }
        scope.launch {
            plan.removeIds.forEach { bookId ->
                runCatching { repo.removeFromShelf(bookId) }
            }
            // 列表由 `shelf` Flow 刷新；这里只退出多选态（Flow 到达时 pruneSelection 也会兜底）。
            exitEditMode()
        }
    }

    private fun addSelectedToShelf() {
        if (selection.count == 0) {
            context?.toast(ShelfStrings.PICK_FIRST)
            return
        }
        val repo = repository ?: return
        val plan = ShelfBatchOps.addPlan(selection.selectedIds, items.map { it.bookId })
        if (plan.isEmpty()) {
            context?.toast(ShelfStrings.ALREADY_ON_SHELF)
            return
        }
        scope.launch {
            plan.forEach { bookId ->
                runCatching { repo.addToShelf(bookId) }
            }
            context?.toast("已加入 ${plan.size} 本")
        }
    }

    // ---------------------------------------------------------------------
    // 渲染
    // ---------------------------------------------------------------------

    private fun render() {
        val context = context ?: return
        if (!::headerContainer.isInitialized || !::grid.isInitialized) return
        renderTabs()
        renderChips()

        val showedLogin = ShelfTabPolicy.showsLoginBar(currentTab) && !editMode
        val showedToday = ShelfTabPolicy.showsTodayRead(currentTab) && !editMode
        auxContainer.visibility = if (showedLogin || showedToday) View.VISIBLE else View.GONE
        loginBar.visibility = if (showedLogin) View.VISIBLE else View.GONE
        todayRow.visibility = if (showedToday) View.VISIBLE else View.GONE
        chipsRow.visibility = if (ShelfTabPolicy.showsFilters(currentTab) && !editMode) View.VISIBLE else View.GONE
        if (showedToday) refreshTodayRead()

        normalHeader.visibility = if (editMode) View.GONE else View.VISIBLE
        editHeader.visibility = if (editMode) View.VISIBLE else View.GONE
        val headerHeight = ShelfTabPolicy.headerHeightDp(currentTab, editMode)
        (headerContainer.layoutParams as? LinearLayout.LayoutParams)?.let { params ->
            if (params.height != context.dp(headerHeight)) {
                params.height = context.dp(headerHeight)
                headerContainer.layoutParams = params
            }
        }

        val state = activeState()
        val circle = currentTab == ShelfTab.CIRCLE && !editMode
        loadingView.visibility = if (state == ShelfPageState.LOADING && !circle) View.VISIBLE else View.GONE
        emptyView.visibility = if (state == ShelfPageState.EMPTY && !circle) View.VISIBLE else View.GONE
        errorView.visibility = if (state == ShelfPageState.ERROR && !circle) View.VISIBLE else View.GONE
        grid.visibility = if (state == ShelfPageState.CONTENT && !circle) View.VISIBLE else View.GONE
        circleView.visibility = if (circle) View.VISIBLE else View.GONE
        // task-43 / P24（P23-N-05）：书架空态才显示「为你推荐」；历史/收藏/圈子空态不显示
        // （原版这三态未采集，不臆造内容）。
        val showRecommend = state == ShelfPageState.EMPTY && currentTab == ShelfTab.SHELF && !editMode
        recommendView.visibility = if (showRecommend) View.VISIBLE else View.GONE
        if (showRecommend) loadRecommendations()
        bottomBar.visibility = if (editMode && currentTab == ShelfTab.SHELF && state == ShelfPageState.CONTENT) View.VISIBLE else View.GONE
        // ACC-012 ⑦：书架多选态隐藏外壳底部 4 Tab（原版多选态底部只有「加入书架/删除」），
        // 避免点底部误触离开多选（ACC-012 实测曾误触到「我的」）。退出多选/切换 Tab 即恢复。
        ShellServices.setBottomBarVisible(!(editMode && currentTab == ShelfTab.SHELF))
        layoutEmptyView()
        emptyHintLabel.text = ShelfTabPolicy.emptyHint(currentTab, filter)

        val ids = displayedShelfItems.map { it.bookId }
        selectAllLabel.text = selection.selectAllLabel(ids)
        selectedCountLabel.text = ShelfStrings.selectedCount(selection.count)
        submitAdapter()
    }

    /** 当前子 Tab 的三态：书架用 Flow 三态，历史/收藏用自己的 loading/error，圈子不用三态。 */
    private fun activeState(): ShelfPageState {
        val list = adapterItems
        return when (currentTab) {
            ShelfTab.CIRCLE -> ShelfPageState.CONTENT
            ShelfTab.SHELF -> ShelfStates.derive(list, loading, hasError)
            ShelfTab.HISTORY, ShelfTab.FAVORITE -> when {
                tabError -> ShelfPageState.ERROR
                tabLoading && list.isEmpty() -> ShelfPageState.LOADING
                list.isEmpty() -> ShelfPageState.EMPTY
                else -> ShelfPageState.CONTENT
            }
        }
    }

    companion object {
        /** 书架进度最多读取的书籍数（避免首帧大量 suspend 查询）。 */
        const val MAX_PROGRESS_BOOKS: Int = 30

        /** 历史子 Tab 最多展示条数（与 `HistoryActivity` 一致 50）。 */
        const val HISTORY_LIMIT: Int = 50
    }
}
