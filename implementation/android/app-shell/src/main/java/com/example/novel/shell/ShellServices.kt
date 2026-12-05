package com.example.novel.shell

import com.example.novel.core.data.NovelData
import com.example.novel.core.data.api.AppSettingsStore
import com.example.novel.core.data.api.FollowRepository
import com.example.novel.core.data.api.ReaderSettingsStore
import com.example.novel.core.data.api.ReadingTimeRepository
import com.example.novel.shell.font.FontScaleController
import com.example.novel.shell.nav.NoopNavigator
import com.example.novel.shell.nav.NovelNavigator
import com.example.novel.shell.nav.ShellTab
import com.example.novel.shell.theme.AppThemeController

/**
 * App 级服务定位器（手写 ServiceLocator，：不引 Hilt）。
 *
 * 由 `:app` 的 [com.example.novel.NovelApp] 在 `onCreate` 中 [install]；
 * feature 模块通过本对象取 Navigator / 数据仓库 / 主题 / 字体缩放。
 *
 * 说明： 倾向"构造函数注入 navigator"；但 feature 的 Fragment 由
 * `MainActivity` 反射创建（跨模块并行开发、无法编译期引用），只能走本定位器。
 * 这是与架构文档的唯一约定性偏离，已记录到 。
 */
object ShellServices {

    private class Dependencies(
        val data: NovelData,
        val navigator: NovelNavigator
    )

    @Volatile
    private var deps: Dependencies? = null

    @Volatile
    private var tabSwitcher: ((ShellTab) -> Boolean)? = null

    /** 外壳底栏（4 Tab + 悬浮球）可见性控制（⑦）。 */
    @Volatile
    private var bottomBarController: ((Boolean) -> Unit)? = null

    /** 全局字号控制器（读 `app_settings.key_font_scale_level`）。 */
    @Volatile
    var fontScale: FontScaleController? = null
        private set

    /** 皮肤控制器（读 `app_settings.key_skin_mode`）。 */
    @Volatile
    var theme: AppThemeController? = null
        private set

    /** 是否已由 :app 完成装配。 */
    val isInstalled: Boolean get() = deps != null

    /** 数据层容器（Repository / KV / Room / 缓存）；未安装时 null。 */
    val data: NovelData? get() = deps?.data

    val appSettings: AppSettingsStore? get() = deps?.data?.appSettings

    val readerSettings: ReaderSettingsStore? get() = deps?.data?.readerSettings

    /** 详情扉页「关注」本机状态。 */
    val followRepository: FollowRepository? get() = deps?.data?.followRepository

    /** 本机阅读时长（书架「今日已读」）。 */
    val readingTimeRepository: ReadingTimeRepository? get() = deps?.data?.readingTimeRepository

    val navigator: NovelNavigator get() = deps?.navigator ?: NoopNavigator

    /** 由 :app 在 Application.onCreate 调用（必须早于任何 Activity 创建）。 */
    fun install(data: NovelData, navigator: NovelNavigator) {
        deps = Dependencies(data = data, navigator = navigator)
        fontScale = FontScaleController(data.appSettings)
        theme = AppThemeController(data.appSettings)
    }

    /** MainActivity 注册 Tab 切换（返回是否消费了本次切换）。 */
    fun attachTabSwitcher(switcher: ((ShellTab) -> Boolean)?) {
        tabSwitcher = switcher
    }

    fun switchTab(tab: ShellTab): Boolean = tabSwitcher?.invoke(tab) ?: false

    /**
     * MainActivity 注册外壳底栏可见性控制器（⑦）。
     *
     * 书架多选态需要隐藏底部 4 Tab（设计稿多选态底部只有「加入书架/删除」），
     * feature 模块无法编译期引用 app-shell 的 MainActivity，故走本定位器回调。
     */
    fun attachBottomBarController(controller: ((Boolean) -> Unit)?) {
        bottomBarController = controller
    }

    /** 请求显示/隐藏外壳底栏（未注册时静默 no-op：单测/预览环境）。 */
    fun setBottomBarVisible(visible: Boolean) {
        bottomBarController?.invoke(visible)
    }

    /** 单测/预览用：清空装配。 */
    fun reset() {
        deps = null
        tabSwitcher = null
        bottomBarController = null
        fontScale = null
        theme = null
    }
}
