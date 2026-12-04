package com.example.novelreplica.shell.boot

import android.app.Activity
import androidx.appcompat.app.AlertDialog
import com.example.novelreplica.core.data.api.AppSettingsStore
import com.example.novelreplica.shell.R

/**
 * 启动链（T07 验收 6）：18+ 年龄门 → 隐私协议。
 *
 * 与原版的差异（`ARCHITECTURE.md §2.2`）：
 * - 原版是「系统通知权限 → 18+ → 隐私 → 兴趣选择」四段；复刻**不请求通知权限**、
 *   不做兴趣选择，只保留 18+ 与隐私两段（纯本地、可还原首启链）；
 * - 文案来自 `feature-map.md §1` 串池实测：「本服务仅面向年满18岁的用户，请确认您已满18岁」
 *   与「以下是个人信息保护指引：」；
 * - 确认状态写 `app_settings.key_boot_gate_done`，之后冷启动不再弹出。
 */
class BootGate(
    private val appSettings: AppSettingsStore
) {

    /** 首启（或未确认）时展示两段弹窗；已确认则什么都不做。 */
    fun maybeShow(activity: Activity) {
        if (appSettings.bootGateDone.value) return
        if (activity.isFinishing || activity.isDestroyed) return
        showAgeGate(activity)
    }

    private fun showAgeGate(activity: Activity) {
        AlertDialog.Builder(activity)
            .setTitle(R.string.shell_age_gate_title)
            .setMessage(R.string.shell_age_gate_message)
            .setCancelable(false)
            .setPositiveButton(R.string.shell_gate_agree) { _, _ -> showPrivacy(activity) }
            .setNegativeButton(R.string.shell_gate_exit) { _, _ -> activity.finish() }
            .show()
    }

    private fun showPrivacy(activity: Activity) {
        AlertDialog.Builder(activity)
            .setTitle(R.string.shell_privacy_title)
            .setMessage(R.string.shell_privacy_message)
            .setCancelable(false)
            .setPositiveButton(R.string.shell_gate_agree) { _, _ ->
                appSettings.setBootGateDone(true)
            }
            .setNegativeButton(R.string.shell_gate_reject) { _, _ -> activity.finish() }
            .show()
    }
}
