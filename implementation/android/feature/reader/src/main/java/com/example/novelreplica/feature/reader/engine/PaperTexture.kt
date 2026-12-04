package com.example.novelreplica.feature.reader.engine

/**
 * 阅读页背景纹理（task-23 / VS-P1-05「背景图」行的复刻等价物）。
 *
 * 原版设置面板有「背景图 4 档 + 自定义」（reader-spec §4）；复刻无位图素材管线，
 * 因此用**程序化纸纹**（纯色 / 格纹 / 横线 / 点阵）实现"4 档可选 + 自定义降级提示"：
 * - 4 档是真实的渲染差异（换纹理 → 整页 Bitmap 失效并重渲染）；
 * - 「自定义」入口明确提示"需相册图片管线，本轮未含"，不做无响应假按钮。
 *
 * 纯 Kotlin 枚举（不含 android.*），可在 JVM 单测中断言 id 映射稳定性。
 */
enum class PaperTexture(
    /** 持久化 id（写入 `reader_ui_prefs.ui_paper_texture`，不可随意改）。 */
    val id: Int,
    /** 设置面板文案。 */
    val label: String
) {
    /** 无纹理（默认，原版无背景图档）。 */
    PLAIN(0, "纯色"),

    /** 格纹（浅网格）。 */
    GRID(1, "格纹"),

    /** 横线（写字纸质感）。 */
    LINES(2, "横线"),

    /** 点阵。 */
    DOTS(3, "点阵");

    /** 是否需要在正文层绘制图案（纯色跳过）。 */
    val hasPattern: Boolean get() = this != PLAIN

    companion object {
        val ALL: List<PaperTexture> = entries

        /** 持久化 id → 枚举；非法值回退 [PLAIN]（坏数据不崩溃）。 */
        fun fromId(id: Int): PaperTexture = entries.firstOrNull { it.id == id } ?: PLAIN

        /** 面板「自定义」项（真实行为 = 明确降级提示，见类注释）。 */
        const val CUSTOM_LABEL: String = "自定义"

        /** 「自定义」的降级提示文案（UI 直接展示，无假按钮）。 */
        const val CUSTOM_UNAVAILABLE_TIP: String =
            "自定义背景图需要相册图片管线，当前 mock 版本未包含；可选上面 4 种纸纹。"
    }
}
