// لوحة تحكم مَحيّاي (ويب فقط). Firebase JS SDK من gstatic، والصلاحية تفرضها قواعد Firestore (isAdmin).
import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  getAuth, onAuthStateChanged, signInWithPopup, GoogleAuthProvider, signInWithEmailAndPassword, signOut,
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import {
  getFirestore, collection, getDocs, getDoc, doc, addDoc, updateDoc, setDoc, deleteDoc, deleteField,
  serverTimestamp, Timestamp, query, orderBy, limit,
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";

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
  openTab("stats");
});

// ---------- الأقسام ----------
const loaders = { stats: loadStats, push: loadPush, occasions: loadOccasions, users: loadUsers, deletions: loadDeletions, feedback: loadFeedback };
$("tabs").onclick = (e) => { const b = e.target.closest("button[data-tab]"); if (b) openTab(b.dataset.tab); };
function openTab(name) {
  for (const b of $("tabs").querySelectorAll("button")) b.classList.toggle("active", b.dataset.tab === name);
  for (const k of Object.keys(loaders)) $("tab-" + k).hidden = k !== name;
  const sec = $("tab-" + name);
  sec.innerHTML = '<p class="muted">جارٍ التحميل…</p>';
  loaders[name](sec).catch((e) => { sec.innerHTML = `<p class="error">تعذّر التحميل: ${esc(e.code || e.message)}</p>`; });
}

