package com.example.novelreplica.shell.theme

import com.example.novelreplica.core.data.api.AppSettingsStore
import com.example.novelreplica.core.data.api.SkinMode
import com.example.novelreplica.core.net.api.MockScenario
import com.example.novelreplica.core.ui.tokens.AppSkin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ACC-005（P1）证据：`AppThemeController` 把 `key_skin_mode` 同步到全局 [AppSkin]。
 *
 * 旧实现的断点就在这里：`setSkinMode(DARK)` 只写 prefs，没有任何进程级色板变化，
 * 因此设置「深色」后首页/我的/设置仍全浅色。本测试锁定安装时与切换时的同步行为。
 */
class AppThemeControllerTest {

    @After
    fun tearDown() {
        AppSkin.setDark(false)
    }

    @Test
    fun `install syncs persisted dark mode into AppSkin`() {
        val controller = AppThemeController(FakeSettingsStore(SkinMode.DARK))
        assertTrue(controller.isDark())
        assertTrue(AppSkin.isDark())
        assertNotEquals(0xFFFFFFFF.toInt(), AppSkin.pageBackground())
    }

    @Test
    fun `setMode updates store and process wide palette`() {
        val store = FakeSettingsStore(SkinMode.LIGHT)
        val controller = AppThemeController(store)
        assertFalse(AppSkin.isDark())

        controller.setMode(SkinMode.DARK)
        assertEquals(SkinMode.DARK, store.skinMode.value)
        assertTrue(AppSkin.isDark())
        assertTrue("夜间主文字应浅于页面底色", luminance(AppSkin.primaryText()) > luminance(AppSkin.pageBackground()))

        controller.setMode(SkinMode.LIGHT)
        assertEquals(SkinMode.LIGHT, store.skinMode.value)
        assertFalse(AppSkin.isDark())
    }

    private fun luminance(argb: Int): Float {
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        return 0.299f * r + 0.587f * g + 0.114f * b
    }

    /** 最小 fake：只实现 AppThemeController 用到的皮肤字段。 */
    private class FakeSettingsStore(initial: SkinMode) : AppSettingsStore {
        private val skin = MutableStateFlow(initial)
        override val skinMode: StateFlow<SkinMode> = skin
        override val fontScaleLevel: MutableStateFlow<Int> = MutableStateFlow(2)
        override val bootGateDone: MutableStateFlow<Boolean> = MutableStateFlow(true)
        override val mockScenario: MutableStateFlow<MockScenario> = MutableStateFlow(MockScenario.NORMAL)

        override fun setSkinMode(mode: SkinMode) {
            skin.value = mode
        }

        override fun setFontScaleLevel(level: Int): Boolean = true

        override fun setBootGateDone(done: Boolean) = Unit

        override fun setMockScenario(scenario: MockScenario) = Unit
    }
}
