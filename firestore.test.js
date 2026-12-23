const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_tgfy";
const ADMIN_EMAIL = "goodnewssolate@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, handle, privacy = "public", official = false) {
  const now = new Date(Date.now() - 1000);
  return {
    uid,
    displayName: handle,
    handle,
    bio: "Walking in grace",
    websiteUrl: "https://example.org",
    accountPrivacy: privacy,
    searchable: true,
    officialCreator: official,
    createdAt: now,
    updatedAt: now,
  };
}

function validPost(authorId, visibility = "public", allowedViewerIds = [authorId], postType = "SCRIPTURE_CARD") {
  const now = new Date(Date.now() - 1000);
  return {
    authorId,
    authorName: "Alice",
    authorHandle: "alice",
    authorOfficial: false,
    postType,
    visibility,
    allowedViewerIds,
    reference: "Psalm 23:1",
    translation: "NIV",
    verseText: "The Lord is my shepherd.",
    devotionalNote: "Sharing from my site!",
    category: "Peace",
    themeId: "dawn_hills",
    fontStyle: "SERIF",
    textAlign: "CENTER",
    ornament: "CROSS_RAYS",
    showBrandMark: true,
    featured: false,
    mediaUrl: "",
    mediaType: "",
    siteUrl: "https://example.org/devotional",
    siteTitle: "Daily Grace",
    siteDescription: "A reflection on Psalm 23",
    siteImageUrl: "https://example.org/cover.jpg",
    amenCount: 0,
    commentCount: 0,
    createdAt: now,
    updatedAt: now,
  };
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write profiles, posts, or friend requests", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("posts").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("profiles").where("searchable", "==", true).get());
  await assertFails(unauthDb.collection("friendRequests").where("participantUids", "array-contains", ALICE_UID).get());
});

test("Any user can create public or private profile, but cannot self-grant officialCreator", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("profiles").doc(ALICE_UID).set(validProfile(ALICE_UID, "alice_g", "private", false)));
  await assertFails(aliceDb.collection("profiles").doc("fake_official").set(validProfile("fake_official", "fake", "public", true)));
  await assertFails(aliceDb.collection("profiles").doc(ALICE_UID).update({ officialCreator: true }));
});

test("Private account posts (friends-only) are visible to accepted friends and blocked for strangers", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Alice creates a friends-only post allowing Bob
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_private").set(validPost(ALICE_UID, "friends", [ALICE_UID, BOB_UID], "SITE_SHARE"))
  );

  // Bob (allowed friend) can read it via query and direct get
  await assertSucceeds(bobDb.collection("posts").doc("post_private").get());
  await assertSucceeds(bobDb.collection("posts").where("allowedViewerIds", "array-contains", BOB_UID).get());

  // Charlie (stranger) is blocked
  await assertFails(charlieDb.collection("posts").doc("post_private").get());
  await assertFails(charlieDb.collection("posts").get()); // Unfiltered query rejected
});

test("Users can publish MEDIA image and video posts; invalid mediaType is rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const mediaPost = validPost(ALICE_UID, "public", [ALICE_UID], "MEDIA");
  mediaPost.mediaUrl = "https://firebasestorage.googleapis.com/v0/b/demo/o/sample.mp4";
  mediaPost.mediaType = "video";
  await assertSucceeds(aliceDb.collection("posts").doc("p_media_ok").set(mediaPost));

  const badMediaPost = validPost(ALICE_UID, "public", [ALICE_UID], "MEDIA");
  badMediaPost.mediaType = "exe";
  await assertFails(aliceDb.collection("posts").doc("p_media_bad").set(badMediaPost));
});

