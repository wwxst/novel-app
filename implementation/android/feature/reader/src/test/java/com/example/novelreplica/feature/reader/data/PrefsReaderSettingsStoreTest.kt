package com.example.novelreplica.feature.reader.data

import android.content.Context
import com.example.novelreplica.core.model.ReaderSettings
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Robolectric（固定版本 4.13，`@Config(sdk=[34])`）验证设置 KV 持久化：
 * 默认值、A+/A− 写入回读、主题/翻页持久化、非法持久化值回退。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PrefsReaderSettingsStoreTest {

    private lateinit var context: Context
    private lateinit var store: PrefsReaderSettingsStore

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences(PrefsReaderSettingsStore.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        store = PrefsReaderSettingsStore(context)
    }

    @After
    fun tearDown() {
        context.getSharedPreferences(PrefsReaderSettingsStore.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun load_returnsMeasuredDefaults() {
        val settings = store.load()
        assertEquals(24, settings.fontSizeDp)
        assertEquals(1, settings.lineSpacingMode)
        assertEquals(1, settings.pageMarginMode)
        assertEquals(2, settings.themeId)
        assertEquals(2, settings.pageTurnMode)
    }

    @Test
    fun saveFontSize_persistsAcrossNewStoreInstance() {
        store.save(store.load().copy(fontSizeDp = 27))
        val reloaded = PrefsReaderSettingsStore(context).load()
        assertEquals(27, reloaded.fontSizeDp)
    }

    @Test
    fun saveThemeAndPageTurn_persists() {
        store.save(store.load().copy(themeId = 5, pageTurnMode = 4, lineSpacingMode = 2, pageMarginMode = 3))
        val reloaded = PrefsReaderSettingsStore(context).load()
        assertEquals(5, reloaded.themeId)
        assertEquals(4, reloaded.pageTurnMode)
        assertEquals(2, reloaded.lineSpacingMode)
        assertEquals(3, reloaded.pageMarginMode)
    }

    @Test
    fun invalidPersistedValues_fallBackToDefaults() {
        context.getSharedPreferences(PrefsReaderSettingsStore.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(PrefsReaderSettingsStore.KEY_FONT_SIZE, 14) // 不在 19 档内
            .putInt(PrefsReaderSettingsStore.KEY_THEME_ID, 99)
            .putInt(PrefsReaderSettingsStore.KEY_PAGE_TURN_MODE, 0)
            .putInt(PrefsReaderSettingsStore.KEY_LINE_SPACING_MODE, 9)
            .commit()
        val loaded = PrefsReaderSettingsStore(context).load()
        assertEquals(24, loaded.fontSizeDp)
        assertEquals(2, loaded.themeId)
        assertEquals(2, loaded.pageTurnMode)
        assertEquals(1, loaded.lineSpacingMode)
        assertTrue(ReaderSettings.isValidFontSize(loaded.fontSizeDp))
    }
}
