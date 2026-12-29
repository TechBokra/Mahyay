// Firestore rules tests for mahyay-445fd.
// Every "compat" case reproduces a read/write that the published Flutter app
// 1.3.1 (versionCode 27) performs, with the same paths, fields and queries.
// Every "attack" case is a hole in the currently deployed rules.
//
// RULES_FILE  path of the rules to test (default ../firestore.rules)
// SUITE       "all" (default) | "compat"  — the deployed baseline only runs compat
// SUITE=core  runs compat + unchanged + only the core-attack attacks (users read and
//             role escalation): used for the minimal fallback rules.
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} from '@firebase/rules-unit-testing';
import {
  doc, getDoc, setDoc, updateDoc, deleteDoc, addDoc, collection, collectionGroup,
  query, where, limit, getDocs, getCountFromServer, writeBatch, runTransaction,
  serverTimestamp, increment, arrayUnion, arrayRemove, documentId, Timestamp,
} from 'firebase/firestore';

const RULES_FILE = resolve(process.env.RULES_FILE || new URL('../firestore.rules', import.meta.url).pathname);
const SUITE = process.env.SUITE || 'all';
// r5 closes cross-user reads of users/*. Older rule files (deployed r4, fallback) still allow them.
const LIMITS = readFileSync(RULES_FILE, 'utf8').includes('CHANGE 16');
const PRIVATE_USERS = readFileSync(RULES_FILE, 'utf8').includes('CHANGE 15');
const crossRead = (p) => (PRIVATE_USERS ? assertFails(p) : assertSucceeds(p));
const PROJECT = 'demo-mahyay-rules';

let env;
const ALICE = 'alice', BOB = 'bob', CAROL = 'carol', ADMIN = 'admin1';
const G1 = 'group1';

const as = (uid) => env.authenticatedContext(uid).firestore();
const guest = () => env.unauthenticatedContext().firestore();

async function seed() {
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = Timestamp.now();
    await setDoc(doc(db, 'users', ALICE), { email: 'alice@x.com', displayName: 'Alice', role: 'user', friends: [], stats: { points: 10 } });
    await setDoc(doc(db, 'users', BOB), { email: 'bob@x.com', displayName: 'Bob', role: 'user', friends: [], stats: { points: 5 } });
    await setDoc(doc(db, 'users', CAROL), { email: 'carol@x.com', displayName: 'Carol', friends: [] }); // legacy: no role
    await setDoc(doc(db, 'users', ADMIN), { email: 'admin@x.com', displayName: 'Admin', role: 'admin' });
    await setDoc(doc(db, 'groups', G1), { name: 'G', description: '', adminId: ALICE, members: [ALICE, BOB], createdAt: now });
    await setDoc(doc(db, 'group_challenges', 'gc1'), { groupId: G1, title: 't', targetValue: 10, memberProgress: {}, deadline: Timestamp.fromMillis(Date.now() + 864e5), type: 'prayer', description: '' });
    await setDoc(doc(db, 'activities', 'a1'), { userId: BOB, userName: 'Bob', groupId: G1, type: 'prayer', value: 1, description: 'x', timestamp: now });
    await setDoc(doc(db, 'user_challenges', 'uc_bob'), { userId: BOB, challengeId: 'c1', status: 'active', progress: 0 });
    await setDoc(doc(db, 'friend_requests', 'fr1'), { senderId: BOB, senderName: 'Bob', receiverId: ALICE, status: 'pending', timestamp: now });
    await setDoc(doc(db, 'app_statistics', 'global_stats'), { totalUsers: 120, activeChallenges: 3, completedChallenges: 7 });
    await setDoc(doc(db, 'azkar', 'morning'), { title: 'أذكار الصباح' });
    await setDoc(doc(db, 'azkar', 'morning', 'items', 'i1'), { text: 'x' });
    await setDoc(doc(db, 'nawafil_items', 'n1'), { title: 'x' });
    await setDoc(doc(db, 'appSettings', 'prayers'), { x: 1 });
    await setDoc(doc(db, 'notifications', 'nt1'), { title: 't', body: 'b' });
    await setDoc(doc(db, 'scheduled_notifications', 's1'), { title: 't' });
    await setDoc(doc(db, 'challenges', 'c1'), { isActive: true, title: 'c' });
    await setDoc(doc(db, 'occasions', 'o1'), { title: 'o' });
    await setDoc(doc(db, 'user_stats', BOB), { x: 1 });
    await setDoc(doc(db, 'prayers', 'p1'), { status: 'x' });
  });
}

