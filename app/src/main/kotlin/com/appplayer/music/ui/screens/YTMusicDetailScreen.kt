package com.appplayer.music.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueuePlayNext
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
import com.appplayer.music.playback.PlayerConnection
import com.appplayer.music.ui.components.DawnFmOverflowMenu
import com.appplayer.music.ui.components.LiquidGlassIconButton
import com.appplayer.music.ui.components.OfflineErrorCard
import com.appplayer.music.ui.theme.*
import com.appplayer.music.viewmodel.YTMusicDetailViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YTMusicDetailScreen(
    playerConnection: PlayerConnection,
    onBack: () -> Unit,
    onNavigateToNowPlaying: () -> Unit,
    onNavigateToOffline: () -> Unit = {},
    viewModel: YTMusicDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val bottomDockPadding = LocalBottomDockPadding.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssNight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeepAbyss.copy(alpha = 0.45f))
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LiquidGlassIconButton(
                onClick = onBack,
                icon = Icons.Default.ArrowBack,
                contentDescription = "Back"
            )
            Text(
                text = uiState.title.ifEmpty { "Loading..." },
                style = MaterialTheme.typography.titleLarge,
                color = MistInkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            if (uiState.isLoading && uiState.tracks.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SilverGray)
                }
            } else if (uiState.error != null && uiState.tracks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    OfflineErrorCard(
                        message = uiState.error,
                        isNetworkError = uiState.isNetworkError,
                        onGoToOffline = onNavigateToOffline,
                        onRetry = { viewModel.loadDetail() }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomDockPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Header Banner
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(DeepAbyss.copy(alpha = 0.45f), AbyssNight)
                                    )
                                )
                                .padding(horizontal = 20.dp, vertical = 18.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                val coverShape = RoundedCornerShape(
                                    topStart = 28.dp,
                                    topEnd = 12.dp,
                                    bottomStart = 12.dp,
                                    bottomEnd = 28.dp
                                )
                                if (uiState.thumbnail != null) {
                                    AsyncImage(
                                        model = uiState.thumbnail,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(104.dp)
                                            .clip(coverShape)
                                            .background(AbyssSurfaceContainer),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(104.dp)
                                            .clip(coverShape)
                                            .background(Brush.linearGradient(listOf(DeepAbyss, SteelBlue))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = uiState.title.take(1).uppercase(),
                                            style = MaterialTheme.typography.headlineLarge,
                                            color = SilverGray
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = uiState.title,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MistInkPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = uiState.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PaleMist
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${uiState.tracks.size} tracks",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedCyan
                                    )
                                }
                            }
                        }
                    }

                    // Play, Play Next & Download Actions
                    if (uiState.tracks.isNotEmpty()) {
                        item {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                item {
                                    Button(
                                        onClick = {
                                            playerConnection.playQueue(uiState.tracks, 0)
                                            onNavigateToNowPlaying()
                                        },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SilverGray,
                                            contentColor = AbyssOnSilver
                                        ),
                                        modifier = Modifier.height(44.dp)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Play All", color = AbyssOnSilver)
                                    }
                                }

                                item {
                                    OutlinedButton(
                                        onClick = { playerConnection.playNext(uiState.tracks) },
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, SteelBlue.copy(alpha = 0.45f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PaleMist),
                                        modifier = Modifier.height(44.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.QueuePlayNext,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Play Next", color = PaleMist)
                                    }
                                }

                                item {
                                    OutlinedButton(
                                        onClick = {
                                            if (uiState.isDownloaded) {
                                                viewModel.removeAllDownload()
                                            } else if (!uiState.isDownloading) {
                                                viewModel.downloadAll()
                                            }
                                        },
                                        shape = CircleShape,
                                        border = BorderStroke(
                                            1.dp,
                                            if (uiState.isDownloaded) SilverGray else SteelBlue.copy(alpha = 0.45f)
                                        ),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = if (uiState.isDownloaded) SilverGray else PaleMist
                                        ),
                                        modifier = Modifier.height(44.dp)
                                    ) {
                                        if (uiState.isDownloading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = SilverGray
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("Saving…", color = PaleMist)
                                        } else {
                                            Icon(
                                                imageVector = if (uiState.isDownloaded) Icons.Default.DownloadDone else Icons.Default.Download,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (uiState.isDownloaded) "Saved" else "Download",
                                                color = if (uiState.isDownloaded) SilverGray else PaleMist
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                        }
                    }

                    // Tracks List
                    itemsIndexed(uiState.tracks) { index, track ->
                        val isTrackDownloaded = uiState.downloadedTrackIds.contains(track.videoId)
                        val isTrackDownloading = uiState.downloadingTrackIds.contains(track.videoId)

                        Surface(
                            onClick = {
                                playerConnection.playQueue(uiState.tracks, index)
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
                                    .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedCyan,
                                    modifier = Modifier.width(24.dp)
                                )
                                AsyncImage(
                                    model = track.thumbnail,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(50.dp)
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
                                        if (isTrackDownloaded) {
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
                                if (isTrackDownloading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier
                                            .padding(12.dp)
                                            .size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = SilverGray
                                    )
                                } else {
                                    DawnFmOverflowMenu(
                                        items = listOf(
                                            "Play now" to {
                                                playerConnection.playQueue(uiState.tracks, index)
                                                onNavigateToNowPlaying()
                                            },
                                            "Play next" to { playerConnection.playNext(track) },
                                            (if (isTrackDownloaded) "Remove offline" else "Download offline") to {
                                                if (isTrackDownloaded) viewModel.removeDownloadedTrack(track.videoId)
                                                else viewModel.downloadTrack(track)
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
    }
}
