package com.example.novelreplica.shell

import android.util.Log
import androidx.fragment.app.Fragment
import com.example.novelreplica.shell.nav.ShellTab

/**
 * Tab 内容 Fragment 解析器（T07）。
 *
 * `:app-shell` 不能依赖 `:feature:*`（依赖方向硬约束，`ARCHITECTURE.md §3.1`），
 * 因此按**冻结类名反射**查找 feature 的 Fragment；并行开发期间类不存在时返回 null，
 * 由 [MainActivity] 退回 [PlaceholderFragment]（构建不阻塞、运行不崩溃）。
 *
 * **Q2 P1-05 修复**：解析失败不再"静默"——每个候选类失败都 `Log.e`（含 FQN 与异常），
 * 并由 `:app` 的 `ShellAssemblyTest` 断言 4 个 Tab 的真实类都能 resolve 成功，
 * 避免"构建绿 + 显示占位页"被当成验收通过。
 *
 * 冻结类名（feature 组按此实现即可被自动装配）：
 * - 书城：`com.example.novelreplica.feature.home.HomeFragment`
 * - 分类：`com.example.novelreplica.feature.home.CategoryFragment`（无则占位）
 * - 书架：`com.example.novelreplica.feature.shelf.ShelfFragment`
 * - 我的：`com.example.novelreplica.feature.mine.MineFragment`
 */
object ShellFragmentResolver {

    private const val TAG: String = "ShellFragmentResolver"

    /** 每个 Tab 的候选类名（按优先级）。 */
    fun fragmentClassNames(tab: ShellTab): List<String> = when (tab) {
        ShellTab.HOME -> listOf("com.example.novelreplica.feature.home.HomeFragment")
        ShellTab.CATEGORY -> listOf(
            "com.example.novelreplica.feature.home.CategoryFragment",
            "com.example.novelreplica.feature.home.ChannelFragment"
        )
        ShellTab.SHELF -> listOf("com.example.novelreplica.feature.shelf.ShelfFragment")
        ShellTab.MINE -> listOf("com.example.novelreplica.feature.mine.MineFragment")
    }

    /** 查找并实例化；找到第一个可用类即返回，全部不可用返回 null（并记录每个失败原因）。 */
    fun resolve(
        tab: ShellTab,
        classLoader: ClassLoader? = ShellFragmentResolver::class.java.classLoader
    ): Fragment? {
        fragmentClassNames(tab).forEach { className ->
            val result = runCatching {
                Class.forName(className, true, classLoader)
                    .getDeclaredConstructor()
                    .newInstance() as? Fragment
            }
            val fragment = result.getOrNull()
            if (fragment != null) return fragment
            val cause = result.exceptionOrNull()
            // 响亮降级：FQN / tab / 根因全部落日志（验收排障时不必再猜）。
            Log.e(TAG, "Tab 内容 Fragment 反射装配失败: tab=$tab, class=$className", cause)
        }
        return null
    }

    /** 某 Tab 是否已有可用的 feature Fragment（STATUS/诊断/验收测试用）。 */
    fun isAvailable(tab: ShellTab): Boolean = resolve(tab) != null
}
