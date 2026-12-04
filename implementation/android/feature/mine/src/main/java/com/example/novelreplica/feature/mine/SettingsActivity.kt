package com.example.novelreplica.feature.mine

import android.content.Context
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.example.novelreplica.core.data.api.SkinMode
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin
import com.example.novelreplica.shell.ShellServices
import com.example.novelreplica.shell.font.FontScaleController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * 设置页（T11 验收 2；`pages/05-tab-mine.md` 设置入口 → `mine.settings.SettingsActivity`）。
 *
 * 内容（对应 `implementation-plan.md T11`）：
 * - 字号 5 档（`FontScaleController.LEVELS` 0.85/1.0/1.15/1.3/1.5）→ 即时写 `key_font_scale_level` 并重建；
 * - 皮肤 LIGHT/DARK → 写 `key_skin_mode`，切后重建；
 * - 清理缓存：显示 `ChapterRepository.cacheSizeBytes()`，按书架书目逐本 `clearBookCache`；
 * - 关于：显示复刻版本与原版版本号 v7.4.3.32。
 *
 * 装配 FQN 冻结：`com.example.novelreplica.feature.mine.SettingsActivity`
 * （app-shell `ActivityNames.SETTINGS`），`getDeclaredConstructor()` 反射创建 → 必须无参构造。
 * 全局字号：本 Activity 在 `attachBaseContext` 应用 `ShellServices.fontScale?.wrap()`（WAVE1-STATUS §8-5）。
 */
