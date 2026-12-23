package com.vknxworks.navictrl.data.api

import com.vknxworks.navictrl.data.lyrics.LrcParser
import com.vknxworks.navictrl.data.lyrics.LyricsLookup
import com.vknxworks.navictrl.data.lyrics.LyricsResolver
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

// Typed wrappers around the Subsonic endpoints NaviCtrl uses. Lists come wrapped in an object
// ({"albumList2": {"album": [...]}}), so each has a tiny holder type.

@Serializable private class SongList(val song: List<Song> = emptyList())
@Serializable private class RadioList(val internetRadioStation: List<RadioStation> = emptyList())
@Serializable private class PlaylistList(val playlist: List<Playlist> = emptyList())
@Serializable private class LyricsList(val structuredLyrics: List<StructuredLyrics> = emptyList())
@Serializable private class LegacyLyrics(val value: String? = null)
@Serializable private class Extension(val name: String = "")
@Serializable private class ShareList(val share: List<Share> = emptyList())

suspend fun SubsonicClient.ping(): JsonObject = call("ping")

suspend fun SubsonicClient.user(): SubsonicUser =
    get("getUser", "user", SubsonicUser.serializer(), listOf("username" to username))

suspend fun SubsonicClient.album(id: String): Album = get("getAlbum", "album", Album.serializer(), listOf("id" to id))

suspend fun SubsonicClient.artists(): List<Artist> =
    get("getArtists", "artists", ArtistsResult.serializer()).index.flatMap { it.artist }

suspend fun SubsonicClient.artist(id: String): Artist = get("getArtist", "artist", Artist.serializer(), listOf("id" to id))

suspend fun SubsonicClient.artistInfo(id: String): ArtistInfo =
    get("getArtistInfo2", "artistInfo2", ArtistInfo.serializer(), listOf("id" to id, "count" to 12))

suspend fun SubsonicClient.topSongs(artistName: String, count: Int = 20): List<Song> =
    get("getTopSongs", "topSongs", SongList.serializer(), listOf("artist" to artistName, "count" to count)).song

suspend fun SubsonicClient.similarSongs(id: String, count: Int = 50): List<Song> =
    get("getSimilarSongs2", "similarSongs2", SongList.serializer(), listOf("id" to id, "count" to count)).song

suspend fun SubsonicClient.song(id: String): Song = get("getSong", "song", Song.serializer(), listOf("id" to id))

suspend fun SubsonicClient.randomSongs(size: Int = 100, genre: String? = null): List<Song> =
    get("getRandomSongs", "randomSongs", SongList.serializer(), listOf("size" to size, "genre" to genre)).song

suspend fun SubsonicClient.playlists(): List<Playlist> = get("getPlaylists", "playlists", PlaylistList.serializer()).playlist

/** The internet radio stations set up on the server. */
suspend fun SubsonicClient.radioStations(): List<RadioStation> =
    get("getInternetRadioStations", "internetRadioStations", RadioList.serializer()).internetRadioStation.filter { it.streamUrl.isNotBlank() }

suspend fun SubsonicClient.playlist(id: String): Playlist = get("getPlaylist", "playlist", Playlist.serializer(), listOf("id" to id))

suspend fun SubsonicClient.createPlaylist(name: String, songIds: List<String> = emptyList()): Playlist =
    get("createPlaylist", "playlist", Playlist.serializer(), listOf("name" to name) + songIds.map { "songId" to it })

suspend fun SubsonicClient.updatePlaylist(
    id: String,
    name: String? = null,
    comment: String? = null,
    add: List<String> = emptyList(),
    removeIndexes: List<Int> = emptyList(),
) {
    val params = mutableListOf<Pair<String, Any?>>("playlistId" to id, "name" to name, "comment" to comment)
    add.forEach { params += "songIdToAdd" to it }
    removeIndexes.forEach { params += "songIndexToRemove" to it }
    call("updatePlaylist", params)
}

/** Subsonic has no "move" for playlists, so a reorder rewrites the playlist with createPlaylist(playlistId=…). */
suspend fun SubsonicClient.replacePlaylistSongs(id: String, songIds: List<String>) {
    call("createPlaylist", listOf("playlistId" to id) + songIds.map { "songId" to it })
}

