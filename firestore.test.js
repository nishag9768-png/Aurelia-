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
const ADMIN_EMAIL = "nishag9768@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("creator_profiles").where("visibility", "==", "public").get());
  await assertFails(unauth.collection("posts").where("visibility", "==", "public").where("status", "==", "published").get());
  await assertFails(unauth.collection("stories").where("visibility", "==", "public").get());
  await assertFails(unauth.collection("conversations").where("participantUids", "array-contains", ALICE_UID).get());
});

test("UserAccount PII isolation and owner-only CRUD", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice Laurent",
      handle: "alice_laurent",
      bio: "Architectural curator in Paris.",
      avatarKey: "img_editorial_fashion",
      coverKey: "img_aurelia_hero",
      privateAccount: false,
      notificationsEnabled: true,
      aiPersonalizationEnabled: true,
      creatorTier: "ATELIER",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read Alice's private UserAccount (PII)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ bio: "Hacked" }));

  // Alice can partially update her own bio without touching createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Curator & collector.",
      updatedAt: pastDate(500),
    })
  );

  // Reject future timestamp or immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Future tamper",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("CreatorProfile blocks self-verification and supports follower count +/-1", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  // Self-verification on create must fail
  await assertFails(
    aliceDb.collection("creator_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Laurent",
      handle: "alice_laurent",
      bio: "Curator",
      category: "Architecture",
      verified: true,
      followersCount: 0,
      followingCount: 0,
      postsCount: 0,
      visibility: "public",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid create with verified: false succeeds
  await assertSucceeds(
    aliceDb.collection("creator_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Laurent",
      handle: "alice_laurent",
      bio: "Curator",
      category: "Architecture",
      verified: false,
      followersCount: 0,
      followingCount: 0,
      postsCount: 0,
      visibility: "public",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered public list succeeds; unfiltered fails
  await assertSucceeds(bobDb.collection("creator_profiles").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("creator_profiles").get());

  // Bob can increment followersCount by 1, but cannot jump by 100 or verify Alice
  await assertSucceeds(
    bobDb.collection("creator_profiles").doc(ALICE_UID).update({
      followersCount: 1,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("creator_profiles").doc(ALICE_UID).update({
      followersCount: 100,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("creator_profiles").doc(ALICE_UID).update({
      verified: true,
      updatedAt: pastDate(500),
    })
  );
});

test("Posts, Comments, Query Alignment, and Engagement Delta Guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  // Reject @DocumentId 'id' inside payload
  await assertFails(
    aliceDb.collection("posts").doc("post_1").set({
      id: "post_1",
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "alice",
      authorVerified: false,
      caption: "Bad payload",
      category: "Design",
      mediaType: "image",
      hashtags: ["#aurelia"],
      visibility: "public",
      status: "published",
      likesCount: 0,
      commentsCount: 0,
      repostsCount: 0,
      bookmarksCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid published post & private draft post
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "alice",
      authorVerified: false,
      caption: "Golden hour travertine shadows.",
      category: "Architecture",
      location: "Milan, Italy",
      mediaKey: "img_editorial_architecture",
      mediaType: "image",
      hashtags: ["#architecture", "#aurelia"],
      visibility: "public",
      status: "published",
      likesCount: 0,
      commentsCount: 0,
      repostsCount: 0,
      bookmarksCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("posts").doc("draft_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "alice",
      authorVerified: false,
      caption: "Private unreleased lookbook notes.",
      category: "Fashion",
      mediaType: "text",
      hashtags: [],
      visibility: "private",
      status: "draft",
      likesCount: 0,
      commentsCount: 0,
      repostsCount: 0,
      bookmarksCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can query public published posts, and cannot read Alice's private draft or list unfiltered
  await assertSucceeds(
    bobDb.collection("posts").where("visibility", "==", "public").where("status", "==", "published").get()
  );
  await assertFails(bobDb.collection("posts").get());
  await assertFails(bobDb.collection("posts").doc("draft_1").get());

  // Alice can query her own posts (including drafts)
  await assertSucceeds(aliceDb.collection("posts").where("authorId", "==", ALICE_UID).get());

  // Bob can like (+1) and comment on post_1, but cannot edit caption or jump likesCount by 10
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 11,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      caption: "Hijacked caption",
      updatedAt: pastDate(500),
    })
  );

  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1").set({
      postId: "post_1",
      postAuthorId: ALICE_UID,
      postVisibility: "public",
      authorId: BOB_UID,
      authorName: "Bob",
      authorHandle: "bob",
      text: "Sublime composition.",
      createdAt: pastDate(400),
      updatedAt: pastDate(400),
    })
  );

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").collection("comments").where("postVisibility", "==", "public").get()
  );
});

test("User subcollections (bookmarks, following, notifications, reports) are isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("post_1").set({
      postId: "post_1",
      authorName: "Alice",
      caption: "Golden hour travertine shadows.",
      mediaKey: "img_editorial_architecture",
      category: "Architecture",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      targetId: "post_1",
      targetType: "post",
      reason: "Spam check test",
      status: "open",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reports").get());
});

test("Stories and Real-time Conversations/Messages enforce membership and validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("stories").doc("story_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "alice",
      caption: "Atelier dawn",
      mediaKey: "img_editorial_atelier",
      highlightTitle: "Milan",
      visibility: "public",
      viewsCount: 0,
      reactionsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("stories").where("visibility", "==", "public").get());

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").set({
      title: "Alice & Bob",
      groupThread: false,
      participantUids: [ALICE_UID, BOB_UID],
      lastMessage: "Welcome to Aurelia",
      lastSenderName: "Alice",
      unreadCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Participants can query their conversations; Charlie is denied
  await assertSucceeds(bobDb.collection("conversations").where("participantUids", "array-contains", BOB_UID).get());
  await assertFails(charlieDb.collection("conversations").doc("conv_1").get());

  // Bob can send a message in conv_1; Charlie cannot
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").set({
      conversationId: "conv_1",
      participantUids: [ALICE_UID, BOB_UID],
      senderId: BOB_UID,
      senderName: "Bob",
      text: "Thank you for the invite.",
      attachmentType: "none",
      edited: false,
      deleted: false,
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  await assertFails(
    charlieDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_2").set({
      conversationId: "conv_1",
      participantUids: [ALICE_UID, BOB_UID],
      senderId: "charlie_789",
      senderName: "Charlie",
      text: "Intrusion",
      attachmentType: "none",
      edited: false,
      deleted: false,
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

test("Red Team: Spoofed unverified admin email is rejected; verified admin succeeds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("creator_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "alice",
      bio: "Curator",
      category: "Art",
      verified: false,
      followersCount: 0,
      followingCount: 0,
      postsCount: 0,
      visibility: "public",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofedAdminDb.collection("creator_profiles").doc(ALICE_UID).update({
      verified: true,
      updatedAt: pastDate(300),
    })
  );

  const realAdminDb = testEnv.authenticatedContext("admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    realAdminDb.collection("creator_profiles").doc(ALICE_UID).update({
      verified: true,
      updatedAt: pastDate(300),
    })
  );

  await assertSucceeds(aliceDb.collection("creator_profiles").where("visibility", "==", "public").get());
});
