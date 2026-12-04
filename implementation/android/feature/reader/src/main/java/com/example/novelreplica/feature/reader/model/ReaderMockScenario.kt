package com.example.novelreplica.feature.reader.model

import com.example.novelreplica.core.net.api.MockScenario

/**
 * 阅读器 mock 场景解析（task-40 / P21，ACC-010 / B-03 阅读器错误态可达性）。
 *
 * 背景：阅读器此前**只**读启动 Intent 的 `mock_scenario` extra（`ReaderActivity.EXTRA_MOCK_SCENARIO`），
 * 而首页/书架/搜索走 `app_settings.key_mock_scenario`（`MockScenario`）。两条口径不一致导致：
 * 用项目既有的 `key_mock_scenario=error` 故障注入方式**无法**让阅读器进入错误态，
 * 阅读器错误页只能靠 `am start --es mock_scenario error` 这种特殊启动方式触达，
 * 验收时（`tests/final-verdict-v3.md §8-1`）无法在正常 App 会话内复测。
 *
 * 现约定：
 * - Intent 显式给了 `mock_scenario` → **以 Intent 为准**（`am start` 单测/截图注入路径不变）；
 * - 否则回落到 `app_settings.key_mock_scenario`（与首页/书架/搜索同一开关）；
 * - 两者皆无 → `normal`。
 */
object ReaderMockScenario {

    /** Intent extra 的 key（与 [com.example.novelreplica.feature.reader.ui.ReaderActivity.EXTRA_MOCK_SCENARIO] 同值）。 */
    const val EXTRA_KEY: String = "mock_scenario"

    /**
     * 解析最终场景。
     *
     * @param intentKey 启动 Intent 的 `mock_scenario` 值（null/空白 = 未指定）
     * @param settingsScenario `app_settings.key_mock_scenario` 当前值（null = 数据层未装配）
     */
    fun resolve(intentKey: String?, settingsScenario: MockScenario?): MockScenario {
        if (!intentKey.isNullOrBlank()) return MockScenario.fromKey(intentKey)
        return settingsScenario ?: MockScenario.NORMAL
    }
}
