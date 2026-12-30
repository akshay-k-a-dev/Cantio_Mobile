package com.appplayer.music.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.appplayer.music.data.api.models.Playlist
import com.appplayer.music.data.api.models.PlaylistTrack
import com.appplayer.music.data.api.models.Track
import com.appplayer.music.data.repository.ApiResult
import com.appplayer.music.data.repository.MusicRepository
import com.appplayer.music.data.repository.OfflineRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PlaylistDetailUiState(
    val isLoading: Boolean = false,
    val playlist: Playlist? = null,
    val isOfflineCopy: Boolean = false,
    val error: String? = null,
    val isNetworkError: Boolean = false,
    val isRemoving: String? = null,
    val isUpdatingPublic: Boolean = false,
    val isPlaylistDownloaded: Boolean = false,
    val isPlaylistDownloading: Boolean = false,
    val downloadedTrackIds: Set<String> = emptySet(),
    val downloadingTrackIds: Set<String> = emptySet()
)

@HiltViewModel
class PlaylistDetailViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val offlineRepository: OfflineRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val playlistId: String = checkNotNull(savedStateHandle["playlistId"])

    private val _uiState = MutableStateFlow(PlaylistDetailUiState(isLoading = true))
    val uiState: StateFlow<PlaylistDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            offlineRepository.savedPlaylists.collect { playlists ->
                _uiState.update { it.copy(isPlaylistDownloaded = playlists.any { p -> p.id == playlistId }) }
            }
        }
        viewModelScope.launch {
            offlineRepository.downloadingPlaylistIds.collect { ids ->
                _uiState.update { it.copy(isPlaylistDownloading = ids.contains(playlistId)) }
            }
        }
        viewModelScope.launch {
            offlineRepository.savedTracks.collect { tracks ->
                _uiState.update { it.copy(downloadedTrackIds = tracks.map { t -> t.videoId }.toSet()) }
            }
        }
        viewModelScope.launch {
            offlineRepository.downloadingTrackIds.collect { ids ->
                _uiState.update { it.copy(downloadingTrackIds = ids) }
            }
        }
        loadPlaylist()
    }

    fun loadPlaylist() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, isNetworkError = false) }
            val result = musicRepository.getPlaylist(playlistId)
            if (result is ApiResult.Success) {
                _uiState.update {
                    it.copy(isLoading = false, playlist = result.data, isOfflineCopy = false, isRemoving = null)
                }
            } else {
                when (val publicResult = musicRepository.getPublicPlaylist(playlistId)) {
                    is ApiResult.Success -> _uiState.update {
                        it.copy(isLoading = false, playlist = publicResult.data, isOfflineCopy = false, isRemoving = null)
                    }
                    is ApiResult.Error -> {
                        val offline = offlineRepository.getOfflinePlaylist(playlistId)
                        if (offline != null) {
                            val reconstructed = Playlist(
                                id = offline.id,
                                userId = "",
                                name = offline.name,
                                description = offline.description,
                                thumbnail = offline.thumbnail,
                                isPublic = false,
                                shareSlug = null,
                                createdAt = "",
                                updatedAt = "",
                                tracks = offline.tracks.mapIndexed { idx, t ->
                                    PlaylistTrack(
                                        id = t.videoId,
                                        playlistId = offline.id,
                                        trackId = t.videoId,
                                        title = t.title,
                                        artist = t.artist,
                                        thumbnail = t.thumbnail,
                                        duration = t.duration,
                                        position = idx
                                    )
                                }
                            )
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    playlist = reconstructed,
                                    isOfflineCopy = true,
                                    error = null,
                                    isNetworkError = false
                                )
                            }
                        } else {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    error = publicResult.message,
                                    isNetworkError = publicResult.isNetworkError
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun downloadPlaylist() {
        val playlist = _uiState.value.playlist ?: return
        offlineRepository.downloadPlaylist(playlist)
    }

    fun removeDownloadedPlaylist() {
        offlineRepository.removeDownloadedPlaylist(playlistId)
    }

    fun downloadTrack(track: Track) {
        offlineRepository.downloadTrack(track)
    }

    fun removeDownloadedTrack(videoId: String) {
        offlineRepository.removeDownloadedTrack(videoId)
    }

    fun removeTrack(trackId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRemoving = trackId) }
            when (val result = musicRepository.removeTrackFromPlaylist(playlistId, trackId)) {
                is ApiResult.Success -> loadPlaylist()
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isRemoving = null, error = result.message, isNetworkError = result.isNetworkError)
                    }
                }
            }
        }
    }

    fun togglePublic(isPublic: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingPublic = true) }
            when (val result = musicRepository.updatePlaylist(playlistId, isPublic = isPublic)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isUpdatingPublic = false, playlist = result.data) }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isUpdatingPublic = false, error = result.message, isNetworkError = result.isNetworkError)
                    }
                }
            }
        }
    }
}
