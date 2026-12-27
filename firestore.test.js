const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_gapman_1";
const BOB_UID = "bob_gapman_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast(ms = 1000) {
  return new Date(Date.now() - ms);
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any GAPMAN documents", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = nowPast(2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Gapman",
      businessName: "GAPMAN Trade",
      defaultCurrency: "USD",
      kycStatus: "UNVERIFIED",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("wallets").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
});

test("UserProfile: valid Kotlin create & UNVERIFIED -> PENDING update; blocks spoofing & ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Gapman",
      businessName: "GAPMAN Global Trade",
      email: "gapman@example.com",
      defaultCurrency: "USD",
      kycStatus: "UNVERIFIED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Listing users collection is forbidden
  await assertFails(aliceDb.collection("users").get());

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijack",
      updatedAt: nowPast(1000),
    })
  );

  // Valid partial update transitioning UNVERIFIED -> PENDING
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      kycStatus: "PENDING",
      defaultCurrency: "NGN",
      updatedAt: nowPast(1000),
    })
  );

  // Reject self-approval to VERIFIED
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      kycStatus: "VERIFIED",
      updatedAt: nowPast(500),
    })
  );

  // Reject immutable createdAt tamper
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: nowPast(500),
      updatedAt: nowPast(500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      businessName: "Bob Co",
      defaultCurrency: "CNY",
      kycStatus: "UNVERIFIED",
      isAdmin: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("CurrencyWallets: strictly NGN/CNY/USD, negative balance & cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast(4000);

  // Valid NGN wallet
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallets").doc("NGN").set({
      userId: ALICE_UID,
      currency: "NGN",
      label: "Lagos Campaign Pool",
      balanceMinor: 50000000,
      monthlyBudgetMinor: 100000000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Empty subcollection list works for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallets").get()
  );

  // Invalid currency ID blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallets").doc("EUR").set({
      userId: ALICE_UID,
      currency: "EUR",
      label: "Invalid",
      balanceMinor: 1000,
      monthlyBudgetMinor: 5000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Negative balance blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallets").doc("NGN").update({
      balanceMinor: -10,
      updatedAt: nowPast(500),
    })
  );

  // Cross-user list blocked
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("wallets").get()
  );
});

test("Ledger Transactions: valid create/query/partial update; rejects @DocumentId id key", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast(3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_001").set({
      userId: ALICE_UID,
      type: "CONVERT",
      title: "USD to NGN Campaign Swap",
      corridor: "USD → NGN",
      sourceCurrency: "USD",
      sourceAmountMinor: 50000,
      targetCurrency: "NGN",
      targetAmountMinor: 77500000,
      rateApplied: 1550.0,
      category: "FX Swap",
      note: "West Africa digital launch",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Matches repository query (ordered list under user subcollection)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").orderBy("createdAt", "desc").get()
  );

  // Partial update allowed on mutable metadata only
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_001").update({
      title: "Updated Campaign Swap",
      note: "Revised allocation",
      updatedAt: nowPast(500),
    })
  );

  // Reject immutable amount tamper
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_001").update({
      sourceAmountMinor: 999999,
      updatedAt: nowPast(500),
    })
  );

  // Reject accidental @DocumentId `id` field inside body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_002").set({
      id: "tx_002",
      userId: ALICE_UID,
      type: "EXPENSE",
      title: "Bad payload",
      corridor: "CNY",
      sourceCurrency: "CNY",
      sourceAmountMinor: 10000,
      targetCurrency: "CNY",
      targetAmountMinor: 10000,
      rateApplied: 1.0,
      category: "Sourcing",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("KYC Profile: only doc ID 'profile' allowed with valid metadata", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast(3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("kyc").doc("profile").set({
      userId: ALICE_UID,
      fullName: "Gapman Director",
      businessName: "GAPMAN Global Marketing Ltd",
      businessCountry: "Nigeria",
      registrationRef: "GM-2026-8841",
      corridorFocus: "Nigeria ↔ China ↔ USA",
      documentType: "BUSINESS_CERT",
      documentFileName: "cert_preview.jpg",
      verificationStage: "SUBMITTED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Arbitrary doc ID rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("kyc").doc("other").set({
      userId: ALICE_UID,
      fullName: "Gapman Director",
      businessName: "GAPMAN Global Marketing Ltd",
      businessCountry: "Nigeria",
      registrationRef: "GM-2026-8841",
      corridorFocus: "Nigeria ↔ China ↔ USA",
      documentType: "BUSINESS_CERT",
      verificationStage: "DRAFT",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Transfer entries, recipients, and virtual card requests enforce strict ownership and schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast(3000);

  // TRANSFER ledger entry allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_trf_1").set({
      userId: ALICE_UID,
      type: "TRANSFER",
      title: "Transfer to Guangzhou Media",
      corridor: "USD → CNY",
      sourceCurrency: "USD",
      sourceAmountMinor: 30000,
      targetCurrency: "CNY",
      targetAmountMinor: 217500,
      rateApplied: 7.25,
      category: "Transfer",
      note: "Q1 creator campaign draft",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid transfer recipient
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recipients").doc("rec_1").set({
      userId: ALICE_UID,
      name: "Guangzhou Media",
      roleLabel: "Digital Ad Partner",
      currency: "CNY",
      referenceTag: "SUP-CN-204",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("recipients").get());

  // Valid virtual card request (must start REQUESTED)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cards").doc("card_1").set({
      userId: ALICE_UID,
      label: "Meta Ads Reserve",
      currency: "USD",
      monthlyLimitMinor: 250000,
      purpose: "DIGITAL_ADS",
      holderName: "Gapman Media Team",
      lastFour: "4820",
      status: "REQUESTED",
      notes: "Launch budget card request",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Toggle REQUESTED -> PAUSED succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cards").doc("card_1").update({
      status: "PAUSED",
      updatedAt: nowPast(500),
    })
  );

  // Cannot self-issue an ACTIVE live card or spoof lastFour
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cards").doc("card_2").set({
      userId: ALICE_UID,
      label: "Bad Status Card",
      currency: "USD",
      monthlyLimitMinor: 100000,
      purpose: "DIGITAL_ADS",
      holderName: "Gapman",
      lastFour: "1234",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cards").doc("card_1").update({
      lastFour: "9999",
      updatedAt: nowPast(500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cards").get());
});
