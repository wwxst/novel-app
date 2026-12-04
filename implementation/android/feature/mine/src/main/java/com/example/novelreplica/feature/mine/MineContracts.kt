package com.example.novelreplica.feature.mine

/**
 * 我的页纯逻辑层（无 Android 依赖，可单测）：入口映射 / 页面三态 / 尺寸文案常量。
 *
 * 入口取「实测真实存在」的宫格文案（`pages/05-tab-mine.md §1`：浏览历史 / 我的消息 /
 * 创作中心 / 我的预约 / 我的点…），**不臆造**原版没有的入口；第 5 项右侧被渐隐截断，
 * 按 `research/page-inventory/page-inventory.md` P-MINE-19/20「我的点赞」推断并标注。
 * 设置入口来自页面清单 `mine_tab_settings_content_description` + P-SET-01「我的 → 设置」。
 */
object MineMetrics {

    /** 顶部搜索行高 44dp（`pages/05-tab-mine.md §2`：top_header_layout 高 44.2dp）。 */
    const val HEADER_ROW_DP: Int = 44

    /** 登录头像 60dp 圆（同 §2「视觉 60dp 圆」）。 */
    const val AVATAR_SIZE_DP: Int = 60

    /** 功能宫格图标 24dp（同 §2「图标 24dp + 文字 12sp」）。 */
    const val GRID_ICON_SIZE_DP: Int = 24

    /** 功能宫格行高 64dp（`pages/05-tab-mine.md §2` y≈400–560 为图标+文字两行）。 */
    const val GRID_ROW_HEIGHT_DP: Int = 64

    /** 设置列表行高 52dp。 */
    const val SETTINGS_ROW_HEIGHT_DP: Int = 52
}

/** 我的页文案（全部来自实测；括号内标注推断项）。 */
object MineStrings {

    /** 我的页顶部搜索条热词（实测 `pages/05-tab-mine.md §1`：「经典老歌400首」）。 */
    const val SEARCH_HINT: String = "经典老歌400首"
    const val LOGIN_PROMPT: String = "点击登录/注册"
    const val NIGHT_ICON: String = "☾"
    const val MENU_ICON: String = "≡"
    const val SETTINGS: String = "设置"
    const val ARROW: String = "›"
    const val EMPTY: String = "暂无可用功能"
    const val ERROR: String = "数据未就绪，请点击重试"
    const val RETRY: String = "重试"
    const val LOGIN_UNIMPLEMENTED: String = "登录流程未在本次复刻范围（原版 LoginActivity）"

    /** 设置页文案。 */
    const val FONT_SIZE: String = "字体大小"
    const val SKIN_MODE: String = "夜间模式"
    const val SKIN_LIGHT: String = "浅色"
    const val SKIN_DARK: String = "深色"
    const val CLEAR_CACHE: String = "清理缓存"
    const val CLEAR_ACTION: String = "清理"
    const val ABOUT: String = "关于"
    const val BACK: String = "‹"
    const val SETTINGS_DATA_MISSING: String = "设置数据未装配（ShellServices 未就绪）"
}

/**
 * 我的页功能宫格入口（5 项，顺序与实测一致）。
 *
 * - 前 4 项文案为实测（`pages/05-tab-mine.md §1`）；`我的预约` 原版 Activity 未取证；
 * - 第 5 项原版被截断为「我的点…」，按 page-inventory 的「我的点赞」推断（P-MINE-19/20）；
 * - task-24 / ACC-004：历史 / 消息改为**真实页面**（读本地 `reading_history` / 本地 mock 列表），
 *   其余入口点击给明确「未实现」提示（不再静默、也不再整页占位）；设置入口另走 [MineRoute.SETTINGS]。
 */
enum class MineEntry(
    val label: String,
    val originalActivity: String?,
    /** 宫格线性图标（原版 015 实为描边图标，P12 用自绘近似替换旧的「单字+灰底板」）。 */
    val icon: MineIcon
) {
    HISTORY("浏览历史", "RecordActivity（阅读记录页）", MineIcon.CLOCK),
    MESSAGE("我的消息", "MyMessageActivity", MineIcon.CHAT),
    CREATOR("创作中心", "CreatorCenterActivity", MineIcon.CREATOR),
    RESERVATION("我的预约", null, MineIcon.CALENDAR),
    LIKE("我的点赞", "MineLikeActivity", MineIcon.HEART);

    companion object {
        /** 宫格展示顺序（= 实测从左到右）。 */
        val DISPLAY_ORDER: List<MineEntry> = entries.toList()
    }
}

/** 入口跳转目标（task-24 / ACC-004：占位页 → 真实页或明确提示）。 */
enum class MineRoute {
    /** 设置 Activity（`:feature:mine.SettingsActivity`，已实现）。 */
    SETTINGS,

    /** 浏览历史（读 `reading_history`，可点回阅读器）。 */
    HISTORY,

    /** 我的消息（本地 mock 列表）。 */
    MESSAGE,

    /** 未实现入口 → 点击给明确 toast（不再打开整页占位）。 */
    UNIMPLEMENTED
}

/** 入口 → 路由映射（纯函数，可单测）。 */
object MineRoutes {

    fun routeOf(entry: MineEntry): MineRoute = when (entry) {
        MineEntry.HISTORY -> MineRoute.HISTORY
        MineEntry.MESSAGE -> MineRoute.MESSAGE
        MineEntry.CREATOR,
        MineEntry.RESERVATION,
        MineEntry.LIKE -> MineRoute.UNIMPLEMENTED
    }

