package com.appplayer.music.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

data class YTMusicDetailUiState(
    val isLoading: Boolean = false,
    val title: String = "",
    val subtitle: String = "",
    val thumbnail: String? = null,
    val tracks: List<Track> = emptyList(),
    val error: String? = null,
    val isNetworkError: Boolean = false,
    val isDownloaded: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadedTrackIds: Set<String> = emptySet(),
    val downloadingTrackIds: Set<String> = emptySet()
)

@HiltViewModel
class YTMusicDetailViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val offlineRepository: OfflineRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val type: String = savedStateHandle.get<String>("type") ?: ""
    private val id: String = savedStateHandle.get<String>("id") ?: ""
    private val offlineKey = "yt_${type}_$id"

    private val _uiState = MutableStateFlow(YTMusicDetailUiState())
    val uiState: StateFlow<YTMusicDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            offlineRepository.savedPlaylists.collect { playlists ->
                _uiState.update { it.copy(isDownloaded = playlists.any { p -> p.id == offlineKey }) }
            }
        }
        viewModelScope.launch {
            offlineRepository.downloadingPlaylistIds.collect { ids ->
                _uiState.update { it.copy(isDownloading = ids.contains(offlineKey)) }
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
        loadDetail()
    }

    fun loadDetail() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, isNetworkError = false) }
            when (type) {
                "playlist" -> {
                    when (val result = musicRepository.getYTMusicPlaylist(id)) {
                        is ApiResult.Success -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    title = "YouTube Playlist",
                                    subtitle = "YT Music Catalog",
                                    tracks = result.data,
                                    thumbnail = if (result.data.isNotEmpty()) result.data.first().thumbnail else null
                                )
                            }
                        }
                        is ApiResult.Error -> showOfflineOrError(result.message, result.isNetworkError)
                    }
                }
                "album" -> {
                    when (val result = musicRepository.getYTMusicAlbum(id)) {
                        is ApiResult.Success -> {
                            val data = result.data
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    title = data.title ?: "Unknown Album",
                                    subtitle = data.artist ?: "Unknown Artist",
                                    thumbnail = data.thumbnail,
                                    tracks = data.tracks ?: emptyList()
                                )
                            }
                        }
                        is ApiResult.Error -> showOfflineOrError(result.message, result.isNetworkError)
                    }
                }
                "artist" -> {
                    when (val result = musicRepository.getYTMusicArtist(id)) {
                        is ApiResult.Success -> {
                            val data = result.data
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    title = data.name ?: "Unknown Artist",
                                    subtitle = data.subscribers ?: "Artist",
                                    thumbnail = data.thumbnail,
                                    tracks = data.tracks ?: emptyList()
                                )
                            }
                        }
                        is ApiResult.Error -> showOfflineOrError(result.message, result.isNetworkError)
                    }
                }
                else -> {
                    _uiState.update { it.copy(isLoading = false, error = "Invalid detail type") }
                }
            }
        }
    }

    private fun showOfflineOrError(message: String, isNetworkError: Boolean) {
        val offline = offlineRepository.getOfflinePlaylist(offlineKey)
        if (offline != null) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    title = offline.name,
                    subtitle = offline.description ?: "Saved offline",
                    thumbnail = offline.thumbnail,
                    tracks = offline.tracks,
                    error = null,
                    isNetworkError = false
                )
            }
        } else {
            _uiState.update {
                it.copy(isLoading = false, error = message, isNetworkError = isNetworkError)
            }
        }
    }

    fun downloadAll() {
        val state = _uiState.value
        if (state.tracks.isEmpty()) return
        offlineRepository.downloadPlaylist(
            id = offlineKey,
            name = state.title.ifBlank { "Saved Collection" },
            description = state.subtitle.ifBlank { "Saved offline" },
            thumbnail = state.thumbnail,
            tracks = state.tracks
        )
    }

    fun removeAllDownload() {
        offlineRepository.removeDownloadedPlaylist(offlineKey)
    }

    fun downloadTrack(track: Track) {
        offlineRepository.downloadTrack(track)
    }

    fun removeDownloadedTrack(videoId: String) {
        offlineRepository.removeDownloadedTrack(videoId)
    }
}
