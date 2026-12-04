package com.example.novelreplica.feature.search

import com.example.novelreplica.core.data.api.SearchRepository
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.SearchHistory
import com.example.novelreplica.core.model.SearchResult

/**
 * 搜索页 UI 状态机（纯 Kotlin，无 Android 依赖，可直接单测）。
 *
 * 状态与 `pages/06-search.md` / `pages/11-states.md` 对应：
 * - [Entry]     入口页（017 无历史 / 033 有历史）：搜索框自动选中热词 + 搜索发现 + 搜索历史
 * - [Suggest]   输入态（018）：联想建议，匹配片段品牌橙高亮
 * - [Loading]   加载中（原版未采到，复刻补的最小态）
 * - [Results]   结果页（019）
 * - [Empty]     空结果（020）：没有找到相关书籍 + 品牌橙 CTA
 * - [Error]     错误态（原版未采到，复刻补的「网络出错，请点击重试」）
 */
sealed interface SearchUiState {

    data class Entry(
        val hotWords: List<String> = emptyList(),
        val history: List<SearchHistory> = emptyList()
    ) : SearchUiState

    data class Suggest(
        val query: String,
        val suggestions: List<SearchSuggestion>
    ) : SearchUiState

    data object Loading : SearchUiState

    data class Results(
        val keyword: String,
        val books: List<BookSummary>
    ) : SearchUiState

    data class Empty(val keyword: String) : SearchUiState

    data class Error(
        val keyword: String,
        val message: String = NETWORK_ERROR_MESSAGE
    ) : SearchUiState

    companion object {
        /** 错误态文案：对齐 `MockApi` / 阅读器错误文案（`ApiError.Network` 默认值）。 */
        const val NETWORK_ERROR_MESSAGE: String = "网络出错，请点击重试"

        /** `:core:data` 未装配时的降级文案（预览/异常启动，不崩溃）。 */
        const val DATA_NOT_READY_MESSAGE: String = "数据未就绪，请返回重试"
    }
}

/** 搜索页纯函数：搜索接口结果 → UI 状态（空结果与有结果的分流，可单测）。 */
object SearchStateFactory {

    fun fromResult(result: SearchResult): SearchUiState =
        if (result.books.isEmpty()) {
            SearchUiState.Empty(result.keyword)
        } else {
            SearchUiState.Results(result.keyword, result.books)
        }

    fun fromResult(keyword: String, books: List<BookSummary>): SearchUiState =
        fromResult(SearchResult(keyword = keyword, books = books))
}

/**
 * 搜索历史策略（UI 侧乐观更新 + 上限/去重规则）。
 *
 * 数据落库由 `:core:data` 的 [SearchRepository] 负责（Room `search_history`，
 * 去重 + `hit_count` 累加 + `MAX_HISTORY=20` 裁剪），本策略只做「当前页面无需等库返回」
 * 的本地合并视图，规则与 `DefaultSearchRepository.recordKeyword` 保持一致：
 * - 去重：同关键词只保留一行，命中次数 +1，并移到最前；
 * - 上限：[MAX_HISTORY] = 20（单点配置引用 `SearchRepository.MAX_HISTORY`）；
 * - 空白关键词不记录（trim 后为空直接忽略）。
 */
object SearchHistoryPolicy {

    const val MAX_HISTORY: Int = SearchRepository.MAX_HISTORY

    fun merge(
        existing: List<SearchHistory>,
        keyword: String,
        now: Long,
        limit: Int = MAX_HISTORY
    ): List<SearchHistory> {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return existing
        val previous = existing.firstOrNull { it.keyword == trimmed }
        val updated = SearchHistory(
            keyword = trimmed,
            updateTime = now,
            hitCount = (previous?.hitCount ?: 0) + 1
        )
        val rest = existing.filterNot { it.keyword == trimmed }
        return (listOf(updated) + rest).take(limit.coerceAtLeast(0))
    }

    fun remove(existing: List<SearchHistory>, keyword: String): List<SearchHistory> {
        val trimmed = keyword.trim()
        return existing.filterNot { it.keyword == trimmed }
    }

    fun clear(): List<SearchHistory> = emptyList()
}

/** 联想来源（018：历史词在前，热词/搜索发现在后；首行快捷结果位首版不做）。 */
enum class SearchSuggestionSource {
    HISTORY,
    HOT_WORD
}

data class SearchSuggestion(
    val text: String,
    val source: SearchSuggestionSource
)

/**
 * 联想策略（纯函数）。
 *
 * `pages/06-search.md §2` 只给「匹配片段品牌橙高亮 + 纯文字建议」的视觉结论，
 * 未给排序规则；复刻按「搜索历史 → 热词」的本地匹配（mock 无 suggest 接口，
 * `SearchRepository` 无联想方法），不臆造服务端联想。
 */
