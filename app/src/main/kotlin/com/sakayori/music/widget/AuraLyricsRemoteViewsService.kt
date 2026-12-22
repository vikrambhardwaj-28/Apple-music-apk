/**
 * Sakayori Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sakayori.music.widget

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.util.TypedValue
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.sakayori.music.R

object WidgetLyricsStore {
    @Volatile
    var lines: List<String> = emptyList()
        private set

    @Volatile
    var activeIndex: Int = -1
        private set

    @Volatile
    var songKey: String = ""
        private set

    fun update(songKey: String, lines: List<String>, activeIndex: Int): Boolean {
        val changed = this.songKey != songKey || this.lines != lines || this.activeIndex != activeIndex
        this.songKey = songKey
        this.lines = lines
        this.activeIndex = activeIndex
        return changed
    }
}

class AuraLyricsRemoteViewsService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return AuraLyricsRemoteViewsFactory(applicationContext)
    }
}

private class AuraLyricsRemoteViewsFactory(
    private val context: Context,
) : RemoteViewsService.RemoteViewsFactory {

    private var lines: List<String> = emptyList()
    private var activeIndex: Int = -1

    override fun onCreate() {
        lines = WidgetLyricsStore.lines
        activeIndex = WidgetLyricsStore.activeIndex
    }

    override fun onDataSetChanged() {
        lines = WidgetLyricsStore.lines
        activeIndex = WidgetLyricsStore.activeIndex
    }

    override fun onDestroy() {
        lines = emptyList()
    }

    override fun getCount(): Int = lines.size

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_aura_lyrics_item)
        val text = lines.getOrNull(position).orEmpty()
        views.setTextViewText(R.id.widget_lyrics_item_text, text)

        val isSynced = activeIndex >= 0
        val distance = kotlin.math.abs(position - activeIndex)
        when {
            !isSynced -> {
                views.setTextColor(R.id.widget_lyrics_item_text, Color.argb(235, 245, 245, 247))
                views.setTextViewTextSize(R.id.widget_lyrics_item_text, TypedValue.COMPLEX_UNIT_SP, 13.5f)
            }
            position == activeIndex -> {
                views.setTextColor(R.id.widget_lyrics_item_text, Color.WHITE)
                views.setTextViewTextSize(R.id.widget_lyrics_item_text, TypedValue.COMPLEX_UNIT_SP, 15.5f)
            }
            position < activeIndex -> {
                val alpha = when (distance) {
                    1 -> 140
                    2 -> 82
                    else -> 52
                }
                val size = if (distance == 1) 13.5f else 12.8f
                views.setTextColor(R.id.widget_lyrics_item_text, Color.argb(alpha, 245, 245, 247))
                views.setTextViewTextSize(R.id.widget_lyrics_item_text, TypedValue.COMPLEX_UNIT_SP, size)
            }
            else -> {
                val alpha = when (distance) {
                    1 -> 185
                    2 -> 115
                    else -> 70
                }
                val size = if (distance == 1) 13.8f else 13.0f
                views.setTextColor(R.id.widget_lyrics_item_text, Color.argb(alpha, 245, 245, 247))
                views.setTextViewTextSize(R.id.widget_lyrics_item_text, TypedValue.COMPLEX_UNIT_SP, size)
            }
        }

        views.setOnClickFillInIntent(R.id.widget_lyrics_item_root, Intent())
        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = position.toLong()

    override fun hasStableIds(): Boolean = true
}
