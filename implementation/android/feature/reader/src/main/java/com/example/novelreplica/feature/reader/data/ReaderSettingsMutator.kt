package com.example.novelreplica.feature.reader.data

import com.example.novelreplica.core.model.ReaderSettings
import com.example.novelreplica.feature.reader.model.ReaderFonts

/**
 * 阅读设置的纯函数变更器（T15）：所有 UI 操作都走这里，保证取值范围与实测一致。
 *
 * - 字号：沿 19 档硬编码数组移动（A+/A− 每次 ±1 档，实测 24→25→26→27）；
 * - 行距：[-1,2] 限幅；页边距：0..4；主题：1..7；翻页：1..5。
 *
 * 依据 `reader-spec.md §4.3/§4.4`、`reader-mechanics.md §3.1/§3.2`。
 */
object ReaderSettingsMutator {

    /** 字号 ±一档；到边界时原样返回（调用方据此置灰按钮）。 */
    fun changeFontSize(settings: ReaderSettings, delta: Int): ReaderSettings {
        if (delta == 0) return settings
        val steps = ReaderSettings.FONT_SIZE_STEPS_DP
        val index = steps.indexOf(settings.fontSizeDp).let { if (it < 0) steps.indexOf(ReaderSettings.DEFAULT_FONT_SIZE_DP) else it }
        val nextIndex = (index + delta).coerceIn(0, steps.lastIndex)
        return settings.copy(fontSizeDp = steps[nextIndex])
    }

    fun canDecreaseFontSize(settings: ReaderSettings): Boolean =
        ReaderSettings.FONT_SIZE_STEPS_DP.indexOf(settings.fontSizeDp) > 0

    fun canIncreaseFontSize(settings: ReaderSettings): Boolean {
        val index = ReaderSettings.FONT_SIZE_STEPS_DP.indexOf(settings.fontSizeDp)
        return index in 0 until ReaderSettings.FONT_SIZE_STEPS_DP.lastIndex
    }

    fun setLineSpacingMode(settings: ReaderSettings, mode: Int): ReaderSettings =
        settings.copy(lineSpacingMode = mode.coerceIn(-1, 2))

    fun setPageMarginMode(settings: ReaderSettings, mode: Int): ReaderSettings =
        settings.copy(pageMarginMode = mode.coerceIn(0, 4))

    fun setThemeId(settings: ReaderSettings, themeId: Int): ReaderSettings =
        settings.copy(themeId = if (ReaderSettings.isValidThemeId(themeId)) themeId else settings.themeId)

    /** 菜单"夜间"三格：日间 1..4 与夜间 5..7 互切（实测默认夜间 5，G 组观测 dark=7）。 */
    fun toggleDayNight(settings: ReaderSettings): ReaderSettings =
        settings.copy(
            themeId = if (settings.themeId in 1..4) settings.darkThemeId else settings.dayThemeId
        )

    fun setPageTurnMode(settings: ReaderSettings, mode: Int): ReaderSettings =
        settings.copy(pageTurnMode = if (ReaderSettings.isValidPageTurnMode(mode)) mode else settings.pageTurnMode)

    fun setFontName(settings: ReaderSettings, fontName: String): ReaderSettings {
        val option = ReaderFonts.find(fontName)
        return settings.copy(fontName = option.key)
    }

    fun setIntelligentTheme(settings: ReaderSettings, follow: Boolean): ReaderSettings =
        settings.copy(intelligentTheme = follow)

    fun setProgressType(settings: ReaderSettings, type: Int): ReaderSettings =
        settings.copy(progressType = if (type == 2) 2 else 0)
}
