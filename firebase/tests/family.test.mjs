// M08 family follow-up: firestore.v2.rules (emulator only, not deployed).
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { initializeTestEnvironment, assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import {
  doc, collection, query, where, getDoc, getDocs, setDoc, updateDoc, deleteDoc, serverTimestamp, Timestamp,
} from 'firebase/firestore';

const read = (f) => readFileSync(new URL('../' + f, import.meta.url), 'utf8');
const rules = read('firestore.v2.rules');
const CODE = 'ABCDEFGH23', LINK = 'followLinks/son~father', DAY = '2026-12-28';
const inDays = (n) => Timestamp.fromMillis(Date.now() + n * 864e5);
const progress = () => ({ readPages: 4, wirdPages: 20, khatmaPercent: 12, hifzDone: 5, hifzTarget: 10, streak: 3, updatedAt: serverTimestamp() });
const worship = () => ({ fajr: 'early', dhuhr: 'onTime', asr: 'qada', maghrib: 'missed', isha: 'none', sunan: 2, nawafil: 1, adhkar: 2, fasting: false, updatedAt: serverTimestamp() });
const invite = (o = {}) => ({ owner: 'son', ownerName: 'المتابَع', scope: 'progress', createdAt: serverTimestamp(), expiresAt: inDays(1), ...o });
const link = (o = {}) => ({ followee: 'son', follower: 'father', followeeName: 'المتابَع', followerName: 'الوليّ', scope: 'progress', status: 'pending', code: CODE, createdAt: serverTimestamp(), ...o });

describe('M08 family follow-up', () => {
  let env;
  const as = (uid) => env.authenticatedContext(uid).firestore();
  const guest = () => env.unauthenticatedContext().firestore();
  const raw = (f) => env.withSecurityRulesDisabled((c) => f(c.firestore()));
  before(async () => { env = await initializeTestEnvironment({ projectId: 'demo-mahyay-rules', firestore: { rules } }); });
  after(async () => { await env?.cleanup(); });
  beforeEach(async () => {
    await env.clearFirestore();
    await raw(async (db) => {
      for (const u of ['son', 'father', 'stranger']) await setDoc(doc(db, 'users', u), { email: u + '@x.com', role: 'user' });
      await setDoc(doc(db, 'users/admin'), { role: 'admin' });
      await setDoc(doc(db, 'users/son/sharedProgress', DAY), progress());
      await setDoc(doc(db, 'users/son/sharedWorship', DAY), worship());
    });
  });
  const connect = async (scope = 'progress') => {
    await assertSucceeds(setDoc(doc(as('son'), 'followInvites', CODE), invite({ scope })));
    await assertSucceeds(setDoc(doc(as('father'), LINK), link({ scope })));
    await assertSucceeds(updateDoc(doc(as('son'), LINK), { status: 'active' }));
  };
  const canRead = async (uid, col, ok) => {
    const check = ok ? assertSucceeds : assertFails;
    await check(getDoc(doc(as(uid), 'users/son/' + col, DAY)));
    await check(getDocs(collection(as(uid), 'users/son/' + col)));
  };

  it('is exactly firestore.rules plus the M08 block', () => {
    assert.equal(rules.replace(/    \/\/ M08 family[^]*?    \/\/ End M08\n\n/, ''), read('firestore.rules'));
  });

  it('full flow: invite, request, accept; progress only', async () => {
    await canRead('father', 'sharedProgress', false);
    await connect();
    await canRead('father', 'sharedProgress', true);
    await canRead('father', 'sharedWorship', false);
    await assertFails(getDoc(doc(as('father'), 'users/son'))); // never the account document
    await canRead('stranger', 'sharedProgress', false);
    await canRead('admin', 'sharedWorship', false);
    await assertFails(getDoc(doc(as('son'), 'users/father/sharedProgress', DAY))); // one direction
  });

  it('worship needs explicit scope; the followed person widens or narrows it at any time', async () => {
    await connect('progress+worship');
    await canRead('father', 'sharedWorship', true);
    await assertSucceeds(updateDoc(doc(as('son'), LINK), { scope: 'progress' }));
    await canRead('father', 'sharedWorship', false);
    await canRead('father', 'sharedProgress', true);
    await assertFails(updateDoc(doc(as('father'), LINK), { scope: 'progress+worship' }));
  });

  it('pending gives nothing, and only the followed person accepts', async () => {
    await setDoc(doc(as('son'), 'followInvites', CODE), invite());
    await setDoc(doc(as('father'), LINK), link());
    await canRead('father', 'sharedProgress', false);
    await assertFails(updateDoc(doc(as('father'), LINK), { status: 'active' }));
    await assertFails(updateDoc(doc(as('stranger'), LINK), { status: 'active' }));
    await assertFails(updateDoc(doc(as('son'), LINK), { status: 'active', follower: 'stranger' }));
  });

  it('either side cuts access at once', async () => {
    for (const side of ['son', 'father']) {
      await connect();
      await canRead('father', 'sharedProgress', true);
      await assertFails(deleteDoc(doc(as('stranger'), LINK)));
      await assertSucceeds(deleteDoc(doc(as(side), LINK)));
      await canRead('father', 'sharedProgress', false);
      await deleteDoc(doc(as('son'), 'followInvites', CODE));
    }
  });

  it('a link cannot be made without a live, matching invite', async () => {
    const f = as('father');
    await assertFails(setDoc(doc(f, LINK), link())); // no invite
    await raw((db) => setDoc(doc(db, 'followInvites', CODE), invite({ expiresAt: inDays(-1) })));
    await assertFails(setDoc(doc(f, LINK), link())); // expired
    await raw((db) => setDoc(doc(db, 'followInvites', CODE), invite()));
    await assertFails(setDoc(doc(f, LINK), link({ status: 'active' })));
    await assertFails(setDoc(doc(f, LINK), link({ scope: 'progress+worship' })));
    await assertFails(setDoc(doc(f, LINK), link({ followeeName: 'غيره' })));
    await assertFails(setDoc(doc(f, LINK), { ...link(), extra: 1 }));
    await assertFails(setDoc(doc(f, 'followLinks/stranger~father'), link({ followee: 'stranger' }))); // someone else's code
    await assertFails(setDoc(doc(as('stranger'), LINK), link())); // on behalf of another
    await assertSucceeds(setDoc(doc(f, LINK), link()));
  });

  it('invites: owner only, short-lived, not listable by others', async () => {
    const s = as('son');
    await assertFails(setDoc(doc(as('stranger'), 'followInvites', CODE), invite()));
    await assertFails(setDoc(doc(guest(), 'followInvites', CODE), invite()));
    await assertFails(setDoc(doc(s, 'followInvites', '123'), invite()));
    await assertFails(setDoc(doc(s, 'followInvites', CODE), invite({ expiresAt: inDays(30) })));
    await assertSucceeds(setDoc(doc(s, 'followInvites', CODE), invite()));
    await assertFails(updateDoc(doc(s, 'followInvites', CODE), { scope: 'progress+worship' }));
    await assertSucceeds(getDoc(doc(as('father'), 'followInvites', CODE)));
    await assertFails(getDoc(doc(guest(), 'followInvites', CODE)));
    await assertFails(getDocs(collection(as('father'), 'followInvites')));
    await assertSucceeds(getDocs(query(collection(s, 'followInvites'), where('owner', '==', 'son'))));
    await assertFails(deleteDoc(doc(as('father'), 'followInvites', CODE)));
  });

  it('links are listed by their two sides only', async () => {
    await connect();
    await assertSucceeds(getDocs(query(collection(as('father'), 'followLinks'), where('follower', '==', 'father'))));
    await assertSucceeds(getDocs(query(collection(as('son'), 'followLinks'), where('followee', '==', 'son'))));
    await assertFails(getDocs(collection(as('father'), 'followLinks')));
    await assertFails(getDoc(doc(as('stranger'), LINK)));
  });

  it('summaries: owner writes numbers only; followers never write', async () => {
    await connect('progress+worship');
    const s = as('son');
    await assertSucceeds(setDoc(doc(s, 'users/son/sharedProgress/2026-12-29'), progress()));
    await assertSucceeds(setDoc(doc(s, 'users/son/sharedWorship/2026-12-29'), worship()));
    await assertFails(setDoc(doc(s, 'users/son/sharedProgress/today'), progress()));
    await assertFails(setDoc(doc(s, 'users/son/sharedProgress', DAY), { ...progress(), email: 'x' }));
    await assertFails(setDoc(doc(s, 'users/son/sharedProgress', DAY), { ...progress(), readPages: 9999 }));
    await assertFails(setDoc(doc(s, 'users/son/sharedWorship', DAY), { ...worship(), fajr: 'text' }));
    await assertFails(setDoc(doc(as('father'), 'users/son/sharedProgress', DAY), progress()));
    await assertFails(deleteDoc(doc(as('father'), 'users/son/sharedWorship', DAY)));
  });

  it('child profile lives under the parent, visible to nobody else', async () => {
    const p = as('father'), child = 'users/father/children/c1';
    await assertSucceeds(setDoc(doc(p, child), { nickname: 'بطل', avatar: 1, updatedAt: serverTimestamp() }));
    await assertSucceeds(setDoc(doc(p, child + '/progress/' + DAY), progress()));
    await assertSucceeds(setDoc(doc(p, child + '/worship/' + DAY), worship()));
    await assertFails(setDoc(doc(p, child), { nickname: 'بطل', avatar: 1, birthDate: '2018-01-01', updatedAt: serverTimestamp() }));
    for (const db of [as('stranger'), as('admin'), as('son'), guest()]) {
      await assertFails(getDoc(doc(db, child)));
      await assertFails(getDocs(collection(db, 'users/father/children')));
      await assertFails(getDoc(doc(db, child + '/progress/' + DAY)));
      await assertFails(setDoc(doc(db, child + '/worship/' + DAY), worship()));
    }
  });

  it('device sync: owner only, known sections, bounded size', async () => {
    const row = (json = '{}') => ({ json, device: 'Xiaomi', updatedAt: serverTimestamp() });
    await assertSucceeds(setDoc(doc(as('son'), 'users/son/sync/khatma'), row()));
    await assertSucceeds(getDoc(doc(as('son'), 'users/son/sync/khatma')));
    await assertFails(setDoc(doc(as('son'), 'users/son/sync/other'), row()));
    await assertFails(setDoc(doc(as('son'), 'users/son/sync/khatma'), row('x'.repeat(200001))));
    await connect('progress+worship');
    for (const u of ['father', 'admin']) await assertFails(getDoc(doc(as(u), 'users/son/sync/khatma')));
  });
});
