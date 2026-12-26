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
const CHARLIE_UID = "charlie_789";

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

test("Unauthenticated user cannot read or write directory, private docs, or chats", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("directory").where("discoverable", "==", true).get());
  await assertFails(unauthDb.collection("chats").where("publicRoom", "==", true).get());
  await assertFails(
    unauthDb.collection("directory").doc(ALICE_UID).set({
      userId: ALICE_UID,
      novaId: "ID-100001",
      displayName: "Hacker",
      status: "ONLINE",
      discoverable: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Directory profile: owner create/update, discoverable query alignment, ghost field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("directory").doc(ALICE_UID).set({
      userId: ALICE_UID,
      novaId: "ID-1048576",
      displayName: "Алиса Нова",
      status: "ONLINE",
      discoverable: true,
      avatarPreset: "nova_blue",
      publicKey: "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAE",
      lastSeenAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Ghost field / phone PII in directory rejected
  await assertFails(
    aliceDb.collection("directory").doc(ALICE_UID).update({
      phoneNumber: "+79990001122",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Status change to DND / INVISIBLE succeeds
  await assertSucceeds(
    aliceDb.collection("directory").doc(ALICE_UID).update({
      status: "DND",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot modify Alice's directory profile
  await assertFails(
    bobDb.collection("directory").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Filtered directory query succeeds; unfiltered query fails
  await assertSucceeds(bobDb.collection("directory").where("discoverable", "==", true).get());
  await assertFails(bobDb.collection("directory").get());
});

test("Private PII and per-chat notification preferences strictly isolated to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("chat_prefs_room1").set({
      userId: ALICE_UID,
      docType: "CHAT_PREF",
      chatId: "room1",
      muted: true,
      soundEnabled: false,
      vibrateEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("chat_prefs_room1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").get()
  );
});

test("Chats, E2EE messages, reactions, and channel comments enforce membership and rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 3000);

  // Alice creates a private group chat with Bob
  await assertSucceeds(
    aliceDb.collection("chats").doc("group_1").set({
      chatType: "GROUP",
      title: "Nova Core",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      encryptionAlgorithm: "AES-256-GCM",
      keyFingerprint: "A1B2-C3D4-E5F6",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Charlie cannot read private group
  await assertFails(charlieDb.collection("chats").doc("group_1").get());

  // Alice sends E2EE message
  await assertSucceeds(
    aliceDb.collection("chats").doc("group_1").collection("messages").doc("msg_1").set({
      chatId: "group_1",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderType: "USER",
      messageType: "TEXT",
      ciphertext: "base64ciphertext==",
      iv: "base64iv==",
      encrypted: true,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can read group messages using memberUids query and react to msg_1
  await assertSucceeds(
    bobDb.collection("chats").doc("group_1").collection("messages")
      .where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("chats").doc("group_1").collection("messages").doc("msg_1").update({
      reactions: { "❤️": [BOB_UID] },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Charlie cannot read or react to private group message
  await assertFails(
    charlieDb.collection("chats").doc("group_1").collection("messages").doc("msg_1").get()
  );
  await assertFails(
    charlieDb.collection("chats").doc("group_1").collection("messages").doc("msg_1").update({
      reactions: { "❤️": [CHARLIE_UID] },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Public Channel: Alice posts, Bob cannot post directly in Channel, but Bob can comment!
  await assertSucceeds(
    aliceDb.collection("chats").doc("channel_1").set({
      chatType: "CHANNEL",
      title: "Nova Announcements",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      publicRoom: true,
      encryptionAlgorithm: "AES-256-GCM",
      keyFingerprint: "CH01-9988-7766",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("chats").doc("channel_1").collection("messages").doc("post_1").set({
      chatId: "channel_1",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderType: "USER",
      messageType: "POST",
      ciphertext: "postCiphertext==",
      iv: "postIv==",
      encrypted: true,
      memberUids: [ALICE_UID],
      publicRoom: true,
      reactions: {},
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot post as a new channel message (owner only)
  await assertFails(
    bobDb.collection("chats").doc("channel_1").collection("messages").doc("post_bob").set({
      chatId: "channel_1",
      authorUid: BOB_UID,
      senderId: BOB_UID,
      senderName: "Bob",
      senderType: "USER",
      messageType: "POST",
      ciphertext: "hack==",
      iv: "iv==",
      encrypted: true,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: true,
      reactions: {},
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob CAN comment on public channel post
  await assertSucceeds(
    bobDb.collection("chats").doc("channel_1").collection("messages").doc("post_1")
      .collection("comments").doc("c_1").set({
        chatId: "channel_1",
        messageId: "post_1",
        authorUid: BOB_UID,
        authorName: "Bob",
        ciphertext: "commentCipher==",
        iv: "commentIv==",
        encrypted: true,
        memberUids: [ALICE_UID],
        publicRoom: true,
        createdAt: now,
        updatedAt: now,
      })
  );
});

test("Encrypted VOICE messages pass schema validation and respect room membership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("chats").doc("dm_alice_bob").set({
      chatType: "DIRECT",
      title: "Alice & Bob",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      encryptionAlgorithm: "AES-256-GCM",
      keyFingerprint: "VC01-1122-3344",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("chats").doc("dm_alice_bob").collection("messages").doc("voice_1").set({
      chatId: "dm_alice_bob",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderType: "USER",
      messageType: "VOICE",
      ciphertext: "captionCipher==",
      iv: "captionIv==",
      mediaUrl: "https://firebasestorage.googleapis.com/v0/b/demo/o/voice.enc",
      mediaIv: "voiceIvBase64==",
      mediaDurationMs: 4200,
      mediaSizeBytes: 18432,
      mediaWaveform: [12, 48, 85, 64, 30],
      encrypted: true,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("chats").doc("dm_alice_bob").collection("messages")
      .where("memberUids", "array-contains", BOB_UID).get()
  );

  await assertFails(
    charlieDb.collection("chats").doc("dm_alice_bob").collection("messages").doc("voice_1").get()
  );
});

test("Directory ghost badge field rejection, BLOCKED_USER isolation, and moderation reports enforce security rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Ghost badge fields are rejected on create
  await assertFails(
    aliceDb.collection("directory").doc(ALICE_UID).set({
      userId: ALICE_UID,
      novaId: "ID-1048576",
      displayName: "Алиса",
      status: "ONLINE",
      discoverable: true,
      employeeBadge: true,
      badgeTitle: "Moderator",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid directory profile without badge fields succeeds
  await assertSucceeds(
    aliceDb.collection("directory").doc(ALICE_UID).set({
      userId: ALICE_UID,
      novaId: "ID-1048576",
      displayName: "Алиса",
      status: "ONLINE",
      discoverable: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice blocks Bob in private subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc(`block_${BOB_UID}`).set({
      userId: ALICE_UID,
      docType: "BLOCKED_USER",
      targetUserId: BOB_UID,
      targetDisplayName: "Bob",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc(`block_${BOB_UID}`).get()
  );

  // Self-report rejected
  await assertFails(
    aliceDb.collection("reports").doc("rep_self").set({
      reporterUid: ALICE_UID,
      reporterName: "Alice",
      targetUid: ALICE_UID,
      targetName: "Alice",
      reason: "Спам",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice reports Bob
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterUid: ALICE_UID,
      reporterName: "Alice",
      targetUid: BOB_UID,
      targetName: "Bob",
      targetNovaId: "ID-456",
      reason: "Спам",
      details: "Назойливые сообщения",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot get or list Alice's reports
  await assertFails(bobDb.collection("reports").doc("rep_1").get());
  await assertFails(bobDb.collection("reports").get());
  await assertFails(bobDb.collection("reports").where("reporterUid", "==", ALICE_UID).get());

  // Alice lists her own reports and marks rep_1 RESOLVED
  await assertSucceeds(aliceDb.collection("reports").where("reporterUid", "==", ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state lock: once RESOLVED, subsequent status change fails
  await assertFails(
    aliceDb.collection("reports").doc("rep_1").update({
      status: "OPEN",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Encrypted IMAGE, VIDEO, FILE attachments and owner account deletion pass security rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("directory").doc(ALICE_UID).set({
      userId: ALICE_UID,
      novaId: "ID-1001001",
      displayName: "Alice",
      status: "ONLINE",
      discoverable: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("chats").doc("dm_media").set({
      chatType: "DIRECT",
      title: "Alice & Bob Media",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      encryptionAlgorithm: "AES-256-GCM",
      keyFingerprint: "MD01-1122-3344",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid encrypted IMAGE message
  await assertSucceeds(
    aliceDb.collection("chats").doc("dm_media").collection("messages").doc("img_1").set({
      chatId: "dm_media",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderType: "USER",
      messageType: "IMAGE",
      ciphertext: "photoCaptionCipher==",
      iv: "photoCaptionIv==",
      mediaUrl: "inline://e2ee",
      mediaIv: "photoBytesIv==",
      mediaFileName: "sunset_nova.jpg",
      mediaMimeType: "image/jpeg",
      mediaSizeBytes: 94210,
      mediaInlineBase64: "ZGF0YQ==",
      encrypted: true,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid encrypted VIDEO message
  await assertSucceeds(
    aliceDb.collection("chats").doc("dm_media").collection("messages").doc("vid_1").set({
      chatId: "dm_media",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderType: "USER",
      messageType: "VIDEO",
      ciphertext: "videoCaptionCipher==",
      iv: "videoCaptionIv==",
      mediaUrl: "https://firebasestorage.googleapis.com/v0/b/demo/o/clip.enc",
      mediaIv: "videoBytesIv==",
      mediaFileName: "demo_clip.mp4",
      mediaMimeType: "video/mp4",
      mediaDurationMs: 12000,
      mediaSizeBytes: 3450120,
      encrypted: true,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid encrypted FILE message
  await assertSucceeds(
    bobDb.collection("chats").doc("dm_media").collection("messages").doc("file_1").set({
      chatId: "dm_media",
      authorUid: BOB_UID,
      senderId: BOB_UID,
      senderName: "Bob",
      senderType: "USER",
      messageType: "FILE",
      ciphertext: "fileCaptionCipher==",
      iv: "fileCaptionIv==",
      mediaUrl: "https://firebasestorage.googleapis.com/v0/b/demo/o/spec.enc",
      mediaIv: "fileBytesIv==",
      mediaFileName: "nova_architecture_v2.pdf",
      mediaMimeType: "application/pdf",
      mediaSizeBytes: 245760,
      encrypted: true,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-member Charlie cannot read encrypted media messages
  await assertFails(
    charlieDb.collection("chats").doc("dm_media").collection("messages").doc("file_1").get()
  );

  // Oversized filename fails schema validation
  await assertFails(
    aliceDb.collection("chats").doc("dm_media").collection("messages").doc("file_bad").set({
      chatId: "dm_media",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderType: "USER",
      messageType: "FILE",
      ciphertext: "cipher==",
      iv: "iv==",
      mediaFileName: "x".repeat(161),
      encrypted: true,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot delete Alice's directory account
  await assertFails(bobDb.collection("directory").doc(ALICE_UID).delete());

  // Alice can delete her own directory profile, messages, and owned AI/DM chat during account deletion
  await assertSucceeds(aliceDb.collection("chats").doc("dm_media").collection("messages").doc("img_1").delete());
  await assertSucceeds(aliceDb.collection("chats").doc("dm_media").delete());
  await assertSucceeds(aliceDb.collection("directory").doc(ALICE_UID).delete());
});

test("Nonexistent DM lookup succeeds before create, deliveryStatus/readBy updates work, chat customization persists, and group members can invite peers", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Getting nonexistent deterministic DM doc before creation must succeed (returns missing snap)
  const dmRef = aliceDb.collection("chats").doc("dm_alice_123_bob_456");
  await assertSucceeds(dmRef.get());

  await assertSucceeds(
    dmRef.set({
      chatType: "DIRECT",
      title: "Bob",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      encryptionAlgorithm: "AES-256-GCM",
      keyFingerprint: "DM01-1122-3344",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice sends DM with deliveryStatus SENT/DELIVERED & readBy
  await assertSucceeds(
    dmRef.collection("messages").doc("dm_msg_1").set({
      chatId: "dm_alice_123_bob_456",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderType: "USER",
      messageType: "TEXT",
      ciphertext: "helloCipher==",
      iv: "helloIv==",
      encrypted: true,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      commentCount: 0,
      deliveryStatus: "DELIVERED",
      readBy: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob marks message as READ
  await assertSucceeds(
    bobDb.collection("chats").doc("dm_alice_123_bob_456").collection("messages").doc("dm_msg_1").update({
      deliveryStatus: "READ",
      readBy: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Charlie cannot mark Bob/Alice DM message as READ
  await assertFails(
    charlieDb.collection("chats").doc("dm_alice_123_bob_456").collection("messages").doc("dm_msg_1").update({
      deliveryStatus: "READ",
      readBy: [ALICE_UID, BOB_UID, CHARLIE_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Per-chat customization fields in PrivateUserDoc
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("chat_prefs_dm_alice_123_bob_456").set({
      userId: ALICE_UID,
      docType: "CHAT_PREF",
      chatId: "dm_alice_123_bob_456",
      muted: false,
      soundEnabled: true,
      vibrateEnabled: true,
      wallpaperTheme: "MIDNIGHT_AURORA",
      bubbleAccent: "EMERALD",
      bubbleShape: "SOFT",
      fontScale: "LARGE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Group member (Bob) can invite Charlie to GROUP without removing existing members
  const grpRefAlice = aliceDb.collection("chats").doc("grp_invite_test");
  await assertSucceeds(
    grpRefAlice.set({
      chatType: "GROUP",
      title: "Team Nova",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      encryptionAlgorithm: "AES-256-GCM",
      keyFingerprint: "GR01-9988-7766",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("chats").doc("grp_invite_test").update({
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Bob cannot remove Alice while inviting
  await assertFails(
    bobDb.collection("chats").doc("grp_invite_test").update({
      memberUids: [BOB_UID, CHARLIE_UID],
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("Polls (creation and live voting), pinned messages, and online presence updates work securely", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Presence toggle: online true -> false ("Был недавно")
  await assertSucceeds(
    aliceDb.collection("directory").doc(ALICE_UID).set({
      userId: ALICE_UID,
      novaId: "ID-2002002",
      displayName: "Alice",
      status: "ONLINE",
      discoverable: true,
      online: true,
      lastSeenAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("directory").doc(ALICE_UID).update({
      online: false,
      lastSeenAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Create group chat and POLL message
  await assertSucceeds(
    aliceDb.collection("chats").doc("grp_poll_pin").set({
      chatType: "GROUP",
      title: "Nova Polls",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      encryptionAlgorithm: "AES-256-GCM",
      keyFingerprint: "PL01-1122-3344",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("chats").doc("grp_poll_pin").collection("messages").doc("poll_1").set({
      chatId: "grp_poll_pin",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderType: "USER",
      messageType: "POLL",
      ciphertext: "pollTitleCipher==",
      iv: "pollTitleIv==",
      pollQuestion: "Когда проводим релиз Nova?",
      pollOptions: ["Сегодня вечером", "Завтра утром", "В пятницу"],
      pollVotes: { "0": [ALICE_UID] },
      pollMultipleChoice: false,
      encrypted: true,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      commentCount: 0,
      deliveryStatus: "DELIVERED",
      readBy: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob (member) votes in real time
  await assertSucceeds(
    bobDb.collection("chats").doc("grp_poll_pin").collection("messages").doc("poll_1").update({
      pollVotes: { "0": [ALICE_UID], "1": [BOB_UID] },
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Charlie (non-member) cannot vote
  await assertFails(
    charlieDb.collection("chats").doc("grp_poll_pin").collection("messages").doc("poll_1").update({
      pollVotes: { "2": [CHARLIE_UID] },
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Bob (member of GROUP) can pin and unpin a message
  await assertSucceeds(
    bobDb.collection("chats").doc("grp_poll_pin").update({
      pinnedMessageId: "poll_1",
      pinnedMessagePreview: "📊 Опрос: Когда проводим релиз Nova?",
      pinnedSenderName: "Alice",
      updatedAt: new Date(Date.now() - 250),
    })
  );
  await assertSucceeds(
    aliceDb.collection("chats").doc("grp_poll_pin").update({
      pinnedMessageId: "",
      pinnedMessagePreview: "",
      pinnedSenderName: "",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Charlie (non-member) cannot pin messages
  await assertFails(
    charlieDb.collection("chats").doc("grp_poll_pin").update({
      pinnedMessageId: "poll_1",
      pinnedMessagePreview: "hack",
      pinnedSenderName: "Charlie",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Leave group (member removal and owner transfer), VIDEO_NOTE, UserStatusStory, and Calls enforce security rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Directory profile with customStatus
  await assertSucceeds(
    aliceDb.collection("directory").doc(ALICE_UID).set({
      userId: ALICE_UID,
      novaId: "ID-7001001",
      displayName: "Алиса",
      status: "ONLINE",
      customStatus: "На связи ⚡",
      discoverable: true,
      online: true,
      lastSeenAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Create a 3-member group
  await assertSucceeds(
    aliceDb.collection("chats").doc("grp_leave_test").set({
      chatType: "GROUP",
      title: "Nova Builders",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      publicRoom: false,
      encryptionAlgorithm: "AES-256-GCM",
      keyFingerprint: "LV01-1122-3344",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Telegram-style VIDEO_NOTE ("Кружок") message creation
  await assertSucceeds(
    aliceDb.collection("chats").doc("grp_leave_test").collection("messages").doc("vnote_1").set({
      chatId: "grp_leave_test",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Алиса",
      senderType: "USER",
      messageType: "VIDEO_NOTE",
      ciphertext: "circleCipher==",
      iv: "circleIv==",
      mediaUrl: "inline://e2ee",
      mediaIv: "circleBytesIv==",
      mediaFileName: "circle_1.mp4",
      mediaMimeType: "video/mp4",
      mediaDurationMs: 6400,
      mediaSizeBytes: 120400,
      mediaInlineBase64: "ZGF0YQ==",
      encrypted: true,
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      publicRoom: false,
      reactions: {},
      commentCount: 0,
      deliveryStatus: "DELIVERED",
      readBy: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot remove Charlie when leaving
  await assertFails(
    bobDb.collection("chats").doc("grp_leave_test").update({
      memberUids: [ALICE_UID],
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Bob can leave group by removing only himself
  await assertSucceeds(
    bobDb.collection("chats").doc("grp_leave_test").update({
      memberUids: [ALICE_UID, CHARLIE_UID],
      updatedAt: new Date(Date.now() - 700),
    })
  );

  // Owner (Alice) can leave group while transferring ownerId to Charlie
  await assertSucceeds(
    aliceDb.collection("chats").doc("grp_leave_test").update({
      memberUids: [CHARLIE_UID],
      ownerId: CHARLIE_UID,
      updatedAt: new Date(Date.now() - 600),
    })
  );

  // UserStatusStory: Alice creates, Bob views and updates viewedBy, Bob cannot delete Alice's story
  await assertSucceeds(
    aliceDb.collection("statuses").doc("story_alice_1").set({
      authorUid: ALICE_UID,
      authorName: "Алиса",
      authorNovaId: "ID-7001001",
      text: "Тестируем кружки и звонки в Nova!",
      emoji: "🚀",
      backgroundId: "aurora",
      viewedBy: [ALICE_UID],
      active: true,
      expiresAtMillis: Date.now() + 86400000,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("statuses").where("active", "==", true).get()
  );
  await assertSucceeds(
    bobDb.collection("statuses").doc("story_alice_1").update({
      viewedBy: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    bobDb.collection("statuses").doc("story_alice_1").delete()
  );
  await assertSucceeds(
    aliceDb.collection("statuses").doc("story_alice_1").delete()
  );

  // Calls: Alice initiates VIDEO call to Bob
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_ab_1").set({
      callerUid: ALICE_UID,
      callerName: "Алиса",
      calleeUid: BOB_UID,
      calleeName: "Bob",
      memberUids: [ALICE_UID, BOB_UID],
      callType: "VIDEO",
      status: "RINGING",
      mutedByUids: [],
      videoEnabledByUids: [ALICE_UID],
      durationSec: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob accepts, then ends call; Charlie cannot read or join the call
  await assertFails(charlieDb.collection("calls").doc("call_ab_1").get());
  await assertSucceeds(
    bobDb.collection("calls").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("calls").doc("call_ab_1").update({
      status: "ACTIVE",
      videoEnabledByUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_ab_1").update({
      status: "ENDED",
      endedByUid: ALICE_UID,
      durationSec: 42,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Report resolution verdicts (PARDONED / WARNED) and message deletion enforce rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Create two reports by Alice
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_pardon").set({
      reporterUid: ALICE_UID,
      reporterName: "Алиса",
      targetUid: BOB_UID,
      targetName: "Bob",
      reason: "Спам",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_warn").set({
      reporterUid: ALICE_UID,
      reporterName: "Алиса",
      targetUid: CHARLIE_UID,
      targetName: "Charlie",
      reason: "Оскорбления",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Pardon decision succeeds
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_pardon").update({
      status: "RESOLVED",
      resolutionDecision: "PARDONED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid decision fails
  await assertFails(
    aliceDb.collection("reports").doc("rep_warn").update({
      status: "RESOLVED",
      resolutionDecision: "UNKNOWN_ACTION",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Issue warning decision with note succeeds
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_warn").update({
      status: "RESOLVED",
      resolutionDecision: "WARNED",
      resolutionNote: "Первое предупреждение за тон общения",
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Chat owner and message author can delete messages; outsider cannot
  await assertSucceeds(
    aliceDb.collection("chats").doc("grp_del_test").set({
      chatType: "GROUP",
      title: "Delete Group",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      encryptionAlgorithm: "AES-256-GCM",
      keyFingerprint: "DL01-1122-3344",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("chats").doc("grp_del_test").collection("messages").doc("m_bob").set({
      chatId: "grp_del_test",
      authorUid: BOB_UID,
      senderId: BOB_UID,
      senderName: "Bob",
      senderType: "USER",
      messageType: "TEXT",
      ciphertext: "cipher==",
      iv: "iv==",
      encrypted: true,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    charlieDb.collection("chats").doc("grp_del_test").collection("messages").doc("m_bob").delete()
  );
  // Group owner Alice can delete Bob's message in her group
  await assertSucceeds(
    aliceDb.collection("chats").doc("grp_del_test").collection("messages").doc("m_bob").delete()
  );
});

test("35 MB media limit, direct chat delete, channel leave, and group member removal enforce rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Direct chat between Alice and Bob
  await assertSucceeds(
    aliceDb.collection("chats").doc("dm_limit_test").set({
      chatType: "DIRECT",
      title: "Alice & Bob",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      encryptionAlgorithm: "AES-256-GCM",
      keyFingerprint: "LM01-1122-3344",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Exact 35 MB (36700160 bytes) succeeds
  await assertSucceeds(
    aliceDb.collection("chats").doc("dm_limit_test").collection("messages").doc("vid_35mb").set({
      chatId: "dm_limit_test",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Алиса",
      senderType: "USER",
      messageType: "VIDEO",
      ciphertext: "cipher==",
      iv: "iv==",
      mediaUrl: "https://firebasestorage.googleapis.com/v0/b/nova/o/vid.enc",
      mediaSizeBytes: 36700160,
      encrypted: true,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 35 MB + 1 byte (36700161) fails
  await assertFails(
    aliceDb.collection("chats").doc("dm_limit_test").collection("messages").doc("vid_over").set({
      chatId: "dm_limit_test",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Алиса",
      senderType: "USER",
      messageType: "VIDEO",
      ciphertext: "cipher==",
      iv: "iv==",
      mediaUrl: "https://firebasestorage.googleapis.com/v0/b/nova/o/vid2.enc",
      mediaSizeBytes: 36700161,
      encrypted: true,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Outsider Charlie cannot delete direct chat
  await assertFails(charlieDb.collection("chats").doc("dm_limit_test").delete());

  // Peer Bob can delete Alice's message inside their DIRECT chat, while outsider Charlie cannot
  await assertSucceeds(
    aliceDb.collection("chats").doc("dm_limit_test").collection("messages").doc("dm_del_msg").set({
      chatId: "dm_limit_test",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Алиса",
      senderType: "USER",
      messageType: "TEXT",
      ciphertext: "cipher==",
      iv: "iv==",
      encrypted: true,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    charlieDb.collection("chats").doc("dm_limit_test").collection("messages").doc("dm_del_msg").delete()
  );
  await assertSucceeds(
    bobDb.collection("chats").doc("dm_limit_test").collection("messages").doc("dm_del_msg").delete()
  );

  // Non-owner member Bob can delete direct chat
  await assertSucceeds(bobDb.collection("chats").doc("dm_limit_test").delete());

  // Channel leave by non-owner member & owner transfer
  await assertSucceeds(
    aliceDb.collection("chats").doc("ch_leave_test").set({
      chatType: "CHANNEL",
      title: "Leave Channel",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      publicRoom: true,
      encryptionAlgorithm: "AES-256-GCM",
      keyFingerprint: "CH01-1122-3344",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("chats").doc("ch_leave_test").update({
      memberUids: [ALICE_UID, CHARLIE_UID],
      updatedAt: new Date(Date.now() - 800),
    })
  );
  await assertSucceeds(
    aliceDb.collection("chats").doc("ch_leave_test").update({
      memberUids: [CHARLIE_UID],
      ownerId: CHARLIE_UID,
      updatedAt: new Date(Date.now() - 700),
    })
  );

  // Group owner can remove a member while non-owner cannot
  await assertSucceeds(
    aliceDb.collection("chats").doc("grp_kick_test").set({
      chatType: "GROUP",
      title: "Kick Test",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      publicRoom: false,
      encryptionAlgorithm: "AES-256-GCM",
      keyFingerprint: "GK01-1122-3344",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("chats").doc("grp_kick_test").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 600),
    })
  );
  await assertSucceeds(
    aliceDb.collection("chats").doc("grp_kick_test").update({
      memberUids: [ALICE_UID, CHARLIE_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("DIRECT chat allows remaining member to restore peer after leave, blocks 3rd member, and supports concurrent reactions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Alice creates a 1-on-1 DM where Bob initially left (only Alice remains)
  await assertSucceeds(
    aliceDb.collection("chats").doc("dm_restore_test").set({
      chatType: "DIRECT",
      title: "Bob",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      publicRoom: false,
      encryptionAlgorithm: "AES-256-GCM",
      keyFingerprint: "DR01-1122-3344",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice restores Bob into the DIRECT chat
  await assertSucceeds(
    aliceDb.collection("chats").doc("dm_restore_test").update({
      memberUids: [ALICE_UID, BOB_UID],
      lastMessagePreview: "Собеседник снова добавлен",
      lastMessageSenderName: "Alice",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Adding a 3rd member to a DIRECT chat is rejected
  await assertFails(
    aliceDb.collection("chats").doc("dm_restore_test").update({
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Both Alice and Bob see the restored DM and can react to messages
  await assertSucceeds(
    aliceDb.collection("chats").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("chats").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("chats").doc("dm_restore_test").collection("messages").doc("m_react").set({
      chatId: "dm_restore_test",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderType: "USER",
      messageType: "TEXT",
      ciphertext: "cipher==",
      iv: "iv==",
      encrypted: true,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("chats").doc("dm_restore_test").collection("messages").doc("m_react").update({
      reactions: { "👍": [BOB_UID] },
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    aliceDb.collection("chats").doc("dm_restore_test").collection("messages").doc("m_react").update({
      reactions: { "👍": [BOB_UID, ALICE_UID], "🔥": [ALICE_UID] },
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    charlieDb.collection("chats").doc("dm_restore_test").collection("messages").doc("m_react").update({
      reactions: { "👍": [CHARLIE_UID] },
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Message delivery & read timestamps (SENT -> DELIVERED -> READ) and newly-invited member poll voting", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("chats").doc("dm_receipts").set({
      chatType: "DIRECT",
      title: "Alice & Bob",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      encryptionAlgorithm: "NONE",
      keyFingerprint: "RC01-1122-3344",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice sends a message in SENT state
  await assertSucceeds(
    aliceDb.collection("chats").doc("dm_receipts").collection("messages").doc("msg_1").set({
      chatId: "dm_receipts",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderType: "USER",
      messageType: "TEXT",
      ciphertext: "Привет, проверь статус!",
      iv: "",
      encrypted: false,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      commentCount: 0,
      deliveryStatus: "SENT",
      readBy: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future deliveredAt timestamp is rejected
  await assertFails(
    bobDb.collection("chats").doc("dm_receipts").collection("messages").doc("msg_1").update({
      deliveryStatus: "DELIVERED",
      deliveredAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-member Charlie cannot update delivery/read status
  await assertFails(
    charlieDb.collection("chats").doc("dm_receipts").collection("messages").doc("msg_1").update({
      deliveryStatus: "DELIVERED",
      deliveredAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob's device marks message DELIVERED with deliveredAt timestamp
  const deliveredTime = new Date(Date.now() - 2000);
  await assertSucceeds(
    bobDb.collection("chats").doc("dm_receipts").collection("messages").doc("msg_1").update({
      deliveryStatus: "DELIVERED",
      deliveredAt: deliveredTime,
      updatedAt: deliveredTime,
    })
  );

  // Bob opens chat and marks message READ with readAt + readBy
  const readTime = new Date(Date.now() - 1000);
  await assertSucceeds(
    bobDb.collection("chats").doc("dm_receipts").collection("messages").doc("msg_1").update({
      deliveryStatus: "READ",
      readBy: [ALICE_UID, BOB_UID],
      readAt: readTime,
      updatedAt: readTime,
    })
  );

  // Downgrading a READ message back to DELIVERED or SENT is blocked
  await assertFails(
    bobDb.collection("chats").doc("dm_receipts").collection("messages").doc("msg_1").update({
      deliveryStatus: "DELIVERED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Group poll: Alice invites Charlie AFTER poll was created, and Charlie can still vote
  await assertSucceeds(
    aliceDb.collection("chats").doc("grp_late_poll").set({
      chatType: "GROUP",
      title: "Late Poll Group",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      encryptionAlgorithm: "NONE",
      keyFingerprint: "LP01-1122-3344",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("chats").doc("grp_late_poll").collection("messages").doc("poll_late").set({
      chatId: "grp_late_poll",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderType: "USER",
      messageType: "POLL",
      ciphertext: "Опрос: Выбор дизайна",
      iv: "",
      pollQuestion: "Выбор дизайна",
      pollOptions: ["Discord + Telegram", "Классика"],
      pollVotes: {},
      pollMultipleChoice: false,
      encrypted: false,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      commentCount: 0,
      deliveryStatus: "SENT",
      readBy: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invite Charlie to the group
  await assertSucceeds(
    aliceDb.collection("chats").doc("grp_late_poll").update({
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Charlie (now in chats/{chatId}.memberUids) votes in the existing poll
  await assertSucceeds(
    charlieDb.collection("chats").doc("grp_late_poll").collection("messages").doc("poll_late").update({
      pollVotes: { "0": [CHARLIE_UID] },
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("Telegram reply quotes, forwarded messages, and author message editing enforce rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("chats").doc("dm_tg_features").set({
      chatType: "DIRECT",
      title: "Alice & Bob",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      encryptionAlgorithm: "NONE",
      keyFingerprint: "TG01-1122-3344",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice sends reply quote message
  await assertSucceeds(
    aliceDb.collection("chats").doc("dm_tg_features").collection("messages").doc("msg_reply").set({
      chatId: "dm_tg_features",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderType: "USER",
      messageType: "TEXT",
      ciphertext: "Согласна, давай в 18:00!",
      iv: "",
      replyToMessageId: "msg_orig",
      replyToSenderName: "Bob",
      replyToPreview: "Во сколько созвон?",
      edited: false,
      encrypted: false,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      commentCount: 0,
      deliveryStatus: "SENT",
      readBy: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice edits her own message with edited: true
  await assertSucceeds(
    aliceDb.collection("chats").doc("dm_tg_features").collection("messages").doc("msg_reply").update({
      ciphertext: "Согласна, давай в 18:30!",
      iv: "",
      edited: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot edit Alice's message content
  await assertFails(
    bobDb.collection("chats").doc("dm_tg_features").collection("messages").doc("msg_reply").update({
      ciphertext: "Взломано",
      iv: "",
      edited: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob sends a forwarded message with forwardedFromName
  await assertSucceeds(
    bobDb.collection("chats").doc("dm_tg_features").collection("messages").doc("msg_fwd").set({
      chatId: "dm_tg_features",
      authorUid: BOB_UID,
      senderId: BOB_UID,
      senderName: "Bob",
      senderType: "USER",
      messageType: "TEXT",
      ciphertext: "Важное объявление из канала",
      iv: "",
      forwardedFromName: "Канал Nova",
      encrypted: false,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      reactionEmojis: [],
      commentCount: 0,
      deliveryStatus: "SENT",
      readBy: [BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Message reactionEmojis array, WebRTC call SDP/ICE, and public/private group & channel invite links enforce rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // 1. Private channel with username + inviteCode + chatInvites lookup
  await assertSucceeds(
    aliceDb.collection("chats").doc("ch_private_links").set({
      chatType: "CHANNEL",
      title: "Private Dev Channel",
      description: "Updates",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      publicRoom: false,
      username: "dev_private_ch",
      inviteCode: "inv_abc12345",
      encryptionAlgorithm: "NONE",
      keyFingerprint: "CH01-1122-3344",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("chatInvites").doc("inv_inv_abc12345").set({
      chatId: "ch_private_links",
      chatType: "CHANNEL",
      title: "Private Dev Channel",
      publicRoom: false,
      username: "dev_private_ch",
      inviteCode: "inv_abc12345",
      ownerId: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // chatInvites listing is blocked to protect private rooms, while direct get succeeds
  await assertFails(bobDb.collection("chatInvites").get());
  await assertSucceeds(bobDb.collection("chatInvites").doc("inv_inv_abc12345").get());

  // Bob can join the private channel via inviteCode rule (adding only himself)
  await assertSucceeds(
    bobDb.collection("chats").doc("ch_private_links").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 4000),
    })
  );

  // Alice sends a channel post and Bob reacts with reactionEmojis array
  await assertSucceeds(
    aliceDb.collection("chats").doc("ch_private_links").collection("messages").doc("post_1").set({
      chatId: "ch_private_links",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderType: "USER",
      messageType: "POST",
      ciphertext: "Новый релиз!",
      iv: "",
      encrypted: false,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      reactionEmojis: [],
      commentCount: 0,
      deliveryStatus: "SENT",
      readBy: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("chats").doc("ch_private_links").collection("messages").doc("post_1").update({
      reactions: { "🔥": [BOB_UID] },
      reactionEmojis: ["🔥"],
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Charlie (not a member of private channel) cannot react
  await assertFails(
    charlieDb.collection("chats").doc("ch_private_links").collection("messages").doc("post_1").update({
      reactions: { "👍": [CHARLIE_UID] },
      reactionEmojis: ["👍"],
      updatedAt: new Date(Date.now() - 2500),
    })
  );

  // 2. WebRTC Call SDP offer/answer + ICE candidates
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_rtc_1").set({
      callerUid: ALICE_UID,
      callerName: "Alice",
      calleeUid: BOB_UID,
      calleeName: "Bob",
      memberUids: [ALICE_UID, BOB_UID],
      callType: "VIDEO",
      status: "RINGING",
      sdpOffer: "v=0\r\no=- 123 2 IN IP4 127.0.0.1\r\n",
      offerByUid: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("calls").doc("call_rtc_1").update({
      status: "ACTIVE",
      sdpAnswer: "v=0\r\no=- 456 2 IN IP4 127.0.0.1\r\n",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("calls").doc("call_rtc_1").collection("candidates").doc("ice_1").set({
      senderUid: ALICE_UID,
      sdpMid: "0",
      sdpMLineIndex: 0,
      candidate: "candidate:1 1 UDP 2122252543 192.168.1.2 54321 typ host",
      createdAt: now,
    })
  );

  // Charlie cannot add ICE candidates to Alice & Bob's call
  await assertFails(
    charlieDb.collection("calls").doc("call_rtc_1").collection("candidates").doc("ice_bad").set({
      senderUid: CHARLIE_UID,
      sdpMid: "0",
      sdpMLineIndex: 0,
      candidate: "candidate:fake",
      createdAt: now,
    })
  );
});

test("Directory privacy settings (lastSeenVisibility, groupInvitePolicy) and 3-char username pass validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("directory").doc(ALICE_UID).set({
      userId: ALICE_UID,
      novaId: "ID-888111",
      displayName: "Алиса",
      username: "ali",
      status: "ONLINE",
      discoverable: true,
      lastSeenVisibility: "CONTACTS",
      groupInvitePolicy: "NOBODY",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid privacy audience value rejected
  await assertFails(
    aliceDb.collection("directory").doc(ALICE_UID).update({
      lastSeenVisibility: "STRANGERS",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Updating to valid EVERYONE / CONTACTS succeeds
  await assertSucceeds(
    aliceDb.collection("directory").doc(ALICE_UID).update({
      lastSeenVisibility: "NOBODY",
      groupInvitePolicy: "CONTACTS",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("App updates feed: all users can get and list releases, validated client v_N announcements succeed, invalid/unauth writes fail", async () => {
  const now = new Date(Date.now() - 3000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("appUpdates").doc("v_2").set({
      versionCode: 2,
      versionName: "1.1",
      title: "Обновление Notechat 1.1",
      changelog: "Улучшены уведомления и безопасность",
      releaseUrl: "https://notechat.me/releases/v2",
      isMandatory: false,
      publishedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // Mirrors NotechatUpdateManager.checkForUpdates & real-time listener for all users
  await assertSucceeds(aliceDb.collection("appUpdates").doc("v_2").get());
  await assertSucceeds(
    aliceDb.collection("appUpdates").orderBy("versionCode", "desc").limit(3).get()
  );
  await assertSucceeds(unauthDb.collection("appUpdates").doc("v_2").get());
  await assertSucceeds(
    unauthDb.collection("appUpdates").orderBy("versionCode", "desc").limit(3).get()
  );

  // Client running newer v_3 can announce it so all users receive it
  await assertSucceeds(
    aliceDb.collection("appUpdates").doc("v_3").set({
      versionCode: 3,
      versionName: "1.2",
      title: "Обновление Notechat 1.2",
      changelog: "Автоматическая рассылка обновлений",
      publishedByUid: ALICE_UID,
      publishedAt: new Date(Date.now() - 1000),
      createdAt: new Date(Date.now() - 1000),
    })
  );
  // All users (including Bob and unauth) can immediately read v_3
  await assertSucceeds(bobDb.collection("appUpdates").doc("v_3").get());
  await assertSucceeds(unauthDb.collection("appUpdates").doc("v_3").get());

  // Unauthenticated writes, mismatched doc IDs, spoofing UID, and deletes remain denied
  await assertFails(
    unauthDb.collection("appUpdates").doc("v_4").set({
      versionCode: 4,
      versionName: "1.3",
    })
  );
  await assertFails(
    aliceDb.collection("appUpdates").doc("release_v3").set({
      versionCode: 3,
      versionName: "1.2",
    })
  );
  await assertFails(
    unauthDb.collection("appUpdates").doc("v_2").delete()
  );
});

test("Self-destruct timer messages succeed in DIRECT chats, start countdown once on read, reject GROUP/CHANNEL, and allow member deletion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("chats").doc("dm_destruct_test").set({
      chatType: "DIRECT",
      title: "Secret DM",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      encryptionAlgorithm: "AES-256-GCM",
      keyFingerprint: "FP-DM-SEC",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("chats").doc("grp_destruct_test").set({
      chatType: "GROUP",
      title: "Public Group",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      encryptionAlgorithm: "AES-256-GCM",
      keyFingerprint: "FP-GRP-SEC",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Self-destruct rejected in GROUP chats
  await assertFails(
    aliceDb.collection("chats").doc("grp_destruct_test").collection("messages").doc("m_bad_grp").set({
      chatId: "grp_destruct_test",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderType: "USER",
      messageType: "TEXT",
      ciphertext: "Not allowed here",
      iv: "",
      encrypted: false,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      commentCount: 0,
      selfDestructSec: 15,
      destructAtMillis: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Self-destruct succeeds in DIRECT chat
  const msgRef = aliceDb.collection("chats").doc("dm_destruct_test").collection("messages").doc("m_secret_1");
  await assertSucceeds(
    msgRef.set({
      chatId: "dm_destruct_test",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderType: "USER",
      messageType: "TEXT",
      ciphertext: "Одноразовый пароль: 9182",
      iv: "",
      encrypted: false,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      commentCount: 0,
      selfDestructSec: 15,
      destructAtMillis: 0,
      deliveryStatus: "SENT",
      readBy: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Negative selfDestructSec rejected
  await assertFails(
    aliceDb.collection("chats").doc("dm_destruct_test").collection("messages").doc("m_neg").set({
      chatId: "dm_destruct_test",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderType: "USER",
      messageType: "TEXT",
      ciphertext: "Bad",
      iv: "",
      encrypted: false,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      reactions: {},
      commentCount: 0,
      selfDestructSec: -5,
      destructAtMillis: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Recipient Bob views message -> marks read and sets destructAtMillis once
  const destructAt = Date.now() + 15000;
  await assertSucceeds(
    bobDb.collection("chats").doc("dm_destruct_test").collection("messages").doc("m_secret_1").update({
      deliveryStatus: "READ",
      readBy: [ALICE_UID, BOB_UID],
      readAt: new Date(Date.now() - 1000),
      destructAtMillis: destructAt,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot extend or reset destructAtMillis after timer already started
  await assertFails(
    bobDb.collection("chats").doc("dm_destruct_test").collection("messages").doc("m_secret_1").update({
      destructAtMillis: destructAt + 60000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Non-member Charlie cannot delete DM secret message
  await assertFails(
    charlieDb.collection("chats").doc("dm_destruct_test").collection("messages").doc("m_secret_1").delete()
  );

  // Recipient Bob (DM member) CAN automatically delete expired message
  await assertSucceeds(
    bobDb.collection("chats").doc("dm_destruct_test").collection("messages").doc("m_secret_1").delete()
  );
});

test("Directory profile city and birthday fields validate lengths and restrict updates to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("directory").doc(ALICE_UID).set({
      userId: ALICE_UID,
      novaId: "ID-771122",
      displayName: "Алиса",
      city: "Москва",
      birthday: "14.05.1998",
      status: "ONLINE",
      discoverable: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("directory").doc(ALICE_UID).update({
      city: "Санкт-Петербург",
      birthday: "15 мая",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    bobDb.collection("directory").doc(ALICE_UID).update({
      city: "Подмена",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("directory").doc(ALICE_UID).update({
      birthday: "x".repeat(40),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Group calls in GROUP chats enforce membership, allow joining/leaving/muting, and block non-members or DM hijacks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("chats").doc("grp_call_room").set({
      chatType: "GROUP",
      title: "Команда Notechat",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      encryptionAlgorithm: "AES-256-GCM",
      keyFingerprint: "FP-GRP-CALL",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-member Charlie cannot create a group call in Alice & Bob's group
  await assertFails(
    charlieDb.collection("calls").doc("gcall_bad_1").set({
      callerUid: CHARLIE_UID,
      callerName: "Charlie",
      calleeUid: "grp_call_room",
      calleeName: "Команда Notechat",
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      callType: "VOICE",
      status: "ACTIVE",
      groupCall: true,
      chatId: "grp_call_room",
      chatTitle: "Команда Notechat",
      activeParticipantUids: [CHARLIE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice starts group voice call in grp_call_room
  await assertSucceeds(
    aliceDb.collection("calls").doc("gcall_1").set({
      callerUid: ALICE_UID,
      callerName: "Alice",
      calleeUid: "grp_call_room",
      calleeName: "Команда Notechat",
      memberUids: [ALICE_UID, BOB_UID],
      callType: "VOICE",
      status: "ACTIVE",
      groupCall: true,
      chatId: "grp_call_room",
      chatTitle: "Команда Notechat",
      activeParticipantUids: [ALICE_UID],
      activeParticipantNames: { [ALICE_UID]: "Alice" },
      mutedByUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-member Charlie cannot read or join gcall_1
  await assertFails(charlieDb.collection("calls").doc("gcall_1").get());
  await assertFails(
    charlieDb.collection("calls").doc("gcall_1").update({
      activeParticipantUids: [ALICE_UID, CHARLIE_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Member Bob can join group call and toggle mute
  await assertSucceeds(
    bobDb.collection("calls").doc("gcall_1").update({
      status: "ACTIVE",
      activeParticipantUids: [ALICE_UID, BOB_UID],
      activeParticipantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      mutedByUids: [BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Member Bob leaves without ending the call while Alice remains, then Alice ends it
  await assertSucceeds(
    bobDb.collection("calls").doc("gcall_1").update({
      activeParticipantUids: [ALICE_UID],
      updatedAt: new Date(Date.now() - 800),
    })
  );
  await assertSucceeds(
    aliceDb.collection("calls").doc("gcall_1").update({
      status: "ENDED",
      endedByUid: ALICE_UID,
      activeParticipantUids: [],
      durationSec: 42,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Group call mesh signaling subcollection enforces call membership, anti-spoofing, and payload bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("chats").doc("grp_mesh_room").set({
      chatType: "GROUP",
      title: "Mesh Call Room",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      encryptionAlgorithm: "AES-256-GCM",
      keyFingerprint: "FP-GRP-MESH",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("calls").doc("gcall_mesh_1").set({
      callerUid: ALICE_UID,
      callerName: "Alice",
      calleeUid: "grp_mesh_room",
      calleeName: "Mesh Call Room",
      memberUids: [ALICE_UID, BOB_UID],
      callType: "VOICE",
      status: "ACTIVE",
      groupCall: true,
      chatId: "grp_mesh_room",
      chatTitle: "Mesh Call Room",
      activeParticipantUids: [ALICE_UID, BOB_UID],
      activeParticipantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      mutedByUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice sends OFFER to Bob
  await assertSucceeds(
    aliceDb.collection("calls").doc("gcall_mesh_1").collection("signals").doc("sig_offer_1").set({
      senderUid: ALICE_UID,
      targetUid: BOB_UID,
      signalType: "OFFER",
      sdp: "v=0\r\no=- 123 2 IN IP4 127.0.0.1\r\n",
      sdpMid: "",
      sdpMLineIndex: 0,
      candidate: "",
      createdAt: now,
    })
  );

  // Bob can query his directed signals and reply with ANSWER and ICE
  await assertSucceeds(
    bobDb.collection("calls").doc("gcall_mesh_1").collection("signals").where("targetUid", "==", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("calls").doc("gcall_mesh_1").collection("signals").doc("sig_ans_1").set({
      senderUid: BOB_UID,
      targetUid: ALICE_UID,
      signalType: "ANSWER",
      sdp: "v=0\r\no=- 456 2 IN IP4 127.0.0.1\r\n",
      sdpMid: "",
      sdpMLineIndex: 0,
      candidate: "",
      createdAt: new Date(Date.now() - 1500),
    })
  );
  await assertSucceeds(
    bobDb.collection("calls").doc("gcall_mesh_1").collection("signals").doc("sig_ice_1").set({
      senderUid: BOB_UID,
      targetUid: ALICE_UID,
      signalType: "ICE",
      sdp: "",
      sdpMid: "0",
      sdpMLineIndex: 0,
      candidate: "candidate:1 1 UDP 2122252543 192.168.1.2 54321 typ host",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Self-signal, non-member target, or spoofed senderUid rejected
  await assertFails(
    aliceDb.collection("calls").doc("gcall_mesh_1").collection("signals").doc("sig_self").set({
      senderUid: ALICE_UID,
      targetUid: ALICE_UID,
      signalType: "OFFER",
      sdp: "v=0",
      sdpMid: "",
      sdpMLineIndex: 0,
      candidate: "",
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("calls").doc("gcall_mesh_1").collection("signals").doc("sig_outsider").set({
      senderUid: ALICE_UID,
      targetUid: CHARLIE_UID,
      signalType: "OFFER",
      sdp: "v=0",
      sdpMid: "",
      sdpMLineIndex: 0,
      candidate: "",
      createdAt: now,
    })
  );
  await assertFails(
    charlieDb.collection("calls").doc("gcall_mesh_1").collection("signals").doc("sig_charlie").set({
      senderUid: CHARLIE_UID,
      targetUid: ALICE_UID,
      signalType: "OFFER",
      sdp: "v=0",
      sdpMid: "",
      sdpMLineIndex: 0,
      candidate: "",
      createdAt: now,
    })
  );
  await assertFails(
    charlieDb.collection("calls").doc("gcall_mesh_1").collection("signals").where("targetUid", "==", CHARLIE_UID).get()
  );

  // Target Bob can consume/delete signal sent to him
  await assertSucceeds(
    bobDb.collection("calls").doc("gcall_mesh_1").collection("signals").doc("sig_offer_1").delete()
  );
});

test("Chat mini-games: member create/join/move/finish with terminal lock, outsider denial, and GAME message", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const t0 = new Date(Date.now() - 5000);

  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("chats").doc("game_room_1").set({
      chatType: "DIRECT",
      title: "Alice & Bob",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      encryptionAlgorithm: "ECDH-AES-GCM",
      keyFingerprint: "FP-GAME-1",
      createdAt: t0,
      updatedAt: t0,
    });
  });

  // 1. Alice creates a WAITING Tic-Tac-Toe session inside the chat
  await assertSucceeds(
    aliceDb.collection("chats").doc("game_room_1").collection("games").doc("ttt_1").set({
      chatId: "game_room_1",
      gameType: "TICTACTOE",
      status: "WAITING",
      creatorUid: ALICE_UID,
      creatorName: "Алиса",
      opponentUid: "",
      opponentName: "",
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      turnUid: ALICE_UID,
      boardState: ".........",
      roundNumber: 1,
      winnerUid: "",
      resultNote: "",
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Linked MessageType.GAME message in chat succeeds
  await assertSucceeds(
    aliceDb.collection("chats").doc("game_room_1").collection("messages").doc("msg_game_1").set({
      chatId: "game_room_1",
      authorUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Алиса",
      senderType: "USER",
      messageType: "GAME",
      gameId: "ttt_1",
      ciphertext: "🎮 Крестики-нолики 3×3",
      iv: "",
      encrypted: false,
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      commentCount: 0,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Outsider Charlie cannot create, read, cross-user list, unfiltered list, or join
  await assertFails(
    charlieDb.collection("chats").doc("game_room_1").collection("games").doc("ttt_1").get()
  );
  await assertFails(
    charlieDb.collection("chats").doc("game_room_1").collection("games").get()
  );
  await assertFails(
    charlieDb.collection("chats").doc("game_room_1").collection("games").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    charlieDb.collection("chats").doc("game_room_1").collection("games").doc("ttt_1").update({
      opponentUid: CHARLIE_UID,
      opponentName: "Чарли",
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 2. Bob joins the game as opponent
  await assertSucceeds(
    bobDb.collection("chats").doc("game_room_1").collection("games").doc("ttt_1").update({
      opponentUid: BOB_UID,
      opponentName: "Боб",
      status: "ACTIVE",
      turnUid: ALICE_UID,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // 3. Alice plays & finishes the game
  await assertSucceeds(
    aliceDb.collection("chats").doc("game_room_1").collection("games").doc("ttt_1").update({
      boardState: "XXXOO....",
      status: "FINISHED",
      turnUid: "",
      winnerUid: ALICE_UID,
      resultNote: "Победа Алиса",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 4. Terminal state lock: finished game cannot be mutated further
  await assertFails(
    bobDb.collection("chats").doc("game_room_1").collection("games").doc("ttt_1").update({
      boardState: "OOOX.....",
      winnerUid: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 5. NIM game creation and move update succeed
  await assertSucceeds(
    aliceDb.collection("chats").doc("game_room_1").collection("games").doc("nim_1").set({
      chatId: "game_room_1",
      gameType: "NIM",
      status: "WAITING",
      creatorUid: ALICE_UID,
      creatorName: "Алиса",
      opponentUid: "",
      opponentName: "",
      memberUids: [ALICE_UID, BOB_UID],
      publicRoom: false,
      turnUid: ALICE_UID,
      boardState: "3,5,7",
      roundNumber: 1,
      winnerUid: "",
      resultNote: "",
      createdAt: t0,
      updatedAt: t0,
    })
  );
  await assertSucceeds(
    bobDb.collection("chats").doc("game_room_1").collection("games").doc("nim_1").update({
      opponentUid: BOB_UID,
      opponentName: "Боб",
      status: "ACTIVE",
      turnUid: ALICE_UID,
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("chats").doc("game_room_1").collection("games").doc("nim_1").update({
      boardState: "1,5,7",
      turnUid: BOB_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Public Video Channels & Public Videos/Shorts: regular users can watch, react, subscribe; spoofing/hijack blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const anonDb = testEnv.unauthenticatedContext().firestore();
  const t0 = new Date(Date.now() - 5000);

  // 1. Alice creates a public VideoChannel
  await assertSucceeds(
    aliceDb.collection("videoChannels").doc("ch_alice_1").set({
      title: "Канал Алисы",
      handle: "@alice_live",
      avatarEmoji: "🎬",
      description: "Короткие влоги и видео для друзей",
      ownerUid: ALICE_UID,
      linkedChatId: "",
      subscriberUids: [ALICE_UID],
      publicChannel: true,
      verified: false,
      accentStartArgb: 0xFF0EA5E9,
      accentEndArgb: 0xFF6366F1,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Verified flag spoofing on channel create is denied
  await assertFails(
    bobDb.collection("videoChannels").doc("ch_bob_fake").set({
      title: "Fake Verified",
      handle: "@fake",
      avatarEmoji: "⚠️",
      description: "",
      ownerUid: BOB_UID,
      subscriberUids: [],
      publicChannel: true,
      verified: true,
      accentStartArgb: 0xFF0EA5E9,
      accentEndArgb: 0xFF6366F1,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // 2. Alice publishes a public Short and a public Regular video
  await assertSucceeds(
    aliceDb.collection("publicVideos").doc("vid_short_1").set({
      title: "Закат над городом",
      description: "Короткий клип для всей ленты",
      author: "Канал Алисы",
      authorUid: ALICE_UID,
      category: "Приключения",
      kind: "SHORT",
      mediaUrl: "https://firebasestorage.googleapis.com/v0/b/demo/o/short1.mp4",
      durationSec: 18,
      channelId: "ch_alice_1",
      channelTitle: "Канал Алисы",
      channelHandle: "@alice_live",
      channelAvatarEmoji: "🎬",
      channelVerified: false,
      visibility: "PUBLIC",
      accentStartArgb: 0xFFEC4899,
      accentEndArgb: 0xFF8B5CF6,
      likedBy: [],
      dislikedBy: [],
      viewCount: 0,
      viewedBy: [],
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Unauthenticated reads are rejected
  await assertFails(
    anonDb.collection("publicVideos").where("visibility", "==", "PUBLIC").get()
  );

  // 3. Ordinary user Bob can list and read public channels and public videos
  await assertSucceeds(
    bobDb.collection("videoChannels").where("publicChannel", "==", true).get()
  );
  await assertSucceeds(
    bobDb.collection("publicVideos").where("visibility", "==", "PUBLIC").get()
  );

  // 4. Bob subscribes to Alice's channel (only his own uid added)
  await assertSucceeds(
    bobDb.collection("videoChannels").doc("ch_alice_1").update({
      subscriberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Bob cannot inject Charlie or rename Alice's channel
  await assertFails(
    bobDb.collection("videoChannels").doc("ch_alice_1").update({
      subscriberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("videoChannels").doc("ch_alice_1").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 5. Bob likes Alice's video, then switches to dislike; cannot like+dislike together or edit title
  await assertSucceeds(
    bobDb.collection("publicVideos").doc("vid_short_1").update({
      likedBy: [BOB_UID],
      dislikedBy: [],
      updatedAt: new Date(Date.now() - 1500),
    })
  );
  await assertSucceeds(
    bobDb.collection("publicVideos").doc("vid_short_1").update({
      likedBy: [],
      dislikedBy: [BOB_UID],
      updatedAt: new Date(Date.now() - 1200),
    })
  );
  await assertFails(
    bobDb.collection("publicVideos").doc("vid_short_1").update({
      likedBy: [BOB_UID],
      dislikedBy: [BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("publicVideos").doc("vid_short_1").update({
      title: "Hacked Title",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("publicVideos").doc("vid_short_1").delete()
  );

  // 5b. Bob records a single view (+1); duplicate or inflated viewCount (+2) or spoofed viewer is rejected
  await assertSucceeds(
    bobDb.collection("publicVideos").doc("vid_short_1").update({
      viewedBy: [BOB_UID],
      viewCount: 1,
      updatedAt: new Date(Date.now() - 900),
    })
  );
  await assertFails(
    bobDb.collection("publicVideos").doc("vid_short_1").update({
      viewedBy: [BOB_UID],
      viewCount: 2,
      updatedAt: new Date(Date.now() - 800),
    })
  );
  await assertFails(
    bobDb.collection("publicVideos").doc("vid_short_1").update({
      viewedBy: [BOB_UID, CHARLIE_UID],
      viewCount: 3,
      updatedAt: new Date(Date.now() - 700),
    })
  );

  // 6. Owner Alice can delete her video
  await assertSucceeds(
    aliceDb.collection("publicVideos").doc("vid_short_1").delete()
  );
});

test("Custom sticker pack cloud backups strictly isolated to owner with schema validation", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const pastTime = new Date(Date.now() - 2000);
  const futureTime = new Date(Date.now() + 60_000);

  const validMeta = {
    userId: ALICE_UID,
    kind: "MANIFEST",
    packIds: ["custom_1"],
    packCount: 1,
    favoritesJson: "[]",
    autoSyncEnabled: true,
    schemaVersion: 1,
    updatedAt: pastTime,
  };
  const validPack = {
    userId: ALICE_UID,
    kind: "PACK",
    packId: "custom_1",
    packJson: JSON.stringify({ id: "custom_1", title: "Мемы", stickers: [] }),
    updatedAt: pastTime,
  };

  // Unauthenticated cannot read or write
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("sticker_backups").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("sticker_backups").doc("meta").set(validMeta)
  );

  // Alice can create/update/read/list her manifest and pack docs
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sticker_backups").doc("meta").set(validMeta)
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sticker_backups").doc("pack_custom_1").set(validPack)
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sticker_backups").doc("meta").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sticker_backups").get()
  );

  // Bob cannot read, list, write, or delete Alice's backups
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sticker_backups").doc("meta").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sticker_backups").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sticker_backups").doc("pack_custom_1").set({
      ...validPack,
      userId: BOB_UID,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sticker_backups").doc("pack_custom_1").delete()
  );

  // Schema enforcement: ghost fields, mismatched kind, future timestamp, invalid packCount rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sticker_backups").doc("meta").set({
      ...validMeta,
      extraField: "bad",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sticker_backups").doc("meta").set({
      ...validMeta,
      kind: "PACK",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sticker_backups").doc("meta").set({
      ...validMeta,
      updatedAt: futureTime,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sticker_backups").doc("meta").set({
      ...validMeta,
      packCount: 99,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sticker_backups").doc("pack_bad").set({
      ...validPack,
      kind: "MANIFEST",
    })
  );

  // Owner Alice can delete pack doc and manifest
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sticker_backups").doc("pack_custom_1").delete()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sticker_backups").doc("meta").delete()
  );
});

test("Public video comments and creator replies enforce auth, anti-spoofing, like toggle, and moderation", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const pastTime = new Date(Date.now() - 2000);

  // Alice creates a public video
  await assertSucceeds(
    aliceDb.collection("publicVideos").doc("vid_comments_1").set({
      title: "Обзор Notechat",
      description: "Демо",
      author: "Алиса",
      authorUid: ALICE_UID,
      category: "Музыка",
      kind: "SHORT",
      mediaUrl: "https://example.com/demo.mp4",
      durationSec: 25,
      channelId: "ch_alice_1",
      channelTitle: "Канал Алисы",
      channelHandle: "@alice_live",
      channelAvatarEmoji: "🎬",
      channelVerified: false,
      visibility: "PUBLIC",
      accentStartArgb: 4278629844,
      accentEndArgb: 4280639211,
      likedBy: [],
      dislikedBy: [],
      viewCount: 0,
      viewedBy: [],
      createdAt: pastTime,
      updatedAt: pastTime,
    })
  );

  const bobComment = {
    videoId: "vid_comments_1",
    authorUid: BOB_UID,
    authorName: "Боб",
    authorAvatarEmoji: "😎",
    text: "Крутой ролик!",
    isCreatorReply: false,
    likedBy: [],
    createdAt: pastTime,
    updatedAt: pastTime,
  };

  // Unauthenticated cannot read or post comments
  await assertFails(
    unauthDb.collection("publicVideos").doc("vid_comments_1").collection("comments").get()
  );
  await assertFails(
    unauthDb.collection("publicVideos").doc("vid_comments_1").collection("comments").doc("c1").set(bobComment)
  );

  // Bob cannot spoof isCreatorReply = true
  await assertFails(
    bobDb.collection("publicVideos").doc("vid_comments_1").collection("comments").doc("c_spoof").set({
      ...bobComment,
      isCreatorReply: true,
    })
  );

  // Bob posts a valid comment
  await assertSucceeds(
    bobDb.collection("publicVideos").doc("vid_comments_1").collection("comments").doc("c1").set(bobComment)
  );

  // Video author Alice posts a creator reply referencing c1
  await assertSucceeds(
    aliceDb.collection("publicVideos").doc("vid_comments_1").collection("comments").doc("c2").set({
      videoId: "vid_comments_1",
      authorUid: ALICE_UID,
      authorName: "Алиса",
      authorAvatarEmoji: "🎬",
      text: "Спасибо за отзыв!",
      parentCommentId: "c1",
      isCreatorReply: true,
      likedBy: [],
      createdAt: pastTime,
      updatedAt: pastTime,
    })
  );

  // Charlie can read comments and toggle his own like
  await assertSucceeds(
    charlieDb.collection("publicVideos").doc("vid_comments_1").collection("comments").get()
  );
  await assertSucceeds(
    charlieDb.collection("publicVideos").doc("vid_comments_1").collection("comments").doc("c1").update({
      likedBy: [CHARLIE_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Charlie cannot edit Bob's text or delete Bob's comment
  await assertFails(
    charlieDb.collection("publicVideos").doc("vid_comments_1").collection("comments").doc("c1").update({
      text: "Hijacked",
      updatedAt: new Date(Date.now() - 900),
    })
  );
  await assertFails(
    charlieDb.collection("publicVideos").doc("vid_comments_1").collection("comments").doc("c1").delete()
  );

  // Video owner Alice can moderate/delete Bob's comment
  await assertSucceeds(
    aliceDb.collection("publicVideos").doc("vid_comments_1").collection("comments").doc("c1").delete()
  );
});

test("Public Sticker Market packs enforce auth, schema, like toggle, unique download count, and ownership", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const pastTime = new Date(Date.now() - 2000);

  const validMarketPack = {
    title: "Lottie Космос",
    description: "Векторные стикеры Notechat",
    badgeEmoji: "🚀",
    category: "Анимация",
    tags: ["lottie", "космос"],
    authorUid: ALICE_UID,
    authorName: "Алиса",
    authorNovaId: "ID-1001001",
    packJson: JSON.stringify({ title: "Lottie Космос", stickers: [{ id: "l1", emoji: "🚀" }] }),
    stickerCount: 1,
    hasLottie: true,
    hasAnimated: true,
    visibility: "PUBLIC",
    downloadCount: 0,
    downloadedBy: [],
    likedBy: [],
    createdAt: pastTime,
    updatedAt: pastTime,
  };

  // Unauthenticated access denied
  await assertFails(
    unauthDb.collection("publicStickerPacks").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(
    unauthDb.collection("publicStickerPacks").doc("sp_unauth").set(validMarketPack)
  );

  // Author spoofing denied
  await assertFails(
    bobDb.collection("publicStickerPacks").doc("sp_spoof").set(validMarketPack)
  );

  // Valid create by Alice succeeds
  await assertSucceeds(
    aliceDb.collection("publicStickerPacks").doc("sp_alice_1").set(validMarketPack)
  );

  // Bob can query PUBLIC packs
  await assertSucceeds(
    bobDb.collection("publicStickerPacks").where("visibility", "==", "PUBLIC").get()
  );

  // Bob toggles his own like and increments download count once
  await assertSucceeds(
    bobDb.collection("publicStickerPacks").doc("sp_alice_1").update({
      likedBy: [BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("publicStickerPacks").doc("sp_alice_1").update({
      downloadedBy: [BOB_UID],
      downloadCount: 1,
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Bob cannot tamper with downloadCount arbitrarily or edit Alice's pack metadata or delete it
  await assertFails(
    bobDb.collection("publicStickerPacks").doc("sp_alice_1").update({
      downloadedBy: [BOB_UID],
      downloadCount: 999,
      updatedAt: new Date(Date.now() - 800),
    })
  );
  await assertFails(
    bobDb.collection("publicStickerPacks").doc("sp_alice_1").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 700),
    })
  );
  await assertFails(
    bobDb.collection("publicStickerPacks").doc("sp_alice_1").delete()
  );

  // Owner Alice can update description and delete her published pack
  await assertSucceeds(
    aliceDb.collection("publicStickerPacks").doc("sp_alice_1").update({
      description: "Обновлённое описание",
      updatedAt: new Date(Date.now() - 600),
    })
  );
  await assertSucceeds(
    aliceDb.collection("publicStickerPacks").doc("sp_alice_1").delete()
  );
});