before(async () => {
  env = await initializeTestEnvironment({
    projectId: PROJECT,
    firestore: { rules: readFileSync(RULES_FILE, 'utf8') },
  });
});
after(async () => { await env?.cleanup(); });
beforeEach(async () => { await env.clearFirestore(); await seed(); });

// ---------------------------------------------------------------------------
describe(`compat: 1.3.1 flows keep working  [${RULES_FILE.split('/').slice(-2).join('/')}]`, () => {

  it('guest browses azkar, azkar items (collectionGroup), nawafil, appSettings', async () => {
    const db = guest();
    await assertSucceeds(getDocs(collection(db, 'azkar')));
    await assertSucceeds(getDocs(collection(db, 'azkar', 'morning', 'items')));
    await assertSucceeds(getDocs(collectionGroup(db, 'items')));
    await assertSucceeds(getDocs(collection(db, 'nawafil_items')));
    await assertSucceeds(getDoc(doc(db, 'appSettings', 'prayers')));
  });

  it('new sign-up: AuthService._saveUserToFirestore creates own doc with role=user', async () => {
    const db = as('newuser');
    await assertSucceeds(getDoc(doc(db, 'users', 'newuser')));
    await assertSucceeds(setDoc(doc(db, 'users', 'newuser'), {
      email: 'n@x.com', displayName: 'N', updatedAt: serverTimestamp(), arabicName: 'ن',
      role: 'user', createdAt: serverTimestamp(),
    }, { merge: true }));
    await assertSucceeds(setDoc(doc(db, 'users', 'newuser'), { termsAcceptedAt: serverTimestamp(), termsVersion: '1.0' }, { merge: true }));
  });

  it('legacy user without role: login backfills role=user', async () => {
    await assertSucceeds(setDoc(doc(as(CAROL), 'users', CAROL), { email: 'carol@x.com', displayName: 'Carol', updatedAt: serverTimestamp(), role: 'user' }, { merge: true }));
  });

  it('existing user login re-saves profile without touching role', async () => {
    await assertSucceeds(setDoc(doc(as(ALICE), 'users', ALICE), { email: 'alice@x.com', displayName: 'Alice', updatedAt: serverTimestamp() }, { merge: true }));
  });

  it('owner writes daily log, stats, arabic name on own doc', async () => {
    const db = as(ALICE);
    await assertSucceeds(setDoc(doc(db, 'users', ALICE), { dailyAzkar: { '2026-12-12': { morning: true } }, stats: { points: 42, streak: 3 }, arabicName: 'أليس' }, { merge: true }));
    await assertSucceeds(updateDoc(doc(db, 'users', ALICE), { 'stats.points': increment(5) }));
  });

  it('auth_wrapper / home header read own doc', async () => {
    await assertSucceeds(getDoc(doc(as(ALICE), 'users', ALICE)));
  });

  it('friends: look up user by id, then by email (limit 1)', async () => {
    const db = as(ALICE);
    await crossRead(getDoc(doc(db, 'users', BOB)));
    await crossRead(getDocs(query(collection(db, 'users'), where('email', '==', 'bob@x.com'), limit(1))));
  });

  it('friends: send request, check duplicates, receiver lists pending', async () => {
    const dbC = as(CAROL);
    await assertSucceeds(getDocs(query(collection(dbC, 'friend_requests'), where('senderId', '==', CAROL), where('receiverId', '==', ALICE), where('status', '==', 'pending'))));
    await assertSucceeds(setDoc(doc(dbC, 'friend_requests', 'fr2'), { senderId: CAROL, senderName: 'Carol', receiverId: ALICE, status: 'pending', timestamp: Timestamp.now() }));
    await assertSucceeds(getDocs(query(collection(as(ALICE), 'friend_requests'), where('receiverId', '==', ALICE), where('status', '==', 'pending'))));
  });

  it('friends: reject (receiver deletes) and cancel (sender deletes)', async () => {
    await assertSucceeds(deleteDoc(doc(as(ALICE), 'friend_requests', 'fr1')));
    await env.withSecurityRulesDisabled((c) => setDoc(doc(c.firestore(), 'friend_requests', 'fr1'), { senderId: BOB, receiverId: ALICE, status: 'pending' }));
    await assertSucceeds(deleteDoc(doc(as(BOB), 'friend_requests', 'fr1')));
  });

  it('community: create group, list my groups, get by id, join, leave', async () => {
    const dbC = as(CAROL);
    await assertSucceeds(setDoc(doc(dbC, 'groups', 'g2'), { name: 'n', description: 'd', adminId: CAROL, members: [CAROL], createdAt: Timestamp.now() }));
    await assertSucceeds(getDocs(query(collection(dbC, 'groups'), where('members', 'array-contains', CAROL))));
    await assertSucceeds(getDoc(doc(dbC, 'groups', G1)));
    await assertSucceeds(updateDoc(doc(dbC, 'groups', G1), { members: arrayUnion(CAROL) }));
    await assertSucceeds(addDoc(collection(dbC, 'activities'), { userId: CAROL, userName: 'Carol', groupId: G1, type: 'other', value: 0, description: 'انضم', timestamp: Timestamp.now() }));
    await assertSucceeds(updateDoc(doc(dbC, 'groups', G1), { members: arrayRemove(CAROL) }));
  });

  it('community: leaderboard reads members by documentId whereIn', async () => {
    await crossRead(getDocs(query(collection(as(BOB), 'users'), where(documentId(), 'in', [ALICE, BOB]))));
  });

  it('community: member logs activity, reads group feed, sums own activities, bumps own challenge progress', async () => {
    const db = as(BOB);
    await assertSucceeds(addDoc(collection(db, 'activities'), { userId: BOB, userName: 'Bob', groupId: G1, type: 'prayer', value: 1, description: 'أدى صلاة الفجر', timestamp: serverTimestamp() }));
    await assertSucceeds(getDocs(query(collection(db, 'activities'), where('groupId', '==', G1), limit(50))));
    await assertSucceeds(getDocs(query(collection(db, 'activities'), where('groupId', '==', G1), where('type', '==', 'prayer'), where('userId', '==', BOB))));
    await assertSucceeds(getDocs(query(collection(db, 'group_challenges'), where('groupId', '==', G1), where('type', '==', 'prayer'))));
    await assertSucceeds(getDocs(query(collection(db, 'group_challenges'), where('groupId', '==', G1))));
    await assertSucceeds(updateDoc(doc(db, 'group_challenges', 'gc1'), { [`memberProgress.${BOB}`]: 1 }));
    const b = writeBatch(db);
    b.update(doc(db, 'group_challenges', 'gc1'), { [`memberProgress.${BOB}`]: 4 });
    await assertSucceeds(b.commit());
  });

  it('community: group admin creates a group challenge', async () => {
    await assertSucceeds(setDoc(doc(as(ALICE), 'group_challenges', 'gc2'), { groupId: G1, title: 't', targetValue: 5, memberProgress: {}, deadline: Timestamp.now(), type: 'quran', description: '' }));
  });

  it('challenges: list active, start one, read own, update progress, hide, expire', async () => {
    const db = as(BOB);
    await assertSucceeds(getDocs(query(collection(db, 'challenges'), where('isActive', '==', true))));
    await assertSucceeds(addDoc(collection(db, 'user_challenges'), { userId: BOB, challengeId: 'c2', status: 'active', progress: 0, startedAt: serverTimestamp() }));
    await assertSucceeds(getDocs(query(collection(db, 'user_challenges'), where('userId', '==', BOB), where('status', '==', 'active'))));
    await assertSucceeds(getDocs(query(collection(db, 'user_challenges'), where('userId', '==', BOB), where('challengeId', '==', 'c1'))));
    await assertSucceeds(updateDoc(doc(db, 'user_challenges', 'uc_bob'), { progress: 1, lastProgressDate: serverTimestamp() }));
    await assertSucceeds(updateDoc(doc(db, 'user_challenges', 'uc_bob'), { isHidden: true, hiddenAt: serverTimestamp() }));
    await assertSucceeds(updateDoc(doc(db, 'user_challenges', 'uc_bob'), { status: 'expired' }));
  });

  it('statistics: sign-up increments totalUsers, challenge start/complete adjust counters', async () => {
    const db = as(BOB);
    const ref = doc(db, 'app_statistics', 'global_stats');
    await assertSucceeds(getDoc(ref));
    await assertSucceeds(setDoc(ref, { totalUsers: increment(1) }, { merge: true }));
    await assertSucceeds(setDoc(ref, { activeChallenges: increment(1) }, { merge: true }));
    await assertSucceeds(runTransaction(db, async (t) => {
      const s = await t.get(ref);
      const cur = s.data().activeChallenges ?? 0;
      t.update(ref, { activeChallenges: cur > 0 ? increment(-1) : 0, completedChallenges: increment(1) });
    }));
  });

  it('statistics: first sign-up on an empty project creates the doc', async () => {
    await env.withSecurityRulesDisabled((c) => deleteDoc(doc(c.firestore(), 'app_statistics', 'global_stats')));
    await assertSucceeds(setDoc(doc(as(BOB), 'app_statistics', 'global_stats'), { totalUsers: increment(1) }, { merge: true }));
  });

  it('statistics: user counts users (aggregation)', async () => {
    await crossRead(getCountFromServer(collection(as(BOB), 'users')));
  });

  it('goals subcollection, notifications, notification state, occasions', async () => {
    const db = as(BOB);
    await assertSucceeds(setDoc(doc(db, 'users', BOB, 'goals', 'g'), { title: 'x' }));
    await assertSucceeds(getDocs(collection(db, 'users', BOB, 'goals')));
    await assertSucceeds(getDocs(collection(db, 'notifications')));
    await assertSucceeds(setDoc(doc(db, 'user_notification_states', BOB), { readIds: ['nt1'] }, { merge: true }));
    await assertSucceeds(getDocs(collection(db, 'occasions')));
  });

  it('account deletion: user submits request and watches its status', async () => {
    const db = as(BOB);
    await assertSucceeds(addDoc(collection(db, 'account_deletion_requests'), { userId: BOB, status: 'pending', requestedAt: serverTimestamp() }));
    await assertSucceeds(getDocs(query(collection(db, 'account_deletion_requests'), where('userId', '==', BOB), where('status', '==', 'pending'))));
  });

  it('feedback: user submits', async () => {
    await assertSucceeds(addDoc(collection(as(BOB), 'feedbacks'), { userId: BOB, message: 'x' }));
  });

  it('admin: change a role, edit points, read feedback, list all users & user_challenges, sync statistics', async () => {
    const db = as(ADMIN);
    await assertSucceeds(updateDoc(doc(db, 'users', BOB), { role: 'admin', updatedAt: serverTimestamp() }));
    await assertSucceeds(updateDoc(doc(db, 'users', ALICE), { 'stats.points': 100 }));
    await assertSucceeds(getDocs(collection(db, 'feedbacks')));
    await assertSucceeds(getDocs(collection(db, 'users')));
    await assertSucceeds(getDocs(collection(db, 'user_challenges')));
    await assertSucceeds(getCountFromServer(query(collection(db, 'user_challenges'), where('status', '==', 'active'))));
    await assertSucceeds(setDoc(doc(db, 'app_statistics', 'global_stats'), { totalUsers: 121, activeChallenges: 3, completedChallenges: 7 }));
    await assertSucceeds(addDoc(collection(db, 'notifications'), { title: 't', body: 'b' }));
    await assertSucceeds(setDoc(doc(db, 'azkar', 'evening'), { title: 'x' }));
  });

  it('admin: client-side account deletion clean-up', async () => {
    const db = as(ADMIN);
    await assertSucceeds(getDocs(query(collection(db, 'activities'), where('userId', '==', BOB))));
    await assertSucceeds(getDocs(query(collection(db, 'friend_requests'), where('senderId', '==', BOB))));
    await assertSucceeds(deleteDoc(doc(db, 'user_stats', BOB)));
    await assertSucceeds(deleteDoc(doc(db, 'users', BOB)));
  });
});

