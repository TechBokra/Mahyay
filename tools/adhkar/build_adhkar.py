#!/usr/bin/env python3
"""يبني shared/ui/.../files/adhkar/adhkar.json من أذكار 1.3.1 المنشورة (محتوى Tech Bokra).

- النص يُنقل حرفياً من 1.3.1، والتخريج المرفق به يُنقل حرفياً في note.
- ما كان قرآناً خالصاً يُستبدل نصه بنص Tanzil حرفياً (sourceId=tanzil)، ويبقى تخريج 1.3.1 في note.
- المداخل المعلّقة للمراجعة (HELD) لا تدخل حتى يقرّها صاحب المنتج.
التشغيل: python3 tools/adhkar/build_adhkar.py
"""
import json
import pathlib

ROOT = pathlib.Path(__file__).resolve().parents[2]
LEGACY = ROOT / "docs/research/data/adhkar-1.3.1.json"
TANZIL = ROOT / "shared/ui/src/commonMain/composeResources/files/quran/quran-uthmani.txt"
OUT = ROOT / "shared/ui/src/commonMain/composeResources/files/adhkar/adhkar.json"

CHAPTERS = [
    ("morning", "أذكار الصباح"),
    ("evening", "أذكار المساء"),
    ("wakeUp", "أذكار الاستيقاظ"),
    ("afterPrayer", "الأذكار بعد الصلاة"),
    ("sleep", "أذكار النوم"),
    ("general", "أذكار متفرقة"),
]
SECTIONS = {"MORNING": ["morning"], "EVENING": ["evening"], "SLEEP": ["sleep"], "AFTER_PRAYER": ["afterPrayer"], "WAKING": ["wakeUp"]}

# مداخل نصها لا يطابق التخريج المرفق بها أو يجمع روايتين؛ تنتظر مراجعة صاحب المنتج (docs/research/adhkar-1.3.1-review.md).
HELD = {"4lv0gZcgssXXUOl6TMdz", "xrklGeNiicrvuCK0cJz7", "Rb1MrVIl0tepIJ6LjjZY"}

# قرآن خالص: المعرّف ← (سورة، من، إلى) في Tanzil.
QURAN = {}
for ids, span in [
    (["T7DXAijaeIXOPJnWbHZT", "27g7BcJWPrCKtoqTfK9r", "WeMUzGIfdwpHlXzonrAg", "Sh1Cr85t9dOcqPWZcQEe", "1dbTv4x9wCoTrvAX2daK"], (2, 255, 255)),
    (["3fB94iEbjCQbrkjY2KqY", "9VwnZQTDwD8Y4gcKij29", "wghlFXmLng8byCroyOu5", "ZG8ys95aeCFzDj7swWuP"], (112, 1, 4)),
    (["FGOwQvZaRgIi0F9jWJN0", "FfS3FOx2NnpTZmCoI6Ph", "zIhIzVeAFPao5bTyMGTY", "YaZ5s90PunkrOXwxeSsC"], (113, 1, 5)),
    (["y0pL6E59b1i8I5M7eCvO", "zLiCgnhA67vsfwOyO26F", "ZWVn9LNmMZlhyrheZksi", "TOOVQf1WgxcyO0ft2wL8"], (114, 1, 6)),
    (["WVCfFDUjOsXa5ppYgfLr"], (2, 285, 286)),
    (["keAG137n1EyMgUgibToc"], (109, 1, 6)),
    (["p60elPKWubQ0yFGBtOvc"], (3, 190, 200)),
]:
    for i in ids:
        QURAN[i] = span

DIGITS = "٠١٢٣٤٥٦٧٨٩"


def arabic(n):
    return "".join(DIGITS[int(c)] for c in str(n))


def main():
    legacy = json.loads(LEGACY.read_text(encoding="utf-8"))
    verses = {}
    for line in TANZIL.read_text(encoding="utf-8").splitlines():
        if line and not line.startswith("#"):
            s, a, t = line.split("|", 2)
            verses[(int(s), int(a))] = t
    chapters, entries = [], []
    for number, (key, title) in enumerate(CHAPTERS, start=1):
        chapters.append({"id": key, "number": number, "title": title})
        order = 0
        for row in legacy[key]:
            if row["id"] in HELD:
                continue
            order += 1
            note = (row.get("source") or "").strip().lstrip(":").strip()
            if row["id"] in QURAN:
                s, a, b = QURAN[row["id"]]
                text = " ".join(f"{verses[(s, i)]} ﴿{arabic(i)}﴾" for i in range(a, b + 1))
                sourced = {"text": text, "sourceId": "tanzil", "reference": f"{s}:{a}" + (f"-{b}" if b != a else "")}
            else:
                sourced = {"text": row["content"].strip(), "sourceId": "mahyay-1.3.1", "reference": f"azkar/{key}/{row['id']}"}
            entry = {"id": row["id"], "chapterNumber": number, "order": order, "text": sourced, "repetitions": max(1, int(row["repeatCount"] or 1))}
            if note:
                entry["note"] = note
            entries.append(entry)
    OUT.write_text(json.dumps({"chapters": chapters, "entries": entries, "sections": SECTIONS}, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    print(len(entries), "entries")


if __name__ == "__main__":
    main()
