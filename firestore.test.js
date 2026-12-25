const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid";
const BOB = "bob_uid";
const CHARLIE = "charlie_uid";

const [host, portStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const port = parseInt(portStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host, port },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any social collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("posts").where("visibility", "==", "public").get());
  await assertFails(unauth.collection("directory").where("discoverable", "==", true).get());
  await assertFails(unauth.collection("users").doc(ALICE).get());
});

test("Private profile PII is strictly owner-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).set({
      userId: ALICE,
      displayName: "Alice Patel",
      handle: "alicepatel",
      bio: "Creator in Surat",
      email: "alice@example.com",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner can read and update displayName/bio
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).update({
      bio: "Updated Surat creator bio",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read & hijack must fail
  await assertFails(bobDb.collection("users").doc(ALICE).get());
  await assertFails(bobDb.collection("users").doc(ALICE).update({ bio: "Hacked" }));
  // Shadow field injection must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({ isAdmin: true, updatedAt: new Date(Date.now() - 100) })
  );
  // Future timestamp must fail
  await assertFails(
    bobDb.collection("users").doc(BOB).set({
      userId: BOB,
      displayName: "Bob",
      handle: "bob",
      bio: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Public directory discovery requires discoverable == true filter", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("directory").doc(ALICE).set({
      userId: ALICE,
      displayName: "Alice Patel",
      handle: "alicepatel",
      bio: "Building on Dharm",
      discoverable: true,
      online: true,
      followersCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("directory").where("discoverable", "==", true).get());
  await assertFails(bobDb.collection("directory").get());
  // Bob can increment follower count by 1 only
  await assertSucceeds(
    bobDb.collection("directory").doc(ALICE).update({
      followersCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("directory").doc(ALICE).update({
      followersCount: 999,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Friend request flow enforces sender/recipient isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("friendRequests").doc("fr_1").set({
      fromUserId: ALICE,
      toUserId: BOB,
      fromDisplayName: "Alice",
      toDisplayName: "Bob",
      participantUids: [ALICE, BOB],
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("friendRequests").where("participantUids", "array-contains", BOB).get()
  );
  await assertFails(charlieDb.collection("friendRequests").doc("fr_1").get());
  // Sender cannot self-accept
  await assertFails(
    aliceDb.collection("friendRequests").doc("fr_1").update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  // Recipient can accept
  await assertSucceeds(
    bobDb.collection("friendRequests").doc("fr_1").update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Posts, likes, and comments match Kotlin & Web queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE,
      authorName: "Alice Patel",
      authorHandle: "alicepatel",
      kind: "post",
      caption: "Hello from Dharm!",
      mediaType: "text",
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      likedByUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("posts").get());

  // Bob likes the post
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 1,
      likedByUids: [BOB],
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Bob cannot edit caption
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      caption: "Edited by Bob",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  // Bob adds comment and increments count
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1").set({
      postId: "post_1",
      authorId: BOB,
      authorName: "Bob",
      text: "Nice post!",
      visibility: "public",
      createdAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").where("visibility", "==", "public").get()
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      commentsCount: 1,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  // Bob cannot delete Alice's post
  await assertFails(bobDb.collection("posts").doc("post_1").delete());
});

test("Private conversations and notifications block third parties", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").set({
      title: "Alice & Bob",
      kind: "dm",
      participantUids: [ALICE, BOB],
      createdBy: ALICE,
      lastMessage: "Hey!",
      lastSenderName: "Alice",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").collection("messages").doc("m_1").set({
      convId: "conv_1",
      senderId: ALICE,
      senderName: "Alice",
      participantUids: [ALICE, BOB],
      text: "Hey Bob!",
      mediaType: "text",
      createdAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("conversations").where("participantUids", "array-contains", BOB).get()
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_1").collection("messages")
      .where("participantUids", "array-contains", BOB).get()
  );
  await assertFails(charlieDb.collection("conversations").doc("conv_1").get());
  await assertFails(
    charlieDb.collection("conversations").doc("conv_1").collection("messages").doc("m_1").get()
  );

  // Notifications: Alice notifies Bob, only Bob can read/mark seen
  await assertSucceeds(
    aliceDb.collection("users").doc(BOB).collection("notifications").doc("n_1").set({
      targetUserId: BOB,
      fromUserId: ALICE,
      fromName: "Alice",
      kind: "message",
      summary: "Sent you a message",
      seen: false,
      createdAt: now,
    })
  );
  await assertFails(charlieDb.collection("users").doc(BOB).collection("notifications").get());
  await assertSucceeds(bobDb.collection("users").doc(BOB).collection("notifications").get());
  await assertSucceeds(
    bobDb.collection("users").doc(BOB).collection("notifications").doc("n_1").update({ seen: true })
  );
});

test("Serverless WebRTC callSessions & ICE candidates enforce participant isolation & terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE).firestore();
  const now = new Date(Date.now() - 2000);
  const sampleSdp = "v=0\r\no=- 12345 2 IN IP4 127.0.0.1\r\ns=-\r\nt=0 0\r\n";

  await assertSucceeds(
    aliceDb.collection("callSessions").doc("call_101").set({
      callId: "call_101",
      convId: "dm_alice_uid_bob_uid",
      callerUid: ALICE,
      callerName: "Alice Patel",
      callerHandle: "alicepatel",
      calleeUid: BOB,
      calleeName: "Bob",
      participantUids: [ALICE, BOB],
      videoCall: true,
      status: "ringing",
      offerSdp: sampleSdp,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Third party Charlie cannot read or join
  await assertFails(charlieDb.collection("callSessions").doc("call_101").get());
  await assertFails(aliceDb.collection("callSessions").get());
  await assertSucceeds(
    bobDb.collection("callSessions").where("participantUids", "array-contains", BOB).get()
  );

  // Caller cannot forge callee answer
  await assertFails(
    aliceDb.collection("callSessions").doc("call_101").update({
      status: "answered",
      answerSdp: sampleSdp,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Callee answers with valid SDP
  await assertSucceeds(
    bobDb.collection("callSessions").doc("call_101").update({
      status: "answered",
      answerSdp: sampleSdp,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // ICE candidate exchange scoped to participants
  await assertSucceeds(
    aliceDb.collection("callSessions").doc("call_101").collection("candidates").doc("cand_1").set({
      callId: "call_101",
      fromUid: ALICE,
      participantUids: [ALICE, BOB],
      sdpMid: "0",
      sdpMLineIndex: 0,
      candidate: "candidate:1 1 UDP 2122252543 192.168.1.2 5000 typ host",
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("callSessions").doc("call_101").collection("candidates")
      .where("participantUids", "array-contains", BOB).get()
  );
  await assertFails(
    charlieDb.collection("callSessions").doc("call_101").collection("candidates").doc("cand_1").get()
  );

  // Either participant ends call, then terminal lock blocks further updates
  await assertSucceeds(
    aliceDb.collection("callSessions").doc("call_101").update({
      status: "ended",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    bobDb.collection("callSessions").doc("call_101").update({
      status: "answered",
      answerSdp: sampleSdp,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