// نافذة نموذج عامة: fields = [{key,label,type,value,options,required,max}]
function form(title, fields, onSave, extra = "") {
  const f = $("dlgForm");
  f.innerHTML = `<h2>${esc(title)}</h2>` + fields.map((x) => {
    const v = x.value ?? "";
    const attrs = `name="${x.key}" ${x.required ? "required" : ""} ${x.max ? `maxlength="${x.max}"` : ""}`;
    if (x.type === "textarea") return `<label>${esc(x.label)}<textarea ${attrs}>${esc(v)}</textarea></label>`;
    if (x.type === "select") return `<label>${esc(x.label)}<select ${attrs}>${x.options.map(([ov, ol]) => `<option value="${esc(ov)}" ${String(ov) === String(v) ? "selected" : ""}>${esc(ol)}</option>`).join("")}</select></label>`;
    if (x.type === "checkbox") return `<label class="row"><input type="checkbox" name="${x.key}" ${v ? "checked" : ""} style="width:auto"> ${esc(x.label)}</label>`;
    return `<label>${esc(x.label)}<input type="${x.type || "text"}" ${attrs} value="${esc(v)}" ${x.min != null ? `min="${x.min}"` : ""} ${x.maxNum != null ? `max="${x.maxNum}"` : ""}></label>`;
  }).join("") + extra + `<p class="error" id="dlgErr"></p><div class="row"><button class="btn primary" value="save">حفظ</button><button class="btn" value="cancel" formnovalidate>إلغاء</button></div>`;
  const dlg = $("dlg");
  f.onsubmit = async (e) => {
    if (e.submitter?.value !== "save") return;
    e.preventDefault();
    const data = {};
    for (const x of fields) data[x.key] = x.type === "checkbox" ? f.elements[x.key].checked : f.elements[x.key].value.trim();
    try { await onSave(data); dlg.close(); } catch (err) { $("dlgErr").textContent = "تعذّر الحفظ: " + (err.code || err.message); }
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
  const recent = users.docs.filter((d) => { const t = d.data().lastLoginAt || d.data().updatedAt; return t?.toMillis && t.toMillis() > week; }).length;
  const pending = del.docs.filter((d) => d.data().status === "pending").length;
  const admins = users.docs.filter((d) => d.data().role === "admin").length;
  const stat = (n, l) => `<div class="stat"><b>${ar(n)}</b>${esc(l)}</div>`;
  sec.innerHTML = `<h2>نظرة عامة</h2><div class="grid">
    ${stat(users.size, "مستخدم مسجّل")}${stat(recent, "نشطون آخر ٧ أيام")}${stat(admins, "مسؤول")}
    ${stat(occ.size, "مناسبة")}${stat(push.docs.filter((d) => d.data().active).length, "إشعار مجدول مفعّل")}
    ${stat(pending, "طلب حذف معلّق")}${stat(fb.size, "ملاحظة")}
    ${g?.exists() ? stat(g.data().totalUsers ?? "—", "إجمالي المستخدمين (عدّاد 1.3.1)") : ""}
  </div>`;
}

// ---------- الإشعارات المجدولة ----------
const REPEAT = [["none", "مرة واحدة"], ["daily", "يومياً"], ["weekly", "أسبوعياً"]];
function localInput(d) { const p = (n) => String(n).padStart(2, "0"); return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}T${p(d.getHours())}:${p(d.getMinutes())}`; }
async function loadPush(sec) {
  const snap = await getDocs(collection(db, "admin_push_schedule"));
  const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() })).sort((a, b) => (b.active - a.active) || ((a.sendAt?.toMillis() || 0) - (b.sendAt?.toMillis() || 0)));
  sec.innerHTML = `<div class="toolbar"><div><h2>الإشعارات المجدولة</h2>
    <p class="muted">تصل لكل من ثبّت مَحيّاي 2.0 بصوت. الموعد بتوقيت هذا الجهاز، وقد يتأخر الإرسال حتى ساعة تقريباً. «إرسال الآن» يجعل موعده الآن فيُرسل في أقرب دورة.</p></div>
    <div class="row"><button class="btn" id="pushNow">إرسال الآن</button><button class="btn primary" id="pushAdd">إشعار مجدول جديد</button></div></div>
    <table><tr><th>العنوان والنص</th><th>الموعد</th><th>التكرار</th><th>الحالة</th><th>آخر إرسال</th><th></th></tr>
    ${rows.map((r) => `<tr><td><b>${esc(r.title)}</b><div class="muted pre">${esc(r.body)}</div></td><td>${fmt(r.sendAt)}</td>
      <td>${esc((REPEAT.find((x) => x[0] === r.repeat) || [, r.repeat])[1])}</td>
      <td><span class="pill ${r.active ? "on" : ""}">${r.active ? "مفعّل" : "متوقف"}</span></td><td>${fmt(r.lastSentAt)}</td>
      <td class="row"><button class="btn small" data-edit="${r.id}">تعديل</button><button class="btn small danger" data-del="${r.id}">حذف</button></td></tr>`).join("") || `<tr><td colspan="6" class="muted">لا إشعارات بعد.</td></tr>`}
    </table>`;
  const edit = (r, now = false) => form(r ? "تعديل الإشعار" : (now ? "إرسال إشعار الآن" : "إشعار مجدول جديد"), [
    { key: "title", label: "العنوان (حتى ٨٠ حرفاً)", value: r?.title, required: true, max: 80 },
    { key: "body", label: "النص (حتى ٤٠٠ حرف)", type: "textarea", value: r?.body, required: true, max: 400 },
    ...(now ? [] : [
      { key: "sendAt", label: "الموعد", type: "datetime-local", value: localInput(r?.sendAt?.toDate() || new Date(Date.now() + 3600e3)), required: true },
      { key: "repeat", label: "التكرار", type: "select", options: REPEAT, value: r?.repeat || "none" },
      { key: "active", label: "مفعّل", type: "checkbox", value: r ? r.active : true },
    ]),
  ], async (v) => {
    const data = {
      title: v.title, body: v.body,
      sendAt: Timestamp.fromDate(now ? new Date() : new Date(v.sendAt)),
      repeat: now ? "none" : v.repeat, active: now ? true : v.active,
      updatedAt: serverTimestamp(), updatedBy: auth.currentUser.uid,
    };
    if (r) await setDoc(doc(db, "admin_push_schedule", r.id), data, { merge: true });
    else await addDoc(collection(db, "admin_push_schedule"), { ...data, createdAt: serverTimestamp() });
    toast("حُفظ"); openTab("push");
  });
  $("pushAdd").onclick = () => edit(null);
  $("pushNow").onclick = () => edit(null, true);
  sec.onclick = (e) => {
    const id = e.target.dataset.edit || e.target.dataset.del; if (!id) return;
    const r = rows.find((x) => x.id === id);
    if (e.target.dataset.edit) edit(r);
    else confirmDo(`حذف «${r.title}»؟`, async () => { await deleteDoc(doc(db, "admin_push_schedule", id)); toast("حُذف"); openTab("push"); });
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
      <td class="row"><button class="btn small" data-edit="${r.id}">تعديل</button><button class="btn small danger" data-del="${r.id}">حذف</button></td></tr>`).join("")}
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
      <td>${u.id === auth.currentUser.uid ? '<span class="muted">أنت</span>' : `<button class="btn small" data-role="${u.id}">${u.role === "admin" ? "إزالة الإدارة" : "جعله مسؤولاً"}</button>`}</td></tr>`).join("");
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
  const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() })).sort((a, b) => (a.status !== "pending") - (b.status !== "pending") || (b.requestedAt?.toMillis?.() || 0) - (a.requestedAt?.toMillis?.() || 0));
  const label = { pending: "معلّق", completed: "نُفّذ", rejected: "مرفوض" };
  sec.innerHTML = `<h2>طلبات حذف الحسابات</h2>
    <p class="muted">بعد حذف الحساب يدوياً من Firebase Authentication ومستنداته، علّم الطلب «نُفّذ». اللوحة لا تحذف الحساب نفسه.</p>
    <table><tr><th>المستخدم</th><th>السبب</th><th>التاريخ</th><th>الحالة</th><th></th></tr>
    ${rows.map((r) => `<tr><td>${esc(r.email || r.userEmail || "")}<div class="muted">${esc(r.userId)}</div></td><td class="pre">${esc(r.reason || "")}</td>
      <td>${fmt(r.requestedAt)}</td><td><span class="pill ${r.status === "pending" ? "admin" : "on"}">${esc(label[r.status] || r.status)}</span></td>
      <td class="row">${r.status === "pending" ? `<button class="btn small" data-done="${r.id}">نُفّذ</button><button class="btn small danger" data-reject="${r.id}">رفض</button>` : ""}</td></tr>`).join("") || `<tr><td colspan="5" class="muted">لا طلبات.</td></tr>`}
    </table>`;
  sec.onclick = (e) => {
    const id = e.target.dataset.done || e.target.dataset.reject; if (!id) return;
    const status = e.target.dataset.done ? "completed" : "rejected";
    confirmDo(status === "completed" ? "تعليم الطلب «نُفّذ»؟" : "رفض الطلب؟", async () => {
      await updateDoc(doc(db, "account_deletion_requests", id), { status, processedAt: serverTimestamp(), processedBy: auth.currentUser.uid });
      toast("تم"); openTab("deletions");
    });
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
  sec.innerHTML = `<h2>ملاحظات المستخدمين وبلاغات الأخطاء</h2>
    <table><tr><th>الملاحظة</th><th>المرسل</th><th>التاريخ</th><th></th></tr>
    ${rows.map((r) => `<tr><td class="pre">${r.type === "error_report" ? '<span class="pill admin">بلاغ خطأ</span>\n' : ""}${esc(r.message || r.text || "")}${reportImage(r.image)}</td><td>${esc(r.email || r.userEmail || r.userId || "")}</td><td>${fmt(r.createdAt)}</td>
      <td><button class="btn small danger" data-del="${r.id}">حذف</button></td></tr>`).join("") || `<tr><td colspan="4" class="muted">لا ملاحظات.</td></tr>`}
    </table>`;
  sec.onclick = (e) => {
    const id = e.target.dataset.del; if (!id) return;
    confirmDo("حذف الملاحظة؟", async () => { await deleteDoc(doc(db, "feedbacks", id)); toast("حُذفت"); openTab("feedback"); });
  };
}
