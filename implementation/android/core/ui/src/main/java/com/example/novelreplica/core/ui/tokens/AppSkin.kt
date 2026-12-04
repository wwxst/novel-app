package com.example.novelreplica.core.ui.tokens

/**
 * App 全局皮肤色板（task-24 / ACC-005：夜间模式真实生效）。
 *
 * 背景：WAVE1/2 的 `key_skin_mode` 只写 prefs + 改窗口底色，页面里所有颜色仍直接取
 * [Tokens] 常量（浅色），所以验收看到「状态文案=深色但界面全白」。本轮把页面**基色**
 * 收敛到本对象：日间（LIGHT）返回 [Tokens] 原值，夜间（DARK）返回深色板。
 *
 * 使用约束：
 * - 只在 **View 构建/绑定时** 读取（页面重建后自然生效）；不要在静态 `const` 里用；
 * - 阅读器正文不使用本对象（阅读器有 7 套纸色主题，见 `ReaderTheme`），
 *   全局夜间只影响「非阅读器」的 App 外壳与列表页；
 * - 皮肤来源：`app_settings.key_skin_mode`（`SkinMode.LIGHT/DARK`），由
 *   `:app-shell` 的 `AppThemeController` 在安装与切换时调用 [setDark] 同步。
 */
object AppSkin {

    // ------------------------------------------------------------------
    // 夜间色值（页面底/卡片/文字/分隔线）
    // ------------------------------------------------------------------

    /** 夜间页面底色（比卡片更暗，保证卡片有层次）。 */
    const val DARK_PAGE: Int = 0xFF121212.toInt()

    /** 夜间卡片底色。 */
    const val DARK_CARD: Int = 0xFF1E1E1E.toInt()

    /** 夜间主文字（近白，避免纯白刺眼）。 */
    const val DARK_TEXT_PRIMARY: Int = 0xFFE8E8E8.toInt()

    /** 夜间次要文字。 */
    const val DARK_TEXT_SECONDARY: Int = 0xFFA6A6A6.toInt()

    /** 夜间三级文字。 */
    const val DARK_TEXT_TERTIARY: Int = 0xFF7D7D7D.toInt()

    /** 夜间分隔线（白色低透明度）。 */
    const val DARK_DIVIDER: Int = 0x1FFFFFFF

    /** 夜间搜索胶囊底色。 */
    const val DARK_SEARCH_BG: Int = 0xFF262626.toInt()

    /** 夜间榜单顶部装饰底色。 */
    const val DARK_RANK_TOP: Int = 0xFF241C14.toInt()

    /** 夜间榜单左侧类型栏底色。 */
    const val DARK_RANK_SIDEBAR: Int = 0xFF181818.toInt()

    /** 夜间登录横幅底色。 */
    const val DARK_BANNER_LOGIN: Int = 0xFF23261F.toInt()

    /** 首页顶部渐变（夜间）：暗绿白 → 暗灰，保留原版「浅绿白」的色相记忆点。 */
    const val DARK_HOME_TOP_TOP: Int = 0xFF16211A.toInt()
    const val DARK_HOME_TOP_BOTTOM: Int = 0xFF14161A.toInt()

    /** 我的页顶部渐变（夜间）。 */
    const val DARK_MINE_TOP_TOP: Int = 0xFF17211A.toInt()
    const val DARK_MINE_TOP_BOTTOM: Int = 0xFF151A16.toInt()

    // 日间首页/我的页渐变仍按实测常量（与 WAVE2-STATUS §2-8 一致）。
    const val LIGHT_HOME_TOP_TOP: Int = 0xFFEDF6EB.toInt()
    const val LIGHT_HOME_TOP_BOTTOM: Int = 0xFFF4F6F1.toInt()
    const val LIGHT_MINE_TOP_TOP: Int = 0xFFF4F7F4.toInt()
    const val LIGHT_MINE_TOP_BOTTOM: Int = 0xFFEDF7EB.toInt()

    /** 底栏底色（原版实测 `#FAFAFA`，task-26 / ACC-009）。 */
    const val TAB_BAR_LIGHT: Int = 0xFFFAFAFA.toInt()

    /** 我的页状态栏带底色（原版 015 实测 `(540,20)`/`(540,30)` = `#EDF7EB`）。 */
    const val LIGHT_MINE_STATUS: Int = 0xFFEDF7EB.toInt()

    /** 书架页状态栏带底色（原版 053 实测 `(540,20)`/`(540,50)` = `#F4FEF2`）。 */
    const val LIGHT_SHELF_STATUS: Int = 0xFFF4FEF2.toInt()

    /** 搜索结果/空结果态的搜索框底色（原版 019 实测 `#EEEEEE`）。 */
    const val SEARCH_RESULT_PILL_LIGHT: Int = 0xFFEEEEEE.toInt()

