package com.example.novelreplica.feature.detail.model

import kotlin.math.roundToInt

/**
 * 详情扉页右上「听书」胶囊几何（task-38 / P19，VS-P2-05 / B-07 收口）。
 *
 * 证据：原版 **028-detail-top**（1080×2400@420dpi）对 `#FAF2DE` 胶囊填充做精确色掩码：
 * 填充 bbox `(911,70)–(1016,139)` → **106×70px = 40.4×26.7dp**，距顶 **70px=26.7dp**、
 * 距右 **1080−1017=63px=24dp**（沉浸态，内容自 y=0 起）。
 *
 * 复刻 WAVE2 初版为 WRAP_CONTENT（13sp 文案 + 14/5dp 内边距）+ top20dp/end20dp，
 * 设备实测 **142×75px、距顶 53px、距右 54px**（`953-fv3-detail-top` 色掩码测量）→ 偏宽 36px、
 * 偏高 5px、位置偏上偏右。本规格把尺寸/位置收敛成可单测的常量。
 *
 * 说明：WAVE2-STATUS §「未做项」写的「原版 45dp 高（y40–159）」与 028 帧实测不符
 * （119px 高无对应像素带），本轮以**可复现的帧测量**为准并在 BFIX2 中登记该口径更正。
 */
object DetailListenPillSpec {

    /** 胶囊宽 40.4dp（原版 028 实测 106px）。 */
    const val WIDTH_DP: Float = 40.4f

    /** 胶囊高 26.7dp（原版 028 实测 70px）。 */
    const val HEIGHT_DP: Float = 26.7f

    /** 距内容顶部（沉浸态 y=0）26.7dp（原版 028 实测 70px）。 */
    const val TOP_MARGIN_DP: Float = 26.7f

    /** 距右 24dp（原版 028 实测 1080−1017=63px）。 */
    const val END_MARGIN_DP: Float = 24f

    /** 文案字号 13sp（与 WAVE2 初版一致：原版文字 ink 高约 34px）。 */
    const val TEXT_SP: Float = 13f

    /** 胶囊圆角 = 高的一半（原版 028 为完整胶囊形）。 */
    fun radiusDp(): Float = HEIGHT_DP / 2f

    fun widthPx(density: Float): Int = (WIDTH_DP * density).roundToInt()

    fun heightPx(density: Float): Int = (HEIGHT_DP * density).roundToInt()

    fun topMarginPx(density: Float): Int = (TOP_MARGIN_DP * density).roundToInt()

    fun endMarginPx(density: Float): Int = (END_MARGIN_DP * density).roundToInt()
}
