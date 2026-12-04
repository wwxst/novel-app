package com.example.novelreplica.feature.reader.model

/**
 * 阅读设置面板的行契约（task-23 / VS-P1-05：设置面板信息架构对齐）。
 *
 * 原版 025 实测面板（`reader-spec.md §4`）的**主行顺序**：
 * ```
 * 亮度 + 护眼模式
 * 字号 [A- 24 A+ 字体名 ›]
 * 颜色 7 色板
 * 背景图 4 档 + 自定义
 * 翻页 5 档
 * 其他（间距设置 · 评论设置 · 更多 ›）
 * 开启自动阅读
 * 底栏三格（目录 / 夜间 / 设置）
 * ```
 * 复刻此前把"字体 / 行距 / 页边距"全部摊在主面板上（原版没有），并缺"护眼模式 /
 * 背景图 / 其他 / 自动阅读 / 底栏三格"。本枚举是该结构的**单一契约**：
 * 单测断言主行集合，防止后续维护又漂回旧结构。
 *
 * 二级行（字体 / 行距 / 页边距）收进「其他 ›」，见 [SECONDARY_ROWS]。
 */
enum class ReaderSettingRow(val label: String) {
    BRIGHTNESS("亮度"),
    EYE_CARE("护眼模式"),
    FONT_SIZE("字号"),
    COLOR("颜色"),
    BACKGROUND("背景图"),
    PAGE_TURN("翻页"),
    OTHER("其他"),
    AUTO_READ("开启自动阅读"),
    BOTTOM_BAR("目录/夜间/设置")
}

/** 设置面板结构契约。 */
object ReaderSettingsContract {

    /** 主面板行（顺序即渲染顺序）。 */
    val PRIMARY_ROWS: List<ReaderSettingRow> = listOf(
        ReaderSettingRow.BRIGHTNESS,
        ReaderSettingRow.EYE_CARE,
        ReaderSettingRow.FONT_SIZE,
        ReaderSettingRow.COLOR,
        ReaderSettingRow.BACKGROUND,
        ReaderSettingRow.PAGE_TURN,
        ReaderSettingRow.OTHER,
        ReaderSettingRow.AUTO_READ
    )

    /** 「其他」二级面板的行（原版把间距/评论/更多收在二级）。 */
    val SECONDARY_ROWS: List<String> = listOf("间距设置", "评论设置", "更多")

    /**
     * 旧版面板里被摊到主行的三项（字体 / 行距 / 页边距）。
     *
     * 任务要求"去掉原版没有的独立行（或收进其他）"：本集合用于断言它们**不再**出现在
     * 主行标签里，只作为「其他 › 间距设置」内的子项存在。
     */
    val LEGACY_TOP_LEVEL_LABELS: List<String> = listOf("字体", "行距", "页边距")

    /** 行是否必须在主面板出现。 */
    fun containsMainRow(label: String): Boolean = PRIMARY_ROWS.any { it.label == label }

    /** 「更多」二级面板可展示的开关（对应原版 MMKV 键，复刻能真实生效的先落地）。 */
    val MORE_SETTINGS: List<String> = listOf("音量键翻页", "屏幕常亮", "阅读进度：百分比")
}
