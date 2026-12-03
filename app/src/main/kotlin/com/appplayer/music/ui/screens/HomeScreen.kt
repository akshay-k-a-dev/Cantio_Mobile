package com.appplayer.music.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.appplayer.music.data.api.models.Blend
import com.appplayer.music.data.api.models.Track
import com.appplayer.music.playback.PlayerConnection
import com.appplayer.music.ui.components.DawnFmFilterPill
import com.appplayer.music.ui.components.DawnFmRadioDial
import com.appplayer.music.ui.components.LiquidGlassIconButton
import com.appplayer.music.ui.components.LiquidGlassSurface
import com.appplayer.music.ui.theme.*
import com.appplayer.music.viewmodel.HomeViewModel
import java.util.Calendar

private enum class HomeMoodFilter(val label: String) {
    ALL("All"),
    FOCUS("Focus"),
    LATE_NIGHT("Late night"),
    HINDI("Hindi"),
    BLENDS("Blends")
}

@Composable
fun HomeScreen(
    playerConnection: PlayerConnection,
    onNavigateToNowPlaying: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToPlaylist: (String) -> Unit = {},
    onNavigateToBlend: (String) -> Unit = {},
    onNavigateToLibrary: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val currentTrack by playerConnection.currentTrack.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val playbackPosition by playerConnection.playbackPosition.collectAsState()
    val playbackDuration by playerConnection.playbackDuration.collectAsState()

    var selectedFilter by remember { mutableStateOf(HomeMoodFilter.ALL) }
    val bottomDockPadding = LocalBottomDockPadding.current

    val progressFraction = if (playbackDuration > 0) {
        (playbackPosition.toFloat() / playbackDuration.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val greetingText = remember(uiState.userName) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val timeGreeting = when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
        val firstName = uiState.userName
            ?.trim()
            ?.substringBefore(" ")
            ?.takeIf { it.isNotBlank() }
        if (firstName != null) "$timeGreeting, $firstName" else timeGreeting
    }

    val subGreeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> "Dawn is a good time for new music"
            in 12..17 -> "Tuned to your afternoon frequency"
            else -> "Late night frequencies, tuned for you"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssNight),
        contentPadding = PaddingValues(bottom = bottomDockPadding)
    ) {
        // Atmospheric Dawn FM Header + Radio Dial + Mood Chips
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                DeepAbyss.copy(alpha = 0.62f),
                                SteelBlue.copy(alpha = 0.14f),
                                AbyssNight
                            )
                        )
                    )
                    .statusBarsPadding()
                    .padding(top = 18.dp, bottom = 8.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = greetingText,
                                style = MaterialTheme.typography.headlineLarge,
                                color = MistInkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = subGreeting,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PaleMist
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        LiquidGlassIconButton(
                            onClick = onNavigateToSettings,
                            icon = Icons.Default.Settings,
                            contentDescription = "Settings"
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    DawnFmRadioDial(
                        isPlaying = isPlaying,
                        progressFraction = progressFraction,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )

                    Spacer(Modifier.height(14.dp))

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(HomeMoodFilter.entries) { filter ->
                            DawnFmFilterPill(
                                label = filter.label,
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter }
                            )
                        }
                    }
                }
            }
        }

        // "Now on air" Floating Liquid Glass Resume Card
        item {
            val recs = uiState.recommendations
            val fallbackTrack = recs?.recentlyPlayed?.firstOrNull()
                ?: recs?.forYou?.firstOrNull()
                ?: uiState.popularTracks.firstOrNull()

            val activeTitle = currentTrack?.title ?: fallbackTrack?.title
            val activeArtist = currentTrack?.artist ?: fallbackTrack?.artist
            val activeArt = currentTrack?.artworkUri ?: fallbackTrack?.thumbnail

            if (activeTitle != null && activeArtist != null) {
                val timeMeta = if (currentTrack != null && playbackDuration > 0L) {
                    "${formatDurationMs(playbackPosition)} of ${formatDurationMs(playbackDuration)}"
                } else if (fallbackTrack?.duration != null && fallbackTrack.duration > 0) {
                    formatDurationSec(fallbackTrack.duration)
                } else {
                    "Ready to resume"
                }

                Spacer(Modifier.height(8.dp))
                NowOnAirResumeCard(
                    title = activeTitle,
                    subtitle = "$activeArtist · $timeMeta",
                    artworkUri = activeArt,
                    isPlaying = currentTrack != null && isPlaying,
                    onPlayPauseClick = {
                        if (currentTrack != null) {
                            playerConnection.togglePlayPause()
                        } else if (fallbackTrack != null) {
                            playerConnection.playWithRecommendations(fallbackTrack)
                            onNavigateToNowPlaying()
                        }
                    },
                    onCardClick = {
                        if (currentTrack != null) {
                            onNavigateToNowPlaying()
                        } else if (fallbackTrack != null) {
                            playerConnection.playWithRecommendations(fallbackTrack)
                            onNavigateToNowPlaying()
                        }
                    },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(Modifier.height(16.dp))
            }
        }

        if (uiState.isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = SilverGray)
                }
            }
        } else if (uiState.error != null) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = AbyssSurfaceContainer,
                    border = BorderStroke(1.dp, SteelBlue.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Signal lost on Dawn FM", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = uiState.error ?: "Unable to tune recommendations",
                            style = MaterialTheme.typography.bodySmall,
                            color = PaleMist
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { viewModel.refresh() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SilverGray,
                                contentColor = AbyssOnSilver
                            ),
                            shape = CircleShape
                        ) {
                            Text("Retune")
                        }
                    }
                }
            }
        } else {
            val recs = uiState.recommendations

            if (selectedFilter == HomeMoodFilter.BLENDS) {
                item {
                    SectionHeader("Your Blends")
                }
                if (uiState.blends.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = AbyssSurfaceContainer
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "No active blends yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MistInkPrimary
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Invite a friend from Library to tune a shared station.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PaleMist
                                )
                                Spacer(Modifier.height(12.dp))
                                FilledTonalButton(
                                    onClick = onNavigateToLibrary,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = SilverGray,
                                        contentColor = AbyssOnSilver
                                    )
                                ) {
                                    Text("Open Library")
                                }
                            }
                        }
                    }
                } else {
                    items(uiState.blends) { blend ->
                        HomeBlendItem(
                            blend = blend,
                            onClick = { onNavigateToBlend(blend.id) }
                        )
                    }
                }
            } else {
                // Filter tracks cleanly for mood pills without ever hiding everything if metadata lacks tags
                val allForYou = recs?.forYou.orEmpty()
                val allRecently = recs?.recentlyPlayed.orEmpty()
                val allDiscovered = uiState.discoveredTracks
                val allPopular = uiState.popularTracks
                val allMostPlayed = recs?.mostPlayed.orEmpty()

                val madeForYouTracks = when (selectedFilter) {
                    HomeMoodFilter.FOCUS -> allDiscovered.ifEmpty { allForYou }
                    HomeMoodFilter.LATE_NIGHT -> allRecently.ifEmpty { allMostPlayed }.ifEmpty { allForYou }
                    HomeMoodFilter.HINDI -> {
                        val combined = (allForYou + allPopular + allDiscovered + allRecently).distinctBy { it.videoId }
                        val hindiMatched = combined.filter { looksHindi(it) }
                        hindiMatched.ifEmpty { allForYou }
                    }
                    else -> allForYou
                }

                // 1. Made for you (large shape-morphing covers)
                if (madeForYouTracks.isNotEmpty()) {
                    item {
                        SectionHeader(
                            when (selectedFilter) {
                                HomeMoodFilter.FOCUS -> "Tuned for focus"
                                HomeMoodFilter.LATE_NIGHT -> "Late night transmission"
                                HomeMoodFilter.HINDI -> "Hindi airwaves"
                                else -> "Made for you"
                            }
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(madeForYouTracks.take(10)) { track ->
                                FeaturedTrackCard(
                                    track = track,
                                    coverShape = RoundedCornerShape(
                                        topStart = 28.dp,
                                        topEnd = 12.dp,
                                        bottomStart = 12.dp,
                                        bottomEnd = 28.dp
                                    ),
                                    onClick = {
                                        playerConnection.playWithRecommendations(track)
                                        onNavigateToNowPlaying()
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                }

                // 2. Quick picks (2-column compact M3 tonal grid with small square-ish covers)
                val quickPickItems = buildQuickPicks(
                    likedTracksCount = uiState.likedTracks.size,
                    likedThumb = uiState.likedTracks.firstOrNull()?.thumbnail,
                    playlists = uiState.playlists,
                    fallbackTracks = (allRecently + allForYou).distinctBy { it.videoId }
                )
                if (quickPickItems.isNotEmpty() && selectedFilter == HomeMoodFilter.ALL) {
                    item {
                        SectionHeader("Quick picks")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            quickPickItems.chunked(2).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { pick ->
                                        QuickPickTile(
                                            item = pick,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                when (pick) {
                                                    is QuickPickItem.LikedSongs -> {
                                                        if (uiState.likedTracks.isNotEmpty()) {
                                                            val queue = uiState.likedTracks.map {
                                                                Track(it.trackId, it.title, it.artist, it.thumbnail, it.duration)
                                                            }
                                                            playerConnection.playQueue(queue, 0)
                                                            onNavigateToNowPlaying()
                                                        } else {
                                                            onNavigateToLibrary()
                                                        }
                                                    }
                                                    is QuickPickItem.UserPlaylist -> {
                                                        onNavigateToPlaylist(pick.playlistId)
                                                    }
                                                    is QuickPickItem.SuggestedTrack -> {
                                                        playerConnection.playWithRecommendations(pick.track)
                                                        onNavigateToNowPlaying()
                                                    }
                                                }
                                            }
                                        )
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                }

                // 3. Discover something new (medium soft-rounded covers)
                if (allDiscovered.isNotEmpty()) {
                    item {
                        SectionHeader("Discover something new")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(allDiscovered.take(10)) { track ->
                                TrackCard(
                                    track = track,
                                    coverShape = RoundedCornerShape(18.dp),
                                    onClick = {
                                        playerConnection.playWithRecommendations(track)
                                        onNavigateToNowPlaying()
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                }

                // 4. What others love
                if (allPopular.isNotEmpty()) {
                    item {
                        SectionHeader("What others love")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(allPopular.take(10)) { track ->
                                TrackCard(
                                    track = track,
                                    coverShape = RoundedCornerShape(18.dp),
                                    onClick = {
                                        playerConnection.playWithRecommendations(track)
                                        onNavigateToNowPlaying()
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                }

                // 5. Continue listening (solid tonal list rows)
                if (allRecently.isNotEmpty()) {
                    item { SectionHeader("Continue listening") }
                    items(allRecently.take(5)) { track ->
                        TrackListItem(track = track, onClick = {
                            playerConnection.playWithRecommendations(track)
                            onNavigateToNowPlaying()
                        })
                    }
                    item { Spacer(Modifier.height(10.dp)) }
                }

                // 6. Your favorites
                if (allMostPlayed.isNotEmpty()) {
                    item {
                        SectionHeader("Your favorites")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(allMostPlayed.take(8)) { track ->
                                TrackCard(
                                    track = track,
                                    coverShape = RoundedCornerShape(18.dp),
                                    onClick = {
                                        playerConnection.playWithRecommendations(track)
                                        onNavigateToNowPlaying()
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                }

                // 7. Top artists
                if (recs?.topArtists?.isNotEmpty() == true) {
                    item { SectionHeader("Top artists") }
                    items(recs.topArtists) { artist ->
                        if (artist.tracks.isNotEmpty()) {
                            ArtistSection(
                                name = artist.name,
                                tracks = artist.tracks,
                                onTrackClick = { track ->
                                    playerConnection.playQueue(artist.tracks, artist.tracks.indexOf(track))
                                    onNavigateToNowPlaying()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NowOnAirResumeCard(
    title: String,
    subtitle: String,
    artworkUri: String?,
    isPlaying: Boolean,
    onPlayPauseClick: () -> Unit,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCardClick() },
        shape = RoundedCornerShape(24.dp),
        ambientArtworkUri = artworkUri,
        elevation = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) SilverGray else MutedCyan)
                )
                Text(
                    text = "NOW ON AIR",
                    style = MaterialTheme.typography.labelSmall,
                    color = PaleMist
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AsyncImage(
                    model = artworkUri,
                    contentDescription = title,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(AbyssSurfaceContainer),
                    contentScale = ContentScale.Crop
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MistInkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = PaleMist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledIconButton(
                    onClick = onPlayPauseClick,
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = SilverGray,
                        contentColor = AbyssOnSilver
                    )
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play"
                    )
                }
            }
        }
    }
}

private sealed class QuickPickItem {
    abstract val label: String
    data class LikedSongs(override val label: String, val thumbnail: String?) : QuickPickItem()
    data class UserPlaylist(val playlistId: String, override val label: String, val thumbnail: String?) : QuickPickItem()
    data class SuggestedTrack(val track: Track, override val label: String) : QuickPickItem()
}

private fun buildQuickPicks(
    likedTracksCount: Int,
    likedThumb: String?,
    playlists: List<com.appplayer.music.data.api.models.Playlist>,
    fallbackTracks: List<Track>
): List<QuickPickItem> {
    val items = mutableListOf<QuickPickItem>()
    if (likedTracksCount > 0 || playlists.isNotEmpty() || fallbackTracks.isNotEmpty()) {
        items.add(QuickPickItem.LikedSongs("Liked songs", likedThumb))
    }
    playlists.take(3).forEach { playlist ->
        items.add(
            QuickPickItem.UserPlaylist(
                playlistId = playlist.id,
                label = playlist.name,
                thumbnail = playlist.thumbnail
            )
        )
    }
    if (items.size < 4) {
        val needed = 4 - items.size
        fallbackTracks.take(needed).forEach { track ->
            items.add(QuickPickItem.SuggestedTrack(track, track.title))
        }
    }
    return items.take(4)
}

@Composable
private fun QuickPickTile(
    item: QuickPickItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(58.dp),
        shape = RoundedCornerShape(14.dp),
        color = AbyssSurfaceContainer,
        border = BorderStroke(1.dp, SteelBlue.copy(alpha = 0.18f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (item) {
                is QuickPickItem.LikedSongs -> {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp, topEnd = 6.dp, bottomEnd = 6.dp))
                            .background(
                                Brush.linearGradient(listOf(DeepAbyss, SteelBlue))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = SilverGray,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                is QuickPickItem.UserPlaylist -> {
                    if (!item.thumbnail.isNullOrBlank()) {
                        AsyncImage(
                            model = item.thumbnail,
                            contentDescription = item.label,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(AbyssSurfaceHigh),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(AbyssSurfaceHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QueueMusic,
                                contentDescription = null,
                                tint = PaleMist,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
                is QuickPickItem.SuggestedTrack -> {
                    AsyncImage(
                        model = item.track.thumbnail,
                        contentDescription = item.label,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(AbyssSurfaceHigh),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            Text(
                text = item.label,
                style = MaterialTheme.typography.titleSmall,
                color = MistInkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun HomeBlendItem(
    blend: Blend,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp),
        shape = RoundedCornerShape(16.dp),
        color = AbyssSurfaceContainer,
        border = BorderStroke(1.dp, SteelBlue.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(DeepAbyss, MutedCyan))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.People, contentDescription = null, tint = SilverGray)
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
                    text = "${blend.user1?.name ?: blend.user1?.username ?: "You"} & ${blend.user2?.name ?: blend.user2?.username ?: "Friend"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = PaleMist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        color = MistInkPrimary,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
    )
}

@Composable
fun FeaturedTrackCard(
    track: Track,
    coverShape: Shape,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(156.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() },
        horizontalAlignment = Alignment.Start
    ) {
        AsyncImage(
            model = track.thumbnail,
            contentDescription = track.title,
            modifier = Modifier
                .size(156.dp)
                .clip(coverShape)
                .background(AbyssSurfaceContainer),
            contentScale = ContentScale.Crop
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleSmall,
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

@Composable
fun TrackCard(
    track: Track,
    coverShape: Shape = RoundedCornerShape(16.dp),
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(140.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        horizontalAlignment = Alignment.Start
    ) {
        AsyncImage(
            model = track.thumbnail,
            contentDescription = track.title,
            modifier = Modifier
                .size(140.dp)
                .clip(coverShape)
                .background(AbyssSurfaceContainer),
            contentScale = ContentScale.Crop
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MistInkPrimary
        )
        Text(
            text = track.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MutedCyan,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TrackListItem(track: Track, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        color = AbyssSurfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "Play",
                tint = SilverGray,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun ArtistSection(
    name: String,
    tracks: List<Track>,
    onTrackClick: (Track) -> Unit
) {
    Column(modifier = Modifier.padding(bottom = 10.dp)) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            color = PaleMist,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
        )
        tracks.take(3).forEach { track ->
            TrackListItem(track = track, onClick = { onTrackClick(track) })
        }
    }
}

private fun looksHindi(track: Track): Boolean {
    val text = "${track.title} ${track.artist}".lowercase()
    val keywords = listOf(
        "arijit", "shreya", "pritam", "rahman", "atif", "sonu", "bela",
        "kishore", "lata", "diljit", "badshah", "neha", "darshan", "jubin",
        "sunidhi", "shankar", "mohit", "kk", "hindi", "bollywood", "ghungroo", "koyla"
    )
    return keywords.any { text.contains(it) }
}

private fun formatDurationMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format("%d:%02d", min, sec)
}

private fun formatDurationSec(seconds: Int): String {
    if (seconds <= 0) return "0:00"
    val min = seconds / 60
    val sec = seconds % 60
    return String.format("%d:%02d", min, sec)
}
