package com.example.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.GaRunnerApplication
import com.example.media.ResolvedExerciseVideo
import com.example.model.VisualPoseType
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberFlame
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CyberMint
import com.example.ui.theme.CyberMintContainer
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonVolt
import com.example.ui.theme.NeonVoltContainer
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnNeonDark
import com.example.ui.theme.SurfaceStroke
import kotlinx.coroutines.launch

/**
 * Real Human Exercise Demonstration Video Player powered by Jetpack Media3 ExoPlayer.
 * - Plays looping 720p H.264 CC0 real human workout demonstration clips.
 * - Supports Slow Motion (0.5x / 0.75x / 1.0x), Replay, Play/Pause, and 1-tap Offline Video Caching.
 * - Shows Gaurav Agnihotri's photo strictly as a small Personal Coach avatar badge in the corner
 *   (never as a fake exercise demonstration).
 */
@OptIn(UnstableApi::class)
@Composable
fun HumanExerciseVideoPlayer(
    poseType: VisualPoseType,
    exerciseTitle: String,
    coachAvatarPath: String,
    autoPlay: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val videoRepo = remember { (context.applicationContext as GaRunnerApplication).exerciseVideoRepository }
    val scope = rememberCoroutineScope()

    var resolvedVideo by remember(poseType) { mutableStateOf<ResolvedExerciseVideo?>(null) }
    var isBuffering by remember(poseType) { mutableStateOf(true) }
    var playbackError by remember(poseType) { mutableStateOf<String?>(null) }
    var isPlaying by remember(poseType) { mutableStateOf(autoPlay) }
    var playbackSpeed by remember(poseType) { mutableFloatStateOf(1.0f) }
    var isDownloadingCache by remember(poseType) { mutableStateOf(false) }
    var retryCounter by remember(poseType) { mutableStateOf(0) }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f // Keep video silent so Voice Coach TTS speaks clearly
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING || state == Player.STATE_IDLE
                if (state == Player.STATE_READY) {
                    playbackError = null
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playbackError = "Connect to internet once to stream & cache this HD human video."
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(poseType, retryCounter) {
        isBuffering = true
        playbackError = null
        val video = videoRepo.resolveVideo(poseType)
        resolvedVideo = video
        exoPlayer.setMediaItem(MediaItem.fromUri(video.playbackUri))
        exoPlayer.setPlaybackParameters(PlaybackParameters(playbackSpeed))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = autoPlay

        // Proactively cache clip in background while streaming so next session works 100% offline
        if (!video.isCachedOffline) {
            scope.launch {
                val cachedRes = videoRepo.cacheVideoForOffline(poseType)
                cachedRes.onSuccess { updated ->
                    resolvedVideo = updated
                }
            }
        }
    }

    LaunchedEffect(playbackSpeed) {
        exoPlayer.setPlaybackParameters(PlaybackParameters(playbackSpeed))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianVoid)
            .border(1.dp, SurfaceStroke, RoundedCornerShape(18.dp))
    ) {
        // 16:9 HD Human Demonstration Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(206.dp)
                .background(ObsidianVoid)
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        player = exoPlayer
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Top Scrim for Readable Coach & Offline Badges
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(ObsidianVoid.copy(alpha = 0.82f), Color.Transparent)
                        )
                    )
            )

            // Top-Left: Small Official Gaurav Agnihotri Personal Coach Avatar Pill
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                shape = RoundedCornerShape(50),
                color = ObsidianVoid.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, NeonVolt.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(start = 4.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CoachAvatarBadge(
                        avatarPath = coachAvatarPath,
                        size = 28.dp
                    )
                    Column {
                        Text(
                            text = "COACH GAURAV",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = NeonVolt
                        )
                        Text(
                            text = "HD Human Demo",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = InkWhite
                        )
                    }
                }
            }

            // Top-Right: Offline Cache Status / Save Offline Action
            val isCached = resolvedVideo?.isCachedOffline == true
            Surface(
                onClick = {
                    if (!isCached && !isDownloadingCache) {
                        isDownloadingCache = true
                        scope.launch {
                            val res = videoRepo.cacheVideoForOffline(poseType)
                            res.onSuccess { updated ->
                                resolvedVideo = updated
                                if (playbackError != null) {
                                    retryCounter += 1
                                }
                            }
                            isDownloadingCache = false
                        }
                    }
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .testTag("video_offline_cache_badge"),
                shape = RoundedCornerShape(50),
                color = if (isCached) NeonVoltContainer.copy(alpha = 0.92f) else ObsidianVoid.copy(alpha = 0.80f),
                border = BorderStroke(1.dp, if (isCached) NeonVolt else CyberMint.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isDownloadingCache) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            color = CyberMint,
                            strokeWidth = 2.dp
                        )
                        Text("Caching...", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = CyberMint)
                    } else if (isCached) {
                        Icon(Icons.Rounded.CloudDone, contentDescription = "Cached offline", tint = NeonVolt, modifier = Modifier.size(14.dp))
                        Text("OFFLINE READY", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = NeonVolt)
                    } else {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = "Cache video offline", tint = CyberMint, modifier = Modifier.size(14.dp))
                        Text("Cache Offline", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = CyberMint)
                    }
                }
            }

            // Buffering Indicator
            if (isBuffering && playbackError == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianVoid.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = NeonVolt,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Loading HD demonstration...",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary
                        )
                    }
                }
            }

            // Graceful Offline / Retry Overlay (never crashes or shows blank player)
            if (playbackError != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianVoid.copy(alpha = 0.92f))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = AmberFlame,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = exerciseTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = InkWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = playbackError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                        OutlinedButton(
                            onClick = { retryCounter += 1 },
                            border = BorderStroke(1.dp, NeonVolt),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = NeonVolt, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry Video", color = NeonVolt, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Bottom Speed Badge Indicator
            if (playbackSpeed < 0.99f && playbackError == null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = AmberContainer.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, AmberFlame)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.SlowMotionVideo, contentDescription = null, tint = AmberFlame, modifier = Modifier.size(14.dp))
                        Text(
                            text = "SLOW-MO ${playbackSpeed}x",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = AmberFlame
                        )
                    }
                }
            }
        }

        // Video Playback Control Bar: Play/Pause, Replay, Slow-Motion (0.5x / 0.75x / 1.0x)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ElevatedCard)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = {
                        if (exoPlayer.isPlaying) {
                            exoPlayer.pause()
                        } else {
                            exoPlayer.play()
                        }
                    },
                    shape = CircleShape,
                    color = NeonVoltContainer,
                    border = BorderStroke(1.dp, NeonVolt),
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("video_play_pause_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause demonstration" else "Play demonstration",
                            tint = NeonVolt,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        exoPlayer.seekTo(0L)
                        exoPlayer.play()
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("video_replay_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = "Replay exercise video",
                        tint = CyberMint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Slow-Motion Speed Controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SlowMotionVideo,
                    contentDescription = "Playback speed",
                    tint = InkMuted,
                    modifier = Modifier.size(16.dp)
                )
                listOf(0.5f to "0.5x", 0.75f to "0.75x", 1.0f to "1x").forEach { (speed, label) ->
                    val selected = kotlin.math.abs(playbackSpeed - speed) < 0.05f
                    Surface(
                        onClick = { playbackSpeed = speed },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) NeonVolt else ObsidianVoid,
                        border = BorderStroke(1.dp, if (selected) NeonVolt else SurfaceStroke),
                        modifier = Modifier.testTag("video_speed_$label")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = if (selected) OnNeonDark else InkSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}
