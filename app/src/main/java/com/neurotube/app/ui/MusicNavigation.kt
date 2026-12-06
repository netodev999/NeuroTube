package com.neurotube.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.neurotube.app.data.localmedia.toMusicTrack
import com.neurotube.app.data.localmedia.toVideo
import com.neurotube.app.data.music.model.MusicTrack
import com.neurotube.app.data.music.model.toMusicTrack
import com.neurotube.app.data.music.model.toVideo
import com.neurotube.app.ui.components.layout.navigation.NeuroTubeTab
import com.neurotube.app.ui.components.layout.navigation.MediaNavigator
import com.neurotube.app.ui.screens.music.ArtistPage
import com.neurotube.app.ui.screens.music.EnhancedMusicScreen
import com.neurotube.app.ui.screens.music.MusicViewModel
import com.neurotube.app.ui.screens.music.sharedMusicPlayerViewModel
import com.neurotube.app.ui.screens.player.VideoPlayerViewModel

/** The music tab and every page reached from it: search, recognition, browse, artists and collections. */
internal fun NavGraphBuilder.musicRoutes(
    navController: NavHostController,
    mediaNavigator: MediaNavigator,
    currentRoute: MutableState<String>,
    playerViewModel: VideoPlayerViewModel,
    defaultStartRoute: String,
    onMusicStarted: () -> Unit,
) {
    composable("music") {
        currentRoute.value = "music"

        val musicPlayerViewModel = sharedMusicPlayerViewModel()

        EnhancedMusicScreen(
            onSongClick = { track, queue, source ->
                musicPlayerViewModel.loadAndPlayTrack(track, queue, source)

                // Navigate to player
                onMusicStarted()
            },
            onVideoClick = { track ->
                playerViewModel.playVideo(track.toVideo())
            },
            onArtistClick = { channelId ->
                mediaNavigator.openArtist(channelId)
            },
            onSearchClick = {
                navController.navigate("musicSearch")
            },
            onRecognizeClick = {
                navController.navigate("musicRecognize")
            },
            onAlbumClick = { albumId ->
                mediaNavigator.openAlbum(albumId)
            },
            onPlaylistClick = mediaNavigator::openMusicPlaylist,
            onAllPlaylistsClick = {
                navController.navigate("playlists?kind=${com.neurotube.app.ui.components.shared.MediaKind.Music.name}")
            },
            onAllSubscriptionsClick = {
                currentRoute.value = NeuroTubeTab.Subscriptions.route
                navController.navigateToTab(NeuroTubeTab.Subscriptions, defaultStartRoute)
                navController.currentBackStackEntry?.savedStateHandle?.set(OPEN_MUSIC_SUBSCRIPTIONS, true)
            },
            onMoodsClick = { item ->
                if (item != null) {
                    // Navigate to browse screen with browseId and params for proper content fetching
                    val encodedParams = android.net.Uri.encode(item.endpoint.params ?: "")
                    navController.navigate("youtube_browse/${item.endpoint.browseId}?params=$encodedParams")
                } else {
                    navController.navigate("moodsAndGenres")
                }
            },
        )
    }

    composable("moodsAndGenres") {
        currentRoute.value = "moodsAndGenres"
        com.neurotube.app.ui.screens.music.MoodsAndGenresScreen(
            onBackClick = { navController.popBackStack() },
            onGenreClick = { item ->
                val encodedParams = android.net.Uri.encode(item.endpoint.params ?: "")
                navController.navigate("youtube_browse/${item.endpoint.browseId}?params=$encodedParams")
            },
        )
    }

    // Music Search Screen
    composable(
        route = "musicSearch?query={query}",
        arguments =
            listOf(
                navArgument("query") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
    ) { backStackEntry ->
        currentRoute.value = "musicSearch"

        val musicPlayerViewModel = sharedMusicPlayerViewModel()
        val initialQuery = backStackEntry.arguments?.getString("query")

        com.neurotube.app.ui.screens.music.MusicSearchScreen(
            initialQuery = initialQuery,
            onBackClick = { navController.popBackStack() },
            onTrackClick = { track, queue, source ->
                musicPlayerViewModel.loadAndPlayTrack(track, queue, source)
                onMusicStarted()
            },
            onAlbumClick = { albumId ->
                mediaNavigator.openAlbum(albumId)
            },
            onArtistClick = { channelId ->
                mediaNavigator.openArtist(channelId)
            },
            onPlaylistClick = { playlistId ->
                mediaNavigator.openMusicPlaylist(playlistId)
            },
            onMoodClick = { item ->
                val encodedParams = android.net.Uri.encode(item.endpoint.params ?: "")
                navController.navigate("youtube_browse/${item.endpoint.browseId}?params=$encodedParams")
            },
            onMoodsSeeAll = { navController.navigate("moodsAndGenres") },
        )
    }

    // Music Recognition (Shazam) Screen
    composable("musicRecognize") {
        currentRoute.value = "musicRecognize"

        val musicPlayerViewModel = sharedMusicPlayerViewModel()

        fun playRecognized(result: com.neurotube.app.data.recognition.RecognitionResult) {
            val track =
                com.neurotube.app.ui.screens.recognition.RecognitionViewModel
                    .toMusicTrack(result) ?: return
            musicPlayerViewModel.loadAndPlayTrack(track, listOf(track), "Recognized")
            onMusicStarted()
        }

        fun searchRecognized(
            title: String,
            artist: String,
        ) {
            val query =
                com.neurotube.app.ui.screens.recognition.RecognitionViewModel
                    .searchQueryFor(title, artist)
            navController.navigate("musicSearch?query=${android.net.Uri.encode(query)}")
        }

        com.neurotube.app.ui.screens.recognition.RecognitionScreen(
            onBackClick = { navController.popBackStack() },
            onHistoryClick = { navController.navigate("recognitionHistory") },
            onPlay = { result -> playRecognized(result) },
            onSearch = { result -> searchRecognized(result.title, result.artist) },
        )
    }

    // Music Recognition History Screen
    composable("recognitionHistory") {
        currentRoute.value = "recognitionHistory"

        val musicPlayerViewModel = sharedMusicPlayerViewModel()

        com.neurotube.app.ui.screens.recognition.RecognitionHistoryScreen(
            onBackClick = { navController.popBackStack() },
            onItemClick = { item ->
                val videoId = item.youtubeVideoId
                if (!videoId.isNullOrBlank()) {
                    val track =
                        MusicTrack(
                            videoId = videoId,
                            title = item.title,
                            artist = item.artist,
                            thumbnailUrl = item.coverArtHqUrl ?: item.coverArtUrl ?: "",
                            duration = 0,
                            album = item.album.orEmpty(),
                        )
                    musicPlayerViewModel.loadAndPlayTrack(track, listOf(track), "Recognized")
                    onMusicStarted()
                } else {
                    val query =
                        com.neurotube.app.ui.screens.recognition.RecognitionViewModel
                            .searchQueryFor(item.title, item.artist)
                    navController.navigate("musicSearch?query=${android.net.Uri.encode(query)}")
                }
            },
        )
    }

    // YouTube Browse Screen (for mood/genre content)
    composable(
        route = "youtube_browse/{browseId}?params={params}",
        arguments =
            listOf(
                navArgument("browseId") { type = NavType.StringType },
                navArgument("params") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
    ) {
        currentRoute.value = "youtube_browse"

        val musicPlayerViewModel = sharedMusicPlayerViewModel()

        com.neurotube.app.ui.screens.music.YouTubeBrowseScreen(
            onBackClick = { navController.popBackStack() },
            onSongClick = { song ->
                val track =
                    MusicTrack(
                        videoId = song.id,
                        title = song.title,
                        artist = song.artists.joinToString(", ") { it.name },
                        thumbnailUrl = song.thumbnail,
                        duration = song.duration ?: 0,
                        album = song.album?.name ?: "",
                        channelId = song.artists.firstOrNull()?.id ?: "",
                    )
                musicPlayerViewModel.loadAndPlayTrack(track, emptyList())
                onMusicStarted()
            },
            onAlbumClick = { albumId ->
                mediaNavigator.openAlbum(albumId)
            },
            onArtistClick = { channelId ->
                mediaNavigator.openArtist(channelId)
            },
            onPlaylistClick = { playlistId ->
                mediaNavigator.openMusicPlaylist(playlistId)
            },
        )
    }

    // Artist Page
    composable(MUSIC_ARTIST_ROUTE_PATTERN) { backStackEntry ->
        val channelId = backStackEntry.arguments?.getString("channelId") ?: return@composable
        val musicViewModel: MusicViewModel =
            com.neurotube.app.ui.screens.music
                .sharedMusicViewModel()
        val musicPlayerViewModel = sharedMusicPlayerViewModel()
        val uiState by musicViewModel.uiState.collectAsState()

        LaunchedEffect(channelId) {
            musicViewModel.fetchArtistDetails(channelId)
        }

        if (uiState.isArtistLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (uiState.artistLoadFailed) {
            com.neurotube.app.ui.screens.music.ArtistPageError(
                onBackClick = { navController.popBackStack() },
                onRetry = { musicViewModel.fetchArtistDetails(channelId) },
            )
        } else {
            uiState.artistDetails?.let { details ->
                ArtistPage(
                    artistDetails = details,
                    downloadedTrackIds = uiState.downloadedTrackIds,
                    insights = uiState.artistInsights,
                    knownRelatedArtistIds = uiState.knownRelatedArtistIds,
                    onBackClick = { navController.popBackStack() },
                    onTrackClick = { track, queue ->
                        musicPlayerViewModel.loadAndPlayTrack(track, queue)
                        onMusicStarted()
                    },
                    onAlbumClick = { album ->
                        mediaNavigator.openAlbum(album.id)
                    },
                    onArtistClick = { id ->
                        mediaNavigator.openArtist(id)
                    },
                    onFollowClick = {
                        musicViewModel.toggleFollowArtist(details)
                    },
                    onSeeAllClick = { browseId, params ->
                        val encodedParams = if (params != null) android.net.Uri.encode(params) else null
                        navController.navigate("artistItems/$channelId/$browseId?params=$encodedParams")
                    },
                )
            }
        }
    }

    // Artist Items Page (View All)
    composable(
        "artistItems/{channelId}/{browseId}?params={params}",
        arguments =
            listOf(
                navArgument("browseId") { type = NavType.StringType },
                navArgument("params") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("channelId") { type = NavType.StringType },
            ),
    ) { backStackEntry ->
        val browseId = backStackEntry.arguments?.getString("browseId") ?: return@composable
        val params = backStackEntry.arguments?.getString("params")
        // channelId is available if needed contextually

        val musicViewModel: MusicViewModel =
            com.neurotube.app.ui.screens.music
                .sharedMusicViewModel()
        val musicPlayerViewModel = sharedMusicPlayerViewModel()

        com.neurotube.app.ui.screens.music.ArtistItemsScreen(
            browseId = browseId,
            params = params,
            onBackClick = { navController.popBackStack() },
            viewModel = musicViewModel,
            onTrackClick = { songItem ->
                val track =
                    MusicTrack(
                        videoId = songItem.id,
                        title = songItem.title,
                        artist = songItem.artists.joinToString(", ") { it.name },
                        thumbnailUrl = songItem.thumbnail,
                        duration = songItem.duration ?: 0,
                    )
                musicPlayerViewModel.loadAndPlayTrack(track, listOf(track))
                onMusicStarted()
            },
            onAlbumClick = { albumId ->
                mediaNavigator.openAlbum(albumId)
            },
            onArtistClick = { id ->
                mediaNavigator.openArtist(id)
            },
            onPlaylistClick = { playlistId ->
                mediaNavigator.openMusicPlaylist(playlistId)
            },
        )
    }

    // Music Playlist Page
    composable(MUSIC_PLAYLIST_ROUTE_PATTERN) { backStackEntry ->
        if (backStackEntry.arguments?.getString("playlistId") == null) return@composable
        val musicPlayerViewModel = sharedMusicPlayerViewModel()
        com.neurotube.app.ui.screens.music.collection.MusicCollectionScreen(
            callbacks =
                com.neurotube.app.ui.screens.music.collection.MusicCollectionCallbacks(
                    onBackClick = { navController.popBackStack() },
                    onTrackClick = { track, queue, sourceName ->
                        musicPlayerViewModel.loadAndPlayTrack(track, queue, sourceName)
                        onMusicStarted()
                    },
                    onArtistClick = { channelId -> mediaNavigator.openArtist(channelId) },
                    onCollectionClick = { mediaNavigator.openMusicPlaylist(it) },
                    onPlayNext = musicPlayerViewModel::playNext,
                    onAddToQueue = musicPlayerViewModel::addToQueue,
                ),
        )
    }
}