// ---------------------------------------------------------------------------
// Unchanged on purpose: 1.3.1 accepts/removes a friend by writing the OTHER
// user's doc. Production rules deny it today (feature broken in production).
// The candidate keeps it denied, because allowing it opens R1. Fixed in 2.0.
describe('unchanged: friend accept/remove stays blocked, as in production', () => {

  it('friends: accept request batch is denied (other user\'s doc)', async () => {
    const db = as(ALICE);
    const b = writeBatch(db);
    b.update(doc(db, 'friend_requests', 'fr1'), { status: 'accepted' });
    b.update(doc(db, 'users', ALICE), { friends: arrayUnion(BOB) });
    b.update(doc(db, 'users', BOB), { friends: arrayUnion(ALICE) });
    await assertFails(b.commit());
  });

  it('friends: remove friend batch is denied (other user\'s doc); listing friends still works', async () => {
    await env.withSecurityRulesDisabled(async (c) => {
      await updateDoc(doc(c.firestore(), 'users', ALICE), { friends: [BOB] });
      await updateDoc(doc(c.firestore(), 'users', BOB), { friends: [ALICE] });
    });
    const db = as(ALICE);
    await crossRead(getDocs(query(collection(db, 'users'), where(documentId(), 'in', [BOB]))));
    const b = writeBatch(db);
    b.update(doc(db, 'users', ALICE), { friends: arrayRemove(BOB) });
    b.update(doc(db, 'users', BOB), { friends: arrayRemove(ALICE) });
    await assertFails(b.commit());
  });
});

