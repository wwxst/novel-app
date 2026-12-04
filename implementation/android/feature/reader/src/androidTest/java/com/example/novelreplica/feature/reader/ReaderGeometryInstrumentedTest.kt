package com.example.novelreplica.feature.reader

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import com.example.novelreplica.core.model.ChapterContent
import com.example.novelreplica.core.model.ContentBlock
import com.example.novelreplica.core.model.ReaderSettings
import com.example.novelreplica.core.ui.tokens.ReaderTheme
import com.example.novelreplica.feature.reader.engine.AndroidLineMeasurer
import com.example.novelreplica.feature.reader.engine.ReaderPaginator
import com.example.novelreplica.feature.reader.engine.ReaderTypography
import com.example.novelreplica.feature.reader.engine.RenderPage
import com.example.novelreplica.feature.reader.model.ReaderFonts
import com.example.novelreplica.feature.reader.ui.ReaderPageRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlin.math.abs
import kotlin.math.max

/**
 * **Q2 P1-02 渲染级几何验收（instrumented）**。
 *
 * 修复前全仓 0 个 androidTest，分页/几何只用 `FakeCharWidthMeasurer`（CJK 恒 1em）验证
 * 常量表自洽，真实 `Paint`/字体/`StaticLayout` 的 ink 位置**从未被断言**。本测试在真实
 * Android 运行时把一页渲染成 1080×2400 Bitmap，然后扫描像素得到墨迹带，断言：
 *
 * 1. 首行墨迹落在内容盒第一行盒内（contentTop=116px 起）；
 * 2. 相邻行墨迹带间距 == 实测行 pitch **138px**（±3px）；
 * 3. 左右墨迹边界：普通行左边界 ≈ 24dp=63px、首行缩进 2em=126px（即 ≈189px）、
 *    右边界不超过内容盒右沿 1017px；
 * 4. 每行字数：段首行 **13 字**、普通行 **15 字**（与 reader-spec §2 实测一致）；
 * 5. 章首页：标题墨迹在内容顶 + 上间距 46px 附近，正文首行在标题块 203px 之后。
 *
 * 规格用**参考设备参数**（1080×2400 / density 2.625）显式构造，不依赖被测设备密度；
 * 唯一设备相关量是字体 advance/ink，故断言给出合理容差（字体差异不会改变行 pitch 与断行）。
 *
 * 需要设备/模拟器：`gradle -p implementation/android :feature:reader:connectedDebugAndroidTest`
 * （本机 adb 不可用，见 FIXES-Q2.md；设备通道恢复后可直接执行）。
 */
@RunWith(AndroidJUnit4::class)
class ReaderGeometryInstrumentedTest {

    private val density = 2.625f
    private val widthPx = 1080
    private val heightPx = 2400
    private val palette = ReaderTheme.palette(ReaderTheme.DEFAULT_THEME_ID)
    private val settings = ReaderSettings() // 默认：24dp / 行距 1 / 边距 1(24dp) / 宋体? 系统字体
    private val spec = ReaderTypography.spec(
        settings = settings,
        viewportWidthPx = widthPx,
        viewportHeightPx = heightPx,
        density = density
    )

    @Test
    fun bodyLineInk_hasMeasuredPitchMarginsAndCharCounts() {
        val text = "一".repeat(58) // 13 + 15 + 15 + 15，恰好 4 行
        val paged = paginate(
            ChapterContent(
                chapterId = BODY_BOOK,
                bookId = BODY_BOOK,
                chapterIndex = 0,
                title = "",
                blocks = listOf(ContentBlock.Paragraph(text))
            )
        )
        val page = paged.renderPages.first()
        val bitmap = render(page)
        val bands = inkBands(bitmap, palette.background)

        assertEquals("每行都应产生独立墨迹带（行数=4）", 4, bands.size)
        assertEquals("最多 15 字/行、段首 13 字的容量", listOf(13, 15, 15, 15), page.lines.map { it.charEnd - it.charStart })

        val tops = bands.map { it.first }
        // 首行墨迹在第一个行盒内（contentTop=116 起、高度 138）。
        assertTrue(
            "首行 ink top=${tops.first()} 应在 [${spec.topInsetPx}, ${spec.topInsetPx + spec.linePitchPx}]",
            tops.first() in spec.topInsetPx..(spec.topInsetPx + spec.linePitchPx)
        )
        // 行 pitch：规格 138px，允许字体 ink 偏移 ±3px。
        tops.zipWithNext().forEach { (a, b) ->
            assertEquals("行 pitch 应为 ${spec.linePitchPx}px", spec.linePitchPx.toFloat(), (b - a).toFloat(), 3f)
        }

        // 左右墨迹边界。
        val lefts = bands.map { it.second }
        val rights = bands.map { it.third }
        val marginPx = spec.marginPx // 63px
        val indentPx = spec.firstLineIndentPx // 126px
        assertTrue("首行缩进左墨迹 ${lefts.first()} 应≈${marginPx + indentPx}px", abs(lefts.first() - (marginPx + indentPx)) <= 12)
        lefts.drop(1).forEach { left ->
            assertTrue("普通行左墨迹 $left 应≈${marginPx}px", abs(left - marginPx) <= 12)
        }
        val contentRight = widthPx - marginPx // 1017
        rights.forEach { right ->
            assertTrue("右墨迹 $right 不得超过内容盒右沿 $contentRight", right <= contentRight + 2)
            assertTrue("满行右墨迹 $right 应接近内容盒右沿", right >= contentRight - 30)
        }
    }

