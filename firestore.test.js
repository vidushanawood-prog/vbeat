const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function validSongPayload(uid, now) {
  return {
    userId: uid,
    title: "Midnight Neon Pulse",
    artist: "Vbeat Collective",
    album: "Cloud Horizons",
    genre: "Synthwave",
    durationSec: 215,
    streamUrl: "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
    coverType: "synthwave",
    audioBase64: "",
    mimeType: "audio/mpeg",
    fileSizeBytes: 3400000,
    isLiked: true,
    isUploadedByUser: true,
    playCount: 1,
    lyrics: "Neon lights across the skyline...",
    createdAt: now,
    updatedAt: now,
  };
}

function validPlaylistPayload(uid, now) {
  return {
    userId: uid,
    name: "Everyday Synth Rotation",
    description: "Daily high-focus electronic & synthwave tracks",
    dayLabel: "Daily Mix",
    coverType: "electronic",
    songIds: ["song_1", "song_2"],
    isDailyMix: true,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write songs or playlists", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("songs").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("playlists").get());
});

test("Authenticated user can create, read, list, update, and delete their own song", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date();
  const songRef = aliceDb.collection("users").doc(ALICE_UID).collection("songs").doc("song_1");

  await assertSucceeds(songRef.set(validSongPayload(ALICE_UID, now)));
  await assertSucceeds(songRef.get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("songs").get());

  await assertSucceeds(
    songRef.update({
      isLiked: false,
      playCount: 5,
      updatedAt: new Date(),
    })
  );

  await assertSucceeds(songRef.delete());
});

test("Cross-user isolation: Bob cannot read, list, update, or delete Alice's songs", async () => {
  const now = new Date();
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("songs")
      .doc("alice_song")
      .set(validSongPayload(ALICE_UID, now));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceSongAsBob = bobDb.collection("users").doc(ALICE_UID).collection("songs").doc("alice_song");

  await assertFails(aliceSongAsBob.get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("songs").get());
  await assertFails(aliceSongAsBob.update({ isLiked: true, updatedAt: new Date() }));
  await assertFails(aliceSongAsBob.delete());
});

test("Shadow field and invalid type rejection on Song and Playlist", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date();

  const badSong = {
    ...validSongPayload(ALICE_UID, now),
    isAdminGhostField: true,
  };
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("songs").doc("song_bad").set(badSong)
  );

  const spoofedOwnerSong = {
    ...validSongPayload(BOB_UID, now),
  };
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("songs").doc("song_spoof").set(spoofedOwnerSong)
  );

  const playlistRef = aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1");
  await assertSucceeds(playlistRef.set(validPlaylistPayload(ALICE_UID, now)));
  await assertFails(playlistRef.update({ name: "", updatedAt: new Date() }));
});
