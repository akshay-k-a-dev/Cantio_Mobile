package com.appplayer.music.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.appplayer.music.data.api.models.Track
import com.appplayer.music.playback.PlayerConnection
import com.appplayer.music.ui.components.AddToQueueOrPlaylistDialog
import com.appplayer.music.ui.components.LiquidGlassIconButton
import com.appplayer.music.ui.components.LiquidGlassSurface
import com.appplayer.music.ui.theme.*
import com.appplayer.music.utils.ThumbnailUtils
import com.appplayer.music.viewmodel.LyricsViewModel
import com.appplayer.music.viewmodel.NowPlayingViewModel
import kotlinx.coroutines.delay

enum class PlayerTab { ARTWORK, LYRICS, QUEUE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    playerConnection: PlayerConnection,
    onBack: () -> Unit,
    lyricsViewModel: LyricsViewModel = hiltViewModel(),
    nowPlayingViewModel: NowPlayingViewModel = hiltViewModel()
) {
    val currentTrack by playerConnection.currentTrack.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val duration by playerConnection.playbackDuration.collectAsState()
    val positionState by playerConnection.playbackPosition.collectAsState()

    val lyricsState by lyricsViewModel.uiState.collectAsState()
    var currentTab by remember { mutableStateOf(PlayerTab.ARTWORK) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showAddToPlaylistDialog by remember { mutableStateOf(false) }
    val sleepTimerTimeLeft by playerConnection.sleepTimerTimeLeft.collectAsState()

    var sliderPosition by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(positionState, isDragging) {
        if (!isDragging) {
            sliderPosition = if (duration > 0) positionState.toFloat() / duration else 0f
        }
    }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (true) {
                if (!isDragging) {
                    sliderPosition = if (duration > 0) playerConnection.playbackPosition.value.toFloat() / duration else 0f
                }
                delay(500)
            }
        }
    }

    val context = LocalContext.current
    val rawArtworkUri = currentTrack?.artworkUri
    val highResArtworkUri = remember(rawArtworkUri, currentTrack?.videoId) {
        ThumbnailUtils.getHighResArtworkUrl(rawArtworkUri, currentTrack?.videoId)
    }
    var imageModel by remember(rawArtworkUri, highResArtworkUri) {
        mutableStateOf(highResArtworkUri ?: rawArtworkUri)
    }

    // Shape-morphing artwork animation: larger, rounder & elevated while playing
    val artCornerRadius by animateDpAsState(
        targetValue = if (isPlaying) 28.dp else 18.dp,
        animationSpec = tween(350),
        label = "artCorner"
    )
    val artScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.93f,
        animationSpec = tween(350),
        label = "artScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssNight)
    ) {
        // Blurred album art atmospheric glow — album art remains the loudest color on screen
        if (imageModel != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageModel)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(64.dp)
                    .alpha(0.38f),
                contentScale = ContentScale.Crop
            )
        }

        // Dawn FM Deep Abyss vignette overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            DeepAbyss.copy(alpha = 0.55f),
                            AbyssNight.copy(alpha = 0.72f),
                            AbyssNight.copy(alpha = 0.95f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp)
                .statusBarsPadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Floating Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .height(52.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassIconButton(
                    onClick = onBack,
                    icon = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Back"
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        color = PaleMist
                    )
                    Text(
                        text = "103.5 Dawn FM",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedCyan
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassIconButton(
                        onClick = {
                            currentTab = if (currentTab == PlayerTab.LYRICS) PlayerTab.ARTWORK else PlayerTab.LYRICS
                        },
                        icon = Icons.Default.FormatAlignLeft,
                        contentDescription = "Lyrics",
                        isActive = currentTab == PlayerTab.LYRICS
                    )
                    LiquidGlassIconButton(
                        onClick = {
                            currentTab = if (currentTab == PlayerTab.QUEUE) PlayerTab.ARTWORK else PlayerTab.QUEUE
                        },
                        icon = Icons.Default.Menu,
                        contentDescription = "Queue",
                        isActive = currentTab == PlayerTab.QUEUE
                    )
                }
            }

            // Central Area: Shape-Morphing Cover Art OR Lyrics OR Queue
            when (currentTab) {
                PlayerTab.ARTWORK -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(imageModel)
                                .crossfade(true)
                                .build(),
                            onError = {
                                if (imageModel != rawArtworkUri && rawArtworkUri != null) {
                                    imageModel = rawArtworkUri
                                }
                            },
                            contentDescription = currentTrack?.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp)
                                .aspectRatio(1f)
                                .graphicsLayer {
                                    scaleX = artScale
                                    scaleY = artScale
                                }
                                .shadow(
                                    elevation = 24.dp,
                                    shape = RoundedCornerShape(artCornerRadius),
                                    ambientColor = DeepAbyss,
                                    spotColor = SteelBlue.copy(alpha = 0.5f)
                                )
                                .clip(RoundedCornerShape(artCornerRadius))
                                .background(AbyssSurfaceContainer)
                                .border(
                                    1.dp,
                                    PaleMist.copy(alpha = 0.18f),
                                    RoundedCornerShape(artCornerRadius)
                                )
                                .clickable { currentTab = PlayerTab.LYRICS },
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                PlayerTab.LYRICS -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 18.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(AbyssSurface.copy(alpha = 0.72f))
                            .border(1.dp, SteelBlue.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                            .clickable { currentTab = PlayerTab.ARTWORK }
                    ) {
                        if (lyricsState.isLoading) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = SilverGray)
                            }
                        } else if (lyricsState.isInstrumental) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Instrumental",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = PaleMist
                                )
                            }
                        } else if (lyricsState.error != null && lyricsState.syncedLines.isEmpty() && lyricsState.plainLyrics == null) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = lyricsState.error ?: "No lyrics found",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PaleMist,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        } else if (lyricsState.syncedLines.isNotEmpty()) {
                            val listState = rememberLazyListState()
                            val activeIndex = lyricsState.activeLineIndex

                            LaunchedEffect(activeIndex) {
                                if (activeIndex >= 0) {
                                    listState.animateScrollToItem(maxOf(0, activeIndex - 2))
                                }
                            }

                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(vertical = 100.dp, horizontal = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                itemsIndexed(lyricsState.syncedLines) { index, line ->
                                    val isActive = index == activeIndex
                                    Text(
                                        text = line.text,
                                        style = if (isActive) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.bodyLarge,
                                        color = if (isActive) MistInkPrimary else PaleMist.copy(alpha = 0.42f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { playerConnection.seekTo(line.timeMs) }
                                            .padding(vertical = 4.dp),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else if (lyricsState.plainLyrics != null) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                item {
                                    Text(
                                        text = lyricsState.plainLyrics ?: "",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MistInkPrimary.copy(alpha = 0.85f),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                PlayerTab.QUEUE -> {
                    val queue by playerConnection.upcomingQueue.collectAsState()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 18.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(AbyssSurface.copy(alpha = 0.76f))
                            .border(1.dp, SteelBlue.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                    ) {
                        if (queue.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No upcoming songs", color = PaleMist)
                            }
                        } else {
                            val listState = rememberLazyListState()
                            var draggedItemIndex by remember { mutableStateOf<Int?>(null) }
                            var dragOffsetY by remember { mutableStateOf(0f) }
                            val density = LocalDensity.current
                            val itemHeightPx = with(density) { 72.dp.toPx() }

                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "UP NEXT (${queue.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = PaleMist
                                    )
                                    TextButton(onClick = { playerConnection.clearQueue() }) {
                                        Text(
                                            text = "CLEAR ALL",
                                            color = SilverGray,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    itemsIndexed(queue) { index, track ->
                                        val isCurrent = currentTrack?.videoId == track.videoId
                                        val isDraggingThis = draggedItemIndex == index
                                        val graphicsModifier = if (isDraggingThis) {
                                            Modifier
                                                .zIndex(5f)
                                                .graphicsLayer {
                                                    translationY = dragOffsetY
                                                    scaleX = 1.03f
                                                    scaleY = 1.03f
                                                    shadowElevation = 8.dp.toPx()
                                                }
                                        } else {
                                            Modifier
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(graphicsModifier)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    if (isCurrent) DeepAbyss.copy(alpha = 0.55f)
                                                    else AbyssSurfaceContainer.copy(alpha = 0.72f)
                                                )
                                                .clickable { playerConnection.skipToUpcomingQueueItem(index) }
                                                .padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DragHandle,
                                                contentDescription = "Drag Handle",
                                                tint = PaleMist.copy(alpha = 0.5f),
                                                modifier = Modifier
                                                    .padding(end = 8.dp)
                                                    .pointerInput(index) {
                                                        detectDragGestures(
                                                            onDragStart = {
                                                                draggedItemIndex = index
                                                                dragOffsetY = 0f
                                                            },
                                                            onDragEnd = {
                                                                draggedItemIndex = null
                                                                dragOffsetY = 0f
                                                            },
                                                            onDragCancel = {
                                                                draggedItemIndex = null
                                                                dragOffsetY = 0f
                                                            },
                                                            onDrag = { change, dragAmount ->
                                                                change.consume()
                                                                dragOffsetY += dragAmount.y
                                                                val currentIndex = draggedItemIndex ?: return@detectDragGestures
                                                                if (dragOffsetY > itemHeightPx && currentIndex < queue.size - 1) {
                                                                    playerConnection.moveUpcomingTrack(currentIndex, currentIndex + 1)
                                                                    draggedItemIndex = currentIndex + 1
                                                                    dragOffsetY -= itemHeightPx
                                                                } else if (dragOffsetY < -itemHeightPx && currentIndex > 0) {
                                                                    playerConnection.moveUpcomingTrack(currentIndex, currentIndex - 1)
                                                                    draggedItemIndex = currentIndex - 1
                                                                    dragOffsetY += itemHeightPx
                                                                }
                                                            }
                                                        )
                                                    }
                                            )
                                            AsyncImage(
                                                model = track.thumbnail,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(AbyssSurfaceHigh),
                                                contentScale = ContentScale.Crop
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = track.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = if (isCurrent) SilverGray else MistInkPrimary,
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
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                if (index > 0) {
                                                    IconButton(
                                                        onClick = { playerConnection.moveUpcomingTrack(index, index - 1) },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.ArrowUpward,
                                                            contentDescription = "Move Up",
                                                            tint = PaleMist,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                if (index < queue.size - 1) {
                                                    IconButton(
                                                        onClick = { playerConnection.moveUpcomingTrack(index, index + 1) },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.ArrowDownward,
                                                            contentDescription = "Move Down",
                                                            tint = PaleMist,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { playerConnection.removeUpcomingTrackAt(index) },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Remove",
                                                        tint = MutedCyan,
                                                        modifier = Modifier.size(16.dp)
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

            // Bottom Metadata + Progress + Floating Liquid Glass Controls Dock
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Song Title, Artist, Add (+), Silver Heart (♥)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentTrack?.title ?: "No track playing",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MistInkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = currentTrack?.artist ?: "Unknown Artist",
                            style = MaterialTheme.typography.bodyLarge,
                            color = PaleMist,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val isLiked by nowPlayingViewModel.isCurrentTrackLiked.collectAsState()
                    val isDownloaded by nowPlayingViewModel.isCurrentTrackDownloaded.collectAsState()
                    val isDownloading by nowPlayingViewModel.isCurrentTrackDownloading.collectAsState()

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiquidGlassIconButton(
                            onClick = { nowPlayingViewModel.toggleDownload() },
                            icon = if (isDownloaded) Icons.Default.DownloadDone else Icons.Default.Download,
                            contentDescription = when {
                                isDownloading -> "Downloading"
                                isDownloaded -> "Remove offline copy"
                                else -> "Download offline"
                            },
                            tint = if (isDownloaded || isDownloading) SilverGray else PaleMist,
                            isActive = isDownloaded || isDownloading
                        )
                        LiquidGlassIconButton(
                            onClick = {
                                nowPlayingViewModel.loadPlaylists()
                                showAddToPlaylistDialog = true
                            },
                            icon = Icons.Default.Add,
                            contentDescription = "Add to Playlist",
                            tint = PaleMist
                        )
                        LiquidGlassIconButton(
                            onClick = { nowPlayingViewModel.toggleLike() },
                            icon = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (isLiked) "Unlike" else "Like",
                            tint = if (isLiked) SilverGray else PaleMist,
                            isActive = isLiked
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Progress Slider (SilverGray active track & thumb)
                Slider(
                    value = sliderPosition,
                    onValueChange = {
                        isDragging = true
                        sliderPosition = it
                    },
                    onValueChangeFinished = {
                        isDragging = false
                        playerConnection.seekTo((sliderPosition * duration).toLong())
                    },
                    colors = SliderDefaults.colors(
                        activeTrackColor = SilverGray,
                        inactiveTrackColor = SteelBlue.copy(alpha = 0.30f),
                        thumbColor = SilverGray
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val currentPosMs = (sliderPosition * duration).toLong()
                    Text(
                        text = formatTime(currentPosMs),
                        style = MaterialTheme.typography.bodySmall,
                        color = PaleMist
                    )
                    Text(
                        text = formatTime(duration),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedCyan
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Floating Liquid Glass Playback Controls Dock
                val shuffleEnabled by playerConnection.shuffleModeEnabled.collectAsState()
                val repeatMode by playerConnection.repeatMode.collectAsState()

                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp),
                    shape = RoundedCornerShape(32.dp),
                    ambientArtworkUri = rawArtworkUri,
                    elevation = 18.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { playerConnection.toggleShuffleMode() }) {
                            Icon(
                                imageVector = Icons.Default.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (shuffleEnabled) SilverGray else PaleMist.copy(alpha = 0.6f),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        IconButton(onClick = { playerConnection.skipToPrevious() }) {
                            Icon(
                                imageVector = Icons.Default.SkipPrevious,
                                contentDescription = "Previous",
                                tint = MistInkPrimary,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        // Primary Action: Silver-mist M3 expressive rounded square/pill play button
                        val playButtonCorner by animateDpAsState(
                            targetValue = if (isPlaying) 22.dp else 34.dp,
                            animationSpec = tween(250),
                            label = "playCorner"
                        )
                        Surface(
                            onClick = { playerConnection.togglePlayPause() },
                            modifier = Modifier.size(66.dp),
                            shape = RoundedCornerShape(playButtonCorner),
                            color = SilverGray,
                            contentColor = AbyssOnSilver
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AnimatedContent(targetState = isPlaying, label = "npPlayPause") { playing ->
                                    Icon(
                                        imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (playing) "Pause" else "Play",
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                        }

                        IconButton(onClick = { playerConnection.skipToNext() }) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "Next",
                                tint = MistInkPrimary,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        IconButton(onClick = { playerConnection.toggleRepeatMode() }) {
                            val repeatIcon = when (repeatMode) {
                                androidx.media3.common.Player.REPEAT_MODE_ONE -> Icons.Default.RepeatOne
                                else -> Icons.Default.Repeat
                            }
                            val repeatTint = when (repeatMode) {
                                androidx.media3.common.Player.REPEAT_MODE_OFF -> PaleMist.copy(alpha = 0.6f)
                                else -> SilverGray
                            }
                            Icon(
                                imageVector = repeatIcon,
                                contentDescription = "Repeat",
                                tint = repeatTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Secondary Action Pills: Timer, Volume, Share
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SecondaryActionPill(
                        icon = Icons.Default.AccessTime,
                        label = if (sleepTimerTimeLeft > 0) formatTimerTime(sleepTimerTimeLeft) else "Timer",
                        isActive = sleepTimerTimeLeft > 0,
                        modifier = Modifier.weight(1f),
                        onClick = { showSleepTimerDialog = true }
                    )

                    SecondaryActionPill(
                        icon = Icons.Default.BluetoothAudio,
                        label = "Bluetooth",
                        isActive = false,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            try {
                                val intent = android.content.Intent("com.android.settings.panel.action.MEDIA_OUTPUT").apply {
                                    putExtra("com.android.settings.panel.extra.PACKAGE_NAME", context.packageName)
                                }
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                try {
                                    context.startActivity(android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
                                } catch (_: Exception) {
                                }
                            }
                        }
                    )

                    SecondaryActionPill(
                        icon = Icons.Default.Share,
                        label = "Share",
                        isActive = false,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val shareUrl = "https://cantio.dpdns.org/track/${currentTrack?.videoId ?: ""}"
                            val sendIntent = android.content.Intent().apply {
                                action = android.content.Intent.ACTION_SEND
                                putExtra(
                                    android.content.Intent.EXTRA_TEXT,
                                    "Listen to \"${currentTrack?.title ?: ""}\" on Cantio: $shareUrl"
                                )
                                type = "text/plain"
                            }
                            context.startActivity(android.content.Intent.createChooser(sendIntent, null))
                        }
                    )
                }
            }
        }
    }

    if (showAddToPlaylistDialog && currentTrack != null) {
        val playlists by nowPlayingViewModel.playlists.collectAsState()
        AddToQueueOrPlaylistDialog(
            track = Track(
                videoId = currentTrack!!.videoId,
                title = currentTrack!!.title,
                artist = currentTrack!!.artist,
                thumbnail = currentTrack!!.artworkUri,
                duration = (playerConnection.playbackDuration.value / 1000).toInt().takeIf { it > 0 }
            ),
            playlists = playlists,
            onAddToQueue = { },
            onPlayNext = { },
            onAddToPlaylist = { playlistId ->
                nowPlayingViewModel.addCurrentTrackToPlaylist(playlistId)
            },
            onDismiss = { showAddToPlaylistDialog = false }
        )
    }

    if (showSleepTimerDialog) {
        AlertDialog(
            onDismissRequest = { showSleepTimerDialog = false },
            containerColor = AbyssSurfaceHigh,
            titleContentColor = MistInkPrimary,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Sleep Timer") },
            text = {
                Column {
                    val options = listOf(
                        "Off" to 0,
                        "15 Minutes" to 15,
                        "30 Minutes" to 30,
                        "45 Minutes" to 45,
                        "60 Minutes" to 60
                    )
                    options.forEach { (label, durationMinutes) ->
                        val selected = (durationMinutes == 0 && sleepTimerTimeLeft == 0L) ||
                            (durationMinutes > 0 && sleepTimerTimeLeft > 0L &&
                                kotlin.math.abs(sleepTimerTimeLeft - durationMinutes * 60 * 1000L) < 10000L)
                        TextButton(
                            onClick = {
                                if (durationMinutes == 0) {
                                    playerConnection.cancelSleepTimer()
                                } else {
                                    playerConnection.startSleepTimer(durationMinutes)
                                }
                                showSleepTimerDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (selected) SilverGray else PaleMist
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepTimerDialog = false }) {
                    Text("Close", color = SilverGray)
                }
            }
        )
    }
}

@Composable
private fun SecondaryActionPill(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = CircleShape,
        color = if (isActive) SilverGray else AbyssSurfaceContainer.copy(alpha = 0.8f),
        contentColor = if (isActive) AbyssOnSilver else PaleMist,
        border = BorderStroke(
            1.dp,
            if (isActive) SilverGray else SteelBlue.copy(alpha = 0.28f)
        )
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isActive) AbyssOnSilver else PaleMist,
                maxLines = 1
            )
        }
    }
}

private fun formatTime(ms: Long): String {
    if (ms <= 0) return "0:00"
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%d:%02d", minutes, seconds)
}

private fun formatTimerTime(ms: Long): String {
    val seconds = (ms / 1000) % 60
    val minutes = (ms / (1000 * 60)) % 60
    return String.format("%02d:%02d", minutes, seconds)
}
