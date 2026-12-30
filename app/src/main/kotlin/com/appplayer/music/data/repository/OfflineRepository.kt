package com.appplayer.music.data.repository

import android.content.Context
import android.net.ConnectivityManager
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import com.appplayer.music.data.api.models.Playlist
import com.appplayer.music.data.api.models.Track
import com.appplayer.music.di.DownloadCache
import com.appplayer.music.playback.ChunkedDataSource
import com.appplayer.music.utils.SettingsManager
import com.appplayer.music.utils.StreamClientUtils
import com.appplayer.music.utils.YTPlayerUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject
import timber.log.Timber
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class OfflineTrack(
    val videoId: String,
    val title: String,
    val artist: String,
    val thumbnail: String?,
    val duration: Int?,
    val downloadedAt: Long
) {
    fun toTrack(): Track = Track(
        videoId = videoId,
        title = title,
        artist = artist,
        thumbnail = thumbnail,
        duration = duration
    )
}

data class OfflinePlaylist(
    val id: String,
    val name: String,
    val description: String?,
    val thumbnail: String?,
    val tracks: List<Track>,
    val downloadedAt: Long
)

/**
 * Manages in-app offline audio downloads inside Media3's [DownloadCache] SimpleCache.
 * Audio is stored strictly as internal app cache spans (no public MP3 files).
 */
