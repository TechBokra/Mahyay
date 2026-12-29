#!/usr/bin/env python3
"""يبني shared/ui/.../files/adhkar/adhkar.json: كل ذكر بتخريجه من كتب السنة أو نصه من المصحف.

التطبيق القديم (1.3.1) ليس مرجعاً (قرار صاحب المنتج 2026-12-29). نصوصه مادة خام فقط، ولا يظهر منها إلا
ما ثبت له في TAKHRIJ مرجع (كتاب ورقم) طوبق نصه عليه بـ tools/adhkar/verify_sources.py.
- القرآن: نص Tanzil حرفياً.
- ما لم يثبت له مرجع، أو اتفقت الأحكام المتاحة على ضعفه، أو لم يرد في هذا الموضع: hidden مع سبب يراه المدير في اللوحة.
التشغيل: python3 tools/adhkar/build_adhkar.py
"""
import json
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parents[2]
RAW = ROOT / "docs/research/data/adhkar-1.3.1.json"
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

BOOKS = {
    "bukhari": "البخاري", "muslim": "مسلم", "abudawud": "أبو داود", "tirmidhi": "الترمذي", "nasai": "النسائي",
    "ibnmajah": "ابن ماجه", "ahmad": "أحمد", "nasai-kubra": "النسائي في «السنن الكبرى»",
}
SAHIH, HASAN = "صحّحه الألباني", "حسّنه الألباني"
DIGITS = "٠١٢٣٤٥٦٧٨٩"

KURSI = (2, 255, 255)
IKHLAS, FALAQ, NAS = (112, 1, 4), (113, 1, 5), (114, 1, 6)
THREE = dict(refs="abudawud:5082 tirmidhi:3575 nasai:5428", grade=HASAN, narrator="عبد الله بن خبيب")
KURSI_PRAYER = dict(quran=KURSI, refs="nasai-kubra:9848", grade=SAHIH, narrator="أبو أمامة الباهلي", note=False)
AFTER = dict(refs="abudawud:1523 tirmidhi:2903 nasai:1336", grade=SAHIH, narrator="عقبة بن عامر", note=False, count=1)
BLOW = dict(refs="bukhari:5017", narrator="عائشة")
TASBIH = dict(refs="muslim:597", narrator="أبو هريرة")
SAYYID = dict(refs="bukhari:6306", narrator="شداد بن أوس")
FITRA = dict(refs="ahmad:15360", grade="صحّح إسناده شعيب الأرناؤوط", narrator="عبد الرحمن بن أبزى", note=False)
FATIR = dict(refs="tirmidhi:3529 abudawud:5067", grade=SAHIH, note=False)
RADITU = dict(refs="ahmad:18967 abudawud:5072 tirmidhi:3389", grade="حسّنه ابن حجر، وهو صحيح لغيره عند شعيب الأرناؤوط، وضعّفه الألباني", note=False)
QAYYUM = dict(refs="nasai-kubra:10405", grade=HASAN, narrator="أنس بن مالك", note=False)
HASBI = dict(refs="abudawud:5081", grade="من قول أبي الدرداء، وجوّد ابن باز إسناده", narrator="أبو الدرداء", note=False)
BISMILLAH = dict(refs="abudawud:5088 tirmidhi:3388 ibnmajah:3869", grade=SAHIH, narrator="عثمان بن عفان")
AFINI = dict(refs="abudawud:5090", grade="حسّن إسناده الألباني", narrator="أبو بكرة")
HUNDRED = dict(refs="muslim:2692", narrator="أبو هريرة")
TEN = dict(refs="muslim:2693 bukhari:6404", narrator="أبو أيوب الأنصاري", note=False)
AFW = dict(refs="abudawud:5074 ibnmajah:3871", grade=SAHIH, narrator="عبد الله بن عمر", note=False)

