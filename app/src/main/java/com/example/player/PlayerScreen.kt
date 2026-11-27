package com.example.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.util.TypedValue
import android.view.KeyEvent as AndroidKeyEvent
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.example.data.model.AppSettings
import com.example.data.model.AspectRatioPreset
import com.example.data.model.DecoderPreference
import com.example.data.model.EpisodeItem
import com.example.data.model.PlaybackRequest
import com.example.data.model.PlayerOverlayStyle
import com.example.data.model.SubtitleStylePreset
import com.example.ui.components.FrostedGlassPanel
import com.example.ui.components.GlassActionButton
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.GlassIconButton
import com.example.ui.components.QualityBadge
import com.example.ui.components.formatDurationTimestamp
import com.example.ui.components.tvGlassFocusable
import com.example.ui.theme.GlassBorderDark
import com.example.ui.theme.IncognitoViolet
import com.example.ui.theme.IndigoBright
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianCardBase
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.TabularMonoMedium
import com.example.ui.theme.TabularMonoSmall
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPure
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

private enum class PlayerSheet {
    NONE,
    SOURCES,
    SUBTITLES,
    AUDIO,
    SPEED,
    SETTINGS
}

private data class TrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val isSelected: Boolean
)

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    request: PlaybackRequest,
    settings: AppSettings,
    onSaveProgress: (PlaybackRequest, Long, Long) -> Unit,
    onSwitchEpisode: (EpisodeItem) -> Unit,
    onUpdateOverlayStyle: (PlayerOverlayStyle) -> Unit,
    onUpdateAutoHide: (Int) -> Unit,
    onUpdateAutoPlayNext: (Boolean) -> Unit,
    onUpdateDecoder: (DecoderPreference) -> Unit,
    onUpdateSubtitleAppearance: (Float, Float, SubtitleStylePreset) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    // Enforce fullscreen landscape cinema mode + keep screen awake while playing
    DisposableEffect(activity) {
        val prevOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val insetsController = activity?.window?.let {
            WindowCompat.getInsetsController(it, it.decorView)
        }
        insetsController?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = prevOrientation
        }
    }

    // Core playback state
    var activeStreamIndex by remember(request) { mutableIntStateOf(request.initialStreamIndex.coerceAtLeast(0)) }
    val currentStream = request.streams.getOrNull(activeStreamIndex)
    var formatAttemptIndex by remember(request, activeStreamIndex) { mutableIntStateOf(0) }
    val formatOrder = remember(currentStream) {
        currentStream?.let { PlayerEngineFactory.inferFormatOrder(it) } ?: listOf(StreamFormat.HLS)
    }
    var failedSourceIndices by remember(request) { mutableStateOf(emptySet<Int>()) }

    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var playbackEnded by remember { mutableStateOf(false) }
    var currentPositionMs by remember { mutableLongStateOf(request.resumePositionMs) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableLongStateOf(0L) }

    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var aspectRatio by remember(settings.defaultAspectRatio) { mutableStateOf(settings.defaultAspectRatio) }
    var isLocked by remember { mutableStateOf(false) }
    var lockChipVisible by remember { mutableStateOf(false) }

    // Overlay visibility & bulletproof auto-hide state machine
    var controlsVisible by remember { mutableStateOf(true) }
    var interactionNonce by remember { mutableLongStateOf(0L) }
    var activeSheet by remember { mutableStateOf(PlayerSheet.NONE) }
    var seekFeedbackText by remember { mutableStateOf<String?>(null) }
    var seekFeedbackNonce by remember { mutableLongStateOf(0L) }
    var diagnosticBanner by remember { mutableStateOf<PlaybackDiagnostic?>(null) }

    // Track lists
    var audioTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var subtitleTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var subtitlesDisabled by remember { mutableStateOf(false) }

    // Series episode navigation
    val currentEpisodeIdx = remember(request) {
        if (request.season != null && request.episode != null) {
            request.episodes.indexOfFirst { it.season == request.season && it.episode == request.episode }
        } else -1
    }
    val prevEpisode = remember(request, currentEpisodeIdx) {
        if (currentEpisodeIdx > 0) request.episodes.getOrNull(currentEpisodeIdx - 1) else null
    }
    val nextEpisode = remember(request, currentEpisodeIdx) {
        if (currentEpisodeIdx >= 0) request.episodes.getOrNull(currentEpisodeIdx + 1) else null
    }
    var autoPlayDismissed by remember(request) { mutableStateOf(false) }
    var autoPlayCountdown by remember(request) { mutableIntStateOf(10) }

    // Create ExoPlayer instance (recreates only if decoder preference changes)
    val exoPlayer = remember(settings.decoderPreference) {
        PlayerEngineFactory.createExoPlayer(context, settings.decoderPreference)
    }

    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }

    fun markUserInteraction() {
        interactionNonce += 1L
    }

    fun showControlsAndResetTimer() {
        controlsVisible = true
        interactionNonce += 1L
    }

    fun seekRelative(deltaMs: Long) {
        val target = (exoPlayer.currentPosition + deltaMs).coerceIn(0L, exoPlayer.duration.coerceAtLeast(0L))
        exoPlayer.seekTo(target)
        currentPositionMs = target
        seekFeedbackText = if (deltaMs > 0) "+${deltaMs / 1000}s" else "${deltaMs / 1000}s"
        seekFeedbackNonce += 1L
        if (controlsVisible) markUserInteraction()
    }

    // Load & prepare current stream with format fallback
    LaunchedEffect(exoPlayer, request, activeStreamIndex, formatAttemptIndex, settings.httpProxy) {
        val stream = request.streams.getOrNull(activeStreamIndex) ?: return@LaunchedEffect
        val format = formatOrder.getOrElse(formatAttemptIndex) { StreamFormat.HLS }
        diagnosticBanner = null
        playbackEnded = false
        isBuffering = true

        val source = PlayerEngineFactory.buildMediaSource(
            stream = stream,
            format = format,
            externalSubtitles = request.externalSubtitles,
            httpProxySpec = settings.httpProxy
        )
        exoPlayer.setMediaSource(source)
        exoPlayer.prepare()
        if (request.resumePositionMs > 5_000L && formatAttemptIndex == 0 && currentPositionMs == request.resumePositionMs) {
            exoPlayer.seekTo(request.resumePositionMs)
        } else if (currentPositionMs > 5_000L) {
            exoPlayer.seekTo(currentPositionMs)
        }
        exoPlayer.playWhenReady = true
    }

    // Attach Player.Listener for playback state, tracks, behind-live-window recovery & failover
    DisposableEffect(exoPlayer, request) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                playbackEnded = playbackState == Player.STATE_ENDED
                if (playbackState == Player.STATE_READY) {
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    diagnosticBanner = null
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val audios = mutableListOf<TrackOption>()
                val subs = mutableListOf<TrackOption>()
                var anySubSelected = false

                tracks.groups.forEachIndexed { gIndex, group ->
                    when (group.type) {
                        C.TRACK_TYPE_AUDIO -> {
                            for (tIndex in 0 until group.length) {
                                if (!group.isTrackSupported(tIndex)) continue
                                val fmt = group.getTrackFormat(tIndex)
                                val label = buildString {
                                    append(fmt.label ?: fmt.language?.uppercase() ?: "Audio ${audios.size + 1}")
                                    if (fmt.channelCount > 0) append(" · ${fmt.channelCount}ch")
                                }
                                audios.add(TrackOption(gIndex, tIndex, label, group.isTrackSelected(tIndex)))
                            }
                        }
                        C.TRACK_TYPE_TEXT -> {
                            for (tIndex in 0 until group.length) {
                                val fmt = group.getTrackFormat(tIndex)
                                val selected = group.isTrackSelected(tIndex)
                                if (selected) anySubSelected = true
                                val label = fmt.label
                                    ?: fmt.language?.uppercase()
                                    ?: "Subtitle ${subs.size + 1}"
                                subs.add(TrackOption(gIndex, tIndex, label, selected))
                            }
                        }
                    }
                }
                audioTracks = audios
                subtitleTracks = subs
                subtitlesDisabled = !anySubSelected
            }

            override fun onPlayerError(error: PlaybackException) {
                val diagnosis = PlayerEngineFactory.diagnoseError(error)
                if (diagnosis.isBehindLiveWindow) {
                    // Automatic ERROR_CODE_BEHIND_LIVE_WINDOW recovery
                    exoPlayer.seekToDefaultPosition()
                    exoPlayer.prepare()
                    exoPlayer.playWhenReady = true
                    diagnosticBanner = diagnosis
                    return
                }

                // 1. Try next format for extensionless or container-mismatched URLs (HLS -> DASH -> Progressive)
                if (diagnosis.shouldTryNextFormat && formatAttemptIndex + 1 < formatOrder.size) {
                    diagnosticBanner = diagnosis
                    formatAttemptIndex += 1
                    return
                }

                // 2. Automatic stream source failover to next healthy stream
                failedSourceIndices = failedSourceIndices + activeStreamIndex
                val nextHealthyIndex = request.streams.indices.firstOrNull { idx ->
                    idx != activeStreamIndex && idx !in failedSourceIndices
                }

                if (diagnosis.shouldFailoverSource && nextHealthyIndex != null) {
                    diagnosticBanner = diagnosis.copy(
                        detail = "${diagnosis.detail} Switching to source #${nextHealthyIndex + 1}…"
                    )
                    formatAttemptIndex = 0
                    activeStreamIndex = nextHealthyIndex
                } else {
                    diagnosticBanner = diagnosis
                    controlsVisible = true
                }
            }
        }
        exoPlayer.addListener(listener)

        onDispose {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            onSaveProgress(request, pos, dur)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Periodic position polling + background Continue Watching save (NEVER resets auto-hide timer!)
    LaunchedEffect(exoPlayer, request) {
        var tickCount = 0
        while (true) {
            if (!isScrubbing) {
                currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                val d = exoPlayer.duration
                if (d > 0L) durationMs = d
            }
            tickCount++
            if (tickCount % 20 == 0 && exoPlayer.isPlaying && durationMs > 0L) {
                onSaveProgress(request, exoPlayer.currentPosition.coerceAtLeast(0L), durationMs)
            }
            delay(500L)
        }
    }

    // BULLETPROOF AUTO-HIDE CONTROLLER:
    // Strictly keyed on user interactions, play state, scrubbing, sheet state, and timeout —
    // NEVER keyed on currentPositionMs, so playback ticks can NEVER keep top/bottom trays open!
    LaunchedEffect(
        controlsVisible,
        isPlaying,
        isBuffering,
        isScrubbing,
        activeSheet,
        interactionNonce,
        settings.autoHideSeconds,
        isLocked
    ) {
        if (controlsVisible && isPlaying && !isBuffering && !isScrubbing && activeSheet == PlayerSheet.NONE && !isLocked) {
            delay(settings.autoHideSeconds * 1000L)
            controlsVisible = false
        }
    }

    // Auto-hide lock chip after 3s
    LaunchedEffect(isLocked, lockChipVisible) {
        if (isLocked && lockChipVisible) {
            delay(3_000L)
            lockChipVisible = false
        }
    }

    // Auto-hide seek toast
    LaunchedEffect(seekFeedbackNonce) {
        if (seekFeedbackText != null) {
            delay(850L)
            seekFeedbackText = null
        }
    }

    // Auto-Play Next Episode countdown when nearing end or finished
    val showAutoPlayNext = remember(
        nextEpisode,
        settings.autoPlayNextEpisode,
        autoPlayDismissed,
        playbackEnded,
        currentPositionMs,
        durationMs
    ) {
        val nearEnd = durationMs > 60_000L && (durationMs - currentPositionMs) in 1L..15_000L
        nextEpisode != null && settings.autoPlayNextEpisode && !autoPlayDismissed && (playbackEnded || nearEnd)
    }

    LaunchedEffect(showAutoPlayNext, nextEpisode) {
        if (showAutoPlayNext && nextEpisode != null) {
            autoPlayCountdown = 10
            while (autoPlayCountdown > 0) {
                delay(1_000L)
                autoPlayCountdown -= 1
            }
            if (!autoPlayDismissed) {
                onSwitchEpisode(nextEpisode)
            }
        }
    }

    // Apply subtitle styling dynamically to PlayerView's SubtitleView
    LaunchedEffect(playerViewRef, settings.subtitleFontScale, settings.subtitleBgOpacity, settings.subtitlePreset) {
        val subView = playerViewRef?.subtitleView ?: return@LaunchedEffect
        val bgAlpha = (settings.subtitleBgOpacity * 255).toInt().coerceIn(0, 255)
        val bgColor = AndroidColor.argb(bgAlpha, 7, 8, 15)
        val edgeType = when (settings.subtitlePreset) {
            SubtitleStylePreset.MINIMAL_OUTLINE -> CaptionStyleCompat.EDGE_TYPE_OUTLINE
            SubtitleStylePreset.HIGH_CONTRAST -> CaptionStyleCompat.EDGE_TYPE_RAISED
            else -> CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
        }
        subView.setStyle(
            CaptionStyleCompat(
                settings.subtitlePreset.foregroundArgb,
                bgColor,
                AndroidColor.TRANSPARENT,
                edgeType,
                settings.subtitlePreset.edgeColorArgb,
                Typeface.SANS_SERIF
            )
        )
        subView.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, 18f * settings.subtitleFontScale)
    }

    // Apply aspect ratio mode to PlayerView
    LaunchedEffect(playerViewRef, aspectRatio) {
        val pv = playerViewRef ?: return@LaunchedEffect
        pv.resizeMode = when (aspectRatio) {
            AspectRatioPreset.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
            AspectRatioPreset.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            AspectRatioPreset.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
            AspectRatioPreset.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
        }
    }

    // Back handler (closes sheets first, then exits player cleanly)
    BackHandler {
        when {
            activeSheet != PlayerSheet.NONE -> {
                activeSheet = PlayerSheet.NONE
                showControlsAndResetTimer()
            }
            isLocked -> {
                lockChipVisible = true
            }
            else -> onBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val code = keyEvent.nativeKeyEvent.keyCode

                if (isLocked) {
                    lockChipVisible = true
                    return@onPreviewKeyEvent code != AndroidKeyEvent.KEYCODE_BACK
                }

                if (activeSheet != PlayerSheet.NONE) {
                    if (code == AndroidKeyEvent.KEYCODE_BACK) {
                        activeSheet = PlayerSheet.NONE
                        showControlsAndResetTimer()
                        return@onPreviewKeyEvent true
                    }
                    return@onPreviewKeyEvent false
                }

                when (code) {
                    AndroidKeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        showControlsAndResetTimer()
                        true
                    }
                    AndroidKeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                        seekRelative(10_000L)
                        true
                    }
                    AndroidKeyEvent.KEYCODE_MEDIA_REWIND -> {
                        seekRelative(-10_000L)
                        true
                    }
                    AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                        if (!controlsVisible) {
                            seekRelative(-10_000L)
                            true
                        } else {
                            markUserInteraction()
                            false
                        }
                    }
                    AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (!controlsVisible) {
                            seekRelative(10_000L)
                            true
                        } else {
                            markUserInteraction()
                            false
                        }
                    }
                    AndroidKeyEvent.KEYCODE_DPAD_CENTER,
                    AndroidKeyEvent.KEYCODE_ENTER,
                    AndroidKeyEvent.KEYCODE_DPAD_UP,
                    AndroidKeyEvent.KEYCODE_DPAD_DOWN -> {
                        if (!controlsVisible) {
                            showControlsAndResetTimer()
                            true
                        } else {
                            markUserInteraction()
                            false
                        }
                    }
                    else -> false
                }
            }
            .pointerInput(isLocked, activeSheet) {
                detectTapGestures(
                    onTap = {
                        if (isLocked) {
                            lockChipVisible = !lockChipVisible
                        } else if (activeSheet != PlayerSheet.NONE) {
                            activeSheet = PlayerSheet.NONE
                            showControlsAndResetTimer()
                        } else {
                            if (controlsVisible) {
                                controlsVisible = false
                            } else {
                                showControlsAndResetTimer()
                            }
                        }
                    },
                    onDoubleTap = { offset ->
                        if (isLocked || activeSheet != PlayerSheet.NONE) return@detectTapGestures
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        when {
                            offset.x < width * 0.36f -> seekRelative(-10_000L)
                            offset.x > width * 0.64f -> seekRelative(10_000L)
                            else -> {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                showControlsAndResetTimer()
                            }
                        }
                    }
                )
            }
            .testTag("player_root")
    ) {
        // Native Media3 PlayerView surface (useController = false so our frosted-glass overlay has total control)
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    keepScreenOn = true
                    setShutterBackgroundColor(AndroidColor.BLACK)
                    playerViewRef = this
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
                playerViewRef = view
            },
            modifier = Modifier.fillMaxSize()
        )

        // Buffering spinner
        if (isBuffering && diagnosticBanner == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(64.dp)
                    .background(ObsidianCanvas.copy(alpha = 0.65f), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = IndigoBright,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        // ±10s Seek OSD Pill
        AnimatedVisibility(
            visible = seekFeedbackText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            FrostedGlassPanel(
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isForward = seekFeedbackText?.startsWith("+") == true
                    Icon(
                        imageVector = if (isForward) Icons.Default.FastForward else Icons.Default.FastRewind,
                        contentDescription = null,
                        tint = IndigoBright,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = seekFeedbackText.orEmpty(),
                        style = TabularMonoMedium,
                        color = TextPure
                    )
                }
            }
        }

        // Diagnostic Error / Failover Banner
        AnimatedVisibility(
            visible = diagnosticBanner != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 74.dp, start = 20.dp, end = 20.dp)
        ) {
            diagnosticBanner?.let { diag ->
                FrostedGlassPanel(
                    shape = RoundedCornerShape(16.dp),
                    borderColor = if (diag.isGeoBlocked) RoseAlert.copy(alpha = 0.8f) else IndigoBright.copy(alpha = 0.55f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = if (diag.isGeoBlocked) RoseAlert else IndigoBright
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = diag.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPure
                            )
                            Text(
                                text = diag.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        GlassActionButton(
                            text = "Sources",
                            onClick = { activeSheet = PlayerSheet.SOURCES },
                            minHeight = 38.dp
                        )
                    }
                }
            }
        }

        // TOP TRAY (obeys controlsVisible & auto-hides in sync with bottom tray!)
        AnimatedVisibility(
            visible = controlsVisible && !isLocked && activeSheet == PlayerSheet.NONE,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                ObsidianCanvas.copy(alpha = 0.88f),
                                ObsidianCanvas.copy(alpha = 0.42f),
                                Color.Transparent
                            )
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        GlassIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack,
                            size = 44.dp,
                            modifier = Modifier.testTag("player_back_button")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = request.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPure,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subLine = listOfNotNull(
                                request.subtitle,
                                currentStream?.name
                            ).joinToString(" · ")
                            if (subLine.isNotBlank()) {
                                Text(
                                    text = subLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (settings.incognitoMode) {
                            Row(
                                modifier = Modifier
                                    .background(IncognitoViolet.copy(alpha = 0.25f), RoundedCornerShape(50))
                                    .border(1.dp, IncognitoViolet.copy(alpha = 0.6f), RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VisibilityOff,
                                    contentDescription = "Incognito",
                                    tint = IncognitoViolet,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Incognito",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPure
                                )
                            }
                        }
                        currentStream?.qualityBadges?.take(2)?.forEach { badge ->
                            QualityBadge(text = badge)
                        }
                    }
                }
            }
        }

        // BOTTOM FROSTED-GLASS TRAY (Nuvio Floating Glass vs Netflix Minimal)
        AnimatedVisibility(
            visible = controlsVisible && !isLocked && activeSheet == PlayerSheet.NONE,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            val isFloating = settings.playerOverlayStyle == PlayerOverlayStyle.NUVIO_FLOATING_GLASS
            val trayContent: @Composable () -> Unit = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Timeline Scrubber Row
                    val shownPos = if (isScrubbing) scrubPositionMs else currentPositionMs
                    val safeDuration = durationMs.coerceAtLeast(1L)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = formatDurationTimestamp(shownPos),
                            style = TabularMonoSmall,
                            color = TextPure
                        )
                        Slider(
                            value = (shownPos.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f),
                            onValueChange = { fraction ->
                                isScrubbing = true
                                scrubPositionMs = (fraction * safeDuration).toLong()
                                markUserInteraction()
                            },
                            onValueChangeFinished = {
                                exoPlayer.seekTo(scrubPositionMs)
                                currentPositionMs = scrubPositionMs
                                isScrubbing = false
                                markUserInteraction()
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = TextPure,
                                activeTrackColor = IndigoBright,
                                inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp)
                                .testTag("player_scrubber")
                        )
                        Text(
                            text = formatDurationTimestamp(durationMs),
                            style = TabularMonoSmall,
                            color = TextSecondary
                        )
                    }

                    // Single-row crisp ONE-WORD action tray (zero wrapping or clipping)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (prevEpisode != null) {
                            PlayerTrayButton(
                                icon = Icons.Default.SkipPrevious,
                                label = "Prev",
                                onClick = {
                                    markUserInteraction()
                                    onSwitchEpisode(prevEpisode)
                                },
                                tag = "tray_prev"
                            )
                        }
                        PlayerTrayButton(
                            icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            label = if (isPlaying) "Pause" else "Play",
                            highlighted = true,
                            onClick = {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                markUserInteraction()
                            },
                            tag = "tray_play_pause"
                        )
                        if (nextEpisode != null) {
                            PlayerTrayButton(
                                icon = Icons.Default.SkipNext,
                                label = "Next",
                                onClick = {
                                    markUserInteraction()
                                    onSwitchEpisode(nextEpisode)
                                },
                                tag = "tray_next"
                            )
                        }
                        PlayerTrayButton(
                            icon = Icons.Default.Layers,
                            label = "Sources",
                            onClick = {
                                activeSheet = PlayerSheet.SOURCES
                                markUserInteraction()
                            },
                            tag = "tray_sources"
                        )
                        PlayerTrayButton(
                            icon = Icons.Default.Subtitles,
                            label = "Subs",
                            onClick = {
                                activeSheet = PlayerSheet.SUBTITLES
                                markUserInteraction()
                            },
                            tag = "tray_subs"
                        )
                        PlayerTrayButton(
                            icon = Icons.Default.Audiotrack,
                            label = "Audio",
                            onClick = {
                                activeSheet = PlayerSheet.AUDIO
                                markUserInteraction()
                            },
                            tag = "tray_audio"
                        )
                        PlayerTrayButton(
                            icon = Icons.Default.Speed,
                            label = "Speed",
                            onClick = {
                                activeSheet = PlayerSheet.SPEED
                                markUserInteraction()
                            },
                            tag = "tray_speed"
                        )
                        PlayerTrayButton(
                            icon = Icons.Default.AspectRatio,
                            label = aspectRatio.label, // Fit / Zoom / Stretch / 4:3
                            onClick = {
                                aspectRatio = aspectRatio.next()
                                markUserInteraction()
                            },
                            tag = "tray_aspect"
                        )
                        PlayerTrayButton(
                            icon = Icons.Default.Lock,
                            label = "Lock",
                            onClick = {
                                isLocked = true
                                lockChipVisible = true
                                controlsVisible = false
                            },
                            tag = "tray_lock"
                        )
                        PlayerTrayButton(
                            icon = Icons.Default.Settings,
                            label = "Settings",
                            onClick = {
                                activeSheet = PlayerSheet.SETTINGS
                                markUserInteraction()
                            },
                            tag = "tray_settings"
                        )
                    }
                }
            }

            if (isFloating) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FrostedGlassPanel(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        trayContent()
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    ObsidianCanvas.copy(alpha = 0.78f),
                                    ObsidianCanvas.copy(alpha = 0.94f)
                                )
                            )
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    trayContent()
                }
            }
        }

        // Screen Lock Unlock Pill
        AnimatedVisibility(
            visible = isLocked && lockChipVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(20.dp)
        ) {
            GlassActionButton(
                text = "Unlock",
                icon = Icons.Default.LockOpen,
                onClick = {
                    isLocked = false
                    lockChipVisible = false
                    showControlsAndResetTimer()
                }
            )
        }

        // Auto-Play Next Episode Countdown Overlay
        AnimatedVisibility(
            visible = showAutoPlayNext && nextEpisode != null,
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 24.dp, bottom = if (controlsVisible) 138.dp else 28.dp)
        ) {
            nextEpisode?.let { ep ->
                FrostedGlassPanel(
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.width(300.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "UP NEXT IN ${autoPlayCountdown}s",
                            style = TabularMonoSmall,
                            color = IndigoBright
                        )
                        Text(
                            text = "S${ep.season}:E${ep.episode} · ${ep.title}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPure,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassActionButton(
                                text = "Play",
                                icon = Icons.Default.PlayArrow,
                                primary = true,
                                onClick = { onSwitchEpisode(ep) },
                                minHeight = 40.dp,
                                modifier = Modifier.weight(1f)
                            )
                            GlassActionButton(
                                text = "Cancel",
                                onClick = { autoPlayDismissed = true },
                                minHeight = 40.dp
                            )
                        }
                    }
                }
            }
        }

        // IN-PLAYER FROSTED SHEETS (Sources / Subs / Audio / Speed / Quick Settings)
        if (activeSheet != PlayerSheet.NONE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianCanvas.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                PlayerModalSheet(
                    sheet = activeSheet,
                    request = request,
                    activeStreamIndex = activeStreamIndex,
                    failedSources = failedSourceIndices,
                    audioTracks = audioTracks,
                    subtitleTracks = subtitleTracks,
                    subtitlesDisabled = subtitlesDisabled,
                    playbackSpeed = playbackSpeed,
                    settings = settings,
                    onClose = {
                        activeSheet = PlayerSheet.NONE
                        showControlsAndResetTimer()
                    },
                    onSelectSource = { idx ->
                        formatAttemptIndex = 0
                        activeStreamIndex = idx
                        activeSheet = PlayerSheet.NONE
                        showControlsAndResetTimer()
                    },
                    onSelectAudio = { opt ->
                        val groups = exoPlayer.currentTracks.groups
                        groups.getOrNull(opt.groupIndex)?.let { grp ->
                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                .buildUpon()
                                .setOverrideForType(TrackSelectionOverride(grp.mediaTrackGroup, opt.trackIndex))
                                .build()
                        }
                        activeSheet = PlayerSheet.NONE
                        showControlsAndResetTimer()
                    },
                    onDisableSubtitles = {
                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                            .buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                            .build()
                        subtitlesDisabled = true
                    },
                    onSelectSubtitle = { opt ->
                        val groups = exoPlayer.currentTracks.groups
                        groups.getOrNull(opt.groupIndex)?.let { grp ->
                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                .buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                .setOverrideForType(TrackSelectionOverride(grp.mediaTrackGroup, opt.trackIndex))
                                .build()
                        }
                        subtitlesDisabled = false
                    },
                    onSelectSpeed = { spd ->
                        playbackSpeed = spd
                        exoPlayer.playbackParameters = PlaybackParameters(spd)
                        activeSheet = PlayerSheet.NONE
                        showControlsAndResetTimer()
                    },
                    onUpdateOverlayStyle = onUpdateOverlayStyle,
                    onUpdateAutoHide = onUpdateAutoHide,
                    onUpdateAutoPlayNext = onUpdateAutoPlayNext,
                    onUpdateDecoder = onUpdateDecoder,
                    onUpdateSubtitleAppearance = onUpdateSubtitleAppearance,
                    onRetryCurrentSource = {
                        formatAttemptIndex = 0
                        exoPlayer.prepare()
                        exoPlayer.playWhenReady = true
                        activeSheet = PlayerSheet.NONE
                    }
                )
            }
        }
    }
}

