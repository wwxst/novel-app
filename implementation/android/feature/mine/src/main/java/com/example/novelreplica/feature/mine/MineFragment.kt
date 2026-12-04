package com.example.novelreplica.feature.mine

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.novelreplica.core.data.api.SkinMode
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin
import com.example.novelreplica.shell.ShellServices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * 我的 Tab 内容（T11；`pages/05-tab-mine.md`）。
 *
 * 结构（未登录态，实测）：
 * - 顶部渐变 `#F4F7F4 → #EDF7EB`：搜索条（热词「经典老歌400首」）+ 月亮图标 + 汉堡菜单（→ 设置）；
 * - 登录区：60dp 圆形头像占位 + 「点击登录/注册」18sp Bold（登录流程未复刻，点击提示）；
 * - 功能宫格 5 项：浏览历史 / 我的消息 / 创作中心 / 我的预约 / 我的点赞（第 5 项原版被截断，推断）；
 * - 设置入口：`设置` 卡行 + 顶部汉堡，两处都跳 `:feature:mine.SettingsActivity`。
 *
 * 范围外（`implementation-plan.md T11` / `ARCHITECTURE.md §2.2`）：
 * - 原版「追漫卡」与「为你推荐」feed 未复刻（本次 W1D 只做我的页骨架与真实入口）；
 * - 登录 / 消息 / 创作中心 / 预约 / 点赞页面均未实现 → 占位页并显示原版 Activity 线索，
 *   不臆造页面内容；
 * - 外壳用纯代码搭建（与 reader/shelf 一致），不新增 XML 布局。
 */
class MineFragment : Fragment() {

    private lateinit var contentScroll: ScrollView
    private lateinit var emptyView: View
    private lateinit var errorView: View
    private var dataReady: Boolean = false

    /** 顶部搜索条文案（热词轮播，task-38 / P19）。 */
    private lateinit var searchHint: TextView

    private var hints: List<String> = listOf(MineSearchBarSpec.PLACEHOLDER)
    private var hintIndex: Int = 0

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val hintHandler = Handler(Looper.getMainLooper())

