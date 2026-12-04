package com.example.novelreplica.feature.detail

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.example.novelreplica.core.data.api.BookRepository
import com.example.novelreplica.core.model.BookDetail
import com.example.novelreplica.feature.detail.model.DetailAction
import com.example.novelreplica.feature.detail.model.DetailFollow
import com.example.novelreplica.feature.detail.model.DetailNavigation
import com.example.novelreplica.feature.detail.model.DetailPhase
import com.example.novelreplica.feature.detail.model.DetailReducer
import com.example.novelreplica.feature.detail.model.DetailUiState
import com.example.novelreplica.feature.detail.ui.DetailScreenView
import com.example.novelreplica.feature.detail.ui.IntroMoreSheet
import com.example.novelreplica.shell.ShellServices
import com.example.novelreplica.shell.nav.ReplicaExtras
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * 详情扉页 Activity（T12；`pages/07-book-detail.md`）。
 *
 * 重要：原版**没有独立书籍详情 Activity**——书籍详情就是 `ReaderActivity` 的第一页（扉页），
 * 左滑进入正文（`10-navigation-and-state.md §1`）。复刻把扉页放在 :feature:detail
 * （阅读器模块当前未实现 `MODE_COVER`，见 WAVE1-READER-STATUS.md §7-1），
 * 因此本 Activity 即"阅读器扉页"的等价页：
 * - 入口：`ReplicaNavigator.openDetail(bookId)`（首页/榜单/搜索等）；
 * - 左滑：`ReplicaNavigator.openReader(...)`，`showCover=false`（正文在 ReaderActivity）；
 * - 整页无可滚动内容（实测），只有 加载 / 内容 / 错误（手动重试）三态。
 *
 * 冻结 FQN（`ActivityNames.DETAIL`）：`com.example.novelreplica.feature.detail.BookDetailActivity`。
 */
class BookDetailActivity : AppCompatActivity() {

    private val state = MutableStateFlow(DetailUiState())
    private lateinit var screen: DetailScreenView
    private var bookId: String = DEFAULT_BOOK_ID
    private var loadJob: Job? = null
    private var currentDetail: BookDetail? = null

    override fun attachBaseContext(newBase: Context) {
        // 全局字号档位（WAVE1-STATUS §8-5：feature 自己的 Activity 需各自消费）。
        super.attachBaseContext(ShellServices.fontScale?.wrap(newBase) ?: newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ShellServices.theme?.apply(this)
        bookId = intent?.getStringExtra(ReplicaExtras.BOOK_ID)?.takeIf { it.isNotBlank() }
            ?: DEFAULT_BOOK_ID
        // 来源入口（home/rank_full/search）随 Intent 透传，仅供日志/复盘；导航参数统一 from=detail。
        val from = intent?.getStringExtra(ReplicaExtras.FROM) ?: "home"
        android.util.Log.d(TAG, "详情扉页 bookId=$bookId from=$from")

        screen = DetailScreenView(this)
        screen.onRetry = { loadDetail() }
        screen.onRead = { openReader() }
        screen.onListen = { openReader(listen = true) }
        // task-31 / P12：「更多书评」蓝链必须有反馈（原版为评论列表页，复刻无该页面 → 明确提示）。
        screen.onMoreReviews = {
            Toast.makeText(
                this,
                "更多书评：复刻范围外（原版评论列表页未实现）",
                Toast.LENGTH_SHORT
            ).show()
        }
        // task-36 / ACC-011 #1：关注写本机状态并切换文案（原版关注需登录，账号体系属范围外）。
        screen.onFollowClick = { toggleFollow() }
        // task-36 / ACC-011 #2：简介「更多」打开真实弹层（完整简介 + 范围差异说明）。
        screen.onMoreIntro = { currentDetail?.let { IntroMoreSheet(this, it).show() } }
        setContentView(screen)
        applyImmersive()
        loadDetail()
    }

    /**
     * 全屏沉浸（task-23 / VS-P2-04）：原版 028 详情页**无状态栏**，复刻此前把
     * 16:46 + 信号/电池压在纸色顶部。这里隐藏状态栏（左右/上下 insets 也不再消费），
     * 内容延伸到屏幕顶部；下滑手势可临时唤出系统栏（不改变页面布局）。
     */
    private fun applyImmersive() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = true
        controller.isAppearanceLightNavigationBars = true
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        // 不再消费状态栏 inset：详情是单屏纸色页，隐藏系统栏后内容从 y=0 开始。
        ViewCompat.setOnApplyWindowInsetsListener(screen) { _, insets -> insets }
        ViewCompat.requestApplyInsets(screen)
    }

