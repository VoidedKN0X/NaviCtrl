package com.vknxworks.navictrl.ui.nav
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.only
import com.vknxworks.navictrl.ui.components.runTask
import com.vknxworks.navictrl.ui.theme.islandSource

import com.vknxworks.navictrl.ui.theme.pulseBackground
import com.vknxworks.navictrl.ui.theme.PulseStatusBar
import com.vknxworks.navictrl.ui.theme.pulseGlow
import com.vknxworks.navictrl.ui.theme.LocalCtrlColors
import com.vknxworks.navictrl.ui.components.AskForNotificationsOnce
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.foundation.layout.size
import com.vknxworks.navictrl.ui.theme.CtrlColors
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.vknxworks.navictrl.container
import com.vknxworks.navictrl.music.MiniPlayer
import com.vknxworks.navictrl.music.NowPlayingScreen
import com.vknxworks.navictrl.data.auth.ShutSignIn
import com.vknxworks.navictrl.ui.auth.SavedSignInShut
import com.vknxworks.navictrl.ui.auth.SignInScreen
import com.vknxworks.navictrl.ui.components.ConfirmDialog
import com.vknxworks.navictrl.ui.components.LoadingView
import com.vknxworks.navictrl.ui.components.MessageView
import kotlinx.coroutines.launch
import com.vknxworks.navictrl.ui.components.LocalBottomClearance
import com.vknxworks.navictrl.ui.components.CtrlBottomBar
import com.vknxworks.navictrl.ui.components.TabItem
import com.vknxworks.navictrl.ui.detail.AlbumScreen
import com.vknxworks.navictrl.ui.detail.ArtistScreen
import com.vknxworks.navictrl.ui.detail.FavouritesScreen
import com.vknxworks.navictrl.ui.detail.PlaylistScreen
import com.vknxworks.navictrl.ui.playlists.PlaylistsScreen
import com.vknxworks.navictrl.ui.search.SearchScreen
import com.vknxworks.navictrl.ui.settings.AccountsScreen
import com.vknxworks.navictrl.ui.settings.DownloadsScreen
import com.vknxworks.navictrl.ui.settings.SettingsScreen
import com.vknxworks.navictrl.ui.settings.EqualizerScreen
import com.vknxworks.navictrl.music.RemoteQueueDialog
import com.vknxworks.navictrl.ui.settings.YouScreen
import com.vknxworks.navictrl.ui.songs.SongsScreen
import androidx.compose.ui.res.stringResource
import com.vknxworks.navictrl.R

@Composable
fun AppRoot() {
    val c = LocalContext.current.container
    val ready by c.sessions.ready.collectAsStateWithLifecycle()
    val active by c.sessions.active.collectAsStateWithLifecycle()
    val shut by c.sessions.shut.collectAsStateWithLifecycle()
    Surface(Modifier.fillMaxSize().pulseBackground(), color = androidx.compose.ui.graphics.Color.Transparent, contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onBackground) {
        when {
            !ready -> LoadingView()
            active == null -> shut?.let { SavedSignIn(it) } ?: SignInScreen(onDone = {}, onCancel = null)
            else -> key(active!!.account.key) {
                // Favourite overrides belong to the previous account. Only once per account: the screens are
                // composed again after unlocking, which mustn't clear them.
                val accountKey = active!!.account.key
                var starsFor by rememberSaveable { mutableStateOf<String?>(null) }
                LaunchedEffect(accountKey) {
                    if (starsFor != accountKey) {
                        c.stars.clear()
                        c.ratings.clear()
                        starsFor = accountKey
                    }
                }
                // An encrypted file with your own data that can't be opened no longer stops the whole app:
                // browsing, streaming and playback don't need it. The pages that show that data say what
                // happened instead (UnreadableData below).
                MainScaffold()
            }
        }
    }
}

/** You were signed in, and the saved password can't be opened: what happened, or signing in again. */
@Composable
private fun SavedSignIn(shut: ShutSignIn) {
    val c = LocalContext.current.container
    val accounts by c.sessions.accounts.collectAsStateWithLifecycle()
    var again by rememberSaveable(shut.account.key) { mutableStateOf(false) }
    if (again) {
        SignInScreen(onDone = {}, onCancel = { again = false }, server = shut.account.serverUrl, user = shut.account.username)
        return
    }
    SavedSignInShut(
        server = shut.account.serverName,
        busy = shut.busy,
        others = accounts.filter { it.key != shut.account.key }.map { it.key to if (it.isLocal) it.serverName else "${it.username} (${it.serverName})" },
        onRetry = { c.sessions.retry() },
        onOpen = { c.runTask { c.sessions.switchTo(it) } },
        onSignIn = { again = true },
    )
}

/**
 * The download list, or the favourites and playlists kept for music on this phone, are encrypted and can't be
 * opened: the key in the phone's secure storage is gone or changed, or the file is damaged. Nothing was deleted
 * or changed: say so, offer to try again, and only start empty when asked to, keeping the unreadable files aside.
 *
 * Shown where that data is used (the Downloads page, "Downloaded only" on the Songs tab, and Favourites and
 * Playlists of music on this phone), not over the whole app: the rest keeps working.
 */
