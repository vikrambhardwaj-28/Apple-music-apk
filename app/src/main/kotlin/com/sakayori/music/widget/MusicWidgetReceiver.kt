/**
 * Sakayori Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sakayori.music.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.sakayori.music.MainActivity
import com.sakayori.music.playback.MusicService

class MusicWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        handleWidgetUpdate(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        handleWidgetUpdate(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        handleWidgetAction(context, intent)
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.sakayori.music.widget.PLAY_PAUSE"
        const val ACTION_LIKE = "com.sakayori.music.widget.LIKE"
        const val ACTION_NEXT = "com.sakayori.music.widget.NEXT"
        const val ACTION_PREVIOUS = "com.sakayori.music.widget.PREVIOUS"
        const val ACTION_VOL_DOWN = "com.sakayori.music.widget.VOL_DOWN"
        const val ACTION_VOL_UP = "com.sakayori.music.widget.VOL_UP"
        const val ACTION_OUTPUT_PANEL = "com.sakayori.music.widget.OUTPUT_PANEL"
        const val ACTION_TOGGLE_LARGE_LYRICS = "com.sakayori.music.widget.TOGGLE_LARGE_LYRICS"
        const val ACTION_SHUFFLE = "com.sakayori.music.widget.SHUFFLE"
        const val ACTION_REPEAT = "com.sakayori.music.widget.REPEAT"
        const val ACTION_UPDATE_WIDGET = "com.sakayori.music.widget.UPDATE_WIDGET"

        fun handleWidgetUpdate(context: Context) {
            if (MusicService.isRunning) {
                val intent = Intent(context, MusicService::class.java).apply {
                    action = ACTION_UPDATE_WIDGET
                }
                try {
                    ContextCompat.startForegroundService(context, intent)
                } catch (_: Exception) {
                    SakayoriWidgetManager.bindIdleWidgets(context)
                }
            } else {
                SakayoriWidgetManager.bindIdleWidgets(context)
            }
        }

        fun handleWidgetAction(context: Context, intent: Intent) {
            when (intent.action) {
                ACTION_OUTPUT_PANEL -> {
                    val bluetoothIntent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(bluetoothIntent)
                    } catch (_: Exception) {
                        try {
                            context.startActivity(
                                Intent(Settings.ACTION_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                },
                            )
                        } catch (_: Exception) {
                        }
                    }
                }

                ACTION_TOGGLE_LARGE_LYRICS -> {
                    SakayoriWidgetManager.toggleLargeLyricsMode(context)
                    handleWidgetUpdate(context)
                }

                ACTION_VOL_DOWN, ACTION_VOL_UP -> {
                    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                    val dir = if (intent.action == ACTION_VOL_UP) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                    audioManager?.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, 0)
                    handleWidgetUpdate(context)
                }

                ACTION_PLAY_PAUSE,
                ACTION_LIKE,
                ACTION_NEXT,
                ACTION_PREVIOUS,
                ACTION_SHUFFLE,
                ACTION_REPEAT -> {
                    val serviceIntent = Intent(context, MusicService::class.java).apply {
                        action = intent.action
                        putExtras(intent)
                    }
                    try {
                        if (MusicService.isRunning) {
                            context.startService(serviceIntent)
                        } else {
                            ContextCompat.startForegroundService(context, serviceIntent)
                        }
                    } catch (_: Exception) {
                        try {
                            context.startActivity(
                                Intent(context, MainActivity::class.java).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                },
                            )
                        } catch (_: Exception) {
                        }
                    }
                }
            }
        }
    }
}
