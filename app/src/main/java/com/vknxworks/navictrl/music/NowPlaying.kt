package com.vknxworks.navictrl.music
import com.vknxworks.navictrl.ui.components.linesAt
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import com.vknxworks.navictrl.ui.common.rememberOnScreen
import com.vknxworks.navictrl.ui.components.panelTop
import com.vknxworks.navictrl.ui.theme.secretTaps
import com.vknxworks.navictrl.ui.theme.EggKind
import com.vknxworks.navictrl.ui.theme.rememberEgg

import com.vknxworks.navictrl.ui.theme.pulseBackground
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.Subject
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.ClearAll
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import androidx.media3.common.Player
import com.vknxworks.navictrl.MainActivity
import com.vknxworks.navictrl.container
import com.vknxworks.navictrl.data.api.StarKind
import com.vknxworks.navictrl.data.api.coverArtUrl
import com.vknxworks.navictrl.data.api.LyricLine
import com.vknxworks.navictrl.data.api.Lyrics
import com.vknxworks.navictrl.data.api.LyricsSource
import com.vknxworks.navictrl.ui.components.ErrorView
import com.vknxworks.navictrl.ui.components.friendlyMessage
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.PaddingValues
import android.os.SystemClock
import kotlin.coroutines.cancellation.CancellationException
import com.vknxworks.navictrl.ui.components.ArtImage
import com.vknxworks.navictrl.ui.components.Load
import com.vknxworks.navictrl.ui.components.MessageView
import com.vknxworks.navictrl.ui.components.SeekBar
import com.vknxworks.navictrl.ui.components.SongAction
import com.vknxworks.navictrl.ui.components.SongActionsSheet
import com.vknxworks.navictrl.ui.components.formatClock
import com.vknxworks.navictrl.ui.components.CtrlGhostButton
import com.vknxworks.navictrl.ui.components.CtrlLabel
import com.vknxworks.navictrl.ui.components.CtrlSquareButton
import com.vknxworks.navictrl.ui.components.topDivider
import androidx.compose.ui.draw.drawBehind
import com.vknxworks.navictrl.ui.theme.CtrlColors
import com.vknxworks.navictrl.ui.theme.islandBar
import com.vknxworks.navictrl.ui.theme.CtrlShapes
import com.vknxworks.navictrl.ui.theme.CtrlType
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.Subject
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Devices
import com.vknxworks.navictrl.ui.nav.LocalNavigator
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import com.vknxworks.navictrl.R
import com.vknxworks.navictrl.str
import androidx.compose.ui.res.pluralStringResource

/** Floating card above the bottom bar while music plays. */
@Composable
fun MiniPlayer(onOpen: () -> Unit) {
    val context = LocalContext.current
    val c = context.container
    val music = c.music
    // Everything but the position: that changes twice a second while music plays, and this bar is on screen on
    // every tab. Only the thin progress line below ([MiniProgress]) follows the position.
    val steady = remember(music) { music.state.map { it.copy(positionMs = 0, bufferedMs = 0) }.distinctUntilChanged() }
    val s by steady.collectAsStateWithLifecycle(initialValue = music.state.value.copy(positionMs = 0, bufferedMs = 0))
    LaunchedEffect(Unit) { music.connect() }
    LaunchedEffect(s.hasMedia) { if (s.hasMedia) (context as? MainActivity)?.ensureNotificationPermission() }
    val song = s.current ?: return
    val art = c.api.coverArtUrl(song.coverArt, 300)
    val shape = CtrlShapes.Card
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape),
    ) {
        // The same blur as the tab bar, as a layer behind the contents: the contents (the progress line moves twice a
        // second) have a layer of their own, so the blur is drawn again only when the page under it changes.
        Box(Modifier.matchParentSize().graphicsLayer().islandBar(shape))
        Row(
            Modifier.fillMaxWidth().graphicsLayer().clickable(onClick = onOpen).padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(44.dp).clip(CtrlShapes.Art)) {
                ArtImage(art, Modifier.fillMaxSize(), placeholderIcon = if (song.isRadio) Icons.Outlined.Radio else Icons.Outlined.MusicNote)
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(song.title, style = MaterialTheme.typography.titleSmall, color = CtrlColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (song.isRadio) song.artist ?: stringResource(R.string.radio_live) else song.artist.orEmpty(), style = MaterialTheme.typography.bodySmall, color = CtrlColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (s.buffering) {
                Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = CtrlColors.AccentText) }
            } else {
                CtrlSquareButton(
                    if (s.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    if (s.isPlaying) stringResource(R.string.pause) else stringResource(R.string.play),
                    onClick = { music.togglePlay() },
                    active = true,
                )
            }
            // A station has no next song and no progress.
            if (!song.isRadio || s.queue.size > 1) {
                Spacer(Modifier.width(4.dp))
                CtrlGhostButton(Icons.Filled.SkipNext, stringResource(R.string.next_song), onClick = { music.next() }, size = 44.dp, tint = CtrlColors.Text)
            }
        }
        if (!song.isRadio) MiniProgress(music, Modifier.align(Alignment.BottomStart))
    }
}

