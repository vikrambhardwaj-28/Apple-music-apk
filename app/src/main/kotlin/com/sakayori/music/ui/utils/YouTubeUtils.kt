/**
 * Sakayori Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:Suppress("LocalVariableName")

package com.sakayori.music.ui.utils

import android.util.LruCache
import kotlin.math.roundToInt

private val GOOGLEUSERCONTENT_SIZE_PATTERN =
    Regex("^(https://(?:lh3|yt3)\\.googleusercontent\\.com/[^?]*?)=w(\\d+)-h(\\d+)[^?]*(\\?.*)?$")
private val GGPHT_SIZE_PATTERN =
    Regex("^(https://yt3\\.ggpht\\.com/[^?=]+)=(?:s\\d+|w\\d+-h\\d+)[^?]*(\\?.*)?$")

private val RESIZE_URL_CACHE = LruCache<String, String>(512)

fun String.resize(
    width: Int? = null,
    height: Int? = null,
): String {
    if (width == null && height == null) return this
    // O(1) prefix gate: skip regex + cache overhead for non-Google/YouTube image hosts
    if (!startsWith("https://lh3.googleusercontent.com/") &&
        !startsWith("https://yt3.googleusercontent.com/") &&
        !startsWith("https://yt3.ggpht.com/")
    ) {
        return this
    }

    val cacheKey = "${width ?: -1}x${height ?: -1}:$this"
    RESIZE_URL_CACHE.get(cacheKey)?.let { return it }

    val resized = GOOGLEUSERCONTENT_SIZE_PATTERN
        .matchEntire(this)
        ?.groupValues
        ?.let { group ->
            val originalWidth = group[2].toInt()
            val originalHeight = group[3].toInt()
            val query = group[4]
            val targetWidth = width ?: ((height!!.toDouble() * originalWidth) / originalHeight).roundToInt()
            val targetHeight = height ?: ((width!!.toDouble() * originalHeight) / originalWidth).roundToInt()
            "${group[1]}=w${targetWidth.coerceAtLeast(1)}-h${targetHeight.coerceAtLeast(1)}-p-l90-rj$query"
        }
        ?: GGPHT_SIZE_PATTERN.matchEntire(this)?.groupValues?.let { group ->
            val query = group[2]
            if (width != null && height != null) {
                "${group[1]}=w$width-h$height-p-l90-rj$query"
            } else {
                "${group[1]}=s${width ?: height}$query"
            }
        }
        ?: this

    RESIZE_URL_CACHE.put(cacheKey, resized)
    return resized
}
