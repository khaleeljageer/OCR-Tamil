package com.jskaleel.vizhi_tamil.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.jskaleel.vizhi_tamil.domain.model.UiMode

/**
 * Which experience is active plus the few tokens Material's ColorScheme has no slot
 * for. Screens read this to pick their Standard or Accessible layout.
 */
@Immutable
data class VizhiUi(
    val mode: UiMode = UiMode.STANDARD,
    val isDark: Boolean = false,
    val highContrast: Boolean = false,
    /** Background of the word being read aloud, and its text colour. */
    val highlight: Color = HighlightWarm,
    val onHighlight: Color = Color(0xFF331200),
) {
    val isAccessible: Boolean get() = mode == UiMode.ACCESSIBLE
}

val LocalVizhiUi = staticCompositionLocalOf { VizhiUi() }

/**
 * Accessible mode uses Material's normal type scale by default: screens are also narrated
 * aloud, so text is not enlarged up front. Users enlarge it via the text-size setting.
 */
const val ACCESSIBLE_BASE_TEXT_SCALE = 1f

private val VizhiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VizhiTamilTheme(
    uiMode: UiMode = UiMode.STANDARD,
    darkTheme: Boolean = isSystemInDarkTheme(),
    highContrast: Boolean = false,
    textSizeMultiplier: Float = 1f,
    content: @Composable () -> Unit,
) {
    // Brand-locked palettes; no dynamic colour by design.
    val accessible = uiMode == UiMode.ACCESSIBLE
    val useHighContrast = accessible && highContrast
    val colorScheme = when {
        useHighContrast && darkTheme -> HighContrastDarkColors
        useHighContrast -> HighContrastLightColors
        accessible && darkTheme -> AccessibleDarkColors
        accessible -> AccessibleLightColors
        darkTheme -> StandardDarkColors
        else -> StandardLightColors
    }
    val ui = VizhiUi(
        mode = uiMode,
        isDark = darkTheme,
        highContrast = useHighContrast,
        highlight = when {
            useHighContrast -> HighlightYellow
            darkTheme -> HighlightWarmDark
            else -> HighlightWarm
        },
        onHighlight = when {
            useHighContrast -> Color.Black
            darkTheme -> Color(0xFFFFDBC9)
            else -> Color(0xFF331200)
        },
    )
    val typeScale = if (accessible) ACCESSIBLE_BASE_TEXT_SCALE * textSizeMultiplier else 1f

    CompositionLocalProvider(LocalVizhiUi provides ui) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography.scaled(typeScale),
            shapes = VizhiShapes,
            content = content,
        )
    }
}
