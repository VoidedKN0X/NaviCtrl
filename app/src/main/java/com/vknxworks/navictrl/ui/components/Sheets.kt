package com.vknxworks.navictrl.ui.components

import android.view.WindowManager
import androidx.compose.foundation.onFocusedBoundsChanged
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vknxworks.navictrl.AppContainer
import com.vknxworks.navictrl.container
import com.vknxworks.navictrl.data.api.Album
import com.vknxworks.navictrl.data.api.Playlist
import com.vknxworks.navictrl.data.api.Song
import com.vknxworks.navictrl.data.api.StarKind
import com.vknxworks.navictrl.data.api.album
import com.vknxworks.navictrl.data.api.coverArtUrl
import com.vknxworks.navictrl.data.api.createPlaylist
import com.vknxworks.navictrl.data.api.createShare
import com.vknxworks.navictrl.data.api.deletePlaylist
import com.vknxworks.navictrl.data.api.playlist
import com.vknxworks.navictrl.data.api.playlists
import com.vknxworks.navictrl.data.api.updatePlaylist
import com.vknxworks.navictrl.ui.nav.LocalNavigator
import com.vknxworks.navictrl.ui.theme.CtrlColors
import com.vknxworks.navictrl.ui.theme.CtrlShapes
import com.vknxworks.navictrl.ui.theme.CtrlType
import androidx.compose.material3.ButtonDefaults
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import com.vknxworks.navictrl.R
import com.vknxworks.navictrl.str
import androidx.compose.ui.res.pluralStringResource

data class SongAction(val label: String, val icon: ImageVector, val onClick: () -> Unit)

/** Runs a background task that outlives the sheet that started it, reporting failures as a toast. */
fun AppContainer.runTask(block: suspend () -> Unit) {
    appScope.launch(Dispatchers.Main) {
        runCatching { block() }.onFailure { Toast.makeText(context, it.friendlyMessage(), Toast.LENGTH_SHORT).show() }
    }
}

/** True for a server account: share links are made by the server, so music on this phone has none. */
fun AppContainer.canShare(): Boolean = sessions.active.value?.account?.isLocal == false

