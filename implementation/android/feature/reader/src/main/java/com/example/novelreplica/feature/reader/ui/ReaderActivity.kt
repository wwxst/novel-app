package com.example.novelreplica.feature.reader.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.util.LruCache
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.novelreplica.core.model.BookDetail
import com.example.novelreplica.core.model.Catalog
import com.example.novelreplica.core.model.ChapterContent
import com.example.novelreplica.core.net.api.ApiException
import com.example.novelreplica.core.net.api.MockScenario
import com.example.novelreplica.core.net.mock.AndroidMockAssetSource
import com.example.novelreplica.core.net.mock.AssetMockApi
import com.example.novelreplica.core.ui.tokens.ReaderTheme
import com.example.novelreplica.core.ui.tokens.ReaderThemePalette
import com.example.novelreplica.core.util.chapter.ChapterNavigator
import com.example.novelreplica.core.util.chapter.PageTurnResult
import com.example.novelreplica.core.util.chapter.TurnDirection
import com.example.novelreplica.core.util.feedback.LoadingFeedback
import com.example.novelreplica.feature.reader.data.AddToShelfAction
import com.example.novelreplica.feature.reader.data.AddToShelfResult
import com.example.novelreplica.feature.reader.data.ChapterDownloadQueue
import com.example.novelreplica.feature.reader.data.ChapterDownloadState
import com.example.novelreplica.feature.reader.data.ChapterDownloader
import com.example.novelreplica.feature.reader.data.CoreDataReadingProgressRepository
import com.example.novelreplica.feature.reader.data.MockApiReaderRepository
import com.example.novelreplica.feature.reader.data.PrefsReadingProgressRepository
import com.example.novelreplica.feature.reader.data.PrefsReaderSettingsStore
import com.example.novelreplica.feature.reader.data.ReaderRepository
import com.example.novelreplica.feature.reader.data.ReaderSettingsDefaults
import com.example.novelreplica.feature.reader.data.ReaderSettingsMutator
import com.example.novelreplica.feature.reader.data.ReaderSettingsStore
import com.example.novelreplica.feature.reader.data.ReaderUiPrefs
import com.example.novelreplica.feature.reader.data.ReadingProgressRepository
import com.example.novelreplica.feature.reader.data.ReadingProgressSnapshot
import com.example.novelreplica.feature.reader.engine.AndroidLineMeasurer
import com.example.novelreplica.feature.reader.engine.PaginatedChapter
import com.example.novelreplica.feature.reader.engine.PaperTexture
import com.example.novelreplica.feature.reader.engine.ReaderLayoutSpec
import com.example.novelreplica.feature.reader.engine.ReaderPaginator
import com.example.novelreplica.feature.reader.engine.ReaderRenderPlanner
import com.example.novelreplica.feature.reader.engine.ReaderTypography
import com.example.novelreplica.feature.reader.model.ReaderFonts
import com.example.novelreplica.feature.reader.model.ReaderMockScenario
import com.example.novelreplica.feature.reader.model.ReaderPageTurnMode
import com.example.novelreplica.feature.reader.progress.ProgressAutoSaver
import com.example.novelreplica.feature.reader.progress.ReaderProgressMapper
import com.example.novelreplica.feature.reader.tts.ReaderTtsController
import com.example.novelreplica.feature.reader.tts.TtsPlaybackState
import com.example.novelreplica.feature.reader.tts.TtsTextBuilder
import com.example.novelreplica.shell.ShellServices
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * 阅读器主界面（T14/T15/T16 装配层）。
 *
 * 结构（`reader-spec.md §1/§9.1`）：正文自绘层 + 顶栏 44.2dp + 底栏 37dp +
 * 加载/错误覆盖层 + 菜单层 + 目录弹层 + 设置面板；全屏 edge-to-edge、状态栏沉浸。
 *
 * 数据：`ReaderRepository`（运行时委托 `:core:net` MockApi）；
 * `ReadingProgressRepository` **运行时注入 `:core:data` 的 Room 进度仓库**
 * （Q2 P0-01：与书架/首页同一份数据，`Prefs` 仅在未装配时兜底）；
 * `ReaderSettingsStore`（键名/文件与 `:core:data` 对齐，默认值已统一，Q2 P1-06）。
 *
 * 渲染：页 Bitmap 在**后台线程池**预渲染（当前页 ±1），UI 线程只 `drawBitmap`
 * （Q2 P1-01）；旋转/尺寸变化重排并失效缓存（Q2 P1-04）。
 *
 * 启动参数：`book_id`（缺省回退第一本 mock 书，便于 debug 直接启动）、`chapter_id`、
 * `mock_scenario`（normal/error/slow，用于验证错误态与手动重试）。
 */
class ReaderActivity : AppCompatActivity() {

    private lateinit var root: FrameLayout
    private lateinit var pager: ReaderPagerView
    private lateinit var topBar: ReaderTopBarView
    private lateinit var bottomBar: ReaderBottomBarView
    private lateinit var statusOverlay: ReaderStatusOverlay
    private lateinit var menu: ReaderMenuView
    private lateinit var catalogSheet: ReaderCatalogSheet
    private lateinit var settingsPanel: ReaderSettingsPanel
    private lateinit var commentsSheet: ReaderCommentsSheet
    private lateinit var ttsBall: ReaderTtsBallView
    private lateinit var eyeCareOverlay: View

    /**
     * 封面页（`MODE_COVER`）：复用 `:feature:detail` 的 `DetailScreenView`（架构允许的唯一
     * feature→feature 依赖），菜单/目录/设置/评论等一律复用本 Activity 已有实现。
     * 非封面态为 null。
     */
    private var coverScreen: com.example.novelreplica.feature.detail.ui.DetailScreenView? = null

    /** 当前是否处于封面页（封面态点「返回」= 退出阅读器，不回正文）。 */
    private var coverMode: Boolean = false

    private lateinit var repository: ReaderRepository
    private lateinit var progressRepository: ReadingProgressRepository
    private lateinit var settingsStore: ReaderSettingsStore
    private lateinit var uiPrefs: ReaderUiPrefs
    private lateinit var downloader: ChapterDownloader
    private lateinit var ttsController: ReaderTtsController

    /** 背景纸纹（设置面板「背景图」）。 */
    private var paperTexture: PaperTexture = PaperTexture.PLAIN

    /** 自动阅读是否开启（handler 定时翻页）。 */
    private var autoReadEnabled: Boolean = false

    /** 听书播放态（悬浮球图标同步）。 */
    private var ttsState: TtsPlaybackState = TtsPlaybackState.IDLE

    /** 启动参数：详情页「听书」胶囊要求加载完成后自动开始听书。 */
    private var pendingAutoTts: Boolean = false

    private var downloadJob: Job? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var loadJob: Job? = null

    /** loading 开始时间（`SystemClock.uptimeMillis`）：ACC-010 重试反馈最短展示。 */
    private var loadingShownAtMs: Long = 0L

    /** 本次前台阅读开始时间（`SystemClock.elapsedRealtime`；task-38 / P19 今日已读统计）。 */
    private var readingResumeAtMs: Long = 0L

    /** 待展示的错误态（最短 loading 结束后才显示；被新一次重试取消）。 */
    private var errorFeedbackJob: Job? = null

    private val handler = Handler(Looper.getMainLooper())
    private val autoSaver = ProgressAutoSaver()

    /** 页 Bitmap 缓存：按**字节数**计（Q2 P1-01；单页 1080×2400 ARGB_8888 ≈ 10.4MiB）。 */
    private val bitmapCache = object : LruCache<Int, Bitmap>(BITMAP_CACHE_MAX_BYTES) {
        override fun sizeOf(key: Int, value: Bitmap): Int = value.byteCount
    }

