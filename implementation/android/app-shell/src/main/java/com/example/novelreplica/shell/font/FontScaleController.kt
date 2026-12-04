package com.example.novelreplica.shell.font

import android.content.Context
import android.content.res.Configuration
import com.example.novelreplica.core.data.api.AppSettingsStore
import com.example.novelreplica.core.ui.tokens.Tokens
import kotlinx.coroutines.flow.StateFlow

/**
 * 全局字号缩放控制器（T07 验收 5）。
 *
 * 5 档：0.85 / 1.0 / 1.15 / 1.3 / 1.5（`Tokens.FontScale.LEVELS`，`data-schema.md §4.3`）。
 *
 * 实现：`attachBaseContext` 时用 `Configuration.fontScale` 覆盖，Tab 内 Fragment 由
 * MainActivity 的 base context 创建 LayoutInflater，因此书城/分类/书架/我的四页同时生效。
 * 独立的 feature Activity 若也要生效，需在自己的 `attachBaseContext` 里调用 [wrap]
 * （见 WAVE1-STATUS.md 待办）。
 */
class FontScaleController(
    private val appSettings: AppSettingsStore
) {

    val level: StateFlow<Int> get() = appSettings.fontScaleLevel

    /** 当前缩放系数。 */
    val scale: Float get() = scaleFor(appSettings.fontScaleLevel.value)

    /** 设置档位；@return 是否合法（0..4）。 */
    fun setLevel(level: Int): Boolean = appSettings.setFontScaleLevel(level)

    /** 用当前缩放系数包装 base context。 */
    fun wrap(base: Context): Context {
        val configuration = Configuration(base.resources.configuration)
        configuration.fontScale = scale
        return base.createConfigurationContext(configuration)
    }

    /** 设置页「字体大小预览」用：临时把某个系数应用到给定 Context。 */
    fun wrapWith(base: Context, scale: Float): Context {
        val configuration = Configuration(base.resources.configuration)
        configuration.fontScale = scale
        return base.createConfigurationContext(configuration)
    }

    companion object {
        /** 5 档缩放系数（设计选择；原版档位数值未知）。 */
        val LEVELS: List<Float> = Tokens.FontScale.LEVELS

        /** 默认档位 = 2（标准 1.0x；档位为 **1 基 1..5**，与 `data-schema.md §4.3` 的"默认 2"一致）。 */
        const val DEFAULT_LEVEL: Int = 2

        /** 档位 → 缩放系数（1..5 → 0.85/1.0/1.15/1.3/1.5）；越界回退 1.0。 */
        fun scaleFor(level: Int): Float = LEVELS.getOrElse(level - 1) { 1.0f }

        fun isValidLevel(level: Int): Boolean = level in 1..LEVELS.size
    }
}
