package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.Playlist
import com.example.data.model.Song
import com.example.data.repository.VbeatRepository
import com.example.ui.auth.signOutVbeat
import com.example.ui.components.AddSongToPlaylistDialog
import com.example.ui.components.CoverArtwork
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.FullNowPlayingScreen
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.PlaylistDetailModal
import com.example.ui.components.SongRowItem
import com.example.ui.components.UploadSongDialog
import com.example.ui.theme.VbeatCardGlass
import com.example.ui.theme.VbeatCyan
import com.example.ui.theme.VbeatEmerald
import com.example.ui.theme.VbeatObsidian
import com.example.ui.theme.VbeatSurfaceDark
import com.example.ui.theme.VbeatSurfaceElevated
import com.example.ui.theme.VbeatTextSecondary
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.VbeatViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class VbeatTab(val label: String) {
    HOME("Home"),
    SEARCH("Explore"),
    PLAYLISTS("Playlists"),
    CLOUD_STORAGE("Cloud Drive")
}

@Composable
fun VbeatMainScreen(
    currentUserId: String
) {
    val viewModel: VbeatViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                VbeatViewModel(
                    repository = VbeatRepository(db),
                    currentUserId = currentUserId,
                    appContext = app.applicationContext
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val userEmail = Firebase.auth.currentUser?.email ?: "Online Vbeat Member"
    val userDisplayName = Firebase.auth.currentUser?.displayName ?: userEmail.substringBefore("@")

    val songsState by viewModel.songsState.collectAsStateWithLifecycle()
    val playlistsState by viewModel.playlistsState.collectAsStateWithLifecycle()
    val currentSong by viewModel.currentSong.collectAsStateWithLifecycle()
    val queue by viewModel.queue.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val currentPositionMs by viewModel.currentPositionMs.collectAsStateWithLifecycle()
    val durationMs by viewModel.durationMs.collectAsStateWithLifecycle()
    val isShuffleEnabled by viewModel.isShuffleEnabled.collectAsStateWithLifecycle()
    val repeatMode by viewModel.repeatMode.collectAsStateWithLifecycle()
    val equalizerPreset by viewModel.equalizerPreset.collectAsStateWithLifecycle()
    val customEqBands by viewModel.customEqBands.collectAsStateWithLifecycle()
    val sleepTimerMinutes by viewModel.sleepTimerMinutes.collectAsStateWithLifecycle()
    val volume by viewModel.volume.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedGenre by viewModel.selectedGenre.collectAsStateWithLifecycle()
    val isUploading by viewModel.isUploading.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(VbeatTab.HOME) }
    var isFullPlayerOpen by rememberSaveable { mutableStateOf(false) }
    var showUploadDialog by rememberSaveable { mutableStateOf(false) }
    var showCreatePlaylistDialog by rememberSaveable { mutableStateOf(false) }
    var songToAddToPlaylist by remember { mutableStateOf<Song?>(null) }
    var selectedPlaylistForDetail by remember { mutableStateOf<Playlist?>(null) }

    if (currentTab != VbeatTab.HOME && !isFullPlayerOpen && selectedPlaylistForDetail == null) {
        BackHandler {
            currentTab = VbeatTab.HOME
        }
    }

    val songs = (songsState as? UiState.Success)?.data.orEmpty()
    val playlists = (playlistsState as? UiState.Success)?.data.orEmpty()

    if (isFullPlayerOpen && currentSong != null) {
        FullNowPlayingScreen(
            song = currentSong!!,
            isPlaying = isPlaying,
            currentPositionMs = currentPositionMs,
            durationMs = durationMs,
            isShuffleEnabled = isShuffleEnabled,
            repeatMode = repeatMode,
            equalizerPreset = equalizerPreset,
            customEqBands = customEqBands,
            sleepTimerMinutes = sleepTimerMinutes,
            volume = volume,
            queue = queue,
            onClose = { isFullPlayerOpen = false },
            onTogglePlayPause = { viewModel.togglePlayPause() },
            onSkipNext = { viewModel.skipNext() },
            onSkipPrevious = { viewModel.skipPrevious() },
            onSeekTo = { viewModel.seekTo(it) },
            onToggleShuffle = { viewModel.toggleShuffle() },
            onCycleRepeat = { viewModel.cycleRepeatMode() },
            onToggleLike = { viewModel.toggleLike(currentSong!!) },
            onSelectEqPreset = { viewModel.selectEqualizerPreset(it) },
            onUpdateEqBand = { idx, v -> viewModel.updateCustomEqBand(idx, v) },
            onSetSleepTimer = { viewModel.setSleepTimer(it) },
            onSetVolume = { viewModel.setVolume(it) },
            onPlayFromQueue = { viewModel.playSong(it) }
        )
        return
    }

    if (selectedPlaylistForDetail != null) {
        val freshPlaylist = playlists.find { it.id == selectedPlaylistForDetail?.id } ?: selectedPlaylistForDetail!!
        PlaylistDetailModal(
            playlist = freshPlaylist,
            allSongs = songs,
            currentSong = currentSong,
            isPlaying = isPlaying,
            onClose = { selectedPlaylistForDetail = null },
            onPlayPlaylist = { viewModel.playPlaylist(freshPlaylist, songs) },
            onPlaySong = { viewModel.playSong(it, songs) },
            onToggleLike = { viewModel.toggleLike(it) },
            onRemoveFromPlaylist = { viewModel.toggleSongInPlaylist(freshPlaylist, it.id) },
            onDeletePlaylist = { viewModel.deletePlaylist(freshPlaylist) }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedScreen = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = VbeatObsidian,
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showUploadDialog = true },
                    containerColor = VbeatEmerald,
                    contentColor = Color(0xFF041208),
                    shape = CircleShape,
                    modifier = Modifier.testTag("fab_upload_song")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = "Upload Song")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Upload Song",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            bottomBar = {
                Column {
                    if (currentSong != null) {
                        MiniPlayerBar(
                            song = currentSong!!,
                            isPlaying = isPlaying,
                            currentPositionMs = currentPositionMs,
                            durationMs = durationMs,
                            onTogglePlayPause = { viewModel.togglePlayPause() },
                            onSkipNext = { viewModel.skipNext() },
                            onOpenFullPlayer = { isFullPlayerOpen = true }
                        )
                    }
                    if (!isExpandedScreen) {
                        NavigationBar(
                            containerColor = VbeatSurfaceDark,
                            tonalElevation = 8.dp
                        ) {
                            VbeatTab.entries.forEach { tab ->
                                val icon = when (tab) {
                                    VbeatTab.HOME -> Icons.Default.Home
                                    VbeatTab.SEARCH -> Icons.Default.Search
                                    VbeatTab.PLAYLISTS -> Icons.Default.QueueMusic
                                    VbeatTab.CLOUD_STORAGE -> Icons.Default.LibraryMusic
                                }
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF041208),
                                        selectedTextColor = VbeatEmerald,
                                        indicatorColor = VbeatEmerald,
                                        unselectedIconColor = VbeatTextSecondary,
                                        unselectedTextColor = VbeatTextSecondary
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.name}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpandedScreen) {
                    NavigationRail(
                        containerColor = VbeatSurfaceDark,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        VbeatTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                VbeatTab.HOME -> Icons.Default.Home
                                VbeatTab.SEARCH -> Icons.Default.Search
                                VbeatTab.PLAYLISTS -> Icons.Default.QueueMusic
                                VbeatTab.CLOUD_STORAGE -> Icons.Default.LibraryMusic
                            }
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = { Icon(icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_tab_${tab.name}")
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    // Top bar with Cloud Status and Sign Out
                    TopHeaderBar(
                        userDisplayName = userDisplayName,
                        songCount = songs.size,
                        onOpenCreatePlaylist = { showCreatePlaylistDialog = true },
                        onSignOut = {
                            signOutVbeat(credentialManager, scope)
                        }
                    )

                    AnimatedVisibility(visible = bannerMessage != null) {
                        bannerMessage?.let { msg ->
                            Surface(
                                color = VbeatEmerald.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .clickable { viewModel.clearBannerMessage() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = VbeatEmerald,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "Dismiss",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    when (currentTab) {
                        VbeatTab.HOME -> HomeTabContent(
                            songs = songs,
                            playlists = playlists,
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            onPlaySong = { viewModel.playSong(it, songs) },
                            onPlayPlaylist = { selectedPlaylistForDetail = it },
                            onLikeSong = { viewModel.toggleLike(it) },
                            onAddToPlaylist = { songToAddToPlaylist = it },
                            onOpenUpload = { showUploadDialog = true },
                            onOpenCreatePlaylist = { showCreatePlaylistDialog = true },
                            onShuffleAll = {
                                if (songs.isNotEmpty()) {
                                    val shuffled = songs.shuffled()
                                    viewModel.playSong(shuffled.first(), shuffled)
                                }
                            }
                        )
                        VbeatTab.SEARCH -> ExploreSearchTabContent(
                            songs = songs,
                            searchQuery = searchQuery,
                            selectedGenre = selectedGenre,
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            onUpdateQuery = { viewModel.updateSearchQuery(it) },
                            onSelectGenre = { viewModel.selectGenre(it) },
                            onPlaySong = { viewModel.playSong(it, songs) },
                            onLikeSong = { viewModel.toggleLike(it) },
                            onAddToPlaylist = { songToAddToPlaylist = it }
                        )
                        VbeatTab.PLAYLISTS -> PlaylistsTabContent(
                            playlists = playlists,
                            songs = songs,
                            onOpenPlaylist = { selectedPlaylistForDetail = it },
                            onPlayPlaylist = { viewModel.playPlaylist(it, songs) },
                            onCreatePlaylist = { showCreatePlaylistDialog = true },
                            onDeletePlaylist = { viewModel.deletePlaylist(it) }
                        )
                        VbeatTab.CLOUD_STORAGE -> CloudStorageTabContent(
                            songs = songs,
                            userEmail = userEmail,
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            onOpenUpload = { showUploadDialog = true },
                            onPlaySong = { viewModel.playSong(it, songs) },
                            onLikeSong = { viewModel.toggleLike(it) },
                            onAddToPlaylist = { songToAddToPlaylist = it },
                            onDeleteSong = { viewModel.deleteSong(it) },
                            onRestoreCatalog = { viewModel.restoreStarterCatalog() }
                        )
                    }
                }
            }
        }
    }

    if (showUploadDialog) {
        UploadSongDialog(
            isUploading = isUploading,
            onDismiss = { showUploadDialog = false },
            onUploadLocalFile = { uri, title, artist, album, genre, cover, lyr ->
                viewModel.uploadAudioFileFromDevice(uri, title, artist, album, genre, cover, lyr)
                showUploadDialog = false
            },
            onUploadOnlineOrStudio = { title, artist, album, genre, url, cover, lyr, synth ->
                viewModel.uploadOnlineStreamOrStudioSong(title, artist, album, genre, url, cover, lyr, synth)
                showUploadDialog = false
            }
        )
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            songs = songs,
            onDismiss = { showCreatePlaylistDialog = false },
            onCreate = { name, desc, day, cover, ids, daily ->
                viewModel.createPlaylist(name, desc, day, cover, ids, daily)
                showCreatePlaylistDialog = false
            }
        )
    }

    if (songToAddToPlaylist != null) {
        AddSongToPlaylistDialog(
            song = songToAddToPlaylist!!,
            playlists = playlists,
            onDismiss = { songToAddToPlaylist = null },
            onToggleSongInPlaylist = { pl, sId -> viewModel.toggleSongInPlaylist(pl, sId) },
            onCreateNewPlaylist = {
                songToAddToPlaylist = null
                showCreatePlaylistDialog = true
            }
        )
    }
}

@Composable
private fun TopHeaderBar(
    userDisplayName: String,
    songCount: Int,
    onOpenCreatePlaylist: () -> Unit,
    onSignOut: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.ic_vbeat_logo_1794502011091),
                contentDescription = "Vbeat Logo",
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Vbeat",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = VbeatEmerald.copy(alpha = 0.16f),
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudDone,
                                contentDescription = null,
                                tint = VbeatEmerald,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "CLOUD SYNCED ($songCount)",
                                style = MaterialTheme.typography.labelSmall,
                                color = VbeatEmerald
                            )
                        }
                    }
                }
                Text(
                    text = "Welcome back, $userDisplayName",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VbeatTextSecondary
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onOpenCreatePlaylist,
                modifier = Modifier.testTag("top_create_playlist_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "New Daily Playlist",
                    tint = VbeatEmerald
                )
            }
            IconButton(
                onClick = onSignOut,
                modifier = Modifier.testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Sign Out",
                    tint = VbeatTextSecondary
                )
            }
        }
    }
}

