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

function validNowTimestamp() {
  return new Date(Date.now() - 1000);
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

test("Unauthenticated context: cannot read or write user metadata or subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("amanah_users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("amanah_users").doc(ALICE_UID).set({
      updatedAt: validNowTimestamp(),
    })
  );
  await assertFails(
    unauthDb.collection("amanah_users").doc(ALICE_UID).collection("budgets").get()
  );
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("amanah_users").doc(ALICE_UID).set({
      updatedAt: validNowTimestamp(),
      totalBackedUpItems: 1,
    });
    await db
      .collection("amanah_users")
      .doc(ALICE_UID)
      .collection("wallets")
      .doc("wallet_cash")
      .set({
        id: "wallet_cash",
        name: "Dompet Tunai",
        type: "CASH",
        updatedAt: validNowTimestamp(),
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("amanah_users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("amanah_users").doc(ALICE_UID).collection("wallets").get()
  );
  await assertFails(
    bobDb
      .collection("amanah_users")
      .doc(ALICE_UID)
      .collection("wallets")
      .doc("wallet_cash")
      .delete()
  );
  await assertFails(
    bobDb.collection("amanah_users").doc(ALICE_UID).set({
      updatedAt: validNowTimestamp(),
      deviceName: "Spoof",
    })
  );
});

test("Unknown root collections denied by global catch-all", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("other_collection").doc("doc1").get());
  await assertFails(
    aliceDb.collection("other_collection").doc("doc1").set({ foo: "bar" })
  );
});

