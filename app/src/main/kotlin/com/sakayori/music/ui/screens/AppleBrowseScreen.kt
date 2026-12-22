package com.sakayori.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.sakayori.innertube.models.AlbumItem
import com.sakayori.innertube.models.ArtistItem
import com.sakayori.innertube.models.PlaylistItem
import com.sakayori.innertube.models.SongItem
import com.sakayori.innertube.models.WatchEndpoint
import com.sakayori.innertube.models.YTItem
import com.sakayori.music.LocalNavController
import com.sakayori.music.LocalPlayerAwareWindowInsets
import com.sakayori.music.LocalPlayerConnection
import com.sakayori.music.R
import com.sakayori.music.models.toMediaMetadata
import com.sakayori.music.playback.queues.YouTubeQueue
import com.sakayori.music.ui.utils.resize
import com.sakayori.music.viewmodels.HomeViewModel

@Composable
fun AppleBrowseScreen(
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val navController = LocalNavController.current
    val playerConnection = LocalPlayerConnection.current
    val homePage by viewModel.homePage.collectAsStateWithLifecycle()
    val explorePage by viewModel.explorePage.collectAsStateWithLifecycle()
    val quickPicks by viewModel.quickPicks.collectAsStateWithLifecycle()
    val communityPlaylists by viewModel.communityPlaylists.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.loadHomeData()
    }

    val allSectionItems = remember(homePage, explorePage) {
        val list = mutableListOf<YTItem>()
        homePage?.sections?.forEach { list.addAll(it.items) }
        explorePage?.newReleaseAlbums?.let { list.addAll(it) }
        list.distinctBy { it.id }
    }

    val featuredBanners = remember(allSectionItems, communityPlaylists) {
        val playlists = communityPlaylists?.map { it.playlist }.orEmpty()
        val combined = (playlists + allSectionItems.filterIsInstance<AlbumItem>() + allSectionItems.filterIsInstance<PlaylistItem>())
            .distinctBy { it.id }
            .take(6)
        combined
    }

    val recommendItems = remember(allSectionItems) { allSectionItems.take(12) }
    val spatialAudioItems = remember(allSectionItems) { allSectionItems.drop(6).take(12).ifEmpty { allSectionItems.take(12) } }
    val top100Items = remember(allSectionItems, quickPicks) {
        allSectionItems.filterIsInstance<SongItem>().take(12)
    }

    fun openYtItem(item: YTItem) {
        when (item) {
            is SongItem -> {
                playerConnection?.playQueue(
                    YouTubeQueue(
                        item.endpoint ?: WatchEndpoint(videoId = item.id),
                        item.toMediaMetadata(),
                    ),
                )
            }
            is AlbumItem -> navController.navigate("album/${item.id}")
            is ArtistItem -> navController.navigate("artist/${item.id}")
            is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
            else -> {}
        }
    }

    LazyColumn(
        contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF202023)),
    ) {
        // Featured Horizontal Banners (exact browse_page.dart)
        if (featuredBanners.isNotEmpty()) {
            item(key = "browse_banners") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(featuredBanners, key = { "banner_${it.id}" }) { item ->
                        val tag = when (item) {
                            is AlbumItem -> "NEW"
                            is PlaylistItem -> "PLAYLIST"
                            else -> "UPDATED"
                        }
                        val subtitle = when (item) {
                            is AlbumItem -> item.artists?.joinToString(", ") { it.name } ?: "AURA"
                            is PlaylistItem -> item.author?.name ?: "AURA"
                            else -> "AURA"
                        }
                        Column(
                            modifier = Modifier
                                .width(350.dp)
                                .clickable { openYtItem(item) },
                        ) {
                            Text(
                                text = tag,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.55f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.title,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                                color = Color(0xFFF5F5F7),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = subtitle,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF9E9EA7),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            AsyncImage(
                                model = item.thumbnail?.resize(1080, 720),
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(350.dp)
                                    .height(225.dp)
                                    .clip(RoundedCornerShape(13.dp)),
                            )
                        }
                    }
                }
            }
        }

        // "For You >"
        item(key = "browse_recommend_title") {
            AppleSectionHeader(
                title = "For You",
                onClick = { navController.navigate("new_release") },
            )
        }
        item(key = "browse_recommend_list") {
            AppleSquareYtRow(
                items = recommendItems,
                onItemClick = ::openYtItem,
            )
        }

        // "Spatial Audio >"
        item(key = "browse_spatial_title") {
            AppleSectionHeader(
                title = "Spatial Audio",
                onClick = { navController.navigate("charts_screen") },
            )
        }
        item(key = "browse_spatial_list") {
            AppleSquareYtRow(
                items = spatialAudioItems,
                onItemClick = ::openYtItem,
            )
        }

        // "Moods >"
        item(key = "browse_moods_title") {
            AppleSectionHeader(
                title = "Moods",
                onClick = { navController.navigate("mood_and_genres") },
            )
        }
        item(key = "browse_moods_list") {
            val moodCards = listOf(
                Triple("AURA Mix", Color(0xFFFA233B), Color(0xFF9F1239)) to R.drawable.ic_cat_music_note,
                Triple("Chill Vibes", Color(0xFF0D9488), Color(0xFF134E4A)) to R.drawable.ic_cat_moon,
                Triple("Workout", Color(0xFF059669), Color(0xFF064E3B)) to R.drawable.ic_cat_bolt,
                Triple("Party", Color(0xFFEA580C), Color(0xFF7C2D12)) to R.drawable.ic_cat_flame,
                Triple("Focus", Color(0xFF2563EB), Color(0xFF1E3A8A)) to R.drawable.ic_cat_headphones,
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(moodCards) { (info, iconRes) ->
                    val (label, startColor, endColor) = info
                    Box(
                        modifier = Modifier
                            .width(180.dp)
                            .height(104.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.verticalGradient(colors = listOf(startColor, endColor)),
                            )
                            .clickable { navController.navigate("mood_and_genres") },
                    ) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.28f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 10.dp, end = 10.dp)
                                .size(38.dp),
                        )
                        Text(
                            text = label,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp),
                        )
                    }
                }
            }
        }

        // "Top 100 >"
        item(key = "browse_top100_title") {
            AppleSectionHeader(
                title = "Top 100",
                onClick = { navController.navigate("charts_screen") },
            )
        }
        item(key = "browse_top100_list") {
            if (top100Items.isNotEmpty()) {
                AppleSquareYtRow(
                    items = top100Items,
                    onItemClick = ::openYtItem,
                )
            } else if (!quickPicks.isNullOrEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(quickPicks!!.take(12), key = { "top100_local_${it.id}" }) { song ->
                        Column(
                            modifier = Modifier
                                .width(170.dp)
                                .clickable {
                                    playerConnection?.playQueue(YouTubeQueue.radio(song.toMediaMetadata()))
                                },
                        ) {
                            AsyncImage(
                                model = song.song.thumbnailUrl?.resize(1080, 1080),
                                contentDescription = song.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(170.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = song.title,
                                color = Color(0xFFF5F5F7),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.2).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = song.artists.joinToString(", ") { it.name },
                                color = Color(0xFF9E9EA7),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
internal fun AppleSectionHeader(
    title: String,
    onClick: (() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = 15.dp, top = 20.dp, bottom = 8.dp),
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
        )
        if (onClick != null) {
            Icon(
                painter = painterResource(R.drawable.arrow_forward),
                contentDescription = null,
                tint = Color(0xFFBABABA),
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(18.dp),
            )
        }
    }
}

@Composable
internal fun AppleSquareYtRow(
    items: List<YTItem>,
    onItemClick: (YTItem) -> Unit,
    cornerRadius: Int = 10,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(items, key = { "apple_sq_${it.id}" }) { item ->
            val subtitle = when (item) {
                is SongItem -> item.artists.joinToString(", ") { it.name }
                is AlbumItem -> item.artists?.joinToString(", ") { it.name }.orEmpty()
                is PlaylistItem -> item.author?.name.orEmpty()
                is ArtistItem -> "Artist"
                else -> ""
            }
            Column(
                modifier = Modifier
                    .width(170.dp)
                    .clickable { onItemClick(item) },
            ) {
                AsyncImage(
                    model = item.thumbnail?.resize(1080, 1080),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(170.dp)
                        .clip(RoundedCornerShape(cornerRadius.dp)),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = item.title,
                    color = Color(0xFFF5F5F7),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        color = Color(0xFF9E9EA7),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
