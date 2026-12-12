package com.aurora.hifi.modern

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private var Ink = Color(0xFF0B0D10)
private var Panel = Color(0xFF171C21)
private var Silver = Color(0xFFE4E8EC)
private val Muted = Color(0xFF8C97A2)

private fun applyPalette(index: Int) {
    when (index) {
        1 -> { Ink = Color(0xFF101820); Panel = Color(0xFF1B2935); Silver = Color(0xFF79C7D8) }
        2 -> { Ink = Color(0xFF171014); Panel = Color(0xFF251820); Silver = Color(0xFFE6A0B8) }
        3 -> { Ink = Color(0xFF10170F); Panel = Color(0xFF1B2819); Silver = Color(0xFFB7D98B) }
        else -> { Ink = Color(0xFF0B0D10); Panel = Color(0xFF171C21); Silver = Color(0xFFE4E8EC) }
    }
}

data class AudioTrack(val id: Long, val title: String, val artist: String, val album: String, val duration: Long, val uri: String)

class MainActivity : ComponentActivity() {
    private val tracks = mutableStateListOf<AudioTrack>()
    private var current by mutableStateOf<AudioTrack?>(null)
    private var playing by mutableStateOf(false)
    private var position by mutableFloatStateOf(0f)
    private var duration by mutableLongStateOf(0L)
    private var message by mutableStateOf("正在读取音乐库…")
    private var english by mutableStateOf(false)
    private var palette by mutableIntStateOf(0)
    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            val p = player
            if (p != null && playing) {
                try { position = p.currentPosition.toFloat() }
                catch (_: Exception) { }
            }
            handler.postDelayed(this, 300)
        }
    }

    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) scanLibrary() else message = "未获得音乐读取权限，请到系统设置允许访问音频"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        english = getPreferences(0).getBoolean("english", false)
        palette = getPreferences(0).getInt("palette", 0)
        applyPalette(palette)
        window.statusBarColor = android.graphics.Color.rgb(11, 13, 16)
        window.navigationBarColor = android.graphics.Color.rgb(11, 13, 16)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Ink, surface = Panel, primary = Silver,
                onBackground = Silver, onSurface = Silver, secondary = Muted
            )) {
                AuroraHome(
                    tracks = tracks, current = current, playing = playing,
                    position = position, duration = duration, message = message,
                    onScan = ::requestLibraryAccess, onPlay = ::playTrack,
                    onToggle = ::togglePlayback, onPrevious = { skip(-1) },
                    onNext = { skip(1) }, onSeek = ::seekTo,
                    english = english, palette = palette,
                    onLanguage = { english = it; getPreferences(0).edit().putBoolean("english", it).apply() },
                    onPalette = { palette = it; applyPalette(it); getPreferences(0).edit().putInt("palette", it).apply() }
                )
            }
        }
        handler.post(ticker)
        requestLibraryAccess()
    }

    private fun requestLibraryAccess() {
        val p = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
                else Manifest.permission.READ_EXTERNAL_STORAGE
        if (checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED) scanLibrary()
        else permission.launch(p)
    }

    private fun scanLibrary() {
        message = "正在扫描本地音频…"
        val result = mutableListOf<AudioTrack>()
        val base = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val columns = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM, MediaStore.Audio.Media.DURATION)
        try {
            contentResolver.query(base, columns, "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                null, MediaStore.Audio.Media.TITLE + " COLLATE NOCASE ASC")?.use { c ->
                val id = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val title = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val album = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val length = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                while (c.moveToNext()) {
                    val key = c.getLong(id)
                    result += AudioTrack(key, c.getString(title) ?: "Unknown",
                        c.getString(artist) ?: "Unknown artist", c.getString(album) ?: "",
                        c.getLong(length), ContentUris.withAppendedId(base, key).toString())
                }
            }
            tracks.clear()
            tracks.addAll(result)
            message = if (result.isEmpty()) "没有找到本地音乐，请确认文件已下载到设备" else "已找到 ${result.size} 首歌曲"
        } catch (e: Exception) {
            message = "扫描失败：${e.localizedMessage ?: "无法读取媒体库"}"
        }
    }

    private fun playTrack(track: AudioTrack) {
        releasePlayer()
        current = track
        position = 0f
        duration = 0L
        playing = false
        try {
            val mp = MediaPlayer()
            player = mp
            mp.setOnPreparedListener {
                duration = it.duration.toLong()
                it.start()
                playing = true
            }
            mp.setOnCompletionListener {
                playing = false
                skip(1)
            }
            mp.setOnErrorListener { _, _, _ ->
                playing = false
                message = "播放失败：文件格式不受系统支持或文件不可读取"
                releasePlayer()
                true
            }
            mp.setDataSource(this, Uri.parse(track.uri))
            mp.prepareAsync()
        } catch (e: Exception) {
            message = "无法打开音频：${e.localizedMessage ?: "读取失败"}"
            releasePlayer()
        }
    }

    private fun togglePlayback() {
        val p = player
        if (p == null) {
            current?.let(::playTrack) ?: tracks.firstOrNull()?.let(::playTrack)
            return
        }
        try {
            if (p.isPlaying) { p.pause(); playing = false }
            else { p.start(); playing = true }
        } catch (_: Exception) { message = "当前歌曲无法继续播放" }
    }

    private fun skip(delta: Int) {
        if (tracks.isEmpty()) return
        val old = current?.let { t -> tracks.indexOfFirst { it.id == t.id } } ?: -1
        val next = (old + delta).coerceIn(0, tracks.lastIndex)
        playTrack(tracks[next])
    }

    private fun seekTo(value: Float) {
        val p = player ?: return
        try { p.seekTo(value.toInt().coerceIn(0, p.duration)) } catch (_: Exception) { }
    }

    private fun releasePlayer() {
        try { player?.setOnPreparedListener(null); player?.release() } catch (_: Exception) { }
        player = null
        playing = false
    }

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        releasePlayer()
        super.onDestroy()
    }
}

