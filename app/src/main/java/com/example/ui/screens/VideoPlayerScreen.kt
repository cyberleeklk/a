package com.example.ui.screens

import android.app.PictureInPictureParams
import android.content.pm.ActivityInfo
import android.os.Build
import android.util.Rational
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.example.auth.findActivity
import com.example.ui.PlayerTarget
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassMenu
import com.example.ui.components.GlassPlayerControls
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTone
import com.example.ui.liquid.LiquidIconButton
import com.example.ui.liquid.LiquidMotionTokens
import com.example.ui.liquid.LiquidPlayPauseIcon
import com.example.ui.liquid.LiquidSurface
import com.example.ui.liquid.liquidTouchTracker
import com.example.ui.liquid.rememberLiquidInteractionState
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    target: PlayerTarget,
    onSaveProgress: (positionMs: Long, durationMs: Long) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    val exoPlayer = remember(target.streamUrl) {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("DeathAnime/1.0")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(context).setDataSourceFactory(httpFactory))
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(target.streamUrl))
                if (target.startPositionMs > 0L) {
                    seekTo(target.startPositionMs)
                }
                prepare()
                playWhenReady = true
            }
    }

    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var controlsVisible by remember { mutableStateOf(true) }
    var controlsLocked by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }
    var currentPosMs by remember { mutableLongStateOf(target.startPositionMs) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var speedMenuOpen by remember { mutableStateOf(false) }
    var qualityMenuOpen by remember { mutableStateOf(false) }
    var selectedSpeed by remember { mutableFloatStateOf(1.0f) }
    var selectedQualityLabel by remember { mutableStateOf("Auto") }

    BackHandler {
        onSaveProgress(exoPlayer.currentPosition.coerceAtLeast(0L), exoPlayer.duration.coerceAtLeast(0L))
        if (isLandscape) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onClose()
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    playbackError = null
                    durationMs = exoPlayer.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playbackError = error.localizedMessage ?: "Stream playback interrupted. Check network connection."
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            onSaveProgress(exoPlayer.currentPosition.coerceAtLeast(0L), exoPlayer.duration.coerceAtLeast(0L))
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Periodic UI timer & cloud watch progress sync
    LaunchedEffect(exoPlayer) {
        var tick = 0
        while (true) {
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: durationMs
            tick++
            if (tick % 12 == 0 && currentPosMs > 2000L && durationMs > 0L) {
                onSaveProgress(currentPosMs, durationMs)
            }
            delay(500L)
        }
    }

    // Auto-hide glass controls after 4 seconds of active playback
    LaunchedEffect(controlsVisible, isPlaying, speedMenuOpen, qualityMenuOpen) {
        if (controlsVisible && isPlaying && !speedMenuOpen && !qualityMenuOpen) {
            delay(4000L)
            controlsVisible = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { controlsVisible = !controlsVisible }
            .testTag("media3_player_screen"),
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = exoPlayer
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
            },
            update = { it.player = exoPlayer },
            modifier = Modifier.fillMaxSize(),
        )

        if (isBuffering && playbackError == null) {
            CircularProgressIndicator(
                color = EmberOrange,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .size(44.dp)
                    .align(Alignment.Center),
            )
        }

        if (playbackError != null) {
            GlassSurface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                shape = RoundedCornerShape(24.dp),
                tone = GlassTone.DARK,
                borderColor = StatusError.copy(alpha = 0.55f),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Playback Error", style = MaterialTheme.typography.titleLarge, color = StatusError)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(playbackError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(14.dp))
                    GlassButton(
                        text = "Retry Stream",
                        leadingIcon = Icons.Rounded.Refresh,
                        onClick = {
                            playbackError = null
                            exoPlayer.prepare()
                            exoPlayer.playWhenReady = true
                        },
                    )
                }
            }
        }

        // Liquid Glass Player Controls Overlay
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xAA000000), Color.Transparent, Color(0xBB000000)),
                        ),
                    ),
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        com.example.ui.liquid.LiquidIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Close player",
                            onClick = {
                                onSaveProgress(currentPosMs, durationMs)
                                onClose()
                            },
                            testTag = "player_close_button",
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = target.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = target.licenseLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusSuccess,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    com.example.ui.liquid.LiquidIconButton(
                        icon = if (controlsLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = if (controlsLocked) "Unlock controls" else "Lock controls",
                        onClick = { controlsLocked = !controlsLocked },
                        tint = if (controlsLocked) EmberOrange else TextPrimary,
                        borderColor = if (controlsLocked) EmberOrange.copy(alpha = 0.7f) else com.example.ui.theme.GlassBorderLight,
                        testTag = "player_lock_button",
                    )
                }

                // Center Play / Pause / Seek Cluster
                if (!controlsLocked) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        LiquidIconButton(
                            icon = Icons.Rounded.Replay10,
                            contentDescription = "Rewind 10 seconds",
                            onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)) },
                            iconSize = 26.dp,
                        )

                        val playPauseLiquidState = rememberLiquidInteractionState(LocalReducedMotion.current)
                        LiquidSurface(
                            shape = CircleShape,
                            fillColors = listOf(EmberOrange.copy(alpha = 0.92f), EmberOrange.copy(alpha = 0.72f)),
                            borderBaseColor = Color.White.copy(alpha = 0.55f),
                            interactionState = playPauseLiquidState,
                            elevation = 16.dp,
                            pressedScale = LiquidMotionTokens.PRESS_SCALE_ICON,
                            accentGlowColor = Color(0xFFFFD8B5),
                            modifier = Modifier
                                .size(68.dp)
                                .liquidTouchTracker(playPauseLiquidState, enabled = true)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                }
                                .testTag("player_play_pause_button"),
                        ) {
                            Box(modifier = Modifier.align(Alignment.Center)) {
                                LiquidPlayPauseIcon(
                                    isPlaying = isPlaying,
                                    tint = TextPrimary,
                                    size = 34.dp,
                                )
                            }
                        }

                        LiquidIconButton(
                            icon = Icons.Rounded.Forward10,
                            contentDescription = "Forward 10 seconds",
                            onClick = {
                                val max = durationMs.takeIf { it > 0 } ?: Long.MAX_VALUE
                                exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(max))
                            },
                            iconSize = 26.dp,
                        )
                    }
                }

                // Bottom Glass Timeline & Control Dock
                if (!controlsLocked) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(formatDurationMs(currentPosMs), style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            Text(formatDurationMs(durationMs), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Slider(
                            value = if (durationMs > 0L) (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                            onValueChange = { frac ->
                                if (durationMs > 0L) {
                                    val seekTo = (frac * durationMs).toLong()
                                    currentPosMs = seekTo
                                    exoPlayer.seekTo(seekTo)
                                }
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = EmberOrange,
                                activeTrackColor = EmberOrange,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GlassPlayerControls {
                                // Speed Selector
                                Box {
                                    IconButton(onClick = { speedMenuOpen = true }) {
                                        Icon(Icons.Rounded.Speed, "Playback speed", tint = TextPrimary, modifier = Modifier.size(20.dp))
                                    }
                                    GlassMenu(
                                        expanded = speedMenuOpen,
                                        onDismiss = { speedMenuOpen = false },
                                        selectedLabel = "${selectedSpeed}x",
                                        items = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).map { spd ->
                                            "${spd}x" to {
                                                selectedSpeed = spd
                                                exoPlayer.playbackParameters = PlaybackParameters(spd)
                                            }
                                        },
                                    )
                                }
                                Text("${selectedSpeed}x", style = MaterialTheme.typography.labelSmall, color = TextSecondary)

                                // Resolution / Track Cap
                                Box {
                                    IconButton(onClick = { qualityMenuOpen = true }) {
                                        Icon(Icons.Rounded.Settings, "Video quality", tint = TextPrimary, modifier = Modifier.size(20.dp))
                                    }
                                    GlassMenu(
                                        expanded = qualityMenuOpen,
                                        onDismiss = { qualityMenuOpen = false },
                                        selectedLabel = selectedQualityLabel,
                                        items = listOf(
                                            "Auto" to {
                                                selectedQualityLabel = "Auto"
                                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                                                    .clearVideoSizeConstraints().build()
                                            },
                                            "1080p Max" to {
                                                selectedQualityLabel = "1080p Max"
                                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                                                    .setMaxVideoSize(1920, 1080).build()
                                            },
                                            "720p Max" to {
                                                selectedQualityLabel = "720p Max"
                                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                                                    .setMaxVideoSize(1280, 720).build()
                                            },
                                            "480p Saver" to {
                                                selectedQualityLabel = "480p Saver"
                                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                                                    .setMaxVideoSize(854, 480).build()
                                            },
                                        ),
                                    )
                                }
                                Text(selectedQualityLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }

                            GlassPlayerControls {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    IconButton(
                                        onClick = {
                                            activity?.enterPictureInPictureMode(
                                                PictureInPictureParams.Builder()
                                                    .setAspectRatio(Rational(16, 9))
                                                    .build(),
                                            )
                                        },
                                    ) {
                                        Icon(Icons.Rounded.PictureInPictureAlt, "Picture in Picture", tint = TextPrimary, modifier = Modifier.size(20.dp))
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        isLandscape = !isLandscape
                                        activity?.requestedOrientation = if (isLandscape) {
                                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                        } else {
                                            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = if (isLandscape) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                        contentDescription = "Toggle fullscreen",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatDurationMs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    return "%02d:%02d".format(mins, secs)
}