    /** 轮播任务：每 [MineSearchBarSpec.ROTATION_INTERVAL_MS] 换下一条文案。 */
    private val hintRotator = object : Runnable {
        override fun run() {
            if (!::searchHint.isInitialized) return
            hintIndex = MineSearchBarSpec.nextIndex(hintIndex, hints.size)
            searchHint.text = hints[hintIndex]
            hintHandler.postDelayed(this, MineSearchBarSpec.ROTATION_INTERVAL_MS)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val context = requireContext()
        dataReady = ShellServices.isInstalled

        val root = FrameLayout(context).apply { setBackgroundColor(AppSkin.pageBackground()) }
        val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        column.addView(buildTopBlock(context))
        column.addView(buildFunctionGrid(context))
        column.addView(buildSettingsCard(context))
        column.addView(View(context), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, context.dp(24)))

        contentScroll = ScrollView(context).apply {
            isFillViewport = true
            addView(
                column,
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            )
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        root.addView(contentScroll)

        emptyView = buildStateView(context, MineStrings.EMPTY, action = null)
        errorView = buildStateView(context, MineStrings.ERROR, action = MineStrings.RETRY) { retry() }
        root.addView(emptyView)
        root.addView(errorView)
        return root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        render()
        loadSearchHints()
    }

    override fun onResume() {
        super.onResume()
        startHintRotation()
    }

    override fun onPause() {
        stopHintRotation()
        super.onPause()
    }

    override fun onDestroy() {
        stopHintRotation()
        scope.cancel()
        super.onDestroy()
    }

    /**
     * 搜索条文案池（task-38 / P19）：占位符 + 最近搜索关键词 + 热词。
     *
     * 数据来自本机 `:core:data` `SearchRepository`（复刻自写 mock 热词 + Room 搜索历史），
     * 不接原服务、不复制原版 UGC。加载失败时退回占位符（不显示错误态，搜索条不阻塞页面）。
     */
    private fun loadSearchHints() {
        val repository = ShellServices.data?.searchRepository ?: return
        scope.launch {
            val hot = runCatching { repository.getHotWords() }.getOrDefault(emptyList())
            val history = runCatching { repository.getHistory() }.getOrNull()
                ?.map { it.keyword }
                .orEmpty()
            hints = MineSearchBarSpec.hints(hot, history)
            hintIndex = 0
            if (::searchHint.isInitialized) searchHint.text = hints[hintIndex]
            // 文案池到位后再启动轮播（onResume 时文案池可能还是单条占位符）。
            if (isResumed) startHintRotation()
        }
    }

    private fun startHintRotation() {
        hintHandler.removeCallbacks(hintRotator)
        if (hints.size <= 1) return
        hintHandler.postDelayed(hintRotator, MineSearchBarSpec.ROTATION_INTERVAL_MS)
    }

    private fun stopHintRotation() {
        hintHandler.removeCallbacks(hintRotator)
    }

    // ---------------------------------------------------------------------
    // 顶部区块（渐变 + 搜索行 + 登录区）
    // ---------------------------------------------------------------------

    /**
     * 顶部区块（渐变 + 搜索行 + 登录区）。
     *
     * task-38 / P19（B-10 / VS-P3-13）：搜索条按原版 015/055 帧收敛：
     * 白底胶囊 **755×99px**（287.6×37.7dp）、x52..806、y72..170；左侧补自绘放大镜图标；
     * 文案由 `MineSearchBarSpec` 轮播（占位符 → 最近搜索词 → 热词，周期 4s，推断值）。
     */
    private fun buildTopBlock(context: Context): View {
        val block = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = context.mineHeaderGradient()
            setPaddingDp(
                MineSearchBarSpec.HEADER_H_PADDING_DP,
                MineSearchBarSpec.HEADER_TOP_PADDING_DP,
                // task-40 / P21：原版顶部图标槽右缘距屏 16dp（搜索条左缘仍 20dp，结构不对称）。
                MineIconSpec.HEADER_RIGHT_PADDING_DP,
                Tokens.Dimens.SPACE_16
            )
        }

        val searchRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val searchPill = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = context.rounded(AppSkin.cardBackground(), MineSearchBarSpec.PILL_HEIGHT_DP / 2f)
            setPaddingDp(MineSearchBarSpec.PILL_START_PADDING_DP, 0, MineSearchBarSpec.PILL_START_PADDING_DP, 0)
            isClickable = true
            // 我的页搜索条 → 统一搜索页（`pages/05-tab-mine.md §1` 顶部搜索条）。
            setOnClickListener { ShellServices.navigator.openSearch(from = "mine") }
        }
        searchPill.addView(
            MineSearchGlyphView(context),
            LinearLayout.LayoutParams(
                context.dp(MineSearchBarSpec.GLYPH_SIZE_DP),
                context.dp(MineSearchBarSpec.GLYPH_SIZE_DP)
            )
        )
        searchHint = context.textView(
            hints[hintIndex],
            Tokens.TypeSizes.SIZE_14,
            AppSkin.secondaryText()
        ).apply {
            gravity = Gravity.CENTER_VERTICAL
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPaddingDp(left = MineSearchBarSpec.GLYPH_GAP_DP)
        }
        searchPill.addView(
            searchHint,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        searchRow.addView(
            searchPill,
            LinearLayout.LayoutParams(
                context.dp(MineSearchBarSpec.PILL_WIDTH_DP),
                context.dp(MineSearchBarSpec.PILL_HEIGHT_DP)
            )
        )
        // 原版右侧图标区：月亮槽 [859,90][922,153] + 汉堡槽 [975,90][1038,153]（各 24dp，
        // 槽间距 20dp、右边距 16dp）。task-40 / P21：字符「☾/≡」替换为 24dp 自绘图标
        // （原版墨迹 45×47 / 40×36px，复刻字符墨迹仅 20×31 / 37×25px 且整体偏移）。
        searchRow.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        val night = MineMoonGlyphView(context).apply {
            contentDescription = "夜间模式"
            isClickable = true
            // task-24 / ACC-005：月亮图标为**真实全局夜间切换**（不是误导 toast）。
            setOnClickListener { toggleGlobalSkin() }
        }
        searchRow.addView(
            night,
            LinearLayout.LayoutParams(
                context.dp(MineIconSpec.TOP_SLOT_DP),
                context.dp(MineIconSpec.TOP_SLOT_DP)
            )
        )
        val menu = MineMenuGlyphView(context).apply {
            contentDescription = "更多"
            isClickable = true
            // 汉堡菜单 → 设置（原版菜单项未采集；设置入口真实存在，见 MineContracts）。
            setOnClickListener { openSettings() }
        }
        searchRow.addView(
            menu,
            LinearLayout.LayoutParams(
                context.dp(MineIconSpec.TOP_SLOT_DP),
                context.dp(MineIconSpec.TOP_SLOT_DP)
            ).apply { marginStart = context.dp(MineIconSpec.TOP_ICON_GAP_DP) }
        )
        block.addView(
            searchRow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                context.dp(MineSearchBarSpec.PILL_HEIGHT_DP)
            )
        )

