// لوحة تحكم مَحيّاي (ويب فقط). Firebase JS SDK من gstatic، والصلاحية تفرضها قواعد Firestore (isAdmin).
import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  getAuth, initializeAuth, inMemoryPersistence, browserPopupRedirectResolver, onAuthStateChanged, signInWithPopup, GoogleAuthProvider, signInWithEmailAndPassword, signOut, connectAuthEmulator,
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import {
  getFirestore, collection, getDocs, getDoc, doc, addDoc, updateDoc, setDoc, deleteDoc, deleteField,
  serverTimestamp, Timestamp, query, orderBy, limit, runTransaction, connectFirestoreEmulator,
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";

import * as Adhkar from "./adhkar.js";

const cfg = window.MAHYAY_FIREBASE || {};
const $ = (id) => document.getElementById(id);
const esc = (s) => String(s ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
const ar = (n) => String(n ?? "").replace(/\d/g, (d) => "٠١٢٣٤٥٦٧٨٩"[d]);
const MONTHS = ["محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"];

function toast(msg) {
  const t = $("toast"); t.textContent = msg; t.hidden = false;
  clearTimeout(toast.timer); toast.timer = setTimeout(() => (t.hidden = true), 3000);
}
function fmt(ts) {
  if (!ts) return "—";
  const d = ts.toDate ? ts.toDate() : new Date(ts);
  return ar(d.toLocaleString("ar-EG-u-nu-latn", { dateStyle: "medium", timeStyle: "short" }));
}
function show(id) { for (const s of ["login", "denied", "app"]) $(s).hidden = s !== id; }

if (!cfg.apiKey) {
  show("login");
  $("loginError").textContent = "إعدادات Firebase غير مضبوطة في هذه النسخة (config.js).";
  throw new Error("no config");
}
const app = initializeApp(cfg);
const auth = getAuth(app);
const db = getFirestore(app);
if (cfg.emulator) { connectAuthEmulator(auth, "http://127.0.0.1:9099", { disableWarnings: true }); connectFirestoreEmulator(db, "127.0.0.1", 8080); } // للاختبار الآلي وحده

// ---------- الدخول ----------
$("google").onclick = async () => {
  $("loginError").textContent = "";
  try { await signInWithPopup(auth, new GoogleAuthProvider()); } catch (e) { $("loginError").textContent = "تعذّر الدخول: " + e.code; }
};
$("emailForm").onsubmit = async (e) => {
  e.preventDefault(); $("loginError").textContent = "";
  try { await signInWithEmailAndPassword(auth, $("email").value.trim(), $("password").value); }
  catch (err) { $("loginError").textContent = "تعذّر الدخول: البريد أو كلمة المرور غير صحيحة."; }
};
document.addEventListener("click", (e) => { if (e.target.closest("[data-action=signout]")) signOut(auth); });

onAuthStateChanged(auth, async (user) => {
  $("who").innerHTML = "";
  if (!user) return show("login");
  $("who").innerHTML = `<span>${esc(user.email || user.displayName)}</span><button class="btn small" data-action="signout">خروج</button>`;
  let role = null;
  try { role = (await getDoc(doc(db, "users", user.uid))).data()?.role; } catch (_) {}
  if (role !== "admin") return show("denied");
  show("app");
  openTab(loaders[location.hash.slice(1)] ? location.hash.slice(1) : "stats");
  refreshBadges();
});

// ---------- الأقسام ----------
const loaders = { stats: loadStats, push: loadPush, adhkar: loadAdhkar, occasions: loadOccasions, users: loadUsers, deletions: loadDeletions, feedback: loadFeedback };
$("tabs").onclick = (e) => { const b = e.target.closest("button[data-tab]"); if (b) openTab(b.dataset.tab); };
// التبويب في العنوان، فتحديث الصفحة يعيد إلى القسم نفسه وزر الرجوع ينتقل بين الأقسام.
window.addEventListener("hashchange", () => { const n = location.hash.slice(1); if (loaders[n] && !$("app").hidden && n !== openTab.current) openTab(n); });
// في الهاتف يتحوّل كل صف إلى بطاقة، فتحتاج الخلية اسم عمودها.
new MutationObserver(() => {
  for (const t of document.querySelectorAll("table:not([data-ready])")) {
    if (!t.querySelector("td")) continue;
    const heads = [...t.querySelectorAll("th")].map((h) => h.textContent);
    for (const row of t.rows) [...row.cells].forEach((c, i) => { if (c.tagName === "TD" && heads[i]) c.dataset.label = heads[i]; });
  }
}).observe(document.body, { childList: true, subtree: true });

/** ما ينتظر المدير: عدّاد أحمر على التبويب. */
async function refreshBadges() {
  try {
    const [del, fb] = await Promise.all([getDocs(collection(db, "account_deletion_requests")), getDocs(collection(db, "feedbacks"))]);
    const set = (tab, n) => { const b = document.querySelector(`[data-tab=${tab}]`); b.querySelector(".badge")?.remove(); if (n) b.insertAdjacentHTML("beforeend", ` <span class="badge">${ar(n)}</span>`); };
    set("deletions", del.docs.filter((d) => d.data().status === "pending").length);
    set("feedback", fb.docs.filter((d) => d.data().status !== "handled").length);
  } catch (_) { /* العدّاد إضافي */ }
}

function openTab(name) {
  openTab.current = name;
  if (location.hash.slice(1) !== name) location.hash = name;
  for (const b of $("tabs").querySelectorAll("button")) b.classList.toggle("active", b.dataset.tab === name);
  for (const k of Object.keys(loaders)) $("tab-" + k).hidden = k !== name;
  document.querySelector(`[data-tab=${name}]`).scrollIntoView({ inline: "center", block: "nearest" });
  const sec = $("tab-" + name);
  sec.innerHTML = '<p class="muted">جارٍ التحميل…</p>';
  loaders[name](sec).catch((e) => { sec.innerHTML = `<p class="error">تعذّر التحميل: ${esc(e.code || e.message)}</p>`; });
}

// نافذة نموذج عامة: fields = [{key,label,type,value,options,required,max}]
function form(title, fields, onSave, extra = "", saveLabel = "حفظ") {
  const f = $("dlgForm");
  f.innerHTML = `<h2>${esc(title)}</h2>` + fields.map((x) => {
    const v = x.value ?? "";
    const attrs = `name="${x.key}" ${x.required ? "required" : ""} ${x.max ? `maxlength="${x.max}"` : ""}`;
    if (x.type === "textarea") return `<label>${esc(x.label)}<textarea ${attrs}>${esc(v)}</textarea></label>`;
    if (x.type === "select") return `<label>${esc(x.label)}<select ${attrs}>${x.options.map(([ov, ol]) => `<option value="${esc(ov)}" ${String(ov) === String(v) ? "selected" : ""}>${esc(ol)}</option>`).join("")}</select></label>`;
    if (x.type === "checkbox") return `<label class="row"><input type="checkbox" name="${x.key}" ${v ? "checked" : ""} style="width:auto"> ${esc(x.label)}</label>`;
    return `<label>${esc(x.label)}<input type="${x.type || "text"}" ${attrs} value="${esc(v)}" ${x.min != null ? `min="${x.min}"` : ""} ${x.maxNum != null ? `max="${x.maxNum}"` : ""}></label>`;
  }).join("") + extra + `<p class="error" id="dlgErr"></p><div class="row"><button class="btn primary" value="save">${esc(saveLabel)}</button><button class="btn" value="cancel" formnovalidate>إلغاء</button></div>`;
  const dlg = $("dlg");
  f.onsubmit = async (e) => {
    if (e.submitter?.value !== "save") return;
    e.preventDefault();
    const data = {};
    for (const x of fields) data[x.key] = x.type === "checkbox" ? f.elements[x.key].checked : f.elements[x.key].value.trim();
    try { await onSave(data); dlg.close(); } catch (err) { $("dlgErr").textContent = "تعذّر: " + (err.code || err.message); }
  };
  dlg.showModal();
}
function confirmDo(msg, fn) { if (window.confirm(msg)) fn().catch((e) => toast("تعذّر: " + (e.code || e.message))); }

// ---------- نظرة عامة ----------
async function loadStats(sec) {
  const [users, occ, push, del, fb, g] = await Promise.all([
    getDocs(collection(db, "users")), getDocs(collection(db, "occasions")), getDocs(collection(db, "admin_push_schedule")),
    getDocs(collection(db, "account_deletion_requests")), getDocs(collection(db, "feedbacks")),
    getDoc(doc(db, "app_statistics", "global_stats")).catch(() => null),
  ]);
  const week = Date.now() - 7 * 864e5;
  // نشاط كل يوم: كم مستخدماً سجّل فيه شيئاً. أعداد فقط، بلا أسماء ولا تفاصيل عبادة.
  const days = [...Array(14)].map((_, i) => { const d = new Date(Date.now() - (13 - i) * 864e5); return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`; });
  const activity = days.map((d) => users.docs.filter((u) => { const x = u.data(); return [x.dailyPrayers, x.dailyQuran, x.dailyAzkar, x.dailyRewards].some((m) => m?.[d]); }).length);
  const joined = days.map((d) => users.docs.filter((u) => { const t = u.data().createdAt?.toDate?.(); return t && `${t.getFullYear()}-${String(t.getMonth() + 1).padStart(2, "0")}-${String(t.getDate()).padStart(2, "0")}` === d; }).length);
  const chart = (title, vals) => { const max = Math.max(1, ...vals); return `<figure class="chart"><figcaption>${esc(title)}</figcaption><div class="bars">${vals.map((v, i) => `<div title="${days[i]}: ${v}"><b>${v ? ar(v) : ""}</b><i style="height:${Math.round(v / max * 100)}%"></i><small>${ar(Number(days[i].slice(8)))}</small></div>`).join("")}</div></figure>`; };
  const newFb = fb.docs.filter((d) => d.data().status !== "handled").length;
  const recent = users.docs.filter((d) => { const t = d.data().lastLoginAt || d.data().updatedAt; return t?.toMillis && t.toMillis() > week; }).length;
  const pending = del.docs.filter((d) => d.data().status === "pending").length;
  const admins = users.docs.filter((d) => d.data().role === "admin").length;
  const stat = (n, l) => `<div class="stat"><b>${ar(n)}</b>${esc(l)}</div>`;
  const todo = [pending && ["deletions", `${ar(pending)} طلب حذف ينتظر`], newFb && ["feedback", `${ar(newFb)} ملاحظة جديدة`]].filter(Boolean);
  sec.onclick = (e) => { const t = e.target.closest("[data-go]"); if (t) openTab(t.dataset.go); };
  sec.innerHTML = `<h2>نظرة عامة</h2>
  <div class="todo">${todo.length ? todo.map(([t, l]) => `<button class="btn" data-go="${t}">${l}</button>`).join("") : '<span class="muted">لا شيء ينتظرك الآن.</span>'}</div><div class="grid">
    ${stat(users.size, "مستخدم مسجّل")}${stat(recent, "نشطون آخر ٧ أيام")}${stat(admins, "مسؤول")}
    ${stat(occ.size, "مناسبة")}${stat(push.docs.filter((d) => d.data().active).length, "إشعار مجدول مفعّل")}
    ${stat(pending, "طلب حذف معلّق")}${stat(fb.size, "ملاحظة")}
    ${g?.exists() ? stat(g.data().totalUsers ?? "—", "إجمالي المستخدمين (عدّاد 1.3.1)") : ""}
  </div>${chart("المستخدمون النشطون يومياً (آخر ١٤ يوماً)", activity)}${chart("حسابات جديدة (آخر ١٤ يوماً)", joined)}`;
}

// ---------- إرسال الإشعار مباشرة ----------
// من المتصفح إلى FCM بإذن Google لصاحب المشروع نفسه: لا مفتاح ولا سر في الموقع، والإذن في الذاكرة وحدها ساعة.
const SEND_SCOPE = "https://www.googleapis.com/auth/firebase.messaging";
const sender = { auth: null, token: "", until: 0 };
async function sendToken() {
  if (cfg.emulator) return "emulator";
  if (sender.token && Date.now() < sender.until) return sender.token;
  // تطبيق ثانٍ حتى لا يتغير دخول اللوحة نفسه.
  sender.auth ??= initializeAuth(initializeApp(cfg, "sender"), { persistence: inMemoryPersistence, popupRedirectResolver: browserPopupRedirectResolver });
  const provider = new GoogleAuthProvider();
  provider.addScope(SEND_SCOPE);
  if (auth.currentUser.email) provider.setCustomParameters({ login_hint: auth.currentUser.email });
  const res = await signInWithPopup(sender.auth, provider);
  sender.token = GoogleAuthProvider.credentialFromResult(res)?.accessToken || "";
  sender.until = Date.now() + 50 * 60e3;
  if (!sender.token) throw new Error("لم يصل إذن الإرسال من Google");
  return sender.token;
}
// رسالة لكل الهواتف. الإذن يُطلب أولاً: نافذة Google لا تُفتح إلا من ضغطة.
async function fcm(message) {
  const token = await sendToken();
  const r = await fetch(`https://fcm.googleapis.com/v1/projects/${cfg.projectId}/messages:send`, {
    method: "POST", headers: { Authorization: "Bearer " + token, "Content-Type": "application/json" },
    body: JSON.stringify({ message: { topic: "all_users", ...message } }),
  });
  if (!r.ok) {
    sender.token = "";
    throw new Error(r.status === 401 || r.status === 403 ? "حساب Google الذي اخترته لا يملك صلاحية الإرسال، أو لم توافق على إذن الإشعارات" : "رفض خادم الإشعارات الإرسال (" + r.status + ")");
  }
}

// موعد قريب: يصل النص والموعد إلى الهاتف الآن، وهو يعرضه في وقته (TimedNotices.kt). أبعد من ذلك يتولاه الخادم (scheduled_push.py، HORIZON).
const PHONE_WINDOW = 12 * 3600e3;
// at = 0 إلغاء. collapse_key: من كان هاتفه مغلقاً تصله آخر رسالة وحدها.
const toPhones = (id, at, title = "", body = "") => fcm({
  data: { "notice.id": id, "notice.at": String(at), "notice.rev": String(Date.now()), "notice.title": title, "notice.body": body },
  android: { priority: "high", collapse_key: "notice-" + id, ttl: `${Math.max(3600, Math.ceil(((at || Date.now() + PHONE_WINDOW) - Date.now()) / 1000) + 3600)}s` },
});
const onPhones = (r) => !!r?.phonesAt && r.phonesAt.toMillis() > Date.now();

async function sendNow(title, body) {
  // الرسالة نفسها في tools/push/scheduled_push.py.
  await fcm({ notification: { title, body }, data: { "nav.open": "inbox" }, android: { priority: "high", notification: { channel_id: "announcements_v2", default_sound: true } } });
  // وصلت الرسالة. ما يلي سجل فقط، فلا يظهر فشله كأن الإشعار لم يُرسل.
  const at = Date.now();
  try {
    const ref = await addDoc(collection(db, "admin_push_schedule"), {
      title, body, repeat: "none", active: false, sendAt: Timestamp.fromMillis(at), lastSentAt: Timestamp.fromMillis(at),
      createdAt: serverTimestamp(), updatedAt: serverTimestamp(), updatedBy: auth.currentUser.uid,
    });
    const INBOX = doc(db, "appSettings", "v2_inbox");
    await runTransaction(db, async (tx) => {
      const cur = JSON.parse((await tx.get(INBOX)).data()?.json || "[]").filter((x) => at - x.at < 30 * 864e5);
      tx.set(INBOX, { json: JSON.stringify([{ id: `${ref.id}-${at}`, title, body, at }, ...cur].slice(0, 40)) }, { merge: true });
    });
    toast("أُرسل الآن");
  } catch (e) { toast("أُرسل، لكن تعذّر تسجيله في الصندوق: " + (e.code || e.message)); }
}

// ---------- الإشعارات المجدولة ----------
const REPEAT = [["none", "مرة واحدة"], ["daily", "يومياً"], ["weekly", "أسبوعياً"]];
function localInput(d) { const p = (n) => String(n).padStart(2, "0"); return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}T${p(d.getHours())}:${p(d.getMinutes())}`; }
async function loadPush(sec) {
  const snap = await getDocs(collection(db, "admin_push_schedule"));
  const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() })).sort((a, b) => (b.active - a.active) || ((a.sendAt?.toMillis() || 0) - (b.sendAt?.toMillis() || 0)));
  sec.innerHTML = `<div class="toolbar"><div><h2>الإشعارات المجدولة</h2>
    <p class="muted">تصل لكل من ثبّت مَحيّاي 2.0 بصوت. «إرسال الآن» يخرج فوراً، ويطلب إذن Google أول مرة. والمجدول بتوقيت هذا الجهاز: لو موعده خلال ١٢ ساعة يُطلب إذن Google عند الحفظ، فيصل للهواتف ويظهر في وقته.</p></div>
    <div class="row"><button class="btn" id="pushNow">إرسال الآن</button><button class="btn primary" id="pushAdd">إشعار مجدول جديد</button></div></div>
    <table><tr><th>العنوان والنص</th><th>الموعد</th><th>التكرار</th><th>الحالة</th><th>آخر إرسال</th><th></th></tr>
    ${rows.map((r) => `<tr><td><b>${esc(r.title)}</b><div class="muted pre">${esc(r.body)}</div></td><td>${fmt(r.sendAt)}</td>
      <td>${esc((REPEAT.find((x) => x[0] === r.repeat) || [, r.repeat])[1])}</td>
      <td><span class="pill ${r.active ? "on" : ""}">${onPhones(r) ? "على الهواتف" : r.phonesAt && r.active && r.phonesAt.toMillis() === r.sendAt?.toMillis() ? "ظهر في موعده" : r.active ? "مفعّل" : r.repeat === "none" && r.lastSentAt ? "أُرسل" : "متوقف"}</span></td><td>${fmt(r.lastSentAt)}</td>
      <td class="row"><button class="btn small" data-edit="${esc(r.id)}">تعديل</button><button class="btn small" data-copy="${esc(r.id)}">نسخ</button><button class="btn small danger" data-del="${esc(r.id)}">حذف</button></td></tr>`).join("") || `<tr><td colspan="6" class="muted">لا إشعارات بعد.</td></tr>`}
    </table>`;
  // صندوق الإشعارات في التطبيق: ما أُرسل فعلاً. السحب يخفيه عن الجميع، ولا يلغي إشعاراً وصل للهاتف.
  const INBOX = doc(db, "appSettings", "v2_inbox");
  const inbox = JSON.parse((await getDoc(INBOX)).data()?.json || "[]");
  sec.insertAdjacentHTML("beforeend", `<h2 style="margin-top:28px">صندوق الإشعارات في التطبيق</h2><p class="muted">آخر ما أُرسل، كما يراه المستخدم في صفحة «الإشعارات» ٣٠ يوماً. السحب يخفيه عن الجميع.</p>
    <table><tr><th>الإشعار</th><th>أُرسل</th><th></th></tr>${inbox.map((x) => `<tr><td><b>${esc(x.title)}</b><div class="muted pre">${esc(x.body)}</div></td><td>${fmt(x.at)}</td><td><button class="btn small danger" data-pull="${esc(x.id)}">اسحبه</button></td></tr>`).join("") || '<tr><td colspan="3" class="muted">لم يُرسل شيء بعد.</td></tr>'}</table>`);
  // المستند واحد لكل فتحة نموذج: لو تعذّر الإرسال وأُعيد الحفظ لا يتكرر الإشعار.
  const edit = (r, now = false, ref = r?.id ? doc(db, "admin_push_schedule", r.id) : doc(collection(db, "admin_push_schedule"))) => form(r?.id ? "تعديل الإشعار" : (now ? "إرسال إشعار الآن" : "إشعار مجدول جديد"), [
    { key: "title", label: "العنوان (حتى ٨٠ حرفاً)", value: r?.title, required: true, max: 80 },
    { key: "body", label: "النص (حتى ٤٠٠ حرف)", type: "textarea", value: r?.body, required: true, max: 400 },
    ...(now ? [] : [
      { key: "sendAt", label: "الموعد", type: "datetime-local", value: localInput(r?.id && r.sendAt ? r.sendAt.toDate() : new Date(Date.now() + 3600e3)), required: true },
      { key: "repeat", label: "التكرار", type: "select", options: REPEAT, value: r?.repeat || "none" },
      { key: "active", label: "مفعّل", type: "checkbox", value: r ? r.active : true },
    ]),
  ], async (v) => {
    if (now) { await sendNow(v.title, v.body); return openTab("push"); }
    const data = {
      title: v.title, body: v.body,
      sendAt: Timestamp.fromDate(new Date(v.sendAt)),
      repeat: v.repeat, active: v.active,
      updatedAt: serverTimestamp(), updatedBy: auth.currentUser.uid,
    };
    const at = data.sendAt.toMillis();
    if (v.active && v.repeat === "none" && at <= Date.now()) throw new Error("الموعد فات. اختر موعداً قادماً أو استخدم «إرسال الآن».");
    const near = v.active && at > Date.now() && at - Date.now() <= PHONE_WINDOW;
    // phonesAt يخبر الخادم أن هذا الموعد وصل للهواتف فلا يرسله ثانية. يُكتب بعد نجاح الإرسال.
    if (near || onPhones(r)) await sendToken();
    await setDoc(ref, { ...data, ...(r?.id ? {} : { createdAt: serverTimestamp() }) }, { merge: true });
    if (near) { await toPhones(ref.id, at, v.title, v.body); await setDoc(ref, { phonesAt: data.sendAt }, { merge: true }); }
    else if (onPhones(r)) { await toPhones(ref.id, 0); await setDoc(ref, { phonesAt: null }, { merge: true }); }
    toast(near ? "حُفظ ووصل للهواتف، ويظهر في موعده" : "حُفظ"); openTab("push");
  }, now ? '<p class="muted">يصل فوراً لكل من ثبّت مَحيّاي 2.0، ولا يمكن إلغاؤه بعد الإرسال.</p>' : "", now ? "أرسل الآن" : "حفظ");
  $("pushAdd").onclick = () => edit(null);
  $("pushNow").onclick = () => edit(null, true);
  sec.onclick = (e) => {
    if (e.target.dataset.pull) return confirmDo("سحب الإشعار من صندوق كل المستخدمين؟", async () => {
      await runTransaction(db, async (tx) => {
        const cur = JSON.parse((await tx.get(INBOX)).data()?.json || "[]");
        tx.set(INBOX, { json: JSON.stringify(cur.filter((x) => x.id !== e.target.dataset.pull)) }, { merge: true });
      });
      // ما عرضته الهواتف بنفسها محفوظ عندها أيضاً، فيُسحب برسالة.
      const shown = rows.find((x) => x.phonesAt && `${x.id}-${x.phonesAt.toMillis()}` === e.target.dataset.pull);
      if (shown) await toPhones(shown.id, 0);
      toast("سُحب"); openTab("push");
    });
    if (e.target.dataset.copy) { const { title, body, repeat } = rows.find((x) => x.id === e.target.dataset.copy); return edit({ title, body, repeat, active: true }); }
    const id = e.target.dataset.edit || e.target.dataset.del; if (!id) return;
    const r = rows.find((x) => x.id === id);
    if (e.target.dataset.edit) edit(r);
    else confirmDo(`حذف «${r.title}»؟`, async () => { if (onPhones(r)) await toPhones(id, 0); await deleteDoc(doc(db, "admin_push_schedule", id)); toast("حُذف"); openTab("push"); });
  };
}

// ---------- الأذكار ----------
// الكتالوج كله في مستند واحد (azkar/v2_catalog) يقرؤه التطبيق 2.0 مرة كل ٦ ساعات. أذكار 1.3.1 لا تُمس.
const CATALOG = () => doc(db, "azkar", "v2_catalog");
const adhkarView = { chapter: 1, term: "", stopped: false };
async function loadAdhkar(sec) {
  const snap = await getDoc(CATALOG());
  const published = snap.exists();
  let rev = published ? snap.data().rev || 0 : 0;
  let cat = published ? JSON.parse(snap.data().json)
    : await (await fetch("../composeResources/com.mahyay.shared.ui.res/files/adhkar/adhkar.json", { cache: "no-cache" })).json();

  // الحفظ ينشر فوراً. rev يمنع أن يكتب مديران فوق بعضهما، والنسخة السابقة تُحفظ للتراجع.
  async function publish(next, msg) {
    const bad = Adhkar.problem(next);
    if (bad) throw new Error(bad);
    await runTransaction(db, async (tx) => {
      const cur = await tx.get(CATALOG());
      if ((cur.exists() ? cur.data().rev || 0 : 0) !== rev) throw new Error("عدّلها مدير آخر الآن. حدّث الصفحة ثم أعد التعديل");
      if (cur.exists()) tx.set(doc(db, "azkar", "v2_previous"), cur.data());
      tx.set(CATALOG(), { json: JSON.stringify(next), rev: rev + 1, count: next.entries.filter((e) => !e.hidden).length, updatedAt: serverTimestamp(), updatedBy: auth.currentUser.uid });
    });
    rev += 1; cat = next; toast(msg); render();
  }
  const quiet = (p) => p.catch((e) => toast("تعذّر: " + (e.code || e.message)));

  function render() {
    const stoppedCount = cat.entries.filter((e) => e.hidden).length;
    const t = adhkarView.term.trim();
    const plain = (s) => (s || "").replace(/[\u064B-\u065F\u0670\u0640\u06D6-\u06ED]/g, "").replace(/[أإآٱ]/g, "ا");
    const rows = cat.entries.filter((e) => adhkarView.stopped ? e.hidden : t ? plain([e.title, e.text.text, e.takhrij, e.note].join(" ")).includes(plain(t)) : e.chapterNumber === adhkarView.chapter);
    const ordered = !adhkarView.stopped && !t;
    const chapterName = (n) => cat.chapters.find((c) => c.number === n)?.title || "";
    $("adhkarBody").innerHTML = `
      <div class="chips">${cat.chapters.map((c) => `<button class="chip ${ordered && c.number === adhkarView.chapter ? "active" : ""}" data-chapter="${c.number}">${esc(c.title)} <small>${ar(cat.entries.filter((e) => e.chapterNumber === c.number && !e.hidden).length)}</small></button>`).join("")}
        <button class="chip warn ${adhkarView.stopped ? "active" : ""}" data-stopped="1">موقوفة <small>${ar(stoppedCount)}</small></button></div>
      ${ordered ? `<div class="row" style="margin-bottom:10px"><button class="btn small" data-chapter-edit="${adhkarView.chapter}">تعديل اسم الباب</button><button class="btn small danger" data-chapter-del="${adhkarView.chapter}">حذف الباب</button></div>` : ""}
      ${rows.map((e) => `<article class="dhikr ${e.hidden ? "stopped" : ""}">
        ${ordered ? `<div class="order"><button data-up="${esc(e.id)}" aria-label="لأعلى">▲</button><b>${ar(e.order)}</b><button data-down="${esc(e.id)}" aria-label="لأسفل">▼</button></div>` : ""}
        <div class="body">
          ${e.title ? `<b>${esc(e.title)}</b>` : ""}${ordered ? "" : `<span class="muted">${esc(chapterName(e.chapterNumber))}</span>`}
          <div class="text ${e.text.sourceId === "tanzil" ? "quran" : ""}">${esc(e.text.text)}</div>
          <div><span class="pill on">العدد: ${ar(e.repetitions)}</span> ${e.text.sourceId === "tanzil" ? '<span class="pill">قرآن: نص المصحف</span>' : ""}</div>
          <div class="muted">التخريج: ${esc(e.takhrij || "—")}${e.narrator ? " — الراوي: " + esc(e.narrator) : ""}${e.grade ? " — " + esc(e.grade) : ""}</div>
          ${e.hidden ? `<div class="error">موقوف: ${esc(e.hidden)}</div>` : ""}
        </div>
        <div class="acts"><button class="btn small" data-edit="${esc(e.id)}">تعديل</button><button class="btn small danger" data-del="${esc(e.id)}">حذف</button></div>
      </article>`).join("") || '<p class="muted">لا أذكار هنا.</p>'}`;
  }

  const edit = (e) => form(e ? "تعديل الذكر" : "ذكر جديد", [
    { key: "chapterNumber", label: "الباب", type: "select", options: cat.chapters.map((c) => [c.number, c.title]), value: e?.chapterNumber || adhkarView.chapter },
    { key: "title", label: "العنوان (اختياري، مثل: دعاء دخول المسجد)", value: e?.title },
    ...(e?.text.sourceId === "tanzil" ? [] : [{ key: "text", label: "نص الذكر (منقول حرفياً من مصدره)", type: "textarea", value: e?.text.text, required: true }]),
    { key: "takhrij", label: "التخريج: الكتاب ورقم الحديث (مثل: مسلم (٢٧٢٣)، وأبو داود (٥٠٧١))", value: e?.takhrij },
    { key: "narrator", label: "الراوي", value: e?.narrator },
    { key: "grade", label: "الحكم (مثل: صحّحه الألباني). لا يلزم للبخاري ومسلم", value: e?.grade },
    { key: "repetitions", label: "العدد", type: "number", min: 1, maxNum: 1000, value: e?.repetitions || 1, required: true },
    { key: "order", label: "الترتيب داخل الباب (فارغ = في الآخر)", type: "number", min: 1, maxNum: 500, value: e?.order || "" },
    { key: "note", label: "لفظ الحديث أو فضله (اختياري)", type: "textarea", value: e?.note },
    { key: "stopped", label: "إيقاف ظهوره في التطبيق", type: "checkbox", value: !!e?.hidden },
    { key: "hidden", label: "سبب الإيقاف", value: e?.hidden },
  ], async (v) => {
    await publish(Adhkar.saveEntry(cat, e?.id, v), "حُفظ ونُشر");
  });

  sec.innerHTML = `<div class="toolbar"><div><h2>الأذكار</h2>
    <p class="muted">كل حفظ يُنشر فوراً، ويصل إلى مَحيّاي 2.0 خلال ٦ ساعات. لا يظهر ذكر بلا تخريج برقم. ${published ? `آخر تعديل: ${fmt(snap.data().updatedAt)}` : "لم تُعدَّل بعد: هذه النسخة المدمجة في التطبيق."}</p></div>
    <div class="row"><button class="btn" id="chapterAdd">باب جديد</button>${published ? '<button class="btn" id="adhkarUndo">تراجع عن آخر تعديل</button>' : ""}<button class="btn primary" id="dhikrAdd">ذكر جديد</button></div></div>
    <input id="adhkarSearch" placeholder="بحث في النص أو العنوان أو التخريج" value="${esc(adhkarView.term)}" style="margin-bottom:10px"><div id="adhkarBody"></div>`;
  render();
  $("adhkarSearch").oninput = (e) => { adhkarView.term = e.target.value; adhkarView.stopped = false; render(); };
  $("dhikrAdd").onclick = () => edit(null);
  const chapterForm = (c) => form(c ? "اسم الباب" : "باب جديد", [{ key: "title", label: "الاسم", value: c?.title, required: true, max: 60 }],
    (v) => publish(Adhkar.saveChapter(cat, c?.number, v.title), "حُفظ"));
  $("chapterAdd").onclick = () => chapterForm(null);
  if ($("adhkarUndo")) $("adhkarUndo").onclick = () => confirmDo("الرجوع إلى النسخة السابقة لآخر تعديل؟", async () => {
    const prev = await getDoc(doc(db, "azkar", "v2_previous"));
    if (!prev.exists()) throw new Error("لا نسخة سابقة");
    await publish(JSON.parse(prev.data().json), "عادت النسخة السابقة");
  });
  sec.onclick = (ev) => {
    const b = ev.target.closest("button"); if (!b) return;
    const d = b.dataset; const find = (id) => cat.entries.find((x) => x.id === id);
    if (d.chapter) { adhkarView.chapter = Number(d.chapter); adhkarView.stopped = false; adhkarView.term = ""; $("adhkarSearch").value = ""; render(); }
    else if (d.stopped) { adhkarView.stopped = true; render(); }
    else if (d.up) quiet(publish(Adhkar.move(cat, d.up, -1), "تغيّر الترتيب"));
    else if (d.down) quiet(publish(Adhkar.move(cat, d.down, 1), "تغيّر الترتيب"));
    else if (d.edit) edit(find(d.edit));
    else if (d.del) confirmDo("حذف هذا الذكر من التطبيق؟ يمكنك «إيقاف ظهوره» بدلاً من الحذف.", () => publish(Adhkar.removeEntry(cat, d.del), "حُذف"));
    else if (d.chapterEdit) chapterForm(cat.chapters.find((c) => c.number === Number(d.chapterEdit)));
    else if (d.chapterDel) confirmDo("حذف هذا الباب؟", async () => { const next = Adhkar.removeChapter(cat, Number(d.chapterDel)); adhkarView.chapter = 1; await publish(next, "حُذف الباب"); });
  };
}

// ---------- المناسبات ----------
async function loadOccasions(sec) {
  const snap = await getDocs(collection(db, "occasions"));
  const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() })).sort((a, b) => (a.hijriMonth - b.hijriMonth) || ((a.hijriDay || 0) - (b.hijriDay || 0)));
  sec.innerHTML = `<div class="toolbar"><div><h2>المناسبات</h2><p class="muted">تظهر في التطبيقين (1.3.1 و2.0). المحتوى الشرعي ينقل حرفياً من مصدره مع ذكر المصدر والرقم. إن لم يُعرف اليوم يقيناً فاترك اليوم فارغاً.</p></div>
    <button class="btn primary" id="occAdd">مناسبة جديدة</button></div>
    <table><tr><th>التاريخ</th><th>المناسبة</th><th>الدليل</th><th>تذكير</th><th></th></tr>
    ${rows.map((r) => `<tr><td>${r.hijriDay ? ar(r.hijriDay) + " " : "طوال "}${esc(MONTHS[r.hijriMonth - 1] || "")}</td>
      <td><b>${esc(r.name)}</b><div class="muted pre">${esc(r.description)}</div></td>
      <td class="pre">${esc(r.evidence || "")}${r.evidenceSource ? `<div class="muted">— ${esc(r.evidenceSource)}</div>` : ""}</td>
      <td>${r.remindDaysBefore != null ? ar(r.remindDaysBefore) + " يوم" : "—"}</td>
      <td class="row"><button class="btn small" data-edit="${esc(r.id)}">تعديل</button><button class="btn small danger" data-del="${esc(r.id)}">حذف</button></td></tr>`).join("")}
    </table>`;
  const edit = (r) => form(r ? "تعديل المناسبة" : "مناسبة جديدة", [
    { key: "name", label: "الاسم", value: r?.name, required: true },
    { key: "description", label: "الوصف", type: "textarea", value: r?.description },
    { key: "hijriMonth", label: "الشهر الهجري", type: "select", options: MONTHS.map((m, i) => [i + 1, m]), value: r?.hijriMonth || 1 },
    { key: "hijriDay", label: "اليوم (فارغ = الشهر كله)", type: "number", min: 1, maxNum: 30, value: r?.hijriDay || "" },
    { key: "evidence", label: "الدليل (منقول حرفياً)", type: "textarea", value: r?.evidence },
    { key: "evidenceSource", label: "مصدر الدليل ورقمه", value: r?.evidenceSource },
    { key: "remindDaysBefore", label: "التذكير قبلها بكم يوم (فارغ = بلا تذكير)", type: "number", min: 0, maxNum: 30, value: r?.remindDaysBefore ?? "" },
  ], async (v) => {
    const num = (s) => (s === "" ? null : Number(s));
    const data = {
      name: v.name, description: v.description, hijriMonth: Number(v.hijriMonth), hijriDay: num(v.hijriDay),
      evidence: v.evidence || null, evidenceSource: v.evidenceSource || null, remindDaysBefore: num(v.remindDaysBefore),
    };
    if (r) {
      // كما تفعل لوحة 1.3.1: الفارغ يُحذف، وما لا تعرفه اللوحة من حقول لا يُمس.
      const upd = {}; for (const [k, val] of Object.entries(data)) upd[k] = val == null ? deleteField() : val;
      await updateDoc(doc(db, "occasions", r.id), upd);
    } else {
      await addDoc(collection(db, "occasions"), Object.fromEntries(Object.entries(data).filter(([, val]) => val != null)));
    }
    toast("حُفظت"); openTab("occasions");
  });
  $("occAdd").onclick = () => edit(null);
  sec.onclick = (e) => {
    const id = e.target.dataset.edit || e.target.dataset.del; if (!id) return;
    const r = rows.find((x) => x.id === id);
    if (e.target.dataset.edit) edit(r);
    else confirmDo(`حذف «${r.name}» من التطبيقين؟`, async () => { await deleteDoc(doc(db, "occasions", id)); toast("حُذفت"); openTab("occasions"); });
  };
}

// ---------- المستخدمون ----------
async function loadUsers(sec) {
  const snap = await getDocs(collection(db, "users"));
  const all = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
  const render = (term) => {
    const t = term.trim().toLowerCase();
    const rows = all.filter((u) => !t || (u.email || "").toLowerCase().includes(t) || (u.displayName || "").toLowerCase().includes(t))
      .sort((a, b) => (b.role === "admin") - (a.role === "admin") || (b.createdAt?.toMillis?.() || 0) - (a.createdAt?.toMillis?.() || 0));
    $("userRows").innerHTML = rows.map((u) => `<tr><td><b>${esc(u.displayName || "—")}</b><div class="muted">${esc(u.email || "")}</div></td>
      <td><span class="pill ${u.role === "admin" ? "admin" : ""}">${u.role === "admin" ? "مسؤول" : "مستخدم"}</span></td>
      <td>${ar(u.stats?.points ?? 0)}</td><td>${fmt(u.createdAt)}</td><td>${fmt(u.lastLoginAt || u.updatedAt)}</td>
      <td>${u.id === auth.currentUser.uid ? '<span class="muted">أنت</span>' : `<button class="btn small" data-role="${esc(u.id)}">${u.role === "admin" ? "إزالة الإدارة" : "جعله مسؤولاً"}</button>`}</td></tr>`).join("");
  };
  sec.innerHTML = `<div class="toolbar"><h2>المستخدمون (${ar(all.length)})</h2><input id="userSearch" placeholder="بحث بالاسم أو البريد" style="max-width:280px"></div>
    <table><tr><th>المستخدم</th><th>الدور</th><th>النقاط</th><th>التسجيل</th><th>آخر نشاط</th><th></th></tr><tbody id="userRows"></tbody></table>`;
  render("");
  $("userSearch").oninput = (e) => render(e.target.value);
  sec.onclick = (e) => {
    const id = e.target.dataset.role; if (!id) return;
    const u = all.find((x) => x.id === id); const next = u.role === "admin" ? "user" : "admin";
    confirmDo(next === "admin" ? `منح «${u.email || u.displayName}» صلاحية الإدارة الكاملة؟` : `إزالة صلاحية الإدارة من «${u.email || u.displayName}»؟`, async () => {
      await updateDoc(doc(db, "users", id), { role: next, updatedAt: serverTimestamp() });
      u.role = next; render($("userSearch").value); toast("تم");
    });
  };
}

// ---------- طلبات الحذف ----------
async function loadDeletions(sec) {
  const snap = await getDocs(collection(db, "account_deletion_requests"));
  // 1.3.1 تكتب requestedAt، و2.0 تكتب createdAt.
  const when = (r) => r.requestedAt || r.createdAt;
  const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() })).sort((a, b) => (a.status !== "pending") - (b.status !== "pending") || (when(b)?.toMillis?.() || 0) - (when(a)?.toMillis?.() || 0));
  const label = { pending: "معلّق", completed: "نُفّذ", rejected: "مرفوض" };
  sec.innerHTML = `<h2>طلبات حذف الحسابات</h2>
    <p class="muted">لكل طلب خطوتان: احذف الدخول من <a href="https://console.firebase.google.com/project/${esc(cfg.projectId)}/authentication/users" target="_blank" rel="noopener">Firebase Authentication</a> (ابحث بالمعرّف المكتوب تحت الاسم، فالبريد في الطلب يكتبه صاحبه ولا يُعتمد عليه)، ثم اضغط «احذف بياناته». المهلة المعلنة للمستخدم ٣٠ يوماً.</p>
    <table><tr><th>المستخدم</th><th>السبب</th><th>التاريخ</th><th>الحالة</th><th></th></tr>
    ${rows.map((r) => `<tr><td>${esc(r.userName || "")} ${esc(r.email || r.userEmail || "")}<div class="muted">${esc(r.userId)}</div></td><td class="pre">${esc(r.reason || "—")}</td>
      <td>${fmt(when(r))}${r.status === "pending" && when(r)?.toMillis ? `<div class="${Date.now() - when(r).toMillis() > 20 * 864e5 ? "error" : "muted"}">باقٍ ${ar(Math.max(0, 30 - Math.floor((Date.now() - when(r).toMillis()) / 864e5)))} يوماً</div>` : ""}</td>
      <td><span class="pill ${r.status === "pending" ? "admin" : "on"}">${esc(label[r.status] || r.status)}</span></td>
      <td class="row">${r.status === "pending" ? `<button class="btn small danger" data-wipe="${esc(r.id)}">احذف بياناته</button><button class="btn small" data-reject="${esc(r.id)}">رفض</button>` : ""}</td></tr>`).join("") || `<tr><td colspan="5" class="muted">لا طلبات.</td></tr>`}
    </table>`;
  const close = async (id, status) => {
    await updateDoc(doc(db, "account_deletion_requests", id), { status, processedAt: serverTimestamp(), processedBy: auth.currentUser.uid });
    openTab("deletions"); refreshBadges();
  };
  sec.onclick = (e) => {
    const d = e.target.dataset;
    if (d.reject) confirmDo("رفض الطلب؟", async () => { await close(d.reject, "rejected"); toast("رُفض"); });
    if (!d.wipe) return;
    const r = rows.find((x) => x.id === d.wipe);
    // حذف نهائي: يُكتب المعرّف للتأكيد (البريد في الطلب من صاحبه)، ولا يُحذف حساب مدير من هنا.
    form("حذف بيانات المستخدم نهائياً", [
      { key: "confirm", label: `اكتب معرّف المستخدم للتأكيد: ${r.userId}`, required: true },
      { key: "auth", label: "حذفت دخوله من Firebase Authentication", type: "checkbox" },
    ], async (v) => {
      if (v.confirm !== String(r.userId)) throw new Error("المعرّف غير مطابق");
      if (!v.auth) throw new Error("احذف الدخول أولاً، وإلا عاد مستنده عند أول فتح");
      const ref = doc(db, "users", r.userId);
      const u = await getDoc(ref);
      if (u.data()?.role === "admin") throw new Error("هذا حساب مدير. أزل الإدارة عنه أولاً");
      for (const g of (await getDocs(collection(db, "users", r.userId, "goals"))).docs) await deleteDoc(g.ref);
      if (u.exists()) await deleteDoc(ref);
      await close(r.id, "completed"); toast("حُذفت بياناته");
    }, '<p class="error">يُحذف سجل عباداته وأهدافه ونقاطه، ولا يمكن التراجع.</p>');
  };
}

// ---------- الملاحظات ----------
// الصورة يكتبها المستخدم، فلا يُعرض إلا JPEG بترميز base64 خالص.
function reportImage(v) {
  return typeof v === "string" && /^data:image\/jpeg;base64,[A-Za-z0-9+/=]+$/.test(v) ? `<img class="shot" alt="صورة البلاغ" src="${v}">` : "";
}
async function loadFeedback(sec) {
  let snap;
  try { snap = await getDocs(query(collection(db, "feedbacks"), orderBy("createdAt", "desc"), limit(200))); }
  catch (_) { snap = await getDocs(collection(db, "feedbacks")); }
  const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
  const mail = (r) => r.email || r.userEmail || "";
  const render = (all) => {
    const list = rows.filter((r) => all || r.status !== "handled");
    $("fbRows").innerHTML = list.map((r) => `<tr><td class="pre">${r.type === "error_report" ? '<span class="pill admin">بلاغ خطأ</span>\n' : ""}${esc(r.message || r.text || "")}${reportImage(r.image)}</td>
      <td>${esc(mail(r) || r.userId || "")}${r.appVersion ? `<div class="muted">${esc(r.appVersion)}</div>` : ""}</td><td>${fmt(r.createdAt)}</td>
      <td class="row">${mail(r) ? `<a class="btn small" href="mailto:${encodeURIComponent(mail(r))}?subject=${encodeURIComponent("بخصوص ملاحظتك في مَحيّاي")}">رد بالبريد</a>` : ""}
        <button class="btn small" data-handled="${esc(r.id)}">${r.status === "handled" ? "أعدها جديدة" : "عولجت"}</button><button class="btn small danger" data-del="${esc(r.id)}">حذف</button></td></tr>`).join("")
      || `<tr><td colspan="4" class="muted">${rows.length ? "كل الملاحظات عولجت." : "لا ملاحظات."}</td></tr>`;
  };
  sec.innerHTML = `<div class="toolbar"><h2>ملاحظات المستخدمين وبلاغات الأخطاء</h2><label class="row"><input type="checkbox" id="fbAll" style="width:auto"> أظهر ما عولج</label></div>
    <table><thead><tr><th>الملاحظة</th><th>المرسل</th><th>التاريخ</th><th></th></tr></thead><tbody id="fbRows"></tbody></table>`;
  render(false);
  $("fbAll").onchange = (e) => render(e.target.checked);
  sec.onclick = (e) => {
    const { handled, del } = e.target.dataset;
    if (handled) {
      const r = rows.find((x) => x.id === handled); const status = r.status === "handled" ? "new" : "handled";
      updateDoc(doc(db, "feedbacks", handled), { status, handledAt: serverTimestamp(), handledBy: auth.currentUser.uid })
        .then(() => { r.status = status; render($("fbAll").checked); refreshBadges(); toast("تم"); }).catch((x) => toast("تعذّر: " + (x.code || x.message)));
    }
    if (del) confirmDo("حذف الملاحظة نهائياً؟", async () => { await deleteDoc(doc(db, "feedbacks", del)); toast("حُذفت"); openTab("feedback"); refreshBadges(); });
  };
}
