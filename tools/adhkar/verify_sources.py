#!/usr/bin/env python3
"""يطابق كل مرجع مذكور في TAKHRIJ مع متن الكتاب بالرقم نفسه (أداة بحث، لا تدخل الحزمة).

المتون من https://github.com/fawazahmed0/hadith-api (فرع 1، ملفات ara-*.min.json) في مجلد يُمرَّر معاملاً.
للأذكار: أكبر نسبة من ثلاثيات كلمات الذكر توجد في الحديث المشار إليه. للقرآن والفضائل: يُطبع المتن للمراجعة اليدوية.
التشغيل: python3 tools/adhkar/verify_sources.py <مجلد المتون>
"""
import json
import pathlib
import re
import sys

import build_adhkar as b


def words(s):
    s = re.sub(r"[\u064B-\u065F\u0670\u0640\u06D6-\u06ED]", "", s)
    s = re.sub("[أإآٱ]", "ا", s).replace("ى", "ي").replace("ة", "ه").replace("ؤ", "و").replace("ئ", "ي")
    return re.findall(r"[\u0621-\u064A]+", re.sub(r"صل[يى] الله عليه وسلم|ﷺ", " ", s))


def pairs(w):
    return set(zip(w, w[1:])) or set(w)


def main(folder):
    books = {}
    for name in ("bukhari", "muslim", "abudawud", "tirmidhi", "nasai", "ibnmajah"):
        for h in json.loads((pathlib.Path(folder) / f"{name}.json").read_text(encoding="utf-8"))["hadiths"]:
            key = f"{name}:{str(h.get('arabicnumber', h['hadithnumber'])).split('.')[0]}"
            books.setdefault(key, []).append(words(h["text"]))
    bad = 0
    for e in json.loads(b.OUT.read_text(encoding="utf-8"))["entries"]:
        t = b.TAKHRIJ[e["id"][:6]]
        for ref in t.get("refs", "").split():
            if ref not in books:
                if ref.split(":")[0] not in ("ahmad", "nasai-kubra"):
                    bad += 1
                    print("MISSING", e["id"], ref)
                continue
            if e["text"]["sourceId"] == "tanzil":
                continue
            want = pairs(words(e["text"]["text"]))
            score = max(len(want & pairs(w)) / len(want) for w in books[ref])
            if score < 0.6 and "hidden" not in e:
                bad += 1
                print(f"LOW {score:.2f}", e["chapterNumber"], e["id"][:6], ref, " ".join(words(e["text"]["text"])[:8]))
    print("done, to review:", bad)


if __name__ == "__main__":
    main(sys.argv[1])
