package com.example.novelreplica.shell

import com.example.novelreplica.core.data.kv.InMemoryKvStore
import com.example.novelreplica.core.data.repo.DefaultAppSettingsStore
import com.example.novelreplica.shell.font.FontScaleController
import com.example.novelreplica.shell.nav.ActivityNames
import com.example.novelreplica.shell.nav.HomeChannel
import com.example.novelreplica.shell.nav.NoopNavigator
import com.example.novelreplica.shell.nav.ReaderLaunchParams
import com.example.novelreplica.shell.nav.ReplicaExtras
import com.example.novelreplica.shell.nav.ReplicaNavigator
import com.example.novelreplica.shell.nav.ShellTab
import com.example.novelreplica.shell.nav.ShellTabs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 底部 Tab 配置（T07 验收 2：4 tab 且可配置为 3 tab）。 */
class ShellTabsTest {

    @Test
    fun `default config is four text tabs in original order`() {
        assertEquals(
            listOf(ShellTab.HOME, ShellTab.CATEGORY, ShellTab.SHELF, ShellTab.MINE),
            ShellTabs.all(includeCategory = true)
        )
    }

    @Test
    fun `category tab can be removed to get three tabs`() {
        val tabs = ShellTabs.all(includeCategory = false)
        assertEquals(3, tabs.size)
        assertFalse(tabs.contains(ShellTab.CATEGORY))
        assertEquals(listOf(ShellTab.HOME, ShellTab.SHELF, ShellTab.MINE), tabs)
    }

    @Test
    fun `tab index is contiguous and fromIndex is safe`() {
        assertEquals(listOf(0, 1, 2, 3), ShellTab.entries.map { it.index })
        assertEquals(ShellTab.HOME, ShellTab.fromIndex(0))
        assertEquals(ShellTab.CATEGORY, ShellTab.fromIndex(1))
        assertEquals(ShellTab.SHELF, ShellTab.fromIndex(2))
        assertEquals(ShellTab.MINE, ShellTab.fromIndex(3))
        // 越界/坏数据回退书城（不崩溃）。
        assertEquals(ShellTab.HOME, ShellTab.fromIndex(99))
        assertEquals(ShellTab.HOME, ShellTab.fromIndex(-1))
    }
}

/** 阅读器启动参数（ARCHITECTURE §6.1 缩减投影）。 */
class ReaderLaunchParamsTest {

    @Test
    fun `defaults match architecture contract`() {
        val params = ReaderLaunchParams(bookId = "b1")
        assertEquals("b1", params.bookId)
        assertEquals("", params.bookName)
        assertEquals("", params.bookCover)
        assertNull(params.chapterId)
        assertEquals(0, params.chapterIndex)
        assertEquals(0, params.pageIndex)
        assertEquals("home", params.from)
        assertEquals("home", params.source)
        assertTrue(params.showCover)
        assertFalse(params.enterBookend)
        assertEquals(-1, params.targetParagraph)
    }

    @Test
    fun `showCover false means direct reading from history`() {
        val params = ReaderLaunchParams(
            bookId = "b1",
            chapterId = "c1",
            chapterIndex = 3,
            pageIndex = 7,
            from = "history",
            showCover = false
        )
        assertFalse(params.showCover)
        assertEquals("c1", params.chapterId)
        assertEquals(7, params.pageIndex)
    }

    @Test
    fun `intent extras keys are frozen and distinct`() {
        val keys = listOf(
            ReplicaExtras.TAB,
            ReplicaExtras.HOME_CHANNEL,
            ReplicaExtras.BOOK_ID,
            ReplicaExtras.BOOK_NAME,
            ReplicaExtras.BOOK_COVER,
            ReplicaExtras.CHAPTER_ID,
            ReplicaExtras.CHAPTER_INDEX,
            ReplicaExtras.PAGE_INDEX,
            ReplicaExtras.FROM,
            ReplicaExtras.SOURCE,
            ReplicaExtras.SHOW_COVER,
            ReplicaExtras.ENTER_BOOKEND,
            ReplicaExtras.TARGET_PARAGRAPH,
            ReplicaExtras.KEYWORD,
            ReplicaExtras.RANK_TAB_ID
        )
        assertEquals(keys.size, keys.toSet().size)
        keys.forEach { assertTrue(it.isNotBlank()) }
    }

    @Test
    fun `activity class names are fully qualified feature entry points`() {
        assertEquals("com.example.novelreplica.shell.MainActivity", ActivityNames.MAIN)
        // 阅读器实际实现位于 .ui 子包（feature:reader 的 manifest 声明 .ui.ReaderActivity）；
        // 任务书给出的包名保留为 legacy 候选。
        assertEquals("com.example.novelreplica.feature.reader.ui.ReaderActivity", ActivityNames.READER)
        assertEquals("com.example.novelreplica.feature.reader.ReaderActivity", ActivityNames.READER_LEGACY)
        assertEquals("com.example.novelreplica.feature.detail.BookDetailActivity", ActivityNames.DETAIL)
        assertEquals("com.example.novelreplica.feature.search.SearchActivity", ActivityNames.SEARCH)
        assertEquals("com.example.novelreplica.feature.mine.SettingsActivity", ActivityNames.SETTINGS)
        assertEquals("com.example.novelreplica.feature.home.RankFullActivity", ActivityNames.RANK_FULL)
        // 未装配的 feature 类解析为 null（不抛异常）。
        assertNull(ActivityNames.resolve("com.example.novelreplica.does.NotExist"))
    }
}

