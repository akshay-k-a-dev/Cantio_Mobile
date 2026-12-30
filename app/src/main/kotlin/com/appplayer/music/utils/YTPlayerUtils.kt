package com.appplayer.music.utils

import android.net.ConnectivityManager
import androidx.media3.common.PlaybackException
import com.appplayer.innertube.InnerTube
import com.appplayer.innertube.models.YouTubeClient
import com.appplayer.innertube.models.response.PlayerResponse
import com.appplayer.innertube.pages.NewPipeUtils
import com.appplayer.music.utils.potoken.BotGuardTokenGenerator
import io.ktor.client.call.body
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

data class PlaybackData(
    val streamUrl: String,
    val streamClient: String,
    val streamExpiresInSeconds: Long,
    val format: StreamFormat
)

data class StreamFormat(
    val itag: Int,
    val mimeType: String,
    val bitrate: Long,
    val contentLength: Long?
)

@Singleton
class YTPlayerUtils @Inject constructor(
    private val innerTube: InnerTube
) {
    // Maps "clientName@clientVersion" -> unblock timestamp (ms)
    private val blockedClients = ConcurrentHashMap<String, Long>()

    @Volatile private var lastSuccessfulClient: YouTubeClient? = null

    // Per-videoId mutex stripes prevent duplicate concurrent stream resolutions for the same track
    private val resolutionMutexes = Array(32) { Mutex() }
    private val visitorDataMutex = Mutex()
    @Volatile private var lastVisitorDataAttemptMs = 0L

    private data class PlaybackCacheKey(
        val videoId: String,
        val audioQuality: String,
        val isMetered: Boolean
    )

    private data class CachedPlayback(
        val data: PlaybackData,
        val expiresAtMs: Long
    )

    private val playbackDataCache = ConcurrentHashMap<PlaybackCacheKey, CachedPlayback>()

    /**
     * Resolve a playback stream for a given videoId, respecting [audioQuality] ("Low", "Medium", "High")
     * and [connectivityManager] metered status to avoid excessive mobile data usage.
     */
    suspend fun playerResponseForPlayback(
        videoId: String,
        connectivityManager: ConnectivityManager? = null,
        audioQuality: String = "High"
    ): Result<PlaybackData> {
        val isMetered = connectivityManager?.isActiveNetworkMetered == true
        val cacheKey = PlaybackCacheKey(videoId, audioQuality, isMetered)

        getCachedPlayback(cacheKey)?.let { cached ->
            Timber.d("YTPlayerUtils cache hit for $videoId ($audioQuality, metered=$isMetered)")
            return Result.success(cached)
        }

        val mutex = resolutionMutexes[(videoId.hashCode() and Int.MAX_VALUE) % resolutionMutexes.size]
        return mutex.withLock {
            getCachedPlayback(cacheKey)?.let { cached ->
                return@withLock Result.success(cached)
            }

            val clientOrder = buildClientOrder()
            for (client in clientOrder) {
                val clientKey = describeClient(client)
                val blockedUntil = blockedClients[clientKey]
                if (blockedUntil != null && System.currentTimeMillis() < blockedUntil) {
                    Timber.d("Skipping blocked client: $clientKey")
                    continue
                }

                try {
                    Timber.d("Trying client: $clientKey for videoId=$videoId (quality=$audioQuality, metered=$isMetered)")
                    val result = tryClient(client, videoId, audioQuality, isMetered)
                    if (result != null) {
                        lastSuccessfulClient = client
                        cachePlayback(cacheKey, result)
                        Timber.i("Stream resolved via $clientKey for $videoId (bitrate=${result.format.bitrate}bps, expires=${result.streamExpiresInSeconds}s)")
                        return@withLock Result.success(result)
                    }
                    Timber.w("Client $clientKey: playabilityStatus not OK for $videoId")
                } catch (c: CancellationException) {
                    throw c
                } catch (e: Exception) {
                    Timber.w(e, "Client $clientKey threw exception for $videoId")
                    if (isBlockingError(e)) {
                        blockedClients[clientKey] = System.currentTimeMillis() + BLOCK_DURATION_MS
                        Timber.w("Blocked client $clientKey for ${BLOCK_DURATION_MS / 60_000} min")
                    }
                }
            }

            Result.failure(
                PlaybackException(
                    "No working stream client found for $videoId",
                    null,
                    PlaybackException.ERROR_CODE_REMOTE_ERROR
                )
            )
        }
    }

    fun blockClient(clientKey: String) {
        blockedClients[clientKey] = System.currentTimeMillis() + BLOCK_DURATION_MS
        Timber.w("Blocked client $clientKey for ${BLOCK_DURATION_MS / 60_000} min")
    }

    fun invalidatePlaybackCache(videoId: String) {
        playbackDataCache.keys.removeIf { it.videoId == videoId }
    }

    private fun getCachedPlayback(key: PlaybackCacheKey): PlaybackData? {
        val entry = playbackDataCache[key] ?: return null
        val now = System.currentTimeMillis()
        if (entry.expiresAtMs <= now + STREAM_URL_EXPIRY_SAFETY_MS) {
            playbackDataCache.remove(key, entry)
            return null
        }
        return entry.data
    }

    private fun cachePlayback(key: PlaybackCacheKey, data: PlaybackData) {
        val expiresAtMs = System.currentTimeMillis() + data.streamExpiresInSeconds * 1000L
        playbackDataCache[key] = CachedPlayback(data, expiresAtMs)
        if (playbackDataCache.size > MAX_CACHE_ENTRIES) {
            val now = System.currentTimeMillis()
            playbackDataCache.entries.removeIf { it.value.expiresAtMs <= now + STREAM_URL_EXPIRY_SAFETY_MS }
            while (playbackDataCache.size > MAX_CACHE_ENTRIES) {
                val oldest = playbackDataCache.entries.minByOrNull { it.value.expiresAtMs } ?: break
                playbackDataCache.remove(oldest.key, oldest.value)
            }
        }
    }

    // ─── Internal resolution ──────────────────────────────────────────────────

    private suspend fun tryClient(
        client: YouTubeClient,
        videoId: String,
        audioQuality: String,
        isMetered: Boolean
    ): PlaybackData? {
        val signatureTimestamp = if (client.useSignatureTimestamp) {
            NewPipeUtils.getSignatureTimestamp(videoId).getOrNull()
        } else {
            null
        }

        if (client.useWebPoTokens && innerTube.visitorData.isNullOrBlank()) {
            ensureVisitorData(videoId)
        }

        val poTokenResult = if (client.useWebPoTokens) {
            val sessionId = innerTube.visitorData
            if (sessionId.isNullOrBlank()) {
                Timber.w("${client.clientName}: visitorData is still null — skipping PoToken")
                null
            } else {
                try {
                    BotGuardTokenGenerator.mintToken(videoId, sessionId)
                } catch (c: CancellationException) {
                    throw c
                } catch (e: Exception) {
                    Timber.w(e, "PoToken generation failed for $videoId via ${client.clientName}")
                    null
                }
            }
        } else {
            null
        }

        val useLogin = client.loginSupported && innerTube.cookie != null
        val response = innerTube.player(
            client = client,
            videoId = videoId,
            playlistId = null,
            signatureTimestamp = signatureTimestamp,
            poToken = poTokenResult?.playerToken,
            setLogin = useLogin
        )

        val body = response.body<PlayerResponse>()

        val status = body.playabilityStatus?.status
        if (status != "OK") {
            val reason = body.playabilityStatus?.reason
            Timber.w("${client.clientName}: status=$status reason=$reason for $videoId")
            return null
        }

        val streamingData = body.streamingData ?: run {
            Timber.w("${client.clientName}: streamingData null for $videoId")
            return null
        }
        val allFormats = (streamingData.adaptiveFormats ?: emptyList()) + (streamingData.formats ?: emptyList())
        val format = selectBestAudioFormat(allFormats, audioQuality, isMetered) ?: run {
            Timber.w("${client.clientName}: no audio format found for $videoId")
            return null
        }

        val gvsPoToken = if (client.useWebPoTokens) poTokenResult?.sessionToken else null
        val streamUrl = NewPipeUtils.getStreamUrl(format, videoId, gvsPoToken).getOrElse { e ->
            Timber.e(e, "${client.clientName}: failed to get stream URL for $videoId")
            return null
        }

        val expirySeconds = extractExpireSecondsFromUrl(streamUrl)

        return PlaybackData(
            streamUrl = streamUrl,
            streamClient = describeClient(client),
            streamExpiresInSeconds = expirySeconds,
            format = StreamFormat(
                itag = format.itag ?: 0,
                mimeType = format.mimeType ?: "audio/mp4",
                bitrate = format.bitrate?.toLong() ?: 0L,
                contentLength = format.contentLength?.toLong()
            )
        )
    }

    private suspend fun ensureVisitorData(videoId: String) {
        visitorDataMutex.withLock {
            if (!innerTube.visitorData.isNullOrBlank()) return
            val now = System.currentTimeMillis()
            if (now - lastVisitorDataAttemptMs < VISITOR_DATA_RETRY_COOLDOWN_MS) return
            lastVisitorDataAttemptMs = now

            try {
                Timber.d("Fetching visitorData via sw.js_data for $videoId")
                val swText = innerTube.getSwJsData().bodyAsText()
                val jsonText = if (swText.startsWith(")]}'")) swText.substring(5) else swText
                val vdFromSw = runCatching {
                    Json.parseToJsonElement(jsonText)
                        .jsonArray[0]
                        .jsonArray[2]
                        .jsonArray
                        .firstOrNull { element ->
                            (element as? JsonPrimitive)?.contentOrNull?.let { candidate ->
                                VISITOR_DATA_REGEX.containsMatchIn(candidate)
                            } ?: false
                        }?.jsonPrimitive?.content
                }.getOrNull()

                val vd = vdFromSw ?: run {
                    val response = innerTube.visitorDataRequest()
                    response.headers["X-Goog-Visitor-Id"]
                        ?: extractVisitorDataFromBody(response.bodyAsText())
                }

                if (!vd.isNullOrBlank()) {
                    innerTube.visitorData = vd
                    Timber.i("Fetched visitorData successfully")
                } else {
                    Timber.w("Could not extract visitorData from sw.js_data or home page")
                }
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                Timber.w(e, "Failed to fetch visitorData — web PoToken clients may fail")
            }
        }
    }

    private fun extractVisitorDataFromBody(body: String): String? {
        val regex = Regex("""["']?(Cg[ts][A-Za-z0-9_\-+=]{8,50})["']?""")
        return regex.find(body)?.groupValues?.getOrNull(1)
    }

    // ─── Format selection ─────────────────────────────────────────────────────

    private fun targetBitrateBps(audioQuality: String, isMetered: Boolean): Int =
        when (audioQuality.lowercase()) {
            "low" -> 70_000
            "medium" -> 128_000
            else -> if (isMetered) 160_000 else 320_000
        }

    private fun selectBestAudioFormat(
        formats: List<PlayerResponse.Format>,
        audioQuality: String,
        isMetered: Boolean
    ): PlayerResponse.Format? {
        val targetBitrate = targetBitrateBps(audioQuality, isMetered)

        val pureAudioFormats = formats.filter { f ->
            val mime = f.mimeType ?: return@filter false
            f.width == null &&
                f.height == null &&
                (mime.startsWith("audio/") || f.audioQuality != null) &&
                (f.url != null || f.signatureCipher != null || f.cipher != null) &&
                (f.bitrate ?: 0) > 0
        }

        if (pureAudioFormats.isNotEmpty()) {
            val withinTarget = pureAudioFormats
                .filter { (it.bitrate ?: 0) <= targetBitrate }
                .sortedWith(
                    compareByDescending<PlayerResponse.Format> { it.url != null }
                        .thenByDescending { it.bitrate ?: 0 }
                        .thenByDescending { codecRank(extractCodec(it.mimeType)) }
                        .thenByDescending { it.audioSampleRate?.toIntOrNull() ?: 0 }
                )
            if (withinTarget.isNotEmpty()) return withinTarget.first()

            return pureAudioFormats.sortedWith(
                compareByDescending<PlayerResponse.Format> { it.url != null }
                    .thenBy { it.bitrate ?: Int.MAX_VALUE }
                    .thenByDescending { codecRank(extractCodec(it.mimeType)) }
                    .thenByDescending { it.audioSampleRate?.toIntOrNull() ?: 0 }
            ).firstOrNull()
        }

        // Last-resort fallback: lowest-bitrate muxed format
        val muxedAudioFormats = formats.filter { f ->
            val mime = f.mimeType ?: return@filter false
            (f.audioQuality != null || mime.contains("mp4a", ignoreCase = true) || mime.contains("opus", ignoreCase = true) || f.itag == 18) &&
                (f.url != null || f.signatureCipher != null || f.cipher != null) &&
                (f.bitrate ?: 0) > 0
        }

        return muxedAudioFormats.sortedWith(
            compareByDescending<PlayerResponse.Format> { it.url != null }
                .thenBy { it.bitrate ?: Int.MAX_VALUE }
        ).firstOrNull()
    }

    private fun extractCodec(mimeType: String?): String? {
        val match = Regex("""codecs="([^"]+)"""").find(mimeType ?: return null) ?: return null
        return match.groupValues.getOrNull(1)?.split(",")?.firstOrNull()?.trim()
    }

    private fun codecRank(codec: String?): Int = when {
        codec.isNullOrBlank() -> 0
        codec.contains("opus", ignoreCase = true) -> 3
        codec.contains("mp4a", ignoreCase = true) -> 2
        else -> 1
    }

    // ─── Client ordering ─────────────────────────────────────────────────────

    private fun buildClientOrder(): List<YouTubeClient> {
        val ordered = mutableListOf<YouTubeClient>()
        lastSuccessfulClient?.let { ordered.add(it) }

        val fallbacks = listOf(
            YouTubeClient.VISIONOS,
            YouTubeClient.MOBILE,
            YouTubeClient.ANDROID_VR,
            YouTubeClient.IOS,
            YouTubeClient.ANDROID_MUSIC,
            YouTubeClient.IOS_MUSIC,
            YouTubeClient.WEB_REMIX,
            YouTubeClient.WEB,
            YouTubeClient.TVHTML5,
            YouTubeClient.MWEB,
        )

        for (client in fallbacks) {
            if (ordered.none { it.clientName == client.clientName && it.clientVersion == client.clientVersion }) {
                ordered.add(client)
            }
        }

        return ordered
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private fun describeClient(client: YouTubeClient): String = "${client.clientName}@${client.clientVersion}"

    private fun extractExpireSecondsFromUrl(url: String): Long {
        return try {
            val expireTimestamp = url.toHttpUrlOrNull()
                ?.queryParameter("expire")
                ?.toLongOrNull()
                ?: return DEFAULT_EXPIRE_SECONDS
            val remaining = expireTimestamp - (System.currentTimeMillis() / 1000L)
            remaining.coerceAtLeast(60L)
        } catch (e: Exception) {
            DEFAULT_EXPIRE_SECONDS
        }
    }

    private fun isBlockingError(e: Exception): Boolean {
        val message = e.message ?: return false
        return message.contains("403") || message.contains("416") ||
            message.contains("404") || message.contains("410")
    }

    companion object {
        private const val BLOCK_DURATION_MS = 10 * 60 * 1000L
        private const val DEFAULT_EXPIRE_SECONDS = 300L
        private const val VISITOR_DATA_RETRY_COOLDOWN_MS = 5 * 60 * 1000L
        private const val MAX_CACHE_ENTRIES = 128
        private val VISITOR_DATA_REGEX = Regex("""^Cg[ts][A-Za-z0-9_\-+=%]{8,}$""")
        const val STREAM_URL_EXPIRY_SAFETY_MS = 60_000L
    }
}
