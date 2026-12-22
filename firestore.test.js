const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_01";
const BOB_UID = "bob_uid_02";
const CAROL_UID = "carol_uid_03";
const LEDGER_ID = "ldg_testledger00001";
const INVITE_CODE = "JUL7X9";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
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

async function seedAliceLedgerAndInvite() {
  const ts = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("ledgers").doc(LEDGER_ID).set({
      ownerId: ALICE_UID,
      name: "Financas de Alice",
      memberUids: [ALICE_UID],
      memberNames: { [ALICE_UID]: "Alice" },
      inviteCode: INVITE_CODE,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("invites").doc(INVITE_CODE).set({
      ledgerId: LEDGER_ID,
      ownerId: ALICE_UID,
      ledgerName: "Financas de Alice",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
  });
}

// --- 1. UNAUTHENTICATED DENIAL ---

test("Unauthenticated users cannot read or write any collection", async () => {
  await seedAliceLedgerAndInvite();
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("invites").doc(INVITE_CODE).get());
  await assertFails(unauth.collection("ledgers").doc(LEDGER_ID).get());
  await assertFails(unauth.collection("ledgers").doc(LEDGER_ID).collection("transactions").get());
  await assertFails(unauth.collection("ledgers").doc(LEDGER_ID).collection("entities").get());
});

// --- 2. USER PROFILE PII ISOLATION ---

test("User profile: owner create/read/update succeeds; cross-user read & listing denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Silva",
      email: "alice@example.com",
      activeLedgerId: LEDGER_ID,
      personalLedgerId: LEDGER_ID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(alice.collection("users").get());

  // Valid partial update of activeLedgerId
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      activeLedgerId: "ldg_otherledger0002",
      updatedAt: pastDate(1000),
    })
  );

  // Reject mutating immutable personalLedgerId or createdAt or shadow field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      personalLedgerId: "ldg_hacked",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );
});

// --- 3. INVITE CODES & TWO-DEVICE JOIN / LEAVE ---

