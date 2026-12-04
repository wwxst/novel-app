package com.example.novelreplica.core.util.progress

import com.example.novelreplica.core.util.pagination.PageSlice
import java.security.MessageDigest

/**
 * 进度锚点（跨排版可用的内容坐标）。
 *
 * 层级来自 `data-schema.md §3.2`：chapter_id → paragraph_index → char_offset_in_paragraph，
 * `charOffsetInChapter` 为章节内容版本变化时的兜底锚点；`pageIndex` 只在
 * `layoutFingerprint` 相同时可用于"直接跳页"。
 */
data class ProgressAnchor(
    val chapterId: String,
    /** 段（块）下标，0 基。 */
    val paragraphIndex: Int,
    /** 段内字符偏移（主锚点，块内下标）。 */
    val charOffsetInParagraph: Int,
    /** 段内行偏移（仅兜底；重排后行号含义已变）。 */
    val lineInParagraphOffset: Int = 0,
    /** 章内字符偏移（跨段落兜底锚点）。 */
    val charOffsetInChapter: Int = 0,
    /** 页号（0 基）；仅当 [layoutFingerprint] 与当前排版一致时有意义。 */
    val pageIndex: Int = 0,
    /** 排版参数指纹（见 [LayoutFingerprint]）。 */
    val layoutFingerprint: String = ""
)

/** 位置恢复的回退原因，便于 debug 日志与单测断言（对齐全书末页/内容越界等边界）。 */
enum class AnchorFallback {
    /** 指纹一致且页号命中，走快路径。 */
    NONE,

    /** 指纹不一致（字号/行距/边距/视口变化），按锚点重算页号。 */
    FINGERPRINT_MISMATCH,

    /** 指纹一致但页号已漂移（数据更新），仍以锚点重算结果为准。 */
    PAGE_DRIFT,

    /** paragraph_index 越界（章节内容版本变化），回退 char_offset_in_chapter。 */
    PARAGRAPH_OUT_OF_RANGE,

    /** 兜底偏移也无法定位，回到章首（与原版"无缓存定位失败跳转章首"一致）。 */
    CHAPTER_START,

    /** 分页结果为空（空章/空书）。 */
    EMPTY_LAYOUT
}

/** 位置恢复结果。 */
data class RestoredPosition(
    val pageIndex: Int,
    val lineIndexInPage: Int,
    val usedFastPath: Boolean,
    val fallback: AnchorFallback
)

/**
 * 排版参数指纹：`sha1("fontSizeDp|fontFamilyKey|lineSpacingMode|pageMarginMode|viewportW|viewportH")`。
 *
 * 注意**不包含 themeId**（7 档主题只换颜色、不重排，`reader-engine-design.md §1.3`）。
 * 该字段为复刻新增（`data-schema.md §3.3` 设计选择），用于把"直接跳页"快路径做成可测行为。
 */
object LayoutFingerprint {
    fun compute(
        fontSizeDp: Int,
        fontFamilyKey: String,
        lineSpacingMode: Int,
        pageMarginMode: Int,
        viewportWidthPx: Int,
        viewportHeightPx: Int
    ): String {
        val raw = "$fontSizeDp|$fontFamilyKey|$lineSpacingMode|$pageMarginMode|${viewportWidthPx}|${viewportHeightPx}"
        return sha1Hex(raw)
    }

    private fun sha1Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        val hex = CharArray(digest.size * 2)
        val digits = "0123456789abcdef"
        for (i in digest.indices) {
            val value = digest[i].toInt() and 0xFF
            hex[i * 2] = digits[value ushr 4]
            hex[i * 2 + 1] = digits[value and 0x0F]
        }
        return String(hex)
    }
}

/**
 * 位置恢复器：把 [ProgressAnchor] 解析成新排版下的页号/页内行号。
 *
 * 算法对齐 `reader-engine-design.md §4` 与 `data-schema.md §3.4`：
 * 1. 指纹一致且页号命中 → 快路径；
 * 2. 否则按 `(paragraphIndex, charOffsetInParagraph)` 在当前页集合中定位；
 * 3. 段落越界 → 回退 `charOffsetInChapter`；
 * 4. 仍失败 → 章首（页 0）。
 *
 * @param pages 当前排版下该章的分页结果。
 * @param blockStartOffsets 各块在"章全文"中的起始字符偏移（用于章内字符偏移换算）。
 */
