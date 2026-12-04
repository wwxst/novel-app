package com.example.novelreplica.feature.reader.engine

import android.graphics.Paint
import com.example.novelreplica.core.util.pagination.CharWidthMeasurer
import com.example.novelreplica.core.util.pagination.CjkChars
import com.example.novelreplica.core.util.pagination.CjkTextBreaker

/**
 * Android 侧字宽测量器（T13 验收 1）：
 * - CJK 全宽字符（含中文标点/全角符号）按引擎口径固定 **1.0 em**（= `paint.textSize`），
 *   保证 24dp 下普通行 15 字、段首行 13 字与实测一致；
 * - 其余字符（ASCII/emoji/组合字符）走 `Paint.measureText`，由系统字体决定。
 *
 * `Paint` 的 `textSize` 必须在传入前设为目标正文字号（px）。
 */
class AndroidLineMeasurer(private val paint: Paint) : CharWidthMeasurer {

    override fun widthOf(char: Char): Float =
        if (CjkChars.isFullWidth(char)) {
            paint.textSize
        } else {
            paint.measureText(char.toString())
        }

    companion object {
        /** 便捷工厂：按正文字号创建断行器（paint 归调用方所有，可复用）。 */
        fun breakerFor(paint: Paint): CjkTextBreaker = CjkTextBreaker(AndroidLineMeasurer(paint))
    }
}