// ---------------------------------------------------------------------------
(SUITE === 'compat' ? describe.skip : describe)('r3: occasions are public content', () => {
  it('guest reads occasions, but cannot write them', async () => {
    await assertSucceeds(getDocs(collection(guest(), 'occasions')));
    await assertFails(setDoc(doc(guest(), 'occasions', 'x'), { name: 'x' }));
    await assertFails(setDoc(doc(as(BOB), 'occasions', 'x'), { name: 'x' }));
  });
});

(PRIVATE_USERS ? describe : describe.skip)('r5: a user document is private to its owner', () => {
  it('owner and admin read; other users and guests do not, by id, by email, or by count', async () => {
    await assertSucceeds(getDoc(doc(as(BOB), 'users', BOB)));
    await assertSucceeds(getDoc(doc(as(ADMIN), 'users', BOB)));
    await assertSucceeds(getDocs(collection(as(ADMIN), 'users')));
    await assertSucceeds(getDoc(doc(as('newuser'), 'users', 'newuser'))); // missing own doc
    for (const db of [as(ALICE), guest()]) {
      await assertFails(getDoc(doc(db, 'users', BOB)));
      await assertFails(getDocs(collection(db, 'users')));
      await assertFails(getDocs(query(collection(db, 'users'), where('email', '==', 'bob@x.com'), limit(1))));
      await assertFails(getCountFromServer(collection(db, 'users')));
    }
  });
});

