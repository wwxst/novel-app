package com.example.novelreplica.core.ui.tokens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T05 验收 4：`ReaderTheme.palette(1..7)` 与 reader-spec.md §4.1 的 7 组色值逐条断言。 */
class ReaderThemeTest {

    @Test
    fun hasSevenThemes_withExpectedPaperColors() {
        assertEquals(7, ReaderTheme.palettes.size)
        assertEquals(
            listOf(0xFFF6F6F6, 0xFFE8E3CE, 0xFFE4F0D8, 0xFFD8E4F0, 0xFF0E0E0E, 0xFF1A1A1A, 0xFF262626)
                .map { it.toInt() },
            ReaderTheme.palettes.map { it.background }
        )
        assertEquals(
            listOf(0xFF000000, 0xFF141000, 0xFF000000, 0xFF000000, 0xFFB7B7B7, 0xFF808080, 0xFF8C8C8C)
                .map { it.toInt() },
            ReaderTheme.palettes.map { it.text }
        )
    }

    @Test
    fun defaultTheme_isYellowWithMeasuredTokens() {
        assertEquals(2, ReaderTheme.DEFAULT_THEME_ID)
        assertEquals(5, ReaderTheme.DEFAULT_DARK_THEME_ID)
        val palette = ReaderTheme.palette(ReaderTheme.DEFAULT_THEME_ID)
        assertEquals("米黄", palette.name)
        assertEquals(0xFFE8E3CE.toInt(), palette.background)
        assertEquals(0xFF141000.toInt(), palette.text)
        assertEquals(0x66141000, palette.textSecondary)
        assertEquals(0xFFCC8114.toInt(), palette.highlight)
        assertEquals("菜单底色 = 当前纸色", palette.background, palette.menuBackground)
        assertEquals(0xFFDAD6C1.toInt(), palette.controlBackground)
        assertEquals(0xFFFAF2DE.toInt(), palette.cardBackground)
    }

    @Test
    fun highlightColors_matchMeasuredPalette() {
        assertEquals(0xFFFA6725.toInt(), ReaderTheme.palette(1).highlight)
        assertEquals(0xFFCC8114.toInt(), ReaderTheme.palette(2).highlight)
        assertEquals(0xFF65992E.toInt(), ReaderTheme.palette(3).highlight)
        assertEquals(0xFF3D85CC.toInt(), ReaderTheme.palette(4).highlight)
        assertEquals(0x99FA6725.toInt(), ReaderTheme.palette(5).highlight)
        assertEquals(0x99FA6725.toInt(), ReaderTheme.palette(6).highlight)
        assertEquals(0x99FA6725.toInt(), ReaderTheme.palette(7).highlight)
    }

    @Test
    fun invalidThemeId_fallsBackToDefault() {
        assertEquals(ReaderTheme.palette(2), ReaderTheme.palette(99))
        assertEquals(ReaderTheme.palette(2), ReaderTheme.palette(0))
    }

    @Test
    fun nightThemesAreFiveToSeven() {
        assertFalse(ReaderTheme.isNightTheme(1))
        assertFalse(ReaderTheme.isNightTheme(4))
        assertTrue(ReaderTheme.isNightTheme(5))
        assertTrue(ReaderTheme.isNightTheme(7))
    }
}
