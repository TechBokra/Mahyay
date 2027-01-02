// منطق كتالوج الأذكار: دوال خالصة بلا شبكة ولا صفحة (تُختبر في tools/admin/adhkar.test.mjs).
// الشكل هو نفسه ملف التطبيق files/adhkar/adhkar.json، والتطبيق يرفض أي كتالوج يخالف هذه الشروط ويبقى على المضمّن.
export const MAX_JSON = 900_000; // حد مستند Firestore مليون بايت

const digits = /[0-9٠-٩]/;
const bySeq = (a, b) => a.chapterNumber - b.chapterNumber || a.order - b.order;
const clone = (c) => JSON.parse(JSON.stringify(c));
const newId = () => "a" + Array.from(crypto.getRandomValues(new Uint8Array(10)), (b) => b.toString(16).padStart(2, "0")).join("");

/** ترتيب متصل 1..ن داخل كل باب. */
export function normalize(c) {
  c.entries.sort(bySeq);
  const seen = {};
  for (const e of c.entries) e.order = seen[e.chapterNumber] = (seen[e.chapterNumber] || 0) + 1;
  c.chapters.sort((a, b) => a.number - b.number);
  return c;
}

/** أول خطأ يمنع النشر، أو null. */
export function problem(c) {
  const numbers = new Set(c.chapters.map((x) => x.number));
  const ids = new Set();
  for (const e of c.entries) {
    const name = e.title || e.text.text.slice(0, 40);
    if (!e.text.text.trim()) return "ذكر بلا نص";
    if (!numbers.has(e.chapterNumber)) return `«${name}» في باب غير موجود`;
    if (!Number.isInteger(e.repetitions) || e.repetitions < 1) return `«${name}»: العدد يجب أن يكون ١ أو أكثر`;
    if (!e.hidden && !digits.test(e.takhrij || "")) return `«${name}»: اكتب التخريج باسم الكتاب ورقم الحديث، أو أوقف ظهوره`;
    if (ids.has(e.id)) return "معرّف مكرر";
    ids.add(e.id);
  }
  if (!c.entries.some((e) => !e.hidden)) return "لا يوجد ذكر ظاهر";
  if (new TextEncoder().encode(JSON.stringify(c)).length > MAX_JSON) return "حجم الأذكار أكبر من المسموح";
  return null;
}

/** يضيف ذكراً (id فارغ) أو يعدّله، ويضعه في الموضع [v.order] من بابه. نص القرآن (tanzil) لا يُعدَّل. */
export function saveEntry(c, id, v) {
  const next = clone(c);
  let e = id ? next.entries.find((x) => x.id === id) : null;
  if (!e) { e = { id: newId(), text: { text: "", sourceId: "sunnah-books", reference: "" } }; next.entries.push(e); }
  if (e.text.sourceId !== "tanzil") e.text = { text: v.text.trim(), sourceId: "sunnah-books", reference: v.takhrij.trim() || "بلا مرجع" };
  e.repetitions = Number(v.repetitions) || 0;
  for (const k of ["title", "takhrij", "grade", "narrator", "note"]) { const t = (v[k] || "").trim(); if (t) e[k] = t; else delete e[k]; }
  if (v.stopped) e.hidden = (v.hidden || "").trim() || "أوقفه المدير"; else delete e.hidden;
  const chapter = Number(v.chapterNumber);
  const others = next.entries.filter((x) => x !== e && x.chapterNumber === chapter).sort(bySeq);
  const at = Math.min(Math.max(Number(v.order) || others.length + 1, 1), others.length + 1);
  e.chapterNumber = chapter;
  others.splice(at - 1, 0, e);
  others.forEach((x, i) => (x.order = i + 1));
  return normalize(next);
}

export function removeEntry(c, id) {
  const next = clone(c);
  next.entries = next.entries.filter((e) => e.id !== id);
  return normalize(next);
}

/** يحرّك ذكراً خطوة لأعلى (-1) أو لأسفل (+1) داخل بابه. */
export function move(c, id, step) {
  const next = clone(c);
  const e = next.entries.find((x) => x.id === id);
  const other = next.entries.find((x) => x.chapterNumber === e.chapterNumber && x.order === e.order + step);
  if (other) [e.order, other.order] = [other.order, e.order];
  return normalize(next);
}

export function saveChapter(c, number, title) {
  const next = clone(c);
  if (number) next.chapters.find((x) => x.number === number).title = title.trim();
  else { const n = Math.max(0, ...next.chapters.map((x) => x.number)) + 1; next.chapters.push({ id: "c" + newId(), number: n, title: title.trim() }); }
  return next;
}

/** الأبواب الستة الأصلية مربوطة بأقسام التطبيق وتذكيراته، فلا تُحذف. */
export function removeChapter(c, number) {
  const ch = c.chapters.find((x) => x.number === number);
  if (!ch.id.startsWith("ca")) throw new Error("هذا الباب أساسي في التطبيق ولا يُحذف");
  if (c.entries.some((e) => e.chapterNumber === number)) throw new Error("انقل أذكار الباب أو احذفها أولاً");
  const next = clone(c);
  next.chapters = next.chapters.filter((x) => x.number !== number);
  return next;
}