# المعرّف (أول 6 أحرف) ← التخريج. note=False: لا يُعرض تعليق النسخة القديمة لأنه غير مطابق للمرجع.
TAKHRIJ = {
    # الصباح
    "T7DXAi": KURSI_PRAYER, "3fB94i": dict(THREE, quran=IKHLAS), "FGOwQv": dict(THREE, quran=FALAQ), "y0pL6E": dict(THREE, quran=NAS),
    "rLhQGG": SAYYID, "eIQ8lM": dict(refs="muslim:2723 abudawud:5071", narrator="عبد الله بن مسعود"),
    "ICwenL": dict(refs="abudawud:5068 tirmidhi:3391", grade=SAHIH, narrator="أبو هريرة"),
    "cuT7Qr": RADITU, "PqcbuB": FITRA, "0TuJHO": FATIR,
    "2mxzJk": dict(refs="ibnmajah:925", grade=SAHIH, narrator="أم سلمة"),
    "1wZF2u": QAYYUM, "4lv0gZ": AFINI, "eihvQ5": HASBI, "mqkmrK": BISMILLAH,
    "Zz1W6y": HUNDRED, "qyGOgE": TEN,
    # المساء
    "27g7Bc": dict(KURSI_PRAYER), "9VwnZQ": dict(THREE, quran=IKHLAS), "FfS3FO": dict(THREE, quran=FALAQ), "zLiCgn": dict(THREE, quran=NAS),
    "Vflulc": SAYYID, "XU5wWx": dict(refs="muslim:2723 abudawud:5071 tirmidhi:3390", narrator="عبد الله بن مسعود"),
    "W0zy1q": dict(refs="tirmidhi:3391 abudawud:5068", grade=SAHIH, narrator="أبو هريرة"),
    "zwQnXZ": RADITU, "4T8mXL": FITRA, "hfd88Q": FATIR,
    "DQdaHe": dict(refs="abudawud:5073", grade="جوّد النووي إسناده، وحسّنه ابن حجر، وضعّفه الألباني", narrator="عبد الله بن غنام البياضي", note=False),
    "vdBz2V": BISMILLAH, "zctd9V": HASBI,
    "udBBX8": dict(refs="tirmidhi:3604 ahmad:7898 muslim:2709", grade="صحّحه الألباني (وأصله في مسلم)", narrator="أبو هريرة", note=False),
    "xrklGe": AFINI, "kUsU0Z": HUNDRED, "MsQHaD": TEN,
    "AVy1Mk": dict(refs="abudawud:5069 abudawud:5078", grade="جوّد النووي إسناده، وحسّنه ابن حجر وابن باز، وضعّفه الألباني", narrator="أنس بن مالك", note=False),
    "k012Xg": QAYYUM,
    "Gf6sh4": dict(refs="bukhari:2893 nasai:5453", narrator="أنس بن مالك", move="general", title="الاستعاذة من الهم والحزن والدَّين", note=False),
    "QjQEMs": AFW,
    "T7kn8J": dict(refs="muslim:2726 abudawud:1503", narrator="جويرية بنت الحارث", move="morning"),
    # الاستيقاظ
    "s8JTLR": dict(refs="bukhari:6312 muslim:2711", narrator="حذيفة بن اليمان"),
    "ndOLgY": dict(refs="tirmidhi:3401", grade=HASAN, narrator="أبو هريرة"),
    "wr8buJ": dict(refs="bukhari:1154", narrator="عبادة بن الصامت"),
    "8WIbgX": dict(refs="bukhari:1120 muslim:769", narrator="عبد الله بن عباس"),
    "WeMUzG": dict(quran=KURSI, hidden="لم أجد دليلاً على قراءتها عند الاستيقاظ خاصة. وهي ثابتة بعد الصلاة وعند النوم وفيهما موجودة."),
    "p60elP": dict(quran=(3, 190, 200), refs="bukhari:183 muslim:763", narrator="عبد الله بن عباس"),
    # بعد الصلاة
    "w3KfK1": dict(refs="muslim:591", narrator="ثوبان"), "VDJ15c": dict(refs="muslim:591 muslim:592", narrator="ثوبان وعائشة"),
    "MyDayh": TASBIH, "fAtLjI": TASBIH, "FRp5Km": TASBIH, "TeEJ53": TASBIH,
    "9FWNHz": dict(refs="bukhari:844 muslim:593", narrator="المغيرة بن شعبة", note=False),
    "h20lsf": dict(refs="muslim:594", narrator="عبد الله بن الزبير"),
    "hI2Nh4": dict(refs="tirmidhi:3534 tirmidhi:3474", grade="حسّنه الترمذي (بعد المغرب والفجر)", note=False),
    "wghlFX": dict(AFTER, quran=IKHLAS), "zIhIzV": dict(AFTER, quran=FALAQ), "ZWVn9L": dict(AFTER, quran=NAS),
    "Sh1Cr8": dict(KURSI_PRAYER),
    "Jzobnr": dict(refs="abudawud:1522 nasai:1303", grade=SAHIH, narrator="معاذ بن جبل"),
    "ngQLsE": dict(refs="ibnmajah:925", grade=SAHIH, narrator="أم سلمة"),
    "rQKVAz": dict(refs="muslim:2708", hidden="الذكر صحيح (مسلم ٢٧٠٨)، لكن لم أجد دليلاً على قوله دبر الصلاة. وهو موجود في أذكار المساء."),
    "FpTsBF": dict(refs="nasai:1347", grade="صحّح إسناده الألباني", narrator="أبو بكرة", note=False),
    # النوم
    "1dbTv4": dict(quran=KURSI, refs="bukhari:2311 bukhari:5010", narrator="أبو هريرة", note=False),
    "ZG8ys9": dict(BLOW, quran=IKHLAS), "YaZ5s9": dict(BLOW, quran=FALAQ), "TOOVQf": dict(BLOW, quran=NAS), "QLxY2V": BLOW,
    "WVCfFD": dict(quran=(2, 285, 286), refs="bukhari:5009 muslim:807", narrator="أبو مسعود البدري"),
    "keAG13": dict(quran=(109, 1, 6), refs="abudawud:5055 tirmidhi:3403", grade=SAHIH, narrator="نوفل الأشجعي", note=False),
    "cd8lxb": dict(refs="bukhari:6314", narrator="حذيفة بن اليمان"),
    "0XLMoO": dict(refs="bukhari:6313 muslim:2710", narrator="البراء بن عازب"),
    "xpxo4O": dict(refs="bukhari:3113 muslim:2727", narrator="علي بن أبي طالب", note=False),
    "5uBNZI": dict(refs="bukhari:6320 muslim:2714", narrator="أبو هريرة"),
    "61kzv6": dict(refs="abudawud:5045", grade=SAHIH, narrator="حفصة"),
    "XSbxfn": dict(refs="bukhari:2893", hidden="دعاء صحيح مطلق (البخاري ٢٨٩٣) لم يرد تقييده بالنوم. نُقل إلى «أذكار متفرقة»."),
    "JjNEYm": dict(AFW, move="morning"),
    "6pvMhE": dict(refs="tirmidhi:3397", hidden="تقييده بالنوم ضعيف: ضعّفه الألباني وأحمد شاكر (الترمذي ٣٣٩٧)."),
    # متفرقة
    "MKbBl7": dict(refs="abudawud:5095 tirmidhi:3426", grade=SAHIH, narrator="أنس بن مالك"),
    "dTEoyU": dict(refs="abudawud:5096", hidden="مختلف فيه (أبو داود ٥٠٩٦): حسّنه ابن باز، وضعّفه الألباني وغيره لانقطاع سنده. والثابت ذكر الله عند الدخول (مسلم ٢٠١٨) والسلام."),
    "PjX07G": dict(refs="abudawud:2602 tirmidhi:3446", grade=SAHIH, narrator="علي بن أبي طالب", note=False, title="دعاء ركوب الدابة أو وسائل النقل"),
    "sRMS7e": dict(refs="abudawud:4020 tirmidhi:1767", grade=SAHIH, narrator="أبو سعيد الخدري"),
    "rp4ElB": dict(refs="bukhari:142 muslim:375", narrator="أنس بن مالك"),
    "RjlvzW": dict(refs="abudawud:30 tirmidhi:7", grade=SAHIH, narrator="عائشة"),
    "1hSHZb": dict(refs="abudawud:466 ibnmajah:771 muslim:713", grade=SAHIH, note=False),
    "qeceg8": dict(refs="muslim:713 ibnmajah:771 ibnmajah:773", grade=SAHIH, note=False),
    "XK0EC5": dict(refs="bukhari:6346 muslim:2730", narrator="عبد الله بن عباس", title="دعاء الكرب"),
    "0iJDvk": dict(refs="ahmad:3712", grade=SAHIH, narrator="عبد الله بن مسعود", title="دعاء من أصابه هم أو حزن"),
    "XrLvXy": dict(refs="bukhari:3303 muslim:2729", narrator="أبو هريرة"),
    "D1xiXI": dict(refs="tirmidhi:3451", grade=SAHIH, narrator="طلحة بن عبيد الله", note=False, title="ما يقال عند رؤية الهلال",
                   replace=("بِالْأَمْنِ وَالْإِيمَانِ", "بِالْيُمْنِ وَالْإِيمَانِ")),
    "dOyV5l": dict(cite="موطأ مالك (٢/٩٩٢)، والبخاري في «الأدب المفرد» (٧٢٣)", grade="موقوف على عبد الله بن الزبير، وصحّحه الألباني",
                   narrator="عبد الله بن الزبير", note=False),
    "Ajd2PI": dict(hidden="آية من سورة هود (٤١) في قصة نوح عليه السلام. المروي في قولها عند ركوب البحر ضعيف جداً، وحكم عليه الألباني بالوضع. ودعاء الركوب الثابت موجود."),
    "Rb1MrV": dict(refs="abudawud:3213 tirmidhi:1046 ibnmajah:1550", grade=SAHIH, narrator="عبد الله بن عمر"),
    "bV5IFM": dict(refs="tirmidhi:3528 abudawud:3893", grade=HASAN, narrator="عبد الله بن عمرو", note=False, title="ما يقال عند الفزع في النوم"),
    "w3IzPN": dict(refs="bukhari:1154", hidden="مكرر: هو نفسه حديث عبادة (البخاري ١١٥٤) الموجود في «أذكار الاستيقاظ»."),
    "l6EQes": dict(refs="muslim:918", narrator="أم سلمة", title="ما يقال عند المصيبة"),
    "VLBolp": dict(refs="abudawud:1537", grade=SAHIH, narrator="أبو موسى الأشعري", note=False),
    "gnMORS": dict(refs="tirmidhi:3433 abudawud:4859", grade=SAHIH, narrator="أبو هريرة", title="كفارة المجلس"),
}


