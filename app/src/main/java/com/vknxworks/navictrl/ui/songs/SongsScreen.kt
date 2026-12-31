package com.vknxworks.navictrl.ui.songs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vknxworks.navictrl.ui.components.panelTop
import com.vknxworks.navictrl.ui.components.runTask
import com.vknxworks.navictrl.container
import com.vknxworks.navictrl.data.api.Song
import com.vknxworks.navictrl.data.api.SongSort
import com.vknxworks.navictrl.ui.components.ErrorView
import com.vknxworks.navictrl.ui.components.LoaderStore
import com.vknxworks.navictrl.ui.components.LoadingView
import com.vknxworks.navictrl.ui.components.LocalBottomClearance
import com.vknxworks.navictrl.ui.components.MessageView
import com.vknxworks.navictrl.ui.components.CtrlButton
import com.vknxworks.navictrl.ui.components.CtrlSquareButton
import com.vknxworks.navictrl.data.download.DownloadStatus
import androidx.compose.material.icons.outlined.DownloadForOffline
import com.vknxworks.navictrl.ui.components.CtrlChip
import com.vknxworks.navictrl.ui.components.CtrlHeroCard
import com.vknxworks.navictrl.ui.components.CtrlLabel
import com.vknxworks.navictrl.ui.components.TopBarAction
import com.vknxworks.navictrl.ui.components.topDivider
import com.vknxworks.navictrl.ui.theme.CtrlColors
import com.vknxworks.navictrl.ui.theme.CtrlType
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.vknxworks.navictrl.ui.components.SongRow
import com.vknxworks.navictrl.ui.components.SongRowPlaceholder
import com.vknxworks.navictrl.ui.components.TabTitle
import com.vknxworks.navictrl.ui.components.friendlyMessage
import com.vknxworks.navictrl.ui.components.isoToEpochMs
import com.vknxworks.navictrl.ui.components.sortLetter
import com.vknxworks.navictrl.ui.theme.Gutter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import com.vknxworks.navictrl.R
import com.vknxworks.navictrl.str
import androidx.compose.ui.res.pluralStringResource

private const val PAGE = 200

/** Pages of the songs list kept in memory at once (6,000 songs); the ones furthest from where the list is go first. */
private const val KEPT_PAGES = 30

/**
 * Which of the [loaded] pages to let go so that at most [keep] stay: the ones furthest from page [around]
 * (where the list is now). Never [around] itself while [keep] is at least 1.
 */
internal fun pagesToEvict(loaded: Collection<Int>, around: Int, keep: Int): List<Int> {
    val extra = loaded.size - keep
    if (extra <= 0) return emptyList()
    return loaded.sortedWith(compareByDescending<Int> { kotlin.math.abs(it - around) }.thenBy { it }).take(extra)
}

/**
 * Every song in the library, fetched a page at a time as it scrolls into view, so the list can
 * jump anywhere (fast scroll) without loading the whole library first.
 */
