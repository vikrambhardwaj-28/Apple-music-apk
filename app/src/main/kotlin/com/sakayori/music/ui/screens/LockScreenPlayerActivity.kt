package com.sakayori.music.ui.screens

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.transformations
import coil3.size.Size
import coil3.transform.Transformation
import com.sakayori.music.MainActivity
import com.sakayori.music.R
import com.sakayori.music.db.MusicDatabase
import com.sakayori.music.playback.MusicService
import com.sakayori.music.ui.theme.SfProRoundedFontFamily
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

class LockScreenPlayerActivity : ComponentActivity() {

    companion object {
        const val ACTION_DISMISS_LOCK_SCREEN = "com.sakayori.music.action.DISMISS_LOCK_SCREEN"
        const val LOCK_SCREEN_NOTIFICATION_ID = 9001
    }

    private var musicService by mutableStateOf<MusicService?>(null)
    private var isBound = false

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val musicBinder = binder as? MusicService.MusicBinder ?: return
            musicService = musicBinder.service
            isBound = true
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            musicService = null
            isBound = false
        }
    }

    private val dismissReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_DISMISS_LOCK_SCREEN,
                Intent.ACTION_USER_PRESENT,
                -> dismissSilently()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cancelLockScreenHelperNotification()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(false)
        }
        @Suppress("DEPRECATION")
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT

        val filter = IntentFilter().apply {
            addAction(ACTION_DISMISS_LOCK_SCREEN)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(
            this,
            dismissReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        bindService(
            Intent(this, MusicService::class.java),
            serviceConnection,
            Context.BIND_AUTO_CREATE,
        )

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                val service = musicService
                if (service != null) {
                    LockScreenArtworkPlayer(
                        service = service,
                        database = service.database,
                        onOpenApp = {
                            startActivity(
                                Intent(this, MainActivity::class.java).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                },
                            )
                            dismissSilently()
                        },
                        onDismiss = { dismissSilently() },
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF141418)),
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        cancelLockScreenHelperNotification()
        dismissIfUnlocked()
    }

    private fun cancelLockScreenHelperNotification() {
        getSystemService(NotificationManager::class.java)?.cancel(LOCK_SCREEN_NOTIFICATION_ID)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            dismissIfUnlocked()
        }
    }

    private fun dismissIfUnlocked() {
        val keyguardManager = getSystemService(KeyguardManager::class.java)
        if (keyguardManager != null && !keyguardManager.isKeyguardLocked) {
            dismissSilently()
        }
    }

    private fun dismissSilently() {
        if (!isFinishing && !isDestroyed) {
            finish()
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(dismissReceiver) }
        if (isBound) {
            runCatching { unbindService(serviceConnection) }
            isBound = false
        }
        super.onDestroy()
    }
}

