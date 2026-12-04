package com.example.novelreplica.feature.reader.engine

import com.example.novelreplica.core.model.ChapterContent
import com.example.novelreplica.core.model.ContentBlock
import com.example.novelreplica.core.util.pagination.BlockKind
import com.example.novelreplica.core.util.pagination.CharWidthMeasurer
import com.example.novelreplica.core.util.pagination.ComposedBlock
import com.example.novelreplica.core.util.pagination.CjkTextBreaker
import com.example.novelreplica.core.util.pagination.PageComposer
import com.example.novelreplica.core.util.pagination.PageSlice
import com.example.novelreplica.core.util.progress.PositionRestorer
import com.example.novelreplica.core.util.progress.ProgressAnchor

/**
 * 一章的分页结果（排版引擎输出，UI 只读）。
 *
 * @property blocks 已完成断行的块（含合成章标题块，下标即 [PageSlice] 的 `blockIndex`）。
 * @property pages 逐行装页结果（`PageComposer` 产出）。
 * @property blockStartOffsets 各块在"章全文"中的起始字符偏移（`PositionRestorer` 用）。
 * @property titleText 章标题文本（合成或来自正文 Title 块）；空标题为 null。
 * @property titleBlockIndex 标题块在 [blocks] 中的下标；无标题为 null。
 * @property syntheticTitleBlock 是否由 [ChapterContent.title] 合成了标题块（此时正文块下标整体 +1）。
 */
class PaginatedChapter(
    val chapter: ChapterContent,
    val spec: ReaderLayoutSpec,
    val blocks: List<ComposedBlock>,
    val pages: List<PageSlice>,
    val blockStartOffsets: List<Int>,
    val titleText: String?,
    val titleBlockIndex: Int?,
    val syntheticTitleBlock: Boolean
) {
    val fingerprint: String get() = spec.layoutFingerprint

    /** 可绘制页（`ReaderRenderPlanner` 产出，第一次绘制时惰性计算）。 */
    val renderPages: List<RenderPage> by lazy(LazyThreadSafetyMode.NONE) {
        ReaderRenderPlanner.plan(this)
    }

    val pageCount: Int get() = pages.size

    val isEmpty: Boolean get() = pages.isEmpty()

    /** 新建位置恢复器（`PositionRestorer` 持有页列表，可复用）。 */
    fun positionRestorer(): PositionRestorer =
        PositionRestorer(pages, blockStartOffsets.toIntArray())

    /** 由页号反推进度锚点（翻页写进度用）。 */
    fun anchorOf(pageIndex: Int): ProgressAnchor? = positionRestorer().anchorOf(
        pageIndex = pageIndex,
        chapterId = chapter.chapterId,
        chapterIndex = chapter.chapterIndex,
        fingerprint = fingerprint
    )

    /** 正文块下标 → 排版块下标（合成标题时 +1）。 */
    fun paginationBlockIndexOf(contentBlockIndex: Int): Int =
        contentBlockIndex + if (syntheticTitleBlock) 1 else 0

    /** 排版块下标 → 正文块下标；标题块/越界返回 null。 */
    fun contentBlockIndexOf(paginationBlockIndex: Int): Int? {
        val offset = if (syntheticTitleBlock) 1 else 0
        val index = paginationBlockIndex - offset
        return index.takeIf { it in chapter.blocks.indices }
    }

    /** 正文块（按排版块下标取；标题/图片块返回 null 或对应正文块）。 */
    fun contentBlockAt(paginationBlockIndex: Int): ContentBlock? =
        contentBlockIndexOf(paginationBlockIndex)?.let { chapter.blocks[it] }

    override fun toString(): String =
        "PaginatedChapter(chapter=${chapter.chapterId}, pages=$pageCount, fingerprint=${fingerprint.take(8)})"
}

/**
 * 排版引擎（T13）：`ChapterContent` → 断行 → 装页 → [PaginatedChapter]。
 *
 * 复用 `:core:util` 的 `CjkTextBreaker` / `PageComposer`（**不重写**断行与装页），
 * 本类只负责：
 * 1. 把 `ChapterContent.blocks` 转成 `ComposedBlock`（章标题合成 + 缩进规则）；
 * 2. 把实测排版常量（[ReaderLayoutSpec]）灌进 `PaginationParams`；
 * 3. 维护块级字符偏移与标题/图片元信息，供位置恢复与绘制使用。
 *
 * 纯逻辑：只依赖 [CharWidthMeasurer]，可在 JVM 单测中用假测量器（CJK=1em）验证。
 */
