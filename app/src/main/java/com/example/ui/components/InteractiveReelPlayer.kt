package com.example.ui.components

import android.content.pm.ActivityInfo
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.delay
import java.util.Locale

private val REEL_SPEED_OPTIONS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

private enum class VideoAspectMode { FIT, FILL }

private fun formatVideoTimeMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

/**
 * Modern DH 01 Reel & Video player with true fullscreen mode:
 * - Inline preview respects [lowDataMode] (prevents auto-play / pre-fetch until tapped).
 * - Fullscreen dialog hides status bar, notification icons & navigation bars using
 *   [ImmersiveFullscreenEffect] (BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE).
 * - Supports landscape/portrait lock toggle, aspect-fit/fill + pinch-to-zoom,
 *   play/pause, -10s/+10s seek, interactive seek bar, mute, playback speed (0.5x–2.0x),
 *   controls lock, and auto-hide overlay controls after 3.5 seconds while playing.
 */
@Composable
fun InteractiveReelPlayer(
    uriString: String,
    isPlaying: Boolean,
    autoPlayEnabled: Boolean,
    autoScrollEnabled: Boolean,
    onToggleAutoPlay: (Boolean) -> Unit,
    onToggleAutoScroll: (Boolean) -> Unit,
    onRequestPlayPause: (Boolean) -> Unit,
    onVideoCompleted: () -> Unit = {},
    lowDataMode: Boolean = false,
    title: String = "",
    modifier: Modifier = Modifier
) {
    val language = LocalAppLanguage.current
    var isFullscreen by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var speedIndex by remember { mutableIntStateOf(2) } // 1.0x default
    var aspectMode by remember { mutableStateOf(VideoAspectMode.FIT) }
    var userHasStartedInLowData by remember(uriString) { mutableStateOf(false) }
    var resumePositionMs by remember(uriString) { mutableIntStateOf(0) }

    val effectiveAutoPlay = autoPlayEnabled && !lowDataMode
    val canLoadStream = !lowDataMode || isPlaying || userHasStartedInLowData

    if (!canLoadStream) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(240.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(DarkSurface)
                .clickable {
                    userHasStartedInLowData = true
                    onRequestPlayPause(true)
                }
                .testTag("interactive_reel_player"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = GoldAccent,
                    modifier = Modifier.size(60.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play video",
                            tint = EmeraldDeep,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Text(
                    text = when (language) {
                        AppLanguage.HAUSA -> "Low Data Mode • Danna don kunna bidiyo"
                        AppLanguage.ARABIC -> "وضع توفير البيانات • اضغط لتشغيل الفيديو"
                        AppLanguage.ENGLISH -> "Low Data Mode • Tap to load & play"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldLight,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        return
    }

    if (!isFullscreen) {
        VideoPlayerSurface(
            uriString = uriString,
            title = title,
            isPlaying = isPlaying,
            effectiveAutoPlay = effectiveAutoPlay,
            autoScrollEnabled = autoScrollEnabled,
            isMuted = isMuted,
            isLocked = isLocked,
            speedIndex = speedIndex,
            aspectMode = aspectMode,
            isFullscreen = false,
            initialSeekMs = resumePositionMs,
            onPositionSnapshot = { resumePositionMs = it },
            onToggleMute = { isMuted = !isMuted },
            onCycleSpeed = { speedIndex = (speedIndex + 1) % REEL_SPEED_OPTIONS.size },
            onToggleAspect = {
                aspectMode = if (aspectMode == VideoAspectMode.FIT) VideoAspectMode.FILL else VideoAspectMode.FIT
            },
            onToggleLock = { isLocked = !isLocked },
            onToggleAutoPlay = onToggleAutoPlay,
            onToggleAutoScroll = onToggleAutoScroll,
            onRequestPlayPause = onRequestPlayPause,
            onEnterOrExitFullscreen = { isFullscreen = true },
            onToggleOrientationLock = null,
            orientationLock = null,
            onVideoCompleted = onVideoCompleted,
            modifier = modifier
                .fillMaxWidth()
                .height(280.dp)
                .clip(RoundedCornerShape(16.dp))
                .testTag("interactive_reel_player")
        )
    } else {
        // Placeholder keeps feed card height stable while fullscreen dialog is open
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(280.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(DarkSurface)
                .testTag("interactive_reel_player"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = when (language) {
                    AppLanguage.HAUSA -> "Ana kallo a cikakken allo…"
                    AppLanguage.ARABIC -> "جاري العرض بملء الشاشة…"
                    AppLanguage.ENGLISH -> "Playing in fullscreen…"
                },
                color = GoldLight,
                style = MaterialTheme.typography.labelLarge
            )
        }

        FullscreenVideoDialog(
            uriString = uriString,
            title = title,
            isPlaying = isPlaying,
            effectiveAutoPlay = effectiveAutoPlay,
            autoScrollEnabled = autoScrollEnabled,
            isMuted = isMuted,
            isLocked = isLocked,
            speedIndex = speedIndex,
            aspectMode = aspectMode,
            initialSeekMs = resumePositionMs,
            onPositionSnapshot = { resumePositionMs = it },
            onToggleMute = { isMuted = !isMuted },
            onCycleSpeed = { speedIndex = (speedIndex + 1) % REEL_SPEED_OPTIONS.size },
            onToggleAspect = {
                aspectMode = if (aspectMode == VideoAspectMode.FIT) VideoAspectMode.FILL else VideoAspectMode.FIT
            },
            onToggleLock = { isLocked = !isLocked },
            onToggleAutoPlay = onToggleAutoPlay,
            onToggleAutoScroll = onToggleAutoScroll,
            onRequestPlayPause = onRequestPlayPause,
            onVideoCompleted = onVideoCompleted,
            onDismiss = { isFullscreen = false }
        )
    }
}

@Composable
private fun FullscreenVideoDialog(
    uriString: String,
    title: String,
    isPlaying: Boolean,
    effectiveAutoPlay: Boolean,
    autoScrollEnabled: Boolean,
    isMuted: Boolean,
    isLocked: Boolean,
    speedIndex: Int,
    aspectMode: VideoAspectMode,
    initialSeekMs: Int,
    onPositionSnapshot: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleAspect: () -> Unit,
    onToggleLock: () -> Unit,
    onToggleAutoPlay: (Boolean) -> Unit,
    onToggleAutoScroll: (Boolean) -> Unit,
    onRequestPlayPause: (Boolean) -> Unit,
    onVideoCompleted: () -> Unit,
    onDismiss: () -> Unit
) {
    // Null = follow sensor; LANDSCAPE = locked landscape; PORTRAIT = locked portrait
    var orientationLock by remember { mutableStateOf<Int?>(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE) }
    ScreenOrientationEffect(lockOrientation = orientationLock)
    ImmersiveFullscreenEffect(enabled = true, restoreOnDispose = true)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        ImmersiveFullscreenEffect(
            enabled = true,
            windowOverride = dialogWindow,
            restoreOnDispose = true
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkSurface)
                .testTag("reel_fullscreen_dialog")
        ) {
            VideoPlayerSurface(
                uriString = uriString,
                title = title,
                isPlaying = isPlaying,
                effectiveAutoPlay = effectiveAutoPlay,
                autoScrollEnabled = autoScrollEnabled,
                isMuted = isMuted,
                isLocked = isLocked,
                speedIndex = speedIndex,
                aspectMode = aspectMode,
                isFullscreen = true,
                initialSeekMs = initialSeekMs,
                onPositionSnapshot = onPositionSnapshot,
                onToggleMute = onToggleMute,
                onCycleSpeed = onCycleSpeed,
                onToggleAspect = onToggleAspect,
                onToggleLock = onToggleLock,
                onToggleAutoPlay = onToggleAutoPlay,
                onToggleAutoScroll = onToggleAutoScroll,
                onRequestPlayPause = onRequestPlayPause,
                onEnterOrExitFullscreen = onDismiss,
                orientationLock = orientationLock,
                onToggleOrientationLock = {
                    orientationLock = when (orientationLock) {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        else -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    }
                },
                onVideoCompleted = onVideoCompleted,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun VideoPlayerSurface(
    uriString: String,
    title: String,
    isPlaying: Boolean,
    effectiveAutoPlay: Boolean,
    autoScrollEnabled: Boolean,
    isMuted: Boolean,
    isLocked: Boolean,
    speedIndex: Int,
    aspectMode: VideoAspectMode,
    isFullscreen: Boolean,
    initialSeekMs: Int,
    onPositionSnapshot: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleAspect: () -> Unit,
    onToggleLock: () -> Unit,
    onToggleAutoPlay: (Boolean) -> Unit,
    onToggleAutoScroll: (Boolean) -> Unit,
    onRequestPlayPause: (Boolean) -> Unit,
    onEnterOrExitFullscreen: () -> Unit,
    orientationLock: Int?,
    onToggleOrientationLock: (() -> Unit)?,
    onVideoCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalAppLanguage.current
    val currentSpeed = REEL_SPEED_OPTIONS[speedIndex.coerceIn(0, REEL_SPEED_OPTIONS.lastIndex)]
    var showControls by remember { mutableStateOf(true) }
    var interactionNonce by remember { mutableIntStateOf(0) }
    var dragAccumulated by remember { mutableFloatStateOf(0f) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var positionMs by remember { mutableIntStateOf(initialSeekMs) }
    var durationMs by remember { mutableIntStateOf(0) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var videoNaturalWidth by remember { mutableIntStateOf(0) }
    var videoNaturalHeight by remember { mutableIntStateOf(0) }
    var pinchScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    // Reset zoom when toggling aspect mode or leaving fullscreen
    LaunchedEffect(aspectMode, isFullscreen) {
        pinchScale = 1f
        panOffset = Offset.Zero
    }

    // Apply mute + playback speed cleanly
    LaunchedEffect(isMuted, currentSpeed, mediaPlayerRef) {
        val mp = mediaPlayerRef ?: return@LaunchedEffect
        runCatching {
            val vol = if (isMuted) 0f else 1f
            mp.setVolume(vol, vol)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                mp.playbackParams = mp.playbackParams.setSpeed(currentSpeed)
            }
        }
    }

    // Sync play/pause state
    LaunchedEffect(isPlaying, effectiveAutoPlay, videoViewRef) {
        val view = videoViewRef ?: return@LaunchedEffect
        runCatching {
            if (isPlaying || effectiveAutoPlay) {
                if (!view.isPlaying) view.start()
            } else {
                if (view.isPlaying) view.pause()
            }
        }
    }

    // Track position/duration for seek bar while video is active
    LaunchedEffect(videoViewRef, isScrubbing) {
        while (true) {
            val view = videoViewRef
            if (view != null && !isScrubbing) {
                runCatching {
                    val dur = view.duration
                    val pos = view.currentPosition
                    if (dur > 0) durationMs = dur
                    if (pos >= 0) {
                        positionMs = pos
                        onPositionSnapshot(pos)
                    }
                }
            }
            delay(400L)
        }
    }

    // Auto-hide controls after 3.5s while playing
    LaunchedEffect(showControls, isPlaying, isScrubbing, interactionNonce) {
        if (showControls && isPlaying && !isScrubbing) {
            delay(3500L)
            showControls = false
        }
    }

    val seekRelative: (Int) -> Unit = { deltaMs ->
        val view = videoViewRef
        if (view != null) {
            runCatching {
                val target = (view.currentPosition + deltaMs).coerceIn(0, durationMs.coerceAtLeast(0))
                view.seekTo(target)
                positionMs = target
                onPositionSnapshot(target)
            }
        }
        interactionNonce++
    }

    val fillZoomMultiplier = remember(aspectMode, videoNaturalWidth, videoNaturalHeight) {
        if (aspectMode == VideoAspectMode.FILL) 1.38f else 1f
    }

    BoxWithConstraints(
        modifier = modifier
            .background(DarkSurface)
            .pointerInput(isLocked, isFullscreen) {
                detectTapGestures(
                    onTap = {
                        showControls = !showControls
                        interactionNonce++
                    },
                    onDoubleTap = {
                        if (!isLocked) {
                            onRequestPlayPause(!isPlaying)
                            showControls = true
                            interactionNonce++
                        }
                    },
                    onLongPress = {
                        showControls = true
                        interactionNonce++
                    }
                )
            }
            .pointerInput(isLocked) {
                detectVerticalDragGestures(
                    onDragStart = { dragAccumulated = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount > 0f) {
                            dragAccumulated += dragAmount
                            if (dragAccumulated > 120f) {
                                onToggleLock()
                                showControls = true
                                dragAccumulated = 0f
                            }
                        }
                    }
                )
            }
            .pointerInput(isFullscreen, isLocked) {
                if (isFullscreen && !isLocked) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val next = (pinchScale * zoom).coerceIn(1f, 3f)
                        pinchScale = next
                        panOffset = if (next > 1.02f) {
                            Offset(
                                x = (panOffset.x + pan.x).coerceIn(-360f, 360f),
                                y = (panOffset.y + pan.y).coerceIn(-240f, 240f)
                            )
                        } else {
                            Offset.Zero
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val scale = pinchScale * fillZoomMultiplier
                    scaleX = scale
                    scaleY = scale
                    translationX = panOffset.x
                    translationY = panOffset.y
                },
            factory = { ctx ->
                VideoView(ctx).apply {
                    videoViewRef = this
                    tag = uriString
                    setVideoURI(Uri.parse(uriString))
                    setOnPreparedListener { mp ->
                        mediaPlayerRef = mp
                        videoNaturalWidth = mp.videoWidth
                        videoNaturalHeight = mp.videoHeight
                        if (mp.duration > 0) durationMs = mp.duration
                        mp.isLooping = !autoScrollEnabled
                        val vol = if (isMuted) 0f else 1f
                        mp.setVolume(vol, vol)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            runCatching { mp.playbackParams = mp.playbackParams.setSpeed(currentSpeed) }
                        }
                        if (initialSeekMs > 0) {
                            runCatching { seekTo(initialSeekMs) }
                        }
                        if (isPlaying || effectiveAutoPlay) start()
                    }
                    setOnCompletionListener {
                        if (autoScrollEnabled) {
                            onVideoCompleted()
                        } else {
                            runCatching { seekTo(0); start() }
                        }
                    }
                }
            },
            update = { view ->
                videoViewRef = view
                val currentTag = view.tag as? String
                if (currentTag != uriString) {
                    view.tag = uriString
                    view.setVideoURI(Uri.parse(uriString))
                    if (isPlaying || effectiveAutoPlay) view.start()
                }
            }
        )

        // Top overlay bar (Title + Aspect + Orientation Lock + Fullscreen/Exit)
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(DarkSurface.copy(alpha = 0.88f), Color.Transparent)
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isFullscreen) {
                        IconButton(
                            onClick = onEnterOrExitFullscreen,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reel_fullscreen_exit")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloseFullscreen,
                                contentDescription = "Exit fullscreen",
                                tint = GoldLight
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EmeraldDeep.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, if (isLocked) GoldAccent else GoldLight.copy(alpha = 0.45f)),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.Speed,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = when {
                                    isLocked -> when (language) {
                                        AppLanguage.HAUSA -> "An Kulle"
                                        AppLanguage.ARABIC -> "مقفول"
                                        AppLanguage.ENGLISH -> "Locked"
                                    }
                                    title.isNotBlank() -> "${currentSpeed}x • $title"
                                    else -> "${currentSpeed}x"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (!isLocked) {
                        IconButton(
                            onClick = {
                                onToggleAspect()
                                interactionNonce++
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reel_fullscreen_aspect")
                        ) {
                            Icon(
                                imageVector = if (aspectMode == VideoAspectMode.FILL) {
                                    Icons.Default.FitScreen
                                } else {
                                    Icons.Default.AspectRatio
                                },
                                contentDescription = if (aspectMode == VideoAspectMode.FILL) "Fit video" else "Fill video",
                                tint = if (aspectMode == VideoAspectMode.FILL) GoldAccent else PureWhite
                            )
                        }
                        if (isFullscreen && onToggleOrientationLock != null) {
                            val isLandscape = orientationLock == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            IconButton(
                                onClick = {
                                    onToggleOrientationLock()
                                    interactionNonce++
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("reel_fullscreen_rotate")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ScreenRotation,
                                    contentDescription = if (isLandscape) "Switch to portrait" else "Switch to landscape",
                                    tint = GoldLight
                                )
                            }
                        }
                    }
                    if (!isFullscreen) {
                        IconButton(
                            onClick = onEnterOrExitFullscreen,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(EmeraldDeep.copy(alpha = 0.85f))
                                .testTag("reel_btn_fullscreen")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fullscreen,
                                contentDescription = "Fullscreen video",
                                tint = GoldAccent
                            )
                        }
                    }
                }
            }
        }

        // Center playback controls (-10s, Play/Pause, +10s)
        AnimatedVisibility(
            visible = showControls && !isLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isFullscreen) 26.dp else 16.dp)
            ) {
                IconButton(
                    onClick = { seekRelative(-10_000) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(DarkSurface.copy(alpha = 0.72f))
                        .testTag("reel_btn_rewind")
                ) {
                    Icon(
                        imageVector = Icons.Default.Replay10,
                        contentDescription = "Back 10 seconds",
                        tint = GoldLight
                    )
                }
                IconButton(
                    onClick = {
                        onRequestPlayPause(!isPlaying)
                        interactionNonce++
                    },
                    modifier = Modifier
                        .size(if (isFullscreen) 68.dp else 56.dp)
                        .clip(CircleShape)
                        .background(GoldAccent)
                        .testTag("reel_btn_playpause")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = EmeraldDeep,
                        modifier = Modifier.size(if (isFullscreen) 36.dp else 30.dp)
                    )
                }
                IconButton(
                    onClick = { seekRelative(10_000) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(DarkSurface.copy(alpha = 0.72f))
                        .testTag("reel_btn_forward")
                ) {
                    Icon(
                        imageVector = Icons.Default.Forward10,
                        contentDescription = "Forward 10 seconds",
                        tint = GoldLight
                    )
                }
            }
        }

        // Bottom overlay bar (Seek bar + elapsed/total + quick controls row)
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, DarkSurface.copy(alpha = 0.92f))
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (!isLocked) {
                    val safeDuration = durationMs.coerceAtLeast(1)
                    val sliderVal = if (isScrubbing) scrubFraction else (positionMs.toFloat() / safeDuration).coerceIn(0f, 1f)
                    Slider(
                        value = sliderVal,
                        onValueChange = { frac ->
                            isScrubbing = true
                            scrubFraction = frac
                            interactionNonce++
                        },
                        onValueChangeFinished = {
                            val targetMs = (scrubFraction * safeDuration).toInt()
                            runCatching { videoViewRef?.seekTo(targetMs) }
                            positionMs = targetMs
                            onPositionSnapshot(targetMs)
                            isScrubbing = false
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = GoldAccent,
                            activeTrackColor = GoldAccent,
                            inactiveTrackColor = PureWhite.copy(alpha = 0.30f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .testTag("reel_seek_slider")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${formatVideoTimeMs(positionMs)} / ${formatVideoTimeMs(durationMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (!isLocked) {
                            ReelMiniAction(
                                icon = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (isMuted) "Unmute" else "Mute",
                                active = !isMuted,
                                tag = "reel_btn_mute",
                                onClick = {
                                    onToggleMute()
                                    interactionNonce++
                                }
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (currentSpeed != 1.0f) GoldAccent else EmeraldDeep.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clickable {
                                        onCycleSpeed()
                                        interactionNonce++
                                    }
                                    .testTag("reel_btn_speed")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(
                                        text = "${currentSpeed}x",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (currentSpeed != 1.0f) EmeraldDeep else PureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (!isFullscreen) {
                                ReelMiniAction(
                                    icon = Icons.Default.PlayCircleOutline,
                                    contentDescription = "Auto-play",
                                    active = effectiveAutoPlay,
                                    tag = "reel_btn_autoplay",
                                    onClick = { onToggleAutoPlay(!effectiveAutoPlay) }
                                )
                                ReelMiniAction(
                                    icon = Icons.Default.SwapVert,
                                    contentDescription = "Auto-scroll",
                                    active = autoScrollEnabled,
                                    tag = "reel_btn_autoscroll",
                                    onClick = { onToggleAutoScroll(!autoScrollEnabled) }
                                )
                            }
                        }
                        ReelMiniAction(
                            icon = if (isLocked) Icons.Default.LockOpen else Icons.Default.Lock,
                            contentDescription = if (isLocked) "Unlock controls" else "Lock controls",
                            active = isLocked,
                            tag = "reel_btn_lock",
                            onClick = {
                                onToggleLock()
                                interactionNonce++
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReelMiniAction(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) GoldAccent else PureWhite,
            modifier = Modifier.size(20.dp)
        )
    }
}
