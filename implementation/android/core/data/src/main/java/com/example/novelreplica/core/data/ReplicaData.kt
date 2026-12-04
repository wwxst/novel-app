package com.example.novelreplica.core.data

import android.content.Context
import com.example.novelreplica.core.data.api.AppSettingsStore
import com.example.novelreplica.core.data.api.BookRepository
import com.example.novelreplica.core.data.api.ChapterRepository
import com.example.novelreplica.core.data.api.DataKeys
import com.example.novelreplica.core.data.api.FollowRepository
import com.example.novelreplica.core.data.api.KvStore
import com.example.novelreplica.core.data.api.ProgressRepository
import com.example.novelreplica.core.data.api.ReaderSettingsStore
import com.example.novelreplica.core.data.api.ReadingTimeRepository
import com.example.novelreplica.core.data.api.SearchRepository
import com.example.novelreplica.core.data.api.ShelfRepository
import com.example.novelreplica.core.data.cache.ChapterFileCache
import com.example.novelreplica.core.data.db.ReplicaDatabase
import com.example.novelreplica.core.data.kv.SharedPrefsKvStore
import com.example.novelreplica.core.data.repo.DefaultAppSettingsStore
import com.example.novelreplica.core.data.repo.DefaultBookRepository
import com.example.novelreplica.core.data.repo.DefaultChapterRepository
import com.example.novelreplica.core.data.repo.DefaultFollowRepository
import com.example.novelreplica.core.data.repo.DefaultProgressRepository
import com.example.novelreplica.core.data.repo.DefaultReaderSettingsStore
import com.example.novelreplica.core.data.repo.DefaultReadingTimeRepository
import com.example.novelreplica.core.data.repo.DefaultSearchRepository
import com.example.novelreplica.core.data.repo.DefaultShelfRepository
import com.example.novelreplica.core.net.api.MockApi
import com.example.novelreplica.core.net.mock.AndroidMockAssetSource
import com.example.novelreplica.core.net.mock.AssetMockApi
import com.example.novelreplica.core.util.time.Clock
import com.example.novelreplica.core.util.time.SystemWallClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File

/**
 * 数据层装配容器（由 `:app` 的 `AppGraph` 持有，单实例）。
 *
 * 构造顺序注意：`appSettings` 先于 `mockApi`，因为 mock 场景开关（`key_mock_scenario`）由它提供。
 * 所有仓库均可通过构造函数注入 fake（单测/预览），本类也提供 `context + mockApi` 便捷入口。
 *
 * feature 模块**不要**直接 new 本类：通过 `:app` 装配的 `ShellServices.data` / `AppGraph` 取接口。
 */
class ReplicaData(
    context: Context,
    private val clock: Clock = SystemWallClock,
    injectedMockApi: MockApi? = null,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) {

    private val appContext: Context = context.applicationContext

    /** App 级设置（`app_settings.xml`）：皮肤 / 全局字号 / 首启门 / mock 场景。 */
    val appSettings: AppSettingsStore =
        DefaultAppSettingsStore(SharedPrefsKvStore(appContext, DataKeys.PREFS_APP_SETTINGS))

    /** 阅读设置（`reader_settings.xml`，键名照搬原版）。 */
    val readerSettings: ReaderSettingsStore =
        DefaultReaderSettingsStore(SharedPrefsKvStore(appContext, DataKeys.PREFS_READER_SETTINGS))

    /** 快速恢复 KV（`reader_last_chapter.xml`，键 `key_last_chapter_id_list`）。 */
    val chapterRecoveryKv: KvStore =
        SharedPrefsKvStore(appContext, DataKeys.PREFS_READER_LAST_CHAPTER)

    /** 本机关注标记（`book_follow.xml`，task-36 / ACC-011）。 */
    val followRepository: FollowRepository by lazy {
        DefaultFollowRepository(SharedPrefsKvStore(appContext, DataKeys.PREFS_BOOK_FOLLOW))
    }

    /** 本机阅读时长（`reading_time.xml`，task-38 / P19 书架「今日已读」）。 */
    val readingTimeRepository: ReadingTimeRepository by lazy {
        DefaultReadingTimeRepository(SharedPrefsKvStore(appContext, DataKeys.PREFS_READING_TIME))
    }

    /** 模拟后端：读 `assets/mock/`，场景由 [appSettings] 驱动。 */
    val mockApi: MockApi = injectedMockApi ?: AssetMockApi(
        AndroidMockAssetSource(appContext),
        scenarioProvider = { appSettings.mockScenario.value }
    )

    /** Room 数据库（懒加载，首次访问建/打开 `replica.db`）。 */
    val database: ReplicaDatabase by lazy { ReplicaDatabase.build(appContext) }

    /** 章节正文文件缓存（`files/chapters/<bookId>/<chapterId>.json`）。 */
    val chapterCache: ChapterFileCache by lazy {
        ChapterFileCache(File(appContext.filesDir, ChapterFileCache.ROOT_SEGMENT), clock)
    }

    val bookRepository: BookRepository by lazy {
        DefaultBookRepository(mockApi, database.bookDao(), clock)
    }

    val chapterRepository: ChapterRepository by lazy {
        DefaultChapterRepository(mockApi, database.chapterDao(), database.chapterContentCacheDao(), chapterCache, clock)
    }

    val shelfRepository: ShelfRepository by lazy {
        DefaultShelfRepository(
            database.bookshelfDao(),
            database.readingHistoryDao(),
            database.bookDao(),
            clock
        )
    }

    val progressRepository: ProgressRepository by lazy {
        DefaultProgressRepository(database.progressDao(), chapterRecoveryKv, clock)
    }

    val searchRepository: SearchRepository by lazy {
        DefaultSearchRepository(mockApi, database.searchHistoryDao(), clock)
    }

    /** 数据层通用协程作用域（进度 20s 聚合等后台任务）。 */
    val scope: CoroutineScope = scope
}
