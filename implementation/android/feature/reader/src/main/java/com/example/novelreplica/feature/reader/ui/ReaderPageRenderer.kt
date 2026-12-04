package com.example.novelreplica.feature.reader.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.novelreplica.core.ui.tokens.ReaderTheme
import com.example.novelreplica.core.ui.tokens.ReaderThemePalette
import com.example.novelreplica.feature.reader.engine.PaperTexture
import com.example.novelreplica.feature.reader.engine.ReaderLayoutSpec
import com.example.novelreplica.feature.reader.engine.ReaderTextJustifier
import com.example.novelreplica.feature.reader.engine.RenderLine
import com.example.novelreplica.feature.reader.engine.RenderPage
import com.example.novelreplica.feature.reader.model.ReaderFonts

/**
 * 阅读页离屏渲染器（Q2 P1-01 修复的核心）。
 *
 * 与 View 解耦：**没有任何 View/Handler 依赖**，可安全地在
 * `Dispatchers.Default` / 后台线程上执行整页 Bitmap 预渲染，
 * UI 线程只做 `canvas.drawBitmap`（见 `ReaderPagerView.onDraw`）。
 *
 * 排版几何全部来自 [ReaderLayoutSpec]（实测查表）；本类只负责：
 * 1. 内容盒定位（左右 24dp、上 44.2dp、下 37dp）；
 * 2. 章标题（1.47em / 宋体 bold / 上间距 46px / 距正文 64px）；
 * 3. 正文逐行绘制：行盒内垂直居中的基线公式（`reader-engine-design.md §2.5`），
 *    两端对齐用 `Paint.letterSpacing` 拉伸、末行左对齐；
 * 4. 图片页占位（原版图片 `break-before/after: always`，独占一页）。
 *
 * 线程约定：**单个实例只允许一个线程使用**。阅读器为每条预渲染线程各建一个实例。
 */
class ReaderPageRenderer {

    private val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var spec: ReaderLayoutSpec? = null
    private var palette: ReaderThemePalette = ReaderTheme.palette(ReaderTheme.DEFAULT_THEME_ID)

    /** 背景纸纹（task-23 设置面板「背景图」行；换纹理 → 整页重渲染）。 */
    private var texture: PaperTexture = PaperTexture.PLAIN

    /** 纸纹绘制画笔（颜色 = 文字色 @ 低透明度，夜间主题同样可见）。 */
    private val texturePaint = Paint(Paint.ANTI_ALIAS_FLAG)

    /** 纸纹步距（dp；12dp 网格 ≈ 31px @420dpi，足够稀疏不抢正文）。 */
    private val textureStepDp: Float = 28f

    /** 绑定排版规格与主题色板（换字号/主题后重新绑定）。 */
    fun bind(
        spec: ReaderLayoutSpec?,
        palette: ReaderThemePalette,
        texture: PaperTexture = PaperTexture.PLAIN
    ) {
        this.spec = spec
        this.palette = palette
        this.texture = texture
        if (spec == null) return
        bodyPaint.textSize = spec.fontSizePx.toFloat()
        bodyPaint.typeface = ReaderFonts.typeface(spec.fontFamilyKey)
        bodyPaint.color = palette.text
        bodyPaint.letterSpacing = 0f

        quotePaint.textSize = spec.fontSizePx.toFloat()
        quotePaint.typeface = ReaderFonts.typeface("songti")
        quotePaint.color = withAlpha(palette.text, 179) // 70% 不透明度
        quotePaint.letterSpacing = 0f

        titlePaint.textSize = spec.titleFontSizePx.toFloat()
        titlePaint.typeface = ReaderFonts.titleTypeface()
        titlePaint.color = palette.text

        imagePaint.color = palette.controlBackground
    }

    /**
     * 把一页画到 Canvas。Canvas 可来自 `onDraw`（View）或离屏 Bitmap（后台预渲染）。
     * 页面为 null 时只铺纸色（加载态，不黑屏）。
     */
    fun draw(canvas: Canvas, page: RenderPage?) {
        val currentSpec = spec
        val topInset = currentSpec?.topInsetPx?.toFloat() ?: 0f
        canvas.drawColor(palette.background)
        if (texture.hasPattern) drawPaperTexture(canvas)
        if (currentSpec == null) return
        val current = page ?: return

        val contentLeft = currentSpec.marginPx.toFloat()
        val contentTop = topInset

        current.title?.let { title ->
            val fm = titlePaint.fontMetrics
            val baseline = contentTop + currentSpec.titleMarginTopPx - fm.ascent
            drawLineLayout(
                canvas = canvas,
                text = title,
                x = contentLeft,
                baseline = baseline,
                widthPx = currentSpec.contentWidthPx,
                paint = titlePaint,
                letterSpacingEm = 0f
            )
        }

        current.imageAlt?.let { alt ->
            drawImagePlaceholder(canvas, currentSpec, alt, contentTop)
        }

        current.lines.forEach { line ->
            drawBodyLine(canvas, currentSpec, line, contentLeft, contentTop)
        }
    }

    /** 离屏渲染为整屏位图（后台线程调用；尺寸由调用方给出，不读 View 尺寸）。 */
    fun renderToBitmap(page: RenderPage?, width: Int, height: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        draw(Canvas(bitmap), page)
        return bitmap
    }

