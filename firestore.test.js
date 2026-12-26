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

// --- Unauthenticated & Cross-User Isolation ---

test("Unauthenticated user: denied all reads and writes on subjects and tasks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/subjects`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/tasks`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/subjects`).doc("sub_1").set({
      userId: ALICE_UID,
      name: "Maths",
      colorKey: "INDIGO",
      iconKey: "CALCULATE",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").set({
      userId: ALICE_UID,
      title: "Exercise 5.2",
      category: "HOMEWORK",
      priority: "HIGH",
      status: "TODO",
      hasDueTime: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user isolation: Alice cannot read, create, update, or delete Bob's data", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection(`users/${BOB_UID}/subjects`).doc("sub_bob").set({
      userId: BOB_UID,
      name: "Physics",
      colorKey: "TEAL",
      iconKey: "SCIENCE",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection(`users/${BOB_UID}/tasks`).doc("task_bob").set({
      userId: BOB_UID,
      title: "Lab report",
      category: "HOMEWORK",
      priority: "MEDIUM",
      status: "TODO",
      hasDueTime: false,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/subjects`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/subjects`).doc("sub_bob").get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/tasks`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/tasks`).doc("task_bob").get());
  await assertFails(
    aliceDb.collection(`users/${BOB_UID}/tasks`).doc("task_bob").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection(`users/${BOB_UID}/tasks`).doc("task_bob").delete());
});

// --- Subjects CRUD & Schema Validation ---

test("Owner: valid subject create, list, partial update, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const subRef = aliceDb.collection(`users/${ALICE_UID}/subjects`).doc("math_101");

  await assertSucceeds(
    subRef.set({
      userId: ALICE_UID,
      name: "Mathematics",
      colorKey: "INDIGO",
      iconKey: "CALCULATE",
      teacherName: "Mr. Sharma",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/subjects`).get());

  await assertSucceeds(
    subRef.update({
      name: "Higher Maths",
      colorKey: "VIOLET",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(subRef.delete());
});

test("Owner: rejects invalid subject payloads, ghost fields, and immutable mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Ghost field / @DocumentId 'id' rejected
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/subjects`).doc("sub_ghost").set({
      id: "sub_ghost",
      userId: ALICE_UID,
      name: "Biology",
      colorKey: "SAGE",
      iconKey: "SCIENCE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid color enum
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/subjects`).doc("sub_badcolor").set({
      userId: ALICE_UID,
      name: "Biology",
      colorKey: "NEON_PINK",
      iconKey: "SCIENCE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Oversized name (> 40 chars)
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/subjects`).doc("sub_long").set({
      userId: ALICE_UID,
      name: "A".repeat(41),
      colorKey: "TEAL",
      iconKey: "BOOK",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Spoofed future timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/subjects`).doc("sub_future").set({
      userId: ALICE_UID,
      name: "History",
      colorKey: "TERRACOTTA",
      iconKey: "HISTORY",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Wrong userId inside owned path
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/subjects`).doc("sub_spoof").set({
      userId: BOB_UID,
      name: "Chemistry",
      colorKey: "AMBER",
      iconKey: "SCIENCE",
      createdAt: now,
      updatedAt: now,
    })
  );
});

// --- StudyTask CRUD & Schema Validation ---

test("Owner: valid task create, list, status toggle, edit, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const taskRef = aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("hw_001");

  // Mirror Kotlin TaskRepository.createTask payload (no id, optional nulls omitted)
  await assertSucceeds(
    taskRef.set({
      userId: ALICE_UID,
      title: "Quadratic Equations Ch 4",
      notes: "Complete questions 1 to 15 in notebook",
      category: "HOMEWORK",
      priority: "HIGH",
      status: "TODO",
      subjectId: "math_101",
      subjectName: "Mathematics",
      subjectColorKey: "INDIGO",
      dueDateEpochMs: Date.now() + 86400000,
      hasDueTime: true,
      estimatedMinutes: 45,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Unfiltered list on user-scoped subcollection succeeds (mirrors Kotlin observeTasks)
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/tasks`).get());

  // Mark DONE with completedAt server timestamp
  await assertSucceeds(
    taskRef.update({
      status: "DONE",
      completedAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Re-open task (completedAt omitted/deleted via FieldValue.delete() in Kotlin)
  await assertSucceeds(
    taskRef.update({
      status: "IN_PROGRESS",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    taskRef.update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Invalid status value poisoning rejected
  await assertFails(
    taskRef.update({
      status: "ARCHIVED",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Out-of-bounds estimatedMinutes rejected
  await assertFails(
    taskRef.update({
      estimatedMinutes: 999,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  await assertSucceeds(taskRef.delete());
});

test("Owner: minimal task without optional fields succeeds; bad fields rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_minimal").set({
      userId: ALICE_UID,
      title: "Buy graph paper",
      category: "TASK",
      priority: "LOW",
      status: "TODO",
      hasDueTime: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Explicit null in optional notes rejected (Kotlin strips nulls before writing)
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_null").set({
      userId: ALICE_UID,
      title: "Null notes",
      notes: null,
      category: "TASK",
      priority: "LOW",
      status: "TODO",
      hasDueTime: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_extra").set({
      userId: ALICE_UID,
      title: "Extra field",
      category: "TASK",
      priority: "MEDIUM",
      status: "TODO",
      hasDueTime: false,
      isAdmin: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Missing required title rejected
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_notitle").set({
      userId: ALICE_UID,
      category: "TASK",
      priority: "MEDIUM",
      status: "TODO",
      hasDueTime: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Global safety net: denies access to undeclared root collections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("tasks").get());
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).get());
});
