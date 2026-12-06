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
const ADMIN_EMAIL = "aliyevmuslimbek8@gmail.com";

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

function validUserPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Alice Creator",
    email: "alice@example.com",
    role: "user",
    status: "active",
    preferredLanguage: "en",
    totalGenerations: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validCreationPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    userDisplayName: "Alice Creator",
    userEmail: "alice@example.com",
    mode: "MODE_PORTRAIT",
    prompt: "Cyberpunk neon lighting studio portrait",
    preserveFace: true,
    hasOriginalInput: true,
    editedThumbnailBase64: "dGVzdF9pbWFnZV9iYXNlNjQ=",
    moderationStatus: "approved",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertFails(unauthDb.collection("creations").get());
  await assertFails(unauthDb.collection("creations").doc("c1").set(validCreationPayload(ALICE_UID)));
});

test("User profile create, partial update, privilege escalation block, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  // Valid create matching Kotlin StudioRepository.ensureUserProfile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );

  // Valid partial update of preferredLanguage & totalGenerations
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "uz",
      totalGenerations: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject self-assigned admin role on create or update
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, { role: "admin" }))
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / @DocumentId 'id' leak
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, { id: BOB_UID }))
  );

  // Reject cross-user read and list
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Creations: owner create, filtered query, immutable fields, and negative checks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  await assertSucceeds(
    aliceDb.collection("creations").doc("creation_1").set(validCreationPayload(ALICE_UID))
  );

  // Matches Kotlin StudioRepository.observeUserCreations query
  await assertSucceeds(
    aliceDb.collection("creations").where("userId", "==", ALICE_UID).get()
  );

  // Unfiltered query denied for non-admin
  await assertFails(aliceDb.collection("creations").get());

  // Cross-user read/delete denied
  await assertFails(bobDb.collection("creations").doc("creation_1").get());
  await assertFails(bobDb.collection("creations").doc("creation_1").delete());

  // Reject user modifying moderationStatus or createdAt
  await assertFails(
    aliceDb.collection("creations").doc("creation_1").update({
      moderationStatus: "hidden",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("creations").doc("creation_future").set(
      validCreationPayload(ALICE_UID, {
        createdAt: new Date(Date.now() + 120000),
        updatedAt: new Date(Date.now() + 120000),
      })
    )
  );

  // Reject oversized prompt (> 1000 chars)
  await assertFails(
    aliceDb.collection("creations").doc("creation_long").set(
      validCreationPayload(ALICE_UID, { prompt: "x".repeat(1001) })
    )
  );
});

test("Admin: verified bootstrapped admin succeeds; unverified email spoof fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("creations").doc("creation_1").set(validCreationPayload(ALICE_UID)));

  // Spoof attack: matching email but email_verified = false
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofDb.collection("users").get());
  await assertFails(spoofDb.collection("creations").get());

  // Verified bootstrapped admin
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(adminDb.collection("creations").get());
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      status: "suspended",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("creations").doc("creation_1").update({
      moderationStatus: "flagged",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
