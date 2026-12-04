package com.example.novelreplica.feature.reader.model

import com.example.novelreplica.core.net.api.MockScenario
import com.example.novelreplica.feature.reader.ui.ReaderActivity
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * task-40 / P21 回归：阅读器 mock 场景解析（ACC-010 / B-03 阅读器错误态可达性）。
 *
 * 缺陷背景：阅读器旧实现只认启动 Intent 的 `mock_scenario` extra，不读
 * `app_settings.key_mock_scenario`；而首页/书架/搜索都读后者。于是用项目既有的
 * `key_mock_scenario=error` 故障注入方式无法让阅读器进入错误态（P20 §8-1 无法复测）。
 */
class ReaderMockScenarioTest {

    @Test
    fun `explicit intent key wins over settings`() {
        assertEquals(
            "Intent 显式 error 必须优先于 settings 的 normal",
            MockScenario.ERROR,
            ReaderMockScenario.resolve("error", MockScenario.NORMAL)
        )
        assertEquals(
            "Intent 显式 normal 必须优先于 settings 的 error（可覆盖故障注入回到正常态）",
            MockScenario.NORMAL,
            ReaderMockScenario.resolve("normal", MockScenario.ERROR)
        )
        assertEquals(
            MockScenario.SLOW,
            ReaderMockScenario.resolve("SLOW", MockScenario.NORMAL)
        )
    }

    @Test
    fun `blank intent falls back to app settings scenario`() {
        assertEquals(MockScenario.ERROR, ReaderMockScenario.resolve(null, MockScenario.ERROR))
        assertEquals(MockScenario.EMPTY, ReaderMockScenario.resolve("", MockScenario.EMPTY))
        assertEquals(MockScenario.SLOW, ReaderMockScenario.resolve("   ", MockScenario.SLOW))
    }

    @Test
    fun `no scenario anywhere falls back to normal`() {
        assertEquals(MockScenario.NORMAL, ReaderMockScenario.resolve(null, null))
        assertEquals(MockScenario.NORMAL, ReaderMockScenario.resolve("", null))
    }

    @Test
    fun `intent extra key stays in sync with ReaderActivity`() {
        assertEquals(ReaderActivity.EXTRA_MOCK_SCENARIO, ReaderMockScenario.EXTRA_KEY)
    }
}