        val loginRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            // 登录流程未复刻（`ARCHITECTURE.md §2.2` 无账号体系）。
            setOnClickListener { context.toast(MineStrings.LOGIN_UNIMPLEMENTED) }
        }
        val avatar = FrameLayout(context).apply {
            background = context.circle(0xFF5B8FE8.toInt())
        }
        avatar.addView(
            context.textView("我", Tokens.TypeSizes.SIZE_20, Tokens.Colors.BADGE_HOT_TEXT, bold = true).apply {
                gravity = Gravity.CENTER
            },
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        loginRow.addView(
            avatar,
            LinearLayout.LayoutParams(context.dp(MineMetrics.AVATAR_SIZE_DP), context.dp(MineMetrics.AVATAR_SIZE_DP))
        )
        val names = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        names.addView(
            context.textView(
                MineStrings.LOGIN_PROMPT,
                Tokens.TypeSizes.SIZE_18,
                AppSkin.primaryText(),
                bold = true
            )
        )
        // P12 / V-MINE-04：原版 015 登录区只有「点击登录/注册」一行，无副标题；
        // 旧实现多出「登录后可同步书架与阅读进度」，本轮删除以对齐原版。
        loginRow.addView(
            names,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = context.dp(Tokens.Dimens.SPACE_16)
            }
        )
        loginRow.addView(
            context.textView(MineStrings.ARROW, Tokens.TypeSizes.SIZE_20, AppSkin.secondaryText())
        )
        block.addView(
            loginRow,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, context.dp(80)).apply {
                topMargin = context.dp(8)
            }
        )
        return block
    }

    // ---------------------------------------------------------------------
    // 功能宫格（5 个真实入口）
    // ---------------------------------------------------------------------

    /**
     * 功能宫格（5 个真实入口）。
     *
     * task-31 / P12（VS-P2-12 / V-MINE-01 收敛）：原版 015 是**白色卡片容器 + 细线描边图标
     * （24dp）+ 12sp 标签**，图标无底板。旧实现用「灰色圆角底板 + 单字」，本轮改为
     * [MineLineIconView] 自绘线性图标（时钟/气泡/创作者/日历/心形，不复制原版 drawable）。
     */
    private fun buildFunctionGrid(context: Context): View {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPaddingDp(8, Tokens.Dimens.SPACE_16, 8, Tokens.Dimens.SPACE_16)
        }
        MineEntry.DISPLAY_ORDER.forEach { entry ->
            val cell = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                isClickable = true
                setPaddingDp(top = 4, bottom = 4)
                setOnClickListener { onEntryClick(entry) }
            }
            cell.addView(
                MineLineIconView(context, entry.icon),
                LinearLayout.LayoutParams(
                    context.dp(MineIconSpec.SIZE_DP),
                    context.dp(MineIconSpec.SIZE_DP)
                )
            )
            cell.addView(
                context.textView(entry.label, Tokens.TypeSizes.SIZE_12, AppSkin.primaryText()).apply {
                    gravity = Gravity.CENTER
                    setPaddingDp(top = MineIconSpec.LABEL_GAP_DP)
                },
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            )
            row.addView(cell, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            background = context.rounded(AppSkin.cardBackground(), Tokens.Dimens.RADIUS_CARD)
            addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        return FrameLayout(context).apply {
            setPaddingDp(Tokens.Dimens.SPACE_16, 0, Tokens.Dimens.SPACE_16, 0)
            addView(
                card,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }
    }

    // ---------------------------------------------------------------------
    // 设置入口
    // ---------------------------------------------------------------------

    private fun buildSettingsCard(context: Context): View {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = context.rounded(AppSkin.cardBackground(), Tokens.Dimens.RADIUS_CARD)
        }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPaddingDp(Tokens.Dimens.SPACE_16, 0, Tokens.Dimens.SPACE_16, 0)
            isClickable = true
            setOnClickListener { openSettings() }
        }
        row.addView(
            context.textView(MineStrings.SETTINGS, Tokens.TypeSizes.SIZE_14, AppSkin.primaryText()),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        row.addView(
            context.textView(MineStrings.ARROW, Tokens.TypeSizes.SIZE_18, AppSkin.secondaryText())
        )
        card.addView(
            row,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, context.dp(MineMetrics.SETTINGS_ROW_HEIGHT_DP))
        )
        // 卡片外边距：左右 16dp（列表页口径）
        return FrameLayout(context).apply {
            setPaddingDp(Tokens.Dimens.SPACE_16, 0, Tokens.Dimens.SPACE_16, 0)
            addView(
                card,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }
    }

    // ---------------------------------------------------------------------
    // 三态 / 导航
    // ---------------------------------------------------------------------

    private fun render() {
        if (!::contentScroll.isInitialized) return
        val state = MineStates.derive(MineEntry.DISPLAY_ORDER, dataReady)
        contentScroll.visibility = if (state == MinePageState.ERROR) View.GONE else View.VISIBLE
        emptyView.visibility = if (state == MinePageState.EMPTY) View.VISIBLE else View.GONE
        errorView.visibility = if (state == MinePageState.ERROR) View.VISIBLE else View.GONE
    }

    private fun retry() {
        dataReady = ShellServices.isInstalled
        render()
    }

    private fun onEntryClick(entry: MineEntry) {
        when (MineRoutes.routeOf(entry)) {
            MineRoute.SETTINGS -> openSettings()
            MineRoute.HISTORY -> startActivity(Intent(requireContext(), HistoryActivity::class.java))
            MineRoute.MESSAGE -> startActivity(Intent(requireContext(), MessagesActivity::class.java))
            // 未实现入口：明确提示（含原版 Activity 线索），不再打开整页占位。
            MineRoute.UNIMPLEMENTED -> requireContext().toast(MineRoutes.unimplementedTip(entry))
        }
    }

    /**
     * 全局夜间切换（task-24 / ACC-005）：写 `key_skin_mode` → 重建当前主框架，
     * 使首页/我的/设置等页面按 [AppSkin] 深色板重绘（旧版月亮图标仅弹误导 toast）。
     */
    private fun toggleGlobalSkin() {
        val theme = ShellServices.theme
        if (theme == null) {
            requireContext().toast("主题服务未就绪")
            return
        }
        val next = if (theme.isDark()) SkinMode.LIGHT else SkinMode.DARK
        theme.setMode(next)
        requireContext().toast(if (next == SkinMode.DARK) "已切换为深色（全局）" else "已切换为浅色（全局）")
        activity?.recreate()
    }

    private fun openSettings() {
        // RootNavigator 反射 `:feature:mine.SettingsActivity`（ActivityNames.SETTINGS）；缺失时降级不崩溃。
        ShellServices.navigator.openSettings()
    }

    private fun buildStateView(
        context: Context,
        message: String,
        action: String?,
        onAction: (() -> Unit)? = null
    ): View {
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            setBackgroundColor(AppSkin.pageBackground())
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        column.addView(
            context.textView(message, Tokens.TypeSizes.SIZE_14, AppSkin.secondaryText()).apply {
                gravity = Gravity.CENTER
            }
        )
        if (action != null && onAction != null) {
            column.addView(
                context.orangePill(action) { onAction() },
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    gravity = Gravity.CENTER_HORIZONTAL
                    topMargin = context.dp(20)
                }
            )
        }
        return column
    }
}

/** 供调试/日志核对：我的页入口数量（5 项实测宫格）。 */
internal val MINE_ENTRY_COUNT: Int = MineEntry.DISPLAY_ORDER.size