@Composable
private fun HomeTabContent(
    songs: List<Song>,
    playlists: List<Playlist>,
    currentSong: Song?,
    isPlaying: Boolean,
    onPlaySong: (Song) -> Unit,
    onPlayPlaylist: (Playlist) -> Unit,
    onLikeSong: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onOpenUpload: () -> Unit,
    onOpenCreatePlaylist: () -> Unit,
    onShuffleAll: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(195.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, VbeatEmerald.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_stage_1794502013383),
                    contentDescription = "Vbeat Live Cloud Stage",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xEE090B10),
                                    Color(0xAA090B10),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Surface(
                            color = VbeatEmerald,
                            shape = CircleShape
                        ) {
                            Text(
                                text = "UNIVERSAL CLOUD ACCESS",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF041208),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Your Music Everywhere",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Upload tracks & add daily playlists synced across every device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VbeatTextSecondary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onShuffleAll,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VbeatEmerald,
                                contentColor = Color(0xFF041208)
                            ),
                            modifier = Modifier.testTag("hero_shuffle_play_button")
                        ) {
                            Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Shuffle Stream", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onOpenUpload,
                            shape = CircleShape,
                            modifier = Modifier.testTag("hero_upload_button")
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upload Song", color = Color.White)
                        }
                    }
                }
            }
        }

        // Quick 2-column Spotify-style grid
        item {
            val quickPicks = songs.take(4)
            if (quickPicks.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    quickPicks.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { song ->
                                Surface(
                                    color = VbeatSurfaceElevated,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(58.dp)
                                        .clickable { onPlaySong(song) }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CoverArtwork(
                                            coverType = song.coverType,
                                            modifier = Modifier.size(58.dp),
                                            cornerRadius = 12.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = song.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 8.dp)
                                        )
                                    }
                                }
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Daily Mixes & Cloud Playlists Carousel
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Everyday Cloud Playlists",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = "Curated daily rotations synced to your account",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VbeatTextSecondary
                    )
                }
                OutlinedButton(
                    onClick = onOpenCreatePlaylist,
                    shape = CircleShape,
                    modifier = Modifier.testTag("home_add_playlist_button")
                ) {
                    Text("+ Add Playlist", color = VbeatEmerald)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(playlists, key = { it.id }) { playlist ->
                    Surface(
                        color = VbeatSurfaceElevated,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .width(168.dp)
                            .clickable { onPlayPlaylist(playlist) }
                            .testTag("playlist_card_${playlist.id}")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Box {
                                CoverArtwork(
                                    coverType = playlist.coverType,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(136.dp),
                                    cornerRadius = 14.dp
                                )
                                Surface(
                                    color = VbeatObsidian.copy(alpha = 0.8f),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = playlist.dayLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VbeatEmerald,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = playlist.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${playlist.songIds.size} songs • Online",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VbeatTextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // All Cloud Songs Section
        item {
            Text(
                text = "Online Streaming & Uploaded Tracks",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
            Text(
                text = "Tap any song to stream instantly or add to your daily playlists",
                style = MaterialTheme.typography.bodyMedium,
                color = VbeatTextSecondary
            )
        }

        items(songs, key = { it.id }) { song ->
            SongRowItem(
                song = song,
                isCurrentSong = currentSong?.id == song.id,
                isPlaying = isPlaying,
                onPlayClick = { onPlaySong(song) },
                onLikeClick = { onLikeSong(song) },
                onAddToPlaylistClick = { onAddToPlaylist(song) }
            )
        }
    }
}

@Composable
private fun ExploreSearchTabContent(
    songs: List<Song>,
    searchQuery: String,
    selectedGenre: String,
    currentSong: Song?,
    isPlaying: Boolean,
    onUpdateQuery: (String) -> Unit,
    onSelectGenre: (String) -> Unit,
    onPlaySong: (Song) -> Unit,
    onLikeSong: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit
) {
    val genres = listOf("All", "Liked", "Cloud Uploads", "Synthwave", "Electronic", "Lo-Fi", "Ambient", "Pop", "Hip-Hop")
    val filteredSongs = songs.filter { song ->
        val matchesQuery = searchQuery.isBlank() ||
            song.title.contains(searchQuery, ignoreCase = true) ||
            song.artist.contains(searchQuery, ignoreCase = true) ||
            song.album.contains(searchQuery, ignoreCase = true)
        val matchesGenre = when (selectedGenre) {
            "All" -> true
            "Liked" -> song.isLiked
            "Cloud Uploads" -> song.isUploadedByUser
            else -> song.genre.equals(selectedGenre, ignoreCase = true)
        }
        matchesQuery && matchesGenre
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onUpdateQuery,
                label = { Text("Search songs, artists, albums, or cloud uploads") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = VbeatEmerald) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_songs_input")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(genres) { genre ->
                    FilterChip(
                        selected = selectedGenre == genre,
                        onClick = { onSelectGenre(genre) },
                        label = { Text(genre) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VbeatEmerald,
                            selectedLabelColor = Color(0xFF041208)
                        )
                    )
                }
            }
        }

        items(filteredSongs, key = { it.id }) { song ->
            SongRowItem(
                song = song,
                isCurrentSong = currentSong?.id == song.id,
                isPlaying = isPlaying,
                onPlayClick = { onPlaySong(song) },
                onLikeClick = { onLikeSong(song) },
                onAddToPlaylistClick = { onAddToPlaylist(song) }
            )
        }
    }
}

@Composable
private fun PlaylistsTabContent(
    playlists: List<Playlist>,
    songs: List<Song>,
    onOpenPlaylist: (Playlist) -> Unit,
    onPlayPlaylist: (Playlist) -> Unit,
    onCreatePlaylist: () -> Unit,
    onDeletePlaylist: (Playlist) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                color = VbeatCardGlass,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, VbeatEmerald.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Add Playlists Everyday",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Organize daily mixes, workouts, and cloud uploads — synced across all devices.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VbeatTextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = onCreatePlaylist,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VbeatEmerald,
                            contentColor = Color(0xFF041208)
                        ),
                        modifier = Modifier.testTag("playlists_tab_create_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Create", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        items(playlists, key = { it.id }) { playlist ->
            Surface(
                color = VbeatSurfaceElevated,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenPlaylist(playlist) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CoverArtwork(
                        coverType = playlist.coverType,
                        modifier = Modifier.size(68.dp),
                        cornerRadius = 14.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = playlist.dayLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = VbeatEmerald
                        )
                        Text(
                            text = playlist.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "${playlist.songIds.size} tracks • ${playlist.description.ifBlank { "Cloud Synced" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VbeatTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { onPlayPlaylist(playlist) },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(VbeatEmerald)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play Playlist",
                            tint = Color(0xFF041208)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudStorageTabContent(
    songs: List<Song>,
    userEmail: String,
    currentSong: Song?,
    isPlaying: Boolean,
    onOpenUpload: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onLikeSong: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onDeleteSong: (Song) -> Unit,
    onRestoreCatalog: () -> Unit
) {
    val uploadedSongs = songs.filter { it.isUploadedByUser }
    val likedSongs = songs.filter { it.isLiked }
    val totalBytes = songs.sumOf { it.fileSizeBytes.coerceAtLeast(350_000L) }
    val usedMb = totalBytes.toDouble() / (1024.0 * 1024.0)
    val quotaMb = 500.0
    val quotaProgress = (usedMb / quotaMb).toFloat().coerceIn(0.03f, 1f)

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                color = VbeatCardGlass,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, VbeatCyan.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = null,
                                tint = VbeatCyan,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Vbeat Personal Cloud Storage",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = "Account: $userEmail",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VbeatTextSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    LinearProgressIndicator(
                        progress = { quotaProgress },
                        color = VbeatCyan,
                        trackColor = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = String.format("%.1f MB synced • %d total tracks", usedMb, songs.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = VbeatCyan
                        )
                        Text(
                            text = "${uploadedSongs.size} user uploads • ${likedSongs.size} liked",
                            style = MaterialTheme.typography.labelLarge,
                            color = VbeatEmerald
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOpenUpload,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VbeatEmerald,
                                contentColor = Color(0xFF041208)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upload New Song", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onRestoreCatalog,
                            shape = CircleShape
                        ) {
                            Text("Sync Starter Tracks", color = Color.White)
                        }
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CloudUpload, contentDescription = null, tint = VbeatCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Your Uploaded Cloud Songs (${uploadedSongs.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }
        }

        if (uploadedSongs.isEmpty()) {
            item {
                Surface(
                    color = VbeatSurfaceElevated,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No custom uploads yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap 'Upload New Song' to pick an audio file from your device, synthesize a cloud studio track, or add a stream URL.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VbeatTextSecondary
                        )
                    }
                }
            }
        } else {
            items(uploadedSongs, key = { "upload_${it.id}" }) { song ->
                SongRowItem(
                    song = song,
                    isCurrentSong = currentSong?.id == song.id,
                    isPlaying = isPlaying,
                    onPlayClick = { onPlaySong(song) },
                    onLikeClick = { onLikeSong(song) },
                    onAddToPlaylistClick = { onAddToPlaylist(song) },
                    onDeleteClick = { onDeleteSong(song) }
                )
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Favorite, contentDescription = null, tint = VbeatEmerald)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Liked Songs in Cloud (${likedSongs.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }
        }

        items(likedSongs, key = { "liked_${it.id}" }) { song ->
            SongRowItem(
                song = song,
                isCurrentSong = currentSong?.id == song.id,
                isPlaying = isPlaying,
                onPlayClick = { onPlaySong(song) },
                onLikeClick = { onLikeSong(song) },
                onAddToPlaylistClick = { onAddToPlaylist(song) }
            )
        }
    }
}