    /**
     * 搜索入口页左榜（热搜榜）卡底（task-29 / P11）：原版 017 实测 `#FFF8F5`。
     *
     * 板面为「异形双列瀑布」的两块大色块，页边与列间仍是纯白 `#FFFFFF`。
     */
    const val SEARCH_HOT_RANK_CARD_LIGHT: Int = 0xFFFFF8F5.toInt()

    /** 搜索入口页右榜（漫剧榜）卡底（task-29 / P11）：原版 017 实测 `#F8F6FB`。 */
    const val SEARCH_DRAMA_RANK_CARD_LIGHT: Int = 0xFFF8F6FB.toInt()

    /** 热搜榜角标底（原版 017 实测 `#FEEBE1`，品牌橙 10% 压白底；文字 `#FA6725`）。 */
    const val SEARCH_HOT_TAG_LIGHT: Int = 0xFFFEEBE1.toInt()

    /** 夜间热搜角标底（深色卡上保持橙调可读）。 */
    const val DARK_SEARCH_HOT_TAG: Int = 0xFF3A2A22.toInt()

    /** 书架筛选 chip 选中底（原版 053 实测 `#FEEBDB` = 品牌橙约 15% 叠加在白底上）。 */
    const val SHELF_CHIP_SELECTED_LIGHT: Int = 0xFFFEEBDB.toInt()

    /** 书架页底色（原版实测 `#FFFFFF`，task-26 / ACC-009）。 */
    const val SHELF_PAGE_LIGHT: Int = 0xFFFFFFFF.toInt()

    /** 功能宫格图标底板（日间；task-26 / ACC-009 去掉原来的蓝色块）。 */
    const val NEUTRAL_ICON_BOX_LIGHT: Int = 0xFFF2F4F7.toInt()

    @Volatile
    private var dark: Boolean = false

    /** 当前是否夜间皮肤（进程级；由 `AppThemeController` 同步）。 */
    fun isDark(): Boolean = dark

    /** 由 `AppThemeController` 在安装/切换皮肤时调用。 */
    fun setDark(value: Boolean) {
        dark = value
    }

    // ------------------------------------------------------------------
    // 页面基色（日间 = Tokens 原值，夜间 = 深色板）
    // ------------------------------------------------------------------

    fun pageBackground(): Int = if (dark) DARK_PAGE else Tokens.Colors.BG_PAGE

    fun cardBackground(): Int = if (dark) DARK_CARD else Tokens.Colors.BG_CARD

    fun primaryText(): Int = if (dark) DARK_TEXT_PRIMARY else Tokens.Colors.TEXT_PRIMARY

    fun secondaryText(): Int = if (dark) DARK_TEXT_SECONDARY else Tokens.Colors.TEXT_SECONDARY

    fun tertiaryText(): Int = if (dark) DARK_TEXT_TERTIARY else Tokens.Colors.TEXT_TERTIARY

    fun divider(): Int = if (dark) DARK_DIVIDER else Tokens.Colors.DIVIDER

    fun searchBackground(): Int = if (dark) DARK_SEARCH_BG else Tokens.Colors.SEARCH_BG

    /**
     * 搜索**入口页**页底（task-28 / V-SEARCH-01）：原版 017 实测 `#FFFFFF`。
     *
     * 口径说明（按证据，不按任务描述的简化口径）：原版 017 入口页页边为纯白
     * （`x=30` 列 2395/2400 行 = `#FFFFFF`）；但 019 结果页 / 020 空结果页整页是
     * `#F6F6F6`（页面底 + 白卡）。因此本方法只用于入口/联想态，结果态仍走
     * [pageBackground]（见 `SearchActivity.applyPageBackground`）。
     */
    fun searchPageBackground(): Int = if (dark) DARK_PAGE else Tokens.Colors.SEARCH_BG

    /**
     * 搜索框底色（task-28 / V-SEARCH-02）：原版 017 入口页实测灰胶囊 `#F7F7F7`、
     * bbox x115–911 / y63–163；复刻此前是白底（与页底无区分）。
     */
    fun searchInputBackground(): Int = if (dark) DARK_SEARCH_BG else Tokens.Colors.SEARCH_PILL_BG

    /** 搜索**结果/空结果**态的搜索框底色（原版 019 实测 `#EEEEEE`，比入口页深一档）。 */
    fun searchResultPillBackground(): Int = if (dark) DARK_SEARCH_BG else SEARCH_RESULT_PILL_LIGHT

    /**
     * 搜索入口页左榜（热搜榜）卡底（task-29 / P11）：日间 `#FFF8F5`，夜间深色卡。
     */
    fun searchHotRankCardBackground(): Int = if (dark) DARK_CARD else SEARCH_HOT_RANK_CARD_LIGHT

