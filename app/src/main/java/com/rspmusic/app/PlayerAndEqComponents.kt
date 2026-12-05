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

@OptIn(UnstableApi::class)
@Composable
fun ExpandedPlayerOverlay(
    video: VideoItem, stream: StreamResult?, exoPlayer: ExoPlayer, isAudioOnly: Boolean, isPlaying: Boolean,
    isShuffle: Boolean, isRepeatOne: Boolean, bandLevels: List<Float>, bassStrength: Float,
    onToggleAudioMode: (Boolean) -> Unit, onToggleShuffle: () -> Unit, onToggleRepeat: () -> Unit,
    onPrev: () -> Unit, onNext: () -> Unit, onUpdateBand: (Int, Float) -> Unit, onUpdateBass: (Float) -> Unit,
    onSavePreset: () -> Unit, onMinimize: () -> Unit
) {
    var pos by remember { mutableLongStateOf(0L) }
    var dur by remember { mutableLongStateOf(1L) }
    LaunchedEffect(isPlaying, video) { while (true) { pos = exoPlayer.currentPosition.coerceAtLeast(0L); dur = exoPlayer.duration.coerceAtLeast(1L); delay(500) } }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF09090B)).statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMinimize) { Icon(Icons.Default.KeyboardArrowDown, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
            Spacer(Modifier.weight(1f))
            Row(modifier = Modifier.clip(CircleShape).background(Color(0xFF1C1C1E)).padding(3.dp)) {
                Box(modifier = Modifier.clip(CircleShape).background(if (!isAudioOnly) Color(0xFFFF1744) else Color.Transparent).clickable { if (isAudioOnly && stream != null) { onToggleAudioMode(false); loadStreamIntoPlayer(exoPlayer, stream, false, exoPlayer.currentPosition) } }.padding(horizontal = 18.dp, vertical = 7.dp)) { Text("Video", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                Box(modifier = Modifier.clip(CircleShape).background(if (isAudioOnly) Color(0xFFFF1744) else Color.Transparent).clickable { if (!isAudioOnly && stream != null) { onToggleAudioMode(true); loadStreamIntoPlayer(exoPlayer, stream, true, exoPlayer.currentPosition) } }.padding(horizontal = 18.dp, vertical = 7.dp)) { Text("Audio Only", color = if (isAudioOnly) Color.White else Color.Gray, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
            }
            Spacer(Modifier.weight(1f)); Spacer(Modifier.width(48.dp))
        }
        Spacer(Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp)).background(Color.Black), contentAlignment = Alignment.Center) {
            if (!isAudioOnly) AndroidView(factory = { ctx -> (LayoutInflater.from(ctx).inflate(R.layout.texture_player_view, null) as PlayerView).apply { player = exoPlayer; resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT; useController = false; keepScreenOn = true } }, update = { it.player = exoPlayer }, modifier = Modifier.fillMaxSize())
            else { AsyncImage(model = video.thumbnailUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop); Surface(color = Color.Black.copy(alpha = 0.75f), shape = RoundedCornerShape(8.dp)) { Text("MODE AUDIO ONLY AKTIF", color = Color(0xFFFF1744), fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(10.dp)) } }
        }
        Spacer(Modifier.height(12.dp))
        Text(video.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(video.uploader, color = Color.Gray, fontSize = 13.sp, maxLines = 1)
        Slider(value = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f), onValueChange = { exoPlayer.seekTo((it * dur).toLong()) }, colors = SliderDefaults.colors(thumbColor = Color(0xFFFF1744), activeTrackColor = Color(0xFFFF1744), inactiveTrackColor = Color(0xFF27272A)), modifier = Modifier.fillMaxWidth().height(24.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(formatTime(pos), color = Color.Gray, fontSize = 11.sp); Text("-${formatTime((dur - pos).coerceAtLeast(0L))}", color = Color.Gray, fontSize = 11.sp) }
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onToggleShuffle) { Icon(Icons.Default.Shuffle, null, tint = if (isShuffle) Color(0xFFFF1744) else Color.Gray) }
            IconButton(onClick = onPrev) { Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(34.dp)) }
            Box(modifier = Modifier.size(56.dp).clip(CircleShape).background(Color(0xFFFF1744)).clickable { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() }, contentAlignment = Alignment.Center) { Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(32.dp)) }
            IconButton(onClick = onNext) { Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(34.dp)) }
            IconButton(onClick = onToggleRepeat) { Icon(if (isRepeatOne) Icons.Default.RepeatOne else Icons.Default.Repeat, null, tint = if (isRepeatOne) Color(0xFFFF1744) else Color.Gray) }
        }
        val freqs = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
        Column(modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(16.dp)).background(Color(0xFF141417)).padding(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                bandLevels.forEachIndexed { idx, lvl -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxHeight()) { VerticalEqSlider(lvl, -1f..1f, { onUpdateBand(idx, it) }, Modifier.weight(1f).width(32.dp)); Text(freqs[idx], color = Color.Gray, fontSize = 10.sp) } }
