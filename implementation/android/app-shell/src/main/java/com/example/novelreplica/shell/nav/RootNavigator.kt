package com.example.novelreplica.shell.nav

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.novelreplica.shell.ShellServices

/**
 * [ReplicaNavigator] 实现（T07 验收 3）。
 *
 * 设计要点：
 * - Tab 切换走 [tabSwitcher]（MainActivity 注册），不重建 Activity；
 * - 二级页面用**显式 Intent + 反射类名**：feature 模块并行开发期间类可能尚不存在，
 *   找不到时打日志并静默降级（不崩溃，避免阻塞其它组集成）；
 * - 每个目标支持多个候选类名（feature 实现可能在 `.ui` 子包），按顺序尝试；
 * - 参数对象 [ReaderLaunchParams] 逐项映射为 Intent extra（key 见 [ReplicaExtras]）。
 */
class RootNavigator(
    private val context: Context,
    private val tabSwitcher: (ShellTab) -> Boolean = { ShellServices.switchTab(it) },
    private val classResolver: (List<String>) -> Class<out android.app.Activity>? = ActivityNames::resolveFirst
) : ReplicaNavigator {

    override fun openHome(channel: HomeChannel) {
        if (tabSwitcher(ShellTab.HOME)) return
        launchClass(listOf(ActivityNames.MAIN)) {
            putExtra(ReplicaExtras.HOME_CHANNEL, channel.name)
        }
    }

    override fun openSearch(keyword: String?, from: String) {
        launchClass(listOf(ActivityNames.SEARCH, ActivityNames.SEARCH_UI)) {
            keyword?.let { putExtra(ReplicaExtras.KEYWORD, it) }
            putExtra(ReplicaExtras.FROM, from)
        }
    }

    override fun openRankFull(tabId: String) {
        launchClass(listOf(ActivityNames.RANK_FULL, ActivityNames.RANK_FULL_UI)) {
            putExtra(ReplicaExtras.RANK_TAB_ID, tabId)
        }
    }

    override fun openDetail(bookId: String, from: String) {
        launchClass(listOf(ActivityNames.DETAIL, ActivityNames.DETAIL_UI)) {
            putExtra(ReplicaExtras.BOOK_ID, bookId)
            putExtra(ReplicaExtras.FROM, from)
        }
    }

    override fun openReader(params: ReaderLaunchParams) {
        launchClass(listOf(ActivityNames.READER, ActivityNames.READER_LEGACY)) {
            putExtra(ReplicaExtras.BOOK_ID, params.bookId)
            putExtra(ReplicaExtras.BOOK_NAME, params.bookName)
            putExtra(ReplicaExtras.BOOK_COVER, params.bookCover)
            params.chapterId?.let { putExtra(ReplicaExtras.CHAPTER_ID, it) }
            putExtra(ReplicaExtras.CHAPTER_INDEX, params.chapterIndex)
            putExtra(ReplicaExtras.PAGE_INDEX, params.pageIndex)
            putExtra(ReplicaExtras.FROM, params.from)
            putExtra(ReplicaExtras.SOURCE, params.source)
            putExtra(ReplicaExtras.SHOW_COVER, params.showCover)
            putExtra(ReplicaExtras.ENTER_BOOKEND, params.enterBookend)
            putExtra(ReplicaExtras.TARGET_PARAGRAPH, params.targetParagraph)
            if (params.autoTts) putExtra(ReplicaExtras.AUTO_TTS, true)
        }
    }

    override fun openShelf() {
        if (!tabSwitcher(ShellTab.SHELF)) launchClass(listOf(ActivityNames.MAIN)) {
            putExtra(ReplicaExtras.TAB, ShellTab.SHELF.name)
        }
    }

    override fun openMine() {
        if (!tabSwitcher(ShellTab.MINE)) launchClass(listOf(ActivityNames.MAIN)) {
            putExtra(ReplicaExtras.TAB, ShellTab.MINE.name)
        }
    }

    override fun openSettings() {
        val launched = launchClass(
            listOf(ActivityNames.SETTINGS, ActivityNames.SETTINGS_UI)
        ) {}
        if (!launched) {
            // 设置页由 :feature:mine 提供；未装配时降级到「我的」Tab。
            if (!tabSwitcher(ShellTab.MINE)) {
                launchClass(listOf(ActivityNames.MAIN)) {
                    putExtra(ReplicaExtras.TAB, ShellTab.MINE.name)
                }
            }
        }
    }

    /** @return 是否成功发出跳转（候选类都不存在时 false）。 */
    private fun launchClass(candidateNames: List<String>, configure: Intent.() -> Unit): Boolean {
        val target = classResolver(candidateNames) ?: run {
            Log.w(TAG, "目标页面尚未由 feature 模块提供，跳过跳转: $candidateNames")
            return false
        }
        val intent = Intent(context, target)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .apply(configure)
        context.startActivity(intent)
        return true
    }

    companion object {
        private const val TAG: String = "ReplicaNavigator"
    }
}

/** 未安装依赖时的空实现（预览/单测用，保证 UI 不崩溃）。 */
object NoopNavigator : ReplicaNavigator {
    override fun openHome(channel: HomeChannel) = Unit
    override fun openSearch(keyword: String?, from: String) = Unit
    override fun openRankFull(tabId: String) = Unit
    override fun openDetail(bookId: String, from: String) = Unit
    override fun openReader(params: ReaderLaunchParams) = Unit
    override fun openShelf() = Unit
    override fun openMine() = Unit
    override fun openSettings() = Unit
}
