#!/usr/bin/env python3
"""
يحوّل موارد QUL (Tarteel) المعتمدة إلى ملفات التطبيق، بترقيم كلمات Tanzil:
- المتشابهات (Mutashabihat ul Quran, CC BY 4.0)   -> files/quran/mutashabihat.json
- الآيات المتشابهة (Similar Ayah, CC BY 4.0)      -> files/quran/similar-ayah.json
- الموضوعات (Topics, CC BY 4.0): الأسماء العربية والآيات فقط -> files/quran/topics-ar.json
- الركوع والمنازل (Quran metadata, CC BY 4.0)     -> files/quran/qul-metadata.json
- الوجيز للواحدي (Public domain)                  -> files/tafsir/wajiz-ar.jsonl

ترقيم QUL للكلمات يطابق Tanzil إلا: بسملة أول كل سورة (عدا الفاتحة والتوبة) مضمومة إلى الآية الأولى في Tanzil
(تُزاد 4)، و«إِلْ يَاسِينَ» 37:130 كلمة واحدة في QUL وكلمتان في Tanzil. نص الوجيز يُنقل كما هو؛ تُنزع وسوم HTML
فقط، وتُحاط ألفاظ الآية المقتبسة بشرطتين سفليتين كعلامة تنسيق (كما في المختصر).

الاستعمال: import_qul.py <qul-dir> <quran-uthmani.txt> <out-root>
"""
import html, json, os, re, sqlite3, sys

BASMALA = 4
# مواضع في المصدر تتجاوز عدد كلمات الآية (6 في المتشابهات): تُحذف ويُطبع عددها، ولا تُصحَّح بالتخمين.
DROPPED = []


def load_tanzil(path):
    n = {}
    for line in open(path, encoding="utf-8"):
        if not line.strip() or line.startswith("#"):
            continue
        s, a, t = line.rstrip("\n").split("|", 2)
        n[(int(s), int(a))] = len(t.split(" "))
    return n


def to_tanzil(key, frm, to, counts):
    s, a = map(int, key.split(":"))
    off = BASMALA if a == 1 and s not in (1, 9) else 0

    def conv(w, is_end):
        if (s, a) == (37, 130) and w >= 3:
            return w + 1 if (w > 3 or is_end) else w
        return w

    f, t = conv(frm, False) + off, conv(to, True) + off
    if not (1 <= f <= t <= counts[(s, a)]):
        DROPPED.append((key, frm, to))
        return None
    return [f, t]


def main(qul, tanzil, out):
    counts = load_tanzil(tanzil)
    q = os.path.join(out, "shared/ui/src/commonMain/composeResources/files")

    phrases = json.load(open(os.path.join(qul, "muta/phrases.json"), encoding="utf-8"))
    mut = []
    for pid, p in sorted(phrases.items(), key=lambda x: int(x[0])):
        src = p["source"]
        rng = to_tanzil(src["key"], src["from"], src["to"], counts)
        occ = {k: [x for x in (to_tanzil(k, r[0], r[1], counts) for r in v) if x] for k, v in p["ayah"].items()}
        occ = {k: v for k, v in occ.items() if v}
        if rng and len(occ) > 1:
            mut.append({"id": int(pid), "source": src["key"], "range": rng, "ayahs": occ})
    json.dump(mut, open(os.path.join(q, "quran/mutashabihat.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))

    sim = json.load(open(os.path.join(qul, "matching-ayah.json"), encoding="utf-8"))
    out_sim = {}
    for k, lst in sim.items():
        rows = []
        for m in lst:
            words = [x for x in (to_tanzil(m["matched_ayah_key"], r[0], r[1], counts) for r in m["match_words"] if len(r) == 2) if x]
            if words:
                rows.append({"key": m["matched_ayah_key"], "score": m["score"], "coverage": m["coverage"], "words": words})
        if rows:
            out_sim[k] = rows
    json.dump(out_sim, open(os.path.join(q, "quran/similar-ayah.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))

    c = sqlite3.connect(os.path.join(qul, "topics.db"))
    topics = []
    for tid, ar, parent, tparent, oparent, ayahs in c.execute(
        "select topic_id, arabic_name, parent_id, thematic_parent_id, ontology_parent_id, ayahs from topics order by topic_id"
    ):
        keys = [x.strip() for x in (ayahs or "").split(",") if x.strip()]
        for k in keys:
            s, a = map(int, k.split(":"))
            assert (s, a) in counts, k
        if ar and ar.strip():
            topics.append({"id": tid, "name": ar.strip(), "parent": parent or tparent or oparent, "ayahs": keys})
    json.dump(topics, open(os.path.join(q, "quran/topics-ar.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))

    meta = {
        "ruku": [[v["first_verse_key"], v["last_verse_key"]] for _, v in sorted(json.load(open(os.path.join(qul, "quran-metadata-ruku.json"))).items(), key=lambda x: int(x[0]))],
        "manzil": [[v["first_verse_key"], v["last_verse_key"]] for _, v in sorted(json.load(open(os.path.join(qul, "quran-metadata-manzil.json"))).items(), key=lambda x: int(x[0]))],
    }
    json.dump(meta, open(os.path.join(q, "quran/qul-metadata.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))

    waj = json.load(open(os.path.join(qul, "al-wajiz-wahidi.json"), encoding="utf-8"))
    n = 0
    with open(os.path.join(q, "tafsir/wajiz-ar.jsonl"), "w", encoding="utf-8") as f:
        for key in sorted(waj, key=lambda k: tuple(map(int, k.split(":")))):
            raw = waj[key].get("text", "") if isinstance(waj[key], dict) else ""
            raw = re.sub(r'<span class="qpc-hafs">(.*?)</span>', lambda m: "_" + m.group(1) + "_", raw, flags=re.S)
            text = html.unescape(re.sub(r"<[^>]+>", "", raw)).strip()
            if not text:
                continue
            s, a = map(int, key.split(":"))
            f.write(json.dumps({"s": s, "a": a, "t": text}, ensure_ascii=False) + "\n")
            n += 1
    print("dropped ranges", len(DROPPED), DROPPED[:8])
    print("mutashabihat", len(mut), "similar", len(out_sim), "topics", len(topics), "ruku", len(meta["ruku"]), "wajiz", n)


if __name__ == "__main__":
    main(*sys.argv[1:4])