/** The thin progress line along the bottom of the mini player; the only part of it that follows the position. */
@Composable
private fun MiniProgress(music: MusicController, modifier: Modifier = Modifier) {
    val state = music.state.collectAsStateWithLifecycle()
    val accent = CtrlColors.Accent
    Box(
        modifier.padding(horizontal = 18.dp, vertical = 4.dp).fillMaxWidth().height(2.dp).graphicsLayer()
            .clip(CtrlShapes.Dot).background(CtrlColors.ProgressTrack)
            // Read while drawing: a step of the position draws this line again and lays nothing out.
            .drawBehind {
                val s = state.value
                val p = if (s.durationMs > 0) (s.positionMs.toFloat() / s.durationMs).coerceIn(0f, 1f) else 0f
                drawRect(accent, size = androidx.compose.ui.geometry.Size(size.width * p, size.height))
            },
    )
}

@Composable
fun NowPlayingScreen() {
    val context = LocalContext.current
    val c = context.container
    val music = c.music
    val nav = LocalNavigator.current
    // Everything but the position, as in the mini player: the position changes twice a second while music plays,
    // and only the seek bar with its times ([SeekSection]) and the lyrics follow it. The rest of this screen
    // (artwork, titles, buttons, the queue) is no longer composed again for every step.
    val steady = remember(music) { music.state.map { it.copy(positionMs = 0, bufferedMs = 0) }.distinctUntilChanged() }
    val s by steady.collectAsStateWithLifecycle(initialValue = music.state.value.copy(positionMs = 0, bufferedMs = 0))
    val stars by c.stars.overrides.collectAsStateWithLifecycle()
    var panel by rememberSaveable { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }
    var sleepSheet by remember { mutableStateOf(false) }
    val song = s.current
    val art = song?.let { c.api.coverArtUrl(it.coverArt, 1200) }

    if (song == null) {
        MessageView(Icons.Outlined.MusicNote, stringResource(R.string.nothing_playing), stringResource(R.string.play_a_song_an_album_or))
        return
    }
    val starred = stars[song.id] ?: (song.starred != null)
    // A station on its own: nothing to skip to, shuffle or repeat.
    val alone = song.isRadio && s.queue.size < 2

    BoxWithConstraints(Modifier.fillMaxSize().pulseBackground()) {
        val wide = maxWidth > maxHeight && maxWidth >= 600.dp
        // A phone on its side: no height for a large cover, so a small one stands before the title and the page scrolls.
        val low = maxHeight < 480.dp
        val player: @Composable (Modifier) -> Unit = { mod ->
            Column(
                mod.then(if (low) Modifier.verticalScroll(rememberScrollState()) else Modifier).statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    CtrlSquareButton(Icons.Filled.KeyboardArrowDown, stringResource(R.string.close), onClick = nav::back)
                    Column(Modifier.weight(1f).padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CtrlLabel(stringResource(if (song.isRadio) R.string.radio_station else if (s.endless) R.string.endless_queue else R.string.playing_from))
                        Text(
                            listOfNotNull(song.album?.takeIf { it.isNotBlank() }, song.suffix?.uppercase()).joinToString(" · ").uppercase(),
                            style = CtrlType.Label,
                            color = CtrlColors.Text,
                            textAlign = TextAlign.Center,
                            maxLines = linesAt(1),
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable(enabled = !song.albumId.isNullOrBlank()) { nav.album(song.albumId) },
                        )
                    }
                    // A song's menu (rating, playlists, download) says nothing about a station: only stopping it does.
                    if (song.isRadio) CtrlSquareButton(Icons.Filled.Stop, stringResource(R.string.radio_stop), onClick = { music.stop(); nav.back() })
                    else CtrlSquareButton(Icons.Filled.MoreVert, stringResource(R.string.more), onClick = { menu = true })
                }
                Column(if (low) Modifier else Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(if (low) 16.dp else 24.dp))
                    if (!low) {
                        // Easter egg: tap the artwork 7 times and it turns into a spinning record.
                        var vinyl by rememberSaveable { mutableStateOf(false) }
                        val vinylEgg = rememberEgg()
                        val vinylText = stringResource(R.string.egg_vinyl)
                        // Only while the record turns: an endless animation asks for every frame, seen or not.
                        val spin = if (vinyl && s.isPlaying) rememberInfiniteTransition(label = "vinyl").animateFloat(
                            0f, 360f, infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "spin",
                        ) else null
                        val artShape = if (vinyl) CircleShape else RoundedCornerShape(28.dp)
                        Box(
                            // As large as the buttons below leave room for: they must never be pushed off the page.
                            Modifier.weight(1f, fill = false).widthIn(max = 440.dp).aspectRatio(1f)
                                .graphicsLayer { spin?.let { rotationZ = it.value } }
                                .clip(artShape)
                                .background(CtrlColors.Surface)
                                .border(1.dp, CtrlColors.Outline, artShape)
                                .secretTaps { vinyl = !vinyl; if (vinyl) vinylEgg.fire(vinylText, EggKind.Note) }
                                .clickable(enabled = !song.albumId.isNullOrBlank()) { nav.album(song.albumId) },
                            contentAlignment = Alignment.Center,
                        ) {
                            ArtImage(art, Modifier.fillMaxSize(), placeholderIcon = if (song.isRadio) Icons.Outlined.Radio else Icons.Outlined.MusicNote)
                            if (vinyl) Box(Modifier.size(34.dp).clip(CircleShape).background(CtrlColors.Background).border(6.dp, CtrlColors.Surface, CircleShape))
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                    Row(Modifier.widthIn(max = 440.dp).fillMaxWidth(), verticalAlignment = if (low) Alignment.CenterVertically else Alignment.Bottom) {
                        if (low) {
                            ArtImage(art, Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)), placeholderIcon = if (song.isRadio) Icons.Outlined.Radio else Icons.Outlined.MusicNote)
                            Spacer(Modifier.width(16.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(song.title, style = MaterialTheme.typography.headlineMedium, color = CtrlColors.Text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                listOfNotNull(song.artist?.takeIf { it.isNotBlank() }, song.album?.takeIf { it.isNotBlank() }).joinToString(" — "),
                                style = MaterialTheme.typography.bodyLarge,
                                color = CtrlColors.Muted,
                                maxLines = linesAt(1),
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable(enabled = !song.artistId.isNullOrBlank()) { nav.artist(song.artistId) },
                            )
                        }
                        if (!song.isRadio) CtrlGhostButton(
                            if (starred) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            if (starred) stringResource(R.string.remove_from_favourites) else stringResource(R.string.add_to_favourites),
                            onClick = { c.stars.set(StarKind.SONG, song.id, !starred) },
                            size = 44.dp,
                            tint = if (starred) CtrlColors.AccentText else CtrlColors.Muted,
                            iconSize = 22.dp,
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    if (song.isRadio) LiveLine(Modifier.widthIn(max = 440.dp).fillMaxWidth())
                    else SeekSection(music, waveSeed = song.id.hashCode(), modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth())
                    Spacer(Modifier.height(20.dp))
                    Row(
                        Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (alone) Arrangement.Center else Arrangement.SpaceBetween,
                    ) {
                        if (!alone) CtrlGhostButton(
                            Icons.Filled.Shuffle,
                            stringResource(R.string.shuffle),
                            onClick = { music.toggleShuffle() },
                            tint = if (s.shuffle) CtrlColors.AccentText else CtrlColors.Muted,
                        )
                        if (!alone) CtrlSquareButton(
                            Icons.Filled.SkipPrevious,
                            stringResource(R.string.previous),
                            onClick = { music.previous() },
                            size = 56.dp,
                            shape = RoundedCornerShape(18.dp),
                            iconSize = 24.dp,
                        )
                        Box(
                            Modifier.size(88.dp).clip(RoundedCornerShape(30.dp)).background(CtrlColors.Accent).clickable(role = Role.Button) { music.togglePlay() },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (s.buffering && !s.isPlaying) {
                                CircularProgressIndicator(Modifier.size(32.dp), color = CtrlColors.OnAccent, strokeWidth = 3.dp)
                            } else {
                                Icon(
                                    if (s.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    if (s.isPlaying) stringResource(R.string.pause) else stringResource(R.string.play),
                                    Modifier.size(36.dp),
                                    tint = CtrlColors.OnAccent,
                                )
                            }
                        }
                        if (!alone) CtrlSquareButton(
                            Icons.Filled.SkipNext,
                            stringResource(R.string.next),
                            onClick = { music.next() },
                            size = 56.dp,
                            shape = RoundedCornerShape(18.dp),
                            iconSize = 24.dp,
                        )
                        if (!alone) CtrlGhostButton(
                            if (s.repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                            stringResource(R.string.repeat),
                            onClick = { music.cycleRepeat() },
                            tint = if (s.repeatMode != Player.REPEAT_MODE_OFF) CtrlColors.AccentText else CtrlColors.Muted,
                        )
                    }
                }
                if (!wide) {
                    FlowRow(
                        Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 16.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!song.isRadio) PanelButton(Icons.AutoMirrored.Outlined.Subject, stringResource(R.string.lyrics)) { panel = "lyrics" }
                        if (!alone) PanelButton(Icons.AutoMirrored.Outlined.QueueMusic, stringResource(R.string.up_next)) { panel = "queue" }
                        SleepButton(s) { sleepSheet = true }
                    }
                }
            }
        }
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                player(Modifier.weight(1f).fillMaxSize())
                Column(Modifier.weight(1f).fillMaxSize().statusBarsPadding()) {
                    FlowRow(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PanelButton(Icons.AutoMirrored.Outlined.QueueMusic, stringResource(R.string.up_next), selected = panel != "lyrics") { panel = "queue" }
                        if (!song.isRadio) PanelButton(Icons.AutoMirrored.Outlined.Subject, stringResource(R.string.lyrics), selected = panel == "lyrics") { panel = "lyrics" }
                        SleepButton(s) { sleepSheet = true }
                    }
                    if (panel == "lyrics" && !song.isRadio) LyricsView(s) else QueueList(s)
                }
            }
        } else {
            player(Modifier.fillMaxSize())
        }
    }

    if (!isWideScreen(context) && panel != null) {
        ModalBottomSheet(modifier = panelTop(), onDismissRequest = { panel = null }, containerColor = CtrlColors.Surface) {
            Box(Modifier.fillMaxWidth().height(560.dp)) {
                if (panel == "lyrics" && !song.isRadio) LyricsView(s) else QueueList(s)
            }
        }
    }
    if (sleepSheet) SleepSheet(s) { sleepSheet = false }
    if (menu) {
        SongActionsSheet(
            song,
            onDismiss = { menu = false },
            extra = listOf(
                SongAction(stringResource(R.string.queue_sync_resume), Icons.Outlined.Devices) { music.resumeFromOtherDevice() },
                SongAction(stringResource(R.string.stop_and_clear_the_queue), Icons.Filled.Stop) { music.stop(); nav.back() },
            ),
        )
    }
}

/** In place of the seek bar while a station plays: it is live, there is nothing to seek in. */
@Composable
private fun LiveLine(modifier: Modifier = Modifier) {
    Row(modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(CtrlColors.Accent))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.radio_live), style = CtrlType.Mono, color = CtrlColors.AccentText)
    }
}