object SearchSuggestionPolicy {

    const val MAX_SUGGESTIONS: Int = 8

    fun build(
        query: String,
        hotWords: List<String>,
        history: List<SearchHistory>,
        limit: Int = MAX_SUGGESTIONS
    ): List<SearchSuggestion> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val result = LinkedHashMap<String, SearchSuggestion>()
        history.forEach { entry ->
            if (entry.keyword.contains(trimmed, ignoreCase = true)) {
                result.putIfAbsent(
                    entry.keyword,
                    SearchSuggestion(entry.keyword, SearchSuggestionSource.HISTORY)
                )
            }
        }
        hotWords.forEach { word ->
            if (word.contains(trimmed, ignoreCase = true)) {
                result.putIfAbsent(
                    word,
                    SearchSuggestion(word, SearchSuggestionSource.HOT_WORD)
                )
            }
        }
        return result.values.take(limit.coerceAtLeast(0))
    }
}

/** 高亮切分后的文本片段（渲染层据此把 [matched] 片段染成品牌橙）。 */
data class TextSpan(val text: String, val matched: Boolean)

/** 关键词高亮切分（纯函数）：大小写不敏感、匹配全部出现位置。 */
object SearchMatch {

    fun split(text: String, query: String): List<TextSpan> {
        val trimmed = query.trim()
        if (trimmed.isEmpty() || text.isEmpty()) return listOf(TextSpan(text, false))
        val spans = mutableListOf<TextSpan>()
        var index = 0
        while (index < text.length) {
            val found = text.indexOf(trimmed, index, ignoreCase = true)
            if (found < 0) {
                spans += TextSpan(text.substring(index), false)
                break
            }
            if (found > index) {
                spans += TextSpan(text.substring(index, found), false)
            }
            spans += TextSpan(text.substring(found, found + trimmed.length), true)
            index = found + trimmed.length
        }
        if (spans.isEmpty()) spans += TextSpan(text, false)
        return spans
    }
}

/**
 * 启动关键词策略（task-26 / ACC-008）。
 *
 * 旧行为：进搜索页时若输入框为空，自动用 `hotWords.first()`（当前 mock 热词首位「山海」）
 * 预填并全选，验收复测被判为「残留预填词」（原版带入的是**首页当前热词**，
 * 见 `research/interaction-records/interaction-matrix.md §7.1`；mock 里恒为首个热词，表现成固定预填）。
 *
 * 本轮按验收要求改为：**只接受调用方显式传入的关键词**（Intent extra），没有则保持空 + hint；
 * 热词只出现在「搜索发现 / 热搜榜」区块里，不再写进输入框。
 */
object SearchInitialKeyword {

    /** 启动时的输入框内容：仅 Intent 显式关键词；空/空白返回空串。 */
    fun resolve(intentKeyword: String?): String = intentKeyword?.trim().orEmpty()
}

/** 搜索页系统返回键的决策结果（纯逻辑，可在 JVM 单测覆盖）。 */
enum class SearchBackAction {
    /** 结果/空/错误/加载/联想态 → 回入口页（并清空输入）。 */
    BACK_TO_ENTRY,

    /** 入口态但输入框有内容 → 只清空输入（不再退出页面）。 */
    CLEAR_INPUT,

    /** 入口态且输入框为空 → 退出搜索页。 */
    EXIT
}

/**
 * 搜索页返回栈决策（task-26 / ACC-new-001）。
 *
 * 复测缺陷：入口态按系统 Back 无响应（结果为 IME 隐式占用了一次 BACK，见
 * `docs/DEVICE-CHANNEL-FALLBACK.md` 记录的 MuMu 无可见键盘、`mInputShown=true` 环境）。
 * 本轮同时做两件事：
 * 1. 入口页不再自动 `requestFocus/showKeyboard`（根因）；2. 返回栈改为三档显式决策，
 * 结果 → 入口 → 清输入 → 退出，任何一档都有确定行为，且可用纯函数断言。
 */
object SearchBackPolicy {

    fun decide(state: SearchUiState, input: String): SearchBackAction = when {
        state !is SearchUiState.Entry -> SearchBackAction.BACK_TO_ENTRY
        input.isNotBlank() -> SearchBackAction.CLEAR_INPUT
        else -> SearchBackAction.EXIT
    }
}

/**
 * 搜索结果分类 Tab（`pages/06-search.md §3` / `interaction-matrix.md §2.4`：原版结果页
 * 有「综合/漫剧/短剧/社区/漫画/听书/书籍」Tab 与筛选）。
 *
 * 复刻的搜索只产出书籍结果；这里用 mock 书籍的 `tags`（本轮给 mock 书补了频道/媒介标签）
 * 做**真实过滤**，避免"Tab 是假的"：非书籍 Tab 无命中时显示明确空态文案而不是空白。
 */