suspend fun SubsonicClient.deletePlaylist(id: String) {
    call("deletePlaylist", listOf("id" to id))
}

suspend fun SubsonicClient.starred(): Starred = get("getStarred2", "starred2", Starred.serializer())

enum class StarKind(val param: String) { SONG("id"), ALBUM("albumId"), ARTIST("artistId") }

suspend fun SubsonicClient.setStar(kind: StarKind, id: String, starred: Boolean) {
    call(if (starred) "star" else "unstar", listOf(kind.param to id))
}

suspend fun SubsonicClient.setRating(id: String, rating: Int) {
    call("setRating", listOf("id" to id, "rating" to rating.coerceIn(0, 5)))
}

suspend fun SubsonicClient.search(query: String, artists: Int = 10, albums: Int = 20, songs: Int = 40): SearchResult =
    get(
        "search3", "searchResult3", SearchResult.serializer(),
        listOf("query" to query, "artistCount" to artists, "albumCount" to albums, "songCount" to songs),
    )

suspend fun SubsonicClient.scrobble(id: String, submission: Boolean, timeMs: Long = System.currentTimeMillis()) {
    call("scrobble", listOf("id" to id, "submission" to submission, "time" to timeMs))
}

/**
 * The server's lyrics for [song]: OpenSubsonic getLyricsBySongId (structured, synced lines) when the
 * server advertises the songLyrics extension, otherwise the classic getLyrics by artist and title
 * (plain text, which some servers fill with LRC; that is read as synced). Errors throw.
 */
suspend fun SubsonicClient.serverLyrics(song: Song): LyricsLookup {
    if ("songLyrics" in extensions()) {
        val structured = get("getLyricsBySongId", "lyricsList", LyricsList.serializer(), listOf("id" to song.id)).structuredLyrics
        return LyricsResolver.fromStructured(structured)?.let { LyricsLookup.Found(it) } ?: LyricsLookup.None
    }
    val artist = song.artist?.takeIf { it.isNotBlank() } ?: return LyricsLookup.None
    val plain = try {
        get("getLyrics", "lyrics", LegacyLyrics.serializer(), listOf("artist" to artist, "title" to song.title)).value
    } catch (e: ApiException) {
        if (e.code == 70) null else throw e
    }
    return LrcParser.parse(plain, LyricsSource.SERVER)?.let { LyricsLookup.Found(it) } ?: LyricsLookup.None
}

/** The play queue saved on the server, or null when there is none. */
suspend fun SubsonicClient.playQueue(): PlayQueue? {
    val r = try {
        call("getPlayQueue")
    } catch (e: ApiException) {
        if (e.code == 70) return null else throw e
    }
    val el = r["playQueue"] as? JsonObject ?: return null
    return ApiJson.decodeFromJsonElement(PlayQueue.serializer(), el).takeIf { it.entry.isNotEmpty() }
}

/**
 * Saves the play queue on the server so other devices and apps can continue it. Servers with the
 * OpenSubsonic formPost extension get the song list in the request body, so long queues fit;
 * others get a shorter window around the current song in the address (proxies cap its length).
 * Returns how many songs were sent.
 */
suspend fun SubsonicClient.savePlayQueue(ids: List<String>, currentIndex: Int, positionMs: Long, client: String): Int {
    if (ids.isEmpty()) return 0
    val form = supportsFormPost()
    val (before, max) = if (form) 200 to 1000 else 20 to 150
    val from = (currentIndex - before).coerceIn(0, ids.lastIndex)
    val window = ids.drop(from).take(max)
    val current = ids[currentIndex.coerceIn(0, ids.lastIndex)]
    val params = window.map { "id" to it } + listOf("current" to current, "position" to positionMs.coerceAtLeast(0))
    // [client] names this phone, so other devices can show where the queue came from.
    if (form) callForm("savePlayQueue", params, client) else call("savePlayQueue", params, client)
    return window.size
}

