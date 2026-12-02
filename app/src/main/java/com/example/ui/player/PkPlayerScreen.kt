package com.example.ui.player

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.media.DownloadEngine
import com.example.model.VideoQuality
import com.example.ui.components.TvCastBottomSheet
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

enum class PlayerAspectMode(val label: String, val resizeMode: Int) {
    FIT("Fit", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    FILL("Fill", AspectRatioFrameLayout.RESIZE_MODE_FILL),
    ZOOM("Zoom", AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
    FIXED_WIDTH("16:9", AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH),
}

private enum class PlayerSheetType {
    NONE,
    QUALITY,
    SPEED,
    AUDIO_SUBTITLES,
}

data class TrackOption(
    val label: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val selected: Boolean,
)

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@OptIn(UnstableApi::class)
@Composable
fun PkPlayerScreen(
    mediaId: String,
    title: String,
    streamUrl: String,
    isLive: Boolean,
    initialPositionMs: Long,
    initialQuality: VideoQuality,
    initialSpeed: Float,
    onQualitySelected: (VideoQuality) -> Unit,
    onSpeedSelected: (Float) -> Unit,
    onSaveProgress: (positionMs: Long, durationMs: Long) -> Unit,
    onStatusMessage: (String) -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = context as? Activity

    val audioManager = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    var controlsVisible by remember { mutableStateOf(true) }
    var locked by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }
    var aspectMode by remember { mutableStateOf(PlayerAspectMode.FIT) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var selectedQuality by remember { mutableStateOf(initialQuality) }
    var playbackSpeed by remember { mutableFloatStateOf(initialSpeed) }
    var activeSheet by remember { mutableStateOf(PlayerSheetType.NONE) }
    var showCastSheet by remember { mutableStateOf(false) }

    var isBuffering by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var currentPosMs by remember { mutableLongStateOf(initialPositionMs.coerceAtLeast(0L)) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var bufferedPct by remember { mutableIntStateOf(0) }
    var playerError by remember { mutableStateOf<String?>(null) }

    var activeVideoHeight by remember { mutableIntStateOf(0) }
    var availableHeights by remember { mutableStateOf<List<Int>>(emptyList()) }
    var audioTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var subtitleTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var subtitlesDisabled by remember { mutableStateOf(false) }

    // Gesture HUD states
    var hudLabel by remember { mutableStateOf<String?>(null) }
    var brightnessLevel by remember {
        mutableFloatStateOf(
            activity?.window?.attributes?.screenBrightness?.takeIf { it > 0f } ?: 0.65f
        )
    }
    var volumeLevel by remember {
        mutableFloatStateOf(
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume.toFloat()
        )
    }

    val trackSelector = remember {
        DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setMaxVideoSize(Int.MAX_VALUE, initialQuality.maxHeight)
                    .setAllowVideoMixedMimeTypeAdaptiveness(true)
            )
        }
    }

    val exoPlayer = remember(streamUrl) {
        val offlineMatch = DownloadEngine.downloads.value.firstOrNull { it.mediaId == mediaId }
        val mediaItem = offlineMatch?.mediaItem ?: MediaItem.fromUri(streamUrl)
        val cacheFactory = DownloadEngine.buildCacheDataSourceFactory(context)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 50_000, 1_500, 3_000)
            .build()

        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(context).setDataSourceFactory(cacheFactory)
            )
            .build()
            .apply {
                setMediaItem(mediaItem)
                if (!isLive && initialPositionMs > 2000L) {
                    seekTo(initialPositionMs)
                }
                setPlaybackSpeed(initialSpeed)
                playWhenReady = true
                prepare()
            }
    }

    fun restoreWindowAndExit() {
        activity?.let { act ->
            act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            WindowCompat.getInsetsController(act.window, view).show(WindowInsetsCompat.Type.systemBars())
        }
        if (!isLive) {
            onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
        }
        onBack()
    }

    BackHandler { restoreWindowAndExit() }

    LaunchedEffect(isLandscape) {
        activity?.let { act ->
            val controller = WindowCompat.getInsetsController(act.window, view)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isLandscape) {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    playerError = null
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                playerError = error.localizedMessage ?: "Playback interrupted"
                isBuffering = false
            }

            override fun onTracksChanged(tracks: Tracks) {
                val heights = mutableSetOf<Int>()
                var currentH = 0
                val audios = mutableListOf<TrackOption>()
                val subs = mutableListOf<TrackOption>()

                tracks.groups.forEachIndexed { gIdx, group ->
                    when (group.type) {
                        C.TRACK_TYPE_VIDEO -> {
                            for (i in 0 until group.length) {
                                val fmt = group.getTrackFormat(i)
                                if (fmt.height > 0) heights.add(fmt.height)
                                if (group.isTrackSelected(i) && fmt.height > 0) {
                                    currentH = fmt.height
                                }
                            }
                        }
                        C.TRACK_TYPE_AUDIO -> {
                            for (i in 0 until group.length) {
                                val fmt = group.getTrackFormat(i)
                                val label = buildString {
                                    append(fmt.label ?: fmt.language?.uppercase() ?: "Audio ${audios.size + 1}")
                                    if (fmt.channelCount > 0) append(" (${fmt.channelCount}ch)")
                                }
                                audios.add(
                                    TrackOption(
                                        label = label,
                                        groupIndex = gIdx,
                                        trackIndex = i,
                                        selected = group.isTrackSelected(i),
                                    )
                                )
                            }
                        }
                        C.TRACK_TYPE_TEXT -> {
                            for (i in 0 until group.length) {
                                val fmt = group.getTrackFormat(i)
                                val label = fmt.label ?: fmt.language?.uppercase() ?: "Subtitle ${subs.size + 1}"
                                subs.add(
                                    TrackOption(
                                        label = label,
                                        groupIndex = gIdx,
                                        trackIndex = i,
                                        selected = group.isTrackSelected(i),
                                    )
                                )
                            }
                        }
                    }
                }
                availableHeights = heights.sortedDescending()
                activeVideoHeight = currentH
                audioTracks = audios
                subtitleTracks = subs
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            if (!isLive) {
                onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            }
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            activity?.let { act ->
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                WindowCompat.getInsetsController(act.window, view).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    LaunchedEffect(exoPlayer) {
        var tick = 0
        while (true) {
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            bufferedPct = exoPlayer.bufferedPercentage
            tick++
            if (!isLive && tick % 30 == 0 && currentPosMs > 2000L) {
                onSaveProgress(currentPosMs, durationMs)
            }
            delay(500L)
        }
    }

    LaunchedEffect(controlsVisible, isPlaying, locked) {
        if (controlsVisible && isPlaying && !locked) {
            delay(4000L)
            controlsVisible = false
        }
    }

    LaunchedEffect(hudLabel) {
        if (hudLabel != null) {
            delay(1200L)
            hudLabel = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        // Video Surface with Pinch-to-Zoom
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = aspectMode.resizeMode
                }
            },
            update = { pv ->
                pv.resizeMode = aspectMode.resizeMode
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = zoomScale,
                    scaleY = zoomScale,
                ),
        )

        // MX Player Gesture Layer: Tap, Double-Tap Seek, Pinch Zoom, Left Brightness, Right Volume, Horizontal Scrub
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(locked) {
                    if (!locked) {
                        detectTransformGestures { _, _, zoom, _ ->
                            if (zoom != 1f) {
                                zoomScale = (zoomScale * zoom).coerceIn(1f, 2.5f)
                                hudLabel = "Zoom ${(zoomScale * 100).roundToInt()}%"
                            }
                        }
                    }
                }
                .pointerInput(locked) {
                    detectTapGestures(
                        onTap = { controlsVisible = !controlsVisible },
                        onDoubleTap = { offset ->
                            if (locked) return@detectTapGestures
                            val isLeft = offset.x < size.width / 2f
                            if (!isLive) {
                                val delta = if (isLeft) -10_000L else 10_000L
                                val target = (exoPlayer.currentPosition + delta).coerceIn(0L, durationMs.coerceAtLeast(0L))
                                exoPlayer.seekTo(target)
                                hudLabel = if (isLeft) "« 10s" else "10s »"
                            } else {
                                if (isPlaying) exoPlayer.pause() else exoPlayer.play()
                            }
                        },
                    )
                }
                .pointerInput(locked) {
                    if (!locked) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val absX = kotlin.math.abs(dragAmount.x)
                            val absY = kotlin.math.abs(dragAmount.y)
                            if (absX > absY && !isLive && durationMs > 0L) {
                                val seekDelta = (dragAmount.x / size.width.coerceAtLeast(1)) * 90_000f
                                val nextPos = (exoPlayer.currentPosition + seekDelta.toLong()).coerceIn(0L, durationMs)
                                exoPlayer.seekTo(nextPos)
                                hudLabel = formatDurationMs(nextPos)
                            } else if (absY > absX) {
                                val deltaPct = -dragAmount.y / size.height.coerceAtLeast(1)
                                if (change.position.x < size.width / 2f) {
                                    brightnessLevel = (brightnessLevel + deltaPct).coerceIn(0.05f, 1.0f)
                                    activity?.window?.let { win ->
                                        val lp = win.attributes
                                        lp.screenBrightness = brightnessLevel
                                        win.attributes = lp
                                    }
                                    hudLabel = "Brightness ${(brightnessLevel * 100).roundToInt()}%"
                                } else {
                                    volumeLevel = (volumeLevel + deltaPct).coerceIn(0f, 1f)
                                    val volIndex = (volumeLevel * maxVolume).roundToInt()
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, volIndex, 0)
                                    hudLabel = "Volume ${(volumeLevel * 100).roundToInt()}%"
                                }
                            }
                        }
                    }
                }
        )

        // Buffering Spinner
        if (isBuffering) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(color = CrimsonPrimary, strokeWidth = 3.dp)
                Text(
                    text = "Buffering stream...",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                )
            }
        }

        // Error Banner
        if (playerError != null) {
            Surface(
                color = ObsidianGlass,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Stream Unavailable", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(playerError ?: "", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Surface(
                        color = CrimsonPrimary,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.clickable {
                            playerError = null
                            exoPlayer.prepare()
                            exoPlayer.play()
                        },
                    ) {
                        Text(
                            text = "Retry Stream",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        // Gesture Feedback Pill
        AnimatedVisibility(
            visible = hudLabel != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp),
        ) {
            Surface(
                color = ObsidianGlass,
                shape = RoundedCornerShape(24.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val label = hudLabel.orEmpty()
                    if (label.startsWith("Brightness")) {
                        Icon(Icons.Filled.BrightnessHigh, null, tint = AmberGold, modifier = Modifier.size(18.dp))
                    } else if (label.startsWith("Volume")) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    }
                    Text(label, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                }
            }
        }

        // Locked Mode Floating Unlock Chip
        if (locked && controlsVisible) {
            IconButton(
                onClick = { locked = false },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .systemBarsPadding()
                    .padding(16.dp)
                    .clip(CircleShape)
                    .background(ObsidianGlass)
                    .testTag("unlock_player_button"),
            ) {
                Icon(Icons.Filled.Lock, contentDescription = "Unlock player controls", tint = AmberGold)
            }
        }

        // Full Player HUD Controls
        AnimatedVisibility(
            visible = controlsVisible && !locked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xB8080A10),
                                Color.Transparent,
                                Color(0xCC080A10),
                            )
                        )
                    )
                    .systemBarsPadding()
                    .padding(16.dp),
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        IconButton(
                            onClick = { restoreWindowAndExit() },
                            modifier = Modifier.testTag("player_back_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                        }
                        Spacer(Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (isLive) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(CrimsonPrimary)
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Box(
                                            Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                        )
                                        Text("LIVE", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                    }
                                }
                                val resTag = if (activeVideoHeight > 0) {
                                    "${selectedQuality.label} (${activeVideoHeight}p)"
                                } else {
                                    selectedQuality.label
                                }
                                Text(
                                    text = "$resTag • ${playbackSpeed}x • ${aspectMode.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricCyan,
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = { showCastSheet = true },
                            modifier = Modifier.testTag("player_cast_button"),
                        ) {
                            Icon(Icons.Filled.Cast, contentDescription = "Cast to TV", tint = ElectricCyan)
                        }
                        IconButton(
                            onClick = { locked = true },
                            modifier = Modifier.testTag("lock_player_button"),
                        ) {
                            Icon(Icons.Filled.LockOpen, contentDescription = "Lock controls", tint = TextPrimary)
                        }
                        IconButton(
                            onClick = { isLandscape = !isLandscape },
                            modifier = Modifier.testTag("rotate_player_button"),
                        ) {
                            Icon(Icons.Filled.ScreenRotation, contentDescription = "Rotate screen", tint = TextPrimary)
                        }
                    }
                }

                // Center Transport Controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                ) {
                    if (!isLive) {
                        IconButton(
                            onClick = {
                                val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                exoPlayer.seekTo(target)
                            },
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(ObsidianGlass),
                        ) {
                            Icon(Icons.Filled.Replay10, contentDescription = "Rewind 10 seconds", tint = TextPrimary, modifier = Modifier.size(30.dp))
                        }
                    }

                    IconButton(
                        onClick = {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        },
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(CrimsonPrimary)
                            .testTag("player_play_pause_button"),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp),
                        )
                    }

                    if (!isLive) {
                        IconButton(
                            onClick = {
                                val target = (exoPlayer.currentPosition + 10_000L).coerceAtMost(durationMs.coerceAtLeast(0L))
                                exoPlayer.seekTo(target)
                            },
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(ObsidianGlass),
                        ) {
                            Icon(Icons.Filled.Forward10, contentDescription = "Forward 10 seconds", tint = TextPrimary, modifier = Modifier.size(30.dp))
                        }
                    }
                }

                // Bottom Timeline & MX Player Utility Strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!isLive && durationMs > 0L) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = formatDurationMs(currentPosMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                            )
                            Slider(
                                value = (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f),
                                onValueChange = { frac ->
                                    exoPlayer.seekTo((frac * durationMs).toLong())
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = CrimsonPrimary,
                                    activeTrackColor = CrimsonPrimary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp),
                            )
                            Text(
                                text = formatDurationMs(durationMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                            )
                        }
                    }

                    // Bottom MX-Style Quick Controls Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianGlass)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlayerActionPill(
                            icon = Icons.Filled.HighQuality,
                            label = selectedQuality.label,
                            accent = ElectricCyan,
                            testTag = "player_quality_button",
                        ) { activeSheet = PlayerSheetType.QUALITY }

                        PlayerActionPill(
                            icon = Icons.Filled.Speed,
                            label = "${playbackSpeed}x",
                            accent = AmberGold,
                            testTag = "player_speed_button",
                        ) { activeSheet = PlayerSheetType.SPEED }

                        PlayerActionPill(
                            icon = Icons.Filled.AspectRatio,
                            label = aspectMode.label,
                            accent = TextPrimary,
                            testTag = "player_aspect_button",
                        ) {
                            val modes = PlayerAspectMode.entries
                            aspectMode = modes[(modes.indexOf(aspectMode) + 1) % modes.size]
                            zoomScale = 1f
                        }

                        PlayerActionPill(
                            icon = Icons.Filled.ClosedCaption,
                            label = "Tracks",
                            accent = EmeraldLive,
                            testTag = "player_tracks_button",
                        ) { activeSheet = PlayerSheetType.AUDIO_SUBTITLES }
                    }
                }
            }
        }

        // Settings Bottom Sheets
        if (activeSheet != PlayerSheetType.NONE) {
            ModalBottomSheet(
                onDismissRequest = { activeSheet = PlayerSheetType.NONE },
                containerColor = ObsidianElevated,
                contentColor = TextPrimary,
            ) {
                when (activeSheet) {
                    PlayerSheetType.QUALITY -> {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Streaming Quality", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = if (availableHeights.isNotEmpty()) {
                                    "Detected source renditions: ${availableHeights.joinToString { "${it}p" }}"
                                } else {
                                    "Select maximum resolution cap (adaptive ABR enabled)"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                            LazyColumn(modifier = Modifier.height(280.dp)) {
                                items(VideoQuality.selectableResolutions) { quality ->
                                    val isChosen = selectedQuality == quality
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                selectedQuality = quality
                                                trackSelector.setParameters(
                                                    trackSelector.buildUponParameters()
                                                        .setMaxVideoSize(Int.MAX_VALUE, quality.maxHeight)
                                                )
                                                onQualitySelected(quality)
                                                activeSheet = PlayerSheetType.NONE
                                            }
                                            .padding(horizontal = 12.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = when (quality) {
                                                VideoQuality.AUTO -> "Auto (Adaptive ABR)"
                                                VideoQuality.Q_2160P -> "4K UHD (2160p)"
                                                VideoQuality.Q_1080P -> "Full HD (1080p)"
                                                VideoQuality.Q_720P -> "HD (720p)"
                                                else -> quality.label
                                            },
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = if (isChosen) ElectricCyan else TextPrimary,
                                        )
                                        if (isChosen) {
                                            Icon(Icons.Filled.Check, contentDescription = "Selected", tint = ElectricCyan)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                        }
                    }

                    PlayerSheetType.SPEED -> {
                        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Playback Speed", style = MaterialTheme.typography.titleLarge)
                            speeds.forEach { spd ->
                                val isChosen = playbackSpeed == spd
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            playbackSpeed = spd
                                            exoPlayer.setPlaybackSpeed(spd)
                                            onSpeedSelected(spd)
                                            activeSheet = PlayerSheetType.NONE
                                        }
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (spd == 1.0f) "1.0x (Normal)" else "${spd}x",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (isChosen) AmberGold else TextPrimary,
                                    )
                                    if (isChosen) {
                                        Icon(Icons.Filled.Check, contentDescription = "Selected", tint = AmberGold)
                                    }
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                        }
                    }

                    PlayerSheetType.AUDIO_SUBTITLES -> {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("Audio & Subtitles", style = MaterialTheme.typography.titleLarge)
                            Text("Audio Tracks", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                            if (audioTracks.isEmpty()) {
                                Text("Default Stereo Audio", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            } else {
                                audioTracks.forEach { option ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val group = exoPlayer.currentTracks.groups.getOrNull(option.groupIndex)
                                                if (group != null) {
                                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                        .buildUpon()
                                                        .setOverrideForType(
                                                            TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex)
                                                        )
                                                        .build()
                                                }
                                                activeSheet = PlayerSheetType.NONE
                                            }
                                            .padding(vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(option.label, style = MaterialTheme.typography.bodyLarge)
                                        if (option.selected) Icon(Icons.Filled.Check, null, tint = ElectricCyan)
                                    }
                                }
                            }

                            Spacer(Modifier.height(6.dp))
                            Text("Subtitles / CC", style = MaterialTheme.typography.titleMedium, color = AmberGold)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        subtitlesDisabled = true
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                            .build()
                                        activeSheet = PlayerSheetType.NONE
                                    }
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Off", style = MaterialTheme.typography.bodyLarge)
                                if (subtitlesDisabled || subtitleTracks.none { it.selected }) {
                                    Icon(Icons.Filled.Check, null, tint = AmberGold)
                                }
                            }
                            subtitleTracks.forEach { sub ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            subtitlesDisabled = false
                                            val group = exoPlayer.currentTracks.groups.getOrNull(sub.groupIndex)
                                            if (group != null) {
                                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                    .buildUpon()
                                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                                    .setOverrideForType(
                                                        TrackSelectionOverride(group.mediaTrackGroup, sub.trackIndex)
                                                    )
                                                    .build()
                                            }
                                            activeSheet = PlayerSheetType.NONE
                                        }
                                        .padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(sub.label, style = MaterialTheme.typography.bodyLarge)
                                    if (!subtitlesDisabled && sub.selected) {
                                        Icon(Icons.Filled.Check, null, tint = AmberGold)
                                    }
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                        }
                    }

                    PlayerSheetType.NONE -> Unit
                }
            }
        }

        if (showCastSheet) {
            TvCastBottomSheet(
                title = title,
                streamUrl = streamUrl,
                onDismiss = { showCastSheet = false },
                onStatusMessage = onStatusMessage,
            )
        }
    }
}

@Composable
private fun PlayerActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
    }
}

private fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0L) "%d:%02d:%02d".format(hrs, mins, secs) else "%02d:%02d".format(mins, secs)
}