    private fun loadDetail() {
        val repository: BookRepository? = ShellServices.data?.bookRepository
        state.value = DetailReducer.reduce(state.value, DetailAction.LoadStarted)
        screen.showLoading()
        if (repository == null) {
            state.value = DetailReducer.reduce(
                state.value,
                DetailAction.Failed("数据服务未就绪（ShellServices 未装配）")
            )
            render(state.value)
            return
        }
        loadJob?.cancel()
        loadJob = lifecycleScope.launch {
            runCatching { repository.getBookDetail(bookId) }
                .onSuccess { detail ->
                    state.value = DetailReducer.reduce(state.value, DetailAction.Loaded(detail))
                    currentDetail = detail
                    // task-36 / ACC-011：进入页面即回显本机关注态（重启/重进仍保持）。
                    screen.setFollowing(ShellServices.followRepository?.isFollowing(bookId) == true)
                    render(state.value)
                }
                .onFailure { error ->
                    state.value = DetailReducer.reduce(
                        state.value,
                        DetailAction.Failed(error.message ?: DetailReducer.DEFAULT_ERROR_MESSAGE)
                    )
                    render(state.value)
                }
        }
    }

    private fun render(uiState: DetailUiState) {
        when (uiState.phase) {
            DetailPhase.LOADING -> screen.showLoading()
            DetailPhase.ERROR -> screen.showError(
                uiState.errorMessage ?: DetailReducer.DEFAULT_ERROR_MESSAGE
            )

            DetailPhase.CONTENT -> uiState.detail?.let { screen.render(it) }
        }
    }

    /** 左滑补齐完成后：进入正文（原版唯一入口；复刻不提供"开始阅读"按钮）。 */
    private fun openReader() {
        openReader(listen = false)
    }

    /**
     * 「+ 关注」点击（task-36 / ACC-011）：读本机状态 → 取反 → 写 [com.example.novelreplica.core.data.api.FollowRepository]
     * → 立即切换按钮文案并给 toast。
     *
     * 未装配数据层（预览/异常启动）时只切换 UI 文案并提示「本机状态未持久化」，
     * 不静默、不冒充持久化成功。
     */
    private fun toggleFollow() {
        val repository = ShellServices.followRepository
        val following = repository?.isFollowing(bookId) == true
        val next = DetailFollow.toggle(following)
        repository?.setFollowing(bookId, next)
        screen.setFollowing(next)
        val message = if (repository == null) {
            "关注状态仅本页有效（数据层未装配）"
        } else {
            DetailFollow.toast(next)
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    /**
     * 进入正文；[listen] = true 时（详情右上「听书」胶囊）带上听书启动标记，
     * 阅读器加载完成后尝试开启本地 TTS（无引擎时给明确降级提示，不做假按钮）。
     */
    private fun openReader(listen: Boolean) {
        val detail = currentDetail ?: return
        val params = DetailNavigation.readerParams(detail.book)
        ShellServices.navigator.openReader(
            if (listen) params.copy(autoTts = true) else params
        )
    }

    override fun onDestroy() {
        loadJob?.cancel()
        loadJob = null
        super.onDestroy()
    }

    companion object {
        private const val TAG: String = "BookDetailActivity"

        /** debug 直启/预览回退书籍（mock 第一本，与 ReaderActivity 的默认一致）。 */
        const val DEFAULT_BOOK_ID: String = "9000000000000000001"

        /** 冻结 FQN（勿改包名/类名，`app-shell ActivityNames.DETAIL` 反射查找）。 */
        const val ACTIVITY_FQN: String = "com.example.novelreplica.feature.detail.BookDetailActivity"
    }
}
