package com.example.novelreplica.feature.home

import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.StaggeredGridLayoutManager
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin
import com.example.novelreplica.core.util.feedback.LoadingFeedback
import com.example.novelreplica.feature.home.data.HomeDataLoader
import com.example.novelreplica.feature.home.model.CategoryCatalog
import com.example.novelreplica.feature.home.model.HomeAction
import com.example.novelreplica.feature.home.model.HomeChannelTab
import com.example.novelreplica.feature.home.model.HomePhase
import com.example.novelreplica.feature.home.model.HomeReducer
import com.example.novelreplica.feature.home.model.HomeUiState
import com.example.novelreplica.feature.home.ui.ChannelFeedView
import com.example.novelreplica.feature.home.ui.HomeFeedAdapter
import com.example.novelreplica.feature.home.ui.HomeStateViews
import com.example.novelreplica.feature.home.ui.NegativeFeedbackSheet
import com.example.novelreplica.feature.home.ui.NovelChannelView
import com.example.novelreplica.feature.home.ui.PullRefreshLayout
import com.example.novelreplica.shell.nav.ReaderLaunchParams
import com.example.novelreplica.feature.home.ui.dpInt
import com.example.novelreplica.shell.ShellServices
import com.example.novelreplica.shell.nav.ShellTab
import com.example.novelreplica.shell.ui.HomeChromeLayout
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * 书城首页（T08）：推荐频道（榜单卡 + 爆款 feed）+ 小说频道 + 其余频道占位。
 *
 * 结构（`pages/01-home-recommend.md`、`visual-spec.md §6`）：
 * - 顶部两行吸顶：搜索行 48dp + 频道行 38dp，由 `:app-shell` 的 [HomeChromeLayout] 提供
 *   （宿主 MainActivity 已消费状态栏 inset，故 `includeStatusBarSpacer=false`，避免 24dp 双计）；
 * - 内容区：推荐榜卡（4+4 双列横滑分页）+ 2 列不等高瀑布爆款 feed；
 * - 四态：加载（四点动画）/ 内容 / 空 / 错误（手动重试）；下拉刷新用四点动画；
 * - tab 与书卡**无 ripple/按压态**；长按书卡 → 负反馈理由层（60% 蒙层）。
 *
 * 数据只走已冻结的 `:core:data` Repository（经 [HomeDataLoader]），mock 场景可切换。
 */
class HomeFragment : Fragment() {

    private val state = MutableStateFlow(HomeUiState())

    private var chrome: HomeChromeLayout? = null
    private lateinit var overlayContainer: FrameLayout
    private lateinit var recommendView: FrameLayout
    private lateinit var novelView: NovelChannelView
    private lateinit var channelFeedView: ChannelFeedView
    private lateinit var pullRefresh: PullRefreshLayout
    private lateinit var recycler: RecyclerView
    private lateinit var feedAdapter: HomeFeedAdapter

    private var applyJob: Job? = null
    private var rankJob: Job? = null
    private var lastChannel: Int = HomeChannelTab.RECOMMEND.index
    private var placeholderChannel: HomeChannelTab? = null

    /** loading 开始时间（`SystemClock.uptimeMillis`），用于「重试 → loading」最短展示（ACC-010）。 */
    private var loadingShownAtMs: Long = 0L

    private val dataLoader: HomeDataLoader?
        get() = ShellServices.data?.bookRepository?.let { HomeDataLoader(it) }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val context = requireContext()
        val chrome = HomeChromeLayout(context, includeStatusBarSpacer = false)
        chrome.onSearchClick = { ShellServices.navigator.openSearch(from = "home") }
        chrome.onCategoryClick = { ShellServices.switchTab(ShellTab.CATEGORY) }
        chrome.onChannelSelected = { index -> onChannelSelected(index) }
        // 「分类」入口计数取自本模块 mock 分类树（原版显示服务端下发计数，复刻本地算）。
        chrome.setCategoryCount(CategoryCatalog.totalCategoryCount())