@Composable
private fun LockScreenArtworkPlayer(
    service: MusicService,
    database: MusicDatabase,
    onOpenApp: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val mediaMetadata by service.currentMediaMetadata.collectAsState()
    val player by service.playerFlow.collectAsState()
    val hazeState = rememberHazeState()

    val songId = mediaMetadata?.id
    val dbSong by remember(songId) {
        if (songId != null) database.song(songId) else kotlinx.coroutines.flow.flowOf(null)
    }.collectAsState(initial = null)
    val isLiked = dbSong?.song?.liked == true

    var isPlaying by remember(player) { mutableStateOf(player?.isPlaying == true) }
    var shuffleEnabled by remember(player) { mutableStateOf(player?.shuffleModeEnabled == true) }
    var currentPosition by remember(player) { mutableLongStateOf(player?.currentPosition?.coerceAtLeast(0L) ?: 0L) }
    var duration by remember(player) {
        mutableLongStateOf(
            player?.duration?.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L,
        )
    }

    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragSeekFraction by remember { mutableFloatStateOf(0f) }

    DisposableEffect(player) {
        val activePlayer = player ?: return@DisposableEffect onDispose {}
        isPlaying = activePlayer.isPlaying
        shuffleEnabled = activePlayer.shuffleModeEnabled
        currentPosition = activePlayer.currentPosition.coerceAtLeast(0L)
        duration = activePlayer.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L

        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onShuffleModeEnabledChanged(enabled: Boolean) {
                shuffleEnabled = enabled
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                duration = activePlayer.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
                currentPosition = activePlayer.currentPosition.coerceAtLeast(0L)
            }
        }
        activePlayer.addListener(listener)
        onDispose {
            activePlayer.removeListener(listener)
        }
    }

    LaunchedEffect(player, isPlaying, mediaMetadata?.id) {
        while (true) {
            val activePlayer = player
            if (activePlayer != null && !isDraggingSeek) {
                currentPosition = activePlayer.currentPosition.coerceAtLeast(0L)
                val d = activePlayer.duration
                if (d != C.TIME_UNSET && d > 0L) {
                    duration = d
                } else if ((mediaMetadata?.duration ?: 0) > 0) {
                    duration = (mediaMetadata?.duration ?: 0) * 1000L
                }
            }
            delay(250)
        }
    }

    var currentTimeText by remember { mutableStateOf("") }
    var currentDateText by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("h:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        while (true) {
            val now = Date()
            currentTimeText = timeFmt.format(now)
            currentDateText = dateFmt.format(now)
            delay(15_000)
        }
    }

    val title = mediaMetadata?.title ?: context.getString(R.string.no_song_playing)
    val artist = mediaMetadata?.artists?.joinToString(", ") { it.name }
        ?.takeIf { it.isNotBlank() }
        ?: context.getString(R.string.tap_to_open)
    val artworkUrl = mediaMetadata?.thumbnailUrl

    val displayPosition = if (isDraggingSeek && duration > 0L) {
        (dragSeekFraction * duration).toLong().coerceIn(0L, duration)
    } else {
        currentPosition.coerceIn(0L, duration.coerceAtLeast(0L))
    }
    val progressFraction = if (duration > 0L) {
        (displayPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val remainingMs = (duration - displayPosition).coerceAtLeast(0L)

    var swipeOffsetY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A1B1E))
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (swipeOffsetY < -100f) {
                            onDismiss()
                        }
                        swipeOffsetY = 0f
                    },
                    onDragCancel = { swipeOffsetY = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        swipeOffsetY += dragAmount
                    },
                )
            },
    ) {
        // Gaussian-blurred song thumbnail backdrop + hazeSource for frosted glass panel
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState),
        ) {
            if (!artworkUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(artworkUrl)
                        .transformations(GaussianBlurTransformation(radius = 28))
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(1.18f)
                        .blur(32.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                        .alpha(0.95f),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x28000000),
                                Color(0x18000000),
                                Color(0x42000000),
                            ),
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // Top Date/Day & Large Clean Time
            Text(
                text = currentDateText,
                color = Color.White.copy(alpha = 0.90f),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = SfProRoundedFontFamily,
            )
            Text(
                text = currentTimeText,
                color = Color.White.copy(alpha = 0.94f),
                fontSize = 94.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = SfProRoundedFontFamily,
                letterSpacing = (-2.5).sp,
                lineHeight = 96.sp,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFeatureSettings = "tnum",
                ),
            )

            Spacer(modifier = Modifier.weight(0.22f))

            // Large Centered Square Album Artwork Card (Swipe Left/Right to Change Song)
            var artworkDragX by remember { mutableFloatStateOf(0f) }
            var isDraggingArtwork by remember { mutableStateOf(false) }
            val snapBackDragX by animateFloatAsState(
                targetValue = if (isDraggingArtwork) artworkDragX else 0f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "artworkSnapBack",
            )
            val displayDragX = if (isDraggingArtwork) artworkDragX else snapBackDragX
            val dragFade = (1f - (abs(displayDragX) / 420f)).coerceIn(0.6f, 1f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .graphicsLayer {
                        translationX = displayDragX * 0.65f
                        alpha = dragFade
                    }
                    .shadow(22.dp, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF242428))
                    .pointerInput(player) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                isDraggingArtwork = true
                                artworkDragX = 0f
                            },
                            onDragEnd = {
                                val delta = artworkDragX
                                isDraggingArtwork = false
                                artworkDragX = 0f
                                if (delta < -80f) {
                                    player?.let {
                                        if (it.playbackState == Player.STATE_IDLE) it.prepare()
                                        it.seekToNext()
                                        it.play()
                                    }
                                } else if (delta > 80f) {
                                    player?.let {
                                        if (it.playbackState == Player.STATE_IDLE) it.prepare()
                                        it.seekToPrevious()
                                        it.play()
                                    }
                                }
                            },
                            onDragCancel = {
                                isDraggingArtwork = false
                                artworkDragX = 0f
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                artworkDragX = (artworkDragX + dragAmount).coerceIn(-320f, 320f)
                            },
                        )
                    }
                    .clickable(onClick = onOpenApp),
            ) {
                if (!artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(artworkUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.28f))

            // Bottom Transparent Apple-Style Liquid Glass Control Panel (Like, Prev, Play/Pause, Next, Shuffle)
            val cardShape = RoundedCornerShape(28.dp)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .hazeEffect(state = hazeState) {
                        blurEnabled = true
                        blurRadius = 36.dp
                        backgroundColor = Color.Transparent
                        tints = listOf(
                            HazeTint(Color.White.copy(alpha = 0.06f)),
                            HazeTint(Color.Black.copy(alpha = 0.08f)),
                        )
                        noiseFactor = 0.03f
                    }
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.10f),
                                Color.White.copy(alpha = 0.02f),
                                Color.White.copy(alpha = 0.06f),
                            ),
                        ),
                    )
                    .border(
                        width = 0.85.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.45f),
                                Color.White.copy(alpha = 0.10f),
                                Color.White.copy(alpha = 0.25f),
                            ),
                        ),
                        shape = cardShape,
                    )
                    .padding(horizontal = 18.dp, vertical = 16.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Row 1: Centered Title & Artist + waveform icon on right
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onOpenApp,
                            ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = title,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = artist,
                                color = Color.White.copy(alpha = 0.68f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Icon(
                            painter = painterResource(id = R.drawable.ic_widget_waveform),
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.55f),
                            modifier = Modifier
                                .size(18.dp)
                                .align(Alignment.CenterEnd),
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Row 2: Elapsed + Seekable Progress Bar + Remaining
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = formatLockTime(displayPosition),
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        LockScreenSliderBar(
                            fraction = progressFraction,
                            modifier = Modifier.weight(1f),
                            onSeekStart = { frac ->
                                if (duration > 0L) {
                                    isDraggingSeek = true
                                    dragSeekFraction = frac
                                }
                            },
                            onSeekChange = { frac ->
                                if (duration > 0L) {
                                    dragSeekFraction = frac
                                }
                            },
                            onSeekEnd = {
                                if (isDraggingSeek && duration > 0L) {
                                    player?.seekTo((dragSeekFraction * duration).toLong())
                                }
                                isDraggingSeek = false
                            },
                            onTap = { frac ->
                                if (duration > 0L) {
                                    player?.seekTo((frac * duration).toLong())
                                }
                            },
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = "-${formatLockTime(remainingMs)}",
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Row 3: Like | Previous | Play/Pause | Next | Shuffle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable { service.toggleLike() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(
                                    id = if (isLiked) R.drawable.favorite else R.drawable.favorite_border,
                                ),
                                contentDescription = "Like",
                                tint = if (isLiked) Color(0xFFFC3C44) else Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    player?.let {
                                        if (it.playbackState == Player.STATE_IDLE) it.prepare()
                                        it.seekToPrevious()
                                        it.play()
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.apple_backward_fill),
                                contentDescription = "Previous",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .clickable {
                                    player?.let {
                                        if (it.isPlaying) {
                                            it.pause()
                                        } else {
                                            if (it.playbackState == Player.STATE_IDLE) it.prepare()
                                            it.play()
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(
                                    id = if (isPlaying) R.drawable.apple_pause_fill else R.drawable.apple_play_fill,
                                ),
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(38.dp),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    player?.let {
                                        if (it.playbackState == Player.STATE_IDLE) it.prepare()
                                        it.seekToNext()
                                        it.play()
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.apple_forward_fill),
                                contentDescription = "Next",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable {
                                    player?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.apple_shuffle),
                                contentDescription = "Shuffle",
                                tint = if (shuffleEnabled) Color.White else Color.White.copy(alpha = 0.50f),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun LockScreenSliderBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    onSeekStart: (Float) -> Unit,
    onSeekChange: (Float) -> Unit,
    onSeekEnd: () -> Unit,
    onTap: (Float) -> Unit,
) {
    val clamped = fraction.coerceIn(0f, 1f)
    val density = LocalDensity.current
    val thumbSizeDp = 11.dp

    BoxWithConstraints(
        modifier = modifier
            .height(22.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (size.width > 0) {
                        onTap((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        if (size.width > 0) {
                            onSeekStart((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                        }
                    },
                    onDragEnd = onSeekEnd,
                    onDragCancel = onSeekEnd,
                    onHorizontalDrag = { change, _ ->
                        if (size.width > 0) {
                            onSeekChange((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                        }
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val trackWidthPx = with(density) { maxWidth.toPx() }
        val thumbSizePx = with(density) { thumbSizeDp.toPx() }
        val thumbOffsetPx = ((trackWidthPx - thumbSizePx) * clamped).roundToInt().coerceAtLeast(0)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.25f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.90f)),
            )
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffsetPx, 0) }
                .size(thumbSizeDp)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

private fun formatLockTime(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}

/**
 * Fast multi-pass separable box blur (3 passes approximate a true Gaussian blur)
 * applied directly to a downscaled copy of the song thumbnail so the backdrop
 * renders with rich, smooth Gaussian blur on every Android version.
 */
private class GaussianBlurTransformation(
    private val radius: Int = 28,
) : Transformation() {
    override val cacheKey: String = "GaussianBlurTransformation(radius=$radius)"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val targetWidth = 180
        val scale = targetWidth.toFloat() / input.width.coerceAtLeast(1)
        val targetHeight = (input.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(input, targetWidth, targetHeight, true)
        val bitmap = if (scaled.config == Bitmap.Config.ARGB_8888 && scaled.isMutable) {
            scaled
        } else {
            scaled.copy(Bitmap.Config.ARGB_8888, true).also {
                if (scaled !== input) scaled.recycle()
            }
        }
        repeat(3) {
            boxBlurHorizontal(bitmap, radius)
            boxBlurVertical(bitmap, radius)
        }
        return bitmap
    }

    private fun boxBlurHorizontal(bitmap: Bitmap, radius: Int) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        val out = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val div = radius * 2 + 1
        for (y in 0 until h) {
            val rowOffset = y * w
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (i in -radius..radius) {
                val px = pixels[rowOffset + i.coerceIn(0, w - 1)]
                rSum += (px ushr 16) and 0xFF
                gSum += (px ushr 8) and 0xFF
                bSum += px and 0xFF
            }
            for (x in 0 until w) {
                out[rowOffset + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                val addIdx = (x + radius + 1).coerceAtMost(w - 1)
                val remIdx = (x - radius).coerceAtLeast(0)
                val addPx = pixels[rowOffset + addIdx]
                val remPx = pixels[rowOffset + remIdx]
                rSum += ((addPx ushr 16) and 0xFF) - ((remPx ushr 16) and 0xFF)
                gSum += ((addPx ushr 8) and 0xFF) - ((remPx ushr 8) and 0xFF)
                bSum += (addPx and 0xFF) - (remPx and 0xFF)
            }
        }
        bitmap.setPixels(out, 0, w, 0, 0, w, h)
    }

    private fun boxBlurVertical(bitmap: Bitmap, radius: Int) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        val out = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val div = radius * 2 + 1
        for (x in 0 until w) {
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (i in -radius..radius) {
                val px = pixels[i.coerceIn(0, h - 1) * w + x]
                rSum += (px ushr 16) and 0xFF
                gSum += (px ushr 8) and 0xFF
                bSum += px and 0xFF
            }
            for (y in 0 until h) {
                out[y * w + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                val addIdx = (y + radius + 1).coerceAtMost(h - 1)
                val remIdx = (y - radius).coerceAtLeast(0)
                val addPx = pixels[addIdx * w + x]
                val remPx = pixels[remIdx * w + x]
                rSum += ((addPx ushr 16) and 0xFF) - ((remPx ushr 16) and 0xFF)
                gSum += ((addPx ushr 8) and 0xFF) - ((remPx ushr 8) and 0xFF)
                bSum += (addPx and 0xFF) - (remPx and 0xFF)
            }
        }
        bitmap.setPixels(out, 0, w, 0, 0, w, h)
    }
}
