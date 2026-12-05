package com.rspmusic.app

import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
fun loadStreamIntoPlayer(exoPlayer: ExoPlayer, stream: StreamResult, audioOnly: Boolean, seekPos: Long = 0L) {
    val factory = DefaultHttpDataSource.Factory()
        .setUserAgent("com.google.android.youtube/19.09.37 (Linux; U; Android 14) gzip")
        .setAllowCrossProtocolRedirects(true)

    if (audioOnly) {
        val url = stream.audioUrl ?: stream.fallbackMuxedUrl ?: return
        exoPlayer.setMediaSource(ProgressiveMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri(url)))
    } else if (stream.videoOnlyUrl != null && stream.audioUrl != null) {
        val v = ProgressiveMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri(stream.videoOnlyUrl))
        val a = ProgressiveMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri(stream.audioUrl))
        exoPlayer.setMediaSource(MergingMediaSource(v, a))
    } else {
        val url = stream.fallbackMuxedUrl ?: stream.audioUrl ?: return
        exoPlayer.setMediaSource(ProgressiveMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri(url)))
    }
    if (seekPos > 0L) exoPlayer.seekTo(seekPos)
    exoPlayer.prepare()
    exoPlayer.playWhenReady = true
    exoPlayer.play()
}

fun formatTime(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000
    val min = totalSec / 60
    val sec = totalSec % 60
    return "$min:${sec.toString().padStart(2, '0')}"
}

@Composable
fun VerticalEqSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        colors = SliderDefaults.colors(
            thumbColor = Color(0xFFFF1744),
            activeTrackColor = Color(0xFFFF1744),
            inactiveTrackColor = Color(0xFF27272A)
        ),
        modifier = modifier
            .graphicsLayer {
                rotationZ = 270f
                transformOrigin = TransformOrigin(0f, 0f)
            }
            .layout { measurable, constraints ->
                val placeable = measurable.measure(
                    Constraints(
                        minWidth = constraints.minHeight,
                        maxWidth = constraints.maxHeight,
                        minHeight = constraints.minWidth,
                        maxHeight = constraints.maxWidth,
                    )
                )
                layout(placeable.height, placeable.width) {
                    placeable.place(-placeable.width, 0)
                }
            }
    )
}

@OptIn(UnstableApi::class)
@Composable
fun ExpandedPlayerOverlay(
    video: VideoItem,
    stream: StreamResult?,
    exoPlayer: ExoPlayer,
    isAudioOnly: Boolean,
    isPlaying: Boolean,
    isShuffle: Boolean,
    isRepeatOne: Boolean,
    bandLevels: List<Float>,
    bassStrength: Float,
    onToggleAudioMode: (Boolean) -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onUpdateBand: (Int, Float) -> Unit,
    onUpdateBass: (Float) -> Unit,
    onSavePreset: () -> Unit,
    onMinimize: () -> Unit
) {
    var currentPos by remember { mutableLongStateOf(0L) }
    var totalDur by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isPlaying, video) {
        while (true) {
            currentPos = exoPlayer.currentPosition.coerceAtLeast(0L)
            totalDur = exoPlayer.duration.coerceAtLeast(1L)
            delay(500)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFF09090B)).statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Top Bar: Minimize + Kapsul Video / Audio Only
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMinimize) {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Minimize", tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.weight(1f))
            Row(modifier = Modifier.clip(CircleShape).background(Color(0xFF1C1C1E)).padding(3.dp)) {
                Box(
                    modifier = Modifier.clip(CircleShape).background(if (!isAudioOnly) Color(0xFFFF1744) else Color.Transparent)
                        .clickable {
                            if (isAudioOnly && stream != null) {
                                onToggleAudioMode(false)
                                loadStreamIntoPlayer(exoPlayer, stream, false, exoPlayer.currentPosition)
                            }
                        }.padding(horizontal = 18.dp, vertical = 7.dp)
                ) { Text("Video", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }

                Box(
                    modifier = Modifier.clip(CircleShape).background(if (isAudioOnly) Color(0xFFFF1744) else Color.Transparent)
                        .clickable {
                            if (!isAudioOnly && stream != null) {
                                onToggleAudioMode(true)
                                loadStreamIntoPlayer(exoPlayer, stream, true, exoPlayer.currentPosition)
                            }
                        }.padding(horizontal = 18.dp, vertical = 7.dp)
                ) { Text("Audio Only", color = if (isAudioOnly) Color.White else Color.Gray, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
            }
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(48.dp))
        }

        Spacer(Modifier.height(10.dp))

        // Layar Video 16:9
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp)).background(Color.Black), contentAlignment = Alignment.Center) {
            if (!isAudioOnly) {
                AndroidView(
                    factory = { ctx ->
                        (LayoutInflater.from(ctx).inflate(R.layout.texture_player_view, null) as PlayerView).apply {
                            player = exoPlayer; resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT; useController = false; keepScreenOn = true
                        }
                    },
                    update = { it.player = exoPlayer },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AsyncImage(model = video.thumbnailUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Surface(color = Color.Black.copy(alpha = 0.75f), shape = RoundedCornerShape(8.dp)) {
                    Text("MODE AUDIO ONLY AKTIF", color = Color(0xFFFF1744), fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(video.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(video.uploader, color = Color.Gray, fontSize = 13.sp, maxLines = 1)

        // Seekbar Durasi
        Spacer(Modifier.height(6.dp))
        Slider(
            value = (currentPos.toFloat() / totalDur.toFloat()).coerceIn(0f, 1f),
            onValueChange = { frac -> exoPlayer.seekTo((frac * totalDur).toLong()) },
            colors = SliderDefaults.colors(thumbColor = Color(0xFFFF1744), activeTrackColor = Color(0xFFFF1744), inactiveTrackColor = Color(0xFF27272A)),
            modifier = Modifier.fillMaxWidth().height(24.dp)
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(currentPos), color = Color.Gray, fontSize = 11.sp)
            Text("-${formatTime((totalDur - currentPos).coerceAtLeast(0L))}", color = Color.Gray, fontSize = 11.sp)
        }

        // Kontrol Transport: Acak, Prev, Play/Pause, Next, Repeat
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onToggleShuffle) {
                Icon(Icons.Default.Shuffle, contentDescription = "Acak", tint = if (isShuffle) Color(0xFFFF1744) else Color.Gray, modifier = Modifier.size(24.dp))
            }
            IconButton(onClick = onPrev) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "Prev", tint = Color.White, modifier = Modifier.size(34.dp))
            }
            Box(
