package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class VbeatRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun uploadSong_validPayload_createsDocumentAndEmitsInFlow() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val repository = VbeatRepository(firestore)

        val createResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.uploadSong(
                title = "Cloud Sync Anthem",
                artist = "DJ Vbeat",
                album = "Universal Access",
                genre = "Electronic",
                durationSec = 195L,
                streamUrl = "vbeat://synth/emerald_horizon",
                coverType = "electronic",
                audioBase64 = "UklGRiQAAABXQVZFZm10IBAAAAABAAEAQB8AAEAfAAABAAgAZGF0YQAAAAA=",
                mimeType = "audio/wav",
                fileSizeBytes = 44L,
                isLiked = true,
                isUploadedByUser = true,
                lyrics = "Synced across every device"
            )
        }
        assertTrue(createResult.isSuccess)
        val songId = createResult.getOrThrow()
        assertTrue(songId.isNotEmpty())

        val emittedSongs = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeSongs(aliceUid).first { list -> list.any { it.id == songId } }
        }
        assertTrue(emittedSongs.any { it.id == songId && it.title == "Cloud Sync Anthem" })
    }

    @Test
    fun createAndUpdatePlaylist_authenticatedOwner_succeeds() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val repository = VbeatRepository(firestore)

        val playlistId = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.createPlaylist(
                name = "Thursday Synth Mix",
                description = "Daily curated electronic set",
                dayLabel = "Thursday Mix",
                coverType = "synthwave",
                songIds = listOf("song_a"),
                isDailyMix = true
            ).getOrThrow()
        }

        val updateRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.updatePlaylistSongs(playlistId, listOf("song_a", "song_b"))
        }
        assertTrue(updateRes.isSuccess)

        val emittedPlaylists = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observePlaylists(aliceUid).first { list ->
                list.any { it.id == playlistId && it.songIds.size == 2 }
            }
        }
        assertTrue(emittedPlaylists.any { it.id == playlistId })
    }

    @Test
    fun getSongById_crossUserAccess_failsWithPermissionDenied() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceRepo = VbeatRepository(firestore)
        val songId = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.uploadSong(
                title = "Alice Private Upload",
                artist = "Alice",
                album = "Vault",
                genre = "Lo-Fi",
                durationSec = 120L,
                streamUrl = "vbeat://synth/rain_shibuya",
                coverType = "lofi"
            ).getOrThrow()
        }

        signInTestUser(BOB_EMAIL)
        val bobRepo = VbeatRepository(firestore)
        val result = withTimeout(DEFAULT_TIMEOUT_MS) {
            bobRepo.getSongById(aliceUid, songId)
        }
        assertTrue(result.isFailure)
        val firestoreEx = result.exceptionOrNull()?.unwrapFirestoreException()
        assertNotNull(firestoreEx)
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreEx?.code)
    }

    @Test
    fun observeSongs_unauthenticatedUser_failsWithPermissionDenied() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        auth.signOut()
        val repository = VbeatRepository(firestore)

        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                repository.observeSongs(aliceUid).first()
            }
            fail("Expected PERMISSION_DENIED exception for unauthenticated user")
        } catch (e: Exception) {
            val firestoreEx = e.unwrapFirestoreException()
            assertNotNull("Expected FirebaseFirestoreException, got $e", firestoreEx)
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreEx?.code)
        }
    }

    private companion object {
        const val ALICE_EMAIL = "alice@vbeat.test"
        const val BOB_EMAIL = "bob@vbeat.test"
        const val DEFAULT_TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 4000L
    }
}
