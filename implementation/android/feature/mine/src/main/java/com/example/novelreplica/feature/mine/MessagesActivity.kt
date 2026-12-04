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
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.example.novelreplica.core.ui.tokens.AppSkin
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.shell.ShellServices

/**
 * 「我的 → 我的消息」本地 mock 列表页（task-24 / ACC-004）。
 *
 * 说明：复刻无账号/服务端消息能力（`ARCHITECTURE.md §2.2` 无账号体系），
 * 因此本页展示**项目自写**的本地示例消息（[MineMockData.MESSAGES]），页面底部明确标注
 * 「本地 mock 示例数据」，不伪造原版 UGC/服务端内容、不做假已读/假红点。
 */
class MessagesActivity : AppCompatActivity() {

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
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPaddingDp(Tokens.Dimens.SPACE_16, Tokens.Dimens.SPACE_8, Tokens.Dimens.SPACE_16, Tokens.Dimens.SPACE_24)
        }
        MineMockData.MESSAGES.forEachIndexed { index, message ->
            list.addView(buildRow(message))
            if (index < MineMockData.MESSAGES.lastIndex) {
                list.addView(
                    View(this).apply { setBackgroundColor(AppSkin.divider()) },
                    LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(0.5f))
                )
            }
        }
        // 口径透明：明确这是本地 mock 列表，不是真实服务端消息。
        list.addView(
            textView(
                "以上为本地 mock 示例数据（复刻无账号/消息服务）",
                Tokens.TypeSizes.SIZE_11,
                AppSkin.tertiaryText()
            ).apply {
                gravity = Gravity.CENTER
                setPaddingDp(top = 20)
            }
        )
        scroll.addView(
            list,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        column.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(
            column,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )
    }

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
            textView(MineEntry.MESSAGE.label, Tokens.TypeSizes.SIZE_18, AppSkin.primaryText(), bold = true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        return row
    }

    private fun buildRow(message: MineMockData.MockMessage): View {
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPaddingDp(top = 12, bottom = 12)
        }
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(
            textView(message.title, Tokens.TypeSizes.SIZE_15, AppSkin.primaryText(), bold = true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        titleRow.addView(
            textView(message.timeLabel, Tokens.TypeSizes.SIZE_11, AppSkin.tertiaryText()),
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )
        column.addView(titleRow)
        column.addView(
            textView(message.category, Tokens.TypeSizes.SIZE_11, Tokens.Colors.BRAND_ORANGE).apply {
                setPaddingDp(top = 4)
            }
        )
        column.addView(
            textView(message.body, Tokens.TypeSizes.SIZE_12, AppSkin.secondaryText()).apply {
                maxLines = 3
                setPaddingDp(top = 6)
            }
        )
        return column
    }
}