test("Regular users cannot feature posts; bootstrapped admin can", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const payload = validPost(ALICE_UID, "public", [ALICE_UID]);
  payload.featured = true;
  await assertFails(aliceDb.collection("posts").doc("p_feat_fail").set(payload));

  await assertSucceeds(aliceDb.collection("posts").doc("p_pub").set(validPost(ALICE_UID, "public", [ALICE_UID])));
  await assertSucceeds(
    adminDb.collection("posts").doc("p_pub").update({
      featured: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Friend request flow enforces sender, recipient, and participant isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 500);

  await assertSucceeds(aliceDb.collection("profiles").doc(ALICE_UID).set(validProfile(ALICE_UID, "alice")));
  await assertSucceeds(bobDb.collection("profiles").doc(BOB_UID).set(validProfile(BOB_UID, "bob")));

  const reqId = `${ALICE_UID}_${BOB_UID}`;
  // Must allow pre-create existence check by a participant while blocking strangers
  await assertSucceeds(aliceDb.collection("friendRequests").doc(reqId).get());
  await assertFails(charlieDb.collection("friendRequests").doc(reqId).get());
  await assertSucceeds(
    aliceDb.collection("friendRequests").doc(reqId).set({
      fromUid: ALICE_UID,
      fromName: "Alice",
      fromHandle: "alice",
      toUid: BOB_UID,
      toName: "Bob",
      toHandle: "bob",
      participantUids: [ALICE_UID, BOB_UID],
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot self-accept her own outgoing request; Charlie cannot read it
  await assertFails(aliceDb.collection("friendRequests").doc(reqId).update({ status: "accepted", updatedAt: now }));
  await assertFails(charlieDb.collection("friendRequests").doc(reqId).get());

  // Bob accepts
  await assertSucceeds(bobDb.collection("friendRequests").doc(reqId).update({ status: "accepted", updatedAt: now }));
});

test("Atomic Amen and atomic Comment creation succeed; non-atomic count tampering fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 500);

  await assertSucceeds(aliceDb.collection("posts").doc("p1").set(validPost(ALICE_UID, "public", [ALICE_UID])));

  // Atomic Amen
  const amenBatch = bobDb.batch();
  amenBatch.set(bobDb.collection("users").doc(BOB_UID).collection("amens").doc("p1"), {
    postId: "p1",
    createdAt: now,
  });
  amenBatch.update(bobDb.collection("posts").doc("p1"), { amenCount: 1 });
  await assertSucceeds(amenBatch.commit());

  // Tampered amenCount rejected
  await assertFails(bobDb.collection("posts").doc("p1").update({ amenCount: 99 }));

  // Atomic Comment
  const commentId = "c_1";
  const commentBatch = bobDb.batch();
  commentBatch.set(bobDb.collection("posts").doc("p1").collection("comments").doc(commentId), {
    postId: "p1",
    postAuthorId: ALICE_UID,
    postVisibility: "public",
    allowedViewerIds: [ALICE_UID],
    authorId: BOB_UID,
    authorName: "Bob",
    authorHandle: "bob",
    text: "Amen to this!",
    createdAt: now,
  });
  commentBatch.update(bobDb.collection("posts").doc("p1"), {
    commentCount: 1,
    lastCommentId: commentId,
  });
  await assertSucceeds(commentBatch.commit());
});

test("Users can publish compressed data:image photo posts without Firebase Storage", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const photoPost = validPost(ALICE_UID, "public", [ALICE_UID], "MEDIA");
  photoPost.mediaType = "image";
  photoPost.mediaUrl = "data:image/jpeg;base64," + "A".repeat(4000);
  await assertSucceeds(aliceDb.collection("posts").doc("p_photo_inline").set(photoPost));
});

test("Direct messaging conversations and messages enforce participant isolation and atomic batch writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 500);

  await assertSucceeds(aliceDb.collection("profiles").doc(ALICE_UID).set(validProfile(ALICE_UID, "alice")));
  await assertSucceeds(bobDb.collection("profiles").doc(BOB_UID).set(validProfile(BOB_UID, "bob")));

  const convId = `${ALICE_UID}_${BOB_UID}`;
  const msg1Id = "msg_1";
  const participants = [ALICE_UID, BOB_UID];

  // Must allow pre-create existence check by a participant while blocking strangers
  await assertSucceeds(aliceDb.collection("conversations").doc(convId).get());
  await assertFails(charlieDb.collection("conversations").doc(convId).get());

  const batch1 = aliceDb.batch();
  batch1.set(aliceDb.collection("conversations").doc(convId), {
    user1Uid: ALICE_UID,
    user1Name: "Alice",
    user1Handle: "alice",
    user2Uid: BOB_UID,
    user2Name: "Bob",
    user2Handle: "bob",
    participantUids: participants,
    lastMessageText: "Grace and peace!",
    lastMessageSenderId: ALICE_UID,
    lastMessageAt: now,
    createdAt: now,
    updatedAt: now,
  });
  batch1.set(aliceDb.collection("conversations").doc(convId).collection("messages").doc(msg1Id), {
    conversationId: convId,
    participantUids: participants,
    senderId: ALICE_UID,
    senderName: "Alice",
    senderHandle: "alice",
    text: "Grace and peace!",
    mediaUrl: "",
    mediaType: "",
    createdAt: now,
  });
  await assertSucceeds(batch1.commit());

  // Bob can read conversation, list messages, and reply
  await assertSucceeds(bobDb.collection("conversations").where("participantUids", "array-contains", BOB_UID).get());
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages")
      .where("participantUids", "array-contains", BOB_UID).get()
  );

  // Charlie cannot read or write to Alice & Bob's conversation or messages
  await assertFails(charlieDb.collection("conversations").doc(convId).get());
  await assertFails(charlieDb.collection("conversations").doc(convId).collection("messages").get());
  await assertFails(charlieDb.collection("conversations").doc(convId).collection("messages").doc(msg1Id).get());
  await assertFails(
    charlieDb.collection("conversations").doc(convId).collection("messages").doc("msg_hack").set({
      conversationId: convId,
      participantUids: participants,
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      senderHandle: "charlie",
      text: "Intruding",
      mediaUrl: "",
      mediaType: "",
      createdAt: now,
    })
  );
});

