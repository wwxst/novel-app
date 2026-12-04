package com.example.novelreplica.feature.reader.engine

import com.example.novelreplica.core.model.ReaderSettings
import com.example.novelreplica.core.util.pagination.PaginationParams
import com.example.novelreplica.core.util.progress.LayoutFingerprint
import kotlin.math.roundToInt

/**
 * 阅读器排版常量表（T13 验收核心）。
 *
 * 数值全部来自实测，**不使用单一 em 公式拟合四档行距**：
 * - 24dp（=63px @420dpi）四档行 pitch：113 / 129 / 138 / 153 px；
 * - 24dp 四档段间额外间距：41 / 49 / 50 / 63 px；
 * - 页边距 5 档：20 / 24 / 28 / 32 dp（智能匹配按适中=24dp）；
 * - 章标题：1.47em / bold / 上间距 46px / 标题→正文 64px（绝对 px，不随字号缩放）。
 *
 * 依据：`design-spec/original/reader-spec.md v2 §2/§4/§7`、
 * `research/interaction-records/reader-interactions.md §4`、
 * `architecture/reader-engine-design.md §1/§2.5/§3.2`。
 *
 * 其它字号：`round(表值 × fontSizeDp / 24)`（线性缩放近似，待 H 组实测校准，
 * 见 `reader-engine-design.md §2.5` 风险项）。
 */
object ReaderTypography {

    /** 参考设备密度：1080×2400 @420dpi ⇒ 2.625 px/dp。 */
    const val REF_DENSITY: Float = 2.625f

    /**
     * 章标题字号系数（task-23 / VS-P2-07 实测重标定）。
     *
     * 原版 CSS 为 `font-size:1.47em`（reader-spec §2 表），但该 1.47 是 WebView 内的 CSS em，
     * 直接套到复刻排版里会得到 **ink 高 90px**（实测复刻 014），比原版截图 ink 高 **67px**
     * 大 34%。按"ink 高比例"反推字号：复刻 90px ink 对应字号 93px（1.47×63），
     * 则原版 67px ink 对应字号 ≈ 67 × 93 / 90 ≈ 69px = **1.10em**。
     *
     * 同一组实测（`comparison/measurements/p5-pairs.txt` READER 段，内容盒顶 115.5px）：
     * - 标题 ink 顶 147（= 内容盒顶 + 31.5）→ 标题上间距 **27px**（原 46px 会落到 166）；
     * - 正文首行 ink 顶 340 → 标题块总高 = 340 − 115.5 − 行盒内偏移(≈38) ≈ **186px**，
     *   即 27 + 69（标题行）+ **90**（标题→正文间距）。
     * 三个值一起回调才能同时命中"标题高度 / 标题位置 / 正文首行位置"。
     */
    const val TITLE_FONT_EM: Float = 1.10f

    /** 章标题上间距（px @420dpi，实测重标定：27px；原 CSS 46px）。 */
    const val TITLE_MARGIN_TOP_REF_PX: Float = 27f

    /** 章标题与正文首段间距（px @420dpi，实测重标定：90px；原 CSS 64px）。 */
    const val TITLE_BODY_GAP_REF_PX: Float = 90f

    /** 顶栏高度 44.2dp（实测 116px；正文内容盒顶部 = 顶栏下沿）。 */
    const val TOP_BAR_HEIGHT_DP: Float = 44.2f

    /** 底栏高度 37dp（实测 97px；正文内容盒底部 = 底栏上沿）。 */
    const val BOTTOM_BAR_HEIGHT_DP: Float = 37f

    /** 页脚/顶栏文字 14sp（reader-spec v2 §1：资源 + 像素复算 14sp）。 */
    const val CHROME_TEXT_SIZE_SP: Float = 14f

    /** 24dp 下四档行 pitch（px，实测）。 */
    val LINE_PITCH_PX_AT_24DP: Map<Int, Int> = mapOf(-1 to 113, 0 to 129, 1 to 138, 2 to 153)

    /** 24dp 下四档段间额外间距（px，实测）。 */
    val PARAGRAPH_GAP_PX_AT_24DP: Map<Int, Int> = mapOf(-1 to 41, 0 to 49, 1 to 50, 2 to 63)

