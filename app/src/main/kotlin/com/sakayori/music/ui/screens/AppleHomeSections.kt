/**
 * Sakayori Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sakayori.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.sakayori.innertube.models.AlbumItem
import com.sakayori.innertube.models.ArtistItem
import com.sakayori.innertube.models.EpisodeItem
import com.sakayori.innertube.models.PlaylistItem
import com.sakayori.innertube.models.PodcastItem
import com.sakayori.innertube.models.SongItem
import com.sakayori.innertube.models.WatchEndpoint
import com.sakayori.innertube.models.YTItem
import com.sakayori.innertube.pages.HomePage
import com.sakayori.music.R
import com.sakayori.music.db.entities.Artist
import com.sakayori.music.db.entities.LocalItem
import com.sakayori.music.db.entities.Song
import com.sakayori.music.extensions.toMediaItem
import com.sakayori.music.models.toMediaMetadata
import com.sakayori.music.playback.PlayerConnection
import com.sakayori.music.playback.queues.ListQueue
import com.sakayori.music.playback.queues.YouTubeQueue
import com.sakayori.music.ui.utils.resize
import com.sakayori.music.utils.NetworkSurface
import com.sakayori.music.utils.rememberSurfaceImageRequest
import com.sakayori.music.viewmodels.DailyDiscoverItem
import com.sakayori.music.models.SimilarRecommendation

data class AppleCardData(
    val id: String,
    val topMsg: String,
    val title: String,
    val subtitle: String,
    val imageUrl: String?,
    val onClick: () -> Unit,
)

private val TOP_PICK_LABELS =
    listOf(
        "Made for you",
        "Pop Hits",
        "Chart Toppers",
        "Hot Tracks",
        "Feel Good Hits",
        "New Release",
        "Summer Vibes",
    )

fun LazyListScope.appleMusicHomeSections(
    quickPicks: List<Song>?,
    dailyDiscover: List<DailyDiscoverItem>?,
    homeSections: List<HomePage.Section>?,
    playerConnection: PlayerConnection,
    autoRadioQueue: Boolean,
    isListenTogetherGuest: Boolean,
    onNavigate: (String) -> Unit,
    keepListening: List<LocalItem>? = null,
    similarRecommendations: List<SimilarRecommendation>? = null,
) {
    val allSongs =
        buildList {
            dailyDiscover?.forEach { item ->
                val song = item.recommendation as? SongItem
                if (song != null) {
                    add(
                        AppleCardData(
                            id = "dd_${song.id}",
                            topMsg = TOP_PICK_LABELS[kotlin.math.abs(song.id.hashCode()) % TOP_PICK_LABELS.size],
                            title = song.title,
                            subtitle = song.artists.joinToString(", ") { it.name },
                            imageUrl = song.thumbnail.resize(1080, 1080),
                            onClick = {
                                if (!isListenTogetherGuest) {
                                    playerConnection.playQueue(
                                        if (autoRadioQueue) {
                                            YouTubeQueue(
                                                song.endpoint ?: WatchEndpoint(videoId = song.id),
                                                song.toMediaMetadata(),
                                            )
                                        } else {
                                            ListQueue(
                                                title = song.title,
                                                items = listOf(song.toMediaItem()),
                                            )
                                        },
                                    )
                                }
                            },
                        ),
                    )
                }
            }
            quickPicks?.forEach { song ->
                add(
                    AppleCardData(
                        id = "qp_${song.id}",
                        topMsg = TOP_PICK_LABELS[kotlin.math.abs(song.id.hashCode()) % TOP_PICK_LABELS.size],
                        title = song.song.title,
                        subtitle = song.artists.joinToString(", ") { it.name },
                        imageUrl = song.song.thumbnailUrl?.resize(1080, 1080),
                        onClick = {
                            if (!isListenTogetherGuest) {
                                playerConnection.playQueue(
                                    if (autoRadioQueue) {
                                        YouTubeQueue.radio(song.toMediaMetadata())
                                    } else {
                                        ListQueue(
                                            title = song.song.title,
                                            items = listOf(song.toMediaItem()),
                                        )
                                    },
                                )
                            }
                        },
                    ),
                )
            }
        }.distinctBy { it.title }

    val ytItemsPool =
        homeSections
            ?.filterNot { isPersonalLibraryHomeSection(it.title) }
            ?.flatMap { it.items }
            ?.filterNot { it is PlaylistItem }
            ?.distinctBy { it.id }
            .orEmpty()

    val ytCards =
        ytItemsPool.map { item ->
            AppleCardData(
                id = "yt_${item.id}",
                topMsg = "",
                title = item.title,
                subtitle =
                    when (item) {
                        is SongItem -> item.artists.joinToString(", ") { it.name }
                        is AlbumItem -> item.artists?.joinToString(", ") { it.name }.orEmpty()
                        is PlaylistItem -> item.author?.name.orEmpty()
                        is ArtistItem -> "Artist"
                        is PodcastItem -> item.author?.name.orEmpty()
                        is EpisodeItem -> item.author?.name.orEmpty()
                    },
                imageUrl = item.thumbnail?.resize(1080, 1080),
                onClick = {
                    when (item) {
                        is SongItem -> {
                            if (!isListenTogetherGuest) {
                                playerConnection.playQueue(
                                    if (autoRadioQueue) {
                                        YouTubeQueue(
                                            item.endpoint ?: WatchEndpoint(videoId = item.id),
                                            item.toMediaMetadata(),
                                        )
                                    } else {
                                        ListQueue(title = item.title, items = listOf(item.toMediaItem()))
                                    },
                                )
                            }
                        }
                        is AlbumItem -> onNavigate("album/${item.id}")
                        is ArtistItem -> onNavigate("artist/${item.id}")
                        is PlaylistItem -> onNavigate("online_playlist/${item.id}")
                        is PodcastItem -> onNavigate("online_podcast/${item.id}")
                        is EpisodeItem -> {
                            if (!isListenTogetherGuest) {
                                playerConnection.playQueue(
                                    ListQueue(title = item.title, items = listOf(item.toMediaMetadata().toMediaItem())),
                                )
                            }
                        }
                    }
                },
            )
        }

    val usedTitles = mutableSetOf<String>()
    val usedImages = mutableSetOf<String>()
    fun takeUnique(pool: List<AppleCardData>, maxCount: Int): List<AppleCardData> {
        val result = mutableListOf<AppleCardData>()
        for (card in pool) {
            if (result.size >= maxCount) break
            val titleKey = card.title.trim().lowercase()
            val imageKey = card.imageUrl?.substringBefore("?")?.trim().orEmpty()
            if (titleKey.isNotEmpty() && titleKey in usedTitles) continue
            if (imageKey.isNotEmpty() && imageKey in usedImages) continue
            if (titleKey.isNotEmpty()) usedTitles.add(titleKey)
            if (imageKey.isNotEmpty()) usedImages.add(imageKey)
            result.add(card)
        }
        return result
    }

    // 1. Top Picks For You — Many related Artists only (no albums, songs, or playlists)
    // Deduplicate strictly by artist id / normalized name so collab artists sharing a cover aren't dropped
    val topPickArtistCards =
        buildList<AppleCardData> {
            val seenIds = mutableSetOf<String>()
            val seenNames = mutableSetOf<String>()
            fun isSquareThumbnail(url: String?): Boolean {
                val lower = url?.trim()?.lowercase().orEmpty()
                if (lower.isEmpty()) return false
                // Reject rectangular YouTube video thumbnails (16:9 / 4:3) so nothing gets cropped in half
                val isVideoThumb = listOf(
                    "ytimg",
                    "/vi/",
                    "/vi_webp/",
                    "hqdefault",
                    "mqdefault",
                    "sddefault",
                    "maxresdefault",
                ).any { lower.contains(it) }
                return !isVideoThumb
            }

            fun addArtist(id: String?, name: String?, imageUrl: String?) {
                val cleanId = id?.trim().orEmpty()
                val cleanName = name?.trim().orEmpty()
                // Only valid YouTube Music artist channel IDs (UC...) open cleanly on YouTube.artist()
                if (!cleanId.startsWith("UC") || cleanName.isEmpty()) return
                if (!isSquareThumbnail(imageUrl)) return
                val nameKey = cleanName.lowercase()
                if (!seenIds.add(cleanId) || !seenNames.add(nameKey)) return
                add(
                    AppleCardData(
                        id = "top_artist_$cleanId",
                        topMsg = "Artist",
                        title = cleanName,
                        subtitle = "Artist",
                        imageUrl = imageUrl?.resize(1080, 1080),
                        onClick = { onNavigate("artist/$cleanId") },
                    ),
                )
            }

            // Priority 1: Artists related to what the user listens to (similarRecommendations)
            similarRecommendations?.forEach { rec ->
                rec.items.forEach { yt ->
                    when (yt) {
                        is ArtistItem -> addArtist(yt.id, yt.title, yt.thumbnail)
                        is SongItem -> yt.artists.forEach { a -> addArtist(a.id, a.name, yt.thumbnail) }
                        is AlbumItem -> yt.artists?.forEach { a -> addArtist(a.id, a.name, yt.thumbnail) }
                        else -> Unit
                    }
                }
            }

            // Priority 2: User's most-played artists from keepListening
            keepListening?.filterIsInstance<Artist>()?.forEach { artist ->
                addArtist(artist.id, artist.artist.name, artist.artist.thumbnailUrl)
            }

            // Priority 3: ArtistItems directly from YouTube Music discovery sections
            ytItemsPool.filterIsInstance<ArtistItem>().forEach { artist ->
                addArtist(artist.id, artist.title, artist.thumbnail)
            }

            // Priority 4: All artists (including featured/collab) from dailyDiscover
            dailyDiscover?.forEach { item ->
                val song = item.recommendation as? SongItem ?: return@forEach
                song.artists.forEach { a -> addArtist(a.id, a.name, song.thumbnail) }
            }

            // Priority 5: All artists (including featured/collab) from non-video quickPicks
            quickPicks?.filterNot { it.song.isVideo }?.forEach { song ->
                song.artists.forEach { a -> addArtist(a.id, a.name, song.song.thumbnailUrl) }
            }

            // Priority 6: All artists from songs/albums in YouTube Music discovery sections
            ytItemsPool.forEach { yt ->
                when (yt) {
                    is SongItem -> yt.artists.forEach { a -> addArtist(a.id, a.name, yt.thumbnail) }
                    is AlbumItem -> yt.artists?.forEach { a -> addArtist(a.id, a.name, yt.thumbnail) }
                    else -> Unit
                }
            }
        }
    val topPicksCards = topPickArtistCards.take(15)
    if (topPicksCards.isNotEmpty()) {
        item(key = "apple_top_picks_title") {
            Text(
                text = "Top Picks",
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 14.dp, top = 16.dp, bottom = 10.dp),
            )
        }
        item(key = "apple_top_picks_row") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(topPicksCards, key = { it.id }) { card ->
                    Column(
                        modifier =
                            Modifier
                                .width(250.dp)
                                .clickable(onClick = card.onClick),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(250.dp)
                                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                                    .background(Color(0xFF2B2B2E)),
                        ) {
                            AsyncImage(
                                model = rememberSurfaceImageRequest(data = card.imageUrl, surface = NetworkSurface.HOME, sizePx = 720),
                                contentDescription = card.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Box(
                            modifier =
                                Modifier
                                    .width(250.dp)
                                    .height(70.dp)
                                    .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                                    .background(
                                        brush =
                                            Brush.linearGradient(
                                                colors = listOf(Color(0xFF242424), Color(0xFF535353)),
                                                start = Offset(0f, Float.POSITIVE_INFINITY),
                                                end = Offset(Float.POSITIVE_INFINITY, 0f),
                                            ),
                                    ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 14.dp),
                            ) {
                                Text(
                                    text = card.title,
                                    color = Color(0xFFF5F5F7),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.25).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                                if (card.subtitle.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = card.subtitle,
                                        color = Color(0xFF9E9EA7),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 2. Now in Spatial Audio >
    // Prefer distinct albums from YouTube Music discovery sections first, never repeating Top Picks
    val ytAlbumIds =
        ytItemsPool
            .filter { it is AlbumItem }
            .map { "yt_${it.id}" }
            .toSet()
    val spatialPool = ytCards.filter { it.id in ytAlbumIds } +
        ytCards.filter { it.id !in ytAlbumIds } +
        allSongs
    val spatialCards = takeUnique(spatialPool, 10)
    if (spatialCards.isNotEmpty()) {
        item(key = "apple_spatial_audio_band") {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp)
                        .background(Color.Transparent)
                        .padding(vertical = 14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .padding(horizontal = 14.dp)
                            .clickable { onNavigate("mood_and_genres") },
                ) {
                    Text(
                        text = "Spatial Audio",
                        color = Color.White,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Icon(
                        painter = painterResource(R.drawable.arrow_forward),
                        contentDescription = null,
                        tint = Color(0xFFBABABA),
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(spatialCards, key = { "spatial_${it.id}" }) { card ->
                        AppleSquareCard(card = card, cornerRadius = 12)
                    }
                }
            }
        }
    }

    // 3. Discover AURA (strictly distinct items not shown in Top Picks or Spatial Audio)
    val discoverMoreCards = takeUnique(ytCards.reversed() + allSongs.reversed(), 10)
    if (discoverMoreCards.isNotEmpty()) {
        item(key = "apple_discover_more_title") {
            Text(
                text = "Discover AURA",
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 14.dp, top = 24.dp, bottom = 10.dp),
            )
        }
        item(key = "apple_discover_more_row") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(discoverMoreCards, key = { "discover_${it.id}" }) { card ->
                    AppleSquareCard(card = card, cornerRadius = 10)
                }
            }
        }
    }

    // 4. Favourite Artists > (150dp circular portraits)
    val artistItems =
        buildList<Triple<String, String?, () -> Unit>> {
            ytItemsPool.filterIsInstance<ArtistItem>().forEach { artist ->
                add(
                    Triple(
                        artist.title,
                        artist.thumbnail?.resize(720, 720),
                    ) { onNavigate("artist/${artist.id}") },
                )
            }
            quickPicks?.forEach { song ->
                song.artists.firstOrNull()?.let { artist ->
                    add(
                        Triple(
                            artist.name,
                            song.song.thumbnailUrl?.resize(720, 720),
                        ) { onNavigate("artist/${artist.id}") },
                    )
                }
            }
        }.distinctBy { it.first }.take(10)

    if (artistItems.isNotEmpty()) {
        item(key = "apple_favourite_artists_title") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 14.dp, top = 22.dp, bottom = 10.dp),
            ) {
                Text(
                    text = "Artists",
                    color = Color.White,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                )
                Icon(
                    painter = painterResource(R.drawable.arrow_forward),
                    contentDescription = null,
                    tint = Color(0xFFBABABA),
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        item(key = "apple_favourite_artists_row") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                itemsIndexed(artistItems, key = { idx, item -> "fav_artist_${idx}_${item.first}" }) { _, (name, thumb, onClick) ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier =
                            Modifier
                                .width(150.dp)
                                .clickable(onClick = onClick),
                    ) {
                        AsyncImage(
                            model = rememberSurfaceImageRequest(data = thumb, surface = NetworkSurface.HOME, sizePx = 720),
                            contentDescription = name,
                            contentScale = ContentScale.Crop,
                            modifier =
                                Modifier
                                    .size(150.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF2B2B2E)),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = name,
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun AppleSquareCard(
    card: AppleCardData,
    cornerRadius: Int,
) {
    Column(
        modifier =
            Modifier
                .width(170.dp)
                .clickable(onClick = card.onClick),
    ) {
        AsyncImage(
            model = rememberSurfaceImageRequest(data = card.imageUrl, surface = NetworkSurface.HOME, sizePx = 720),
            contentDescription = card.title,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .size(170.dp)
                    .clip(RoundedCornerShape(cornerRadius.dp))
                    .background(Color(0xFF2B2B2E)),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = card.title,
            color = Color(0xFFF5F5F7),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (card.subtitle.isNotBlank()) {
            Text(
                text = card.subtitle,
                color = Color(0xFF9E9EA7),
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