test("Sovereign admin can delete any post, suspend accounts, and block suspended accounts from posting", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 500);

  await assertSucceeds(aliceDb.collection("profiles").doc(ALICE_UID).set(validProfile(ALICE_UID, "alice")));
  await assertSucceeds(aliceDb.collection("posts").doc("p_alice_1").set(validPost(ALICE_UID, "public", [ALICE_UID])));

  // Bob cannot delete Alice's post or suspend Alice
  await assertFails(bobDb.collection("posts").doc("p_alice_1").delete());
  await assertFails(bobDb.collection("profiles").doc(ALICE_UID).update({ suspended: true, updatedAt: now }));

  // Sovereign admin can delete Alice's post and suspend Alice's account
  await assertSucceeds(adminDb.collection("posts").doc("p_alice_1").delete());
  await assertSucceeds(adminDb.collection("profiles").doc(ALICE_UID).update({ suspended: true, updatedAt: now }));

  // Alice cannot clear her own suspension and cannot create posts while suspended
  await assertFails(aliceDb.collection("profiles").doc(ALICE_UID).update({ suspended: false, updatedAt: now }));
  await assertFails(aliceDb.collection("posts").doc("p_alice_blocked").set(validPost(ALICE_UID, "public", [ALICE_UID])));

  // Sovereign admin restores Alice
  await assertSucceeds(adminDb.collection("profiles").doc(ALICE_UID).update({ suspended: false, updatedAt: now }));
  await assertSucceeds(aliceDb.collection("posts").doc("p_alice_ok").set(validPost(ALICE_UID, "public", [ALICE_UID])));
});

test("Go Live rooms support host stream updates, viewer counts, live chat, and sovereign admin end-stream", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 500);

  await assertSucceeds(aliceDb.collection("liveRooms").doc("room_1").set({
    hostId: ALICE_UID,
    hostName: "Alice",
    hostHandle: "alice",
    hostOfficial: false,
    title: "Evening Prayer & Word",
    category: "Faith",
    pinnedVerse: "Psalm 46:1",
    status: "live",
    visibility: "public",
    allowedViewerIds: [ALICE_UID],
    viewerCount: 0,
    reactionCount: 0,
    liveFrameUrl: "",
    externalStreamUrl: "",
    isMuted: false,
    startedAt: now,
    updatedAt: now,
  }));

  // Bob joins, increments viewerCount, sends reaction, and sends live chat
  await assertSucceeds(bobDb.collection("liveRooms").doc("room_1").update({ viewerCount: 1 }));
  await assertSucceeds(bobDb.collection("liveRooms").doc("room_1").update({ reactionCount: 1 }));
  await assertSucceeds(bobDb.collection("liveRooms").doc("room_1").collection("messages").doc("lm1").set({
    roomId: "room_1",
    senderId: BOB_UID,
    senderName: "Bob",
    senderHandle: "bob",
    text: "Praying along!",
    createdAt: now,
  }));

  // Bob cannot force-end Alice's stream; Sovereign Admin can
  await assertFails(bobDb.collection("liveRooms").doc("room_1").update({ status: "ended", updatedAt: now }));
  await assertSucceeds(adminDb.collection("liveRooms").doc("room_1").update({
    status: "ended",
    liveFrameUrl: "",
    endedAt: now,
    updatedAt: now,
  }));
});