/** Opens Android's share sheet with [url]. Leaving the app for it doesn't count as leaving for the app lock. */
fun sendShareLink(context: android.content.Context, url: String, title: String?) {
    val send = android.content.Intent(android.content.Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(android.content.Intent.EXTRA_TEXT, url)
    if (!title.isNullOrBlank()) send.putExtra(android.content.Intent.EXTRA_SUBJECT, title)
    val chooser = android.content.Intent.createChooser(send, null)
    if (context !is android.app.Activity) chooser.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching {
        com.vknxworks.navictrl.ui.lock.AppLock.expectReturn()
        context.startActivity(chooser)
    }
}

/**
 * Makes a public link on the server to the album, playlist or songs in [ids] and hands it to Android's
 * share sheet. [title] becomes the link's description on the server.
 */
fun AppContainer.shareLink(context: android.content.Context, ids: List<String>, title: String) {
    if (ids.isEmpty()) return
    Toast.makeText(context, str(R.string.share_making), Toast.LENGTH_SHORT).show()
    runTask {
        val share = api.createShare(ids, title)
        if (share.url.isBlank()) throw com.vknxworks.navictrl.data.api.ApiException(str(R.string.share_failed))
        sendShareLink(context, share.url, title)
    }
}

@Composable
private fun SheetHeader(artUrl: String?, title: String, subtitle: String?) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(56.dp).clip(CtrlShapes.Control)) { ArtImage(artUrl, Modifier.fillMaxSize()) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = CtrlType.Mono, color = CtrlColors.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun ActionItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().topDivider(start = 24.dp, end = 24.dp).heightIn(min = 52.dp).clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = CtrlColors.Muted)
        Spacer(Modifier.width(20.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Format, bitrate and length, e.g. "FLAC  ·  1011 kbps  ·  3:42". */
private fun Song.techLine(): String = listOfNotNull(
    suffix?.uppercase(),
    bitRate?.takeIf { it > 0 }?.let { str(R.string.x_kbps, it) },
    duration?.takeIf { it > 0 }?.let { formatClock(it * 1000L) },
).joinToString("  ·  ")

/**
 * The five stars of a song's sheet: tap one to rate, tap the rating it has to take it away. The sheet stays
 * open; the server hears at once ([com.vknxworks.navictrl.data.library.RatingStore]).
 */
@Composable
private fun RatingRow(song: Song) {
    val c = LocalContext.current.container
    val ratings by c.ratings.overrides.collectAsStateWithLifecycle()
    val now = com.vknxworks.navictrl.data.library.RatingStore.of(ratings, song.id, song.userRating)
    val group = stringResource(R.string.rating)
    // 48 dp buttons whose 24 dp stars start in line with the artwork above (24 dp from the edge).
    Row(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 6.dp).semantics { contentDescription = group; isTraversalGroup = true },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (n in 1..5) {
            val label = if (n == now) stringResource(R.string.remove_the_rating) else stringResource(R.string.rate_x_of_5, n)
            IconButton(onClick = { c.ratings.set(song.id, com.vknxworks.navictrl.data.library.RatingStore.afterTap(now, n)) }) {
                Icon(
                    if (n <= now) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    label,
                    Modifier.size(24.dp),
                    tint = if (n <= now) CtrlColors.AccentText else CtrlColors.Muted,
                )
            }
        }
    }
}

@Composable
fun SongActionsSheet(song: Song, onDismiss: () -> Unit, extra: List<SongAction> = emptyList()) {
    val context = LocalContext.current
    val c = context.container
    val nav = LocalNavigator.current
    val stars by c.stars.overrides.collectAsStateWithLifecycle()
    val offline by c.downloads.completedIds.collectAsStateWithLifecycle()
    var addTo by remember { mutableStateOf(false) }
    if (addTo) {
        AddToPlaylistSheet(listOf(song), onDismiss = { addTo = false; onDismiss() })
        return
    }
    val starred = stars[song.id] ?: (song.starred != null)
    fun act(block: () -> Unit) { block(); onDismiss() }

    ModalBottomSheet(
        modifier = panelTop(),
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CtrlColors.Surface,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 8.dp)) {
            SheetHeader(
                c.api.coverArtUrl(song.coverArt, 160),
                song.title,
                listOf(song.subtitle(), song.techLine()).filter { it.isNotBlank() }.joinToString("\n"),
            )
            RatingRow(song)
            ActionItem(Icons.AutoMirrored.Filled.PlaylistPlay, stringResource(R.string.play_next)) { act { c.music.playNext(listOf(song)) } }
            ActionItem(Icons.AutoMirrored.Filled.QueueMusic, stringResource(R.string.add_to_queue)) { act { c.music.enqueue(listOf(song)) } }
            ActionItem(Icons.Filled.AutoAwesome, stringResource(R.string.start_a_mix_from_this_song)) { act { c.music.startMix(song) } }
            ActionItem(Icons.AutoMirrored.Filled.PlaylistAdd, stringResource(R.string.add_to_playlist)) { addTo = true }
            ActionItem(
                if (starred) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                if (starred) stringResource(R.string.remove_from_favourites) else stringResource(R.string.add_to_favourites),
            ) { act { c.stars.set(StarKind.SONG, song.id, !starred) } }
            if (song.id in offline) {
                ActionItem(Icons.Outlined.Delete, stringResource(R.string.remove_download)) { act { c.downloads.remove(listOf(song.id)) } }
            } else {
                ActionItem(Icons.Filled.Download, stringResource(R.string.download)) { act { c.downloads.enqueue(listOf(song)) } }
            }
            if (c.canShare()) ActionItem(Icons.Outlined.Share, stringResource(R.string.share_link)) { act { c.shareLink(context, listOf(song.id), listOfNotNull(song.title, song.artist).joinToString(" - ")) } }
            if (!song.albumId.isNullOrBlank()) ActionItem(Icons.Filled.Album, stringResource(R.string.go_to_album)) { act { nav.album(song.albumId) } }
            if (!song.artistId.isNullOrBlank()) ActionItem(Icons.Filled.Person, stringResource(R.string.go_to_artist)) { act { nav.artist(song.artistId) } }
            extra.forEach { a -> ActionItem(a.icon, a.label) { act(a.onClick) } }
        }
    }
}

