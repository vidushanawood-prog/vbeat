package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.Playlist
import com.example.data.model.Song
import com.example.data.model.StarterCatalog
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class VbeatRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Vbeat Cloud Library.")
    }

    fun observeSongs(userId: String = requireUserId()): Flow<List<Song>> = flow {
        val path = "users/$userId/songs"
        emitAll(
            db.collection("users").document(userId).collection("songs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Song::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePlaylists(userId: String = requireUserId()): Flow<List<Playlist>> = flow {
        val path = "users/$userId/playlists"
        emitAll(
            db.collection("users").document(userId).collection("playlists")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Playlist::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun uploadSong(
        title: String,
        artist: String,
        album: String,
        genre: String,
        durationSec: Long,
        streamUrl: String,
        coverType: String,
        audioBase64: String = "",
        mimeType: String = "audio/wav",
        fileSizeBytes: Long = 0L,
        isLiked: Boolean = false,
        isUploadedByUser: Boolean = true,
        lyrics: String = ""
    ): Result<String> = runCatching {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("songs").document()
        val safeTitle = title.trim().take(120).ifEmpty { "Untitled Track" }
        val safeArtist = artist.trim().take(100).ifEmpty { "Unknown Artist" }
        val safeAlbum = album.trim().take(100).ifEmpty { "Vbeat Cloud Singles" }
        val safeGenre = genre.trim().take(50).ifEmpty { "Electronic" }
        val safeDuration = durationSec.coerceIn(1L, 7200L)
        val safeStreamUrl = streamUrl.trim().take(1000).ifEmpty { "vbeat://cloud-audio" }
        val safeCover = coverType.trim().take(50).ifEmpty { "electronic" }
        val safeBase64 = audioBase64.take(700000)
        val safeMime = mimeType.trim().take(60).ifEmpty { "audio/wav" }
        val safeLyrics = lyrics.trim().take(5000)

        val payload = mapOf(
            "userId" to uid,
            "title" to safeTitle,
            "artist" to safeArtist,
            "album" to safeAlbum,
            "genre" to safeGenre,
            "durationSec" to safeDuration,
            "streamUrl" to safeStreamUrl,
            "coverType" to safeCover,
            "audioBase64" to safeBase64,
            "mimeType" to safeMime,
            "fileSizeBytes" to fileSizeBytes.coerceIn(0L, 500000000L),
            "isLiked" to isLiked,
            "isUploadedByUser" to isUploadedByUser,
            "playCount" to 0L,
            "lyrics" to safeLyrics,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            docRef.set(payload).await()
            docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    suspend fun getUserSongs(): Result<List<Song>> = runCatching {
        val uid = requireUserId()
        val path = "users/$uid/songs"
        try {
            val snapshot = db.collection("users").document(uid).collection("songs").get().await()
            snapshot.toObjects(Song::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            throw e
        }
    }

    suspend fun getSongById(targetUserId: String, songId: String): Result<Song?> = runCatching {
        val docRef = db.collection("users").document(targetUserId).collection("songs").document(songId)
        try {
            val snapshot = docRef.get().await()
            snapshot.toObject(Song::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            throw e
        }
    }

    suspend fun toggleLikeSong(song: Song): Result<Unit> = runCatching {
        val uid = requireUserId()
        require(song.id.isNotBlank()) { "Song ID must not be blank" }
        val docRef = db.collection("users").document(uid).collection("songs").document(song.id)
        try {
            docRef.update(
                mapOf(
                    "isLiked" to !song.isLiked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun incrementPlayCount(song: Song): Result<Unit> = runCatching {
        val uid = requireUserId()
        if (song.id.isBlank()) return@runCatching
        val docRef = db.collection("users").document(uid).collection("songs").document(song.id)
        try {
            docRef.update(
                mapOf(
                    "playCount" to (song.playCount + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun deleteSong(songId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        require(songId.isNotBlank()) { "Song ID must not be blank" }
        val docRef = db.collection("users").document(uid).collection("songs").document(songId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    suspend fun createPlaylist(
        name: String,
        description: String,
        dayLabel: String,
        coverType: String,
        songIds: List<String>,
        isDailyMix: Boolean = true
    ): Result<String> = runCatching {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("playlists").document()
        val safeName = name.trim().take(100).ifEmpty { "My Daily Mix" }
        val safeDesc = description.trim().take(300)
        val safeDay = dayLabel.trim().take(40).ifEmpty { "Daily Mix" }
        val safeCover = coverType.trim().take(50).ifEmpty { "electronic" }
        val safeSongIds = songIds.map { it.trim().take(128) }.filter { it.isNotEmpty() }.take(50)

        val payload = mapOf(
            "userId" to uid,
            "name" to safeName,
            "description" to safeDesc,
            "dayLabel" to safeDay,
            "coverType" to safeCover,
            "songIds" to safeSongIds,
            "isDailyMix" to isDailyMix,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            docRef.set(payload).await()
            docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    suspend fun updatePlaylistSongs(playlistId: String, updatedSongIds: List<String>): Result<Unit> = runCatching {
        val uid = requireUserId()
        require(playlistId.isNotBlank()) { "Playlist ID must not be blank" }
        val docRef = db.collection("users").document(uid).collection("playlists").document(playlistId)
        val safeIds = updatedSongIds.map { it.trim().take(128) }.filter { it.isNotEmpty() }.distinct().take(50)
        try {
            docRef.update(
                mapOf(
                    "songIds" to safeIds,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        require(playlistId.isNotBlank()) { "Playlist ID must not be blank" }
        val docRef = db.collection("users").document(uid).collection("playlists").document(playlistId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    suspend fun seedStarterCatalog(): Result<Unit> = runCatching {
        val uid = requireUserId()
        val existing = db.collection("users").document(uid).collection("songs").limit(1).get().await()
        if (!existing.isEmpty) return@runCatching

        val createdSongIds = mutableListOf<String>()
        for (song in StarterCatalog.defaultSongs()) {
            val id = uploadSong(
                title = song.title,
                artist = song.artist,
                album = song.album,
                genre = song.genre,
                durationSec = song.durationSec,
                streamUrl = song.streamUrl,
                coverType = song.coverType,
                audioBase64 = song.audioBase64,
                mimeType = song.mimeType,
                fileSizeBytes = song.fileSizeBytes,
                isLiked = song.isLiked,
                isUploadedByUser = false,
                lyrics = song.lyrics
            ).getOrThrow()
            createdSongIds.add(id)
        }

        if (createdSongIds.isNotEmpty()) {
            createPlaylist(
                name = "Daily Mix 1: Neon & Synth",
                description = "Your daily cloud-synced synthwave & electronic rotation",
                dayLabel = "Today's Mix",
                coverType = "synthwave",
                songIds = createdSongIds.take(4),
                isDailyMix = true
            )
            createPlaylist(
                name = "Midnight Lo-Fi Cloud",
                description = "Late-night chill beats & ambient focus streams",
                dayLabel = "Everyday Chill",
                coverType = "lofi",
                songIds = createdSongIds.drop(1).take(4),
                isDailyMix = true
            )
            createPlaylist(
                name = "Mainstage Energy",
                description = "High-energy club & festival anthems",
                dayLabel = "Workout & Drive",
                coverType = "stage",
                songIds = listOfNotNull(
                    createdSongIds.getOrNull(2),
                    createdSongIds.getOrNull(3),
                    createdSongIds.getOrNull(0),
                    createdSongIds.getOrNull(5)
                ),
                isDailyMix = false
            )
        }
    }
}
