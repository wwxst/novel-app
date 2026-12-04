package com.example.novelreplica.core.data.repo

import com.example.novelreplica.core.data.api.DataKeys
import com.example.novelreplica.core.data.api.KvStore
import com.example.novelreplica.core.data.api.ReaderSettingsStore
import com.example.novelreplica.core.model.ReaderSettings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * [ReaderSettingsStore] 默认实现：SharedPreferences（`reader_settings.xml`）+ 校验。
 *
 * - 读：非法存量值一律回退到默认（坏数据不崩溃）；
 * - 写：非法值忽略并返回 false（对应原版 `q16/b.k(I)`、`q16/o.g(I)` 的档位校验）；
 * - 主题：`reader_lib_theme` 与日/夜两套键同步（`data-schema.md §4.1`）。
 */
class DefaultReaderSettingsStore(
    private val kv: KvStore,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
) : ReaderSettingsStore {

    private val _settings = MutableStateFlow(load())
    override val settings: StateFlow<ReaderSettings> = _settings.asStateFlow()

    override val fontSizeDp: StateFlow<Int> =
        _settings.map { it.fontSizeDp }.stateIn(scope, SharingStarted.Eagerly, _settings.value.fontSizeDp)

    override val lineSpacingMode: StateFlow<Int> =
        _settings.map { it.lineSpacingMode }
            .stateIn(scope, SharingStarted.Eagerly, _settings.value.lineSpacingMode)

    override val pageMarginMode: StateFlow<Int> =
        _settings.map { it.pageMarginMode }
            .stateIn(scope, SharingStarted.Eagerly, _settings.value.pageMarginMode)

    override val themeId: StateFlow<Int> =
        _settings.map { it.themeId }.stateIn(scope, SharingStarted.Eagerly, _settings.value.themeId)

    override val pageTurnMode: StateFlow<Int> =
        _settings.map { it.pageTurnMode }
            .stateIn(scope, SharingStarted.Eagerly, _settings.value.pageTurnMode)

    /** 从 KV 读取全部键（含 19 档/区间校验）。 */
    private fun load(): ReaderSettings {
        val defaults = ReaderSettings()
        val fontSize = kv.getInt(DataKeys.READER_FONT_DP_SIZE, defaults.fontSizeDp)
            .let { if (ReaderSettings.isValidFontSize(it)) it else defaults.fontSizeDp }
        val lineSpacing = kv.getInt(DataKeys.READER_LINE_SPACING_MODE, defaults.lineSpacingMode)
            .let { if (ReaderSettings.isValidLineSpacingMode(it)) it else defaults.lineSpacingMode }
        val pageMargin = kv.getInt(DataKeys.READER_PAGE_MARGIN_MODE, defaults.pageMarginMode)
            .let { if (it in 0..4) it else defaults.pageMarginMode }
        val theme = kv.getInt(DataKeys.READER_THEME, defaults.themeId)
            .let { if (ReaderSettings.isValidThemeId(it)) it else defaults.themeId }
        val dayTheme = kv.getInt(DataKeys.READER_DAY_THEME, defaults.dayThemeId)
            .let { if (ReaderSettings.isValidThemeId(it)) it else defaults.dayThemeId }
        val darkTheme = kv.getInt(DataKeys.READER_DARK_THEME, defaults.darkThemeId)
            .let { if (ReaderSettings.isValidThemeId(it)) it else defaults.darkThemeId }
        val pageTurn = kv.getInt(DataKeys.READER_PAGE_TURN_MODE, defaults.pageTurnMode)
            .let { if (ReaderSettings.isValidPageTurnMode(it)) it else defaults.pageTurnMode }
        val progressType = kv.getInt(DataKeys.READER_PROGRESS_TYPE, defaults.progressType)
            .let { if (it == 0 || it == 2) it else defaults.progressType }
        return ReaderSettings(
            fontSizeDp = fontSize,
            fontName = kv.getString(DataKeys.READER_FONT_NAME, defaults.fontName),
            lineSpacingMode = lineSpacing,
            pageMarginMode = pageMargin,
            localLineSpace = kv.getFloat(DataKeys.READER_LOCAL_LINE_SPACE, defaults.localLineSpace),
            localParagraphSpace = kv.getFloat(DataKeys.READER_LOCAL_PARAGRAPH_SPACE, defaults.localParagraphSpace),
            themeId = theme,
            dayThemeId = dayTheme,
            darkThemeId = darkTheme,
            intelligentTheme = kv.getBoolean(DataKeys.READER_INTELLIGENT_THEME, defaults.intelligentTheme),
            pageTurnMode = pageTurn,
            volumeKeyPageTurn = kv.getBoolean(DataKeys.READER_VOLUME_KEY_PAGE_TURN, defaults.volumeKeyPageTurn),
            oneHandTurnPage = kv.getBoolean(DataKeys.READER_ONE_HAND_TURN_PAGE, defaults.oneHandTurnPage),
            lockScreenTime = kv.getBoolean(DataKeys.READER_LOCK_SCREEN_TIME, defaults.lockScreenTime),
            progressType = progressType
        )
    }

    /** 全量落盘（设置项少，整体写更简单且与读对称）。 */
    private fun persist(settings: ReaderSettings) {
        kv.putInt(DataKeys.READER_FONT_DP_SIZE, settings.fontSizeDp)
        kv.putString(DataKeys.READER_FONT_NAME, settings.fontName)
        kv.putInt(DataKeys.READER_LINE_SPACING_MODE, settings.lineSpacingMode)
        kv.putInt(DataKeys.READER_PAGE_MARGIN_MODE, settings.pageMarginMode)
        kv.putFloat(DataKeys.READER_LOCAL_LINE_SPACE, settings.localLineSpace)
        kv.putFloat(DataKeys.READER_LOCAL_PARAGRAPH_SPACE, settings.localParagraphSpace)
        kv.putInt(DataKeys.READER_THEME, settings.themeId)
        kv.putInt(DataKeys.READER_DAY_THEME, settings.dayThemeId)
        kv.putInt(DataKeys.READER_DARK_THEME, settings.darkThemeId)
        kv.putBoolean(DataKeys.READER_INTELLIGENT_THEME, settings.intelligentTheme)
        kv.putInt(DataKeys.READER_PAGE_TURN_MODE, settings.pageTurnMode)
        kv.putBoolean(DataKeys.READER_VOLUME_KEY_PAGE_TURN, settings.volumeKeyPageTurn)
        kv.putBoolean(DataKeys.READER_ONE_HAND_TURN_PAGE, settings.oneHandTurnPage)
        kv.putBoolean(DataKeys.READER_LOCK_SCREEN_TIME, settings.lockScreenTime)
        kv.putInt(DataKeys.READER_PROGRESS_TYPE, settings.progressType)
    }

    private fun mutate(transform: (ReaderSettings) -> ReaderSettings) {
        val next = transform(_settings.value)
        persist(next)
        _settings.value = next
    }

    override fun setFontSizeDp(dp: Int): Boolean {
        if (!ReaderSettings.isValidFontSize(dp)) return false
        mutate { it.copy(fontSizeDp = dp) }
        return true
    }

    override fun setFontName(name: String) {
        mutate { it.copy(fontName = name) }
    }

    override fun setLineSpacingMode(mode: Int): Boolean {
        if (!ReaderSettings.isValidLineSpacingMode(mode)) return false
        mutate { it.copy(lineSpacingMode = mode) }
        return true
    }

    override fun setPageMarginMode(mode: Int): Boolean {
        if (mode !in 0..4) return false
        mutate { it.copy(pageMarginMode = mode) }
        return true
    }

    override fun setThemeId(themeId: Int): Boolean {
        if (!ReaderSettings.isValidThemeId(themeId)) return false
        val isDayTheme = themeId <= 4
        val next = if (isDayTheme) {
            _settings.value.copy(themeId = themeId, dayThemeId = themeId)
        } else {
            _settings.value.copy(themeId = themeId, darkThemeId = themeId)
        }
        persist(next)
        _settings.value = next
        return true
    }

    override fun setPageTurnMode(mode: Int): Boolean {
        if (!ReaderSettings.isValidPageTurnMode(mode)) return false
        mutate { it.copy(pageTurnMode = mode) }
        return true
    }

    override fun setIntelligentTheme(enabled: Boolean) {
        mutate { it.copy(intelligentTheme = enabled) }
    }

    override fun setVolumeKeyPageTurn(enabled: Boolean) {
        mutate { it.copy(volumeKeyPageTurn = enabled) }
    }

    override fun setOneHandTurnPage(enabled: Boolean) {
        mutate { it.copy(oneHandTurnPage = enabled) }
    }

    override fun setLockScreenTime(enabled: Boolean) {
        mutate { it.copy(lockScreenTime = enabled) }
    }

    override fun setProgressType(type: Int): Boolean {
        if (type != 0 && type != 2) return false
        mutate { it.copy(progressType = type) }
        return true
    }
}