    @Test
    fun chapterTitlePage_titleAboveBodyAndBodyAfterTitleBlock() {
        val chapter = ChapterContent(
            chapterId = BODY_BOOK,
            bookId = BODY_BOOK,
            chapterIndex = 0,
            title = "第1章 测试标题",
            blocks = listOf(ContentBlock.Paragraph("一".repeat(30)))
        )
        val paged = paginate(chapter)
        val page = paged.renderPages.first()
        assertTrue("章首页应带标题", page.title != null)
        val bitmap = render(page)
        val bands = inkBands(bitmap, palette.background)
        assertTrue("章首页应至少包含标题带 + 正文带", bands.size >= 2)

        val titleTop = bands.first().first
        val expectedTitleTop = spec.topInsetPx + spec.titleMarginTopPx // 162px（上间距 46px 起）
        assertTrue(
            "标题 ink top=$titleTop 应落在内容顶+46px(=$expectedTitleTop) 附近",
            abs(titleTop - expectedTitleTop) <= 60
        )
        val bodyTop = bands[1].first
        val titleBlockBottom = spec.topInsetPx + spec.titleBlockHeightPx // 319px
        assertTrue(
            "正文首行 ink top=$bodyTop 必须在标题块底 $titleBlockBottom 之后",
            bodyTop >= titleBlockBottom - 4
        )
    }

    // ------------------------------------------------------------------
    // 工具
    // ------------------------------------------------------------------

    private fun paginate(chapter: ChapterContent) = ReaderPaginator(
        AndroidLineMeasurer(
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = spec.fontSizePx.toFloat()
                typeface = ReaderFonts.typeface(spec.fontFamilyKey)
            }
        )
    ).paginate(chapter, spec)

    private fun render(page: RenderPage): Bitmap {
        val renderer = ReaderPageRenderer().apply { bind(spec, palette) }
        return renderer.renderToBitmap(page, widthPx, heightPx)
    }

    /** 返回墨迹带列表：每项 (top, minLeft, maxRight)。 */
    private fun inkBands(bitmap: Bitmap, background: Int): List<Triple<Int, Int, Int>> {
        val w = bitmap.width
        val h = bitmap.height
        val row = IntArray(w)
        val bands = ArrayList<Triple<Int, Int, Int>>()
        var bandTop = -1
        var bandLeft = Int.MAX_VALUE
        var bandRight = -1
        var lastInkRow = -1

        for (y in 0 until h) {
            bitmap.getPixels(row, 0, w, 0, y, w, 1)
            var minX = Int.MAX_VALUE
            var maxX = -1
            for (x in 0 until w) {
                if (colorDistance(row[x], background) > INK_THRESHOLD) {
                    if (x < minX) minX = x
                    maxX = max(maxX, x)
                }
            }
            if (maxX >= 0) {
                if (bandTop < 0 || y - lastInkRow > 3) {
                    if (bandTop >= 0) bands += Triple(bandTop, bandLeft, bandRight)
                    bandTop = y
                    bandLeft = minX
                    bandRight = maxX
                } else {
                    bandLeft = minOf(bandLeft, minX)
                    bandRight = max(maxX, bandRight)
                }
                lastInkRow = y
            }
        }
        if (bandTop >= 0) bands += Triple(bandTop, bandLeft, bandRight)
        return bands
    }

    private fun colorDistance(a: Int, b: Int): Int = max(
        max(abs(Color.red(a) - Color.red(b)), abs(Color.green(a) - Color.green(b))),
        abs(Color.blue(a) - Color.blue(b))
    )

    private companion object {
        const val BODY_BOOK: String = "9000000000000000001"
        const val INK_THRESHOLD: Int = 16
    }
}
