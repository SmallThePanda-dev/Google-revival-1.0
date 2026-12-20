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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied across all Google+ collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("posts").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("circles").doc("friends").set({
      userId: ALICE_UID,
      name: "Friends",
      colorHex: "#3B88F6",
      memberNames: [],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user reads and writes are denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = new Date(Date.now() - 5000);
    await db.collection("users").doc(BOB_UID).collection("posts").doc("post1").set({
      userId: BOB_UID,
      authorName: "Bob",
      content: "Bob's private post",
      circleIds: [],
      circleNames: [],
      photoDataList: [],
      plusOneCount: 0,
      plusOnedByMe: false,
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(alice.collection("users").doc(BOB_UID).collection("posts").doc("post1").get());
  await assertFails(alice.collection("users").doc(BOB_UID).collection("posts").get());
  await assertFails(
    alice.collection("users").doc(BOB_UID).collection("posts").doc("post1").update({
      plusOneCount: 1,
      plusOnedByMe: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile create, partial update, and immutable field guard", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      tagline: "Welcome to Google+",
      circlesSeeded: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      tagline: "Building 2011 nostalgia",
      location: "Mountain View",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Stream post create, +1 toggle, comment create, and ghost-field rejection", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const postRef = alice.collection("users").doc(ALICE_UID).collection("posts").doc("p_1");

  await assertSucceeds(
    postRef.set({
      userId: ALICE_UID,
      authorName: "Alice",
      content: "Epic sushi!",
      locationName: "Woo Buffet Restaurant",
      circleIds: ["friends"],
      circleNames: ["Friends"],
      photoDataList: [],
      plusOneCount: 0,
      plusOnedByMe: false,
      commentCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    postRef.update({
      plusOneCount: 1,
      plusOnedByMe: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    postRef.collection("comments").doc("c_1").set({
      userId: ALICE_UID,
      postId: "p_1",
      authorName: "Alice",
      text: "Great spot!",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("posts").get());
  await assertSucceeds(postRef.collection("comments").get());

  // Reject future timestamp & redundant id field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("posts").doc("p_2").set({
      id: "p_2",
      userId: ALICE_UID,
      authorName: "Alice",
      content: "Bad payload",
      circleIds: [],
      circleNames: [],
      photoDataList: [],
      plusOneCount: 0,
      plusOnedByMe: false,
      commentCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("posts").doc("p_3").set({
      userId: ALICE_UID,
      authorName: "Alice",
      content: "Future timestamp",
      circleIds: [],
      circleNames: [],
      photoDataList: [],
      plusOneCount: 0,
      plusOnedByMe: false,
      commentCount: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Huddle threads, messages, circles, photos, and notifications", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("circles").doc("circle_1").set({
      userId: ALICE_UID,
      name: "Waterloo Crew",
      colorHex: "#D34836",
      memberNames: ["Ben", "Jason"],
      createdAt: created,
      updatedAt: created,
    })
  );

  const huddleRef = alice.collection("users").doc(ALICE_UID).collection("huddles").doc("huddle_1");
  await assertSucceeds(
    huddleRef.set({
      userId: ALICE_UID,
      title: "The Crew",
      memberNames: ["Ben", "Arun"],
      lastMessageText: "",
      lastMessageSender: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    huddleRef.collection("messages").doc("m_1").set({
      userId: ALICE_UID,
      huddleId: "huddle_1",
      senderName: "Alice",
      text: "Where should we eat?",
      createdAt: now,
    })
  );
  await assertSucceeds(
    huddleRef.update({
      lastMessageText: "Where should we eat?",
      lastMessageSender: "Alice",
      lastMessageAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("photos").doc("ph_1").set({
      userId: ALICE_UID,
      caption: "Sushi night",
      imageBase64: "abc123",
      albumName: "Uploads",
      createdAt: now,
    })
  );

  const notifRef = alice.collection("users").doc(ALICE_UID).collection("notifications").doc("n_1");
  await assertSucceeds(
    notifRef.set({
      userId: ALICE_UID,
      title: "Shared a post",
      body: "Epic sushi!",
      category: "STREAM",
      read: false,
      createdAt: now,
    })
  );
  await assertSucceeds(notifRef.update({ read: true }));
  await assertFails(notifRef.update({ category: "INVALID" }));
});
