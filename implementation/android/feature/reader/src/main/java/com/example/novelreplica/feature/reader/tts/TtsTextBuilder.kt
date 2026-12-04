package com.example.novelreplica.feature.reader.tts

import com.example.novelreplica.feature.reader.engine.RenderPage

/**
 * 听书文本构建（纯 Kotlin，JVM 单测覆盖；不依赖 `android.speech.tts`）。
 *
 * 用途：听书悬浮球 / 详情页「听书」入口 → 朗读**当前页**文本。
 * 规则：
 * - 页首章标题单独成段（朗读时先报章名），正文逐行拼接；
 * - 逐行拼接而不是整块拼接，是因为 `RenderLine` 已按屏幕断行，拼接后语义仍是连续文本；
 * - 空页返回空串（调用方据此给"无可读内容"提示）。
 */
object TtsTextBuilder {

    /** 单次 `TextToSpeech.speak` 的最大字符数（引擎对 `QUEUE_ADD` 单条上限约 4000）。 */
    const val MAX_CHUNK_CHARS: Int = 3_800

    /** 当前页可朗读文本（标题 + 行文本，行间不加空格/换行标点；中文直接相接）。 */
    fun pageText(page: RenderPage?): String {
        if (page == null) return ""
        return buildString {
            page.title?.trim()?.takeIf { it.isNotEmpty() }?.let { append(it).append('\u3002') }
            page.lines.forEach { line ->
                val text = line.text.trim()
                if (text.isNotEmpty()) append(text)
            }
        }.trim()
    }

    /** 按 [maxChars] 切块（长页也可能超引擎上限；这里恰好切在句子边界，切不开则硬切）。 */
    fun chunk(text: String, maxChars: Int = MAX_CHUNK_CHARS): List<String> {
        if (text.isEmpty()) return emptyList()
        val limit = maxChars.coerceAtLeast(1)
        if (text.length <= limit) return listOf(text)
        val chunks = ArrayList<String>()
        var start = 0
        while (start < text.length) {
            val end = (start + limit).coerceAtMost(text.length)
            val slice = text.substring(start, end)
            // 优先在标点处断开，让朗读停顿自然。
            val breakAt = slice.lastIndexOfAny(charArrayOf('。', '，', '！', '？', '.', ',', '!', '?'))
            val cut = if (breakAt > limit / 2) start + breakAt + 1 else end
            chunks += text.substring(start, cut)
            start = cut
        }
        return chunks
    }
}
