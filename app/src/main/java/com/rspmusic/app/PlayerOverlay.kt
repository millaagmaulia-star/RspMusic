package com.rspmusic.app

import android.app.PictureInPictureParams
import android.content.Context
import android.media.audiofx.*
import android.os.*
import android.util.Rational
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.common.*
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    var isVideoActive = false
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { RSPmusicMainScreen { isVideoActive = it } } }
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isVideoActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build())
    }
}

@OptIn(UnstableApi::class)
@Composable
fun RSPmusicMainScreen(onPlaybackStateChanged: (Boolean) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("rsp_eq_prefs", Context.MODE_PRIVATE) }
    var isNeonOn by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var videoList by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    val savedLibrary = remember { mutableStateListOf<VideoItem>() }
    var isLoading by remember { mutableStateOf(false) }
    var currentIndex by remember { mutableIntStateOf(-1) }
    var currentStream by remember { mutableStateOf<StreamResult?>(null) }
    var isAudioOnly by remember { mutableStateOf(false) }
    var isPlayerExpanded by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var isShuffle by remember { mutableStateOf(false) }
    var isRepeatOne by remember { mutableStateOf(false) }

    val exoPlayer = remember { ExoPlayer.Builder(context, DefaultRenderersFactory(context).setEnableDecoderFallback(true)).build() }
    var equalizer by remember { mutableStateOf<Equalizer?>(null) }
    var bassBoost by remember { mutableStateOf<BassBoost?>(null) }
    var bandLevels by remember { mutableStateOf(listOf(0f, 0f, 0f, 0f, 0f)) }
    var bassStrength by remember { mutableStateOf(0f) }

    fun playAtIndex(idx: Int, expand: Boolean = true) {
        if (idx !in videoList.indices) return
        scope.launch {
            isLoading = true
            try {
                val streams = YouTubeHelper.getStreams(videoList[idx].url)
                currentIndex = idx; currentStream = streams; if (expand) isPlayerExpanded = true
                loadStreamIntoPlayer(exoPlayer, streams, isAudioOnly)
            } catch (e: Exception) { Toast.makeText(context, "Gagal memuat video", Toast.LENGTH_SHORT).show() }
            finally { isLoading = false }
        }
    }

    fun playNext() {
        if (videoList.isEmpty()) return
        playAtIndex(if (isShuffle && videoList.size > 1) (videoList.indices - currentIndex).random() else (currentIndex + 1) % videoList.size, false)
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing; onPlaybackStateChanged(playing && !isAudioOnly) }
            override fun onPlaybackStateChanged(state: Int) { if (state == Player.STATE_ENDED) { if (isRepeatOne) { exoPlayer.seekTo(0); exoPlayer.play() } else playNext() } }
            override fun onPlayerError(error: PlaybackException) { Toast.makeText(context, "Error: ${error.errorCodeName}", Toast.LENGTH_SHORT).show(); playNext() }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener); equalizer?.release(); bassBoost?.release(); exoPlayer.release() }
    }

    LaunchedEffect(exoPlayer.audioSessionId) {
        val id = exoPlayer.audioSessionId
        if (id != 0) try { equalizer?.release(); bassBoost?.release(); equalizer = Equalizer(0, id).apply { enabled = true }; bassBoost = BassBoost(0, id).apply { enabled = true } } catch (e: Exception) { }
    }

    fun searchYouTube(q: String) { scope.launch { isLoading = true; try { videoList = YouTubeHelper.search(q) } catch (e: Exception) { }; isLoading = false } }
    LaunchedEffect(Unit) { searchYouTube("Lagu Indonesia Terpopuler") }
    val currentVideo = videoList.getOrNull(currentIndex)

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF09090B))) {
        Scaffold(
            containerColor = Color(0xFF09090B),
            bottomBar = {
                Column {
                    if (currentVideo != null && !isPlayerExpanded) MiniPlayerBar(currentVideo, isPlaying, { isPlayerExpanded = true }, { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() }, { playNext() })
                    NavigationBar(containerColor = Color(0xFF121215), tonalElevation = 0.dp) {
                        NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Beranda") }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Color(0xFFFF1744), selectedTextColor = Color(0xFFFF1744), indicatorColor = Color.Transparent, unselectedIconColor = Color.Gray, unselectedTextColor = Color.Gray))
                        NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Icon(Icons.Default.Tune, null) }, label = { Text("DSP & Bass") }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Color(0xFFFF1744), selectedTextColor = Color(0xFFFF1744), indicatorColor = Color.Transparent, unselectedIconColor = Color.Gray, unselectedTextColor = Color.Gray))
                        NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { Icon(Icons.Default.LibraryMusic, null) }, label = { Text("Pustaka") }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Color(0xFFFF1744), selectedTextColor = Color(0xFFFF1744), indicatorColor = Color.Transparent, unselectedIconColor = Color.Gray, unselectedTextColor = Color.Gray))
                    }
                }
            }
        ) { pad ->
            HomeFeedContent(pad, selectedTab, isNeonOn, { isNeonOn = it }, isLoading, videoList, savedLibrary, bandLevels, bassStrength, equalizer, bassBoost, { searchYouTube(it) }, { playAtIndex(it, true) }, { item -> videoList = savedLibrary.toList(); playAtIndex(videoList.indexOf(item), true) }, { bassStrength = it }, { idx, v -> val u = bandLevels.toMutableList(); u[idx] = v; bandLevels = u })
        }
        if (currentVideo != null && isPlayerExpanded) {
            ExpandedPlayerOverlay(currentVideo, currentStream, exoPlayer, isAudioOnly, isPlaying, isShuffle, isRepeatOne, bandLevels, bassStrength, { isAudioOnly = it }, { isShuffle = !isShuffle }, { isRepeatOne = !isRepeatOne }, { playAtIndex(if (currentIndex - 1 < 0) videoList.lastIndex else currentIndex - 1, false) }, { playNext() }, { idx, v -> val u = bandLevels.toMutableList(); u[idx] = v; bandLevels = u; try { equalizer?.setBandLevel(idx.toShort(), (v * 1500).toInt().toShort()) } catch (e: Exception) { } }, { v -> bassStrength = v; try { bassBoost?.setStrength((v * 1000).toInt().toShort()) } catch (e: Exception) { } }, { prefs.edit().putFloat("bass", bassStrength).putString("bands", bandLevels.joinToString(",")).apply(); Toast.makeText(context, "Preset EQ Tersimpan!", Toast.LENGTH_SHORT).show() }, { isPlayerExpanded = false })
        }
        if (isNeonOn) NeonFlexBorder()
    }
}