/** 导航空实现：未装配 feature 时不得崩溃。 */
class NoopNavigatorTest {

    @Test
    fun `noop navigator swallows all routes`() {
        val navigator: ReplicaNavigator = NoopNavigator
        navigator.openHome()
        navigator.openHome(HomeChannel.NOVEL)
        navigator.openSearch("测试", "home")
        navigator.openRankFull("recommend")
        navigator.openDetail("b1")
        navigator.openReader(ReaderLaunchParams(bookId = "b1"))
        navigator.openShelf()
        navigator.openMine()
        navigator.openSettings()
    }

    @Test
    fun `shell services are safe before install`() {
        ShellServices.reset()
        assertFalse(ShellServices.isInstalled)
        assertFalse(ShellServices.switchTab(ShellTab.SHELF))
        assertEquals(NoopNavigator, ShellServices.navigator)
        assertNull(ShellServices.data)
        assertNull(ShellServices.fontScale)
        assertNull(ShellServices.theme)
    }
}

/** 全局字号 5 档（T07 验收 5；数值来自 Tokens / data-schema §4.3）。 */
class FontScaleControllerTest {

    private fun controller(): FontScaleController =
        FontScaleController(DefaultAppSettingsStore(InMemoryKvStore()))

    @Test
    fun `five levels match design tokens`() {
        assertEquals(listOf(0.85f, 1.0f, 1.15f, 1.3f, 1.5f), FontScaleController.LEVELS)
        // 档位 1 基 1..5；档 2 = 标准 1.0x（data-schema §4.3 默认 2）。
        assertEquals(0.85f, FontScaleController.scaleFor(1), 0f)
        assertEquals(1.0f, FontScaleController.scaleFor(2), 0f)
        assertEquals(1.15f, FontScaleController.scaleFor(3), 0f)
        assertEquals(1.3f, FontScaleController.scaleFor(4), 0f)
        assertEquals(1.5f, FontScaleController.scaleFor(5), 0f)
        // 越界回退 1.0（坏数据不崩溃）。
        assertEquals(1.0f, FontScaleController.scaleFor(0), 0f)
        assertEquals(1.0f, FontScaleController.scaleFor(9), 0f)
    }

    @Test
    fun `default level is standard and setters validate`() {
        val controller = controller()
        assertEquals(FontScaleController.DEFAULT_LEVEL, controller.level.value)
        assertEquals(1.0f, controller.scale, 0f)
        assertTrue(controller.setLevel(5))
        assertEquals(1.5f, controller.scale, 0f)
        assertFalse(controller.setLevel(6))
        assertEquals(1.5f, controller.scale, 0f)
        assertTrue(FontScaleController.isValidLevel(1))
        assertFalse(FontScaleController.isValidLevel(0))
    }
}

/** Tab Fragment 反射解析器：类名冻结（feature 组按此实现即可自动装配）。 */
class ShellFragmentResolverTest {

    @Test
    fun `frozen fragment class names per tab`() {
        assertEquals(
            listOf("com.example.novelreplica.feature.home.HomeFragment"),
            ShellFragmentResolver.fragmentClassNames(ShellTab.HOME)
        )
        assertEquals(
            listOf("com.example.novelreplica.feature.shelf.ShelfFragment"),
            ShellFragmentResolver.fragmentClassNames(ShellTab.SHELF)
        )
        assertEquals(
            listOf("com.example.novelreplica.feature.mine.MineFragment"),
            ShellFragmentResolver.fragmentClassNames(ShellTab.MINE)
        )
        assertNotNull(ShellFragmentResolver.fragmentClassNames(ShellTab.CATEGORY).firstOrNull())
    }

    @Test
    fun `unresolvable class returns null instead of crashing`() {
        assertNull(ShellFragmentResolver.resolve(ShellTab.HOME, classLoader = null))
    }
}

/**
 * task-40 / P21：外壳底栏可见性回调（ACC-012 ⑦ 书架多选态隐藏 4 Tab）。
 *
 * feature 模块无法编译期引用 MainActivity，故通过 [ShellServices] 回调注册；
 * 未注册时必须静默 no-op（单测/预览环境不崩溃）。
 */
class ShellBottomBarControllerTest {

    @Test
    fun `controller receives visibility requests and detaches safely`() {
        ShellServices.reset()
        val seen = mutableListOf<Boolean>()
        try {
            ShellServices.setBottomBarVisible(false) // 未注册 → no-op，不崩
            ShellServices.attachBottomBarController { seen += it }
            ShellServices.setBottomBarVisible(false)
            ShellServices.setBottomBarVisible(true)
            assertEquals(listOf(false, true), seen)
            ShellServices.attachBottomBarController(null)
            ShellServices.setBottomBarVisible(false)
            assertEquals("detach 后不得再收到回调", 2, seen.size)
        } finally {
            ShellServices.attachBottomBarController(null)
            ShellServices.reset()
        }
    }
}
