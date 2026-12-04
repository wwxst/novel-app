package com.example.novelreplica.feature.reader.engine

import com.example.novelreplica.core.model.ContentBlock
import com.example.novelreplica.core.util.pagination.BlockKind
import com.example.novelreplica.core.util.pagination.BreakedLine

/**
 * 一行可绘制文本（排版坐标已算好，`onDraw` 内不再测量/断行）。
 *
 * @property topPx 行盒顶部相对内容盒顶部的 y（px）。
 * @property indentPx 行首缩进（段首行=2em，其余 0）。
 * @property isLastLineOfBlock 是否段末行（末行左对齐，不参与两端对齐）。
 * @property naturalWidthPx 断行时的自然宽度（不含缩进）。
 */
data class RenderLine(
    val text: String,
    val blockIndex: Int,
    val charStart: Int,
    val charEnd: Int,
    val lineIndexInBlock: Int,
    val kind: BlockKind,
    val topPx: Int,
    val indentPx: Int,
    val naturalWidthPx: Float,
    val isLastLineOfBlock: Boolean
)

/**
 * 一页的可绘制数据。
 *
 * @property title 页首章标题文本（仅章首页非 null，由 `ReaderPageView` 单独绘制）。
 * @property imageAlt 图片页的替代文本（图片独占一页时非 null）。
 */
data class RenderPage(
    val pageIndex: Int,
    val topBlockIndex: Int,
    val topCharOffsetInBlock: Int,
    val title: String?,
    val imageAlt: String?,
    val lines: List<RenderLine>,
    val usedHeightPx: Int
) {
    val isEmpty: Boolean get() = lines.isEmpty() && title == null && imageAlt == null
}

/**
 * 装页结果 → 可绘制页（T14 渲染层输入）。
 *
 * 只做"行 y 坐标/缩进/段距"的确定性换算，规则与 `PageComposer` 严格一致：
 * 1. 页首若从章标题块开始 → y 从 `titleBlockHeightPx` 起；
 * 2. 页首第一条段不加段间距（等价 CSS margin collapse）；
 * 3. 跨段时 `y += paragraphGapPx`；标题块后的第一段不再加（标题块高度已含 64px）；
 * 4. 每放一行 `y += linePitchPx`。
 */
object ReaderRenderPlanner {

    fun plan(paged: PaginatedChapter): List<RenderPage> =
        paged.pages.map { page -> planPage(paged, page.pageIndex, page.lines, page.topBlockIndex, page.topCharOffsetInBlock) }

    private fun planPage(
        paged: PaginatedChapter,
        pageIndex: Int,
        lines: List<BreakedLine>,
        topBlockIndex: Int,
        topCharOffsetInBlock: Int
    ): RenderPage {
        val spec = paged.spec
        val chapter = paged.chapter
        val startsWithTitle = paged.titleBlockIndex != null && topBlockIndex == paged.titleBlockIndex
        val title = if (startsWithTitle) paged.titleText else null

        // 图片页：独占一页、无文本行。
        if (lines.isEmpty() && !startsWithTitle) {
            val block = paged.contentBlockAt(topBlockIndex)
            val imageAlt = (block as? ContentBlock.Image)?.alt ?: (block as? ContentBlock.Image)?.src
            return RenderPage(
                pageIndex = pageIndex,
                topBlockIndex = topBlockIndex,
                topCharOffsetInBlock = topCharOffsetInBlock,
                title = null,
                imageAlt = imageAlt,
                lines = emptyList(),
                usedHeightPx = 0
            )
        }

        var y = if (startsWithTitle) spec.titleBlockHeightPx else 0
        var previousBlockIndex = if (startsWithTitle) topBlockIndex else -1
        var lastPlacedWasTitle = startsWithTitle
        val rendered = ArrayList<RenderLine>(lines.size)

        lines.forEachIndexed { lineInPage, line ->
            val isPageStart = lineInPage == 0
            val kind = paged.contentBlockAt(line.blockIndex)?.kindOf() ?: BlockKind.PARAGRAPH
            val gap = if (!isPageStart && !lastPlacedWasTitle && line.blockIndex != previousBlockIndex) {
                spec.paragraphGapPx
            } else {
                0
            }
            y += gap
            val top = y
            y += spec.linePitchPx

            val isFirstLine = line.lineIndexInBlock == 0
            val indent = if (kind == BlockKind.PARAGRAPH && isFirstLine) spec.firstLineIndentPx else 0
            val text = paged.contentBlockAt(line.blockIndex)?.text()?.let { blockText ->
                blockText.substring(
                    line.charStart.coerceIn(0, blockText.length),
                    line.charEnd.coerceIn(0, blockText.length)
                )
            } ?: ""

            rendered += RenderLine(
                text = text,
                blockIndex = line.blockIndex,
                charStart = line.charStart,
                charEnd = line.charEnd,
                lineIndexInBlock = line.lineIndexInBlock,
                kind = kind,
                topPx = top,
                indentPx = indent,
                naturalWidthPx = line.widthPx,
                isLastLineOfBlock = line.lineIndexInBlock == lastLineIndex(paged, line.blockIndex)
            )

            previousBlockIndex = line.blockIndex
            lastPlacedWasTitle = false
        }

        return RenderPage(
            pageIndex = pageIndex,
            topBlockIndex = topBlockIndex,
            topCharOffsetInBlock = topCharOffsetInBlock,
            title = title,
            imageAlt = null,
            lines = rendered,
            usedHeightPx = y
        )
    }