class SongPager(
    private val scope: CoroutineScope,
    private val fetch: suspend (start: Int, count: Int) -> Pair<List<Song>, Int>,
) {
    var total by mutableIntStateOf(-1)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    private val pages = mutableStateMapOf<Int, List<Song>>()
    private val inFlight = HashSet<Int>()

    /** The page asked for last, by a row that came into view or a fast-scroll jump: where the list is now. */
    private var lastWanted = 0

    init {
        load(0)
    }

    fun peek(index: Int): Song? = pages[index / PAGE]?.getOrNull(index % PAGE)

    fun load(page: Int) {
        if (page in inFlight || pages.containsKey(page)) return
        inFlight += page
        scope.launch {
            try {
                val (items, count) = fetch(page * PAGE, PAGE)
                pages[page] = items
                total = count
                error = null
                // A long library scrolled from end to end would otherwise keep every page it passed. Pages far
                // from where the list is now are dropped; their rows show as loading and fetch the page again
                // when scrolled back to. Playing from a row and the fast-scroll jump go by index, not by these.
                pagesToEvict(pages.keys.toList(), lastWanted, KEPT_PAGES).forEach { pages.remove(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (total < 0) error = e.friendlyMessage()
            } finally {
                inFlight -= page
            }
        }
    }

    fun ensure(index: Int) {
        lastWanted = index / PAGE
        load(index / PAGE)
    }
}

@Composable
fun SongsScreen() {
    val c = LocalContext.current.container
    val settings by c.settings.settings.collectAsStateWithLifecycle()
    val sort = settings.songSort
    val asc = settings.songSortAscending
    val store: LoaderStore = viewModel()
    val scope = rememberCoroutineScope()
    var refreshCount by remember { mutableIntStateOf(0) }
    var sortSheet by remember { mutableStateOf(false) }
    val stored = "songs:${sort.name}:$asc"
    val pagerKey = "$stored:$refreshCount"
    val pager = remember(pagerKey) {
        store.map.getOrPut(stored) {
            SongPager(store.viewModelScope) { start, count -> c.api.songsPage(start, count, sort, asc) }
        } as SongPager
    }

    // The old lists go from the store, in every order: coming back to one showed it again, with the error it had then.
    val refresh = { store.map.keys.removeAll { it.startsWith("songs:") }; refreshCount++ }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TabTitle(stringResource(R.string.songs)) {
            CtrlSquareButton(
                Icons.Outlined.DownloadForOffline,
                stringResource(if (settings.downloadedOnly) R.string.show_all_songs else R.string.show_downloaded_only),
                onClick = { c.runTask { c.settings.update { it.copy(downloadedOnly = !it.downloadedOnly) } } },
                active = settings.downloadedOnly,
            )
            TopBarAction(Icons.AutoMirrored.Outlined.Sort, stringResource(R.string.sort_songs)) { sortSheet = true }
        }
        val total = pager.total
        when {
            settings.downloadedOnly -> DownloadedSongs(sort, asc)
            total < 0 && pager.error != null -> ErrorView(pager.error!!) { refresh() }
            total < 0 -> LoadingView()
            total == 0 -> MessageView(Icons.Outlined.MusicNote, stringResource(R.string.no_songs_yet), stringResource(R.string.once_navidrome_has_scanned_your_music))
            else -> key(pagerKey) {
                val listState = rememberLazyListState()
                com.vknxworks.navictrl.ui.nav.ScrollToTopOnReselect(com.vknxworks.navictrl.ui.nav.SongsRoute, listState)
                PullToRefreshBox(isRefreshing = false, onRefresh = { c.sessions.tryAgain(); refresh() }, modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp + LocalBottomClearance.current),
                    ) {
                        item(key = "header") {
                            // Hero card: the size of your library, with the two ways to start it.
                            CtrlHeroCard(
                                Modifier.fillMaxWidth().padding(start = Gutter, end = Gutter, bottom = 16.dp),
                                label = stringResource(R.string.songs),
                                trailingLabel = sortDescription(sort, asc),
                            ) {
                                val summary = pluralStringResource(R.plurals.songs_sorted, total, NumberFormat.getIntegerInstance().format(total), sortDescription(sort, asc))
                                Text(
                                    NumberFormat.getIntegerInstance().format(total),
                                    style = CtrlType.BigNumber,
                                    color = CtrlColors.Text,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis, autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = CtrlType.BigNumber.fontSize * 0.6f, maxFontSize = CtrlType.BigNumber.fontSize, stepSize = 1.sp),
                                    modifier = Modifier.semantics {
                                        contentDescription = summary
                                    },
                                )
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    CtrlButton(
                                        stringResource(R.string.shuffle_all),
                                        onClick = { c.music.shuffleAll() },
                                        icon = Icons.Filled.Shuffle,
                                        modifier = Modifier.weight(1f),
                                        height = 52.dp,
                                        containerColor = CtrlColors.Text,
                                        contentColor = CtrlColors.Background,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    CtrlButton(
                                        stringResource(R.string.play),
                                        onClick = { c.music.playSongList(sort, asc, 0) },
                                        icon = Icons.Filled.PlayArrow,
                                        height = 52.dp,
                                        containerColor = Color.Transparent,
                                        contentColor = CtrlColors.Text,
                                        borderColor = CtrlColors.Text,
                                    )
                                }
                            }
                        }
                        // Rows still loading and song rows are kept apart, so a scrolled-away row is reused for its own kind.
                        items(total, contentType = { i -> if (pager.peek(i) == null) "placeholder" else "song" }) { i ->
                            val song = pager.peek(i)
                            if (song == null) {
                                LaunchedEffect(i / PAGE) { pager.ensure(i) }
                                SongRowPlaceholder()
                            } else {
                                SongRow(song, onClick = { c.music.playSongList(sort, asc, i) })
                            }
                        }
                    }
                    FastScroller(
                        state = listState,
                        total = total,
                        headerItems = 1,
                        label = { i -> pager.peek(i)?.let { scrollLabel(it, sort) } },
                        onJump = { i -> pager.ensure(i); scope.launch { listState.scrollToItem(i + 1) } },
                        modifier = Modifier.align(Alignment.TopEnd).padding(bottom = LocalBottomClearance.current),
                    )
                }
            }
        }
    }

    if (sortSheet) {
        SortSheet(sort, asc, onDismiss = { sortSheet = false }) { newSort, newAsc ->
            c.runTask { c.settings.update { it.copy(songSort = newSort, songSortAscending = newAsc) } }
        }
    }
}

