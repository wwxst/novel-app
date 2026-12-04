package com.example.novelreplica

import com.example.novelreplica.shell.ShellFragmentResolver
import com.example.novelreplica.shell.nav.ActivityNames
import com.example.novelreplica.shell.nav.ShellTab
import com.example.novelreplica.shell.nav.ShellTabs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * **Q2 P1-05 回归：反射装配不得静默降级。**
 *
 * 此前的契约测试只断言"类名字面量 == 字面量"，从不验证类真的存在；FQN 打错、
 * 模块未依赖、构造抛异常三种情况都会"构建绿 + 测试绿 + 运行显示占位页"。
 *
 * 本测试在 `:app` 的真实 classpath 上逐个断言：
 * 1. 4 个 Tab 的冻结 FQN 都能 `Class.forName` 且 `ShellFragmentResolver.resolve(tab) != null`；
 * 2. 二级页面 Activity（阅读器/详情/搜索/榜单/设置）的冻结 FQN 都能解析；
 * 3. `MainActivity` 自身可加载（launcher 入口）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShellAssemblyTest {

    @Test
    fun fourTabs_resolveToRealFragments() {
        ShellTabs.all(includeCategory = true).forEach { tab ->
            val names = ShellFragmentResolver.fragmentClassNames(tab)
            assertFalse("tab=$tab 必须有候选 FQN", names.isEmpty())
            // 先断言类真的存在（比 resolve 更早失败、信息更准确）。
            assertNotNull(
                "tab=$tab 的冻结 FQN 在 :app classpath 上不存在：$names",
                names.firstNotNullOfOrNull { runCatching { Class.forName(it) }.getOrNull() }
            )
            val fragment = ShellFragmentResolver.resolve(tab)
            assertNotNull("tab=$tab 反射装配失败（会回退占位页）: $names", fragment)
        }
    }

    @Test
    fun expectedFragmentClasses_matchFrozenContracts() {
        assertEquals(
            "com.example.novelreplica.feature.home.HomeFragment",
            ShellFragmentResolver.resolve(ShellTab.HOME)?.javaClass?.name
        )
        assertEquals(
            "com.example.novelreplica.feature.home.CategoryFragment",
            ShellFragmentResolver.resolve(ShellTab.CATEGORY)?.javaClass?.name
        )
        assertEquals(
            "com.example.novelreplica.feature.shelf.ShelfFragment",
            ShellFragmentResolver.resolve(ShellTab.SHELF)?.javaClass?.name
        )
        assertEquals(
            "com.example.novelreplica.feature.mine.MineFragment",
            ShellFragmentResolver.resolve(ShellTab.MINE)?.javaClass?.name
        )
    }

    @Test
    fun secondaryActivities_resolveOnRealClasspath() {
        val expected = listOf(
            ActivityNames.MAIN,
            ActivityNames.READER,
            ActivityNames.DETAIL,
            ActivityNames.SEARCH,
            ActivityNames.RANK_FULL,
            ActivityNames.SETTINGS
        )
        expected.forEach { fqn ->
            assertNotNull("二级页面类不可加载（导航会静默失败）: $fqn", ActivityNames.resolve(fqn))
        }
        assertNotNull(ActivityNames.resolveFirst(listOf(ActivityNames.READER, ActivityNames.READER_LEGACY)))
    }
}
