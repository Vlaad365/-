const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_1";
const BOB_UID = "bob_user_2";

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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated user cannot read or write any health collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("waterLogs").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("waterLogs").doc("w1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      amountMl: 250,
      timeLabel: "09:30",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("UserProfile: owner create, partial update, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Алиса",
      stepGoal: 10000,
      waterGoalMl: 2200,
      calorieGoal: 2000,
      sleepGoalMinutes: 480,
      targetWeightKg: 62.5,
      cycleLengthDays: 28,
      periodLengthDays: 5,
      cycleTrackingEnabled: true,
      stepSensorEnabled: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update of goals
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      stepGoal: 12000,
      waterGoalMl: 2500,
      updatedAt: pastDate(1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Reject ghost field (shadow update)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(100),
    })
  );

  // Reject cross-user read & write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      stepGoal: 5000,
      updatedAt: pastDate(100),
    })
  );
  // Reject listing /users root collection
  await assertFails(aliceDb.collection("users").get());
});

test("Activity, Sleep, Water, and Meal logs: owner CRUD & validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(10000);

  // Activity
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activityLogs").doc("act_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      steps: 8400,
      workoutType: "Бег",
      durationMinutes: 40,
      caloriesBurned: 380,
      note: "Утренняя пробежка",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activityLogs").get()
  );

  // Sleep
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sleepLogs").doc("slp_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      bedTime: "23:15",
      wakeTime: "07:10",
      durationMinutes: 475,
      quality: 4,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Water (reject invalid amount & @DocumentId 'id' leakage)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("waterLogs").doc("wat_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      amountMl: 300,
      timeLabel: "10:15",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("waterLogs").doc("wat_bad").set({
      id: "wat_bad",
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      amountMl: 300,
      timeLabel: "10:15",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Meal
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mealLogs").doc("meal_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      mealType: "BREAKFAST",
      title: "Овсянка с ягодами",
      calories: 390,
      proteinGrams: 14,
      fatGrams: 10,
      carbsGrams: 58,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("mealLogs").doc("meal_bad").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      mealType: "INVALID_MEAL",
      title: "Обед",
      calories: 500,
      proteinGrams: 20,
      fatGrams: 15,
      carbsGrams: 50,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Medications, MedicationIntakes, BodyMetrics, MoodLogs, CycleLogs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  // Medication + toggle intake
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("medications").doc("med_1").set({
      userId: ALICE_UID,
      name: "Витамин D3",
      dosage: "2000 МЕ",
      scheduleSlot: "MORNING",
      reminderHour: 9,
      reminderMinute: 0,
      reminderEnabled: true,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("medicationIntakes").doc("med_1_2026-12-10").set({
      userId: ALICE_UID,
      medicationId: "med_1",
      medicationName: "Витамин D3",
      dateKey: "2026-12-10",
      taken: true,
      takenTimeLabel: "09:05",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // BodyMetrics: valid subset + reject completely empty metric
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bodyMetrics").doc("bm_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      heartRateBpm: 68,
      systolicMmHg: 118,
      diastolicMmHg: 76,
      weightKg: 64.2,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bodyMetrics").doc("bm_empty").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // MoodLog with breathing session
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("moodLogs").doc("mood_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      moodScore: 4,
      stressLevel: 2,
      emotionTags: ["Спокойствие", "Фокус"],
      breathingTechnique: "4-7-8",
      breathingMinutes: 5,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // CycleLog
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cycleLogs").doc("cyc_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      flowLevel: "LIGHT",
      phase: "MENSTRUAL",
      symptoms: ["Усталость"],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user isolation on subcollections
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bodyMetrics").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cycleLogs").doc("cyc_1").delete()
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("waterLogs").doc("wat_future").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      amountMl: 250,
      timeLabel: "11:00",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
