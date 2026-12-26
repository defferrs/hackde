const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_sec_01";
const BOB_UID = "bob_sec_02";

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

const nowPast = () => new Date(Date.now() - 1000);
const futureTime = () => new Date(Date.now() + 60000);

test("Unauthenticated users cannot read or write any user collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection(`users/${ALICE_UID}/targets`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/findings`).get());
  await assertFails(
    db.collection(`users/${ALICE_UID}/targets`).doc("t1").set({
      userId: ALICE_UID,
      name: "Unauth Target",
      targetType: "WEBSITE",
      urlOrScope: "https://example.com",
      authorizationConfirmed: true,
      allowPrivateAddresses: false,
      createdAt: nowPast(),
      updatedAt: nowPast(),
    })
  );
});

test("Owner can CRUD targets with mandatory authorizationConfirmed=true", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast();

  // Valid create
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/targets`).doc("tgt_1").set({
      userId: ALICE_UID,
      name: "Example Portal",
      targetType: "WEBSITE",
      urlOrScope: "https://example.com",
      boundaries: "Headers and TLS only",
      excludedPaths: "/admin/delete",
      permittedMethods: ["headers", "tls"],
      authorizationConfirmed: true,
      allowPrivateAddresses: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // List own empty/non-empty collection
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/targets`).get());

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/targets`).doc("tgt_1").update({
      name: "Example Portal v2",
      updatedAt: nowPast(),
    })
  );

  // Must reject unauthorized target creation
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/targets`).doc("tgt_bad").set({
      userId: ALICE_UID,
      name: "Unauthorized",
      targetType: "WEBSITE",
      urlOrScope: "https://example.com",
      authorizationConfirmed: false,
      allowPrivateAddresses: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Must reject future timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/targets`).doc("tgt_future").set({
      userId: ALICE_UID,
      name: "Future TS",
      targetType: "WEBSITE",
      urlOrScope: "https://example.com",
      authorizationConfirmed: true,
      allowPrivateAddresses: false,
      createdAt: futureTime(),
      updatedAt: ts,
    })
  );

  // Must reject ghost field / shadow update
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/targets`).doc("tgt_1").update({
      isAdmin: true,
      updatedAt: nowPast(),
    })
  );

  // Must reject extra @DocumentId 'id' field
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/targets`).doc("tgt_id").set({
      id: "tgt_id",
      userId: ALICE_UID,
      name: "With Id",
      targetType: "WEBSITE",
      urlOrScope: "https://example.com",
      authorizationConfirmed: true,
      allowPrivateAddresses: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Cross-user isolation blocks Bob from accessing Alice's data", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/targets`).doc("alice_t").set({
      userId: ALICE_UID,
      name: "Alice Site",
      targetType: "WEBSITE",
      urlOrScope: "https://alice.example",
      authorizationConfirmed: true,
      allowPrivateAddresses: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection(`users/${ALICE_UID}/targets`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/targets`).doc("alice_t").get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/targets`).doc("alice_t").update({ name: "Hijack", updatedAt: nowPast() }));
  await assertFails(bobDb.collection(`users/${ALICE_UID}/targets`).doc("alice_t").delete());
});

