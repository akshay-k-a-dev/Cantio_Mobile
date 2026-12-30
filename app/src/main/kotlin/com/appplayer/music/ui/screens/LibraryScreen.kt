package com.appplayer.music.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.appplayer.music.data.api.models.Blend
import com.appplayer.music.data.api.models.Playlist
import com.appplayer.music.data.api.models.Track
import com.appplayer.music.playback.PlayerConnection
import com.appplayer.music.ui.components.DawnFmFilterPill
import com.appplayer.music.ui.components.DawnFmOverflowMenu
import com.appplayer.music.ui.theme.*
import com.appplayer.music.viewmodel.LibraryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    playerConnection: PlayerConnection,
    onNavigateToPlaylist: (String) -> Unit,
    onNavigateToBlend: (String) -> Unit,
    onNavigateToNowPlaying: () -> Unit,
    requestedTab: Int? = null,
    onRequestedTabConsumed: () -> Unit = {},
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val bottomDockPadding = LocalBottomDockPadding.current

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            viewModel.selectTab(requestedTab)
            onRequestedTabConsumed()
        }
    }

    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var playlistName by remember { mutableStateOf("") }
    var showInviteBlendDialog by remember { mutableStateOf(false) }
    var inviteEmail by remember { mutableStateOf("") }

    var playlistPendingDelete by remember { mutableStateOf<Playlist?>(null) }
    var blendPendingLeave by remember { mutableStateOf<Blend?>(null) }

    val selectedTab = uiState.selectedTab
    val tabs = listOf("Liked", "Playlists", "Blends", "Offline")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssNight)
    ) {
        // Atmospheric Dawn FM Header + M3 Pill Tabs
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
                .padding(top = 16.dp, bottom = 10.dp)
        ) {
            Text(
                text = "Library",
                style = MaterialTheme.typography.headlineLarge,
                color = MistInkPrimary,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(14.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tabs.indices.toList()) { index ->
                    DawnFmFilterPill(
                        label = tabs[index],
                        selected = selectedTab == index,
                        onClick = { viewModel.selectTab(index) }
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SilverGray)
                }
            } else {
                when (selectedTab) {
                    0 -> { // Liked Songs
                        if (uiState.likedTracks.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = bottomDockPadding / 2),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No liked songs yet.", color = PaleMist)
                            }
                        } else {
                            val downloadedIds = remember(uiState.offlineTracks) {
                                uiState.offlineTracks.map { it.videoId }.toSet()
                            }
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 6.dp, bottom = bottomDockPadding),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(uiState.likedTracks) { track ->
                                    val domainTrack = Track(
                                        videoId = track.trackId,
                                        title = track.title,
                                        artist = track.artist,
                                        thumbnail = track.thumbnail,
                                        duration = track.duration
                                    )
                                    val isDownloaded = downloadedIds.contains(track.trackId)
                                    val isDownloading = uiState.downloadingTrackIds.contains(track.trackId)
                                    Surface(
                                        onClick = {
                                            val queue = uiState.likedTracks.map {
                                                Track(it.trackId, it.title, it.artist, it.thumbnail, it.duration)
                                            }
                                            playerConnection.playQueue(queue, queue.indexOf(domainTrack))
                                            onNavigateToNowPlaying()
                                        },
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
                                                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            AsyncImage(
                                                model = track.thumbnail,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(AbyssSurfaceHigh),
                                                contentScale = ContentScale.Crop
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = track.title,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = MistInkPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    if (isDownloaded) {
                                                        Icon(
                                                            imageVector = Icons.Default.DownloadDone,
                                                            contentDescription = "Saved offline",
                                                            tint = MutedCyan,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = track.artist,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = PaleMist,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            IconButton(onClick = { viewModel.unlikeTrack(track.trackId) }) {
                                                Icon(
                                                    imageVector = Icons.Default.Favorite,
                                                    contentDescription = "Unlike",
                                                    tint = SilverGray
                                                )
                                            }
                                            if (isDownloading) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier
                                                        .padding(end = 10.dp)
                                                        .size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = SilverGray
                                                )
                                            } else {
                                                DawnFmOverflowMenu(
                                                    items = listOf(
                                                        "Play next" to { playerConnection.playNext(domainTrack) },
                                                        (if (isDownloaded) "Remove offline" else "Download offline") to {
                                                            if (isDownloaded) viewModel.removeDownloadedTrack(track.trackId)
                                                            else viewModel.downloadTrack(domainTrack)
                                                        }
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> { // Playlists
                        val downloadedPlaylistIds = remember(uiState.offlinePlaylists) {
                            uiState.offlinePlaylists.map { it.id }.toSet()
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 6.dp, bottom = bottomDockPadding),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                Button(
                                    onClick = { showCreatePlaylistDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 6.dp)
                                        .height(48.dp),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SilverGray,
                                        contentColor = AbyssOnSilver
                                    )
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Create playlist", style = MaterialTheme.typography.labelLarge, color = AbyssOnSilver)
                                }
                            }

                            if (uiState.playlists.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("No playlists yet.", color = PaleMist)
                                    }
                                }
                            } else {
                                items(uiState.playlists) { playlist ->
                                    val isDownloaded = downloadedPlaylistIds.contains(playlist.id)
                                    val isDownloading = uiState.downloadingPlaylistIds.contains(playlist.id)
                                    Surface(
                                        onClick = { onNavigateToPlaylist(playlist.id) },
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
                                                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            if (!playlist.thumbnail.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = playlist.thumbnail,
                                                    contentDescription = null,
                                                    modifier = Modifier
                                                        .size(52.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(AbyssSurfaceHigh),
                                                    contentScale = ContentScale.Crop
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(52.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(AbyssSurfaceHigh),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.QueueMusic,
                                                        contentDescription = null,
                                                        tint = SilverGray
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = playlist.name,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = MistInkPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    if (isDownloaded) {
                                                        Icon(
                                                            imageVector = Icons.Default.DownloadDone,
                                                            contentDescription = "Saved offline",
                                                            tint = MutedCyan,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = playlist.description?.takeIf { it.isNotBlank() } ?: "No description",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = PaleMist,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            if (isDownloading) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier
                                                        .padding(end = 10.dp)
                                                        .size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = SilverGray
                                                )
                                            } else {
                                                DawnFmOverflowMenu(
                                                    items = listOf(
                                                        "Open playlist" to { onNavigateToPlaylist(playlist.id) },
                                                        "Play next" to {
                                                            viewModel.fetchPlaylistTracks(playlist.id) { tracks ->
                                                                playerConnection.playNext(tracks)
                                                            }
                                                        },
                                                        (if (isDownloaded) "Remove offline" else "Download offline") to {
                                                            if (isDownloaded) viewModel.removeDownloadedPlaylist(playlist.id)
                                                            else viewModel.downloadPlaylist(playlist)
                                                        },
                                                        "Delete playlist" to { playlistPendingDelete = playlist }
                                                    ),
                                                    destructiveIndex = 3
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> { // Blends
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 6.dp, bottom = bottomDockPadding),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                Button(
                                    onClick = { showInviteBlendDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 6.dp)
                                        .height(48.dp),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SilverGray,
                                        contentColor = AbyssOnSilver
                                    )
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Invite to blend", style = MaterialTheme.typography.labelLarge, color = AbyssOnSilver)
                                }
                            }

                            if (uiState.blendInvites.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Pending Invites",
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                                        color = PaleMist
                                    )
                                }
                                items(uiState.blendInvites) { invite ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp),
                                        shape = RoundedCornerShape(16.dp),
                                        color = AbyssSurfaceHigh,
                                        border = BorderStroke(1.dp, SteelBlue.copy(alpha = 0.25f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${invite.sender?.name ?: invite.sender?.username ?: "Someone"} invited you",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MistInkPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { viewModel.acceptBlendInvite(invite.id) },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = SilverGray,
                                                        contentColor = AbyssOnSilver
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                                    modifier = Modifier.height(34.dp),
                                                    shape = CircleShape
                                                ) {
                                                    Text("Accept", style = MaterialTheme.typography.labelMedium, color = AbyssOnSilver)
                                                }
                                                TextButton(
                                                    onClick = { viewModel.rejectBlendInvite(invite.id) },
                                                    modifier = Modifier.height(34.dp)
                                                ) {
                                                    Text("Decline", color = StatusMutedCoral, style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (uiState.blends.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("No active blends.", color = PaleMist)
                                    }
                                }
                            } else {
                                items(uiState.blends) { blend ->
                                    Surface(
                                        onClick = { onNavigateToBlend(blend.id) },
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
                                                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        Brush.linearGradient(listOf(DeepAbyss, MutedCyan))
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.People,
                                                    contentDescription = null,
                                                    tint = SilverGray
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = blend.name,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = MistInkPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${blend.user1?.name ?: blend.user1?.username ?: ""} & ${blend.user2?.name ?: blend.user2?.username ?: ""}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = PaleMist,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            DawnFmOverflowMenu(
                                                items = listOf(
                                                    "Open blend" to { onNavigateToBlend(blend.id) },
                                                    "Leave blend" to { blendPendingLeave = blend }
                                                ),
                                                destructiveIndex = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> { // Offline (Saved tracks first, Downloaded playlists below)
                        if (uiState.offlineTracks.isEmpty() && uiState.offlinePlaylists.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 32.dp, vertical = 24.dp)
                                    .padding(bottom = bottomDockPadding / 2),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.DownloadDone,
                                        contentDescription = null,
                                        tint = MutedCyan.copy(alpha = 0.6f),
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = "No offline music saved",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MistInkPrimary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Download songs or playlists to listen in-app without internet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PaleMist
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 6.dp, bottom = bottomDockPadding),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // 1. Saved Tracks Section
                                if (uiState.offlineTracks.isNotEmpty()) {
                                    item {
                                        Text(
                                            text = "Saved tracks (${uiState.offlineTracks.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PaleMist,
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                                        )
                                    }
                                    items(uiState.offlineTracks, key = { "track_${it.videoId}" }) { saved ->
                                        val domainTrack = saved.toTrack()
                                        Surface(
                                            onClick = {
                                                val queue = uiState.offlineTracks.map { it.toTrack() }
                                                val idx = queue.indexOfFirst { it.videoId == saved.videoId }.coerceAtLeast(0)
                                                playerConnection.playQueue(queue, idx)
                                                onNavigateToNowPlaying()
                                            },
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
                                                    .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                AsyncImage(
                                                    model = saved.thumbnail,
                                                    contentDescription = null,
                                                    modifier = Modifier
                                                        .size(52.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(AbyssSurfaceHigh),
                                                    contentScale = ContentScale.Crop
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = saved.title,
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        color = MistInkPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.DownloadDone,
                                                            contentDescription = null,
                                                            tint = MutedCyan,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = saved.artist,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = PaleMist,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                DawnFmOverflowMenu(
                                                    items = listOf(
                                                        "Play next" to { playerConnection.playNext(domainTrack) },
                                                        "Remove offline" to { viewModel.removeDownloadedTrack(saved.videoId) }
                                                    ),
                                                    destructiveIndex = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                // 2. Downloaded Playlists Section
                                if (uiState.offlinePlaylists.isNotEmpty()) {
                                    item {
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = "Downloaded playlists (${uiState.offlinePlaylists.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PaleMist,
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                                        )
                                    }
                                    items(uiState.offlinePlaylists, key = { "playlist_${it.id}" }) { pl ->
                                        Surface(
                                            onClick = {
                                                if (pl.tracks.isNotEmpty()) {
                                                    if (pl.id.startsWith("yt_")) {
                                                        playerConnection.playQueue(pl.tracks, 0)
                                                        onNavigateToNowPlaying()
                                                    } else {
                                                        onNavigateToPlaylist(pl.id)
                                                    }
                                                }
                                            },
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
                                                    .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                if (!pl.thumbnail.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = pl.thumbnail,
                                                        contentDescription = null,
                                                        modifier = Modifier
                                                            .size(52.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(AbyssSurfaceHigh),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(52.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(AbyssSurfaceHigh),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.QueueMusic,
                                                            contentDescription = null,
                                                            tint = SilverGray
                                                        )
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = pl.name,
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        color = MistInkPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.DownloadDone,
                                                            contentDescription = null,
                                                            tint = MutedCyan,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = "${pl.tracks.size} tracks · Offline",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = PaleMist,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                DawnFmOverflowMenu(
                                                    items = listOf(
                                                        "Play now" to {
                                                            playerConnection.playQueue(pl.tracks, 0)
                                                            onNavigateToNowPlaying()
                                                        },
                                                        "Play next" to { playerConnection.playNext(pl.tracks) },
                                                        "Remove offline" to { viewModel.removeDownloadedPlaylist(pl.id) }
                                                    ),
                                                    destructiveIndex = 2
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            containerColor = AbyssSurfaceHigh,
            titleContentColor = MistInkPrimary,
            shape = RoundedCornerShape(24.dp),
            title = { Text("New Playlist") },
            text = {
                OutlinedTextField(
                    value = playlistName,
                    onValueChange = { playlistName = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SilverGray,
                        unfocusedBorderColor = SteelBlue.copy(alpha = 0.4f),
                        focusedLabelColor = SilverGray,
                        cursorColor = SilverGray
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (playlistName.isNotBlank()) {
                            viewModel.createPlaylist(playlistName)
                            playlistName = ""
                            showCreatePlaylistDialog = false
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SilverGray,
                        contentColor = AbyssOnSilver
                    )
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text("Cancel", color = PaleMist)
                }
            }
        )
    }

    if (showInviteBlendDialog) {
        AlertDialog(
            onDismissRequest = { showInviteBlendDialog = false },
            containerColor = AbyssSurfaceHigh,
            titleContentColor = MistInkPrimary,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Invite to Blend") },
            text = {
                OutlinedTextField(
                    value = inviteEmail,
                    onValueChange = { inviteEmail = it },
                    label = { Text("Friend's Email") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SilverGray,
                        unfocusedBorderColor = SteelBlue.copy(alpha = 0.4f),
                        focusedLabelColor = SilverGray,
                        cursorColor = SilverGray
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (inviteEmail.isNotBlank()) {
                            viewModel.sendBlendInvite(inviteEmail)
                            inviteEmail = ""
                            showInviteBlendDialog = false
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SilverGray,
                        contentColor = AbyssOnSilver
                    )
                ) {
                    Text("Send Invite")
                }
            },
            dismissButton = {
                TextButton(onClick = { showInviteBlendDialog = false }) {
                    Text("Cancel", color = PaleMist)
                }
            }
        )
    }

    playlistPendingDelete?.let { playlist ->
        AlertDialog(
            onDismissRequest = { playlistPendingDelete = null },
            containerColor = AbyssSurfaceHigh,
            titleContentColor = MistInkPrimary,
            textContentColor = PaleMist,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Delete playlist?") },
            text = { Text("Remove \"${playlist.name}\" from your library?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deletePlaylist(playlist.id)
                        playlistPendingDelete = null
                    }
                ) {
                    Text("Delete", color = StatusMutedCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistPendingDelete = null }) {
                    Text("Cancel", color = SilverGray)
                }
            }
        )
    }

    blendPendingLeave?.let { blend ->
        AlertDialog(
            onDismissRequest = { blendPendingLeave = null },
            containerColor = AbyssSurfaceHigh,
            titleContentColor = MistInkPrimary,
            textContentColor = PaleMist,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Leave blend?") },
            text = { Text("Leaving \"${blend.name}\" will end this blend for both listeners.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.leaveBlend(blend.id)
                        blendPendingLeave = null
                    }
                ) {
                    Text("Leave", color = StatusMutedCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { blendPendingLeave = null }) {
                    Text("Cancel", color = SilverGray)
                }
            }
        )
    }
}