/** The seek bar and the two times under it: the part of the player that follows the position. */
@Composable
private fun SeekSection(music: MusicController, waveSeed: Int, modifier: Modifier = Modifier) {
    val s by music.state.collectAsStateWithLifecycle()
    var scrub by remember { mutableStateOf<Long?>(null) }
    Column(modifier) {
        SeekBar(
            positionMs = scrub ?: s.positionMs,
            durationMs = s.durationMs,
            bufferedMs = s.bufferedMs,
            onScrub = { scrub = it },
            onSeek = { music.seekTo(it); scrub = null },
            wave = true,
            waveSeed = waveSeed,
        )
        Row(Modifier.fillMaxWidth()) {
            Text(formatClock(scrub ?: s.positionMs), style = CtrlType.Mono, color = CtrlColors.Muted)
            Spacer(Modifier.weight(1f))
            Text(formatClock(s.durationMs), style = CtrlType.Mono, color = CtrlColors.Muted)
        }
    }
}

/**
 * Goes up every second while a timed sleep is set. "x min left" counts down by itself, and the screen is no
 * longer composed again twice a second by the position, so the two places that show it look at the clock again
 * with this.
 */
@Composable
private fun sleepTick(s: MusicState): androidx.compose.runtime.State<Int> {
    val timed = s.sleepAtMs != null
    val onScreen = rememberOnScreen()
    return produceState(0, timed) {
        if (timed) while (true) { kotlinx.coroutines.delay(1_000); onScreen(); value++ }
    }
}