@Composable
internal fun UnreadableData(modifier: Modifier = Modifier) {
    val c = LocalContext.current.container
    var confirm by remember { mutableStateOf(false) }
    val mayStartEmpty by c.dataMayStartEmpty.collectAsStateWithLifecycle()
    // On a tab the floating bar and mini player lie over the bottom of the page: keep "Start empty" above them.
    Box(modifier.fillMaxSize().padding(bottom = LocalBottomClearance.current)) {
        MessageView(
            Icons.Outlined.Lock,
            stringResource(R.string.unreadable_title),
            stringResource(R.string.unreadable_body),
            actionLabel = stringResource(R.string.unreadable_retry),
            // In the app's own scope: this message goes away as soon as the files open, which mustn't stop the work halfway.
            onAction = { c.retryUnreadableData() },
        )
        // Not while the phone only doesn't answer: after "Try again" failed too, or when the key is lost.
        if (mayStartEmpty) TextButton(onClick = { confirm = true }, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)) {
            Text(stringResource(R.string.unreadable_start_empty), color = CtrlColors.Muted)
        }
    }
    if (confirm) {
        ConfirmDialog(
            title = stringResource(R.string.unreadable_start_empty_title),
            body = stringResource(R.string.unreadable_start_empty_body),
            confirm = stringResource(R.string.unreadable_start_empty),
            onDismiss = { confirm = false },
        ) {
            confirm = false
            c.appScope.launch { c.startEmptyData() }
        }
    }
}

/**
 * Favourites and Playlists of "Music on this phone" come from `local_library.json`. When that file is encrypted
 * and can't be opened, these pages say so instead of showing none; for a server account they are never affected.
 */
@Composable
private fun LocalLibraryData(content: @Composable () -> Unit) {
    val c = LocalContext.current.container
    val session by c.sessions.active.collectAsStateWithLifecycle()
    val unreadable by c.localServer.unreadable.collectAsStateWithLifecycle()
    if (unreadable && session?.account?.isLocal == true) {
        // What this page loaded while the file couldn't be opened is an empty list: drop it, so the page loads
        // again as soon as the file opens ("Try again") or was set aside ("Start empty").
        val loaded: com.vknxworks.navictrl.ui.components.LoaderStore = androidx.lifecycle.viewmodel.compose.viewModel()
        loaded.map.clear()
        UnreadableData(Modifier.statusBarsPadding())
    } else {
        content()
    }
}

private data class TopDest(val route: Any, val item: TabItem)

private val topDestinations = listOf(
    TopDest(SongsRoute, TabItem(R.string.songs, Icons.Outlined.MusicNote, Icons.Outlined.MusicNote)),
    TopDest(FavouritesRoute, TabItem(R.string.favourites, Icons.Outlined.FavoriteBorder, Icons.Outlined.FavoriteBorder)),
    TopDest(PlaylistsRoute, TabItem(R.string.playlists, Icons.AutoMirrored.Outlined.QueueMusic, Icons.AutoMirrored.Outlined.QueueMusic)),
    TopDest(SearchRoute, TabItem(R.string.search, Icons.Outlined.Search, Icons.Outlined.Search)),
)

@Composable
private fun MainScaffold() {
    val navController = rememberNavController()
    // Ask once for notifications when the app's own screens are first shown: signed in, unlocked (nothing of the
    // app is composed while locked) and no PIN screen on top, so the dialog isn't hidden behind or dropped by the
    // lock. The music controls (and download progress) can't show without them. Settings can ask again later.
    AskForNotificationsOnce(ready = com.vknxworks.navictrl.ui.lock.AppLock.request == null)
    // Play queue sync: a queue from another device to continue here.
    RemoteQueueDialog()
    val navigator = remember(navController) { Navigator(navController) }
    val backStack by navController.currentBackStackEntryAsState()
    val dest = backStack?.destination
    val selectedIndex = topDestinations.indexOfFirst { top -> dest?.hierarchy?.any { it.hasRoute(top.route::class) } == true }
    val onNowPlaying = dest?.hasRoute(NowPlayingRoute::class) == true


    fun selectTab(i: Int) {
        // The tab that is already showing: back to the top of its page.
        if (i == selectedIndex) {
            TabReselect.fire(topDestinations[i].route)
            return
        }
        navController.navigate(topDestinations[i].route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // One navigation host that moves between the two layouts below: turning the phone (side rail from 600 dp)
    // keeps every page, its scroll position and what was typed.
    val host = remember(navController) { movableContentOf { AppNavHost(navController) } }
    CompositionLocalProvider(LocalNavigator provides navigator) {
        BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).pulseGlow(LocalCtrlColors.current.isDark).windowInsetsPadding(sideInsets())) {
            if (maxWidth >= 600.dp) {
                // Tablets and unfolded foldables: a side rail, with the mini player along the bottom.
                Row(Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent, contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.fillMaxHeight().statusBarsPadding(),
                    ) {
                        Spacer(Modifier.weight(1f))
                        topDestinations.forEachIndexed { i, top ->
                            val selected = i == selectedIndex
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectTab(i) },
                                icon = { Icon(if (selected) top.item.selectedIcon else top.item.icon, contentDescription = stringResource(top.item.label), modifier = Modifier.size(20.dp)) },
                                label = { Text(stringResource(top.item.label), Modifier.padding(horizontal = 8.dp), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CtrlColors.OnAccent,
                                    selectedTextColor = CtrlColors.AccentText,
                                    indicatorColor = CtrlColors.Accent,
                                    unselectedIconColor = CtrlColors.Muted,
                                    unselectedTextColor = CtrlColors.Muted,
                                ),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        Box(Modifier.weight(1f).fillMaxWidth()) { host() }
                        if (!onNowPlaying) {
                            Box(Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp)) { MiniPlayer(onOpen = { navigator.navigate(NowPlayingRoute) }) }
                        }
                    }
                }
            } else {
                PhoneLayout(
                    host = host,
                    showTabs = selectedIndex >= 0,
                    showMiniPlayer = !onNowPlaying,
                    selectedIndex = selectedIndex,
                    onSelect = ::selectTab,
                    onOpenNowPlaying = { navigator.navigate(NowPlayingRoute) },
                )
            }
            PulseStatusBar(LocalCtrlColors.current.isDark)
        }
    }
}