    /** 未实现入口的 toast 文案（点击必有反馈，且说明原因/原版入口线索）。 */
    fun unimplementedTip(entry: MineEntry): String {
        // task-26 / ACC-new-004：三个未实现入口的反馈格式统一为「复刻范围外，原版入口 X」；
        // 「我的预约」在 APK 清单里没有定位到对应 Activity（research R-10 未定位页面），
        // 为避免编造类名，这里给可追溯的「未定位」线索而非留空。
        val clue = entry.originalActivity ?: "未定位（research R-10）"
        return "「${entry.label}」未实现（复刻范围外，原版入口 $clue）"
    }

    /** 历史/消息页标题（沿用入口名，便于验收对照）。 */
    fun pageTitle(entry: MineEntry): String = entry.label
}

/**
 * 我的页顶部搜索条规格（task-38 / P19，VS-P3-13 / B-10 收口）。
 *
 * 原版证据（1080×2400@420dpi）：
 * - 015 / 055 / 034 三帧搜索条均为**白底胶囊**，bbox `x52..806 / y72..170`
 *   → **755×99px = 287.6×37.7dp**，左侧距屏 20dp、距状态栏底 9px（`pages/05-tab-mine.md §2`、X-03）；
 * - 右侧月亮/汉堡图标区 `x867..1026`（两枚 30dp 槽位 + 20dp 右边距）；
 * - 搜索条**文案会变化**：015「音乐热榜100首，我的歌占一半」、055「请输入书名或作者名」、
 *   034「四合院」（= 最近一次搜索关键词）→ 原版为**占位符 + 热词/历史词轮播**；
 *   轮播周期原版未采集 → 复刻取 4s（推断，`rotationIntervalMs` 显式登记）。
 *
 * 复刻此前：786×89px、x42、y97（18dp 内边距 + 34dp 高 + WRAP 图标），且**无放大镜图标**、
 * 文案恒为「经典老歌400首」（不轮播）。
 */
object MineSearchBarSpec {

    /** 胶囊宽 287.6dp（原版 015 实测 755px）。 */
    const val PILL_WIDTH_DP: Float = 287.6f

    /** 胶囊高 37.7dp（原版 015 实测 99px；横带 y72..170）。 */
    const val PILL_HEIGHT_DP: Float = 37.7f

    /** 顶部块左右内边距 20dp（原版 x52 ≈ 19.8dp）。 */
    const val HEADER_H_PADDING_DP: Int = 20

    /** 顶部块上内边距 3.4dp（原版胶囊顶 y72 − 状态栏底 63 = 9px）。 */
    const val HEADER_TOP_PADDING_DP: Float = 3.4f

    /** 右侧每个图标槽 30dp（原版 867..1026 共 159px ≈ 两枚 30dp + 间隙）。 */
    const val ICON_SLOT_DP: Int = 30

    /** 胶囊内放大镜图标 16dp（原版 055 图标约 36px）。 */
    const val GLYPH_SIZE_DP: Int = 16

    /** 胶囊内左内边距 14dp（放大镜距胶囊左缘）。 */
    const val PILL_START_PADDING_DP: Int = 14

    /** 图标与文案间距 6dp。 */
    const val GLYPH_GAP_DP: Int = 6

    /** 轮播周期 4s（推断：原版多帧文案不同、周期未采集）。 */
    const val ROTATION_INTERVAL_MS: Long = 4_000L

    /** 无历史/热词时的占位符（原版 055 实测「请输入书名或作者名」）。 */
    const val PLACEHOLDER: String = "请输入书名或作者名"

    /** 原版热词样例（015 实测文案；复刻无服务端热词，保留一条实测样例作为兜底）。 */
    const val FALLBACK_HOT_WORD: String = "音乐热榜100首，我的歌占一半"

    /**
     * 轮播文案：占位符 → 最近搜索关键词（原版 034 实测）→ 热词（原版 015 实测）。
     * 去重、去空白，最多 4 条（避免长列表拖慢轮播）。
     */
    fun hints(hotWords: List<String>, historyKeywords: List<String>): List<String> {
        val pool = (historyKeywords + hotWords)
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != PLACEHOLDER }
            .distinct()
            .take(MAX_HINTS - 1)
        val all = listOf(PLACEHOLDER) + pool
        return if (all.size == 1) all + FALLBACK_HOT_WORD else all
    }

    /** 下一个轮播下标（循环；size ≤ 0 时返回 0，不崩溃）。 */
    fun nextIndex(current: Int, size: Int): Int = if (size <= 0) 0 else (current + 1) % size

    /** 轮播上限条数（含占位符）。 */
    const val MAX_HINTS: Int = 4
}

/** 我的页三态。 */
enum class MinePageState {
    NORMAL,
    EMPTY,
    ERROR
}

/** 三态推导（纯函数）：数据未装配 → 错误；入口配置为空 → 空态；否则正常。 */
object MineStates {

    fun derive(entries: List<MineEntry>, dataReady: Boolean): MinePageState = when {
        !dataReady -> MinePageState.ERROR
        entries.isEmpty() -> MinePageState.EMPTY
        else -> MinePageState.NORMAL
    }
}

/** 占位页/设置页 Intent extra key（feature 内部契约，不改 app-shell 冻结 key）。 */
object MineExtras {
    const val PLACEHOLDER_TITLE: String = "mine_placeholder_title"
    const val PLACEHOLDER_DETAIL: String = "mine_placeholder_detail"
    const val PLACEHOLDER_SUBTITLE: String = "mine_placeholder_subtitle"
}
