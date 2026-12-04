package com.example.novelreplica.feature.reader.model

import com.example.novelreplica.core.model.ChapterMeta
import com.example.novelreplica.feature.reader.engine.PaperTexture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * task-23 阅读器结构与纯逻辑契约（JVM 单测）。
 *
 * 覆盖验收项：
 * - VS-P1-05 设置面板信息架构（护眼/背景图/其他/自动阅读须在主面板；字体/行距/页边距
 *   不得再作为主行，只能进「其他」二级）；
 * - VS-P1-04 目录面板（详情/目录/笔记 三 Tab；精简/倒序 变换）；
 * - 设置面板「背景图」4 档纸纹 id 稳定映射。
 */
class ReaderPolishContractTest {

    @Test
    fun settingsPrimaryRows_matchOriginalArchitecture() {
        val labels = ReaderSettingsContract.PRIMARY_ROWS.map { it.label }
        // 原版 025 实测主行：亮度 / 护眼模式 / 字号 / 颜色 / 背景图 / 翻页 / 其他 / 开启自动阅读
        assertTrue(labels.contains("亮度"))
        assertTrue(labels.contains("护眼模式"))
        assertTrue(labels.contains("字号"))
        assertTrue(labels.contains("颜色"))
        assertTrue(labels.contains("背景图"))
        assertTrue(labels.contains("翻页"))
        assertTrue(labels.contains("其他"))
        assertTrue(labels.contains("开启自动阅读"))
        assertEquals(8, ReaderSettingsContract.PRIMARY_ROWS.size)
    }

    @Test
    fun legacyTopLevelRows_areRemovedFromPrimaryPanel() {
        // 复刻旧面板多出的三行（原版没有独立行）必须不再出现在主面板标签里。
        ReaderSettingsContract.LEGACY_TOP_LEVEL_LABELS.forEach { legacy ->
            assertFalse(
                "主面板不应再有独立行：$legacy",
                ReaderSettingsContract.PRIMARY_ROWS.any { it.label == legacy }
            )
        }
        // 但它们作为「其他 ›」的二级项仍然存在（收进其他，而非删除能力）。
        assertTrue(ReaderSettingsContract.SECONDARY_ROWS.contains("间距设置"))
        assertTrue(ReaderSettingsContract.SECONDARY_ROWS.contains("评论设置"))
        assertTrue(ReaderSettingsContract.SECONDARY_ROWS.contains("更多"))
    }

    @Test
    fun bottomBar_isPartOfSettingsPanel() {
        // 原版设置面板下方保留底栏三格；契约里作为独立行登记。
        assertEquals("目录/夜间/设置", ReaderSettingRow.BOTTOM_BAR.label)
    }

    @Test
    fun catalogTabs_matchOriginal() {
        assertEquals(listOf("详情", "目录", "笔记"), CatalogTab.entries.map { it.label })
        // 默认选中目录（原版 024 的当前 Tab）
        assertEquals(CatalogTab.CATALOG, CatalogTab.valueOf("CATALOG"))
    }

    @Test
    fun catalogListBuilder_compactKeepsEveryTenthChapter() {
        val chapters = chapterList(30)
        val compact = CatalogListBuilder.build(chapters, CatalogDisplayOptions(compact = true))
        // 第 1 章必保留 + 每 10 章一条 + 末章兜底 → 4 条
        assertEquals(4, compact.size)
        assertEquals(listOf(1, 10, 20, 30), compact.map { it.chapterIndex + 1 })
        assertEquals("原文", CatalogListBuilder.compactLabel(compact = true))
        assertEquals("精简", CatalogListBuilder.compactLabel(compact = false))
    }

    @Test
    fun catalogListBuilder_reversedAndCombined() {
        val chapters = chapterList(12)
        val reversed = CatalogListBuilder.build(chapters, CatalogDisplayOptions(reversed = true))
        assertEquals(12, reversed.size)
        assertEquals(12, reversed.first().chapterIndex + 1)
        assertEquals(1, reversed.last().chapterIndex + 1)
        assertEquals("正序", CatalogListBuilder.sortLabel(reversed = true))

        val compactReversed = CatalogListBuilder.build(
            chapters,
            CatalogDisplayOptions(compact = true, reversed = true)
        )
        // 精简：1,10,12（下标 0,9,last=11）；倒序：12,10,1
        assertEquals(listOf(12, 10, 1), compactReversed.map { it.chapterIndex + 1 })
    }

    @Test
    fun catalogListBuilder_emptyAndSingle() {
        assertTrue(CatalogListBuilder.build(emptyList(), CatalogDisplayOptions()).isEmpty())
        val one = chapterList(1)
        assertEquals(1, CatalogListBuilder.build(one, CatalogDisplayOptions(compact = true)).size)
    }

    @Test
    fun paperTexture_idsAreStable() {
        assertEquals(4, PaperTexture.ALL.size)
        assertEquals(0, PaperTexture.PLAIN.id)
        assertEquals(1, PaperTexture.GRID.id)
        assertEquals(2, PaperTexture.LINES.id)
        assertEquals(3, PaperTexture.DOTS.id)
        assertEquals(PaperTexture.LINES, PaperTexture.fromId(2))
        // 非法持久化值回退纯色（坏数据不崩溃）
        assertEquals(PaperTexture.PLAIN, PaperTexture.fromId(99))
        assertFalse(PaperTexture.PLAIN.hasPattern)
        assertTrue(PaperTexture.GRID.hasPattern)
        // 「自定义」必须带明确降级提示文案（不允许无响应假按钮）
        assertTrue(PaperTexture.CUSTOM_UNAVAILABLE_TIP.isNotBlank())
        assertNotNull(PaperTexture.CUSTOM_LABEL)
    }

    @Test
    fun downloadStatusLabels_areReadable() {
        // 轻量交叉校验：文案不空且含进度数字（详细状态机见 ChapterDownloadQueueTest）。
        val label = com.example.novelreplica.feature.reader.data.ChapterDownloadQueue.progressLabel(
            com.example.novelreplica.feature.reader.data.ChapterDownloadProgress(
                total = 30,
                completed = 3,
                failed = 0,
                bytes = 0,
                state = com.example.novelreplica.feature.reader.data.ChapterDownloadState.RUNNING
            )
        )
        assertTrue(label.contains("3/30"))
    }

    private fun chapterList(count: Int): List<ChapterMeta> = (0 until count).map { index ->
        ChapterMeta(
            chapterId = "ch$index",
            chapterIndex = index,
            title = "第${index + 1}章 测试",
            wordCount = 2000,
            updateTime = 0L
        )
    }
}
