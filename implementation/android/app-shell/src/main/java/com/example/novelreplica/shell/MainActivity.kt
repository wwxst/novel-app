package com.example.novelreplica.shell

import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.novelreplica.core.ui.tokens.AppSkin
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.shell.boot.BootGate
import com.example.novelreplica.shell.databinding.ActivityMainBinding
import com.example.novelreplica.shell.nav.HomeChannel
import com.example.novelreplica.shell.nav.ReaderLaunchParams
import com.example.novelreplica.shell.nav.ReplicaExtras
import com.example.novelreplica.shell.nav.ShellTab
import com.example.novelreplica.shell.nav.ShellTabs
import com.example.novelreplica.shell.ui.FloatingBallPolicy
import kotlinx.coroutines.launch

/**
 * 主框架 Activity（T07 验收 1/2/4/5/6/7）。
 *
 * - 单 Activity + `FrameLayout` 容器 + Fragment 切换（add/show/hide 保留各 Tab 状态与滚动位置）；
 * - 底部 4 tab：书城 / 分类 / 书架 / 我的（纯文字 16sp、44dp、选中 Bold 黑、未选 `#999`）；
 * - 全局字号缩放：`attachBaseContext` 用 [com.example.novelreplica.shell.font.FontScaleController] 包装；
 * - 返回行为：非首 Tab 时返回键先回书城；书城再返回才退出（`pages/10-navigation-and-state.md`）。
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var tabs: List<ShellTab>
    private var selectedTab: ShellTab = ShellTab.HOME
    private var appliedFontScale: Float = 1f

    /** 已应用的皮肤（task-24 / ACC-005：设置页切皮肤后返回时重建整壳）。 */
    private var appliedDark: Boolean = false

    override fun attachBaseContext(newBase: Context) {
        // 全局字号缩放：Application.onCreate 已完成 ShellServices.install，这里可安全读取。
        val wrapped = ShellServices.fontScale?.wrap(newBase) ?: newBase
        super.attachBaseContext(wrapped)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        appliedFontScale = ShellServices.fontScale?.scale ?: 1f
        appliedDark = ShellServices.theme?.isDark() ?: false
        ShellServices.theme?.apply(this)
        applySkinBackground()
        applyWindowInsets()

        tabs = ShellTabs.all(includeCategory = true)
        setupTabBar()
        setupContinueBall()
        ShellServices.attachBottomBarController { visible -> setChromeVisible(visible) }

        val restored = savedInstanceState?.getString(STATE_SELECTED_TAB)
            ?.let { runCatching { ShellTab.valueOf(it) }.getOrNull() }
        val fromIntent = intent?.getStringExtra(ReplicaExtras.TAB)
            ?.let { runCatching { ShellTab.valueOf(it) }.getOrNull() }
        selectTab(restored ?: fromIntent ?: ShellTab.HOME, force = true)
        ShellServices.attachTabSwitcher { tab ->
            selectTab(tab)
            true
        }
        ShellServices.appSettings?.let { settings -> BootGate(settings).maybeShow(this) }

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (selectedTab != ShellTab.HOME) {
                        selectTab(ShellTab.HOME)
                    } else {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        )
    }

    override fun onResume() {
        super.onResume()
        // 设置页改了全局字号后回到主框架：重建以应用新缩放。
        val current = ShellServices.fontScale?.scale ?: 1f
        if (current != appliedFontScale) {
            appliedFontScale = current
            recreate()
            return
        }
        // task-24 / ACC-005：皮肤（夜间模式）变化同样重建整壳，让首页/我的/设置读取新色板。
        val dark = ShellServices.theme?.isDark() ?: false
        if (dark != appliedDark) {
            appliedDark = dark
            recreate()
        }
    }

    /**
     * 把 [AppSkin] 页面底色应用到外壳（根层 + 底栏），并把 [tab] 对应的状态栏带底色
     * 应用到内容容器（task-28 / V-HOME-01：原版 010/015/053 顶部 `#EDF6EB`/`#EDF7EB`/`#F4FEF2`）。
     *
     * 状态栏区的颜色由 `shellContent` 顶部 padding 区域露出，因此必须随 Tab 切换同步更新；
     * 否则首页顶部仍是 `#F6F6F6`（v2 对照实测的问题）。
     */
    private fun applySkinBackground(tab: ShellTab = selectedTab) {
        val page = AppSkin.pageBackground()
        binding.root.setBackgroundColor(page)
        binding.shellContent.setBackgroundColor(AppSkin.shellTopColor(tab.name))
        // 底栏保持原版实测 #FAFAFA（不能覆盖成页底 #F6F6F6，否则 V-HOME-06 回退）。
        binding.shellBottomTab.setBackgroundColor(AppSkin.tabBarBackground())
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_SELECTED_TAB, selectedTab.name)
    }

    override fun onDestroy() {
        ShellServices.attachTabSwitcher(null)
        ShellServices.attachBottomBarController(null)
        super.onDestroy()
    }

    private fun applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            // 状态栏 24dp 由内容区顶部 padding 消费；首页容器的 24dp spacer 在 feature 宿主里关闭。
            binding.shellContent.setPadding(0, bars.top, 0, 0)
            binding.shellBottomTab.setPadding(0, 0, 0, bars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(binding.root)
    }

    private fun setupTabBar() {
        binding.shellBottomTab.setTabs(tabs.map { getString(titleRes(it)) })
        binding.shellBottomTab.onTabSelected = { index ->
            selectTab(ShellTab.fromIndex(index))
        }
    }

    /**
     * 悬浮球（task-23 / VS-P2-03）：首页 / 书架 / 我的三页显示，分类页隐藏；
     * 点击读到最近一本书（阅读历史 → 书架第一本 → 明确提示），不是假按钮。
     */
    private fun setupContinueBall() {
        binding.shellContinueBall.onTap = { continueReading() }
        updateContinueBall(selectedTab)
    }

    private fun updateContinueBall(tab: ShellTab) {
        binding.shellContinueBall.visibility =
            if (FloatingBallPolicy.isVisible(tab.name)) View.VISIBLE else View.GONE
    }

    /**
     * 显示/隐藏外壳底栏与悬浮球（task-40 / P21，ACC-012 ⑦）。
     *
     * 书架多选态由 `:feature:shelf` 经 [ShellServices.setBottomBarVisible] 调用：原版多选态底部
     * 只有「加入书架/删除」，没有 4 Tab，留着会误触离开多选。切 Tab / 离开书架时恢复可见。
     */
    private fun setChromeVisible(visible: Boolean) {
        binding.shellBottomTab.visibility = if (visible) View.VISIBLE else View.GONE
        binding.shellContinueBall.visibility = when {
            !visible -> View.GONE
            FloatingBallPolicy.isVisible(selectedTab.name) -> View.VISIBLE
            else -> View.GONE
        }
    }

    private fun continueReading() {
        val data = ShellServices.data
        if (data == null) {
            toast("数据服务未就绪，无法继续阅读")
            return
        }
        lifecycleScope.launch {
            val history = runCatching { data.shelfRepository.getHistory(1) }.getOrDefault(emptyList())
            val bookId = history.firstOrNull()?.bookId
                ?: runCatching { data.shelfRepository.getShelf() }.getOrNull()
                    ?.firstOrNull()?.bookId
            if (bookId == null) {
                toast("还没有阅读记录，先去书城挑一本吧")
                return@launch
            }
            ShellServices.navigator.openReader(
                ReaderLaunchParams(
                    bookId = bookId,
                    from = "continue_ball",
                    source = "continue_ball",
                    showCover = false
                )
            )
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    /** 切换 Tab：add/show/hide，保留每个 Tab 的 View 状态与滚动位置。 */
    private fun selectTab(tab: ShellTab, force: Boolean = false) {
        if (!force && tab == selectedTab &&
            supportFragmentManager.findFragmentByTag(tagOf(tab)) != null
        ) {
            return
        }
        selectedTab = tab
        binding.shellBottomTab.select(tab.index, notify = false)
        // 切 Tab 时恢复外壳底栏（防止书架多选态隐藏后切走一直无底栏）。
        setChromeVisible(true)
        updateContinueBall(tab)
        applySkinBackground(tab)

        val manager = supportFragmentManager
        val transaction = manager.beginTransaction()
        manager.fragments.forEach { fragment ->
            if (fragment.tag?.startsWith(TAG_PREFIX) == true) {
                transaction.hide(fragment)
            }
        }
        val tag = tagOf(tab)
        val existing = manager.findFragmentByTag(tag)
        if (existing != null) {
            transaction.show(existing)
        } else {
            transaction.add(binding.shellContent.id, createFragment(tab), tag)
        }
        transaction.commit()
    }

    private fun createFragment(tab: ShellTab): Fragment =
        ShellFragmentResolver.resolve(tab) ?: run {
            // Q2 P1-05：占位降级必须响亮（否则"构建绿 + 占位页"会被误判为已装配）。
            Log.e(
                TAG,
                "Tab 内容 Fragment 未装配，回退占位页: tab=$tab, 期望类=${ShellFragmentResolver.fragmentClassNames(tab)}"
            )
            val title = getString(titleRes(tab))
            val hint = getString(hintRes(tab))
            if (tab == ShellTab.HOME) {
                PlaceholderFragment.newHomeInstance(title, hint)
            } else {
                PlaceholderFragment.newPlainInstance(title, hint)
            }
        }

    private fun titleRes(tab: ShellTab): Int = when (tab) {
        ShellTab.HOME -> R.string.shell_tab_home
        ShellTab.CATEGORY -> R.string.shell_tab_category
        ShellTab.SHELF -> R.string.shell_tab_shelf
        ShellTab.MINE -> R.string.shell_tab_mine
    }

    private fun hintRes(tab: ShellTab): Int = when (tab) {
        ShellTab.HOME -> R.string.shell_placeholder_hint_home
        ShellTab.CATEGORY -> R.string.shell_placeholder_hint_category
        ShellTab.SHELF -> R.string.shell_placeholder_hint_shelf
        ShellTab.MINE -> R.string.shell_placeholder_hint_mine
    }

    private fun tagOf(tab: ShellTab): String = TAG_PREFIX + tab.name

    /** 读首页频道 extra（书城 Tab 内切换频道用；未实现频道切换时仅保留入口）。 */
    @Suppress("unused")
    private fun homeChannelFromIntent(): HomeChannel? =
        intent?.getStringExtra(ReplicaExtras.HOME_CHANNEL)
            ?.let { runCatching { HomeChannel.valueOf(it) }.getOrNull() }

    companion object {
        private const val TAG: String = "MainActivity"
        private const val TAG_PREFIX: String = "tab_"
        private const val STATE_SELECTED_TAB: String = "state_selected_tab"

        /** 首页搜索行高度（T07 验收 2 三段式：24 + 48 + 38dp）。 */
        const val HOME_SEARCH_ROW_DP: Int = Tokens.Dimens.HEIGHT_SEARCH_ROW

        /** 首页频道行高度。 */
        const val HOME_CHANNEL_ROW_DP: Int = Tokens.Dimens.HEIGHT_CHANNEL_TAB_ROW
    }
}