    private fun lastLineIndex(paged: PaginatedChapter, paginationBlockIndex: Int): Int =
        paged.blocks.firstOrNull { it.blockIndex == paginationBlockIndex }?.lines?.lastIndex ?: 0

    private fun ContentBlock.kindOf(): BlockKind = when (this) {
        is ContentBlock.Title -> BlockKind.TITLE
        is ContentBlock.Paragraph -> BlockKind.PARAGRAPH
        is ContentBlock.Quote -> BlockKind.QUOTE
        is ContentBlock.Image -> BlockKind.IMAGE
    }

    private fun ContentBlock.text(): String? = when (this) {
        is ContentBlock.Title -> text
        is ContentBlock.Paragraph -> text
        is ContentBlock.Quote -> text
        is ContentBlock.Image -> null
    }
}

/**
 * 两端对齐（CSS `text-align:justify`，末行左对齐）。
 *
 * 实现方式：把"自然宽度与可用宽度之差"均摊到每个字符上，用 `Paint.letterSpacing`
 * （单位 em）在 `StaticLayout` 里实现两端拉伸；末行返回 0 保持左对齐。
 * 纯函数，便于 JVM 单测（不断言像素，只断言单调性与边界）。
 */
object ReaderTextJustifier {

    /** 一行需要额外拉伸的像素数；末行/已满行返回 0。 */
    fun extraWidthPx(lineWidthPx: Float, availableWidthPx: Float, isLastLineOfBlock: Boolean): Float {
        if (isLastLineOfBlock) return 0f
        val extra = availableWidthPx - lineWidthPx
        return if (extra > 0f) extra else 0f
    }

    /**
     * 计算 `Paint.letterSpacing`（em）。
     *
     * 注意（Q2 P2-04）：`letterSpacing` 在**每个字符之后**（含行末最后一个）都生效，
     * 因此 `charCount` 个字符会得到 `charCount × spacing` 的总增量；若把 extra 全部分摊，
     * 行宽会恰好等于可用宽度，浮点取整后可能 > `StaticLayout` 的 width 而触发二次换行。
     * 这里保留 **0.5px 安全余量**，保证渲染宽度严格小于可用宽度。
     *
     * @param charCount 该行字符数（UTF-16 code unit，与断行器一致）。
     */
    fun letterSpacingEm(
        lineWidthPx: Float,
        availableWidthPx: Float,
        charCount: Int,
        fontSizePx: Int,
        isLastLineOfBlock: Boolean
    ): Float {
        if (isLastLineOfBlock || charCount <= 1 || fontSizePx <= 0) return 0f
        val extra = extraWidthPx(lineWidthPx, availableWidthPx, isLastLineOfBlock)
        if (extra <= 0f) return 0f
        val safeExtra = (extra - JUSTIFY_SAFETY_SLACK_PX).coerceAtLeast(0f)
        // 上限 0.5em 兜底：避免异常输入把字距拉爆（正常 24dp/954px 下约 0.01em）。
        return (safeExtra / (charCount * fontSizePx.toFloat())).coerceAtMost(0.5f)
    }

    /** 两端对齐保留的安全余量（px）：防止浮点舍入导致 StaticLayout 二次换行。 */
    const val JUSTIFY_SAFETY_SLACK_PX: Float = 0.5f
}