    /**
     * 页面边距档 → 实测墨迹边距（dp）。档位顺序 = UI 选项顺序：
     * 0=小(20dp) / 1=适中(24dp) / 2=较大(28dp) / 3=大(32dp) / 4=智能匹配(按适中处理)。
     *
     * **唯一真相源 = `:core:model ReaderSettings.PAGE_MARGIN_INK_DP`**（Q2 P1-06 修复）：
     * 本表直接委托它，避免 reader 与 core:data 两套 store 的缺省/映射漂移。
     */
    val PAGE_MARGIN_DP: Map<Int, Int> = ReaderSettings.PAGE_MARGIN_INK_DP

    /** 复刻默认页边距档：适中（24dp）——对应 reader-spec §2 的 954px 内容宽。 */
    const val DEFAULT_PAGE_MARGIN_MODE: Int = ReaderSettings.DEFAULT_PAGE_MARGIN_MODE

    /** 行距档 → 行 pitch（px）。 */
    fun linePitchPx(fontSizeDp: Int, lineSpacingMode: Int, density: Float): Int =
        scaleFrom24(
            referencePx = LINE_PITCH_PX_AT_24DP[lineSpacingMode] ?: LINE_PITCH_PX_AT_24DP.getValue(1),
            fontSizeDp = fontSizeDp,
            density = density
        )

    /** 行距档 → 段间额外间距（px）。 */
    fun paragraphGapPx(fontSizeDp: Int, lineSpacingMode: Int, density: Float): Int =
        scaleFrom24(
            referencePx = PARAGRAPH_GAP_PX_AT_24DP[lineSpacingMode] ?: PARAGRAPH_GAP_PX_AT_24DP.getValue(1),
            fontSizeDp = fontSizeDp,
            density = density
        )

    /** 页边距档 → dp（非法档位回退适中）。 */
    fun pageMarginDp(pageMarginMode: Int): Int =
        PAGE_MARGIN_DP[pageMarginMode] ?: PAGE_MARGIN_DP.getValue(DEFAULT_PAGE_MARGIN_MODE)

    /** 页边距档 → px。 */
    fun pageMarginPx(pageMarginMode: Int, density: Float): Int =
        (pageMarginDp(pageMarginMode) * density).roundToInt()

    fun topInsetPx(density: Float): Int = (TOP_BAR_HEIGHT_DP * density).roundToInt()

    fun bottomInsetPx(density: Float): Int = (BOTTOM_BAR_HEIGHT_DP * density).roundToInt()

    /** 章标题块占位高度：46px + 1.47em + 64px（参考设备口径，按密度换算）。 */
    fun titleBlockHeightPx(fontSizeDp: Int, density: Float): Int {
        val fontSizePx = (fontSizeDp * density).roundToInt()
        return (TITLE_MARGIN_TOP_REF_PX / REF_DENSITY * density).roundToInt() +
            (TITLE_FONT_EM * fontSizePx).roundToInt() +
            (TITLE_BODY_GAP_REF_PX / REF_DENSITY * density).roundToInt()
    }

    private fun scaleFrom24(referencePx: Int, fontSizeDp: Int, density: Float): Int =
        (referencePx * (fontSizeDp / 24.0) * (density / REF_DENSITY)).roundToInt()

    /**
     * 由设置 + 视口生成排版规格（纯函数，UI 与单测共用同一入口）。
     *
     * @param viewportWidthPx 屏幕宽（px）。
     * @param viewportHeightPx 屏幕高（px）。
     * @param density 屏幕密度（px/dp），参考基准 2.625。
     * @param topInsetPx 内容盒顶部（默认顶栏高 44.2dp）。
     * @param bottomInsetPx 内容盒底部（默认底栏高 37dp）。
     */
    fun spec(
        settings: ReaderSettings,
        viewportWidthPx: Int,
        viewportHeightPx: Int,
        density: Float,
        topInsetPx: Int = ReaderTypography.topInsetPx(density),
        bottomInsetPx: Int = ReaderTypography.bottomInsetPx(density)
    ): ReaderLayoutSpec = ReaderLayoutSpec(
        fontSizeDp = settings.fontSizeDp,
        fontFamilyKey = settings.fontName,
        lineSpacingMode = settings.lineSpacingMode,
        pageMarginMode = settings.pageMarginMode,
        viewportWidthPx = viewportWidthPx,
        viewportHeightPx = viewportHeightPx,
        density = density,
        topInsetPx = topInsetPx,
        bottomInsetPx = bottomInsetPx
    )
}

