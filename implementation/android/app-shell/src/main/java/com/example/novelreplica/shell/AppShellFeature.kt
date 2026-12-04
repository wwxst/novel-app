package com.example.novelreplica.shell

/**
 * :app-shell 模块入口标记（Wave 0）。
 *
 * 依赖方向（ARCHITECTURE.md §3.1）：app-shell → core:ui / core:data / core:net / core:model / core:util；
 * 实现 `ReplicaNavigator`、`AppThemeController`、`FontScaleController`、`BootGate` 的任务是 T07。
 */
object AppShellFeature {
    const val MODULE_ID: String = "app-shell"
    const val WAVE1_TASK: String = "T07"
}
