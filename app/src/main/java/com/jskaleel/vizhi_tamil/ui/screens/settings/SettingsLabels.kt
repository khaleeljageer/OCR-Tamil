package com.jskaleel.vizhi_tamil.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.jskaleel.vizhi_tamil.R
import com.jskaleel.vizhi_tamil.domain.model.ReadingSpeed
import com.jskaleel.vizhi_tamil.domain.model.TextSize
import com.jskaleel.vizhi_tamil.domain.model.ThemeMode
import com.jskaleel.vizhi_tamil.domain.model.UiMode

@Composable
fun ThemeMode.label(): String = stringResource(
    when (this) {
        ThemeMode.SYSTEM -> R.string.settings_theme_system
        ThemeMode.LIGHT -> R.string.settings_theme_light
        ThemeMode.DARK -> R.string.settings_theme_dark
    },
)

@Composable
fun ReadingSpeed.label(): String = stringResource(
    when (this) {
        ReadingSpeed.SLOW -> R.string.speed_slow
        ReadingSpeed.NORMAL -> R.string.speed_normal
        ReadingSpeed.FAST -> R.string.speed_fast
    },
)

@Composable
fun TextSize.label(): String = stringResource(
    when (this) {
        TextSize.SMALL -> R.string.text_size_small
        TextSize.DEFAULT -> R.string.text_size_default
        TextSize.LARGE -> R.string.text_size_large
        TextSize.LARGER -> R.string.text_size_larger
        TextSize.LARGEST -> R.string.text_size_largest
    },
)

@Composable
fun UiMode.title(): String = stringResource(
    when (this) {
        UiMode.STANDARD -> R.string.mode_standard_title
        UiMode.ACCESSIBLE -> R.string.mode_accessible_title
    },
)

@Composable
fun UiMode.audience(): String = stringResource(
    when (this) {
        UiMode.STANDARD -> R.string.mode_standard_audience
        UiMode.ACCESSIBLE -> R.string.mode_accessible_audience
    },
)

/** Bullet list describing exactly what this mode does — shown before switching. */
@Composable
fun UiMode.effects(): List<String> = when (this) {
    UiMode.STANDARD -> listOf(
        stringResource(R.string.mode_standard_effect_1),
        stringResource(R.string.mode_standard_effect_2),
        stringResource(R.string.mode_standard_effect_3),
        stringResource(R.string.mode_standard_effect_4),
    )
    UiMode.ACCESSIBLE -> listOf(
        stringResource(R.string.mode_accessible_effect_1),
        stringResource(R.string.mode_accessible_effect_2),
        stringResource(R.string.mode_accessible_effect_3),
        stringResource(R.string.mode_accessible_effect_4),
    )
}
