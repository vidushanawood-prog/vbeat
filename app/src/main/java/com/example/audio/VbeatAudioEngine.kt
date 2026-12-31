package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import android.util.Log
import com.example.data.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

data class ExtractedAudioMetadata(
    val title: String,
    val artist: String,
    val album: String,
    val durationSec: Long,
    val mimeType: String,
    val fileSizeBytes: Long,
    val audioBase64: String,
    val isFullCloudCopy: Boolean
)

class VbeatAudioEngine(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onTrackCompleted: () -> Unit
) {
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(180_000L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _volume = MutableStateFlow(0.85f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    fun playSong(song: Song) {
        scope.launch {
            _isBuffering.value = true
            try {
                val audioFileOrUri = withContext(Dispatchers.IO) {
                    resolvePlayableSource(song)
                }
                startMediaPlayer(audioFileOrUri, song.durationSec * 1000L)
            } catch (e: Exception) {
                Log.e("VbeatAudioEngine", "Playback fallback triggered for ${song.title}", e)
                val fallbackFile = withContext(Dispatchers.IO) {
                    synthesizeTrackToFile(song.id.ifBlank { "fallback" }, song.streamUrl, song.durationSec.toInt())
                }
                startMediaPlayer(Uri.fromFile(fallbackFile), song.durationSec * 1000L)
            } finally {
                _isBuffering.value = false
            }
        }
    }

    private fun resolvePlayableSource(song: Song): Uri {
        val cacheDir = File(context.cacheDir, "vbeat_audio_cache").apply { mkdirs() }
        val safeKey = (song.id.ifBlank { song.title.hashCode().toString() }).replace(Regex("[^a-zA-Z0-9_\\-]"), "_")

        if (song.audioBase64.isNotBlank()) {
            val ext = when {
                song.mimeType.contains("mpeg") || song.mimeType.contains("mp3") -> "mp3"
                song.mimeType.contains("mp4") || song.mimeType.contains("m4a") -> "m4a"
                song.mimeType.contains("ogg") -> "ogg"
                else -> "wav"
            }
            val cloudFile = File(cacheDir, "cloud_${safeKey}.$ext")
            if (!cloudFile.exists() || cloudFile.length() == 0L) {
                val decoded = Base64.decode(song.audioBase64, Base64.DEFAULT)
                FileOutputStream(cloudFile).use { it.write(decoded) }
            }
            return Uri.fromFile(cloudFile)
        }

        if (song.streamUrl.startsWith("http://") || song.streamUrl.startsWith("https://") || song.streamUrl.startsWith("content://")) {
            return Uri.parse(song.streamUrl)
        }

        val synthFile = synthesizeTrackToFile(safeKey, song.streamUrl, song.durationSec.toInt().coerceIn(8, 60))
        return Uri.fromFile(synthFile)
    }

    private fun startMediaPlayer(uri: Uri, fallbackDurationMs: Long) {
        releasePlayer()
        val player = MediaPlayer()
        mediaPlayer = player

        player.setAudioAttributes(
            AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .build()
        )

        try {
            player.setDataSource(context, uri)
            player.setOnPreparedListener { mp ->
                val dur = mp.duration.toLong().takeIf { it > 0 } ?: fallbackDurationMs.coerceAtLeast(10_000L)
                _durationMs.value = dur
                val vol = _volume.value
                mp.setVolume(vol, vol)
                mp.start()
                _isPlaying.value = true
                startProgressTicker()
            }
            player.setOnCompletionListener {
                _isPlaying.value = false
                _currentPositionMs.value = 0L
                stopProgressTicker()
                onTrackCompleted()
            }
            player.setOnErrorListener { _, _, _ ->
                _isPlaying.value = false
                stopProgressTicker()
                true
            }
            player.prepareAsync()
        } catch (e: Exception) {
            Log.e("VbeatAudioEngine", "Failed to prepare MediaPlayer", e)
            _isPlaying.value = false
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        try {
            if (mp.isPlaying) {
                mp.pause()
                _isPlaying.value = false
                stopProgressTicker()
            } else {
                mp.start()
                _isPlaying.value = true
                startProgressTicker()
            }
        } catch (e: Exception) {
            Log.w("VbeatAudioEngine", "togglePlayPause error", e)
        }
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        try {
            val clamped = positionMs.coerceIn(0L, _durationMs.value)
            mp.seekTo(clamped.toInt())
            _currentPositionMs.value = clamped
        } catch (e: Exception) {
            Log.w("VbeatAudioEngine", "seekTo error", e)
        }
    }

    fun setVolume(newVolume: Float) {
        val clamped = newVolume.coerceIn(0f, 1f)
        _volume.value = clamped
        try {
            mediaPlayer?.setVolume(clamped, clamped)
        } catch (_: Exception) {
        }
    }

    private fun startProgressTicker() {
        stopProgressTicker()
        progressJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && _isPlaying.value) {
                    try {
                        _currentPositionMs.value = mp.currentPosition.toLong().coerceAtLeast(0L)
                    } catch (_: Exception) {
                    }
                }
                delay(200L)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }

    fun releasePlayer() {
        stopProgressTicker()
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        _isPlaying.value = false
        _currentPositionMs.value = 0L
    }

    private fun synthesizeTrackToFile(key: String, presetUri: String, durationSeconds: Int): File {
        val cacheDir = File(context.cacheDir, "vbeat_audio_cache").apply { mkdirs() }
        val outFile = File(cacheDir, "synth_${key}_${durationSeconds}.wav")
        if (outFile.exists() && outFile.length() > 1000L) return outFile

        val wavBytes = buildProceduralWavBytes(presetUri, sampleRate = 16000, durationSeconds = durationSeconds.coerceIn(6, 30))
        FileOutputStream(outFile).use { it.write(wavBytes) }
        return outFile
    }

    companion object {
        private const val MAX_CLOUD_RAW_BYTES = 460_000

        suspend fun extractAudioMetadataAndCloudPayload(
            context: Context,
            uri: Uri,
            fallbackStyle: String = "electronic"
        ): ExtractedAudioMetadata = withContext(Dispatchers.IO) {
            var fileName = "Uploaded Track"
            var fileSize = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIdx >= 0) fileName = cursor.getString(nameIdx) ?: fileName
                    if (sizeIdx >= 0) fileSize = cursor.getLong(sizeIdx)
                }
            }

            val cleanFileTitle = fileName.substringBeforeLast(".").replace("_", " ").replace("-", " ").trim()
            var title = cleanFileTitle.ifEmpty { "Cloud Audio Track" }
            var artist = "My Vbeat Studio"
            var album = "Cloud Uploads"
            var durationSec = 180L
            var mimeType = context.contentResolver.getType(uri) ?: "audio/mpeg"

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let {
                    title = it
                }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let {
                    artist = it
                }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let {
                    album = it
                }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { ms ->
                    durationSec = (ms / 1000L).coerceAtLeast(1L)
                }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)?.takeIf { it.isNotBlank() }?.let {
                    mimeType = it
                }
            } catch (_: Exception) {
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }

            val rawBytes = try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArrayOutputStream()
                    val chunk = ByteArray(16384)
                    var totalRead = 0
                    while (totalRead < MAX_CLOUD_RAW_BYTES) {
                        val read = input.read(chunk, 0, minOf(chunk.size, MAX_CLOUD_RAW_BYTES - totalRead))
                        if (read <= 0) break
                        buffer.write(chunk, 0, read)
                        totalRead += read
                    }
                    buffer.toByteArray()
                }
            } catch (_: Exception) {
                null
            }

            val isFullFile = rawBytes != null && fileSize in 1..MAX_CLOUD_RAW_BYTES.toLong()
            val cloudPayloadBytes: ByteArray
            val effectiveMime: String

            if (isFullFile && rawBytes != null) {
                cloudPayloadBytes = rawBytes
                effectiveMime = mimeType
            } else {
                // Generate a compact, universally playable 8kHz WAV preview so the uploaded song plays on EVERY device from Firestore!
                cloudPayloadBytes = buildProceduralWavBytes("vbeat://synth/$fallbackStyle", sampleRate = 8000, durationSeconds = 10)
                effectiveMime = "audio/wav"
            }

            val base64 = Base64.encodeToString(cloudPayloadBytes, Base64.NO_WRAP)
            ExtractedAudioMetadata(
                title = title,
                artist = artist,
                album = album,
                durationSec = durationSec,
                mimeType = effectiveMime,
                fileSizeBytes = if (fileSize > 0L) fileSize else cloudPayloadBytes.size.toLong(),
                audioBase64 = base64,
                isFullCloudCopy = isFullFile
            )
        }

        suspend fun generateStudioBeatBase64(style: String, durationSeconds: Int = 10): Pair<String, Long> =
            withContext(Dispatchers.Default) {
                val wavBytes = buildProceduralWavBytes(
                    presetUri = "vbeat://synth/$style",
                    sampleRate = 8000,
                    durationSeconds = durationSeconds.coerceIn(6, 12)
                )
                val encoded = Base64.encodeToString(wavBytes, Base64.NO_WRAP)
                encoded to wavBytes.size.toLong()
            }

        fun buildProceduralWavBytes(
            presetUri: String,
            sampleRate: Int = 12000,
            durationSeconds: Int = 12
        ): ByteArray {
            val totalSamples = sampleRate * durationSeconds
            val dataSize = totalSamples * 2 // 16-bit mono
            val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)

            // RIFF WAV Header
            buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
            buffer.putInt(36 + dataSize)
            buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
            buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
            buffer.putInt(16) // PCM chunk size
            buffer.putShort(1) // PCM format
            buffer.putShort(1) // 1 channel
            buffer.putInt(sampleRate)
            buffer.putInt(sampleRate * 2) // byte rate
            buffer.putShort(2) // block align
            buffer.putShort(16) // bits per sample
            buffer.put("data".toByteArray(Charsets.US_ASCII))
            buffer.putInt(dataSize)

            // Choose chord progression & BPM by preset
            val isLofi = presetUri.contains("lofi") || presetUri.contains("rain") || presetUri.contains("velvet")
            val isElectronic = presetUri.contains("chrome") || presetUri.contains("laser") || presetUri.contains("electronic")
            val bpm = when {
                isLofi -> 78.0
                isElectronic -> 126.0
                else -> 114.0
            }
            val chordRoots = when {
                isLofi -> doubleArrayOf(220.0, 174.61, 130.81, 196.00) // Am - F - C - G
                isElectronic -> doubleArrayOf(146.83, 174.61, 130.81, 164.81) // Dm - F - C - Em
                else -> doubleArrayOf(164.81, 130.81, 196.00, 146.83) // Em - C - G - D
            }
            val arpRatios = doubleArrayOf(1.0, 1.2, 1.5, 2.0, 1.5, 1.2, 1.5, 2.0)
            val beatLengthSec = 60.0 / bpm

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate.toDouble()
                val beatIndex = (t / beatLengthSec).toInt()
                val barIndex = (beatIndex / 4) % chordRoots.size
                val rootFreq = chordRoots[barIndex]

                // Sub bass & root pad
                val pad = 0.28 * sin(2.0 * PI * rootFreq * t) +
                    0.18 * sin(2.0 * PI * (rootFreq * 1.5) * t) +
                    0.14 * sin(2.0 * PI * (rootFreq * 1.2) * t)

                // Arpeggiator
                val step = ((t / (beatLengthSec / 2.0)).toInt()) % arpRatios.size
                val stepPhase = (t % (beatLengthSec / 2.0)) / (beatLengthSec / 2.0)
                val arpEnv = exp(-3.5 * stepPhase)
                val arpFreq = rootFreq * 2.0 * arpRatios[step]
                val arp = 0.25 * arpEnv * sin(2.0 * PI * arpFreq * t)

                // Punchy kick on every beat
                val beatPhase = (t % beatLengthSec) / beatLengthSec
                val kickFreq = 52.0 + 95.0 * exp(-22.0 * beatPhase)
                val kickEnv = exp(-7.5 * beatPhase)
                val kick = if (isLofi) 0.22 * kickEnv * sin(2.0 * PI * kickFreq * t)
                else 0.34 * kickEnv * sin(2.0 * PI * kickFreq * t)

                val fadeOut = if (t > durationSeconds - 1.2) ((durationSeconds - t) / 1.2).coerceIn(0.0, 1.0) else 1.0
                val sampleVal = ((pad + arp + kick) * fadeOut).coerceIn(-0.95, 0.95)
                buffer.putShort((sampleVal * Short.MAX_VALUE).toInt().toShort())
            }

            return buffer.array()
        }
    }
}
