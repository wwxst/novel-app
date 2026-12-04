package com.example.novelreplica.core.util.pagination

/**
 * 字宽测量抽象：Android 侧由 `Paint` 实现（T13 `AndroidLineMeasurer`），
 * JVM 单测用假测量器（CJK=1em / latin=0.5em）。断行算法本身不依赖 Android。
 */
fun interface CharWidthMeasurer {
    /** 返回单个字符的宽度（px）。 */
    fun widthOf(char: Char): Float
}

/** 字符分类工具：全角判定 + 避头尾禁则字符集。 */
object CjkChars {
    /** 行首禁止出现的字符（避头）：中文标点、右括号类、百分号/千分号等。 */
    private val LINE_START_FORBIDDEN: Set<Char> = setOf(
        '，', '。', '、', '；', '：', '！', '？', '）', '》', '」', '』', '】', '〕', '｝',
        '%', '‰', '”', '’', '…', '·'
    )

    /** 行尾禁止出现的字符（避尾）：左括号类、左引号。 */
    private val LINE_END_FORBIDDEN: Set<Char> = setOf(
        '（', '《', '「', '『', '【', '〔', '｛', '“', '‘'
    )

    /**
     * 是否为全角/宽字符（CJK 统一表意文字、CJK 标点、全角 ASCII 变体）。
     * 仅用于默认宽度策略与测试假测量器，排版仍以 [CharWidthMeasurer] 的返回值为准。
     */
    fun isFullWidth(char: Char): Boolean {
        val code = char.code
        return code in 0x1100..0x115F || // Hangul Jamo
            code in 0x2E80..0x303E || // CJK Radicals / Kangxi / CJK Symbols
            code in 0x3041..0x33FF || // Hiragana..CJK Compatibility
            code in 0x3400..0x4DBF || // CJK Ext-A
            code in 0x4E00..0x9FFF || // CJK Unified
            code in 0xA000..0xA4CF ||
            code in 0xAC00..0xD7A3 || // Hangul Syllables
            code in 0xF900..0xFAFF || // CJK Compatibility Ideographs
            code in 0xFE30..0xFE4F ||
            code in 0xFF00..0xFF60 || // Fullwidth Forms
            code in 0xFFE0..0xFFE6
    }

    fun forbidsLineStart(char: Char): Boolean = char in LINE_START_FORBIDDEN

    fun forbidsLineEnd(char: Char): Boolean = char in LINE_END_FORBIDDEN

    /** 连续 ASCII 可见字符（字母/数字）视为一个不可拆的"西文词"。 */
    fun isAsciiWordChar(char: Char): Boolean =
        char.code in 0x21..0x7E && (char.isLetterOrDigit() || char == '-' || char == '\'' || char == '’')
}

/**
 * CJK 断行器（纯 Kotlin）：中文按字、西文按词、命中避头尾禁则时把前一字符挪到下一行。
 *
 * 设计依据 `reader-engine-design.md §2.2`：
 * 1. 全角字符宽度由 measurer 给出（引擎侧约定 1em）；
 * 2. 首行可用宽 = contentWidth − firstLineIndent（2em 缩进）；
 * 3. 累加宽度断行，24dp/954px 下自然得到普通行 15 字、段首行 13 字；
 * 4. 不做标点挤压（原版默认 disable）。
 */
class CjkTextBreaker(private val measurer: CharWidthMeasurer) {

    /**
     * 把一个块（段）断成行。
     *
     * @param text 块文本，不应含换行（换行请先由 [com.example.novelreplica.core.util.chapter.ChapterSplitter] 切开）。
     * @param blockIndex 块下标，写入每行锚点。
     * @param contentWidthPx 内容区宽度（px）。
     * @param firstLineIndentPx 首行缩进（px）。
     */
    fun breakBlock(
        text: String,
        blockIndex: Int,
        contentWidthPx: Float,
        firstLineIndentPx: Float = 0f
    ): List<BreakedLine> {
        require(contentWidthPx > 0f) { "contentWidthPx 必须 > 0" }
        if (text.isEmpty()) return emptyList()

        val units = tokenize(text, contentWidthPx, firstLineIndentPx)
        val lines = ArrayList<BreakedLine>()
        var lineStartUnit = 0
        var lineIndexInBlock = 0
        while (lineStartUnit < units.size) {
            val isFirstLine = lines.isEmpty()
            val available = if (isFirstLine) {
                (contentWidthPx - firstLineIndentPx).coerceAtLeast(1f)
            } else {
                contentWidthPx
            }

            // 贪心装行
            var end = lineStartUnit
            var usedWidth = 0f
            while (end < units.size) {
                val unitWidth = units[end].widthPx
                if (end > lineStartUnit && usedWidth + unitWidth > available) break
                usedWidth += unitWidth
                end++
            }

            // 避头尾：把位于行首的禁则字符 / 位于行尾的禁则字符，连同前一个字符挪到下一行
            var cut = end
            while (cut < units.size) {
                val nextStartsWithForbidden = CjkChars.forbidsLineStart(text[units[cut].start])
                val currentEndsWithForbidden =
                    cut > lineStartUnit + 1 && CjkChars.forbidsLineEnd(text[units[cut - 1].end - 1])
                if (!nextStartsWithForbidden && !currentEndsWithForbidden) break
                cut--
                if (cut <= lineStartUnit) {
                    // 整行都是禁则字符（极端输入）：至少保留一个字符，避免死循环
                    cut = lineStartUnit + 1
                    break
                }
            }

            val firstUnit = units[lineStartUnit]
            val lastUnit = units[cut - 1]
            var lineWidth = 0f
            for (i in lineStartUnit until cut) lineWidth += units[i].widthPx
            lines += BreakedLine(
                blockIndex = blockIndex,
                charStart = firstUnit.start,
                charEnd = lastUnit.end,
                lineIndexInBlock = lineIndexInBlock,
                widthPx = lineWidth
            )
            lineIndexInBlock++
            lineStartUnit = cut
        }
        return lines
    }

    /** 把文本切成不可拆单元：ASCII 词（不超宽时）或单字符。 */
    private fun tokenize(text: String, contentWidthPx: Float, firstLineIndentPx: Float): List<Unit> {
        val minAvailable = (contentWidthPx - firstLineIndentPx).coerceAtLeast(1f)
        val units = ArrayList<Unit>(text.length)
        var i = 0
        while (i < text.length) {
            val char = text[i]
            if (CjkChars.isAsciiWordChar(char)) {
                var end = i + 1
                var wordWidth = measurer.widthOf(char)
                while (end < text.length && CjkChars.isAsciiWordChar(text[end])) {
                    wordWidth += measurer.widthOf(text[end])
                    end++
                }
                if (wordWidth <= minAvailable) {
                    units += Unit(start = i, end = end, widthPx = wordWidth)
                } else {
                    // 超长西文词（罕见）：按字符硬拆
                    for (k in i until end) {
                        units += Unit(start = k, end = k + 1, widthPx = measurer.widthOf(text[k]))
                    }
                }
                i = end
            } else {
                units += Unit(start = i, end = i + 1, widthPx = measurer.widthOf(char))
                i++
            }
        }
        return units
    }

    private data class Unit(val start: Int, val end: Int, val widthPx: Float)
}
