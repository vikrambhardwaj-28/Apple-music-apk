/**
 * Sakayori Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sakayori.music.playback

import com.sakayori.innertube.YouTube
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import java.net.Proxy
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Reuse connections across cache misses and downloads; rebuild only when proxy settings change. */
@Singleton
class PlaybackHttpClient @Inject constructor() {
    fun get(): OkHttpClient = shared()

    companion object {
        private data class Settings(val proxy: Proxy?, val credentials: String?)
        private var settings: Settings? = null
        private var client: OkHttpClient? = null

        @Synchronized
        internal fun shared(): OkHttpClient {
            val next = Settings(YouTube.proxy, YouTube.proxyAuth)
            if (settings == next) client?.let { return it }
            return OkHttpClient.Builder()
                .dispatcher(Dispatcher().apply {
                    maxRequests = 64
                    maxRequestsPerHost = 24
                })
                .connectionPool(ConnectionPool(16, 5, TimeUnit.MINUTES))
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .proxy(next.proxy)
                .addInterceptor { chain -> chain.proceed(chain.request()).withBoundedErrorBody() }
                .proxyAuthenticator { _, response ->
                    val credentials = next.credentials ?: return@proxyAuthenticator null
                    if (response.request.header("Proxy-Authorization") == credentials) null
                    else response.request.newBuilder().header("Proxy-Authorization", credentials).build()
                }
                .build()
                .also { settings = next; client = it }
        }
    }
}
