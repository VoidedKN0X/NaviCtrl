package com.vknxworks.navictrl.music

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import com.vknxworks.navictrl.data.api.RadioStation
import com.vknxworks.navictrl.data.api.Song
import java.io.IOException
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Internet radio. A station is an address on the server's list; the phone plays it straight from the broadcaster.
 * Nothing of your account goes along: stations use a connection client of their own, without the sign-in.
 */
object Radio {
    /** Biggest playlist file (.m3u, .pls) that is read to find the stream in it. */
    private const val MAX_PLAYLIST = 64 * 1024L

    fun isRadio(item: MediaItem?): Boolean = item?.mediaId?.startsWith(Song.RADIO_PREFIX) == true

    /** Addresses that lead to a small text file with the real stream address in it. */
    fun isPlaylistFile(url: String): Boolean {
        val path = runCatching { URI(url).path }.getOrNull().orEmpty().lowercase()
        return path.endsWith(".m3u") || path.endsWith(".pls") || path.endsWith(".m3u8")
    }

    /** What a playlist file holds: the first stream address in it, or that it is HLS (segments, not one stream). */
    sealed interface Found {
        data class Stream(val url: String) : Found
        data object Hls : Found
        data object Nothing : Found
    }

    fun streamIn(playlist: String): Found {
        if (playlist.contains("#EXT-X-")) return Found.Hls
        for (line in playlist.lineSequence()) {
            val t = line.trim().removePrefix("\uFEFF")
            // .pls: "File1=http://…"; .m3u: the address on a line of its own.
            val at = if (t.startsWith("File", ignoreCase = true) && '=' in t) t.substringAfter('=').trim() else t
            if (at.startsWith("http://", true) || at.startsWith("https://", true)) return Found.Stream(at)
        }
        return Found.Nothing
    }

    /** The address to play for [station]: its own, or the one inside its playlist file. Null: nothing NaviCtrl can play. */
    suspend fun resolve(http: OkHttpClient, station: RadioStation): String? {
        val url = station.streamUrl.trim()
        url.toHttpUrlOrNull() ?: return null
        if (!isPlaylistFile(url)) return url
        val text = withContext(Dispatchers.IO) {
            http.newCall(Request.Builder().url(url).build()).execute().use { r ->
                if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
                val source = (r.body ?: throw IOException()).source()
                source.request(MAX_PLAYLIST)
                source.buffer.snapshot(minOf(source.buffer.size, MAX_PLAYLIST).toInt()).utf8()
            }
        }
        return (streamIn(text) as? Found.Stream)?.url
    }

    fun mediaItem(station: RadioStation, url: String): MediaItem {
        val id = Song.RADIO_PREFIX + station.id
        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(url)
            // The key tells the player service this one is live: its own connection, never the playback cache.
            .setCustomCacheKey(id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(station.name.ifBlank { Uri.parse(url).host })
                    .setStation(station.name)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
                    .setIsPlayable(true)
                    .setIsBrowsable(false)
                    .build(),
            )
            .build()
    }

    /** The same station with what it says is on now ("Artist - Title") as its second line. */
    fun withNowOnAir(item: MediaItem, line: String?): MediaItem =
        item.buildUpon().setMediaMetadata(item.mediaMetadata.buildUpon().setArtist(line?.trim()?.take(200)?.ifBlank { null }).build()).build()

    /** Sends radio streams ([radio]) and everything else ([other]) each through their own connection. */
    class Sources(private val radio: DataSource.Factory, private val other: DataSource.Factory) : DataSource.Factory {
        override fun createDataSource(): DataSource = Switching(radio.createDataSource(), other.createDataSource())
    }

    private class Switching(private val radio: DataSource, private val other: DataSource) : DataSource {
        private var now: DataSource? = null

        override fun addTransferListener(transferListener: TransferListener) {
            radio.addTransferListener(transferListener)
            other.addTransferListener(transferListener)
        }

        override fun open(dataSpec: DataSpec): Long {
            val s = if (dataSpec.key?.startsWith(Song.RADIO_PREFIX) == true) radio else other
            now = s
            return s.open(dataSpec)
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int = now?.read(buffer, offset, length) ?: C.RESULT_END_OF_INPUT
        override fun getUri(): Uri? = now?.uri
        override fun getResponseHeaders(): Map<String, List<String>> = now?.responseHeaders ?: emptyMap()
        override fun close() {
            now?.close()
            now = null
        }
    }
}