test("Timestamp and Ghost Field validation rejects invalid updatedAt or injected fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const aliceDoc = aliceDb.collection("amanah_users").doc(ALICE_UID);

  // Number updatedAt instead of Firestore Timestamp must fail
  await assertFails(
    aliceDoc.set({
      updatedAt: Date.now(),
    })
  );

  // Future timestamp (> request.time) must fail
  await assertFails(
    aliceDoc.set({
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Shadow/ghost field injection must fail
  await assertFails(
    aliceDoc.set({
      updatedAt: validNowTimestamp(),
      isAdmin: true,
    })
  );

  // Oversized ID poisoning must fail
  await assertFails(
    aliceDoc.collection("budgets").doc("bad id with spaces!").set({
      id: "bad id with spaces!",
      accountId: "acc_1",
      categoryName: "Pangan",
      monthlyLimit: 1000000,
      updatedAt: validNowTimestamp(),
    })
  );
});

test("Authenticated owner: valid Kotlin-aligned writes & reads succeed across root + all 9 subcollections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userDoc = aliceDb.collection("amanah_users").doc(ALICE_UID);
  const ts = validNowTimestamp();

  // Root AmanahUser metadata + preferencesJson
  await assertSucceeds(
    userDoc.set({
      updatedAt: ts,
      updatedAtMillis: Date.now(),
      deviceName: "Pixel 8",
      totalBackedUpItems: 9,
      backupChecksum: "abc123def456",
      sedekahStreak: 5,
      sedekahLongest: 12,
      sedekahTotal: 250000,
      sedekahDays: 15,
      sedekahLastMillis: Date.now(),
      sedekahHistoryJson: '{"2026-11-17":10000}',
      walletMutationsJson: "[]",
      ibadahDepositsJson: "[]",
      preferencesJson: '{"appTheme":"TACTICAL"}',
    })
  );
  await assertSucceeds(userDoc.get());

  // 1. wallets
  await assertSucceeds(
    userDoc.collection("wallets").doc("wallet_1").set({
      id: "wallet_1",
      name: "Bank Syariah",
      type: "BANK_SYARIAH",
      institutionName: "BSI",
      accountNumber: "7123456",
      linkedAccountId: "acc_bank",
      colorHex: 4279282561,
      isDefault: true,
      notes: "Akun utama",
      updatedAt: ts,
    })
  );

  // 2. journal_entries
  await assertSucceeds(
    userDoc.collection("journal_entries").doc("entry_1").set({
      id: "entry_1",
      dateMillis: Date.now(),
      hijriYear: 1448,
      hijriMonth: 5,
      hijriDay: 27,
      description: "Sedekah Subuh Harian",
      transactionType: "INFAQ_SEDEKAH",
      linesJson: "[]",
      receiptJson: "",
      updatedAt: ts,
    })
  );

  // 3. ibadah_goals
  await assertSucceeds(
    userDoc.collection("ibadah_goals").doc("goal_1").set({
      id: "goal_1",
      type: "QURBAN_KAMBING",
      title: "Qurban 1448H",
      targetAmount: 3500000,
      currentAccumulated: 1500000,
      targetHijri: "1448-12",
      monthsRemaining: 7,
      linkedWalletId: "acc_bank",
      notes: "",
      isCompleted: false,
      updatedAt: ts,
    })
  );

  // 4. qardh_records
  await assertSucceeds(
    userDoc.collection("qardh_records").doc("qardh_1").set({
      id: "qardh_1",
      type: "HUTANG_SAYA",
      counterpartyName: "Ahmad",
      totalAmount: 1000000,
      remainingAmount: 500000,
      agreementDateMillis: Date.now() - 86400000,
      dueDateMillis: Date.now() + 86400000 * 3,
      witnessName: "Umar",
      notes: "Qardh Hasan",
      status: "AKTIF",
      installmentsJson: "[]",
      updatedAt: ts,
    })
  );

  // 5. budgets
  await assertSucceeds(
    userDoc.collection("budgets").doc("budget_1").set({
      id: "budget_1",
      accountId: "acc_food",
      categoryName: "Konsumsi Halal",
      monthlyLimit: 2000000,
      iconKey: "food",
      alertThresholdPercent: 0.8,
      updatedAt: ts,
    })
  );

  // 6. infaq_rules
  await assertSucceeds(
    userDoc.collection("infaq_rules").doc("rule_1").set({
      id: "rule_1",
      title: "Infaq Jumat 5%",
      targetCategory: "EXPENSE",
      calculationType: "PERCENTAGE",
      rate: 0.05,
      fixedAmount: 0,
      roundUpStep: 5000,
      enableFridayMultiplier: true,
      enableRamadanMultiplier: true,
      updatedAt: ts,
    })
  );

  // 7. recurring_transactions
  await assertSucceeds(
    userDoc.collection("recurring_transactions").doc("rec_1").set({
      id: "rec_1",
      title: "Internet Masjid",
      type: "EXPENSE",
      amount: 350000,
      categoryAccountId: "acc_living",
      assetAccountId: "acc_bank",
      frequency: "MONTHLY",
      dayOfMonthOrWeek: 15,
      customInfaqRate: 0.025,
      enableRoundUp: false,
      roundUpStep: 5000,
      isActive: true,
      autoExecute: false,
      lastExecutedDateMillis: -1,
      lastExecutedPeriodKey: "",
      lastExecutionTimestamp: 0,
      nextDueDateMillis: Date.now() + 86400000,
      note: "Tagihan rutin",
      updatedAt: ts,
    })
  );

  // 8. infaq_distributions
  await assertSucceeds(
    userDoc.collection("infaq_distributions").doc("dist_1").set({
      id: "dist_1",
      amount: 250000,
      recipientName: "Panti Yatim Amanah",
      asnafCategory: "YATIM_DHUAFA",
      distributionDateMillis: Date.now(),
      hijriDateString: "27 Jumadil Awal 1448",
      sourceAccountId: "acc_bank",
      programName: "Santunan Bulanan",
      receiptNumber: "INV-001",
      notes: "Tersalur",
      isVerified: true,
      updatedAt: ts,
    })
  );

  // 9. rezeki_non_tunai
  await assertSucceeds(
    userDoc.collection("rezeki_non_tunai").doc("rezeki_1").set({
      id: "rezeki_1",
      title: "Traktiran Makan Siang",
      giverName: "Anonim",
      category: "FOOD_BEVERAGE",
      estimatedValue: 100000,
      suggestedInfaqRate: 0.05,
      suggestedInfaqAmount: 5000,
      isPaidInfaq: true,
      paidJournalEntryId: "entry_1",
      dateMillis: Date.now(),
      hijriDateString: "27 Jumadil Awal 1448",
      notes: "Alhamdulillah",
      createdAtMillis: Date.now(),
      updatedAt: ts,
    })
  );

  // Verify owner list queries succeed across subcollections
  await assertSucceeds(userDoc.collection("wallets").get());
  await assertSucceeds(userDoc.collection("budgets").get());
  await assertSucceeds(userDoc.collection("infaq_rules").get());
  await assertSucceeds(userDoc.collection("recurring_transactions").get());
  await assertSucceeds(userDoc.collection("infaq_distributions").get());
  await assertSucceeds(userDoc.collection("rezeki_non_tunai").get());
});

test("Shared Family Ledger: invite lookup, join, member entry authoring, and outsider denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_uid_789").firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = validNowTimestamp();
  const famId = "fam_test123456";
  const inviteCode = "AMN7K2";

  // Alice creates family group and invite index
  await assertSucceeds(
    aliceDb.collection("amanah_families").doc(famId).set({
      id: famId,
      name: "Keluarga Barokah",
      inviteCode,
      ownerUid: ALICE_UID,
      ownerName: "Alice",
      memberUids: [ALICE_UID],
      sharedNote: "Kas keluarga bersama",
      updatedAtMillis: Date.now(),
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("amanah_family_invites").doc(inviteCode).set({
      inviteCode,
      familyId: famId,
      familyName: "Keluarga Barokah",
      ownerUid: ALICE_UID,
      updatedAt: ts,
    })
  );

  // Listing all invite codes must fail (prevent enumeration)
  await assertFails(bobDb.collection("amanah_family_invites").get());
  await assertFails(unauthDb.collection("amanah_family_invites").doc(inviteCode).get());

  // Outsider Bob cannot read family or shared entries before joining
  await assertFails(bobDb.collection("amanah_families").doc(famId).get());
  await assertFails(
    bobDb.collection("amanah_families").doc(famId).collection("shared_entries").get()
  );

  // Bob looks up exact invite code and joins strictly adding only his UID
  await assertSucceeds(bobDb.collection("amanah_family_invites").doc(inviteCode).get());
  await assertSucceeds(
    bobDb.collection("amanah_families").doc(famId).update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: ts,
    })
  );

  // Charlie cannot spoof-add himself while altering family name
  await assertFails(
    charlieDb.collection("amanah_families").doc(famId).update({
      name: "Hijacked",
      memberUids: [ALICE_UID, BOB_UID, "charlie_uid_789"],
      updatedAt: ts,
    })
  );

  // Bob can now read family & post his own shared_entry, but cannot spoof Alice's authorUid
  await assertSucceeds(bobDb.collection("amanah_families").doc(famId).get());
  await assertFails(
    bobDb.collection("amanah_families").doc(famId).collection("shared_entries").doc("e_spoof").set({
      id: "e_spoof",
      authorUid: ALICE_UID,
      authorName: "Alice",
      title: "Spoof",
      categoryLabel: "Belanja",
      entryType: "EXPENSE",
      amount: 50000,
      currencyCode: "IDR",
      walletName: "Tunai",
      hijriDateString: "1 Rajab 1448",
      dateMillis: Date.now(),
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("amanah_families").doc(famId).collection("shared_entries").doc("e_bob_1").set({
      id: "e_bob_1",
      authorUid: BOB_UID,
      authorName: "Bob",
      title: "Belanja Beras Keluarga",
      categoryLabel: "Pangan",
      entryType: "EXPENSE",
      amount: 150000,
      currencyCode: "IDR",
      walletName: "Bank Syariah",
      hijriDateString: "1 Rajab 1448",
      dateMillis: Date.now(),
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("amanah_families").doc(famId).collection("shared_entries").get()
  );

  // Bob leaves cleanly (self-removal only), immediately losing access
  await assertSucceeds(
    bobDb.collection("amanah_families").doc(famId).update({
      memberUids: [ALICE_UID],
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("amanah_families").doc(famId).collection("shared_entries").get()
  );
});

test("Shared Family Ledger: owner-only monthly budget and read-only member restrictions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = validNowTimestamp();
  const famId = "fam_budget_roles_1";

  await assertSucceeds(
    aliceDb.collection("amanah_families").doc(famId).set({
      id: famId,
      name: "Keluarga Disiplin",
      inviteCode: "BUDG99",
      ownerUid: ALICE_UID,
      ownerName: "Alice",
      memberUids: [ALICE_UID, BOB_UID],
      readOnlyMemberUids: [],
      monthlyBudgetIdr: 5000000,
      sharedNote: "Anggaran bulanan bersama",
      updatedAtMillis: Date.now(),
      updatedAt: ts,
    })
  );

  // Non-owner Bob cannot alter monthlyBudgetIdr or readOnlyMemberUids
  await assertFails(
    bobDb.collection("amanah_families").doc(famId).update({
      monthlyBudgetIdr: 99999999,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("amanah_families").doc(famId).update({
      readOnlyMemberUids: [BOB_UID],
      updatedAt: ts,
    })
  );

  // Owner cannot lock themselves out as read-only
  await assertFails(
    aliceDb.collection("amanah_families").doc(famId).update({
      readOnlyMemberUids: [ALICE_UID],
      updatedAt: ts,
    })
  );

  // Owner can update budget and restrict Bob to read-only
  await assertSucceeds(
    aliceDb.collection("amanah_families").doc(famId).update({
      monthlyBudgetIdr: 6500000,
      readOnlyMemberUids: [BOB_UID],
      updatedAt: ts,
    })
  );

  // Owner can still post entry; Bob (now read-only) can read but CANNOT create/delete entries or edit group note
  await assertSucceeds(
    aliceDb.collection("amanah_families").doc(famId).collection("shared_entries").doc("e_owner_1").set({
      id: "e_owner_1",
      authorUid: ALICE_UID,
      authorName: "Alice",
      title: "Belanja Bulanan",
      categoryLabel: "Pangan",
      entryType: "EXPENSE",
      amount: 1200000,
      currencyCode: "IDR",
      walletName: "Bank Syariah",
      hijriDateString: "5 Rajab 1448",
      dateMillis: Date.now(),
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("amanah_families").doc(famId).collection("shared_entries").get()
  );
  await assertFails(
    bobDb.collection("amanah_families").doc(famId).collection("shared_entries").doc("e_bob_ro").set({
      id: "e_bob_ro",
      authorUid: BOB_UID,
      authorName: "Bob",
      title: "Should fail",
      categoryLabel: "Pangan",
      entryType: "EXPENSE",
      amount: 100000,
      currencyCode: "IDR",
      walletName: "Tunai",
      hijriDateString: "5 Rajab 1448",
      dateMillis: Date.now(),
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("amanah_families").doc(famId).update({
      sharedNote: "Read-only should fail",
      updatedAt: ts,
    })
  );
});

test("Shared Family Ledger: shared goals, expense approvals, and owner member removal", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = validNowTimestamp();
  const famId = "fam_v214_goals_01";

  await assertSucceeds(
    aliceDb.collection("amanah_families").doc(famId).set({
      id: famId,
      name: "Keluarga Amanah v2.14",
      inviteCode: "GOAL24",
      ownerUid: ALICE_UID,
      ownerName: "Alice",
      memberUids: [ALICE_UID, BOB_UID],
      readOnlyMemberUids: [],
      monthlyBudgetIdr: 5000000,
      approvalThresholdIdr: 500000,
      sharedNote: "Target bersama",
      updatedAtMillis: Date.now(),
      updatedAt: ts,
    })
  );

  // Bob cannot change approvalThresholdIdr
  await assertFails(
    bobDb.collection("amanah_families").doc(famId).update({
      approvalThresholdIdr: 99999999,
      updatedAt: ts,
    })
  );

  // Bob creates a PENDING large expense
  const pendingRef = bobDb.collection("amanah_families").doc(famId).collection("shared_entries").doc("e_big_1");
  await assertSucceeds(
    pendingRef.set({
      id: "e_big_1",
      authorUid: BOB_UID,
      authorName: "Bob",
      title: "Servis Kendaraan",
      categoryLabel: "Transportasi",
      entryType: "EXPENSE",
      amount: 1200000,
      currencyCode: "IDR",
      walletName: "Bank Syariah",
      hijriDateString: "10 Rajab 1448",
      dateMillis: Date.now(),
      approvalStatus: "PENDING",
      approvedByUid: "",
      approvedByName: "",
      updatedAt: ts,
    })
  );

  // Bob CANNOT self-approve his own entry
  await assertFails(
    pendingRef.update({
      approvalStatus: "APPROVED",
      approvedByUid: BOB_UID,
      approvedByName: "Bob",
      updatedAt: ts,
    })
  );

  // Owner Alice CAN approve Bob's entry
  await assertSucceeds(
    aliceDb.collection("amanah_families").doc(famId).collection("shared_entries").doc("e_big_1").update({
      approvalStatus: "APPROVED",
      approvedByUid: ALICE_UID,
      approvedByName: "Alice",
      updatedAt: ts,
    })
  );

  // Shared goals: Bob creates & contributes; read-only denial verified after owner switches Bob to read-only
  const goalRef = bobDb.collection("amanah_families").doc(famId).collection("shared_goals").doc("goal_qurban_1");
  await assertSucceeds(
    goalRef.set({
      id: "goal_qurban_1",
      title: "Tabungan Qurban Keluarga",
      targetAmount: 3500000,
      currentAmount: 500000,
      targetHijri: "Dzulhijjah 1448",
      createdByUid: BOB_UID,
      createdByName: "Bob",
      isCompleted: false,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("amanah_families").doc(famId).collection("shared_goals").doc("goal_qurban_1").update({
      currentAmount: 1250000,
      updatedAt: ts,
    })
  );

  // Owner restricts Bob to read-only -> Bob cannot create/update shared goals
  await assertSucceeds(
    aliceDb.collection("amanah_families").doc(famId).update({
      readOnlyMemberUids: [BOB_UID],
      updatedAt: ts,
    })
  );
  await assertFails(
    goalRef.update({
      currentAmount: 2000000,
      updatedAt: ts,
    })
  );

  // Owner removes Bob completely -> Bob immediately loses read access
  await assertSucceeds(
    aliceDb.collection("amanah_families").doc(famId).update({
      memberUids: [ALICE_UID],
      readOnlyMemberUids: [],
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("amanah_families").doc(famId).collection("shared_goals").get()
  );
});



