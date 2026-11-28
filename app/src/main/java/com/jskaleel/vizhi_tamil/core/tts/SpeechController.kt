package com.jskaleel.vizhi_tamil.core.tts

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.jskaleel.vizhi_tamil.core.utils.speechSegments
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single owner of the app's [TextToSpeech] engine.
 *
 * - Prefers Google Speech Services ([GOOGLE_TTS_PACKAGE]) whenever it is installed,
 *   even if another engine is the system default, because it ships offline Tamil voices.
 * - Reads text sentence by sentence (see [speechSegments]); each sentence is spoken
 *   with a Tamil or English voice depending on its script, so mixed scans sound right.
 * - Publishes the character range currently being spoken in [playback] so the reader
 *   screen can highlight the word (API 26+) or sentence (older devices).
 *
 * All mutable state is confined to one background thread; TTS IPC calls such as
 * setLanguage can block, so they never run on the main thread.
 */
@Singleton
class SpeechController @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    enum class EngineStatus { NOT_STARTED, INITIALIZING, READY, UNAVAILABLE }

    data class Playback(
        val isSpeaking: Boolean = false,
        /** Absolute character range being spoken right now, or null when idle. */
        val highlight: IntRange? = null,
        /** Offset a resume would start from (start of the current sentence). */
        val position: Int = 0,
        val textLength: Int = 0,
        /** Identifies the text being read so screens ignore another screen's playback. */
        val textKey: String? = null,
    ) {
        val progress: Float
            get() = if (textLength == 0) 0f else (highlight?.last ?: position).toFloat() / textLength
    }

    data class VoiceStatus(
        val engineReady: Boolean = false,
        val googleTtsInstalled: Boolean = false,
        val googleTtsIsDefault: Boolean = false,
        val tamilVoiceInstalled: Boolean = false,
        val englishVoiceInstalled: Boolean = false,
    ) {
        val isComplete: Boolean
            get() = googleTtsInstalled && googleTtsIsDefault && tamilVoiceInstalled && englishVoiceInstalled
    }

    private val dispatcher = Executors.newSingleThreadExecutor { r ->
        Thread(r, "vizhi-tts").apply { isDaemon = true }
    }.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)

    private val _engineStatus = MutableStateFlow(EngineStatus.NOT_STARTED)
    val engineStatus: StateFlow<EngineStatus> = _engineStatus.asStateFlow()

    private val _playback = MutableStateFlow(Playback())
    val playback: StateFlow<Playback> = _playback.asStateFlow()

    // ---- state confined to [dispatcher] ----
    private var tts: TextToSpeech? = null
    private var boundEngine: String? = null
    private var text: String = ""
    private var textKey: String? = null
    private var segments: List<IntRange> = emptyList()
    private var currentSegment = 0
    private var session = 0
    private var rate = 1f

    /** Binds the engine if it is not bound yet. Safe to call repeatedly. */
    fun initialize() {
        scope.launch { if (tts == null) createEngine() }
    }

    /** Re-binds the engine, e.g. after Google Speech Services was installed. */
    fun restart() {
        scope.launch {
            releaseEngine()
            createEngine()
        }
    }

    private fun createEngine() {
        _engineStatus.value = EngineStatus.INITIALIZING
        val engine = if (isGoogleTtsInstalled()) GOOGLE_TTS_PACKAGE else null
        boundEngine = engine
        val listener = TextToSpeech.OnInitListener { status ->
            scope.launch {
                if (status == TextToSpeech.SUCCESS) {
                    tts?.setOnUtteranceProgressListener(progressListener)
                    _engineStatus.value = EngineStatus.READY
                } else {
                    _engineStatus.value = EngineStatus.UNAVAILABLE
                }
            }
        }
        tts = if (engine != null) {
            TextToSpeech(context, listener, engine)
        } else {
            TextToSpeech(context, listener)
        }
    }

    private fun releaseEngine() {
        session++
        runCatching { tts?.stop() }
        runCatching { tts?.shutdown() }
        tts = null
        _playback.value = Playback()
    }

    private suspend fun awaitEngine(): TextToSpeech? {
        if (tts == null) createEngine()
        val status = _engineStatus.first {
            it == EngineStatus.READY || it == EngineStatus.UNAVAILABLE
        }
        return if (status == EngineStatus.READY) tts else null
    }

    /**
     * Starts reading [fullText] aloud from [fromOffset]. [key] identifies the text
     * (e.g. the scan id) so the UI only reflects its own playback.
     */
    fun read(fullText: String, speechRate: Float, key: String, fromOffset: Int = 0) {
        scope.launch {
            val engine = awaitEngine() ?: return@launch
            session++
            engine.stop()
            text = fullText
            textKey = key
            rate = speechRate
            segments = fullText.speechSegments().flatMap { it.chunked(MAX_UTTERANCE_CHARS) }
            if (segments.isEmpty()) {
                _playback.value = Playback(textKey = key)
                return@launch
            }
            val start = segments.indexOfFirst { it.last >= fromOffset }.coerceAtLeast(0)
            currentSegment = start
            engine.setSpeechRate(rate)
            var lastLocale: Locale? = null
            for (index in start until segments.size) {
                val range = segments[index]
                val segmentText = fullText.substring(range.first, range.last + 1)
                val locale = localeFor(segmentText)
                if (locale != lastLocale) {
                    engine.setLanguage(locale)
                    lastLocale = locale
                }
                engine.speak(segmentText, TextToSpeech.QUEUE_ADD, null, readId(session, index))
            }
            _playback.value = Playback(
                isSpeaking = true,
                highlight = segments[start],
                position = segments[start].first,
                textLength = fullText.length,
                textKey = key,
            )
        }
    }

    /** Pauses; [resume] continues from the start of the interrupted sentence. */
    fun pause() {
        scope.launch {
            session++
            tts?.stop()
            val position = segments.getOrNull(currentSegment)?.first ?: 0
            _playback.update { it.copy(isSpeaking = false, highlight = null, position = position) }
        }
    }

    fun resume() {
        scope.launch {
            val key = textKey ?: return@launch
            read(text, rate, key, _playback.value.position)
        }
    }

    /** Applies a new speed; restarts the current sentence if reading. */
    fun setRate(speechRate: Float) {
        scope.launch {
            rate = speechRate
            if (_playback.value.isSpeaking) {
                val key = textKey ?: return@launch
                val position = segments.getOrNull(currentSegment)?.first ?: 0
                read(text, rate, key, position)
            }
        }
    }

    fun stop() {
        scope.launch {
            session++
            tts?.stop()
            _playback.value = Playback()
        }
    }

    /**
     * Speaks a short screen description (accessible mode "screen narration").
     * Never interrupts a document that is being read aloud.
     */
    fun announce(message: String, locale: Locale) {
        scope.launch {
            if (_playback.value.isSpeaking) return@launch
            val engine = awaitEngine() ?: return@launch
            engine.setSpeechRate(1f)
            engine.setLanguage(locale)
            engine.speak(message, TextToSpeech.QUEUE_FLUSH, null, NARRATION_ID)
        }
    }

    /** Speaks a sample sentence in Tamil, then English (voice setup "test" button). */
    fun speakSample(tamil: String, english: String) {
        scope.launch {
            val engine = awaitEngine() ?: return@launch
            session++
            engine.stop()
            _playback.value = Playback()
            engine.setSpeechRate(1f)
            engine.setLanguage(TAMIL)
            engine.speak(tamil, TextToSpeech.QUEUE_FLUSH, null, NARRATION_ID)
            engine.setLanguage(ENGLISH)
            engine.speak(english, TextToSpeech.QUEUE_ADD, null, NARRATION_ID)
        }
    }

    /** Checks Google TTS install/default state and whether offline voices are downloaded. */
    suspend fun voiceStatus(): VoiceStatus = withContext(dispatcher) {
        val googleInstalled = isGoogleTtsInstalled()
        if (googleInstalled && boundEngine != GOOGLE_TTS_PACKAGE) {
            // Google TTS was installed while the app was running: switch to it.
            releaseEngine()
            createEngine()
        }
        val engine = awaitEngine()
        val voices = runCatching { engine?.voices }.getOrNull().orEmpty()
        fun hasOfflineVoice(locale: Locale): Boolean {
            if (voices.isNotEmpty()) {
                return voices.any { voice ->
                    voice.locale.language == locale.language &&
                        TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in voice.features &&
                        !voice.isNetworkConnectionRequired
                }
            }
            val availability = runCatching { engine?.isLanguageAvailable(locale) }.getOrNull()
            return availability != null && availability >= TextToSpeech.LANG_AVAILABLE
        }
        VoiceStatus(
            engineReady = engine != null,
            googleTtsInstalled = googleInstalled,
            googleTtsIsDefault = runCatching { engine?.defaultEngine }.getOrNull() == GOOGLE_TTS_PACKAGE,
            tamilVoiceInstalled = engine != null && hasOfflineVoice(TAMIL),
            englishVoiceInstalled = engine != null && hasOfflineVoice(ENGLISH),
        )
    }

    private val progressListener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {
            val (id, index) = parseReadId(utteranceId) ?: return
            scope.launch {
                if (id != session) return@launch
                currentSegment = index
                val range = segments.getOrNull(index) ?: return@launch
                _playback.update { it.copy(isSpeaking = true, highlight = range, position = range.first) }
            }
        }

        override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val (id, index) = parseReadId(utteranceId) ?: return
            scope.launch {
                if (id != session) return@launch
                val segment = segments.getOrNull(index) ?: return@launch
                val from = (segment.first + start).coerceIn(segment)
                val to = (segment.first + end - 1).coerceIn(from, segment.last)
                _playback.update { it.copy(highlight = from..to) }
            }
        }

        override fun onDone(utteranceId: String?) {
            val (id, index) = parseReadId(utteranceId) ?: return
            scope.launch {
                if (id != session || index != segments.lastIndex) return@launch
                // Finished: next Play starts again from the beginning.
                _playback.value = Playback(textLength = text.length, textKey = textKey)
            }
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) = finishWithError(utteranceId)

        override fun onError(utteranceId: String?, errorCode: Int) = finishWithError(utteranceId)

        private fun finishWithError(utteranceId: String?) {
            val (id, _) = parseReadId(utteranceId) ?: return
            scope.launch {
                if (id != session) return@launch
                _playback.update { it.copy(isSpeaking = false, highlight = null) }
            }
        }
    }

    private fun isGoogleTtsInstalled(): Boolean = isGoogleTtsInstalled(context)

    companion object {
        const val GOOGLE_TTS_PACKAGE = "com.google.android.tts"
        val TAMIL: Locale = Locale("ta", "IN")
        val ENGLISH: Locale = Locale("en", "IN")
        private const val NARRATION_ID = "narration"
        private const val READ_PREFIX = "read"

        // TextToSpeech.getMaxSpeechInputLength() is 4000; stay well below it.
        private const val MAX_UTTERANCE_CHARS = 3_000

        fun isGoogleTtsInstalled(context: Context): Boolean = try {
            context.packageManager.getPackageInfo(GOOGLE_TTS_PACKAGE, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }

        /** Tamil script (U+0B80–U+0BFF) → Tamil voice, anything else → English voice. */
        fun localeFor(text: String): Locale =
            if (text.any { it in '஀'..'௿' }) TAMIL else ENGLISH

        private fun readId(session: Int, index: Int) = "$READ_PREFIX:$session:$index"

        private fun parseReadId(id: String?): Pair<Int, Int>? {
            val parts = id?.split(':') ?: return null
            if (parts.size != 3 || parts[0] != READ_PREFIX) return null
            val session = parts[1].toIntOrNull() ?: return null
            val index = parts[2].toIntOrNull() ?: return null
            return session to index
        }

        private fun IntRange.chunked(size: Int): List<IntRange> =
            if (last - first + 1 <= size) {
                listOf(this)
            } else {
                (first..last step size).map { start -> start..minOf(start + size - 1, last) }
            }
    }
}
