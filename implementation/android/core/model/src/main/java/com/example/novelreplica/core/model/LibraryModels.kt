package com.example.novelreplica.core.model

/** 书架项，对应 `data-schema.md §2.4`（原版 `t_bookshelf`）。 */
data class BookshelfItem(
    /** 原名 `book_id`。 */
    val bookId: String,
    /** 原名 `add_type`。 */
    val addType: Int = 0,
    /** 原名 `add_bookshelf_time_sec`（原版秒；复刻统一毫秒字段见 `lastReadTime`）。 */
    val addBookshelfTimeSec: Long = 0L,
    /** 原名 `is_pinned`。 */
    val isPinned: Int = 0,
    /** 原名 `pinned_time`。 */
    val pinnedTime: Long = 0L,
    /** 原名 `is_asterisked`。 */
    val isAsterisked: Int = 0,
    /** 原名 `is_chased_updates`。 */
    val isChasedUpdates: Int = 0,
    /** 原名 `booklist_id`；复刻不做分组 UI，默认 "0"。 */
    val booklistId: String = "0",
    /** 复刻新增：拖拽排序（设计选择，data-schema.md §2.4）。 */
    val sortIndex: Int = 0,
    /** 原名 `last_read_time`（书架"最近阅读"排序）。 */
    val lastReadTime: Long = 0L,
    /** 书架展示所需书籍投影（复刻新增，来自 join）。 */
    val book: BookSummary? = null
)

/** 阅读历史，对应 `data-schema.md §2.5`（原版 `t_book_record`）。冗余字段必留。 */
data class ReadingHistory(
    /** 原名 `book_id`。 */
    val bookId: String,
    /** 原名 `book_name`。 */
    val bookName: String,
    /** 原名 `author_name`。 */
    val authorName: String,
    /** 原名 `cover_url`。 */
    val coverUrl: String,
    /** 原名 `book_type`：0=小说（原版 0/2，复刻只有 0）。 */
    val bookType: Int = 0,
    /** 原名 `resource`（来源入口，原版实测 "排行榜"）。 */
    val resource: String = "",
    /** 原名 `page_info_json`（来源页面 JSON 字符串）。 */
    val pageInfoJson: String = "",
    /** 原名 `read_time`（毫秒）。 */
    val readTime: Long = 0L,
    /** 原名 `is_delete`（软删除）。 */
    val isDelete: Int = 0
)

/** 搜索历史，对应 `data-schema.md §2.8`（原版 `t_search_record`）。 */
data class SearchHistory(
    /** 原名 `search_record`（PK）。 */
    val keyword: String,
    /** 原名 `update_time`（毫秒，倒序）。 */
    val updateTime: Long,
    /** 复刻新增：去重合并计数。 */
    val hitCount: Int = 1
)

/**
 * 阅读进度锚点行，对应 `data-schema.md §2.6`（原版 `t_recent_book_read_progress`）。
 *
 * 本项目最关键的数据结构：`page_index` 只是排版参数的函数，跨排版必须靠
 * `(paragraphIndex, charOffsetInParagraph)` 与兜底的 `charOffsetInChapter` 重新定位
 * （data-schema.md §3.2）。
 */
data class ReadingProgress(
    /** 原名 `book_id`（PK）。 */
    val bookId: String,
    /** 原名 `chapter_id`。 */
    val chapterId: String,
    /** 原名 `chapter_index`。 */
    val chapterIndex: Int,
    /** 原名 `page_index`：0 基，仅同一 `layoutFingerprint` 下有效。 */
    val pageIndex: Int,
    /** 原名 `paragraph_id`（0 基段落下标）。 */
    val paragraphIndex: Int,
    /** 原名 `line_in_paragraph_offset`。 */
    val lineInParagraphOffset: Int = 0,
    /** 原名 `start_element_offset` 的等价物（段内字符偏移，主锚点）。 */
    val charOffsetInParagraph: Int = 0,
    /** 复刻新增：章内字符偏移（跨段落兜底锚点）。 */
    val charOffsetInChapter: Int = 0,
    /** 原名 `container_index`（保留原版三字段，复刻写入与 paragraph/char 相同值）。 */
    val containerIndex: Int = 0,
    /** 原名 `element_index`。 */
    val elementIndex: Int = 0,
    /** 原名 `element_offset`。 */
    val elementOffset: Int = 0,
    /** 原名 `book_page_progress`（本章内百分比）。 */
    val bookPageProgress: Float = 0f,
    /** 原名 `chapter_show_read_progress_rate`。 */
    val chapterProgressRate: Float = 0f,
    /** 原名 `total_chapter_progress_rate`（全书百分比）。 */
    val totalChapterProgressRate: Float = 0f,
    /** 复刻新增：排版参数指纹（§3.3）。 */
    val layoutFingerprint: String = "",
    /** 原名 `book_type`：原版字符串枚举 "READ"。 */
    val bookType: String = "READ",
    /** 原名 `genre_type`：原版字符串枚举 "NOVEL"。 */
    val genreType: String = "NOVEL",
    /** 原名 `update_state`：0=原始消费，1=已加工。 */
    val updateState: Int = 1,
    /** 原名 `ms_timestamp`（阅读时刻）。 */
    val msTimestamp: Long = 0L,
    /** 原名 `create_timestamp_ms`（落库时刻）。 */
    val createTimestampMs: Long = 0L
)

/** 逐章断点，对应 `data-schema.md §2.7`（原版 `t_chapter_read_progress`）。 */
data class ChapterProgress(
    /** 原名 `book_id`（PK 组成 1）。 */
    val bookId: String,
    /** 原名 `chapter_id`（PK 组成 2）。 */
    val chapterId: String,
    /** 章内已读百分比（目录"读到 X%"）。 */
    val chapterProgressRate: Float = 0f,
    /** 复刻新增：章是否读完。 */
    val isFinished: Int = 0,
    /** 复刻新增：更新时间（毫秒）。 */
    val updatedAt: Long = 0L
)

/** 榜单 tab，对应 `data-schema.md §6.3` 的 `ranks/tabs.json`。 */
data class RankTab(
    /** 原名 `tab_id`。 */
    val tabId: String,
    /** 原名 `name`。 */
    val name: String
)

/** 榜单行，对应 `data-schema.md §6.3` 的 `ranks/<tabId>.json` items。 */
data class RankItem(
    /** 原名 `rank`（1 基序号）。 */
    val rank: Int,
    /** 原名 `book_id`。 */
    val bookId: String,
    /** 原名 `heat`（如 "9288万热度"）。 */
    val heat: String = "",
    /** 原名 `review_tag`（如 "11人二刷"）。 */
    val reviewTag: String = "",
    /** 原名 `score`。 */
    val score: String = "",
    /** 原名 `history_tag`（如 "·历史上榜"）。 */
    val historyTag: String = "",
    /** 榜单行展示所需书籍投影（复刻新增，来自 join；mock 内联）。 */
    val book: BookSummary? = null
)

/** 榜单横向分页的一页（原版 4+4 每页、可横向分页）。 */
data class RankPage(
    /** 原名 `page`（0 基）。 */
    val page: Int,
    val items: List<RankItem>
)

/** 单个榜单的完整数据。 */
data class RankList(
    /** 原名 `tab_id`。 */
    val tabId: String,
    /** 原名 `page_size`。 */
    val pageSize: Int,
    val pages: List<RankPage>
)

/** 搜索结果（对应 `MockApi.search`）。 */
data class SearchResult(
    /** 搜索关键词。 */
    val keyword: String,
    val books: List<BookSummary>
) {
    val isEmpty: Boolean get() = books.isEmpty()
}
