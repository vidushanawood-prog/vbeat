package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.EqualizerPreset
import com.example.data.model.RepeatMode
import com.example.data.model.Song
import com.example.ui.theme.VbeatCardGlass
import com.example.ui.theme.VbeatCyan
import com.example.ui.theme.VbeatEmerald
import com.example.ui.theme.VbeatObsidian
import com.example.ui.theme.VbeatRose
import com.example.ui.theme.VbeatSurfaceElevated
import com.example.ui.theme.VbeatTextSecondary
import com.example.ui.theme.VbeatViolet
import java.util.Locale

@Composable
fun CoverArtwork(
    coverType: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp
) {
    val drawableRes = when (coverType.lowercase(Locale.ROOT)) {
        "lofi", "ambient", "chill" -> R.drawable.img_cover_lofi_1794502016313
        "synthwave", "pop", "retro" -> R.drawable.img_cover_synthwave_1794502015641
        "stage", "live", "rock", "workout" -> R.drawable.img_hero_stage_1794502013383
        else -> R.drawable.img_cover_electronic_1794502014528
    }

    Image(
        painter = painterResource(id = drawableRes),
        contentDescription = "Cover artwork",
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(RoundedCornerShape(cornerRadius))
    )
}

@Composable
fun AnimatedEqualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = VbeatEmerald
) {
    val infiniteTransition = rememberInfiniteTransition(label = "eq")
    val bar1 by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = if (isPlaying) 0.95f else 0.25f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), AnimRepeatMode.Reverse),
        label = "b1"
    )
    val bar2 by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = if (isPlaying) 1.0f else 0.3f,
        animationSpec = infiniteRepeatable(tween(310, easing = FastOutSlowInEasing), AnimRepeatMode.Reverse),
        label = "b2"
    )
    val bar3 by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = if (isPlaying) 0.85f else 0.2f,
        animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), AnimRepeatMode.Reverse),
        label = "b3"
    )

    Row(
        modifier = modifier
            .width(18.dp)
            .height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(bar1, bar2, bar3).forEach { fraction ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(if (isPlaying) fraction else 0.25f)
                    .clip(RoundedCornerShape(2.dp))
                    .background(tint)
            )
        }
    }
}

