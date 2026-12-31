const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_survivor_01";
const BOB = "bob_survivor_02";
const WORLD = "global_main";
const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const past = () => new Date(Date.now() - 2000);
const future = () => new Date(Date.now() + 60000);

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

test("Unauthenticated access denied across collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("player_directory").doc(ALICE).get());
  await assertFails(db.collection("users").doc(ALICE).collection("saves").doc("main").get());
  await assertFails(db.collection("worlds").doc(WORLD).collection("players").where("active", "==", true).get());
  await assertFails(db.collection("lobbies").doc("ABC123").get());
});

test("Player directory & private PII isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const t = past();

  await assertSucceeds(
    aliceDb.collection("player_directory").doc(ALICE).set({
      userId: ALICE,
      nickname: "Raven",
      nicknameLower: "raven",
      playerCode: "SW-ALICE1",
      bio: "Scavenger",
      discoverable: true,
      onlineStatus: "online",
      activeWorldId: WORLD,
      loadout: { jacket: "leather_jacket" },
      createdAt: t,
      updatedAt: t,
      lastSeenAt: t,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("private").doc("account").set({
      userId: ALICE,
      email: "alice@example.com",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Bob can read public zero-PII directory, cannot edit it, cannot read Alice's private PII
  await assertSucceeds(bobDb.collection("player_directory").doc(ALICE).get());
  await assertSucceeds(bobDb.collection("player_directory").where("discoverable", "==", true).get());
  await assertFails(bobDb.collection("player_directory").doc(ALICE).update({ nickname: "Hacked", updatedAt: past() }));
  await assertFails(bobDb.collection("users").doc(ALICE).collection("private").doc("account").get());
  await assertFails(bobDb.collection("player_directory").get()); // unfiltered list denied

  // Reject future timestamp & ghost fields
  await assertFails(
    aliceDb.collection("player_directory").doc(ALICE).update({ isAdmin: true, updatedAt: past() })
  );
  await assertFails(
    aliceDb.collection("player_directory").doc(ALICE).update({ bio: "bad ts", updatedAt: future() })
  );
});

test("Player save isolation & validation bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const t = past();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("saves").doc("main").set({
      userId: ALICE,
      posX: 80.5,
      posY: 80.5,
      direction: "FRONT",
      hp: 100,
      maxHp: 100,
      hunger: 90,
      thirst: 85,
      stamina: 100,
      interiorId: "",
      respawnX: 80.0,
      respawnY: 80.0,
      kills: 0,
      daysSurvived: 1,
      inventory: [{ itemId: "wood_axe", qty: 1 }],
      loadout: { weapon: "wood_axe" },
      unlockedCosmetics: ["tee_ash"],
      languageCode: "en",
      qualityMode: "high",
      createdAt: t,
      updatedAt: t,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE).collection("saves").doc("main").get());
  await assertFails(aliceDb.collection("users").doc(ALICE).collection("saves").doc("main").update({
    languageCode: "ru", // forbidden locale!
    updatedAt: past(),
  }));
  await assertFails(aliceDb.collection("users").doc(ALICE).collection("saves").doc("main").update({
    hp: 999, // impossible HP cheat!
    updatedAt: past(),
  }));
});

test("Base building enforces strict ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const t = past();

  await assertSucceeds(
    aliceDb.collection("worlds").doc(WORLD).collection("base_pieces").doc("p_81_82").set({
      worldId: WORLD,
      ownerUid: ALICE,
      ownerName: "Raven",
      tileX: 81,
      tileY: 82,
      pieceType: "WOOD_WALL",
      hp: 120,
      doorOpen: false,
      storedItems: [],
      createdAt: t,
      updatedAt: t,
    })
  );

  await assertSucceeds(bobDb.collection("worlds").doc(WORLD).collection("base_pieces").where("worldId", "==", WORLD).get());
  await assertFails(bobDb.collection("worlds").doc(WORLD).collection("base_pieces").doc("p_81_82").update({
    hp: 1,
    updatedAt: past(),
  }));
  await assertFails(bobDb.collection("worlds").doc(WORLD).collection("base_pieces").doc("p_81_82").delete());
  await assertSucceeds(aliceDb.collection("worlds").doc(WORLD).collection("base_pieces").doc("p_81_82").update({
    hp: 100,
    updatedAt: past(),
  }));
});

