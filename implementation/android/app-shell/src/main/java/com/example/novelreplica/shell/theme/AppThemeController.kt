package com.example.novelreplica.shell.theme

import android.app.Activity
import android.graphics.Color
import androidx.core.view.WindowInsetsControllerCompat
import com.example.novelreplica.core.data.api.AppSettingsStore
import com.example.novelreplica.core.data.api.SkinMode
import com.example.novelreplica.core.ui.tokens.AppSkin
import kotlinx.coroutines.flow.StateFlow

/**
 * 主题/皮肤控制器（T07 验收 4，`data-schema.md §4.3 key_skin_mode`）。
 *
 * 原版用"资源名 `_dark` 后缀 + 运行时皮肤切换"，非 `values-night`（[A:design-tokens.md §1.2]）；
 * 复刻只在运行时切换底色与状态栏图标明暗（首版 LIGHT/DARK 两套，均由 [AppSkin] 取色）。
 *
 * task-24 / ACC-005：本类负责把 `key_skin_mode` 同步到进程级 [AppSkin]，页面基色
 * （底/卡片/文字/分隔线）全部读 [AppSkin]，因此切换后首页/我的/设置等页面**真实变深**，
 * 不再是"只改状态文案"。页面重建（`recreate()`）后自动取到新色板。
 */
class AppThemeController(
    private val appSettings: AppSettingsStore
) {

    init {
        // Application.onCreate 装配时同步一次，保证任何 Activity/View 创建前皮肤已就绪。
        AppSkin.setDark(appSettings.skinMode.value == SkinMode.DARK)
    }

    val mode: StateFlow<SkinMode> get() = appSettings.skinMode

    /** 当前是否夜间皮肤（同步读取 prefs 内存态）。 */
    fun isDark(): Boolean = appSettings.skinMode.value == SkinMode.DARK

    fun setMode(mode: SkinMode) {
        appSettings.setSkinMode(mode)
        AppSkin.setDark(mode == SkinMode.DARK)
    }

    /** 即时应用到 Activity（返回设置页后调用；切换后建议 `recreate()` 让子 View 重建）。 */
    fun apply(activity: Activity) {
        AppSkin.setDark(isDark())
        val backgroundColor = AppSkin.pageBackground()
        val window = activity.window
        window.decorView.setBackgroundColor(backgroundColor)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = !AppSkin.isDark()
        controller.isAppearanceLightNavigationBars = !AppSkin.isDark()
    }

    /** 当前皮肤下的页面底色（ARGB），供自定义 View 绘制用。 */
    fun pageBackgroundColor(): Int = AppSkin.pageBackground()
}
