// node --test tools/admin/adhkar.test.mjs
import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import * as A from "../../webApp/src/wasmJsMain/resources/admin/adhkar.js";

const cat = JSON.parse(readFileSync(new URL("../../shared/ui/src/commonMain/composeResources/files/adhkar/adhkar.json", import.meta.url)));
const chapter = (c, n) => c.entries.filter((e) => e.chapterNumber === n);
const v = (o = {}) => ({ chapterNumber: "1", title: "", text: "نص", takhrij: "مسلم (١)", narrator: "", grade: "", repetitions: "3", order: "2", note: "", stopped: false, hidden: "", ...o });

test("bundled catalog publishes as is", () => assert.equal(A.problem(cat), null));
test("a new dhikr lands at the requested place and orders stay 1..n", () => {
  const next = A.saveEntry(cat, null, v());
  assert.equal(chapter(next, 1)[1].text.text, "نص");
  assert.equal(chapter(next, 1)[1].repetitions, 3);
  assert.deepEqual(chapter(next, 1).map((e) => e.order), chapter(next, 1).map((_, i) => i + 1));
  assert.equal(A.problem(next), null);
  assert.equal(cat.entries.length + 1, next.entries.length);
});
test("no takhrij number blocks publishing unless stopped", () => {
  assert.match(A.problem(A.saveEntry(cat, null, v({ takhrij: "رواه أبو داود" }))), /التخريج/);
  assert.equal(A.problem(A.saveEntry(cat, null, v({ takhrij: "", stopped: true }))), null);
});
test("Quran text is never edited from the panel", () => {
  const q = cat.entries.find((e) => e.text.sourceId === "tanzil");
  const next = A.saveEntry(cat, q.id, v({ text: "غيره", repetitions: "1", order: String(q.order) }));
  assert.equal(next.entries.find((e) => e.id === q.id).text.text, q.text.text);
});
test("moving between chapters and swapping order", () => {
  const e = chapter(cat, 1)[0];
  const moved = A.saveEntry(cat, e.id, v({ chapterNumber: "2", order: "" }));
  assert.equal(chapter(moved, 2).at(-1).id, e.id);
  const down = A.move(cat, e.id, 1);
  assert.equal(chapter(down, 1)[1].id, e.id);
  assert.deepEqual(A.move(cat, e.id, -1), cat);
});
test("chapters: add, rename, delete only empty added ones", () => {
  const c = A.saveChapter(cat, null, "أدعية الحج");
  const n = c.chapters.at(-1).number;
  assert.equal(A.problem(c), null);
  assert.throws(() => A.removeChapter(cat, 1));
  assert.equal(A.removeChapter(c, n).chapters.length, cat.chapters.length);
  assert.throws(() => A.removeChapter(A.saveEntry(c, null, v({ chapterNumber: String(n) })), n));
});
