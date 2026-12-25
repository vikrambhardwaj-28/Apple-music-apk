/**
 * Sakayori Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sakayori.music.ui.theme

import android.graphics.Bitmap
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import com.sakayori.music.constants.CustomAppBackgroundColorKey
import com.sakayori.music.constants.CustomAppTextColorKey
import com.sakayori.music.utils.rememberPreference
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicColorScheme
import com.materialkolor.score.Score

val DefaultThemeColor = Color(0xFFFA2D48) // Apple Music signature crimson red

@Composable
fun SakayoriTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    pureBlack: Boolean = false,
    themeColor: Color = DefaultThemeColor,
    content: @Composable () -> Unit,
) {
    val customBgColorInt by rememberPreference(CustomAppBackgroundColorKey, defaultValue = 0)
    val customTextColorInt by rememberPreference(CustomAppTextColorKey, defaultValue = 0)

    val baseColorScheme = rememberDynamicColorScheme(
        seedColor = themeColor,
        isDark = darkTheme,
        specVersion = ColorSpec.SpecVersion.SPEC_2025,
        style = PaletteStyle.TonalSpot
    )

    // Authentic Apple Music Dark surface hierarchy + Crimson Red accent
    val colorScheme = remember(baseColorScheme, pureBlack, darkTheme, themeColor, customBgColorInt, customTextColorInt) {
        val appleRed = if (themeColor == DefaultThemeColor) DefaultThemeColor else baseColorScheme.primary
        val base = if (darkTheme) {
            baseColorScheme.copy(
                primary = appleRed,
                onPrimary = Color.White,
                secondary = appleRed,
                onSecondary = Color.White,
                tertiary = LiquidGlassTokens.CyanAccent,
                onBackground = Color.White,
                onSurface = Color.White,
                onSurfaceVariant = Color(0xFF8E8E93),
                background = Color(0xFF161618),
                surface = Color(0xFF161618),
                surfaceContainerLowest = Color(0xFF161618),
                surfaceContainerLow = Color(0xFF101012),
                surfaceContainer = Color(0xFF1C1C1E),
                surfaceContainerHigh = Color(0xFF2C2C2E),
                surfaceContainerHighest = Color(0xFF3A3A3C),
                surfaceVariant = Color(0xFF1C1C1E),
                outlineVariant = Color.White.copy(alpha = 0.12f),
            )
        } else {
            baseColorScheme.copy(
                primary = appleRed,
                onPrimary = Color.White,
                background = Color.White,
                surface = Color.White,
                onBackground = Color(0xFF000000),
                onSurface = Color(0xFF000000),
                onSurfaceVariant = Color(0xFF6C6C70),
                surfaceContainer = Color(0xFFF2F2F7),
                surfaceContainerHigh = Color(0xFFE5E5EA),
                surfaceContainerHighest = Color(0xFFD1D1D6),
            )
        }
        var updated = base
        if (customBgColorInt != 0) {
            val customColor = Color(customBgColorInt)
            updated = updated.copy(
                background = customColor,
                surface = customColor,
                surfaceContainer = customColor.copy(alpha = 0.95f),
                surfaceContainerHigh = customColor.copy(alpha = 0.9f),
                surfaceContainerHighest = customColor.copy(alpha = 0.85f),
                surfaceVariant = customColor.copy(alpha = 0.9f)
            )
        }
        if (customTextColorInt != 0) {
            val customText = Color(customTextColorInt)
            updated = updated.copy(
                onBackground = customText,
                onSurface = customText,
                onSurfaceVariant = customText.copy(alpha = 0.75f)
            )
        }
        updated
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}

fun Bitmap.extractThemeColor(): Color {
    val colorsToPopulation = Palette.from(this)
        .maximumColorCount(8)
        .generate()
        .swatches
        .associate { it.rgb to it.population }
    val rankedColors = Score.score(colorsToPopulation)
    return Color(rankedColors.first())
}

fun Bitmap.extractGradientColors(): List<Color> {
    val extractedColors = Palette.from(this)
        .maximumColorCount(64)
        .generate()
        .swatches
        .associate { it.rgb to it.population }

    val orderedColors = Score.score(extractedColors, 2, 0xfffa2d48.toInt(), true)
        .sortedByDescending { Color(it).luminance() }

    return if (orderedColors.size >= 2)
        listOf(Color(orderedColors[0]), Color(orderedColors[1]))
    else
        listOf(Color(0xFF3A3A3C), Color(0xFF000000))
}

fun ColorScheme.pureBlack(apply: Boolean) =
    if (apply) copy(
        surface = Color.Black,
        background = Color.Black
    ) else this

val ColorSaver = object : Saver<Color, Int> {
    override fun restore(value: Int): Color = Color(value)
    override fun SaverScope.save(value: Color): Int = value.toArgb()
}

/**
 * Frosted Apple Music dark glass modifier used across cards, bars, and sheets.
 */
@Composable
fun Modifier.glassBackground(
    color: Color = LiquidGlassTokens.ObsidianSurface.copy(alpha = 0.84f),
    shape: Shape = MaterialTheme.shapes.medium
): Modifier = this.liquidGlass(
    shape = shape,
    tintColor = if (color.alpha < 0.99f) color.copy(alpha = 1f) else LiquidGlassTokens.ObsidianSurface,
    tintAlpha = color.alpha.coerceIn(0.28f, 0.92f),
    accentColor = MaterialTheme.colorScheme.primary,
    accentGlowAlpha = 0.04f,
    borderWidth = 0.6.dp,
    highlightAlpha = 0.16f,
)
