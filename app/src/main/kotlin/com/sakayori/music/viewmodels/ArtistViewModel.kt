/**
 * Sakayori Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sakayori.music.viewmodels

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sakayori.innertube.YouTube
import com.sakayori.innertube.models.AlbumItem
import com.sakayori.innertube.models.EpisodeItem
import com.sakayori.innertube.models.PlaylistItem
import com.sakayori.innertube.models.PodcastItem
import com.sakayori.innertube.models.SongItem
import com.sakayori.innertube.models.filterExplicit
import com.sakayori.innertube.models.filterVideoSongs
import com.sakayori.innertube.models.filterYoutubeShorts
import com.sakayori.innertube.pages.ArtistPage
import com.sakayori.music.constants.HideExplicitKey
import com.sakayori.music.constants.HideVideoSongsKey
import com.sakayori.music.constants.HideYoutubeShortsKey
import com.sakayori.music.db.MusicDatabase
import com.sakayori.music.db.entities.ArtistEntity
import com.sakayori.music.db.entities.deserializeArtistPage
import com.sakayori.music.db.entities.serializeArtistPage
import com.sakayori.music.db.entities.toArtistPage
import com.sakayori.music.extensions.filterExplicit
import com.sakayori.music.extensions.filterExplicitAlbums
import com.sakayori.music.utils.SyncUtils
import com.sakayori.music.utils.ArtistNameAliases
import com.sakayori.music.utils.dataStore
import com.sakayori.music.utils.reportException
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import javax.inject.Inject
import com.sakayori.music.extensions.filterVideoSongs as filterVideoSongsLocal

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ArtistViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: MusicDatabase,
    private val syncUtils: SyncUtils,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    val artistId = savedStateHandle.get<String>("artistId")!!
    private val isPodcastChannel = savedStateHandle.get<Boolean>("isPodcastChannel") ?: false
    var artistPage by mutableStateOf<ArtistPage?>(null)

    // Track API subscription state separately
    private val _apiSubscribed = MutableStateFlow<Boolean?>(null)

    val libraryArtist = database.artist(artistId)
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    // Combine API state with local database state - local takes precedence when not logged in
    val isChannelSubscribed = kotlinx.coroutines.flow.combine(
        _apiSubscribed,
        database.artist(artistId),
    ) { apiState, localArtist ->
        val locallyBookmarked = localArtist?.artist?.bookmarkedAt != null
        locallyBookmarked || (apiState == true)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val librarySongs = context.dataStore.data
        .map { (it[HideExplicitKey] ?: false) to (it[HideVideoSongsKey] ?: false) }
        .distinctUntilChanged()
        .flatMapLatest { (hideExplicit, hideVideoSongs) ->
            database.artistSongsPreview(artistId).map { it.filterExplicit(hideExplicit).filterVideoSongsLocal(hideVideoSongs) }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val libraryAlbums = context.dataStore.data
        .map { it[HideExplicitKey] ?: false }
        .distinctUntilChanged()
        .flatMapLatest { hideExplicit ->
            database.artistAlbumsPreview(artistId).map { it.filterExplicitAlbums(hideExplicit) }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private var fetchJob: Job? = null

    init {
        // Start network fetch and cached page read in parallel for fastest possible open
        viewModelScope.launch {
            loadCachedPage()
        }
        viewModelScope.launch {
            context.dataStore.data
                .map {
                    Triple(
                        it[HideExplicitKey] ?: false,
                        it[HideVideoSongsKey] ?: false,
                        it[HideYoutubeShortsKey] ?: false
                    )
                }
                .distinctUntilChanged()
                .collect {
                    fetchArtistsFromYTM()
                }
        }
    }

    private suspend fun loadCachedPage() {
        try {
            val cachedJson = database.artist(artistId).firstOrNull()?.artist?.cachedPageJson
            if (cachedJson != null) {
                val cachedDto = withContext(Dispatchers.IO) { deserializeArtistPage(cachedJson) }
                val page = cachedDto.toArtistPage()
                val preferences = context.dataStore.data.first()
                val hideExplicit = preferences[HideExplicitKey] ?: false
                val hideVideoSongs = preferences[HideVideoSongsKey] ?: false
                val hideYoutubeShorts = preferences[HideYoutubeShortsKey] ?: false

                val filteredSections = page.sections
                    .map { section ->
                        section.copy(items = section.items.filterExplicit(hideExplicit).filterVideoSongs(hideVideoSongs).filterYoutubeShorts(hideYoutubeShorts))
                    }
                    .filter { section -> section.items.isNotEmpty() }

                artistPage = page.copy(sections = filteredSections)
                _apiSubscribed.value = page.isSubscribed
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            reportException(e)
        }
    }

    fun fetchArtistsFromYTM() {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            val preferences = context.dataStore.data.first()
            val hideExplicit = preferences[HideExplicitKey] ?: false
            val hideVideoSongs = preferences[HideVideoSongsKey] ?: false
            val hideYoutubeShorts = preferences[HideYoutubeShortsKey] ?: false
            val result = withContext(Dispatchers.IO) {
                withTimeoutOrNull(12_000L) {
                    YouTube.artist(artistId)
                } ?: YouTube.artist(artistId)
            }
            result
                .onSuccess { page ->
                    // Show the artist page immediately without blocking on extra search/duration calls
                    val initialFiltered = page.sections
                        .map { section ->
                            section.copy(items = section.items.filterExplicit(hideExplicit).filterVideoSongs(hideVideoSongs).filterYoutubeShorts(hideYoutubeShorts))
                        }
                        .filter { section -> section.items.isNotEmpty() }
                    artistPage = page.copy(sections = initialFiltered)
                    // Store API subscription state (anonymous browse returns false; keep local DB subscription authoritative when logged in)
                    if (YouTube.cookie == null) {
                        _apiSubscribed.value = page.isSubscribed
                    }

                    // Enrich missing artist IDs and durations in the background
                    viewModelScope.launch(Dispatchers.IO) {
                        val allItems = page.sections.flatMap { it.items }
                        val resolvedIdMap = if (allItems.isNotEmpty()) {
                            runCatching { YouTube.resolveArtistIdMap(allItems) }.getOrDefault(emptyMap())
                        } else {
                            emptyMap()
                        }

                        fun com.sakayori.innertube.models.Artist.resolve() =
                            if (id == null) resolvedIdMap[name]?.let { copy(id = it) } ?: this else this

                        val resolvedSections = page.sections.map { section ->
                            section.copy(items = section.items.map { item ->
                                when (item) {
                                    is SongItem -> item.copy(artists = item.artists.map { it.resolve() })
                                    is AlbumItem -> item.copy(artists = item.artists?.map { it.resolve() })
                                    is PlaylistItem -> item.copy(author = item.author?.resolve())
                                    is EpisodeItem -> item.copy(author = item.author?.resolve())
                                    is PodcastItem -> item.copy(author = item.author?.resolve())
                                    else -> item
                                }
                            })
                        }

                        var sectionsWithDurations = resolvedSections
                        if (resolvedSections.isNotEmpty()) {
                            val needDurations = resolvedSections.first().items.any {
                                it is SongItem && it.duration == null
                            }
                            if (needDurations) {
                                val moreEndpoint = resolvedSections.first().moreEndpoint
                                if (moreEndpoint != null) {
                                    try {
                                        YouTube.artistItems(moreEndpoint)
                                            .onSuccess { moreItems ->
                                                val durationById = moreItems.items.filterIsInstance<SongItem>()
                                                    .associate { it.id to it.duration }
                                                if (durationById.isNotEmpty()) {
                                                    sectionsWithDurations = listOf(resolvedSections.first().copy(
                                                        items = resolvedSections.first().items.map { item ->
                                                            if (item is SongItem && item.duration == null) {
                                                                item.copy(duration = durationById[item.id] ?: item.duration)
                                                            } else item
                                                        }
                                                    )) + resolvedSections.drop(1)
                                                }
                                            }
                                            .onFailure { e -> reportException(e) }
                                    } catch (e: Exception) {
                                        reportException(e)
                                    }
                                }
                            }
                        }

                        val resolvedPage = page.copy(sections = sectionsWithDurations)
                        val filteredSections = resolvedPage.sections
                            .map { section ->
                                section.copy(items = section.items.filterExplicit(hideExplicit).filterVideoSongs(hideVideoSongs).filterYoutubeShorts(hideYoutubeShorts))
                            }
                            .filter { section -> section.items.isNotEmpty() }

                        withContext(Dispatchers.Main) {
                            artistPage = resolvedPage.copy(sections = filteredSections)
                        }

                        try {
                            val cachedJson = serializeArtistPage(
                                sections = resolvedPage.sections,
                                description = resolvedPage.description,
                                subscriberCountText = resolvedPage.subscriberCountText,
                                monthlyListenerCount = resolvedPage.monthlyListenerCount,
                                isSubscribed = if (YouTube.cookie == null) resolvedPage.isSubscribed else (database.artist(artistId).firstOrNull()?.artist?.bookmarkedAt != null),
                                artist = resolvedPage.artist,
                            )
                            val existingArtist = database.artist(artistId).firstOrNull()?.artist
                            if (existingArtist != null) {
                                database.update(
                                    existingArtist.copy(
                                        name = ArtistNameAliases.resolve(existingArtist.id, resolvedPage.artist.title),
                                        channelId = resolvedPage.artist.channelId ?: existingArtist.channelId,
                                        thumbnailUrl = resolvedPage.artist.thumbnail ?: existingArtist.thumbnailUrl,
                                        cachedPageJson = cachedJson,
                                        lastUpdateTime = java.time.LocalDateTime.now(),
                                    )
                                )
                            } else {
                                val apiArtist = resolvedPage.artist
                                database.insert(
                                    ArtistEntity(
                                        id = artistId,
                                        name = ArtistNameAliases.resolve(artistId, apiArtist.title),
                                        channelId = apiArtist.channelId,
                                        thumbnailUrl = apiArtist.thumbnail,
                                        cachedPageJson = cachedJson,
                                    )
                                )
                            }
                        } catch (e: Exception) {
                            reportException(e)
                        }
                    }
                }.onFailure {
                    reportException(it)
                }
        }
    }

    fun toggleChannelSubscription() {
        val channelId = artistPage?.artist?.channelId ?: artistId
        val isCurrentlySubscribed = isChannelSubscribed.value
        val shouldBeSubscribed = !isCurrentlySubscribed

        Timber.d("[CHANNEL_TOGGLE] toggleChannelSubscription called: artistId=$artistId, channelId=$channelId, isCurrentlySubscribed=$isCurrentlySubscribed, shouldBeSubscribed=$shouldBeSubscribed")

        // Optimistically update API state for immediate UI feedback
        _apiSubscribed.value = shouldBeSubscribed

        viewModelScope.launch(Dispatchers.IO) {
            Timber.d("[CHANNEL_TOGGLE] Inside coroutine, updating database...")
            // Update local database first (optimistic update)
            // Call DAO methods directly - they're synchronous on IO dispatcher
            val artist = libraryArtist.value?.artist
            Timber.d("[CHANNEL_TOGGLE] libraryArtist.value?.artist = $artist")
            if (artist != null) {
                val newBookmark = if (shouldBeSubscribed) {
                    artist.bookmarkedAt ?: java.time.LocalDateTime.now()
                } else {
                    null
                }
                // Also set isPodcastChannel if subscribing from podcast context
                val updatedArtist = artist.copy(
                    bookmarkedAt = newBookmark,
                    isPodcastChannel = if (shouldBeSubscribed && isPodcastChannel) true else artist.isPodcastChannel
                )
                Timber.d("[CHANNEL_TOGGLE] Updating existing artist: ${artist.id} -> bookmarkedAt=$newBookmark, isPodcastChannel=${updatedArtist.isPodcastChannel}")
                database.update(updatedArtist)
            } else if (shouldBeSubscribed) {
                Timber.d("[CHANNEL_TOGGLE] No existing artist, inserting new one")
                artistPage?.artist?.let {
                    database.insert(
                        ArtistEntity(
                            id = artistId,
                            name = ArtistNameAliases.resolve(artistId, it.title),
                            channelId = it.channelId,
                            thumbnailUrl = it.thumbnail,
                            bookmarkedAt = java.time.LocalDateTime.now(),
                            isPodcastChannel = isPodcastChannel,
                        )
                    )
                    Timber.d("[CHANNEL_TOGGLE] Inserted new artist: $artistId, isPodcastChannel=$isPodcastChannel")
                } ?: Timber.d("[CHANNEL_TOGGLE] artistPage?.artist is null, cannot insert")
            } else {
                Timber.d("[CHANNEL_TOGGLE] No artist and shouldBeSubscribed=false, nothing to do")
            }

            Timber.d("[CHANNEL_TOGGLE] Calling syncUtils.subscribeChannel($channelId, $shouldBeSubscribed)")
            // Sync with YouTube (handles login check internally)
            syncUtils.subscribeChannel(channelId, shouldBeSubscribed)
        }
    }
}
