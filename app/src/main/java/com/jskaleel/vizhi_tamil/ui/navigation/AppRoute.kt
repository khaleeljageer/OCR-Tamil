package com.jskaleel.vizhi_tamil.ui.navigation

import kotlinx.serialization.Serializable

/**
 * Type-safe navigation destinations. Both experiences share the same graph; each
 * screen renders its Standard or Accessible layout from LocalVizhiUi, so switching
 * modes in Settings never loses the back stack.
 */
sealed interface AppRoute {
    @Serializable
    data object Home : AppRoute

    @Serializable
    data object History : AppRoute

    @Serializable
    data object Settings : AppRoute

    @Serializable
    data object About : AppRoute

    @Serializable
    data object VoiceSetup : AppRoute

    /** [autoPlay] starts reading aloud on open (accessible mode, right after a scan). */
    @Serializable
    data class ImageOcrDetail(val scanId: Int, val autoPlay: Boolean = false) : AppRoute

    /** In-app viewer for a bundled legal/HTML asset (privacy policy, terms). */
    @Serializable
    data class LegalDoc(val asset: String, val title: String) : AppRoute
}
