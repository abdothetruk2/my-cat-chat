const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_101";
const BOB_UID = "bob_uid_202";
const CHARLIE_UID = "charlie_uid_303";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(ms = 2000) {
  return new Date(Date.now() - ms);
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

// 1. Unauthenticated denial across all collections
test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").where("directoryVisible", "==", true).get());
  await assertFails(unauthDb.collection("voice_rooms").where("status", "==", "live").get());
  await assertFails(unauthDb.collection("agencies").where("active", "==", true).get());
  await assertFails(unauthDb.collection("gift_transactions").where("participants", "array-contains", ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "سارة",
      bio: "",
      avatarPreset: "royal_cat",
      level: 1,
      xp: 0,
      coinBalance: 1000,
      receivedGiftsCount: 0,
      sentGiftsCount: 0,
      directoryVisible: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

// 2. User profiles: create, update, gift credit, shadow field rejection, cross-user protection
test("Users: owner lifecycle, gift credit, and shadow field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const t0 = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "الأميرة نور",
      bio: "مرحباً بكم في MyCat",
      avatarPreset: "royal_cat",
      level: 1,
      xp: 0,
      coinBalance: 1000,
      receivedGiftsCount: 0,
      sentGiftsCount: 0,
      directoryVisible: true,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Reject creating profile for another UID
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "انتحال",
      bio: "",
      avatarPreset: "royal_cat",
      level: 1,
      xp: 0,
      coinBalance: 1000,
      receivedGiftsCount: 0,
      sentGiftsCount: 0,
      directoryVisible: true,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Reject shadow field (isAdmin) or @DocumentId 'id' field
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      id: BOB_UID,
      userId: BOB_UID,
      displayName: "طارق",
      bio: "",
      avatarPreset: "gold_crown",
      level: 1,
      xp: 0,
      coinBalance: 1000,
      receivedGiftsCount: 0,
      sentGiftsCount: 0,
      directoryVisible: true,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Owner updates bio and displayName
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "نور الملكية",
      bio: "أهلاً بالجميع",
      updatedAt: pastDate(1000),
    })
  );

  // Bob cannot edit Alice's displayName or coinBalance
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "اختراق",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      coinBalance: 0,
      updatedAt: pastDate(500),
    })
  );

  // Bob CAN credit a received gift (+1 count & XP) to Alice
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).update({
      receivedGiftsCount: 1,
      xp: 50,
      level: 1,
      updatedAt: pastDate(500),
    })
  );

  // Filtered list query succeeds; unfiltered fails
  await assertSucceeds(aliceDb.collection("users").where("directoryVisible", "==", true).get());
  await assertFails(aliceDb.collection("users").get());
});

