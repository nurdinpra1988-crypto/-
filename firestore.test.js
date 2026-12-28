const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "teacher_alice_123";
const BOB_UID = "teacher_bob_456";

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

function sampleReading(uid, override = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    room: "ป.5/4",
    homeRoom: "ป.5/4",
    date: "2026-12-28",
    studentName: "เด็กชายทดสอบ ขยันอ่าน",
    type: "กีรออาตี2",
    page: 12,
    passed: true,
    sheetSynced: false,
    createdAt: now,
    updatedAt: now,
    ...override,
  };
}

test("Unauthenticated user cannot read or write reading_records", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("reading_records").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("reading_records").doc("rec_1").set(sampleReading(ALICE_UID))
  );
});

test("Owner can create, read, list, update sheetSynced, and delete reading_records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("reading_records");

  await assertSucceeds(col.doc("rec_1").set(sampleReading(ALICE_UID)));
  await assertSucceeds(col.get());
  await assertSucceeds(col.where("room", "==", "ป.5/4").get());
  await assertSucceeds(
    col.doc("rec_1").update({
      sheetSynced: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(col.doc("rec_1").delete());
});

test("Cross-user access is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).collection("reading_records").doc("bob_rec").set(sampleReading(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobCol = aliceDb.collection("users").doc(BOB_UID).collection("reading_records");
  await assertFails(bobCol.get());
  await assertFails(bobCol.doc("bob_rec").get());
  await assertFails(bobCol.doc("bob_rec").update({ sheetSynced: true, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bobCol.doc("bob_rec").delete());
});

test("Rejects extra @DocumentId id key, future timestamps, out-of-range page, and immutable field mutation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("reading_records");

  await assertFails(col.doc("bad_id_field").set(sampleReading(ALICE_UID, { id: "bad_id_field" })));
  await assertFails(col.doc("bad_page").set(sampleReading(ALICE_UID, { page: 5000 })));
  await assertFails(col.doc("bad_future").set(sampleReading(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })));
  await assertFails(col.doc("spoof_uid").set(sampleReading(BOB_UID)));
  await assertFails(col.doc("ghost_field").set(sampleReading(ALICE_UID, { isAdmin: true })));

  await assertSucceeds(col.doc("valid_rec").set(sampleReading(ALICE_UID)));
  await assertFails(col.doc("valid_rec").update({ createdAt: new Date(Date.now() - 500), updatedAt: new Date(Date.now() - 500) }));
});

test("Goal and premium records validate owner isolation and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("goal_records").doc("goal_1").set({
      userId: ALICE_UID,
      room: "ป.5/4",
      date: "2026-12-28",
      studentName: "เด็กหญิงทดสอบ",
      itemId: "item_1",
      passed: true,
      sheetSynced: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("premium_records").doc("prem_1").set({
      userId: ALICE_UID,
      date: "2026-12-28",
      studentName: "เด็กหญิงพรีเมียม",
      surahNo: 114,
      ayah: 6,
      done: true,
      sheetSynced: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("premium_records").doc("prem_bad").set({
      userId: ALICE_UID,
      date: "2026-12-28",
      studentName: "เด็กหญิงพรีเมียม",
      surahNo: 150,
      ayah: 6,
      done: true,
      sheetSynced: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Thai reading records enforce owner isolation, valid books, and page caps (45/200)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("thai_reading_records");

  await assertSucceeds(
    col.doc("th_1").set({
      userId: ALICE_UID,
      room: "ป.1/1",
      date: "2026-12-28",
      studentName: "เด็กชายไทย รักการอ่าน",
      bookType: "เล่ม 1",
      page: 45,
      passed: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    col.doc("th_2").set({
      userId: ALICE_UID,
      room: "ป.4/2",
      date: "2026-12-28",
      studentName: "เด็กหญิงไทย อ่านเก่ง",
      bookType: "หนังสือ",
      page: 200,
      passed: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    col.doc("th_bad_book").set({
      userId: ALICE_UID,
      room: "ป.1/1",
      date: "2026-12-28",
      studentName: "เด็กชายไทย",
      bookType: "เล่ม 5",
      page: 10,
      passed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    col.doc("th_bad_page_vol").set({
      userId: ALICE_UID,
      room: "ป.1/1",
      date: "2026-12-28",
      studentName: "เด็กชายไทย",
      bookType: "เล่ม 2",
      page: 46,
      passed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    col.doc("th_bad_page_book").set({
      userId: ALICE_UID,
      room: "ป.4/2",
      date: "2026-12-28",
      studentName: "เด็กหญิงไทย",
      bookType: "หนังสือ",
      page: 201,
      passed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("thai_reading_records").get());
  await assertSucceeds(col.doc("th_1").delete());
});
