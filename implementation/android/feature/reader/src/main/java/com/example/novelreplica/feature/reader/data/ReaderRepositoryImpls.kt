package com.example.novelreplica.feature.reader.data

import android.content.Context
import com.example.novelreplica.core.net.api.MockApi
import com.example.novelreplica.core.model.BookDetail
import com.example.novelreplica.core.model.Catalog
import com.example.novelreplica.core.model.ChapterContent

/** 生产默认实现：委托 `:core:net` 的 MockApi（本地 assets，无真实网络）。 */
class MockApiReaderRepository(private val api: MockApi) : ReaderRepository {
    override suspend fun getBookDetail(bookId: String): BookDetail = api.getBookDetail(bookId)

    override suspend fun getCatalog(bookId: String): Catalog = api.getCatalog(bookId)

    override suspend fun getChapter(bookId: String, chapterId: String): ChapterContent =
        api.getChapter(bookId, chapterId)
}

/**
 * 内存假实现（JVM 单测 / 无网络演示用）。可直接构造一本书的目录与章节。
 *
 * **TODO(主控)**：`core:data` 的章节仓库（内存→文件 TTL24h→MockApi 三级缓存）就绪后删除本类。
 */
class InMemoryReaderRepository(
    private val bookDetail: BookDetail,
    private val catalog: Catalog,
    chapters: List<ChapterContent>
) : ReaderRepository {
    private val chaptersById: Map<String, ChapterContent> = chapters.associateBy { it.chapterId }

    override suspend fun getBookDetail(bookId: String): BookDetail = bookDetail

    override suspend fun getCatalog(bookId: String): Catalog = catalog

    override suspend fun getChapter(bookId: String, chapterId: String): ChapterContent =
        chaptersById[chapterId] ?: error("章节不存在: $chapterId")
}

/**
 * 进度仓库的**兜底**实现：SharedPreferences 持久化（仅在 `ShellServices` 未装配时使用）。
 *
 * Q2 P0-01 修复后运行时不再走这里：`ReaderActivity` 优先注入
 * [CoreDataReadingProgressRepository]（`:core:data` → Room），与书架/首页共用同一份进度。
 * 保留本类只为「无 Application 的预览 / 孤立单测」不崩溃。
 */
class PrefsReadingProgressRepository(context: Context) : ReadingProgressRepository {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override suspend fun load(bookId: String): ReadingProgressSnapshot? {
        val prefix = "$bookId:"
        if (!prefs.contains(prefix + KEY_CHAPTER_ID)) return null
        return ReadingProgressSnapshot(
            bookId = bookId,
            chapterId = prefs.getString(prefix + KEY_CHAPTER_ID, "") ?: return null,
            chapterIndex = prefs.getInt(prefix + KEY_CHAPTER_INDEX, 0),
            pageIndex = prefs.getInt(prefix + KEY_PAGE_INDEX, 0),
            paragraphIndex = prefs.getInt(prefix + KEY_PARAGRAPH_INDEX, 0),
            charOffsetInParagraph = prefs.getInt(prefix + KEY_CHAR_OFFSET_IN_PARAGRAPH, 0),
            lineInParagraphOffset = prefs.getInt(prefix + KEY_LINE_OFFSET, 0),
            charOffsetInChapter = prefs.getInt(prefix + KEY_CHAR_OFFSET_IN_CHAPTER, 0),
            layoutFingerprint = prefs.getString(prefix + KEY_FINGERPRINT, "") ?: "",
            updatedAtMs = prefs.getLong(prefix + KEY_UPDATED_AT, 0L)
        )
    }

    override suspend fun save(snapshot: ReadingProgressSnapshot) {
        val prefix = "${snapshot.bookId}:"
        prefs.edit()
            .putString(prefix + KEY_CHAPTER_ID, snapshot.chapterId)
            .putInt(prefix + KEY_CHAPTER_INDEX, snapshot.chapterIndex)
            .putInt(prefix + KEY_PAGE_INDEX, snapshot.pageIndex)
            .putInt(prefix + KEY_PARAGRAPH_INDEX, snapshot.paragraphIndex)
            .putInt(prefix + KEY_CHAR_OFFSET_IN_PARAGRAPH, snapshot.charOffsetInParagraph)
            .putInt(prefix + KEY_LINE_OFFSET, snapshot.lineInParagraphOffset)
            .putInt(prefix + KEY_CHAR_OFFSET_IN_CHAPTER, snapshot.charOffsetInChapter)
            .putString(prefix + KEY_FINGERPRINT, snapshot.layoutFingerprint)
            .putLong(prefix + KEY_UPDATED_AT, snapshot.updatedAtMs)
            .apply()
    }

    companion object {
        const val PREFS_NAME: String = "reader_progress"
        private const val KEY_CHAPTER_ID = "chapter_id"
        private const val KEY_CHAPTER_INDEX = "chapter_index"
        private const val KEY_PAGE_INDEX = "page_index"
        private const val KEY_PARAGRAPH_INDEX = "paragraph_index"
        private const val KEY_CHAR_OFFSET_IN_PARAGRAPH = "char_offset_in_paragraph"
        private const val KEY_LINE_OFFSET = "line_in_paragraph_offset"
        private const val KEY_CHAR_OFFSET_IN_CHAPTER = "char_offset_in_chapter"
        private const val KEY_FINGERPRINT = "layout_fingerprint"
        private const val KEY_UPDATED_AT = "updated_at_ms"
    }
}

/** 进度仓库内存实现（单测用）。 */
class InMemoryReadingProgressRepository(
    initial: Map<String, ReadingProgressSnapshot> = emptyMap()
) : ReadingProgressRepository {
    private val store = LinkedHashMap<String, ReadingProgressSnapshot>(initial)

    override suspend fun load(bookId: String): ReadingProgressSnapshot? = store[bookId]

    override suspend fun save(snapshot: ReadingProgressSnapshot) {
        store[snapshot.bookId] = snapshot
    }
}