@Composable
fun AlbumActionsSheet(album: Album, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val c = context.container
    val nav = LocalNavigator.current
    val stars by c.stars.overrides.collectAsStateWithLifecycle()
    var addTo by remember { mutableStateOf<List<Song>?>(null) }
    addTo?.let { songs ->
        AddToPlaylistSheet(songs, onDismiss = { addTo = null; onDismiss() })
        return
    }
    val starred = stars[album.id] ?: (album.starred != null)
    // Album lists don't include tracks, so fetch them when an action needs them.
    fun withSongs(block: (List<Song>) -> Unit) {
        onDismiss()
        c.runTask { block(album.song.ifEmpty { c.api.album(album.id).song }) }
    }

    ModalBottomSheet(
        modifier = panelTop(),
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CtrlColors.Surface,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 8.dp)) {
            SheetHeader(c.api.coverArtUrl(album.coverArt, 160), album.name, listOfNotNull(album.artist, album.year?.toString()).joinToString("  ·  "))
            ActionItem(Icons.Filled.PlayArrow, stringResource(R.string.play)) { withSongs { c.music.play(it) } }
            ActionItem(Icons.Filled.Shuffle, stringResource(R.string.shuffle)) { withSongs { c.music.shuffle(it) } }
            ActionItem(Icons.AutoMirrored.Filled.PlaylistPlay, stringResource(R.string.play_next)) { withSongs { c.music.playNext(it) } }
            ActionItem(Icons.AutoMirrored.Filled.QueueMusic, stringResource(R.string.add_to_queue)) { withSongs { c.music.enqueue(it) } }
            ActionItem(Icons.AutoMirrored.Filled.PlaylistAdd, stringResource(R.string.add_to_playlist)) {
                c.runTask { addTo = album.song.ifEmpty { c.api.album(album.id).song } }
            }
            ActionItem(
                if (starred) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                if (starred) stringResource(R.string.remove_from_favourites) else stringResource(R.string.add_to_favourites),
            ) { c.stars.set(StarKind.ALBUM, album.id, !starred); onDismiss() }
            ActionItem(Icons.Filled.Download, stringResource(R.string.download_album)) { withSongs { c.downloads.enqueue(it) } }
            if (c.canShare()) ActionItem(Icons.Outlined.Share, stringResource(R.string.share_link)) {
                onDismiss()
                c.shareLink(context, listOf(album.id), listOfNotNull(album.name, album.artist).joinToString(" - "))
            }
            if (!album.artistId.isNullOrBlank()) ActionItem(Icons.Filled.Person, stringResource(R.string.go_to_artist)) { onDismiss(); nav.artist(album.artistId) }
        }
    }
}

