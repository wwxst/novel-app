package com.example.novelreplica.feature.reader.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.example.novelreplica.core.model.ReaderSettings
import com.example.novelreplica.core.ui.tokens.ReaderTheme
import com.example.novelreplica.core.ui.tokens.ReaderThemePalette
import com.example.novelreplica.feature.reader.engine.PaperTexture
import com.example.novelreplica.feature.reader.model.ReaderFonts
import com.example.novelreplica.feature.reader.model.ReaderPageTurnMode
import com.example.novelreplica.feature.reader.model.ReaderSettingRow
import com.example.novelreplica.feature.reader.model.ReaderSettingsContract

/**
 * 阅读设置面板（T15 / task-23 重排，修复 VS-P1-05 / VS-P2-16 / VS-P3-17）。
 *
 * 与原版 025 实测（`reader-spec.md §4`）对齐的信息架构：
 * ```
 * 亮度滑杆 + 护眼模式开关
 * 字号 [A−] 24 [A+] 字体名 ›
 * 颜色 7 色板
 * 背景图 4 纸纹 + 自定义
 * 翻页 5 档
 * 其他 ›（间距设置 · 评论设置 · 更多）
 * 开启自动阅读
 * 底栏三格：目录 / 夜间 / 设置
 * ```
 * 复刻此前把「字体/行距/页边距」三个原版没有的独立行摊在主面板，且只有"完成"按钮；
 * 本轮按 [ReaderSettingsContract] 重排：三个二级项收进「其他 ›」，底栏三格保留
 * （原版设置面板下方仍可见底栏三格）。所有新入口均有真实行为或明确降级提示。
 */
class ReaderSettingsPanel(context: Context) : FrameLayout(context) {

    var onFontSizeDelta: ((Int) -> Unit)? = null
    var onFontFamilyChange: ((String) -> Unit)? = null
    var onLineSpacingChange: ((Int) -> Unit)? = null
    var onPageMarginChange: ((Int) -> Unit)? = null
    var onThemeChange: ((Int) -> Unit)? = null
    var onPageTurnChange: ((Int) -> Unit)? = null
    var onBrightnessChange: ((Int) -> Unit)? = null
    var onIntelligentThemeChange: ((Boolean) -> Unit)? = null
    var onEyeCareChange: ((Boolean) -> Unit)? = null
    var onPaperTextureChange: ((Int) -> Unit)? = null
    var onAutoReadChange: ((Boolean) -> Unit)? = null
    var onCommentsEnabledChange: ((Boolean) -> Unit)? = null
    var onVolumeKeyTurnChange: ((Boolean) -> Unit)? = null
    var onLockScreenTimeChange: ((Boolean) -> Unit)? = null
    var onProgressTypeChange: ((Int) -> Unit)? = null

    /** 「自定义背景图」：本轮无图片管线，Activity 弹明确降级提示。 */
    var onCustomBackgroundRequest: (() -> Unit)? = null

    /** 底栏三格。 */
    var onCatalogClick: (() -> Unit)? = null
    var onToggleNightClick: (() -> Unit)? = null
    var onSettingsClick: (() -> Unit)? = null

    var onClose: (() -> Unit)? = null

    private var palette: ReaderThemePalette = ReaderTheme.palette(ReaderTheme.DEFAULT_THEME_ID)
    private var settings: ReaderSettings = ReaderSettings()