test("Death bag creation and atomic one-time claim", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const t = past();

  await assertSucceeds(
    aliceDb.collection("worlds").doc(WORLD).collection("death_bags").doc("bag_1").set({
      worldId: WORLD,
      ownerUid: ALICE,
      ownerName: "Raven",
      posX: 82.0,
      posY: 84.0,
      interiorId: "",
      items: [{ itemId: "wood", qty: 5 }],
      claimed: false,
      createdAt: t,
      updatedAt: t,
    })
  );

  await assertSucceeds(
    bobDb.collection("worlds").doc(WORLD).collection("death_bags")
      .where("worldId", "==", WORLD)
      .where("claimed", "==", false)
      .get()
  );

  // Bob claims Alice's bag once
  await assertSucceeds(
    bobDb.collection("worlds").doc(WORLD).collection("death_bags").doc("bag_1").update({
      claimed: true,
      claimedByUid: BOB,
      updatedAt: past(),
    })
  );

  // Cannot re-claim once terminal claimed == true
  await assertFails(
    aliceDb.collection("worlds").doc(WORLD).collection("death_bags").doc("bag_1").update({
      claimed: true,
      claimedByUid: ALICE,
      updatedAt: past(),
    })
  );
});

test("Lobby creation, join request, and host approval", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const t = past();

  await assertSucceeds(
    aliceDb.collection("lobbies").doc("SURV42").set({
      code: "SURV42",
      hostUid: ALICE,
      hostName: "Raven",
      memberUids: [ALICE],
      memberNames: { [ALICE]: "Raven" },
      pendingUids: [],
      pendingNames: {},
      maxPlayers: 6,
      status: "waiting",
      worldId: "lobby_SURV42",
      worldSeed: 733142,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Bob sends join request
  await assertSucceeds(
    bobDb.collection("lobbies").doc("SURV42").update({
      pendingUids: [BOB],
      pendingNames: { [BOB]: "Ash" },
      updatedAt: past(),
    })
  );

  // Bob cannot self-approve into memberUids
  await assertFails(
    bobDb.collection("lobbies").doc("SURV42").update({
      memberUids: [ALICE, BOB],
      pendingUids: [],
      updatedAt: past(),
    })
  );

  // Host approves Bob
  await assertSucceeds(
    aliceDb.collection("lobbies").doc("SURV42").update({
      memberUids: [ALICE, BOB],
      memberNames: { [ALICE]: "Raven", [BOB]: "Ash" },
      pendingUids: [],
      pendingNames: {},
      status: "in_game",
      updatedAt: past(),
    })
  );
});

test("Private conversations & messages flat memberUids check", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_03").firestore();
  const convId = `${ALICE}_${BOB}`;
  const t = past();

  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).set({
      memberUids: [ALICE, BOB],
      memberNames: { [ALICE]: "Raven", [BOB]: "Ash" },
      lastMessage: "Meet at the gas station",
      lastSenderUid: ALICE,
      unreadByUid: BOB,
      unreadCount: 1,
      createdAt: t,
      updatedAt: t,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").set({
      memberUids: [ALICE, BOB],
      senderUid: ALICE,
      senderName: "Raven",
      body: "Meet at the gas station",
      createdAt: t,
    })
  );

  await assertSucceeds(bobDb.collection("conversations").doc(convId).get());
  await assertSucceeds(bobDb.collection("conversations").where("memberUids", "array-contains", BOB).get());
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages")
      .where("memberUids", "array-contains", BOB).get()
  );
  await assertFails(charlieDb.collection("conversations").doc(convId).get());
  await assertFails(charlieDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").get());
});

test("World player sync validates bounds and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();

  await assertSucceeds(
    aliceDb.collection("worlds").doc(WORLD).collection("players").doc(ALICE).set({
      userId: ALICE,
      nickname: "Raven",
      worldId: WORLD,
      active: true,
      posX: 80.0,
      posY: 80.0,
      direction: "RIGHT",
      animState: "WALK",
      hp: 95,
      interiorId: "",
      loadout: { jacket: "ranger_coat" },
      updatedAt: past(),
    })
  );

  await assertSucceeds(bobDb.collection("worlds").doc(WORLD).collection("players").where("active", "==", true).get());
  await assertFails(bobDb.collection("worlds").doc(WORLD).collection("players").doc(ALICE).update({
    posX: 10.0,
    updatedAt: past(),
  }));
  await assertFails(aliceDb.collection("worlds").doc(WORLD).collection("players").doc(ALICE).update({
    posX: 9999.0, // out-of-bounds teleport blocked
    updatedAt: past(),
  }));
});
