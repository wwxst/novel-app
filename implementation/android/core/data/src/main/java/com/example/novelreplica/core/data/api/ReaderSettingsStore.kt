package com.example.novelreplica.core.data.api

import com.example.novelreplica.core.model.ReaderSettings
import com.example.novelreplica.core.net.api.MockScenario
import kotlinx.coroutines.flow.StateFlow

/**
 * 阅读设置存储（`ARCHITECTURE.md §6.2`、`data-schema.md §4.1`）。
 *
 * 键名照搬原版：`reader_font_dp_size` / `reader_lib_key_line_spacing_mode` /
 * `reader_lib_theme` / `reader_lib_page_turn_mode` / `key_page_space_setting`。
 *
 * 阅读器**只通过本接口**读写设置，不直接碰 [KvStore]（避免设置 key 散落，
 * `ARCHITECTURE.md §6.4`）。
 *
 * 默认值与取值域（单测逐条断言）：
 * - 字号 24dp、19 档数组；
 * - 行距 1（[-1,2]）；
 * - 主题 2（1..7）；
 * - 翻页 2（1..5）；
 * - 页边距 0（0..4）。
 */
interface ReaderSettingsStore {
    /** 设置快照（StateFlow，UI 可订阅）。 */
    val settings: StateFlow<ReaderSettings>

    /** 键 `reader_font_dp_size`（dp）。 */
    val fontSizeDp: StateFlow<Int>

    /** 键 `reader_lib_key_line_spacing_mode`。 */
    val lineSpacingMode: StateFlow<Int>

    /** 键 `key_page_space_setting`。 */
    val pageMarginMode: StateFlow<Int>

    /** 键 `reader_lib_theme`。 */
    val themeId: StateFlow<Int>

    /** 键 `reader_lib_page_turn_mode`。 */
    val pageTurnMode: StateFlow<Int>

    /** @return 是否合法并被写入（非法值忽略，不抛异常） */
    fun setFontSizeDp(dp: Int): Boolean

    fun setFontName(name: String)

    fun setLineSpacingMode(mode: Int): Boolean

    fun setPageMarginMode(mode: Int): Boolean

    /** 同时维护日/夜两套主题键（`reader_lib_reader_day_theme` / `reader_lib_reader_dark_theme`）。 */
    fun setThemeId(themeId: Int): Boolean

    fun setPageTurnMode(mode: Int): Boolean

    fun setIntelligentTheme(enabled: Boolean)

    fun setVolumeKeyPageTurn(enabled: Boolean)

    fun setOneHandTurnPage(enabled: Boolean)

    fun setLockScreenTime(enabled: Boolean)

    /** 0=章内页/页数，2=百分比（复刻只实现 0/2，`reader-engine-design.md §2.4`）。 */
    fun setProgressType(type: Int): Boolean
}

/** 全局皮肤模式（键 `key_skin_mode`，原版实测值 `"LIGHT"`）。 */
enum class SkinMode {
    LIGHT,
    DARK;

    /** 落盘字符串（原版即大写枚举名）。 */
    fun toKey(): String = name

    companion object {
        /** 解析容错：未知值回退 [LIGHT]（坏数据不应导致启动崩溃）。 */
        fun fromKey(key: String?): SkinMode =
            if (key?.trim()?.equals("DARK", ignoreCase = true) == true) DARK else LIGHT
    }
}

/**
 * App 级设置（`app_settings.xml`，`data-schema.md §4.3`）。
 *
 * 覆盖：皮肤模式、全局字号 5 档、首启门（18+/隐私）是否已确认、mock 场景开关。
 */
interface AppSettingsStore {
    val skinMode: StateFlow<SkinMode>

    /** 全局字号档位下标（0..4，对应 `Tokens.FontScale.LEVELS`）。 */
    val fontScaleLevel: StateFlow<Int>

    /** `key_boot_gate_done`：18+ 年龄门 + 隐私协议是否已确认。 */
    val bootGateDone: StateFlow<Boolean>

    /** `key_mock_scenario`：normal/empty/error/slow（`MockScenario`）。 */
    val mockScenario: StateFlow<MockScenario>

    fun setSkinMode(mode: SkinMode)

    /** @return 是否合法并被写入（合法范围 0..4） */
    fun setFontScaleLevel(level: Int): Boolean

    fun setBootGateDone(done: Boolean)

    fun setMockScenario(scenario: MockScenario)
}
