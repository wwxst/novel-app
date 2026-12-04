package com.example.novelreplica.feature.search

import android.content.Context
import android.graphics.Typeface
import android.os.Bundle
import android.os.SystemClock
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.novelreplica.core.data.api.SearchRepository
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.SearchHistory
import com.example.novelreplica.core.net.api.ApiException
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin
import com.example.novelreplica.core.util.feedback.LoadingFeedback
import com.example.novelreplica.shell.ShellServices
import com.example.novelreplica.shell.nav.ReplicaExtras
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 搜索页（T09；`pages/06-search.md`）。
 *
 * 单 Activity 承载「入口页 / 输入联想 / 结果页 / 空结果 / 错误」5 种形态，
 * 与原版 `FanqieSearchActivity` 一致（BACK 在结果页先回入口页，再退出，见
 * `pages/10-navigation-and-state.md §4`）。
 *
 * 数据：`ShellServices.data.searchRepository`（`:core:data` 冻结接口，搜索即写历史）。
 * 搜索历史上限 20 / 去重 / 持久化由 repository 落 Room；[SearchHistoryPolicy] 只做 UI 侧
 * 乐观合并（规则同源，见其 KDoc）。
 *
 * 依据与差异：
 * - task-26 / ACC-008：**不再启动预填热词**（旧实现带入 `hotWords.first()`，mock 下恒为「山海」，
 *   被复测判为残留预填词）；只接受 Intent 显式关键词，空则显示 hint；热词以「搜索发现 / 热搜榜」区块呈现，
 *   并补「漫剧榜」区块与结果页分类 Tab（真实按 mock 标签过滤）；
 * - 历史词**长按 = 立即搜索**（`interaction-matrix.md §2.4` 实测），单击 = 回填输入框；
 * - 不做番茄 AI 搜索 banner / 拍照搜（`implementation-plan.md T09` 验收 4 登记范围外）；
 * - 软键盘在模拟器不可见（`visual-spec.md §9`，MuMu 下 `mInputShown=true` 但无键盘窗口）——
 *   因此入口页**不自动 requestFocus/showKeyboard**，否则系统 Back 会先被 IME 吞掉（ACC-new-001）。
 */
