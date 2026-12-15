import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';
import { createRequire } from 'node:module';
import { setTimeout as pause } from 'node:timers/promises';
import { initializeApp, deleteApp } from 'firebase/app';
import { connectAuthEmulator, getAuth, signInWithEmailAndPassword, getIdTokenResult, inMemoryPersistence, setPersistence } from 'firebase/auth';
import {
  getFirestore, connectFirestoreEmulator, doc, collection, getDocFromServer, getDocsFromServer,
  setDoc, updateDoc, serverTimestamp, setLogLevel,
} from 'firebase/firestore';
import { assertFails, assertSucceeds } from '@firebase/rules-unit-testing';

const projectId = 'demo-mahyay-rules';
assert.equal(process.env.GCLOUD_PROJECT, projectId);
assert.equal(process.env.FIRESTORE_EMULATOR_HOST, '127.0.0.1:8080');
assert.equal(process.env.FIREBASE_AUTH_EMULATOR_HOST, '127.0.0.1:9099');
const require = createRequire(new URL('../functions/package.json', import.meta.url));
const admin = require('firebase-admin');
const app = admin.initializeApp({ projectId });
const handlers = require('./index.cjs');
const auth = app.auth();
const store = app.firestore();
const clients = [];
const epochKey = t => Math.floor(t.toMillis()) + '_' + t.nanoseconds;

async function waitFor(label, test) {
  for (let i = 0; i < 100; i++) {
    if (await test()) return;
    await pause(200);
  }
  throw new Error('Timed out: ' + label);
}

async function register(uid) {
  const email = uid + '@example.test';
  const password = randomUUID();
  await auth.createUser({ uid, email, password });
  const client = initializeApp({ projectId, apiKey: 'demo-local-only' }, randomUUID());
  clients.push(client);
  const login = getAuth(client);
  connectAuthEmulator(login, 'http://127.0.0.1:9099', { disableWarnings: true });
  await setPersistence(login, inMemoryPersistence);
  const db = getFirestore(client);
  connectFirestoreEmulator(db, '127.0.0.1', 8080);
  const { user } = await signInWithEmailAndPassword(login, email, password);
  await waitFor('Auth creation binding', async () => {
    const token = (await auth.getUser(uid)).customClaims?.m07Generation;
    return token && token === (await store.doc('followAuth/' + uid).get()).get('generation');
  });
  const generation = (await getIdTokenResult(user, true)).claims.m07Generation;
  assert.ok(generation);
  const profile = doc(db, 'users', uid);
  await setDoc(profile, { role: 'user', displayName: uid }, { merge: true });
  if (!(await getDocFromServer(profile)).get('followEpoch')) {
    await updateDoc(profile, { followEpoch: serverTimestamp() });
  }
  const epoch = (await getDocFromServer(profile)).get('followEpoch');
  return { uid, db, generation, epoch };
}

async function request(from, to, wide) {
  const path = 'followLinks/' + [from.uid, to.uid, epochKey(from.epoch), epochKey(to.epoch)].join('~');
  await setDoc(doc(from.db, path), {
    followerUid: from.uid, followedUid: to.uid, followerEpoch: from.epoch, followedEpoch: to.epoch,
    scope: wide ? 'progress+worshipLog' : 'progress', status: 'pending', worshipApproved: false,
  });
  return path;
}

describe('M07 Auth lifecycle with real emulator tokens', function () {
  before(() => setLogLevel('error'));
  after(async () => {
    await Promise.all(clients.map(client => deleteApp(client)));
    await app.delete();
  });

  for (const side of ['follower', 'owner']) {
    it('reusing the ' + side + ' UID keeps the old grants inaccessible', async () => {
      let from = await register('from-' + side);
      let to = await register('to-' + side);
      const root = 'users/' + to.uid;
      const progress = root + '/progress/a';
      const log = root + '/worshipLog/a';
      await setDoc(doc(to.db, progress), { planId: 'a', ayahIndex: 1, mastered: true });
      await setDoc(doc(to.db, log), { day: 10, done: true, kind: 'reading' });
      const old = await request(from, to, true);
      await updateDoc(doc(to.db, old), { status: 'active', worshipApproved: true });
      for (const path of [progress, log]) await assertSucceeds(getDocFromServer(doc(from.db, path)));

      const previous = side === 'owner' ? to : from;
      const deletedUser = await auth.getUser(previous.uid);
      const profile = store.doc('users/' + previous.uid);
      await profile.update({ legacyMarker: 'retained' });
      await auth.deleteUser(previous.uid);
      await waitFor('Auth deletion invalidation', async () =>
        !(await store.doc('followAuth/' + previous.uid).get()).exists);
      assert.equal((await profile.get()).get('legacyMarker'), 'retained');
      await assertFails(getDocFromServer(doc(from.db, progress)));
      await assertFails(getDocsFromServer(collection(from.db, root + '/worshipLog')));

      const replacement = await register(previous.uid);
      assert.equal((await profile.get()).get('legacyMarker'), 'retained');
      assert.notEqual(previous.generation, replacement.generation);
      assert.ok(!previous.epoch.isEqual(replacement.epoch));
      assert.equal((await store.doc(old).get()).get('status'), 'active');
      await assertFails(getDocFromServer(doc(replacement.db, old)));
      await assertFails(getDocFromServer(doc(previous.db, old)));
      if (side === 'owner') to = replacement;
      else from = replacement;
      for (const path of [progress, log]) await assertFails(getDocFromServer(doc(from.db, path)));

      const fresh = await request(from, to, false);
      assert.notEqual(old, fresh);
      await assertFails(getDocFromServer(doc(from.db, progress)));
      await updateDoc(doc(to.db, fresh), { status: 'active' });
      await assertSucceeds(getDocFromServer(doc(from.db, progress)));
      // Redeliver old events after the replacement has already accepted a fresh request.
      await handlers.unbindFollowIdentity.run(deletedUser, { eventId: 'late-delete' });
      await handlers.bindFollowIdentity.run(deletedUser, { eventId: 'late-create' });
      assert.equal((await store.doc('followAuth/' + previous.uid).get()).get('generation'), replacement.generation);
      await assertSucceeds(getDocFromServer(doc(from.db, progress)));
      await assertFails(getDocFromServer(doc(from.db, log)));
      await assertFails(getDocFromServer(doc(previous.db, fresh)));
    });
  }
});
