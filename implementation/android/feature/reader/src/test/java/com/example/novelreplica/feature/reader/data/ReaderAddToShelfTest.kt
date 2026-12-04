package com.example.novelreplica.feature.reader.data

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.example.novelreplica.core.data.db.ReplicaDatabase
import com.example.novelreplica.core.data.repo.DefaultShelfRepository
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.feature.reader.ui.ReaderMenuView
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * ACC-001（P0）端到端证据：**点击阅读器菜单「加入书架」→ 真实写 Room → 书架读取 → 重开库仍在**。
 *
 * 与验收报告 §4 #42 的旧结论（`bookshelf` 恒 0 行）对照：
 * - 测试直接构建 [ReaderMenuView]（真实菜单控件），点它的「加入书架」文字按钮；
 * - 回调走 `ReaderActivity` 同款 [AddToShelfAction] + 真实 `DefaultShelfRepository`/Room（**非 Fake**）；
 * - 断言「书架读取」（`getShelf()` 从 DB join `books` 表拿到可渲染的书名）；
 * - 关闭 DB 后重开同一文件（模拟 force-stop 重启）再次 `getShelf()` 仍有该行。
 *
 * 说明：Robolectric（固定 4.13，`@Config(sdk=[34])`）；DB 用文件库而非内存库，才能验证"重启仍在"。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReaderAddToShelfTest {

    private lateinit var context: Context
    private lateinit var db: ReplicaDatabase
    private lateinit var shelfRepository: DefaultShelfRepository

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.deleteDatabase(DB_NAME)
        openDatabase()
    }

    @After
    fun tearDown() {
        db.close()
        context.deleteDatabase(DB_NAME)
    }

    @Test
    fun clickAddToShelf_writesDb_shelfReadsIt_andSurvivesDatabaseReopen() {
        val menu = ReaderMenuView(context)
        var clicked = 0
        var result: AddToShelfResult? = null
        menu.onAddToShelfClick = {
            clicked++
            result = runBlocking { AddToShelfAction(shelfRepository).add(BOOK.bookId, BOOK) }
        }

        findAddToShelfButton(menu).performClick()

        // 1) 点击真的触发了回调（旧实现在这里也"有回调"，所以下面才是关键）。
        assertEquals(1, clicked)
        assertEquals(AddToShelfResult.ADDED, result)

        // 2) 点击 → DB：书架读取立即能看到这本书（books 表 join 出书名）。
        val shelf = runBlocking { shelfRepository.getShelf() }
        assertEquals(1, shelf.size)
        assertEquals(BOOK.bookId, shelf.first().bookId)
        assertEquals(BOOK.name, shelf.first().book?.name)

        // 3) 重启仍在：关闭并重开同一个文件库，等价于进程被杀后冷启动。
        db.close()
        openDatabase()
        val afterRestart = runBlocking { shelfRepository.getShelf() }
        assertEquals(1, afterRestart.size)
        assertEquals(BOOK.bookId, afterRestart.first().bookId)

        // 4) 幂等：重复点击不重复写行，且按钮可切换为「已在书架」。
        val second = runBlocking { AddToShelfAction(shelfRepository).add(BOOK.bookId, BOOK) }
        assertEquals(AddToShelfResult.ALREADY_ON_SHELF, second)
        assertEquals(1, runBlocking { shelfRepository.getShelf() }.size)

        menu.setOnShelf(true)
        assertEquals(AddToShelfAction.LABEL_ON_SHELF, menu.addToShelfLabel)
    }

    @Test
    fun addToShelf_withoutService_reportsExplicitTip() {
        val action = AddToShelfAction(null)
        val result = runBlocking { action.add(BOOK.bookId, BOOK) }
        assertEquals(AddToShelfResult.SERVICE_UNAVAILABLE, result)
        assertEquals(AddToShelfAction.TIP_SERVICE_UNAVAILABLE, AddToShelfAction.tip(result))
    }

    @Test
    fun addToShelf_withBlankBookId_orMissingBook_failsExplicitly() {
        val action = AddToShelfAction(shelfRepository)
        assertEquals(AddToShelfResult.FAILED, runBlocking { action.add("", BOOK) })
        assertEquals(AddToShelfResult.FAILED, runBlocking { action.add(BOOK.bookId, null) })
        assertEquals(AddToShelfAction.TIP_FAILED, AddToShelfAction.tip(AddToShelfResult.FAILED))
    }

    /** ACC-004 的 DB 侧证据：阅读器打开书籍写入的 `reading_history` 可被历史页读回。 */
    @Test
    fun recordReadingHistory_isReadableBackFromHistoryTable() {
        val history = runBlocking {
            shelfRepository.recordHistory(BOOK, resource = "reader")
            shelfRepository.getHistory(10)
        }
        assertEquals(1, history.size)
        assertEquals(BOOK.bookId, history.first().bookId)
        assertEquals(BOOK.name, history.first().bookName)
        assertEquals("reader", history.first().resource)
    }

    // ------------------------------------------------------------------

    private fun openDatabase() {
        db = ReplicaDatabase.build(context, DB_NAME)
        shelfRepository = DefaultShelfRepository(
            shelfDao = db.bookshelfDao(),
            historyDao = db.readingHistoryDao(),
            bookDao = db.bookDao()
        )
    }

    private fun findAddToShelfButton(root: View): View {
        val found = findView(root) { it is TextView && it.text?.toString() == AddToShelfAction.LABEL_ADD }
        assertNotNull("阅读器菜单必须存在「加入书架」按钮", found)
        return found!!
    }

    private fun findView(root: View, predicate: (View) -> Boolean): View? {
        if (predicate(root)) return root
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) {
                findView(root.getChildAt(index), predicate)?.let { return it }
            }
        }
        return null
    }

    private companion object {
        const val DB_NAME: String = "reader-add-shelf-test.db"

        val BOOK: BookSummary = BookSummary(
            bookId = "9000000000000000002",
            name = "测试书·加入书架",
            author = "测试作者",
            abstraction = "用于验证加入书架链路的本地测试书。",
            category = "都市",
            tags = listOf("都市", "现实"),
            serialCount = 30,
            isFinish = 0,
            wordNumber = 120_000L,
            score = "9.6",
            readCount = 10_000L,
            coverUrl = "mock://covers/test-add-shelf",
            colorDominate = "#5B8FE8",
            lastChapterTitle = "第30章 测试终章",
            lastChapterUpdateTime = 1_700_000_000_000L
        )
    }
}
