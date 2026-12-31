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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validAppPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    name: "Nova Tasks",
    developer: "PixelCraft Labs",
    description: "Organize daily plans and reminders with clean Material widgets.",
    category: "Productivity",
    iconColor: "#01875F",
    iconGlyph: "checklist",
    version: "2.1.0",
    sizeMb: 28.4,
    rating: 4.8,
    downloadsCount: 0,
    featured: true,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validInstallPayload(appId, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    appId,
    appName: "Nova Tasks",
    developer: "PixelCraft Labs",
    category: "Productivity",
    iconColor: "#01875F",
    iconGlyph: "checklist",
    version: "2.1.0",
    sizeMb: 28.4,
    installedAt: past,
    updatedAt: past,
    ...overrides,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write apps or installs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("apps").get());
  await assertFails(unauthDb.collection("apps").doc("app_1").set(validAppPayload(ALICE_UID)));
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("installs").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("installs")
      .doc("app_1")
      .set(validInstallPayload("app_1"))
  );
});

test("Owner can create, list (filtered), update metadata, increment downloads, and delete app", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const appRef = aliceDb.collection("apps").doc("app_nova");

  // Create valid Kotlin-aligned payload (no @DocumentId 'id' field)
  await assertSucceeds(appRef.set(validAppPayload(ALICE_UID)));

  // Filtered query matching Kotlin AppRepository.observeApps(uid)
  await assertSucceeds(
    aliceDb.collection("apps").where("userId", "==", ALICE_UID).get()
  );

  // Unfiltered query on top-level apps must be rejected
  await assertFails(aliceDb.collection("apps").get());

  // Metadata partial update preserves createdAt and userId
  await assertSucceeds(
    appRef.update({
      name: "Nova Tasks Pro",
      rating: 4.9,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Download increment action (+1 only)
  await assertSucceeds(
    appRef.update({
      downloadsCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject arbitrary download count jump
  await assertFails(
    appRef.update({
      downloadsCount: 999,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    appRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Owner can delete
  await assertSucceeds(appRef.delete());
});

test("Reject invalid app payloads, ghost fields, future timestamps, and @DocumentId id", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Reject 'id' field in document body
  await assertFails(
    aliceDb.collection("apps").doc("app_with_id").set(
      validAppPayload(ALICE_UID, { id: "app_with_id" })
    )
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("apps").doc("app_ghost").set(
      validAppPayload(ALICE_UID, { isVerified: true })
    )
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("apps").doc("app_future").set(
      validAppPayload(ALICE_UID, { updatedAt: new Date(Date.now() + 60000) })
    )
  );

  // Reject invalid category
  await assertFails(
    aliceDb.collection("apps").doc("app_badcat").set(
      validAppPayload(ALICE_UID, { category: "Malware" })
    )
  );

  // Reject rating out of bounds
  await assertFails(
    aliceDb.collection("apps").doc("app_badrating").set(
      validAppPayload(ALICE_UID, { rating: 6.5 })
    )
  );

  // Reject non-HTTPS iconUrl
  await assertFails(
    aliceDb.collection("apps").doc("app_http_icon").set(
      validAppPayload(ALICE_UID, { iconUrl: "http://insecure.example/icon.png" })
    )
  );
});

test("Cross-user access to apps and installs is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("apps").doc("bob_app").set(validAppPayload(BOB_UID));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("installs")
      .doc("bob_app")
      .set(validInstallPayload("bob_app"));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("apps").doc("bob_app").get());
  await assertFails(
    aliceDb.collection("apps").doc("bob_app").update({ name: "Hijacked" })
  );
  await assertFails(aliceDb.collection("apps").doc("bob_app").delete());
  await assertFails(
    aliceDb.collection("apps").where("userId", "==", BOB_UID).get()
  );
  await assertFails(
    aliceDb.collection("apps").doc("spoof_app").set(validAppPayload(BOB_UID))
  );

  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("installs").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("installs")
      .doc("bob_app")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("installs")
      .doc("new_app")
      .set(validInstallPayload("new_app"))
  );
});

test("Owner can install, list (including empty), update, and uninstall apps in users/{uid}/installs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const installsCol = aliceDb.collection("users").doc(ALICE_UID).collection("installs");

  // Empty list query succeeds
  await assertSucceeds(installsCol.get());

  // Install valid app
  await assertSucceeds(installsCol.doc("app_nova").set(validInstallPayload("app_nova")));

  // Update version
  await assertSucceeds(
    installsCol.doc("app_nova").update({
      version: "2.2.0",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mismatched appId vs doc ID
  await assertFails(
    installsCol.doc("app_mismatch").set(validInstallPayload("other_id"))
  );

  // Uninstall
  await assertSucceeds(installsCol.doc("app_nova").delete());
});

test("App reviews enforce ownership, parent existence, rating bounds, and filtered queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 4000);

  // Reject review for non-existent parent app
  await assertFails(
    aliceDb.collection("apps").doc("missing_app").collection("reviews").doc("rev_1").set({
      userId: ALICE_UID,
      appId: "missing_app",
      authorName: "Alice",
      rating: 5,
      comment: "Great!",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Seed parent app
  await assertSucceeds(aliceDb.collection("apps").doc("app_nova").set(validAppPayload(ALICE_UID)));

  // Valid review creation
  const revRef = aliceDb.collection("apps").doc("app_nova").collection("reviews").doc("rev_1");
  await assertSucceeds(
    revRef.set({
      userId: ALICE_UID,
      appId: "app_nova",
      authorName: "Alice",
      rating: 5,
      comment: "Super responsive and thoughtfully designed!",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Filtered query succeeds; unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("apps").doc("app_nova").collection("reviews").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(
    aliceDb.collection("apps").doc("app_nova").collection("reviews").get()
  );

  // Reject invalid rating (0 or 6)
  await assertFails(
    aliceDb.collection("apps").doc("app_nova").collection("reviews").doc("rev_bad").set({
      userId: ALICE_UID,
      appId: "app_nova",
      authorName: "Alice",
      rating: 6,
      comment: "Out of bounds",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Cross-user read/delete denied
  await assertFails(bobDb.collection("apps").doc("app_nova").collection("reviews").doc("rev_1").get());
  await assertFails(bobDb.collection("apps").doc("app_nova").collection("reviews").doc("rev_1").delete());

  // Owner can delete
  await assertSucceeds(revRef.delete());
});

