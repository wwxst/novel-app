package com.example.novelreplica.core.data

import com.example.novelreplica.core.data.api.AppSettingsStore
import com.example.novelreplica.core.data.api.DataKeys
import com.example.novelreplica.core.data.api.ReaderSettingsStore
import com.example.novelreplica.core.data.api.SkinMode
import com.example.novelreplica.core.data.kv.InMemoryKvStore
import com.example.novelreplica.core.data.repo.DefaultAppSettingsStore
import com.example.novelreplica.core.data.repo.DefaultReaderSettingsStore
import com.example.novelreplica.core.model.ReaderSettings
import com.example.novelreplica.core.net.api.MockScenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 阅读设置默认值与合法域（`data-schema.md §4.1`；T06 验收 3 逐条断言）。 */
class ReaderSettingsStoreTest {

    private fun store(kv: InMemoryKvStore = InMemoryKvStore()): Pair<ReaderSettingsStore, InMemoryKvStore> =
        DefaultReaderSettingsStore(kv) to kv

    @Test
    fun `defaults match data-schema`() {
        val (store, _) = store()
        val settings = store.settings.value
        assertEquals(24, settings.fontSizeDp)
        assertEquals(1, settings.lineSpacingMode)
        assertEquals(2, settings.themeId)
        assertEquals(2, settings.themeId)
        assertEquals(2, settings.pageTurnMode)
        // Q2 P1-06：默认页边距统一为 1（适中 / 24dp），与 feature:reader 同源。
        assertEquals(ReaderSettings.DEFAULT_PAGE_MARGIN_MODE, settings.pageMarginMode)
        assertEquals(1, settings.pageMarginMode)
        assertEquals(2, settings.dayThemeId)
        assertEquals(5, settings.darkThemeId)
        assertTrue(settings.intelligentTheme)
        assertEquals(0, settings.progressType)
    }

    @Test
    fun `font size accepts only the 19 documented steps`() {
        val (store, kv) = store()
        assertTrue(store.setFontSizeDp(27))
        assertEquals(27, store.settings.value.fontSizeDp)
        assertEquals(27, kv.getInt(DataKeys.READER_FONT_DP_SIZE, 0))
        // 14 不在 19 档数组（13,15,17,18,19,20,21,...）内。
        assertFalse(store.setFontSizeDp(14))
        assertEquals(27, store.settings.value.fontSizeDp)
        assertTrue(store.setFontSizeDp(44))
        assertFalse(store.setFontSizeDp(45))
    }

    @Test
    fun `line spacing and page margin ranges`() {
        val (store, _) = store()
        assertTrue(store.setLineSpacingMode(-1))
        assertTrue(store.setLineSpacingMode(2))
        assertFalse(store.setLineSpacingMode(3))
        assertEquals(2, store.settings.value.lineSpacingMode)
        assertTrue(store.setPageMarginMode(4))
        assertFalse(store.setPageMarginMode(5))
        assertEquals(4, store.settings.value.pageMarginMode)
    }

    @Test
    fun `theme keeps day and dark keys separated`() {
        val (store, kv) = store()
        // 主题 2（日间）只改 day theme
        assertTrue(store.setThemeId(2))
        assertEquals(2, kv.getInt(DataKeys.READER_DAY_THEME, 0))
        assertEquals(5, kv.getInt(DataKeys.READER_DARK_THEME, 0))
        // 主题 7（夜间）只改 dark theme
        assertTrue(store.setThemeId(7))
        assertEquals(7, kv.getInt(DataKeys.READER_DARK_THEME, 0))
        assertEquals(2, kv.getInt(DataKeys.READER_DAY_THEME, 0))
        assertFalse(store.setThemeId(8))
        assertFalse(store.setThemeId(0))
    }

    @Test
    fun `page turn mode and progress type validation`() {
        val (store, kv) = store()
        assertTrue(store.setPageTurnMode(1))
        assertTrue(store.setPageTurnMode(5))
        assertFalse(store.setPageTurnMode(6))
        assertEquals(5, kv.getInt(DataKeys.READER_PAGE_TURN_MODE, 0))
        assertTrue(store.setProgressType(2))
        assertFalse(store.setProgressType(1))
        assertEquals(2, store.settings.value.progressType)
    }

