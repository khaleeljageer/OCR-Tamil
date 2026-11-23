package com.jskaleel.vizhi_tamil.ui.components

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.core.os.LocaleListCompat
import com.jskaleel.vizhi_tamil.core.tts.SpeechController

/** UI language. Labels are always shown in their own script so anyone can find theirs. */
enum class AppLanguage(val tag: String, val nativeName: String) {
    TAMIL("ta", "தமிழ்"),
    ENGLISH("en", "English"),
}

@Composable
@ReadOnlyComposable
fun currentAppLanguage(): AppLanguage =
    if (currentUiLocale() == SpeechController.TAMIL) AppLanguage.TAMIL else AppLanguage.ENGLISH

/**
 * Applies the per-app language via AppCompat (stored by the system on API 33+, by
 * AppCompat's autoStoreLocales service below). The activity is recreated; ViewModels
 * survive, so onboarding keeps its current step.
 */
fun applyAppLanguage(language: AppLanguage) {
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
}