    /** 专用后台预渲染线程（单线程：`ReaderPageRenderer`/`renderPages` 惰性规划不并发）。 */
    private val renderExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "reader-page-render").apply { priority = Thread.NORM_PRIORITY - 1 }
    }
    private val pendingRender: MutableSet<Int> = HashSet()

    /** 缓存失效代数：重排/旋转/换主题后旧任务的结果必须丢弃。 */
    @Volatile
    private var renderGeneration: Int = 0
    private val renderThreadRenderer = ReaderPageRenderer()

    private lateinit var bookId: String
    private var initialChapterId: String? = null
    private var bookDetail: BookDetail? = null
    private lateinit var catalog: Catalog
    private var settings = ReaderSettingsDefaults.create()
    private var palette: ReaderThemePalette = ReaderTheme.palette(settings.themeId)
    private var pagedChapter: PaginatedChapter? = null
    private var currentChapterIndex: Int = 0
    private var currentPageIndex: Int = 0
    private var pendingRetry: (() -> Unit)? = null
    private val chapterCache = LinkedHashMap<String, ChapterContent>()

    private val progressTick = object : Runnable {
        override fun run() {
            autoSaver.pendingIfDue()?.let { saveSnapshot(it) }
            handler.postDelayed(this, PROGRESS_TICK_MS)
        }
    }

    private val clockTick = object : Runnable {
        override fun run() {
            updateClock()
            handler.postDelayed(this, CLOCK_TICK_MS)
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) bottomBar.setBatteryPercent(level * 100 / scale)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        bookId = intent.getStringExtra(EXTRA_BOOK_ID)?.takeIf { it.isNotBlank() } ?: DEFAULT_BOOK_ID
        initialChapterId = intent.getStringExtra(EXTRA_CHAPTER_ID)
        pendingAutoTts = intent.getBooleanExtra(EXTRA_AUTO_TTS, false)
        // 原版：首页/榜单/搜索点书 → ReaderActivity 扉页（MODE_COVER）→ 左滑进正文；
        // 历史/书架/继续阅读 → 直入正文。缺省按「详情/首页进入」处理（与原版默认一致）。
        coverMode = intent.getBooleanExtra(EXTRA_SHOW_COVER, initialChapterId == null)
        uiPrefs = ReaderUiPrefs(this)
        paperTexture = PaperTexture.fromId(uiPrefs.paperTexture())
        autoReadEnabled = uiPrefs.autoRead()
        settings = PrefsReaderSettingsStore(this).load()
        if (settings.intelligentTheme) {
            settings = settings.copy(
                themeId = if (isSystemNight()) settings.darkThemeId else settings.dayThemeId
            )
        }
        palette = ReaderTheme.palette(settings.themeId)

        repository = MockApiReaderRepository(
            AssetMockApi(
                assets = AndroidMockAssetSource(applicationContext),
                // task-40 / P21：Intent 未显式指定 mock_scenario 时，回落到 app_settings
                // 的 key_mock_scenario（与首页/书架/搜索同一故障注入开关），使阅读器错误态
                // 能在正常 App 会话内可达/复测（此前只认 Intent extra）。
                scenarioProvider = {
                    ReaderMockScenario.resolve(
                        intentKey = intent.getStringExtra(EXTRA_MOCK_SCENARIO),
                        settingsScenario = ShellServices.appSettings?.mockScenario?.value
                    )
                }
            )
        )
        // Q2 P0-01：优先走 :core:data 的 Room 进度仓库（与书架/首页同一份数据）。
        // 仅在 `ReplicaApp` 未装配（预览/孤立启动）时退回 SharedPreferences 兜底实现。
        progressRepository = ShellServices.data?.progressRepository?.let { core ->
            CoreDataReadingProgressRepository(core) {
                if (::catalog.isInitialized) catalog.totalChapters else 0
            }
        } ?: PrefsReadingProgressRepository(this)
        settingsStore = PrefsReaderSettingsStore(this)
        downloader = ChapterDownloader(this, repository)

        configureWindow()
        buildContentView()
        ttsController = ReaderTtsController(
            context = this,
            onState = { state ->
                ttsState = state
                ttsBall.setPlaying(state == TtsPlaybackState.PLAYING)
            },
            onUnavailable = { message -> statusOverlay.showBoundaryTip(message) }
        )
        installBackHandler()
        binderCallbacks()
        root.post { startInitialLoad() }
    }

    // ------------------------------------------------------------------
    // 窗口/视图搭建
    // ------------------------------------------------------------------

    private fun configureWindow() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        applyKeepScreenOn()
        // task-23 / VS-P2-06：原版 022/035 阅读页**无状态栏**（也无导航栏），
        // 复刻此前把时间/信号/电池压在纸张顶部。这里全屏沉浸，下滑可临时唤出系统栏。
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        applySystemBarAppearance()
    }

    /** 屏幕常亮：由设置·其他·更多·「屏幕常亮」控制（默认开，保持阅读体验）。 */
    private fun applyKeepScreenOn() {
        val keepOn = if (::uiPrefs.isInitialized) uiPrefs.lockScreenTime() else true
        if (keepOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun buildContentView() {
        val density = resources.displayMetrics.density
        root = FrameLayout(this).apply { setBackgroundColor(palette.background) }
        pager = ReaderPagerView(this)
        statusOverlay = ReaderStatusOverlay(this)
        menu = ReaderMenuView(this)
        catalogSheet = ReaderCatalogSheet(this)
        settingsPanel = ReaderSettingsPanel(this)
        commentsSheet = ReaderCommentsSheet(this)
        ttsBall = ReaderTtsBallView(this)
        topBar = ReaderTopBarView(this)
        bottomBar = ReaderBottomBarView(this)
        if (coverMode) {
            // 封面页随阅读主题：`DetailScreenView` 纸色取当前主题背景（默认米黄 = 原版 028 纸色）。
            coverScreen = com.example.novelreplica.feature.detail.ui.DetailScreenView(this, paperColor = palette.background).apply {
                onBlankTap = { toggleMenu() }
                onRead = { leaveCoverToBody() }
                onListen = { pendingAutoTts = true; leaveCoverToBody() }
                onRetry = {
                    coverScreen?.showLoading()
                    startInitialLoad()
                }
                onFollowClick = { toggleCoverFollow() }
                onMoreReviews = { openComments() }
                onMoreIntro = {
                    bookDetail?.let {
                        com.example.novelreplica.feature.detail.ui.IntroMoreSheet(this@ReaderActivity, it).show()
                    }
                }
            }
        }
        eyeCareOverlay = View(this).apply {
            // 护眼遮罩：盖在全部内容之上但不拦截触摸（只做色偏）。
            isClickable = false
            isFocusable = false
            visibility = View.GONE
        }

        root.addView(pager, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        // 封面页铺在正文分页层之上（同一 Activity，返回栈不新增页面）；正文层照常初始化，
        // 左滑离开封面时无需重新分页/重排。
        coverScreen?.let { cover ->
            root.addView(cover, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        }
        root.addView(
            topBar,
            FrameLayout.LayoutParams(MATCH_PARENT, ReaderTypography.topInsetPx(density)).apply {
                gravity = Gravity.TOP
            }
        )
        root.addView(
            bottomBar,
            FrameLayout.LayoutParams(MATCH_PARENT, ReaderTypography.bottomInsetPx(density)).apply {
                gravity = Gravity.BOTTOM
            }
        )
        root.addView(menu, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        root.addView(catalogSheet, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        root.addView(settingsPanel, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        root.addView(commentsSheet, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        // 听书悬浮球（task-31 / P12 闭环 VS-P1-03）：56dp、右下 (marginEnd 16dp / marginBottom 144dp)。
        // 必须加在菜单层之上（否则菜单的全屏层会吞掉球的点击），但初始 GONE —— 原版只在
        // 阅读菜单展开时显示（022 无球 / 023 有球 / 024 无球）。可见性由 ReaderMenuView 开合回调同步。
        root.addView(
            ttsBall,
            FrameLayout.LayoutParams(
                dp(ReaderTtsBallSpec.DIAMETER_DP),
                dp(ReaderTtsBallSpec.DIAMETER_DP)
            ).apply {
                gravity = Gravity.END or Gravity.BOTTOM
                marginEnd = dp(ReaderTtsBallSpec.MARGIN_END_DP)
                bottomMargin = dp(ReaderTtsBallSpec.MARGIN_BOTTOM_DP)
            }
        )
        ttsBall.visibility = View.GONE
        // 状态提示层（loading/error/边界提示）必须位于**所有面板之上**：
        // settingsPanel 占屏高 46%+底栏、catalogSheet/commentsSheet 亦为覆盖式面板，若提示层在
        // 它们之下，则「护眼/背景图/自动阅读/评论入口」等面板内反馈会被面板遮住（D-01 第二面）。
        // 提示层自身不消费触摸（仅 error 的返回/重试可点），故不会挡住下层菜单/面板交互。
        root.addView(statusOverlay, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        root.addView(eyeCareOverlay, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        setContentView(root)

        // Q2 P1-03：启动路径末尾统一应用主题（此前只在 updateSettings/applySystemTheme 调用，
        // 首屏顶/底栏停留在硬编码灰色）。applyPalette 同时设置 pager 的纸色占位。
        applyPalette()
        // 恢复护眼遮罩（持久化态）；直接设置像素，避免启动时弹提示。
        if (uiPrefs.eyeCare()) {
            eyeCareOverlay.setBackgroundColor(
                withAlpha(ReaderUiPrefs.EYE_CARE_COLOR, ReaderUiPrefs.EYE_CARE_ALPHA)
            )
            eyeCareOverlay.visibility = View.VISIBLE
        }
        updateChrome()
        updateClock()
    }

    private fun binderCallbacks() {
        topBar.onBackClick = { onBackPressedDispatcher.onBackPressed() }
        statusOverlay.onBackClick = { onBackPressedDispatcher.onBackPressed() }
        statusOverlay.onRetry = {
            val retry = pendingRetry
            statusOverlay.hide()
            if (retry != null) retry() else startInitialLoad()
        }

        pager.onTap = { toggleMenu() }
        pager.onPageChanged = { pageIndex ->
            currentPageIndex = pageIndex
            updateChrome()
            recordProgress()
        }
        pager.onBoundaryReached = { direction -> turnPage(direction) }

        menu.onBackClick = { backFromReader() }
        menu.onAddToShelfClick = { addCurrentBookToShelf() }
        menu.onDownloadClick = { startDownload() }
        menu.onCommentClick = { openComments() }
        menu.onMoreClick = { openMoreMenu() }
        menu.onPrevChapterClick = { switchChapter(currentChapterIndex - 1, targetLastPage = true) }
        menu.onNextChapterClick = { switchChapter(currentChapterIndex + 1, targetLastPage = false) }
        menu.onChapterSeek = { index -> switchChapter(index, targetLastPage = false) }
        menu.onCatalogClick = { openCatalog() }
        menu.onToggleNightClick = { toggleDayNight() }
        menu.onSettingsClick = { openSettings() }

        // 封面态入口：全部落到已有实现上，不新增一套页面。
        // 搜索 → 目录面板的「搜全文」（本页唯一可用的全文检索入口）。
        menu.onSearchClick = {
            openCatalog()
            catalogSheet.startFullTextSearch()
        }
        // 发讨论 → 已有书评/评论面板（UGC 服务属范围外，面板内已有明确范围说明）。
        menu.onDiscussClick = { openComments() }
        // 圈子 → 书架「圈子」子 Tab（已有真实实现：范围说明，不渲染假列表）。
        menu.onCircleClick = {
            menu.close(animated = false)
            ShellServices.navigator.openShelf()
            statusOverlay.showBoundaryTip("已切换到书架「圈子」子 Tab")
        }
        // 许愿改编 → 明确的范围外提示（原版需服务端，属 D 类未实现域）。
        menu.onWishAdaptClick = {
            statusOverlay.showBoundaryTip("「本书改编许愿」需账号与服务端，属复刻范围外")
        }

        catalogSheet.onSelectChapter = { index -> switchChapter(index, targetLastPage = false) }
        catalogSheet.onClose = { }

        commentsSheet.onClose = { }
        // 封面态打开菜单时同步菜单形态（封面多出 搜索/发讨论/圈子/许愿改编）。
        menu.setCoverMode(coverMode)

        ttsBall.onTap = { toggleTts() }
        // P12：听书球跟随菜单开合（原版 023 菜单态才有球；单测见 ReaderMenuOpenStateTest）。
        // 封面态不显示听书球（封面页右上「听书」胶囊是独立入口，避免两个听书入口重叠）。
        menu.onOpenStateChanged = { open ->
            applyTtsBallVisibility(open && !coverMode)
        }

        settingsPanel.onFontSizeDelta = { delta ->
            updateSettings(reflow = true) { ReaderSettingsMutator.changeFontSize(it, delta) }
        }
        settingsPanel.onFontFamilyChange = { key ->
            updateSettings(reflow = true) { ReaderSettingsMutator.setFontName(it, key) }
        }
        settingsPanel.onLineSpacingChange = { mode ->
            updateSettings(reflow = true) { ReaderSettingsMutator.setLineSpacingMode(it, mode) }
        }
        settingsPanel.onPageMarginChange = { mode ->
            updateSettings(reflow = true) { ReaderSettingsMutator.setPageMarginMode(it, mode) }
        }
        settingsPanel.onThemeChange = { themeId ->
            // 手动选色 = 关闭"夜间跟随系统"（原版同语义；原版另弹确认框，复刻未做）
            updateSettings(reflow = false) {
                ReaderSettingsMutator.setIntelligentTheme(ReaderSettingsMutator.setThemeId(it, themeId), false)
            }
        }
        settingsPanel.onPageTurnChange = { mode ->
            updateSettings(reflow = false) { ReaderSettingsMutator.setPageTurnMode(it, mode) }
        }
        settingsPanel.onIntelligentThemeChange = { follow ->
            updateSettings(reflow = false) { ReaderSettingsMutator.setIntelligentTheme(it, follow) }
            if (follow) applySystemTheme()
        }
        settingsPanel.onBrightnessChange = { value -> applyBrightness(value) }
        settingsPanel.onEyeCareChange = { enabled -> setEyeCare(enabled) }
        settingsPanel.onPaperTextureChange = { id -> setPaperTexture(id) }
        settingsPanel.onAutoReadChange = { enabled -> setAutoRead(enabled) }
        settingsPanel.onCommentsEnabledChange = { enabled ->
            uiPrefs.setCommentsEnabled(enabled)
            menu.setCommentEnabled(enabled)
            statusOverlay.showBoundaryTip(if (enabled) "评论入口已开启" else "评论入口已关闭")
        }
        settingsPanel.onVolumeKeyTurnChange = { enabled ->
            uiPrefs.setVolumeKeyTurn(enabled)
            statusOverlay.showBoundaryTip(if (enabled) "音量键翻页已开启" else "音量键翻页已关闭")
        }
        settingsPanel.onLockScreenTimeChange = { enabled ->
            uiPrefs.setLockScreenTime(enabled)
            applyKeepScreenOn()
            statusOverlay.showBoundaryTip(if (enabled) "已开启屏幕常亮" else "已关闭屏幕常亮")
        }
        settingsPanel.onProgressTypeChange = { type ->
            updateSettings(reflow = false) { ReaderSettingsMutator.setProgressType(it, type) }
        }
        settingsPanel.onCustomBackgroundRequest = {
            statusOverlay.showBoundaryTip(PaperTexture.CUSTOM_UNAVAILABLE_TIP)
        }
        settingsPanel.onCatalogClick = {
            settingsPanel.close()
            openCatalog()
        }
        settingsPanel.onToggleNightClick = { toggleDayNight() }
        settingsPanel.onSettingsClick = {
            settingsPanel.close()
            menu.open()
        }
        settingsPanel.onClose = { menu.open() }
    }

    private fun installBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    commentsSheet.isOpen() -> commentsSheet.close()
                    settingsPanel.isOpen() -> settingsPanel.close()
                    catalogSheet.isOpen() -> catalogSheet.close()
                    menu.isOpen -> menu.close()
                    // 封面页没有上一页正文：系统 BACK 直接离开阅读器（回到来源页/列表）。
                    coverMode -> {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }

                    else -> {
                        flushProgressNow()
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        })
    }

    /** 音量键翻页（设置·其他·更多·「音量键翻页」开启后生效；默认关不吞按键）。 */
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (::uiPrefs.isInitialized && ::catalogSheet.isInitialized && ::settingsPanel.isInitialized &&
            ::commentsSheet.isInitialized && uiPrefs.volumeKeyTurn() &&
            !catalogSheet.isOpen() && !settingsPanel.isOpen() && !commentsSheet.isOpen()
        ) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    turnPage(TurnDirection.NEXT)
                    return true
                }

                KeyEvent.KEYCODE_VOLUME_UP -> {
                    turnPage(TurnDirection.PREV)
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    // ------------------------------------------------------------------
    // 数据加载
    // ------------------------------------------------------------------

    private fun startInitialLoad() {
        pendingRetry = { startInitialLoad() }
        showLoadingFeedback()
        loadJob?.cancel()
        loadJob = scope.launch {
            try {
                val detail = withContext(Dispatchers.IO) { repository.getBookDetail(bookId) }
                val loadedCatalog = withContext(Dispatchers.IO) { repository.getCatalog(bookId) }
                if (loadedCatalog.isEmpty) {
                    showLoadError("目录为空")
                    return@launch
                }
                bookDetail = detail
                catalog = loadedCatalog
                recordReadingHistory(detail)
                bindCoverScreen(detail)
                val snapshot = progressRepository.load(bookId)
                val chapterIndex = resolveInitialChapterIndex(loadedCatalog, snapshot)
                currentChapterIndex = chapterIndex
                val chapterId = loadedCatalog.chapters[chapterIndex].chapterId
                // 显式指定章（intent chapter_id）时不得用旧章的进度锚点恢复页码。
                val restoreSnapshot = snapshot?.takeIf { it.chapterId == chapterId }
                loadChapterInternal(
                    chapterId = chapterId,
                    targetPage = null,
                    targetLastPage = false,
                    restoreSnapshot = restoreSnapshot
                )
                pendingRetry = null
                statusOverlay.hide()
                setChromeBarsVisible(true)
                // 封面态：正文顶底栏隐藏（原版封面页无顶栏/页脚，返回用系统 BACK），
                // 数据加载完成后把详情渲染到封面页。
                if (coverMode) setChromeBarsVisible(false)
                if (pendingAutoTts) {
                    pendingAutoTts = false
                    root.post { toggleTts() }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showLoadError(e.readerErrorMessage())
            }
        }
    }

    /**
     * 写阅读历史（task-24 / ACC-004：`reading_history` 此前恒为 0 行，
     * 导致「我的 → 浏览历史」无数据可展示）。打开一本书即记录一次，来源标为 `reader`。
     */
    private fun recordReadingHistory(detail: BookDetail) {
        val data = ShellServices.data ?: return
        val shelf = data.shelfRepository
        data.scope.launch(Dispatchers.IO) {
            runCatching { shelf.recordHistory(detail.book, resource = "reader") }
        }
    }

    private fun resolveInitialChapterIndex(
        loadedCatalog: Catalog,
        snapshot: ReadingProgressSnapshot?
    ): Int {        initialChapterId?.let { requested ->
            val index = loadedCatalog.chapters.indexOfFirst { it.chapterId == requested }
            if (index >= 0) return index
        }
        snapshot?.let {
            if (it.chapterIndex in loadedCatalog.chapters.indices &&
                loadedCatalog.chapters[it.chapterIndex].chapterId == it.chapterId
            ) {
                return it.chapterIndex
            }
            val index = loadedCatalog.chapters.indexOfFirst { chapter -> chapter.chapterId == it.chapterId }
            if (index >= 0) return index
        }
        return 0
    }

    private fun loadChapter(
        chapterId: String,
        targetPage: Int?,
        targetLastPage: Boolean,
        restoreSnapshot: ReadingProgressSnapshot? = null,
        showLoading: Boolean = true
    ) {
        pendingRetry = { loadChapter(chapterId, targetPage, targetLastPage, restoreSnapshot, showLoading = false) }
        showLoadingFeedback()
        loadJob?.cancel()
        loadJob = scope.launch {
            try {
                loadChapterInternal(chapterId, targetPage, targetLastPage, restoreSnapshot)
                pendingRetry = null
                statusOverlay.hide()
                setChromeBarsVisible(true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showLoadError(e.readerErrorMessage())
            }
        }
    }

    /** 拉章 + 分页 + 按锚点定位 + 渲染（suspend，调用方负责 loading/错误处理）。 */
    private suspend fun loadChapterInternal(
        chapterId: String,
        targetPage: Int?,
        targetLastPage: Boolean,
        restoreSnapshot: ReadingProgressSnapshot?
    ) {
        val chapter = chapterCache[chapterId]
            ?: withContext(Dispatchers.IO) { repository.getChapter(bookId, chapterId) }
                .also { chapterCache[chapterId] = it; trimChapterCache() }
        val spec = currentSpec()
        val paged = withContext(Dispatchers.Default) { paginate(chapter, spec) }
        pagedChapter = paged
        currentChapterIndex = catalog.chapters.indexOfFirst { it.chapterId == chapterId }
            .takeIf { it >= 0 } ?: chapter.chapterIndex
        invalidatePageBitmaps()
        val page = when {
            restoreSnapshot != null -> ReaderProgressMapper.restorePage(paged, restoreSnapshot)
            targetLastPage -> paged.pageCount - 1
            targetPage != null -> targetPage
            else -> 0
        }
        commitPage(page)
    }

    private fun paginate(chapter: ChapterContent, spec: ReaderLayoutSpec): PaginatedChapter {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = spec.fontSizePx.toFloat()
            typeface = ReaderFonts.typeface(spec.fontFamilyKey)
        }
        return ReaderPaginator(AndroidLineMeasurer(paint)).paginate(chapter, spec)
    }

    /**
     * 显示 loading 并记录起始时间（ACC-010）。
     *
     * 重试路径（错误态「重试」→ [pendingRetry]）会再次调用本方法；mock error 场景下
     * 失败在毫秒级返回，旧实现 loading 只闪 1–2 帧，等同「点重试无反馈」。
     * 这里把起始时间交给 [showLoadError] 补足最短展示（[LoadingFeedback.MIN_VISIBLE_MS]）。
     */
    private fun showLoadingFeedback() {
        errorFeedbackJob?.cancel()
        errorFeedbackJob = null
        loadingShownAtMs = SystemClock.uptimeMillis()
        // task-40 / P21：loading/error 为整页非稳态，隐藏阅读器顶/底栏（否则错误页上会同时出现
        // 顶栏返回箭头 + 状态层返回箭头两枚「←」，且底栏残留电量/时钟）。成功出正文后恢复。
        setChromeBarsVisible(false)
        // 封面态用封面页自带的 loading（原版同页三态），不再叠一层全屏 loading。
        if (coverMode) {
            coverScreen?.showLoading()
            return
        }
        statusOverlay.showLoading()
    }

    /** 顶/底栏可见性（loading/error 隐藏；正文就绪恢复；封面态恒隐藏）。 */
    private fun setChromeBarsVisible(visible: Boolean) {
        if (!::topBar.isInitialized || !::bottomBar.isInitialized) return
        val mode = if (visible && !coverMode) View.VISIBLE else View.GONE
        topBar.visibility = mode
        bottomBar.visibility = mode
    }

    // ------------------------------------------------------------------
    // 封面页（MODE_COVER）
    // ------------------------------------------------------------------

    /** 把已加载的书籍详情渲染到封面页，并回显本机关注态。 */
    private fun bindCoverScreen(detail: BookDetail) {
        val cover = coverScreen ?: return
        cover.render(detail)
        cover.setFollowing(ShellServices.followRepository?.isFollowing(bookId) == true)
    }

    /** 封面页「+ 关注」：与详情页同一份本机关注状态（`FollowRepository`）。 */
    private fun toggleCoverFollow() {
        val cover = coverScreen ?: return
        val repository = ShellServices.followRepository
        val next = com.example.novelreplica.feature.detail.model.DetailFollow.toggle(
            repository?.isFollowing(bookId) == true
        )
        repository?.setFollowing(bookId, next)
        cover.setFollowing(next)
        // 提示层位于封面页之上，可直接展示（数据层未装配时如实说明不持久化）。
        statusOverlay.showBoundaryTip(
            if (repository == null) "关注状态仅本页有效（数据层未装配）"
            else com.example.novelreplica.feature.detail.model.DetailFollow.toast(next)
        )
    }

    /**
     * 封面 → 正文（左滑完成 / 封面右上「听书」）。
     *
     * 不新建 Activity：把封面层移除并显示正文顶/底栏，正文分页结果在进入时已经就绪。
     */
    private fun leaveCoverToBody() {
        if (!coverMode) return
        coverMode = false
        menu.close(animated = false)
        coverScreen?.let { root.removeView(it) }
        coverScreen = null
        menu.setCoverMode(false)
        setChromeBarsVisible(true)
        updateChrome()
        if (pendingAutoTts) {
            pendingAutoTts = false
            root.post { toggleTts() }
        }
    }

    /**
     * 落到错误态；若 loading 还没显示够 [LoadingFeedback.MIN_VISIBLE_MS]，延后显示错误态。
     *
     * 期间如果用户再次点重试（新一次 [showLoadingFeedback]），延迟中的错误展示会被取消，
     * 不会把新的 loading 顶成旧错误。
     */
    private fun showLoadError(message: String) {
        errorFeedbackJob?.cancel()
        setChromeBarsVisible(false)
        // 封面态加载失败：错误态渲染在封面页内（原版同页三态），不盖一层全屏错误层。
        if (coverMode) {
            errorFeedbackJob = null
            coverScreen?.showError(message)
            return
        }
        val remaining = LoadingFeedback.remainingVisibleMs(
            SystemClock.uptimeMillis() - loadingShownAtMs
        )
        if (remaining <= 0L) {
            errorFeedbackJob = null
            statusOverlay.showError(message)
            return
        }
        errorFeedbackJob = scope.launch {
            delay(remaining)
            statusOverlay.showError(message)
        }
    }

    // ------------------------------------------------------------------
    // 渲染/翻页
    // ------------------------------------------------------------------

    private fun commitPage(pageIndex: Int) {
        val paged = pagedChapter ?: return
        currentPageIndex = pageIndex.coerceIn(0, (paged.pageCount - 1).coerceAtLeast(0))
        pager.mode = ReaderPageTurnMode.fromId(settings.pageTurnMode)
        pager.setPage(currentPageIndex, paged.pageCount, bitmapProvider())
        prefetchAround(currentPageIndex)
        updateChrome()
        recordProgress()
    }

    /**
     * 页 Bitmap 提供者：**只读缓存，绝不渲染**（Q2 P1-01）。
     * 未命中时调度后台预渲染并返回 null；`ReaderPagerView` 先铺纸色，渲染完成后 invalidate。
     */
    private fun bitmapProvider(): (Int) -> Bitmap? = { index ->
        val cached = bitmapCache.get(index)
        if (cached == null) requestPageRender(index)
        cached
    }

    /** 预取当前页 ±1（翻页时下一帧通常已在缓存里）。 */
    private fun prefetchAround(center: Int) {
        for (index in center - 1..center + 1) requestPageRender(index)
    }

    /**
     * 把一页的绘制丢到后台线程（Q2 P1-01：`StaticLayout` 构建 + 整屏 Bitmap 分配都不在 UI 线程）。
     *
     * 去重 + 代数校验：重排/旋转后旧任务结果按 [renderGeneration] 丢弃，避免画到旧页。
     */
    private fun requestPageRender(pageIndex: Int) {
        val paged = pagedChapter ?: return
        if (pageIndex < 0 || pageIndex >= paged.pageCount) return
        if (bitmapCache.get(pageIndex) != null) return
        synchronized(pendingRender) {
            if (!pendingRender.add(pageIndex)) return
        }
        val spec = paged.spec
        val currentPalette = palette
        val width = viewportWidth()
        val height = viewportHeight()
        val generation = renderGeneration
        renderExecutor.execute {
            val bitmap = try {
                // renderPages 惰性规划也发生在后台线程（首次绘制不再阻塞 UI）。
                val page = paged.renderPages.getOrNull(pageIndex)
                if (page == null) {
                    null
                } else {
                    renderThreadRenderer.bind(spec, currentPalette, paperTexture)
                    renderThreadRenderer.renderToBitmap(page, width, height)
                }
            } catch (t: Throwable) {
                // 渲染失败降级为纸色占位（P2-08：至少留下可诊断日志，不伪装成网络错误）。
                Log.e(TAG, "页 Bitmap 预渲染失败 page=$pageIndex", t)
                null
            }
            handler.post {
                synchronized(pendingRender) { pendingRender.remove(pageIndex) }
                if (bitmap != null && generation == renderGeneration &&
                    pagedChapter === paged && !isFinishing && !isDestroyed
                ) {
                    bitmapCache.put(pageIndex, bitmap)
                    pager.invalidate()
                }
            }
        }
    }

    private fun viewportWidth(): Int = root.width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels

    private fun viewportHeight(): Int = root.height.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels

    /** 缓存失效：清 Bitmap + 递增代数（进行中的后台任务结果会被丢弃）。 */
    private fun invalidatePageBitmaps() {
        renderGeneration++
        synchronized(pendingRender) { pendingRender.clear() }
        bitmapCache.evictAll()
    }

    private fun turnPage(direction: TurnDirection) {
        val paged = pagedChapter ?: return
        when (
            val result = ChapterNavigator.turn(
                direction = direction,
                currentChapterIndex = currentChapterIndex,
                currentPageIndex = currentPageIndex,
                pageCount = paged.pageCount,
                totalChapters = catalog.totalChapters
            )
        ) {
            is PageTurnResult.SameChapter -> {
                currentPageIndex = result.pageIndex
                pager.setPage(currentPageIndex, paged.pageCount, bitmapProvider())
                prefetchAround(currentPageIndex)
                updateChrome()
                recordProgress()
            }

            is PageTurnResult.NextChapter -> switchChapter(result.chapterIndex, targetLastPage = false)
            is PageTurnResult.PreviousChapter -> switchChapter(result.chapterIndex, targetLastPage = true)
            is PageTurnResult.Boundary -> statusOverlay.showBoundaryTip(result.message)
        }
    }

    private fun switchChapter(chapterIndex: Int, targetLastPage: Boolean) {
        if (chapterIndex !in catalog.chapters.indices) {
            statusOverlay.showBoundaryTip(
                if (targetLastPage) ChapterNavigator.MESSAGE_FIRST_PAGE else ChapterNavigator.MESSAGE_LAST_PAGE
            )
            return
        }
        menu.close(animated = false)
        catalogSheet.close()
        // 封面态里选章（目录/进度条/上一章/下一章）即视为「开始阅读」：收起封面进入正文。
        if (coverMode) leaveCoverToBody()
        loadChapter(
            chapterId = catalog.chapters[chapterIndex].chapterId,
            targetPage = null,
            targetLastPage = targetLastPage
        )
    }

    /** 设置变化后的重排：记录当前段落锚点 → 新参数分页 → 锚点定位（防抖 120ms）。 */
    private var reflowRunnable: Runnable? = null

    private fun scheduleReflow() {
        reflowRunnable?.let { handler.removeCallbacks(it) }
        val runnable = Runnable { reflowKeepingPosition() }
        reflowRunnable = runnable
        handler.postDelayed(runnable, REFLOW_DEBOUNCE_MS)
    }

    private fun reflowKeepingPosition() {
        val paged = pagedChapter ?: return
        val chapter = paged.chapter
        val oldSnapshot = ReaderProgressMapper.snapshotOf(
            paged = paged,
            pageIndex = currentPageIndex,
            bookId = bookId,
            updatedAtMs = System.currentTimeMillis()
        )
        val spec = currentSpec()
        loadJob?.cancel()
        loadJob = scope.launch {
            try {
                val newPaged = withContext(Dispatchers.Default) { paginate(chapter, spec) }
                pagedChapter = newPaged
                invalidatePageBitmaps()
                val target = oldSnapshot?.let { ReaderProgressMapper.restorePage(newPaged, it) } ?: 0
                commitPage(target)
                statusOverlay.hide()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showLoadError(e.readerErrorMessage())
            }
        }
    }

    // ------------------------------------------------------------------
    // 设置/主题
    // ------------------------------------------------------------------

    private fun updateSettings(reflow: Boolean, transform: (com.example.novelreplica.core.model.ReaderSettings) -> com.example.novelreplica.core.model.ReaderSettings) {
        val previous = settings
        val next = transform(previous)
        settings = next
        settingsStore.save(next)
        settingsPanel.bind(next)
        menu.applyTheme(palette)
        if (next.themeId != previous.themeId) {
            applyPalette()
        }
        if (next.pageTurnMode != previous.pageTurnMode) {
            pager.mode = ReaderPageTurnMode.fromId(next.pageTurnMode)
        }
        if (reflow) scheduleReflow()
    }

    private fun applyPalette() {
        palette = ReaderTheme.palette(settings.themeId)
        root.setBackgroundColor(palette.background)
        topBar.applyTheme(palette)
        bottomBar.applyTheme(palette)
        statusOverlay.applyTheme(palette)
        menu.applyTheme(palette)
        catalogSheet.applyTheme(palette)
        settingsPanel.applyTheme(palette)
        commentsSheet.applyTheme(palette)
        ttsBall.setTint(palette)
        settingsPanel.bind(settings)
        // 纸色占位 + 缓存失效（主题切换只换色不重排，Q2 P1-01/P1-03）。
        pager.placeholderColor = palette.background
        invalidatePageBitmaps()
        pager.refresh()
        applySystemBarAppearance()
    }

    private fun applySystemBarAppearance() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        val night = ReaderTheme.isNightTheme(settings.themeId)
        controller.isAppearanceLightStatusBars = !night
        controller.isAppearanceLightNavigationBars = !night
    }

    private fun toggleDayNight() {
        updateSettings(reflow = false) {
            ReaderSettingsMutator.setIntelligentTheme(ReaderSettingsMutator.toggleDayNight(it), false)
        }
        menu.applyTheme(palette)
        menu.bindChapters(currentChapterIndex, catalog.totalChapters)
    }

    /** 系统日/夜（`key_intelligent_theme=true` 时在 onCreate / 打开开关时应用）。 */
    private fun applySystemTheme() {
        val nextTheme = if (isSystemNight()) settings.darkThemeId else settings.dayThemeId
        val next = settings.copy(themeId = nextTheme)
        settings = next
        settingsStore.save(next)
        applyPalette()
        settingsPanel.bind(next)
    }

    private fun isSystemNight(): Boolean =
        (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES

    private fun applyBrightness(value: Int) {
        val brightness = (value.coerceIn(1, 100)) / 100f
        window.attributes = window.attributes.apply { screenBrightness = brightness }
    }

    private fun openSettings() {
        menu.close(animated = false)
        settingsPanel.bind(settings)
        settingsPanel.bindUiState(
            eyeCare = uiPrefs.eyeCare(),
            autoRead = autoReadEnabled,
            paperTextureId = paperTexture.id,
            commentsEnabled = uiPrefs.commentsEnabled(),
            volumeKeyTurn = uiPrefs.volumeKeyTurn(),
            lockScreenTime = uiPrefs.lockScreenTime(),
            progressPercent = settings.progressType == 2,
            intelligentTheme = settings.intelligentTheme
        )
        settingsPanel.open()
    }

    private fun openCatalog() {
        menu.close(animated = false)
        val paged = pagedChapter
        catalogSheet.bind(
            book = bookDetail,
            newCatalog = catalog,
            currentChapterIndex = currentChapterIndex,
            currentChapterPercent = paged?.let { (currentPageIndex + 1) * 100 / it.pageCount } ?: 0
        )
        catalogSheet.open()
    }

    private fun toggleMenu() {
        if (menu.isOpen) {
            menu.close()
        } else if (coverMode && (!::catalog.isInitialized || catalog.isEmpty)) {
            // 封面态数据未就绪（loading/error）时不弹空菜单。
            statusOverlay.showBoundaryTip("书籍信息尚未加载完成")
        } else if (!catalogSheet.isOpen() && !settingsPanel.isOpen() && !commentsSheet.isOpen()) {
            menu.bindChapters(currentChapterIndex, catalog.totalChapters)
            menu.setDownloaded(downloader.isDownloaded(bookId, catalog.totalChapters))
            menu.setCommentEnabled(uiPrefs.commentsEnabled())
            refreshShelfState()
            menu.open()
        }
    }

    // ------------------------------------------------------------------
    // task-23 新增入口：下载 / 评论 / ⋮ / 听书 / 护眼 / 纸纹 / 自动阅读
    // ------------------------------------------------------------------

    /** 菜单「加入书架」：真实写入 `:core:data` 书架（失败/未装配时给明确提示）。 */
    private fun addCurrentBookToShelf() {
        val shelf = ShellServices.data?.shelfRepository
        val book = bookDetail?.book
        val action = AddToShelfAction(shelf)
        scope.launch {
            val result = action.add(bookId, book)
            if (result == AddToShelfResult.ADDED || result == AddToShelfResult.ALREADY_ON_SHELF) {
                menu.setOnShelf(true)
            }
            statusOverlay.showBoundaryTip(AddToShelfAction.tip(result))
        }
    }

    /** 书架入口打开菜单时同步按钮态（已在架 → 「已在书架」）。 */
    private fun refreshShelfState() {
        val shelf = ShellServices.data?.shelfRepository ?: return
        scope.launch {
            val onShelf = runCatching { shelf.isOnShelf(bookId) }.getOrDefault(false)
            menu.setOnShelf(onShelf)
        }
    }

    /**
     * 顶栏「←」/系统返回的阅读器出口（task-24 / ACC-002）。
     *
     * 与旧实现的区别：旧链路走 `onBackPressedDispatcher`，菜单打开时只会 `menu.close()`，
     * 表现为「点返回没反应」。现在：先收菜单 → 落阅读进度 → `finish()` 回上一页（扉页/列表）。
     */
    private fun backFromReader() {
        if (menu.isOpen) menu.close(animated = false)
        // 封面态没有「上一页正文」，直接退出到来源页（与原版一致：封面页的返回 = 离开阅读器）。
        if (coverMode) {
            finish()
            return
        }
        flushProgressNow()
        finish()
    }

    /** 菜单「下载」：整本缓存到本地文件（真实 IO，进度/结果均有提示）。 */
    private fun startDownload() {
        if (!::catalog.isInitialized || catalog.isEmpty) {
            statusOverlay.showBoundaryTip("目录尚未加载完成，暂时无法下载")
            return
        }
        if (downloadJob?.isActive == true) {
            statusOverlay.showBoundaryTip("正在缓存，请稍候…")
            return
        }
        if (downloader.isDownloaded(bookId, catalog.totalChapters)) {
            menu.setDownloaded(true)
            statusOverlay.showBoundaryTip(
                "已缓存全部 ${catalog.totalChapters} 章 · ${ChapterDownloadQueue.formatBytes(downloader.cachedBytes(bookId))}"
            )
            return
        }
        val targetCatalog = catalog
        statusOverlay.showBoundaryTip("开始缓存 ${targetCatalog.totalChapters} 章…")
        downloadJob = scope.launch {
            val progress = withContext(Dispatchers.IO) {
                downloader.downloadBook(bookId, targetCatalog) { snapshot ->
                    // 进度回调来自 IO 线程：只节流提示，最终结果统一在下方展示。
                    if (snapshot.isFinished || snapshot.completed % 5 == 0) {
                        handler.post {
                            statusOverlay.showBoundaryTip(ChapterDownloadQueue.progressLabel(snapshot))
                        }
                    }
                }
            }
            menu.setDownloaded(progress.state == ChapterDownloadState.COMPLETED)
            statusOverlay.showBoundaryTip(
                when (progress.state) {
                    ChapterDownloadState.COMPLETED -> ChapterDownloadQueue.completeLabel(progress)
                    ChapterDownloadState.FAILED -> ChapterDownloadQueue.failureLabel(progress)
                    else -> "缓存未完成"
                }
            )
        }
    }

    /** 菜单「评论」：本地评论页（mock 数据；关闭开关时给明确提示）。 */
    private fun openComments() {
        if (!uiPrefs.commentsEnabled()) {
            statusOverlay.showBoundaryTip("评论入口已在 设置·其他·评论设置 中关闭")
            return
        }
        val book = bookDetail?.book
        if (book == null) {
            statusOverlay.showBoundaryTip("书籍信息尚未加载完成")
            return
        }
        menu.close(animated = false)
        commentsSheet.applyTheme(palette)
        commentsSheet.bind(book.bookId, book.name)
        commentsSheet.open()
    }

    /** 菜单「⋮」：原版更多菜单（本地项全部有真实行为）。 */
    private fun openMoreMenu() {
        val items = arrayOf("阅读设置", "更多设置", "书评", "书籍详情")
        AlertDialog.Builder(this)
            .setTitle("更多")
            .setItems(items) { _, which ->
                when (which) {
                    0, 1 -> openSettings()
                    2 -> openComments()
                    3 -> openBookDetail()
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    /** 跳转书籍详情（=阅读器扉页），先把阅读进度落库。 */
    private fun openBookDetail() {
        flushProgressNow()
        ShellServices.navigator.openDetail(bookId, from = "reader")
    }

    /** 听书球可见性：仅在阅读菜单展开时显示（原版 022/023/024 对照实证）。 */
    private fun applyTtsBallVisibility(menuOpen: Boolean) {
        ttsBall.visibility = if (ReaderTtsBallSpec.isVisible(menuOpen)) View.VISIBLE else View.GONE
    }

    /** 听书悬浮球：播放/暂停当前页（无 TTS 引擎时由控制器给明确降级提示）。 */
    private fun toggleTts() {
        val paged = pagedChapter
        if (paged == null) {
            statusOverlay.showBoundaryTip("正文尚未加载完成")
            return
        }
        val page = paged.renderPages.getOrNull(currentPageIndex)
        val text = TtsTextBuilder.pageText(page)
        val state = ttsController.toggle(text)
        ttsState = state
        ttsBall.setPlaying(state == TtsPlaybackState.PLAYING)
        if (state == TtsPlaybackState.PLAYING) {
            statusOverlay.showBoundaryTip("听书：朗读当前页")
        }
    }

    /** 护眼模式：暖色遮罩（真实像素变化；状态持久化到 `ReaderUiPrefs`）。 */
    private fun setEyeCare(enabled: Boolean) {
        uiPrefs.setEyeCare(enabled)
        if (enabled) {
            eyeCareOverlay.setBackgroundColor(
                withAlpha(ReaderUiPrefs.EYE_CARE_COLOR, ReaderUiPrefs.EYE_CARE_ALPHA)
            )
            eyeCareOverlay.visibility = View.VISIBLE
        } else {
            eyeCareOverlay.visibility = View.GONE
        }
        statusOverlay.showBoundaryTip(if (enabled) "护眼模式已开启" else "护眼模式已关闭")
    }

    /** 背景纸纹：4 档真实重渲染。 */
    private fun setPaperTexture(id: Int) {
        val texture = PaperTexture.fromId(id)
        if (texture == paperTexture) return
        paperTexture = texture
        uiPrefs.setPaperTexture(texture.id)
        invalidatePageBitmaps()
        pager.placeholderColor = palette.background
        pager.refresh()
        statusOverlay.showBoundaryTip("背景图：${texture.label}")
    }

    /** 开启/关闭自动阅读（每 [ReaderUiPrefs.AUTO_READ_INTERVAL_MS] 翻一页）。 */
    private fun setAutoRead(enabled: Boolean) {
        autoReadEnabled = enabled
        uiPrefs.setAutoRead(enabled)
        handler.removeCallbacks(autoReadTick)
        if (enabled) {
            statusOverlay.showBoundaryTip("自动阅读已开启")
            handler.postDelayed(autoReadTick, ReaderUiPrefs.AUTO_READ_INTERVAL_MS)
        } else {
            statusOverlay.showBoundaryTip("自动阅读已关闭")
        }
    }

    private val autoReadTick = object : Runnable {
        override fun run() {
            if (!autoReadEnabled) return
            turnPage(TurnDirection.NEXT)
            handler.postDelayed(this, ReaderUiPrefs.AUTO_READ_INTERVAL_MS)
        }
    }

    // ------------------------------------------------------------------
    // 进度
    // ------------------------------------------------------------------

    private fun recordProgress() {
        val paged = pagedChapter ?: return
        ReaderProgressMapper.snapshotOf(paged, currentPageIndex, bookId, System.currentTimeMillis())
            ?.let { snapshot ->
                autoSaver.record(snapshot)
                // Q2 P0-01：同步到 :core:data 内存聚合器，让应用级 20s flushIfDue 有脏数据可写。
                progressRepository.record(snapshot)
            }
    }

    private fun flushProgressNow() {
        autoSaver.takePending()?.let { saveSnapshot(it) }
    }

    /**
     * 落盘：优先用 `:core:data` 的应用级 scope（Activity 销毁后仍能写完，避免 P2-03 取消竞态）；
     * 未装配时退回本 Activity scope，并加 [NonCancellable] 保证 onStop 的保存不被立即取消。
     */
    private fun saveSnapshot(snapshot: ReadingProgressSnapshot) {
        val appScope = ShellServices.data?.scope
        if (appScope != null) {
            appScope.launch(Dispatchers.IO) { progressRepository.save(snapshot) }
        } else {
            scope.launch(Dispatchers.IO + NonCancellable) { progressRepository.save(snapshot) }
        }
    }

    // ------------------------------------------------------------------
    // 顶/底栏
    // ------------------------------------------------------------------

    private fun updateChrome() {
        val paged = pagedChapter
        if (paged == null) {
            bottomBar.setPageText("")
            topBar.setTitle(bookDetail?.book?.name ?: "")
            return
        }
        val progressText = when (settings.progressType) {
            2 -> "${(currentPageIndex + 1) * 100 / paged.pageCount}%"
            else -> "${currentPageIndex + 1}/${paged.pageCount}"
        }
        bottomBar.setPageText(progressText)
        val title = if (currentPageIndex == 0) {
            bookDetail?.book?.name ?: paged.chapter.title
        } else {
            paged.chapter.title
        }
        topBar.setTitle(title)
        updateClock()
        menu.bindChapters(currentChapterIndex, if (::catalog.isInitialized) catalog.totalChapters else 0)
    }

    private fun updateClock() {
        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        bottomBar.setTimeText(time)
    }

    // ------------------------------------------------------------------
    // 生命周期
    // ------------------------------------------------------------------

    /**
     * 旋转 / 分屏 / 尺寸变化（Q2 P1-04 修复）。
     *
     * Manifest 声明了 `configChanges=orientation|screenSize|...`，Activity **不会重建**，
     * 因此必须主动：失效整屏 Bitmap（旧尺寸）→ 按新视口重排 → 保持段落锚点。
     * `post` 到 root 是为了等新尺寸测量完成（`onConfigurationChanged` 时 `root.width` 仍是旧值）。
     */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        root.post { onViewportChanged() }
    }

    private fun onViewportChanged() {
        if (isFinishing || isDestroyed) return
        val paged = pagedChapter
        invalidatePageBitmaps()
        pager.placeholderColor = palette.background
        pager.refresh()
        if (paged != null && ::catalog.isInitialized) {
            // 沿用现有 anchors 重排（字号/行距不变，只换视口宽高 → 指纹变化 → 走锚点恢复）。
            reflowKeepingPosition()
        }
    }

    /**
     * 本机阅读时长累计（task-38 / P19：书架「今日已读 N 分钟」的数据源）。
     *
     * 只在**前台**计时（`onResume` → `onPause`）；写入 `:core:data` 的
     * `reading_time.xml`（KV 同步落盘，杀进程后仍在）。不足 1s 的切换不计，
     * 避免频繁前后台切换产生噪声。统计口径与本机数据一致，不接服务端（D-05）。
     */
    private fun accumulateReadingTime() {
        val start = readingResumeAtMs
        readingResumeAtMs = 0L
        if (start <= 0L) return
        val elapsedMs = SystemClock.elapsedRealtime() - start
        if (elapsedMs < MIN_READING_SESSION_MS) return
        ShellServices.readingTimeRepository?.addSeconds(elapsedMs / 1000L)
    }

    override fun onResume() {
        super.onResume()
        readingResumeAtMs = SystemClock.elapsedRealtime()
        handler.removeCallbacks(progressTick)
        handler.post(progressTick)
        handler.removeCallbacks(clockTick)
        handler.post(clockTick)
        // 自动阅读在后台暂停，回前台恢复节奏。
        handler.removeCallbacks(autoReadTick)
        if (autoReadEnabled) handler.postDelayed(autoReadTick, ReaderUiPrefs.AUTO_READ_INTERVAL_MS)
        try {
            ContextCompat.registerReceiver(
                this,
                batteryReceiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        } catch (_: SecurityException) {
            // 个别 ROM 对系统粘性广播注册有额外限制：电量显示降级，不影响阅读。
        }
    }

    override fun onPause() {
        flushProgressNow()
        accumulateReadingTime()
        handler.removeCallbacks(progressTick)
        handler.removeCallbacks(clockTick)
        handler.removeCallbacks(autoReadTick)
        // 离开页面即停止朗读，避免后台继续发声。
        if (::ttsController.isInitialized && ttsState == TtsPlaybackState.PLAYING) ttsController.stop()
        try {
            unregisterReceiver(batteryReceiver)
        } catch (_: IllegalArgumentException) {
            // 未注册（onResume 前异常路径）时忽略
        }
        super.onPause()
    }

    override fun onStop() {
        flushProgressNow()
        super.onStop()
    }

    override fun onDestroy() {
        loadJob?.cancel()
        downloadJob?.cancel()
        if (::ttsController.isInitialized) ttsController.release()
        scope.cancel()
        handler.removeCallbacksAndMessages(null)
        invalidatePageBitmaps()
        renderExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun trimChapterCache() {
        while (chapterCache.size > CHAPTER_CACHE_SIZE) {
            val eldest = chapterCache.keys.firstOrNull() ?: break
            chapterCache.remove(eldest)
        }
    }

    private fun currentSpec(): ReaderLayoutSpec {
        val metrics = resources.displayMetrics
        val width = root.width.takeIf { it > 0 } ?: metrics.widthPixels
        val height = root.height.takeIf { it > 0 } ?: metrics.heightPixels
        return ReaderTypography.spec(settings, width, height, metrics.density)
    }

    private fun Throwable.readerErrorMessage(): String {
        val apiError = (this as? ApiException)?.error?.message
        return apiError?.takeIf { it.isNotBlank() } ?: "网络出错，请点击重试"
    }

    companion object {
        const val EXTRA_BOOK_ID: String = "book_id"
        const val EXTRA_CHAPTER_ID: String = "chapter_id"
        const val EXTRA_MOCK_SCENARIO: String = "mock_scenario"

        /** 是否先出封面页（`MODE_COVER`）；键名与 `:app-shell ReplicaExtras.SHOW_COVER` 一致。 */
        const val EXTRA_SHOW_COVER: String = "show_cover"

        /** task-23：详情页「听书」胶囊 → 进入阅读器后自动开始听书（键与 app-shell 一致）。 */
        const val EXTRA_AUTO_TTS: String = "auto_tts"

        /** debug 直启默认书（与 `core:net` mock 数据第一本一致）。 */
        const val DEFAULT_BOOK_ID: String = "9000000000000000001"

        private const val MATCH_PARENT = FrameLayout.LayoutParams.MATCH_PARENT
        private const val PROGRESS_TICK_MS: Long = 600L
        private const val CLOCK_TICK_MS: Long = 30_000L
        private const val REFLOW_DEBOUNCE_MS: Long = 120L
        private const val CHAPTER_CACHE_SIZE: Int = 3

        /** 前台阅读会话最短计时（task-38：不足 1s 的切换不计入「今日已读」）。 */
        private const val MIN_READING_SESSION_MS: Long = 1_000L

        private const val TAG: String = "ReaderActivity"

        /**
         * 页 Bitmap LRU 上限（**按字节**计，Q2 P1-01）。
         * 1080×2400 ARGB_8888 单页 = 10,368,000 B ≈ 9.9 MiB → 本上限约容纳 3 页，
         * 与修复前"3 页"内存口径一致，但按 sizeOf 精确计量、不依赖屏尺寸。
         */
        private const val BITMAP_CACHE_MAX_BYTES: Int = 32 * 1024 * 1024

        /** 供 `:app` / 其他模块启动阅读器。 */
        fun newIntent(
            context: Context,
            bookId: String,
            chapterId: String? = null,
            showCover: Boolean = chapterId == null
        ): Intent =
            Intent(context, ReaderActivity::class.java).apply {
                putExtra(EXTRA_BOOK_ID, bookId)
                putExtra(EXTRA_SHOW_COVER, showCover)
                if (chapterId != null) putExtra(EXTRA_CHAPTER_ID, chapterId)
            }
    }
}