    private fun drawBodyLine(
        canvas: Canvas,
        spec: ReaderLayoutSpec,
        line: RenderLine,
        contentLeft: Float,
        contentTop: Float
    ) {
        val paint = if (line.kind == com.example.novelreplica.core.util.pagination.BlockKind.QUOTE) quotePaint else bodyPaint
        val fm = paint.fontMetrics
        // 行盒内垂直居中：pitch 由查表决定，与字体度量无关（reader-engine-design.md §2.5）。
        val baseline = contentTop + line.topPx + (spec.linePitchPx - (fm.descent - fm.ascent)) / 2f - fm.ascent
        val x = contentLeft + line.indentPx
        val availableWidth = (spec.contentWidthPx - line.indentPx).coerceAtLeast(1)
        val letterSpacing = ReaderTextJustifier.letterSpacingEm(
            lineWidthPx = line.naturalWidthPx,
            availableWidthPx = availableWidth.toFloat(),
            charCount = line.charEnd - line.charStart,
            fontSizePx = spec.fontSizePx,
            isLastLineOfBlock = line.isLastLineOfBlock
        )
        drawLineLayout(
            canvas = canvas,
            text = line.text,
            x = x,
            baseline = baseline,
            widthPx = availableWidth,
            paint = paint,
            letterSpacingEm = letterSpacing
        )
    }

    /**
     * 用 `StaticLayout` 绘制单行（处理复杂脚本/emoji 整形），
     * 通过平移把 layout 的首行基线对齐到排版的精确基线（行盒居中公式）。
     */
    private fun drawLineLayout(
        canvas: Canvas,
        text: String,
        x: Float,
        baseline: Float,
        widthPx: Int,
        paint: TextPaint,
        letterSpacingEm: Float
    ) {
        if (text.isEmpty() || widthPx <= 0) return
        val previousSpacing = paint.letterSpacing
        paint.letterSpacing = letterSpacingEm
        try {
            val layout = StaticLayout.Builder
                .obtain(text, 0, text.length, paint, widthPx)
                .setIncludePad(false)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1f)
                .setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE)
                .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
                .build()
            canvas.save()
            canvas.translate(x, baseline - layout.getLineBaseline(0))
            layout.draw(canvas)
            canvas.restore()
        } finally {
            paint.letterSpacing = previousSpacing
        }
    }

    /**
     * 程序化纸纹（设置面板「背景图」4 档）：格纹 / 横线 / 点阵。
     *
     * 用低透明度（文字色 alpha≈10）绘制，避免与正文抢注意力；夜间主题同样成立
     * （浅色纸纹画在黑底上）。纯色档不调用本方法。
     */
    private fun drawPaperTexture(canvas: Canvas) {
        val width = canvas.width.toFloat()
        val height = canvas.height.toFloat()
        if (width <= 0f || height <= 0f) return
        // 密度来自排版规格（渲染器无 Context 依赖，保证可离线后台执行）。
        val density = spec?.density ?: 2.625f
        val step = textureStepDp * density
        texturePaint.color = withAlpha(palette.text, TEXTURE_ALPHA)
        texturePaint.style = Paint.Style.STROKE
        texturePaint.strokeWidth = 1f
        when (texture) {
            PaperTexture.PLAIN -> Unit
            PaperTexture.GRID -> {
                var x = step
                while (x < width) {
                    canvas.drawLine(x, 0f, x, height, texturePaint)
                    x += step
                }
                var y = step
                while (y < height) {
                    canvas.drawLine(0f, y, width, y, texturePaint)
                    y += step
                }
            }

            PaperTexture.LINES -> {
                texturePaint.strokeWidth = 1.2f
                var y = step
                while (y < height) {
                    canvas.drawLine(0f, y, width, y, texturePaint)
                    y += step
                }
            }

            PaperTexture.DOTS -> {
                texturePaint.style = Paint.Style.FILL
                val radius = 1.3f * density
                var y = step
                while (y < height) {
                    var x = step
                    while (x < width) {
                        canvas.drawCircle(x, y, radius, texturePaint)
                        x += step
                    }
                    y += step
                }
            }
        }
    }

    private fun drawImagePlaceholder(
        canvas: Canvas,
        spec: ReaderLayoutSpec,
        alt: String,
        contentTop: Float
    ) {
        val rectWidth = (spec.contentWidthPx * 0.6f).toInt()
        val rectHeight = (rectWidth * 0.56f).toInt()
        val left = spec.marginPx + (spec.contentWidthPx - rectWidth) / 2f
        val top = contentTop + (spec.contentHeightPx - rectHeight) / 2f
        val radius = 8f * spec.density
        canvas.drawRoundRect(left, top, left + rectWidth, top + rectHeight, radius, radius, imagePaint)

        val labelPaint = TextPaint(bodyPaint).apply { color = withAlpha(palette.text, 153) }
        val fm = labelPaint.fontMetrics
        val baseline = top + rectHeight / 2f - (fm.ascent + fm.descent) / 2f
        drawLineLayout(
            canvas = canvas,
            text = if (alt.isBlank()) "图片" else alt,
            x = spec.marginPx.toFloat(),
            baseline = baseline,
            widthPx = spec.contentWidthPx,
            paint = labelPaint,
            letterSpacingEm = 0f
        )
    }

    companion object {
        /** 纸纹不透明度（0..255，约 4%：只做质感提示，不影响阅读）。 */
        const val TEXTURE_ALPHA: Int = 10
    }
}
