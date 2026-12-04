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