/** The sleep button under the player: "Sleep", or what's left of the timer. */
@Composable
private fun SleepButton(s: MusicState, onClick: () -> Unit) {
    val tick by sleepTick(s)
    val label = remember(s.sleepAtMs, s.sleepAtEndOfTrack, tick) { sleepLabel(s) }
    PanelButton(Icons.Outlined.Bedtime, label ?: stringResource(R.string.sleep), selected = label != null, onClick = onClick)
}

/** The line at the top of the sleep sheet saying when the music pauses; nothing when no sleep is set. */
@Composable
private fun SleepRemaining(s: MusicState) {
    val tick by sleepTick(s)
    val label = remember(s.sleepAtMs, s.sleepAtEndOfTrack, tick) { sleepLabel(s) } ?: return
    Text(stringResource(R.string.pausing_x, label), style = MaterialTheme.typography.bodyMedium, color = CtrlColors.AccentText, modifier = Modifier.padding(horizontal = 24.dp))
}

private fun sleepLabel(s: MusicState): String? = when {
    s.sleepAtEndOfTrack -> str(R.string.after_this_song)
    s.sleepAtMs != null -> {
        val min = ((s.sleepAtMs - System.currentTimeMillis()) / 60_000L).coerceAtLeast(0) + 1
        str(R.string.x_min_left, min)
    }
    else -> null
}

