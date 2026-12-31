package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.VbeatAudioEngine
import com.example.data.model.EqualizerPreset
import com.example.data.model.Playlist
import com.example.data.model.RepeatMode
import com.example.data.model.Song
import com.example.data.repository.VbeatRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class VbeatViewModel(
    private val repository: VbeatRepository,
    private val currentUserId: String,
    private val appContext: Context
) : ViewModel() {

    private val audioEngine = VbeatAudioEngine(
        context = appContext,
        scope = viewModelScope,
        onTrackCompleted = { handleTrackEnded() }
    )

    val isPlaying: StateFlow<Boolean> = audioEngine.isPlaying
    val currentPositionMs: StateFlow<Long> = audioEngine.currentPositionMs
    val durationMs: StateFlow<Long> = audioEngine.durationMs
    val isBuffering: StateFlow<Boolean> = audioEngine.isBuffering
    val volume: StateFlow<Float> = audioEngine.volume

    val songsState: StateFlow<UiState<List<Song>>> = repository.observeSongs(currentUserId)
        .map<List<Song>, UiState<List<Song>>> { list ->
            val sorted = list.sortedByDescending { it.createdAt?.seconds ?: 0L }
            if (_currentSong.value == null && sorted.isNotEmpty()) {
                _currentSong.value = sorted.first()
                _queue.value = sorted
            } else if (_currentSong.value != null) {
                sorted.find { it.id == _currentSong.value?.id }?.let { updated ->
                    _currentSong.value = updated
                }
            }
            UiState.Success(sorted)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing songs", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load cloud library"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val playlistsState: StateFlow<UiState<List<Playlist>>> = repository.observePlaylists(currentUserId)
        .map<List<Playlist>, UiState<List<Playlist>>> { list ->
            val sorted = list.sortedByDescending { it.createdAt?.seconds ?: 0L }
            UiState.Success(sorted)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing playlists", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load playlists"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue: StateFlow<List<Song>> = _queue.asStateFlow()

    private val _isShuffleEnabled = MutableStateFlow(false)
    val isShuffleEnabled: StateFlow<Boolean> = _isShuffleEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(RepeatMode.OFF)
    val repeatMode: StateFlow<RepeatMode> = _repeatMode.asStateFlow()

    private val _equalizerPreset = MutableStateFlow(EqualizerPreset.BASS_BOOST)
    val equalizerPreset: StateFlow<EqualizerPreset> = _equalizerPreset.asStateFlow()

    private val _customEqBands = MutableStateFlow(EqualizerPreset.BASS_BOOST.bands)
    val customEqBands: StateFlow<List<Float>> = _customEqBands.asStateFlow()

    private val _sleepTimerMinutes = MutableStateFlow<Int?>(null)
    val sleepTimerMinutes: StateFlow<Int?> = _sleepTimerMinutes.asStateFlow()
    private var sleepTimerJob: Job? = null

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedGenre = MutableStateFlow("All")
    val selectedGenre: StateFlow<String> = _selectedGenre.asStateFlow()

    private val _isUploading = MutableStateFlow(false)
    val isUploading: StateFlow<Boolean> = _isUploading.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedStarterCatalog()
        }
    }

    fun clearBannerMessage() {
        _bannerMessage.value = null
    }

    fun showMessage(msg: String) {
        _bannerMessage.value = msg
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectGenre(genre: String) {
        _selectedGenre.value = genre
    }

    fun playSong(song: Song, customQueue: List<Song>? = null) {
        _currentSong.value = song
        if (customQueue != null && customQueue.isNotEmpty()) {
            _queue.value = if (_isShuffleEnabled.value) {
                listOf(song) + customQueue.filter { it.id != song.id }.shuffled()
            } else {
                customQueue
            }
        } else if (_queue.value.none { it.id == song.id }) {
            val allSongs = (songsState.value as? UiState.Success)?.data ?: listOf(song)
            _queue.value = allSongs
        }
        audioEngine.playSong(song)
        viewModelScope.launch {
            repository.incrementPlayCount(song)
        }
    }

    fun playPlaylist(playlist: Playlist, allSongs: List<Song>) {
        val playlistSongs = playlist.songIds.mapNotNull { id -> allSongs.find { it.id == id } }
        val targetList = playlistSongs.ifEmpty { allSongs }
        if (targetList.isNotEmpty()) {
            playSong(targetList.first(), targetList)
            showMessage("Playing ${playlist.name}")
        } else {
            showMessage("Playlist is empty — add songs first!")
        }
    }

    fun togglePlayPause() {
        val active = _currentSong.value
        if (active == null) {
            val allSongs = (songsState.value as? UiState.Success)?.data.orEmpty()
            if (allSongs.isNotEmpty()) {
                playSong(allSongs.first(), allSongs)
            }
            return
        }
        if (!isPlaying.value && currentPositionMs.value == 0L) {
            audioEngine.playSong(active)
        } else {
            audioEngine.togglePlayPause()
        }
    }

    fun skipNext() {
        val current = _currentSong.value ?: return
        val list = _queue.value.ifEmpty {
            (songsState.value as? UiState.Success)?.data.orEmpty()
        }
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == current.id }
        val nextIndex = if (idx < 0 || idx + 1 >= list.size) 0 else idx + 1
        playSong(list[nextIndex])
    }

    fun skipPrevious() {
        if (currentPositionMs.value > 4000L) {
            audioEngine.seekTo(0L)
            return
        }
        val current = _currentSong.value ?: return
        val list = _queue.value.ifEmpty {
            (songsState.value as? UiState.Success)?.data.orEmpty()
        }
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == current.id }
        val prevIndex = if (idx <= 0) list.lastIndex else idx - 1
        playSong(list[prevIndex])
    }

    private fun handleTrackEnded() {
        val current = _currentSong.value ?: return
        when (_repeatMode.value) {
            RepeatMode.ONE -> {
                audioEngine.playSong(current)
            }
            RepeatMode.ALL -> {
                skipNext()
            }
            RepeatMode.OFF -> {
                val list = _queue.value
                val idx = list.indexOfFirst { it.id == current.id }
                if (idx in 0 until list.lastIndex) {
                    playSong(list[idx + 1])
                }
            }
        }
    }

    fun seekTo(positionMs: Long) {
        audioEngine.seekTo(positionMs)
    }

    fun setVolume(volume: Float) {
        audioEngine.setVolume(volume)
    }

    fun toggleShuffle() {
        val nextState = !_isShuffleEnabled.value
        _isShuffleEnabled.value = nextState
        val current = _currentSong.value
        val baseSongs = (songsState.value as? UiState.Success)?.data.orEmpty()
        if (baseSongs.isNotEmpty()) {
            _queue.value = if (nextState) {
                val rest = baseSongs.filter { it.id != current?.id }.shuffled()
                if (current != null) listOf(current) + rest else rest
            } else {
                baseSongs
            }
        }
    }

    fun cycleRepeatMode() {
        _repeatMode.value = when (_repeatMode.value) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
    }

    fun selectEqualizerPreset(preset: EqualizerPreset) {
        _equalizerPreset.value = preset
        _customEqBands.value = preset.bands
    }

    fun updateCustomEqBand(index: Int, value: Float) {
        val mutable = _customEqBands.value.toMutableList()
        if (index in mutable.indices) {
            mutable[index] = value.coerceIn(0f, 1f)
            _customEqBands.value = mutable
        }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        _sleepTimerMinutes.value = minutes
        if (minutes != null && minutes > 0) {
            sleepTimerJob = viewModelScope.launch {
                delay(minutes * 60_000L)
                if (isPlaying.value) {
                    audioEngine.togglePlayPause()
                }
                _sleepTimerMinutes.value = null
                showMessage("Sleep timer paused playback")
            }
            showMessage("Sleep timer set for $minutes min")
        } else {
            showMessage("Sleep timer off")
        }
    }

    fun addToQueue(song: Song) {
        if (_queue.value.none { it.id == song.id }) {
            _queue.value = _queue.value + song
        }
        showMessage("Added \"${song.title}\" to queue")
    }

    fun toggleLike(song: Song) {
        viewModelScope.launch {
            repository.toggleLikeSong(song)
                .onFailure { showMessage("Could not update favorite: ${it.localizedMessage}") }
        }
    }

    fun deleteSong(song: Song) {
        viewModelScope.launch {
            repository.deleteSong(song.id)
                .onSuccess { showMessage("Removed \"${song.title}\" from cloud storage") }
                .onFailure { showMessage("Failed to remove song: ${it.localizedMessage}") }
        }
    }

    fun uploadAudioFileFromDevice(
        uri: Uri,
        customTitle: String,
        customArtist: String,
        customAlbum: String,
        genre: String,
        coverType: String,
        lyrics: String
    ) {
        viewModelScope.launch {
            _isUploading.value = true
            try {
                val extracted = VbeatAudioEngine.extractAudioMetadataAndCloudPayload(
                    context = appContext,
                    uri = uri,
                    fallbackStyle = coverType
                )
                val finalTitle = customTitle.trim().ifEmpty { extracted.title }
                val finalArtist = customArtist.trim().ifEmpty { extracted.artist }
                val finalAlbum = customAlbum.trim().ifEmpty { extracted.album }

                val res = repository.uploadSong(
                    title = finalTitle,
                    artist = finalArtist,
                    album = finalAlbum,
                    genre = genre,
                    durationSec = extracted.durationSec,
                    streamUrl = "vbeat://cloud-audio/${System.currentTimeMillis()}",
                    coverType = coverType,
                    audioBase64 = extracted.audioBase64,
                    mimeType = extracted.mimeType,
                    fileSizeBytes = extracted.fileSizeBytes,
                    isLiked = true,
                    isUploadedByUser = true,
                    lyrics = lyrics.ifBlank { "Uploaded to Vbeat Cloud Storage • Synced across all devices" }
                )
                res.onSuccess {
                    showMessage("Uploaded \"$finalTitle\" to Vbeat Cloud Storage!")
                }.onFailure { err ->
                    showMessage("Upload failed: ${err.localizedMessage}")
                }
            } catch (e: Exception) {
                showMessage("Error processing audio file: ${e.localizedMessage}")
            } finally {
                _isUploading.value = false
            }
        }
    }

    fun uploadOnlineStreamOrStudioSong(
        title: String,
        artist: String,
        album: String,
        genre: String,
        streamUrl: String,
        coverType: String,
        lyrics: String,
        generateCloudAudioBytes: Boolean
    ) {
        viewModelScope.launch {
            _isUploading.value = true
            try {
                val (base64, byteSize) = if (generateCloudAudioBytes) {
                    VbeatAudioEngine.generateStudioBeatBase64(coverType, durationSeconds = 10)
                } else {
                    "" to 2_450_000L
                }
                val finalUrl = streamUrl.trim().ifEmpty { "vbeat://synth/$coverType" }
                val res = repository.uploadSong(
                    title = title,
                    artist = artist,
                    album = album,
                    genre = genre,
                    durationSec = 24L,
                    streamUrl = finalUrl,
                    coverType = coverType,
                    audioBase64 = base64,
                    mimeType = "audio/wav",
                    fileSizeBytes = byteSize,
                    isLiked = true,
                    isUploadedByUser = true,
                    lyrics = lyrics.ifBlank { "Synced to Vbeat Personal Cloud Storage" }
                )
                res.onSuccess {
                    showMessage("\"$title\" saved & synced to Vbeat Cloud!")
                }.onFailure { err ->
                    showMessage("Could not upload song: ${err.localizedMessage}")
                }
            } finally {
                _isUploading.value = false
            }
        }
    }

    fun createPlaylist(
        name: String,
        description: String,
        dayLabel: String,
        coverType: String,
        songIds: List<String>,
        isDailyMix: Boolean
    ) {
        viewModelScope.launch {
            repository.createPlaylist(
                name = name,
                description = description,
                dayLabel = dayLabel,
                coverType = coverType,
                songIds = songIds,
                isDailyMix = isDailyMix
            ).onSuccess {
                showMessage("Created playlist \"$name\"!")
            }.onFailure {
                showMessage("Failed to create playlist: ${it.localizedMessage}")
            }
        }
    }

    fun toggleSongInPlaylist(playlist: Playlist, songId: String) {
        viewModelScope.launch {
            val updated = if (playlist.songIds.contains(songId)) {
                playlist.songIds.filterNot { it == songId }
            } else {
                playlist.songIds + songId
            }
            repository.updatePlaylistSongs(playlist.id, updated)
                .onSuccess {
                    val action = if (updated.contains(songId)) "Added to" else "Removed from"
                    showMessage("$action ${playlist.name}")
                }
                .onFailure {
                    showMessage("Could not update playlist: ${it.localizedMessage}")
                }
        }
    }

    fun deletePlaylist(playlist: Playlist) {
        viewModelScope.launch {
            repository.deletePlaylist(playlist.id)
                .onSuccess { showMessage("Deleted playlist \"${playlist.name}\"") }
                .onFailure { showMessage("Could not delete playlist: ${it.localizedMessage}") }
        }
    }

    fun restoreStarterCatalog() {
        viewModelScope.launch {
            repository.seedStarterCatalog()
            showMessage("Synced Vbeat starter catalog!")
        }
    }

    override fun onCleared() {
        super.onCleared()
        sleepTimerJob?.cancel()
        audioEngine.releasePlayer()
    }

    private companion object {
        const val TAG = "VbeatViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