@Composable
fun SongRowItem(
    song: Song,
    isCurrentSong: Boolean,
    isPlaying: Boolean,
    onPlayClick: () -> Unit,
    onLikeClick: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onDeleteClick: (() -> Unit)? = null
) {
    Surface(
        color = if (isCurrentSong) VbeatEmerald.copy(alpha = 0.14f) else VbeatSurfaceElevated.copy(alpha = 0.65f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (isCurrentSong) VbeatEmerald.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.05f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onPlayClick() }
            .testTag("song_row_${song.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.Center) {
                CoverArtwork(
                    coverType = song.coverType,
                    modifier = Modifier.size(54.dp),
                    cornerRadius = 12.dp
                )
                if (isCurrentSong) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedEqualizerBars(isPlaying = isPlaying)
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isCurrentSong) VbeatEmerald else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (song.isUploadedByUser) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = VbeatCyan.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "CLOUD",
                                style = MaterialTheme.typography.labelSmall,
                                color = VbeatCyan,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "${song.artist} • ${song.genre} • ${formatSeconds(song.durationSec)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VbeatTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onLikeClick,
                modifier = Modifier.testTag("like_song_${song.id}")
            ) {
                Icon(
                    imageVector = if (song.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favorite track",
                    tint = if (song.isLiked) VbeatEmerald else VbeatTextSecondary
                )
            }

            IconButton(
                onClick = onAddToPlaylistClick,
                modifier = Modifier.testTag("add_to_playlist_${song.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.AddCircleOutline,
                    contentDescription = "Add to playlist",
                    tint = VbeatTextSecondary
                )
            }

            if (onDeleteClick != null && song.isUploadedByUser) {
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("delete_song_${song.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete from cloud",
                        tint = VbeatRose.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    song: Song,
    isPlaying: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onOpenFullPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = if (durationMs > 0L) {
        (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        color = VbeatCardGlass,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .border(1.dp, VbeatEmerald.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .clickable { onOpenFullPlayer() }
            .testTag("mini_player_bar")
    ) {
        Column {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverArtwork(
                    coverType = song.coverType,
                    modifier = Modifier.size(46.dp),
                    cornerRadius = 10.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedEqualizerBars(isPlaying = isPlaying)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${song.artist} • Cloud Synced",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VbeatTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_player_play_pause")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier.testTag("mini_player_next")
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Skip Next",
                        tint = Color.White
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                color = VbeatEmerald,
                trackColor = Color.White.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
            )
        }
    }
}

@Composable
fun FullNowPlayingScreen(
    song: Song,
    isPlaying: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    isShuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    equalizerPreset: EqualizerPreset,
    customEqBands: List<Float>,
    sleepTimerMinutes: Int?,
    volume: Float,
    queue: List<Song>,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: () -> Unit,
    onSelectEqPreset: (EqualizerPreset) -> Unit,
    onUpdateEqBand: (Int, Float) -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onSetVolume: (Float) -> Unit,
    onPlayFromQueue: (Song) -> Unit
) {
    BackHandler { onClose() }

    var activePanel by remember { mutableStateOf("PLAYER") } // PLAYER, LYRICS, EQ, QUEUE

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF132A20),
                        VbeatObsidian,
                        VbeatObsidian
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_full_player")
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Minimize player",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "PLAYING FROM VBEAT CLOUD",
                        style = MaterialTheme.typography.labelSmall,
                        color = VbeatEmerald
                    )
                    Text(
                        text = song.album,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    color = VbeatEmerald.copy(alpha = 0.16f),
                    shape = CircleShape
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = VbeatEmerald,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "ONLINE",
                            style = MaterialTheme.typography.labelSmall,
                            color = VbeatEmerald
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Mode switcher pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "PLAYER" to "Artwork",
                    "LYRICS" to "Lyrics",
                    "EQ" to "Equalizer",
                    "QUEUE" to "Queue (${queue.size})"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = activePanel == key,
                        onClick = { activePanel = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VbeatEmerald,
                            selectedLabelColor = Color(0xFF041208)
                        ),
                        modifier = Modifier.testTag("player_tab_$key")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (activePanel) {
                "LYRICS" -> {
                    Surface(
                        color = VbeatCardGlass,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Lyrics,
                                    contentDescription = null,
                                    tint = VbeatEmerald
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Cloud Synced Lyrics & Studio Notes",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = VbeatEmerald
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = song.lyrics.ifBlank {
                                    "Instrumental Cloud Stream\nSynced in real time across your Vbeat devices."
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                        }
                    }
                }
                "EQ" -> {
                    Surface(
                        color = VbeatCardGlass,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Equalizer,
                                    contentDescription = null,
                                    tint = VbeatEmerald
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Vbeat 5-Band Acoustic Equalizer",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(EqualizerPreset.entries) { preset ->
                                    FilterChip(
                                        selected = equalizerPreset == preset,
                                        onClick = { onSelectEqPreset(preset) },
                                        label = { Text(preset.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = VbeatCyan,
                                            selectedLabelColor = Color(0xFF002026)
                                        )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            val bandLabels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
                            customEqBands.forEachIndexed { idx, level ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = bandLabels.getOrElse(idx) { "Band" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VbeatTextSecondary,
                                        modifier = Modifier.width(52.dp)
                                    )
                                    Slider(
                                        value = level,
                                        onValueChange = { onUpdateEqBand(idx, it) },
                                        colors = SliderDefaults.colors(
                                            thumbColor = VbeatEmerald,
                                            activeTrackColor = VbeatEmerald
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
                "QUEUE" -> {
                    Surface(
                        color = VbeatCardGlass,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.QueueMusic,
                                    contentDescription = null,
                                    tint = VbeatEmerald
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Up Next in Cloud Queue",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                            queue.forEach { queuedSong ->
                                val isCurrent = queuedSong.id == song.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isCurrent) VbeatEmerald.copy(alpha = 0.16f) else Color.Transparent
                                        )
                                        .clickable { onPlayFromQueue(queuedSong) }
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CoverArtwork(
                                        coverType = queuedSong.coverType,
                                        modifier = Modifier.size(40.dp),
                                        cornerRadius = 8.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = queuedSong.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (isCurrent) VbeatEmerald else Color.White,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = queuedSong.artist,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = VbeatTextSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CoverArtwork(
                            coverType = song.coverType,
                            modifier = Modifier
                                .size(265.dp)
                                .border(2.dp, VbeatEmerald.copy(alpha = 0.4f), RoundedCornerShape(28.dp)),
                            cornerRadius = 28.dp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Track title & Favorite
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${song.artist} • ${song.genre}",
                        style = MaterialTheme.typography.titleMedium,
                        color = VbeatTextSecondary
                    )
                }
                IconButton(onClick = onToggleLike) {
                    Icon(
                        imageVector = if (song.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Like track",
                        tint = if (song.isLiked) VbeatEmerald else Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Seek slider
            val totalDur = durationMs.coerceAtLeast(1000L)
            Slider(
                value = currentPositionMs.toFloat().coerceIn(0f, totalDur.toFloat()),
                onValueChange = { onSeekTo(it.toLong()) },
                valueRange = 0f..totalDur.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = VbeatEmerald,
                    activeTrackColor = VbeatEmerald,
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatSeconds(currentPositionMs / 1000L),
                    style = MaterialTheme.typography.labelSmall,
                    color = VbeatTextSecondary
                )
                Text(
                    text = formatSeconds(totalDur / 1000L),
                    style = MaterialTheme.typography.labelSmall,
                    color = VbeatTextSecondary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Primary transport controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleShuffle,
                    modifier = Modifier.testTag("player_shuffle_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (isShuffleEnabled) VbeatEmerald else VbeatTextSecondary,
                        modifier = Modifier.size(26.dp)
                    )
                }

                IconButton(
                    onClick = onSkipPrevious,
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = VbeatEmerald,
                    modifier = Modifier
                        .size(72.dp)
                        .clickable { onTogglePlayPause() }
                        .testTag("full_player_play_pause")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color(0xFF041208),
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }

                IconButton(
                    onClick = onCycleRepeat,
                    modifier = Modifier.testTag("player_repeat_button")
                ) {
                    Icon(
                        imageVector = if (repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeatMode != RepeatMode.OFF) VbeatEmerald else VbeatTextSecondary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Volume & Sleep timer bar
            Surface(
                color = VbeatSurfaceElevated,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = "Volume",
                            tint = VbeatTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Slider(
                            value = volume,
                            onValueChange = onSetVolume,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = VbeatEmerald
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Bedtime,
                                contentDescription = null,
                                tint = VbeatViolet,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (sleepTimerMinutes != null) "Sleep Timer: ${sleepTimerMinutes}m" else "Sleep Timer",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(null to "Off", 15 to "15m", 30 to "30m", 60 to "60m").forEach { (mins, label) ->
                                FilterChip(
                                    selected = sleepTimerMinutes == mins,
                                    onClick = { onSetSleepTimer(mins) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun formatSeconds(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val mins = safe / 60L
    val secs = safe % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}
