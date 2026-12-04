package com.example.novelreplica

import android.app.Application
import android.content.Context
import com.example.novelreplica.core.data.DataModule
import com.example.novelreplica.core.data.ReplicaData
import com.example.novelreplica.core.data.api.BookRepository
import com.example.novelreplica.core.data.api.ChapterRepository
import com.example.novelreplica.core.data.api.ProgressRepository
import com.example.novelreplica.core.data.api.SearchRepository
import com.example.novelreplica.core.data.api.ShelfRepository
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.net.api.MockApi
import com.example.novelreplica.core.net.mock.AndroidMockAssetSource
import com.example.novelreplica.core.net.mock.AssetMockApi
import com.example.novelreplica.core.util.time.Clock
import com.example.novelreplica.core.util.time.SystemWallClock
import com.example.novelreplica.feature.detail.DetailFeature
import com.example.novelreplica.feature.home.HomeFeature
import com.example.novelreplica.feature.mine.MineFeature
import com.example.novelreplica.feature.reader.ReaderFeature
import com.example.novelreplica.feature.search.SearchFeature
import com.example.novelreplica.feature.shelf.ShelfFeature
import com.example.novelreplica.shell.AppShellFeature
import com.example.novelreplica.shell.ShellServices
import com.example.novelreplica.shell.font.FontScaleController
import com.example.novelreplica.shell.nav.ReplicaNavigator
import com.example.novelreplica.shell.nav.RootNavigator
import com.example.novelreplica.shell.theme.AppThemeController

/**
 * 进程入口（T07 装配，`ARCHITECTURE.md §4 M1`）。
 *
 * 职责：构造 [AppGraph]（手写 ServiceLocator，不引 Hilt），并把它安装到
 * [ShellServices]，使 feature 模块在 Activity/Fragment 创建前即可取到
 * Navigator / Repository / 主题 / 字号控制器。
 */
class ReplicaApp : Application() {

    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
        graph.installShellServices()
    }
}

/**
 * 应用级依赖容器（构造注入，单例由 [ReplicaApp] 持有）。
 *
 * - 数据层（Room / KV / 缓存 / Repository）见 [ReplicaData]；
 * - 导航实现 [RootNavigator]（Tab 切换委托回 MainActivity）；
 * - 主题/字号控制器由 [ShellServices.install] 基于 AppSettingsStore 创建。
 */
class AppGraph(context: Context) {

    private val appContext: Context = context.applicationContext

    val clock: Clock = SystemWallClock

    /** 数据层容器：Room + KV + 章节缓存 + 全部 Repository（可注入 fake 做单测）。 */
    val data: ReplicaData = ReplicaData(context = appContext, clock = clock)

    /** 模拟后端（场景开关读 `app_settings.key_mock_scenario`；由 ReplicaData 内部装配）。 */
    val mockApi: MockApi get() = data.mockApi

    /** 导航实现：Tab 内切换走 MainActivity，二级页面走显式 Intent。 */
    val navigator: ReplicaNavigator = RootNavigator(
        context = appContext,
        tabSwitcher = { tab -> ShellServices.switchTab(tab) }
    )

    val bookRepository: BookRepository get() = data.bookRepository
    val chapterRepository: ChapterRepository get() = data.chapterRepository
    val shelfRepository: ShelfRepository get() = data.shelfRepository
    val progressRepository: ProgressRepository get() = data.progressRepository
    val searchRepository: SearchRepository get() = data.searchRepository

    val fontScale: FontScaleController? get() = ShellServices.fontScale
    val theme: AppThemeController? get() = ShellServices.theme

    /** 已装配模块清单（debug 冒烟页/日志核对 13 模块装配）。 */
    val moduleIds: List<String> = buildList {
        add(AppShellFeature.MODULE_ID)
        add(HomeFeature.MODULE_ID)
        add(DetailFeature.MODULE_ID)
        add(ReaderFeature.MODULE_ID)
        add(ShelfFeature.MODULE_ID)
        add(SearchFeature.MODULE_ID)
        add(MineFeature.MODULE_ID)
        add(DataModule.MODULE_ID)
        add("core:ui")
        add("core:net")
        add("core:model")
        add("core:util")
    }

    /** 把依赖注入 app-shell 的服务定位器（必须在 Activity 创建前调用）。 */
    fun installShellServices() {
        ShellServices.install(data = data, navigator = navigator)
        // 进度 20s 聚合循环挂在应用级作用域（阅读期间由 reader 触发 flushIfDue）。
        data.progressRepository.startAutoFlush(data.scope)
    }
}

/** 便于 debug 展示的示例书目（读 mock 列表；不参与启动流程）。 */
@Suppress("unused")
internal suspend fun AppGraph.sampleBooks(): List<BookSummary> = bookRepository.getBookList()
