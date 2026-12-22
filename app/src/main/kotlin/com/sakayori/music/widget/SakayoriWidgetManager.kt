/**
 * Sakayori Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sakayori.music.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.media.AudioManager
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import androidx.core.graphics.ColorUtils
import androidx.media3.common.Player
import androidx.palette.graphics.Palette
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.toBitmap
import com.sakayori.music.MainActivity
import com.sakayori.music.R
import com.sakayori.music.db.MusicDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class WidgetQueueItem(
    val title: String,
    val artist: String,
    val artworkUri: String?,
)

@Singleton
class SakayoriWidgetManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: MusicDatabase,
    private val playlistWidgetManager: PlaylistWidgetManager,
) {
    private val imageLoader by lazy { context.imageLoader }

    private var cachedArtworkUri: String? = null
    private var cachedAlbumArt: Bitmap? = null
    private var cachedWideBg: Bitmap? = null
    private var cachedSquareBg: Bitmap? = null
    private var cachedTallBg: Bitmap? = null
    private var cachedControlBg: Bitmap? = null

    private val queueThumbCache = object : LinkedHashMap<String, Bitmap>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?): Boolean = size > 16
    }

    fun hasActiveWidgets(): Boolean {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        return appWidgetManager.getAppWidgetIds(ComponentName(context, MusicWidgetReceiver::class.java)).isNotEmpty() ||
            appWidgetManager.getAppWidgetIds(ComponentName(context, AuraSquareWidgetReceiver::class.java)).isNotEmpty() ||
            appWidgetManager.getAppWidgetIds(ComponentName(context, AuraSplitWidgetReceiver::class.java)).isNotEmpty() ||
            appWidgetManager.getAppWidgetIds(ComponentName(context, AuraQueueWidgetReceiver::class.java)).isNotEmpty() ||
            appWidgetManager.getAppWidgetIds(ComponentName(context, AuraControlWidgetReceiver::class.java)).isNotEmpty() ||
            appWidgetManager.getAppWidgetIds(ComponentName(context, AuraLargeWidgetReceiver::class.java)).isNotEmpty() ||
            appWidgetManager.getAppWidgetIds(ComponentName(context, AuraGlassWidgetReceiver::class.java)).isNotEmpty() ||
            appWidgetManager.getAppWidgetIds(ComponentName(context, AuraLyricsWidgetReceiver::class.java)).isNotEmpty() ||
            appWidgetManager.getAppWidgetIds(ComponentName(context, AuraIslandWidgetReceiver::class.java)).isNotEmpty()
    }

    fun hasActiveLyricsWidgets(): Boolean {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        return appWidgetManager.getAppWidgetIds(ComponentName(context, AuraLyricsWidgetReceiver::class.java)).isNotEmpty()
    }

    fun hasActiveLargeWidgets(): Boolean {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        return appWidgetManager.getAppWidgetIds(ComponentName(context, AuraLargeWidgetReceiver::class.java)).isNotEmpty()
    }

    fun isLargeLyricsModeActive(): Boolean = isLargeLyricsModeActive(context)

    fun needsLyricsForWidgets(): Boolean =
        hasActiveLyricsWidgets() || (hasActiveLargeWidgets() && isLargeLyricsModeActive())

    suspend fun updateWidgets(
        title: String,
        artist: String,
        artworkUri: String?,
        isPlaying: Boolean,
        isLiked: Boolean,
        duration: Long = 0,
        currentPosition: Long = 0,
        queueItems: List<WidgetQueueItem> = emptyList(),
        lyricLines: List<String> = emptyList(),
        activeLyricIndex: Int = -1,
        shuffleEnabled: Boolean = false,
        repeatMode: Int = Player.REPEAT_MODE_OFF,
    ) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val wideIds = appWidgetManager.getAppWidgetIds(ComponentName(context, MusicWidgetReceiver::class.java))
        val squareIds = appWidgetManager.getAppWidgetIds(ComponentName(context, AuraSquareWidgetReceiver::class.java))
        val splitIds = appWidgetManager.getAppWidgetIds(ComponentName(context, AuraSplitWidgetReceiver::class.java))
        val queueIds = appWidgetManager.getAppWidgetIds(ComponentName(context, AuraQueueWidgetReceiver::class.java))
        val controlIds = appWidgetManager.getAppWidgetIds(ComponentName(context, AuraControlWidgetReceiver::class.java))
        val largeIds = appWidgetManager.getAppWidgetIds(ComponentName(context, AuraLargeWidgetReceiver::class.java))
        val glassIds = appWidgetManager.getAppWidgetIds(ComponentName(context, AuraGlassWidgetReceiver::class.java))
        val lyricsIds = appWidgetManager.getAppWidgetIds(ComponentName(context, AuraLyricsWidgetReceiver::class.java))
        val islandIds = appWidgetManager.getAppWidgetIds(ComponentName(context, AuraIslandWidgetReceiver::class.java))

        if (wideIds.isEmpty() && squareIds.isEmpty() && splitIds.isEmpty() &&
            queueIds.isEmpty() && controlIds.isEmpty() && largeIds.isEmpty() &&
            glassIds.isEmpty() && lyricsIds.isEmpty() && islandIds.isEmpty()
        ) return

        val needWideBg = wideIds.isNotEmpty() || splitIds.isNotEmpty() || islandIds.isNotEmpty()
        val needSquareBg = squareIds.isNotEmpty()
        val needControlBg = controlIds.isNotEmpty() || glassIds.isNotEmpty()
        val needTallBg = queueIds.isNotEmpty() || largeIds.isNotEmpty() || lyricsIds.isNotEmpty()

        val albumArt: Bitmap?
        val wideBg: Bitmap?
        val squareBg: Bitmap?
        val controlBg: Bitmap?
        val tallBg: Bitmap?

        val existingArt = cachedAlbumArt
        if (artworkUri != null && artworkUri == cachedArtworkUri && existingArt != null) {
            albumArt = existingArt
            wideBg = if (needWideBg) {
                cachedWideBg ?: withContext(Dispatchers.Default) {
                    createTintedBackground(existingArt, 640, 320, 42f)
                }.also { cachedWideBg = it }
            } else cachedWideBg
            squareBg = if (needSquareBg) {
                cachedSquareBg ?: withContext(Dispatchers.Default) {
                    createTintedBackground(existingArt, 340, 340, 38f)
                }.also { cachedSquareBg = it }
            } else cachedSquareBg
            controlBg = if (needControlBg) {
                cachedControlBg ?: withContext(Dispatchers.Default) {
                    createTintedBackground(existingArt, 640, 480, 42f)
                }.also { cachedControlBg = it }
            } else cachedControlBg
            tallBg = if (needTallBg) {
                cachedTallBg ?: withContext(Dispatchers.Default) {
                    createTintedBackground(existingArt, 520, 720, 48f)
                }.also { cachedTallBg = it }
            } else cachedTallBg
        } else {
            val loadedArt = artworkUri?.let { loadAlbumArt(it, 360) }
            albumArt = loadedArt
            if (loadedArt != null) {
                wideBg = if (needWideBg) withContext(Dispatchers.Default) { createTintedBackground(loadedArt, 640, 320, 42f) } else null
                squareBg = if (needSquareBg) withContext(Dispatchers.Default) { createTintedBackground(loadedArt, 340, 340, 38f) } else null
                controlBg = if (needControlBg) withContext(Dispatchers.Default) { createTintedBackground(loadedArt, 640, 480, 42f) } else null
                tallBg = if (needTallBg) withContext(Dispatchers.Default) { createTintedBackground(loadedArt, 520, 720, 48f) } else null
            } else {
                wideBg = null
                squareBg = null
                controlBg = null
                tallBg = null
            }
            cachedArtworkUri = artworkUri
            cachedAlbumArt = loadedArt
            cachedWideBg = wideBg
            cachedSquareBg = squareBg
            cachedControlBg = controlBg
            cachedTallBg = tallBg
        }

        val volumeProgress = getMediaVolumePercent()

        if (wideIds.isNotEmpty()) {
            val views = createWideRemoteViews(title, artist, albumArt, wideBg, isPlaying, isLiked)
            wideIds.forEach { appWidgetManager.updateAppWidget(it, views) }
        }

        if (squareIds.isNotEmpty()) {
            val views = createSquareRemoteViews(title, artist, albumArt, squareBg, isPlaying, isLiked)
            squareIds.forEach { appWidgetManager.updateAppWidget(it, views) }
        }

        if (splitIds.isNotEmpty()) {
            val views = createSplitRemoteViews(title, artist, albumArt, wideBg, isPlaying)
            splitIds.forEach { appWidgetManager.updateAppWidget(it, views) }
        }

        if (queueIds.isNotEmpty()) {
            val queueThumbs = queueItems.take(4).map { item ->
                val uri = item.artworkUri
                if (uri != null) {
                    queueThumbCache[uri] ?: loadAlbumArt(uri, 120)?.let { bmp ->
                        getRoundedCornerBitmap(bmp, 18f).also { queueThumbCache[uri] = it }
                    }
                } else null
            }
            val views = createQueueRemoteViews(
                title, artist, albumArt, tallBg, isPlaying, isLiked, duration, currentPosition, queueItems, queueThumbs
            )
            queueIds.forEach { appWidgetManager.updateAppWidget(it, views) }
        }

        if (controlIds.isNotEmpty()) {
            val views = createControlRemoteViews(
                title, artist, albumArt, controlBg, isPlaying, duration, currentPosition, volumeProgress, shuffleEnabled, repeatMode
            )
            controlIds.forEach { appWidgetManager.updateAppWidget(it, views) }
        }

        val largeLyricsMode = isLargeLyricsModeActive()

        if (largeIds.isNotEmpty()) {
            largeIds.forEach { widgetId ->
                val views = createLargeRemoteViews(
                    widgetId, title, artist, albumArt, tallBg, isPlaying, isLiked, duration, currentPosition, volumeProgress, largeLyricsMode, lyricLines, activeLyricIndex, shouldScroll = false
                )
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }

        if (glassIds.isNotEmpty()) {
            val views = createGlassRemoteViews(
                title, artist, controlBg, isPlaying, isLiked, duration, currentPosition, volumeProgress
            )
            glassIds.forEach { appWidgetManager.updateAppWidget(it, views) }
        }

        if (lyricsIds.isNotEmpty()) {
            lyricsIds.forEach { widgetId ->
                val views = createLyricsRemoteViews(
                    widgetId, title, artist, albumArt, tallBg, isPlaying, duration, currentPosition, lyricLines, activeLyricIndex, shouldScroll = false, shuffleEnabled = shuffleEnabled, repeatMode = repeatMode
                )
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }

        if (islandIds.isNotEmpty()) {
            val views = createIslandRemoteViews(
                title, artist, albumArt, wideBg, isPlaying, duration, currentPosition, shuffleEnabled, repeatMode
            )
            islandIds.forEach { appWidgetManager.updateAppWidget(it, views) }
        }
    }

    private fun createWideRemoteViews(
        title: String,
        artist: String,
        albumArt: Bitmap?,
        bgBitmap: Bitmap?,
        isPlaying: Boolean,
        isLiked: Boolean,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_aura_wide)
        applyBackground(views, R.id.widget_bg_image, bgBitmap)

        views.setTextViewText(R.id.widget_song_title, title)
        views.setTextViewText(R.id.widget_artist_name, artist)

        views.setImageViewBitmap(
            R.id.widget_album_art,
            if (albumArt != null) getRoundedCornerBitmap(albumArt, 36f) else getRoundedDefaultIcon(36f),
        )

        views.setImageViewResource(
            R.id.widget_play_pause,
            if (isPlaying) R.drawable.apple_pause_fill else R.drawable.apple_play_fill,
        )
        views.setImageViewResource(
            R.id.widget_like_button,
            if (isLiked) R.drawable.ic_widget_heart_red else R.drawable.ic_widget_heart_white_outline,
        )

        views.setOnClickPendingIntent(R.id.widget_root, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_album_art, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_prev_button, getPreviousIntent())
        views.setOnClickPendingIntent(R.id.widget_play_pause, getPlayPauseIntent())
        views.setOnClickPendingIntent(R.id.widget_next_button, getNextIntent())
        views.setOnClickPendingIntent(R.id.widget_like_button, getLikeIntent())

        return views
    }

    private fun createSquareRemoteViews(
        title: String,
        artist: String,
        albumArt: Bitmap?,
        bgBitmap: Bitmap?,
        isPlaying: Boolean,
        isLiked: Boolean,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_aura_square)
        applyBackground(views, R.id.widget_square_bg_image, bgBitmap)

        views.setTextViewText(R.id.widget_square_song_title, title)
        views.setTextViewText(R.id.widget_square_artist_name, artist)

        views.setImageViewBitmap(
            R.id.widget_square_album_art,
            if (albumArt != null) getRoundedCornerBitmap(albumArt, 28f) else getRoundedDefaultIcon(28f),
        )

        views.setImageViewResource(
            R.id.widget_square_play_pause,
            if (isPlaying) R.drawable.apple_pause_fill else R.drawable.apple_play_fill,
        )
        views.setImageViewResource(
            R.id.widget_square_like_button,
            if (isLiked) R.drawable.ic_widget_heart_red else R.drawable.ic_widget_heart_white_outline,
        )

        views.setOnClickPendingIntent(R.id.widget_square_root, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_square_album_art, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_square_prev_button, getPreviousIntent())
        views.setOnClickPendingIntent(R.id.widget_square_play_pause, getPlayPauseIntent())
        views.setOnClickPendingIntent(R.id.widget_square_next_button, getNextIntent())
        views.setOnClickPendingIntent(R.id.widget_square_like_button, getLikeIntent())

        return views
    }

    private fun createSplitRemoteViews(
        title: String,
        artist: String,
        albumArt: Bitmap?,
        bgBitmap: Bitmap?,
        isPlaying: Boolean,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_aura_split)
        applyBackground(views, R.id.widget_split_bg_image, bgBitmap)

        views.setTextViewText(R.id.widget_split_song_title, title)
        views.setTextViewText(R.id.widget_split_artist_name, artist)

        val artBitmap = albumArt ?: getDefaultIconBitmap()
        views.setImageViewBitmap(
            R.id.widget_split_album_art,
            getRoundedCornerBitmap(artBitmap, 36f),
        )

        views.setImageViewResource(
            R.id.widget_split_play_pause,
            if (isPlaying) R.drawable.apple_pause_fill else R.drawable.apple_play_fill,
        )

        views.setOnClickPendingIntent(R.id.widget_split_root, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_split_album_art, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_split_prev_button, getPreviousIntent())
        views.setOnClickPendingIntent(R.id.widget_split_play_pause, getPlayPauseIntent())
        views.setOnClickPendingIntent(R.id.widget_split_next_button, getNextIntent())

        return views
    }

    private fun createQueueRemoteViews(
        title: String,
        artist: String,
        albumArt: Bitmap?,
        bgBitmap: Bitmap?,
        isPlaying: Boolean,
        isLiked: Boolean,
        duration: Long,
        currentPosition: Long,
        queueItems: List<WidgetQueueItem>,
        queueThumbs: List<Bitmap?>,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_aura_queue)
        applyBackground(views, R.id.widget_queue_bg_image, bgBitmap)

        views.setTextViewText(R.id.widget_queue_song_title, title)
        views.setTextViewText(R.id.widget_queue_artist_name, artist)
        views.setImageViewBitmap(
            R.id.widget_queue_album_art,
            if (albumArt != null) getRoundedCornerBitmap(albumArt, 28f) else getRoundedDefaultIcon(28f),
        )

        val progress = if (duration > 0) ((currentPosition.toDouble() / duration) * 1000).toInt().coerceIn(0, 1000) else 0
        views.setProgressBar(R.id.widget_queue_progress, 1000, progress, false)
        views.setTextViewText(R.id.widget_queue_elapsed_time, formatTime(currentPosition))
        views.setTextViewText(R.id.widget_queue_total_time, formatTime(duration))

        views.setImageViewResource(
            R.id.widget_queue_play_pause,
            if (isPlaying) R.drawable.apple_pause_fill else R.drawable.apple_play_fill,
        )
        views.setImageViewResource(
            R.id.widget_queue_like_button,
            if (isLiked) R.drawable.ic_widget_star_filled else R.drawable.ic_widget_star_outline,
        )

        val rowIds = intArrayOf(
            R.id.widget_queue_row_0,
            R.id.widget_queue_row_1,
            R.id.widget_queue_row_2,
            R.id.widget_queue_row_3,
        )
        val artIds = intArrayOf(
            R.id.widget_queue_art_0,
            R.id.widget_queue_art_1,
            R.id.widget_queue_art_2,
            R.id.widget_queue_art_3,
        )
        val titleIds = intArrayOf(
            R.id.widget_queue_title_0,
            R.id.widget_queue_title_1,
            R.id.widget_queue_title_2,
            R.id.widget_queue_title_3,
        )
        val artistIds = intArrayOf(
            R.id.widget_queue_artist_0,
            R.id.widget_queue_artist_1,
            R.id.widget_queue_artist_2,
            R.id.widget_queue_artist_3,
        )

        for (i in 0 until 4) {
            val item = queueItems.getOrNull(i)
            if (item != null) {
                views.setViewVisibility(rowIds[i], View.VISIBLE)
                views.setTextViewText(titleIds[i], item.title)
                views.setTextViewText(artistIds[i], item.artist)
                val thumb = queueThumbs.getOrNull(i) ?: getRoundedDefaultIcon(18f)
                views.setImageViewBitmap(artIds[i], thumb)
            } else {
                views.setViewVisibility(rowIds[i], View.GONE)
            }
        }

        views.setOnClickPendingIntent(R.id.widget_queue_root, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_queue_open_button, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_queue_like_button, getLikeIntent())
        views.setOnClickPendingIntent(R.id.widget_queue_prev_button, getPreviousIntent())
        views.setOnClickPendingIntent(R.id.widget_queue_play_pause, getPlayPauseIntent())
        views.setOnClickPendingIntent(R.id.widget_queue_next_button, getNextIntent())
        rowIds.forEach { views.setOnClickPendingIntent(it, getOpenAppIntent()) }

        return views
    }

    private fun createControlRemoteViews(
        title: String,
        artist: String,
        albumArt: Bitmap?,
        bgBitmap: Bitmap?,
        isPlaying: Boolean,
        duration: Long,
        currentPosition: Long,
        volumeProgress: Int,
        shuffleEnabled: Boolean,
        repeatMode: Int,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_aura_control)
        applyBackground(views, R.id.widget_control_bg_image, bgBitmap)

        views.setTextViewText(R.id.widget_control_song_title, title)
        views.setTextViewText(R.id.widget_control_artist_name, artist)
        views.setImageViewBitmap(
            R.id.widget_control_album_art,
            if (albumArt != null) getRoundedCornerBitmap(albumArt, 28f) else getRoundedDefaultIcon(28f),
        )

        val progress = if (duration > 0) ((currentPosition.toDouble() / duration) * 1000).toInt().coerceIn(0, 1000) else 0
        views.setProgressBar(R.id.widget_control_progress, 1000, progress, false)
        views.setTextViewText(R.id.widget_control_elapsed_time, formatTime(currentPosition))
        val remaining = (duration - currentPosition).coerceAtLeast(0L)
        views.setTextViewText(R.id.widget_control_remaining_time, "-${formatTime(remaining)}")

        views.setImageViewResource(
            R.id.widget_control_play_pause,
            if (isPlaying) R.drawable.apple_pause_fill else R.drawable.apple_play_fill,
        )
        views.setProgressBar(R.id.widget_control_volume_bar, 100, volumeProgress, false)

        views.setOnClickPendingIntent(R.id.widget_control_root, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_control_prev_button, getPreviousIntent())
        views.setOnClickPendingIntent(R.id.widget_control_play_pause, getPlayPauseIntent())
        views.setOnClickPendingIntent(R.id.widget_control_next_button, getNextIntent())
        views.setOnClickPendingIntent(R.id.widget_control_vol_down, getVolumeDownIntent())
        views.setOnClickPendingIntent(R.id.widget_control_vol_up, getVolumeUpIntent())
        bindShuffleAndRepeat(
            views,
            R.id.widget_control_shuffle_button,
            R.id.widget_control_repeat_button,
            shuffleEnabled,
            repeatMode,
        )

        return views
    }

    private fun createLargeRemoteViews(
        appWidgetId: Int,
        title: String,
        artist: String,
        albumArt: Bitmap?,
        bgBitmap: Bitmap?,
        isPlaying: Boolean,
        isLiked: Boolean,
        duration: Long,
        currentPosition: Long,
        volumeProgress: Int,
        lyricsMode: Boolean,
        lyricLines: List<String>,
        activeLyricIndex: Int,
        shouldScroll: Boolean,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_aura_large)
        applyBackground(views, R.id.widget_large_bg_image, bgBitmap)

        views.setTextViewText(R.id.widget_large_song_title, title)
        views.setTextViewText(R.id.widget_large_artist_name, artist)
        views.setImageViewBitmap(
            R.id.widget_large_album_art,
            if (albumArt != null) getRoundedCornerBitmap(albumArt, 28f) else getRoundedDefaultIcon(28f),
        )

        if (lyricsMode) {
            views.setViewVisibility(R.id.widget_large_album_art, View.GONE)
            views.setViewVisibility(R.id.widget_large_info_row, View.GONE)
            views.setViewVisibility(R.id.widget_large_lyrics_container, View.VISIBLE)

            views.setTextViewText(R.id.widget_large_lyrics_song_title, title)
            views.setTextViewText(R.id.widget_large_lyrics_artist_name, artist)
            views.setImageViewBitmap(
                R.id.widget_large_lyrics_thumb,
                if (albumArt != null) getRoundedCornerBitmap(albumArt, 20f) else getRoundedDefaultIcon(20f),
            )
            bindCenteredLyrics(
                views,
                lyricLines,
                activeLyricIndex,
                R.id.widget_large_lyric_prev2,
                R.id.widget_large_lyric_prev1,
                R.id.widget_large_lyric_active,
                R.id.widget_large_lyric_next1,
                R.id.widget_large_lyric_next2,
                R.id.widget_large_lyrics_empty,
                context.getString(R.string.lyrics_not_found),
            )
        } else {
            views.setViewVisibility(R.id.widget_large_album_art, View.VISIBLE)
            views.setViewVisibility(R.id.widget_large_info_row, View.VISIBLE)
            views.setViewVisibility(R.id.widget_large_lyrics_container, View.GONE)
        }

        val progress = if (duration > 0) ((currentPosition.toDouble() / duration) * 1000).toInt().coerceIn(0, 1000) else 0
        views.setProgressBar(R.id.widget_large_progress, 1000, progress, false)
        views.setTextViewText(R.id.widget_large_elapsed_time, formatTime(currentPosition))
        val remaining = (duration - currentPosition).coerceAtLeast(0L)
        views.setTextViewText(R.id.widget_large_remaining_time, "-${formatTime(remaining)}")

        views.setImageViewResource(
            R.id.widget_large_play_pause,
            if (isPlaying) R.drawable.apple_pause_fill else R.drawable.apple_play_fill,
        )
        views.setImageViewResource(
            R.id.widget_large_like_button,
            if (isLiked) R.drawable.ic_widget_star_filled else R.drawable.ic_widget_star_outline,
        )
        views.setProgressBar(R.id.widget_large_volume_bar, 100, volumeProgress, false)

        views.setOnClickPendingIntent(R.id.widget_large_root, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_large_lyrics_button, getToggleLargeLyricsIntent())
        views.setOnClickPendingIntent(R.id.widget_large_lyrics_close_button, getToggleLargeLyricsIntent())
        views.setOnClickPendingIntent(R.id.widget_large_like_button, getLikeIntent())
        views.setOnClickPendingIntent(R.id.widget_large_prev_button, getPreviousIntent())
        views.setOnClickPendingIntent(R.id.widget_large_play_pause, getPlayPauseIntent())
        views.setOnClickPendingIntent(R.id.widget_large_next_button, getNextIntent())
        views.setOnClickPendingIntent(R.id.widget_large_vol_down, getVolumeDownIntent())
        views.setOnClickPendingIntent(R.id.widget_large_vol_up, getVolumeUpIntent())
        views.setOnClickPendingIntent(R.id.widget_large_airplay_button, getOutputPanelIntent())

        return views
    }

    private fun createGlassRemoteViews(
        title: String,
        artist: String,
        bgBitmap: Bitmap?,
        isPlaying: Boolean,
        isLiked: Boolean,
        duration: Long,
        currentPosition: Long,
        volumeProgress: Int,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_aura_glass)
        applyBackground(views, R.id.widget_glass_bg_image, bgBitmap)

        views.setTextViewText(R.id.widget_glass_song_title, title)
        views.setTextViewText(R.id.widget_glass_artist_name, artist)

        val progress = if (duration > 0) ((currentPosition.toDouble() / duration) * 1000).toInt().coerceIn(0, 1000) else 0
        views.setProgressBar(R.id.widget_glass_progress, 1000, progress, false)
        views.setTextViewText(R.id.widget_glass_elapsed_time, formatTime(currentPosition))
        val remaining = (duration - currentPosition).coerceAtLeast(0L)
        views.setTextViewText(R.id.widget_glass_remaining_time, "-${formatTime(remaining)}")

        views.setImageViewResource(
            R.id.widget_glass_play_pause,
            if (isPlaying) R.drawable.apple_pause_fill else R.drawable.apple_play_fill,
        )
        views.setImageViewResource(
            R.id.widget_glass_like_button,
            if (isLiked) R.drawable.ic_widget_star_filled else R.drawable.ic_widget_star_outline,
        )
        views.setProgressBar(R.id.widget_glass_volume_bar, 100, volumeProgress, false)

        views.setOnClickPendingIntent(R.id.widget_glass_root, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_glass_top_icon, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_glass_like_button, getLikeIntent())
        views.setOnClickPendingIntent(R.id.widget_glass_prev_button, getPreviousIntent())
        views.setOnClickPendingIntent(R.id.widget_glass_play_pause, getPlayPauseIntent())
        views.setOnClickPendingIntent(R.id.widget_glass_next_button, getNextIntent())
        views.setOnClickPendingIntent(R.id.widget_glass_airplay_button, getOutputPanelIntent())
        views.setOnClickPendingIntent(R.id.widget_glass_vol_down, getVolumeDownIntent())
        views.setOnClickPendingIntent(R.id.widget_glass_vol_up, getVolumeUpIntent())

        return views
    }

    private fun createLyricsRemoteViews(
        appWidgetId: Int,
        title: String,
        artist: String,
        albumArt: Bitmap?,
        bgBitmap: Bitmap?,
        isPlaying: Boolean,
        duration: Long,
        currentPosition: Long,
        lyricLines: List<String>,
        activeLyricIndex: Int,
        shouldScroll: Boolean,
        shuffleEnabled: Boolean,
        repeatMode: Int,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_aura_lyrics)
        applyBackground(views, R.id.widget_lyrics_bg_image, bgBitmap)

        views.setTextViewText(R.id.widget_lyrics_song_title, title)
        views.setTextViewText(R.id.widget_lyrics_artist_name, artist)
        views.setImageViewBitmap(
            R.id.widget_lyrics_album_art,
            if (albumArt != null) getRoundedCornerBitmap(albumArt, 24f) else getRoundedDefaultIcon(24f),
        )

        val progress = if (duration > 0) ((currentPosition.toDouble() / duration) * 1000).toInt().coerceIn(0, 1000) else 0
        views.setProgressBar(R.id.widget_lyrics_progress, 1000, progress, false)
        views.setTextViewText(R.id.widget_lyrics_elapsed_time, formatTime(currentPosition))
        val remaining = (duration - currentPosition).coerceAtLeast(0L)
        views.setTextViewText(R.id.widget_lyrics_remaining_time, "-${formatTime(remaining)}")

        views.setImageViewResource(
            R.id.widget_lyrics_play_pause,
            if (isPlaying) R.drawable.apple_pause_fill else R.drawable.apple_play_fill,
        )

        bindCenteredLyrics(
            views,
            lyricLines,
            activeLyricIndex,
            R.id.widget_lyrics_prev2,
            R.id.widget_lyrics_prev1,
            R.id.widget_lyrics_active,
            R.id.widget_lyrics_next1,
            R.id.widget_lyrics_next2,
            R.id.widget_lyrics_empty,
            context.getString(R.string.lyrics_not_found),
        )

        views.setOnClickPendingIntent(R.id.widget_lyrics_root, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_lyrics_album_art, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_lyrics_top_icon, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_lyrics_prev_button, getPreviousIntent())
        views.setOnClickPendingIntent(R.id.widget_lyrics_play_pause, getPlayPauseIntent())
        views.setOnClickPendingIntent(R.id.widget_lyrics_next_button, getNextIntent())
        bindShuffleAndRepeat(
            views,
            R.id.widget_lyrics_shuffle_button,
            R.id.widget_lyrics_repeat_button,
            shuffleEnabled,
            repeatMode,
        )

        return views
    }

    private fun createIslandRemoteViews(
        title: String,
        artist: String,
        albumArt: Bitmap?,
        bgBitmap: Bitmap?,
        isPlaying: Boolean,
        duration: Long,
        currentPosition: Long,
        shuffleEnabled: Boolean,
        repeatMode: Int,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_aura_island)
        applyBackground(views, R.id.widget_island_bg_image, bgBitmap)

        views.setTextViewText(R.id.widget_island_song_title, title)
        views.setTextViewText(R.id.widget_island_artist_name, artist)
        views.setImageViewBitmap(
            R.id.widget_island_album_art,
            if (albumArt != null) getRoundedCornerBitmap(albumArt, 24f) else getRoundedDefaultIcon(24f),
        )

        val progress = if (duration > 0) ((currentPosition.toDouble() / duration) * 1000).toInt().coerceIn(0, 1000) else 0
        views.setProgressBar(R.id.widget_island_progress, 1000, progress, false)
        views.setTextViewText(R.id.widget_island_elapsed_time, formatTime(currentPosition))
        val remaining = (duration - currentPosition).coerceAtLeast(0L)
        views.setTextViewText(R.id.widget_island_remaining_time, "-${formatTime(remaining)}")

        views.setImageViewResource(
            R.id.widget_island_play_pause,
            if (isPlaying) R.drawable.apple_pause_fill else R.drawable.apple_play_fill,
        )

        views.setOnClickPendingIntent(R.id.widget_island_root, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_island_album_art, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_island_waveform, getOpenAppIntent())
        views.setOnClickPendingIntent(R.id.widget_island_prev_button, getPreviousIntent())
        views.setOnClickPendingIntent(R.id.widget_island_play_pause, getPlayPauseIntent())
        views.setOnClickPendingIntent(R.id.widget_island_next_button, getNextIntent())
        bindShuffleAndRepeat(
            views,
            R.id.widget_island_shuffle_button,
            R.id.widget_island_repeat_button,
            shuffleEnabled,
            repeatMode,
        )

        return views
    }

    private fun applyBackground(views: RemoteViews, imageViewId: Int, bgBitmap: Bitmap?) {
        if (bgBitmap != null) {
            views.setImageViewBitmap(imageViewId, bgBitmap)
        } else {
            views.setImageViewResource(imageViewId, R.drawable.widget_aura_default_bg)
        }
    }

    private fun getMediaVolumePercent(): Int {
        return try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 60
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (max > 0) ((current * 100f) / max).toInt().coerceIn(0, 100) else 60
        } catch (_: Exception) {
            60
        }
    }

    private fun formatTime(ms: Long): String {
        val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%d:%02d", minutes, seconds)
    }

    private fun createTintedBackground(
        source: Bitmap,
        width: Int,
        height: Int,
        cornerRadius: Float,
    ): Bitmap {
        val palette = Palette.from(source).maximumColorCount(12).generate()
        val dominant = palette.getDarkVibrantColor(
            palette.getDarkMutedColor(
                palette.getVibrantColor(Color.rgb(42, 36, 62))
            )
        )
        val muted = palette.getDarkMutedColor(
            palette.getMutedColor(Color.rgb(24, 28, 42))
        )

        // Apple Music style: rich Gaussian-blurred song thumbnail fills the widget panel
        val topColor = ColorUtils.setAlphaComponent(
            ColorUtils.blendARGB(dominant, Color.rgb(18, 18, 26), 0.35f),
            48,
        )
        val bottomColor = ColorUtils.setAlphaComponent(
            ColorUtils.blendARGB(muted, Color.rgb(10, 12, 18), 0.45f),
            68,
        )

        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val rect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val clipPath = Path().apply {
            addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW)
        }

        canvas.save()
        canvas.clipPath(clipPath)

        // 1. True Gaussian-blurred song thumbnail as the primary Apple-style backdrop
        val blurredArt = createBlurredBackdrop(source, radius = 24)
        val scale = maxOf(
            width.toFloat() / blurredArt.width.toFloat(),
            height.toFloat() / blurredArt.height.toFloat(),
        )
        val scaledW = blurredArt.width * scale
        val scaledH = blurredArt.height * scale
        val dx = (width - scaledW) / 2f
        val dy = (height - scaledH) / 2f
        val blurDest = RectF(dx, dy, dx + scaledW, dy + scaledH)
        val blurPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = 248
        }
        canvas.drawBitmap(blurredArt, null, blurDest, blurPaint)
        if (blurredArt != source) {
            blurredArt.recycle()
        }

        // 2. Subtle dark/palette scrim so white bold lyrics stay super readable
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                width.toFloat(),
                height.toFloat(),
                topColor,
                bottomColor,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(rect, bgPaint)

        // 3. Soft milky frost veil
        val frostVeilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                0f,
                height.toFloat(),
                Color.argb(22, 255, 255, 255),
                Color.argb(8, 255, 255, 255),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(rect, frostVeilPaint)

        // 4. Frosted-glass micro-grain texture
        val grainPaint = Paint().apply {
            shader = BitmapShader(getFrostGrainTile(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        }
        canvas.drawRect(rect, grainPaint)

        // 5. Diagonal liquid-glass specular sheen
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                width.toFloat(),
                height.toFloat(),
                intArrayOf(
                    Color.argb(52, 255, 255, 255),
                    Color.argb(10, 255, 255, 255),
                    Color.argb(24, 255, 255, 255),
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(rect, sheenPaint)
        canvas.restore()

        // 6. Crisp frosted glass border catching light on top-left edge
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            shader = LinearGradient(
                0f,
                0f,
                width.toFloat(),
                height.toFloat(),
                Color.argb(56, 255, 255, 255),
                Color.argb(18, 255, 255, 255),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(
            RectF(1f, 1f, width - 1f, height - 1f),
            cornerRadius,
            cornerRadius,
            borderPaint,
        )

        return output
    }

    private fun createBlurredBackdrop(source: Bitmap, radius: Int): Bitmap {
        val sampleSize = 144
        val small = Bitmap.createScaledBitmap(source, sampleSize, sampleSize, true)
        val w = small.width
        val h = small.height
        val pixels = IntArray(w * h)
        val temp = IntArray(w * h)
        small.getPixels(pixels, 0, w, 0, 0, w, h)

        val sigma = (radius / 2f).coerceAtLeast(1f)
        val twoSigmaSq = 2.0 * sigma * sigma
        val kernel = FloatArray(radius * 2 + 1)
        var kernelSum = 0f
        for (i in -radius..radius) {
            val weight = Math.exp(-((i * i).toDouble()) / twoSigmaSq).toFloat()
            kernel[i + radius] = weight
            kernelSum += weight
        }
        for (i in kernel.indices) {
            kernel[i] /= kernelSum
        }

        // Horizontal separable Gaussian pass (pixels -> temp)
        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in 0 until w) {
                var rAcc = 0f
                var gAcc = 0f
                var bAcc = 0f
                for (k in -radius..radius) {
                    val sx = (x + k).coerceIn(0, w - 1)
                    val c = pixels[rowOffset + sx]
                    val weight = kernel[k + radius]
                    rAcc += ((c ushr 16) and 0xFF) * weight
                    gAcc += ((c ushr 8) and 0xFF) * weight
                    bAcc += (c and 0xFF) * weight
                }
                val r = rAcc.toInt().coerceIn(0, 255)
                val g = gAcc.toInt().coerceIn(0, 255)
                val b = bAcc.toInt().coerceIn(0, 255)
                temp[rowOffset + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }

        // Vertical separable Gaussian pass (temp -> pixels)
        for (x in 0 until w) {
            for (y in 0 until h) {
                var rAcc = 0f
                var gAcc = 0f
                var bAcc = 0f
                for (k in -radius..radius) {
                    val sy = (y + k).coerceIn(0, h - 1)
                    val c = temp[sy * w + x]
                    val weight = kernel[k + radius]
                    rAcc += ((c ushr 16) and 0xFF) * weight
                    gAcc += ((c ushr 8) and 0xFF) * weight
                    bAcc += (c and 0xFF) * weight
                }
                val r = rAcc.toInt().coerceIn(0, 255)
                val g = gAcc.toInt().coerceIn(0, 255)
                val b = bAcc.toInt().coerceIn(0, 255)
                pixels[y * w + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }

        val blurred = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        blurred.setPixels(pixels, 0, w, 0, 0, w, h)
        if (small != source) {
            small.recycle()
        }
        return blurred
    }

    private suspend fun loadAlbumArt(artworkUri: String, size: Int = 360): Bitmap? {
        return withContext(Dispatchers.IO) {
            try {
                val request = ImageRequest.Builder(context)
                    .data(artworkUri)
                    .size(size, size)
                    .allowHardware(false)
                    .crossfade(false)
                    .build()
                val result = imageLoader.execute(request)
                result.image?.toBitmap()
            } catch (e: Exception) {
                null
            }
        }
    }

    private fun getRoundedCornerBitmap(bitmap: Bitmap, cornerRadius: Float): Bitmap {
        val size = minOf(bitmap.width, bitmap.height)
        val xOffset = (bitmap.width - size) / 2
        val yOffset = (bitmap.height - size) / 2
        val squareBitmap = Bitmap.createBitmap(bitmap, xOffset, yOffset, size, size)

        val radius = maxOf(cornerRadius, size * 0.10f)
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint().apply {
            isAntiAlias = true
            isFilterBitmap = true
            shader = BitmapShader(squareBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val rect = RectF(0f, 0f, size.toFloat(), size.toFloat())
        canvas.drawRoundRect(rect, radius, radius, paint)

        if (squareBitmap != bitmap) {
            squareBitmap.recycle()
        }

        return output
    }

    private fun getLeftRoundedBitmap(bitmap: Bitmap, cornerRadius: Float): Bitmap {
        val size = minOf(bitmap.width, bitmap.height)
        val xOffset = (bitmap.width - size) / 2
        val yOffset = (bitmap.height - size) / 2
        val squareBitmap = Bitmap.createBitmap(bitmap, xOffset, yOffset, size, size)

        val radius = maxOf(cornerRadius, size * 0.10f)
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint().apply {
            isAntiAlias = true
            isFilterBitmap = true
            shader = BitmapShader(squareBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val path = Path().apply {
            val radii = floatArrayOf(
                radius, radius,
                0f, 0f,
                0f, 0f,
                radius, radius,
            )
            addRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), radii, Path.Direction.CW)
        }
        canvas.drawPath(path, paint)

        if (squareBitmap != bitmap) {
            squareBitmap.recycle()
        }

        return output
    }

    private fun getDefaultIconBitmap(): Bitmap {
        val drawable = context.packageManager.getApplicationIcon(context.packageName)
        val size = 300
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        return bitmap
    }

    private fun getRoundedDefaultIcon(cornerRadius: Float): Bitmap {
        return getRoundedCornerBitmap(getDefaultIconBitmap(), cornerRadius)
    }

    private fun getOpenAppIntent(): PendingIntent = createOpenAppIntent(context)
    private fun getPlayPauseIntent(): PendingIntent = createActionIntent(context, 1, MusicWidgetReceiver.ACTION_PLAY_PAUSE)
    private fun getLikeIntent(): PendingIntent = createActionIntent(context, 2, MusicWidgetReceiver.ACTION_LIKE)
    private fun getNextIntent(): PendingIntent = createActionIntent(context, 3, MusicWidgetReceiver.ACTION_NEXT)
    private fun getPreviousIntent(): PendingIntent = createActionIntent(context, 4, MusicWidgetReceiver.ACTION_PREVIOUS)
    private fun getVolumeDownIntent(): PendingIntent = createActionIntent(context, 5, MusicWidgetReceiver.ACTION_VOL_DOWN)
    private fun getVolumeUpIntent(): PendingIntent = createActionIntent(context, 6, MusicWidgetReceiver.ACTION_VOL_UP)
    private fun getOutputPanelIntent(): PendingIntent = createActionIntent(context, 7, MusicWidgetReceiver.ACTION_OUTPUT_PANEL)
    private fun getToggleLargeLyricsIntent(): PendingIntent = createActionIntent(context, 8, MusicWidgetReceiver.ACTION_TOGGLE_LARGE_LYRICS)
    private fun getShuffleIntent(): PendingIntent = createActionIntent(context, 9, MusicWidgetReceiver.ACTION_SHUFFLE)
    private fun getRepeatIntent(): PendingIntent = createActionIntent(context, 10, MusicWidgetReceiver.ACTION_REPEAT)

    private fun bindShuffleAndRepeat(
        views: RemoteViews,
        shuffleButtonId: Int,
        repeatButtonId: Int,
        shuffleEnabled: Boolean,
        repeatMode: Int,
    ) {
        val activeTint = Color.rgb(250, 35, 59)
        val inactiveTint = Color.argb(190, 255, 255, 255)
        views.setInt(shuffleButtonId, "setColorFilter", if (shuffleEnabled) activeTint else inactiveTint)
        views.setOnClickPendingIntent(shuffleButtonId, getShuffleIntent())

        views.setImageViewResource(
            repeatButtonId,
            if (repeatMode == Player.REPEAT_MODE_ONE) R.drawable.apple_repeat_one else R.drawable.apple_repeat,
        )
        views.setInt(
            repeatButtonId,
            "setColorFilter",
            if (repeatMode != Player.REPEAT_MODE_OFF) activeTint else inactiveTint,
        )
        views.setOnClickPendingIntent(repeatButtonId, getRepeatIntent())
    }

    companion object {
        private const val WIDGET_PREFS = "aura_widget_prefs"
        private const val KEY_LARGE_LYRICS_MODE = "large_lyrics_mode"

        @Volatile
        private var cachedFrostGrainTile: Bitmap? = null

        private fun getFrostGrainTile(): Bitmap {
            cachedFrostGrainTile?.let { return it }
            val size = 64
            val pixels = IntArray(size * size)
            var seed = 0x5A17C3B1
            for (i in pixels.indices) {
                seed = seed * 1664525 + 1013904223
                val v = (seed ushr 24) and 0xFF
                val alpha = 10 + (v % 12)
                val lum = if ((v and 1) == 0) 255 else 210
                pixels[i] = Color.argb(alpha, lum, lum, lum)
            }
            return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, size, 0, 0, size, size)
                cachedFrostGrainTile = this
            }
        }

        fun isLargeLyricsModeActive(context: Context): Boolean =
            context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_LARGE_LYRICS_MODE, false)

        fun toggleLargeLyricsMode(context: Context): Boolean {
            val prefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
            val next = !prefs.getBoolean(KEY_LARGE_LYRICS_MODE, false)
            prefs.edit().putBoolean(KEY_LARGE_LYRICS_MODE, next).apply()
            return next
        }

        private fun bindCenteredLyrics(
            views: RemoteViews,
            lyricLines: List<String>,
            activeLyricIndex: Int,
            prev2Id: Int,
            prev1Id: Int,
            activeId: Int,
            next1Id: Int,
            next2Id: Int,
            emptyId: Int,
            emptyMessage: String,
        ) {
            val slotIds = intArrayOf(prev2Id, prev1Id, activeId, next1Id, next2Id)
            if (lyricLines.isEmpty()) {
                slotIds.forEach { views.setViewVisibility(it, View.GONE) }
                views.setViewVisibility(emptyId, View.VISIBLE)
                views.setTextViewText(emptyId, emptyMessage)
                return
            }

            views.setViewVisibility(emptyId, View.GONE)
            val center = if (activeLyricIndex >= 0) {
                activeLyricIndex.coerceIn(0, lyricLines.lastIndex)
            } else {
                (lyricLines.size / 2).coerceAtMost(2)
            }
            val offsets = intArrayOf(-2, -1, 0, 1, 2)
            for (i in slotIds.indices) {
                val line = lyricLines.getOrNull(center + offsets[i])?.trim().orEmpty()
                if (line.isNotEmpty()) {
                    views.setViewVisibility(slotIds[i], View.VISIBLE)
                    views.setTextViewText(slotIds[i], line)
                } else {
                    views.setViewVisibility(slotIds[i], View.INVISIBLE)
                    views.setTextViewText(slotIds[i], "")
                }
            }
        }
        private fun createOpenAppIntent(context: Context): PendingIntent {
            val intent = Intent(context, MainActivity::class.java)
            return PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun createActionIntent(context: Context, requestCode: Int, action: String): PendingIntent {
            val intent = Intent(context, MusicWidgetReceiver::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun readMediaVolumePercent(context: Context): Int {
            return try {
                val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 60
                val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                if (max > 0) ((current * 100f) / max).toInt().coerceIn(0, 100) else 60
            } catch (_: Exception) {
                60
            }
        }

        fun bindIdleWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val openApp = createOpenAppIntent(context)
            val playPause = createActionIntent(context, 1, MusicWidgetReceiver.ACTION_PLAY_PAUSE)
            val like = createActionIntent(context, 2, MusicWidgetReceiver.ACTION_LIKE)
            val next = createActionIntent(context, 3, MusicWidgetReceiver.ACTION_NEXT)
            val prev = createActionIntent(context, 4, MusicWidgetReceiver.ACTION_PREVIOUS)
            val volDown = createActionIntent(context, 5, MusicWidgetReceiver.ACTION_VOL_DOWN)
            val volUp = createActionIntent(context, 6, MusicWidgetReceiver.ACTION_VOL_UP)
            val output = createActionIntent(context, 7, MusicWidgetReceiver.ACTION_OUTPUT_PANEL)
            val shuffle = createActionIntent(context, 9, MusicWidgetReceiver.ACTION_SHUFFLE)
            val repeat = createActionIntent(context, 10, MusicWidgetReceiver.ACTION_REPEAT)
            val volumeProgress = readMediaVolumePercent(context)

            val wideIds = appWidgetManager.getAppWidgetIds(ComponentName(context, MusicWidgetReceiver::class.java))
            if (wideIds.isNotEmpty()) {
                val views = RemoteViews(context.packageName, R.layout.widget_aura_wide).apply {
                    setOnClickPendingIntent(R.id.widget_root, openApp)
                    setOnClickPendingIntent(R.id.widget_album_art, openApp)
                    setOnClickPendingIntent(R.id.widget_prev_button, prev)
                    setOnClickPendingIntent(R.id.widget_play_pause, playPause)
                    setOnClickPendingIntent(R.id.widget_next_button, next)
                    setOnClickPendingIntent(R.id.widget_like_button, like)
                }
                wideIds.forEach { appWidgetManager.updateAppWidget(it, views) }
            }

            val squareIds = appWidgetManager.getAppWidgetIds(ComponentName(context, AuraSquareWidgetReceiver::class.java))
            if (squareIds.isNotEmpty()) {
                val views = RemoteViews(context.packageName, R.layout.widget_aura_square).apply {
                    setOnClickPendingIntent(R.id.widget_square_root, openApp)
                    setOnClickPendingIntent(R.id.widget_square_album_art, openApp)
                    setOnClickPendingIntent(R.id.widget_square_prev_button, prev)
                    setOnClickPendingIntent(R.id.widget_square_play_pause, playPause)
                    setOnClickPendingIntent(R.id.widget_square_next_button, next)
                    setOnClickPendingIntent(R.id.widget_square_like_button, like)
                }
                squareIds.forEach { appWidgetManager.updateAppWidget(it, views) }
            }

            val splitIds = appWidgetManager.getAppWidgetIds(ComponentName(context, AuraSplitWidgetReceiver::class.java))
            if (splitIds.isNotEmpty()) {
                val views = RemoteViews(context.packageName, R.layout.widget_aura_split).apply {
                    setOnClickPendingIntent(R.id.widget_split_root, openApp)
                    setOnClickPendingIntent(R.id.widget_split_album_art, openApp)
                    setOnClickPendingIntent(R.id.widget_split_prev_button, prev)
                    setOnClickPendingIntent(R.id.widget_split_play_pause, playPause)
                    setOnClickPendingIntent(R.id.widget_split_next_button, next)
                }
                splitIds.forEach { appWidgetManager.updateAppWidget(it, views) }
            }

            val queueIds = appWidgetManager.getAppWidgetIds(ComponentName(context, AuraQueueWidgetReceiver::class.java))
            if (queueIds.isNotEmpty()) {
                val views = RemoteViews(context.packageName, R.layout.widget_aura_queue).apply {
                    setOnClickPendingIntent(R.id.widget_queue_root, openApp)
                    setOnClickPendingIntent(R.id.widget_queue_open_button, openApp)
                    setOnClickPendingIntent(R.id.widget_queue_like_button, like)
                    setOnClickPendingIntent(R.id.widget_queue_prev_button, prev)
                    setOnClickPendingIntent(R.id.widget_queue_play_pause, playPause)
                    setOnClickPendingIntent(R.id.widget_queue_next_button, next)
                }
                queueIds.forEach { appWidgetManager.updateAppWidget(it, views) }
            }

            val controlIds = appWidgetManager.getAppWidgetIds(ComponentName(context, AuraControlWidgetReceiver::class.java))
            if (controlIds.isNotEmpty()) {
                val views = RemoteViews(context.packageName, R.layout.widget_aura_control).apply {
                    setProgressBar(R.id.widget_control_volume_bar, 100, volumeProgress, false)
                    setOnClickPendingIntent(R.id.widget_control_root, openApp)
                    setOnClickPendingIntent(R.id.widget_control_prev_button, prev)
                    setOnClickPendingIntent(R.id.widget_control_play_pause, playPause)
                    setOnClickPendingIntent(R.id.widget_control_next_button, next)
                    setOnClickPendingIntent(R.id.widget_control_vol_down, volDown)
                    setOnClickPendingIntent(R.id.widget_control_vol_up, volUp)
                    setOnClickPendingIntent(R.id.widget_control_shuffle_button, shuffle)
                    setOnClickPendingIntent(R.id.widget_control_repeat_button, repeat)
                }
                controlIds.forEach { appWidgetManager.updateAppWidget(it, views) }
            }

            val toggleLargeLyrics = createActionIntent(context, 8, MusicWidgetReceiver.ACTION_TOGGLE_LARGE_LYRICS)
            val largeIds = appWidgetManager.getAppWidgetIds(ComponentName(context, AuraLargeWidgetReceiver::class.java))
            if (largeIds.isNotEmpty()) {
                val largeLyricsMode = isLargeLyricsModeActive(context)
                largeIds.forEach { widgetId ->
                    val views = RemoteViews(context.packageName, R.layout.widget_aura_large).apply {
                        setProgressBar(R.id.widget_large_volume_bar, 100, volumeProgress, false)
                        if (largeLyricsMode) {
                            setViewVisibility(R.id.widget_large_album_art, View.GONE)
                            setViewVisibility(R.id.widget_large_info_row, View.GONE)
                            setViewVisibility(R.id.widget_large_lyrics_container, View.VISIBLE)
                            bindCenteredLyrics(
                                this,
                                emptyList(),
                                -1,
                                R.id.widget_large_lyric_prev2,
                                R.id.widget_large_lyric_prev1,
                                R.id.widget_large_lyric_active,
                                R.id.widget_large_lyric_next1,
                                R.id.widget_large_lyric_next2,
                                R.id.widget_large_lyrics_empty,
                                context.getString(R.string.tap_to_play),
                            )
                        } else {
                            setViewVisibility(R.id.widget_large_album_art, View.VISIBLE)
                            setViewVisibility(R.id.widget_large_info_row, View.VISIBLE)
                            setViewVisibility(R.id.widget_large_lyrics_container, View.GONE)
                        }
                        setOnClickPendingIntent(R.id.widget_large_root, openApp)
                        setOnClickPendingIntent(R.id.widget_large_lyrics_button, toggleLargeLyrics)
                        setOnClickPendingIntent(R.id.widget_large_lyrics_close_button, toggleLargeLyrics)
                        setOnClickPendingIntent(R.id.widget_large_like_button, like)
                        setOnClickPendingIntent(R.id.widget_large_prev_button, prev)
                        setOnClickPendingIntent(R.id.widget_large_play_pause, playPause)
                        setOnClickPendingIntent(R.id.widget_large_next_button, next)
                        setOnClickPendingIntent(R.id.widget_large_vol_down, volDown)
                        setOnClickPendingIntent(R.id.widget_large_vol_up, volUp)
                        setOnClickPendingIntent(R.id.widget_large_airplay_button, output)
                    }
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            }

            val glassIds = appWidgetManager.getAppWidgetIds(ComponentName(context, AuraGlassWidgetReceiver::class.java))
            if (glassIds.isNotEmpty()) {
                val views = RemoteViews(context.packageName, R.layout.widget_aura_glass).apply {
                    setProgressBar(R.id.widget_glass_volume_bar, 100, volumeProgress, false)
                    setOnClickPendingIntent(R.id.widget_glass_root, openApp)
                    setOnClickPendingIntent(R.id.widget_glass_top_icon, openApp)
                    setOnClickPendingIntent(R.id.widget_glass_like_button, like)
                    setOnClickPendingIntent(R.id.widget_glass_prev_button, prev)
                    setOnClickPendingIntent(R.id.widget_glass_play_pause, playPause)
                    setOnClickPendingIntent(R.id.widget_glass_next_button, next)
                    setOnClickPendingIntent(R.id.widget_glass_airplay_button, output)
                    setOnClickPendingIntent(R.id.widget_glass_vol_down, volDown)
                    setOnClickPendingIntent(R.id.widget_glass_vol_up, volUp)
                }
                glassIds.forEach { appWidgetManager.updateAppWidget(it, views) }
            }

            val lyricsIds = appWidgetManager.getAppWidgetIds(ComponentName(context, AuraLyricsWidgetReceiver::class.java))
            if (lyricsIds.isNotEmpty()) {
                lyricsIds.forEach { widgetId ->
                    val views = RemoteViews(context.packageName, R.layout.widget_aura_lyrics).apply {
                        bindCenteredLyrics(
                            this,
                            emptyList(),
                            -1,
                            R.id.widget_lyrics_prev2,
                            R.id.widget_lyrics_prev1,
                            R.id.widget_lyrics_active,
                            R.id.widget_lyrics_next1,
                            R.id.widget_lyrics_next2,
                            R.id.widget_lyrics_empty,
                            context.getString(R.string.tap_to_play),
                        )
                        setOnClickPendingIntent(R.id.widget_lyrics_root, openApp)
                        setOnClickPendingIntent(R.id.widget_lyrics_album_art, openApp)
                        setOnClickPendingIntent(R.id.widget_lyrics_top_icon, openApp)
                        setOnClickPendingIntent(R.id.widget_lyrics_prev_button, prev)
                        setOnClickPendingIntent(R.id.widget_lyrics_play_pause, playPause)
                        setOnClickPendingIntent(R.id.widget_lyrics_next_button, next)
                        setOnClickPendingIntent(R.id.widget_lyrics_shuffle_button, shuffle)
                        setOnClickPendingIntent(R.id.widget_lyrics_repeat_button, repeat)
                    }
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            }

            val islandIds = appWidgetManager.getAppWidgetIds(ComponentName(context, AuraIslandWidgetReceiver::class.java))
            if (islandIds.isNotEmpty()) {
                val views = RemoteViews(context.packageName, R.layout.widget_aura_island).apply {
                    setOnClickPendingIntent(R.id.widget_island_root, openApp)
                    setOnClickPendingIntent(R.id.widget_island_album_art, openApp)
                    setOnClickPendingIntent(R.id.widget_island_waveform, openApp)
                    setOnClickPendingIntent(R.id.widget_island_prev_button, prev)
                    setOnClickPendingIntent(R.id.widget_island_play_pause, playPause)
                    setOnClickPendingIntent(R.id.widget_island_next_button, next)
                    setOnClickPendingIntent(R.id.widget_island_shuffle_button, shuffle)
                    setOnClickPendingIntent(R.id.widget_island_repeat_button, repeat)
                }
                islandIds.forEach { appWidgetManager.updateAppWidget(it, views) }
            }
        }
    }
}
