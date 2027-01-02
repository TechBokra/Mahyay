// جسر الحساب في نسخة الويب: Firebase Auth وFirestore خلف نداءات بسيطة بـ JSON. المنطق كله في WebAccount.kt.
const V = "https://www.gstatic.com/firebasejs/10.14.1/";

export async function start(cfg) {
  const [{ initializeApp }, A, F] = await Promise.all([
    import(V + "firebase-app.js"), import(V + "firebase-auth.js"), import(V + "firebase-firestore.js"),
  ]);
  const app = initializeApp(cfg);
  const auth = A.getAuth(app);
  const db = F.getFirestore(app);
  auth.languageCode = "ar";
  if (cfg.emulator) { // للاختبار الآلي وحده
    A.connectAuthEmulator(auth, "http://127.0.0.1:9099", { disableWarnings: true });
    F.connectFirestoreEmulator(db, "127.0.0.1", 8080);
  }

  const plainUser = (u) => u && { uid: u.uid, email: u.email, name: u.displayName, password: u.providerData.some((p) => p.providerId === "password") };

  // قيم Firestore ← JSON: الوقت نص ISO. والعكس: عمليات بمفتاح واحد يبدأ بـ $.
  const out = (v) => {
    if (v instanceof F.Timestamp) return v.toDate().toISOString();
    if (Array.isArray(v)) return v.map(out);
    if (v && typeof v === "object") return Object.fromEntries(Object.entries(v).map(([k, x]) => [k, out(x)]));
    return v;
  };
  const ops = {
    $now: () => F.serverTimestamp(), $del: () => F.deleteField(), $inc: (n) => F.increment(n),
    $union: (l) => F.arrayUnion(...l.map(enc)), $remove: (l) => F.arrayRemove(...l.map(enc)),
    $time: (iso) => F.Timestamp.fromDate(new Date(iso)),
  };
  function enc(v) {
    if (Array.isArray(v)) return v.map(enc);
    if (v && typeof v === "object") {
      const keys = Object.keys(v);
      if (keys.length === 1 && ops[keys[0]]) return ops[keys[0]](v[keys[0]]);
      return Object.fromEntries(keys.map((k) => [k, enc(v[k])]));
    }
    return v;
  }
  const watchers = new Set();
  A.onAuthStateChanged(auth, (u) => watchers.forEach((w) => w(plainUser(u))));
  const me = () => { if (!auth.currentUser) throw { code: "signed-out" }; return auth.currentUser; };

  const api = {
    signIn: async ({ email, password }) => plainUser((await A.signInWithEmailAndPassword(auth, email, password)).user),
    signUp: async ({ email, password, name }) => {
      const { user } = await A.createUserWithEmailAndPassword(auth, email, password);
      await A.updateProfile(user, { displayName: name });
      return plainUser(user);
    },
    google: async () => plainUser((await A.signInWithPopup(auth, new A.GoogleAuthProvider())).user),
    reset: ({ email }) => A.sendPasswordResetEmail(auth, email),
    signOut: () => A.signOut(auth),
    changePassword: async ({ current, next }) => {
      const u = me();
      await A.reauthenticateWithCredential(u, A.EmailAuthProvider.credential(u.email, current));
      await A.updatePassword(u, next);
    },
    rename: async ({ name }) => { await A.updateProfile(me(), { displayName: name }); return plainUser(me()); },
    get: async ({ path, server }) => {
      const s = await (server ? F.getDocFromServer : F.getDoc)(F.doc(db, path));
      return s.exists() ? out(s.data()) : null;
    },
    list: async ({ path }) => (await F.getDocsFromServer(F.collection(db, path))).docs.map((d) => ({ id: d.id, data: out(d.data()) })),
    merge: ({ path, data }) => F.setDoc(F.doc(db, path), enc(data), { merge: true }),
    update: ({ path, data }) => F.updateDoc(F.doc(db, path), enc(data)),
    add: async ({ path, data }) => (await F.addDoc(F.collection(db, path), enc(data))).id,
  };
  return {
    call: async (op, args) => (await api[op](args)) ?? null,
    watch: (w) => { watchers.add(w); auth.authStateReady().then(() => w(plainUser(auth.currentUser))); },
  };
}

/** هل نطاق هذه الصفحة مسموح له بنافذة Google؟ القائمة في Firebase Console، ونداؤها عام بمفتاح المتصفح. */
export async function googleAllowed(cfg) {
  if (cfg.emulator) return false;
  const r = await fetch("https://identitytoolkit.googleapis.com/v1/projects?key=" + encodeURIComponent(cfg.apiKey));
  const { authorizedDomains = [] } = await r.json();
  return authorizedDomains.some((d) => location.hostname === d || location.hostname.endsWith("." + d));
}