test("Chunked short video clips enforce owner-only creation and visibility-based reads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 500);

  await assertSucceeds(aliceDb.collection("videoClips").doc("clip_1").set({
    ownerId: ALICE_UID,
    mimeType: "video/mp4",
    totalChunks: 1,
    totalBytes: 1024,
    visibility: "public",
    allowedViewerIds: [ALICE_UID],
    createdAt: now,
  }));
  await assertSucceeds(aliceDb.collection("videoClips").doc("clip_1").collection("chunks").doc("chunk_0").set({
    clipId: "clip_1",
    ownerId: ALICE_UID,
    index: 0,
    data: "AAAA",
    visibility: "public",
    allowedViewerIds: [ALICE_UID],
  }));

  await assertSucceeds(bobDb.collection("videoClips").doc("clip_1").get());
  await assertSucceeds(bobDb.collection("videoClips").doc("clip_1").collection("chunks").get());
  await assertFails(bobDb.collection("videoClips").doc("clip_1").delete());
});

test("App update config is readable by signed-in users and writable only by Sovereign Admin", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 500);

  const payload = {
    versionCode: 2,
    versionName: "2.0",
    title: "TGFY 2.0 Available",
    releaseNotes: "Black & white theme, notifications, animated intro, and offline rolling T.G.F.Y animation.",
    downloadUrl: "https://play.google.com/store/apps/details?id=com.aistudio.tgfy.kxpqrm",
    updatedBy: ADMIN_UID,
    updatedAt: now,
  };

  await assertFails(unauthDb.collection("appConfig").doc("latest").get());
  await assertSucceeds(aliceDb.collection("appConfig").doc("latest").get()); // non-existent allowed
  await assertFails(aliceDb.collection("appConfig").doc("latest").set({ ...payload, updatedBy: ALICE_UID }));
  await assertSucceeds(adminDb.collection("appConfig").doc("latest").set(payload));
  await assertSucceeds(aliceDb.collection("appConfig").doc("latest").get());
  await assertFails(aliceDb.collection("appConfig").get());
});

test("App updates dashboard history is readable by signed-in users and managed only by Sovereign Admin", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 500);

  const entry = {
    versionCode: 2,
    versionName: "2.0",
    title: "TGFY 2.0 Released",
    releaseNotes: "Dedicated Updates Dashboard, B&W theme, offline animation, and alerts.",
    downloadUrl: "https://play.google.com/store/apps/details?id=com.aistudio.tgfy.kxpqrm",
    publishedBy: ADMIN_UID,
    publishedByName: "TGFY Creator",
    publishedAt: now,
  };

  await assertFails(unauthDb.collection("appUpdates").get());
  await assertFails(aliceDb.collection("appUpdates").doc("upd_1").set({ ...entry, publishedBy: ALICE_UID }));
  await assertSucceeds(adminDb.collection("appUpdates").doc("upd_1").set(entry));
  await assertSucceeds(aliceDb.collection("appUpdates").get());
  await assertSucceeds(aliceDb.collection("appUpdates").doc("upd_1").get());
  await assertFails(adminDb.collection("appUpdates").doc("upd_1").update({ title: "Edited" }));
  await assertFails(aliceDb.collection("appUpdates").doc("upd_1").delete());
  await assertSucceeds(adminDb.collection("appUpdates").doc("upd_1").delete());
});

