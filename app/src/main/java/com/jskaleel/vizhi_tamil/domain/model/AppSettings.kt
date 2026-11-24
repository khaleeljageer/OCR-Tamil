package com.jskaleel.vizhi_tamil.domain.model

/**
 * User preferences. OCR language (Tamil + English), page segmentation and the
 * export format (.txt) are intentionally NOT settings any more — they are fixed
 * in [com.jskaleel.vizhi_tamil.core.ocr.OcrConfig] so neither kind of user has to
 * understand OCR internals.
 */
data class AppSettings(
    val onboardingCompleted: Boolean = false,
    val uiMode: UiMode = UiMode.STANDARD,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val textSize: TextSize = TextSize.DEFAULT,
    val readingSpeed: ReadingSpeed = ReadingSpeed.NORMAL,
    val screenNarration: Boolean = true,
    val highContrast: Boolean = false,
    /** Size of the recognised text on the reader screen, independent of [textSize]. */
    val readerTextScale: Float = ReaderTextScale.DEFAULT,
)

/** Bounds for the reader-only text size (A− / A+, slider and pinch-to-zoom). */
object ReaderTextScale {
    const val DEFAULT = 1f
    const val MIN = 0.7f
    const val MAX = 2f
    const val STEP = 0.1f

    fun clamp(scale: Float): Float = scale.coerceIn(MIN, MAX)
}

/**
 * Which of the two app experiences the user picked during onboarding.
 * - [STANDARD]: the Material design — bottom navigation, recent scans on Home, compact UI.
 * - [ACCESSIBLE]: the accessibility-first design for blind / low-vision users — very
 *   large text and buttons, three big actions on Home, spoken screen descriptions and
 *   automatic read-aloud after every scan.
 */
enum class UiMode { STANDARD, ACCESSIBLE }

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Text size steps used by the accessible experience (on top of the system font scale). */
enum class TextSize(val multiplier: Float) {
    SMALL(0.9f),
    DEFAULT(1f),
    LARGE(1.2f),
    LARGER(1.45f),
    LARGEST(1.7f),
}

/** Read-aloud speed; [rate] is passed to TextToSpeech.setSpeechRate. */
enum class ReadingSpeed(val rate: Float) {
    SLOW(0.5f),
    NORMAL(1f),
    FAST(2f),
}