class SettingsActivity : AppCompatActivity() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var fontValue: TextView
    private lateinit var skinValue: TextView
    private lateinit var cacheValue: TextView
    private lateinit var fontChips: List<TextView>

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(ShellServices.fontScale?.wrap(newBase) ?: newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        ShellServices.theme?.apply(this)

        val root = FrameLayout(this).apply { setBackgroundColor(AppSkin.pageBackground()) }
        setContentView(root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            root.setPadding(0, bars.top, 0, 0)
            insets
        }
        val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        column.addView(buildHeader())
        column.addView(buildContent())
        root.addView(
            column,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )
        refreshValues()
    }

    override fun onResume() {
        super.onResume()
        // 从系统设置返回 / 重建后同步展示值。
        refreshValues()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    // ---------------------------------------------------------------------
    // 视图
    // ---------------------------------------------------------------------

    private fun buildHeader(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPaddingDp(10, 0, 16, 0)
            setBackgroundColor(AppSkin.pageBackground())
        }
        val back = textView(MineStrings.BACK, Tokens.TypeSizes.SIZE_24, AppSkin.primaryText()).apply {
            gravity = Gravity.CENTER
            isClickable = true
            setOnClickListener { finish() }
        }
        row.addView(back, LinearLayout.LayoutParams(dp(40), dp(44)))
        row.addView(
            textView(MineStrings.SETTINGS, Tokens.TypeSizes.SIZE_18, AppSkin.primaryText(), bold = true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        return row
    }

    private fun buildContent(): View {
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPaddingDp(Tokens.Dimens.SPACE_16, Tokens.Dimens.SPACE_12, Tokens.Dimens.SPACE_16, Tokens.Dimens.SPACE_24)
        }

        column.addView(sectionTitle(MineStrings.FONT_SIZE))
        fontValue = textView("", Tokens.TypeSizes.SIZE_14, AppSkin.secondaryText())
        column.addView(
            card(
                listOf(
                    row(
                        label = MineStrings.FONT_SIZE,
                        valueView = fontValue,
                        onClick = null
                    )
                )
            ),
            cardParams()
        )
        fontChips = mutableListOf()
        val chipRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPaddingDp(top = 4)
        }
        FontScaleController.LEVELS.forEachIndexed { index, scale ->
            val level = index + 1
            val chip = textView(
                String.format(Locale.ROOT, "%.2fx", scale),
                Tokens.TypeSizes.SIZE_12,
                AppSkin.secondaryText()
            ).apply {
                gravity = Gravity.CENTER
                background = rounded(AppSkin.cardBackground(), Tokens.Dimens.RADIUS_CARD)
                isClickable = true
                setOnClickListener { applyFontLevel(level) }
            }
            chipRow.addView(
                chip,
                LinearLayout.LayoutParams(0, dp(36), 1f).apply { marginEnd = dp(6) }
            )
            fontChips = fontChips + chip
        }
        column.addView(chipRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        column.addView(
            sectionTitle(MineStrings.SKIN_MODE),
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(Tokens.Dimens.SPACE_16)
            }
        )
        skinValue = textView("", Tokens.TypeSizes.SIZE_14, AppSkin.secondaryText())
        column.addView(
            card(
                listOf(
                    row(
                        label = MineStrings.SKIN_MODE,
                        valueView = skinValue,
                        onClick = { toggleSkinMode() }
                    )
                )
            ),
            cardParams()
        )

        column.addView(
            sectionTitle(MineStrings.CLEAR_CACHE),
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(Tokens.Dimens.SPACE_16)
            }
        )
        cacheValue = textView("", Tokens.TypeSizes.SIZE_12, AppSkin.secondaryText())
        val clearAction = textView(MineStrings.CLEAR_ACTION, Tokens.TypeSizes.SIZE_14, Tokens.Colors.BRAND_ORANGE).apply {
            isClickable = true
            setOnClickListener { clearCache() }
        }
        column.addView(
            card(
                listOf(
                    row(
                        label = MineStrings.CLEAR_CACHE,
                        valueView = cacheValue,
                        onClick = { clearCache() },
                        trailingView = clearAction
                    )
                )
            ),
            cardParams()
        )

        column.addView(
            sectionTitle(MineStrings.ABOUT),
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(Tokens.Dimens.SPACE_16)
            }
        )
        column.addView(
            card(
                listOf(
                    row(
                        label = MineStrings.ABOUT,
                        valueView = textView(aboutText(), Tokens.TypeSizes.SIZE_12, AppSkin.secondaryText()),
                        onClick = null
                    )
                )
            ),
            cardParams()
        )

        if (ShellServices.data == null) {
            column.addView(
                textView(MineStrings.SETTINGS_DATA_MISSING, Tokens.TypeSizes.SIZE_14, AppSkin.secondaryText()).apply {
                    gravity = Gravity.CENTER
                    setPaddingDp(top = Tokens.Dimens.SPACE_24)
                },
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            )
        }

        scroll.addView(
            column,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        return scroll
    }

    private fun sectionTitle(title: String): TextView =
        textView(title, Tokens.TypeSizes.SIZE_14, AppSkin.primaryText(), bold = true)

    private fun card(rows: List<View>): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(AppSkin.cardBackground(), Tokens.Dimens.RADIUS_CARD)
        rows.forEach { row ->
            addView(
                row,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(MineMetrics.SETTINGS_ROW_HEIGHT_DP))
            )
        }
    }

    private fun cardParams(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(8)
        }

    private fun row(
        label: String,
        valueView: TextView,
        onClick: (() -> Unit)?,
        trailingView: View? = null
    ): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPaddingDp(Tokens.Dimens.SPACE_16, 0, Tokens.Dimens.SPACE_16, 0)
            if (onClick != null) {
                isClickable = true
                setOnClickListener { onClick() }
            }
        }
        row.addView(
            textView(label, Tokens.TypeSizes.SIZE_14, AppSkin.primaryText()),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        if (trailingView != null) {
            row.addView(
                trailingView,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    marginEnd = dp(8)
                }
            )
        }
        row.addView(
            valueView,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )
        return row
    }

    // ---------------------------------------------------------------------
    // 行为
    // ---------------------------------------------------------------------

    private fun refreshValues() {
        if (!::fontValue.isInitialized) return
        val scale = ShellServices.fontScale?.scale ?: 1.0f
        fontValue.text = String.format(Locale.ROOT, "%.2fx", scale)
        fontChips.forEachIndexed { index, chip ->
            val selected = FontScaleController.scaleFor(index + 1) == scale
            chip.setTextColor(if (selected) Tokens.Colors.BRAND_ORANGE else AppSkin.secondaryText())
            chip.background = if (selected) {
                rounded(Tokens.Colors.BRAND_ORANGE_10, Tokens.Dimens.RADIUS_CARD, strokeColor = Tokens.Colors.BRAND_ORANGE, strokeDp = 1)
            } else {
                rounded(AppSkin.cardBackground(), Tokens.Dimens.RADIUS_CARD)
            }
        }
        skinValue.text = when (ShellServices.appSettings?.skinMode?.value) {
            SkinMode.DARK -> MineStrings.SKIN_DARK
            SkinMode.LIGHT -> MineStrings.SKIN_LIGHT
            null -> "-"
        }
        refreshCacheSize()
    }

    private fun applyFontLevel(level: Int) {
        val controller = ShellServices.fontScale ?: return
        if (controller.setLevel(level)) {
            // 字号档位改 global Configuration → 重建当前 Activity 使新 sp 生效。
            recreate()
        }
    }

    private fun toggleSkinMode() {
        val appSettings = ShellServices.appSettings ?: return
        val next = if (appSettings.skinMode.value == SkinMode.DARK) SkinMode.LIGHT else SkinMode.DARK
        // task-24 / ACC-005：走 AppThemeController，同步进程级 AppSkin 后再重建本页；
        // 返回主框架时 MainActivity.onResume 检测到皮肤变化会重建整壳（首页/我的同步变深）。
        val theme = ShellServices.theme
        if (theme != null) {
            theme.setMode(next)
            theme.apply(this)
        } else {
            appSettings.setSkinMode(next)
        }
        toast(if (next == SkinMode.DARK) "已切换为深色（全局）" else "已切换为浅色（全局）")
        recreate()
    }

    private fun refreshCacheSize() {
        if (!::cacheValue.isInitialized) return
        val repository = ShellServices.data?.chapterRepository
        if (repository == null) {
            cacheValue.text = "-"
            return
        }
        cacheValue.text = "计算中…"
        scope.launch {
            val bytes = runCatching { repository.cacheSizeBytes() }.getOrDefault(0L)
            cacheValue.text = formatBytes(bytes)
        }
    }

    /**
     * 清理缓存：`ChapterRepository` 只有按书清理接口（无「清全部」），
     * 因此逐本清理书架书目（最多 50 本）——与 `data-schema.md §5` 的 LRU 按书目录结构一致。
     */
    private fun clearCache() {
        val chapterRepository = ShellServices.data?.chapterRepository ?: return
        val shelfRepository = ShellServices.data?.shelfRepository ?: return
        scope.launch {
            val bookIds = runCatching { shelfRepository.getShelf().take(50).map { it.bookId } }
                .getOrDefault(emptyList())
            bookIds.forEach { bookId ->
                runCatching { chapterRepository.clearBookCache(bookId) }
            }
            val bytes = runCatching { chapterRepository.cacheSizeBytes() }.getOrDefault(0L)
            cacheValue.text = formatBytes(bytes)
            toast("已清理 ${bookIds.size} 本书的章节缓存")
        }
    }

    private fun aboutText(): String {
        val version = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName
        }.getOrNull() ?: "1.0"
        return "复刻版 $version（原版 v7.4.3.32）"
    }
}
