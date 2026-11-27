package com.example.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.hls.DefaultHlsExtractorFactory
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.source.SingleSampleMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory
import com.example.data.model.DecoderPreference
import com.example.data.model.StreamSource
import com.example.data.model.SubtitleTrackItem
import com.example.data.network.NetworkClientFactory

enum class StreamFormat {
    HLS,
    DASH,
    PROGRESSIVE
}

data class PlaybackDiagnostic(
    val title: String,
    val detail: String,
    val isGeoBlocked: Boolean = false,
    val shouldTryNextFormat: Boolean = false,
    val shouldFailoverSource: Boolean = false,
    val isBehindLiveWindow: Boolean = false
)

object PlayerEngineFactory {

    @OptIn(UnstableApi::class)
    fun createExoPlayer(
        context: Context,
        decoderPreference: DecoderPreference
    ): ExoPlayer {
        val renderersFactory = DefaultRenderersFactory(context)
            .setEnableDecoderFallback(true)
            .setExtensionRendererMode(
                when (decoderPreference) {
                    DecoderPreference.AUTO -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
                    DecoderPreference.HARDWARE -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
                    DecoderPreference.SOFTWARE -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
                }
            )

        val trackSelector = DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setAllowVideoMixedMimeTypeAdaptiveness(true)
                    .setAllowAudioMixedMimeTypeAdaptiveness(true)
                    .setTunnelingEnabled(false)
            )
        }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15_000, // minBufferMs
                50_000, // maxBufferMs
                2_000,  // bufferForPlaybackMs
                4_000   // bufferForPlaybackAfterRebufferMs
            )
            .build()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        return ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    fun inferFormatOrder(stream: StreamSource): List<StreamFormat> {
        val lower = stream.url.lowercase()
        return when {
            lower.contains(".m3u8") || stream.isHls ->
                listOf(StreamFormat.HLS, StreamFormat.PROGRESSIVE, StreamFormat.DASH)
            lower.contains(".mpd") || stream.isDash ->
                listOf(StreamFormat.DASH, StreamFormat.HLS, StreamFormat.PROGRESSIVE)
            lower.contains(".mp4") || lower.contains(".mkv") || lower.contains(".webm") ->
                listOf(StreamFormat.PROGRESSIVE, StreamFormat.HLS, StreamFormat.DASH)
            else ->
                // Extensionless IPTV/VOD URLs: HLS -> DASH -> Progressive automatic fallback
                listOf(StreamFormat.HLS, StreamFormat.DASH, StreamFormat.PROGRESSIVE)
        }
    }

    @OptIn(UnstableApi::class)
    fun buildMediaSource(
        stream: StreamSource,
        format: StreamFormat,
        externalSubtitles: List<SubtitleTrackItem>,
        httpProxySpec: String
    ): MediaSource {
        val okHttpClient = NetworkClientFactory.createClient(
            httpProxySpec = httpProxySpec,
            connectTimeoutSec = 20L,
            readTimeoutSec = 35L,
            writeTimeoutSec = 20L,
            useSharedSessionCookies = true
        )

        val requestHeaders = LinkedHashMap<String, String>()
        val hasUserAgent = stream.headers.keys.any { it.equals("User-Agent", ignoreCase = true) }
        if (!hasUserAgent) {
            requestHeaders["User-Agent"] = NetworkClientFactory.DEFAULT_USER_AGENT
        }
        requestHeaders.putAll(stream.headers)

        val dataSourceFactory = OkHttpDataSource.Factory(okHttpClient)
            .setDefaultRequestProperties(requestHeaders)

        val mediaItem = MediaItem.Builder()
            .setUri(Uri.parse(stream.url))
            .build()

        val baseSource: MediaSource = when (format) {
            StreamFormat.HLS -> {
                val hlsExtractorFactory = DefaultHlsExtractorFactory(
                    DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES or
                        DefaultTsPayloadReaderFactory.FLAG_DETECT_ACCESS_UNITS,
                    true
                )
                HlsMediaSource.Factory(dataSourceFactory)
                    .setExtractorFactory(hlsExtractorFactory)
                    .setAllowChunklessPreparation(false)
                    .createMediaSource(mediaItem)
            }
            StreamFormat.DASH -> {
                DashMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(mediaItem)
            }
            StreamFormat.PROGRESSIVE -> {
                ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(mediaItem)
            }
        }

        val allExternalSubs = (stream.inlineSubtitles + externalSubtitles)
            .filter { !it.isEmbedded && it.url.startsWith("http", ignoreCase = true) }
            .distinctBy { it.url }

        if (allExternalSubs.isEmpty()) return baseSource

        val subSources = allExternalSubs.map { sub ->
            val mimeType = when {
                sub.url.contains(".srt", ignoreCase = true) -> MimeTypes.APPLICATION_SUBRIP
                sub.url.contains(".ass", ignoreCase = true) || sub.url.contains(".ssa", ignoreCase = true) -> MimeTypes.TEXT_SSA
                else -> MimeTypes.TEXT_VTT
            }
            val subConfig = MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                .setMimeType(mimeType)
                .setLanguage(sub.lang)
                .setLabel(sub.label)
                .setId(sub.id)
                .build()
            SingleSampleMediaSource.Factory(dataSourceFactory)
                .createMediaSource(subConfig, C.TIME_UNSET)
        }

        return MergingMediaSource(baseSource, *subSources.toTypedArray())
    }

    @OptIn(UnstableApi::class)
    fun diagnoseError(error: PlaybackException): PlaybackDiagnostic {
        if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
            return PlaybackDiagnostic(
                title = "Live Window Sync",
                detail = "Stream fell behind live window. Re-syncing automatically…",
                isBehindLiveWindow = true
            )
        }

        val httpException = findCause<HttpDataSource.InvalidResponseCodeException>(error)
        if (httpException != null) {
            return when (httpException.responseCode) {
                403 -> PlaybackDiagnostic(
                    title = "Access Blocked (HTTP 403)",
                    detail = "Source denied access — likely geo-restricted, IP-locked, or missing Referer/token headers.",
                    isGeoBlocked = true,
                    shouldFailoverSource = true
                )
                451 -> PlaybackDiagnostic(
                    title = "Geo-Restricted (HTTP 451)",
                    detail = "This stream is unavailable in your region due to geo-blocking (HTTP 451).",
                    isGeoBlocked = true,
                    shouldFailoverSource = true
                )
                401 -> PlaybackDiagnostic(
                    title = "Unauthorized (HTTP 401)",
                    detail = "Stream token expired or requires authentication.",
                    shouldFailoverSource = true
                )
                404, 410 -> PlaybackDiagnostic(
                    title = "Stream Unavailable (HTTP ${httpException.responseCode})",
                    detail = "The remote media file or playlist no longer exists on this host.",
                    shouldFailoverSource = true
                )
                in 500..599 -> PlaybackDiagnostic(
                    title = "Upstream Server Error (HTTP ${httpException.responseCode})",
                    detail = "The stream provider server returned an error. Switching to backup source…",
                    shouldFailoverSource = true
                )
                else -> PlaybackDiagnostic(
                    title = "HTTP Error ${httpException.responseCode}",
                    detail = httpException.message ?: "Upstream host rejected the stream request.",
                    shouldFailoverSource = true
                )
            }
        }

        return when (error.errorCode) {
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED -> PlaybackDiagnostic(
                title = "Format Mismatch",
                detail = "Trying alternate stream container format (HLS / DASH / Progressive)…",
                shouldTryNextFormat = true,
                shouldFailoverSource = true
            )
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> PlaybackDiagnostic(
                title = "Connection Timeout",
                detail = "Could not reach stream host. Check network or proxy settings.",
                shouldFailoverSource = true
            )
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FAILED -> PlaybackDiagnostic(
                title = "Decoder Error",
                detail = "Hardware decoder failed for this codec. Try Software Decoder in Player Settings.",
                shouldFailoverSource = true
            )
            else -> PlaybackDiagnostic(
                title = "Playback Failed (${error.errorCodeName})",
                detail = error.cause?.localizedMessage ?: error.localizedMessage ?: "Unable to play this source.",
                shouldTryNextFormat = true,
                shouldFailoverSource = true
            )
        }
    }

    private inline fun <reified T : Throwable> findCause(error: Throwable?): T? {
        var current = error
        var depth = 0
        while (current != null && depth < 10) {
            if (current is T) return current
            current = current.cause
            depth++
        }
        return null
    }
}
