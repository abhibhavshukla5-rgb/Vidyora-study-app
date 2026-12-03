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
const OWNER_UID = "owner_uid_1";
const OWNER_EMAIL = "rajkumarishukla92@gmail.com";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("subjects").where("published", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("plans").get());
  await assertFails(unauthDb.collection("adminLogs").get());
});

test("Student registration enforces role=student and blocks privilege escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  // Valid student registration succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Sharma",
      email: "alice@example.com",
      studentClass: "Class 12",
      board: "CBSE",
      subjects: ["Physics", "Mathematics"],
      learningPreference: "Step-by-step",
      role: "student",
      accountStatus: "active",
      dailyGoalMinutes: 45,
      streakCount: 0,
      totalStudyMinutes: 0,
      completedChaptersCount: 0,
      communityOptIn: false,
      notificationsEnabled: true,
      deletionRequested: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Spoofing role=owner on create fails
  await assertFails(
    aliceDb.collection("users").doc("spoof_uid").set({
      userId: "spoof_uid",
      fullName: "Spoofer",
      email: "spoofer@example.com",
      studentClass: "Class 12",
      board: "CBSE",
      role: "owner",
      accountStatus: "active",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student cannot update their own role or accountStatus
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "owner",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Student can update allowed profile fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Alice R. Sharma",
      dailyGoalMinutes: 60,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Student cannot list all users (PII isolation)
  await assertFails(aliceDb.collection("users").get());
});

test("Email spoofing attack against bootstrapped owner is rejected when email_verified=false", async () => {
  const spoofDb = testEnv.authenticatedContext("attacker_uid", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    spoofDb.collection("subjects").doc("sub_hack").set({
      name: "Hacked",
      board: "CBSE",
      studentClass: "Class 12",
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(spoofDb.collection("adminLogs").get());
});

test("Verified owner can manage subjects, notes with copyright metadata, plans, and view all students", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    ownerDb.collection("subjects").doc("phys_12").set({
      name: "Physics",
      board: "CBSE",
      studentClass: "Class 12",
      iconKey: "science",
      published: true,
      chapterCount: 4,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    ownerDb.collection("notes").doc("note_1").set({
      subjectId: "phys_12",
      subjectName: "Physics",
      chapterId: "ch_1",
      chapterTitle: "Electrostatics",
      topicTitle: "Gauss Law",
      studentClass: "Class 12",
      board: "CBSE",
      contentMarkdown: "# Gauss Law\nFlux equals enclosed charge divided by epsilon_0.",
      creatorName: "Vidyora Academic Board",
      ownershipInfo: "Original Content by Vidyora AI",
      licenseType: "Proprietary Educational License",
      sourceAttribution: "Vidyora Curriculum Lab",
      copyrightNotice: "© 2026 Vidyora AI. Authorized student study use only.",
      downloadPermitted: true,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(ownerDb.collection("users").get());
});

test("Student can query only published notes and cannot modify or create notes", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);
  await ownerDb.collection("notes").doc("pub_note").set({
    subjectId: "phys_12",
    subjectName: "Physics",
    chapterId: "ch_1",
    chapterTitle: "Electrostatics",
    topicTitle: "Coulomb Law",
    studentClass: "Class 12",
    board: "CBSE",
    contentMarkdown: "Force is proportional to product of charges.",
    creatorName: "Vidyora Academic Board",
    ownershipInfo: "Original",
    licenseType: "Vidyora Standard",
    sourceAttribution: "Vidyora Lab",
    copyrightNotice: "© 2026 Vidyora AI",
    downloadPermitted: true,
    published: true,
    createdAt: now,
    updatedAt: now,
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  // Filtered query succeeds
  await assertSucceeds(
    aliceDb.collection("notes").where("published", "==", true).get()
  );
  // Unfiltered query fails
  await assertFails(aliceDb.collection("notes").get());
  // Student cannot write notes
  await assertFails(
    aliceDb.collection("notes").doc("student_note").set({
      subjectId: "phys_12",
      subjectName: "Physics",
      chapterId: "ch_1",
      chapterTitle: "Electrostatics",
      topicTitle: "Fake",
      studentClass: "Class 12",
      board: "CBSE",
      contentMarkdown: "Fake",
      creatorName: "Alice",
      ownershipInfo: "Fake",
      licenseType: "MIT",
      sourceAttribution: "Self",
      copyrightNotice: "None",
      downloadPermitted: true,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Subscription & Payment security: students can enroll in FREE only and cannot self-activate PRO or settle payments", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Free plan enrollment succeeds
  await assertSucceeds(
    aliceDb.collection("subscriptions").doc(`sub_${ALICE_UID}_free`).set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      planId: "free",
      status: "active",
      amountInr: 0,
      billingPeriod: "monthly",
      autoRenew: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student self-activating PRO plan fails
  await assertFails(
    aliceDb.collection("subscriptions").doc(`sub_${ALICE_UID}_pro`).set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      planId: "pro",
      status: "active",
      amountInr: 99,
      billingPeriod: "monthly",
      autoRenew: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student creating pending_verification test payment order succeeds
  await assertSucceeds(
    aliceDb.collection("payments").doc("pay_test_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      planId: "pro",
      orderRef: "rzp_test_order_101",
      amountInr: 99,
      status: "pending_verification",
      settlementStatus: "not_settled",
      mode: "test",
      notes: "Test checkout initiated",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student cannot self-verify or settle payment
  await assertFails(
    aliceDb.collection("payments").doc("pay_test_1").update({
      status: "captured",
      settlementStatus: "settled",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner can verify/settle payment
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    ownerDb.collection("payments").doc("pay_test_1").update({
      status: "captured",
      settlementStatus: "awaiting_provider",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("User-scoped learning subcollections isolate Alice and Bob cleanly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quizAttempts").doc("att_1").set({
      userId: ALICE_UID,
      quizId: "quiz_1",
      quizTitle: "Electrostatics Test",
      subjectName: "Physics",
      chapterTitle: "Electrostatics",
      score: 4,
      totalQuestions: 5,
      timeSpentSeconds: 180,
      createdAt: now,
    })
  );

  // Bob cannot read Alice's quiz attempts
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("quizAttempts").get()
  );

  // Alice can list her empty/non-empty mistakeBook
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mistakeBook").get()
  );
});