/**
 * 一次排版所需的全部几何常量（不可变快照）。
 *
 * 主题 `themeId` **不进入本规格**：7 档主题只换颜色不重排（`reader-engine-design.md §1.3`），
 * 因此换主题不触发 `layoutFingerprint` 变化。
 */
data class ReaderLayoutSpec(
    val fontSizeDp: Int,
    val fontFamilyKey: String,
    val lineSpacingMode: Int,
    val pageMarginMode: Int,
    val viewportWidthPx: Int,
    val viewportHeightPx: Int,
    val density: Float,
    val topInsetPx: Int,
    val bottomInsetPx: Int
) {
    /** 字号 px（24dp @420dpi = 63px）。 */
    val fontSizePx: Int = (fontSizeDp * density).roundToInt()

    /** 行盒 pitch（px）。 */
    val linePitchPx: Int = ReaderTypography.linePitchPx(fontSizeDp, lineSpacingMode, density)

    /** 段间额外间距（px）。 */
    val paragraphGapPx: Int = ReaderTypography.paragraphGapPx(fontSizeDp, lineSpacingMode, density)

    /** 正文左右墨迹边距（px）。 */
    val marginPx: Int = ReaderTypography.pageMarginPx(pageMarginMode, density)

    /** 内容盒宽（px）。24dp 边距 / 1080 宽下 = 954px。 */
    val contentWidthPx: Int = viewportWidthPx - 2 * marginPx

    /** 内容盒高（px）。1080×2400 下 = 2400 − 116 − 97 = 2187px。 */
    val contentHeightPx: Int = viewportHeightPx - topInsetPx - bottomInsetPx

    /** 首行缩进 2em（px）。 */
    val firstLineIndentPx: Int = 2 * fontSizePx

    /** 章标题块占位高度（px）。 */
    val titleBlockHeightPx: Int = ReaderTypography.titleBlockHeightPx(fontSizeDp, density)

    /** 章标题字号（px，1.47em）。 */
    val titleFontSizePx: Int = (ReaderTypography.TITLE_FONT_EM * fontSizePx).roundToInt()

    /** 章标题上间距（px）。 */
    val titleMarginTopPx: Int =
        (ReaderTypography.TITLE_MARGIN_TOP_REF_PX / ReaderTypography.REF_DENSITY * density).roundToInt()

    /** 章标题→正文间距（px）。 */
    val titleBodyGapPx: Int =
        (ReaderTypography.TITLE_BODY_GAP_REF_PX / ReaderTypography.REF_DENSITY * density).roundToInt()

    /** 排版参数指纹；只含影响断行/装页的字段（不含主题）。 */
    val layoutFingerprint: String = LayoutFingerprint.compute(
        fontSizeDp = fontSizeDp,
        fontFamilyKey = fontFamilyKey,
        lineSpacingMode = lineSpacingMode,
        pageMarginMode = pageMarginMode,
        viewportWidthPx = viewportWidthPx,
        viewportHeightPx = viewportHeightPx
    )

    /** 转成 core:util 的装页参数。 */
    fun toPaginationParams(): PaginationParams = PaginationParams(
        contentWidthPx = contentWidthPx,
        contentHeightPx = contentHeightPx,
        linePitchPx = linePitchPx,
        paragraphGapPx = paragraphGapPx,
        firstLineIndentPx = firstLineIndentPx,
        titleBlockHeightPx = titleBlockHeightPx
    )

    init {
        require(fontSizeDp > 0) { "fontSizeDp 必须 > 0" }
        require(viewportWidthPx > 0 && viewportHeightPx > 0) { "视口尺寸必须 > 0" }
        require(density > 0f) { "density 必须 > 0" }
        require(topInsetPx >= 0 && bottomInsetPx >= 0) { "内容盒 inset 不能为负" }
    }
}
