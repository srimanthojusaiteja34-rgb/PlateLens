const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Chef Alice",
    calorieGoal: 2100,
    proteinGoalG: 120,
    carbsGoalG: 240,
    fatGoalG: 70,
    fiberGoalG: 30,
    sugarLimitG: 50,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validMeal(uid, ts, overrides = {}) {
  return {
    userId: uid,
    foodName: "Hyderabadi Chicken Biryani",
    cuisine: "Indian",
    mealType: "LUNCH",
    dateKey: "2026-12-27",
    servingWeightG: 320,
    portionMultiplier: 1.0,
    portionLabel: "1 medium bowl",
    calories: 560,
    proteinG: 26,
    carbsG: 68,
    fatG: 19,
    fiberG: 4,
    sugarG: 3,
    confidence: "MEDIUM",
    source: "AI_ESTIMATE",
    notes: "Oil and ghee may vary by restaurant.",
    hasMissingNutrients: false,
    createdAt: ts,
    updatedAt: ts,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write profile or meals", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("meals").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("meals")
      .doc("meal_1")
      .set(validMeal(ALICE_UID, ts))
  );
});

test("Owner can create, read, update, and list own profile and meals", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      calorieGoal: 2250,
      updatedAt: updated,
    })
  );

  // Listing /users is forbidden
  await assertFails(aliceDb.collection("users").get());

  // Meals CRUD
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("meals")
      .doc("meal_1")
      .set(validMeal(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("meals").get()
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("meals")
      .where("dateKey", "==", "2026-12-27")
      .get()
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("meals")
      .doc("meal_1")
      .update({
        foodName: "Hyderabadi Dum Biryani",
        servingWeightG: 400,
        portionMultiplier: 1.25,
        calories: 700,
        source: "USER_EDITED",
        updatedAt: updated,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("meals")
      .doc("meal_1")
      .delete()
  );
});

test("Cross-user access is strictly denied", async () => {
  const ts = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).set(validProfile(BOB_UID, ts));
    await ctx
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("meals")
      .doc("bob_meal")
      .set(validMeal(BOB_UID, ts));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("meals").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("meals").doc("bob_meal").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("meals")
      .doc("bob_meal")
      .delete()
  );
});

test("Invalid payloads, shadow fields, @DocumentId 'id', and future timestamps are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);
  const futureTs = new Date(Date.now() + 60000);

  // Ghost / @DocumentId field rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("meals")
      .doc("meal_id_leak")
      .set(validMeal(ALICE_UID, ts, { id: "meal_id_leak" }))
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("meals")
      .doc("meal_ghost")
      .set(validMeal(ALICE_UID, ts, { isAdmin: true }))
  );

  // Bad dateKey format
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("meals")
      .doc("meal_bad_date")
      .set(validMeal(ALICE_UID, ts, { dateKey: "27/12/2026" }))
  );

  // Negative calories
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("meals")
      .doc("meal_neg")
      .set(validMeal(ALICE_UID, ts, { calories: -50 }))
  );

  // Future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("meals")
      .doc("meal_future")
      .set(validMeal(ALICE_UID, futureTs))
  );

  // Spoofed userId
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("meals")
      .doc("meal_spoof")
      .set(validMeal(BOB_UID, ts))
  );

  // Immutable createdAt mutation on update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("meals")
      .doc("meal_imm")
      .set(validMeal(ALICE_UID, ts))
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("meals")
      .doc("meal_imm")
      .update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );
});

test("Optional notes field may be omitted cleanly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);
  const meal = validMeal(ALICE_UID, ts);
  delete meal.notes;

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("meals")
      .doc("meal_no_notes")
      .set(meal)
  );
});