/** The Songs tab with "Downloaded only" on: the songs saved on the phone for this account, sorted the same way. */
@Composable
private fun DownloadedSongs(sort: SongSort, asc: Boolean) {
    val c = LocalContext.current.container
    val all by c.downloads.entries.collectAsStateWithLifecycle()
    val songs = remember(all, sort, asc) { sortDownloaded(c.downloads.forActive(all).filter { it.status == DownloadStatus.DONE }.map { it.song }, sort, asc) }
    // The download list is encrypted and can't be opened: not "no downloads".
    val unreadable by c.downloads.unreadable.collectAsStateWithLifecycle()
    if (unreadable) {
        com.vknxworks.navictrl.ui.nav.UnreadableData()
        return
    }
    if (songs.isEmpty()) {
        MessageView(Icons.Outlined.DownloadForOffline, stringResource(R.string.no_downloads), stringResource(R.string.download_songs_albums_or_playlists_from))
        return
    }
    val topList = androidx.compose.foundation.lazy.rememberLazyListState()
    com.vknxworks.navictrl.ui.nav.ScrollToTopOnReselect(com.vknxworks.navictrl.ui.nav.SongsRoute, topList)
    LazyColumn(Modifier.fillMaxSize(), state = topList, contentPadding = PaddingValues(bottom = 24.dp + LocalBottomClearance.current)) {
        item(key = "header") {
            CtrlHeroCard(
                Modifier.fillMaxWidth().padding(start = Gutter, end = Gutter, bottom = 16.dp),
                label = stringResource(R.string.downloaded),
                trailingLabel = sortDescription(sort, asc),
            ) {
                Text(NumberFormat.getIntegerInstance().format(songs.size), style = CtrlType.BigNumber, color = CtrlColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis, autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = CtrlType.BigNumber.fontSize * 0.6f, maxFontSize = CtrlType.BigNumber.fontSize, stepSize = 1.sp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    CtrlButton(
                        stringResource(R.string.shuffle),
                        onClick = { c.music.shuffle(songs) },
                        icon = Icons.Filled.Shuffle,
                        modifier = Modifier.weight(1f),
                        height = 52.dp,
                        containerColor = CtrlColors.Text,
                        contentColor = CtrlColors.Background,
                    )
                    Spacer(Modifier.width(10.dp))
                    CtrlButton(
                        stringResource(R.string.play),
                        onClick = { c.music.play(songs) },
                        icon = Icons.Filled.PlayArrow,
                        height = 52.dp,
                        containerColor = Color.Transparent,
                        contentColor = CtrlColors.Text,
                        borderColor = CtrlColors.Text,
                    )
                }
            }
        }
        items(songs.size, key = { "dl-${songs[it].id}" }) { i ->
            SongRow(songs[i], onClick = { c.music.play(songs, i) })
        }
    }
}

/** Sorts downloaded songs on the phone like the server sorts the full list. */
internal fun sortDownloaded(songs: List<Song>, sort: SongSort, asc: Boolean): List<Song> {
    val byText = Comparator<String?> { a, b -> String.CASE_INSENSITIVE_ORDER.compare(a.orEmpty(), b.orEmpty()) }
    val inAlbum = compareBy<Song>({ it.discNumber ?: 0 }, { it.track ?: 0 })
    val cmp: Comparator<Song> = when (sort) {
        SongSort.TITLE -> compareBy(byText) { it.title }
        SongSort.ARTIST -> compareBy<Song, String?>(byText) { it.artist }.thenBy(byText) { it.album }.then(inAlbum)
        SongSort.ALBUM -> compareBy<Song, String?>(byText) { it.album }.then(inAlbum)
        SongSort.DATE_ADDED -> compareBy { isoToEpochMs(it.created) ?: 0L }
    }
    return songs.sortedWith(if (asc) cmp else cmp.reversed())
}

private fun sortDescription(sort: SongSort, asc: Boolean): String = when (sort) {
    SongSort.TITLE -> if (asc) str(R.string.a_to_z) else str(R.string.z_to_a)
    SongSort.DATE_ADDED -> if (asc) str(R.string.oldest_added_first) else str(R.string.newest_added_first)
    SongSort.ARTIST -> if (asc) str(R.string.by_artist_a_to_z) else str(R.string.by_artist_z_to_a)
    SongSort.ALBUM -> if (asc) str(R.string.by_album_a_to_z) else str(R.string.by_album_z_to_a)
}

private val monthYear = DateTimeFormatter.ofPattern("MMM yyyy").withZone(ZoneId.systemDefault())

