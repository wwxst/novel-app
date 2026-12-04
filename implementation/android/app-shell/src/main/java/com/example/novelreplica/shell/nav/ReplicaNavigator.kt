package com.example.novelreplica.shell.nav

import android.app.Activity

/**
 * 应用内路由契约（`ARCHITECTURE.md §6.1`）。
 *
 * 由 `:app-shell` 实现（[RootNavigator]），feature 模块只声明调用；
 * 不引入 Navigation Component（理由见 `ARCHITECTURE.md §3.2`）。
 */
interface ReplicaNavigator {
    /** 切到书城 Tab（[channel] 为书城首页内的频道）。 */
    fun openHome(channel: HomeChannel = HomeChannel.RECOMMEND)

    /** 打开搜索页；feature 未装配时静默降级（见 [RootNavigator]）。 */
    fun openSearch(keyword: String? = null, from: String = "home")

    /** 打开完整榜单页（T08 的 `RankFullActivity`）。 */
    fun openRankFull(tabId: String)

    /** 打开书籍详情页（`BookDetailActivity`）。 */
    fun openDetail(bookId: String, from: String = "home")

    /** 打开阅读器：`showCover=true` 先出书封页（`MODE_COVER`），false 直入正文。 */
    fun openReader(params: ReaderLaunchParams)

    fun openShelf()

    fun openMine()

    fun openSettings()
}

/** 书城首页频道（C 组实测 8 个文案，复刻只实现推荐/小说两个频道）。 */
enum class HomeChannel {
    RECOMMEND,
    NOVEL
}

/**
 * 阅读器启动参数（ARCHITECTURE §6.1 的 `ReaderLaunchParams`）。
 *
 * 原版是 `ReaderBundleBuilder` 的 40+ 链式可选参数 `[A:callchains.md §1.0]`，
 * 复刻只保留与阅读位置/来源相关的 11 项。
 */
data class ReaderLaunchParams(
    /** 必填：书籍 id。 */
    val bookId: String,
    val bookName: String = "",
    val bookCover: String = "",
    /** 指定章节（null = 按进度恢复）。 */
    val chapterId: String? = null,
    /** 指定章节下标（0 基）。 */
    val chapterIndex: Int = 0,
    /** 指定页号（0 基；仅同 layoutFingerprint 下有效）。 */
    val pageIndex: Int = 0,
    /** 来源入口（"home"/"shelf"/"search"/"history"…）。 */
    val from: String = "home",
    /** 埋点/来源页标识（原版 source 字段）。 */
    val source: String = "home",
    /** true = 先出书封页（详情页/首页进入）；false = 直入正文（阅读历史/继续阅读）。 */
    val showCover: Boolean = true,
    /** 是否进入书末页态（保留原版语义，首版不实现书末页）。 */
    val enterBookend: Boolean = false,
    /** 目标段落下标（-1 = 不指定）。 */
    val targetParagraph: Int = -1,
    /**
     * true = 进入后立即尝试开启听书（详情页「听书」胶囊 / 听书悬浮球入口用）。
     *
     * task-23 新增：详情页右上「听书」入口（VS-P2-05）需要一个真实的跨页行为，
     * 而不是无响应假按钮；阅读器侧读到该标记后走本地 TTS（无引擎时给明确降级提示）。
     */
    val autoTts: Boolean = false
)

/** 底部主 Tab（4 项；`分类` 可配置移除变 3 tab，见 [ShellTabs]）。 */
enum class ShellTab(val index: Int) {
    /** 书城。 */
    HOME(0),

    /** 分类。 */
    CATEGORY(1),

    /** 书架。 */
    SHELF(2),

    /** 我的。 */
    MINE(3);

    companion object {
        /** 越界/未知回退到书城（坏数据不崩溃）。 */
        fun fromIndex(index: Int): ShellTab = entries.getOrElse(index) { HOME }
    }
}

/**
 * 底部 Tab 配置（T07 验收 2：**tab 数量可配**，去掉"分类"即变 3 tab）。
 *
 * 采用原版设备实测到的合法配置「书城/分类/书架/我的」`[Env:§4]`。
 */