/**
 * Phones: content runs edge to edge and scrolls under the floating Signal bar.
 * The bar shows on the main tabs; pushed screens get the full height.
 */
@Composable
private fun PhoneLayout(
    host: @Composable () -> Unit,
    showTabs: Boolean,
    showMiniPlayer: Boolean,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onOpenNowPlaying: () -> Unit,
) {
    val density = LocalDensity.current
    var overlayHeight by remember { mutableStateOf(0.dp) }

    CompositionLocalProvider(
        LocalBottomClearance provides if (showTabs) overlayHeight else 0.dp,
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .then(if (showTabs) Modifier else Modifier.padding(bottom = overlayHeight)),
            ) {
                // The page comes from the layout with the rail, which had kept it clear of the navigation bar. Without a word about that here it
                // went on leaving that height out, and the keyboard covered as much of the field above it.
                Box(Modifier.fillMaxSize().consumeWindowInsets(WindowInsets(0, 0, 0, 0))) { host() }
            }
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .onSizeChanged { overlayHeight = with(density) { it.height.toDp() } }
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = if (showTabs) 12.dp else 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (showMiniPlayer) MiniPlayer(onOpen = onOpenNowPlaying)
                AnimatedVisibility(
                    visible = showTabs,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                ) {
                    CtrlBottomBar(
                        items = topDestinations.map { it.item },
                        selectedIndex = selectedIndex,
                        onSelect = onSelect,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppNavHost(navController: NavHostController) {
    NavHost(navController, startDestination = SongsRoute, modifier = Modifier.islandSource()) {
        composable<SongsRoute> { SongsScreen() }
        composable<PlaylistsRoute> { LocalLibraryData { PlaylistsScreen() } }
        composable<SearchRoute> { SearchScreen() }
        composable<YouRoute> { YouScreen() }

        composable<AlbumRoute> { AlbumScreen(it.toRoute<AlbumRoute>().id) }
        composable<ArtistRoute> { ArtistScreen(it.toRoute<ArtistRoute>().id) }
        composable<PlaylistRoute> { PlaylistScreen(it.toRoute<PlaylistRoute>().id) }
        composable<FavouritesRoute> { LocalLibraryData { FavouritesScreen() } }
        composable<NowPlayingRoute> { NowPlayingScreen() }
        composable<DownloadsRoute> { DownloadsScreen() }
        composable<SettingsRoute> { SettingsScreen() }
        composable<EqualizerRoute> { EqualizerScreen() }
        composable<StationsRoute> { com.vknxworks.navictrl.ui.playlists.StationsScreen() }
        composable<SharesRoute> { com.vknxworks.navictrl.ui.settings.SharesScreen() }
        composable<AccountsRoute> { AccountsScreen() }
        composable<AddAccountRoute> { entry ->
            val navigator = LocalNavigator.current
            val c = LocalContext.current.container
            val now = if (entry.toRoute<AddAccountRoute>().again) c.sessions.active.value?.account?.takeIf { !it.isLocal } else null
            SignInScreen(
                onDone = { if (now != null) navigator.back() else navController.popBackStack(SongsRoute, false) },
                onCancel = navigator::back, server = now?.serverUrl.orEmpty(), user = now?.username.orEmpty(),
            )
        }
    }
}

/**
 * Sideways, the navigation buttons and the camera cutout sit at the left or right edge: the screens keep clear of
 * them (the background still runs edge to edge).
 */
@Composable
private fun sideInsets(): androidx.compose.foundation.layout.WindowInsets =
    androidx.compose.foundation.layout.WindowInsets.navigationBars.union(androidx.compose.foundation.layout.WindowInsets.displayCutout)
        .only(androidx.compose.foundation.layout.WindowInsetsSides.Horizontal)