private fun scrollLabel(song: Song, sort: SongSort): String = when (sort) {
    SongSort.TITLE -> sortLetter(song.title)
    SongSort.ARTIST -> sortLetter(song.artist)
    SongSort.ALBUM -> sortLetter(song.album)
    SongSort.DATE_ADDED -> isoToEpochMs(song.created)?.let { monthYear.format(Instant.ofEpochMilli(it)) } ?: "…"
}

@Composable
private fun SortSheet(sort: SongSort, asc: Boolean, onDismiss: () -> Unit, onPick: (SongSort, Boolean) -> Unit) {
    ModalBottomSheet(modifier = panelTop(), onDismissRequest = onDismiss, containerColor = CtrlColors.Surface) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(stringResource(R.string.sort_songs_by), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
            SongSort.entries.forEach { s ->
                val selected = s == sort
                Row(
                    Modifier.fillMaxWidth().topDivider(start = 24.dp, end = 24.dp).clickable {
                        // Date added reads best newest first; names read best A to Z.
                        onPick(s, if (s == sort) asc else s != SongSort.DATE_ADDED)
                    }.padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(s.label),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (selected) CtrlColors.AccentText else CtrlColors.Text,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) Icon(Icons.Filled.Check, stringResource(R.string.selected), tint = CtrlColors.AccentText)
                }
            }
            CtrlLabel(stringResource(R.string.order), Modifier.padding(start = 24.dp, top = 16.dp, bottom = 8.dp))
            Row(Modifier.padding(horizontal = 24.dp)) {
                val (first, second) = if (sort == SongSort.DATE_ADDED) stringResource(R.string.newest_first) to stringResource(R.string.oldest_first) else stringResource(R.string.a_to_z) to stringResource(R.string.z_to_a)
                // For dates, "newest first" is descending.
                val firstAsc = sort != SongSort.DATE_ADDED
                CtrlChip(first, selected = asc == firstAsc, onClick = { onPick(sort, firstAsc) })
                Spacer(Modifier.width(8.dp))
                CtrlChip(second, selected = asc != firstAsc, onClick = { onPick(sort, !firstAsc) })
            }
        }
    }
}

/**
 * A thumb on the right edge for jumping through long lists. Dragging shows a bubble with the
 * letter (or month) at that point.
 */
@Composable
fun FastScroller(
    state: LazyListState,
    total: Int,
    headerItems: Int,
    label: (Int) -> String?,
    onJump: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (total < 60) return
    val density = LocalDensity.current
    var trackPx by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val thumbH = 48.dp
    val thumbPx = with(density) { thumbH.toPx() }
    val scrolling = state.isScrollInProgress || dragging
    val listFraction = ((state.firstVisibleItemIndex - headerItems).coerceAtLeast(0).toFloat() / (total - 1)).coerceIn(0f, 1f)
    val fraction = if (dragging) dragFraction else listFraction
    val thumbY = ((trackPx - thumbPx) * fraction).roundToInt().coerceAtLeast(0)
    val index = (fraction * (total - 1)).roundToInt()

    Box(
        modifier
            .fillMaxHeight()
            // Wide while the thumb shows; a strip along the edge otherwise, as it lies over the songs' menu buttons.
            .width(if (scrolling) 36.dp else 14.dp)
            .padding(vertical = 8.dp)
            .onSizeChanged { trackPx = it.height }
            .pointerInput(total) {
                fun jump(y: Float) {
                    dragFraction = ((y - thumbPx / 2) / (trackPx - thumbPx).coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onJump((dragFraction * (total - 1)).roundToInt())
                }
                detectVerticalDragGestures(
                    onDragStart = { o -> dragging = true; jump(o.y) },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                    onVerticalDrag = { change, _ -> change.consume(); jump(change.position.y) },
                )
            },
    ) {
        AnimatedVisibility(scrolling, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.offset { IntOffset(0, thumbY) }.align(Alignment.TopEnd)) {
            Box(
                Modifier
                    .padding(end = 4.dp)
                    .size(width = 6.dp, height = thumbH)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (dragging) CtrlColors.Accent else CtrlColors.Muted.copy(alpha = 0.6f)),
            )
        }
    }
    if (dragging) {
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(-with(density) { 56.dp.roundToPx() }, thumbY + with(density) { 8.dp.roundToPx() }) }
                    .size(64.dp)
                    .clip(RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp, topEnd = 22.dp, bottomEnd = 6.dp))
                    .background(CtrlColors.Accent),
                contentAlignment = Alignment.Center,
            ) {
                val text = label(index) ?: "…"
                Text(
                    text,
                    style = if (text.length <= 2) MaterialTheme.typography.headlineMedium else CtrlType.MonoStrong,
                    color = CtrlColors.OnAccent,
                )
            }
        }
    }
}