object ShellTabs {
    fun all(includeCategory: Boolean = true): List<ShellTab> =
        if (includeCategory) listOf(ShellTab.HOME, ShellTab.CATEGORY, ShellTab.SHELF, ShellTab.MINE)
        else listOf(ShellTab.HOME, ShellTab.SHELF, ShellTab.MINE)
}

/**
 * Intent 透传 key（`RootNavigator` 与 feature Activity 共用的冻结字符串）。
 *
 * 键名与 `:feature:reader` 现行实现对齐（其 `ReaderActivity.EXTRA_BOOK_ID = "book_id"`、
 * `EXTRA_CHAPTER_ID = "chapter_id"`、`EXTRA_MOCK_SCENARIO = "mock_scenario"`）；
 * 其余 key 为复刻自定义，feature 组按需读取。改 key 视为接口破坏，需同步 WAVE1-STATUS.md。
 */
object ReplicaExtras {
    const val TAB: String = "shell_extra_tab"
    const val HOME_CHANNEL: String = "shell_extra_home_channel"
    const val BOOK_ID: String = "book_id"
    const val BOOK_NAME: String = "book_name"
    const val BOOK_COVER: String = "book_cover"
    const val CHAPTER_ID: String = "chapter_id"
    const val CHAPTER_INDEX: String = "chapter_index"
    const val PAGE_INDEX: String = "page_index"
    const val FROM: String = "from"
    const val SOURCE: String = "source"
    const val SHOW_COVER: String = "show_cover"
    const val ENTER_BOOKEND: String = "enter_bookend"
    const val TARGET_PARAGRAPH: String = "target_paragraph"
    const val KEYWORD: String = "keyword"
    const val RANK_TAB_ID: String = "rank_tab_id"
    const val MOCK_SCENARIO: String = "mock_scenario"

    /** task-23：进入阅读器后立即尝试听书（详情页「听书」胶囊）。 */
    const val AUTO_TTS: String = "auto_tts"
}

/**
 * feature Activity 的冻结类名（`RootNavigator` 反射查找；未装配时降级不崩溃）。
 *
 * 并行开发期一个页面可能有多个候选 FQN（如 reader 的实现放在 `.ui` 子包，
 * 见 `:feature:reader` 的 AndroidManifest）；[RootNavigator] 按候选顺序尝试。
 */
object ActivityNames {
    const val MAIN: String = "com.example.novelreplica.shell.MainActivity"

    const val SEARCH: String = "com.example.novelreplica.feature.search.SearchActivity"
    const val SEARCH_UI: String = "com.example.novelreplica.feature.search.ui.SearchActivity"

    const val RANK_FULL: String = "com.example.novelreplica.feature.home.RankFullActivity"
    const val RANK_FULL_UI: String = "com.example.novelreplica.feature.home.ui.RankFullActivity"

    const val DETAIL: String = "com.example.novelreplica.feature.detail.BookDetailActivity"
    const val DETAIL_UI: String = "com.example.novelreplica.feature.detail.ui.BookDetailActivity"

    /** 阅读器实际实现位于 `feature.reader.ui`（manifest 已声明 `.ui.ReaderActivity`）。 */
    const val READER: String = "com.example.novelreplica.feature.reader.ui.ReaderActivity"

    /** 任务书给出的包名，保留候选以防实现位置调整。 */
    const val READER_LEGACY: String = "com.example.novelreplica.feature.reader.ReaderActivity"

    const val SETTINGS: String = "com.example.novelreplica.feature.mine.SettingsActivity"
    const val SETTINGS_UI: String = "com.example.novelreplica.feature.mine.ui.SettingsActivity"

    /** 找 feature 模块的 Activity 类；找不到时返回 null。 */
    fun resolve(className: String): Class<out Activity>? = runCatching {
        @Suppress("UNCHECKED_CAST")
        Class.forName(className) as? Class<out Activity>
    }.getOrNull()

    /** 按候选顺序返回第一个可用的类。 */
    fun resolveFirst(classNames: List<String>): Class<out Activity>? =
        classNames.firstNotNullOfOrNull { resolve(it) }
}