(SUITE === 'compat' ? describe.skip : describe)('r4: admin push schedule', () => {
  const ok = () => ({ title: 'تذكير', body: 'نص', sendAt: new Date(), repeat: 'daily', active: true });
  it('admin creates and lists; others cannot read or write', async () => {
    await assertSucceeds(setDoc(doc(as(ADMIN), 'admin_push_schedule', 'n1'), ok()));
    await assertSucceeds(getDocs(collection(as(ADMIN), 'admin_push_schedule')));
    await assertFails(getDocs(collection(as(BOB), 'admin_push_schedule')));
    await assertFails(getDocs(collection(guest(), 'admin_push_schedule')));
    await assertFails(setDoc(doc(as(BOB), 'admin_push_schedule', 'n2'), ok()));
  });
  it('admin writes are validated', async () => {
    await assertFails(setDoc(doc(as(ADMIN), 'admin_push_schedule', 'n3'), { ...ok(), repeat: 'hourly' }));
    await assertFails(setDoc(doc(as(ADMIN), 'admin_push_schedule', 'n4'), { ...ok(), title: '' }));
    await assertFails(setDoc(doc(as(ADMIN), 'admin_push_schedule', 'n5'), { ...ok(), body: 'x'.repeat(401) }));
  });
});

(SUITE === 'compat' ? describe.skip : describe)('attack: holes in the deployed rules are closed', () => {

  it('A1 core-attack anyone on the internet reads users (no sign-in)', async () => {
    await assertFails(getDoc(doc(guest(), 'users', ALICE)));
    await assertFails(getDocs(collection(guest(), 'users')));
  });

  it('A2 core-attack user promotes self to admin (update / set merge / create)', async () => {
    await assertFails(updateDoc(doc(as(ALICE), 'users', ALICE), { role: 'admin' }));
    await assertFails(setDoc(doc(as(ALICE), 'users', ALICE), { role: 'admin' }, { merge: true }));
    await assertFails(setDoc(doc(as('newbie'), 'users', 'newbie'), { email: 'x', role: 'admin' }));
    await assertFails(setDoc(doc(as(CAROL), 'users', CAROL), { role: 'admin' }, { merge: true })); // legacy, no role yet
  });

  it('A2b core-attack after self-promotion attempt the user still has no admin power', async () => {
    await assertFails(addDoc(collection(as(ALICE), 'notifications'), { title: 'spam', body: 'x' }));
    await assertFails(getDocs(collection(as(ALICE), 'feedbacks')));
  });

  it('A3 core-attack user edits someone else\'s profile', async () => {
    await assertFails(updateDoc(doc(as(ALICE), 'users', BOB), { 'stats.points': 0 }));
    await assertFails(updateDoc(doc(as(ALICE), 'users', BOB), { displayName: 'hacked' }));
    await assertFails(deleteDoc(doc(as(ALICE), 'users', BOB)));
  });

  it('A3b core-attack user forces themselves (or a third person) into someone\'s friends list', async () => {
    const db = as(CAROL);
    await assertFails(updateDoc(doc(db, 'users', BOB), { friends: arrayUnion(CAROL) })); // own list not updated
    const b = writeBatch(db);
    b.update(doc(db, 'users', CAROL), { friends: arrayUnion(BOB) });
    b.update(doc(db, 'users', BOB), { friends: arrayUnion(CAROL, ALICE) });
    await assertFails(b.commit());
    const b2 = writeBatch(db);
    b2.update(doc(db, 'users', CAROL), { friends: arrayUnion(BOB) });
    b2.update(doc(db, 'users', BOB), { friends: arrayUnion(CAROL), displayName: 'x' });
    await assertFails(b2.commit());
  });

  it('A3c core-attack mutual self-add into someone\'s friends list without a request', async () => {
    const db = as(CAROL);
    const b = writeBatch(db);
    b.update(doc(db, 'users', CAROL), { friends: arrayUnion(BOB) });
    b.update(doc(db, 'users', BOB), { friends: arrayUnion(CAROL) });
    await assertFails(b.commit());
  });

  it('A4 user reads or hijacks another user\'s challenges', async () => {
    await assertFails(getDoc(doc(as(ALICE), 'user_challenges', 'uc_bob')));
    await assertFails(getDocs(query(collection(as(ALICE), 'user_challenges'), where('userId', '==', BOB))));
    await assertFails(updateDoc(doc(as(BOB), 'user_challenges', 'uc_bob'), { userId: ALICE }));
  });

  it('A5 user overwrites app statistics', async () => {
    const ref = doc(as(BOB), 'app_statistics', 'global_stats');
    await assertFails(setDoc(ref, { totalUsers: 999999, activeChallenges: 0, completedChallenges: 0 }));
    await assertFails(setDoc(ref, { totalUsers: increment(50) }, { merge: true }));
    await assertFails(deleteDoc(ref));
    await assertFails(setDoc(ref, { hacked: true }, { merge: true }));
  });

  it('A6 non-admin renames, empties, or takes over a group; adds others', async () => {
    await assertFails(updateDoc(doc(as(BOB), 'groups', G1), { name: 'pwned' }));
    await assertFails(updateDoc(doc(as(BOB), 'groups', G1), { members: [] }));
    await assertFails(updateDoc(doc(as(BOB), 'groups', G1), { adminId: BOB }));
    await assertFails(updateDoc(doc(as(CAROL), 'groups', G1), { members: arrayUnion(CAROL, 'x', 'y') }));
    await assertFails(deleteDoc(doc(as(BOB), 'groups', G1)));
    await assertFails(setDoc(doc(as(CAROL), 'groups', 'g9'), { adminId: CAROL, members: [CAROL, BOB], name: 'n' }));
  });

  it('A7 outsider reads a group\'s activity feed or posts into it / as someone else', async () => {
    await assertFails(getDoc(doc(as(CAROL), 'activities', 'a1')));
    await assertFails(getDocs(query(collection(as(CAROL), 'activities'), where('groupId', '==', G1), limit(50))));
    await assertFails(getDocs(collection(as(CAROL), 'activities')));
    await assertFails(addDoc(collection(as(CAROL), 'activities'), { userId: CAROL, groupId: G1, type: 'prayer', value: 1 }));
    await assertFails(addDoc(collection(as(BOB), 'activities'), { userId: ALICE, groupId: G1, type: 'prayer', value: 1 }));
  });

  it('A8 group challenges: outsider reads, member creates/deletes, member edits others\' progress', async () => {
    await assertFails(getDoc(doc(as(CAROL), 'group_challenges', 'gc1')));
    await assertFails(setDoc(doc(as(BOB), 'group_challenges', 'gc9'), { groupId: G1, title: 't', memberProgress: {} }));
    await assertFails(deleteDoc(doc(as(BOB), 'group_challenges', 'gc1')));
    await assertFails(updateDoc(doc(as(BOB), 'group_challenges', 'gc1'), { [`memberProgress.${ALICE}`]: 999 }));
    await assertFails(updateDoc(doc(as(BOB), 'group_challenges', 'gc1'), { targetValue: 1 }));
  });

  it('A9 friend requests: third party reads, receiver rewrites, sender pre-accepts', async () => {
    await assertFails(getDoc(doc(as(CAROL), 'friend_requests', 'fr1')));
    await assertFails(getDocs(collection(as(CAROL), 'friend_requests')));
    await assertFails(updateDoc(doc(as(ALICE), 'friend_requests', 'fr1'), { senderId: CAROL }));
    await assertFails(setDoc(doc(as(CAROL), 'friend_requests', 'fr9'), { senderId: CAROL, receiverId: ALICE, status: 'accepted' }));
  });

  it('A10 legacy open collections', async () => {
    await assertFails(setDoc(doc(as(BOB), 'prayers', 'p1'), { status: 'x' }));
    await assertFails(getDoc(doc(as(ALICE), 'prayers', 'p1')));
    await assertFails(getDoc(doc(as(ALICE), 'user_stats', BOB)));
    await assertFails(getDoc(doc(guest(), 'scheduled_notifications', 's1')));
  });

  (LIMITS ? it : it.skip)('A12 user plants markup in a document id, or floods the admin inbox', async () => {
    const db = as(BOB);
    const evil = 'x"><img src=x onerror=alert(1)>';
    await assertFails(setDoc(doc(db, 'feedbacks', evil), { userId: BOB, message: 'x' }));
    await assertFails(setDoc(doc(db, 'account_deletion_requests', evil), { userId: BOB, status: 'pending' }));
    await assertFails(addDoc(collection(db, 'feedbacks'), { userId: BOB, message: 'x'.repeat(9000) }));
    await assertFails(addDoc(collection(db, 'account_deletion_requests'), { userId: BOB, status: 'pending', reason: { a: 1 } }));
    // ما يرسله 2.0 فعلاً: بلاغ بصورة، وطلب حذف بحقول فارغة.
    await assertSucceeds(addDoc(collection(db, 'feedbacks'), { userId: BOB, email: null, message: 'م'.repeat(3000), type: 'error_report', image: 'data:image/jpeg;base64,' + 'A'.repeat(500000), createdAt: serverTimestamp() }));
    await assertSucceeds(addDoc(collection(db, 'account_deletion_requests'), { userId: BOB, email: 'b@x.com', userName: null, status: 'pending', source: 'mahyay-2.0', createdAt: serverTimestamp() }));
  });

  it('A11 guest writes anything', async () => {
    await assertFails(setDoc(doc(guest(), 'app_statistics', 'global_stats'), { totalUsers: 1 }));
    await assertFails(addDoc(collection(guest(), 'feedbacks'), { userId: 'x' }));
  });
});
