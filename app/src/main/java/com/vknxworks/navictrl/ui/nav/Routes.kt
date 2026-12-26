package com.vknxworks.navictrl.ui.nav

import kotlinx.serialization.Serializable

// Tabs
@Serializable data object SongsRoute
@Serializable data object PlaylistsRoute
@Serializable data object SearchRoute
@Serializable data object YouRoute

@Serializable data class AlbumRoute(val id: String)
@Serializable data class ArtistRoute(val id: String)
@Serializable data class PlaylistRoute(val id: String)


@Serializable data object FavouritesRoute
@Serializable data object NowPlayingRoute
@Serializable data object DownloadsRoute
@Serializable data object SettingsRoute
@Serializable data object AccountsRoute
/** [again]: for the account you use now, whose password the server refused. */
@Serializable data class AddAccountRoute(val again: Boolean = false)
@Serializable data object EqualizerRoute
@Serializable data object SharesRoute
@Serializable data object StationsRoute
