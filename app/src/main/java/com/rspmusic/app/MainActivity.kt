package com.rspmusic.app

import android.app.PictureInPictureParams
import android.content.Context
import android.graphics.BlurMaskFilter
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.OptIn
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    var isVideoActive = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RSPmusicMainScreen(
                onPlaybackStateChanged = { active -> isVideoActive = active }
            )
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isVideoActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            enterPictureInPictureMode(params)
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun RSPmusicMainScreen(onPlaybackStateChanged: (Boolean) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    // State UI & Neon
    var isNeonOn by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var videoList by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    // State Pemutar
    var currentVideo by remember { mutableStateOf<VideoItem?>(null) }
    var currentStream by remember { mutableStateOf<StreamResult?>(null) }
    var isAudioOnly by remember { mutableStateOf(false) }
    var isPlayerExpanded by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var showEqDialog by remember { mutableStateOf(false) }

    // ExoPlayer Instance
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                    onPlaybackStateChanged(playing && !isAudioOnly)
                }
            })
        }
    }

    // Audio FX (Equalizer & BassBoost Subwoofer)
    var equalizer by remember { mutableStateOf<Equalizer?>(null) }
    var bassBoost by remember { mutableStateOf<BassBoost?>(null) }
    var bandLevels by remember { mutableStateOf(listOf(0f, 0f, 0f, 0f, 0f)) }
    var bassStrength by remember { mutableStateOf(0f) }

    LaunchedEffect(exoPlayer.audioSessionId) {
        val sessionId = exoPlayer.audioSessionId
        if (sessionId != 0) {
            try {
                equalizer?.release()
                bassBoost?.release()
                equalizer = Equalizer(0, sessionId).apply { enabled = true }
                bassBoost = BassBoost(0, sessionId).apply { enabled = true }
            } catch (_: Exception) { }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            equalizer?.release()
            bassBoost?.release()
            exoPlayer.release()
        }
    }

    // Fungsi Memutar Video/Audio
    fun playSelectedVideo(video: VideoItem, audioMode: Boolean) {
        scope.launch {
            isLoading = true
            try {
                val streams = YouTubeHelper.getStreams(video.url)
                currentVideo = video
                currentStream = streams
                isAudioOnly = audioMode
                isPlayerExpanded = true

                val targetUrl = if (audioMode) streams.audioUrl else streams.videoUrl
                if (targetUrl != null) {
                    exoPlayer.setMediaItem(MediaItem.fromUri(targetUrl))
                    exoPlayer.prepare()
                    exoPlayer.play()
                } else {
                    Toast.makeText(context, "Stream tidak tersedia", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal memuat: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                isLoading = false
            }
        }
    }

    // Muat lagu populer saat pertama dibuka
    LaunchedEffect(Unit) {
        isLoading = true
        try {
            videoList = YouTubeHelper.search("Lagu Indonesia Hits 2026")
        } catch (_: Exception) { }
        isLoading = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF09090B))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            // HEADER: Logo RSPmusic + Tombol EQ + Sakelar Neon ON/OFF
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color(0xFFFF1744), fontWeight = FontWeight.ExtraBold)) {
                            append("RSP")
                        }
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Light)) {
                            append("music")
                        }
                    },
                    fontSize = 24.sp
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showEqDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Equalizer,
                            contentDescription = "Equalizer & Subwoofer",
                            tint = Color(0xFFFF1744)
                        )
                    }
                    Text("Neon", color = Color.Gray, fontSize = 12.sp)
                    Spacer(Modifier.width(4.dp))
                    Switch(
                        checked = isNeonOn,
                        onCheckedChange = { isNeonOn = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFFFF1744)
                        )
                    )
                }
            }

            // KOLOM PENCARIAN YOUTUBE
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Cari lagu atau video YouTube...", color = Color.Gray) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFFFF1744)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = null, tint = Color.Gray)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFFFF1744),
                    unfocusedBorderColor = Color(0xFF27272A),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color(0xFF141417),
                    unfocusedContainerColor = Color(0xFF141417)
                ),
