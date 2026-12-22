/**
 * Sakayori Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sakayori.music.utils

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import coil3.Extras
import coil3.imageLoader
import coil3.intercept.Interceptor
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.ImageResult
import coil3.request.crossfade
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

enum class NetworkSurface {
    HOME,
    SEARCH,
    QUEUE,
    PLAYER,
    BROWSE,
    RADIO,
    LIBRARY,
    DETAIL,
    OTHER,
}

val LocalNetworkSurface = staticCompositionLocalOf { NetworkSurface.OTHER }

object SurfaceNetworkPriority {
    private val _activeSurface = MutableStateFlow(NetworkSurface.HOME)
    val activeSurface: StateFlow<NetworkSurface> = _activeSurface.asStateFlow()

    private val _isQueueExpanded = MutableStateFlow(false)
    val isQueueExpanded: StateFlow<Boolean> = _isQueueExpanded.asStateFlow()

    private val _generation = AtomicLong(0L)
    val generation: Long
        get() = _generation.get()

    val surfaceKey = Extras.Key<NetworkSurface?>(default = null)
    val essentialKey = Extras.Key<Boolean>(default = false)
    val prefetchKey = Extras.Key<Boolean>(default = false)

    fun setQueueExpanded(expanded: Boolean) {
        if (_isQueueExpanded.value != expanded) {
            _isQueueExpanded.value = expanded
        }
    }

    fun setActiveSurface(surface: NetworkSurface) {
        if (_activeSurface.value != surface) {
            _activeSurface.value = surface
            _generation.incrementAndGet()
        }
    }

    fun resolveRouteSurface(route: String?): NetworkSurface =
        when {
            route == null || route == "home" -> NetworkSurface.HOME
            route == "search_input" || route.startsWith("search/") -> NetworkSurface.SEARCH
            route == "browse" || route.startsWith("youtube_browse/") || route == "mood_and_genres" -> NetworkSurface.BROWSE
            route == "radio" -> NetworkSurface.RADIO
            route == "library" -> NetworkSurface.LIBRARY
            route.startsWith("album/") ||
                route.startsWith("artist/") ||
                route.startsWith("online_playlist/") ||
                route.startsWith("local_playlist/") ||
                route.startsWith("online_podcast/") ||
                route.startsWith("auto_playlist/") ||
                route.startsWith("top_playlist/") -> NetworkSurface.DETAIL
            else -> NetworkSurface.OTHER
        }

    fun ImageRequest.Builder.withSurfacePriority(
        surface: NetworkSurface,
        essential: Boolean = false,
        prefetch: Boolean = false,
    ): ImageRequest.Builder =
        apply {
            extras[surfaceKey] = surface
            extras[essentialKey] = essential
            extras[prefetchKey] = prefetch
        }

    suspend fun prefetchOrdered(
        context: Context,
        urls: List<String>,
        surface: NetworkSurface,
        sizePx: Int = 720,
        batchSize: Int = 4,
    ) {
        if (urls.isEmpty()) return
        val loader = context.imageLoader
        var index = 0
        while (index < urls.size) {
            currentCoroutineContext().ensureActive()
            if (_activeSurface.value != surface) return

            val end = minOf(index + batchSize, urls.size)
            val batch = urls.subList(index, end)
            coroutineScope {
                batch.map { url ->
                    async {
                        if (_activeSurface.value != surface) return@async
                        val req =
                            ImageRequest
                                .Builder(context)
                                .data(url)
                                .size(sizePx, sizePx)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .networkCachePolicy(CachePolicy.ENABLED)
                                .withSurfacePriority(surface = surface, essential = false, prefetch = true)
                                .build()
                        runCatching { loader.execute(req) }
                    }
                }.awaitAll()
            }
            index = end
        }
    }
}

@Composable
fun rememberSurfaceImageRequest(
    data: Any?,
    surface: NetworkSurface = LocalNetworkSurface.current,
    essential: Boolean = false,
    sizePx: Int? = null,
    crossfade: Boolean = true,
): ImageRequest {
    val context = LocalContext.current
    return remember(context, data, surface, essential, sizePx, crossfade) {
        ImageRequest
            .Builder(context)
            .data(data)
            .apply {
                if (sizePx != null) size(sizePx, sizePx)
                if (!crossfade) crossfade(false)
                extras[SurfaceNetworkPriority.surfaceKey] = surface
                extras[SurfaceNetworkPriority.essentialKey] = essential
                extras[SurfaceNetworkPriority.prefetchKey] = false
            }.memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .networkCachePolicy(CachePolicy.ENABLED)
            .build()
    }
}

internal class SurfacePriorityInterceptor : Interceptor {
    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val request = chain.request
        val essential = request.extras[SurfaceNetworkPriority.essentialKey] == true
        val surface = request.extras[SurfaceNetworkPriority.surfaceKey]
        if (essential || surface == null || surface == NetworkSurface.PLAYER) {
            return chain.proceed()
        }

        val isPrefetch = request.extras[SurfaceNetworkPriority.prefetchKey] == true

        while (true) {
            currentCoroutineContext().ensureActive()

            if (SurfaceNetworkPriority.activeSurface.value != surface) {
                if (isPrefetch) {
                    throw CancellationException("Stale surface prefetch cancelled for $surface")
                }
                SurfaceNetworkPriority.activeSurface.first { it == surface }
                currentCoroutineContext().ensureActive()
            }

            var switchedAway = false
            var result: ImageResult? = null
            coroutineScope {
                val fetchDeferred = async { chain.proceed() }
                val watcherJob =
                    launch {
                        SurfaceNetworkPriority.activeSurface.first { it != surface }
                        if (fetchDeferred.isActive) {
                            switchedAway = true
                            fetchDeferred.cancel()
                        }
                    }
                try {
                    result = fetchDeferred.await()
                } catch (ce: CancellationException) {
                    if (!switchedAway || !currentCoroutineContext().isActive) {
                        throw ce
                    }
                } finally {
                    watcherJob.cancel()
                }
            }

            if (result != null) return result
            if (isPrefetch) {
                throw CancellationException("Active surface switched away from $surface during prefetch")
            }
        }
    }
}
