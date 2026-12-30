package com.appplayer.music.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueuePlayNext
import androidx.compose.material.icons.filled.Refresh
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
import com.appplayer.music.data.api.models.Track
import com.appplayer.music.playback.PlayerConnection
import com.appplayer.music.ui.components.DawnFmOverflowMenu
import com.appplayer.music.ui.components.LiquidGlassIconButton
import com.appplayer.music.ui.components.OfflineErrorCard
import com.appplayer.music.ui.theme.*
import com.appplayer.music.viewmodel.BlendDetailViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlendDetailScreen(
    playerConnection: PlayerConnection,
    onBack: () -> Unit,
    onNavigateToNowPlaying: () -> Unit,
    onNavigateToOffline: () -> Unit = {},
    viewModel: BlendDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showLeaveDialog by remember { mutableStateOf(false) }
    val bottomDockPadding = LocalBottomDockPadding.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssNight)
    ) {
        // Atmospheric Dawn FM Top Bar with ⋮ menu for Leave Blend
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeepAbyss.copy(alpha = 0.45f))
                .statusBarsPadding()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LiquidGlassIconButton(
                onClick = onBack,
                icon = Icons.Default.ArrowBack,
                contentDescription = "Back"
            )
            Text(
                text = uiState.blend?.name ?: "Blend",
                style = MaterialTheme.typography.titleLarge,
                color = MistInkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (uiState.blend != null) {
                DawnFmOverflowMenu(
                    items = listOf(
                        "Refresh blend" to { viewModel.regenerateBlend() },
                        "Leave blend" to { showLeaveDialog = true }
                    ),
                    destructiveIndex = 1
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            if (uiState.isLoading && uiState.blend == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SilverGray)
                }
            } else if (uiState.error != null && uiState.blend == null) {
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
                        onRetry = { viewModel.loadBlend() }
                    )
                }
            } else {
                val blend = uiState.blend
                if (blend != null) {
                    val tracks = blend.tracks ?: emptyList()
                    val otherUser = if (viewModel.currentUserId == blend.user1Id) blend.user2 else blend.user1
                    val otherUserName = otherUser?.name ?: otherUser?.email?.split("@")?.firstOrNull() ?: "Friend"

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = bottomDockPadding),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Header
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
                                    Box(
                                        modifier = Modifier
                                            .size(104.dp)
                                            .clip(
                                                RoundedCornerShape(
                                                    topStart = 28.dp,
                                                    topEnd = 12.dp,
                                                    bottomStart = 12.dp,
                                                    bottomEnd = 28.dp
                                                )
                                            )
                                            .background(
                                                Brush.sweepGradient(
                                                    colors = listOf(DeepAbyss, SteelBlue, MutedCyan, DeepAbyss)
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.People,
                                            contentDescription = null,
                                            tint = SilverGray,
                                            modifier = Modifier.size(40.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = blend.name,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = MistInkPrimary
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "With $otherUserName",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = PaleMist
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "${tracks.size} tracks",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedCyan
                                        )
                                    }
                                }
                            }
                        }

                        // Actions Row
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (tracks.isNotEmpty()) {
                                    Button(
                                        onClick = {
                                            val queue = tracks.map {
                                                Track(it.trackId, it.title, it.artist, it.thumbnail, it.duration)
                                            }
                                            playerConnection.playQueue(queue, 0)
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
                                    OutlinedButton(
                                        onClick = {
                                            val queue = tracks.map {
                                                Track(it.trackId, it.title, it.artist, it.thumbnail, it.duration)
                                            }
                                            playerConnection.playNext(queue)
                                        },
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, SteelBlue.copy(alpha = 0.45f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PaleMist),
                                        modifier = Modifier.height(44.dp)
                                    ) {
                                        Icon(Icons.Default.QueuePlayNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Play Next", color = PaleMist)
                                    }
                                }

                                OutlinedButton(
                                    onClick = { viewModel.regenerateBlend() },
                                    enabled = !uiState.isRegenerating,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, SteelBlue.copy(alpha = 0.45f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PaleMist),
                                    modifier = Modifier.height(44.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Refresh",
                                        tint = PaleMist,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Refresh", color = PaleMist, maxLines = 1)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                        }

                        if (tracks.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(40.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("No tracks yet", style = MaterialTheme.typography.titleMedium, color = MistInkPrimary)
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = "Both users need listening history to generate a blend.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = PaleMist,
                                            modifier = Modifier.padding(horizontal = 24.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(tracks) { index, track ->
                                val isCurrentUserTrack = track.sourceUserId == viewModel.currentUserId
                                val trackSourceUser = if (track.sourceUserId == blend.user1Id) blend.user1 else blend.user2
                                val trackSourceName = if (isCurrentUserTrack) "You" else (trackSourceUser?.name ?: "Friend")

                                Surface(
                                    onClick = {
                                        val queue = tracks.map {
                                            Track(it.trackId, it.title, it.artist, it.thumbnail, it.duration)
                                        }
                                        playerConnection.playQueue(queue, index)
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
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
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
                                                Text(
                                                    text = track.artist,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = PaleMist,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Text(
                                                    text = "•",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MutedCyan
                                                )
                                                Text(
                                                    text = trackSourceName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (isCurrentUserTrack) SilverGray else MutedCyan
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

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            containerColor = AbyssSurfaceHigh,
            titleContentColor = MistInkPrimary,
            textContentColor = PaleMist,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Leave Blend") },
            text = {
                Text("Are you sure you want to leave this blend? This will permanently delete the blend for both you and your friend.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLeaveDialog = false
                        viewModel.leaveBlend(onSuccess = onBack)
                    }
                ) {
                    Text("Leave", color = StatusMutedCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) {
                    Text("Cancel", color = SilverGray)
                }
            }
        )
    }
}