enum class SearchResultTab(
    /** Tab 文案（实测文案）。 */
    val label: String,
    /** 命中规则：书籍 tags/category/name 任一包含关键词；空 = 不过滤（书籍结果）。 */
    val matchTags: List<String>
) {
    ALL("综合", emptyList()),
    COMIC_DRAMA("漫剧", listOf("漫剧", "动画")),
    SHORT_DRAMA("短剧", listOf("短剧", "看剧", "影视")),
    COMMUNITY("社区", listOf("社区", "书评")),
    COMIC("漫画", listOf("漫画")),
    AUDIO("听书", listOf("听书", "有声")),
    BOOKS("书籍", emptyList());

    companion object {
        /** Tab 顺序 = 实测顺序。 */
        val DISPLAY_ORDER: List<SearchResultTab> = values().toList()
    }
}

/** 结果 Tab 过滤（纯函数）。 */
object SearchResultFilter {

    fun filter(books: List<BookSummary>, tab: SearchResultTab): List<BookSummary> {
        if (tab.matchTags.isEmpty()) return books
        return books.filter { book ->
            tab.matchTags.any { keyword ->
                book.tags.any { tag -> tag.contains(keyword, ignoreCase = true) } ||
                    book.category.contains(keyword, ignoreCase = true) ||
                    book.name.contains(keyword, ignoreCase = true)
            }
        }
    }
}

/** 热搜榜条目（`pages/06-search.md`：原版番茄热搜榜含序号/热度值/热聊·神作·霸榜标签）。 */
data class HotSearchItem(
    val rank: Int,
    val word: String,
    val heat: String,
    val tag: String
)

/**
 * 热搜榜 mock（task-26 / ACC-008：入口页信息密度）。
 *
 * 原始热词来自 `SearchRepository.getHotWords()`（同一份 mock，搜索发现 chips 也用）；
 * 热度值与角标是**本项目自算的展示数据**（确定性公式，便于测试与复现），不冒充服务端热榜。
 */
object SearchHotRank {

    /**
     * 入口页左榜首屏条数（task-29 / P11）：原版 017 番茄热搜榜 **13** 条（实测行距 143px，
     * 第 13 条 y 2183 起、「查看更多」y 2321）。旧实现为 10 条（V-SEARCH-03）。
     */
    const val MAX_ITEMS: Int = 13

    private val TAGS = listOf("热聊", "神作", "霸榜", "")

    fun build(words: List<String>, limit: Int = MAX_ITEMS): List<HotSearchItem> =
        words.take(limit.coerceAtLeast(0)).mapIndexed { index, word ->
            HotSearchItem(
                rank = index + 1,
                word = word,
                heat = "${9_800 - index * 173}万热度",
                tag = TAGS[index % TAGS.size]
            )
        }
}

/**
 * 漫剧榜条目（入口页右榜；名称取本项目 mock 书，不接服务端）。
 *
 * 原版 017 右榜条目结构（实测）：序号 + 封面 116×173px(44×66dp, 2:3) + 剧名（16sp 两行）
 * + 类型·集数（12sp 灰）。复刻无漫剧域数据：封面用**确定性渐变色块 + 播放三角自绘**占位，
 * 类型/集数用本项目 mock 书的分类与固定集数生成，不复制原版素材/文案。
 */
data class DramaRankItem(
    val rank: Int,
    val title: String,
    /** 类型·集数（12sp 灰色副信息，如「悬疑·全96集」）。 */
    val meta: String,
    /** 占位封面渐变色（上）。 */
    val coverStart: Int,
    /** 占位封面渐变色（下）。 */
    val coverEnd: Int
)

/**
 * 漫剧榜 mock（task-26 / ACC-008 引入；task-29 / P11 升级为 8 条首屏 + 可展开 12 条）。
 *
 * 原版入口页右榜为「漫剧榜」（8 条）；复刻没有漫剧域（`feature-map.md` 范围裁剪），
 * 这里用**本项目的 12 本 mock 书**做同名剧目占位：点击用剧名真实发起搜索（能搜到同名 mock 书），
 * 封面自绘渐变色块，不复制原版书名/封面/剧照。
 */
object SearchDramaRank {

    /** 首屏可见条数（原版实测 8 条）。 */
    const val VISIBLE_ITEMS: Int = SearchEntryLayout.DRAMA_VISIBLE_COUNT

