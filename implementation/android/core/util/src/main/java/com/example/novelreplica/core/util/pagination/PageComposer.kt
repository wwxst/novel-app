package com.example.novelreplica.core.util.pagination

import java.util.concurrent.CancellationException

/**
 * 装页器（纯 Kotlin）：把已完成断行的块装箱成 [PageSlice] 列表。
 *
 * 规则来自 `reader-engine-design.md §2.3`：
 * 1. 章标题独占当前页顶部，且每章第一页必从标题起（TITLE 块触发换页）；
 * 2. 页内 y 从 0 开始，每放一行 `y += linePitch`；跨段先 `y += paragraphGap`
 *    （页首第一条段默认不加段间距，可用 [PaginationParams.addParagraphGapAtPageTop] 切换）；
 * 3. `y + linePitch > contentHeight` → 换页，严格按行断页，段落可跨页；
 * 4. 图片块 break-before/after: always → 独占一页；
 * 5. 支持通过 [isActive] 取消（每行检查一次，取消时抛 [CancellationException]）。
 *
 * 注意：本类不做测量，也不做文字绘制；只消费 [ComposedBlock]。
 */
class PageComposer(private val params: PaginationParams) {

    /**
     * @param blocks 已完成断行的块（顺序即章节内块顺序）。
     * @param isActive 取消探针；返回 false 时立即抛 [CancellationException]。
     */
    fun compose(
        blocks: List<ComposedBlock>,
        isActive: () -> Boolean = { true }
    ): List<PageSlice> {
        val pages = ArrayList<PageSlice>()
        val pageLines = ArrayList<BreakedLine>()
        var topBlockIndex = 0
        var topCharOffsetInBlock = 0
        var y = 0
        var previousBlockIndex: Int? = null
        var lastBlockWasTitle = false
        var pageOpen = false

        fun flush() {
            if (!pageOpen) return
            pages += PageSlice(
                pageIndex = pages.size,
                topBlockIndex = topBlockIndex,
                topCharOffsetInBlock = topCharOffsetInBlock,
                lines = ArrayList(pageLines),
                usedHeightPx = y
            )
            pageLines.clear()
            y = 0
            pageOpen = false
        }

        fun openPage(blockIndex: Int, charOffset: Int) {
            pageOpen = true
            topBlockIndex = blockIndex
            topCharOffsetInBlock = charOffset
        }

        for (block in blocks) {
            if (!isActive()) throw CancellationException("分页已取消")

            if (block.kind == BlockKind.IMAGE && params.imageBreakAlways) {
                flush()
                // 图片独占一页：用空的 lines + 块锚点表示（高度由图片块自身决定）
                pages += PageSlice(
                    pageIndex = pages.size,
                    topBlockIndex = block.blockIndex,
                    topCharOffsetInBlock = 0,
                    lines = emptyList(),
                    usedHeightPx = y
                )
                previousBlockIndex = block.blockIndex
                lastBlockWasTitle = false
                continue
            }

            if (block.kind == BlockKind.TITLE) {
                // 章标题独占当前页顶部：先结束上一页
                flush()
                openPage(block.blockIndex, 0)
                y = params.titleBlockHeightPx
                previousBlockIndex = block.blockIndex
                lastBlockWasTitle = true
            }

            for (line in block.lines) {
                while (true) {
                    if (!isActive()) throw CancellationException("分页已取消")
                    val isPageStart = !pageOpen
                    if (isPageStart) {
                        openPage(line.blockIndex, line.charStart)
                        if (params.addParagraphGapAtPageTop &&
                            previousBlockIndex != null &&
                            previousBlockIndex != line.blockIndex
                        ) {
                            y = params.paragraphGapPx
                        }
                    }

                    // 标题块高度已包含"标题 → 正文首段"的 64px 间距（reader-engine-design.md §2.3），
                    // 因此紧随标题的段落不再额外加 paragraphGap，避免双重间距。
                    val gap = if (!isPageStart && block.kind != BlockKind.TITLE && !lastBlockWasTitle &&
                        previousBlockIndex != null && previousBlockIndex != line.blockIndex
                    ) {
                        params.paragraphGapPx
                    } else {
                        0
                    }

                    if (!isPageStart && y + gap + params.linePitchPx > params.contentHeightPx) {
                        // 放不下：结束当前页，重试同一行
                        flush()
                        continue
                    }

                    y += gap
                    pageLines += line
                    y += params.linePitchPx
                    previousBlockIndex = line.blockIndex
                    lastBlockWasTitle = block.kind == BlockKind.TITLE
                    break
                }
            }
        }
        flush()
        return pages
    }
}