/** True when the server takes API parameters in a POST body (OpenSubsonic formPost). */
private suspend fun SubsonicClient.supportsFormPost(): Boolean {
    formPost?.let { return it }
    return ("formPost" in extensions()).also { formPost = it }
}

/** The OpenSubsonic extensions the server advertises. Asked once per sign-in; empty on plain Subsonic servers. */
suspend fun SubsonicClient.extensions(): Set<String> {
    extensionNames?.let { return it }
    val names = try {
        val r = call("getOpenSubsonicExtensions")
        val list = r["openSubsonicExtensions"]
        if (list == null) emptySet()
        else ApiJson.decodeFromJsonElement(kotlinx.serialization.builtins.ListSerializer(Extension.serializer()), list).map { it.name }.toSet()
    } catch (e: ApiException) {
        // Not an OpenSubsonic server: it answers with an error. Network trouble isn't remembered.
        emptySet()
    }
    return names.also { extensionNames = it }
}

/**
 * Share links (Subsonic getShares / createShare / deleteShare). Navidrome only has them when its
 * EnableSharing option is on; otherwise it answers HTTP 501, which is reported as "sharing is off".
 */
private suspend fun <T> sharing(block: suspend () -> T): T = try {
    block()
} catch (e: ApiException) {
    if (e.code == 501) throw ApiException(com.vknxworks.navictrl.str(com.vknxworks.navictrl.R.string.share_off_on_server), 501) else throw e
}

/** Every share link the signed-in user can see, newest first. */
suspend fun SubsonicClient.shares(): List<Share> =
    sharing { get("getShares", "shares", ShareList.serializer()).share }

/**
 * Makes a public link to the albums, playlists or songs in [ids] (all of one kind). The server sets
 * when it expires (its DefaultShareExpiration) because no expiry is sent.
 */
suspend fun SubsonicClient.createShare(ids: List<String>, description: String? = null): Share = sharing {
    get("createShare", "shares", ShareList.serializer(), ids.map { "id" to it } + listOf("description" to description?.takeIf { it.isNotBlank() }))
        .share.firstOrNull() ?: throw ApiException(com.vknxworks.navictrl.str(com.vknxworks.navictrl.R.string.share_failed))
}

suspend fun SubsonicClient.deleteShare(id: String) {
    sharing { call("deleteShare", listOf("id" to id)) }
}

suspend fun SubsonicClient.scanStatus(): ScanStatus = get("getScanStatus", "scanStatus", ScanStatus.serializer())

suspend fun SubsonicClient.startScan(full: Boolean = false): ScanStatus =
    get("startScan", "scanStatus", ScanStatus.serializer(), if (full) listOf("fullScan" to true) else emptyList())

/** Artwork URL. Sizes are rounded so the same picture isn't fetched at many sizes. */
fun SubsonicClient.coverArtUrl(coverArt: String?, size: Int = 500): String? {
    if (coverArt.isNullOrBlank()) return null
    val bucket = when {
        size <= 160 -> 160
        size <= 300 -> 300
        size <= 600 -> 600
        else -> 1200
    }
    return restUrl("getCoverArt", listOf("id" to coverArt, "size" to bucket))
}

/**
 * Stream URL. [maxKbps] 0 means the original file; otherwise the server transcodes to [format].
 * The URL is stable for a given song and quality, which keeps the playback cache effective.
 */
fun SubsonicClient.streamUrl(id: String, maxKbps: Int, format: String): String =
    if (maxKbps <= 0) restUrl("stream", listOf("id" to id, "format" to "raw"))
    else restUrl("stream", listOf("id" to id, "maxBitRate" to maxKbps, "format" to format))

fun SubsonicClient.downloadUrl(id: String): String = restUrl("download", listOf("id" to id))

/** Rough plain text from the HTML biographies Last.fm provides. */
fun String.stripHtml(): String =
    replace(Regex("<a [^>]*>.*?</a>", RegexOption.DOT_MATCHES_ALL), "")
        .replace(Regex("<[^>]+>"), "")
        .replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'").replace("&lt;", "<").replace("&gt;", ">")
        .trim()

fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
