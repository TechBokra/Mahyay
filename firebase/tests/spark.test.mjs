import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { randomUUID } from 'node:crypto';
import { initializeTestEnvironment, assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { initializeApp, deleteApp } from 'firebase/app';
import { getAuth, connectAuthEmulator, createUserWithEmailAndPassword, deleteUser } from 'firebase/auth';
import {
  doc, collection, query, where, getDocsFromServer, getDocFromServer, setDoc, updateDoc,
  deleteDoc, deleteField, writeBatch, setLogLevel, getFirestore, connectFirestoreEmulator,
} from 'firebase/firestore';

const projectId = 'demo-mahyay-rules';
const rules = readFileSync(new URL('../firestore.v2.rules', import.meta.url), 'utf8');
const rows = {
  plans: { unit: 'page', dose: 604, weekMask: 127, juz: 0 },
  progress: { planId: 'p', ayahIndex: 6236, mastered: true },
  worshipLog: { kind: 'fasting', day: 20000, done: false },
  settings: { hijriOffset: -1, reminders: true },
};
const updates = {
  plans: { unit: 'ayah', dose: 6236, juz: 30, weekMask: 1 },
  progress: { mastered: false, ayahIndex: 1, planId: 'س'.repeat(32) },
  worshipLog: { done: true, day: 3652058, kind: 'reading' },
  settings: { hijriOffset: 1 },
};
const invalid = {
  plans: [{ dose: 605 }, { unit: 'ayah', dose: 6237 }, { dose: 0 }, { dose: 1.5 },
    { weekMask: 128 }, { weekMask: 0 }, { juz: 31 }, { juz: -1 }, { unit: 'x' }],
  progress: [{ planId: 'س'.repeat(33) }, { planId: '' }, { ayahIndex: 6237 }, { ayahIndex: 0 }, { mastered: 1 }],
  worshipLog: [{ kind: 'x' }, { day: -1 }, { day: 3652059 }, { done: 'true' }],
  settings: [{ hijriOffset: 2 }, { hijriOffset: -2 }, { reminders: [] }],
};
const pair = 'followLinks/bob~alice';
const basic = { follower: 'alice', followee: 'bob', scope: 'progress', status: 'pending' };
const broad = { ...basic, scope: 'progress+worshipLog' };
const path = (name, id = 'p') => 'users/bob/' + name + '/' + id;
const read = (db, key) => getDocFromServer(doc(db, key));
const list = (db, name) => getDocsFromServer(collection(db, 'users/bob/' + name));
const change = (db, status) => updateDoc(doc(db, pair), { status });

describe('M07 Spark', () => {
  let env, owner, follower, other, guest, phone, admin;
  const client = (uid, provider = 'password') => env.authenticatedContext(uid, {
    firebase: { sign_in_provider: provider, identities: {} },
  }).firestore();
  before(() => {
    assert.equal(process.env.FIRESTORE_EMULATOR_HOST, '127.0.0.1:8080');
    setLogLevel('error');
  });
  before(async () => {
    env = await initializeTestEnvironment({ projectId, firestore: { host: '127.0.0.1', port: 8080, rules } });
    owner = client('bob');
    follower = client('alice', 'google.com');
    other = client('carol');
    admin = client('admin');
    phone = client('bob', 'phone');
    guest = env.unauthenticatedContext().firestore();
  });
  after(async () => { await env?.cleanup(); });
  beforeEach(async () => {
    await env.clearFirestore();
    await env.withSecurityRulesDisabled(async ctx => {
      const db = ctx.firestore();
      const batch = writeBatch(db);
      for (const uid of ['bob', 'alice', 'carol', 'admin']) {
        batch.set(doc(db, 'users', uid), { role: uid === 'admin' ? 'admin' : 'user' });
      }
      for (const [name, row] of Object.entries(rows)) batch.set(doc(db, path(name)), row);
      await batch.commit();
    });
  });

  it('preserves all r2 rules verbatim outside the Spark block', () => {
    const r2 = readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8');
    assert.equal(rules.replaceAll('\r\n', '\n').replace(/    \/\/ M07 Spark [^]*?    \/\/ End M07 Spark\n\n/, ''),
      r2.replaceAll('\r\n', '\n'));
  });

  for (const [name, row] of Object.entries(rows)) {
    it(name + ': owner CRUD, no access without a link, no legacy admin override', async () => {
      const key = path(name, 'a'.repeat(64));
      await assertSucceeds(setDoc(doc(owner, key), row));
      await assertSucceeds(updateDoc(doc(owner, key), updates[name]));
      await assertSucceeds(read(client('bob', 'google.com'), key));
      assert.equal((await list(owner, name)).size, 2);
      for (const db of [follower, guest, admin, phone, client('bob', 'apple.com')]) {
        await assertFails(read(db, key));
        await assertFails(list(db, name));
        await assertFails(setDoc(doc(db, path(name, 'new')), row));
        await assertFails(updateDoc(doc(db, key), updates[name]));
        await assertFails(deleteDoc(doc(db, key)));
      }
      await assertSucceeds(deleteDoc(doc(owner, key)));
    });
    it(name + ': exact shape, bytes, types and limits on create and update', async () => {
      await assertFails(setDoc(doc(owner, path(name, 'a'.repeat(65))), row));
      for (const field of Object.keys(row)) {
        const partial = { ...row };
        delete partial[field];
        await assertFails(setDoc(doc(owner, path(name, 'new')), partial));
        await assertFails(updateDoc(doc(owner, path(name)), { [field]: deleteField() }));
      }
      for (const bad of [{ role: 'admin' }, ...invalid[name]]) {
        await assertFails(setDoc(doc(owner, path(name, 'bad')), { ...row, ...bad }));
        await assertFails(updateDoc(doc(owner, path(name)), bad));
      }
    });
  }

  it('rejects impersonation, malformed keys, unsupported scope and direct activation', async () => {
    for (const db of [guest, owner, other, client('alice', 'phone')]) {
      await assertFails(setDoc(doc(db, pair), basic));
    }
    for (const bad of [{ status: 'active' }, { status: 'revoked' }, { scope: 'all' },
      { role: 'admin' }, { follower: 'bob' }, { followee: 'carol' }]) {
      await assertFails(setDoc(doc(follower, pair), { ...basic, ...bad }));
    }
    for (const uid of ['alice', 'missing', 'a~b', 'x'.repeat(129)]) {
      await assertFails(setDoc(doc(follower, 'followLinks/' + uid + '~alice'), { ...basic, followee: uid }));
    }
    await assertFails(setDoc(doc(follower, 'followLinks/other'), basic));
    await assertFails(setDoc(doc(follower, pair), { follower: 'alice', followee: 'bob', status: 'pending' }));
    await assertFails(setDoc(doc(owner, path('children')), { displayName: 'test' }));
    await assertFails(read(owner, path('children')));
    await assertFails(updateDoc(doc(owner, 'users/bob'), { role: 'admin' }));
  });

  it('only participants can query requests and only the followee accepts without changing scope', async () => {
    await setDoc(doc(follower, pair), basic);
    for (const [db, field, uid] of [[owner, 'followee', 'bob'], [follower, 'follower', 'alice']]) {
      await assertSucceeds(read(db, pair));
      await assertSucceeds(getDocsFromServer(query(collection(db, 'followLinks'), where(field, '==', uid))));
      await assertFails(getDocsFromServer(collection(db, 'followLinks')));
      await assertFails(updateDoc(doc(db, pair), { status: 'active', scope: broad.scope }));
      await assertFails(updateDoc(doc(db, pair), { followee: 'carol' }));
      await assertFails(updateDoc(doc(db, pair), { extra: 1 }));
    }
    for (const db of [other, guest, admin, phone]) {
      await assertFails(read(db, pair));
      await assertFails(change(db, 'active'));
      await assertFails(change(db, 'revoked'));
    }
    await assertFails(change(follower, 'active'));
    await assertFails(read(follower, path('progress')));
    await assertFails(list(follower, 'worshipLog'));
    await assertSucceeds(change(owner, 'active'));
    await assertSucceeds(list(follower, 'progress'));
    await assertFails(read(follower, path('worshipLog')));
    await assertFails(list(follower, 'worshipLog'));
    await assertFails(change(owner, 'pending'));
    await assertFails(updateDoc(doc(follower, pair), { scope: broad.scope }));
    await assertFails(updateDoc(doc(owner, pair), { scope: broad.scope }));
  });

  for (const side of ['owner', 'follower']) {
    for (const active of [false, true]) {
      it(side + ' revokes ' + (active ? 'active' : 'pending') + ' without replay', async () => {
        await setDoc(doc(follower, pair), broad);
        if (active) {
          await change(owner, 'active');
          for (const name of ['progress', 'worshipLog']) {
            await assertSucceeds(read(follower, path(name)));
            await assertSucceeds(list(follower, name));
            await assertFails(read(other, path(name)));
            await assertFails(updateDoc(doc(follower, path(name)), updates[name]));
            await assertFails(deleteDoc(doc(follower, path(name))));
          }
          for (const name of ['plans', 'settings']) await assertFails(read(follower, path(name)));
        }
        await assertSucceeds(change(side === 'owner' ? owner : follower, 'revoked'));
        for (const name of ['progress', 'worshipLog']) {
          await assertFails(read(follower, path(name)));
          await assertFails(list(follower, name));
        }
        for (const db of [owner, follower]) {
          await assertFails(deleteDoc(doc(db, pair)));
          await assertFails(change(db, 'active'));
        }
        await assertFails(setDoc(doc(follower, pair), basic));
      });
    }
  }

  it('access is directional, including when two requests have different scopes', async () => {
    const reverse = 'followLinks/alice~bob';
    const theirs = 'users/alice/worshipLog/p';
    await setDoc(doc(follower, theirs), rows.worshipLog);
    await setDoc(doc(follower, pair), basic);
    await change(owner, 'active');
    await assertFails(read(owner, theirs));
    await setDoc(doc(owner, reverse), { ...broad, follower: 'bob', followee: 'alice' });
    await assertFails(read(owner, theirs));
    await updateDoc(doc(follower, reverse), { status: 'active' });
    await assertSucceeds(read(owner, theirs));
    await assertFails(read(follower, path('worshipLog')));
    await change(owner, 'revoked');
    await assertFails(read(follower, path('progress')));
    await assertSucceeds(read(owner, theirs));
  });

  it('rejects creation with a departing follower in the same batch', async () => {
    const batch = writeBatch(follower);
    batch.set(doc(follower, pair), basic);
    batch.delete(doc(follower, 'users/alice'));
    await assertFails(batch.commit());
  });

  it('rejects acceptance with profile deletion in the same batch', async () => {
    await setDoc(doc(follower, pair), basic);
    const batch = writeBatch(owner);
    batch.update(doc(owner, pair), { status: 'active' });
    batch.delete(doc(owner, 'users/bob'));
    await assertFails(batch.commit());
  });

  it('interrupting cleanup after revocation leaves remaining rows private', async () => {
    await setDoc(doc(follower, pair), broad);
    await change(owner, 'active');
    await change(owner, 'revoked');
    await deleteDoc(doc(owner, path('plans')));
    await assertFails(read(follower, path('progress')));
    await assertSucceeds(read(owner, path('progress')));
    await deleteDoc(doc(owner, 'users/bob'));
    await assertFails(read(follower, path('worshipLog')));
  });

  for (const uid of ['alice', 'bob']) {
    it('revocation survives restoration of the missing profile for ' + uid, async () => {
      const departing = uid === 'alice' ? follower : owner;
      const remaining = uid === 'alice' ? owner : follower;
      await setDoc(doc(follower, pair), broad);
      await change(owner, 'active');
      await assertSucceeds(list(follower, 'progress'));
      await deleteDoc(doc(departing, 'users', uid));
      await assertFails(list(follower, 'progress'));
      await assertFails(read(follower, path('worshipLog')));
      await assertSucceeds(change(remaining, 'revoked'));
      await setDoc(doc(departing, 'users', uid), { role: 'user' });
      await assertFails(list(follower, 'progress'));
      await assertFails(read(follower, path('worshipLog')));
      await assertFails(change(owner, 'active'));
    });
  }

  it('documents the UID boundary: a different UID is denied, an identical trusted UID is the owner', async () => {
    await deleteDoc(doc(owner, 'users/bob'));
    await assertFails(read(client('new-bob'), path('settings')));
    // Simulated identity only. A regular sign-up cannot request this UID.
    await assertSucceeds(read(client('bob'), path('settings')));
  });

  it('email re-registration has a different UID and cannot read a leftover row', async () => {
    assert.equal(process.env.FIREBASE_AUTH_EMULATOR_HOST, '127.0.0.1:9099');
    const app = initializeApp({ projectId, apiKey: 'demo-only' }, randomUUID());
    try {
      const auth = getAuth(app);
      connectAuthEmulator(auth, 'http://127.0.0.1:9099', { disableWarnings: true });
      const db = getFirestore(app);
      connectFirestoreEmulator(db, '127.0.0.1', 8080);
      const email = randomUUID() + '@example.test';
      const password = randomUUID();
      const { user } = await createUserWithEmailAndPassword(auth, email, password);
      const old = Object.keys(rows).map(name => doc(db, 'users', user.uid, name, 's'));
      for (const ref of old) await setDoc(ref, rows[ref.parent.id]);
      await deleteUser(user);
      const replacement = await createUserWithEmailAndPassword(auth, email, password);
      assert.notEqual(replacement.user.uid, user.uid);
      for (const ref of old) {
        await assertFails(getDocFromServer(ref));
        await assertFails(getDocsFromServer(ref.parent));
        await assertFails(setDoc(ref, rows[ref.parent.id]));
        await assertFails(deleteDoc(ref));
      }
    } finally {
      await deleteApp(app);
    }
  });
});
