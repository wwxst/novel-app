package com.example.novelreplica.feature.reader.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import com.example.novelreplica.core.ui.tokens.ReaderThemePalette
import com.example.novelreplica.feature.reader.engine.PaginatedChapter
import com.example.novelreplica.feature.reader.engine.RenderPage

/**
 * 自绘阅读页 View（Q2 P1-01 修复后只做薄封装）。
 *
 * 真正的绘制/离屏渲染逻辑已抽到 [ReaderPageRenderer]（无 View/Handler 依赖），
 * 由 `ReaderActivity` 在后台线程预渲染整页 Bitmap，UI 线程只 blit；
 * 本类保留 `onDraw` 直绘能力（调试/离屏复用），排版仍然只来自 [ReaderLayoutSpec]。
 */
class ReaderPageView(context: Context) : View(context) {

    private val renderer = ReaderPageRenderer()
    private var page: RenderPage? = null

    init {
        setWillNotDraw(false)
    }

    /**
     * 绑定一页用于绘制/渲染。
     *
     * @param paged 当前章分页结果（提供字体/几何/主题）。
     * @param page 要绘制的页；null 表示空白页（加载中）。
     */
    fun bind(paged: PaginatedChapter?, page: RenderPage?, palette: ReaderThemePalette) {
        renderer.bind(paged?.spec, palette)
        this.page = page
        invalidate()
    }

    /** 把当前页渲染为整屏位图；尺寸缺省取 View 尺寸。UI 线程请勿调用（走后台预渲染）。 */
    fun renderToBitmap(width: Int = this.width, height: Int = this.height): Bitmap {
        val metrics = resources.displayMetrics
        val w = width.takeIf { it > 0 } ?: metrics.widthPixels
        val h = height.takeIf { it > 0 } ?: metrics.heightPixels
        return renderer.renderToBitmap(page, w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        renderer.draw(canvas, page)
    }
}
