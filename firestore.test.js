const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_sindaco_01";
const BOB_UID = "bob_operatore_02";
const HASH_64 = "a".repeat(64);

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

function validProblemPayload(uid, overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    userId: uid,
    municipalityCode: "084011",
    moduleId: 2,
    category: "Interruzioni e turni idrici",
    title: "Verifica turnazione serbatoio Madonna Rocca",
    description: "Segnalazione da verificare rispetto al calendario AICA 2026.",
    address: "Via Roma, Canicattì",
    locationPrecision: "STRADA",
    latitude: 37.3596,
    longitude: 13.8485,
    verificationStatus: "IN_VERIFICA",
    priorityClass: "PRIORITA_ALTA_DOCUMENTATA",
    responsibleAuthority: "AICA / Comune di Canicattì",
    evidenceType: "CAUSA_RIPORTATA",
    observationDate: "2026-06-15",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validCitizenReportPayload(uid, overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    userId: uid,
    municipalityCode: "084011",
    category: "perdite_acqua",
    description: "Perdita idrica visibile lungo il marciapiede segnalata con foto.",
    address: "Viale Regina Margherita",
    locationPrecision: "PUNTO",
    latitude: 37.3602,
    longitude: 13.8511,
    moderationStatus: "SEGNALATO",
    privacyAnonymized: true,
    gpsConsentGranted: true,
    contentHash: HASH_64,
    observationDate: "2026-07-04",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection(`users/${ALICE_UID}/problems`).get());
  await assertFails(
    unauth
      .collection(`users/${ALICE_UID}/problems`)
      .doc("prob_1")
      .set(validProblemPayload(ALICE_UID))
  );
  await assertFails(unauth.collection(`users/${ALICE_UID}/citizen_reports`).get());
});

test("Owner can create, list, and partially update 2026 UrbanProblem; non-2026 & ghost fields rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const problemsRef = aliceDb.collection(`users/${ALICE_UID}/problems`);

  await assertSucceeds(problemsRef.doc("prob_2026_01").set(validProblemPayload(ALICE_UID)));
  await assertSucceeds(problemsRef.get());

  // Partial status update succeeds
  await assertSucceeds(
    problemsRef.doc("prob_2026_01").update({
      verificationStatus: "CONFERMATO",
      priorityClass: "EMERGENZA_UFFICIALE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject non-2026 observation date (Rule 2 absolute 2026-only guard)
  await assertFails(
    problemsRef
      .doc("prob_2025_bad")
      .set(validProblemPayload(ALICE_UID, { observationDate: "2025-12-31" }))
  );

  // Reject shadow/ghost field or @DocumentId 'id' injection
  await assertFails(
    problemsRef
      .doc("prob_ghost")
      .set(validProblemPayload(ALICE_UID, { id: "prob_ghost" }))
  );
  await assertFails(
    problemsRef
      .doc("prob_shadow")
      .set(validProblemPayload(ALICE_UID, { isVerifiedAdmin: true }))
  );

  // Reject future tampered timestamp
  await assertFails(
    problemsRef
      .doc("prob_future")
      .set(validProblemPayload(ALICE_UID, { createdAt: new Date(Date.now() + 120000) }))
  );

  // Terminal state locking: once RISOLTO, further updates fail
  await assertSucceeds(
    problemsRef.doc("prob_2026_01").update({
      verificationStatus: "RISOLTO",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    problemsRef.doc("prob_2026_01").update({
      verificationStatus: "CONFERMATO",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Cross-user access to problems and citizen reports is strictly denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb
      .collection(`users/${ALICE_UID}/problems`)
      .doc("prob_alice")
      .set(validProblemPayload(ALICE_UID))
  );

  await assertFails(bobDb.collection(`users/${ALICE_UID}/problems`).doc("prob_alice").get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/problems`).get());
  await assertFails(
    bobDb
      .collection(`users/${ALICE_UID}/problems`)
      .doc("prob_alice")
      .update({ verificationStatus: "CONFERMATO", updatedAt: new Date(Date.now() - 500) })
  );
});

test("CitizenReport enforces SEGNALATO initial status and blocks auto-confirmation on create", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const reportsRef = aliceDb.collection(`users/${ALICE_UID}/citizen_reports`);

  await assertSucceeds(reportsRef.doc("rep_01").set(validCitizenReportPayload(ALICE_UID)));

  // Reject auto-confirmed report on create
  await assertFails(
    reportsRef
      .doc("rep_autoconfirm")
      .set(validCitizenReportPayload(ALICE_UID, { moderationStatus: "CONFERMATO" }))
  );

  // Valid moderation transition succeeds
  await assertSucceeds(
    reportsRef.doc("rep_01").update({
      moderationStatus: "IN_VERIFICA",
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("Intervention requires existing parent problem and blocks orphaned creation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb
      .collection(`users/${ALICE_UID}/problems`)
      .doc("prob_parent")
      .set(validProblemPayload(ALICE_UID))
  );

  // Orphaned intervention fails
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/interventions`).doc("int_orphan").set({
      userId: ALICE_UID,
      municipalityCode: "084011",
      problemId: "does_not_exist",
      title: "Intervento orfano",
      responsibleAuthority: "Comune di Canicattì",
      status: "PROGRAMMATO",
      observationDate: "2026-08-01",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Linked intervention succeeds
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/interventions`).doc("int_valid").set({
      userId: ALICE_UID,
      municipalityCode: "084011",
      problemId: "prob_parent",
      title: "Sopralluogo tecnico idrico",
      responsibleAuthority: "AICA",
      status: "PROGRAMMATO",
      cupCode: "B12C26000010001",
      observationDate: "2026-08-01",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("InstitutionalImport enforces 2026 referenceYear; AuditLog is append-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/institutional_imports`).doc("imp_01").set({
      userId: ALICE_UID,
      municipalityCode: "084011",
      moduleId: 35,
      title: "Bilancio Previsionale 2026 CSV",
      sourceAuthority: "Comune di Canicattì — Ragioneria",
      format: "CSV",
      recordCount: 14,
      contentHash: HASH_64,
      referenceYear: 2026,
      summaryText: "Import istituzionale verificato 2026",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/institutional_imports`).doc("imp_2025").set({
      userId: ALICE_UID,
      municipalityCode: "084011",
      moduleId: 35,
      title: "Bilancio 2025 non ammesso",
      sourceAuthority: "Comune di Canicattì",
      format: "CSV",
      recordCount: 10,
      contentHash: HASH_64,
      referenceYear: 2025,
      summaryText: "Anno errato",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/audit_logs`).doc("log_01").set({
      userId: ALICE_UID,
      municipalityCode: "084011",
      action: "CREATE_PROBLEM",
      entityType: "UrbanProblem",
      entityId: "prob_parent",
      details: "Registrazione criticità 2026",
      createdAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/audit_logs`).doc("log_01").delete()
  );
});
