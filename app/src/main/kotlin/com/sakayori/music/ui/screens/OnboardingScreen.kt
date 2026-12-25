/**
 * Sakayori Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sakayori.music.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakayori.music.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class OnboardingPage(
    val imageRes: Int,
    val showWordmark: Boolean,
    val title: String,
    val subtitle: String,
    val points: List<String>,
)

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
) {
    val pages = remember {
        listOf(
            OnboardingPage(
                imageRes = R.drawable.onboarding_bg_1,
                showWordmark = true,
                title = "Music For Every Mood",
                subtitle = "Pure sound, zero noise.",
                points = listOf(
                    "Lossless & Hi-Res audio with custom EQ",
                    "Offline downloads for uninterrupted listening",
                    "Ad-free playback with lockscreen controls",
                ),
            ),
            OnboardingPage(
                imageRes = R.drawable.onboarding_bg_1,
                showWordmark = false,
                title = "Your Sound. Your Universe.",
                subtitle = "Millions of tracks, every genre you love.",
                points = listOf(
                    "Real-time synced lyrics with Apple-style glow",
                    "AURA Music & local library in one place",
                    "Smart mixes, moods & continuous radio queue",
                ),
            ),
            OnboardingPage(
                imageRes = R.drawable.onboarding_bg_3,
                showWordmark = false,
                title = "Set Up. Tune In.",
                subtitle = "Ready in seconds, smooth and smart from the start.",
                points = listOf(
                    "9 frosted glass home widgets & Live Lyrics",
                    "One-tap Bluetooth audio & volume controls",
                    "Dynamic artwork theming & 120Hz fluid UI",
                ),
            ),
        )
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0D)),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { pageIndex ->
            OnboardingPageContent(
                page = pages[pageIndex],
                pageIndex = pageIndex,
                onNext = {
                    if (pageIndex < pages.lastIndex) {
                        scope.launch { pagerState.animateScrollToPage(pageIndex + 1) }
                    } else {
                        onFinish()
                    }
                },
                onPrev = {
                    if (pageIndex > 0) {
                        scope.launch { pagerState.animateScrollToPage(pageIndex - 1) }
                    }
                },
            )
        }
    }
}

@Composable
private fun OnboardingPageContent(
    page: OnboardingPage,
    pageIndex: Int,
    onNext: () -> Unit,
    onPrev: () -> Unit,
) {
    val context = LocalContext.current
    var blurredBitmap by remember(page.imageRes) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(page.imageRes) {
        blurredBitmap = withContext(Dispatchers.Default) {
            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
            val decoded = BitmapFactory.decodeResource(context.resources, page.imageRes, opts)
                ?: return@withContext null
            fastGaussianBlurBitmap(decoded, radius = 22)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Sharp full-bleed background photo
        Image(
            painter = painterResource(page.imageRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // 2. Center-to-bottom faded blur layer (works on all Android API levels)
        blurredBitmap?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.36f to Color.Transparent,
                                0.66f to Color.Black,
                                1.0f to Color.Black,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            )
        }

        // 3. Subtle top vignette + center-to-bottom dark gradient scrim for crisp typography
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.42f),
                        0.20f to Color.Transparent,
                        0.40f to Color.Transparent,
                        0.62f to Color.Black.copy(alpha = 0.56f),
                        0.82f to Color.Black.copy(alpha = 0.78f),
                        1.0f to Color.Black.copy(alpha = 0.90f),
                    ),
                ),
        )

        // 4. Foreground Content: Top branding + Bottom editorial text, feature points & glass controls
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Top Brand Mark
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(R.drawable.ic_aura_splash_logo),
                    contentDescription = "Aura Music",
                    modifier = Modifier.size(46.dp),
                )
                if (page.showWordmark) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Aura Music",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 0.5.sp,
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Editorial Title + Subtitle + Feature Points
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = page.title,
                    color = Color.White,
                    fontSize = 30.sp,
                    lineHeight = 35.sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = FontFamily.Serif,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = page.subtitle,
                    color = Color.White.copy(alpha = 0.84f),
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontFamily = FontFamily.Serif,
                )

                Spacer(modifier = Modifier.height(16.dp))

                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    page.points.forEach { point ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFA233B)),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = point,
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = 14.sp,
                                lineHeight = 19.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Page indicator dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(3) { idx ->
                    val selected = idx == pageIndex
                    Box(
                        modifier = Modifier
                            .height(5.dp)
                            .width(if (selected) 20.dp else 5.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) Color.White else Color.White.copy(alpha = 0.35f),
                            ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Bottom Glass CTA Row matching the 3 reference screens
            when (pageIndex) {
                0 -> SingleActionGlassBar(
                    label = "Start Listening",
                    leadingMusicNote = true,
                    onClick = onNext,
                )
                1 -> DualActionGlassBar(
                    onPrev = onPrev,
                    onNext = onNext,
                )
                else -> SingleActionGlassBar(
                    label = "Get Started",
                    leadingMusicNote = false,
                    onClick = onNext,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SingleActionGlassBar(
    label: String,
    leadingMusicNote: Boolean,
    onClick: () -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "chevrons")
    val pulse by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "chevronPulse",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(CircleShape)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.08f),
                        Color.White.copy(alpha = 0.16f),
                    ),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.32f))
                .border(0.8.dp, Color.White.copy(alpha = 0.20f), CircleShape),
        ) {
            if (leadingMusicNote) {
                Icon(
                    painter = painterResource(R.drawable.ic_widget_music_note),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            } else {
                FastForwardTripleIcon(tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(3) { i ->
                ChevronRightIcon(
                    tint = Color.White.copy(alpha = ((pulse + i * 0.22f) % 1f).coerceIn(0.30f, 0.95f)),
                    modifier = Modifier.size(11.dp),
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Text(
            text = label,
            color = Color.White.copy(alpha = 0.94f),
            fontSize = 15.sp,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Medium,
        )

        Spacer(modifier = Modifier.weight(1f))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.32f))
                .border(0.8.dp, Color.White.copy(alpha = 0.20f), CircleShape),
        ) {
            if (leadingMusicNote) {
                FastForwardTripleIcon(tint = Color.White, modifier = Modifier.size(20.dp))
            } else {
                HeadphonesIcon(tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun DualActionGlassBar(
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .height(54.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
                .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                .clickable(onClick = onPrev),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.apple_backward_fill),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Prev",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .height(54.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
                .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                .clickable(onClick = onNext),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Next",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Medium,
                )
                Icon(
                    painter = painterResource(R.drawable.apple_forward_fill),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun ChevronRightIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.25f, size.height * 0.15f)
            lineTo(size.width * 0.75f, size.height * 0.50f)
            lineTo(size.width * 0.25f, size.height * 0.85f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = size.minDimension * 0.20f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
private fun FastForwardTripleIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val h = size.height
        val w = size.width
        val tri1 = Path().apply {
            moveTo(w * 0.10f, h * 0.24f)
            lineTo(w * 0.42f, h * 0.50f)
            lineTo(w * 0.10f, h * 0.76f)
            close()
        }
        val tri2 = Path().apply {
            moveTo(w * 0.44f, h * 0.24f)
            lineTo(w * 0.76f, h * 0.50f)
            lineTo(w * 0.44f, h * 0.76f)
            close()
        }
        drawPath(tri1, color = tint)
        drawPath(tri2, color = tint)
        drawLine(
            color = tint,
            start = Offset(w * 0.84f, h * 0.26f),
            end = Offset(w * 0.84f, h * 0.74f),
            strokeWidth = w * 0.10f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun HeadphonesIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.16f, h * 0.18f),
            size = androidx.compose.ui.geometry.Size(w * 0.68f, h * 0.64f),
            style = Stroke(width = w * 0.11f, cap = StrokeCap.Round),
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.12f, h * 0.48f),
            size = androidx.compose.ui.geometry.Size(w * 0.18f, h * 0.34f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.08f),
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.70f, h * 0.48f),
            size = androidx.compose.ui.geometry.Size(w * 0.18f, h * 0.34f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.08f),
        )
    }
}

private fun fastGaussianBlurBitmap(source: Bitmap, radius: Int): Bitmap {
    val w = source.width
    val h = source.height
    if (w <= 1 || h <= 1 || radius < 1) return source

    val targetW = (w / 2).coerceAtLeast(32)
    val targetH = (h / 2).coerceAtLeast(32)
    val scaled = Bitmap.createScaledBitmap(source, targetW, targetH, true)
    val pixels = IntArray(targetW * targetH)
    scaled.getPixels(pixels, 0, targetW, 0, 0, targetW, targetH)

    val r = radius.coerceIn(1, 30)
    val temp = IntArray(targetW * targetH)
    val div = r * 2 + 1

    // 2-pass separable box blur for smooth Gaussian-like backdrop
    repeat(2) {
        for (y in 0 until targetH) {
            val rowOffset = y * targetW
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (dx in -r..r) {
                val px = pixels[rowOffset + dx.coerceIn(0, targetW - 1)]
                rSum += (px ushr 16) and 0xFF
                gSum += (px ushr 8) and 0xFF
                bSum += px and 0xFF
            }
            for (x in 0 until targetW) {
                temp[rowOffset + x] =
                    (0xFF shl 24) or
                    ((rSum / div) shl 16) or
                    ((gSum / div) shl 8) or
                    (bSum / div)
                val outX = (x - r).coerceIn(0, targetW - 1)
                val inX = (x + r + 1).coerceIn(0, targetW - 1)
                val outPx = pixels[rowOffset + outX]
                val inPx = pixels[rowOffset + inX]
                rSum += ((inPx ushr 16) and 0xFF) - ((outPx ushr 16) and 0xFF)
                gSum += ((inPx ushr 8) and 0xFF) - ((outPx ushr 8) and 0xFF)
                bSum += (inPx and 0xFF) - (outPx and 0xFF)
            }
        }
        for (x in 0 until targetW) {
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (dy in -r..r) {
                val px = temp[dy.coerceIn(0, targetH - 1) * targetW + x]
                rSum += (px ushr 16) and 0xFF
                gSum += (px ushr 8) and 0xFF
                bSum += px and 0xFF
            }
            for (y in 0 until targetH) {
                pixels[y * targetW + x] =
                    (0xFF shl 24) or
                    ((rSum / div) shl 16) or
                    ((gSum / div) shl 8) or
                    (bSum / div)
                val outY = (y - r).coerceIn(0, targetH - 1)
                val inY = (y + r + 1).coerceIn(0, targetH - 1)
                val outPx = temp[outY * targetW + x]
                val inPx = temp[inY * targetW + x]
                rSum += ((inPx ushr 16) and 0xFF) - ((outPx ushr 16) and 0xFF)
                gSum += ((inPx ushr 8) and 0xFF) - ((outPx ushr 8) and 0xFF)
                bSum += (inPx and 0xFF) - (outPx and 0xFF)
            }
        }
    }

    val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
    out.setPixels(pixels, 0, targetW, 0, 0, targetW, targetH)
    return out
}
