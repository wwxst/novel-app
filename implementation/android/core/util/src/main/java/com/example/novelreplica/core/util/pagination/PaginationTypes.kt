package com.example.novelreplica.core.util.pagination

/**
 * 断行后的一行，锚点契约对齐 `implementation-plan.md T03`：
 * 必须携带 `(blockIndex, charStart, charEnd, lineIndexInBlock, width)`，
 * 才能满足 `reader-engine-design.md §2.1` 的 S2"逐段测量 + 逐行装页"与 §4 的位置恢复需求。
 *
 * `charStart` / `charEnd` 均为**块内**字符下标（UTF-16 code unit，左闭右开）。
 */
data class BreakedLine(
    val blockIndex: Int,
    val charStart: Int,
    val charEnd: Int,
    val lineIndexInBlock: Int,
    val widthPx: Float
) {
    /** 该行字符数。 */
    val charCount: Int get() = charEnd - charStart
}

/**
 * 一页的排版结果（分页引擎的不可变输出，UI 只读）。
 *
 * @property pageIndex 页序号（0 基，章内）。
 * @property topBlockIndex 页顶锚点：块下标（与 `ReadingProgress.paragraphIndex` 对齐）。
 * @property topCharOffsetInBlock 页顶锚点：块内字符偏移（与 `charOffsetInParagraph` 对齐）。
 * @property lines 页内行列表（严格按行装页，段落可跨页）。
 * @property usedHeightPx 已用内容高度（含标题块/段间距），供布局自检与单测断言。
 */
data class PageSlice(
    val pageIndex: Int,
    val topBlockIndex: Int,
    val topCharOffsetInBlock: Int,
    val lines: List<BreakedLine>,
    val usedHeightPx: Int = 0
) {
    val isEmpty: Boolean get() = lines.isEmpty()
}

/** 块类型。对应 `reader-engine-design.md §2.3` 的 title / paragraph / quote / image。 */
enum class BlockKind {
    TITLE,
    PARAGRAPH,
    QUOTE,
    IMAGE
}

/**
 * 已完成断行的块（`PageComposer` 的输入）。
 * 图片块 `lines` 为空，靠 `kind == IMAGE` 触发 `break-before/after: always`。
 */
data class ComposedBlock(
    val blockIndex: Int,
    val kind: BlockKind,
    val lines: List<BreakedLine>
)

/**
 * 装页参数。**行距/段距/标题高度由调用方按实测表传入，不写死在算法里**
 * （implementation-plan T02 验收 3；实测表见 `reader-engine-design.md §2.5`）。
 */
data class PaginationParams(
    val contentWidthPx: Int,
    val contentHeightPx: Int,
    /** 行盒 pitch（px）。24dp/"适中"档 = 138px。 */
    val linePitchPx: Int,
    /** 段间额外间距（px）。24dp/"适中"档 = 50px。 */
    val paragraphGapPx: Int,
    /** 首行缩进（px）。24dp 下 = 126px（2em）。 */
    val firstLineIndentPx: Int = 0,
    /** 章标题块占位高度（px）。24dp 下 = 46 + 1.47×63 + 64 ≈ 203px。 */
    val titleBlockHeightPx: Int = 0,
    /**
     * 页首第一条段是否加段间距。默认 `false`（等价 CSS margin collapse，
     * `reader-engine-design.md §2.3` 规则 2 标注为设计选择）。
     */
    val addParagraphGapAtPageTop: Boolean = false,
    /** 图片块是否独占一页（break-before/after: always）。 */
    val imageBreakAlways: Boolean = true
) {
    init {
        require(contentWidthPx > 0) { "contentWidthPx 必须 > 0" }
        require(contentHeightPx > 0) { "contentHeightPx 必须 > 0" }
        require(linePitchPx > 0) { "linePitchPx 必须 > 0" }
        require(paragraphGapPx >= 0) { "paragraphGapPx 不能为负" }
        require(firstLineIndentPx >= 0) { "firstLineIndentPx 不能为负" }
        require(titleBlockHeightPx >= 0) { "titleBlockHeightPx 不能为负" }
    }
}