class ReaderPaginator(private val measurer: CharWidthMeasurer) {

    /**
     * @param isActive 取消探针；返回 false 时在装页循环内抛 `CancellationException`。
     */
    fun paginate(
        chapter: ChapterContent,
        spec: ReaderLayoutSpec,
        isActive: () -> Boolean = { true }
    ): PaginatedChapter {
        val composed = buildComposedBlocks(chapter, spec, isActive)
        val composer = PageComposer(spec.toPaginationParams())
        val pages = composer.compose(composed.blocks, isActive)
        return PaginatedChapter(
            chapter = chapter,
            spec = spec,
            blocks = composed.blocks,
            pages = pages,
            blockStartOffsets = composed.blockStartOffsets,
            titleText = composed.titleText,
            titleBlockIndex = composed.titleBlockIndex,
            syntheticTitleBlock = composed.syntheticTitleBlock
        )
    }

    private class Composed(val blocks: List<ComposedBlock>, val blockStartOffsets: List<Int>, val titleText: String?, val titleBlockIndex: Int?, val syntheticTitleBlock: Boolean)

    private fun buildComposedBlocks(
        chapter: ChapterContent,
        spec: ReaderLayoutSpec,
        isActive: () -> Boolean
    ): Composed {
        if (!isActive()) throw java.util.concurrent.CancellationException("分页已取消")

        val content = chapter.blocks
        val hasTitleBlock = content.firstOrNull() is ContentBlock.Title
        val breaker = CjkTextBreaker(measurer)
        val blocks = ArrayList<ComposedBlock>(content.size + 1)
        val textLengths = ArrayList<Int>(content.size + 1)

        var titleText: String? = null
        var titleBlockIndex: Int? = null
        val syntheticTitle = !hasTitleBlock && chapter.title.isNotBlank()

        if (syntheticTitle) {
            // 合成章标题块：标题由 ReaderPageView 单独绘制，块本身不带行，
            // 只占 [ReaderLayoutSpec.titleBlockHeightPx] 高度（等价 CSS 标题盒）。
            titleText = chapter.title
            titleBlockIndex = 0
            blocks += ComposedBlock(blockIndex = 0, kind = BlockKind.TITLE, lines = emptyList())
            textLengths += chapter.title.length
        }

        val offset = if (syntheticTitle) 1 else 0
        content.forEachIndexed { contentIndex, block ->
            if (!isActive()) throw java.util.concurrent.CancellationException("分页已取消")
            val blockIndex = contentIndex + offset
            when (block) {
                is ContentBlock.Title -> {
                    titleText = block.text
                    titleBlockIndex = blockIndex
                    blocks += ComposedBlock(blockIndex, BlockKind.TITLE, emptyList())
                    textLengths += block.textLength
                }

                is ContentBlock.Paragraph -> {
                    val lines = breaker.breakBlock(
                        text = block.text,
                        blockIndex = blockIndex,
                        contentWidthPx = spec.contentWidthPx.toFloat(),
                        firstLineIndentPx = spec.firstLineIndentPx.toFloat()
                    )
                    blocks += ComposedBlock(blockIndex, BlockKind.PARAGRAPH, lines)
                    textLengths += block.textLength
                }

                is ContentBlock.Quote -> {
                    // 引言块：字体族/颜色不同，缩进不缩进（左对齐），行高沿用正文。
                    val lines = breaker.breakBlock(
                        text = block.text,
                        blockIndex = blockIndex,
                        contentWidthPx = spec.contentWidthPx.toFloat(),
                        firstLineIndentPx = 0f
                    )
                    blocks += ComposedBlock(blockIndex, BlockKind.QUOTE, lines)
                    textLengths += block.textLength
                }

                is ContentBlock.Image -> {
                    // 图片 break-before/after: always ⇒ 独占一页（PageComposer 处理）。
                    blocks += ComposedBlock(blockIndex, BlockKind.IMAGE, emptyList())
                    textLengths += 0
                }
            }
        }

        val offsets = ArrayList<Int>(blocks.size + 1)
        var running = 0
        blocks.forEachIndexed { i, _ ->
            offsets += running
            running += textLengths[i]
        }
        offsets += running

        return Composed(
            blocks = blocks,
            blockStartOffsets = offsets,
            titleText = titleText,
            titleBlockIndex = titleBlockIndex,
            syntheticTitleBlock = syntheticTitle
        )
    }
}