test("Invite codes: single get allowed, list denied, partner can join and leave ledger", async () => {
  await seedAliceLedgerAndInvite();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const carol = testEnv.authenticatedContext(CAROL_UID).firestore();

  // Listing invites is strictly forbidden
  await assertFails(bob.collection("invites").get());

  // Valid 6-char invite lookup succeeds
  await assertSucceeds(bob.collection("invites").doc(INVITE_CODE).get());

  // Before joining, Bob cannot read Alice's ledger
  await assertFails(bob.collection("ledgers").doc(LEDGER_ID).get());

  // Bob joins Alice's ledger via Action 2 (appending only his own UID)
  await assertSucceeds(
    bob.collection("ledgers").doc(LEDGER_ID).update({
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      updatedAt: pastDate(1000),
    })
  );

  // Now Bob can read the ledger, but Carol still cannot
  await assertSucceeds(bob.collection("ledgers").doc(LEDGER_ID).get());
  await assertFails(carol.collection("ledgers").doc(LEDGER_ID).get());

  // Bob cannot hijack ownerId or change inviteCode
  await assertFails(
    bob.collection("ledgers").doc(LEDGER_ID).update({
      ownerId: BOB_UID,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bob.collection("ledgers").doc(LEDGER_ID).update({
      inviteCode: "HACK99",
      updatedAt: pastDate(500),
    })
  );

  // Bob leaves the ledger via Action 3
  await assertSucceeds(
    bob.collection("ledgers").doc(LEDGER_ID).update({
      memberUids: [ALICE_UID],
      memberNames: { [ALICE_UID]: "Alice" },
      updatedAt: pastDate(500),
    })
  );
});

// --- 4. TRANSACTIONS KOTLIN PAYLOAD PARITY, QUERY ALIGNMENT & MEMBER SYNC ---

test("Transactions: Kotlin create/update/query succeed; unfiltered query, cross-user & bad payloads fail", async () => {
  await seedAliceLedgerAndInvite();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const carol = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = pastDate(8000);

  const txPayload = {
    ledgerId: LEDGER_ID,
    ownerId: ALICE_UID,
    memberUids: [ALICE_UID],
    localId: 100001,
    description: "Supermercado Extra",
    amountCents: 18590,
    type: "EXPENSE",
    epochDay: 20445,
    dueEpochDay: 20445,
    settled: true,
    settledEpochDay: 20445,
    launchNature: "VARIABLE",
    sourceAccountId: 1,
    categoryId: 2,
    tagsCsv: "mercado,essencial",
    notes: "Compra da semana",
    createdAtMillis: 1766400000000,
    createdAt: ts,
    updatedAt: ts,
  };

  // Alice creates transaction (mirrors CloudEntityMapper.transactionToCreateMap)
  await assertSucceeds(
    alice.collection("ledgers").doc(LEDGER_ID).collection("transactions").doc("tx_100001").set(txPayload)
  );

  // Reject @DocumentId 'id' key in payload
  await assertFails(
    alice.collection("ledgers").doc(LEDGER_ID).collection("transactions").doc("tx_100002").set({
      ...txPayload,
      id: "tx_100002",
      localId: 100002,
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.collection("ledgers").doc(LEDGER_ID).collection("transactions").doc("tx_100003").set({
      ...txPayload,
      localId: 100003,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Filtered Kotlin query succeeds; unfiltered query fails
  await assertSucceeds(
    alice
      .collection("ledgers")
      .doc(LEDGER_ID)
      .collection("transactions")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );
  await assertFails(alice.collection("ledgers").doc(LEDGER_ID).collection("transactions").get());

  // Carol cannot read or create transactions in Alice's ledger
  await assertFails(
    carol.collection("ledgers").doc(LEDGER_ID).collection("transactions").doc("tx_100001").get()
  );
  await assertFails(
    carol.collection("ledgers").doc(LEDGER_ID).collection("transactions").doc("tx_999999").set({
      ...txPayload,
      ownerId: CAROL_UID,
      memberUids: [CAROL_UID],
      localId: 999999,
    })
  );

  // Partial update preserving immutable fields succeeds
  await assertSucceeds(
    alice.collection("ledgers").doc(LEDGER_ID).collection("transactions").doc("tx_100001").update({
      description: "Supermercado Extra Atualizado",
      amountCents: 19990,
      updatedAt: pastDate(1000),
    })
  );

  // Bob joins ledger, Alice propagates memberUids via Action B, then Bob can read and edit!
  await assertSucceeds(
    bob.collection("ledgers").doc(LEDGER_ID).update({
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    alice.collection("ledgers").doc(LEDGER_ID).collection("transactions").doc("tx_100001").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    bob
      .collection("ledgers")
      .doc(LEDGER_ID)
      .collection("transactions")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );
});

// --- 5. CATALOG & PLANNING ENTITIES ---

test("Entities subcollection: create/update/list with memberUids filter succeeds; shadow fields denied", async () => {
  await seedAliceLedgerAndInvite();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    alice.collection("ledgers").doc(LEDGER_ID).collection("entities").doc("account_1").set({
      ledgerId: LEDGER_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      localId: 1,
      kind: "ACCOUNT",
      name: "Nubank",
      payload: {
        type: "CREDIT_CARD",
        initialBalanceCents: 0,
        creditLimitCents: 500000,
        closingDay: 1,
        dueDay: 8,
        cardBrand: "NUBANK",
      },
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered query matches Kotlin CloudSyncRepository
  await assertSucceeds(
    alice
      .collection("ledgers")
      .doc(LEDGER_ID)
      .collection("entities")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );
  await assertFails(alice.collection("ledgers").doc(LEDGER_ID).collection("entities").get());

  // Update name & payload succeeds
  await assertSucceeds(
    alice.collection("ledgers").doc(LEDGER_ID).collection("entities").doc("account_1").update({
      name: "Nubank Ultravioleta",
      payload: {
        type: "CREDIT_CARD",
        initialBalanceCents: 0,
        creditLimitCents: 1200000,
      },
      updatedAt: pastDate(500),
    })
  );

  // Reject mutating immutable kind or injecting ghost field
  await assertFails(
    alice.collection("ledgers").doc(LEDGER_ID).collection("entities").doc("account_1").update({
      kind: "TAG",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    alice.collection("ledgers").doc(LEDGER_ID).collection("entities").doc("account_1").update({
      ghostField: "evil",
      updatedAt: pastDate(500),
    })
  );
});