def arabic(n):
    return "".join(DIGITS[int(c)] if c.isdigit() else c for c in str(n))


def cite(refs):
    parts = []
    for r in refs.split():
        book, number = r.split(":")
        parts.append(f"{BOOKS[book]} ({arabic(number)})")
    return "، و".join(parts)


def load_verses():
    verses = {}
    for line in TANZIL.read_text(encoding="utf-8").splitlines():
        if line and not line.startswith("#"):
            s, a, t = line.split("|", 2)
            verses[(int(s), int(a))] = t
    return verses


def main():
    raw = json.loads(RAW.read_text(encoding="utf-8"))
    verses = load_verses()
    chapters = [{"id": k, "number": i, "title": t} for i, (k, t) in enumerate(CHAPTERS, 1)]
    rows = {k: [] for k, _ in CHAPTERS}
    seen = set()
    for key, _ in CHAPTERS:
        for row in raw[key]:
            t = TAKHRIJ[row["id"][:6]]
            seen.add(row["id"][:6])
            title, text = None, row["content"].strip()
            if key == "general":
                title, text = (p.strip() for p in text.split(":", 1))
                title = re.sub(r"\s*\(\s*", " (", re.sub(r"\s*\)", ")", title)).strip()
                text = text.replace(")//\n", ")\n")
            if re.fullmatch(r"\([^()]*\)", text):
                text = text[1:-1].strip()
            if "replace" in t:
                assert t["replace"][0] in text, row["id"]
                text = text.replace(*t["replace"])
            citation = t.get("cite") or (cite(t["refs"]) if "refs" in t else "")
            if "quran" in t:
                s, a, b = t["quran"]
                text = " ".join(f"{verses[(s, i)]} ﴿{arabic(i)}﴾" for i in range(a, b + 1))
                sourced = {"text": text, "sourceId": "tanzil", "reference": f"{s}:{a}" + (f"-{b}" if b != a else "")}
            else:
                sourced = {"text": text, "sourceId": "sunnah-books", "reference": citation or "بلا مرجع"}
            e = {"id": row["id"], "text": sourced, "repetitions": t.get("count") or max(1, int(row["repeatCount"] or 1))}
            title = t.get("title") or title
            if title:
                e["title"] = title
            if citation:
                e["takhrij"] = citation
            for k in ("grade", "narrator"):
                if k in t:
                    e[k] = t[k]
            note = (row.get("source") or "").strip().lstrip(":").strip()
            if note and t.get("note", True) and "hidden" not in t:
                e["note"] = note
            if "hidden" in t:
                e["hidden"] = t["hidden"]
            rows[t.get("move", key)].append(e)
    assert seen == set(TAKHRIJ), set(TAKHRIJ) - seen
    entries = []
    for c in chapters:
        for order, e in enumerate(rows[c["id"]], 1):
            entries.append({"id": e.pop("id"), "chapterNumber": c["number"], "order": order, **e})
    OUT.write_text(json.dumps({"chapters": chapters, "entries": entries, "sections": SECTIONS}, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    hidden = [e for e in entries if "hidden" in e]
    print(len(entries), "entries,", len(entries) - len(hidden), "shown,", len(hidden), "hidden")


if __name__ == "__main__":
    main()