/** Wide layouts show the queue and lyrics beside the player instead of in a sheet. */
private fun isWideScreen(context: android.content.Context): Boolean {
    val cfg = context.resources.configuration
    return cfg.screenWidthDp > cfg.screenHeightDp && cfg.screenWidthDp >= 600
}

@Composable
private fun PanelButton(icon: ImageVector, label: String, selected: Boolean = false, onClick: () -> Unit) {
    val shape = CtrlShapes.Control
    Row(
        Modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(if (selected) CtrlColors.Accent else CtrlColors.Surface)
            .border(1.dp, if (selected) CtrlColors.Accent else CtrlColors.ControlOutline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(18.dp), tint = if (selected) CtrlColors.OnAccent else CtrlColors.Text)
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) CtrlColors.OnAccent else CtrlColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SleepSheet(s: MusicState, onDismiss: () -> Unit) {
    val music = LocalContext.current.container.music
    ModalBottomSheet(modifier = panelTop(), onDismissRequest = onDismiss, containerColor = CtrlColors.Surface) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(stringResource(R.string.sleep_timer), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
            SleepRemaining(s)
            listOf(5, 10, 15, 30, 45, 60, 90).forEach { m ->
                SheetOption(pluralStringResource(R.plurals.x_minutes, m, m)) { music.sleepIn(m); onDismiss() }
            }
            if (s.current?.isRadio != true) SheetOption(stringResource(R.string.at_the_end_of_this_song)) { music.sleepAtEndOfTrack(); onDismiss() }
            if (sleepLabel(s) != null) SheetOption(stringResource(R.string.turn_off), color = MaterialTheme.colorScheme.error) { music.cancelSleep(); onDismiss() }
        }
    }
}

@Composable
private fun SheetOption(label: String, color: Color = MaterialTheme.colorScheme.onSurface, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.bodyLarge,
        color = color,
        modifier = Modifier.fillMaxWidth().topDivider(start = 24.dp, end = 24.dp).clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 15.dp),
    )
}

private val QueueRowHeight = 64.dp