    /** 全部 mock 剧集（12 条）；「查看更多」展开到全部（12 > 8，footer 不是空动作）。 */
    val ITEMS: List<DramaRankItem> = listOf(
        DramaRankItem(1, "纸上江湖", "武侠·全96集", 0xFF6C5B9E.toInt(), 0xFF2C2547.toInt()),
        DramaRankItem(2, "青崖行记", "玄幻·全134集", 0xFF2E7D6B.toInt(), 0xFF14352E.toInt()),
        DramaRankItem(3, "星尘档案", "科幻·全88集", 0xFF3B5F8C.toInt(), 0xFF1A2738.toInt()),
        DramaRankItem(4, "山海旧闻", "悬疑·全72集", 0xFF8C5A3B.toInt(), 0xFF38241A.toInt()),
        DramaRankItem(5, "春山可望", "古言·全102集", 0xFF6E8352.toInt(), 0xFF2C361F.toInt()),
        DramaRankItem(6, "空白之书", "实验·全64集", 0xFF5A5560.toInt(), 0xFF232027.toInt()),
        DramaRankItem(7, "长夜灯火", "都市·全120集", 0xFF7B4A4A.toInt(), 0xFF33201F.toInt()),
        DramaRankItem(8, "北境列车", "悬疑·全90集", 0xFF46557A.toInt(), 0xFF1C2233.toInt()),
        DramaRankItem(9, "雾中灯塔", "悬疑·全78集", 0xFF496A78.toInt(), 0xFF1B2A30.toInt()),
        DramaRankItem(10, "旧巷回声", "悬疑·全86集", 0xFF7A5A46.toInt(), 0xFF33251D.toInt()),
        DramaRankItem(11, "拾光邮局", "治愈·全60集", 0xFF7A6A4A.toInt(), 0xFF332C1F.toInt()),
        DramaRankItem(12, "深夜食堂手记", "美食·全100集", 0xFF6A4A5E.toInt(), 0xFF2B1E26.toInt())
    )
}

/** 搜索页尺寸/文案常量（单点配置，视觉依据见 KDoc）。 */
object SearchMetrics {

    /** 搜索头高 45.7dp（`pages/06-search.md §1`：搜索头 [0,63][1080,183]）。 */
    const val HEADER_HEIGHT_DP: Int = 46

    /** 搜索框 303.6×37.7dp → 高 38dp 胶囊（同上）。 */
    const val SEARCH_PILL_HEIGHT_DP: Int = 38

    /** 结果列表封面 68dp 方形（`implementation-plan.md T09` 验收 1）。 */
    const val RESULT_COVER_SIZE_DP: Int = 68

    /** 联想行高 49.5dp（`pages/06-search.md §2`）。 */
    const val SUGGEST_ROW_HEIGHT_DP: Int = 50

    /** 搜索发现/搜索历史标题字号（实测只有热搜榜 18sp；此处取 16sp Bold 并登记推断）。 */
    const val SECTION_TITLE_SP: Int = 16

    const val HINT: String = "搜索书名/作者"
    const val SEARCH_ACTION: String = "搜索"
    const val SECTION_DISCOVERY: String = "搜索发现"
    const val SECTION_HISTORY: String = "搜索历史"
    const val CLEAR_HISTORY: String = "清空"
    const val EMPTY_RESULT: String = "没有找到相关书籍"
    const val EMPTY_ACTION: String = "去书城逛逛"
    const val LOADING: String = "搜索中…"
    const val RETRY: String = "重试"
    const val BACK: String = "‹"
    const val NO_HISTORY: String = "暂无搜索历史"

    /** task-26 / ACC-008：入口页双列榜单标题（task-29 / P11 改为双列异形卡；不复制原版品牌名）。 */
    const val SECTION_HOT_SEARCH: String = "热搜榜"
    const val SECTION_DRAMA: String = "漫剧榜"

    /** task-29 / P11：双列榜单底部「查看更多 ›」（原版 017 实测 12sp `#999`，居中）。 */
    const val VIEW_MORE: String = "查看更多 ›"

    /** task-26 / ACC-008：结果页分类 Tab 的筛选入口与空态文案。 */
    const val FILTER: String = "筛选"
    const val TAB_EMPTY: String = "该分类下暂无结果"
    const val HOT_EMPTY_TITLE: String = "24小时最热搜"
}

/** 字数格式化（结果卡元信息行，纯函数）：对齐原版「66.6万字」写法。 */
object WordCountFormatter {

    fun format(wordNumber: Long): String {
        if (wordNumber < 0) return "0字"
        val unitWan = 10_000.0
        return if (wordNumber >= 10_000) {
            val wan = wordNumber / unitWan
            val text = if (wan >= 100) wan.toLong().toString() else String.format(java.util.Locale.ROOT, "%.1f", wan)
            "${text}万字"
        } else {
            "${wordNumber}字"
        }
    }
}
