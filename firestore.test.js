const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_1";
const BOB_UID = "bob_student_2";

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

test("Unauthenticated users cannot read or write student data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Léa",
      totalStars: 0,
      totalExercisesCompleted: 0,
      totalCorrectAnswers: 0,
      currentStreak: 0,
      bestStreak: 0,
      voiceReadAloudEnabled: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("chapter_progress").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("exercise_attempts").get());
});

test("Owner can create and partially update StudentProfile; shadow fields & future timestamps fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Léa",
      totalStars: 3,
      totalExercisesCompleted: 5,
      totalCorrectAnswers: 4,
      currentStreak: 2,
      bestStreak: 3,
      voiceReadAloudEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalStars: 6,
      totalExercisesCompleted: 8,
      totalCorrectAnswers: 7,
      currentStreak: 5,
      bestStreak: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId 'id' field or future timestamp on create
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      id: BOB_UID,
      userId: BOB_UID,
      displayName: "Bob",
      totalStars: 0,
      totalExercisesCompleted: 0,
      totalCorrectAnswers: 0,
      currentStreak: 0,
      bestStreak: 0,
      voiceReadAloudEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      totalStars: 0,
      totalExercisesCompleted: 0,
      totalCorrectAnswers: 0,
      currentStreak: 0,
      bestStreak: 0,
      voiceReadAloudEnabled: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user access to profile, chapter_progress, and exercise_attempts is denied", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      totalStars: 2,
      totalExercisesCompleted: 2,
      totalCorrectAnswers: 2,
      currentStreak: 2,
      bestStreak: 2,
      voiceReadAloudEnabled: true,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(BOB_UID).collection("chapter_progress").doc("ch_1").set({
      userId: BOB_UID,
      chapterId: "ch_1",
      chapterNumber: 1,
      starsEarned: 2,
      lessonsCompleted: 3,
      totalLessons: 13,
      correctCount: 5,
      attemptCount: 6,
      bestScorePercent: 83,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("chapter_progress").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("chapter_progress").doc("ch_1").update({
      starsEarned: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can list, create, and update chapter_progress and create/list exercise_attempts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Empty subcollection list succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("chapter_progress").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("exercise_attempts").get());

  // Create chapter progress
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chapter_progress").doc("ch_3").set({
      userId: ALICE_UID,
      chapterId: "ch_3",
      chapterNumber: 3,
      starsEarned: 2,
      lessonsCompleted: 2,
      totalLessons: 4,
      correctCount: 4,
      attemptCount: 5,
      bestScorePercent: 80,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update chapter progress
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chapter_progress").doc("ch_3").update({
      starsEarned: 3,
      lessonsCompleted: 4,
      correctCount: 9,
      attemptCount: 10,
      bestScorePercent: 100,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Create exercise attempt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("exercise_attempts").doc("att_1").set({
      userId: ALICE_UID,
      chapterId: "ch_3",
      lessonId: "3-1",
      exerciseType: "ADDITION",
      promptText: "2 + 3 = ?",
      correct: true,
      usedVoiceHelp: false,
      starsAwarded: 1,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Exercise attempts are immutable (update denied)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("exercise_attempts").doc("att_1").update({
      correct: false,
    })
  );
});
