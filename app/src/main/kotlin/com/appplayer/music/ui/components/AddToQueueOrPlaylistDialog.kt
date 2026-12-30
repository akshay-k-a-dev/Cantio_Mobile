package com.appplayer.music.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.appplayer.music.data.api.models.Playlist
import com.appplayer.music.data.api.models.Track
import com.appplayer.music.ui.theme.*

@Composable
fun AddToQueueOrPlaylistDialog(
    track: Track,
    playlists: List<Playlist>,
    onAddToQueue: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToPlaylist: (String) -> Unit,
    onDismiss: () -> Unit,
    isDownloaded: Boolean = false,
    isDownloading: Boolean = false,
    onToggleDownload: (() -> Unit)? = null
) {
    var showPlaylistSelection by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AbyssSurfaceHigh,
        titleContentColor = MistInkPrimary,
        textContentColor = PaleMist,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (showPlaylistSelection) "Add to Playlist" else "Song Options",
                style = MaterialTheme.typography.titleLarge,
                color = MistInkPrimary
            )
        },
        text = {
            if (!showPlaylistSelection) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MistInkPrimary
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PaleMist
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = SteelBlue.copy(alpha = 0.25f)
                    )

                    DialogActionRow(
                        icon = Icons.Default.Queue,
                        label = "Add to Queue",
                        onClick = {
                            onAddToQueue()
                            onDismiss()
                        }
                    )

                    DialogActionRow(
                        icon = Icons.Default.PlayArrow,
                        label = "Play Next",
                        onClick = {
                            onPlayNext()
                            onDismiss()
                        }
                    )

                    DialogActionRow(
                        icon = Icons.Default.PlaylistAdd,
                        label = "Add to Playlist…",
                        onClick = { showPlaylistSelection = true }
                    )

                    if (onToggleDownload != null) {
                        DialogActionRow(
                            icon = if (isDownloaded) Icons.Default.DownloadDone else Icons.Default.Download,
                            label = when {
                                isDownloading -> "Downloading…"
                                isDownloaded -> "Remove offline copy"
                                else -> "Download offline"
                            },
                            onClick = {
                                if (!isDownloading) {
                                    onToggleDownload()
                                }
                                onDismiss()
                            }
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (playlists.isEmpty()) {
                        Text(
                            text = "No playlists found. Create one in the Library tab first.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PaleMist,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(playlists) { playlist ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onAddToPlaylist(playlist.id)
                                            onDismiss()
                                        }
                                        .padding(vertical = 12.dp, horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.List,
                                        contentDescription = null,
                                        tint = SilverGray
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = playlist.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MistInkPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SilverGray)
            }
        }
    )
}

@Composable
private fun DialogActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = SilverGray)
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MistInkPrimary
        )
    }
}
