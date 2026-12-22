/**
 * Sakayori Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sakayori.music.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState

val LocalLiquidHazeState = staticCompositionLocalOf<HazeState?> { null }

object LiquidGlassTokens {
    val ObsidianVoid = Color(0xFF202023)
    val ObsidianSurface = Color(0xFF202023)
    val ObsidianElevated = Color(0xFF2E2E33)
    val ObsidianDialog = Color(0xFF242428)

    val CrimsonAccent = Color(0xFFFA2D48)
    val VioletAccent = Color(0xFF7C3AED)
    val CyanAccent = Color(0xFF06B6D4)

    val SpecularTop = Color.White.copy(alpha = 0.24f)
    val SpecularMid = Color.White.copy(alpha = 0.06f)
    val BorderTopLeft = Color.White.copy(alpha = 0.42f)
    val BorderBottomRight = Color.White.copy(alpha = 0.08f)
}

/**
 * Clean flat dark backdrop (no glowing orbs or glassmorphism).
 */
@Composable
fun DynamicBlackLiquidBackdrop(
    accentColor: Color,
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LiquidGlassTokens.ObsidianVoid),
    )
}

/**
 * Flat dark surface modifier (glassmorphism, blur, and borders removed).
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape,
    tintColor: Color = LiquidGlassTokens.ObsidianSurface,
    tintAlpha: Float = 1f,
    accentColor: Color = Color.White,
    accentGlowAlpha: Float = 0.08f,
    borderWidth: Dp = 0.dp,
    highlightAlpha: Float = 0f,
    blurBackdrop: Boolean = false,
    blurRadius: Dp = 0.dp,
): Modifier {
    val solidBaseColor = when {
        tintColor == Color.Black || tintColor == Color(0xFF040407) -> Color(0xFF101012)
        tintColor != LiquidGlassTokens.ObsidianSurface -> tintColor.copy(alpha = tintAlpha)
        else -> Color(0xFF252529)
    }

    return this
        .clip(shape)
        .background(solidBaseColor, shape)
}

@Composable
fun Modifier.liquidGlassPill(
    shape: Shape,
    accentColor: Color = LiquidGlassTokens.CrimsonAccent,
    isSelected: Boolean = false,
    blurBackdrop: Boolean = false,
): Modifier = this
    .clip(shape)
    .background(if (isSelected) accentColor else Color(0xFF2C2C2E), shape)

/**
 * Clean flat Top App Bar (no floating rounded glass panel, no border, no blur).
 */
@Composable
fun LiquidGlassTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    transparentOnly: Boolean = false,
    pureBlack: Boolean = false,
) {
    val barBackgroundColor = when {
        transparentOnly -> Color.Transparent
        pureBlack -> Color.Black
        else -> LiquidGlassTokens.ObsidianVoid
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .background(barBackgroundColor)
            .windowInsetsPadding(
                WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            CompositionLocalProvider(LocalContentColor provides Color.White) {
                navigationIcon()
                Spacer(modifier = Modifier.width(4.dp))
                Box(modifier = Modifier.weight(1f)) {
                    ProvideTextStyle(MaterialTheme.typography.titleLarge.copy(color = Color.White)) {
                        title()
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    content = actions,
                )
            }
        }
    }
}

/**
 * Circular action button for playlist/album/artist headers (flat, no glass border).
 */
@Composable
fun LiquidGlassCircleActionButton(
    icon: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 50.dp,
    iconSize: Dp = 22.dp,
    iconTint: Color = Color.White,
    tintColor: Color = Color(0xFF2C2C2E),
    tintAlpha: Float = 1f,
    accentColor: Color = Color.White,
    accentGlowAlpha: Float = 0f,
    borderWidth: Dp = 0.dp,
    highlightAlpha: Float = 0f,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF2C2C2E), CircleShape)
            .clickable(onClick = onClick),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(iconSize),
        )
    }
}

object ModalBackdropBlurRegistry {
    var activeDialogCount by mutableIntStateOf(0)
}

@Composable
fun RegisterModalBackdropBlur() {
    DisposableEffect(Unit) {
        ModalBackdropBlurRegistry.activeDialogCount++
        onDispose {
            ModalBackdropBlurRegistry.activeDialogCount =
                (ModalBackdropBlurRegistry.activeDialogCount - 1).coerceAtLeast(0)
        }
    }
}
