package com.appplayer.music.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.appplayer.music.data.api.models.Track
import com.appplayer.music.playback.PlayerConnection
import com.appplayer.music.ui.components.AddToQueueOrPlaylistDialog
import com.appplayer.music.ui.components.DawnFmFilterPill
import com.appplayer.music.ui.components.LiquidGlassSurface
import com.appplayer.music.ui.components.OfflineErrorCard
import com.appplayer.music.ui.theme.*
import com.appplayer.music.viewmodel.SearchTab
import com.appplayer.music.viewmodel.SearchViewModel

@Composable
fun SearchScreen(
    playerConnection: PlayerConnection,
    onNavigateToNowPlaying: () -> Unit,
    onNavigateToYTMusicDetail: (type: String, id: String) -> Unit,
    onNavigateToPlaylist: (id: String) -> Unit,
    onNavigateToOffline: () -> Unit = {},
    viewModel: SearchViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val bottomDockPadding = LocalBottomDockPadding.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssNight)
    ) {
        // Atmospheric Dawn FM Search Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            DeepAbyss.copy(alpha = 0.50f),
                            AbyssNight
                        )
                    )
                )
                .statusBarsPadding()
                .padding(top = 16.dp, bottom = 8.dp)
        ) {
            Text(
                text = "Search",
                style = MaterialTheme.typography.headlineLarge,
                color = MistInkPrimary,
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Spacer(Modifier.height(12.dp))

            // Liquid Glass Search Pill
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(52.dp),
                shape = CircleShape,
                elevation = 10.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = PaleMist,
                        modifier = Modifier.size(20.dp)
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (uiState.query.isEmpty()) {
                            Text(
                                text = "Search songs, artists, playlists...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PaleMist.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = uiState.query,
                            onValueChange = { viewModel.onQueryChange(it) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MistInkPrimary),
                            cursorBrush = SolidColor(SilverGray),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (uiState.query.isNotEmpty()) {
                        IconButton(
                            onClick = { viewModel.onQueryChange("") },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear",
                                tint = PaleMist,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // M3 Filter Pills Row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SearchTab.entries) { tab ->
                    DawnFmFilterPill(
                        label = tab.label,
                        selected = uiState.activeTab == tab,
                        onClick = { viewModel.onTabSelected(tab) }
                    )
                }
            }
        }

        val playlists by viewModel.playlists.collectAsState()
        var trackWithOptions by remember { mutableStateOf<Track?>(null) }

        if (trackWithOptions != null) {
            LaunchedEffect(trackWithOptions) {
                viewModel.loadUserPlaylists()
            }
            AddToQueueOrPlaylistDialog(
                track = trackWithOptions!!,
                playlists = playlists,
                onAddToQueue = { playerConnection.addToQueue(trackWithOptions!!) },
                onPlayNext = { playerConnection.playNext(trackWithOptions!!) },
                onAddToPlaylist = { playlistId ->
                    viewModel.addTrackToPlaylist(playlistId, trackWithOptions!!)
                },
                onDismiss = { trackWithOptions = null },
                isDownloaded = uiState.downloadedTrackIds.contains(trackWithOptions!!.videoId),
                isDownloading = uiState.downloadingTrackIds.contains(trackWithOptions!!.videoId),
                onToggleDownload = { viewModel.toggleDownload(trackWithOptions!!) }
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(color = SilverGray)
            } else if (uiState.error != null) {
                OfflineErrorCard(
                    message = uiState.error,
                    isNetworkError = uiState.isNetworkError,
                    onGoToOffline = onNavigateToOffline,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            } else if (uiState.results.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = bottomDockPadding / 2)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = MutedCyan.copy(alpha = 0.45f)
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Tune in to any song or artist",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PaleMist
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = 6.dp,
                        bottom = bottomDockPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.results) { result ->
                        when (uiState.activeTab) {
                            SearchTab.SONGS -> {
                                val track = Track(
                                    videoId = result.videoId ?: "",
                                    title = result.title ?: "",
                                    artist = result.artist ?: "Unknown Artist",
                                    thumbnail = result.thumbnail,
                                    duration = result.duration
                                )
                                SearchListItem(
                                    title = result.title ?: "",
                                    subtitle = result.artist ?: "Unknown Artist",
                                    thumbnail = result.thumbnail,
                                    isArtist = false,
                                    onClick = {
                                        val searchTracks = uiState.results.mapNotNull { res ->
                                            if (!res.videoId.isNullOrEmpty()) {
                                                Track(
                                                    videoId = res.videoId,
                                                    title = res.title ?: "Unknown Track",
                                                    artist = res.artist ?: "Unknown Artist",
                                                    thumbnail = res.thumbnail,
                                                    duration = res.duration
                                                )
                                            } else {
                                                null
                                            }
                                        }
                                        val clickIndex = searchTracks.indexOfFirst { it.videoId == track.videoId }.coerceAtLeast(0)
                                        playerConnection.playQueue(searchTracks, clickIndex)
                                        onNavigateToNowPlaying()
                                    },
                                    onAddToQueueOrPlaylist = {
                                        trackWithOptions = track
                                    }
                                )
                            }

                            SearchTab.PLAYLISTS -> {
                                SearchListItem(
                                    title = result.title ?: "Unknown Playlist",
                                    subtitle = result.author ?: "Unknown Author",
                                    thumbnail = result.thumbnail,
                                    isArtist = false,
                                    onClick = {
                                        result.playlistId?.let { id ->
                                            if (result.type == "cantio_playlist") {
                                                onNavigateToPlaylist(id)
                                            } else {
                                                onNavigateToYTMusicDetail("playlist", id)
                                            }
                                        }
                                    }
                                )
                            }

                            SearchTab.ALBUMS -> {
                                SearchListItem(
                                    title = result.title ?: "Unknown Album",
                                    subtitle = result.artist ?: "Unknown Artist",
                                    thumbnail = result.thumbnail,
                                    isArtist = false,
                                    onClick = {
                                        result.browseId?.let { id ->
                                            onNavigateToYTMusicDetail("album", id)
                                        }
                                    }
                                )
                            }

                            SearchTab.ARTISTS -> {
                                SearchListItem(
                                    title = result.name ?: result.title ?: "Unknown Artist",
                                    subtitle = result.subscribers ?: "Artist",
                                    thumbnail = result.thumbnail,
                                    isArtist = true,
                                    onClick = {
                                        result.browseId?.let { id ->
                                            onNavigateToYTMusicDetail("artist", id)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchListItem(
    title: String,
    subtitle: String,
    thumbnail: String?,
    isArtist: Boolean,
    onClick: () -> Unit,
    onAddToQueueOrPlaylist: (() -> Unit)? = null
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(16.dp),
        color = AbyssSurfaceContainer,
        border = BorderStroke(1.dp, SteelBlue.copy(alpha = 0.14f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncImage(
                model = thumbnail,
                contentDescription = null,
                modifier = Modifier
                    .size(54.dp)
                    .clip(if (isArtist) CircleShape else RoundedCornerShape(10.dp))
                    .background(AbyssSurfaceHigh),
                contentScale = ContentScale.Crop
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MistInkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = PaleMist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onAddToQueueOrPlaylist != null) {
                FilledTonalIconButton(
                    onClick = onAddToQueueOrPlaylist,
                    modifier = Modifier.size(34.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = AbyssSurfaceHigh,
                        contentColor = SilverGray
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add to Queue or Playlist",
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Open",
                    tint = SilverGray,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
