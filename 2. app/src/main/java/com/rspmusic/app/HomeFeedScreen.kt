package com.rspmusic.app

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage

@Composable
fun HomeFeedContent(
    padding: PaddingValues,
    selectedTab: Int,
    isNeonOn: Boolean,
    onToggleNeon: (Boolean) -> Unit,
    isLoading: Boolean,
    videoList: List<VideoItem>,
    savedLibrary: MutableList<VideoItem>,
    bandLevels: List<Float>,
    bassStrength: Float,
    equalizer: Equalizer?,
    bassBoost: BassBoost?,
    onSearch: (String) -> Unit,
    onPlayIndex: (Int) -> Unit,
    onPlayLibraryItem: (VideoItem) -> Unit,
    onUpdateBass: (Float) -> Unit,
    onUpdateBand: (Int, Float) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var selectedCategory by remember { mutableStateOf("Semua") }
    var isSearchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(padding)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(buildAnnotatedString {
                withStyle(SpanStyle(color = Color(0xFFFF1744), fontWeight = FontWeight.ExtraBold)) { append("RSP") }
                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Light)) { append("music") }
            }, fontSize = 24.sp)
            Spacer(Modifier.weight(1f))
            Text("Neon Flex", color = Color.Gray, fontSize = 12.sp)
            Spacer(Modifier.width(6.dp))
            Switch(checked = isNeonOn, onCheckedChange = onToggleNeon, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFFFF1744)))
            IconButton(onClick = { isSearchOpen = !isSearchOpen }) { Icon(Icons.Default.Search, contentDescription = "Cari", tint = Color.White) }
        }

        if (isSearchOpen) {
            OutlinedTextField(
                value = searchQuery, onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                placeholder = { Text("Cari lagu, artis, karaoke...", color = Color.Gray) },
                singleLine = true, shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFFF1744), unfocusedBorderColor = Color(0xFF27272A), focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus(); if (searchQuery.isNotBlank()) onSearch(searchQuery) })
            )
        }

        if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Color(0xFFFF1744), trackColor = Color(0xFF27272A))

        when (selectedTab) {
            0 -> {
                val cats = listOf("Semua", "Musik", "Karaoke", "Remix", "Podcast")
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cats) { cat ->
                        val active = selectedCategory == cat
                        Box(
                            modifier = Modifier.clip(CircleShape).background(if (active) Color.White else Color(0xFF1C1C1E))
                                .clickable { selectedCategory = cat; onSearch(if (cat == "Semua") "Lagu Indonesia Hits" else "$cat Indonesia Terbaru") }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) { Text(cat, color = if (active) Color.Black else Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    itemsIndexed(videoList) { index, video ->
                        val isSaved = savedLibrary.any { it.url == video.url }
                        Column(modifier = Modifier.fillMaxWidth().clickable { onPlayIndex(index) }) {
                            Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp)).background(Color.Black)) {
                                AsyncImage(model = video.thumbnailUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                Surface(color = Color.Black.copy(alpha = 0.8f), shape = RoundedCornerShape(4.dp), modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)) {
                                    Text(formatTime(video.duration * 1000), color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.Top) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(video.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(2.dp))
                                    Text("${video.uploader} • ${if (video.viewCount > 0) "${video.viewCount / 1000}K ditonton" else "YouTube"}", color = Color.Gray, fontSize = 12.sp)
                                }
                                IconButton(onClick = { if (isSaved) savedLibrary.removeAll { it.url == video.url } else savedLibrary.add(video) }) {
                                    Icon(if (isSaved) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = "Simpan", tint = if (isSaved) Color(0xFFFF1744) else Color.White)
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Text("DSP Equalizer & Subwoofer", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Text("Subwoofer Boost: ${(bassStrength * 100).toInt()}%", color = Color(0xFFFF1744), fontSize = 14.sp)
                    Slider(value = bassStrength, onValueChange = { onUpdateBass(it); try { bassBoost?.setStrength((it * 1000).toInt().toShort()) } catch (e: Exception) { } }, colors = SliderDefaults.colors(thumbColor = Color(0xFFFF1744), activeTrackColor = Color(0xFFFF1744)))
                    val freqs = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
                    bandLevels.forEachIndexed { idx, lvl ->
                        Text("${freqs[idx]}: ${(lvl * 15).toInt()} dB", color = Color.LightGray, fontSize = 12.sp)
                        Slider(value = lvl, valueRange = -1f..1f, onValueChange = { v -> onUpdateBand(idx, v); try { equalizer?.setBandLevel(idx.toShort(), (v * 1500).toInt().toShort()) } catch (e: Exception) { } }, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFFFF1744)))
                    }
                }
            }
            2 -> {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Text("Pustaka & Favorit (${savedLibrary.size})", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    if (savedLibrary.isEmpty()) Text("Belum ada lagu tersimpan. Ketuk ikon hati ❤️ di Beranda.", color = Color.Gray, fontSize = 14.sp)
                    else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(savedLibrary) { item ->
                            Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF141417)).clickable { onPlayLibraryItem(item) }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(model = item.thumbnailUrl, contentDescription = null, modifier = Modifier.width(100.dp).height(56.dp).clip(RoundedCornerShape(6.dp)), contentScale = ContentScale.Crop)
                                Spacer(Modifier.width(10.dp))
                                Text(item.title, color = Color.White, fontSize = 13.sp, maxLines = 2, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
