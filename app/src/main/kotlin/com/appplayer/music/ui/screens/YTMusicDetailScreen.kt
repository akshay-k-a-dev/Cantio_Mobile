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
import androidx.compose.material.icons.filled.PlayArrow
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
import com.appplayer.music.ui.components.LiquidGlassIconButton
import com.appplayer.music.ui.theme.*
import com.appplayer.music.viewmodel.YTMusicDetailViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YTMusicDetailScreen(
    playerConnection: PlayerConnection,
    onBack: () -> Unit,
    onNavigateToNowPlaying: () -> Unit,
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
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(uiState.error ?: "Failed to load details", color = StatusMutedCoral)
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { viewModel.loadDetail() },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SilverGray,
                                contentColor = AbyssOnSilver
                            )
                        ) {
                            Text("Retry")
                        }
                    }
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

                    // Play Actions
                    if (uiState.tracks.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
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
                            Spacer(Modifier.height(6.dp))
                        }
                    }

                    // Tracks List
                    itemsIndexed(uiState.tracks) { index, track ->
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
                                    Text(
                                        text = track.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PaleMist,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
