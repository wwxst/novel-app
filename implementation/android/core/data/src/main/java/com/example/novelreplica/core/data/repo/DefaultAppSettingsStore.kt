package com.example.novelreplica.core.data.repo

import com.example.novelreplica.core.data.api.AppSettingsDefaults
import com.example.novelreplica.core.data.api.AppSettingsStore
import com.example.novelreplica.core.data.api.DataKeys
import com.example.novelreplica.core.data.api.KvStore
import com.example.novelreplica.core.data.api.SkinMode
import com.example.novelreplica.core.net.api.MockScenario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * [AppSettingsStore] 默认实现（`app_settings.xml`，`data-schema.md §4.3`）。
 *
 * 同时作为 `MockApi` 的场景开关来源（键 `key_mock_scenario`）。
 */
class DefaultAppSettingsStore(
    private val kv: KvStore
) : AppSettingsStore {

    private val _skinMode = MutableStateFlow(
        SkinMode.fromKey(kv.getString(DataKeys.SKIN_MODE, AppSettingsDefaults.SKIN_MODE))
    )
    override val skinMode: StateFlow<SkinMode> = _skinMode.asStateFlow()

    private val _fontScaleLevel = MutableStateFlow(
        kv.getInt(DataKeys.FONT_SCALE_LEVEL, AppSettingsDefaults.FONT_SCALE_LEVEL)
            .coerceIn(AppSettingsDefaults.FONT_SCALE_LEVEL_MIN, AppSettingsDefaults.FONT_SCALE_LEVEL_MAX)
    )
    override val fontScaleLevel: StateFlow<Int> = _fontScaleLevel.asStateFlow()

    private val _bootGateDone = MutableStateFlow(
        kv.getBoolean(DataKeys.BOOT_GATE_DONE, AppSettingsDefaults.BOOT_GATE_DONE)
    )
    override val bootGateDone: StateFlow<Boolean> = _bootGateDone.asStateFlow()

    private val _mockScenario = MutableStateFlow(
        MockScenario.fromKey(kv.getString(DataKeys.MOCK_SCENARIO, AppSettingsDefaults.MOCK_SCENARIO))
    )
    override val mockScenario: StateFlow<MockScenario> = _mockScenario.asStateFlow()

    override fun setSkinMode(mode: SkinMode) {
        kv.putString(DataKeys.SKIN_MODE, mode.toKey())
        _skinMode.value = mode
    }

    override fun setFontScaleLevel(level: Int): Boolean {
        if (level !in AppSettingsDefaults.FONT_SCALE_LEVEL_MIN..AppSettingsDefaults.FONT_SCALE_LEVEL_MAX) {
            return false
        }
        kv.putInt(DataKeys.FONT_SCALE_LEVEL, level)
        _fontScaleLevel.value = level
        return true
    }

    override fun setBootGateDone(done: Boolean) {
        kv.putBoolean(DataKeys.BOOT_GATE_DONE, done)
        _bootGateDone.value = done
    }

    override fun setMockScenario(scenario: MockScenario) {
        kv.putString(DataKeys.MOCK_SCENARIO, scenario.name.lowercase())
        _mockScenario.value = scenario
    }
}
