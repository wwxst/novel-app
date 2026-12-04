package com.example.novelreplica.feature.reader.model

import android.graphics.Typeface

/**
 * 字体选项（T15 设置面板"字体"项）。
 *
 * 原版字体来自服务端下发的"方正悠黑"字库（27MB，`data-models.md §2.7`），复刻不复用；
 * 这里只映射系统可用字体族。实测"字体从方正悠黑切到系统字体行位完全一致"
 * （`reader-spec.md §7.2`），因此复刻用系统字体不会改变行 pitch（行盒居中保证）。
 *
 * 已知差异：Android 标准系统字体族只有 `sans-serif` / `serif` / `monospace` / `cursive`，
 * 无独立"楷体"，`kaiti` 暂映射到 `serif` 并在 STATUS 记录差异。
 */
data class ReaderFontOption(
    /** 持久化键值（对齐原版 `reader_lib_font_name`；空串 = 系统字体）。 */
    val key: String,
    val label: String,
    /** Android `Typeface.create` 字体族名；null = 默认系统字体。 */
    val family: String?
)

object ReaderFonts {
    val OPTIONS: List<ReaderFontOption> = listOf(
        ReaderFontOption(key = "", label = "系统字体", family = null),
        ReaderFontOption(key = "heiti", label = "黑体", family = "sans-serif"),
        ReaderFontOption(key = "songti", label = "宋体", family = "serif"),
        ReaderFontOption(key = "kaiti", label = "楷体", family = "serif")
    )

    val DEFAULT: ReaderFontOption = OPTIONS.first()

    fun find(key: String): ReaderFontOption = OPTIONS.firstOrNull { it.key == key } ?: DEFAULT

    /** 正文 Typeface（粗体标题由调用方额外加 `Typeface.BOLD`）。 */
    fun typeface(key: String): Typeface {
        val family = find(key).family ?: return Typeface.DEFAULT
        return Typeface.create(family, Typeface.NORMAL)
    }

    /** 章标题 Typeface：宋体 + bold（CSS `.chapterTitle`）。 */
    fun titleTypeface(): Typeface = Typeface.create("serif", Typeface.BOLD)
}
