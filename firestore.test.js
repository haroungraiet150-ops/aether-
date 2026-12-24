const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_aether";
const BOB_UID = "bob_aether";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validSettings(uid, now) {
  return {
    userId: uid,
    themeName: "AURORA",
    iconPack: "MINIMAL",
    gridColumns: 4,
    ambientDisplay: true,
    showTicker: true,
    lowRamMode: false,
    swipeUpAction: "APP_DRAWER",
    swipeDownAction: "CONTROL_CENTER",
    doubleTapAction: "LOCK_SCREEN",
    eqPreset: "STUDIO",
    eqBands: [0, 0, 0, 0, 0],
    visualizerStyle: "BARS",
    createdAt: now,
    updatedAt: now,
  };
}

function validBackup(uid, now) {
  return {
    userId: uid,
    label: "Workday Minimal",
    themeName: "AMBER",
    iconPack: "MONO",
    gridColumns: 5,
    ambientDisplay: true,
    showTicker: false,
    lowRamMode: true,
    swipeUpAction: "SEARCH",
    swipeDownAction: "CONTROL_CENTER",
    doubleTapAction: "RAM_BOOST",
    eqPreset: "VOCAL",
    createdAt: now,
    updatedAt: now,
  };
}

function validPlaylist(uid, now) {
  return {
    userId: uid,
    name: "Late Night Lossless",
    mood: "Calm",
    trackIds: ["nocturne", "solstice"],
    offline: true,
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("settings").doc("current").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("settings").doc("current").set(validSettings(ALICE_UID, past)));
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("backups").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("playlists").get());
});

test("Owner can create, read, and partially update settings; ghost fields and bad enums fail", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const ref = alice.collection("users").doc(ALICE_UID).collection("settings").doc("current");

  await assertSucceeds(ref.set(validSettings(ALICE_UID, past)));
  await assertSucceeds(ref.get());
  await assertSucceeds(
    ref.update({
      themeName: "EMERALD",
      gridColumns: 5,
      eqBands: [4, 2, 0, 2, 3],
      eqPreset: "CUSTOM",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation fails
  await assertFails(ref.update({ createdAt: new Date(Date.now() - 500), updatedAt: new Date(Date.now() - 500) }));
  // Invalid gridColumns fails
  await assertFails(ref.update({ gridColumns: 9, updatedAt: new Date(Date.now() - 500) }));
  // Future timestamp fails
  await assertFails(ref.update({ updatedAt: new Date(Date.now() + 60000) }));
  // Ghost field on create fails
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("settings").doc("ghost").set({
      ...validSettings(ALICE_UID, past),
      isAdmin: true,
    })
  );
  // Including @DocumentId "id" fails
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("settings").doc("withid").set({
      id: "withid",
      ...validSettings(ALICE_UID, past),
    })
  );
});

test("Owner can manage backups and playlists; cross-user access is strictly denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  const backupRef = alice.collection("users").doc(ALICE_UID).collection("backups").doc("bak_1");
  await assertSucceeds(backupRef.set(validBackup(ALICE_UID, past)));
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("backups").get());
  await assertSucceeds(backupRef.update({ label: "Studio Desk", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("backups").doc("bak_1").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("backups").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("backups").doc("bak_1").delete());

  const plRef = alice.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1");
  await assertSucceeds(plRef.set(validPlaylist(ALICE_UID, past)));
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("playlists").get());
  await assertSucceeds(plRef.update({ offline: false, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").set(validPlaylist(BOB_UID, past)));
  await assertSucceeds(plRef.delete());
});
