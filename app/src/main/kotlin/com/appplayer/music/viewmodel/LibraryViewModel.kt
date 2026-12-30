package com.appplayer.music.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.appplayer.music.data.api.models.*
import com.appplayer.music.data.repository.ApiResult
import com.appplayer.music.data.repository.MusicRepository
import com.appplayer.music.data.repository.OfflinePlaylist
import com.appplayer.music.data.repository.OfflineRepository
import com.appplayer.music.data.repository.OfflineTrack
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LibraryUiState(
    val isLoading: Boolean = false,
    val selectedTab: Int = 0,
    val likedTracks: List<LikedTrack> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val blends: List<Blend> = emptyList(),
    val blendInvites: List<BlendInvite> = emptyList(),
    val offlineTracks: List<OfflineTrack> = emptyList(),
    val offlinePlaylists: List<OfflinePlaylist> = emptyList(),
    val downloadingTrackIds: Set<String> = emptySet(),
    val downloadingPlaylistIds: Set<String> = emptySet(),
    val downloadProgress: Map<String, Float> = emptyMap(),
    val error: String? = null
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val offlineRepository: OfflineRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LibraryUiState(isLoading = true))
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            musicRepository.likedTracks.collect { tracks ->
                _uiState.update { it.copy(likedTracks = tracks) }
            }
        }
        viewModelScope.launch {
            musicRepository.playlists.collect { playlists ->
                _uiState.update { it.copy(playlists = playlists) }
            }
        }
        viewModelScope.launch {
            offlineRepository.savedTracks.collect { tracks ->
                _uiState.update { it.copy(offlineTracks = tracks) }
            }
        }
        viewModelScope.launch {
            offlineRepository.savedPlaylists.collect { playlists ->
                _uiState.update { it.copy(offlinePlaylists = playlists) }
            }
        }
        viewModelScope.launch {
            offlineRepository.downloadingTrackIds.collect { ids ->
                _uiState.update { it.copy(downloadingTrackIds = ids) }
            }
        }
        viewModelScope.launch {
            offlineRepository.downloadingPlaylistIds.collect { ids ->
                _uiState.update { it.copy(downloadingPlaylistIds = ids) }
            }
        }
        viewModelScope.launch {
            offlineRepository.downloadProgress.collect { progress ->
                _uiState.update { it.copy(downloadProgress = progress) }
            }
        }
        loadAll()
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    fun loadAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            launch { musicRepository.getLikedTracks() }
            launch { musicRepository.getPlaylists() }
            launch {
                when (val r = musicRepository.getBlends()) {
                    is ApiResult.Success -> _uiState.update { it.copy(blends = r.data) }
                    is ApiResult.Error -> Unit
                }
            }
            launch {
                when (val r = musicRepository.getBlendInvites()) {
                    is ApiResult.Success -> _uiState.update { it.copy(blendInvites = r.data) }
                    is ApiResult.Error -> Unit
                }
            }

            _uiState.update { it.copy(isLoading = false) }
        }
    }

    // ─── Offline Actions ──────────────────────────────────────────────────────

    fun downloadTrack(track: Track) {
        offlineRepository.downloadTrack(track)
    }

    fun removeDownloadedTrack(videoId: String) {
        offlineRepository.removeDownloadedTrack(videoId)
    }

    fun downloadPlaylist(playlist: Playlist) {
        viewModelScope.launch {
            val fullPlaylist = if (!playlist.tracks.isNullOrEmpty()) {
                playlist
            } else {
                when (val res = musicRepository.getPlaylist(playlist.id)) {
                    is ApiResult.Success -> res.data
                    is ApiResult.Error -> null
                }
            }
            if (fullPlaylist != null) {
                offlineRepository.downloadPlaylist(fullPlaylist)
            }
        }
    }

    fun removeDownloadedPlaylist(playlistId: String) {
        offlineRepository.removeDownloadedPlaylist(playlistId)
    }

    fun fetchPlaylistTracks(playlistId: String, onTracks: (List<Track>) -> Unit) {
        viewModelScope.launch {
            val cached = offlineRepository.getOfflinePlaylist(playlistId)?.tracks
            when (val res = musicRepository.getPlaylist(playlistId)) {
                is ApiResult.Success -> {
                    val tracks = res.data.tracks?.map {
                        Track(it.trackId, it.title, it.artist, it.thumbnail, it.duration)
                    }.orEmpty()
                    onTracks(tracks)
                }
                is ApiResult.Error -> {
                    if (!cached.isNullOrEmpty()) onTracks(cached)
                }
            }
        }
    }

    // ─── Online Library Actions ───────────────────────────────────────────────

    fun likeTrack(videoId: String, title: String, artist: String, thumbnail: String?, duration: Int?) {
        viewModelScope.launch {
            musicRepository.likeTrack(videoId, title, artist, thumbnail, duration)
        }
    }

    fun unlikeTrack(videoId: String) {
        viewModelScope.launch {
            musicRepository.unlikeTrack(videoId)
        }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            musicRepository.createPlaylist(name)
        }
    }

    fun deletePlaylist(id: String) {
        viewModelScope.launch {
            musicRepository.deletePlaylist(id)
        }
    }

    fun acceptBlendInvite(inviteId: String) {
        viewModelScope.launch {
            when (val result = musicRepository.acceptBlendInvite(inviteId)) {
                is ApiResult.Success -> loadAll()
                is ApiResult.Error -> Unit
            }
        }
    }

    fun rejectBlendInvite(inviteId: String) {
        viewModelScope.launch {
            when (musicRepository.rejectBlendInvite(inviteId)) {
                is ApiResult.Success -> loadAll()
                is ApiResult.Error -> Unit
            }
        }
    }

    fun sendBlendInvite(email: String) {
        viewModelScope.launch {
            when (musicRepository.sendBlendInvite(email)) {
                is ApiResult.Success -> loadAll()
                is ApiResult.Error -> Unit
            }
        }
    }

    fun leaveBlend(blendId: String) {
        viewModelScope.launch {
            when (musicRepository.leaveBlend(blendId)) {
                is ApiResult.Success -> loadAll()
                is ApiResult.Error -> Unit
            }
        }
    }
}
