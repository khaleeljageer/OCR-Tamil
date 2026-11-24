package com.jskaleel.vizhi_tamil.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jskaleel.vizhi_tamil.domain.model.AppSettings
import com.jskaleel.vizhi_tamil.domain.model.ReaderTextScale
import com.jskaleel.vizhi_tamil.domain.model.ReadingSpeed
import com.jskaleel.vizhi_tamil.domain.model.TextSize
import com.jskaleel.vizhi_tamil.domain.model.ThemeMode
import com.jskaleel.vizhi_tamil.domain.model.UiMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setUiMode(mode: UiMode)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setTextSize(size: TextSize)
    suspend fun setReadingSpeed(speed: ReadingSpeed)
    suspend fun setScreenNarration(enabled: Boolean)
    suspend fun setHighContrast(enabled: Boolean)
    suspend fun setReaderTextScale(scale: Float)
}

// One setter per user preference; splitting the class would only scatter them.
@Suppress("TooManyFunctions")
class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    override val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            onboardingCompleted = prefs[KEY_ONBOARDING_DONE] ?: false,
            uiMode = prefs.readEnum(KEY_UI_MODE, UiMode.STANDARD),
            themeMode = prefs.readEnum(KEY_THEME, ThemeMode.SYSTEM),
            textSize = prefs.readEnum(KEY_TEXT_SIZE, TextSize.DEFAULT),
            readingSpeed = prefs.readEnum(KEY_SPEED, ReadingSpeed.NORMAL),
            screenNarration = prefs[KEY_NARRATION] ?: true,
            highContrast = prefs[KEY_HIGH_CONTRAST] ?: false,
            readerTextScale = ReaderTextScale.clamp(prefs[KEY_READER_SCALE] ?: ReaderTextScale.DEFAULT),
        )
    }

    override suspend fun setUiMode(mode: UiMode) = putEnum(KEY_UI_MODE, mode)

    override suspend fun setOnboardingCompleted(completed: Boolean) =
        putBoolean(KEY_ONBOARDING_DONE, completed)

    override suspend fun setThemeMode(mode: ThemeMode) = putEnum(KEY_THEME, mode)

    override suspend fun setTextSize(size: TextSize) = putEnum(KEY_TEXT_SIZE, size)

    override suspend fun setReadingSpeed(speed: ReadingSpeed) = putEnum(KEY_SPEED, speed)

    override suspend fun setScreenNarration(enabled: Boolean) = putBoolean(KEY_NARRATION, enabled)

    override suspend fun setHighContrast(enabled: Boolean) = putBoolean(KEY_HIGH_CONTRAST, enabled)

    override suspend fun setReaderTextScale(scale: Float) {
        dataStore.edit { it[KEY_READER_SCALE] = ReaderTextScale.clamp(scale) }
    }

    private suspend fun <T : Enum<T>> putEnum(key: Preferences.Key<String>, value: T) {
        dataStore.edit { it[key] = value.name }
    }

    private suspend fun putBoolean(key: Preferences.Key<Boolean>, value: Boolean) {
        dataStore.edit { it[key] = value }
    }

    private inline fun <reified T : Enum<T>> Preferences.readEnum(
        key: Preferences.Key<String>,
        default: T,
    ): T = this[key]?.let { stored ->
        runCatching { enumValueOf<T>(stored) }.getOrDefault(default)
    } ?: default

    companion object {
        private val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_completed")
        private val KEY_UI_MODE = stringPreferencesKey("ui_mode")
        private val KEY_THEME = stringPreferencesKey("theme_mode")
        private val KEY_TEXT_SIZE = stringPreferencesKey("text_size")
        private val KEY_SPEED = stringPreferencesKey("reading_speed")
        private val KEY_NARRATION = booleanPreferencesKey("screen_narration")
        private val KEY_HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        private val KEY_READER_SCALE = floatPreferencesKey("reader_text_scale")
    }
}
