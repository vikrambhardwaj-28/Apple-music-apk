/**
 * Sakayori Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sakayori.music.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState

val LocalLiquidHazeState = staticCompositionLocalOf<HazeState?> { null }

object LiquidGlassTokens {
    // Deep Midnight Obsidian palette
    val ObsidianVoid = Color(0xFF07080D)
    val ObsidianSurface = Color(0xFF0F121B)
    val ObsidianElevated = Color(0xFF171B28)
    val ObsidianDialog = Color(0xFF121622)

    // Modern Pulse Accents
    val CrimsonAccent = Color(0xFFFF3B6B)
    val VioletAccent = Color(0xFF8B5CF6)
    val CyanAccent = Color(0xFF22D3EE)

    val SpecularTop = Color.White.copy(alpha = 0.22f)
    val SpecularMid = Color.White.copy(alpha = 0.06f)
    val BorderTopLeft = Color.White.copy(alpha = 0.28f)
    val BorderBottomRight = Color.White.copy(alpha = 0.05f)
}

/**
 * Rich layered ambient backdrop with subtle accent and violet atmospheric depth.
 */
@Composable
fun DynamicBlackLiquidBackdrop(
    accentColor: Color,
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
) {
    val clamped = intensity.coerceIn(0f, 1.5f)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LiquidGlassTokens.ObsidianVoid)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.18f * clamped),
                        Color.Transparent,
                    ),
                    center = Offset(120f, 180f),
                    radius = 900f,
                ),
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        LiquidGlassTokens.VioletAccent.copy(alpha = 0.14f * clamped),
                        Color.Transparent,
                    ),
                    center = Offset(920f, 1400f),
                    radius = 980f,
                ),
            ),
    )
}

/**
 * Layered obsidian glass surface with subtle top-lit specular border.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape,
    tintColor: Color = LiquidGlassTokens.ObsidianSurface,
    tintAlpha: Float = 0.78f,
    accentColor: Color = LiquidGlassTokens.CrimsonAccent,
    accentGlowAlpha: Float = 0.08f,
    borderWidth: Dp = 0.8.dp,
    highlightAlpha: Float = 0.20f,
    blurBackdrop: Boolean = false,
    blurRadius: Dp = 0.dp,
): Modifier {
    val baseColor = when {
        tintColor == Color.Black || tintColor == Color(0xFF040407) -> Color(0xFF06070B)
        else -> tintColor
    }
    val safeAlpha = tintAlpha.coerceIn(0.22f, 0.96f)
    val surfaceBrush = Brush.verticalGradient(
        colors = listOf(
            baseColor.copy(alpha = (safeAlpha + 0.06f).coerceAtMost(0.98f)),
            baseColor.copy(alpha = safeAlpha),
        ),
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = highlightAlpha.coerceIn(0.08f, 0.36f)),
            accentColor.copy(alpha = accentGlowAlpha.coerceIn(0f, 0.24f)),
            Color.White.copy(alpha = 0.04f),
        ),
    )

    val clipped = this
        .clip(shape)
        .background(surfaceBrush, shape)

    return if (borderWidth > 0.dp) {
        clipped.border(width = borderWidth, brush = borderBrush, shape = shape)
    } else {
        clipped
    }
}

@Composable
fun Modifier.liquidGlassPill(
    shape: Shape,
    accentColor: Color = LiquidGlassTokens.CrimsonAccent,
    isSelected: Boolean = false,
    blurBackdrop: Boolean = false,
): Modifier {
    val bgBrush = if (isSelected) {
        Brush.horizontalGradient(
            colors = listOf(
                accentColor,
                accentColor.copy(alpha = 0.82f),
            ),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF1A1F2E).copy(alpha = 0.86f),
                Color(0xFF121622).copy(alpha = 0.86f),
            ),
        )
    }
    val borderColor = if (isSelected) {
        Color.White.copy(alpha = 0.28f)
    } else {
        Color.White.copy(alpha = 0.10f)
    }
    return this
        .clip(shape)
        .background(bgBrush, shape)
        .border(width = 0.8.dp, color = borderColor, shape = shape)
}

/**
 * Sleek deep obsidian Top App Bar with subtle bottom hairline divider.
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
    val barBackground = when {
        transparentOnly -> Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
        pureBlack -> Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.94f), Color.Black.copy(alpha = 0.84f)))
        else -> Brush.verticalGradient(
            listOf(
                LiquidGlassTokens.ObsidianVoid.copy(alpha = 0.96f),
                LiquidGlassTokens.ObsidianSurface.copy(alpha = 0.86f),
            ),
        )
    }

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxWidth()
            .background(barBackground)
            .windowInsetsPadding(
                WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 10.dp),
        ) {
            CompositionLocalProvider(LocalContentColor provides Color(0xFFF7F8FC)) {
                navigationIcon()
                Spacer(modifier = Modifier.width(4.dp))
                Box(modifier = Modifier.weight(1f)) {
                    ProvideTextStyle(MaterialTheme.typography.titleLarge.copy(color = Color(0xFFF7F8FC))) {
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
        if (!transparentOnly) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.6.dp)
                    .background(Color.White.copy(alpha = 0.08f)),
            )
        }
    }
}

/**
 * Circular glass action button for playlist/album/artist headers.
 */
@Composable
fun LiquidGlassCircleActionButton(
    icon: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 50.dp,
    iconSize: Dp = 22.dp,
    iconTint: Color = Color(0xFFF7F8FC),
    tintColor: Color = LiquidGlassTokens.ObsidianElevated,
    tintAlpha: Float = 0.86f,
    accentColor: Color = LiquidGlassTokens.CrimsonAccent,
    accentGlowAlpha: Float = 0.14f,
    borderWidth: Dp = 0.85.dp,
    highlightAlpha: Float = 0.24f,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .liquidGlass(
                shape = CircleShape,
                tintColor = tintColor,
                tintAlpha = tintAlpha,
                accentColor = accentColor,
                accentGlowAlpha = accentGlowAlpha,
                borderWidth = borderWidth,
                highlightAlpha = highlightAlpha,
            )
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
