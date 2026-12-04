package com.example.novelreplica.feature.reader.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

/** 听书播放态（悬浮球图标 / 提示文案据此切换）。 */
enum class TtsPlaybackState {
    /** 未播放。 */
    IDLE,

    /** 朗读中。 */
    PLAYING,

    /** 暂停。 */
    PAUSED
}

/**
 * 阅读器本地 TTS 控制器（task-23 / VS-P1-03 听书悬浮球 + 详情「听书」入口）。
 *
 * 真实行为：调用系统 `TextToSpeech` 朗读当前页文本；**没有系统语音引擎/中文语音包时**
 * 通过 [onUnavailable] 给出明确降级提示（不是无响应假按钮）。
 *
 * 生命周期：Activity onCreate 创建 → onDestroy [release]；引擎初始化是异步的，
 * 初始化完成前到达的朗读请求会暂存并在就绪后播放。
 */
class ReaderTtsController(
    context: Context,
    private val onState: (TtsPlaybackState) -> Unit,
    private val onUnavailable: (String) -> Unit
) {

    private var tts: TextToSpeech? = null

    @Volatile
    private var initialized: Boolean = false

    @Volatile
    private var failed: Boolean = false

    private var pendingText: String? = null
    private var state: TtsPlaybackState = TtsPlaybackState.IDLE
    private val appContext = context.applicationContext

    /** 最近一次朗读文本（暂停后继续时重播）。 */
    private var lastText: String = ""

    /** 朗读当前页文本；返回是否已发出朗读请求（false = 引擎不可用，已回调提示）。 */
    fun speak(text: String): Boolean {
        val content = text.trim()
        if (content.isEmpty()) {
            onUnavailable("当前页没有可朗读的文字")
            return false
        }
        lastText = content
        when {
            failed -> {
                onUnavailable(UNAVAILABLE_ENGINE_TIP)
                return false
            }

            !initialized -> {
                pendingText = content
                ensureEngine()
                return !failed
            }

            else -> {
                startSpeaking(content)
                return true
            }
        }
    }

    /** 播放/暂停切换（悬浮球点击）。返回操作后的播放态。 */
    fun toggle(text: String): TtsPlaybackState {
        return when (state) {
            TtsPlaybackState.PLAYING -> {
                pause()
                TtsPlaybackState.PAUSED
            }

            TtsPlaybackState.PAUSED -> {
                resume()
                TtsPlaybackState.PLAYING
            }

            TtsPlaybackState.IDLE -> {
                if (!speak(text)) {
                    setState(TtsPlaybackState.IDLE)
                    TtsPlaybackState.IDLE
                } else {
                    setState(TtsPlaybackState.PLAYING)
                    TtsPlaybackState.PLAYING
                }
            }
        }
    }

    fun pause() {
        tts?.stop()
        setState(TtsPlaybackState.PAUSED)
    }

    fun resume() {
        if (lastText.isEmpty()) {
            setState(TtsPlaybackState.IDLE)
            return
        }
        speak(lastText)
        setState(TtsPlaybackState.PLAYING)
    }

    fun stop() {
        tts?.stop()
        pendingText = null
        setState(TtsPlaybackState.IDLE)
    }

    fun release() {
        pendingText = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        initialized = false
        setState(TtsPlaybackState.IDLE)
    }

    private fun ensureEngine() {
        if (tts != null || failed) return
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts
                    if (engine == null) {
                        markUnavailable(UNAVAILABLE_ENGINE_TIP)
                        return@TextToSpeech
                    }
                    val language = runCatching { engine.setLanguage(Locale.CHINA) }
                        .getOrElse { TextToSpeech.LANG_NOT_SUPPORTED }
                    if (language == TextToSpeech.LANG_MISSING_DATA ||
                        language == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        markUnavailable(UNAVAILABLE_LANGUAGE_TIP)
                        return@TextToSpeech
                    }
                    engine.setSpeechRate(1.0f)
                    initialized = true
                    val text = pendingText
                    pendingText = null
                    if (text != null) startSpeaking(text)
                } else {
                    markUnavailable(UNAVAILABLE_ENGINE_TIP)
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "TTS 初始化异常", t)
            markUnavailable(UNAVAILABLE_ENGINE_TIP)
        }
    }

    private fun startSpeaking(text: String) {
        val engine = tts
        if (engine == null) {
            markUnavailable(UNAVAILABLE_ENGINE_TIP)
            return
        }
        val chunks = TtsTextBuilder.chunk(text)
        chunks.forEachIndexed { index, chunk ->
            val mode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val result = runCatching {
                @Suppress("DEPRECATION")
                engine.speak(chunk, mode, null, "$UTTERANCE_PREFIX$index")
            }.getOrElse { -1 }
            if (result == TextToSpeech.ERROR) {
                markUnavailable(UNAVAILABLE_ENGINE_TIP)
                return
            }
        }
        setState(TtsPlaybackState.PLAYING)
    }

    private fun markUnavailable(message: String) {
        failed = true
        initialized = false
        setState(TtsPlaybackState.IDLE)
        onUnavailable(message)
    }

    private fun setState(newState: TtsPlaybackState) {
        if (state == newState) return
        state = newState
        onState(newState)
    }

    companion object {
        private const val TAG: String = "ReaderTts"
        private const val UTTERANCE_PREFIX: String = "reader_page_"

        /** 降级提示：无引擎。 */
        const val UNAVAILABLE_ENGINE_TIP: String =
            "本机未安装可用的系统语音引擎，听书暂不可用（可安装系统 TTS 后再试）"

        /** 降级提示：缺中文语音包。 */
        const val UNAVAILABLE_LANGUAGE_TIP: String =
            "系统语音引擎缺少中文语音包，听书暂不可用（可在系统设置中安装中文语音）"
    }
}
