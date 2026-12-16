const functions = require('firebase-functions/v1');
const { initializeApp, getApps } = require('firebase-admin/app');
const { getAuth } = require('firebase-admin/auth');
const { getFirestore, FieldValue } = require('firebase-admin/firestore');
const { randomUUID } = require('node:crypto');

if (getApps().length === 0) initializeApp();

function services() {
  // Emulator-only prototype. No fallback to an external Auth or Firestore endpoint.
  if (process.env.GCLOUD_PROJECT !== 'demo-mahyay-rules' ||
      process.env.FIREBASE_AUTH_EMULATOR_HOST !== '127.0.0.1:9099' ||
      process.env.FIRESTORE_EMULATOR_HOST !== '127.0.0.1:8080') {
    throw new Error('Local M07 emulators required');
  }
  return { auth: getAuth(), db: getFirestore() };
}

async function lookup(auth, uid) {
  try {
    return await auth.getUser(uid);
  } catch (error) {
    if (error.code === 'auth/user-not-found') return null;
    throw error;
  }
}

exports.bindFollowIdentity = functions.auth.user().onCreate(async (user, context) => {
  const { auth, db } = services();
  const { uid } = user;
  if (!/^[A-Za-z0-9_-]{1,128}$/.test(uid)) return;
  const binding = db.doc('followAuth/' + uid);
  const profile = db.doc('users/' + uid);
  const result = await db.runTransaction(async tx => {
    const snapshot = await tx.get(binding);
    const current = await lookup(auth, uid);
    // Reconcile against the live Auth record. Event timestamps have different
    // precision across runtimes and are not proof of an account's identity.
    if (!current) return null;
    if (snapshot.exists && current.customClaims?.m07Generation === snapshot.get('generation')) return null;
    const existing = await tx.get(profile);
    const fresh = randomUUID();
    // Invalidate the old pair key before issuing a token for the replacement.
    if (existing.exists && existing.get('followEpoch') != null) {
      tx.update(profile, { followEpoch: FieldValue.serverTimestamp() });
    }
    const next = { generation: fresh, eventId: context.eventId, createdAt: current.metadata.creationTime };
    tx.set(binding, next);
    tx.delete(db.doc('adminGrants/' + uid));
    tx.set(db.doc('followScopes/' + uid), { generation: fresh });
    return next;
  });
  if (!result) return;
  const current = await lookup(auth, uid);
  if (!current || current.metadata.creationTime !== result.createdAt ||
      (await binding.get()).get('generation') !== result.generation) return;
  await auth.setCustomUserClaims(uid, { ...current.customClaims, m07Generation: result.generation });
});

exports.unbindFollowIdentity = functions.auth.user().onDelete(async user => {
  const { auth, db } = services();
  if (!/^[A-Za-z0-9_-]{1,128}$/.test(user.uid)) return;
  const binding = db.doc('followAuth/' + user.uid);
  await db.runTransaction(async tx => {
    const snapshot = await tx.get(binding);
    if (!snapshot.exists) return;
    const current = await lookup(auth, user.uid);
    // A delayed deletion must not invalidate a replacement's new binding.
    if (current && (current.customClaims?.m07Generation === snapshot.get('generation') ||
        current.metadata.creationTime === snapshot.get('createdAt'))) return;
    const profile = db.doc('users/' + user.uid);
    const existing = await tx.get(profile);
    tx.delete(binding);
    tx.delete(db.doc('adminGrants/' + user.uid));
    tx.delete(db.doc('followScopes/' + user.uid));
    if (existing.exists && existing.get('followEpoch') != null) {
      tx.update(profile, { followEpoch: FieldValue.delete() });
    }
  });
});