@Composable
private fun AuroraHome(
    tracks: List<AudioTrack>, current: AudioTrack?, playing: Boolean,
    position: Float, duration: Long, message: String, onScan: () -> Unit,
    onPlay: (AudioTrack) -> Unit, onToggle: () -> Unit,
    onPrevious: () -> Unit, onNext: () -> Unit, onSeek: (Float) -> Unit,
    english: Boolean, palette: Int, onLanguage: (Boolean) -> Unit, onPalette: (Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    val filtered = tracks.filter { "${it.title} ${it.artist} ${it.album}".contains(query, true) }
    Scaffold(containerColor = Ink, bottomBar = {
        Column(Modifier.fillMaxWidth().background(Panel).padding(horizontal = 18.dp, vertical = 12.dp)) {
            Text(current?.title ?: "尚未播放", color = Silver, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(current?.artist ?: "AURORA / READY", color = Muted, fontSize = 11.sp, maxLines = 1)
            Slider(value = if (duration > 0) position.coerceIn(0f, duration.toFloat()) else 0f,
                onValueChange = onSeek, valueRange = 0f..(duration.coerceAtLeast(1L).toFloat()),
                enabled = duration > 0)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatTime(position.toLong()) + " / " + formatTime(duration), color = Muted, fontSize = 10.sp, modifier = Modifier.weight(1f))
                Text(if (english) "PREV" else "上一首", Modifier.clickable { onPrevious() }.padding(8.dp), color = Silver, fontSize = 12.sp)
                Text(if (playing) { if (english) "PAUSE" else "暂停" } else { if (english) "PLAY" else "播放" }, Modifier.clickable { onToggle() }.background(Silver, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 8.dp), color = Ink, fontWeight = FontWeight.Bold)
                Text(if (english) "NEXT" else "下一首", Modifier.clickable { onNext() }.padding(8.dp), color = Silver, fontSize = 12.sp)
            }
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).background(Ink).padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("A U R O R A", fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    Text("REFERENCE AUDIO PLAYER", fontSize = 9.sp, color = Muted, letterSpacing = 1.5.sp)
                }
                TextButton(onClick = { showSettings = true }) { Text(if (english) "SETTINGS" else "设置", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp) }
            }
            Spacer(Modifier.height(28.dp))
            Text(if (english) "MUSIC LIBRARY" else "音乐库", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
            Text(if (english) "${tracks.size} TRACKS" else "${tracks.size} 首曲目", fontSize = 27.sp, fontWeight = FontWeight.SemiBold)
            Text(message, color = Muted, fontSize = 11.sp)
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(value = query, onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text(if (english) "Search title, artist or album" else "搜索曲名、艺术家或专辑", color = Muted) },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Silver, unfocusedBorderColor = Color(0xFF303841),
                    focusedTextColor = Silver, unfocusedTextColor = Silver, cursorColor = Silver
                ))
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (english) "LOCAL COLLECTION" else "本地曲库", Modifier.weight(1f), color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
                Text(if (english) "SCAN LIBRARY  ↻" else "扫描曲库  ↻", Modifier.clickable { onScan() }.padding(8.dp),
                    color = Silver, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            if (filtered.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(if (tracks.isEmpty()) { if (english) "No local music found" else "本地曲库为空" } else { if (english) "No matching tracks" else "没有匹配的歌曲" }, color = Muted)
                }
            } else {
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 16.dp)) {
                    itemsIndexed(filtered, key = { _, t -> t.id }) { _, track ->
                        Row(Modifier.fillMaxWidth().clickable { onPlay(track) }.padding(vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(42.dp).background(Panel, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
                                Text(if (current?.id == track.id && playing) "♫" else "◉", color = Silver)
                            }
                            Column(Modifier.weight(1f).padding(start = 13.dp)) {
                                Text(track.title, color = Silver, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text("${track.artist}  ·  ${track.album}", color = Muted, fontSize = 10.sp, maxLines = 1)
                            }
                            Text(formatTime(track.duration), color = Muted, fontSize = 11.sp)
                        }
                        HorizontalDivider(color = Color(0xFF252B32), thickness = 0.6.dp)
                    }
                }
            }
        }
    }
    if (showSettings) {
        AlertDialog(onDismissRequest = { showSettings = false },
            title = { Text(if (english) "Language & colors" else "语言与颜色") },
            text = {
                Column {
                    Text(if (english) "LANGUAGE" else "语言", color = Muted)
                    TextButton(onClick = { onLanguage(false) }) { Text("简体中文") }
                    TextButton(onClick = { onLanguage(true) }) { Text("English") }
                    Text(if (english) "COLOR THEME" else "颜色主题", color = Muted)
                    TextButton(onClick = { onPalette(0) }) { Text("●  Obsidian / Silver") }
                    TextButton(onClick = { onPalette(1) }) { Text("●  Ocean / Cyan") }
                    TextButton(onClick = { onPalette(2) }) { Text("●  Burgundy / Rose") }
                    TextButton(onClick = { onPalette(3) }) { Text("●  Forest / Lime") }
                }
            },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text(if (english) "DONE" else "完成") } }
        )
    }
}

private fun formatTime(ms: Long): String {
    val seconds = (ms / 1000).coerceAtLeast(0)
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}
