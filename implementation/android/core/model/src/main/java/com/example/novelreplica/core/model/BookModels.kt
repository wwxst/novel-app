package com.example.novelreplica.core.model

/**
 * 书籍列表投影（首页爆款卡 / 榜单行 / 搜索结果共用）。
 *
 * 字段与 `architecture/data-schema.md §2.1`（表 `books`）及 §6.3（`books/index.json`）一致。
 * KDoc 中的 `原名` 指原版数据库列/JSON 字段，便于与研究文档对照。
 */
data class BookSummary(
    /** 原名 `book_id`。原版为 19 位雪花 ID 字符串，超出 Int 范围，故用 String。 */
    val bookId: String,
    /** 原名 `name`。 */
    val name: String,
    /** 原名 `author`。 */
    val author: String,
    /** 原名 `abstraction`（简介）。 */
    val abstraction: String,
    /** 原名 `category`（单分类名）。 */
    val category: String,
    /** 原名 `tags`，逗号分隔字符串在模型层已拆为列表。 */
    val tags: List<String> = emptyList(),
    /** 原名 `serial_count`（总章数）。 */
    val serialCount: Int,
    /** 原名 `is_finish`：0=连载，1=完结。 */
    val isFinish: Int,
    /** 原名 `word_number`（字数）。 */
    val wordNumber: Long,
    /** 原名 `score`：原版为字符串（如 "9.9"），保持字符串避免精度争议。 */
    val score: String,
    /** 原名 `read_count`。 */
    val readCount: Long,
    /** 原名 `cover_url`：复刻只存本地 mock 路径（`mock://covers/...`）。 */
    val coverUrl: String,
    /** 原名 `color_dominate`：封面主色，Wave 0 用纯色块占位封面。 */
    val colorDominate: String,
    /** 原名 `last_chapter_title`。 */
    val lastChapterTitle: String,
    /** 原名 `last_chapter_update_time`（毫秒；原版混用秒/毫秒，复刻统一毫秒）。 */
    val lastChapterUpdateTime: Long
) {
    /** `is_finish == 1` 的语义封装，避免 UI 层散落魔法数字。 */
    val isFinished: Boolean get() = isFinish == 1
}

/** 分类 schema 项，对应 `data-schema.md §6.3` 的 `category_schema[]`。 */
data class CategorySchema(
    /** 原名 `category_id`。 */
    val categoryId: Int,
    /** 原名 `name`。 */
    val name: String,
    /** 原名 `schema`（复刻自建路由串）。 */
    val schema: String
)

/** 目录摘要，对应 `books/<id>.json` 的 `catalog_summary`。 */
data class CatalogSummary(
    /** 原名 `total_chapters`。 */
    val totalChapters: Int,
    /** 原名 `is_finish`：0/1。 */
    val isFinish: Int
)

/** 书籍详情：`t_book` 全字段子集 + 分类 schema + 目录摘要。 */
data class BookDetail(
    val book: BookSummary,
    val categorySchema: List<CategorySchema> = emptyList(),
    val catalogSummary: CatalogSummary
)

/** 目录中的单章元信息，对应 `t_book_content_detail` 的精简投影。 */
data class ChapterMeta(
    /** 原名 `chapter_id`。 */
    val chapterId: String,
    /** 原名 `chapter_index`：0 基，唯一于 (book_id, chapter_index)。 */
    val chapterIndex: Int,
    /** 原名 `title`。 */
    val title: String,
    /** 原名 `word_count`。 */
    val wordCount: Int,
    /** 原名 `update_time`（毫秒）。 */
    val updateTime: Long
)

/** 章节目录（`chapters/<bookId>/index.json`）。 */
data class Catalog(
    /** 原名 `book_id`。 */
    val bookId: String,
    /** 原名 `total_chapters`。 */
    val totalChapters: Int,
    val chapters: List<ChapterMeta>
) {
    val isEmpty: Boolean get() = chapters.isEmpty()
}

/**
 * 章节正文（复刻内部模型，非原版序列化格式）。
 * 正文只放文件缓存 / MockApi，不进 Room（`data-schema.md §2.3`）。
 */
data class ChapterContent(
    /** 原名 `chapter_id`。 */
    val chapterId: String,
    /** 原名 `book_id`。 */
    val bookId: String,
    /** 原名 `chapter_index`。 */
    val chapterIndex: Int,
    val title: String,
    /** 复刻块模型；对应排版引擎 S2 的 blocks 输入（reader-engine-design.md §2.3）。 */
    val blocks: List<ContentBlock>
) {
    /** 纯文本字数（不含块类型），用于对齐 `word_count` / 进度百分比。 */
    val charCount: Int get() = blocks.sumOf { it.textLength }
}

/** 正文块。原版 HTML/CSS 块模型在复刻中收敛为 4 种（T03 验收：Block=Title|Paragraph|Quote|Image）。 */
sealed interface ContentBlock {
    /** 块内纯文本长度（Image 无文本，返回 0）。 */
    val textLength: Int

    /** 章标题块（CSS `.chapterTitle`）。 */
    data class Title(val text: String) : ContentBlock {
        override val textLength: Int get() = text.length
    }

    /** 普通段落块（CSS `.body` / `p`）。 */
    data class Paragraph(val text: String) : ContentBlock {
        override val textLength: Int get() = text.length
    }

    /** 引言/诗词块（CSS `.quoteDefaultAlignLeft`）。 */
    data class Quote(val text: String) : ContentBlock {
        override val textLength: Int get() = text.length
    }

    /** 图片块：`break-before/after: always`，独占一页（reader-engine-design.md §2.3 规则 4）。 */
    data class Image(val src: String, val alt: String = "") : ContentBlock {
        override val textLength: Int get() = 0
    }
}
