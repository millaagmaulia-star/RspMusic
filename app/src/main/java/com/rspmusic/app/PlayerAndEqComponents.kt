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
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.*
import androidx.media3.ui.*
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
fun loadStreamIntoPlayer(exoPlayer: ExoPlayer, stream: StreamResult, audioOnly: Boolean, seekPos: Long = 0L) {
    val factory = DefaultHttpDataSource.Factory().setUserAgent("com.google.android.youtube/19.09.37 (Linux; U; Android 14) gzip").setAllowCrossProtocolRedirects(true)
    val source = if (audioOnly) {
        ProgressiveMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri(stream.audioUrl ?: stream.fallbackMuxedUrl ?: return))
    } else if (stream.videoOnlyUrl != null && stream.audioUrl != null) {
        MergingMediaSource(ProgressiveMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri(stream.videoOnlyUrl)), ProgressiveMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri(stream.audioUrl)))
    } else {
        ProgressiveMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri(stream.fallbackMuxedUrl ?: stream.audioUrl ?: return))
    }
    exoPlayer.setMediaSource(source); if (seekPos > 0L) exoPlayer.seekTo(seekPos); exoPlayer.prepare(); exoPlayer.playWhenReady = true; exoPlayer.play()
}

fun formatTime(ms: Long): String = if (ms <= 0L) "0:00" else "${(ms / 1000) / 60}:${((ms / 1000) % 60).toString().padStart(2, '0')}"

@Composable
fun VerticalEqSlider(value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    Slider(
        value = value, onValueChange = onChange, valueRange = range,
        colors = SliderDefaults.colors(thumbColor = Color(0xFFFF1744), activeTrackColor = Color(0xFFFF1744), inactiveTrackColor = Color(0xFF27272A)),
        modifier = modifier.graphicsLayer { rotationZ = 270f; transformOrigin = TransformOrigin(0f, 0f) }.layout { m, c ->
            val p = m.measure(Constraints(minWidth = c.minHeight, maxWidth = c.maxHeight, minHeight = c.minWidth, maxHeight = c.maxWidth))
            layout(p.height, p.width) { p.place(-p.width, 0) }
        }
    )
}

@Composable
fun MiniPlayerBar(video: VideoItem, isPlaying: Boolean, onExpand: () -> Unit, onTogglePlay: () -> Unit, onNext: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().background(Color(0xFF18181B)).clickable { onExpand() }.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(model = video.thumbnailUrl, contentDescription = null, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(6.dp)), contentScale = ContentScale.Crop)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) { Text(video.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(video.uploader, color = Color.Gray, fontSize = 11.sp, maxLines = 1) }
        IconButton(onClick = onTogglePlay) { Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White) }
        IconButton(onClick = onNext) { Icon(Icons.Default.SkipNext, null, tint = Color.White) }
    }
}