        val root = FrameLayout(context)
        chrome.contentContainer.addView(
            root,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        buildContent(root)
        this.chrome = chrome
        return chrome
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                state.collect { render(it) }
            }
        }
        load(initial = true)
    }

    private fun buildContent(root: FrameLayout) {
        val context = requireContext()
        // 推荐频道：下拉刷新容器 + 2 列瀑布 RecyclerView（榜单卡为 full-span 首项）。
        recommendView = FrameLayout(context).apply { setBackgroundColor(AppSkin.pageBackground()) }
        pullRefresh = PullRefreshLayout(context).apply {
            onRefresh = { load(initial = false) }
        }
        recycler = RecyclerView(context).apply {
            layoutManager = StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL).apply {
                gapStrategy = StaggeredGridLayoutManager.GAP_HANDLING_NONE
            }
            itemAnimator = null
            setBackgroundColor(AppSkin.pageBackground())
            clipToPadding = false
            addItemDecoration(HomeFeedAdapter.feedSpacing(context))
        }
        feedAdapter = HomeFeedAdapter(
            onRankTabSelected = { index -> selectRankTab(index) },
            onOpenFullRank = {
                val tab = state.value.rankTabs.getOrNull(state.value.selectedRankTab)
                ShellServices.navigator.openRankFull(tab?.tabId ?: "recommend")
            },
            onBookClick = { book -> openBook(book) },
            onBookLongClick = { book -> showNegativeFeedback(book) }
        )
        recycler.adapter = feedAdapter
        pullRefresh.setContent(recycler)
        recommendView.addView(
            pullRefresh,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        root.addView(
            recommendView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        // 小说频道（有实测证据的第二个频道）：筛选 chips + 双列书卡。
        novelView = NovelChannelView(context).apply {
            onBookClick = { book -> openBook(book) }
            onBookLongClick = { book -> showNegativeFeedback(book) }
            visibility = View.GONE
        }
        root.addView(
            novelView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        // task-24 / ACC-003：其余 6 个频道改为"有内容的最小页面"（频道书单），不再是整页占位。
        channelFeedView = ChannelFeedView(context).apply {
            visibility = View.GONE
            onBookClick = { bookId ->
                state.value.feed.firstOrNull { it.bookId == bookId }?.let { openBook(it) }
            }
        }
        root.addView(
            channelFeedView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        overlayContainer = FrameLayout(context)
        root.addView(
            overlayContainer,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
    }

    // ------------------------------------------------------------------
    // 数据
    // ------------------------------------------------------------------

    private fun load(initial: Boolean) {
        val loader = dataLoader
        if (loader == null) {
            state.value = HomeReducer.reduce(
                state.value,
                HomeAction.Failed("数据服务未就绪（ShellServices 未装配）")
            )
            return
        }
        state.value = HomeReducer.reduce(
            state.value,
            if (initial) HomeAction.LoadStarted else HomeAction.RefreshStarted
        )
        if (initial) loadingShownAtMs = SystemClock.uptimeMillis()
        applyJob?.cancel()
        applyJob = viewLifecycleOwner.lifecycleScope.launch {
            try {
                val result = loader.loadHome()
                state.value = HomeReducer.reduce(
                    state.value,
                    HomeAction.Loaded(result.rankTabs, result.rankPages, result.feed)
                )
                applyContent(result.rankTabs, result.rankPages, result.feed)
            } catch (e: CancellationException) {
                throw e
            } catch (error: Exception) {
                // ACC-010：mock error 场景下失败是毫秒级返回的，旧实现 loading 只闪 1–2 帧，
                // 视觉上等同「点重试没反应」。这里补足最短 loading 展示，再落到错误态。
                if (initial) {
                    delay(
                        LoadingFeedback.remainingVisibleMs(
                            SystemClock.uptimeMillis() - loadingShownAtMs
                        )
                    )
                }
                Log.w(TAG, "首页数据加载失败", error)
                state.value = HomeReducer.reduce(
                    state.value,
                    HomeAction.Failed(error.message ?: HomeReducer.DEFAULT_ERROR_MESSAGE)
                )
            }
        }
    }

    private fun applyContent(
        tabs: List<com.example.novelreplica.core.model.RankTab>,
        pages: List<com.example.novelreplica.core.model.RankPage>,
        feed: List<BookSummary>
    ) {
        val rankByBookId = pages
            .flatMap { it.items }
            .mapNotNull { item -> item.book?.let { it.bookId to item.rank } }
            .toMap()
        feedAdapter.submit(
            HomeFeedAdapter.buildItems(feed, rankByBookId, tabs, pages, state.value.selectedRankTab),
            feed.associateBy { it.bookId }
        )
        novelView.bindBooks(feed)
    }

    private fun selectRankTab(index: Int) {
        val current = state.value
        val tab = current.rankTabs.getOrNull(index) ?: return
        state.value = HomeReducer.reduce(current, HomeAction.RankTabSelected(index))
        val loader = dataLoader ?: return
        rankJob?.cancel()
        rankJob = viewLifecycleOwner.lifecycleScope.launch {
            runCatching { loader.loadRank(tab.tabId) }
                .onSuccess { pages ->
                    state.value = HomeReducer.reduce(state.value, HomeAction.RankLoaded(pages))
                    feedAdapter.submitRankPages(
                        state.value.rankTabs,
                        pages,
                        state.value.selectedRankTab
                    )
                }
                .onFailure { error ->
                    Log.w(TAG, "榜单加载失败", error)
                    state.value = HomeReducer.reduce(
                        state.value,
                        HomeAction.Failed(error.message ?: HomeReducer.DEFAULT_ERROR_MESSAGE)
                    )
                }
        }
    }

    private fun onChannelSelected(index: Int) {
        state.value = HomeReducer.reduce(state.value, HomeAction.ChannelSelected(index))
    }

    // ------------------------------------------------------------------
    // 渲染
    // ------------------------------------------------------------------

    private fun render(uiState: HomeUiState) {
        chrome?.let { chrome ->
            if (lastChannel != uiState.selectedChannel) {
                lastChannel = uiState.selectedChannel
                chrome.setChannels(
                    HomeChannelTab.ALL.map { it.title },
                    uiState.selectedChannel
                )
            }
        }
        val channel = HomeChannelTab.fromIndex(uiState.selectedChannel)
        renderChannel(channel, uiState)
        renderOverlay(uiState)
        pullRefresh.setRefreshing(uiState.refreshing)
    }

    private fun renderChannel(channel: HomeChannelTab, uiState: HomeUiState) {
        if (!channel.implemented) {
            recommendView.visibility = View.GONE
            novelView.visibility = View.GONE
            if (placeholderChannel != channel) {
                placeholderChannel = channel
                // 频道书单最小页：按频道关键词软匹配 mock feed；无命中兜底全部书。
                channelFeedView.bind(channel.title, uiState.feed)
            }
            channelFeedView.visibility = View.VISIBLE
            return
        }
        channelFeedView.visibility = View.GONE
        placeholderChannel = null
        val contentVisible = uiState.phase == HomePhase.CONTENT
        recommendView.visibility =
            if (channel == HomeChannelTab.RECOMMEND && contentVisible) View.VISIBLE else View.GONE
        novelView.visibility =
            if (channel == HomeChannelTab.NOVEL && contentVisible) View.VISIBLE else View.GONE
    }

    private fun renderOverlay(uiState: HomeUiState) {
        overlayContainer.removeAllViews()
        val context = requireContext()
        val overlay: View? = when (uiState.phase) {
            HomePhase.LOADING -> HomeStateViews.loading(context)
            HomePhase.ERROR -> HomeStateViews.error(
                context,
                uiState.errorMessage ?: HomeReducer.DEFAULT_ERROR_MESSAGE
            ) { load(initial = true) }

            HomePhase.EMPTY -> HomeStateViews.empty(context) { load(initial = true) }
            HomePhase.CONTENT -> null
        }
        if (overlay != null) {
            overlayContainer.addView(
                overlay,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
        }
    }

    // ------------------------------------------------------------------
    // 交互
    // ------------------------------------------------------------------

    private fun openBook(book: BookSummary) {
        // 原版点书卡直接进 ReaderActivity 的「扉页(=详情)」：现在由 ReaderActivity 的
        // MODE_COVER 承载（封面页 + 阅读菜单），左滑进入正文，返回栈不新增独立详情页。
        ShellServices.navigator.openReader(
            ReaderLaunchParams(
                bookId = book.bookId,
                bookName = book.name,
                bookCover = book.coverUrl,
                from = "home",
                source = "home",
                showCover = true
            )
        )
    }

    private fun showNegativeFeedback(book: BookSummary) {
        val sheet = NegativeFeedbackSheet(requireContext())
        sheet.onSubmitted = { reasons ->
            // 复刻无服务端负反馈接口：仅本地日志，便于验收时确认 8 个理由的选择链路。
            Log.d(TAG, "负反馈 book=${book.bookId} reasons=$reasons")
        }
        sheet.show()
    }

    override fun onDestroyView() {
        applyJob?.cancel()
        rankJob?.cancel()
        applyJob = null
        rankJob = null
        chrome = null
        super.onDestroyView()
    }

    companion object {
        private const val TAG: String = "HomeFragment"

        /** 首页卡片宽度（189.7dp，供验收断言/文档引用；实际由 2 列 + 间距决定）。 */
        const val FEED_CARD_WIDTH_DP: Double = 189.7
    }
}
