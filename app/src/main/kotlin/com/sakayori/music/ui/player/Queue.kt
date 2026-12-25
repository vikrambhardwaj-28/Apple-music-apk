/**
 * Sakayori Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sakayori.music.ui.player

import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.sakayori.music.LocalArtistNameAliases
import com.sakayori.music.LocalNavController
import com.sakayori.music.LocalListenTogetherManager
import com.sakayori.music.LocalPlayerConnection
import com.sakayori.music.R
import com.sakayori.music.constants.AutoplayKey
import com.sakayori.music.constants.CropAlbumArtKey
import com.sakayori.music.constants.AutoMixEnabledKey
import com.sakayori.music.constants.CrossfadeDurationKey
import com.sakayori.music.constants.CrossfadeEnabledKey
import com.sakayori.music.constants.ListItemHeight
import com.sakayori.music.constants.PlayerBackgroundStyle
import com.sakayori.music.constants.PlayerHorizontalPadding
import com.sakayori.music.constants.QueueEditLockKey
import com.sakayori.music.constants.UseNewPlayerDesignKey
import com.sakayori.music.extensions.getQueueWindows
import com.sakayori.music.extensions.metadata
import com.sakayori.music.extensions.move
import com.sakayori.music.extensions.toggleRepeatMode
import com.sakayori.music.listentogether.RoomRole
import com.sakayori.music.models.MediaMetadata
import com.sakayori.music.ui.component.ActionPromptDialog
import com.sakayori.music.ui.component.BottomSheet
import com.sakayori.music.ui.component.BottomSheetState
import com.sakayori.music.ui.component.LocalBottomSheetPageState
import com.sakayori.music.ui.component.LocalMenuState
import com.sakayori.music.ui.component.MediaMetadataListItem
import com.sakayori.music.ui.component.PlayingIndicatorBox
import com.sakayori.music.ui.menu.PlayerMenu
import com.sakayori.music.ui.menu.QueueMenu
import com.sakayori.music.ui.menu.SelectionMediaMetadataMenu
import com.sakayori.music.ui.utils.ShowMediaInfo
import com.sakayori.music.ui.theme.LiquidGlassTokens
import com.sakayori.music.ui.theme.glassBackground
import com.sakayori.music.ui.theme.LocalLiquidHazeState
import com.sakayori.music.ui.theme.liquidGlass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.sakayori.music.utils.ArtistNameAliases
import com.sakayori.music.utils.dataStore
import com.sakayori.music.utils.joinToArtistString
import com.sakayori.music.ui.utils.resize
import com.sakayori.music.utils.LocalNetworkSurface
import com.sakayori.music.utils.NetworkSurface
import com.sakayori.music.utils.SurfaceNetworkPriority
import com.sakayori.music.utils.makeTimeString
import com.sakayori.music.utils.rememberPreference
import com.sakayori.music.utils.rememberSurfaceImageRequest
import com.sakayori.music.utils.safeDataStoreEdit
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlin.math.roundToInt
import com.sakayori.music.constants.SleepTimerDefaultKey
import android.widget.Toast
import androidx.compose.runtime.derivedStateOf
import com.sakayori.music.constants.SleepTimerFadeOutKey
import com.sakayori.music.constants.SleepTimerStopAfterCurrentSongKey
import androidx.compose.runtime.derivedStateOf
import androidx.compose.material3.Button


@SuppressLint("UnrememberedMutableState")
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Queue(
    state: BottomSheetState,
    playerBottomSheetState: BottomSheetState,
    modifier: Modifier = Modifier,
    background: Color,
    onBackgroundColor: Color,
    TextBackgroundColor: Color,
    textButtonColor: Color,
    iconButtonColor: Color,
    pureBlack: Boolean,
    showInlineLyrics: Boolean,
    showInlineQueue: Boolean = false,
    playerBackground: PlayerBackgroundStyle = PlayerBackgroundStyle.DEFAULT,
    gradientColors: List<Color> = emptyList(),
    onToggleLyrics: () -> Unit = {},
    onToggleQueue: (() -> Unit)? = null,
) {
    val navController = LocalNavController.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val clipboardManager = LocalClipboard.current
    val menuState = LocalMenuState.current
    val sleepTimerDefaultSetTemplate = stringResource(R.string.sleep_timer_default_set)
    val bottomSheetPageState = LocalBottomSheetPageState.current

    // Listen Together state (reactive)
    val listenTogetherManager = LocalListenTogetherManager.current
    val listenTogetherRoleState = listenTogetherManager?.role?.collectAsStateWithLifecycle(initialValue = RoomRole.NONE)
    val isListenTogetherGuest = listenTogetherRoleState?.value == RoomRole.GUEST

    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsStateWithLifecycle()
    val repeatMode by playerConnection.repeatMode.collectAsStateWithLifecycle()

    val currentWindowIndex by playerConnection.currentWindowIndex.collectAsStateWithLifecycle()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()

    val currentFormat by playerConnection.currentFormat.collectAsStateWithLifecycle(initialValue = null)

    val selectedSongs = remember { mutableStateListOf<MediaMetadata>() }
    val selectedItems = remember { mutableStateListOf<Timeline.Window>() }

    // Cast state - safely access castConnectionHandler to prevent crashes during service lifecycle changes
    val castHandler =
        remember(playerConnection) {
            try {
                playerConnection.service.castConnectionHandler
            } catch (e: Exception) {
                null
            }
        }
    val isCasting by castHandler?.isCasting?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }
    val castIsPlaying by castHandler?.castIsPlaying?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }

    var inSelectMode by rememberSaveable { mutableStateOf(false) }
    val selection =
        rememberSaveable(
            saver =
                listSaver<MutableList<String>, String>(
                    save = { it.toList() },
                    restore = { it.toMutableStateList() },
                ),
        ) { mutableStateListOf() }
    val onExitSelectionMode = {
        inSelectMode = false
        selection.clear()
    }
    if (inSelectMode) {
        BackHandler(onBack = onExitSelectionMode)
    }

    var locked by rememberPreference(QueueEditLockKey, defaultValue = false)

    val (useNewPlayerDesign, onUseNewPlayerDesignChange) =
        rememberPreference(
            UseNewPlayerDesignKey,
            defaultValue = true,
        )

    val snackbarHostState = remember { SnackbarHostState() }
    var dismissJob: Job? by remember { mutableStateOf(null) }

    val coroutineScope = rememberCoroutineScope()
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    val sleepTimerDefault by rememberPreference(SleepTimerDefaultKey, 30f)
    var sleepTimerValue by remember { mutableFloatStateOf(sleepTimerDefault) }
    val isAtDefault by remember {
        derivedStateOf { sleepTimerValue.roundToInt() == sleepTimerDefault.roundToInt() }
    }
    LaunchedEffect(sleepTimerDefault) { sleepTimerValue = sleepTimerDefault }
    val sleepTimerStopAfterCurrentSong by rememberPreference(SleepTimerStopAfterCurrentSongKey, false)
    val sleepTimerFadeOut by rememberPreference(SleepTimerFadeOutKey, false)
    val sleepTimerEnabled = remember(
        playerConnection.service.sleepTimer?.triggerTime,
        playerConnection.service.sleepTimer?.pauseWhenSongEnd
    ) {
        playerConnection.service.sleepTimer?.isActive ?: false
    }
    var sleepTimerTimeLeft by remember { mutableLongStateOf(0L) }

    LaunchedEffect(state.isExpanded) {
        SurfaceNetworkPriority.setQueueExpanded(state.isExpanded)
    }
    DisposableEffect(Unit) {
        onDispose {
            SurfaceNetworkPriority.setQueueExpanded(false)
        }
    }

    LaunchedEffect(sleepTimerEnabled) {
        if (sleepTimerEnabled) {
            while (isActive) {
                sleepTimerTimeLeft =
                    if (playerConnection.service.sleepTimer?.pauseWhenSongEnd == true) {
                        playerConnection.player.duration - playerConnection.player.currentPosition
                    } else {
                        (playerConnection.service.sleepTimer?.triggerTime ?: 0L) - System.currentTimeMillis()
                    }
                delay(1000L)
            }
        }
    }

    BottomSheet(
        state = state,
        modifier = modifier,
        background = {
            Box(Modifier.fillMaxSize().background(Color.Unspecified))
        },
        collapsedContent = {
            if (useNewPlayerDesign) {
                val audioOutputIconRes = rememberAudioOutputIconRes()
                val audioManager = remember(context) {
                    context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                            .windowInsetsPadding(
                                WindowInsets.systemBars.only(
                                    WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                                ),
                            ),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .then(
                                    if (showInlineLyrics) {
                                        Modifier.background(Color.White.copy(alpha = 0.22f), CircleShape)
                                    } else {
                                        Modifier
                                    },
                                )
                                .clickable { onToggleLyrics() },
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.apple_lyrics),
                            contentDescription = stringResource(R.string.lyrics),
                            modifier = Modifier.size(24.dp),
                            tint = if (showInlineLyrics) Color.White else Color.White.copy(alpha = 0.85f),
                        )
                    }

                    val outputIconSize = if (audioOutputIconRes == R.drawable.apple_output_buds) 28.dp else 23.dp
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable {
                                    audioManager?.adjustStreamVolume(
                                        AudioManager.STREAM_MUSIC,
                                        AudioManager.ADJUST_SAME,
                                        AudioManager.FLAG_SHOW_UI,
                                    )
                                },
                    ) {
                        Icon(
                            painter = painterResource(id = audioOutputIconRes),
                            contentDescription = null,
                            modifier = Modifier.size(outputIconSize),
                            tint = Color.White.copy(alpha = 0.90f),
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .then(
                                    if (showInlineQueue) {
                                        Modifier.background(Color.White.copy(alpha = 0.22f), CircleShape)
                                    } else {
                                        Modifier
                                    },
                                )
                                .clickable { onToggleQueue?.invoke() ?: state.expandSoft() },
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.apple_queue),
                            contentDescription = stringResource(R.string.queue),
                            modifier = Modifier.size(23.dp),
                            tint = if (showInlineQueue) Color.White else Color.White.copy(alpha = 0.90f),
                        )
                    }
                }
            } else {
                // Old design
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 30.dp, vertical = 12.dp)
                            .windowInsetsPadding(
                                WindowInsets.systemBars
                                    .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                            ),
                ) {
                    TextButton(
                        onClick = { state.expandSoft() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.queue_music),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = TextBackgroundColor,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(id = R.string.queue),
                                color = TextBackgroundColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.basicMarquee(),
                            )
                        }
                    }

                    TextButton(
                        enabled = !isListenTogetherGuest,
                        onClick = {
                            if (!isListenTogetherGuest) {
                                if (sleepTimerEnabled) {
                                    playerConnection.service.sleepTimer?.clear()
                                } else {
                                    showSleepTimerDialog = true
                                }
                            }
                        },
                        modifier = Modifier.weight(1.2f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.bedtime),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = TextBackgroundColor,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            AnimatedContent(
                                label = "sleepTimer",
                                targetState = sleepTimerEnabled,
                            ) { enabled ->
                                if (enabled) {
                                    Text(
                                        text = makeTimeString(sleepTimerTimeLeft),
                                        color = TextBackgroundColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.basicMarquee(),
                                    )
                                } else {
                                    Text(
                                        text = stringResource(id = R.string.sleep_timer),
                                        color = TextBackgroundColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.basicMarquee(),
                                    )
                                }
                            }
                        }
                    }

                    TextButton(
                        onClick = {
                            onToggleLyrics()
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.lyrics),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = TextBackgroundColor,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.lyrics),
                                color = TextBackgroundColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.basicMarquee(),
                            )
                        }
                    }
                }
            }

            if (showSleepTimerDialog) {
                ActionPromptDialog(
                    titleBar = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.sleep_timer),
                                overflow = TextOverflow.Ellipsis,
                                maxLines = 1,
                                style = MaterialTheme.typography.headlineSmall,
                            )
                        }
                    },
                    onDismiss = { showSleepTimerDialog = false },
                    onConfirm = {
                        showSleepTimerDialog = false
                        playerConnection.service.sleepTimer?.start(
                            minute = sleepTimerValue.roundToInt(),
                            stopAfterCurrentSong = sleepTimerStopAfterCurrentSong,
                            fadeOut = sleepTimerFadeOut,
                        )
                    },
                    onCancel = {
                        showSleepTimerDialog = false
                    },
                    onReset = {
                        sleepTimerValue = sleepTimerDefault
                    },
                    content = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text =
                                    pluralStringResource(
                                        R.plurals.minute,
                                        sleepTimerValue.roundToInt(),
                                        sleepTimerValue.roundToInt(),
                                    ),
                                style = MaterialTheme.typography.bodyLarge,
                            )

                            Spacer(Modifier.height(16.dp))

                            Slider(
                                value = sleepTimerValue,
                                onValueChange = { sleepTimerValue = it },
                                valueRange = 5f..120f,
                                steps = (120 - 5) / 5 - 1,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Spacer(Modifier.height(8.dp))

                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                if (isAtDefault) {
                                    Button(
                                        onClick = {
                                            coroutineScope.launch {
                                                context.safeDataStoreEdit { settings ->
                                                    settings[SleepTimerDefaultKey] = sleepTimerValue
                                                }
                                            }
                                            Toast.makeText(
                                                context,
                                                String.format(sleepTimerDefaultSetTemplate, sleepTimerValue.roundToInt()),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        },
                                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                        ),
                                    ) {
                                        Text(stringResource(R.string.set_as_default))
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            coroutineScope.launch {
                                                context.safeDataStoreEdit { settings ->
                                                    settings[SleepTimerDefaultKey] = sleepTimerValue
                                                }
                                            }
                                            Toast.makeText(
                                                context,
                                                String.format(sleepTimerDefaultSetTemplate, sleepTimerValue.roundToInt()),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        },
                                    ) {
                                        Text(stringResource(R.string.set_as_default))
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        showSleepTimerDialog = false
                                        playerConnection.service.sleepTimer?.start(
                                            minute = -1,
                                        )
                                    },
                                ) {
                                    Text(stringResource(R.string.end_of_song))
                                }
                            }
                        }
                    },
                )
            }
        },
    ) {
        val queueTitle by playerConnection.queueTitle.collectAsStateWithLifecycle()
        val queueWindows by playerConnection.queueWindows.collectAsStateWithLifecycle()
        val automix by playerConnection.service.automixItems.collectAsStateWithLifecycle()
        val mutableQueueWindows = remember { mutableStateListOf<Timeline.Window>() }
        val queueLength =
            remember(queueWindows) {
                queueWindows.sumOf { it.mediaItem.metadata!!.duration }
            }

        val coroutineScope = rememberCoroutineScope()

        val lazyListState = rememberLazyListState()
        val dragState = remember { QueueDragState() }

        fun finishDrag() {
            val player = playerConnection.player
            // Read the player at dispatch time, even if Compose has not collected
            // its replacement timeline yet. No suspension between validation and command.
            val windows = player.getQueueWindows()
            val snapshot = QueueDragSnapshot(player, windows.map { it.uid }, player.shuffleModeEnabled)
            val move = dragState.finish(snapshot)
            if (move == null) {
                mutableQueueWindows.clear()
                mutableQueueWindows.addAll(windows)
                return
            }
            val (from, to) = move
            if (!snapshot.shuffled) {
                player.moveMediaItem(from, to)
            } else {
                player.shuffleOrder = DefaultShuffleOrder(
                    windows.map { it.firstPeriodIndex }.toMutableList().move(from, to).toIntArray(),
                    System.currentTimeMillis(),
                )
            }
        }

        val currentPlayingUid =
            remember(currentWindowIndex, queueWindows) {
                if (currentWindowIndex in queueWindows.indices) {
                    queueWindows[currentWindowIndex].uid
                } else {
                    null
                }
            }

        val reorderableState =
            rememberReorderableLazyListState(
                lazyListState = lazyListState,
                scrollThresholdPadding =
                    WindowInsets.systemBars
                        .add(
                            WindowInsets(
                                top = ListItemHeight,
                                bottom = ListItemHeight,
                            ),
                        ).asPaddingValues(),
            ) { from, to ->
                dragState.move(
                    snapshot = QueueDragSnapshot(
                        playerConnection.player,
                        playerConnection.queueWindows.value.map { it.uid },
                        playerConnection.player.shuffleModeEnabled,
                    ),
                    displayedUids = mutableQueueWindows.map { it.uid },
                    fromKey = from.key,
                    toKey = to.key,
                )?.let { (fromIndex, toIndex) ->
                    mutableQueueWindows.move(fromIndex, toIndex)
                }
            }

        LaunchedEffect(queueWindows) {
            val windows = playerConnection.queueWindows.value
            val order = dragState.synchronize(
                QueueDragSnapshot(playerConnection.player, windows.map { it.uid }, playerConnection.player.shuffleModeEnabled),
            )
            val byUid = windows.associateBy { it.uid }
            mutableQueueWindows.apply {
                clear()
                addAll(order.mapNotNull(byUid::get))
            }
        }

        LaunchedEffect(mutableQueueWindows, currentWindowIndex) {
            if (currentWindowIndex != -1) {
                lazyListState.scrollToItem(currentWindowIndex)
            }
        }

        val activeSurface by SurfaceNetworkPriority.activeSurface.collectAsStateWithLifecycle()
        LaunchedEffect(activeSurface, mutableQueueWindows.toList(), currentWindowIndex) {
            if (activeSurface == NetworkSurface.QUEUE && mutableQueueWindows.isNotEmpty()) {
                val anchor = currentWindowIndex.coerceIn(0, mutableQueueWindows.lastIndex)
                val forward =
                    mutableQueueWindows
                        .drop(anchor)
                        .mapNotNull { it.mediaItem.metadata?.thumbnailUrl?.resize(480, 480) }
                val backward =
                    mutableQueueWindows
                        .take(anchor)
                        .asReversed()
                        .mapNotNull { it.mediaItem.metadata?.thumbnailUrl?.resize(480, 480) }
                SurfaceNetworkPriority.prefetchOrdered(
                    context = context,
                    urls = (forward + backward).distinct(),
                    surface = NetworkSurface.QUEUE,
                    sizePx = 480,
                    batchSize = 6,
                )
            }
        }

        CompositionLocalProvider(LocalNetworkSurface provides NetworkSurface.QUEUE) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(background),
        ) {
            when {
                playerBackground == PlayerBackgroundStyle.BLUR && mediaMetadata?.thumbnailUrl != null -> {
                    AnimatedContent(
                        targetState = mediaMetadata?.thumbnailUrl,
                        transitionSpec = {
                            fadeIn(tween(600)).togetherWith(fadeOut(tween(600)))
                        },
                        label = "queueBlurBackground",
                    ) { thumbnailUrl ->
                        if (thumbnailUrl != null) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AsyncImage(
                                    model =
                                        ImageRequest
                                            .Builder(context)
                                            .data(thumbnailUrl)
                                            .size(100, 100)
                                            .build(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier =
                                        Modifier
                                            .fillMaxSize()
                                            .blur(160.dp),
                                )
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.48f)),
                                )
                            }
                        }
                    }
                }

                playerBackground == PlayerBackgroundStyle.GRADIENT && gradientColors.isNotEmpty() -> {
                    AnimatedContent(
                        targetState = gradientColors,
                        transitionSpec = {
                            fadeIn(tween(600)).togetherWith(fadeOut(tween(600)))
                        },
                        label = "queueGradientBackground",
                    ) { colors ->
                        val primaryHue = colors.firstOrNull() ?: MaterialTheme.colorScheme.primary
                        val secondaryHue = colors.getOrNull(1) ?: LiquidGlassTokens.VioletAccent
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .background(LiquidGlassTokens.ObsidianVoid)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                primaryHue.copy(alpha = 0.68f),
                                                secondaryHue.copy(alpha = 0.48f),
                                            ),
                                        ),
                                    )
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Black.copy(alpha = 0.16f),
                                                Color.Black.copy(alpha = 0.45f),
                                                Color(0xFF030408).copy(alpha = 0.78f),
                                            ),
                                        ),
                                    ),
                        )
                    }
                }
            }
            LazyColumn(
                state = lazyListState,
                contentPadding =
                    WindowInsets.systemBars
                        .add(
                            WindowInsets(
                                top = ListItemHeight + 22.dp,
                                bottom = ListItemHeight + 28.dp,
                            ),
                        ).asPaddingValues(),
                modifier = Modifier.nestedScroll(state.preUpPostDownNestedScrollConnection),
            ) {
                item(key = "queue_top_spacer") {
                    Spacer(
                        modifier =
                            Modifier
                                .animateContentSize()
                                .height(if (inSelectMode) 48.dp else 0.dp),
                    )
                }

                itemsIndexed(
                    items = mutableQueueWindows,
                    key = { _, item -> item.uid.hashCode() },
                ) { index, window ->
                    ReorderableItem(
                        state = reorderableState,
                        key = window.uid.hashCode(),
                    ) {
                        val currentItem by rememberUpdatedState(window)
                        val isActive = window.uid == currentPlayingUid
                        val dismissBoxState =
                            rememberSwipeToDismissBoxState(
                                positionalThreshold = { totalDistance -> totalDistance },
                            )

                        var processedDismiss by remember { mutableStateOf(false) }
                        val removedSongMsg =
                            stringResource(R.string.removed_song_from_playlist, currentItem.mediaItem.metadata?.title ?: "")
                        val undoStr = stringResource(R.string.undo)
                        LaunchedEffect(dismissBoxState.currentValue) {
                            val dv = dismissBoxState.currentValue
                            if (!processedDismiss && !isListenTogetherGuest && (
                                    dv == SwipeToDismissBoxValue.StartToEnd ||
                                        dv == SwipeToDismissBoxValue.EndToStart
                                )
                            ) {
                                processedDismiss = true
                                playerConnection.player.removeMediaItem(currentItem.firstPeriodIndex)
                                dismissJob?.cancel()
                                dismissJob =
                                    coroutineScope.launch {
                                        val snackbarResult =
                                            snackbarHostState.showSnackbar(
                                                message = removedSongMsg,
                                                actionLabel = undoStr,
                                                duration = SnackbarDuration.Short,
                                            )
                                        if (snackbarResult == SnackbarResult.ActionPerformed) {
                                            playerConnection.player.addMediaItem(currentItem.mediaItem)
                                            playerConnection.player.moveMediaItem(
                                                mutableQueueWindows.size,
                                                currentItem.firstPeriodIndex,
                                            )
                                        }
                                    }
                            }
                            if (dv == SwipeToDismissBoxValue.Settled) {
                                processedDismiss = false
                            }
                        }

                        val onCheckedChange: (Boolean) -> Unit = {
                            if (it) {
                                selection.add(window.mediaItem.mediaId)
                            } else {
                                selection.remove(window.mediaItem.mediaId)
                            }
                        }

                        val onRowClick: () -> Unit = {
                            if (inSelectMode) {
                                onCheckedChange(window.mediaItem.mediaId !in selection)
                            } else if (!isListenTogetherGuest) {
                                if (index == currentWindowIndex) {
                                    if (isCasting) {
                                        if (castIsPlaying) {
                                            castHandler?.pause()
                                        } else {
                                            castHandler?.play()
                                        }
                                    } else {
                                        playerConnection.togglePlayPause()
                                    }
                                } else {
                                    if (isCasting) {
                                        val mediaId = window.mediaItem.mediaId
                                        val navigated = castHandler?.navigateToMediaIfInQueue(mediaId) ?: false
                                        if (!navigated) {
                                            playerConnection.player.seekToDefaultPosition(window.firstPeriodIndex)
                                        }
                                    } else {
                                        playerConnection.player.seekToDefaultPosition(
                                            window.firstPeriodIndex,
                                        )
                                        playerConnection.player.playWhenReady = true
                                    }
                                }
                            }
                        }

                        val content: @Composable () -> Unit = {
                            if (useNewPlayerDesign) {
                                val meta = window.mediaItem.metadata!!
                                val cropAlbumArt by rememberPreference(CropAlbumArtKey, false)
                                val artistNameAliases = LocalArtistNameAliases.current
                                val artistLine = remember(meta.artists, artistNameAliases) {
                                    meta.artists.joinToArtistString(", ") {
                                        ArtistNameAliases.resolve(artistNameAliases, it.id, it.name)
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier =
                                        Modifier
                                            .animateItem()
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 2.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .then(
                                                if (isActive) {
                                                    Modifier.background(Color.White.copy(alpha = 0.12f))
                                                } else {
                                                    Modifier
                                                },
                                            )
                                            .combinedClickable(
                                                onClick = onRowClick,
                                                onLongClick = {
                                                    if (!inSelectMode) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        inSelectMode = true
                                                        onCheckedChange(true)
                                                    }
                                                },
                                            )
                                            .padding(horizontal = 8.dp, vertical = 7.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier =
                                            Modifier
                                                .size(50.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                    ) {
                                        AsyncImage(
                                            model = rememberSurfaceImageRequest(data = meta.thumbnailUrl?.resize(480, 480), surface = NetworkSurface.QUEUE, sizePx = 480),
                                            contentDescription = null,
                                            contentScale = if (cropAlbumArt) ContentScale.Crop else ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        PlayingIndicatorBox(
                                            isActive = isActive,
                                            playWhenReady = isPlaying && isActive,
                                            color = Color.White,
                                            modifier =
                                                Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black.copy(alpha = 0.48f)),
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Text(
                                                text = meta.title,
                                                color = Color(0xFFF5F5F7),
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            if (meta.explicit) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier =
                                                        Modifier
                                                            .size(15.dp)
                                                            .clip(RoundedCornerShape(3.dp))
                                                            .background(Color.White.copy(alpha = 0.30f)),
                                                ) {
                                                    Text(
                                                        text = "E",
                                                        color = Color(0xFF141416),
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        lineHeight = 9.sp,
                                                    )
                                                }
                                            }
                                        }

                                        if (artistLine.isNotBlank()) {
                                            Text(
                                                text = artistLine,
                                                color = Color.White.copy(alpha = 0.62f),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    if (inSelectMode) {
                                        Checkbox(
                                            checked = window.mediaItem.mediaId in selection,
                                            onCheckedChange = onCheckedChange,
                                        )
                                    } else if (!isListenTogetherGuest) {
                                        val handleModifier =
                                            if (!locked) {
                                                Modifier.draggableHandle(
                                                    onDragStarted = {
                                                        val player = playerConnection.player
                                                        dragState.start(
                                                            QueueDragSnapshot(
                                                                player,
                                                                player.getQueueWindows().map { it.uid },
                                                                player.shuffleModeEnabled,
                                                            ),
                                                            window.uid,
                                                        )
                                                    },
                                                    onDragStopped = ::finishDrag,
                                                )
                                            } else {
                                                Modifier
                                            }
                                        IconButton(
                                            onClick = {
                                                menuState.show {
                                                    QueueMenu(
                                                        mediaMetadata = meta,
                                                        playerBottomSheetState = playerBottomSheetState,
                                                        onShowDetailsDialog = {
                                                            window.mediaItem.mediaId.let {
                                                                bottomSheetPageState.show {
                                                                    ShowMediaInfo(it)
                                                                }
                                                            }
                                                        },
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            },
                                            modifier = handleModifier.size(38.dp),
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.apple_drag_handle),
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.48f),
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.animateItem(),
                                ) {
                                    MediaMetadataListItem(
                                        mediaMetadata = window.mediaItem.metadata!!,
                                        isSelected = false,
                                        isActive = isActive,
                                        isPlaying = isPlaying && isActive,
                                        trailingContent = {
                                            if (inSelectMode) {
                                                Checkbox(
                                                    checked = window.mediaItem.mediaId in selection,
                                                    onCheckedChange = onCheckedChange,
                                                )
                                            } else {
                                                if (!isListenTogetherGuest) {
                                                    IconButton(
                                                        onClick = {
                                                            menuState.show {
                                                                QueueMenu(
                                                                    mediaMetadata = window.mediaItem.metadata!!,
                                                                    playerBottomSheetState = playerBottomSheetState,
                                                                    onShowDetailsDialog = {
                                                                        window.mediaItem.mediaId.let {
                                                                            bottomSheetPageState.show {
                                                                                ShowMediaInfo(it)
                                                                            }
                                                                        }
                                                                    },
                                                                    onDismiss = menuState::dismiss,
                                                                )
                                                            }
                                                        },
                                                    ) {
                                                        Icon(
                                                            painter = painterResource(R.drawable.more_vert),
                                                            contentDescription = null,
                                                        )
                                                    }
                                                }
                                                if (!locked && !isListenTogetherGuest) {
                                                    IconButton(
                                                        onClick = { },
                                                        modifier = Modifier.draggableHandle(
                                                            onDragStarted = {
                                                                val player = playerConnection.player
                                                                dragState.start(
                                                                    QueueDragSnapshot(
                                                                        player,
                                                                        player.getQueueWindows().map { it.uid },
                                                                        player.shuffleModeEnabled,
                                                                    ),
                                                                    window.uid,
                                                                )
                                                            },
                                                            onDragStopped = ::finishDrag,
                                                        ),
                                                    ) {
                                                        Icon(
                                                            painter = painterResource(R.drawable.apple_drag_handle),
                                                            contentDescription = null,
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .combinedClickable(
                                                    onClick = onRowClick,
                                                    onLongClick = {
                                                        if (!inSelectMode) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            inSelectMode = true
                                                            onCheckedChange(true)
                                                        }
                                                    },
                                                ),
                                    )
                                }
                            }
                        }

                        if (locked) {
                            content()
                        } else {
                            SwipeToDismissBox(
                                state = dismissBoxState,
                                backgroundContent = {},
                            ) {
                                content()
                            }
                        }
                    }
                }

                if (automix.isNotEmpty()) {
                    item(key = "automix_divider") {
                        HorizontalDivider(
                            modifier =
                                Modifier
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                    .animateItem(),
                        )

                        Text(
                            text = stringResource(R.string.similar_content),
                            modifier = Modifier.padding(start = 16.dp),
                        )
                    }

                    itemsIndexed(
                        items = automix,
                        key = { _, it -> it.mediaId },
                    ) { index, item ->
                        Row(
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            MediaMetadataListItem(
                                mediaMetadata = item.metadata!!,
                                trailingContent = {
                                    if (!isListenTogetherGuest) {
                                        IconButton(
                                            onClick = {
                                                playerConnection.service.playNextAutomix(
                                                    item,
                                                    index,
                                                    automix,
                                                )
                                            },
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.playlist_play),
                                                contentDescription = null,
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                playerConnection.service.addToQueueAutomix(
                                                    item,
                                                    index,
                                                    automix,
                                                )
                                            },
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.queue_music),
                                                contentDescription = null,
                                            )
                                        }
                                    }
                                },
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = {},
                                            onLongClick = {
                                                menuState.show {
                                                    QueueMenu(
                                                        mediaMetadata = item.metadata!!,
                                                        playerBottomSheetState = playerBottomSheetState,
                                                        onShowDetailsDialog = {
                                                            item.mediaId.let {
                                                                bottomSheetPageState.show {
                                                                    ShowMediaInfo(it)
                                                                }
                                                            }
                                                        },
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            },
                                        ).animateItem(),
                            )
                        }
                    }
                }
            }
        }
        }

        CompositionLocalProvider(LocalLiquidHazeState provides null) {
            val appleCrimson = Color(0xFFFA243C)
            val glassHeaderShape = RoundedCornerShape(16.dp)
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent),
                            ),
                        )
                        .windowInsetsPadding(
                            WindowInsets.systemBars
                                .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                            ) { }
                            .liquidGlass(
                                shape = glassHeaderShape,
                                tintColor = if (pureBlack) Color(0xFF040407) else Color(0xFF0A0C13),
                                tintAlpha = 0.50f,
                                accentColor = MaterialTheme.colorScheme.primary,
                                accentGlowAlpha = 0.14f,
                                borderWidth = 1.dp,
                                highlightAlpha = 0.34f,
                                blurBackdrop = true,
                                blurRadius = 28.dp,
                            ),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier
                                .height(58.dp)
                                .padding(horizontal = 16.dp),
                    ) {
                        Text(
                            text = queueTitle.orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )

                        AnimatedVisibility(
                            visible = !inSelectMode,
                            enter = fadeIn() + slideInVertically { it },
                            exit = fadeOut() + slideOutVertically { it },
                        ) {
                            IconButton(
                                onClick = { locked = !locked },
                                modifier = Modifier.padding(horizontal = 4.dp),
                            ) {
                                Icon(
                                    painter = painterResource(if (locked) R.drawable.lock else R.drawable.lock_open),
                                    contentDescription = null,
                                    tint = Color.White,
                                )
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            horizontalAlignment = Alignment.End,
                        ) {
                            Text(
                                text =
                                    pluralStringResource(
                                        R.plurals.n_song,
                                        queueWindows.size,
                                        queueWindows.size,
                                    ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                            )

                            Text(
                                text = makeTimeString(queueLength * 1000L),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f),
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = inSelectMode,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        val selectedSongs =
                            remember(selection.toList(), mutableQueueWindows) {
                                mutableQueueWindows
                                    .filter { it.mediaItem.mediaId in selection }
                                    .mapNotNull { it.mediaItem.metadata }
                            }
                        val selectedItems =
                            remember(selection.toList(), mutableQueueWindows) {
                                mutableQueueWindows.filter { it.mediaItem.mediaId in selection }
                            }
                        val count = selection.size
                        Row(
                            modifier =
                                Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = onExitSelectionMode,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.close),
                                    contentDescription = null,
                                    tint = Color.White,
                                )
                            }
                            Text(
                                text = pluralStringResource(R.plurals.n_selected, count, count),
                                color = Color.White,
                                modifier = Modifier.weight(1f),
                            )
                            Checkbox(
                                checked = count == mutableQueueWindows.size && count > 0,
                                onCheckedChange = {
                                    if (count == mutableQueueWindows.size) {
                                        selection.clear()
                                    } else {
                                        selection.clear()
                                        mutableQueueWindows.forEach {
                                            selection.add(it.mediaItem.mediaId)
                                        }
                                    }
                                },
                            )
                            IconButton(
                                enabled = count > 0,
                                onClick = {
                                    menuState.show {
                                        SelectionMediaMetadataMenu(
                                            songSelection = selectedSongs,
                                            onDismiss = menuState::dismiss,
                                            clearAction = onExitSelectionMode,
                                            currentItems = selectedItems,
                                        )
                                    }
                                },
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.apple_ellipsis),
                                    contentDescription = null,
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                }
            }

            val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsStateWithLifecycle()

            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)),
                            ),
                        )
                        .windowInsetsPadding(
                            WindowInsets.systemBars
                                .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .liquidGlass(
                                shape = CircleShape,
                                tintColor = if (pureBlack) Color(0xFF040407) else Color(0xFF0A0C13),
                                tintAlpha = 0.50f,
                                accentColor = MaterialTheme.colorScheme.primary,
                                accentGlowAlpha = 0.14f,
                                borderWidth = 1.dp,
                                highlightAlpha = 0.34f,
                                blurBackdrop = true,
                                blurRadius = 28.dp,
                            )
                            .clickable {
                                state.collapseSoft()
                            }
                            .padding(horizontal = 12.dp),
                ) {
                    IconButton(
                        enabled = !isListenTogetherGuest,
                        modifier =
                            Modifier
                                .align(Alignment.CenterStart)
                                .size(42.dp)
                                .then(
                                    if (shuffleModeEnabled && !isListenTogetherGuest) {
                                        Modifier.background(appleCrimson.copy(alpha = 0.24f), CircleShape)
                                    } else {
                                        Modifier
                                    },
                                ),
                        onClick = {
                            coroutineScope
                                .launch {
                                    lazyListState.animateScrollToItem(
                                        if (playerConnection.player.shuffleModeEnabled) playerConnection.player.currentMediaItemIndex else 0,
                                    )
                                }.invokeOnCompletion {
                                    playerConnection.player.shuffleModeEnabled =
                                        !playerConnection.player.shuffleModeEnabled
                                }
                        },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.apple_shuffle),
                            contentDescription = null,
                            tint =
                                when {
                                    isListenTogetherGuest -> Color.White.copy(alpha = 0.3f)
                                    shuffleModeEnabled -> appleCrimson
                                    else -> Color.White.copy(alpha = 0.86f)
                                },
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .align(Alignment.Center)
                                .size(width = 56.dp, height = 36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f), CircleShape),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.expand_more),
                            contentDescription = null,
                            tint = Color.White,
                        )
                    }

                    IconButton(
                        enabled = !isListenTogetherGuest,
                        modifier =
                            Modifier
                                .align(Alignment.CenterEnd)
                                .size(42.dp)
                                .then(
                                    if (repeatMode != Player.REPEAT_MODE_OFF && !isListenTogetherGuest) {
                                        Modifier.background(appleCrimson.copy(alpha = 0.24f), CircleShape)
                                    } else {
                                        Modifier
                                    },
                                ),
                        onClick = playerConnection.player::toggleRepeatMode,
                    ) {
                        Icon(
                            painter =
                                painterResource(
                                    when (repeatMode) {
                                        Player.REPEAT_MODE_OFF, Player.REPEAT_MODE_ALL -> R.drawable.apple_repeat
                                        Player.REPEAT_MODE_ONE -> R.drawable.apple_repeat_one
                                        else -> throw IllegalStateException()
                                    },
                                ),
                            contentDescription = null,
                            tint =
                                when {
                                    isListenTogetherGuest -> Color.White.copy(alpha = 0.3f)
                                    repeatMode != Player.REPEAT_MODE_OFF -> appleCrimson
                                    else -> Color.White.copy(alpha = 0.86f)
                                },
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier
                    .padding(
                        bottom =
                            ListItemHeight +
                                WindowInsets.systemBars
                                    .asPaddingValues()
                                    .calculateBottomPadding(),
                    ).align(Alignment.BottomCenter),
        )
    }
}

@Composable
fun InlineQueueView(
    playerBottomSheetState: BottomSheetState,
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current
    val playerConnection = LocalPlayerConnection.current ?: return

    val listenTogetherManager = LocalListenTogetherManager.current
    val listenTogetherRoleState = listenTogetherManager?.role?.collectAsStateWithLifecycle(initialValue = RoomRole.NONE)
    val isListenTogetherGuest = listenTogetherRoleState?.value == RoomRole.GUEST

    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsStateWithLifecycle()
    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsStateWithLifecycle()
    val repeatMode by playerConnection.repeatMode.collectAsStateWithLifecycle()
    var autoplay by rememberPreference(AutoplayKey, true)
    var autoMixEnabled by rememberPreference(AutoMixEnabledKey, false)
    var crossfadeEnabled by rememberPreference(CrossfadeEnabledKey, false)
    val crossfadeDurationSec by rememberPreference(CrossfadeDurationKey, 5f)
    val isMixing by remember(playerConnection) {
        runCatching { playerConnection.service.isMixingFlow }.getOrNull()
    }?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }
    val cropAlbumArt by rememberPreference(CropAlbumArtKey, false)

    val queueTitle by playerConnection.queueTitle.collectAsStateWithLifecycle()
    val queueWindows by playerConnection.queueWindows.collectAsStateWithLifecycle()
    val currentWindowIndex by playerConnection.currentWindowIndex.collectAsStateWithLifecycle()
    val mutableQueueWindows = remember { mutableStateListOf<Timeline.Window>() }
    val dragState = remember { QueueDragState() }
    val lazyListState = rememberLazyListState()

    val castHandler = remember(playerConnection) {
        runCatching { playerConnection.service.castConnectionHandler }.getOrNull()
    }
    val isCasting by castHandler?.isCasting?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }
    val castIsPlaying by castHandler?.castIsPlaying?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }

    fun finishDrag() {
        val player = playerConnection.player
        val windows = player.getQueueWindows()
        val snapshot = QueueDragSnapshot(player, windows.map { it.uid }, player.shuffleModeEnabled)
        val move = dragState.finish(snapshot)
        if (move == null) {
            mutableQueueWindows.clear()
            mutableQueueWindows.addAll(windows)
            return
        }
        val (from, to) = move
        if (!snapshot.shuffled) {
            player.moveMediaItem(from, to)
        } else {
            player.shuffleOrder = DefaultShuffleOrder(
                windows.map { it.firstPeriodIndex }.toMutableList().move(from, to).toIntArray(),
                System.currentTimeMillis(),
            )
        }
    }

    val reorderableState = rememberReorderableLazyListState(
        lazyListState = lazyListState,
    ) { from, to ->
        dragState.move(
            snapshot = QueueDragSnapshot(
                playerConnection.player,
                playerConnection.queueWindows.value.map { it.uid },
                playerConnection.player.shuffleModeEnabled,
            ),
            displayedUids = mutableQueueWindows.map { it.uid },
            fromKey = from.key,
            toKey = to.key,
        )?.let { (fromIndex, toIndex) ->
            mutableQueueWindows.move(fromIndex, toIndex)
        }
    }

    LaunchedEffect(queueWindows) {
        val windows = playerConnection.queueWindows.value
        val order = dragState.synchronize(
            QueueDragSnapshot(playerConnection.player, windows.map { it.uid }, playerConnection.player.shuffleModeEnabled),
        )
        val byUid = windows.associateBy { it.uid }
        mutableQueueWindows.apply {
            clear()
            addAll(order.mapNotNull(byUid::get))
        }
    }

    LaunchedEffect(mutableQueueWindows.size, currentWindowIndex) {
        if (currentWindowIndex in mutableQueueWindows.indices) {
            lazyListState.scrollToItem(currentWindowIndex)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Spacer(modifier = Modifier.height(6.dp))

        // 4 Apple-Style Liquid Glass Pill Controls: Shuffle | Repeat | AutoMix (∞) | Crossfade
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PlayerHorizontalPadding),
        ) {
            InlineQueueGlassPill(
                iconRes = R.drawable.apple_shuffle,
                isActive = shuffleModeEnabled,
                enabled = !isListenTogetherGuest,
                hazeState = hazeState,
                modifier = Modifier.weight(1f),
                onClick = {
                    playerConnection.player.shuffleModeEnabled = !shuffleModeEnabled
                },
            )
            InlineQueueGlassPill(
                iconRes = if (repeatMode == Player.REPEAT_MODE_ONE) R.drawable.apple_repeat_one else R.drawable.apple_repeat,
                isActive = repeatMode != Player.REPEAT_MODE_OFF,
                enabled = !isListenTogetherGuest,
                hazeState = hazeState,
                modifier = Modifier.weight(1f),
                onClick = {
                    playerConnection.player.toggleRepeatMode()
                },
            )
            InlineQueueGlassPill(
                iconRes = R.drawable.apple_autoplay,
                isActive = autoMixEnabled,
                enabled = !isListenTogetherGuest,
                hazeState = hazeState,
                isPulsing = autoMixEnabled && isMixing,
                modifier = Modifier.weight(1f),
                onClick = {
                    val next = !autoMixEnabled
                    autoMixEnabled = next
                    if (next) {
                        crossfadeEnabled = false
                        autoplay = true
                    }
                },
            )
            InlineQueueGlassPill(
                iconRes = R.drawable.apple_crossfade,
                isActive = crossfadeEnabled,
                enabled = !isListenTogetherGuest,
                hazeState = hazeState,
                isPulsing = crossfadeEnabled && isMixing,
                modifier = Modifier.weight(1f),
                onClick = {
                    val next = !crossfadeEnabled
                    crossfadeEnabled = next
                    if (next) {
                        autoMixEnabled = false
                    }
                },
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Continue Playing Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PlayerHorizontalPadding),
        ) {
            Text(
                text = "Continue Playing",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = queueTitle?.takeIf { it.isNotBlank() }?.let {
                if (it.startsWith("From ", ignoreCase = true)) it else "From $it"
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val currentPlayingUid = remember(currentWindowIndex, queueWindows) {
            if (currentWindowIndex in queueWindows.indices) queueWindows[currentWindowIndex].uid else null
        }
        val artistNameAliases = LocalArtistNameAliases.current

        LazyColumn(
            state = lazyListState,
            contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.00f to Color.Transparent,
                            0.03f to Color.Black.copy(alpha = 0.18f),
                            0.07f to Color.Black.copy(alpha = 0.48f),
                            0.12f to Color.Black.copy(alpha = 0.78f),
                            0.18f to Color.Black,
                            0.66f to Color.Black,
                            0.75f to Color.Black.copy(alpha = 0.84f),
                            0.83f to Color.Black.copy(alpha = 0.56f),
                            0.91f to Color.Black.copy(alpha = 0.26f),
                            0.97f to Color.Black.copy(alpha = 0.08f),
                            1.00f to Color.Transparent,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                },
        ) {
            itemsIndexed(
                items = mutableQueueWindows,
                key = { _, item -> item.uid.hashCode() },
            ) { index, window ->
                ReorderableItem(
                    state = reorderableState,
                    key = window.uid.hashCode(),
                ) {
                    val isActive = window.uid == currentPlayingUid
                    val meta = window.mediaItem.metadata ?: return@ReorderableItem
                    val artistLine = remember(meta.artists, artistNameAliases) {
                        meta.artists.joinToArtistString(", ") {
                            ArtistNameAliases.resolve(artistNameAliases, it.id, it.name)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .animateItem()
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .then(
                                if (isActive) {
                                    Modifier.background(Color.White.copy(alpha = 0.12f))
                                } else {
                                    Modifier
                                },
                            )
                            .clickable {
                                if (!isListenTogetherGuest) {
                                    if (index == currentWindowIndex) {
                                        if (isCasting) {
                                            if (castIsPlaying) castHandler?.pause() else castHandler?.play()
                                        } else {
                                            playerConnection.togglePlayPause()
                                        }
                                    } else {
                                        if (isCasting) {
                                            val navigated = castHandler?.navigateToMediaIfInQueue(window.mediaItem.mediaId) ?: false
                                            if (!navigated) playerConnection.player.seekToDefaultPosition(window.firstPeriodIndex)
                                        } else {
                                            playerConnection.player.seekToDefaultPosition(window.firstPeriodIndex)
                                            playerConnection.player.playWhenReady = true
                                        }
                                    }
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        ) {
                            AsyncImage(
                                model = rememberSurfaceImageRequest(
                                    data = meta.thumbnailUrl?.resize(480, 480),
                                    surface = NetworkSurface.PLAYER,
                                    sizePx = 480,
                                    essential = true,
                                ),
                                contentDescription = null,
                                contentScale = if (cropAlbumArt) ContentScale.Crop else ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                            PlayingIndicatorBox(
                                isActive = isActive,
                                playWhenReady = isPlaying && isActive,
                                color = Color.White,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.48f)),
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = meta.title,
                                    color = Color(0xFFF5F5F7),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (meta.explicit) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(15.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(Color.White.copy(alpha = 0.30f)),
                                    ) {
                                        Text(
                                            text = "E",
                                            color = Color(0xFF141416),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            lineHeight = 9.sp,
                                        )
                                    }
                                }
                            }

                            if (artistLine.isNotBlank()) {
                                Text(
                                    text = artistLine,
                                    color = Color.White.copy(alpha = 0.62f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        if (!isListenTogetherGuest) {
                            IconButton(
                                onClick = {
                                    menuState.show {
                                        QueueMenu(
                                            mediaMetadata = meta,
                                            playerBottomSheetState = playerBottomSheetState,
                                            onShowDetailsDialog = {
                                                window.mediaItem.mediaId.let {
                                                    bottomSheetPageState.show { ShowMediaInfo(it) }
                                                }
                                            },
                                            onDismiss = menuState::dismiss,
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .draggableHandle(
                                        onDragStarted = {
                                            val player = playerConnection.player
                                            dragState.start(
                                                QueueDragSnapshot(
                                                    player,
                                                    player.getQueueWindows().map { it.uid },
                                                    player.shuffleModeEnabled,
                                                ),
                                                window.uid,
                                            )
                                        },
                                        onDragStopped = ::finishDrag,
                                    )
                                    .size(38.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.apple_drag_handle),
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.48f),
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineQueueGlassPill(
    iconRes: Int,
    isActive: Boolean,
    enabled: Boolean,
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    accentEndColor: Color? = null,
    isPulsing: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = CircleShape
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 550f),
        label = "pill_press_scale",
    )

    val useAccent = isActive && accentColor != null
    val activeBgTarget = accentColor ?: Color.White.copy(alpha = 0.88f)
    val bgColor by animateColorAsState(
        targetValue = if (isActive) activeBgTarget else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(durationMillis = 220),
        label = "pill_bg_color",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            useAccent -> Color.White.copy(alpha = 0.55f)
            isActive -> Color.White.copy(alpha = 0.72f)
            else -> Color.White.copy(alpha = 0.22f)
        },
        animationSpec = tween(durationMillis = 220),
        label = "pill_border_color",
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            useAccent -> Color.White
            isActive -> Color(0xFF1C1C1E)
            else -> Color.White
        },
        animationSpec = tween(durationMillis = 200),
        label = "pill_icon_tint",
    )

    val pulseTransition = rememberInfiniteTransition(label = "pill_glow_pulse")
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pill_glow_alpha",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(42.dp)
            .scale(pressScale)
            .clip(shape)
            .then(
                if (hazeState != null) {
                    Modifier.hazeEffect(state = hazeState) {
                        blurEnabled = true
                        blurRadius = 30.dp
                        backgroundColor = Color.Transparent
                        tints = listOf(HazeTint(bgColor))
                        noiseFactor = 0.035f
                    }
                } else {
                    Modifier.background(bgColor)
                },
            )
            .then(
                if (useAccent && accentEndColor != null) {
                    Modifier.background(
                        Brush.verticalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (isPulsing) 0.96f else 0.88f),
                                accentEndColor.copy(alpha = if (isPulsing) 0.88f else 0.76f),
                            ),
                        ),
                    )
                } else {
                    Modifier.background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isActive) 0.24f else 0.14f),
                                Color.Transparent,
                            ),
                        ),
                    )
                },
            )
            .border(
                width = if (isPulsing) 1.35.dp else 0.85.dp,
                color = if (isPulsing) Color.White.copy(alpha = glowAlpha) else borderColor,
                shape = shape,
            )
            .alpha(if (enabled) 1f else 0.38f)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
private fun PlayerQueueButton(
    icon: Int,
    onClick: () -> Unit,
    isActive: Boolean,
    enabled: Boolean = true,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    text: String? = null,
    textButtonColor: Color,
    iconButtonColor: Color,
    iconSize: androidx.compose.ui.unit.Dp,
    textBackgroundColor: Color,
    playerBackground: PlayerBackgroundStyle,
) {
    val appleCrimson = Color(0xFFFA243C)
    val buttonModifier =
        Modifier
            .clip(shape)
            .then(
                if (isActive) {
                    Modifier.background(appleCrimson.copy(alpha = 0.24f), shape)
                } else {
                    Modifier
                },
            )
            .clickable(enabled = enabled, onClick = onClick)

    val alphaFactor = if (enabled) 1f else 0.35f
    val appliedModifier = modifier.then(buttonModifier).alpha(alphaFactor)

    Box(
        modifier = appliedModifier,
        contentAlignment = Alignment.Center,
    ) {
        if (text != null) {
            Text(
                text = text,
                color = if (isActive) Color.White else Color.White.copy(alpha = 0.86f),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .basicMarquee(),
            )
        } else {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                modifier = Modifier.size(iconSize),
                tint =
                    when {
                        !enabled -> Color.White.copy(alpha = 0.45f)
                        isActive -> appleCrimson
                        else -> Color.White.copy(alpha = 0.88f)
                    },
            )
        }
    }
}

@Composable
private fun rememberAudioOutputIconRes(): Int {
    val context = LocalContext.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    fun resolveIcon(): Int {
        val devices = audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
        var hasBluetooth = false
        var hasWired = false
        for (device in devices) {
            when (device.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                AudioDeviceInfo.TYPE_HEARING_AID -> hasBluetooth = true
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_USB_HEADSET,
                AudioDeviceInfo.TYPE_USB_DEVICE,
                AudioDeviceInfo.TYPE_LINE_ANALOG,
                AudioDeviceInfo.TYPE_LINE_DIGITAL -> hasWired = true
                else -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && (
                            device.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                                device.type == AudioDeviceInfo.TYPE_BLE_SPEAKER ||
                                device.type == AudioDeviceInfo.TYPE_BLE_BROADCAST
                            )
                    ) {
                        hasBluetooth = true
                    }
                }
            }
        }
        return when {
            hasBluetooth -> R.drawable.apple_output_buds
            hasWired -> R.drawable.apple_output_wired
            else -> R.drawable.apple_output_phone
        }
    }

    var iconRes by remember { mutableStateOf(resolveIcon()) }

    DisposableEffect(context, audioManager) {
        iconRes = resolveIcon()
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                iconRes = resolveIcon()
            }
            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                iconRes = resolveIcon()
            }
        }
        audioManager?.registerAudioDeviceCallback(callback, null)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                iconRes = resolveIcon()
            }
        }
        val filter = IntentFilter().apply {
            addAction(AudioManager.ACTION_HEADSET_PLUG)
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        onDispose {
            audioManager?.unregisterAudioDeviceCallback(callback)
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    return iconRes
}
