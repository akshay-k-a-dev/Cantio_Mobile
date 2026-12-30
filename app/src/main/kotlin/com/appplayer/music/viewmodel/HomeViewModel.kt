package com.appplayer.music.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.appplayer.music.data.api.models.*
import com.appplayer.music.data.repository.ApiResult
import com.appplayer.music.data.repository.AuthRepository
import com.appplayer.music.data.repository.MusicRepository
import com.appplayer.music.utils.TokenManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = false,
    val userName: String? = null,
    val recommendations: Recommendations? = null,
    val popularTracks: List<Track> = emptyList(),
    val discoveredTracks: List<Track> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val likedTracks: List<LikedTrack> = emptyList(),
    val blends: List<Blend> = emptyList(),
    val error: String? = null,
    val isNetworkError: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    val musicRepository: MusicRepository,
    private val authRepository: AuthRepository,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HomeUiState(
            isLoading = true,
            userName = tokenManager.getUserName()
        )
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            musicRepository.discoveredTracks.collect { tracks ->
                _uiState.update { it.copy(discoveredTracks = tracks) }
            }
        }
        viewModelScope.launch {
            musicRepository.playlists.collect { playlists ->
                _uiState.update { it.copy(playlists = playlists) }
            }
        }
        viewModelScope.launch {
            musicRepository.likedTracks.collect { liked ->
                _uiState.update { it.copy(likedTracks = liked) }
            }
        }
        loadRecommendations()
    }

    fun loadRecommendations() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            val recDeferred = async { musicRepository.getRecommendations() }
            val popularDeferred = async { musicRepository.getPopularTracks() }
            val playlistsDeferred = async { musicRepository.getPlaylists() }
            val likedDeferred = async { musicRepository.getLikedTracks() }
            val blendsDeferred = async { musicRepository.getBlends() }
            val profileDeferred = async {
                if (tokenManager.getUserName().isNullOrBlank()) authRepository.getMe() else null
            }

            val recResult = recDeferred.await()
            val popularResult = popularDeferred.await()
            playlistsDeferred.await()
            likedDeferred.await()
            val blendsResult = blendsDeferred.await()
            val profileResult = profileDeferred.await()

            if (profileResult is ApiResult.Success) {
                val resolvedName = profileResult.data.name ?: profileResult.data.username
                if (resolvedName.isNotBlank()) {
                    tokenManager.saveUserName(resolvedName)
                    _uiState.update { it.copy(userName = resolvedName) }
                }
            }

            if (blendsResult is ApiResult.Success) {
                _uiState.update { it.copy(blends = blendsResult.data) }
            }

            var hasError = false
            var errorMessage: String? = null
            var isNetError = false

            if (recResult is ApiResult.Success<*>) {
                (recResult.data as? Recommendations)?.let { data ->
                    _uiState.update { it.copy(recommendations = data) }
                }
            } else if (recResult is ApiResult.Error) {
                hasError = true
                errorMessage = recResult.message
                isNetError = recResult.isNetworkError
            }

            if (popularResult is ApiResult.Success<*>) {
                (popularResult.data as? List<Track>)?.let { data ->
                    _uiState.update { it.copy(popularTracks = data) }
                }
            } else if (popularResult is ApiResult.Error) {
                if (errorMessage == null) {
                    errorMessage = popularResult.message
                    isNetError = popularResult.isNetworkError
                }
            }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    error = if (hasError) errorMessage else null,
                    isNetworkError = hasError && isNetError
                )
            }
        }
    }

    fun refresh() = loadRecommendations()
}
