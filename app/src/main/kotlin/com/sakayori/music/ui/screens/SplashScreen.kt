/**
 * Sakayori Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sakayori.music.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakayori.music.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * 2-second AURA Splash Screen:
 * Displays the AURA logo + vintage serif "Aura Music" wordmark, sweeps a crisp
 * flash/shine across the logo & text once, and smoothly opens into the app.
 */
@Composable
fun SplashScreen(onSplashFinished: () -> Unit) {
    val enterProgress = remember { Animatable(0f) }
    val sweepProgress = remember { Animatable(0f) }
    val exitProgress = remember { Animatable(0f) }

    var isFinishing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val easeOut = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }

    fun finishNow() {
        if (isFinishing) return
        isFinishing = true
        scope.launch {
            exitProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            )
            onSplashFinished()
        }
    }

    LaunchedEffect(Unit) {
        enterProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 450, easing = easeOut),
        )
        delay(150L)
        sweepProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing),
        )
        delay(170L)
        finishNow()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF202023))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { finishNow() },
            )
            .graphicsLayer {
                alpha = 1f - exitProgress.value
            },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(horizontal = 32.dp)
                .graphicsLayer {
                    val e = enterProgress.value
                    val s = 0.92f + 0.08f * e
                    scaleX = s
                    scaleY = s
                    alpha = e
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    val t = sweepProgress.value
                    if (t > 0.01f && t < 0.99f) {
                        val beamWidth = size.width * 0.48f
                        val startX = -beamWidth + (size.width + beamWidth * 2f) * t
                        val intensity = sin(t * PI.toFloat())
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.60f * intensity),
                                    Color.White.copy(alpha = 0.90f * intensity),
                                    Color.White.copy(alpha = 0.60f * intensity),
                                    Color.Transparent,
                                ),
                                start = Offset(startX, 0f),
                                end = Offset(startX + beamWidth, size.height * 0.65f),
                            ),
                            blendMode = BlendMode.SrcAtop,
                        )
                    }
                },
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_aura_splash_logo),
                    contentDescription = "Aura Music",
                    modifier = Modifier.size(116.dp),
                )

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = "Aura Music",
                    color = Color.White,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 0.5.sp,
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Vintage curved brushstroke swash underline
                Canvas(
                    modifier = Modifier
                        .width(132.dp)
                        .height(14.dp),
                ) {
                    val w = size.width
                    val h = size.height
                    val mainSwash = Path().apply {
                        moveTo(w * 0.14f, h * 0.45f)
                        quadraticTo(w * 0.50f, h * 0.10f, w * 0.86f, h * 0.55f)
                    }
                    val subSwash = Path().apply {
                        moveTo(w * 0.24f, h * 0.82f)
                        quadraticTo(w * 0.52f, h * 0.48f, w * 0.78f, h * 0.86f)
                    }
                    drawPath(
                        path = mainSwash,
                        color = Color.White.copy(alpha = 0.90f),
                        style = Stroke(width = 4.2f, cap = StrokeCap.Round),
                    )
                    drawPath(
                        path = subSwash,
                        color = Color.White.copy(alpha = 0.45f),
                        style = Stroke(width = 2.0f, cap = StrokeCap.Round),
                    )
                }
            }
        }
    }
}
