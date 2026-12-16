import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';
import { createRequire } from 'node:module';
import { setTimeout as pause } from 'node:timers/promises';
import { initializeApp, deleteApp } from 'firebase/app';
import { connectAuthEmulator, getAuth, signInWithEmailAndPassword, getIdTokenResult, inMemoryPersistence, setPersistence } from 'firebase/auth';
import {
  getFirestore, connectFirestoreEmulator, doc, collection, getDocFromServer, getDocsFromServer,
  setDoc, updateDoc, deleteDoc, query, where, serverTimestamp, setLogLevel,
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

async function register(uid, initializeRole = true) {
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
  if (initializeRole) await setDoc(profile, { role: 'user', displayName: uid }, { merge: true });
  if (!(await getDocFromServer(profile)).get('followEpoch')) {
    await updateDoc(profile, { followEpoch: serverTimestamp() });
  }
  const epoch = (await getDocFromServer(profile)).get('followEpoch');
  return { uid, db, generation, epoch, user };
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

  it('provisions an existing account once without inheriting legacy admin privileges', async () => {
    const { uid, db, generation, user } = await register('existing');
    const profile = store.doc('users/' + uid);
    const item = 'azkar/test/items/existing';
    const grant = store.doc('adminGrants/' + uid);
    await profile.update({ role: 'admin', legacyMarker: 'kept' });
    await store.doc('followAuth/' + uid).delete();
    await store.doc('followScopes/' + uid).delete();
    await auth.setCustomUserClaims(uid, { other: true });
    await handlers.provisionExisting(uid);
    const claims = (await auth.getUser(uid)).customClaims;
    assert.equal(claims.other, true);
    const next = claims.m07Generation;
    assert.ok(next && next !== generation);
    await handlers.provisionExisting(uid);
    assert.equal((await store.doc('followAuth/' + uid).get()).get('generation'), next);
    assert.equal((await profile.get()).get('legacyMarker'), 'kept');
    assert.equal((await grant.get()).exists, false);
    await getIdTokenResult(user, true);
    await assertFails(setDoc(doc(db, item), { n: 1 }));
    await grant.set({ generation: next });
    await assertSucceeds(setDoc(doc(db, item), { n: 2 }));
    await auth.deleteUser(uid);
    await waitFor('admin grant removed', async () => !(await grant.get()).exists);
    const replacement = await register(uid, false);
    assert.equal((await profile.get()).get('role'), 'admin');
    await assertFails(setDoc(doc(replacement.db, item), { n: 3 }));
    await assertFails(setDoc(doc(db, item), { n: 4 }));
  });

  it('blocks the current session and both follow directions before deleting Auth', async () => {
    const account = await register('retiring');
    const peer = await register('remaining');
    const { uid, db, generation } = account;
    const incoming = await request(peer, account, true);
    const outgoing = await request(account, peer, false);
    await updateDoc(doc(db, incoming), { status: 'active', worshipApproved: true });
    await updateDoc(doc(peer.db, outgoing), { status: 'active' });
    const own = 'users/' + uid;
    const child = own + '/children/x';
    const item = 'azkar/test/items/example';
    const grant = store.doc('adminGrants/' + uid);
    await store.doc(own).update({ role: 'admin' });
    await grant.set({ generation });
    await setDoc(doc(db, item), { n: 1 });
    await setDoc(doc(db, child), { displayName: 'test', birthYear: 2020, ownerGeneration: generation });
    const progress = a => 'users/' + a.uid + '/progress/p';
    for (const a of [account, peer]) {
      await setDoc(doc(a.db, progress(a)), {
        planId: 'p', ayahIndex: 1, mastered: true, ownerGeneration: a.generation,
      });
    }
    await assertSucceeds(getDocFromServer(doc(peer.db, progress(account))));
    await assertSucceeds(getDocFromServer(doc(db, progress(peer))));
    await assert.rejects(handlers.deleteAccount(uid, 'wrong'), /Identity mismatch/);
    await assertSucceeds(getDocFromServer(doc(db, child)));
    const original = await auth.getUser(uid);
    await handlers.prepareDeletion(uid, generation);
    await assert.rejects(handlers.provisionExisting(uid), /Account blocked/);
    // Simulate an interrupted deletion while the Auth identity is still live.
    assert.equal((await auth.getUser(uid)).uid, uid);
    await handlers.bindFollowIdentity.run(original, { eventId: 'delayed' });
    assert.equal((await store.doc(own).get()).get('role'), 'user');
    for (const name of ['followAuth', 'adminGrants', 'followScopes']) {
      assert.equal((await store.doc(name + '/' + uid).get()).exists, false);
    }
    await assertFails(setDoc(doc(db, item), { n: 2 }));
    await assertFails(updateDoc(doc(db, own), { displayName: 'changed' }));
    await assertFails(deleteDoc(doc(db, own)));
    await assertFails(deleteDoc(doc(db, 'accountBlocks/' + uid)));
    await assertFails(getDocFromServer(doc(db, child)));
    await assertFails(getDocFromServer(doc(db, progress(peer))));
    await assertFails(getDocFromServer(doc(peer.db, progress(account))));
    await assertSucceeds(getDocFromServer(doc(peer.db, progress(peer))));
    await handlers.deleteAccount(uid, generation);
    await assert.rejects(auth.getUser(uid), { code: 'auth/user-not-found' });
    await handlers.deleteAccount(uid, generation);
    const replacement = await auth.createUser({ uid });
    await handlers.bindFollowIdentity.run(replacement, { eventId: 'reused' });
    await assert.rejects(handlers.deleteAccount(uid, generation), /Identity changed/);
    assert.equal((await auth.getUser(uid)).customClaims?.m07Generation, undefined);
    assert.equal((await store.doc(child).get()).exists, true);
  });

  for (const side of ['follower', 'owner']) {
    it('reusing the ' + side + ' UID keeps the old grants inaccessible', async () => {
      let from = await register('from-' + side);
      let to = await register('to-' + side);
      const root = 'users/' + to.uid;
      let progress = root + '/progress/a';
      const log = root + '/worshipLog/a';
      const samples = {
        progress: { planId: 'a', ayahIndex: 1, mastered: true },
        worshipLog: { day: 10, done: true, kind: 'reading' },
        children: { displayName: 'test', birthYear: 2020 },
        plans: { unit: 'page', dose: 1, weekMask: 127, juz: 1 },
        settings: { hijriOffset: 0, reminders: true },
      };
      const scope = 'followScopes/' + to.uid;
      const list = (db, name, generation) => getDocsFromServer(query(
        collection(db, root + '/' + name), where('ownerGeneration', '==', generation)));
      for (const [name, data] of Object.entries(samples)) {
        await setDoc(doc(to.db, root + '/' + name + '/a'), { ...data, ownerGeneration: to.generation });
      }
      await assertFails(getDocFromServer(doc(from.db, scope)));
      await assertFails(setDoc(doc(from.db, scope), { generation: 'fake' }));
      const old = await request(from, to, true);
      await updateDoc(doc(to.db, old), { status: 'active', worshipApproved: true });
      assert.equal((await getDocFromServer(doc(from.db, scope))).get('generation'), to.generation);
      await assertFails(list(from.db, 'children', to.generation));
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
      await assertFails(getDocFromServer(doc(from.db, scope)));
      assert.notEqual(old, fresh);
      await assertFails(getDocFromServer(doc(from.db, progress)));
      await updateDoc(doc(to.db, fresh), { status: 'active' });
      const key = (await getDocFromServer(doc(from.db, scope))).get('generation');
      assert.equal(key, to.generation);
      if (side === 'owner') {
        for (const [name, data] of Object.entries(samples)) {
          const path = root + '/' + name + '/a';
          const oldRef = doc(to.db, path);
          const row = { ...data, ownerGeneration: key };
          await assertFails(getDocFromServer(oldRef));
          await assertFails(getDocFromServer(doc(previous.db, path)));
          await assertFails(getDocFromServer(doc(from.db, path)));
          await assertFails(list(to.db, name, previous.generation));
          await assertFails(list(from.db, name, previous.generation));
          await assertFails(setDoc(oldRef, row));
          await assertFails(deleteDoc(oldRef));
          await assertFails(updateDoc(oldRef, { ownerGeneration: key }));
          await setDoc(doc(to.db, root + '/' + name + '/b'), row);
          assert.deepEqual((await list(to.db, name, key)).docs.map(d => d.id), ['b']);
          assert.equal((await store.doc(path).get()).get('ownerGeneration'), previous.generation);
        }
        progress = root + '/progress/b';
        assert.deepEqual((await list(from.db, 'progress', key)).docs.map(d => d.id), ['b']);
        await assertFails(list(from.db, 'worshipLog', key));
        await assertFails(list(from.db, 'children', key));
        await assertFails(getDocFromServer(doc(previous.db, progress)));
      }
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
