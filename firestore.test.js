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

const pastDate = () => new Date(Date.now() - 5000);
const futureDate = () => new Date(Date.now() + 60000);

test("Unauthenticated users cannot read or write any DMQS collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("strategies").get()
  );
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("notes").doc("n1").set({
      userId: ALICE_UID,
      title: "Bad",
      content: "No auth",
      pairTag: "EUR/USD",
      boldEnabled: false,
      italicEnabled: false,
      underlineEnabled: false,
      alignment: "LEFT",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("UserProfile: owner create, partial update, immutable fields, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Trader Alice",
      themeMode: "LIGHT",
      signalAlertsEnabled: true,
      researchSummaryEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themeMode: "DARK",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      id: ALICE_UID,
      userId: ALICE_UID,
      displayName: "Bad ID",
      themeMode: "LIGHT",
      signalAlertsEnabled: true,
      researchSummaryEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Strategies: owner CRUD, shadow field rejection, cross-user list denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("strategies")
      .doc("strat_1")
      .set({
        userId: ALICE_UID,
        name: "Trend Following",
        subtitle: "EMA + RSI Strategy",
        category: "POPULAR",
        indicators: ["EMA 20", "EMA 50", "RSI 14"],
        entryCondition: "EMA20 > EMA50 and RSI between 45 and 70",
        exitCondition: "EMA cross down or SL/TP hit",
        stopLossPips: 25,
        takeProfitPips: 50,
        timeframe: "M15",
        pair: "EUR/USD",
        tested: false,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // List own strategies succeeds even with no extra filter
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("strategies").get()
  );

  // Partial update after running backtest
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("strategies")
      .doc("strat_1")
      .update({
        tested: true,
        lastReturnPct: 12.4,
        lastWinRatePct: 62.5,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject ghost field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("strategies")
      .doc("strat_2")
      .set({
        userId: ALICE_UID,
        name: "Ghost",
        subtitle: "",
        category: "CUSTOM",
        indicators: ["RSI"],
        entryCondition: "a",
        exitCondition: "b",
        stopLossPips: 20,
        takeProfitPips: 40,
        timeframe: "M15",
        pair: "EUR/USD",
        tested: false,
        adminApproved: true,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("strategies")
      .doc("strat_3")
      .set({
        userId: ALICE_UID,
        name: "Future",
        subtitle: "",
        category: "CUSTOM",
        indicators: ["RSI"],
        entryCondition: "a",
        exitCondition: "b",
        stopLossPips: 20,
        takeProfitPips: 40,
        timeframe: "M15",
        pair: "EUR/USD",
        tested: false,
        createdAt: futureDate(),
        updatedAt: futureDate(),
      })
  );

  // Bob cannot list or delete Alice's strategies
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("strategies").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("strategies")
      .doc("strat_1")
      .delete()
  );
});

test("Signals, Backtests, Notes, RiskConfig, Sketches, CodeFiles mirror Kotlin payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate();

  // Signal create + archive-only update
  const sigRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("signals")
    .doc("sig_1");
  await assertSucceeds(
    sigRef.set({
      userId: ALICE_UID,
      pair: "EUR/USD",
      timeframe: "M15",
      action: "BUY",
      marketCondition: "Trending Up",
      confidence: 82,
      entryPrice: 1.0365,
      stopLoss: 1.0340,
      takeProfit: 1.0415,
      riskReward: "1:2.0",
      reasoning: "Bullish EMA alignment with RSI momentum.",
      supportingEvidence: ["EMA20 above EMA50", "Higher lows forming"],
      reasonsAgainst: ["Near minor resistance"],
      dataSource: "SIMULATED_SAMPLE",
      archived: false,
      createdAt: ts,
    })
  );
  await assertSucceeds(sigRef.update({ archived: true }));
  await assertFails(sigRef.update({ confidence: 99 }));

  // Backtest create succeeds, update forbidden
  const btRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("backtests")
    .doc("bt_1");
  await assertSucceeds(
    btRef.set({
      userId: ALICE_UID,
      strategyId: "strat_1",
      strategyName: "Trend Following",
      pair: "EUR/USD",
      timeframe: "M15",
      periodLabel: "Last 6 Months",
      dataSource: "Simulated Historical Sample",
      totalReturnPct: 14.2,
      winRatePct: 60.0,
      profitFactor: 1.62,
      maxDrawdownPct: -6.4,
      sharpeRatio: 1.41,
      sortinoRatio: 1.92,
      expectancyPct: 0.45,
      avgWinPct: 1.85,
      avgLossPct: -1.12,
      totalTrades: 40,
      winningTrades: 24,
      losingTrades: 16,
      maxConsecutiveLosses: 3,
      spreadPips: 1.2,
      slippagePips: 0.4,
      equityPoints: [10000, 10250, 10800, 11420],
      createdAt: ts,
    })
  );
  await assertFails(btRef.update({ totalReturnPct: 999 }));

  // Research note create & edit
  const noteRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("notes")
    .doc("note_1");
  await assertSucceeds(
    noteRef.set({
      userId: ALICE_UID,
      title: "Market Analysis Notes",
      content: "EUR/USD shows bullish structure above 1.0350.",
      pairTag: "EUR/USD",
      boldEnabled: false,
      italicEnabled: false,
      underlineEnabled: false,
      alignment: "LEFT",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    noteRef.update({
      content: "Updated observation.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Risk config create & update
  const riskRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("riskConfig")
    .doc("current");
  await assertSucceeds(
    riskRef.set({
      userId: ALICE_UID,
      positionSizePct: 1.0,
      riskPerTradePct: 1.0,
      stopLossPips: 30,
      takeProfitPips: 60,
      dailyLossLimitPct: 3.0,
      maxOpenPositions: 3,
      maxDrawdownPct: 10.0,
      maxConsecutiveLosses: 4,
      emergencyLocked: true,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    riskRef.update({
      emergencyLocked: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Sketch create
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sketches")
      .doc("sk_1")
      .set({
        userId: ALICE_UID,
        title: "EURUSD Breakout Plan",
        pair: "EUR/USD",
        timeframe: "M15",
        annotationCount: 5,
        createdAt: ts,
      })
  );

  // Code file create & edit
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("codeFiles")
      .doc("cf_1")
      .set({
        userId: ALICE_UID,
        folder: "strategies",
        name: "ema_rsi.py",
        language: "Python",
        content: "def analyze():\n    return 'NO_TRADE'",
        updatedAt: ts,
      })
  );
});
