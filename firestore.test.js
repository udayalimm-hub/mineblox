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
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("games").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("users").where("searchable", "==", true).get());
  await assertFails(unauthDb.collection("trades").where("participantUids", "array-contains", ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Rogue",
      handle: "rogue_1",
      bio: "",
      avatarPreset: "KNIGHT",
      level: 1,
      xp: 0,
      forgeCoins: 100,
      badges: [],
      gamesPublishedCount: 0,
      searchable: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("CreatorProfile: owner create/update, cross-user denial, ghost field & future timestamp rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Dev",
      handle: "alice_dev",
      bio: "Obby architect",
      avatarPreset: "CYBER",
      level: 1,
      xp: 120,
      forgeCoins: 500,
      badges: ["FIRST_GAME"],
      gamesPublishedCount: 1,
      searchable: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Updated Roblox designer",
      xp: 200,
      updatedAt: pastDate(),
    })
  );

  // Ghost field rejected (Shadow Update test)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Future tamper",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user update denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      bio: "Hijacked",
      updatedAt: pastDate(),
    })
  );

  // Filtered directory query succeeds; unfiltered query fails
  await assertSucceeds(aliceDb.collection("users").where("searchable", "==", true).get());
  await assertFails(aliceDb.collection("users").get());
});

test("GameProject, Votes & Improvements: creation, community voting, and owner vs community updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(15000);

  await assertSucceeds(
    aliceDb.collection("games").doc("game_1").set({
      ownerId: ALICE_UID,
      ownerName: "Alice Dev",
      title: "Neon Sky Obby",
      summary: "Fast parkour obstacle course with checkpoints.",
      genre: "OBBY",
      thumbnailKey: "CYBER",
      maxPlayers: 20,
      mechanics: ["CHECKPOINT", "DOUBLE_JUMP"],
      sceneNodes: [{ id: "n1", label: "Spawn", kind: "SPAWN", gridX: 1, gridY: 1 }],
      luauPreview: "game.Players.PlayerAdded:Connect(function(p) end)",
      visibility: "PUBLIC",
      moderationStatus: "ACTIVE",
      votesCount: 0,
      improvementsCount: 0,
      playsCount: 1,
      forkedFromId: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob queries public games (matches Kotlin Discover query)
  await assertSucceeds(bobDb.collection("games").where("visibility", "==", "PUBLIC").get());
  // Unfiltered query on games fails
  await assertFails(bobDb.collection("games").get());

  // Bob votes on Alice's public game and increments votesCount by 1
  await assertSucceeds(
    bobDb.collection("games").doc("game_1").collection("votes").doc(BOB_UID).set({
      voterId: BOB_UID,
      gameId: "game_1",
      rating: 5,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    bobDb.collection("games").doc("game_1").update({
      votesCount: 1,
      updatedAt: pastDate(),
    })
  );

  // Bob cannot jump votesCount by +10 or overwrite title
  await assertFails(
    bobDb.collection("games").doc("game_1").update({
      votesCount: 11,
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    bobDb.collection("games").doc("game_1").update({
      title: "Hacked Game",
      updatedAt: pastDate(),
    })
  );

  // Bob proposes an improvement
  await assertSucceeds(
    bobDb.collection("games").doc("game_1").collection("improvements").doc("imp_1").set({
      gameId: "game_1",
      gameOwnerId: ALICE_UID,
      gameVisibility: "PUBLIC",
      authorId: BOB_UID,
      authorName: "Bob Builder",
      category: "OPTIMIZATION",
      title: "Use StreamingEnabled",
      description: "Reduces client memory footprint on mobile devices.",
      status: "PROPOSED",
      upvotes: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Alice (owner) applies improvement; Bob cannot mark APPLIED
  await assertFails(
    bobDb.collection("games").doc("game_1").collection("improvements").doc("imp_1").update({
      status: "APPLIED",
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("games").doc("game_1").collection("improvements").doc("imp_1").update({
      status: "APPLIED",
      updatedAt: pastDate(),
    })
  );
});

test("SecureTrade: 2-step confirmation and terminal state lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("trades").doc("trade_1").set({
      initiatorId: ALICE_UID,
      initiatorName: "Alice",
      recipientId: BOB_UID,
      recipientName: "Bob",
      participantUids: [ALICE_UID, BOB_UID],
      offeredAssetTitle: "Cyber Jet Mesh",
      requestedAssetTitle: "Orbital Reactor Script",
      escrowForgeCoins: 250,
      initiatorConfirmed: true,
      recipientConfirmed: false,
      escrowHash: "a1b2c3d4e5f6",
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cannot jump straight to COMPLETED while recipientConfirmed is false
  await assertFails(
    bobDb.collection("trades").doc("trade_1").update({
      status: "COMPLETED",
      updatedAt: pastDate(),
    })
  );

  // Bob confirms -> COMPLETED
  await assertSucceeds(
    bobDb.collection("trades").doc("trade_1").update({
      recipientConfirmed: true,
      status: "COMPLETED",
      updatedAt: pastDate(),
    })
  );

  // Terminal state lock: once COMPLETED, participants cannot modify
  await assertFails(
    aliceDb.collection("trades").doc("trade_1").update({
      status: "CANCELLED",
      updatedAt: pastDate(),
    })
  );

  // Filtered trade query succeeds
  await assertSucceeds(
    aliceDb.collection("trades").where("participantUids", "array-contains", ALICE_UID).get()
  );
});

test("EncryptedBackups, SyncDevices, CloudAssets & Moderation Email Spoofing Guard", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_1", {
    email: "udayalimm@gmail.com",
    email_verified: false,
  }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "udayalimm@gmail.com",
    email_verified: true,
  }).firestore();

  // Owner-only encrypted backup
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("encrypted_backups").doc("b1").set({
      userId: ALICE_UID,
      label: "Tam Yedek #1",
      algorithm: "AES-256-GCM/PBKDF2",
      saltBase64: "c2FsdDEyMzQ1Njc4",
      ivBase64: "aXYxMjM0NTY3ODkw",
      ciphertextBase64: "ZW5jcnlwdGVkUGF5bG9hZERhdGFCYXNlNjQ=",
      checksumSha256: "a".repeat(64),
      itemCount: 4,
      payloadBytes: 1024,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("encrypted_backups").get()
  );

  // Sync device
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sync_devices").doc("dev_android").set({
      userId: ALICE_UID,
      deviceName: "Pixel 9 Pro",
      platformType: "ANDROID",
      syncStatus: "SYNCED",
      syncVersion: 3,
      lastSyncLabel: "Az once",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Moderation report & email spoofing test
  await assertSucceeds(
    bobDb.collection("moderation_reports").doc("rep_1").set({
      reporterId: BOB_UID,
      reporterName: "Bob",
      targetType: "GAME",
      targetId: "game_1",
      targetTitle: "Neon Sky Obby",
      reason: "Test moderation report",
      severity: "LOW",
      status: "OPEN",
      moderatorNotes: "",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Spoofed unverified admin email CANNOT update report
  await assertFails(
    spoofAdminDb.collection("moderation_reports").doc("rep_1").update({
      status: "RESOLVED",
      moderatorNotes: "Spoofed",
      updatedAt: pastDate(),
    })
  );

  // Verified admin email CAN resolve report
  await assertSucceeds(
    realAdminDb.collection("moderation_reports").doc("rep_1").update({
      status: "RESOLVED",
      moderatorNotes: "Incelendi ve onaylandi",
      updatedAt: pastDate(),
    })
  );
});