class SearchActivity : AppCompatActivity() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val searchRepository: SearchRepository? get() = ShellServices.data?.searchRepository

    private lateinit var root: FrameLayout
    private lateinit var header: LinearLayout
    private lateinit var searchPill: FrameLayout
    private lateinit var searchInput: EditText
    private lateinit var entryScroll: ScrollView
    private lateinit var entryContainer: LinearLayout
    private lateinit var suggestScroll: ScrollView
    private lateinit var suggestContainer: LinearLayout
    private lateinit var resultsView: RecyclerView
    private lateinit var resultAdapter: SearchResultAdapter
    private lateinit var stateContainer: FrameLayout
    private lateinit var resultsContainer: LinearLayout
    private lateinit var resultTabsRow: LinearLayout
    private lateinit var resultEmptyView: TextView

    private var hotWords: List<String> = emptyList()
    private var history: List<SearchHistory> = emptyList()
    private var currentState: SearchUiState = SearchUiState.Entry()
    private var lastKeyword: String = ""
    private var entryLoaded: Boolean = false
    private var suppressTextWatcher: Boolean = false

    /** 入口页双列榜单的「查看更多」展开态（task-29 / P11：真实展开本地 mock 条目）。 */
    private var hotRankExpanded: Boolean = false
    private var dramaRankExpanded: Boolean = false

    /** 当前结果全集（Tab 切换时从这份集合过滤，不重新请求）。 */
    private var currentResultBooks: List<BookSummary> = emptyList()
    private var currentResultTab: SearchResultTab = SearchResultTab.ALL
    private val resultTabViews = mutableListOf<TextView>()

    /** loading 开始时间（task-38 / P19：重试后 loading 最短可见 `LoadingFeedback.MIN_VISIBLE_MS`）。 */
    private var loadingShownAtMs: Long = 0L

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(ShellServices.fontScale?.wrap(newBase) ?: newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        ShellServices.theme?.apply(this)

        root = FrameLayout(this).apply { setBackgroundColor(AppSkin.searchPageBackground()) }
        setContentView(root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            root.setPadding(0, bars.top, 0, 0)
            insets
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        content.addView(buildSearchHeader())
        content.addView(buildBody(), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(content)

        setupInput()
        installBackCallback()
        // 先渲染空入口页（含「加载中…」脚注），避免首帧只有白底 header。
        render(SearchUiState.Entry())
        loadEntry()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    // ---------------------------------------------------------------------
    // 视图搭建
    // ---------------------------------------------------------------------

    private fun buildSearchHeader(): View {
        header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            // task-28 / V-SEARCH-01：入口页白底（017 实测），结果态由 render 切回页底灰。
            setBackgroundColor(AppSkin.searchPageBackground())
            setPaddingDp(left = 10, right = 16)
        }
        val back = textView(SearchMetrics.BACK, Tokens.TypeSizes.SIZE_24, AppSkin.primaryText()).apply {
            gravity = Gravity.CENTER
            isClickable = true
            setOnClickListener { goBackOrExit() }
        }
        header.addView(back, LinearLayout.LayoutParams(dp(32), dp(SearchMetrics.HEADER_HEIGHT_DP)))

        searchPill = FrameLayout(this).apply {
            // task-28 / V-SEARCH-02：原版 017 灰胶囊 #F7F7F7（bbox x115–911），非白底。
            background = rounded(AppSkin.searchInputBackground(), SearchMetrics.SEARCH_PILL_HEIGHT_DP / 2)
        }
        searchInput = EditText(this).apply {
            hint = SearchMetrics.HINT
            setHintTextColor(AppSkin.secondaryText())
            setTextColor(AppSkin.primaryText())
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, Tokens.TypeSizes.SIZE_14.toFloat())
            setBackgroundColor(0x00000000)
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            includeFontPadding = false
            setPadding(dp(14), 0, dp(14), 0)
        }
        searchPill.addView(
            searchInput,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        header.addView(
            searchPill,
            LinearLayout.LayoutParams(0, dp(SearchMetrics.SEARCH_PILL_HEIGHT_DP), 1f).apply {
                marginStart = dp(4)
                marginEnd = dp(8)
            }
        )

        val action = textView(SearchMetrics.SEARCH_ACTION, Tokens.TypeSizes.SIZE_16, Tokens.Colors.BRAND_ORANGE).apply {
            gravity = Gravity.CENTER
            isClickable = true
            setOnClickListener { submitSearch(searchInput.text?.toString().orEmpty()) }
        }
        header.addView(action, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(SearchMetrics.HEADER_HEIGHT_DP)))
        return header
    }

    private fun buildBody(): View {
        val body = FrameLayout(this)

        entryContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            // 区块横向边距自管：底部仍留 24dp。
            setPaddingDp(0, 0, 0, Tokens.Dimens.SPACE_24)
        }
        entryScroll = ScrollView(this).apply {
            isFillViewport = true
            addView(entryContainer, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        body.addView(entryScroll)

        suggestContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPaddingDp(Tokens.Dimens.SPACE_16, Tokens.Dimens.SPACE_8, Tokens.Dimens.SPACE_16, Tokens.Dimens.SPACE_24)
        }
        suggestScroll = ScrollView(this).apply {
            visibility = View.GONE
            addView(suggestContainer, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        body.addView(suggestScroll)

        resultAdapter = SearchResultAdapter { book ->
            // 原版搜索结果 → ReaderActivity 扉页；复刻由阅读器封面态承载。
            ShellServices.navigator.openReader(
                com.example.novelreplica.shell.nav.ReaderLaunchParams(
                    bookId = book.bookId,
                    bookName = book.name,
                    bookCover = book.coverUrl,
                    from = "search",
                    source = "search",
                    showCover = true
                )
            )
        }
        resultsView = RecyclerView(this).apply {
            visibility = View.VISIBLE
            layoutManager = LinearLayoutManager(this@SearchActivity)
            adapter = resultAdapter
            setBackgroundColor(AppSkin.cardBackground())
            clipToPadding = false
            setPaddingDp(Tokens.Dimens.SPACE_16, Tokens.Dimens.SPACE_12, Tokens.Dimens.SPACE_16, Tokens.Dimens.SPACE_24)
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        // task-26 / ACC-008：结果页分类 Tab（真实过滤）+ 筛选入口 + 该分类空态。
        resultTabsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPaddingDp(Tokens.Dimens.SPACE_16, Tokens.Dimens.SPACE_8, Tokens.Dimens.SPACE_16, Tokens.Dimens.SPACE_8)
            setBackgroundColor(AppSkin.cardBackground())
        }
        resultEmptyView = textView(
            SearchMetrics.TAB_EMPTY,
            Tokens.TypeSizes.SIZE_14,
            AppSkin.secondaryText()
        ).apply {
            gravity = Gravity.CENTER
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        val resultListArea = FrameLayout(this).apply {
            addView(resultsView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            addView(resultEmptyView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        }
        resultsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setBackgroundColor(AppSkin.cardBackground())
            addView(resultTabsRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            addView(resultListArea, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        body.addView(resultsContainer)

        stateContainer = FrameLayout(this).apply {
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        body.addView(stateContainer)
        return body
    }

    // ---------------------------------------------------------------------
    // 输入 / 状态流转
    // ---------------------------------------------------------------------

    private fun setupInput() {
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                if (suppressTextWatcher) return
                val query = s?.toString().orEmpty()
                if (query.isBlank()) {
                    render(SearchUiState.Entry(hotWords, history))
                } else {
                    val suggestions = SearchSuggestionPolicy.build(query, hotWords, history)
                    render(SearchUiState.Suggest(query.trim(), suggestions))
                }
            }
        })
        searchInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                submitSearch(searchInput.text?.toString().orEmpty())
                true
            } else {
                false
            }
        }
    }

    /** 入口页数据：热词 + 历史（repository 未装配时降级错误态，不崩溃）。 */
    private fun loadEntry() {
        val repository = searchRepository ?: run {
            render(SearchUiState.Error("", SearchUiState.DATA_NOT_READY_MESSAGE))
            return
        }
        scope.launch {
            try {
                val hot = repository.getHotWords()
                val hist = repository.getHistory()
                hotWords = hot
                history = hist
                entryLoaded = true
                render(SearchUiState.Entry(hot, hist))
                applyInitialKeyword()
            } catch (error: Exception) {
                // ACC-010 / task-38：mock error 下入口数据毫秒级失败，loading 一闪而过会被当成
                // 「点了没反应」；入口页无独立 loading 态，直接把错误态延后到最短可感知时间。
                render(SearchUiState.Loading)
                delay(LoadingFeedback.remainingVisibleMs(SystemClock.uptimeMillis() - loadingShownAtMs))
                render(SearchUiState.Error("", errorMessage(error)))
            }
        }
    }

    /** 搜索框自动带入**仅由调用方显式传入的关键词**（task-26 / ACC-008：不再预填热词）。 */
    private fun applyInitialKeyword() {
        if (!searchInput.text.isNullOrBlank()) return
        val keyword = SearchInitialKeyword.resolve(intent?.getStringExtra(ReplicaExtras.KEYWORD))
        if (keyword.isEmpty()) return
        suppressTextWatcher = true
        searchInput.setText(keyword)
        searchInput.setSelection(searchInput.text?.length ?: 0)
        suppressTextWatcher = false
        // 不自动 requestFocus/showKeyboard：MuMu 下 IME 不可见却占用 Back（ACC-new-001 根因）。
    }

    private fun submitSearch(keyword: String) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return
        lastKeyword = trimmed
        if (searchInput.text?.toString() != trimmed) {
            suppressTextWatcher = true
            searchInput.setText(trimmed)
            searchInput.setSelection(trimmed.length)
            suppressTextWatcher = false
        }
        hideKeyboard()
        val repository = searchRepository ?: run {
            render(SearchUiState.Error(trimmed, SearchUiState.DATA_NOT_READY_MESSAGE))
            return
        }
        render(SearchUiState.Loading)
        scope.launch {
            try {
                val result = repository.search(trimmed)
                render(SearchStateFactory.fromResult(result))
                refreshHistory(repository)
            } catch (error: Exception) {
                // ACC-010 / task-38：失败结果毫秒级返回时，先保证 loading 可见 ≥400ms 再落错误态。
                delay(LoadingFeedback.remainingVisibleMs(SystemClock.uptimeMillis() - loadingShownAtMs))
                render(SearchUiState.Error(trimmed, errorMessage(error)))
            }
        }
    }

    /** 搜索即写历史（repository 内部落库）；这里只刷新本页缓存的入口页数据。 */
    private fun refreshHistory(repository: SearchRepository) {
        scope.launch {
            history = runCatching { repository.getHistory() }.getOrDefault(history)
            if (currentState is SearchUiState.Entry) {
                render(SearchUiState.Entry(hotWords, history))
            }
        }
    }

    private fun clearHistory() {
        val repository = searchRepository ?: return
        scope.launch {
            runCatching { repository.clearHistory() }
            history = SearchHistoryPolicy.clear()
            render(SearchUiState.Entry(hotWords, history))
        }
    }

    private fun installBackCallback() {
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    goBackOrExit()
                }
            }
        )
    }

    /**
     * 系统返回 / 顶部 `←` 的三档返回栈（task-26 / ACC-new-001）。
     *
     * - 结果/空/错误/加载/联想态 → 入口页（顺带清空输入、收键盘）；
     * - 入口态但输入框有内容 → 只清空输入；
     * - 入口态且输入为空 → `finish()`（按一次 Back 必定离开搜索页）。
     *
     * 旧实现的问题：入口页在 `loadEntry()` 成功后自动预填热词 + 弹 IME，MuMu 环境 IME
     * 报告 `mInputShown=true` 却无可见键盘，系统 Back 先被 IME 消费 → 表现为"返回键无效"。
     */
    private fun goBackOrExit() {
        when (SearchBackPolicy.decide(currentState, searchInput.text?.toString().orEmpty())) {
            SearchBackAction.BACK_TO_ENTRY -> backToEntry()
            SearchBackAction.CLEAR_INPUT -> backToEntry()
            SearchBackAction.EXIT -> finish()
        }
    }

    /** 回入口页并清空输入/收起键盘；数据已缓存时直接用缓存渲染，避免重复请求。 */
    private fun backToEntry() {
        lastKeyword = ""
        suppressTextWatcher = true
        searchInput.setText("")
        suppressTextWatcher = false
        hideKeyboard()
        render(SearchUiState.Entry(hotWords, history))
        if (!entryLoaded) loadEntry()
    }

    // ---------------------------------------------------------------------
    // 渲染
    // ---------------------------------------------------------------------

    /**
     * 搜索页底色/搜索框底色随状态切换（task-28 / V-SEARCH-01）。
     *
     * 原版实测：**入口页** 017 页底与页边 `#FFFFFF`、搜索框 `#F7F7F7`；
     * **结果页** 019 / **空结果页** 020 整页 `#F6F6F6` + 白卡、搜索框 `#EEEEEE`。
     * 因此不能把整页一律刷白（否则结果页与页底灰的原版偏差变大）。
     */
    private fun applyPageBackground(state: SearchUiState) {
        val entryLike = state is SearchUiState.Entry || state is SearchUiState.Suggest
        val page = if (entryLike) AppSkin.searchPageBackground() else AppSkin.pageBackground()
        root.setBackgroundColor(page)
        header.setBackgroundColor(page)
        searchPill.background = rounded(
            if (entryLike) AppSkin.searchInputBackground() else AppSkin.searchResultPillBackground(),
            SearchMetrics.SEARCH_PILL_HEIGHT_DP / 2
        )
    }

    private fun render(state: SearchUiState) {
        currentState = state
        applyPageBackground(state)
        entryScroll.visibility = if (state is SearchUiState.Entry) View.VISIBLE else View.GONE
        suggestScroll.visibility = if (state is SearchUiState.Suggest) View.VISIBLE else View.GONE
        resultsContainer.visibility = if (state is SearchUiState.Results) View.VISIBLE else View.GONE
        if (state !is SearchUiState.Results) {
            currentResultBooks = emptyList()
        }
        stateContainer.visibility = if (state is SearchUiState.Loading || state is SearchUiState.Empty || state is SearchUiState.Error) {
            View.VISIBLE
        } else {
            View.GONE
        }
        when (state) {
            is SearchUiState.Entry -> renderEntry(state)
            is SearchUiState.Suggest -> renderSuggest(state)
            SearchUiState.Loading -> renderLoading()
            is SearchUiState.Results -> {
                currentResultBooks = state.books
                currentResultTab = SearchResultTab.ALL
                renderResultTabs()
                applyResultTab()
            }

            is SearchUiState.Empty -> renderEmpty(state.keyword)
            is SearchUiState.Error -> renderError(state)
        }
    }

    /** 结果页分类 Tab：点击后按 mock 标签过滤当前结果集（真实过滤，不是装饰）。 */
    private fun renderResultTabs() {
        resultTabsRow.removeAllViews()
        resultTabViews.clear()
        SearchResultTab.DISPLAY_ORDER.forEach { tab ->
            val item = textView(tab.label, Tokens.TypeSizes.SIZE_14, AppSkin.secondaryText()).apply {
                gravity = Gravity.CENTER
                isClickable = true
                setOnClickListener {
                    if (currentResultTab == tab) return@setOnClickListener
                    currentResultTab = tab
                    updateResultTabStyles()
                    applyResultTab()
                }
            }
            resultTabViews += item
            resultTabsRow.addView(
                item,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(18) }
            )
        }
        val filter = textView(SearchMetrics.FILTER, Tokens.TypeSizes.SIZE_14, AppSkin.secondaryText()).apply {
            gravity = Gravity.CENTER
        }
        resultTabsRow.addView(
            filter,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dp(4)
                marginEnd = dp(0)
            }
        )
        updateResultTabStyles()
    }

    private fun updateResultTabStyles() {
        SearchResultTab.DISPLAY_ORDER.forEachIndexed { index, tab ->
            val item = resultTabViews.getOrNull(index) ?: return@forEachIndexed
            val selected = tab == currentResultTab
            item.setTextColor(if (selected) AppSkin.primaryText() else AppSkin.secondaryText())
            item.setTypeface(
                if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            )
            item.setTextSize(
                android.util.TypedValue.COMPLEX_UNIT_SP,
                if (selected) Tokens.TypeSizes.SIZE_16.toFloat() else Tokens.TypeSizes.SIZE_14.toFloat()
            )
        }
    }

    /** 把当前 Tab 的过滤结果交给列表；无命中时给明确空态文案（不是空白）。 */
    private fun applyResultTab() {
        val filtered = SearchResultFilter.filter(currentResultBooks, currentResultTab)
        resultAdapter.submit(filtered, lastKeyword)
        resultsView.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
        resultEmptyView.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    /**
     * 入口页渲染（task-29 / P11 改造为原版 017 结构）：
     *
     * 1. 单行热词条（原版 header 下 y183–300 的热词单行，横向可滚动）；
     * 2. 搜索历史（有历史时才出现，原版 033 顺序在榜单之上）；
     * 3. **双列异形榜卡**：左「热搜榜」13 条、右「漫剧榜」8 条，各带「查看更多 ›」。
     *
     * 搜索发现 chips 区块被移除：原版 017 入口页没有 chips 区块（热词以单行条 + 榜单呈现），
     * 旧 chips 区块把榜单整体下移约 350px，是 V-SEARCH-03 的连带形态差异。
     * 热词数据本身保留（单行条 + 热搜榜 + 空态热词），点击均真实发起搜索。
     */
    private fun renderEntry(state: SearchUiState.Entry) {
        entryContainer.removeAllViews()
        entryContainer.addView(buildHotStrip(state.hotWords))

        if (state.history.isNotEmpty() || state.hotWords.isEmpty()) {
            val historySection = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPaddingDp(
                    SearchEntryLayout.COLUMNS_START_PADDING_DP,
                    0,
                    SearchEntryLayout.COLUMNS_START_PADDING_DP,
                    0
                )
            }
            if (state.history.isNotEmpty()) {
                val headerRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                headerRow.addView(
                    sectionTitle(SearchMetrics.SECTION_HISTORY),
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                )
                val clear = textView(SearchMetrics.CLEAR_HISTORY, Tokens.TypeSizes.SIZE_14, AppSkin.secondaryText()).apply {
                    isClickable = true
                    setOnClickListener { clearHistory() }
                }
                headerRow.addView(clear)
                historySection.addView(
                    headerRow,
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                )
                historySection.addView(buildHistoryGrid(state.history))
            } else {
                historySection.addView(
                    textView(SearchMetrics.NO_HISTORY, Tokens.TypeSizes.SIZE_14, AppSkin.secondaryText()).apply {
                        gravity = Gravity.CENTER
                    },
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        topMargin = dp(48)
                    }
                )
            }
            entryContainer.addView(
                historySection,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            )
        }

        entryContainer.addView(
            buildRankColumns(state.hotWords),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        if (!entryLoaded) {
            entryContainer.addView(
                textView("加载中…", Tokens.TypeSizes.SIZE_14, AppSkin.secondaryText()).apply {
                    gravity = Gravity.CENTER
                },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(48)
                }
            )
        }
    }

    /**
     * 顶部单行热词条（原版 017：header 下 y183–300，高 117px≈44dp，横向滚动）。
     *
     * 原版单行内是长热词短语（首项末尾省略号）；复刻用本项目 mock 热词（短词），
     * 横向可滚动、点击即搜索，结构与交互一致，文案不复用原版。
     */
    private fun buildHotStrip(words: List<String>): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPaddingDp(left = SearchEntryLayout.STRIP_START_PADDING_DP, right = SearchEntryLayout.STRIP_START_PADDING_DP)
        }
        words.forEachIndexed { index, word ->
            val label = textView(word, SearchEntryLayout.STRIP_TEXT_SP, AppSkin.primaryText()).apply {
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                isClickable = true
                setOnClickListener { submitSearch(word) }
            }
            row.addView(
                label,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    if (index > 0) marginStart = dp(SearchEntryLayout.STRIP_ITEM_SPACING_DP)
                }
            )
        }
        return HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(row, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(SearchEntryLayout.STRIP_HEIGHT_DP)
            )
        }
    }

    /**
     * 双列异形榜卡（原版 017）：左卡 222dp + 列间距 8dp + 右卡 257dp = 487dp > 内容区 379dp，
     * 右卡按原版被屏幕右缘裁切（不是布局 bug，见 [SearchEntryLayout] KDoc）。
     */
    private fun buildRankColumns(hotWords: List<String>): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPaddingDp(left = SearchEntryLayout.COLUMNS_START_PADDING_DP)
        }
        row.addView(
            buildHotRankCard(hotWords),
            LinearLayout.LayoutParams(dp(SearchEntryLayout.LEFT_CARD_WIDTH_DP), ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        row.addView(
            View(this),
            LinearLayout.LayoutParams(dp(SearchEntryLayout.COLUMN_GAP_DP), dp(1))
        )
        row.addView(
            buildDramaRankCard(),
            LinearLayout.LayoutParams(dp(SearchEntryLayout.RIGHT_CARD_WIDTH_DP), ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        return row
    }

    /** 左榜卡「热搜榜」：标题（品牌橙）+ 13 条 + 「查看更多 ›」。 */
    private fun buildHotRankCard(words: List<String>): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(AppSkin.searchHotRankCardBackground(), SearchEntryLayout.CARD_RADIUS_DP)
            clipToOutline = true
            setPaddingDp(
                left = SearchEntryLayout.CARD_PADDING_H_DP,
                top = SearchEntryLayout.CARD_PADDING_TOP_DP,
                right = SearchEntryLayout.CARD_PADDING_H_DP,
                bottom = 0
            )
        }
        card.addView(
            rankCardTitle(SearchMetrics.SECTION_HOT_SEARCH, Tokens.Colors.BRAND_ORANGE),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(SearchEntryLayout.TITLE_MARGIN_BOTTOM_DP)
            }
        )
        // 取**全部** mock 热词（20 条），首屏只显示 13 条：footer 才有「更多」可展开，
        // 不能先用 MAX_ITEMS 截断再判断（否则 13 条永远等于可见数，footer 永远不出现）。
        val items = SearchHotRank.build(words, limit = words.size)
        val visible = if (hotRankExpanded) items.size else SearchEntryLayout.visibleHotCount(items.size)
        items.take(visible).forEach { item ->
            card.addView(
                hotRankItem(item),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            )
        }
        if (SearchEntryClicks.onHotFooter(hotRankExpanded, items.size) != null) {
            card.addView(
                rankFooter {
                    hotRankExpanded = true
                    render(SearchUiState.Entry(hotWords, history))
                },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(SearchEntryLayout.FOOTER_MARGIN_TOP_DP)
                }
            )
        }
        return card
    }

    /** 右榜卡「漫剧榜」：标题 + 8 条（序号/自绘封面/剧名/类型·集数）+「查看更多 ›」。 */
    private fun buildDramaRankCard(): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(AppSkin.searchDramaRankCardBackground(), SearchEntryLayout.CARD_RADIUS_DP)
            clipToOutline = true
            setPaddingDp(
                left = SearchEntryLayout.CARD_PADDING_H_DP,
                top = SearchEntryLayout.CARD_PADDING_TOP_DP,
                right = SearchEntryLayout.CARD_PADDING_H_DP,
                bottom = 0
            )
        }
        card.addView(
            rankCardTitle(SearchMetrics.SECTION_DRAMA, AppSkin.primaryText()),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(SearchEntryLayout.TITLE_MARGIN_BOTTOM_DP)
            }
        )
        val items = SearchDramaRank.ITEMS
        val visible = if (dramaRankExpanded) items.size else SearchEntryLayout.visibleDramaCount(items.size)
        items.take(visible).forEach { item ->
            card.addView(
                dramaRankItem(item),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            )
        }
        if (SearchEntryClicks.onDramaFooter(dramaRankExpanded, items.size) != null) {
            card.addView(
                rankFooter {
                    dramaRankExpanded = true
                    render(SearchUiState.Entry(hotWords, history))
                },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(SearchEntryLayout.FOOTER_MARGIN_TOP_DP)
                }
            )
        }
        return card
    }

    private fun rankCardTitle(label: String, color: Int): TextView =
        textView(label, SearchEntryLayout.TITLE_SP, color, bold = true)

    private fun rankFooter(onClick: () -> Unit): TextView =
        textView(SearchMetrics.VIEW_MORE, SearchEntryLayout.FOOTER_SP, AppSkin.secondaryText()).apply {
            gravity = Gravity.CENTER
            isClickable = true
            setPaddingDp(bottom = SearchEntryLayout.FOOTER_PADDING_BOTTOM_DP)
            setOnClickListener { onClick() }
        }

    /** 序号：1–3 名金色 `#DCAD6D`（原版 017 实测），其余黑色粗体；点击该行即搜索。 */
    private fun rankNumberText(rank: Int): TextView =
        textView(
            "$rank",
            SearchEntryLayout.HOT_WORD_SP,
            if (rank <= 3) Tokens.Colors.GOLD_NUMBER_1 else AppSkin.primaryText(),
            bold = true
        ).apply {
            // 原版 017：序号在 22dp 列内居中（实测 1 名金色 ink x 95–110）。
            gravity = Gravity.CENTER_HORIZONTAL
        }

    /**
     * 热搜榜单行（原版 017 实测）：序号 22dp 列 + [词 14sp 粗 + 角标] + 下方热度 12sp 灰，
     * 行高 143px≈54.5dp。点击真实发起搜索。
     */
    private fun hotRankItem(item: HotSearchItem): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPaddingDp(
                top = SearchEntryLayout.HOT_ITEM_PADDING_TOP_DP,
                bottom = SearchEntryLayout.HOT_ITEM_PADDING_BOTTOM_DP
            )
            isClickable = true
            setOnClickListener { submitSearch(item.word) }
        }
        row.addView(
            rankNumberText(item.rank),
            LinearLayout.LayoutParams(dp(SearchEntryLayout.RANK_NUMBER_WIDTH_DP), ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val wordRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        wordRow.addView(
            textView(item.word, SearchEntryLayout.HOT_WORD_SP, AppSkin.primaryText(), bold = true).apply {
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                maxWidth = dp(SearchEntryLayout.HOT_WORD_MAX_WIDTH_DP)
            },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        if (item.tag.isNotBlank()) {
            wordRow.addView(
                textView(item.tag, SearchEntryLayout.HOT_TAG_SP, Tokens.Colors.BRAND_ORANGE).apply {
                    gravity = Gravity.CENTER
                    setPaddingDp(4, 2, 4, 2)
                    background = rounded(AppSkin.searchHotTagBackground(), SearchEntryLayout.HOT_TAG_RADIUS_DP)
                },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    marginStart = dp(8)
                }
            )
        }
        column.addView(
            wordRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        column.addView(
            textView(item.heat, SearchEntryLayout.HOT_HEAT_SP, AppSkin.secondaryText()),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(2)
            }
        )
        row.addView(column, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        return row
    }

    /**
     * 漫剧榜单行（原版 017 实测）：序号 + 封面 44×66dp（2:3）+ 剧名 16sp 两行 + 类型·集数 12sp 灰，
     * 行高 234px≈89dp。点击用剧名真实发起搜索（复刻无漫剧播放域）。
     */
    private fun dramaRankItem(item: DramaRankItem): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPaddingDp(
                top = SearchEntryLayout.DRAMA_ITEM_PADDING_TOP_DP,
                bottom = SearchEntryLayout.DRAMA_ITEM_PADDING_BOTTOM_DP
            )
            isClickable = true
            setOnClickListener { submitSearch(item.title) }
        }
        row.addView(
            rankNumberText(item.rank),
            LinearLayout.LayoutParams(dp(SearchEntryLayout.RANK_NUMBER_WIDTH_DP), ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        row.addView(
            DramaCoverView(this, item.coverStart, item.coverEnd),
            LinearLayout.LayoutParams(
                dp(SearchEntryLayout.DRAMA_COVER_WIDTH_DP),
                dp(SearchEntryLayout.DRAMA_COVER_HEIGHT_DP)
            )
        )
        val textColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        textColumn.addView(
            textView(item.title, SearchEntryLayout.DRAMA_TITLE_SP, AppSkin.primaryText()).apply {
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
            },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        textColumn.addView(
            textView(item.meta, SearchEntryLayout.DRAMA_META_SP, AppSkin.secondaryText()).apply {
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(4)
            }
        )
        row.addView(
            textColumn,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(SearchEntryLayout.DRAMA_TEXT_GAP_DP)
            }
        )
        return row
    }

    /** 搜索历史双列（`pages/06-search.md §4`：历史词 14sp 黑、双列）。 */
    private fun buildHistoryGrid(entries: List<SearchHistory>): View {
        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPaddingDp(top = 4)
        }
        entries.chunked(2).forEach { rowEntries ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            rowEntries.forEach { entry ->
                val cell = textView(entry.keyword, Tokens.TypeSizes.SIZE_14, AppSkin.primaryText()).apply {
                    maxLines = 1
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    setPaddingDp(top = 12, bottom = 12, right = 12)
                    isClickable = true
                    isLongClickable = true
                    // 单击 = 回填输入框；长按 = 立即搜索（原版实测 §2.4）。
                    setOnClickListener { fillKeyword(entry.keyword) }
                    setOnLongClickListener {
                        submitSearch(entry.keyword)
                        true
                    }
                }
                row.addView(cell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            if (rowEntries.size == 1) {
                row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
            }
            grid.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        return grid
    }


    private fun renderSuggest(state: SearchUiState.Suggest) {
        suggestContainer.removeAllViews()
        val suggestions = state.suggestions.ifEmpty {
            listOf(SearchSuggestion(state.query, SearchSuggestionSource.HISTORY))
        }
        suggestions.forEach { suggestion ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                isClickable = true
                setOnClickListener { submitSearch(suggestion.text) }
            }
            val label = textView(
                highlightKeyword(suggestion.text, state.query),
                Tokens.TypeSizes.SIZE_16,
                AppSkin.primaryText()
            ).apply {
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }
            row.addView(
                label,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )
            if (suggestion.source == SearchSuggestionSource.HISTORY) {
                val tag = textView("历史", Tokens.TypeSizes.SIZE_12, AppSkin.secondaryText())
                row.addView(tag)
            }
            val rowHeight = dp(SearchMetrics.SUGGEST_ROW_HEIGHT_DP)
            suggestContainer.addView(
                row,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, rowHeight)
            )
        }
    }

    private fun renderLoading() {
        loadingShownAtMs = SystemClock.uptimeMillis()
        stateContainer.removeAllViews()
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        column.addView(ProgressBar(this), LinearLayout.LayoutParams(dp(32), dp(32)).apply { gravity = Gravity.CENTER_HORIZONTAL })
        column.addView(
            textView(SearchMetrics.LOADING, Tokens.TypeSizes.SIZE_14, AppSkin.secondaryText()).apply { gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = dp(12)
            }
        )
        stateContainer.addView(
            column,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER)
        )
    }

    private fun renderEmpty(keyword: String) {
        stateContainer.removeAllViews()
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        column.addView(
            textView(SearchMetrics.EMPTY_RESULT, Tokens.TypeSizes.SIZE_14, AppSkin.secondaryText()).apply { gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        val action = brandPillButton(SearchMetrics.EMPTY_ACTION) {
            ShellServices.navigator.openHome()
        }
        column.addView(
            action,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = dp(20)
            }
        )
        if (keyword.isNotBlank()) {
            column.addView(
                textView("关键词：$keyword", Tokens.TypeSizes.SIZE_12, AppSkin.tertiaryText()).apply { gravity = Gravity.CENTER },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(12)
                }
            )
        }
        // task-26 / ACC-008：空结果页补「24小时最热搜」（原版空态有该区块；热词点击即搜）。
        if (hotWords.isNotEmpty()) {
            column.addView(
                sectionTitle(SearchMetrics.HOT_EMPTY_TITLE).apply { gravity = Gravity.CENTER },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(36)
                }
            )
            val flow = FlowLayout(this)
            hotWords.take(6).forEach { word ->
                flow.addView(
                    discoveryChip(word) { submitSearch(it) },
                    ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                )
            }
            column.addView(
                flow,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(10)
                }
            )
        }
        stateContainer.addView(
            column,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER)
                .apply { leftMargin = dp(16); rightMargin = dp(16) }
        )
    }

    /**
     * 错误态（task-38 / P19，对齐 ACC-010 口径）：
     * - 文案**整宽 + 左右 32dp 安全边距 + 最多 3 行**（不再被 WRAP_CONTENT 压窄裁切）；
     * - 重试按钮品牌橙底白字；点重试重新走 LoadingFeedback（loading ≥400ms 可见）。
     */
    private fun renderError(state: SearchUiState.Error) {
        stateContainer.removeAllViews()
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPaddingDp(32, 0, 32, 0)
        }
        column.addView(
            textView(state.message, Tokens.TypeSizes.SIZE_14, AppSkin.secondaryText()).apply {
                gravity = Gravity.CENTER
                maxLines = 3
                ellipsize = android.text.TextUtils.TruncateAt.END
            },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        val action = brandPillButton(SearchMetrics.RETRY) {
            if (state.keyword.isBlank()) loadEntry() else submitSearch(state.keyword)
        }
        column.addView(
            action,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = dp(20)
            }
        )
        stateContainer.addView(
            column,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER)
        )
    }

    private fun sectionTitle(title: String): TextView =
        textView(title, SearchMetrics.SECTION_TITLE_SP, AppSkin.primaryText(), bold = true).apply {
            typeface = Typeface.DEFAULT_BOLD
        }

    // ---------------------------------------------------------------------
    // 工具
    // ---------------------------------------------------------------------

    private fun fillKeyword(keyword: String) {
        suppressTextWatcher = true
        searchInput.setText(keyword)
        searchInput.setSelection(keyword.length)
        suppressTextWatcher = false
        searchInput.requestFocus()
    }

    private fun errorMessage(error: Throwable): String =
        (error as? ApiException)?.error?.message?.takeIf { it.isNotBlank() }
            ?: SearchUiState.NETWORK_ERROR_MESSAGE

    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return
        imm.hideSoftInputFromWindow(searchInput.windowToken, 0)
    }
}
