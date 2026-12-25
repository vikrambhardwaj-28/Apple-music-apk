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

val DefaultThemeColor = Color(0xFFFF3B6B) // Midnight Pulse Rose-Magenta accent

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

    // Midnight Obsidian + Pulse Rose Glass palette refinement
    val colorScheme = remember(baseColorScheme, pureBlack, darkTheme, themeColor, customBgColorInt, customTextColorInt) {
        val accent = if (themeColor == DefaultThemeColor) DefaultThemeColor else baseColorScheme.primary
        val base = if (darkTheme) {
            baseColorScheme.copy(
                primary = accent,
                onPrimary = Color.White,
                secondary = LiquidGlassTokens.VioletAccent,
                onSecondary = Color.White,
                tertiary = LiquidGlassTokens.CyanAccent,
                onBackground = Color(0xFFF7F8FC),
                onSurface = Color(0xFFF7F8FC),
                onSurfaceVariant = Color(0xFF9BA3B8),
                background = if (pureBlack) Color.Black else LiquidGlassTokens.ObsidianVoid,
                surface = if (pureBlack) Color.Black else LiquidGlassTokens.ObsidianVoid,
                surfaceContainerLowest = Color(0xFF05060A),
                surfaceContainerLow = Color(0xFF0A0D14),
                surfaceContainer = Color(0xFF0F121B),
                surfaceContainerHigh = Color(0xFF161B29),
                surfaceContainerHighest = Color(0xFF1E2436),
                surfaceVariant = Color(0xFF161B29),
                outlineVariant = Color.White.copy(alpha = 0.12f),
            )
        } else {
            baseColorScheme.copy(
                primary = accent,
                onPrimary = Color.White,
                secondary = LiquidGlassTokens.VioletAccent,
                onSecondary = Color.White,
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

    val orderedColors = Score.score(extractedColors, 2, 0xff8b5cf6.toInt(), true)
        .sortedByDescending { Color(it).luminance() }

    return if (orderedColors.size >= 2)
        listOf(Color(orderedColors[0]), Color(orderedColors[1]))
    else
        listOf(Color(0xFF4C1D95), Color(0xFF07080D))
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
 * Layered obsidian glass surface modifier used across cards, controls, and bars.
 */
@Composable
fun Modifier.glassBackground(
    color: Color = LiquidGlassTokens.ObsidianSurface.copy(alpha = 0.78f),
    shape: Shape = MaterialTheme.shapes.medium
): Modifier = this.liquidGlass(
    shape = shape,
    tintColor = if (color.alpha < 0.99f) color.copy(alpha = 1f) else LiquidGlassTokens.ObsidianSurface,
    tintAlpha = color.alpha.coerceIn(0.24f, 0.88f),
    accentColor = MaterialTheme.colorScheme.primary,
    accentGlowAlpha = 0.12f,
    borderWidth = 0.8.dp,
    highlightAlpha = 0.22f,
)
