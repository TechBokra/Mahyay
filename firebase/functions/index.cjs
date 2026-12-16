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

async function bindIdentity(uid, eventId, provisioning = false) {
  const { auth, db } = services();
  if (typeof uid !== 'string' || !/^[A-Za-z0-9_-]{1,128}$/.test(uid)) throw new Error('Unsupported UID');
  const binding = db.doc('followAuth/' + uid);
  const profile = db.doc('users/' + uid);
  const result = await db.runTransaction(async tx => {
    if ((await tx.get(db.doc('accountBlocks/' + uid))).exists) {
      if (provisioning) throw new Error('Account blocked');
      return null;
    }
    const snapshot = await tx.get(binding);
    const current = await lookup(auth, uid);
    // Reconcile against the live Auth record. Event timestamps have different
    // precision across runtimes and are not proof of an account's identity.
    if (provisioning && !current) throw new Error('Missing account');
    if (!current) return null;
    if (snapshot.exists && current.customClaims?.m07Generation === snapshot.get('generation')) return null;
    if (provisioning && (snapshot.exists || current.customClaims?.m07Generation)) {
      throw new Error('Review inconsistent binding');
    }
    const existing = await tx.get(profile);
    const fresh = randomUUID();
    // Invalidate the old pair key before issuing a token for the replacement.
    if (existing.exists && existing.get('followEpoch') != null) {
      tx.update(profile, { followEpoch: FieldValue.serverTimestamp() });
    }
    const next = { generation: fresh, eventId, createdAt: current.metadata.creationTime };
    tx.set(binding, next);
    tx.delete(db.doc('adminGrants/' + uid));
    tx.set(db.doc('followScopes/' + uid), { generation: fresh });
    return next;
  });
  if (!result) return;
  const current = await lookup(auth, uid);
  if (!current || current.metadata.creationTime !== result.createdAt ||
      (await binding.get()).get('generation') !== result.generation) {
    if (provisioning) throw new Error('Identity changed');
    return;
  }
  await auth.setCustomUserClaims(uid, { ...current.customClaims, m07Generation: result.generation });
}

exports.bindFollowIdentity = functions.auth.user().onCreate((user, context) =>
  bindIdentity(user.uid, context.eventId));
exports.provisionExisting = uid => bindIdentity(uid, 'provision-' + randomUUID(), true);

// Trusted local maintenance only. Never expose these helpers as client endpoints.
// Resolve and authorize the expected generation before invoking this operation.
function checkIdentity(uid, generation) {
  if (typeof uid !== 'string' || !/^[A-Za-z0-9_-]{1,128}$/.test(uid) ||
      typeof generation !== 'string' || !generation) throw new Error('Invalid identity');
}

async function prepareDeletion(uid, generation) {
  checkIdentity(uid, generation);
  const { auth, db } = services();
  const block = db.doc('accountBlocks/' + uid);
  const binding = db.doc('followAuth/' + uid);
  const profile = db.doc('users/' + uid);
  await db.runTransaction(async tx => {
    const existing = await tx.get(block);
    if (existing.exists) {
      if (existing.get('generation') !== generation) throw new Error('Different deletion');
      return;
    }
    const current = await tx.get(binding);
    const user = await lookup(auth, uid);
    if (current.get('generation') !== generation || user?.customClaims?.m07Generation !== generation) {
      throw new Error('Identity mismatch');
    }
    const previous = await tx.get(profile);
    tx.create(block, { generation, createdAt: user.metadata.creationTime });
    tx.delete(binding);
    tx.delete(db.doc('adminGrants/' + uid));
    tx.delete(db.doc('followScopes/' + uid));
    if (previous.exists) {
      const changes = { followEpoch: FieldValue.delete() };
      if (previous.get('role') === 'admin') changes.role = 'user';
      tx.update(profile, changes);
    }
  });
}

async function deleteAccount(uid, generation) {
  await prepareDeletion(uid, generation);
  const { auth, db } = services();
  const block = await db.doc('accountBlocks/' + uid).get();
  const user = await lookup(auth, uid);
  if (!user) return;
  if (!block.exists || block.get('generation') !== generation ||
      user.customClaims?.m07Generation !== generation || block.get('createdAt') !== user.metadata.creationTime) {
    throw new Error('Identity changed');
  }
  // No automatic rollback or unlock, including on failure or UID reuse.
  await auth.deleteUser(uid);
}

exports.prepareDeletion = prepareDeletion;
exports.deleteAccount = deleteAccount;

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
