package com.hdplayer.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.hdplayer.app.MainActivity
import com.hdplayer.app.R
import com.hdplayer.core.player.PlaybackService

private fun immutableFlags(): Int =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    } else {
        PendingIntent.FLAG_UPDATE_CURRENT
    }

private fun openMainPendingIntent(context: Context, requestCode: Int, extraAction: String? = null): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        if (extraAction != null) putExtra(EXTRA_WIDGET_ACTION, extraAction)
    }
    return PendingIntent.getActivity(context, requestCode, intent, immutableFlags())
}

const val EXTRA_WIDGET_ACTION = "extra_widget_action"
const val WIDGET_ACTION_SEARCH = "search"
const val WIDGET_ACTION_RESUME = "resume"
const val WIDGET_ACTION_MUSIC = "music"
const val WIDGET_ACTION_PLAYLIST = "playlist"
const val ACTION_WIDGET_TOGGLE_PLAY = "com.hdplayer.video.WIDGET_TOGGLE_PLAY"
private const val ACTION_WIDGET_PREVIOUS = "com.hdplayer.video.WIDGET_PREVIOUS"
private const val ACTION_WIDGET_NEXT = "com.hdplayer.video.WIDGET_NEXT"

private fun controlPendingIntent(context: Context, requestCode: Int, action: String): PendingIntent =
    PendingIntent.getBroadcast(context, requestCode, Intent(context, WidgetControlReceiver::class.java).setAction(action), immutableFlags())

private fun bindTransport(context: Context, views: RemoteViews) {
    views.setOnClickPendingIntent(R.id.widget_prev, controlPendingIntent(context, 203, ACTION_WIDGET_PREVIOUS))
    views.setOnClickPendingIntent(R.id.widget_next, controlPendingIntent(context, 204, ACTION_WIDGET_NEXT))
}

class SmallPlayerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_small_player)
            views.setOnClickPendingIntent(R.id.widget_small_root, openMainPendingIntent(context, 101, WIDGET_ACTION_RESUME))
            bindTransport(context, views)
            views.setOnClickPendingIntent(R.id.widget_small_play, controlPendingIntent(context, 202, ACTION_WIDGET_TOGGLE_PLAY))
            manager.updateAppWidget(id, views)
        }
    }
}

/** Non-exported internal receiver so external apps cannot spoof playback toggle broadcasts. */
class WidgetControlReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_WIDGET_PREVIOUS -> PlaybackService.activePlayer?.seekToPrevious()
            ACTION_WIDGET_NEXT -> PlaybackService.activePlayer?.seekToNext()
        }
        if (intent.action == ACTION_WIDGET_TOGGLE_PLAY) {
            PlaybackService.activePlayer?.let { p -> if (p.isPlaying) p.pause() else p.play() }
            val awm = AppWidgetManager.getInstance(context)
            val ids = awm.getAppWidgetIds(ComponentName(context, MediumPlayerWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                MediumPlayerWidgetProvider().onUpdate(context, awm, ids)
            }
        }
    }
}

class MediumPlayerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val activeTitle = PlaybackService.activePlayer?.currentMediaItem?.mediaMetadata?.title?.toString()
            ?: "HD Player · Tap to resume"
        val togglePi = PendingIntent.getBroadcast(
            context,
            202,
            Intent(context, WidgetControlReceiver::class.java).setAction(ACTION_WIDGET_TOGGLE_PLAY),
            immutableFlags(),
        )
        appWidgetIds.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_medium_player)
            views.setTextViewText(R.id.widget_medium_title, activeTitle)
            views.setOnClickPendingIntent(R.id.widget_medium_root, openMainPendingIntent(context, 201, WIDGET_ACTION_RESUME))
            views.setOnClickPendingIntent(R.id.widget_medium_play, togglePi)
            bindTransport(context, views)
            manager.updateAppWidget(id, views)
        }
    }
}

class RecentVideoWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences("hdplayer_widget_state", Context.MODE_PRIVATE)
        val lastTitle = prefs.getString("last_title", "Open HD Player to watch") ?: "Open HD Player to watch"
        appWidgetIds.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_recent_video)
            views.setTextViewText(R.id.widget_recent_title, lastTitle)
            views.setOnClickPendingIntent(R.id.widget_recent_root, openMainPendingIntent(context, 301, WIDGET_ACTION_RESUME))
            manager.updateAppWidget(id, views)
        }
    }
}

class SearchWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_search)
            views.setOnClickPendingIntent(R.id.widget_search_root, openMainPendingIntent(context, 401, WIDGET_ACTION_SEARCH))
            views.setOnClickPendingIntent(R.id.widget_tab_video, openMainPendingIntent(context, 402))
            views.setOnClickPendingIntent(R.id.widget_tab_music, openMainPendingIntent(context, 403, WIDGET_ACTION_MUSIC))
            views.setOnClickPendingIntent(R.id.widget_tab_playlist, openMainPendingIntent(context, 404, WIDGET_ACTION_PLAYLIST))
            manager.updateAppWidget(id, views)
        }
    }
}
