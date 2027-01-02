#!/usr/bin/env python3
"""توزيع كلمات مصحف الشمرلي (521 صفحة × 15 سطراً) بصيغة madani-lines.tsv.
المصدر: https://github.com/HamzaFouad/shamarly-layout (source/layout.tsv وsource/ayah-words.tsv)، CC BY 4.0. أرقام كلمات فقط، بلا نص ولا صور.

الاستعمال: build_shamarly_layout.py <مجلد source> <quran-uthmani.txt> <quran-marks.tsv> <ملف الخرج>
يتحقق بنفسه من نص Tanzil المضمّن: عدد كلمات كل آية، وأن كل كلمة ونهاية آية ترد مرة واحدة بترتيبها،
وأن النجوم (بداية الربع داخل السورة) هي نجوم Tanzil إلا 47:34 في المطبوع بدل 47:33.
"""
import sys


def table(path):
    return [x.rstrip("\n").split("\t") for x in open(path, encoding="utf-8") if x.strip() and not x.startswith("#")]


def main(src, text, marks, out):
    words = {}
    for line in open(text, encoding="utf-8"):
        p = line.rstrip("\n").split("|", 2)
        if len(p) == 3 and p[0].isdigit():
            s, a = int(p[0]), int(p[1])
            words[s, a] = len(p[2].split(" ")) - (4 if a == 1 and s not in (1, 9) else 0)
    theirs = {(int(s), int(a)): (int(n), int(r)) for s, a, n, r in table(f"{src}/ayah-words.tsv")}
    assert {k: v[0] for k, v in theirs.items()} == words
    stars = {k for k, v in theirs.items() if v[1]}
    tanzil = {(int(s), int(a)) for s, a, _, m in table(marks) if "\u06DE" in m}
    assert stars - tanzil == {(47, 34)} and tanzil - stars == {(47, 33)}, (stars ^ tanzil)

    order = [(s, a, w) for (s, a), n in words.items() for w in range(1, n + 2)]  # n+1 = نهاية الآية
    at = {x: i for i, x in enumerate(order)}

    def ref(t):
        s, a, w = t.split(":")
        s, a = int(s), int(a)
        return s, a, words[s, a] + 1 if w == "E" else 1 if w == "R" else int(w)

    nxt, rows = 0, []
    for page, line, kind, surah, centred, first, last in table(f"{src}/layout.tsv"):
        if kind == "header":
            rows.append((page, line, "surah_name", 1, surah, "", ""))
            rows.append((page, int(line) + 1, "blank", 1, "", "", ""))  # الإطار بارتفاع سطرين
        elif kind == "basmala":
            rows.append((page, line, "basmallah", 1, "", "", ""))
        else:
            a, b = ref(first), ref(last)
            # سطر يبدأ بنجمة وحدها في آخره لا وجود له: النجمة مع كلمتها الأولى.
            assert not last.endswith(":R"), (page, line)
            assert at[a] == nxt and at[b] >= nxt, (page, line)
            nxt = at[b] + 1
            rows.append((page, line, "ayah", centred, "", ":".join(map(str, a)), ":".join(map(str, b))))
    assert nxt == len(order)
    with open(out, "w", encoding="utf-8") as f:
        f.write("# Shamarly page layout by Tasmee (tasmee.net), CC BY 4.0 - https://github.com/HamzaFouad/shamarly-layout (pre-release 0.1.0, a59bd8d). Changed: reshaped by tools/quran/build_shamarly_layout.py\n")
        for r in rows:
            f.write("\t".join(map(str, r)) + "\n")
    print(len(rows), "rows", len({r[0] for r in rows}), "pages")


if __name__ == "__main__":
    main(*sys.argv[1:])
