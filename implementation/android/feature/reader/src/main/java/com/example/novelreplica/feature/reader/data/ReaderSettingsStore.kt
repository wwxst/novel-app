package com.example.novelreplica.feature.reader.data

import android.content.Context
import com.example.novelreplica.core.model.ReaderSettings
import com.example.novelreplica.feature.reader.engine.ReaderTypography

/**
 * 阅读设置读写接口（KV 语义）。
 *
 * **TODO(T06/主控)**：`:core:data` 的 `KvStore` / `ReaderSettingsStore` 就绪后，
 * 把 [PrefsReaderSettingsStore] 换成委托实现；键名已按 `reader-mechanics.md §3` 对齐。
 */
interface ReaderSettingsStore {
    fun load(): ReaderSettings

    fun save(settings: ReaderSettings)
}

/** 阅读器默认设置（唯一真相源 = `:core:model ReaderSettings`，Q2 P1-06 已统一默认边距=1）。 */
object ReaderSettingsDefaults {
    fun create(): ReaderSettings = ReaderSettings(
        fontSizeDp = ReaderSettings.DEFAULT_FONT_SIZE_DP,
        fontName = "",
        lineSpacingMode = ReaderSettings.DEFAULT_LINE_SPACING_MODE,
        // core:model 默认 1（适中 / 24dp / 954px 内容盒）；reader 曾单独写 1，现直接同源。
        pageMarginMode = ReaderTypography.DEFAULT_PAGE_MARGIN_MODE,
        themeId = ReaderSettings.DEFAULT_THEME_ID,
        dayThemeId = ReaderSettings.DEFAULT_THEME_ID,
        darkThemeId = ReaderSettings.DEFAULT_DARK_THEME_ID,
        intelligentTheme = true,
        pageTurnMode = ReaderSettings.DEFAULT_PAGE_TURN_MODE,
        progressType = 0
    )
}

/** 内存设置存储（单测/预览用）。 */
class InMemoryReaderSettingsStore(initial: ReaderSettings = ReaderSettingsDefaults.create()) : ReaderSettingsStore {
    private var current: ReaderSettings = initial

    override fun load(): ReaderSettings = current

    override fun save(settings: ReaderSettings) {
        current = settings
    }
}

/**
 * 运行时默认设置存储：SharedPreferences（等价原版 MMKV `reader_lib_config_cache`）。
 *
 * 原版 MMKV 落盘有 0.7–1.2s 异步滞后（`reader-interactions.md §4`），复刻同步 `apply()` 即可；
 * 自测时不要把"立刻 pull 到新值"当验收条件。
 */
