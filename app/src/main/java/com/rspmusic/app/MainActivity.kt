package com.rspmusic.app

import android.app.PictureInPictureParams
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    var isVideoActive = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RSPmusicMainScreen { active -> isVideoActive = active } }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isVideoActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build())
        }
    }
}

@Composable
fun RSPmusicMainScreen(onPlaybackStateChanged: (Boolean) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var isNeonOn by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var videoList by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    var currentVideo by remember { mutableStateOf<VideoItem?>(null) }
    var currentStream by remember { mutableStateOf<StreamResult?>(null) }
    var isAudioOnly by remember { mutableStateOf(false) }
    var isPlayerExpanded by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var showEqDialog by remember { mutableStateOf(false) }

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

    var equalizer by remember { mutableStateOf<Equalizer?>(null) }
    var bassBoost by remember { mutableStateOf<BassBoost?>(null) }
    var bandLevels by remember { mutableStateOf(listOf(0f, 0f, 0f, 0f, 0f)) }
    var bassStrength by remember { mutableStateOf(0f) }

    LaunchedEffect(exoPlayer.audioSessionId) {
        val sessionId = exoPlayer.audioSessionId
        if (sessionId != 0) {
            try {
                equalizer?.release(); bassBoost?.release()
                equalizer = Equalizer(0, sessionId).apply { enabled = true }
                bassBoost = BassBoost(0, sessionId).apply { enabled = true }
            } catch (e: Exception) { }
        }
    }

    DisposableEffect(Unit) {
        onDispose { equalizer?.release(); bassBoost?.release(); exoPlayer.release() }
    }

    fun playSelectedVideo(video: VideoItem, audioMode: Boolean) {
        scope.launch {
            isLoading = true
            try {
                val streams = YouTubeHelper.getStreams(video.url)
                currentVideo = video; currentStream = streams; isAudioOnly = audioMode; isPlayerExpanded = true
                val targetUrl = if (audioMode) streams.audioUrl else streams.videoUrl
                if (targetUrl != null) {
                    exoPlayer.setMediaItem(MediaItem.fromUri(targetUrl))
                    exoPlayer.prepare(); exoPlayer.play()
                } else Toast.makeText(context, "Stream tidak tersedia", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal memuat: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally { isLoading = false }
        }
    }

    LaunchedEffect(Unit) {
        isLoading = true
        try { videoList = YouTubeHelper.search("Lagu Indonesia Hits") } catch (e: Exception) { }
        isLoading = false
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF09090B))) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color(0xFFFF1744), fontWeight = FontWeight.ExtraBold)) { append("RSP") }
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Light)) { append("music") }
                    },
                    fontSize = 24.sp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showEqDialog = true }) { Icon(Icons.Default.Equalizer, contentDescription = "EQ", tint = Color(0xFFFF1744)) }
                    Text("Neon", color = Color.Gray, fontSize = 12.sp)
                    Spacer(Modifier.width(4.dp))
                    Switch(checked = isNeonOn, onCheckedChange = { isNeonOn = it }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFFFF1744)))
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Cari lagu atau video YouTube...", color = Color.Gray) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFFFF1744)) },
                trailingIcon = { if (searchQuery.isNotEmpty()) IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Default.Clear, contentDescription = null, tint = Color.Gray) } },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFFF1744), unfocusedBorderColor = Color(0xFF27272A), focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141417), unfocusedContainerColor = Color(0xFF141417)),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    focusManager.clearFocus()
                    if (searchQuery.isNotBlank()) {
                        scope.launch {
                            isLoading = true
                            try { videoList = YouTubeHelper.search(searchQuery) } catch (e: Exception) { }
                            isLoading = false
                        }
                    }
                })
            )

            Spacer(modifier = Modifier.height(12.dp))
            if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Color(0xFFFF1744), trackColor = Color(0xFF27272A))

            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 80.dp)) {
                items(videoList) { video ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF141417)).clickable { playSelectedVideo(video, isAudioOnly) }.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(model = video.thumbnailUrl, contentDescription = null, modifier = Modifier.width(120.dp).height(68.dp).clip(RoundedCornerShape(8.dp)).background(Color.Black), contentScale = ContentScale.Crop)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = video.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = video.uploader, color = Color.Gray, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            }
        }

        val activeVideo = currentVideo
        if (activeVideo != null && isPlayerExpanded) {
