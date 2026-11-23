package com.jskaleel.vizhi_tamil.ui.components

import android.content.Context
import android.view.accessibility.AccessibilityManager
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.os.ConfigurationCompat
import com.jskaleel.vizhi_tamil.core.tts.SpeechController
import com.jskaleel.vizhi_tamil.domain.model.AppSettings
import java.util.Locale

/** The app-wide speech engine owner, provided by MainActivity. */
val LocalSpeechController = staticCompositionLocalOf<SpeechController?> { null }

/** Current persisted settings, provided by MainActivity. */
val LocalAppSettings = staticCompositionLocalOf { AppSettings() }

/** Locale of the current UI language, used to pick the narration voice. */
@Composable
@ReadOnlyComposable
fun currentUiLocale(): Locale {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0]
    return if (locale?.language == "ta") SpeechController.TAMIL else SpeechController.ENGLISH
}

/** True when TalkBack (or another touch-exploration service) is running. */
fun Context.isScreenReaderOn(): Boolean {
    val manager = getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    return manager?.isTouchExplorationEnabled == true
}

/**
 * Shows a short message. TalkBack announces toasts itself; when TalkBack is off and
 * spoken narration is on, the message is also spoken.
 */
fun Context.notifyUser(
    message: String,
    speech: SpeechController?,
    speak: Boolean,
    locale: Locale,
) {
    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    if (speak && !isScreenReaderOn()) speech?.announce(message, locale)
}
