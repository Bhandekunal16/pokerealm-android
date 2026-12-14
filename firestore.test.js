const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require('@firebase/rules-unit-testing');
const { test, before, after, beforeEach } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');

const PROJECT_ID = process.env.GCP_PROJECT || 'demo-no-project';
const ALICE_UID = 'alice_trainer_123';
const BOB_UID = 'bob_trainer_456';

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || '127.0.0.1:8085'
).split(':');
const emulatorPort = parseInt(emulatorPortStr, 10);

let testEnv;

function validTimestamp(offsetMs = -1000) {
  return new Date(Date.now() + offsetMs);
}

function validUserAccount(uid, syncVersion = 1, ts = validTimestamp(-5000)) {
  return {
    uid,
    displayName: 'Ashwin Ketchum',
    email: 'ashwin@example.com',
    photoUrl: 'https://example.com/avatar.png',
    trainerName: 'Ashwin',
    badges: 1,
    totalCaught: 4,
    syncVersion,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validProgress(uid, syncVersion = 1, ts = validTimestamp(-5000), chunkCount = 0) {
  return {
    ownerId: uid,
    trainerName: 'Ashwin',
    coins: 550,
    badges: 1,
    stepsWalked: 120,
    battlesWon: 5,
    pokemonCaught: 4,
    currentZoneId: 'verdant_meadow',
    playerX: 4,
    playerY: 5,
    achievementsJson:
      '[{"id":"first_partner","title":"First Partner","description":"Picked starter","unlocked":true,"unlockedAt":1700000000000}]',
    pokedexJson:
      chunkCount > 0
        ? ''
        : '[{"speciesId":4,"seen":true,"caught":true,"firstSeenAt":1700000000000,"caughtAt":1700000000000}]',
    pokedexChunkCount: chunkCount,
    localLastSavedAt: 1700000000000,
    syncVersion,
    updatedAt: ts,
  };
}

function validInventory(uid, syncVersion = 1, ts = validTimestamp(-5000)) {
  return {
    ownerId: uid,
    itemsJson:
      '[{"itemId":"poke_ball","name":"Poké Ball","category":"BALL","quantity":10,"description":"Catch ball","price":100,"power":1}]',
    itemCount: 1,
    syncVersion,
    updatedAt: ts,
  };
}

function validTeam(uid, syncVersion = 1, ts = validTimestamp(-5000), chunkCount = 0) {
  return {
    ownerId: uid,
    pokemonJson:
      chunkCount > 0
        ? ''
        : '[{"uid":1,"speciesId":4,"speciesName":"charmander","level":5}]',
    pokemonChunkCount: chunkCount,
    ownedCount: 1,
    syncVersion,
    updatedAt: ts,
  };
}

function validAdventure(uid, syncVersion = 1, ts = validTimestamp(-5000)) {
  return {
    ownerId: uid,
    adventureJson: '{"currentLocationId":"whispering_woods","discoveredLocationIds":["whispering_woods"]}',
    discoveredCount: 1,
    completedQuestsCount: 0,
    syncVersion,
    updatedAt: ts,
  };
}

function validDataChunk(uid, chunkIndex, syncVersion = 1, ts = validTimestamp(-5000)) {
  return {
    ownerId: uid,
    chunkIndex,
    dataJson: '[{"speciesId":4,"seen":true,"caught":true,"firstSeenAt":1700000000000,"caughtAt":1700000000000}]',
    syncVersion,
    updatedAt: ts,
  };
}

before(async () => {
  const rules = fs.readFileSync('./firestore.rules', 'utf8');
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: emulatorHost,
      port: emulatorPort,
      rules,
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

test('Unauthenticated user: all reads and writes are denied', async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection('users').doc(ALICE_UID).get());
  await assertFails(unauthDb.collection('users').get());
  await assertFails(
    unauthDb.collection('users').doc(ALICE_UID).set(validUserAccount(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection('users')
      .doc(ALICE_UID)
      .collection('gameData')
      .doc('progress')
      .set(validProgress(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection('users')
      .doc(ALICE_UID)
      .collection('gameData')
      .doc('progress')
      .collection('pokedexChunks')
      .doc('0')
      .get()
  );
  await assertFails(unauthDb.collection('unknown').doc('doc').get());
});

test('Authenticated owner: valid account create, read, monotonic partial update, and delete succeed', async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRef = aliceDb.collection('users').doc(ALICE_UID);
  const created = validTimestamp(-10000);

  await assertSucceeds(userRef.set(validUserAccount(ALICE_UID, 1, created)));
  const snap = await assertSucceeds(userRef.get());
  assert.equal(snap.exists, true);
  assert.equal(snap.data().trainerName, 'Ashwin');

  // Monotonic partial update omitting createdAt and uid
  await assertSucceeds(
    userRef.update({
      trainerName: 'AshwinPro',
      badges: 2,
      totalCaught: 8,
      syncVersion: 2,
      updatedAt: validTimestamp(-1000),
    })
  );

  // Reject same syncVersion overwrite (stale update)
  await assertFails(
    userRef.update({
      trainerName: 'StaleOverwrite',
      syncVersion: 2,
      updatedAt: validTimestamp(-500),
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    userRef.update({
      createdAt: validTimestamp(-500),
      syncVersion: 3,
      updatedAt: validTimestamp(-500),
    })
  );

  // Reject downgrading syncVersion
  await assertFails(
    userRef.update({
      syncVersion: 1,
      updatedAt: validTimestamp(-500),
    })
  );

  await assertSucceeds(userRef.delete());
});

test('Authenticated owner: valid gameData CRUD, strict monotonic version increments, and chunk subcollections succeed', async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const gameData = aliceDb.collection('users').doc(ALICE_UID).collection('gameData');

  await assertSucceeds(gameData.doc('progress').set(validProgress(ALICE_UID, 1)));
  await assertSucceeds(gameData.doc('inventory').set(validInventory(ALICE_UID, 1)));
  await assertSucceeds(gameData.doc('team').set(validTeam(ALICE_UID, 1)));
  await assertSucceeds(gameData.doc('adventure').set(validAdventure(ALICE_UID, 1)));

  // Same-version overwrite MUST fail on core gameData documents
  await assertFails(
    gameData.doc('progress').set({
      ...validProgress(ALICE_UID, 1),
      coins: 999,
    })
  );
  await assertFails(
    gameData.doc('inventory').set({
      ...validInventory(ALICE_UID, 1),
      itemCount: 2,
    })
  );
  await assertFails(
    gameData.doc('team').set({
      ...validTeam(ALICE_UID, 1),
      ownedCount: 2,
    })
  );

  // Skipped syncVersion (+2) MUST fail on core gameData documents
  await assertFails(
    gameData.doc('progress').set({
      ...validProgress(ALICE_UID, 3),
      coins: 999,
    })
  );

  // +1 increment with chunk subcollections succeeds
  await assertSucceeds(
    gameData.doc('progress').set({
      ...validProgress(ALICE_UID, 2, validTimestamp(-1000), 1),
      coins: 775,
    })
  );
  await assertSucceeds(
    gameData.doc('progress').collection('pokedexChunks').doc('0').set(validDataChunk(ALICE_UID, 0, 2))
  );
  await assertSucceeds(
    gameData.doc('team').set({
      ...validTeam(ALICE_UID, 2, validTimestamp(-1000), 1),
      ownedCount: 2,
    })
  );
  await assertSucceeds(
    gameData.doc('team').collection('pokemonChunks').doc('0').set(validDataChunk(ALICE_UID, 0, 2))
  );
  await assertSucceeds(
    gameData.doc('adventure').set({
      ...validAdventure(ALICE_UID, 2),
      discoveredCount: 4,
      completedQuestsCount: 2,
    })
  );

  // Owner can list & delete chunks
  await assertSucceeds(gameData.doc('progress').collection('pokedexChunks').get());
  await assertSucceeds(gameData.doc('team').collection('pokemonChunks').get());
  await assertSucceeds(gameData.doc('progress').collection('pokedexChunks').doc('0').delete());
  await assertSucceeds(gameData.doc('team').collection('pokemonChunks').doc('0').delete());

  await assertSucceeds(gameData.doc('progress').delete());
  await assertSucceeds(gameData.doc('inventory').delete());
  await assertSucceeds(gameData.doc('team').delete());
  await assertSucceeds(gameData.doc('adventure').delete());
});

test('Cross-user access and collection listing are strictly denied', async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection('users').doc(ALICE_UID).set(validUserAccount(ALICE_UID));
    await adminDb
      .collection('users')
      .doc(ALICE_UID)
      .collection('gameData')
      .doc('progress')
      .set(validProgress(ALICE_UID));
    await adminDb
      .collection('users')
      .doc(ALICE_UID)
      .collection('gameData')
      .doc('progress')
      .collection('pokedexChunks')
      .doc('0')
      .set(validDataChunk(ALICE_UID, 0, 1));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection('users').doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection('users').doc(ALICE_UID).collection('gameData').doc('progress').get()
  );
  await assertFails(
    bobDb
      .collection('users')
      .doc(ALICE_UID)
      .collection('gameData')
      .doc('progress')
      .collection('pokedexChunks')
      .get()
  );
  await assertFails(
    bobDb.collection('users').doc(ALICE_UID).set(validUserAccount(ALICE_UID))
  );
  await assertFails(bobDb.collection('users').doc(ALICE_UID).delete());
  await assertFails(bobDb.collection('users').get());
  await assertFails(bobDb.collection('users').doc(ALICE_UID).collection('gameData').get());
});

test('Schema bounds, @DocumentId key rejection, future timestamps, and unknown paths are enforced', async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Reject extra @DocumentId 'id' key in document data
  await assertFails(
    aliceDb.collection('users').doc(ALICE_UID).set({
      id: ALICE_UID,
      ...validUserAccount(ALICE_UID),
    })
  );
  // Reject spoofed uid
  await assertFails(
    aliceDb.collection('users').doc(ALICE_UID).set(validUserAccount(BOB_UID))
  );
  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection('users')
      .doc(ALICE_UID)
      .set(validUserAccount(ALICE_UID, 1, new Date(Date.now() + 60000)))
  );
  // Reject badges > 4
  await assertFails(
    aliceDb.collection('users').doc(ALICE_UID).set({
      ...validUserAccount(ALICE_UID),
      badges: 5,
    })
  );
  // Reject negative coins
  await assertFails(
    aliceDb
      .collection('users')
      .doc(ALICE_UID)
      .collection('gameData')
      .doc('progress')
      .set({ ...validProgress(ALICE_UID), coins: -1 })
  );
  // Reject out-of-range chunkCount > 50
  await assertFails(
    aliceDb
      .collection('users')
      .doc(ALICE_UID)
      .collection('gameData')
      .doc('progress')
      .set(validProgress(ALICE_UID, 1, validTimestamp(-5000), 51))
  );
  // Reject empty chunk payload
  await assertFails(
    aliceDb
      .collection('users')
      .doc(ALICE_UID)
      .collection('gameData')
      .doc('progress')
      .collection('pokedexChunks')
      .doc('0')
      .set({ ...validDataChunk(ALICE_UID, 0, 1), dataJson: '' })
  );
  // Reject extra field
  await assertFails(
    aliceDb
      .collection('users')
      .doc(ALICE_UID)
      .collection('gameData')
      .doc('inventory')
      .set({ ...validInventory(ALICE_UID), cheatFlag: true })
  );
  // Reject unknown document path
  await assertFails(
    aliceDb
      .collection('users')
      .doc(ALICE_UID)
      .collection('gameData')
      .doc('unknownDoc')
      .set({ foo: 'bar' })
  );
});

const CHARLIE_UID = 'charlie_intruder_789';

function validPvpRoom(hostUid = ALICE_UID, ts = validTimestamp(-5000)) {
  return {
    hostUid,
    hostName: 'Ashwin',
    guestUid: '',
    guestName: '',
    memberUids: [hostUid],
    status: 'WAITING',
    turnNumber: 1,
    hostTeamJson: '[{"speciesId":25,"name":"Pikachu","level":15,"currentHp":42,"maxHp":42}]',
    guestTeamJson: '',
    hostActiveIndex: 0,
    guestActiveIndex: 0,
    hostAction: '',
    guestAction: '',
    hostNeedsSwitch: false,
    guestNeedsSwitch: false,
    winnerUid: '',
    battleLog: 'Waiting for opponent to join...',
    lastTurnSummaryJson: '',
    createdAt: ts,
    updatedAt: ts,
  };
}

test('6. PvP battles: unauthenticated access and collection listing are denied', async () => {
  const anonDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const roomRef = aliceDb.collection('pvpBattles').doc('PKR29X');

  // Signed-in collision/lookup check on non-existent room must succeed (exists === false)
  const missingSnap = await assertSucceeds(roomRef.get());
  assert.equal(missingSnap.exists, false);
  // Unauthenticated lookup on non-existent room is still denied
  await assertFails(anonDb.collection('pvpBattles').doc('PKR29X').get());

  await assertSucceeds(roomRef.set(validPvpRoom(ALICE_UID)));
  await assertFails(anonDb.collection('pvpBattles').doc('PKR29X').get());
  await assertFails(anonDb.collection('pvpBattles').doc('PKR29X').set(validPvpRoom(ALICE_UID)));
  await assertFails(aliceDb.collection('pvpBattles').get());
  // Invalid room code formats denied
  await assertFails(aliceDb.collection('pvpBattles').doc('abc123').set(validPvpRoom(ALICE_UID)));
  await assertFails(aliceDb.collection('pvpBattles').doc('SHORT').set(validPvpRoom(ALICE_UID)));
  await assertFails(aliceDb.collection('pvpBattles').doc('PKR01X').set(validPvpRoom(ALICE_UID)));
});

test('7. PvP battles: host create, guest join, non-member privacy, and anti-cheat restrictions', async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const code = 'K7M4NP';
  const createdTs = validTimestamp(-8000);
  const joinTs = validTimestamp(-5000);

  // Host creates WAITING room
  await assertSucceeds(
    aliceDb.collection('pvpBattles').doc(code).set(validPvpRoom(ALICE_UID, createdTs))
  );

  // Another signed-in user can read WAITING room to join
  await assertSucceeds(bobDb.collection('pvpBattles').doc(code).get());
  await assertSucceeds(charlieDb.collection('pvpBattles').doc(code).get());

  // Host cannot join own room as guest
  await assertFails(
    aliceDb.collection('pvpBattles').doc(code).update({
      guestUid: ALICE_UID,
      guestName: 'Ashwin',
      memberUids: [ALICE_UID, ALICE_UID],
      status: 'ACTIVE',
      guestTeamJson: '[{"speciesId":4,"name":"Charmander"}]',
      guestActiveIndex: 0,
      battleLog: 'Self join',
      updatedAt: joinTs,
    })
  );

  // Guest joins atomically (WAITING -> ACTIVE)
  await assertSucceeds(
    bobDb.collection('pvpBattles').doc(code).update({
      guestUid: BOB_UID,
      guestName: 'Misty',
      memberUids: [ALICE_UID, BOB_UID],
      status: 'ACTIVE',
      guestTeamJson: '[{"speciesId":7,"name":"Squirtle","level":15,"currentHp":44,"maxHp":44}]',
      guestActiveIndex: 0,
      battleLog: 'Misty joined the battle!',
      updatedAt: joinTs,
    })
  );

  // Once ACTIVE, non-member Charlie is denied get()
  await assertFails(charlieDb.collection('pvpBattles').doc(code).get());

  // Guest can submit own guestAction
  await assertSucceeds(
    bobDb.collection('pvpBattles').doc(code).update({
      guestAction: 'MOVE:0',
      updatedAt: validTimestamp(-4000),
    })
  );

  // Guest CANNOT overwrite host team, hostAction, or spoof winnerUid as self
  await assertFails(
    bobDb.collection('pvpBattles').doc(code).update({
      hostTeamJson: '[{"speciesId":25,"currentHp":0}]',
      updatedAt: validTimestamp(-3500),
    })
  );
  await assertFails(
    bobDb.collection('pvpBattles').doc(code).update({
      hostAction: 'SWITCH:1',
      updatedAt: validTimestamp(-3500),
    })
  );
  await assertFails(
    bobDb.collection('pvpBattles').doc(code).update({
      status: 'FINISHED',
      winnerUid: BOB_UID,
      battleLog: 'Hacked win!',
      updatedAt: validTimestamp(-3500),
    })
  );

  // Host resolves turn 1 -> turn 2
  await assertSucceeds(
    aliceDb.collection('pvpBattles').doc(code).update({
      turnNumber: 2,
      hostAction: '',
      guestAction: '',
      hostTeamJson: '[{"speciesId":25,"name":"Pikachu","level":15,"currentHp":30,"maxHp":42}]',
      guestTeamJson: '[{"speciesId":7,"name":"Squirtle","level":15,"currentHp":24,"maxHp":44}]',
      guestNeedsSwitch: true,
      battleLog: 'Pikachu used Thunderbolt!',
      lastTurnSummaryJson: '{"turn":1,"damageToGuest":20,"damageToHost":12}',
      updatedAt: validTimestamp(-3000),
    })
  );

  // Guest completes forced switch
  await assertSucceeds(
    bobDb.collection('pvpBattles').doc(code).update({
      guestActiveIndex: 1,
      guestNeedsSwitch: false,
      battleLog: 'Misty sent out Staryu!',
      updatedAt: validTimestamp(-2000),
    })
  );

  // Guest can forfeit (winnerUid MUST be hostUid)
  await assertSucceeds(
    bobDb.collection('pvpBattles').doc(code).update({
      status: 'FINISHED',
      winnerUid: ALICE_UID,
      battleLog: 'Misty forfeited the match.',
      updatedAt: validTimestamp(-1000),
    })
  );

  // Non-host cannot delete; host can delete FINISHED room
  await assertFails(bobDb.collection('pvpBattles').doc(code).delete());
  await assertSucceeds(aliceDb.collection('pvpBattles').doc(code).delete());
});

