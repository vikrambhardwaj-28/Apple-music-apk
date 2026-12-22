package com.sakayori.music.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.sakayori.innertube.models.SongItem
import com.sakayori.innertube.models.WatchEndpoint
import com.sakayori.music.LocalPlayerAwareWindowInsets
import com.sakayori.music.LocalPlayerConnection
import com.sakayori.music.R
import com.sakayori.music.models.toMediaMetadata
import com.sakayori.music.playback.queues.YouTubeQueue
import com.sakayori.music.ui.utils.resize
import com.sakayori.music.viewmodels.HomeViewModel

private data class AppleRadioStation(
    val stationTitle: String,
    val stationSubtitle: String,
    val liveSlot: String,
    val showTitle: String,
    val hostOrArtist: String,
    val fallbackImage: String,
)

@Composable
fun AppleRadioScreen(
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val playerConnection = LocalPlayerConnection.current
    val quickPicks by viewModel.quickPicks.collectAsStateWithLifecycle()
    val homePage by viewModel.homePage.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.loadHomeData()
    }

    val homeSongs = remember(homePage) {
        homePage?.sections?.flatMap { it.items }?.filterIsInstance<SongItem>().orEmpty()
    }

    val stations = remember(quickPicks, homeSongs) {
        val qp = quickPicks.orEmpty()
        listOf(
            AppleRadioStation(
                stationTitle = "Music One",
                stationSubtitle = "The new music matter",
                liveSlot = "LIVE • 9:30 - 11:30 PM",
                showTitle = qp.getOrNull(0)?.title ?: homeSongs.getOrNull(0)?.title ?: "Today's Hits Radio",
                hostOrArtist = qp.getOrNull(0)?.artists?.joinToString(", ") { it.name }
                    ?: homeSongs.getOrNull(0)?.artists?.joinToString(", ") { it.name }
                    ?: "AURA Music 1",
                fallbackImage = qp.getOrNull(0)?.song?.thumbnailUrl
                    ?: homeSongs.getOrNull(0)?.thumbnail
                    ?: "",
            ),
            AppleRadioStation(
                stationTitle = "Music Hits",
                stationSubtitle = "Songs you know and love",
                liveSlot = "LIVE • 12:00 - 1:30 PM",
                showTitle = qp.getOrNull(1)?.title ?: homeSongs.getOrNull(1)?.title ?: "Pop & Chart Hits",
                hostOrArtist = qp.getOrNull(1)?.artists?.joinToString(", ") { it.name }
                    ?: homeSongs.getOrNull(1)?.artists?.joinToString(", ") { it.name }
                    ?: "AURA Music Hits",
                fallbackImage = qp.getOrNull(1)?.song?.thumbnailUrl
                    ?: homeSongs.getOrNull(1)?.thumbnail
                    ?: "",
            ),
            AppleRadioStation(
                stationTitle = "Music Country",
                stationSubtitle = "Where it sounds like home",
                liveSlot = "LIVE • 9:30 - 11:30 PM",
                showTitle = qp.getOrNull(2)?.title ?: homeSongs.getOrNull(2)?.title ?: "Chill & Indie Radio",
                hostOrArtist = qp.getOrNull(2)?.artists?.joinToString(", ") { it.name }
                    ?: homeSongs.getOrNull(2)?.artists?.joinToString(", ") { it.name }
                    ?: "AURA Music Radio",
                fallbackImage = qp.getOrNull(2)?.song?.thumbnailUrl
                    ?: homeSongs.getOrNull(2)?.thumbnail
                    ?: "",
            ),
        )
    }

    fun playStation(index: Int) {
        val qpSong = quickPicks?.getOrNull(index)
        if (qpSong != null) {
            playerConnection?.playQueue(YouTubeQueue.radio(qpSong.toMediaMetadata()))
            return
        }
        val ytSong = homeSongs.getOrNull(index)
        if (ytSong != null) {
            playerConnection?.playQueue(
                YouTubeQueue(
                    ytSong.endpoint ?: WatchEndpoint(videoId = ytSong.id),
                    ytSong.toMediaMetadata(),
                ),
            )
        }
    }

    LazyColumn(
        contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF202023)),
    ) {
        item { Spacer(modifier = Modifier.height(10.dp)) }

        items(stations.indices.toList(), key = { "radio_station_$it" }) { idx ->
            val station = stations[idx]
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
                    .clickable { playStation(idx) },
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(R.drawable.apple_music_logo),
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = station.stationTitle,
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = station.stationSubtitle,
                            color = Color(0xFF9E9E9E),
                            fontSize = 15.sp,
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0x546E6E6E)),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.radio),
                            contentDescription = null,
                            tint = Color(0xFFFC3C44),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                ) {
                    AsyncImage(
                        model = station.fallbackImage.resize(1080, 810),
                        contentDescription = station.showTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .clip(RoundedCornerShape(topStart = 15.dp, topEnd = 15.dp))
                            .background(Color(0xFF333336)),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp)
                            .clip(RoundedCornerShape(bottomStart = 15.dp, bottomEnd = 15.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF535353),
                                        Color(0xFF414141),
                                    ),
                                ),
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = station.liveSlot,
                                    color = Color(0xFFB5B5B5),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = station.showTitle,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = station.hostOrArtist,
                                    color = Color(0xFFB5B5B5),
                                    fontSize = 17.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Icon(
                                painter = painterResource(R.drawable.apple_play_fill),
                                contentDescription = "Play Radio",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }
                }
            }
        }

        // "Recently Played"
        if (!quickPicks.isNullOrEmpty() || homeSongs.isNotEmpty()) {
            item(key = "radio_recently_played_title") {
                AppleSectionHeader(title = "Recently Played")
            }
            item(key = "radio_recently_played_list") {
                val recentSongs = quickPicks?.take(10).orEmpty()
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (recentSongs.isNotEmpty()) {
                        items(recentSongs, key = { "radio_recent_${it.id}" }) { song ->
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
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = song.title,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = song.artists.joinToString(", ") { it.name },
                                    color = Color(0xFF9E9E9E),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    } else {
                        items(homeSongs.take(10), key = { "radio_recent_yt_${it.id}" }) { song ->
                            Column(
                                modifier = Modifier
                                    .width(170.dp)
                                    .clickable {
                                        playerConnection?.playQueue(
                                            YouTubeQueue(
                                                song.endpoint ?: WatchEndpoint(videoId = song.id),
                                                song.toMediaMetadata(),
                                            ),
                                        )
                                    },
                            ) {
                                AsyncImage(
                                    model = song.thumbnail.resize(1080, 1080),
                                    contentDescription = song.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(170.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = song.title,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = song.artists.joinToString(", ") { it.name },
                                    color = Color(0xFF9E9E9E),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
