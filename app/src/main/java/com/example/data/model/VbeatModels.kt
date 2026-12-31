package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class Song(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val genre: String = "Electronic",
    val durationSec: Long = 180L,
    val streamUrl: String = "",
    val coverType: String = "electronic",
    val audioBase64: String = "",
    val mimeType: String = "audio/wav",
    val fileSizeBytes: Long = 0L,
    val isLiked: Boolean = false,
    val isUploadedByUser: Boolean = false,
    val playCount: Long = 0L,
    val lyrics: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class Playlist(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val dayLabel: String = "Daily Mix",
    val coverType: String = "electronic",
    val songIds: List<String> = emptyList(),
    val isDailyMix: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

enum class EqualizerPreset(
    val label: String,
    val subtitle: String,
    val bands: List<Float>
) {
    FLAT("Studio Flat", "Pure uncolored reference response", listOf(0.5f, 0.5f, 0.5f, 0.5f, 0.5f)),
    BASS_BOOST("Vbeat Bass+", "Deep sub-bass punch & warm low-end", listOf(0.92f, 0.78f, 0.50f, 0.58f, 0.65f)),
    ELECTRONIC("Club & Synth", "Crisp highs and driving kick energy", listOf(0.85f, 0.65f, 0.42f, 0.75f, 0.88f)),
    VOCAL_CLARITY("Vocal Presence", "Forward mids for lyrics & podcasts", listOf(0.38f, 0.55f, 0.86f, 0.78f, 0.52f)),
    NIGHT_LOFI("Midnight Lo-Fi", "Warm tape saturation & smooth treble", listOf(0.76f, 0.70f, 0.58f, 0.36f, 0.28f))
}

object StarterCatalog {
    fun defaultSongs(): List<Song> = listOf(
        Song(
            title = "Emerald Horizon",
            artist = "Nova Pulse",
            album = "Afterhours Odyssey",
            genre = "Synthwave",
            durationSec = 24L,
            streamUrl = "vbeat://synth/emerald_horizon",
            coverType = "synthwave",
            mimeType = "audio/wav",
            fileSizeBytes = 1058400L,
            isLiked = true,
            isUploadedByUser = false,
            playCount = 142L,
            lyrics = """
                [Verse 1]
                Neon lights across the midnight bay
                Cloud-synced echoes never fade away
                Frequency rising on the emerald line
                Every heartbeat locked in stereo time

                [Chorus]
                We ride the Emerald Horizon tonight
                Chasing the sub-bass into the light
                From Tokyo rooftops to Berlin skies
                The rhythm stays alive
            """.trimIndent()
        ),
        Song(
            title = "Rain on Shibuya Vinyl",
            artist = "Kairo Beats",
            album = "24HR Loft Sessions",
            genre = "Lo-Fi",
            durationSec = 22L,
            streamUrl = "vbeat://synth/rain_shibuya",
            coverType = "lofi",
            mimeType = "audio/wav",
            fileSizeBytes = 970200L,
            isLiked = true,
            isUploadedByUser = false,
            playCount = 98L,
            lyrics = """
                [Instrumental Study Groove]
                Warm Rhodes chords over vinyl crackle
                Coffee steam rising by the window pane
                78 BPM midnight lo-fi meditation
                Synced across your personal cloud library
            """.trimIndent()
        ),
        Song(
            title = "Chrome Sculpture",
            artist = "Aether & Vex",
            album = "Kinetic Architecture",
            genre = "Electronic",
            durationSec = 20L,
            streamUrl = "vbeat://synth/chrome_sculpture",
            coverType = "electronic",
            mimeType = "audio/wav",
            fileSizeBytes = 882000L,
            isLiked = false,
            isUploadedByUser = false,
            playCount = 215L,
            lyrics = """
                [Drop 1]
                Liquid silver in the strobe light glow
                126 BPM underground warehouse flow
                Feel the voltage in the mainstage air
                Vbeat streaming everywhere
            """.trimIndent()
        ),
        Song(
            title = "Laser Cathedral (Live)",
            artist = "Solaris Collective",
            album = "Vbeat Arena Tour",
            genre = "Electronic",
            durationSec = 26L,
            streamUrl = "vbeat://synth/laser_cathedral",
            coverType = "stage",
            mimeType = "audio/wav",
            fileSizeBytes = 1146600L,
            isLiked = true,
            isUploadedByUser = false,
            playCount = 310L,
            lyrics = """
                [Intro]
                Hands up under the emerald laser beams
                Ten thousand voices in a single dream
                [Chorus]
                Turn the master fader all the way high
                Soundwaves painted on the midnight sky
            """.trimIndent()
        ),
        Song(
            title = "Velvet Subterranean",
            artist = "Mira Sol",
            album = "Nocturne Theory",
            genre = "Ambient",
            durationSec = 24L,
            streamUrl = "vbeat://synth/velvet_sub",
            coverType = "lofi",
            mimeType = "audio/wav",
            fileSizeBytes = 1058400L,
            isLiked = false,
            isUploadedByUser = false,
            playCount = 64L,
            lyrics = """
                [Verse]
                Deep sub-harmonics in a quiet room
                Weightless drifting past the silver moon
                Breathe in slow, let the synth pads bloom
            """.trimIndent()
        ),
        Song(
            title = "Cybernetic Overdrive",
            artist = "Vektor 84",
            album = "Grid Runner",
            genre = "Synthwave",
            durationSec = 21L,
            streamUrl = "vbeat://synth/cyber_overdrive",
            coverType = "synthwave",
            mimeType = "audio/wav",
            fileSizeBytes = 926100L,
            isLiked = false,
            isUploadedByUser = false,
            playCount = 179L,
            lyrics = """
                [Verse]
                Arpeggiator locked at 118 BPM
                Cruising down the highway at 3 AM
                Digital horizon burning bright and clean
                Pure analog warmth in a cloud machine
            """.trimIndent()
        )
    )
}