test("Personal habits and joined challenge markers are strictly owner-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 500);

  const habitPayload = {
    ownerId: ALICE_UID,
    title: "Read 20 pages",
    category: "Wisdom",
    targetDays: 30,
    currentStreak: 0,
    bestStreak: 0,
    totalCheckIns: 0,
    lastCheckInDate: "",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("hab_1").set(habitPayload));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("habits").doc("hab_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("habits").doc("hab_2").set({ ...habitPayload, ownerId: BOB_UID }));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("hab_1").update({
      currentStreak: 1,
      bestStreak: 1,
      totalCheckIns: 1,
      lastCheckInDate: "2026-12-23",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("hab_1").update({
      ownerId: BOB_UID,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("User-hosted growth challenges support community joins and atomic check-ins", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 500);

  const challengeRef = aliceDb.collection("challenges").doc("ch_1");
  const aliceBatch = aliceDb.batch();
  aliceBatch.set(challengeRef, {
    hostId: ALICE_UID,
    hostName: "Alice",
    hostHandle: "alice",
    hostOfficial: false,
    title: "7-Day Deep Focus",
    description: "No distractions for 60 minutes every morning.",
    category: "Strength",
    durationDays: 7,
    participantCount: 1,
    totalCheckIns: 0,
    status: "active",
    createdAt: now,
    updatedAt: now,
  });
  aliceBatch.set(challengeRef.collection("participants").doc(ALICE_UID), {
    challengeId: "ch_1",
    uid: ALICE_UID,
    displayName: "Alice",
    handle: "alice",
    checkInDays: 0,
    currentStreak: 0,
    lastCheckInDate: "",
    joinedAt: now,
    updatedAt: now,
  });
  aliceBatch.set(aliceDb.collection("users").doc(ALICE_UID).collection("joinedChallenges").doc("ch_1"), {
    challengeId: "ch_1",
    lastCheckInDate: "",
    checkInDays: 0,
    joinedAt: now,
  });
  await assertSucceeds(aliceBatch.commit());

  // Bob joins atomically
  const bobJoinBatch = bobDb.batch();
  bobJoinBatch.set(bobDb.collection("challenges").doc("ch_1").collection("participants").doc(BOB_UID), {
    challengeId: "ch_1",
    uid: BOB_UID,
    displayName: "Bob",
    handle: "bob",
    checkInDays: 0,
    currentStreak: 0,
    lastCheckInDate: "",
    joinedAt: now,
    updatedAt: now,
  });
  bobJoinBatch.set(bobDb.collection("users").doc(BOB_UID).collection("joinedChallenges").doc("ch_1"), {
    challengeId: "ch_1",
    lastCheckInDate: "",
    checkInDays: 0,
    joinedAt: now,
  });
  bobJoinBatch.update(bobDb.collection("challenges").doc("ch_1"), {
    participantCount: 2,
  });
  await assertSucceeds(bobJoinBatch.commit());

  // Bob cannot edit host title or end Alice's challenge
  await assertFails(bobDb.collection("challenges").doc("ch_1").update({ title: "Hijacked", updatedAt: now }));
  await assertFails(bobDb.collection("challenges").doc("ch_1").delete());
});

test("Sovereign badges are readable by signed-in users and awarded only by Sovereign Admin", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 500);

  const badgePayload = {
    recipientUid: ALICE_UID,
    recipientName: "Alice",
    recipientHandle: "alice",
    badgeKey: "CHALLENGE_HOST",
    title: "Challenge Host",
    reason: "Hosted an inspiring 7-day focus challenge.",
    awardedByUid: ADMIN_UID,
    awardedByName: "TGFY Sovereign",
    createdAt: now,
  };

  await assertFails(unauthDb.collection("userBadges").get());
  await assertFails(aliceDb.collection("userBadges").doc("b_1").set({ ...badgePayload, awardedByUid: ALICE_UID }));
  await assertSucceeds(adminDb.collection("userBadges").doc("b_1").set(badgePayload));
  await assertSucceeds(aliceDb.collection("userBadges").get());
  await assertFails(aliceDb.collection("userBadges").doc("b_1").delete());
  await assertSucceeds(adminDb.collection("userBadges").doc("b_1").delete());
});




