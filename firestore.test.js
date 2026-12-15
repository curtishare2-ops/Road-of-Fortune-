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
const CHARLIE_UID = "charlie_uid_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function samplePlayer(id, name, carColor, seatIndex, bot = false) {
  return {
    id,
    name,
    bot,
    botPersonality: bot ? "RISK_TAKER" : "NONE",
    carColor,
    driverGender: "FEMALE",
    hairStyle: "CLASSIC",
    skinTone: "WARM",
    tileIndex: 0,
    pathChoice: "UNDECIDED",
    cash: 25000,
    salary: 0,
    careerTitle: "Unemployed",
    houseName: "",
    houseValue: 0,
    married: false,
    kidsCount: 0,
    hasPet: false,
    finished: false,
    finishOrder: 0,
    seatIndex,
  };
}

function sampleRoomPayload(roomCode, hostId, now = new Date(Date.now() - 5000)) {
  return {
    roomCode,
    hostId,
    status: "WAITING",
    selectedMap: "HAMILTON_OH",
    memberUids: [hostId],
    players: [samplePlayer(hostId, "Alice", "RED", 0, false)],
    currentTurnIndex: 0,
    turnNumber: 1,
    lastSpin: 0,
    lastActionBanner: "Lobby created! Share code " + roomCode,
    logs: ["Alice created room " + roomCode],
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write users or rooms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("rooms").doc("RFT123").get());
  await assertFails(unauthDb.collection("rooms").get());
  await assertFails(
    unauthDb.collection("rooms").doc("RFT123").set(sampleRoomPayload("RFT123", ALICE_UID))
  );
});

test("User stats: owner create, partial update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      gamesPlayed: 1,
      wins: 1,
      highestNetWorth: 420000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gamesPlayed: 2,
      wins: 1,
      highestNetWorth: 550000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt cannot change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      wins: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Room lifecycle: create, join, start, turn updates, query alignment, and terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const created = new Date(Date.now() - 10000);
  const roomRefAlice = aliceDb.collection("rooms").doc("RFT99A");

  // Create valid room
  await assertSucceeds(roomRefAlice.set(sampleRoomPayload("RFT99A", ALICE_UID, created)));

  // Reject ghost field / @DocumentId id field
  await assertFails(
    aliceDb.collection("rooms").doc("BAD111").set({
      ...sampleRoomPayload("BAD111", ALICE_UID, created),
      id: "BAD111",
    })
  );

  // Reject invalid roomCode format
  await assertFails(
    aliceDb.collection("rooms").doc("bad").set(sampleRoomPayload("bad", ALICE_UID, created))
  );

  // Bob can get a WAITING room by exact roomCode to join
  const roomRefBob = bobDb.collection("rooms").doc("RFT99A");
  await assertSucceeds(roomRefBob.get());

  // Bob joins WAITING lobby
  await assertSucceeds(
    roomRefBob.update({
      memberUids: [ALICE_UID, BOB_UID],
      players: [
        samplePlayer(ALICE_UID, "Alice", "RED", 0, false),
        samplePlayer(BOB_UID, "Bob", "BLUE", 1, false),
      ],
      lastActionBanner: "Bob joined the road!",
      logs: ["Alice created room RFT99A", "Bob joined the road!"],
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Filtered query by memberUids succeeds; unfiltered list fails
  await assertSucceeds(
    aliceDb.collection("rooms").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("rooms").get());

  // Host starts game (WAITING -> PLAYING)
  await assertSucceeds(
    roomRefAlice.update({
      status: "PLAYING",
      currentTurnIndex: 0,
      turnNumber: 1,
      lastSpin: 0,
      lastActionBanner: "Match started! Alice goes first.",
      logs: ["Match started!"],
      players: [
        samplePlayer(ALICE_UID, "Alice", "RED", 0, false),
        samplePlayer(BOB_UID, "Bob", "BLUE", 1, false),
        samplePlayer("bot_1", "Bot Dash", "YELLOW", 2, true),
      ],
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Non-member Charlie cannot read or write a PLAYING room
  await assertFails(charlieDb.collection("rooms").doc("RFT99A").get());
  await assertFails(
    charlieDb.collection("rooms").doc("RFT99A").update({
      lastSpin: 10,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Member Bob can advance turn state during PLAYING
  await assertSucceeds(
    roomRefBob.update({
      currentTurnIndex: 1,
      turnNumber: 2,
      lastSpin: 7,
      lastActionBanner: "Alice spun 7!",
      logs: ["Alice spun 7!"],
      players: [
        { ...samplePlayer(ALICE_UID, "Alice", "RED", 0, false), tileIndex: 7 },
        samplePlayer(BOB_UID, "Bob", "BLUE", 1, false),
        samplePlayer("bot_1", "Bot Dash", "YELLOW", 2, true),
      ],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Finish game (PLAYING -> FINISHED)
  await assertSucceeds(
    roomRefAlice.update({
      status: "FINISHED",
      lastActionBanner: "All players reached Retirement Estates!",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal state lock: once FINISHED, updates must fail
  await assertFails(
    roomRefAlice.update({
      lastSpin: 5,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
