package com.example.novelreplica.feature.home

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.novelreplica.feature.home.ui.CategoryPageView
import com.example.novelreplica.shell.ShellServices
import kotlinx.coroutines.launch

/**
 * 分类 Tab（`ShellTab.CATEGORY` 的冻结 FQN：`com.example.novelreplica.feature.home.CategoryFragment`）。
 *
 * task-23 / VS-P1-06：**由占位页改为真实页面**。
 * - 页面结构与交互见 [CategoryPageView]（一级分组 → 二级分类宫格 → 分类书单 → 书卡进详情）；
 * - 分类树为**自写 mock**（[com.example.novelreplica.feature.home.model.CategoryCatalog]），
 *   原版分类页无实测证据，本实现已在 UI 与 WAVE2-STATUS.md 中标注「推断实现」；
 * - 书籍列表复用 `:core:data` 的 `BookRepository.getBookList()`（离线 mock），不接原服务。
 */
class CategoryFragment : Fragment() {

    private lateinit var pageView: CategoryPageView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        pageView = CategoryPageView(requireContext()).apply {
            // 原版点书卡直接进 ReaderActivity 扉页；复刻由阅读器封面态（MODE_COVER）承载。
            onBookClick = { bookId ->
                ShellServices.navigator.openReader(
                    com.example.novelreplica.shell.nav.ReaderLaunchParams(
                        bookId = bookId,
                        from = "category",
                        source = "category",
                        showCover = true
                    )
                )
            }
        }
        return pageView
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        loadBooks()
    }

    private fun loadBooks() {
        val repository = ShellServices.data?.bookRepository
        if (repository == null) {
            Log.w(TAG, "BookRepository 未装配：分类页显示空书单（分组/分类宫格仍可浏览）")
            return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching { repository.getBookList() }
                .onSuccess { books -> pageView.bindBooks(books) }
                .onFailure { error -> Log.w(TAG, "分类页书籍加载失败", error) }
        }
    }

    companion object {
        private const val TAG: String = "CategoryFragment"

        /** 冻结 FQN（`ShellFragmentResolver` 反射加载，勿改包名/类名）。 */
        const val FRAGMENT_FQN: String = "com.example.novelreplica.feature.home.CategoryFragment"
    }
}