test("Assessments, Findings, Remediations, Reports, AI Messages, Audit Logs enforce schemas", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/assessments`).doc("a_1").set({
      userId: ALICE_UID,
      targetId: "tgt_1",
      targetName: "Example Portal",
      targetUrl: "https://example.com",
      mode: "AUTONOMOUS",
      status: "COMPLETED",
      currentStage: "Done",
      selectedModules: ["headers", "tls"],
      completedChecks: 5,
      pendingChecks: 0,
      findingsCount: 2,
      errorCount: 0,
      elapsedMs: 1200,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/findings`).doc("f_1").set({
      userId: ALICE_UID,
      assessmentId: "a_1",
      targetId: "tgt_1",
      targetName: "Example Portal",
      title: "Missing Strict-Transport-Security Header",
      description: "HSTS header is not present in HTTPS response.",
      affectedComponent: "https://example.com",
      severity: "MEDIUM",
      confidence: 95,
      cvssScore: 5.3,
      classification: "CONFIRMED",
      evidenceOrigin: "TECHNICAL_OBSERVATION",
      cweId: "CWE-319",
      owaspRef: "A05:2021 Security Misconfiguration",
      vulnerabilityCategory: "Security Misconfiguration",
      detectionMethod: "HTTP Response Header Inspection",
      aiAnalyzed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/findings`).doc("f_1").update({
      classification: "FIXED",
      aiAnalyzed: true,
      updatedAt: nowPast(),
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/remediations`).doc("r_1").set({
      userId: ALICE_UID,
      findingId: "f_1",
      mode: "AUTO_AI",
      language: "Kotlin",
      filePath: "MainActivity.kt",
      title: "Harden TLS configuration",
      originalCode: "val insecure = true",
      proposedCode: "val insecure = false",
      explanation: "Enforce TLS validation.",
      status: "PROPOSED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/reports`).doc("rep_1").set({
      userId: ALICE_UID,
      assessmentId: "a_1",
      title: "Assessment Report",
      format: "HTML",
      executiveSummary: "2 findings identified.",
      confirmedCount: 1,
      potentialCount: 1,
      criticalCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reports are immutable after creation
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/reports`).doc("rep_1").update({
      title: "Tampered",
      updatedAt: nowPast(),
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/ai_messages`).doc("m_1").set({
      userId: ALICE_UID,
      role: "USER",
      content: "Why is HSTS important?",
      modelUsed: "gemini-4-hydrogen",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/audit_logs`).doc("l_1").set({
      userId: ALICE_UID,
      action: "ASSESSMENT_STARTED",
      target: "https://example.com",
      severity: "INFO",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Security Lab subcollections enforce ownership, schema, and TRAINING_SIMULATED isolation", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  // Unauthenticated access denied
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/lab_attempts`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/lab_progress`).doc("summary").get());

  // Valid lab_progress create + update on 'summary'
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/lab_progress`).doc("summary").set({
      userId: ALICE_UID,
      currentLevel: "BEGINNER",
      lessonsStarted: ["les_beg_intro"],
      lessonsCompleted: ["les_beg_intro"],
      challengesAttempted: [],
      challengesCompleted: [],
      correctCount: 1,
      partialCount: 0,
      incorrectCount: 0,
      streakDays: 1,
      lastStudyDate: "2026-12-25",
      categoryScores: { WEB_SECURITY: 85 },
      mistakeCategories: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/lab_progress`).doc("summary").update({
      correctCount: 2,
      updatedAt: nowPast(),
    })
  );

  // Reject wrong docId for lab_progress
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/lab_progress`).doc("other").set({
      userId: ALICE_UID,
      currentLevel: "BEGINNER",
      correctCount: 0,
      partialCount: 0,
      incorrectCount: 0,
      streakDays: 0,
      lastStudyDate: "2026-12-25",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid lab_attempts create
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/lab_attempts`).doc("att_1").set({
      userId: ALICE_UID,
      scenarioId: "scn_sqli",
      mode: "INDEPENDENT",
      category: "WEB_SECURITY",
      difficulty: "INTERMEDIATE",
      environmentTag: "TRAINING_SIMULATED",
      evaluationStatus: "CORRECT",
      score: 90,
      hintsUsed: 1,
      vulnerabilityExistsAnswer: true,
      vulnerabilityTypeAnswer: "SQL Injection",
      affectedComponentAnswer: "/api/v1/login",
      whyInsecureAnswer: "Direct string concatenation into SQL",
      evidenceAnswer: "SELECT ... + email",
      remediationAnswer: "Use prepared statements",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject non-simulated environmentTag (prevent lab attempts masquerading as real findings)
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/lab_attempts`).doc("att_bad_env").set({
      userId: ALICE_UID,
      scenarioId: "scn_sqli",
      mode: "INDEPENDENT",
      category: "WEB_SECURITY",
      difficulty: "INTERMEDIATE",
      environmentTag: "PRODUCTION",
      evaluationStatus: "CORRECT",
      score: 90,
      hintsUsed: 0,
      vulnerabilityExistsAnswer: true,
      vulnerabilityTypeAnswer: "SQLi",
      affectedComponentAnswer: "/login",
      whyInsecureAnswer: "Concat",
      evidenceAnswer: "SELECT",
      remediationAnswer: "Prepared",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Attempts are immutable after creation
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/lab_attempts`).doc("att_1").update({
      score: 100,
      updatedAt: nowPast(),
    })
  );

  // Valid lab_achievement create
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/lab_achievements`).doc("first_lesson").set({
      userId: ALICE_UID,
      badgeKey: "first_lesson",
      title: "Langkah Pertama",
      description: "Menyelesaikan pelajaran pertama.",
      category: "LEARNING",
      unlockedAt: ts,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user isolation blocks Bob
  await assertFails(bobDb.collection(`users/${ALICE_UID}/lab_progress`).doc("summary").get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/lab_attempts`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/lab_achievements`).get());
});

