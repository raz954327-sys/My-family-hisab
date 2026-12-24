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

test("Unauthenticated users cannot read or write any family ledger data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      kind: "EXPENSE",
      groupId: "grp_home",
      categoryId: "cat_grocery",
      amount: 500,
      dateIso: "2026-12-24",
      paymentMethod: "Cash",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Owner can create and update profile, reject extra ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      appName: "My Family Hisab",
      currencyCode: "INR",
      currencySymbol: "₹",
      languageCode: "hi",
      themeMode: "SYSTEM",
      country: "India",
      openingBalance: 10000,
      ownerEmail: "alice@example.com",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      languageCode: "ur",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can manage groups, categories, transactions, savings, loans, and repayments", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("groups").doc("grp_home").set({
      name: "Home Expenses",
      kind: "EXPENSE",
      nameHi: "घर का खर्च",
      nameUr: "گھر کے اخراجات",
      builtIn: true,
      sortOrder: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("cat_grocery").set({
      groupId: "grp_home",
      kind: "EXPENSE",
      name: "Grocery",
      builtIn: true,
      sortOrder: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      kind: "EXPENSE",
      groupId: "grp_home",
      categoryId: "cat_grocery",
      amount: 1250.5,
      dateIso: "2026-12-24",
      description: "Monthly ration",
      paymentMethod: "UPI",
      notes: "Local store",
      imported: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );

  // Reject @DocumentId `id` field inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_2").set({
      id: "tx_2",
      kind: "EXPENSE",
      groupId: "grp_home",
      categoryId: "cat_grocery",
      amount: 200,
      dateIso: "2026-12-24",
      paymentMethod: "Cash",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject negative amount
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_neg").set({
      kind: "EXPENSE",
      groupId: "grp_home",
      categoryId: "cat_grocery",
      amount: -50,
      dateIso: "2026-12-24",
      paymentMethod: "Cash",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_fut").set({
      kind: "EXPENSE",
      groupId: "grp_home",
      categoryId: "cat_grocery",
      amount: 50,
      dateIso: "2026-12-24",
      paymentMethod: "Cash",
      createdAt: new Date(Date.now() + 120000),
      updatedAt: new Date(Date.now() + 120000),
    })
  );

  // Savings goal & deposit
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savingsGoals").doc("goal_emergency").set({
      name: "Emergency Savings",
      targetAmount: 100000,
      builtIn: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savingsEntries").doc("sav_1").set({
      goalId: "goal_emergency",
      direction: "DEPOSIT",
      amount: 5000,
      dateIso: "2026-12-24",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Loan & partial repayment
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_1").set({
      direction: "LENT",
      personName: "Salman",
      phone: "9876543210",
      amount: 5000,
      paidAmount: 0,
      dateIso: "2026-12-20",
      dueDateIso: "2027-01-20",
      status: "PENDING",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject paidAmount > amount
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_1").update({
      paidAmount: 6000,
      status: "PAID",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_1").update({
      paidAmount: 2000,
      status: "PARTIAL",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user access is strictly denied across all subcollections", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const past = new Date(Date.now() - 5000);
    await ctx.firestore().collection("users").doc(BOB_UID).collection("transactions").doc("tx_b").set({
      kind: "INCOME",
      groupId: "grp_sal",
      categoryId: "cat_sal",
      amount: 50000,
      dateIso: "2026-12-01",
      paymentMethod: "Bank Transfer",
      createdAt: past,
      updatedAt: past,
    });
    await ctx.firestore().collection("users").doc(BOB_UID).collection("loans").doc("loan_b").set({
      direction: "LENT",
      personName: "Private",
      amount: 10000,
      paidAmount: 0,
      dateIso: "2026-12-01",
      status: "PENDING",
      createdAt: past,
      updatedAt: past,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("transactions").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("transactions").doc("tx_b").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("loans").doc("loan_b").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("loans").doc("loan_b").delete());
});
