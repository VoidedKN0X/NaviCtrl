package com.vknxworks.navictrl.music

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import androidx.media3.common.Player
import com.vknxworks.navictrl.MainActivity
import com.vknxworks.navictrl.R
import com.vknxworks.navictrl.container
import com.vknxworks.navictrl.data.api.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** What the home-screen widget shows. The same as the media notification, never more. */
data class WidgetSong(val id: String, val title: String, val artist: String, val cover: String?, val playing: Boolean, val radio: Boolean, val hasNext: Boolean)

/**
 * The "Now playing" home-screen widget: cover, title, artist, and previous / play / next. The player service redraws
 * it when the song or play/pause changes; there is no timer, no position and no request of its own except the cover.
 * Nothing about what you play is kept for it: after a restart it says "Nothing playing" until something does.
 */
object NowPlayingWidget {
    const val ACTION_TOGGLE = "com.vknxworks.navictrl.widget.TOGGLE"
    const val ACTION_NEXT = "com.vknxworks.navictrl.widget.NEXT"
    const val ACTION_PREVIOUS = "com.vknxworks.navictrl.widget.PREVIOUS"
    private const val COVER_PX = 240

    /** What is drawn now; null = nothing playing. Only touched on the main thread. */
    private var shown: WidgetSong? = null
    private var cover: Pair<String, Bitmap>? = null
    private var loading: Job? = null

    fun stateOf(player: Player): WidgetSong? {
        val item = player.currentMediaItem ?: return null
        if (player.playbackState == Player.STATE_IDLE && !player.playWhenReady) return null
        val md = item.mediaMetadata
        return WidgetSong(
            id = item.mediaId,
            title = md.title?.toString().orEmpty(),
            artist = md.artist?.toString().orEmpty(),
            cover = md.artworkUri?.toString(),
            // What the button does next: while the next song buffers it stays "pause", so it doesn't flicker.
            playing = player.playWhenReady && player.playbackState != Player.STATE_ENDED && player.playbackState != Player.STATE_IDLE,
            radio = item.mediaId.startsWith(Song.RADIO_PREFIX),
            hasNext = player.hasNextMediaItem(),
        )
    }

    private fun ids(context: Context): IntArray =
        AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, NowPlayingWidgetProvider::class.java))

    /** Called for every player event; does nothing when what is shown hasn't changed or no widget is placed. */
    fun show(context: Context, song: WidgetSong?) {
        if (song == shown) return
        shown = song
        val ids = ids(context)
        if (ids.isEmpty()) { cover = null; return }
        draw(context, ids)
    }

    /** What a tap on Play can do has changed (the saved queue is gone). */
    fun redraw(context: Context) {
        val ids = ids(context)
        if (ids.isNotEmpty()) draw(context, ids)
    }

    /** Draws what is known now (a new widget, the launcher or the phone restarting). */
    fun draw(context: Context, ids: IntArray) {
        val song = shown
        val key = song?.cover
        val art = cover?.takeIf { it.first == key }?.second
        AppWidgetManager.getInstance(context).updateAppWidget(ids, views(context, song, art))
        if (key == null || art != null) return
        loading?.cancel()
        val app = context.applicationContext
        val c = app.container
        loading = c.appScope.launch(Dispatchers.Main) {
            val bitmap = try {
                withTimeoutOrNull(20_000) {
                    val full = ArtworkBitmapLoader(app, c.http) { c.sessions.active.value?.client }.loadBitmap(Uri.parse(key))
                        .let { f -> suspendCancellableCoroutine { k -> f.addListener({ k.resumeWith(runCatching { f.get() }) }, Runnable::run); k.invokeOnCancellation { f.cancel(true) } } }
                    // Small enough to hand to the launcher.
                    withContext(Dispatchers.Default) {
                        val f = COVER_PX.toFloat() / maxOf(full.width, full.height)
                        if (f >= 1f) full else Bitmap.createScaledBitmap(full, (full.width * f).toInt().coerceAtLeast(1), (full.height * f).toInt().coerceAtLeast(1), true)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null // No cover: the note stays.
            } ?: return@launch
            cover = key to bitmap
            if (shown?.cover == key) ids(app).takeIf { it.isNotEmpty() }?.let { AppWidgetManager.getInstance(app).updateAppWidget(it, views(app, shown, bitmap)) }
        }
    }

    private fun tap(context: Context, action: String, code: Int): PendingIntent = PendingIntent.getBroadcast(
        context, code, Intent(context, NowPlayingWidgetProvider::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun views(context: Context, song: WidgetSong?, art: Bitmap?): RemoteViews {
        val v = RemoteViews(context.packageName, R.layout.widget_now_playing)
        val open = PendingIntent.getActivity(
            context, 42_000,
            Intent(context, MainActivity::class.java).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        v.setOnClickPendingIntent(R.id.widget_root, open)
        v.setTextViewText(R.id.widget_title, song?.title?.ifBlank { null } ?: context.getString(if (song == null) R.string.nothing_playing else R.string.app_name))
        val canResume = context.container.music.canResume
        val second = when {
            song == null -> if (canResume) context.getString(R.string.widget_idle) else ""
            song.artist.isNotBlank() -> song.artist
            song.radio -> context.getString(R.string.radio_live)
            else -> ""
        }
        v.setTextViewText(R.id.widget_artist, second)
        v.setViewVisibility(R.id.widget_artist, if (second.isEmpty()) View.GONE else View.VISIBLE)
        if (art != null) {
            v.setImageViewBitmap(R.id.widget_cover, art)
            v.setViewVisibility(R.id.widget_cover, View.VISIBLE)
        } else {
            v.setViewVisibility(R.id.widget_cover, View.GONE)
        }
        val playing = song?.playing == true
        v.setImageViewResource(R.id.widget_play, if (playing) R.drawable.widget_pause else R.drawable.widget_play)
        v.setContentDescription(R.id.widget_play, context.getString(if (playing) R.string.pause else R.string.play))
        // Nothing playing and no queue to go on with, or the app lock is on: Play opens the app.
        val openFirst = song == null && (!canResume || context.container.vault.enabled)
        v.setOnClickPendingIntent(R.id.widget_play, if (openFirst) open else tap(context, ACTION_TOGGLE, 42_001))
        v.setOnClickPendingIntent(R.id.widget_previous, tap(context, ACTION_PREVIOUS, 42_002))
        v.setOnClickPendingIntent(R.id.widget_next, tap(context, ACTION_NEXT, 42_003))
        v.setViewVisibility(R.id.widget_previous, if (song == null || song.radio) View.GONE else View.VISIBLE)
        v.setViewVisibility(R.id.widget_next, if (song?.hasNext == true) View.VISIBLE else View.GONE)
        return v
    }
}

/** The widget's receiver: only Android and the widget's own buttons reach it (not exported). */
class NowPlayingWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        runCatching { NowPlayingWidget.draw(context, ids) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val music = context.container.music
        when (intent.action) {
            NowPlayingWidget.ACTION_TOGGLE -> {
                val wasPlaying = music.state.value.isPlaying
                music.togglePlay()
                if (wasPlaying) return
                // NaviCtrl may have been started for this tap: hold on until the player service has taken over.
                val pending = goAsync()
                context.container.appScope.launch {
                    withTimeoutOrNull(8_000) { music.state.first { it.isPlaying } }
                    pending.finish()
                }
            }
            NowPlayingWidget.ACTION_NEXT -> music.next()
            NowPlayingWidget.ACTION_PREVIOUS -> music.previous()
            else -> super.onReceive(context, intent)
        }
    }
}
