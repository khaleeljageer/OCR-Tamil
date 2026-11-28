package com.jskaleel.vizhi_tamil.core.tts

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.speech.tts.TextToSpeech

/**
 * Deep links used by the voice-setup checklist. Android does not let an app make
 * itself (or another engine) the default TTS, so for that step we open the system
 * "Text-to-speech output" screen and re-check when the user comes back.
 */
object VoiceSetupIntents {

    fun installGoogleTts(context: Context) {
        val id = SpeechController.GOOGLE_TTS_PACKAGE
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$id"))
        if (!context.tryStart(market)) {
            context.tryStart(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$id")),
            )
        }
    }

    /** Opens Google TTS's own voice-data screen where Tamil/English offline voices are downloaded. */
    fun installVoiceData(context: Context) {
        val intent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
            .setPackage(SpeechController.GOOGLE_TTS_PACKAGE)
        if (!context.tryStart(intent)) openTtsSettings(context)
    }

    /** System "Text-to-speech output" settings, where the preferred engine is chosen. */
    fun openTtsSettings(context: Context) {
        if (!context.tryStart(Intent(ACTION_TTS_SETTINGS))) {
            context.tryStart(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    private fun Context.tryStart(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    private const val ACTION_TTS_SETTINGS = "com.android.settings.TTS_SETTINGS"
}
