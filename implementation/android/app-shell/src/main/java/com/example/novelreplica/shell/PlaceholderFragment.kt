package com.example.novelreplica.shell

import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin
import com.example.novelreplica.shell.ui.HomeChromeLayout

/**
 * Tab 占位页：feature Fragment 尚未装配（并行开发期）时的兜底。
 *
 * - `home` 模式：显示 [HomeChromeLayout]（24/48/38dp 三段 + 吸顶）与占位提示，
 *   搜索/分类/频道点击接到 [ShellServices.navigator]，验证路由链路；
 * - `plain` 模式：标题 + 说明（分类/书架/我的 未装配时）。
 */
class PlaceholderFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val title = arguments?.getString(ARG_TITLE).orEmpty()
        val hint = arguments?.getString(ARG_HINT).orEmpty()
        return if (arguments?.getString(ARG_MODE) == MODE_HOME) {
            buildHomePlaceholder(title, hint)
        } else {
            buildPlainPlaceholder(title, hint)
        }
    }

    private fun buildHomePlaceholder(title: String, hint: String): View {
        val chrome = HomeChromeLayout(requireContext(), includeStatusBarSpacer = false)
        chrome.onSearchClick = {
            ShellServices.navigator.openSearch(from = "home")
        }
        chrome.onCategoryClick = {
            ShellServices.navigator.openHome(com.example.novelreplica.shell.nav.HomeChannel.RECOMMEND)
        }
        chrome.setChannels(HomeChromeLayout.DEFAULT_CHANNELS, selectedIndex = 0)
        chrome.contentContainer.addView(
            buildHintBlock(title, hint),
            android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(Tokens.Dimens.SPACE_24) }
        )
        return chrome
    }

    private fun buildPlainPlaceholder(title: String, hint: String): View {
        val root = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(
                dp(Tokens.Dimens.SPACE_24),
                dp(TOOL_BAR_OFFSET_DP),
                dp(Tokens.Dimens.SPACE_24),
                dp(Tokens.Dimens.SPACE_24)
            )
            setBackgroundColor(AppSkin.pageBackground())
        }
        root.addView(
            TextView(requireContext()).apply {
                text = title
                setTextSize(TypedValue.COMPLEX_UNIT_SP, Tokens.TypeSizes.SIZE_18.toFloat())
                setTextColor(AppSkin.primaryText())
                gravity = Gravity.CENTER
            }
        )
        root.addView(
            TextView(requireContext()).apply {
                text = hint
                setTextSize(TypedValue.COMPLEX_UNIT_SP, Tokens.TypeSizes.SIZE_14.toFloat())
                setTextColor(AppSkin.secondaryText())
                gravity = Gravity.CENTER
                setPadding(0, dp(Tokens.Dimens.SPACE_12), 0, 0)
            }
        )
        return root
    }

    private fun buildHintBlock(title: String, hint: String): View {
        val block = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                dp(Tokens.Dimens.SPACE_PAGE_H),
                dp(Tokens.Dimens.SPACE_16),
                dp(Tokens.Dimens.SPACE_PAGE_H),
                dp(Tokens.Dimens.SPACE_16)
            )
            setBackgroundColor(AppSkin.cardBackground())
        }
        block.addView(
            TextView(requireContext()).apply {
                text = title
                setTextSize(TypedValue.COMPLEX_UNIT_SP, Tokens.TypeSizes.SIZE_16.toFloat())
                setTextColor(AppSkin.primaryText())
            }
        )
        block.addView(
            TextView(requireContext()).apply {
                text = hint
                setTextSize(TypedValue.COMPLEX_UNIT_SP, Tokens.TypeSizes.SIZE_14.toFloat())
                setTextColor(AppSkin.secondaryText())
                setPadding(0, dp(Tokens.Dimens.SPACE_8), 0, 0)
            }
        )
        return block
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val ARG_TITLE: String = "arg_title"
        private const val ARG_HINT: String = "arg_hint"
        private const val ARG_MODE: String = "arg_mode"
        private const val MODE_HOME: String = "home"
        private const val MODE_PLAIN: String = "plain"

        /** 普通占位页顶部留白（约工具栏高度，`Tokens.Dimens.HEIGHT_TOOL_BAR`）。 */
        private const val TOOL_BAR_OFFSET_DP: Int = Tokens.Dimens.HEIGHT_TOOL_BAR

        fun newHomeInstance(title: String, hint: String): PlaceholderFragment =
            PlaceholderFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_TITLE, title)
                    putString(ARG_HINT, hint)
                    putString(ARG_MODE, MODE_HOME)
                }
            }

        fun newPlainInstance(title: String, hint: String): PlaceholderFragment =
            PlaceholderFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_TITLE, title)
                    putString(ARG_HINT, hint)
                    putString(ARG_MODE, MODE_PLAIN)
                }
            }
    }
}