/** Up next. Drag the handle to reorder; the cross removes a song. */
@Composable
private fun QueueList(s: MusicState) {
    val c = LocalContext.current.container
    val music = c.music
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (s.index - 1).coerceAtLeast(0))
    val rowPx = with(LocalDensity.current) { QueueRowHeight.toPx() }
    var dragFrom by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val target = dragFrom?.let { (it + (dragOffset / rowPx).roundToInt()).coerceIn(0, s.queue.lastIndex) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.up_next), style = MaterialTheme.typography.titleLarge)
                val left = (s.queue.size - s.index - 1).coerceAtLeast(0)
                Text(
                    if (s.endless) stringResource(R.string.x_queued_more_on_the_way, left) else pluralStringResource(R.plurals.count_songs, left, left),
                    style = CtrlType.Mono,
                    color = CtrlColors.Muted,
                )
            }
            if (s.endless) Icon(Icons.Filled.AllInclusive, stringResource(R.string.endless), tint = CtrlColors.AccentText, modifier = Modifier.padding(end = 8.dp))
            TextButton(onClick = { music.clearUpNext() }, colors = ButtonDefaults.textButtonColors(contentColor = CtrlColors.AccentText)) {
                Icon(Icons.Outlined.ClearAll, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.clear))
            }
        }
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            itemsIndexed(s.queue, key = { i, e -> "$i-${e.id}" }) { i, e ->
                val current = i == s.index
                val dragging = i == dragFrom
                val shift = when {
                    dragFrom == null || target == null || dragging -> 0f
                    target > dragFrom!! && i in (dragFrom!! + 1)..target -> -rowPx
                    target < dragFrom!! && i in target until dragFrom!! -> rowPx
                    else -> 0f
                }
                Row(
                    Modifier
                        .zIndex(if (dragging) 1f else 0f)
                        .graphicsLayer { translationY = if (dragging) dragOffset else shift }
                        .fillMaxWidth()
                        .topDivider(start = 0.dp, end = 0.dp)
                        .height(QueueRowHeight)
                        .background(
                            when {
                                dragging -> CtrlColors.Raised
                                current -> CtrlColors.Accent.copy(alpha = 0.10f)
                                else -> Color.Transparent
                            }
                        )
                        .clickable { music.skipTo(i) }
                        .padding(start = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(44.dp).pointerInput(i, s.queue.size) {
                            detectDragGestures(
                                onDragStart = { dragFrom = i; dragOffset = 0f },
                                onDragEnd = {
                                    // Read the live drag state here; values captured at composition would be stale.
                                    val from = dragFrom
                                    val to = from?.let { (it + (dragOffset / rowPx).roundToInt()).coerceIn(0, s.queue.lastIndex) }
                                    dragFrom = null
                                    dragOffset = 0f
                                    if (from != null && to != null && from != to) music.move(from, to)
                                },
                                onDragCancel = { dragFrom = null; dragOffset = 0f },
                                onDrag = { change, amount -> change.consume(); dragOffset += amount.y },
                            )
                        },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.DragHandle, stringResource(R.string.drag_to_reorder), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    Box(Modifier.size(44.dp).clip(CtrlShapes.Art)) {
                        ArtImage(c.api.coverArtUrl(e.coverArt, 160), Modifier.fillMaxSize())
                        if (current) {
                            Box(Modifier.fillMaxSize().background(CtrlColors.Background.copy(alpha = 0.6f)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.GraphicEq, stringResource(R.string.playing), tint = CtrlColors.AccentText)
                            }
                        }
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(
                            e.title,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (current) CtrlColors.AccentText else MaterialTheme.colorScheme.onSurface,
                            maxLines = linesAt(1),
                            overflow = TextOverflow.Ellipsis,
                        )
                        e.artist?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = linesAt(1), overflow = TextOverflow.Ellipsis) }
                    }
                    if (!current) {
                        IconButton(onClick = { music.removeAt(i) }) { Icon(Icons.Filled.Close, stringResource(R.string.remove_from_queue), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricsView(s: MusicState) {
    val c = LocalContext.current.container
    val song = s.current ?: return
    val settings by c.settings.settings.collectAsStateWithLifecycle()
    // Goes up with "Search again", which skips the cache.
    var searches by remember(song.id) { mutableIntStateOf(0) }
    val load by produceState<Load<Lyrics?>>(Load.Loading, song.id, searches) {
        value = Load.Loading
        value = try {
            Load.Ok(c.lyrics.lyrics(song, refresh = searches > 0))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Load.Err(e.friendlyMessage())
        }
    }
    val lyrics = when (val l = load) { is Load.Ok -> l.value; else -> null }
    val session by c.sessions.active.collectAsStateWithLifecycle()
    val local = session?.account?.isLocal == true

    Column(Modifier.fillMaxSize()) {
        // The button goes under the title where both don't fit beside each other: large text broke "Songte|xt".
        FlowRow(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(stringResource(R.string.lyrics), style = MaterialTheme.typography.titleLarge)
                lyrics?.let {
                    Text(
                        stringResource(if (it.source == LyricsSource.LRCLIB) R.string.lyrics_from_lrclib else R.string.lyrics_from_server),
                        style = CtrlType.Mono,
                        color = CtrlColors.Muted,
                    )
                }
            }
            if (load !is Load.Loading) {
                TextButton(onClick = { searches++ }, colors = ButtonDefaults.textButtonColors(contentColor = CtrlColors.AccentText)) {
                    Icon(Icons.Outlined.Refresh, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.lyrics_search_again))
                }
            }
        }
        when {
            load is Load.Loading -> MessageView(Icons.Outlined.MusicNote, stringResource(R.string.looking_for_lyrics))
            load is Load.Err -> ErrorView((load as Load.Err).message, Modifier.weight(1f)) { searches++ }
            lyrics?.instrumental == true -> MessageView(Icons.Outlined.MusicNote, stringResource(R.string.lyrics_instrumental), stringResource(R.string.lyrics_instrumental_body))
            lyrics == null || lyrics.lines.isEmpty() -> MessageView(
                Icons.Outlined.MusicNote,
                stringResource(R.string.no_lyrics_for_this_song),
                stringResource(if (settings.lyricsOnline && !local) R.string.lyrics_none_online else R.string.navidrome_reads_lyrics_from_the_files),
            )
            else -> SyncedLyricLines(lyrics, c.music)
        }
    }
}

/**
 * The lines of [lyrics]. Synced lyrics follow playback: the current line is highlighted and kept
 * about a third of the way down (unless you scrolled in the last few seconds), and tapping a line
 * jumps there. Plain lyrics just scroll.
 */
@Composable
private fun SyncedLyricLines(lyrics: Lyrics, music: MusicController) {
    // Only the line being sung matters here: it changes every few seconds, the position twice a second.
    val line = remember(music, lyrics) {
        music.state.map { if (lyrics.synced) currentLyricIndex(lyrics.lines, it.positionMs) else -1 }.distinctUntilChanged()
    }
    val currentIndex by line.collectAsStateWithLifecycle(
        initialValue = if (lyrics.synced) currentLyricIndex(lyrics.lines, music.state.value.positionMs) else -1,
    )
    LyricLines(lyrics, currentIndex) { music.seekTo(it) }
}

@Composable
private fun LyricLines(lyrics: Lyrics, currentIndex: Int, onSeek: (Long) -> Unit) {
    val listState = rememberLazyListState()
    var userScrollAt by remember { mutableLongStateOf(0L) }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { if (it is DragInteraction.Start || it is DragInteraction.Stop) userScrollAt = SystemClock.elapsedRealtime() }
    }
    LaunchedEffect(currentIndex) {
        if (currentIndex < 0 || SystemClock.elapsedRealtime() - userScrollAt < 4_000) return@LaunchedEffect
        val viewport = listState.layoutInfo.viewportSize.height
        listState.animateScrollToItem(currentIndex, scrollOffset = -(viewport / 3))
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 160.dp),
    ) {
        itemsIndexed(lyrics.lines, key = { i, _ -> i }) { i, line ->
            val active = i == currentIndex
            val start = line.start
            Text(
                line.value.ifBlank { "♪" },
                style = MaterialTheme.typography.headlineSmall,
                color = when {
                    !lyrics.synced -> MaterialTheme.colorScheme.onSurface
                    active -> CtrlColors.AccentText
                    i < currentIndex -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CtrlShapes.Badge)
                    .then(if (lyrics.synced && start != null) Modifier.clickable(onClickLabel = stringResource(R.string.lyrics_jump_here)) { onSeek(start) } else Modifier)
                    .padding(vertical = 8.dp, horizontal = 4.dp),
            )
        }
    }
}

/** The line being sung at [positionMs]: the last one that has started, or -1 before the first. */
internal fun currentLyricIndex(lines: List<LyricLine>, positionMs: Long): Int =
    lines.indexOfLast { (it.start ?: Long.MAX_VALUE) <= positionMs }