class PrefsReaderSettingsStore(context: Context) : ReaderSettingsStore {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): ReaderSettings {
        val defaults = ReaderSettingsDefaults.create()
        return ReaderSettings(
            fontSizeDp = prefs.getInt(KEY_FONT_SIZE, defaults.fontSizeDp)
                .takeIf { ReaderSettings.isValidFontSize(it) } ?: defaults.fontSizeDp,
            fontName = prefs.getString(KEY_FONT_NAME, defaults.fontName) ?: defaults.fontName,
            lineSpacingMode = prefs.getInt(KEY_LINE_SPACING_MODE, defaults.lineSpacingMode)
                .takeIf { ReaderSettings.isValidLineSpacingMode(it) } ?: defaults.lineSpacingMode,
            pageMarginMode = prefs.getInt(KEY_PAGE_MARGIN_MODE, defaults.pageMarginMode)
                .takeIf { it in 0..4 } ?: defaults.pageMarginMode,
            localLineSpace = prefs.getFloat(KEY_LOCAL_LINE_SPACE, defaults.localLineSpace),
            localParagraphSpace = prefs.getFloat(KEY_LOCAL_PARA_SPACE, defaults.localParagraphSpace),
            themeId = prefs.getInt(KEY_THEME_ID, defaults.themeId)
                .takeIf { ReaderSettings.isValidThemeId(it) } ?: defaults.themeId,
            dayThemeId = prefs.getInt(KEY_DAY_THEME_ID, defaults.dayThemeId)
                .takeIf { ReaderSettings.isValidThemeId(it) } ?: defaults.dayThemeId,
            darkThemeId = prefs.getInt(KEY_DARK_THEME_ID, defaults.darkThemeId)
                .takeIf { ReaderSettings.isValidThemeId(it) } ?: defaults.darkThemeId,
            intelligentTheme = prefs.getBoolean(KEY_INTELLIGENT_THEME, defaults.intelligentTheme),
            pageTurnMode = prefs.getInt(KEY_PAGE_TURN_MODE, defaults.pageTurnMode)
                .takeIf { ReaderSettings.isValidPageTurnMode(it) } ?: defaults.pageTurnMode,
            volumeKeyPageTurn = prefs.getBoolean(KEY_VOLUME_KEY_TURN, defaults.volumeKeyPageTurn),
            oneHandTurnPage = prefs.getBoolean(KEY_ONE_HAND_TURN, defaults.oneHandTurnPage),
            lockScreenTime = prefs.getBoolean(KEY_LOCK_SCREEN_TIME, defaults.lockScreenTime),
            progressType = prefs.getInt(KEY_PROGRESS_TYPE, defaults.progressType)
        )
    }

    override fun save(settings: ReaderSettings) {
        prefs.edit()
            .putInt(KEY_FONT_SIZE, settings.fontSizeDp)
            .putString(KEY_FONT_NAME, settings.fontName)
            .putInt(KEY_LINE_SPACING_MODE, settings.lineSpacingMode)
            .putInt(KEY_PAGE_MARGIN_MODE, settings.pageMarginMode)
            .putFloat(KEY_LOCAL_LINE_SPACE, settings.localLineSpace)
            .putFloat(KEY_LOCAL_PARA_SPACE, settings.localParagraphSpace)
            .putInt(KEY_THEME_ID, settings.themeId)
            .putInt(KEY_DAY_THEME_ID, settings.dayThemeId)
            .putInt(KEY_DARK_THEME_ID, settings.darkThemeId)
            .putBoolean(KEY_INTELLIGENT_THEME, settings.intelligentTheme)
            .putInt(KEY_PAGE_TURN_MODE, settings.pageTurnMode)
            .putBoolean(KEY_VOLUME_KEY_TURN, settings.volumeKeyPageTurn)
            .putBoolean(KEY_ONE_HAND_TURN, settings.oneHandTurnPage)
            .putBoolean(KEY_LOCK_SCREEN_TIME, settings.lockScreenTime)
            .putInt(KEY_PROGRESS_TYPE, settings.progressType)
            .apply()
    }

    companion object {
        const val PREFS_NAME: String = "reader_settings"

        // 键名对齐 reader-mechanics.md §3 / data-schema.md §4.1。
        const val KEY_FONT_SIZE: String = "reader_font_dp_size"
        const val KEY_FONT_NAME: String = "reader_lib_font_name"
        const val KEY_LINE_SPACING_MODE: String = "reader_lib_key_line_spacing_mode"
        const val KEY_PAGE_MARGIN_MODE: String = "key_page_space_setting"
        const val KEY_LOCAL_LINE_SPACE: String = "key_local_line_space_setting"
        const val KEY_LOCAL_PARA_SPACE: String = "key_local_para_space_setting"
        const val KEY_THEME_ID: String = "reader_lib_theme"
        const val KEY_DAY_THEME_ID: String = "reader_lib_reader_day_theme"
        const val KEY_DARK_THEME_ID: String = "reader_lib_reader_dark_theme"
        const val KEY_INTELLIGENT_THEME: String = "key_intelligent_theme"
        const val KEY_PAGE_TURN_MODE: String = "reader_lib_page_turn_mode"
        const val KEY_VOLUME_KEY_TURN: String = "key_volume_key_page_turn"
        const val KEY_ONE_HAND_TURN: String = "key_one_hand_turn_page"
        const val KEY_LOCK_SCREEN_TIME: String = "key_lock_screen_time"
        const val KEY_PROGRESS_TYPE: String = "key_reader_progress_type"
    }
}
