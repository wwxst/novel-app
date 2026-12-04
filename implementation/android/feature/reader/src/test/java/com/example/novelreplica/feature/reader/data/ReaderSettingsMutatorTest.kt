package com.example.novelreplica.feature.reader.data

import com.example.novelreplica.core.model.ReaderSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T15 设置变更器验收：A+/A− 沿 19 档数组 ±1 档、边界、限幅、日/夜切换、非法值保护。
 */
class ReaderSettingsMutatorTest {

    private val base = ReaderSettingsDefaults.create()

    @Test
    fun fontSizePlusOneStep_from24to25() {
        assertEquals(25, ReaderSettingsMutator.changeFontSize(base, 1).fontSizeDp)
        assertEquals(23, ReaderSettingsMutator.changeFontSize(base, -1).fontSizeDp)
    }

    @Test
    fun fontSizeAtBoundaries_doesNotOverflow() {
        val min = base.copy(fontSizeDp = 13)
        val max = base.copy(fontSizeDp = 44)
        assertEquals(13, ReaderSettingsMutator.changeFontSize(min, -1).fontSizeDp)
        assertEquals(44, ReaderSettingsMutator.changeFontSize(max, 1).fontSizeDp)
        assertFalse(ReaderSettingsMutator.canDecreaseFontSize(min))
        assertFalse(ReaderSettingsMutator.canIncreaseFontSize(max))
        assertTrue(ReaderSettingsMutator.canIncreaseFontSize(base))
    }

    @Test
    fun invalidFontSize_isNormalisedToDefaultStep() {
        val invalid = base.copy(fontSizeDp = 14) // 不在 19 档数组内
        assertEquals(25, ReaderSettingsMutator.changeFontSize(invalid, 1).fontSizeDp)
    }

    @Test
    fun lineSpacingAndPageMargin_areClamped() {
        assertEquals(-1, ReaderSettingsMutator.setLineSpacingMode(base, -9).lineSpacingMode)
        assertEquals(2, ReaderSettingsMutator.setLineSpacingMode(base, 9).lineSpacingMode)
        assertEquals(0, ReaderSettingsMutator.setPageMarginMode(base, -2).pageMarginMode)
        assertEquals(4, ReaderSettingsMutator.setPageMarginMode(base, 7).pageMarginMode)
    }

    @Test
    fun themeAndPageTurn_invalidValuesAreIgnored() {
        val settings = base.copy(themeId = 2, pageTurnMode = 2)
        assertEquals(2, ReaderSettingsMutator.setThemeId(settings, 9).themeId)
        assertEquals(5, ReaderSettingsMutator.setThemeId(settings, 5).themeId)
        assertEquals(2, ReaderSettingsMutator.setPageTurnMode(settings, 0).pageTurnMode)
        assertEquals(4, ReaderSettingsMutator.setPageTurnMode(settings, 4).pageTurnMode)
    }

    @Test
    fun toggleDayNight_switchesBetweenDayAndDark() {
        val day = base.copy(themeId = 2, darkThemeId = 5, dayThemeId = 2)
        val night = ReaderSettingsMutator.toggleDayNight(day)
        assertEquals(5, night.themeId)
        assertEquals(2, ReaderSettingsMutator.toggleDayNight(night).themeId)
    }

    @Test
    fun unknownFontKey_fallsBackToSystemFont() {
        assertEquals("", ReaderSettingsMutator.setFontName(base, "unknown-font").fontName)
        assertEquals("songti", ReaderSettingsMutator.setFontName(base, "songti").fontName)
    }

    @Test
    fun defaults_useMeasuredValues() {
        assertEquals(24, base.fontSizeDp)
        assertEquals(1, base.lineSpacingMode)
        assertEquals(1, base.pageMarginMode) // 适中 = 24dp，见 ReaderTypography 注释
        assertEquals(2, base.themeId)
        assertEquals(2, base.pageTurnMode)
        assertTrue(ReaderSettings.isValidFontSize(base.fontSizeDp))
    }
}