    /** 搜索入口页右榜（漫剧榜）卡底（task-29 / P11）：日间 `#F8F6FB`，夜间深色卡。 */
    fun searchDramaRankCardBackground(): Int = if (dark) DARK_CARD else SEARCH_DRAMA_RANK_CARD_LIGHT

    /** 热搜榜角标底：日间 `#FEEBE1`（原版 017 实测），夜间深橙底。 */
    fun searchHotTagBackground(): Int = if (dark) DARK_SEARCH_HOT_TAG else SEARCH_HOT_TAG_LIGHT

    /**
     * 书架筛选 chip 选中底色（task-28 / V-SHELF-03）。
     *
     * 原版 053 实测选中 chip 底 `#FEEBDB`、文字 `#FA6725`；未选中 chip 底
     * `#F7F1E9`，未选中文字近黑（故复刻直接用 [pageBackground] 近似浅灰底）。
     * 夜间用深色卡片底保持对比。
     */
    fun shelfChipSelectedBackground(): Int = if (dark) DARK_CARD else SHELF_CHIP_SELECTED_LIGHT

    /**
     * 外壳状态栏带底色（task-28 / V-HOME-01）。
     *
     * 宿主 `MainActivity` 用 `shellContent` 顶部 padding 消费状态栏 inset，因此状态栏
     * 后面露出的是 `shellContent` 的背景色。原版三页实测（010/015/053）：
     * - 首页 `#EDF6EB`（与 `HomeChromeLayout` 顶部渐变起点同值，拼接无断层）；
     * - 我的 `#EDF7EB`；
     * - 书架 `#F4FEF2`；
     * - 其余 Tab（分类）沿用页面底 `#F6F6F6`。
     *
     * 夜间统一深色页底（夜间原版未取样，保持 ACC-005 基线）。
     */
    fun shellTopColor(tabName: String): Int = if (dark) {
        DARK_PAGE
    } else {
        when (tabName) {
            "HOME" -> LIGHT_HOME_TOP_TOP
            "MINE" -> LIGHT_MINE_STATUS
            "SHELF" -> LIGHT_SHELF_STATUS
            else -> Tokens.Colors.BG_PAGE
        }
    }

    fun rankTop(): Int = if (dark) DARK_RANK_TOP else Tokens.Colors.RANK_TOP

    fun rankSidebarBackground(): Int = if (dark) DARK_RANK_SIDEBAR else Tokens.Colors.RANK_SIDEBAR_BG

    /**
     * 底部主 Tab 栏底色（task-26 / ACC-009 收敛 V-HOME-06 / V-SHELF-07）。
     *
     * 原版实测 `#FAFAFA`（与页面底 `#F6F6F6` 区分）；旧实现直接用页面底色导致"无区分"。
     * 夜间仍用深色页面底（保持 ACC-005 的夜间基线）。
     */
    fun tabBarBackground(): Int = if (dark) DARK_PAGE else TAB_BAR_LIGHT

    /**
     * 书架页底色（task-26 / ACC-009 收敛 V-SHELF-01）。
     *
     * 原版实测 `#FFFFFF`（`visual-spec.md` `bg.page.white`）；其余列表页仍用 `#F6F6F6`。
     * 夜间用深色页面底。
     */
    fun shelfPageBackground(): Int = if (dark) DARK_PAGE else SHELF_PAGE_LIGHT

    /** 搜索结果/我的页功能卡等"白卡"图标底板（日间浅灰蓝，夜间用卡片色）。 */
    fun neutralIconBoxBackground(): Int = if (dark) DARK_PAGE else NEUTRAL_ICON_BOX_LIGHT

    fun bannerLogin(): Int = if (dark) DARK_BANNER_LOGIN else Tokens.Colors.BANNER_LOGIN

    /** 首页顶部渐变（[top]=true 为渐变起点）。 */
    fun homeTopColor(top: Boolean): Int = when {
        dark && top -> DARK_HOME_TOP_TOP
        dark -> DARK_HOME_TOP_BOTTOM
        top -> LIGHT_HOME_TOP_TOP
        else -> LIGHT_HOME_TOP_BOTTOM
    }

    /** 我的页顶部渐变（[top]=true 为渐变起点）。 */
    fun mineTopColor(top: Boolean): Int = when {
        dark && top -> DARK_MINE_TOP_TOP
        dark -> DARK_MINE_TOP_BOTTOM
        top -> LIGHT_MINE_TOP_TOP
        else -> LIGHT_MINE_TOP_BOTTOM
    }

    /** 夜间皮肤下，非阅读器页面统一使用的状态栏图标明暗（true=浅色图标）。 */
    fun lightStatusBarIcons(): Boolean = dark
}
