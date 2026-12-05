package com.rspmusic.app

import android.content.Context
import android.graphics.BlurMaskFilter
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage

@OptIn(UnstableApi::class)
@Composable
fun ExpandedPlayerOverlay(
    video: VideoItem,
    stream: StreamResult?,
    exoPlayer: ExoPlayer,
    isAudioOnly: Boolean,
    isPlaying: Boolean,
    onToggleAudioMode: (Boolean) -> Unit,
    onMinimize: () -> Unit,
    onOpenEq: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF09090B))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onMinimize) {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Minimize", tint = Color.White, modifier = Modifier.size(32.dp))
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF18181B))
                    .padding(4.dp)
            ) {
                FilterChip(
                    selected = !isAudioOnly,
                    onClick = {
                        if (isAudioOnly) {
                            onToggleAudioMode(false)
                            val pos = exoPlayer.currentPosition
                            stream?.videoUrl?.let { url ->
                                exoPlayer.setMediaItem(MediaItem.fromUri(url))
                                exoPlayer.seekTo(pos)
                                exoPlayer.prepare()
                                exoPlayer.play()
                            }
                        }
                    },
                    label = { Text("Video") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFFF1744),
                        selectedLabelColor = Color.White
                    )
                )
                Spacer(Modifier.width(4.dp))
                FilterChip(
                    selected = isAudioOnly,
                    onClick = {
                        if (!isAudioOnly) {
                            onToggleAudioMode(true)
                            val pos = exoPlayer.currentPosition
                            stream?.audioUrl?.let { url ->
                                exoPlayer.setMediaItem(MediaItem.fromUri(url))
                                exoPlayer.seekTo(pos)
                                exoPlayer.prepare()
                                exoPlayer.play()
                            }
                        }
                    },
                    label = { Text("Audio Only") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFFF1744),
                        selectedLabelColor = Color.White
                    )
                )
            }

            IconButton(onClick = onOpenEq) {
                Icon(Icons.Default.Equalizer, contentDescription = "DSP EQ", tint = Color(0xFFFF1744))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (!isAudioOnly) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        "MODE HEMAT KUOTA (AUDIO ONLY)",
                        color = Color(0xFFFF1744),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(text = video.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 2)
        Text(text = video.uploader, color = Color.Gray, fontSize = 14.sp)

        Spacer(modifier = Modifier.weight(1f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { exoPlayer.seekBack() }) {
                Icon(Icons.Default.Replay10, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
            }
            Spacer(Modifier.width(24.dp))
            FloatingActionButton(
                onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                containerColor = Color(0xFFFF1744),
                contentColor = Color.White,
                modifier = Modifier.size(64.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(Modifier.width(24.dp))
            IconButton(onClick = { exoPlayer.seekForward() }) {
                Icon(Icons.Default.Forward10, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun MiniPlayerBar(
    video: VideoItem,
    isAudioOnly: Boolean,
    isPlaying: Boolean,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .navigationBarsPadding()
            .padding(12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF18181B))
            .clickable { onExpand() }
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = video.thumbnailUrl,
            contentDescription = null,
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = video.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = if (isAudioOnly) "Audio Only • Aktif" else "Video Mode • Aktif", color = Color(0xFFFF1744), fontSize = 11.sp)
        }
        IconButton(onClick = onTogglePlay) {
            Icon(imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
        }
    }
}

@Composable
fun EqualizerDialog(
    equalizer: Equalizer?,
    bassBoost: BassBoost?,
    bandLevels: List<Float>,
    bassStrength: Float,
    onUpdateBass: (Float) -> Unit,
    onUpdateBand: (Int, Float) -> Unit,
    onLoadAll: (Float, List<Float>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("rsp_eq_prefs", Context.MODE_PRIVATE) }
    val freqLabels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141417),
