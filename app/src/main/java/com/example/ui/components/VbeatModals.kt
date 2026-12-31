package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Playlist
import com.example.data.model.Song
import com.example.ui.theme.VbeatCardGlass
import com.example.ui.theme.VbeatCyan
import com.example.ui.theme.VbeatEmerald
import com.example.ui.theme.VbeatObsidian
import com.example.ui.theme.VbeatRose
import com.example.ui.theme.VbeatSurfaceDark
import com.example.ui.theme.VbeatSurfaceElevated
import com.example.ui.theme.VbeatTextSecondary

@Composable
fun UploadSongDialog(
    isUploading: Boolean,
    onDismiss: () -> Unit,
    onUploadLocalFile: (Uri, String, String, String, String, String, String) -> Unit,
    onUploadOnlineOrStudio: (String, String, String, String, String, String, String, Boolean) -> Unit
) {
    val context = LocalContext.current
    var uploadMode by remember { mutableStateOf("FILE") } // FILE, STUDIO, URL
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf("") }

    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var album by remember { mutableStateOf("Vbeat Cloud Singles") }
    var genre by remember { mutableStateOf("Electronic") }
    var coverType by remember { mutableStateOf("electronic") }
    var streamUrl by remember { mutableStateOf("https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3") }
    var lyrics by remember { mutableStateOf("") }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            selectedUri = uri
            selectedFileName = uri.lastPathSegment ?: "Selected Audio File"
            if (title.isBlank()) {
                title = selectedFileName.substringAfterLast("/").substringBeforeLast(".")
                    .replace("_", " ").replace("-", " ")
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isUploading) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = VbeatSurfaceDark,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .border(1.dp, VbeatEmerald.copy(alpha = 0.4f), RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CloudUpload,
                            contentDescription = null,
                            tint = VbeatEmerald
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Upload to Vbeat Cloud",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "Appears on every device you sign into",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VbeatTextSecondary
                            )
                        }
                    }
                    IconButton(onClick = { if (!isUploading) onDismiss() }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = VbeatTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Mode selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "FILE" to "Device File",
                        "STUDIO" to "Cloud Synth Beat",
                        "URL" to "Stream URL"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = uploadMode == key,
                            onClick = { uploadMode = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VbeatEmerald,
                                selectedLabelColor = Color(0xFF041208)
                            ),
                            modifier = Modifier.testTag("upload_mode_$key")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                when (uploadMode) {
                    "FILE" -> {
                        Surface(
                            color = VbeatCardGlass,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, VbeatCyan.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                .clickable { audioPickerLauncher.launch(arrayOf("audio/*")) }
                                .testTag("pick_audio_file_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AudioFile,
                                    contentDescription = null,
                                    tint = VbeatCyan,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (selectedUri != null) "Selected: $selectedFileName" else "Tap to Choose Audio File (MP3, WAV, M4A)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Extracts ID3 tags & syncs audio to Vbeat Cloud Storage",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = VbeatTextSecondary
                                    )
                                }
                            }
                        }
                    }
                    "STUDIO" -> {
                        Surface(
                            color = VbeatCardGlass,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GraphicEq,
                                    contentDescription = null,
                                    tint = VbeatEmerald
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Synthesizes a real playable WAV track and uploads the binary audio directly to your cloud storage so it plays on any device.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VbeatTextSecondary
                                )
                            }
                        }
                    }
                    "URL" -> {
                        OutlinedTextField(
                            value = streamUrl,
                            onValueChange = { streamUrl = it },
                            label = { Text("Direct Online Audio URL (MP3 / WAV / OGG)") },
                            leadingIcon = {
                                Icon(Icons.Default.Link, contentDescription = null, tint = VbeatEmerald)
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upload_stream_url_input")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Song Title") },
                    placeholder = { Text("e.g., Midnight Cloud Drive") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_song_title_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = artist,
                        onValueChange = { artist = it },
                        label = { Text("Artist") },
                        placeholder = { Text("Your Artist Name") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("upload_song_artist_input")
                    )
                    OutlinedTextField(
                        value = album,
                        onValueChange = { album = it },
                        label = { Text("Album") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Genre",
                    style = MaterialTheme.typography.labelLarge,
                    color = VbeatTextSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Electronic", "Synthwave", "Lo-Fi", "Pop", "Hip-Hop", "Ambient")) { g ->
                        FilterChip(
                            selected = genre == g,
                            onClick = { genre = g },
                            label = { Text(g) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Cover Artwork Style",
                    style = MaterialTheme.typography.labelLarge,
                    color = VbeatTextSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        listOf(
                            "electronic" to "Chrome 3D",
                            "synthwave" to "Neon Horizon",
                            "lofi" to "Midnight Vinyl",
                            "stage" to "Arena Lasers"
                        )
                    ) { (type, label) ->
                        FilterChip(
                            selected = coverType == type,
                            onClick = { coverType = type },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = lyrics,
                    onValueChange = { lyrics = it },
                    label = { Text("Lyrics or Track Notes (Optional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        val effectiveTitle = title.trim().ifEmpty { "Cloud Track ${System.currentTimeMillis() % 1000}" }
                        val effectiveArtist = artist.trim().ifEmpty { "Vbeat Creator" }
                        if (uploadMode == "FILE" && selectedUri != null) {
                            onUploadLocalFile(
                                selectedUri!!,
                                effectiveTitle,
                                effectiveArtist,
                                album,
                                genre,
                                coverType,
                                lyrics
                            )
                        } else {
                            onUploadOnlineOrStudio(
                                effectiveTitle,
                                effectiveArtist,
                                album,
                                genre,
                                if (uploadMode == "URL") streamUrl else "vbeat://synth/$coverType",
                                coverType,
                                lyrics,
                                uploadMode != "URL"
                            )
                        }
                    },
                    enabled = !isUploading,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VbeatEmerald,
                        contentColor = Color(0xFF041208)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("confirm_upload_song_button")
                ) {
                    if (isUploading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color(0xFF041208),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Uploading to Cloud Storage...")
                    } else {
                        Icon(Icons.Default.CloudUpload, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Upload & Sync Across All Devices",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CreatePlaylistDialog(
    songs: List<Song>,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, List<String>, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var dayLabel by remember { mutableStateOf("Everyday Rotation") }
    var coverType by remember { mutableStateOf("synthwave") }
    var isDailyMix by remember { mutableStateOf(true) }
    val selectedSongIds = remember {
        mutableStateListOf<String>().apply {
            addAll(songs.take(3).map { it.id })
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = VbeatSurfaceDark,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .border(1.dp, VbeatEmerald.copy(alpha = 0.4f), RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PlaylistAdd,
                            contentDescription = null,
                            tint = VbeatEmerald
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "New Daily Cloud Playlist",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = VbeatTextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist Name") },
                    placeholder = { Text("e.g., Morning Energy Mix") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_name_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description / Vibe") },
                    placeholder = { Text("Daily cloud playlist synced across all devices") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Daily Schedule Tag",
                    style = MaterialTheme.typography.labelLarge,
                    color = VbeatTextSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        listOf(
                            "Everyday Rotation",
                            "Today's Mix",
                            "Morning Boost",
                            "Late Night",
                            "Weekend Party",
                            "Focus & Code"
                        )
                    ) { tag ->
                        FilterChip(
                            selected = dayLabel == tag,
                            onClick = { dayLabel = tag },
                            label = { Text(tag) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Playlist Cover Artwork",
                    style = MaterialTheme.typography.labelLarge,
                    color = VbeatTextSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        listOf(
                            "synthwave" to "Synthwave",
                            "electronic" to "Electronic",
                            "lofi" to "Lo-Fi",
                            "stage" to "Live Stage"
                        )
                    ) { (type, label) ->
                        FilterChip(
                            selected = coverType == type,
                            onClick = { coverType = type },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Pin to Daily Mixes on Home",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Show in your everyday featured carousel",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VbeatTextSecondary
                        )
                    }
                    Switch(
                        checked = isDailyMix,
                        onCheckedChange = { isDailyMix = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = VbeatEmerald)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Select Songs (${selectedSongIds.size} selected)",
                    style = MaterialTheme.typography.labelLarge,
                    color = VbeatEmerald
                )
                Spacer(modifier = Modifier.height(6.dp))

                songs.forEach { song ->
                    val checked = selectedSongIds.contains(song.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (checked) selectedSongIds.remove(song.id)
                                else selectedSongIds.add(song.id)
                            }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                if (checked) selectedSongIds.remove(song.id)
                                else selectedSongIds.add(song.id)
                            },
                            colors = CheckboxDefaults.colors(checkedColor = VbeatEmerald)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = "${song.artist} • ${song.genre}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VbeatTextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        onCreate(
                            name.trim().ifEmpty { "Daily Mix" },
                            description.trim().ifEmpty { "Synced daily playlist" },
                            dayLabel,
                            coverType,
                            selectedSongIds.toList(),
                            isDailyMix
                        )
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VbeatEmerald,
                        contentColor = Color(0xFF041208)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_create_playlist_button")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Save Playlist to Cloud",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun AddSongToPlaylistDialog(
    song: Song,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onToggleSongInPlaylist: (Playlist, String) -> Unit,
    onCreateNewPlaylist: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = VbeatSurfaceDark,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, VbeatEmerald.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Add \"${song.title}\" to Playlist",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (playlists.isEmpty()) {
                    Text(
                        text = "No playlists yet. Create your first daily playlist!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VbeatTextSecondary
                    )
                } else {
                    playlists.forEach { playlist ->
                        val isInPlaylist = playlist.songIds.contains(song.id)
                        Surface(
                            color = if (isInPlaylist) VbeatEmerald.copy(alpha = 0.16f) else VbeatSurfaceElevated,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { onToggleSongInPlaylist(playlist, song.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CoverArtwork(
                                    coverType = playlist.coverType,
                                    modifier = Modifier.size(40.dp),
                                    cornerRadius = 8.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = playlist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${playlist.songIds.size} tracks • ${playlist.dayLabel}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = VbeatTextSecondary
                                    )
                                }
                                if (isInPlaylist) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Included",
                                        tint = VbeatEmerald
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onCreateNewPlaylist) {
                        Text("+ New Playlist", color = VbeatEmerald)
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Done", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun PlaylistDetailModal(
    playlist: Playlist,
    allSongs: List<Song>,
    currentSong: Song?,
    isPlaying: Boolean,
    onClose: () -> Unit,
    onPlayPlaylist: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onToggleLike: (Song) -> Unit,
    onRemoveFromPlaylist: (Song) -> Unit,
    onDeletePlaylist: () -> Unit
) {
    BackHandler { onClose() }
    val playlistSongs = playlist.songIds.mapNotNull { id -> allSongs.find { it.id == id } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VbeatObsidian)
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onClose) {
                    Text("← Back", color = Color.White, style = MaterialTheme.typography.titleMedium)
                }
                IconButton(onClick = {
                    onDeletePlaylist()
                    onClose()
                }) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete playlist",
                        tint = VbeatRose
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                CoverArtwork(
                    coverType = playlist.coverType,
                    modifier = Modifier.size(110.dp),
                    cornerRadius = 20.dp
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        color = VbeatEmerald.copy(alpha = 0.18f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = playlist.dayLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = VbeatEmerald,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = playlist.description.ifBlank { "Cloud-synced playlist" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = VbeatTextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${playlistSongs.size} songs • Online Cloud Sync",
                        style = MaterialTheme.typography.labelSmall,
                        color = VbeatCyan
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onPlayPlaylist,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VbeatEmerald,
                    contentColor = Color(0xFF041208)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Play Entire Playlist", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (playlistSongs.isEmpty()) {
                Surface(
                    color = VbeatSurfaceElevated,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No songs in this playlist yet. Tap the '+' icon on any song in your library to add it here!",
                        style = MaterialTheme.typography.bodyLarge,
                        color = VbeatTextSecondary,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    playlistSongs.forEach { song ->
                        SongRowItem(
                            song = song,
                            isCurrentSong = currentSong?.id == song.id,
                            isPlaying = isPlaying,
                            onPlayClick = { onPlaySong(song) },
                            onLikeClick = { onToggleLike(song) },
                            onAddToPlaylistClick = { onRemoveFromPlaylist(song) }
                        )
                    }
                }
            }
        }
    }
}