@Composable
private fun PlayerTrayButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    tag: String = ""
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 58.dp, minHeight = 48.dp)
            .tvGlassFocusable(shape = shape, focusScale = 1.07f, onClick = onClick)
            .background(
                color = if (highlighted) IndigoPrimary.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.08f),
                shape = shape
            )
            .border(
                width = 1.dp,
                color = if (highlighted) IndigoBright else Color.White.copy(alpha = 0.14f),
                shape = shape
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = TextPure,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPure,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerModalSheet(
    sheet: PlayerSheet,
    request: PlaybackRequest,
    activeStreamIndex: Int,
    failedSources: Set<Int>,
    audioTracks: List<TrackOption>,
    subtitleTracks: List<TrackOption>,
    subtitlesDisabled: Boolean,
    playbackSpeed: Float,
    settings: AppSettings,
    onClose: () -> Unit,
    onSelectSource: (Int) -> Unit,
    onSelectAudio: (TrackOption) -> Unit,
    onDisableSubtitles: () -> Unit,
    onSelectSubtitle: (TrackOption) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onUpdateOverlayStyle: (PlayerOverlayStyle) -> Unit,
    onUpdateAutoHide: (Int) -> Unit,
    onUpdateAutoPlayNext: (Boolean) -> Unit,
    onUpdateDecoder: (DecoderPreference) -> Unit,
    onUpdateSubtitleAppearance: (Float, Float, SubtitleStylePreset) -> Unit,
    onRetryCurrentSource: () -> Unit
) {
    val sheetTitle = when (sheet) {
        PlayerSheet.SOURCES -> "Stream Sources (${request.streams.size})"
        PlayerSheet.SUBTITLES -> "Subtitles & Styling"
        PlayerSheet.AUDIO -> "Audio Tracks"
        PlayerSheet.SPEED -> "Playback Speed"
        PlayerSheet.SETTINGS -> "Player Controls"
        PlayerSheet.NONE -> ""
    }

    FrostedGlassPanel(
        modifier = Modifier
            .fillMaxWidth(0.78f)
            .heightIn(max = 360.dp),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = sheetTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPure
                )
                GlassIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = "Close",
                    onClick = onClose,
                    size = 38.dp
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            when (sheet) {
                PlayerSheet.SOURCES -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(request.streams) { idx, src ->
                            val isActive = idx == activeStreamIndex
                            val failed = idx in failedSources
                            val rowShape = RoundedCornerShape(12.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tvGlassFocusable(shape = rowShape, focusScale = 1.02f) { onSelectSource(idx) }
                                    .background(
                                        if (isActive) IndigoPrimary.copy(alpha = 0.24f) else ObsidianSurface.copy(alpha = 0.72f),
                                        rowShape
                                    )
                                    .border(
                                        1.dp,
                                        if (isActive) IndigoBright else GlassBorderDark,
                                        rowShape
                                    )
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = src.name + if (failed) " (Failed)" else "",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (failed) RoseAlert else TextPure,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (src.title.isNotBlank() && src.title != src.name) {
                                        Text(
                                            text = src.title.replace("\n", " · "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        src.qualityBadges.forEach { QualityBadge(text = it) }
                                    }
                                }
                                if (isActive) {
                                    Icon(Icons.Default.Check, contentDescription = "Active", tint = IndigoBright)
                                }
                            }
                        }
                    }
                }

                PlayerSheet.AUDIO -> {
                    if (audioTracks.isEmpty()) {
                        Text("Default audio track active.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(audioTracks) { _, opt ->
                                SelectableTrackRow(
                                    label = opt.label,
                                    selected = opt.isSelected,
                                    onClick = { onSelectAudio(opt) }
                                )
                            }
                        }
                    }
                }

                PlayerSheet.SUBTITLES -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            SelectableTrackRow(
                                label = "Off (Disable Subtitles)",
                                selected = subtitlesDisabled,
                                onClick = onDisableSubtitles
                            )
                        }
                        itemsIndexed(subtitleTracks) { _, opt ->
                            SelectableTrackRow(
                                label = opt.label,
                                selected = !subtitlesDisabled && opt.isSelected,
                                onClick = { onSelectSubtitle(opt) }
                            )
                        }
                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Font Size (${(settings.subtitleFontScale * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                            Slider(
                                value = settings.subtitleFontScale,
                                onValueChange = {
                                    onUpdateSubtitleAppearance(it, settings.subtitleBgOpacity, settings.subtitlePreset)
                                },
                                valueRange = 0.75f..1.65f,
                                colors = SliderDefaults.colors(thumbColor = TextPure, activeTrackColor = IndigoBright)
                            )
                            Text(
                                text = "Background Opacity (${(settings.subtitleBgOpacity * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                            Slider(
                                value = settings.subtitleBgOpacity,
                                onValueChange = {
                                    onUpdateSubtitleAppearance(settings.subtitleFontScale, it, settings.subtitlePreset)
                                },
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(thumbColor = TextPure, activeTrackColor = IndigoBright)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SubtitleStylePreset.entries.forEach { preset ->
                                    GlassFilterChip(
                                        label = preset.label,
                                        selected = settings.subtitlePreset == preset,
                                        onClick = {
                                            onUpdateSubtitleAppearance(
                                                settings.subtitleFontScale,
                                                settings.subtitleBgOpacity,
                                                preset
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                PlayerSheet.SPEED -> {
                    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        speeds.forEach { spd ->
                            GlassFilterChip(
                                label = "${spd}x",
                                selected = playbackSpeed == spd,
                                onClick = { onSelectSpeed(spd) }
                            )
                        }
                    }
                }

                PlayerSheet.SETTINGS -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            Text("Overlay Style", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PlayerOverlayStyle.entries.forEach { style ->
                                    GlassFilterChip(
                                        label = style.label,
                                        selected = settings.playerOverlayStyle == style,
                                        onClick = { onUpdateOverlayStyle(style) }
                                    )
                                }
                            }
                        }
                        item {
                            Text("Auto-Hide Controls", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(3, 5, 8).forEach { sec ->
                                    GlassFilterChip(
                                        label = "${sec}s",
                                        selected = settings.autoHideSeconds == sec,
                                        onClick = { onUpdateAutoHide(sec) }
                                    )
                                }
                            }
                        }
                        item {
                            Text("Decoder", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DecoderPreference.entries.forEach { dec ->
                                    GlassFilterChip(
                                        label = dec.label,
                                        selected = settings.decoderPreference == dec,
                                        onClick = { onUpdateDecoder(dec) }
                                    )
                                }
                            }
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Auto-Play Next Episode", style = MaterialTheme.typography.titleSmall, color = TextPure)
                                Switch(
                                    checked = settings.autoPlayNextEpisode,
                                    onCheckedChange = onUpdateAutoPlayNext,
                                    colors = SwitchDefaults.colors(checkedTrackColor = IndigoPrimary)
                                )
                            }
                        }
                        item {
                            GlassActionButton(
                                text = "Reload Stream",
                                icon = Icons.Default.Refresh,
                                onClick = onRetryCurrentSource,
                                minHeight = 42.dp
                            )
                        }
                    }
                }

                PlayerSheet.NONE -> Unit
            }
        }
    }
}

@Composable
private fun SelectableTrackRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tvGlassFocusable(shape = shape, focusScale = 1.02f, onClick = onClick)
            .background(
                if (selected) IndigoPrimary.copy(alpha = 0.25f) else ObsidianCardBase.copy(alpha = 0.72f),
                shape
            )
            .border(1.dp, if (selected) IndigoBright else GlassBorderDark, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = TextPure,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(Icons.Default.Check, contentDescription = "Selected", tint = IndigoBright, modifier = Modifier.size(18.dp))
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
