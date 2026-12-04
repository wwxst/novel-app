package com.example.novelreplica.feature.reader.ui

import android.content.Context
import android.os.Looper
import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/**
 * P14 / D-01 回归：阅读器状态提示层（边界 / 降级 / 操作反馈）必须**真实可见**。
 *
 * D-01 根因（P13 设备 + `dumpsys` + 代码三证）：`ReaderStatusOverlay` init 时
 * `visibility = GONE`，旧 `showBoundaryTip()` 只把子 View `tipView` 置 VISIBLE，
 * 从不恢复父层。`View.GONE` 的父层会连同子层一起不绘制，于是：
 * - 首/末页「已到第一页/最后一页」；
 * - 听书无引擎/缺语音包降级提示（`ReaderTtsController.onUnavailable` 调用同一方法）；
 * - 加书架、评论入口、护眼、背景图、自动阅读、缓存进度等
 * 全部静默 —— 即使代码里确实调用了 showBoundaryTip。
 *
 * 本测试直接断言 **父层 visibility**（旧测试的缺口：只测 tipView 文案/状态）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReaderStatusOverlayTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun constructedOverlay_startsGone() {
        val overlay = ReaderStatusOverlay(context)
        assertEquals("覆盖层初始必须 GONE（不遮挡正文）", View.GONE, overlay.visibility)
    }

    @Test
    fun showBoundaryTip_restoresParentLayerVisibility() {
        val overlay = ReaderStatusOverlay(context)
        overlay.showBoundaryTip("已到第一页")

        // D-01 根因断言：父层必须 VISIBLE，否则子层 tipView 永远画不出来。
        assertEquals("提示显示后父层必须 VISIBLE（旧缺陷：恒 GONE）", View.VISIBLE, overlay.visibility)
        assertTrue("提示必须真实可见", overlay.isShowingTip)
        assertEquals("已到第一页", overlay.tipText)
    }

    @Test
    fun tipWorks_afterLoadingCycleThatEndsWithGone() {
        // 真实启动时序：startInitialLoad() → showLoading()（VISIBLE）→ 加载完成 → hide()（GONE）
        // → 用户翻页/点击产生提示。旧实现正是在 hide() 之后所有提示都不可见。
        val overlay = ReaderStatusOverlay(context)
        overlay.showLoading()
        assertTrue(overlay.isShowingLoading)
        overlay.hide()
        assertEquals(View.GONE, overlay.visibility)

        overlay.showBoundaryTip("已到最后一页")
        assertEquals("加载收敛后提示仍必须 VISIBLE", View.VISIBLE, overlay.visibility)
        assertTrue(overlay.isShowingTip)
        assertEquals("已到最后一页", overlay.tipText)
    }

    @Test
    fun ttsDegradationTips_areVisibleLikeBoundaryTips() {
        // 听书降级路径：ReaderActivity 的 onUnavailable = { statusOverlay.showBoundaryTip(it) }。
        val overlay = ReaderStatusOverlay(context)
        val engineTip = "本机未安装可用的系统语音引擎，听书暂不可用（可安装系统 TTS 后再试）"
        overlay.showBoundaryTip(engineTip)

        assertEquals("无引擎降级提示不可再被父层吞掉", View.VISIBLE, overlay.visibility)
        assertTrue(overlay.isShowingTip)
        assertTrue(overlay.tipText.contains("语音引擎"))

        // 缺中文语音包走同一条通路。
        overlay.showBoundaryTip("系统语音引擎缺少中文语音包，听书暂不可用（可在系统设置中安装中文语音）")
        assertEquals(View.VISIBLE, overlay.visibility)
        assertTrue(overlay.tipText.contains("中文语音包"))
    }

    @Test
    fun tipAutoHidesAfterDuration_andParentCollapses() {
        val overlay = ReaderStatusOverlay(context)
        overlay.showBoundaryTip("护眼模式已开启")
        assertTrue(overlay.isShowingTip)

        // 淡入 120ms + 停留 1400ms + 淡出 200ms 后：提示与父层都应自动收起。
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(3))

        assertFalse("提示不得常驻", overlay.isShowingTip)
        assertEquals("提示结束后父层必须收回 GONE（不遮挡正文）", View.GONE, overlay.visibility)
    }

    @Test
    fun secondTip_replacesFirstWithoutHidingParent() {
        val overlay = ReaderStatusOverlay(context)
        overlay.showBoundaryTip("已到第一页")
        overlay.showBoundaryTip("自动阅读已开启")
        assertEquals("连续提示应展示最新一条", "自动阅读已开启", overlay.tipText)
        assertEquals(View.VISIBLE, overlay.visibility)
        assertTrue(overlay.isShowingTip)
    }

    @Test
    fun showLoading_supersedesTip_andKeepsParentVisible() {
        val overlay = ReaderStatusOverlay(context)
        overlay.showBoundaryTip("正在缓存，请稍候…")
        overlay.showLoading()

        assertEquals("loading 状态父层必须 VISIBLE", View.VISIBLE, overlay.visibility)
        assertTrue(overlay.isShowingLoading)
        assertFalse("loading 时不应残留提示", overlay.isShowingTip)
    }

    @Test
    fun showError_isVisible_andHidesTip() {
        val overlay = ReaderStatusOverlay(context)
        overlay.showBoundaryTip("目录尚未加载完成，暂时无法下载")
        overlay.showError()

        assertEquals(View.VISIBLE, overlay.visibility)
        assertTrue(overlay.isShowingError)
        assertFalse(overlay.isShowingTip)
    }

    @Test
    fun hide_collapsesLoadingState() {
        val overlay = ReaderStatusOverlay(context)
        overlay.showLoading()
        assertEquals(View.VISIBLE, overlay.visibility)
        overlay.hide()
        assertEquals(View.GONE, overlay.visibility)
        assertFalse(overlay.isShowingLoading)
    }

    // ------------------------------------------------------------------
    // task-36 / ACC-010：错误态文案不得截断 + 深色主题重试按钮可读
    // ------------------------------------------------------------------

    @Test
    fun errorMessage_keepsWholeCopy_andAllowsMultipleLines() {
        val overlay = ReaderStatusOverlay(context)
        overlay.showError()

        // 缺陷现场 `274-acceptance-reader-error`：「网络出错，请点击重试」被裁成「网络出错，请」。
        assertEquals("网络出错，请点击重试", overlay.errorText)
        assertTrue("错误文案必须允许 ≥2 行（长文案/大字号可换行）", overlay.errorMaxLines >= 2)
    }

    @Test
    fun errorMessage_customCopy_isKeptVerbatim() {
        val overlay = ReaderStatusOverlay(context)
        overlay.showError("数据服务未就绪，请返回重试")
        assertEquals("数据服务未就绪，请返回重试", overlay.errorText)
    }

    @Test
    fun retryButton_usesWhiteTextOnBrandOrangeForEveryTheme() {
        val expected = 0xFFFFFFFF.toInt()
        // 7 档主题轮换：旧实现用 palette.text（夜间为浅灰）压浅色 controlBackground，对比度极低。
        for (themeId in 1..7) {
            val overlay = ReaderStatusOverlay(context)
            overlay.applyTheme(com.example.novelreplica.core.ui.tokens.ReaderTheme.palette(themeId))
            assertEquals("主题 $themeId 下重试按钮必须白字", expected, overlay.retryTextColor)
        }
    }

    // ------------------------------------------------------------------
    // task-40 / P21：阅读器错误态与**首页**错误态同口径（ACC-010 / B-03 复测）
    // ------------------------------------------------------------------

    @Test
    fun errorState_matchesHomeMessagePaddingAndRetryStyle() {
        val overlay = ReaderStatusOverlay(context)
        overlay.showError()

        // 首页 HomeStateViews：文案左右 32dp 安全边距、最多 3 行、重试 16sp 品牌橙胶囊。
        assertEquals("错误文案侧边距必须与首页一致（32dp）", 32, ReaderStatusOverlay.ERROR_SIDE_PADDING_DP)
        val density = context.resources.displayMetrics.density
        assertEquals(
            "错误文案列实际 paddingStart 必须 = 32dp",
            (32 * density).toInt(),
            overlay.errorSidePaddingPx
        )
        assertEquals("重试按钮字号与首页一致（16sp）", 16f, overlay.retryTextSizeSp, 0.5f)
        assertEquals("错误文案最多 3 行（与首页同口径）", 3, overlay.errorMaxLines)
    }
}