/** A playlist's menu in the Playlists tab: play it without opening it, or rename or delete it if it's yours. */
@Composable
fun PlaylistActionsSheet(pl: Playlist, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val c = context.container
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    if (renaming) {
        TextInputDialog(stringResource(R.string.rename_playlist), stringResource(R.string.name), stringResource(R.string.save), initial = pl.name, onDismiss = onDismiss) { name ->
            onDismiss()
            c.runTask {
                c.api.updatePlaylist(pl.id, name = name)
                c.playlistsChanged()
            }
        }
        return
    }
    if (deleting) {
        ConfirmDialog(stringResource(R.string.delete_x, pl.name), stringResource(R.string.the_songs_stay_in_your_library), stringResource(R.string.delete), onDismiss = onDismiss) {
            onDismiss()
            c.runTask {
                c.api.deletePlaylist(pl.id)
                c.playlistsChanged()
                Toast.makeText(context, str(R.string.deleted_x, pl.name), Toast.LENGTH_SHORT).show()
            }
        }
        return
    }
    val mine = pl.ownedBy(c.api.username)
    // The list of playlists doesn't include their songs, so fetch them when an action needs them.
    fun withSongs(block: (List<Song>) -> Unit) {
        onDismiss()
        c.runTask {
            val songs = c.api.playlist(pl.id).entry
            if (songs.isEmpty()) Toast.makeText(context, str(R.string.x_is_empty, pl.name), Toast.LENGTH_SHORT).show()
            else block(songs)
        }
    }

    ModalBottomSheet(
        modifier = panelTop(),
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CtrlColors.Surface,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 8.dp)) {
            SheetHeader(
                c.api.coverArtUrl(pl.coverArt, 160),
                pl.name,
                listOfNotNull(countLabel(pl.songCount, R.plurals.count_songs), formatLength(pl.duration)).joinToString("  ·  "),
            )
            ActionItem(Icons.Filled.PlayArrow, stringResource(R.string.play)) { withSongs { c.music.play(it) } }
            ActionItem(Icons.Filled.Shuffle, stringResource(R.string.shuffle)) { withSongs { c.music.shuffle(it) } }
            ActionItem(Icons.AutoMirrored.Filled.PlaylistPlay, stringResource(R.string.play_next)) { withSongs { c.music.playNext(it) } }
            ActionItem(Icons.AutoMirrored.Filled.QueueMusic, stringResource(R.string.add_to_queue)) { withSongs { c.music.enqueue(it) } }
            if (c.canShare()) ActionItem(Icons.Outlined.Share, stringResource(R.string.share_link)) {
                onDismiss()
                c.shareLink(context, listOf(pl.id), pl.name)
            }
            if (mine) {
                ActionItem(Icons.Filled.Edit, stringResource(R.string.rename)) { renaming = true }
                ActionItem(Icons.Outlined.Delete, stringResource(R.string.delete_playlist)) { deleting = true }
            }
        }
    }
}

