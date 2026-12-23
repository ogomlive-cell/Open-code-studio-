package com.example.data

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

/**
 * On-device Text-to-Speech narrator so OpenCode speaks every step, created file,
 * and Autopilot lifecycle transition aloud with live UI state for reactive waveforms.
 */
class VoiceNarrator(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private val pendingQueue = mutableListOf<Pair<String, Boolean>>()
    private val utteranceLabels = mutableMapOf<String, String>()
    private val onDoneCallbacks = mutableMapOf<String, () -> Unit>()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _currentCaption = MutableStateFlow<String?>(null)
    val currentCaption: StateFlow<String?> = _currentCaption.asStateFlow()

    init {
        runCatching {
            tts = TextToSpeech(appContext, this)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val engine = tts ?: return
            val result = engine.setLanguage(Locale.US)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.language = Locale.getDefault()
            }
            engine.setSpeechRate(1.03f)
            engine.setPitch(0.96f)
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                    if (utteranceId != null) {
                        _currentCaption.value = utteranceLabels[utteranceId]
                    }
                }

                override fun onDone(utteranceId: String?) {
                    handleUtteranceFinished(utteranceId)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    handleUtteranceFinished(utteranceId)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    handleUtteranceFinished(utteranceId)
                }
            })
            isInitialized = true
            _isReady.value = true
            flushPending()
        } else {
            _isReady.value = false
        }
    }

    private fun handleUtteranceFinished(utteranceId: String?) {
        val callback = if (utteranceId != null) onDoneCallbacks.remove(utteranceId) else null
        if (utteranceId != null) {
            utteranceLabels.remove(utteranceId)
        }
        if (utteranceLabels.isEmpty()) {
            _isSpeaking.value = false
            _currentCaption.value = null
        }
        callback?.invoke()
    }

    fun speak(
        text: String,
        flush: Boolean = false,
        onComplete: (() -> Unit)? = null
    ) {
        val cleaned = sanitizeForSpeech(text)
        if (cleaned.isBlank()) {
            onComplete?.invoke()
            return
        }

        // Always update caption immediately so UI animates even if TTS engine is still warming up
        _currentCaption.value = cleaned

        if (!isInitialized || tts == null) {
            synchronized(pendingQueue) {
                if (flush) pendingQueue.clear()
                pendingQueue.add(cleaned to flush)
            }
            // Do not block callers if device has no TTS voices
            if (onComplete != null) {
                onComplete.invoke()
            }
            return
        }

        val utteranceId = UUID.randomUUID().toString()
        utteranceLabels[utteranceId] = cleaned
        if (onComplete != null) {
            onDoneCallbacks[utteranceId] = onComplete
        }
        val queueMode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        val code = tts?.speak(cleaned, queueMode, null, utteranceId) ?: TextToSpeech.ERROR
        if (code == TextToSpeech.ERROR) {
            handleUtteranceFinished(utteranceId)
        } else {
            _isSpeaking.value = true
        }
    }

    fun stop() {
        synchronized(pendingQueue) { pendingQueue.clear() }
        utteranceLabels.clear()
        onDoneCallbacks.clear()
        runCatching { tts?.stop() }
        _isSpeaking.value = false
        _currentCaption.value = null
    }

    fun shutdown() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
        isInitialized = false
        _isReady.value = false
    }

    private fun flushPending() {
        val snapshot = synchronized(pendingQueue) {
            val copy = pendingQueue.toList()
            pendingQueue.clear()
            copy
        }
        snapshot.forEach { (text, flush) ->
            speak(text, flush = flush)
        }
    }

    private fun sanitizeForSpeech(raw: String): String {
        return raw
            .replace(Regex("```[\\s\\S]*?```"), " code block generated. ")
            .replace(Regex("`([^`]*)`"), "$1")
            .replace(Regex("[*_#\\[\\]{}|<>~]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(260)
    }

    companion object {
        const val PHRASE_AUTOPILOT_ON = "Activating autopilot."
        const val PHRASE_AUTOPILOT_DONE = "Work is complete, now disabling autopilot mode."

        /**
         * Extracts likely file or directory names mentioned in shell commands or agent output
         * so OpenCode can narrate every file it creates, modifies, or inspects.
         */
        fun extractMentionedFiles(text: String): List<String> {
            val results = linkedSetOf<String>()
            val pattern = Regex(
                """(?:^|[\s'"`/>])([a-zA-Z0-9_\-]+\.(?:kt|java|py|js|ts|tsx|md|json|yaml|yml|xml|txt|sh|gradle|kts|html|css))"""
            )
            pattern.findAll(text).forEach { match ->
                val name = match.groupValues[1].trim()
                if (name.isNotBlank() && name.length <= 48) {
                    results.add(name)
                }
            }
            val mkdirPattern = Regex("""mkdir\s+(?:-p\s+)?([a-zA-Z0-9_./\-]+)""")
            mkdirPattern.findAll(text).forEach { match ->
                val dir = match.groupValues[1].trim().substringAfterLast('/')
                if (dir.isNotBlank()) results.add("folder $dir")
            }
            return results.take(6).toList()
        }
    }
}
