package com.example.novelreplica.feature.reader.engine

import com.example.novelreplica.core.model.ChapterContent
import com.example.novelreplica.core.model.ContentBlock
import com.example.novelreplica.core.model.ReaderSettings
import com.example.novelreplica.core.util.pagination.CharWidthMeasurer
import com.example.novelreplica.core.util.pagination.CjkChars
import com.example.novelreplica.feature.reader.data.ReaderSettingsDefaults

/**
 * 测试夹具：假字宽测量器 + 视口规格 + 章节构造。
 *
 * 假测量器与 `reader-engine-design.md §8` 一致：CJK=1em、拉丁=0.5em；
 * 24dp/954px 下自然得到普通行 15 字、段首行 13 字（与实测一致）。
 */
class FakeCharWidthMeasurer(private val emPx: Float) : CharWidthMeasurer {
    override fun widthOf(char: Char): Float =
        if (CjkChars.isFullWidth(char)) emPx else emPx * 0.5f
}

/** 参考设备：1080×2400 @420dpi（密度 2.625），内容盒 954×2187。 */
object ReaderTestFixtures {
    const val VIEWPORT_WIDTH_PX: Int = 1080
    const val VIEWPORT_HEIGHT_PX: Int = 2400
    const val DENSITY: Float = 2.625f

    fun spec(settings: ReaderSettings = ReaderSettingsDefaults.create()): ReaderLayoutSpec =
        ReaderTypography.spec(
            settings = settings,
            viewportWidthPx = VIEWPORT_WIDTH_PX,
            viewportHeightPx = VIEWPORT_HEIGHT_PX,
            density = DENSITY
        )

    fun paginator(emPx: Float = 63f): ReaderPaginator = ReaderPaginator(FakeCharWidthMeasurer(emPx))

    fun paginatorFor(spec: ReaderLayoutSpec): ReaderPaginator = ReaderPaginator(FakeCharWidthMeasurer(spec.fontSizePx.toFloat()))

    /**
     * 造一章：标题 + [paragraphCount] 个段落。
     * 段长 30 字 ≈ 段首行 13 + 15 + 2 字 ⇒ 每段 3 行，章首页/满页行数接近实测（12 行左右）。
     */
    fun chapter(
        chapterId: String = "9101000000000000001",
        chapterIndex: Int = 0,
        title: String = "第1章 雨落",
        paragraphCount: Int = 30,
        paragraphLength: Int = 30
    ): ChapterContent {
        val sentence = "雨落在屋檐上无声无息地汇成细流又顺着瓦片滑下去".repeat(6)
        val paragraphs = (0 until paragraphCount).map { index ->
            val offset = (index * 7) % (sentence.length - paragraphLength)
            ContentBlock.Paragraph(sentence.substring(offset, offset + paragraphLength))
        }
        return ChapterContent(
            chapterId = chapterId,
            bookId = "9000000000000000001",
            chapterIndex = chapterIndex,
            title = title,
            blocks = paragraphs
        )
    }

    fun chapterWithBlocks(vararg blocks: ContentBlock, title: String = "第1章 测试"): ChapterContent =
        ChapterContent(
            chapterId = "9101000000000000002",
            bookId = "9000000000000000001",
            chapterIndex = 1,
            title = title,
            blocks = blocks.toList()
        )
}