/** Pick a playlist to add songs to, or make a new one. */
@Composable
fun AddToPlaylistSheet(songs: List<Song>, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val c = context.container
    // Only playlists songs can be added to: your own, and not smart or synced ones.
    val lists = rememberLoader("playlists-picker") { c.api.playlists().filter { it.songsEditableBy(c.api.username) } }
    // Song counts change as songs are added, so the list is fetched again each time it opens.
    LaunchedEffect(Unit) { if (lists.state is Load.Ok) lists.reload(silent = true) }
    var naming by remember { mutableStateOf(false) }
    val label = if (songs.size == 1) stringResource(R.string.quoted_x, songs.first().title) else pluralStringResource(R.plurals.count_songs, songs.size, songs.size)

    if (naming) {
        TextInputDialog(
            title = stringResource(R.string.new_playlist),
            label = stringResource(R.string.name),
            confirm = stringResource(R.string.create),
            onDismiss = { naming = false },
        ) { name ->
            naming = false
            onDismiss()
            c.runTask {
                c.api.createPlaylist(name, songs.map { it.id })
                c.playlistsChanged()
                Toast.makeText(context, str(R.string.created_x, name), Toast.LENGTH_SHORT).show()
            }
        }
    }

    ModalBottomSheet(modifier = panelTop(), onDismissRequest = onDismiss, containerColor = CtrlColors.Surface) {
        Text(stringResource(R.string.add_x_to, label), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
        ActionItem(Icons.Filled.Add, stringResource(R.string.new_playlist)) { naming = true }
        when (val s = lists.state) {
            is Load.Loading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = CtrlColors.AccentText) }
            is Load.Err -> Text(s.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(24.dp))
            is Load.Ok -> LazyColumn(Modifier.navigationBarsPadding(), contentPadding = PaddingValues(bottom = 16.dp)) {
                items(s.value, key = { it.id }) { p ->
                    PlaylistPickRow(p) {
                        onDismiss()
                        c.runTask {
                            c.api.updatePlaylist(p.id, add = songs.map { it.id })
                            c.playlistsChanged()
                            Toast.makeText(context, str(R.string.added_to_x, p.name), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistPickRow(p: Playlist, onClick: () -> Unit) {
    val c = LocalContext.current.container
    Row(
        Modifier.fillMaxWidth().topDivider(start = 24.dp, end = 24.dp).clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(CtrlShapes.Art)) {
            ArtImage(c.api.coverArtUrl(p.coverArt, 160), Modifier.fillMaxSize(), placeholderIcon = Icons.AutoMirrored.Filled.QueueMusic)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(p.name, style = MaterialTheme.typography.bodyLarge, maxLines = linesAt(1), overflow = TextOverflow.Ellipsis)
            Text(countLabel(p.songCount, R.plurals.count_songs), style = CtrlType.Mono, color = CtrlColors.Muted)
        }
    }
}

@Composable
fun TextInputDialog(
    title: String,
    label: String,
    confirm: String,
    initial: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    CtrlAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                text, { text = it },
                label = { Text(label) },
                singleLine = true,
                shape = CtrlFieldShape,
                colors = ctrlTextFieldColors(container = CtrlColors.Raised),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text.trim()) }, enabled = text.isNotBlank(), colors = ButtonDefaults.textButtonColors(contentColor = CtrlColors.AccentText)) { Text(confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss, colors = ButtonDefaults.textButtonColors(contentColor = CtrlColors.Muted)) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
fun ConfirmDialog(title: String, body: String, confirm: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    // A confirmation of something that can't be undone: no other app's floating window over it.
    com.vknxworks.navictrl.ui.lock.ShieldScreen(sensitiveData = false)
    CtrlAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(body, Modifier.verticalScroll(rememberScrollState()), style = MaterialTheme.typography.bodyMedium, color = CtrlColors.Muted) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm, color = CtrlColors.Error) } },
        dismissButton = { TextButton(onClick = onDismiss, colors = ButtonDefaults.textButtonColors(contentColor = CtrlColors.Muted)) { Text(stringResource(R.string.cancel)) } },
    )
}

/** The window of every question. */
@Composable
fun CtrlAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
) {
    // In a low window (a phone on its side) or with large text, icon, title and text scroll together: with large text the title alone left no room for the text.
    val low = with(LocalDensity.current) { fontScale >= 1.3f || LocalWindowInfo.current.containerSize.height.toDp() < 480.dp }
    // On its side with the keyboard open there is room for the field or for the buttons, not for both: the buttons then come after the field.
    var keysOpen by remember { mutableStateOf(false) }
    val tight = keysOpen && with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() < 480.dp }
    val buttons = @Composable {
        // Under each other when they don't fit beside each other. Material's own row lets a button of two lines touch the next.
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), itemVerticalAlignment = Alignment.CenterVertically) {
            dismissButton()
            confirmButton()
        }
    }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            KeyboardRoom { keysOpen = it }
            if (!tight) buttons()
        },
        title = title.takeUnless { low },
        text = { AllScrolls(null, title.takeIf { low }, text, scrolls = low, if (tight) buttons else null) },
        shape = CtrlShapes.Hero,
        containerColor = CtrlColors.Surface,
        modifier = (if (low) Modifier.padding(horizontal = 16.dp) else Modifier).ctrlDialogBorder(),
        // Wider on a low screen: more of the text is in sight, and a button's words stay together.
        properties = DialogProperties(usePlatformDefaultWidth = !low),
    )
}

/**
 * With the keyboard open, a question keeps to the room above it: Android only moved it up as far as the field, and the
 * buttons stayed behind the keyboard. Android works out the place of a small window again only when it's asked to.
 */
