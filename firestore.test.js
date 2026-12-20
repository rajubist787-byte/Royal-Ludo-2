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
const ADMIN_EMAIL = "bistharish8848@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    username: "RoyalAce",
    email: "alice@example.com",
    avatarId: 2,
    photoUrl: "",
    playerCode: "RL123456",
    coins: 2500,
    totalMatches: 0,
    wins: 0,
    losses: 0,
    winRate: 0,
    rankingPoints: 1000,
    dailyStreak: 0,
    lastDailyClaimDay: 0,
    role: "player",
    online: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validRoom(roomCode, hostUid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    roomCode,
    hostUid,
    mode: "PRIVATE",
    maxPlayers: 4,
    entryFee: 100,
    potCoins: 100,
    status: "WAITING",
    publicRoom: false,
    memberUids: [hostUid],
    seatUids: [hostUid, "", "", ""],
    seatNames: ["RoyalAce", "Open", "Open", "Open"],
    seatAvatars: [0, 1, 2, 3],
    seatReady: [true, false, false, false],
    seatBots: [false, false, false, false],
    seatActive: [true, false, false, false],
    turnIndex: 0,
    diceValue: 0,
    diceRolled: false,
    consecutiveSixes: 0,
    turnSeq: 0,
    positions: Array(16).fill(-1),
    winnerSeat: -1,
    lastAction: "Room created",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write profiles or rooms", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("rooms").doc("ABC123").set(validRoom("ABC123", ALICE_UID)));
  await assertFails(db.collection("leaderboard").get());
});

