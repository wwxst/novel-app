package com.example.novelreplica.core.util.chapter

/**
 * 章节纯文本切分（"章节切分"最基础的一层）：
 * 原文 → 段落列表（去掉空行、行首缩进、CRLF 归一化）。
 *
 * 与 `data-schema.md §6.3` 的正文块模型对接：Mock 数据里 blocks 已是结构化的，
 * 这里提供给"纯文本章节/本地文本"入口使用，保证切分规则只有一处实现。
 */
object ChapterSplitter {

    /** 把原始文本切成段落列表；不做中文断句，只做块边界切分。 */
    fun splitIntoParagraphs(raw: String): List<String> {
        if (raw.isEmpty()) return emptyList()
        return raw.replace("\r\n", "\n")
            .replace('\r', '\n')
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    /** 段落列表还原为连续文本（段落间以换行分隔）。 */
    fun joinParagraphs(paragraphs: List<String>): String =
        paragraphs.joinToString(separator = "\n")

    /** 字数统计（按 `Char` 计；与目录 `word_count` 口径一致：不含空白）。 */
    fun charCount(paragraphs: List<String>): Int =
        paragraphs.sumOf { paragraph -> paragraph.count { !it.isWhitespace() } }
}