@OptIn(UnstableApi::class)
@Singleton
class OfflineRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    @DownloadCache private val downloadCache: SimpleCache,
    private val ytPlayerUtils: YTPlayerUtils,
    private val settingsManager: SettingsManager
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val prefs = context.getSharedPreferences("cantio_offline_prefs", Context.MODE_PRIVATE)
    private val writeMutex = Mutex()
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val downloadOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request()
                val host = request.url.host
                val isYouTubeMediaHost =
                    host.endsWith("googlevideo.com") ||
                        host.endsWith("googleusercontent.com") ||
                        host.endsWith("youtube.com") ||
                        host.endsWith("youtube-nocookie.com") ||
                        host.endsWith("ytimg.com")
                if (!isYouTubeMediaHost) return@addInterceptor chain.proceed(request)

                val profile = StreamClientUtils.resolveRequestProfile(request.url)
                val builder = request.newBuilder()
                StreamClientUtils.applyRequestProfile(builder, profile)
                chain.proceed(builder.build())
            }
            .build()
    }

    private val _savedTracks = MutableStateFlow<List<OfflineTrack>>(emptyList())
    val savedTracks: StateFlow<List<OfflineTrack>> = _savedTracks.asStateFlow()

    private val _savedPlaylists = MutableStateFlow<List<OfflinePlaylist>>(emptyList())
    val savedPlaylists: StateFlow<List<OfflinePlaylist>> = _savedPlaylists.asStateFlow()

    private val _downloadingTrackIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadingTrackIds: StateFlow<Set<String>> = _downloadingTrackIds.asStateFlow()

    private val _downloadingPlaylistIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadingPlaylistIds: StateFlow<Set<String>> = _downloadingPlaylistIds.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    init {
        _savedTracks.value = loadTracksFromPrefs()
        _savedPlaylists.value = loadPlaylistsFromPrefs()
    }

    fun isTrackDownloaded(videoId: String): Boolean =
        _savedTracks.value.any { it.videoId == videoId } && isAudioCached(videoId)

    fun isPlaylistDownloaded(playlistId: String): Boolean =
        _savedPlaylists.value.any { it.id == playlistId }

    fun getOfflinePlaylist(playlistId: String): OfflinePlaylist? =
        _savedPlaylists.value.firstOrNull { it.id == playlistId }

    private fun isAudioCached(videoId: String): Boolean {
        return try {
            val contentLength = ContentMetadata.getContentLength(downloadCache.getContentMetadata(videoId))
            if (contentLength > 0L) {
                downloadCache.isCached(videoId, 0L, contentLength)
            } else {
                downloadCache.getCachedBytes(videoId, 0L, Long.MAX_VALUE) > 0L
            }
        } catch (e: Exception) {
            false
        }
    }

    fun downloadTrack(track: Track) {
        if (track.videoId.isBlank()) return
        scope.launch {
            downloadTrackBlocking(track)
        }
    }

    suspend fun downloadTrackBlocking(track: Track): Boolean {
        val videoId = track.videoId
        if (videoId.isBlank()) return false

        if (isTrackDownloaded(videoId)) {
            saveTrackMetadata(track)
            return true
        }

        if (!_downloadingTrackIds.value.contains(videoId)) {
            _downloadingTrackIds.update { it + videoId }
            _downloadProgress.update { it + (videoId to 0f) }
        }

        return try {
            if (!isAudioCached(videoId)) {
                val playbackData = ytPlayerUtils.playerResponseForPlayback(
                    videoId = videoId,
                    connectivityManager = connectivityManager,
                    audioQuality = settingsManager.getAudioQuality()
                ).getOrThrow()

                val httpFactory = OkHttpDataSource.Factory(downloadOkHttpClient)
                val chunkedFactory = DataSource.Factory {
                    ChunkedDataSource(httpFactory.createDataSource(), ChunkedDataSource.CHUNK_LENGTH)
                }
                val resolvingFactory = ResolvingDataSource.Factory(chunkedFactory) { spec ->
                    spec.withUri(playbackData.streamUrl.toUri())
                }
                val cacheDataSource = CacheDataSource.Factory()
                    .setCache(downloadCache)
                    .setUpstreamDataSourceFactory(resolvingFactory)
                    .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
                    .createDataSource()

                val dataSpec = DataSpec.Builder()
                    .setUri(playbackData.streamUrl.toUri())
                    .setKey(videoId)
                    .setPosition(0L)
                    .setLength(C.LENGTH_UNSET.toLong())
                    .build()

                val writer = CacheWriter(
                    cacheDataSource,
                    dataSpec,
                    null
                ) { requestLength, bytesCached, _ ->
                    if (requestLength > 0L) {
                        val progress = (bytesCached.toFloat() / requestLength.toFloat()).coerceIn(0f, 1f)
                        _downloadProgress.update { it + (videoId to progress) }
                    }
                }
                writer.cache()
            }

            saveTrackMetadata(track)
            _downloadProgress.update { it + (videoId to 1f) }
            true
        } catch (e: Exception) {
            Timber.e(e, "Failed to download track $videoId offline")
            false
        } finally {
            _downloadingTrackIds.update { it - videoId }
            _downloadProgress.update { it - videoId }
        }
    }

    fun downloadPlaylist(playlist: Playlist) {
        val tracks = playlist.tracks?.map {
            Track(it.trackId, it.title, it.artist, it.thumbnail, it.duration)
        }.orEmpty()
        downloadPlaylist(
            id = playlist.id,
            name = playlist.name,
            description = playlist.description,
            thumbnail = playlist.thumbnail ?: tracks.firstOrNull()?.thumbnail,
            tracks = tracks
        )
    }

    fun downloadPlaylist(
        id: String,
        name: String,
        description: String?,
        thumbnail: String?,
        tracks: List<Track>
    ) {
        if (tracks.isEmpty()) return
        scope.launch {
            if (_downloadingPlaylistIds.value.contains(id)) return@launch
            _downloadingPlaylistIds.update { it + id }
            try {
                val downloadedTracks = mutableListOf<Track>()
                for (track in tracks) {
                    val ok = downloadTrackBlocking(track)
                    if (ok) {
                        downloadedTracks.add(track)
                    }
                }
                if (downloadedTracks.isNotEmpty()) {
                    savePlaylistMetadata(
                        OfflinePlaylist(
                            id = id,
                            name = name,
                            description = description,
                            thumbnail = thumbnail ?: downloadedTracks.firstOrNull()?.thumbnail,
                            tracks = downloadedTracks,
                            downloadedAt = System.currentTimeMillis()
                        )
                    )
                }
            } finally {
                _downloadingPlaylistIds.update { it - id }
            }
        }
    }

    fun removeDownloadedTrack(videoId: String) {
        scope.launch {
            writeMutex.withLock {
                val updated = _savedTracks.value.filterNot { it.videoId == videoId }
                _savedTracks.value = updated
                persistTracks(updated)

                val stillInPlaylist = _savedPlaylists.value.any { pl ->
                    pl.tracks.any { it.videoId == videoId }
                }
                if (!stillInPlaylist) {
                    runCatching { downloadCache.removeResource(videoId) }
                }
            }
        }
    }

    fun removeDownloadedPlaylist(playlistId: String) {
        scope.launch {
            writeMutex.withLock {
                val target = _savedPlaylists.value.firstOrNull { it.id == playlistId }
                val updatedPlaylists = _savedPlaylists.value.filterNot { it.id == playlistId }
                _savedPlaylists.value = updatedPlaylists
                persistPlaylists(updatedPlaylists)

                target?.tracks?.forEach { track ->
                    val inSavedTracks = _savedTracks.value.any { it.videoId == track.videoId }
                    val inOtherPlaylist = updatedPlaylists.any { pl ->
                        pl.tracks.any { it.videoId == track.videoId }
                    }
                    if (!inSavedTracks && !inOtherPlaylist) {
                        runCatching { downloadCache.removeResource(track.videoId) }
                    }
                }
            }
        }
    }

    private suspend fun saveTrackMetadata(track: Track) {
        writeMutex.withLock {
            val entry = OfflineTrack(
                videoId = track.videoId,
                title = track.title,
                artist = track.artist,
                thumbnail = track.thumbnail,
                duration = track.duration,
                downloadedAt = System.currentTimeMillis()
            )
            val updated = listOf(entry) + _savedTracks.value.filterNot { it.videoId == track.videoId }
            _savedTracks.value = updated
            persistTracks(updated)
        }
    }

    private suspend fun savePlaylistMetadata(playlist: OfflinePlaylist) {
        writeMutex.withLock {
            val updated = listOf(playlist) + _savedPlaylists.value.filterNot { it.id == playlist.id }
            _savedPlaylists.value = updated
            persistPlaylists(updated)
        }
    }

    private fun persistTracks(list: List<OfflineTrack>) {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("videoId", t.videoId)
                    put("title", t.title)
                    put("artist", t.artist)
                    t.thumbnail?.let { put("thumbnail", it) }
                    t.duration?.let { put("duration", it) }
                    put("downloadedAt", t.downloadedAt)
                }
            )
        }
        prefs.edit().putString(KEY_TRACKS, arr.toString()).apply()
    }

    private fun loadTracksFromPrefs(): List<OfflineTrack> {
        val json = prefs.getString(KEY_TRACKS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                OfflineTrack(
                    videoId = o.getString("videoId"),
                    title = o.getString("title"),
                    artist = o.getString("artist"),
                    thumbnail = o.optString("thumbnail", "").takeIf { it.isNotEmpty() },
                    duration = if (o.has("duration")) o.getInt("duration") else null,
                    downloadedAt = o.optLong("downloadedAt", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun persistPlaylists(list: List<OfflinePlaylist>) {
        val arr = JSONArray()
        list.forEach { pl ->
            val tracksArr = JSONArray()
            pl.tracks.forEach { t ->
                tracksArr.put(
                    JSONObject().apply {
                        put("videoId", t.videoId)
                        put("title", t.title)
                        put("artist", t.artist)
                        t.thumbnail?.let { put("thumbnail", it) }
                        t.duration?.let { put("duration", it) }
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", pl.id)
                    put("name", pl.name)
                    pl.description?.let { put("description", it) }
                    pl.thumbnail?.let { put("thumbnail", it) }
                    put("tracks", tracksArr)
                    put("downloadedAt", pl.downloadedAt)
                }
            )
        }
        prefs.edit().putString(KEY_PLAYLISTS, arr.toString()).apply()
    }

    private fun loadPlaylistsFromPrefs(): List<OfflinePlaylist> {
        val json = prefs.getString(KEY_PLAYLISTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val tracksArr = o.optJSONArray("tracks") ?: JSONArray()
                val tracks = (0 until tracksArr.length()).map { j ->
                    val t = tracksArr.getJSONObject(j)
                    Track(
                        videoId = t.getString("videoId"),
                        title = t.getString("title"),
                        artist = t.getString("artist"),
                        thumbnail = t.optString("thumbnail", "").takeIf { it.isNotEmpty() },
                        duration = if (t.has("duration")) t.getInt("duration") else null
                    )
                }
                OfflinePlaylist(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    description = o.optString("description", "").takeIf { it.isNotEmpty() },
                    thumbnail = o.optString("thumbnail", "").takeIf { it.isNotEmpty() },
                    tracks = tracks,
                    downloadedAt = o.optLong("downloadedAt", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val KEY_TRACKS = "offline_tracks_json"
        private const val KEY_PLAYLISTS = "offline_playlists_json"
    }
}