@Composable
private fun KeyboardRoom(onChange: (Boolean) -> Unit) {
    val view = LocalView.current
    val window = (view.parent as? DialogWindowProvider)?.window ?: return
    @Suppress("DEPRECATION")
    SideEffect { window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE) }
    DisposableEffect(window) {
        var open = false
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { v, insets ->
            val now = insets.isVisible(WindowInsetsCompat.Type.ime())
            if (now != open) {
                open = now
                onChange(now)
                v.post { if (v.isAttachedToWindow) window.attributes = window.attributes }
            }
            ViewCompat.onApplyWindowInsets(v, insets)
        }
        onDispose { ViewCompat.setOnApplyWindowInsetsListener(window.decorView, null) }
    }
}

/** Icon, title, text and, on its side with the keyboard open, the buttons in one scrolling part. The text keeps its place here in every case: moved elsewhere, its field would lose the focus. */
@Composable
private fun AllScrolls(icon: (@Composable () -> Unit)?, title: (@Composable () -> Unit)?, text: (@Composable () -> Unit)?, scrolls: Boolean, buttons: (@Composable () -> Unit)?) {
    val scroll = rememberScrollState()
    val tight = buttons != null
    val density = LocalDensity.current
    val view = LocalView.current
    val frame = remember { android.graphics.Rect() }
    var inside by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // Where the field with the focus stands in the scrolling part, from its top.
    var field by remember { mutableStateOf<IntRange?>(null) }
    LaunchedEffect(tight, field, scroll.viewportSize) {
        val f = field ?: return@LaunchedEffect
        if (!tight) return@LaunchedEffect
        val margin = with(density) { 8.dp.roundToPx() }
        val room = scroll.viewportSize
        // Android moves the field itself as the keyboard comes up, not always far enough, and that ends a movement of this one:
        // it looks each time things have come to rest, until the field was in sight twice.
        var seen = 0
        while (seen < 2) {
            delay(120)
            snapshotFlow { scroll.isScrollInProgress }.first { !it }
            val top = f.first - margin
            val end = f.last + margin
            val to = when {
                end - top > room -> scroll.value.coerceIn(top, end - room)
                top < scroll.value -> top
                end - room > scroll.value -> end - room
                else -> scroll.value
            }.coerceIn(0, scroll.maxValue)
            if (to == scroll.value) seen++ else {
                seen = 0
                try { scroll.animateScrollTo(to) } catch (e: CancellationException) { currentCoroutineContext().ensureActive() }
            }
        }
    }
    Column(
        // Android measures a small window twice, first as if there were no keyboard: then everything fits, and what was scrolled jumped back to the top.
        // So this never takes more than the part of the window above the keyboard leaves (24 dp above, and 24 dp each under the text and at the end).
        // Without buttons under the text, the 24 dp there are the field's.
        (if (tight) Modifier.layout { m, c ->
            val gap = 24.dp.roundToPx()
            view.getWindowVisibleDisplayFrame(frame)
            val most = minOf(c.maxHeight, frame.height() - 3 * gap).coerceAtLeast(gap)
            val p = m.measure(c.copy(minHeight = 0, maxHeight = most + gap))
            layout(p.width, minOf(p.height, most)) { p.place(0, 0) }
        } else Modifier)
            .onFocusedBoundsChanged { at ->
                val here = inside
                field = if (at == null || here == null || !at.isAttached || !here.isAttached) null else here.localPositionOf(at, Offset.Zero).y.toInt().let { it..(it + at.size.height) }
            }
            .then(if (scrolls) Modifier.verticalScroll(scroll) else Modifier)
            .onPlaced { inside = it },
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = if (icon != null) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        icon?.let { CompositionLocalProvider(LocalContentColor provides CtrlColors.AccentText, it) }
        title?.let { CompositionLocalProvider(LocalContentColor provides CtrlColors.Text) { ProvideTextStyle(MaterialTheme.typography.headlineSmall, it) } }
        // A part of the text that scrolls by itself needs a limit here. A list longer than this one scrolls by itself.
        Box(if (scrolls) Modifier.heightIn(max = 4000.dp) else Modifier) { text?.invoke() }
        buttons?.let { Box(Modifier.align(Alignment.End)) { it() } }
    }
}