// 3. Voice rooms, 10/20/30 mic capacity, mic claiming, host mute/lock, participants & messages
test("Voice rooms: create with 10/20/30 capacity, mic seat rules, moderator controls, and queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const t0 = pastDate(5000);

  // Invalid capacity (15) must fail
  await assertFails(
    aliceDb.collection("voice_rooms").doc("room_bad").set({
      hostId: ALICE_UID,
      hostName: "الأميرة نور",
      title: "غرفة غير صالحة",
      category: "chat",
      micCapacity: 15,
      status: "live",
      participantCount: 1,
      occupiedMicsCount: 0,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Valid room with 20 mics
  await assertSucceeds(
    aliceDb.collection("voice_rooms").doc("room_1").set({
      hostId: ALICE_UID,
      hostName: "الأميرة نور",
      title: "مجلس السهر الذهبي",
      category: "majlis",
      micCapacity: 20,
      status: "live",
      participantCount: 1,
      occupiedMicsCount: 0,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Filtered live rooms list succeeds; unfiltered fails
  await assertSucceeds(bobDb.collection("voice_rooms").where("status", "==", "live").get());
  await assertFails(bobDb.collection("voice_rooms").get());

  // Bob enters room as participant
  await assertSucceeds(
    bobDb.collection("voice_rooms").doc("room_1").collection("participants").doc(BOB_UID).set({
      roomId: "room_1",
      userId: BOB_UID,
      displayName: "طارق",
      avatarPreset: "gold_crown",
      level: 3,
      role: "listener",
      joinedAt: pastDate(3000),
    })
  );

  // Bob creates/claims mic seat 2
  await assertSucceeds(
    bobDb.collection("voice_rooms").doc("room_1").collection("mics").doc("seat_2").set({
      roomId: "room_1",
      hostId: ALICE_UID,
      seatIndex: 2,
      occupantId: BOB_UID,
      occupantName: "طارق",
      occupantAvatar: "gold_crown",
      muted: false,
      locked: false,
      speaking: false,
      updatedAt: pastDate(2000),
    })
  );

  // Bob toggles own mic mute
  await assertSucceeds(
    bobDb.collection("voice_rooms").doc("room_1").collection("mics").doc("seat_2").update({
      muted: true,
      speaking: false,
      updatedAt: pastDate(1000),
    })
  );

  // Charlie cannot hijack Bob's occupied mic
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  await assertFails(
    charlieDb.collection("voice_rooms").doc("room_1").collection("mics").doc("seat_2").update({
      occupantId: CHARLIE_UID,
      occupantName: "خالد",
      updatedAt: pastDate(500),
    })
  );

  // Host Alice CAN mute/kick/lock Bob's seat
  await assertSucceeds(
    aliceDb.collection("voice_rooms").doc("room_1").collection("mics").doc("seat_2").update({
      occupantId: "",
      occupantName: "",
      occupantAvatar: "",
      muted: true,
      locked: true,
      speaking: false,
      updatedAt: pastDate(500),
    })
  );

  // Subcollection scoped queries succeed
  await assertSucceeds(
    bobDb.collection("voice_rooms").doc("room_1").collection("mics").where("roomId", "==", "room_1").get()
  );
  await assertSucceeds(
    bobDb.collection("voice_rooms").doc("room_1").collection("participants").where("roomId", "==", "room_1").get()
  );

  // Room message creation succeeds and update/delete denied
  await assertSucceeds(
    bobDb.collection("voice_rooms").doc("room_1").collection("messages").doc("msg_1").set({
      roomId: "room_1",
      senderId: BOB_UID,
      senderName: "طارق",
      content: "السلام عليكم جميعاً!",
      messageType: "chat",
      createdAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("voice_rooms").doc("room_1").collection("messages").doc("msg_1").delete()
  );

  // Host closes room; subsequent updates are blocked by terminal state lock
  await assertSucceeds(
    aliceDb.collection("voice_rooms").doc("room_1").update({
      status: "closed",
      updatedAt: pastDate(200),
    })
  );
  await assertFails(
    aliceDb.collection("voice_rooms").doc("room_1").update({
      title: "بعد الإغلاق",
      updatedAt: pastDate(100),
    })
  );
});

// 4. Agencies: create, add member, assign manager, remove member, non-owner denial
test("Agencies: owner creates, adds member, assigns manager, and removes member", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const t0 = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("agencies").doc("agency_1").set({
      name: "وكالة الفرسان الذهبية",
      description: "أفضل وكالة غرف صوتية عربية",
      ownerId: ALICE_UID,
      managerId: ALICE_UID,
      managerName: "الأميرة نور",
      badgeIcon: "crown",
      memberCount: 1,
      active: true,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Owner adds self and Bob as members
  await assertSucceeds(
    aliceDb.collection("agencies").doc("agency_1").collection("members").doc(ALICE_UID).set({
      agencyId: "agency_1",
      ownerId: ALICE_UID,
      managerId: ALICE_UID,
      userId: ALICE_UID,
      displayName: "الأميرة نور",
      avatarPreset: "royal_cat",
      role: "owner",
      joinedAt: t0,
    })
  );
  await assertSucceeds(
    aliceDb.collection("agencies").doc("agency_1").collection("members").doc(BOB_UID).set({
      agencyId: "agency_1",
      ownerId: ALICE_UID,
      managerId: ALICE_UID,
      userId: BOB_UID,
      displayName: "طارق",
      avatarPreset: "gold_crown",
      role: "member",
      joinedAt: pastDate(3000),
    })
  );

  // Unauthorized Charlie cannot add member or edit agency
  await assertFails(
    charlieDb.collection("agencies").doc("agency_1").collection("members").doc(CHARLIE_UID).set({
      agencyId: "agency_1",
      ownerId: ALICE_UID,
      managerId: ALICE_UID,
      userId: CHARLIE_UID,
      displayName: "خالد",
      avatarPreset: "amethyst_star",
      role: "member",
      joinedAt: pastDate(2000),
    })
  );

  // Owner assigns Bob as agency manager
  await assertSucceeds(
    aliceDb.collection("agencies").doc("agency_1").update({
      managerId: BOB_UID,
      managerName: "طارق",
      memberCount: 2,
      updatedAt: pastDate(1500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("agencies").doc("agency_1").collection("members").doc(BOB_UID).update({
      role: "manager",
      managerId: BOB_UID,
    })
  );

  // Now manager Bob can add Charlie as member
  await assertSucceeds(
    bobDb.collection("agencies").doc("agency_1").collection("members").doc(CHARLIE_UID).set({
      agencyId: "agency_1",
      ownerId: ALICE_UID,
      managerId: BOB_UID,
      userId: CHARLIE_UID,
      displayName: "خالد",
      avatarPreset: "amethyst_star",
      role: "member",
      joinedAt: pastDate(1000),
    })
  );

  // Owner can remove Charlie, but cannot delete owner membership
  await assertSucceeds(
    aliceDb.collection("agencies").doc("agency_1").collection("members").doc(CHARLIE_UID).delete()
  );
  await assertFails(
    bobDb.collection("agencies").doc("agency_1").collection("members").doc(ALICE_UID).delete()
  );

  // Filtered agency & member queries succeed
  await assertSucceeds(bobDb.collection("agencies").where("active", "==", true).get());
  await assertFails(bobDb.collection("agencies").get());
  await assertSucceeds(
    bobDb.collection("agencies").doc("agency_1").collection("members").where("agencyId", "==", "agency_1").get()
  );
});

// 5. Gift transactions: create, scoped participant read, immutable log, third-party denial
test("Gifts: create transaction, participants query, and third-party isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("gift_transactions").doc("tx_1").set({
      senderId: ALICE_UID,
      senderName: "الأميرة نور",
      recipientId: BOB_UID,
      recipientName: "طارق",
      participants: [ALICE_UID, BOB_UID],
      giftCode: "crown",
      giftName: "تاج ملكي",
      cost: 250,
      roomId: "room_1",
      createdAt: pastDate(1000),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("gift_transactions").doc("tx_future").set({
      senderId: ALICE_UID,
      senderName: "الأميرة نور",
      recipientId: BOB_UID,
      recipientName: "طارق",
      participants: [ALICE_UID, BOB_UID],
      giftCode: "rose",
      giftName: "وردة ذهبية",
      cost: 10,
      roomId: "",
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // Both Alice (sender) and Bob (recipient) can query their gift history
  await assertSucceeds(
    aliceDb.collection("gift_transactions").where("participants", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("gift_transactions").where("participants", "array-contains", BOB_UID).get()
  );

  // Charlie cannot read Alice/Bob's gift transaction or run unfiltered list
  await assertFails(charlieDb.collection("gift_transactions").doc("tx_1").get());
  await assertFails(charlieDb.collection("gift_transactions").get());

  // Gift transactions are immutable
  await assertFails(aliceDb.collection("gift_transactions").doc("tx_1").delete());
});

// 6. Normal Room vs Voice Room rules
test("Normal rooms: roomType normal with 0 mics succeeds; mic creation inside normal room fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const t0 = pastDate(3000);

  // Valid normal chat room (roomType = normal, micCapacity = 0)
  await assertSucceeds(
    aliceDb.collection("voice_rooms").doc("normal_room_1").set({
      hostId: ALICE_UID,
      hostName: "الأميرة نور",
      title: "دردشة المساء العادية",
      roomType: "normal",
      category: "chat",
      micCapacity: 0,
      status: "live",
      participantCount: 1,
      occupiedMicsCount: 0,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Normal room with micCapacity 10 must fail
  await assertFails(
    aliceDb.collection("voice_rooms").doc("normal_room_bad").set({
      hostId: ALICE_UID,
      hostName: "الأميرة نور",
      title: "غرفة غير متطابقة",
      roomType: "normal",
      category: "chat",
      micCapacity: 10,
      status: "live",
      participantCount: 1,
      occupiedMicsCount: 0,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Creating a mic seat inside a normal room (micCapacity == 0) must fail
  await assertFails(
    aliceDb.collection("voice_rooms").doc("normal_room_1").collection("mics").doc("seat_1").set({
      roomId: "normal_room_1",
      hostId: ALICE_UID,
      seatIndex: 1,
      occupantId: ALICE_UID,
      occupantName: "الأميرة نور",
      occupantAvatar: "royal_cat",
      muted: true,
      locked: false,
      speaking: false,
      updatedAt: pastDate(1000),
    })
  );
});

// 7. Admin Dashboard & Email Spoofing Test
test("Admin Dashboard: verified admin succeeds; unverified email spoofing is rejected", async () => {
  const t0 = pastDate(5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "طارق",
      bio: "",
      avatarPreset: "gold_crown",
      level: 1,
      xp: 0,
      coinBalance: 500,
      receivedGiftsCount: 0,
      sentGiftsCount: 0,
      directoryVisible: true,
      createdAt: t0,
      updatedAt: t0,
    });
    await db.collection("voice_rooms").doc("bob_room").set({
      hostId: BOB_UID,
      hostName: "طارق",
      title: "غرفة طارق",
      roomType: "voice",
      category: "majlis",
      micCapacity: 10,
      status: "live",
      participantCount: 1,
      occupiedMicsCount: 0,
      createdAt: t0,
      updatedAt: t0,
    });
    await db.collection("agencies").doc("bob_agency").set({
      name: "وكالة طارق",
      description: "",
      ownerId: BOB_UID,
      managerId: BOB_UID,
      managerName: "طارق",
      badgeIcon: "crown",
      memberCount: 1,
      active: true,
      createdAt: t0,
      updatedAt: t0,
    });
  });

  // Spoofed admin with email_verified: false MUST FAIL
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: "ahmed.khaterai95@gmail.com",
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofAdminDb.collection("users").doc(BOB_UID).update({
      coinBalance: 9999,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(spoofAdminDb.collection("voice_rooms").doc("bob_room").delete());
  await assertFails(spoofAdminDb.collection("agencies").doc("bob_agency").delete());

  // Verified admin with email_verified: true MUST SUCCEED
  const realAdminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "ahmed.khaterai95@gmail.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    realAdminDb.collection("users").doc(BOB_UID).update({
      coinBalance: 2500,
      level: 5,
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    realAdminDb.collection("voice_rooms").doc("bob_room").update({
      status: "closed",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(realAdminDb.collection("agencies").doc("bob_agency").delete());
});