test("Owner can create valid profile, claim daily reward, and cannot self-promote to admin or read others", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));

  // Reject self-assigned admin role
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(validProfile(BOB_UID, { role: "admin" }))
  );

  // Reject inflated starting coins
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(validProfile(BOB_UID, { coins: 999999 }))
  );

  // Reject ghost field
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(validProfile(BOB_UID, { isVerified: true }))
  );

  // Cross-user profile read denied (protects email PII)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Valid daily reward claim
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 2700,
      dailyStreak: 1,
      lastDailyClaimDay: 20806,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject self role upgrade on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      username: "FutureAce",
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("Admin with verified email can list users and adjust coins; spoofed unverified email fails", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID));
  });

  const realAdminDb = testEnv
    .authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();

  await assertSucceeds(realAdminDb.collection("users").get());
  await assertSucceeds(
    realAdminDb.collection("users").doc(ALICE_UID).update({
      coins: 5000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(spoofAdminDb.collection("users").get());
  await assertFails(
    spoofAdminDb.collection("users").doc(ALICE_UID).update({
      coins: 5000,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Room creation, joining, live gameplay sync, chat messages, and query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const code = "RL8K2P";

  await assertSucceeds(
    aliceDb.collection("rooms").doc(code).set(validRoom(code, ALICE_UID, { publicRoom: true, mode: "ONLINE" }))
  );

  // Filtered matchmaking query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb.collection("rooms").where("publicRoom", "==", true).where("status", "==", "WAITING").get()
  );
  await assertFails(bobDb.collection("rooms").get());

  // Solo host cannot start live match before a second real player joins
  await assertFails(
    aliceDb.collection("rooms").doc(code).update({
      status: "PLAYING",
      turnIndex: 0,
      lastAction: "Premature start attempt",
      updatedAt: new Date(Date.now() - 450),
    })
  );

  // Bob joins waiting room
  await assertSucceeds(
    bobDb.collection("rooms").doc(code).update({
      memberUids: [ALICE_UID, BOB_UID],
      seatUids: [ALICE_UID, BOB_UID, "", ""],
      seatNames: ["RoyalAce", "KnightBob", "Open", "Open"],
      seatAvatars: [0, 3, 2, 3],
      seatReady: [true, true, false, false],
      seatActive: [true, true, false, false],
      potCoins: 200,
      lastAction: "KnightBob joined",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice sends chat message with denormalized memberUids
  await assertSucceeds(
    aliceDb.collection("rooms").doc(code).collection("messages").doc("msg1").set({
      roomCode: code,
      senderUid: ALICE_UID,
      senderName: "RoyalAce",
      text: "Good luck!",
      kind: "CHAT",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Aligned chat query succeeds
  await assertSucceeds(
    bobDb.collection("rooms").doc(code).collection("messages")
      .where("memberUids", "array-contains", BOB_UID).get()
  );

  // Host starts game and syncs dice roll
  await assertSucceeds(
    aliceDb.collection("rooms").doc(code).update({
      status: "PLAYING",
      turnIndex: 0,
      lastAction: "Match started",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  await assertSucceeds(
    aliceDb.collection("rooms").doc(code).update({
      diceValue: 6,
      diceRolled: true,
      consecutiveSixes: 1,
      turnSeq: 1,
      lastAction: "RoyalAce rolled 6",
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("Transactions and match history are isolated to owner and disallow ADMIN_ADJUST from players", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx1").set({
      userId: ALICE_UID,
      type: "DAILY",
      amount: 200,
      balanceAfter: 2700,
      description: "Daily reward Day 1",
      createdAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx2").set({
      userId: ALICE_UID,
      type: "ADMIN_ADJUST",
      amount: 50000,
      balanceAfter: 52700,
      description: "Self grant attempt",
      createdAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get());
});

test("Nepal/India wallet requests enforce PENDING create, ownership isolation, and admin-only single approval", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 1000);

  const validNepalDeposit = {
    userId: ALICE_UID,
    username: "RoyalAce",
    playerCode: "RL123456",
    kind: "DEPOSIT",
    country: "NP",
    currency: "NPR",
    method: "ESEWA",
    amountLocal: 500,
    amountCoins: 500,
    accountDetail: "9841000000",
    referenceId: "ESW987654",
    note: "",
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
  };

  // Alice creates valid Nepal deposit
  await assertSucceeds(aliceDb.collection("wallet_requests").doc("req1").set(validNepalDeposit));

  // Reject self-approved deposit
  await assertFails(
    aliceDb.collection("wallet_requests").doc("req2").set({ ...validNepalDeposit, status: "APPROVED" })
  );

  // Reject mismatched country/currency
  await assertFails(
    aliceDb.collection("wallet_requests").doc("req3").set({ ...validNepalDeposit, country: "IN", currency: "NPR" })
  );

  // Reject deposit without reference ID
  await assertFails(
    aliceDb.collection("wallet_requests").doc("req4").set({ ...validNepalDeposit, referenceId: "" })
  );

  // Cross-user read denied; owner filtered query succeeds
  await assertFails(bobDb.collection("wallet_requests").doc("req1").get());
  await assertSucceeds(aliceDb.collection("wallet_requests").where("userId", "==", ALICE_UID).get());

  // Player cannot approve own request
  await assertFails(
    aliceDb.collection("wallet_requests").doc("req1").update({
      status: "APPROVED",
      note: "self approve",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Admin can list and approve PENDING request once
  await assertSucceeds(adminDb.collection("wallet_requests").get());
  await assertSucceeds(
    adminDb.collection("wallet_requests").doc("req1").update({
      status: "APPROVED",
      note: "Verified eSewa payment",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Admin cannot double-approve an already APPROVED request
  await assertFails(
    adminDb.collection("wallet_requests").doc("req1").update({
      status: "REJECTED",
      note: "Too late",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // India UPI withdrawal works without referenceId
  await assertSucceeds(
    bobDb.collection("wallet_requests").doc("req5").set({
      userId: BOB_UID,
      username: "KnightBob",
      playerCode: "RL654321",
      kind: "WITHDRAW",
      country: "IN",
      currency: "INR",
      method: "UPI",
      amountLocal: 300,
      amountCoins: 480,
      accountDetail: "bob@okaxis",
      referenceId: "",
      note: "",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Paid rooms reject 0 entry fee and admin_commissions enforces immutable 15% fee math", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 1000);

  // Free room (entryFee: 0) and sub-minimum (entryFee: 10) are rejected; 20-coin room succeeds
  await assertFails(
    aliceDb.collection("rooms").doc("FREE01").set(validRoom("FREE01", ALICE_UID, { entryFee: 0, potCoins: 0 }))
  );
  await assertFails(
    aliceDb.collection("rooms").doc("LOW010").set(validRoom("LOW010", ALICE_UID, { entryFee: 10, potCoins: 10 }))
  );
  await assertSucceeds(
    aliceDb.collection("rooms").doc("MIN020").set(validRoom("MIN020", ALICE_UID, { entryFee: 20, potCoins: 20 }))
  );

  const validCommission = {
    matchRef: "RL8K2P",
    mode: "PRIVATE",
    winnerUid: ALICE_UID,
    winnerName: "RoyalAce",
    playerCount: 2,
    entryFee: 20,
    potCoins: 40,
    commissionRate: 15,
    commissionCoins: 6,
    winnerPrize: 34,
    createdAt: now,
  };

  // Valid 15% commission record on 20-coin 2P match succeeds (40 pot -> 6 fee, 34 prize)
  await assertSucceeds(aliceDb.collection("admin_commissions").doc("room_RL8K2P").set(validCommission));

  // Tampered commission (0% fee or wrong rate or wrong prize) is rejected
  await assertFails(
    bobDb.collection("admin_commissions").doc("room_FAKE01").set({
      ...validCommission,
      commissionCoins: 0,
      winnerPrize: 40,
    })
  );
  await assertFails(
    bobDb.collection("admin_commissions").doc("room_FAKE02").set({
      ...validCommission,
      commissionRate: 5,
      commissionCoins: 2,
      winnerPrize: 38,
    })
  );

  // Players cannot read, update, or delete commission ledger
  await assertFails(aliceDb.collection("admin_commissions").get());
  await assertFails(bobDb.collection("admin_commissions").doc("room_RL8K2P").get());
  await assertFails(
    adminDb.collection("admin_commissions").doc("room_RL8K2P").update({ commissionCoins: 0 })
  );
  await assertFails(adminDb.collection("admin_commissions").doc("room_RL8K2P").delete());

  // Verified Admin can list commissions
  await assertSucceeds(adminDb.collection("admin_commissions").get());
});

test("Full paid match lifecycle: chargeEntryFee, observeMyRooms, sync, recordMatchOutcome, and custom fee math", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Setup both profiles + leaderboard docs
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(validProfile(BOB_UID, { email: "bob@example.com", username: "KnightBob", playerCode: "RL654321" })));
  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).set({
    userId: ALICE_UID, username: "RoyalAce", avatarId: 2, playerCode: "RL123456",
    wins: 0, totalMatches: 0, winRate: 0, rankingPoints: 1000, coins: 2500, updatedAt: now,
  }));
  await assertSucceeds(bobDb.collection("leaderboard").doc(BOB_UID).set({
    userId: BOB_UID, username: "KnightBob", avatarId: 3, playerCode: "RL654321",
    wins: 0, totalMatches: 0, winRate: 0, rankingPoints: 1000, coins: 2500, updatedAt: now,
  }));

  // 1. Offline paid match entry fee deduction (20 coins) + leaderboard sync + tx ledger
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({ coins: 2480, updatedAt: now }));
  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).update({ coins: 2480, updatedAt: now }));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("entry_local").set({
    userId: ALICE_UID, type: "ENTRY_FEE", amount: -20, balanceAfter: 2480, description: "Match Entry • vs Computer", createdAt: now,
  }));

  // 2. Custom 150-coin private room create + observeMyRooms query
  const code = "CSTM15";
  await assertSucceeds(aliceDb.collection("rooms").doc(code).set(validRoom(code, ALICE_UID, { entryFee: 150, potCoins: 150 })));
  await assertSucceeds(aliceDb.collection("rooms").where("memberUids", "array-contains", ALICE_UID).get());

  // 3. Bob joins room, host starts match, both charge entry fee
  await assertSucceeds(bobDb.collection("rooms").doc(code).update({
    memberUids: [ALICE_UID, BOB_UID],
    seatUids: [ALICE_UID, "", BOB_UID, ""],
    seatNames: ["RoyalAce", "Open", "KnightBob", "Open"],
    seatAvatars: [0, 1, 3, 3],
    seatReady: [true, false, true, false],
    seatActive: [true, false, true, false],
    potCoins: 300,
    lastAction: "KnightBob joined the room",
    updatedAt: now,
  }));
  await assertSucceeds(aliceDb.collection("rooms").doc(code).update({
    status: "PLAYING", turnIndex: 0, lastAction: "Match started! Roll the die!", updatedAt: now,
  }));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).update({ coins: 2350, updatedAt: now }));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("transactions").doc("entry_CSTM15").set({
    userId: BOB_UID, type: "ENTRY_FEE", amount: -150, balanceAfter: 2350, description: "Room CSTM15 Entry", createdAt: now,
  }));

  // 4. Match outcome settlement (winner gets 255 = 85% of 300, admin fee = 45 = 15% of 300)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({
    coins: 2585, totalMatches: 1, wins: 1, losses: 0, winRate: 100.0, rankingPoints: 1045, updatedAt: now,
  }));
  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).update({
    coins: 2585, totalMatches: 1, wins: 1, winRate: 100.0, rankingPoints: 1045, updatedAt: now,
  }));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("win_CSTM15").set({
    userId: ALICE_UID, type: "WIN", amount: 255, balanceAfter: 2585, description: "Win Prize (85%) • 15% Admin fee: 45", createdAt: now,
  }));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_CSTM15").set({
    userId: ALICE_UID, mode: "PRIVATE", playerCount: 2, result: "WIN", rank: 1, coinsDelta: 105,
    opponentSummary: "KnightBob", roomCode: code, durationSec: 120, createdAt: now,
  }));
  await assertSucceeds(aliceDb.collection("admin_commissions").doc("room_CSTM15").set({
    matchRef: code, mode: "PRIVATE", winnerUid: ALICE_UID, winnerName: "RoyalAce",
    playerCount: 2, entryFee: 150, potCoins: 300, commissionRate: 15, commissionCoins: 45, winnerPrize: 255, createdAt: now,
  }));
  // Custom odd entry fee (25 coins 2P -> 50 pot -> floor(7.5)=7 fee, 43 prize)
  await assertSucceeds(aliceDb.collection("admin_commissions").doc("room_ODD025").set({
    matchRef: "ODD025", mode: "PRIVATE", winnerUid: ALICE_UID, winnerName: "RoyalAce",
    playerCount: 2, entryFee: 25, potCoins: 50, commissionRate: 15, commissionCoins: 7, winnerPrize: 43, createdAt: now,
  }));
});

test("Nepal (NP/NPR) & India (IN/INR) profile country validation and cross-border match settlement", async () => {
  const nepalDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const indiaDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(nepalDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, { country: "NP" })));
  await assertSucceeds(indiaDb.collection("users").doc(BOB_UID).set(validProfile(BOB_UID, { email: "bob@example.com", username: "MumbaiKing", playerCode: "RL654321", country: "IN" })));

  // Reject unsupported country code
  await assertFails(
    indiaDb.collection("users").doc(BOB_UID).update({ country: "US", updatedAt: now })
  );
  // Owner can switch between NP and IN
  await assertSucceeds(
    nepalDb.collection("users").doc(ALICE_UID).update({ country: "IN", updatedAt: now })
  );
  await assertSucceeds(
    nepalDb.collection("users").doc(ALICE_UID).update({ country: "NP", updatedAt: now })
  );

  // Cross-border room: ₹100 INR = Rs. 160 NPR = 160 Coins per player -> Pot 320 Coins (₹200 / Rs. 320)
  // 15% admin fee = 48 Coins (₹30 / Rs. 48), winner prize (85%) = 272 Coins (₹170 / Rs. 272)
  const code = "INDNP1";
  await assertSucceeds(indiaDb.collection("rooms").doc(code).set(validRoom(code, BOB_UID, { entryFee: 160, potCoins: 160 })));
  await assertSucceeds(nepalDb.collection("rooms").doc(code).update({
    memberUids: [BOB_UID, ALICE_UID],
    seatUids: [BOB_UID, "", ALICE_UID, ""],
    seatNames: ["MumbaiKing", "Open", "RoyalAce", "Open"],
    seatAvatars: [0, 1, 2, 3],
    seatReady: [true, false, true, false],
    seatActive: [true, false, true, false],
    potCoins: 320,
    lastAction: "RoyalAce joined the room",
    updatedAt: now,
  }));
  await assertSucceeds(indiaDb.collection("rooms").doc(code).update({
    status: "PLAYING", turnIndex: 0, lastAction: "Match started! Roll the die!", updatedAt: now,
  }));
  await assertSucceeds(indiaDb.collection("users").doc(BOB_UID).update({ coins: 2340, updatedAt: now }));
  await assertSucceeds(indiaDb.collection("users").doc(BOB_UID).collection("transactions").doc("entry_INDNP1").set({
    userId: BOB_UID, type: "ENTRY_FEE", amount: -160, balanceAfter: 2340, description: "Room INDNP1 Entry (₹100 • 160 coins)", createdAt: now,
  }));
  await assertSucceeds(nepalDb.collection("users").doc(ALICE_UID).update({ coins: 2340, updatedAt: now }));
  await assertSucceeds(nepalDb.collection("users").doc(ALICE_UID).collection("transactions").doc("entry_INDNP1").set({
    userId: ALICE_UID, type: "ENTRY_FEE", amount: -160, balanceAfter: 2340, description: "Room INDNP1 Entry (Rs. 160 • 160 coins)", createdAt: now,
  }));
  await assertSucceeds(indiaDb.collection("users").doc(BOB_UID).update({
    coins: 2612, totalMatches: 1, wins: 1, losses: 0, winRate: 100.0, rankingPoints: 1045, updatedAt: now,
  }));
  await assertSucceeds(indiaDb.collection("users").doc(BOB_UID).collection("transactions").doc("win_INDNP1").set({
    userId: BOB_UID, type: "WIN", amount: 272, balanceAfter: 2612, description: "Win Prize 85% (₹170 • +272 coins) • Fee: ₹30", createdAt: now,
  }));
  await assertSucceeds(indiaDb.collection("admin_commissions").doc("room_INDNP1").set({
    matchRef: code, mode: "PRIVATE", winnerUid: BOB_UID, winnerName: "MumbaiKing",
    playerCount: 2, entryFee: 160, potCoins: 320, commissionRate: 15, commissionCoins: 48, winnerPrize: 272, createdAt: now,
  }));
});



