package com.aurora.hifi.modern

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF0B0D10)
private val Panel = Color(0xFF171C21)
private val Silver = Color(0xFFE4E8EC)
private val Muted = Color(0xFF8C97A2)

data class AudioTrack(val id: Long, val title: String, val artist: String, val album: String, val duration: Long, val uri: String)

class MainActivity : ComponentActivity() {
    private val tracks = mutableStateListOf<AudioTrack>()
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) scanLibrary()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(11, 13, 16)
        window.navigationBarColor = android.graphics.Color.rgb(11, 13, 16)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Ink, surface = Panel, primary = Silver,
                onBackground = Silver, onSurface = Silver, secondary = Muted
            )) {
                AuroraHome(tracks = tracks, onScan = ::requestLibraryAccess)
            }
        }
    }

    private fun requestLibraryAccess() {
        val p = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
                else Manifest.permission.READ_EXTERNAL_STORAGE
        if (checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED) scanLibrary()
        else permission.launch(p)
    }

    private fun scanLibrary() {
        val result = mutableListOf<AudioTrack>()
        val base = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val columns = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM, MediaStore.Audio.Media.DURATION)
        contentResolver.query(base, columns, "${MediaStore.Audio.Media.IS_MUSIC} != 0",
            null, MediaStore.Audio.Media.TITLE + " COLLATE NOCASE ASC")?.use { c ->
            val id = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val title = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val album = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val duration = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            while (c.moveToNext()) {
                val key = c.getLong(id)
                result += AudioTrack(key, c.getString(title) ?: "Unknown",
                    c.getString(artist) ?: "Unknown artist", c.getString(album) ?: "",
                    c.getLong(duration), ContentUris.withAppendedId(base, key).toString())
            }
        }
        tracks.clear()
        tracks.addAll(result)
    }
}

@Composable
private fun AuroraHome(tracks: List<AudioTrack>, onScan: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val trackSnapshot = tracks.toList()
    val filtered = remember(query, trackSnapshot) {
        trackSnapshot.filter { "${it.title} ${it.artist} ${it.album}".contains(query, true) }
    }
    Scaffold(containerColor = Ink, bottomBar = {
        NavigationBar(containerColor = Panel, contentColor = Silver) {
            listOf("LIBRARY", "NOW PLAYING", "AUDIO").forEachIndexed { index, item ->
                NavigationBarItem(selected = index == 0, onClick = { }, icon = {
                    Text(listOf("▤", "◉", "≋")[index], fontSize = 18.sp)
                }, label = { Text(item, fontSize = 9.sp) })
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
                Text("CLASSIC / MODERN", color = Muted, fontSize = 9.sp)
            }
            Spacer(Modifier.height(28.dp))
            Text("MUSIC LIBRARY", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
            Text("${tracks.size} TRACKS", fontSize = 27.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(value = query, onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("Search title, artist or album", color = Muted) },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Silver, unfocusedBorderColor = Color(0xFF303841),
                    focusedTextColor = Silver, unfocusedTextColor = Silver,
                    cursorColor = Silver
                ))
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("LOCAL COLLECTION", Modifier.weight(1f), color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
                Text("SCAN LIBRARY  ↻", Modifier.clickable { onScan() }.padding(8.dp),
                    color = Silver, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            if (tracks.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("◉", fontSize = 54.sp, color = Muted)
                        Spacer(Modifier.height(12.dp))
                        Text("Your library is waiting", color = Silver, fontSize = 16.sp)
                        Text("Scan local audio files to begin", color = Muted, fontSize = 12.sp)
                    }
                }
            } else {
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
                    items(filtered, key = { it.id }) { track ->
                        Row(Modifier.fillMaxWidth().clickable { }.padding(vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(42.dp).background(Panel, RoundedCornerShape(9.dp)),
                                contentAlignment = Alignment.Center) { Text("◉", color = Silver) }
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
}

private fun formatTime(ms: Long): String {
    val seconds = (ms / 1000).coerceAtLeast(0)
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}