class PositionRestorer(
    private val pages: List<PageSlice>,
    private val blockStartOffsets: IntArray
) {

    /** 按 (段, 段内字符) 定位页号与页内行号；定位失败返回 null。 */
    fun locate(paragraphIndex: Int, charOffsetInParagraph: Int): Pair<Int, Int>? {
        if (paragraphIndex < 0 || paragraphIndex >= blockStartOffsets.size) return null
        var lastLineOfBlock: Pair<Int, Int>? = null
        for (page in pages) {
            for ((lineInPage, line) in page.lines.withIndex()) {
                if (line.blockIndex != paragraphIndex) continue
                lastLineOfBlock = page.pageIndex to lineInPage
                if (charOffsetInParagraph >= line.charStart && charOffsetInParagraph < line.charEnd) {
                    return page.pageIndex to lineInPage
                }
            }
        }
        // 段内偏移落在最后一行行尾（例如等于段长）时，取该段最后一行
        return lastLineOfBlock
    }

    /** 用章内字符偏移兜底定位；失败返回 null。 */
    fun locateByChapterCharOffset(charOffsetInChapter: Int): Pair<Int, Int>? {
        if (charOffsetInChapter < 0) return null
        var lastLine: Pair<Int, Int>? = null
        var totalEnd = 0
        for (page in pages) {
            for ((lineInPage, line) in page.lines.withIndex()) {
                val blockStart = blockStartOffsets.getOrElse(line.blockIndex) { 0 }
                val globalStart = blockStart + line.charStart
                val globalEnd = blockStart + line.charEnd
                lastLine = page.pageIndex to lineInPage
                totalEnd = globalEnd
                if (charOffsetInChapter in globalStart until globalEnd) {
                    return page.pageIndex to lineInPage
                }
            }
        }
        // 章末位置（偏移 == 全文长度）取最后一行；越界（内容版本变化）返回 null → 回退章首
        return if (lastLine != null && charOffsetInChapter == totalEnd) lastLine else null
    }

    /**
     * 恢复位置。`newFingerprint` 为当前排版参数指纹。
     */
    fun restore(anchor: ProgressAnchor, newFingerprint: String): RestoredPosition {
        if (pages.isEmpty()) {
            return RestoredPosition(0, 0, usedFastPath = false, fallback = AnchorFallback.EMPTY_LAYOUT)
        }
        val paragraphValid = anchor.paragraphIndex in blockStartOffsets.indices
        val located = if (paragraphValid) locate(anchor.paragraphIndex, anchor.charOffsetInParagraph) else null
        if (located != null) {
            val (pageIndex, lineIndex) = located
            val sameFingerprint = anchor.layoutFingerprint == newFingerprint
            if (sameFingerprint && pageIndex == anchor.pageIndex) {
                return RestoredPosition(pageIndex, lineIndex, usedFastPath = true, fallback = AnchorFallback.NONE)
            }
            return RestoredPosition(
                pageIndex = pageIndex,
                lineIndexInPage = lineIndex,
                usedFastPath = false,
                fallback = if (sameFingerprint) AnchorFallback.PAGE_DRIFT else AnchorFallback.FINGERPRINT_MISMATCH
            )
        }
        // 段落越界/定位失败 → 章内字符偏移兜底
        locateByChapterCharOffset(anchor.charOffsetInChapter)?.let { (pageIndex, lineIndex) ->
            return RestoredPosition(
                pageIndex = pageIndex,
                lineIndexInPage = lineIndex,
                usedFastPath = false,
                fallback = if (paragraphValid) AnchorFallback.CHAPTER_START else AnchorFallback.PARAGRAPH_OUT_OF_RANGE
            )
        }
        return RestoredPosition(0, 0, usedFastPath = false, fallback = AnchorFallback.CHAPTER_START)
    }

    /** 由页号反推锚点（翻页写进度时使用；取页首行）。 */
    fun anchorOf(pageIndex: Int, chapterId: String, chapterIndex: Int, fingerprint: String): ProgressAnchor? {
        val page = pages.getOrNull(pageIndex) ?: return null
        val firstLine = page.lines.firstOrNull()
        if (firstLine == null) {
            val blockStart = blockStartOffsets.getOrElse(page.topBlockIndex) { 0 }
            return ProgressAnchor(
                chapterId = chapterId,
                paragraphIndex = page.topBlockIndex,
                charOffsetInParagraph = page.topCharOffsetInBlock,
                charOffsetInChapter = blockStart + page.topCharOffsetInBlock,
                pageIndex = pageIndex,
                layoutFingerprint = fingerprint
            )
        }
        val blockStart = blockStartOffsets.getOrElse(firstLine.blockIndex) { 0 }
        return ProgressAnchor(
            chapterId = chapterId,
            paragraphIndex = firstLine.blockIndex,
            charOffsetInParagraph = firstLine.charStart,
            lineInParagraphOffset = firstLine.lineIndexInBlock,
            charOffsetInChapter = blockStart + firstLine.charStart,
            pageIndex = pageIndex,
            layoutFingerprint = fingerprint
        )
    }
}
