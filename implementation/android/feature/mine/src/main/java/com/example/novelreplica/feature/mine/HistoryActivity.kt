package com.example.novelreplica.feature.mine

import android.content.Context
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.example.novelreplica.core.model.ReadingHistory
import com.example.novelreplica.core.ui.tokens.AppSkin
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.shell.ShellServices
import com.example.novelreplica.shell.nav.ReaderLaunchParams
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * 「我的 → 浏览历史」真实页面（task-24 / ACC-004）。
 *
 * 数据：`ShellServices.data.shelfRepository.getHistory(50)`（Room `reading_history` 表；
 * 阅读器打开一本书即写一条，见 `ReaderActivity.recordReadingHistory`）。
 * 行为：
 * - 点任意一条 → 回阅读器继续阅读（`showCover=false`，阅读器按 `reading_progress` 恢复位置）；
 * - 「清空」→ 二次确认后 `clearHistory()` 真实清库，列表刷新；
 * - 空态 → 「暂无阅读记录」+「去书城找书」。
 *
 * 说明：原版 `RecordActivity` 的完整分组/筛选未取证，本页只做**最小可用**列表，
 * 不臆造原版版式；文案与结构在 ACCEPT-FIXES.md 中登记。
 */
class HistoryActivity : AppCompatActivity() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var listContainer: LinearLayout
    private lateinit var loadingView: TextView
    private lateinit var emptyView: View

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(ShellServices.fontScale?.wrap(newBase) ?: newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        ShellServices.theme?.apply(this)

        val root = FrameLayout(this).apply { setBackgroundColor(AppSkin.pageBackground()) }
        setContentView(root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            root.setPadding(0, bars.top, 0, 0)
            insets
        }

        val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        column.addView(buildHeader(), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44)))

        val scroll = ScrollView(this).apply { isFillViewport = true }
        listContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPaddingDp(Tokens.Dimens.SPACE_16, Tokens.Dimens.SPACE_8, Tokens.Dimens.SPACE_16, Tokens.Dimens.SPACE_24)
        }
        loadingView = textView("加载中…", Tokens.TypeSizes.SIZE_14, AppSkin.secondaryText()).apply {
            gravity = Gravity.CENTER
            setPaddingDp(top = 32)
        }
        emptyView = buildEmptyView()
        listContainer.addView(loadingView)
        listContainer.addView(emptyView)
        scroll.addView(
            listContainer,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        column.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(
            column,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )
    }

    override fun onResume() {
        super.onResume()
        loadHistory()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    // ---------------------------------------------------------------------
    // 视图
    // ---------------------------------------------------------------------

    private fun buildHeader(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPaddingDp(10, 0, 16, 0)
            setBackgroundColor(AppSkin.pageBackground())
        }
        val back = textView(MineStrings.BACK, Tokens.TypeSizes.SIZE_24, AppSkin.primaryText()).apply {
            gravity = Gravity.CENTER
            isClickable = true
            setOnClickListener { finish() }
        }
        row.addView(back, LinearLayout.LayoutParams(dp(40), dp(44)))
        row.addView(
            textView(MineEntry.HISTORY.label, Tokens.TypeSizes.SIZE_18, AppSkin.primaryText(), bold = true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        val clear = textView("清空", Tokens.TypeSizes.SIZE_14, Tokens.Colors.BRAND_ORANGE).apply {
            isClickable = true
            setOnClickListener { confirmClear() }
        }
        row.addView(clear, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        return row
    }

    private fun buildEmptyView(): View {
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPaddingDp(top = 48)
        }
        column.addView(
            textView("暂无阅读记录", Tokens.TypeSizes.SIZE_14, AppSkin.secondaryText()).apply {
                gravity = Gravity.CENTER
            }
        )
        column.addView(
            orangePill("去书城找书") { ShellServices.navigator.openHome() },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = dp(16)
            }
        )
        return column
    }

    private fun render(history: List<ReadingHistory>) {
        loadingView.visibility = View.GONE
        // 保留 loading/empty 两个常驻子 View，其余（历史行）全部重建。
        while (listContainer.childCount > 2) {
            listContainer.removeViewAt(2)
        }
        emptyView.visibility = if (history.isEmpty()) View.VISIBLE else View.GONE
        val now = System.currentTimeMillis()
        history.forEach { item ->
            listContainer.addView(buildRow(item, now))
            listContainer.addView(
                View(this).apply { setBackgroundColor(AppSkin.divider()) },
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(0.5f))
            )
        }
    }

    private fun buildRow(item: ReadingHistory, nowMs: Long): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            setPaddingDp(top = 12, bottom = 12)
            setOnClickListener { openReader(item) }
        }
        row.addView(
            textView(item.bookName, Tokens.TypeSizes.SIZE_15, AppSkin.primaryText(), bold = true).apply {
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }
        )
        val meta = "${item.authorName} · ${HistoryFormatter.resourceLabel(item.resource)}"
        row.addView(
            textView(meta, Tokens.TypeSizes.SIZE_12, AppSkin.secondaryText()).apply {
                setPaddingDp(top = 4)
            }
        )
        row.addView(
            textView(
                HistoryFormatter.relativeTime(nowMs, item.readTime),
                Tokens.TypeSizes.SIZE_11,
                AppSkin.tertiaryText()
            ).apply { setPaddingDp(top = 4) }
        )
        return row
    }

    // ---------------------------------------------------------------------
    // 行为
    // ---------------------------------------------------------------------

    private fun loadHistory() {
        val repository = ShellServices.data?.shelfRepository
        if (repository == null) {
            loadingView.text = "数据服务未就绪"
            loadingView.visibility = View.VISIBLE
            emptyView.visibility = View.GONE
            return
        }
        loadingView.visibility = View.VISIBLE
        scope.launch {
            val history = runCatching { repository.getHistory(HISTORY_LIMIT) }.getOrDefault(emptyList())
            loadingView.text = "加载中…"
            render(history)
        }
    }

    private fun openReader(item: ReadingHistory) {
        ShellServices.navigator.openReader(
            ReaderLaunchParams(
                bookId = item.bookId,
                bookName = item.bookName,
                bookCover = item.coverUrl,
                from = "history",
                source = "history",
                showCover = false
            )
        )
    }

    private fun confirmClear() {
        val repository = ShellServices.data?.shelfRepository ?: return
        AlertDialog.Builder(this)
            .setMessage("确定清空浏览历史吗？")
            .setPositiveButton("清空") { _, _ ->
                scope.launch {
                    runCatching { repository.clearHistory() }
                    toast("已清空浏览历史")
                    loadHistory()
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    companion object {
        /** 列表上限（与 `ShelfRepository.getHistory` 默认 50 条一致）。 */
        const val HISTORY_LIMIT: Int = 50
    }
}