    @Test
    fun `booleans persist with original key names`() {
        val (store, kv) = store()
        store.setVolumeKeyPageTurn(true)
        store.setOneHandTurnPage(true)
        store.setLockScreenTime(true)
        store.setIntelligentTheme(false)
        assertTrue(kv.getBoolean(DataKeys.READER_VOLUME_KEY_PAGE_TURN, false))
        assertTrue(kv.getBoolean(DataKeys.READER_ONE_HAND_TURN_PAGE, false))
        assertTrue(kv.getBoolean(DataKeys.READER_LOCK_SCREEN_TIME, false))
        assertFalse(kv.getBoolean(DataKeys.READER_INTELLIGENT_THEME, true))
    }

    @Test
    fun `existing persisted values are restored`() {
        val kv = InMemoryKvStore(
            mapOf(
                DataKeys.READER_FONT_DP_SIZE to 32,
                DataKeys.READER_LINE_SPACING_MODE to -1,
                DataKeys.READER_THEME to 7,
                DataKeys.READER_PAGE_TURN_MODE to 4,
                DataKeys.READER_PAGE_MARGIN_MODE to 3
            )
        )
        val store = DefaultReaderSettingsStore(kv)
        val settings = store.settings.value
        assertEquals(32, settings.fontSizeDp)
        assertEquals(-1, settings.lineSpacingMode)
        assertEquals(7, settings.themeId)
        assertEquals(4, settings.pageTurnMode)
        assertEquals(3, settings.pageMarginMode)
        // 与 ReaderSettings 的档位数组一致（跨模块断言）。
        assertTrue(ReaderSettings.isValidFontSize(settings.fontSizeDp))
        assertTrue(ReaderSettings.isValidLineSpacingMode(settings.lineSpacingMode))
        assertTrue(ReaderSettings.isValidPageTurnMode(settings.pageTurnMode))
    }

    @Test
    fun `invalid persisted values fall back to defaults`() {
        val kv = InMemoryKvStore(
            mapOf(
                DataKeys.READER_FONT_DP_SIZE to 99,
                DataKeys.READER_THEME to 42,
                DataKeys.READER_PAGE_TURN_MODE to 0,
                DataKeys.READER_PAGE_MARGIN_MODE to 9,
                DataKeys.READER_PROGRESS_TYPE to 1
            )
        )
        val store = DefaultReaderSettingsStore(kv)
        val settings = store.settings.value
        assertEquals(24, settings.fontSizeDp)
        assertEquals(2, settings.themeId)
        assertEquals(2, settings.pageTurnMode)
        // 非法页边距回退到默认档 1（适中 24dp），Q2 P1-06。
        assertEquals(1, settings.pageMarginMode)
        assertEquals(0, settings.progressType)
    }
}

/** App 设置（`app_settings.xml`）：皮肤/字号档/首启门/mock 场景。 */
class AppSettingsStoreTest {

    @Test
    fun `defaults`() {
        val store: AppSettingsStore = DefaultAppSettingsStore(InMemoryKvStore())
        assertEquals(SkinMode.LIGHT, store.skinMode.value)
        assertEquals(2, store.fontScaleLevel.value)
        assertFalse(store.bootGateDone.value)
        assertEquals(MockScenario.NORMAL, store.mockScenario.value)
    }

    @Test
    fun `persists skin font scale boot gate and mock scenario`() {
        val kv = InMemoryKvStore()
        val store = DefaultAppSettingsStore(kv)
        store.setSkinMode(SkinMode.DARK)
        assertEquals(SkinMode.DARK, SkinMode.fromKey(kv.getString(DataKeys.SKIN_MODE, "")))
        assertTrue(store.setFontScaleLevel(5))
        assertFalse(store.setFontScaleLevel(6))
        assertEquals(5, kv.getInt(DataKeys.FONT_SCALE_LEVEL, -1))
        store.setBootGateDone(true)
        assertTrue(kv.getBoolean(DataKeys.BOOT_GATE_DONE, false))
        store.setMockScenario(MockScenario.EMPTY)
        assertEquals(MockScenario.EMPTY, MockScenario.fromKey(kv.getString(DataKeys.MOCK_SCENARIO, "")))
        assertEquals(MockScenario.EMPTY, store.mockScenario.value)
    }
}
