import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { initializeTestEnvironment, assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import {
  doc, collection, query, where, getDocsFromServer, getDocFromServer, setDoc,
  updateDoc, deleteDoc, deleteField, writeBatch, setLogLevel, serverTimestamp, Timestamp,
} from 'firebase/firestore';

const projectId = 'demo-mahyay-rules';
const rules = readFileSync(new URL('../firestore.v2.rules', import.meta.url), 'utf8');
const owner = 'bob', follower = 'alice', stranger = 'carol';
const epochKey = t => Math.floor(t.toMillis()) + '_' + t.nanoseconds;
const linkPath = d => 'followLinks/' + [d.followerUid, d.followedUid,
  epochKey(d.followerEpoch), epochKey(d.followedEpoch)].join('~');
const basic = {
  followerUid: follower, followedUid: owner, scope: 'progress',
  followerEpoch: new Timestamp(1700000000, 123000000),
  followedEpoch: new Timestamp(1700000001, 456000000),
  status: 'pending', worshipApproved: false,
};
const pair = linkPath(basic);
const broad = { ...basic, scope: 'progress+worshipLog' };
const rows = {
  plans: { unit: 'page', dose: 604, weekMask: 127, juz: 0 },
  progress: { planId: 'p', ayahIndex: 6236, mastered: true },
  worshipLog: { kind: 'fasting', day: 20000, done: false },
  settings: { hijriOffset: -1, reminders: true },
  children: { displayName: 'س'.repeat(40), birthYear: 2020 },
};
for (const data of Object.values(rows)) data.ownerGeneration = 'test-bob';
const updates = {
  plans: { dose: 1 }, progress: { mastered: false }, worshipLog: { done: true },
  settings: { hijriOffset: 1 }, children: { displayName: 'child' },
};
const invalid = {
  plans: [{ dose: 605 }, { dose: 0 }, { dose: 1.5 }, { weekMask: 128 }, { juz: 31 }, { unit: 'x' }],
  progress: [{ planId: 'x'.repeat(65) }, { ayahIndex: 6237 }, { mastered: 1 }],
  worshipLog: [{ kind: 'x' }, { day: -1 }, { done: 'true' }],
  settings: [{ hijriOffset: 2 }, { reminders: [] }],
  children: [{ displayName: 'س'.repeat(41) }, { birthYear: '2020' }, { uid: 'child' }],
};

describe('M07 v2 isolated rules', function () {
  let env, db;
  const path = (name, id = 'p') => 'users/bob/' + name + '/' + id;
  const ref = (uid, name) => doc(db[uid], name);
  const read = (uid, name) => getDocFromServer(ref(uid, name));
  const list = (uid, name) => getDocsFromServer(query(collection(db[uid], 'users/bob/' + name),
    where('ownerGeneration', '==', 'test-bob')));
  const create = (data = basic) => setDoc(ref(follower, pair), data);
  const change = (uid, data) => updateDoc(ref(uid, pair), data);
  const activate = async (wide = false) => {
    await assertSucceeds(create(wide ? broad : basic));
    await assertSucceeds(change(owner, { status: 'active', worshipApproved: wide }));
  };

  before(async () => {
    assert.equal(process.env.FIRESTORE_EMULATOR_HOST, '127.0.0.1:8080');
    setLogLevel('error');
    env = await initializeTestEnvironment({
      projectId,
      firestore: {
        host: '127.0.0.1', port: 8080,
        rules,
      },
    });
    db = Object.fromEntries([owner, follower, stranger, 'admin', 'p', 'alice~bob'].map(uid =>
      [uid, env.authenticatedContext(uid, { m07Generation: 'test-' + uid }).firestore()]));
    db.guest = env.unauthenticatedContext().firestore();
  });
  after(async () => { await env?.cleanup(); });

  beforeEach(async () => {
    await env.clearFirestore();
    await env.withSecurityRulesDisabled(async context => {
      const seed = context.firestore();
      const batch = writeBatch(seed);
      for (const uid of [owner, follower]) {
        batch.set(doc(seed, 'followAuth/' + uid), { generation: 'test-' + uid });
      }
      batch.set(doc(seed, 'users/admin'), { role: 'admin' });
      for (const name of ['followAuth', 'adminGrants']) {
        batch.set(doc(seed, name, 'admin'), { generation: 'test-admin' });
      }
      batch.set(doc(seed, 'followScopes/bob'), { generation: 'test-bob' });
      batch.set(doc(seed, 'users/bob'), { role: 'user', followEpoch: basic.followedEpoch });
      batch.set(doc(seed, 'users/alice'), { role: 'user', followEpoch: basic.followerEpoch });
      for (const [name, data] of Object.entries(rows)) batch.set(doc(seed, path(name)), data);
      await batch.commit();
    });
  });

  it('keeps r2 apart from the items and profile epoch guards', () => {
    const legacy = readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8')
      .replaceAll('\r\n', '\n');
    const oldItems = [
      '    match /{path=**}/items/{itemId} {',
      '      allow read: if true;',
      '      allow write: if isAdmin();',
      '    }',
    ].join('\n');
    assert.ok(legacy.includes(oldItems));
    const restricted = [
      '    match /{path=**}/items/{itemId} {',
      '      // Public collection-group query required by 1.3.1. Direct access is scoped above.',
      '      allow list: if true;',
      '    }',
    ].join('\n');
    const snapshot = rules.replaceAll('\r\n', '\n').split('\n').slice(1).join('\n')
      .replace(/    \/\/ M07 v2 —[^]*?    \/\/ End M07 v2\n/, '');
    const expected = legacy.replace(oldItems, restricted)
      .replace('return request.auth != null;', 'return request.auth != null\n' +
        '        && !exists(/databases/$(database)/documents/accountBlocks/$(request.auth.uid));')
      .replace("== 'admin';", "== 'admin'\n        && activeAdminGrant(request.auth.uid);")
      .replace("allow create: if isAdmin()\n        || (isSelf(userId) && request.resource.data.get('role', 'user') == 'user');",
        "allow create: if (isAdmin()\n        || (isSelf(userId) && request.resource.data.get('role', 'user') == 'user'))\n" +
        "        && (!('followEpoch' in request.resource.data) || initializesEpoch(userId));")
      .replace("allow update: if isAdmin()\n        || (isSelf(userId) && roleUnchangedOrBackfilledToUser());",
        "allow update: if (isAdmin()\n        || (isSelf(userId) && roleUnchangedOrBackfilledToUser()))\n" +
        "        && (!('followEpoch' in changedKeys())\n" +
        "          || (!('followEpoch' in resource.data) && initializesEpoch(userId)));");
    assert.equal(snapshot.trimEnd(), expected.trimEnd());
  });

  it('requires both the admin role and a current server grant, rechecking every request', async () => {
    const target = 'azkar/morning/items/public';
    const grant = 'adminGrants/admin';
    const write = () => setDoc(ref('admin', target), { n: 1 });
    await assertSucceeds(write());
    for (const uid of ['admin', owner, 'guest']) {
      await assertFails(read(uid, grant));
      await assertFails(setDoc(ref(uid, 'adminGrants/bob'), { generation: 'test-bob' }));
      await assertFails(deleteDoc(ref(uid, grant)));
      await assertFails(setDoc(ref(uid, 'accountBlocks/bob'), { generation: 'test-bob' }));
      await assertFails(deleteDoc(ref(uid, 'accountBlocks/bob')));
    }
    await assertSucceeds(updateDoc(ref('admin', 'users/bob'), { role: 'admin' }));
    await assertFails(setDoc(ref(owner, target), { n: 2 }));
    for (const claims of [{}, { m07Generation: 'expired' }]) {
      await assertFails(setDoc(doc(env.authenticatedContext('admin', claims).firestore(), target), { n: 3 }));
    }
    await env.withSecurityRulesDisabled(async ctx => {
      const db = ctx.firestore();
      await updateDoc(doc(db, 'users/admin'), { role: 'user' });
      await assertFails(write());
      await updateDoc(doc(db, 'users/admin'), { role: 'admin' });
      await updateDoc(doc(db, grant), { generation: 'old' });
      await assertFails(write());
      await deleteDoc(doc(db, grant));
      await assertFails(write());
    });
  });

  it('clients cannot read or replace private Auth bindings', async () => {
    for (const uid of [owner, follower, 'admin', 'guest']) {
      await assertFails(read(uid, 'followAuth/bob'));
      await assertFails(setDoc(ref(uid, 'followAuth/bob'), { generation: 'x' }));
      await assertFails(deleteDoc(ref(uid, 'followAuth/bob')));
    }
  });

  it('missing and stale claims fail closed before a replacement binding is ready', async () => {
    await activate(true);
    for (const claims of [{}, { m07Generation: 'stale' }]) {
      const reader = env.authenticatedContext(follower, claims).firestore();
      const writer = env.authenticatedContext(owner, claims).firestore();
      await assertFails(getDocFromServer(doc(reader, pair)));
      await assertFails(getDocFromServer(doc(writer, pair)));
      for (const name of Object.keys(rows)) {
        await assertFails(getDocFromServer(doc(writer, path(name))));
        await assertFails(deleteDoc(doc(writer, path(name))));
        await assertFails(setDoc(doc(writer, path(name, 'new')), rows[name]));
        await assertFails(getDocFromServer(doc(reader, path(name))));
        await assertFails(updateDoc(doc(writer, path(name)), updates[name]));
      }
      await assertSucceeds(setDoc(doc(writer, 'users/bob'), { displayName: 'legacy' }, { merge: true }));
    }
  });

  it('a link requires two profiles and cannot target a child identifier alone', async () => {
    const child = { ...basic, followedUid: 'p' };
    const missing = { ...basic, followerUid: stranger };
    await assertFails(setDoc(ref(follower, linkPath(child)), child));
    await assertFails(setDoc(ref(stranger, linkPath(missing)), missing));
  });

  it('a pending request cannot inherit a pre-filled approval from an invalid record', async () => {
    await env.withSecurityRulesDisabled(async context => {
      await setDoc(doc(context.firestore(), pair), { ...broad, worshipApproved: true });
    });
    await assertFails(change(owner, { status: 'active' }));
    await assertFails(read(follower, path('worshipLog')));
  });

  it('legacy items writes stay in azkar, never under private records', async () => {
    const publicItem = 'azkar/morning/items/public';
    await assertSucceeds(setDoc(ref('admin', publicItem), { n: 1 }));
    await assertSucceeds(read('guest', publicItem));
    for (const name of Object.keys(rows)) {
      for (const uid of ['admin', owner, follower]) {
        await assertFails(setDoc(ref(uid, path(name) + '/items/example'), { n: 1 }));
      }
    }
  });

  it('old unversioned links are inert and cannot be upgraded by a client', async () => {
    const old = 'followLinks/alice~bob';
    const { followerEpoch, followedEpoch, ...legacy } = broad;
    await env.withSecurityRulesDisabled(async context => {
      await setDoc(doc(context.firestore(), old), { ...legacy, status: 'active', worshipApproved: true });
    });
    await assertFails(read(follower, old));
    await assertFails(read(follower, path('progress')));
    await assertFails(read(follower, path('worshipLog')));
    await assertFails(updateDoc(ref(owner, old), { followerEpoch, followedEpoch }));
  });

  it('recreating both profiles with server timestamps keeps the previous pair isolated', async () => {
    await activate(true);
    const next = { ...broad };
    for (const uid of [follower, owner]) {
      const profile = ref(uid, 'users/' + uid);
      await assertSucceeds(deleteDoc(profile));
      await assertSucceeds(setDoc(profile, { role: 'user', followEpoch: serverTimestamp() }));
      const field = uid === owner ? 'followedEpoch' : 'followerEpoch';
      const uidField = uid === owner ? 'followedUid' : 'followerUid';
      next[field] = (await read(uid, 'users/' + uid)).data().followEpoch;
      const links = query(collection(db[uid], 'followLinks'), where(uidField, '==', uid));
      await assertFails(getDocsFromServer(query(links, where(field, '==', basic[field]))));
      assert.equal((await getDocsFromServer(query(links, where(field, '==', next[field])))).size, 0);
    }
    await assertFails(read(follower, path('progress')));
    await assertFails(read(follower, path('worshipLog')));
    const fresh = linkPath(next);
    await assertSucceeds(setDoc(ref(follower, fresh), next));
    await assertFails(change(owner, { status: 'active', worshipApproved: true }));
    await assertFails(read(follower, path('worshipLog')));
    await assertSucceeds(updateDoc(ref(owner, fresh), { status: 'active', worshipApproved: true }));
    await assertSucceeds(read(follower, path('worshipLog')));
  });

  it('legacy sign-in preserves an initialized epoch and does not bypass role checks', async () => {
    await activate();
    await assertFails(updateDoc(ref(owner, 'users/bob'), { followEpoch: serverTimestamp() }));
    await assertFails(setDoc(ref(owner, 'users/bob'), { role: 'user' }));
    await assertSucceeds(setDoc(ref(owner, 'users/bob'), {
      displayName: 'updated', updatedAt: serverTimestamp(), role: 'user',
    }, { merge: true }));
    await assertSucceeds(read(follower, path('progress')));
    await assertFails(setDoc(ref(stranger, 'users/carol'), { role: 'admin', followEpoch: serverTimestamp() }));
  });

  for (const removed of [owner, follower]) {
    const field = removed === owner ? 'followedEpoch' : 'followerEpoch';
    it('a revoked link stays unusable after re-registration: ' + removed, async () => {
      await activate(true);
      await assertSucceeds(change(owner, { status: 'revoked', worshipApproved: false }));
      const profile = ref(removed, 'users/' + removed);
      await assertSucceeds(deleteDoc(profile));
      await assertSucceeds(setDoc(profile, { role: 'user', followEpoch: serverTimestamp() }));
      await assertFails(create(broad));
      await assertFails(change(owner, { status: 'active', worshipApproved: true }));
      await assertFails(list(follower, 'progress'));
      await assertFails(read(follower, path('worshipLog')));
    });

    it('fresh profile needs a separate request and explicit approval: ' + removed, async () => {
      await activate(true);
      const profile = ref(removed, 'users/' + removed);
      await assertSucceeds(deleteDoc(profile));
      await assertFails(setDoc(profile, { role: 'user', followEpoch: basic[field] }));
      await assertSucceeds(setDoc(profile, { role: 'user' }));
      await assertFails(updateDoc(profile, { followEpoch: basic[field] }));
      await assertSucceeds(updateDoc(profile, { followEpoch: serverTimestamp() }));
      const epoch = (await read(removed, 'users/' + removed)).data().followEpoch;
      assert.ok(!epoch.isEqual(basic[field]));
      for (const value of [basic[field], deleteField()]) {
        await assertFails(updateDoc(profile, { followEpoch: value }));
        await assertFails(updateDoc(ref('admin', 'users/' + removed), { followEpoch: value }));
      }
      await assertFails(read(removed, pair));
      await assertFails(change(removed, { status: 'revoked', worshipApproved: false }));
      await assertFails(change(owner, { [field]: epoch }));
      await assertFails(read(follower, path('progress')));
      await assertFails(list(follower, 'worshipLog'));
      const request = { ...basic, [field]: epoch };
      const fresh = linkPath(request);
      assert.notEqual(fresh, pair);
      await assertSucceeds(setDoc(ref(follower, fresh), request));
      await assertFails(read(follower, path('progress')));
      await assertFails(updateDoc(ref(follower, fresh), { status: 'active' }));
      await assertSucceeds(updateDoc(ref(owner, fresh), { status: 'active' }));
      await assertSucceeds(read(follower, path('progress')));
      await assertFails(read(follower, path('worshipLog')));
      await assertSucceeds(updateDoc(ref(owner, fresh), { status: 'revoked' }));
      await assertFails(read(follower, path('progress')));
    });

    it('same UID replacement cannot inherit an active link: ' + removed, async () => {
      await activate(true);
      await assertSucceeds(read(follower, path('progress')));
      await assertSucceeds(read(follower, path('worshipLog')));
      const profile = ref(removed, 'users/' + removed);
      await assertSucceeds(deleteDoc(profile));
      // Reproduce 1.3.1 sign-up and subsequent sign-in using the same UID.
      await assertSucceeds(setDoc(profile, { role: 'user', createdAt: serverTimestamp() }, { merge: true }));
      await assertSucceeds(setDoc(profile, { displayName: 'new', updatedAt: serverTimestamp() }, { merge: true }));
      for (const name of ['progress', 'worshipLog']) {
        await assertFails(read(follower, path(name)));
        await assertFails(list(follower, name));
      }
      await assertFails(read(removed, pair));
    });

    it('same UID replacement cannot accept an old pending request: ' + removed, async () => {
      await assertSucceeds(create());
      const profile = ref(removed, 'users/' + removed);
      await assertSucceeds(deleteDoc(profile));
      await assertSucceeds(setDoc(profile, { role: 'user' }));
      await assertSucceeds(updateDoc(profile, { followEpoch: serverTimestamp() }));
      await assertFails(change(owner, { status: 'active' }));
      await assertFails(read(follower, path('progress')));
    });

    it('stops delegated reads when the profile disappears: ' + removed, async () => {
      await activate(true);
      await assertSucceeds(deleteDoc(ref(removed, 'users/' + removed)));
      for (const name of ['progress', 'worshipLog']) {
        await assertFails(read(follower, path(name)));
        await assertFails(list(follower, name));
      }
      const remaining = removed === owner ? follower : owner;
      await assertSucceeds(change(remaining, { status: 'revoked', worshipApproved: false }));
    });

    it('rejects acceptance after profile removal: ' + removed, async () => {
      await assertSucceeds(create());
      await assertSucceeds(deleteDoc(ref(removed, 'users/' + removed)));
      await assertFails(change(owner, { status: 'active' }));
    });
  }

  it('rechecks the final profile state during an atomic acceptance', async () => {
    await assertSucceeds(create());
    const batch = writeBatch(db[owner]);
    batch.delete(ref(owner, 'users/bob'));
    batch.update(ref(owner, pair), { status: 'active' });
    await assertFails(batch.commit());
    await assertFails(read(follower, path('progress')));
  });

  it('no pending request survives deleting its sender in the creation batch', async () => {
    const batch = writeBatch(db[follower]);
    batch.delete(ref(follower, 'users/alice'));
    batch.set(ref(follower, pair), basic);
    await assertFails(batch.commit());
    assert.ok((await read(follower, 'users/alice')).exists());
  });

  it('an active broad link grants neither child access nor authority over the other party', async () => {
    await activate(true);
    for (const uid of [follower, 'admin', 'p', 'guest']) {
      await assertFails(list(uid, 'children'));
      await assertFails(read(uid, path('children')));
      await assertFails(updateDoc(ref(uid, path('children')), updates.children));
    }
    for (const uid of ['admin', stranger, 'guest']) {
      await assertFails(change(uid, { status: 'revoked', worshipApproved: false }));
      await assertFails(read(uid, path('worshipLog')));
      await assertFails(list(uid, 'progress'));
    }
    await assertFails(change(follower, { status: 'revoked', worshipApproved: true }));
    await assertSucceeds(change(owner, { status: 'revoked', worshipApproved: false }));
    await assertFails(setDoc(ref(follower, pair), broad));
    await assertFails(change(owner, { status: 'active', worshipApproved: true }));
    await assertFails(read(follower, path('worshipLog')));
  });

  it('cannot upgrade either scope during cancellation or after revocation', async () => {
    await activate();
    for (const uid of [owner, follower]) {
      await assertFails(change(uid, { status: 'revoked', scope: broad.scope }));
      await assertFails(change(uid, { worshipApproved: true }));
      await assertFails(change(uid, { status: 'pending' }));
    }
    await assertFails(list(follower, 'children'));
    await assertSucceeds(change(owner, { status: 'revoked' }));
    await assertFails(change(owner, { status: 'active', scope: broad.scope, worshipApproved: true }));
    await assertFails(read(follower, path('progress')));
  });

  it('malformed or misaddressed imported links cannot grant access', async () => {
    for (const override of [{ worshipApproved: false }, { followerUid: stranger },
      { followedUid: stranger }, { scope: 'unknown' }, { role: 'admin' }]) {
      await env.withSecurityRulesDisabled(async context => {
        await setDoc(doc(context.firestore(), pair), {
          ...broad, status: 'active', worshipApproved: true, ...override,
        });
      });
      await assertFails(read(follower, path('progress')));
      await assertFails(read(follower, path('worshipLog')));
    }
  });

  for (const [name, data] of Object.entries(rows)) {
    it(name + ': owner CRUD and list, no access via legacy admin, guest or foreign UID', async () => {
      const other = path(name, 'new');
      await assertSucceeds(setDoc(ref(owner, other), data));
      await assertSucceeds(read(owner, other));
      await assertSucceeds(list(owner, name));
      await assertFails(getDocsFromServer(collection(db[owner], 'users/bob/' + name)));
      await assertFails(updateDoc(ref(owner, other), { ownerGeneration: deleteField() }));
      await assertSucceeds(updateDoc(ref(owner, other), updates[name]));
      for (const uid of [stranger, 'admin', 'guest']) {
        await assertFails(read(uid, other));
        await assertFails(list(uid, name));
        await assertFails(setDoc(ref(uid, path(name, 'foreign')), data));
        await assertFails(updateDoc(ref(uid, other), data));
        await assertFails(deleteDoc(ref(uid, other)));
      }
      await assertSucceeds(deleteDoc(ref(owner, other)));
    });

    it(name + ': shape, byte length, field types and bounds on create and update', async () => {
      await assertFails(setDoc(ref(owner, path(name, 'x'.repeat(65))), data));
      await assertFails(setDoc(ref(owner, path(name, 'empty')), {}));
      const target = ref(owner, path(name));
      await assertFails(updateDoc(target, { [Object.keys(data)[0]]: deleteField() }));
      for (const bad of [{ ownerGeneration: 'other' }, { role: 'admin' }, ...invalid[name]]) {
        await assertFails(setDoc(ref(owner, path(name, 'bad')), { ...data, ...bad }));
        await assertFails(updateDoc(target, bad));
      }
    });
  }

  it('documents without an owner generation stay quarantined, including after consent', async () => {
    await activate(true);
    for (const [name, data] of Object.entries(rows)) {
      const target = path(name, 'unbound');
      const { ownerGeneration, ...unbound } = data;
      await assertFails(setDoc(ref(owner, target), unbound));
      await env.withSecurityRulesDisabled(ctx => setDoc(doc(ctx.firestore(), target), unbound));
      await assertFails(read(owner, target));
      await assertFails(read(follower, target));
      await assertFails(setDoc(ref(owner, target), data));
      await assertFails(deleteDoc(ref(owner, target)));
      assert.deepEqual((await list(owner, name)).docs.map(d => d.id), ['p']);
    }
  });

  it('child id is not a principal, and role escalation cannot unlock v2', async () => {
    await assertFails(read('p', path('children')));
    await assertFails(updateDoc(ref(owner, 'users/bob'), { role: 'admin' }));
    await assertFails(setDoc(ref(stranger, 'users/carol'), { role: 'admin' }));
    await assertFails(setDoc(ref(owner, path('children') + '/progress/p'), rows.progress));
    await assertFails(read(follower, path('progress')));
  });

  it('pending request is visible only to participants and grants no data access', async () => {
    await assertSucceeds(create(broad));
    for (const uid of [owner, follower]) await assertSucceeds(read(uid, pair));
    for (const uid of [stranger, 'admin', 'guest']) await assertFails(read(uid, pair));
    const incoming = query(collection(db[owner], 'followLinks'), where('followedUid', '==', owner));
    await assertFails(getDocsFromServer(incoming));
    await assertSucceeds(getDocsFromServer(query(incoming, where('followedEpoch', '==', basic.followedEpoch))));
    await assertFails(getDocsFromServer(collection(db[follower], 'followLinks')));
    for (const name of ['progress', 'worshipLog']) {
      await assertFails(read(follower, path(name)));
      await assertFails(list(follower, name));
    }
    await assertFails(change(follower, { status: 'active', worshipApproved: true }));
    await assertFails(change(stranger, { status: 'active', worshipApproved: true }));
    await assertFails(change(owner, { status: 'active' }));
    await assertFails(change(owner, { status: 'active', scope: 'progress' }));
  });

  it('rejects forged identities, noncanonical keys, unknown fields and pre-approval', async () => {
    for (const uid of [owner, 'guest', stranger]) await assertFails(setDoc(ref(uid, pair), basic));
    for (const bad of [{ status: 'active' }, { status: 'revoked' }, { scope: 'all' },
      { worshipApproved: true }, { role: 'admin' }, { followedUid: stranger }]) {
      await assertFails(create({ ...basic, ...bad }));
    }
    await assertFails(setDoc(ref(follower, 'followLinks/other'), basic));
    for (const target of [follower, 'x'.repeat(129), 'bob~carol']) {
      const link = { ...basic, followedUid: target };
      await assertFails(setDoc(ref(follower, linkPath(link)), link));
    }
    await assertFails(read('alice~bob', path('progress')));
  });

  it('progress scope cannot be widened or transferred even by rewriting the whole link', async () => {
    await activate();
    await assertSucceeds(read(follower, path('progress')));
    await assertSucceeds(list(follower, 'progress'));
    await assertFails(read(follower, path('worshipLog')));
    await assertFails(list(follower, 'worshipLog'));
    for (const uid of [owner, follower]) {
      await assertFails(change(uid, { scope: broad.scope, worshipApproved: true }));
      await assertFails(change(uid, { followerUid: stranger }));
      await assertFails(change(uid, { followedUid: stranger }));
      await assertFails(setDoc(ref(uid, pair), { ...broad, status: 'active', worshipApproved: true }));
    }
    await assertFails(read(stranger, path('progress')));
    await assertFails(read(owner, 'users/alice/progress/p'));
    await assertFails(read(follower, 'users/carol/progress/p'));
  });

  for (const uid of [follower, owner]) {
    it(uid + ': cancel pending, no replay or deletion', async () => {
      await assertSucceeds(create());
      await assertSucceeds(change(uid, { status: 'revoked' }));
      await assertFails(change(owner, { status: 'active' }));
      await assertFails(create());
      await assertFails(deleteDoc(ref(uid, pair)));
    });

    it(uid + ': revoke active access, including reads and queries on the same client', async () => {
      await activate(true);
      await assertSucceeds(read(follower, 'followScopes/bob'));
      await assertFails(getDocsFromServer(collection(db[follower], 'followScopes')));
      await assertFails(deleteDoc(ref(follower, 'followScopes/bob')));
      for (const other of [stranger, 'guest', 'admin']) await assertFails(read(other, 'followScopes/bob'));
      for (const name of ['progress', 'worshipLog']) {
        await assertSucceeds(read(follower, path(name)));
        await assertSucceeds(list(follower, name));
        await assertFails(updateDoc(ref(follower, path(name)), updates[name]));
        await assertFails(deleteDoc(ref(follower, path(name))));
      }
      for (const name of ['plans', 'settings', 'children']) await assertFails(read(follower, path(name)));
      await assertFails(change(stranger, { status: 'revoked', worshipApproved: false }));
      await assertSucceeds(change(uid, { status: 'revoked', worshipApproved: false }));
      await assertFails(read(follower, 'followScopes/bob'));
      for (const name of ['progress', 'worshipLog']) {
        await assertFails(read(follower, path(name)));
        await assertFails(list(follower, name));
        await assertSucceeds(read(owner, path(name)));
      }
      await assertFails(change(owner, { status: 'active', worshipApproved: true }));
    });
  }
});