    private val scrim: View = View(context).apply {
        setBackgroundColor(0x66000000)
        onTap { close() }
    }
    private val panel: LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setOnClickListener { }
    }
    private val content: LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(6), dp(20), dp(10))
    }
    private val bottomBar: LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
    }

    private val fontSizeValue: TextView = context.textView("", 15, palette.text, bold = true).apply {
        gravity = Gravity.CENTER
    }
    private val fontFamilyValue: TextView = context.textView("", 12, palette.textSecondary)
    private val brightnessBar: PaperBrightnessBar = PaperBrightnessBar(context).apply {
        onProgressChange = { progress -> onBrightnessChange?.invoke(progress) }
    }
    private val eyeCareSwitch: Switch = Switch(context).apply {
        setOnCheckedChangeListener { _, checked ->
            if (!binding) onEyeCareChange?.invoke(checked)
        }
    }
    private val autoReadSwitch: Switch = Switch(context).apply {
        setOnCheckedChangeListener { _, checked ->
            if (!binding) onAutoReadChange?.invoke(checked)
        }
    }
    private var binding: Boolean = false

    private val pageTurnPills = LinkedHashMap<Int, TextView>()
    private val themeSwatches = LinkedHashMap<Int, View>()
    private val textureSwatches = LinkedHashMap<Int, TextView>()
    private val sectionLabels = ArrayList<TextView>()
    private val iconViews = ArrayList<ReaderIconView>()
    private val iconTexts = ArrayList<TextView>()
    private val otherEntry: TextView = context.textView("", 12, palette.textSecondary)

    init {
        visibility = View.GONE
        addView(scrim, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        content.addView(buildBrightnessRow())
        content.addView(buildFontSizeRow())
        content.addView(buildThemeRow())
        content.addView(buildBackgroundRow())
        content.addView(buildPageTurnRow())
        content.addView(buildOtherRow())
        content.addView(buildAutoReadRow())

        val scroll = android.widget.ScrollView(context).apply {
            isFillViewport = true
            addView(content, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }
        panel.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        addView(panel, LayoutParams(LayoutParams.MATCH_PARENT, (resources.displayMetrics.heightPixels * 0.46f).toInt()).apply {
            gravity = Gravity.BOTTOM
            bottomMargin = dp(46.5f)
        })

        buildBottomBar()
        addView(bottomBar, LayoutParams(LayoutParams.MATCH_PARENT, dp(46.5f)).apply { gravity = Gravity.BOTTOM })
        eyeCareSwitch.applyPaperSwitchStyle()
        autoReadSwitch.applyPaperSwitchStyle()
        applyTheme(palette)
    }

    // ------------------------------------------------------------------
    // 行构建
    // ------------------------------------------------------------------

    private fun sectionLabel(text: String): TextView {
        val label = context.textView(text, 13, palette.textSecondary)
        sectionLabels += label
        return label
    }

    private fun rowContainer(heightDp: Number = 40): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(heightDp))
    }

    /** 护眼/自动阅读开关：去掉品牌橙，用纸色系色板（原版 025 该行为文字+月亮示意，无橙色控件）。 */
    private fun Switch.applyPaperSwitchStyle() {
        thumbTintList = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(ReaderSettingsControlSpec.SELECTED_PILL, ReaderSettingsControlSpec.SLIDER_THUMB)
        )
        trackTintList = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(ReaderSettingsControlSpec.SLIDER_TRACK, 0x55DAD6C1)
        )
    }

    /** 亮度行：滑杆 + 护眼模式开关（原版第一行两件套）。 */
    private fun buildBrightnessRow(): View {
        val row = rowContainer(44)
        row.addView(sectionLabel("亮度"), LinearLayout.LayoutParams(dp(36), LinearLayout.LayoutParams.WRAP_CONTENT))
        row.addView(brightnessBar, LinearLayout.LayoutParams(0, dp(40), 1f))
        row.addView(
            eyeCareSwitch,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )
        val eyeLabel = context.textView("护眼", 12, palette.text)
        sectionLabels += eyeLabel
        row.addView(eyeLabel, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = dp(4) })
        return row
    }

    /** 字号行：[A−] 24 [A+] + 字体名 ›（字体选择收进行尾入口，原版同为一行）。 */
    private fun buildFontSizeRow(): View {
        val row = rowContainer()
        row.addView(sectionLabel("字号"), LinearLayout.LayoutParams(dp(36), LinearLayout.LayoutParams.WRAP_CONTENT))
        row.addView(pill("A−") { onFontSizeDelta?.invoke(-1) }, LinearLayout.LayoutParams(dp(60), dp(30)))
        row.addView(fontSizeValue, LinearLayout.LayoutParams(dp(48), LinearLayout.LayoutParams.WRAP_CONTENT))
        row.addView(pill("A+") { onFontSizeDelta?.invoke(1) }, LinearLayout.LayoutParams(dp(60), dp(30)))
        row.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        fontFamilyValue.onTap { showFontFamilyDialog() }
        row.addView(fontFamilyValue, LinearLayout.LayoutParams(dp(96), dp(30)))
        val arrow = context.textView("›", 16, palette.textSecondary).apply { gravity = Gravity.CENTER }
        sectionLabels += arrow
        row.addView(arrow, LinearLayout.LayoutParams(dp(16), dp(30)))
        return row
    }

    /** 颜色行：7 色板（选中暖白填充 `#FAF2DE` + 高亮描边）。 */
    private fun buildThemeRow(): View {
        val row = rowContainer(52)
        row.addView(sectionLabel("颜色"), LinearLayout.LayoutParams(dp(36), LinearLayout.LayoutParams.WRAP_CONTENT))
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        ReaderTheme.palettes.forEach { theme ->
            val swatch = View(context)
            themeSwatches[theme.id] = swatch
            swatch.onTap { onThemeChange?.invoke(theme.id) }
            container.addView(
                swatch,
                LinearLayout.LayoutParams(dp(32), dp(32)).apply { marginEnd = dp(8) }
            )
        }
        row.addView(container, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        return row
    }

    /** 背景图行：4 档程序化纸纹 + 「自定义」（降级提示）。 */
    private fun buildBackgroundRow(): View {
        val row = rowContainer(52)
        row.addView(sectionLabel("背景图"), LinearLayout.LayoutParams(dp(52), LinearLayout.LayoutParams.WRAP_CONTENT))
        PaperTexture.ALL.forEach { texture ->
            val chip = context.textView(texture.label, 12, palette.text).apply {
                gravity = Gravity.CENTER
                onTap { onPaperTextureChange?.invoke(texture.id) }
            }
            textureSwatches[texture.id] = chip
            row.addView(
                chip,
                LinearLayout.LayoutParams(dp(56), dp(30)).apply { marginEnd = dp(6) }
            )
        }
        val custom = context.textView(PaperTexture.CUSTOM_LABEL, 12, palette.textSecondary).apply {
            gravity = Gravity.CENTER
            onTap { onCustomBackgroundRequest?.invoke() }
        }
        row.addView(custom, LinearLayout.LayoutParams(dp(56), dp(30)))
        return row
    }

    /** 翻页行：5 档。 */
    private fun buildPageTurnRow(): View {
        val row = rowContainer()
        row.addView(sectionLabel("翻页"), LinearLayout.LayoutParams(dp(36), LinearLayout.LayoutParams.WRAP_CONTENT))
        ReaderPageTurnMode.UI_ORDER.forEach { mode ->
            val pill = pill(mode.label) { onPageTurnChange?.invoke(mode.id) }
            pageTurnPills[mode.id] = pill
            row.addView(
                pill,
                LinearLayout.LayoutParams(0, dp(30), 1f).apply { marginEnd = dp(3) }
            )
        }
        return row
    }

    /** 其他行：间距设置 · 评论设置 · 更多 ›（原版二级入口）。 */
    private fun buildOtherRow(): View {
        val row = rowContainer()
        row.addView(sectionLabel("其他"), LinearLayout.LayoutParams(dp(36), LinearLayout.LayoutParams.WRAP_CONTENT))
        otherEntry.text = ReaderSettingsContract.SECONDARY_ROWS.joinToString(" · ")
        otherEntry.onTap { showOtherDialog() }
        row.addView(otherEntry, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val arrow = context.textView("›", 16, palette.textSecondary).apply { gravity = Gravity.CENTER }
        sectionLabels += arrow
        row.addView(arrow, LinearLayout.LayoutParams(dp(16), LinearLayout.LayoutParams.WRAP_CONTENT))
        return row
    }

    /** 开启自动阅读行。 */
    private fun buildAutoReadRow(): View {
        val row = rowContainer()
        val label = context.textView("开启自动阅读", 14, palette.text)
        row.addView(label, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(
            autoReadSwitch,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )
        return row
    }

    /** 底栏三格（原版设置面板下方仍可见）：目录 / 夜间 / 设置。 */
    private fun buildBottomBar() {
        bottomBar.addView(
            iconCell(ReaderIcon.CATALOG, "目录") { onCatalogClick?.invoke() },
            LinearLayout.LayoutParams(0, dp(46.5f), 1f)
        )
        bottomBar.addView(
            iconCell(ReaderIcon.NIGHT, "夜间") { onToggleNightClick?.invoke() },
            LinearLayout.LayoutParams(0, dp(46.5f), 1f)
        )
        bottomBar.addView(
            iconCell(ReaderIcon.SETTINGS, "设置") { onSettingsClick?.invoke() },
            LinearLayout.LayoutParams(0, dp(46.5f), 1f)
        )
    }

    private fun iconCell(icon: ReaderIcon, label: String, action: () -> Unit): LinearLayout {
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            onTap { action() }
        }
        val iconView = ReaderIconView(context, icon)
        iconViews += iconView
        val text = context.textView(label, 11, palette.text).apply { gravity = Gravity.CENTER }
        iconTexts += text
        column.addView(iconView, LinearLayout.LayoutParams(dp(24), dp(24)))
        column.addView(text, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(2) })
        return column
    }

    /** 胶囊：选中 `#FAF2DE`（cardBackground）+ 高亮描边；未选中 `#DAD6C1`。 */
    private fun pill(label: String, onClick: () -> Unit): TextView =
        context.textView(label, 13, palette.text).apply {
            gravity = Gravity.CENTER
            onTap(onClick)
            background = context.roundedDrawable(palette.controlBackground, 15)
        }

    // ------------------------------------------------------------------
    // 二级面板（原版「其他 ›」里的三项）
    // ------------------------------------------------------------------

    private fun showFontFamilyDialog() {
        val options = ReaderFonts.OPTIONS.map { it.label }.toTypedArray()
        val current = ReaderFonts.OPTIONS.indexOfFirst { it.key == settings.fontName }
        AlertDialog.Builder(context)
            .setTitle("字体")
            .setSingleChoiceItems(options, current.coerceAtLeast(0)) { dialog, which ->
                ReaderFonts.OPTIONS.getOrNull(which)?.let { onFontFamilyChange?.invoke(it.key) }
                dialog.dismiss()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showOtherDialog() {
        AlertDialog.Builder(context)
            .setTitle("其他")
            .setItems(ReaderSettingsContract.SECONDARY_ROWS.toTypedArray()) { _, which ->
                when (which) {
                    0 -> showSpacingDialog()
                    1 -> showCommentsDialog()
                    2 -> showMoreDialog()
                }
            }
            .setNegativeButton("关闭", null)
            .show()
    }

    /** 间距设置 = 行距 4 档 + 页边距 5 档（原版把这两项收在二级面板）。 */
    private fun showSpacingDialog() {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }
        val lineLabel = context.textView("行距", 13, 0xFF333333.toInt())
        container.addView(lineLabel)
        val lineRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        loadPill(labels = mapOf(-1 to "小", 0 to "较小", 1 to "适中", 2 to "大"), lineRow) {
            onLineSpacingChange?.invoke(it)
        }
        container.addView(lineRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(36)
        ).apply { topMargin = dp(4) })
        val marginLabel = context.textView("页边距", 13, 0xFF333333.toInt())
        container.addView(marginLabel, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8) })
        val marginRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        loadPill(labels = mapOf(0 to "小", 1 to "适中", 2 to "较大", 3 to "大", 4 to "智能"), marginRow) {
            onPageMarginChange?.invoke(it)
        }
        container.addView(marginRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(36)
        ).apply { topMargin = dp(4) })
        AlertDialog.Builder(context)
            .setTitle("间距设置")
            .setView(container)
            .setNegativeButton("关闭", null)
            .show()
    }

    private fun loadPill(labels: Map<Int, String>, row: LinearLayout, onPick: (Int) -> Unit) {
        labels.forEach { (mode, label) ->
            val view = context.textView(label, 12, 0xFF333333.toInt()).apply {
                gravity = Gravity.CENTER
                background = context.roundedDrawable(0xFFDAD6C1.toInt(), 15)
                onTap { onPick(mode) }
            }
            row.addView(view, LinearLayout.LayoutParams(0, dp(32), 1f).apply { marginEnd = dp(4) })
        }
    }

    /** 评论设置：评论入口开关（关掉后菜单评论入口给明确提示，而非静默失效）。 */
    private fun showCommentsDialog() {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(4), dp(20), dp(4))
        }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(
            context.textView("显示评论入口", 13, 0xFF333333.toInt()),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        val switch = Switch(context).apply { isChecked = commentsEnabled }
        switch.setOnCheckedChangeListener { _, checked -> onCommentsEnabledChange?.invoke(checked) }
        row.addView(switch)
        container.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44)))
        AlertDialog.Builder(context)
            .setTitle("评论设置")
            .setView(container)
            .setNegativeButton("关闭", null)
            .show()
    }

    /** 更多：音量键翻页 / 屏幕常亮 / 阅读进度显示（均有真实状态或明确生效路径）。 */
    private fun showMoreDialog() {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(4), dp(20), dp(4))
        }
        fun addSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(
                context.textView(label, 13, 0xFF333333.toInt()),
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )
            val switch = Switch(context).apply { isChecked = checked }
            switch.setOnCheckedChangeListener { _, value -> onChange(value) }
            row.addView(switch)
            container.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44)))
        }
        addSwitch("音量键翻页", volumeKeyTurn) { onVolumeKeyTurnChange?.invoke(it) }
        addSwitch("屏幕常亮", lockScreenTime) { onLockScreenTimeChange?.invoke(it) }
        addSwitch("阅读进度显示百分比", progressPercent) {
            onProgressTypeChange?.invoke(if (it) 2 else 0)
        }
        addSwitch("夜间跟随系统", settings.intelligentTheme) { onIntelligentThemeChange?.invoke(it) }
        AlertDialog.Builder(context)
            .setTitle("更多设置")
            .setView(container)
            .setNegativeButton("关闭", null)
            .show()
    }

    private var eyeCare: Boolean = false
    private var autoRead: Boolean = false
    private var paperTextureId: Int = PaperTexture.PLAIN.id
    private var commentsEnabled: Boolean = true
    private var volumeKeyTurn: Boolean = false
    private var lockScreenTime: Boolean = false
    private var progressPercent: Boolean = false

    // ------------------------------------------------------------------
    // 状态/主题
    // ------------------------------------------------------------------

    fun applyTheme(newPalette: ReaderThemePalette) {
        palette = newPalette
        val radius = dp(16.8f).toFloat()
        panel.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(newPalette.menuBackground)
            cornerRadii = floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f)
        }
        panel.clipToOutline = true
        if (bottomBar.parent == this) {
            bottomBar.setBackgroundColor(newPalette.menuBackground)
        }
        sectionLabels.forEach { it.setTextColor(newPalette.textSecondary) }
        fontSizeValue.setTextColor(newPalette.text)
        fontFamilyValue.setTextColor(newPalette.textSecondary)
        otherEntry.setTextColor(newPalette.textSecondary)
        pageTurnPills.values.forEach { it.setTextColor(newPalette.text) }
        textureSwatches.values.forEach { it.setTextColor(newPalette.text) }
        iconViews.forEach { it.setTint(newPalette.text) }
        iconTexts.forEach { it.setTextColor(newPalette.text) }
        themeSwatches.forEach { (id, swatch) -> applySwatch(swatch, ReaderTheme.palette(id)) }
        bindSelection()
    }

    /** 同步排版设置选中态（Activity 每次设置变更后调用）。 */
    fun bind(newSettings: ReaderSettings) {
        settings = newSettings
        fontSizeValue.text = newSettings.fontSizeDp.toString()
        fontFamilyValue.text = ReaderFonts.OPTIONS.firstOrNull { it.key == newSettings.fontName }?.label
            ?: ReaderFonts.OPTIONS.firstOrNull()?.label.orEmpty()
        binding = true
        autoReadSwitch.isChecked = autoRead
        eyeCareSwitch.isChecked = eyeCare
        binding = false
        bindSelection()
    }

    /** 同步界面开关态（护眼/自动阅读/纸纹/评论/更多）。 */
    fun bindUiState(
        eyeCare: Boolean,
        autoRead: Boolean,
        paperTextureId: Int,
        commentsEnabled: Boolean,
        volumeKeyTurn: Boolean,
        lockScreenTime: Boolean,
        progressPercent: Boolean,
        intelligentTheme: Boolean
    ) {
        this.eyeCare = eyeCare
        this.autoRead = autoRead
        this.paperTextureId = paperTextureId
        this.commentsEnabled = commentsEnabled
        this.volumeKeyTurn = volumeKeyTurn
        this.lockScreenTime = lockScreenTime
        this.progressPercent = progressPercent
        this.settings = settings.copy(intelligentTheme = intelligentTheme)
        binding = true
        eyeCareSwitch.isChecked = eyeCare
        autoReadSwitch.isChecked = autoRead
        binding = false
        bindSelection()
    }

    private fun bindSelection() {
        pageTurnPills.forEach { (mode, pill) ->
            setPillSelected(pill, selected = mode == settings.pageTurnMode)
        }
        themeSwatches.forEach { (id, swatch) ->
            applySwatch(swatch, ReaderTheme.palette(id), selected = id == settings.themeId)
        }
        textureSwatches.forEach { (id, chip) ->
            setTextureSelected(chip, selected = id == paperTextureId)
        }
    }

    /**
     * 胶囊选中态：选中暖白 `#FAF2DE`、未选中 `#DAD6C1`、**无橙色描边**（原版 025 实测；
     * P12 修 VS-P2-16 的「选中态橙色描边」）。色值见 [ReaderSettingsControlSpec]。
     */
    private fun setPillSelected(pill: TextView, selected: Boolean) {
        pill.background = context.roundedDrawable(
            color = ReaderSettingsControlSpec.pillFill(
                selected,
                selectedColor = palette.cardBackground,
                unselectedColor = palette.controlBackground
            ),
            radiusDp = 15
        )
        pill.setTextColor(palette.text)
    }

    private fun setTextureSelected(chip: TextView, selected: Boolean) {
        chip.background = context.roundedDrawable(
            color = ReaderSettingsControlSpec.pillFill(
                selected,
                selectedColor = palette.cardBackground,
                unselectedColor = palette.controlBackground
            ),
            radiusDp = 15
        )
        chip.setTextColor(palette.text)
    }

    private fun applySwatch(swatch: View, themePalette: ReaderThemePalette, selected: Boolean = false) {
        swatch.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(themePalette.background)
            setStroke(
                dp(
                    if (selected) ReaderSettingsControlSpec.SWATCH_SELECTED_STROKE_DP
                    else ReaderSettingsControlSpec.SWATCH_UNSELECTED_STROKE_DP
                ),
                ReaderSettingsControlSpec.swatchStroke(selected, palette.text)
            )
        }
    }

    fun open() {
        if (visibility == View.VISIBLE) return
        visibility = View.VISIBLE
        panel.translationY = panel.height.toFloat().takeIf { it > 0f } ?: dp(500).toFloat()
        panel.animate().translationY(0f).setDuration(200L).start()
    }

    fun close() {
        if (visibility != View.VISIBLE) return
        panel.animate().translationY(panel.height.toFloat()).setDuration(160L)
            .withEndAction { visibility = View.GONE }
            .start()
        onClose?.invoke()
    }

    fun isOpen(): Boolean = visibility == View.VISIBLE

    /** 主面板行标签（验收断言用：应等于契约里 PRIMARY_ROWS 的 label 集合）。 */
    val mainRowLabels: List<String>
        get() = sectionLabels.map { it.text.toString() }

    /** 当前是否显示底栏三格（验收断言用）。 */
    val hasBottomBar: Boolean get() = bottomBar.parent === this

    /** 主行枚举契约（静态暴露，便于单测与文档比对）。 */
    companion object {
        val CONTRACT_ROWS: List<ReaderSettingRow> = ReaderSettingsContract.PRIMARY_ROWS
    }
}
