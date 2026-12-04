package com.example.novelreplica.feature.reader.engine

import com.example.novelreplica.core.model.ReaderSettings
import com.example.novelreplica.core.ui.tokens.ReaderTheme
import com.example.novelreplica.feature.reader.data.ReaderSettingsDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T13 排版常量验收：24dp 四档行距 pitch / 段距、字号线性缩放、页边距 5 档、内容盒 954×2187、
 * 章标题块 203px、主题不进入排版指纹。
 */
class ReaderTypographyTest {

    private val spec24 = ReaderTestFixtures.spec()

    @Test
    fun linePitch_at24dp_matchesMeasuredTable() {
        assertEquals(113, ReaderTypography.linePitchPx(24, -1, 2.625f))
        assertEquals(129, ReaderTypography.linePitchPx(24, 0, 2.625f))
        assertEquals(138, ReaderTypography.linePitchPx(24, 1, 2.625f))
        assertEquals(153, ReaderTypography.linePitchPx(24, 2, 2.625f))
    }

    @Test
    fun paragraphGap_at24dp_matchesMeasuredTable() {
        assertEquals(41, ReaderTypography.paragraphGapPx(24, -1, 2.625f))
        assertEquals(49, ReaderTypography.paragraphGapPx(24, 0, 2.625f))
        assertEquals(50, ReaderTypography.paragraphGapPx(24, 1, 2.625f))
        assertEquals(63, ReaderTypography.paragraphGapPx(24, 2, 2.625f))
    }

    @Test
    fun linePitch_scalesLinearlyWithFontSize() {
        // 24dp→138；20dp→115；32dp→184（round(153×32/24)=204；这里验证中档）
        assertEquals(115, ReaderTypography.linePitchPx(20, 1, 2.625f))
        assertEquals(184, ReaderTypography.linePitchPx(32, 1, 2.625f))
        // 极值档（Q2 P1-02：替换原来的同义反复 `184*20/32==115`，改为真实查表断言）。
        assertEquals(75, ReaderTypography.linePitchPx(13, 1, 2.625f)) // round(138×13/24)=74.75→75
        assertEquals(253, ReaderTypography.linePitchPx(44, 1, 2.625f)) // round(138×44/24)=253
        assertEquals(230, ReaderTypography.linePitchPx(40, 1, 2.625f)) // round(138×40/24)=230
    }

    @Test
    fun pageMarginDefault_isSingleSourceOfTruth() {
        // Q2 P1-06：core:model ↔ feature:reader 默认值与映射表必须完全同源。
        assertEquals(1, ReaderSettings.DEFAULT_PAGE_MARGIN_MODE)
        assertEquals(ReaderSettings.DEFAULT_PAGE_MARGIN_MODE, ReaderTypography.DEFAULT_PAGE_MARGIN_MODE)
        assertEquals(ReaderSettings.PAGE_MARGIN_INK_DP, ReaderTypography.PAGE_MARGIN_DP)
        assertEquals(1, ReaderSettingsDefaults.create().pageMarginMode)
        // 默认档 = 24dp = 63px @420dpi（内容盒 954px 的前提）。
        assertEquals(63, ReaderTypography.pageMarginPx(ReaderSettingsDefaults.create().pageMarginMode, 2.625f))
    }

    @Test
    fun pageMargins_fiveModes_useMeasuredInkDp() {
        // UI 顺序：小20 / 适中24 / 较大28 / 大32 / 智能(按适中)
        assertEquals(20, ReaderTypography.pageMarginDp(0))
        assertEquals(24, ReaderTypography.pageMarginDp(1))
        assertEquals(28, ReaderTypography.pageMarginDp(2))
        assertEquals(32, ReaderTypography.pageMarginDp(3))
        assertEquals(24, ReaderTypography.pageMarginDp(4))
        // 默认设置 = 适中（24dp = 63px @420dpi）
        assertEquals(63, spec24.marginPx)
        assertEquals(63, ReaderTypography.pageMarginPx(1, 2.625f))
        // 边距极值 20/32dp（Q2 P1-02 补充）：内容盒宽度随之变化
        assertEquals(20, ReaderTypography.pageMarginDp(0))
        assertEquals(32, ReaderTypography.pageMarginDp(3))
        assertEquals(1080 - 2 * 53, ReaderTestFixtures.spec(ReaderSettingsDefaults.create().copy(pageMarginMode = 0)).contentWidthPx)
        assertEquals(1080 - 2 * 84, ReaderTestFixtures.spec(ReaderSettingsDefaults.create().copy(pageMarginMode = 3)).contentWidthPx)
    }

    @Test
    fun contentBox_atDefaultSettings_is954x2187() {
        assertEquals(954, spec24.contentWidthPx)
        assertEquals(2187, spec24.contentHeightPx)
        assertEquals(116, spec24.topInsetPx)
        assertEquals(97, spec24.bottomInsetPx)
        assertEquals(63, spec24.fontSizePx)
        assertEquals(126, spec24.firstLineIndentPx)
    }

    @Test
    fun titleBlockHeight_at24dp_matchesMeasured67pxInk() {
        // task-23 / VS-P2-07 实测重标定：27（上间距）+ 1.10×63(≈69) + 90（标题→正文）= 186。
        // 目标：标题 ink 高 67px（原 1.47em 得到 90px，+34%）。
        assertEquals(186, spec24.titleBlockHeightPx)
        assertEquals(69, spec24.titleFontSizePx)
        assertEquals(27, spec24.titleMarginTopPx)
        assertEquals(90, spec24.titleBodyGapPx)
        // ink 高换算：复刻 90px ink @ 93px 字号 ⇒ 字号 69px 的 ink ≈ 67px（±2px 容差）。
        val inkRatio = 90f / 93f
        val predictedInk = spec24.titleFontSizePx * inkRatio
        assertTrue("章标题 ink 应回到 67px±2（实际 $predictedInk）", predictedInk in 65f..69f)
    }

    @Test
    fun themeChange_doesNotChangeLayoutFingerprint() {
        val day = ReaderSettingsDefaults.create().copy(themeId = 2)
        val night = day.copy(themeId = 5)
        val specDay = ReaderTestFixtures.spec(day)
        val specNight = ReaderTestFixtures.spec(night)
        assertEquals(specDay.layoutFingerprint, specNight.layoutFingerprint)
        assertNotEquals(
            ReaderTheme.palette(day.themeId).background,
            ReaderTheme.palette(night.themeId).background
        )
    }

    @Test
    fun fontSizeChange_changesFingerprint() {
        val base = ReaderSettingsDefaults.create()
        val larger = base.copy(fontSizeDp = 28)
        assertNotEquals(
            ReaderTestFixtures.spec(base).layoutFingerprint,
            ReaderTestFixtures.spec(larger).layoutFingerprint
        )
    }

    @Test
    fun fontSteps_are19HardcodedDpValues() {
        assertEquals(19, ReaderSettings.FONT_SIZE_STEPS_DP.size)
        assertEquals(13, ReaderSettings.FONT_SIZE_STEPS_DP.first())
        assertEquals(44, ReaderSettings.FONT_SIZE_STEPS_DP.last())
        assertTrue(ReaderSettings.isValidFontSize(24))
        assertTrue(!ReaderSettings.isValidFontSize(14))
    }
}
