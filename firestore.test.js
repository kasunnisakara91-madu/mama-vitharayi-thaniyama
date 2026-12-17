const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("/usr/local/lib/node_modules/@firebase/rules-unit-testing/dist/index.cjs.js");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_ninja_123";
const BOB_UID = "bob_ninja_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      email: "hacker@example.com",
      botName: "NINJA X MD",
      commandPrefix: ".",
      preferredModel: "gemini-3.8-flash",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cloud_notes").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saved_commands").get()
  );
});

test("User profile: owner create, partial update, list denial, and immutability checks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Mirror CloudSyncRepository.upsertCloudProfile create payload
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Ninja",
      email: "alice@example.com",
      botName: "NINJA X MD",
      commandPrefix: ".",
      preferredModel: "gemini-3.8-flash",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Owner read succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Listing top-level users is denied even for signed-in users
  await assertFails(aliceDb.collection("users").get());

  // Mirror CloudSyncRepository.upsertCloudProfile update payload
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Cyber",
      email: "alice@example.com",
      botName: "SHADOW X",
      commandPrefix: "!",
      preferredModel: "gemini-4-hydrogen",
      updatedAt: updated,
    })
  );

  // Reject mutating userId or createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userId: BOB_UID,
      updatedAt: updated,
    })
  );

  // Reject future timestamp tampering
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      botName: "TAMPER",
      updatedAt: new Date(Date.now() + 120000),
    })
  );

  // Reject cross-user read & write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      botName: "Hijacked",
      updatedAt: updated,
    })
  );

  // Reject extra @DocumentId 'id' field on fresh doc
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      id: BOB_UID,
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      botName: "NINJA X MD",
      commandPrefix: ".",
      preferredModel: "gemini-3.8-flash",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cloud AI Notes: owner create, Kotlin orderBy list query, update, delete, validation & isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const noteRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("cloud_notes")
    .doc("note_1");

  // Mirror CloudSyncRepository.saveCloudNote
  await assertSucceeds(
    noteRef.set({
      userId: ALICE_UID,
      title: "Sinhala AI Assistant",
      content: "ශ්‍රී ලංකාවේ තාක්ෂණික දියුණුව.",
      modeId: "SINHALA",
      modelUsed: "gemini-3.8-flash",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Mirror CloudSyncRepository.observeCloudNotes query
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cloud_notes")
      .orderBy("updatedAt", "desc")
      .limit(100)
      .get()
  );

  // Mirror CloudSyncRepository.updateCloudNote
  await assertSucceeds(
    noteRef.update({
      title: "Sinhala AI Note Updated",
      content: "Updated markdown response.",
      modeId: "SINHALA",
      modelUsed: "gemini-4-hydrogen",
      updatedAt: updated,
    })
  );

  // Reject empty or oversized fields
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cloud_notes")
      .doc("note_invalid")
      .set({
        userId: ALICE_UID,
        title: "",
        content: "Body",
        modeId: "CHAT",
        modelUsed: "gemini-3.8-flash",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject cross-user list, get, update, delete
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cloud_notes")
      .orderBy("updatedAt", "desc")
      .limit(100)
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cloud_notes")
      .doc("note_1")
      .delete()
  );

  // Owner delete succeeds
  await assertSucceeds(noteRef.delete());
});

test("Saved Cloud Commands: owner create, Kotlin orderBy list query, isolation, and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const cmdRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("saved_commands")
    .doc("cmd_1");

  // Mirror CloudSyncRepository.saveCommandBookmark
  await assertSucceeds(
    cmdRef.set({
      userId: ALICE_UID,
      commandText: ".song Numb Linkin Park",
      label: "Play Numb",
      category: "MEDIA",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Mirror CloudSyncRepository.observeSavedCommands query
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_commands")
      .orderBy("updatedAt", "desc")
      .limit(100)
      .get()
  );

  // Reject forged userId inside Alice's subcollection
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_commands")
      .doc("cmd_forged")
      .set({
        userId: BOB_UID,
        commandText: ".alive",
        label: "Forged",
        category: "GENERAL",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject cross-user list/delete
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_commands").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_commands")
      .doc("cmd_1")
      .delete()
  );

  // Owner delete succeeds
  await assertSucceeds(cmdRef.delete());
});
