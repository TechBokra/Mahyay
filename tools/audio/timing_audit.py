#!/usr/bin/env python3
"""يفحص توقيتات آيات MP3Quran لقرّاء مختارين قبل اعتمادهم في التطبيق.

١. البنية: كل آيات السورة حاضرة، مرتبة، لا تتداخل، ولا فراغ طويل بينها.
٢. الصوت: بداية الآية يجب أن تقع عند سكتة في الملف نفسه (ffmpeg silencedetect) لعيّنة سور.
يكتب audit.json: لكل قارئ السور المعيبة ونسبة مطابقة السكتات.
"""
import concurrent.futures as cf
import json
import re
import subprocess
import sys
import tempfile
import time
import urllib.request

import numpy as np

API = "https://www.mp3quran.net/api/v3/ayat_timing"
AYAHS = [int(x) for x in open("tools/audio/ayah_counts.txt").read().split()]
SAMPLE = [1, 18, 36, 55, 67, 78, 85, 99]
MAX_GAP = 8000
WANTED = sys.argv[1] if len(sys.argv) > 1 else "الحصري|المنشاوي|عبدالباسط|العفاسي|المعيقلي|السديس|الحذيفي|الشريم|الغامدي|الدوسري|القطامي|مصطفى إسماعيل|البنا|أيوب|الشاطري|جابر"


def get(url, tries=4):
    for i in range(tries):
        try:
            return urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "MahyayAudit/1"}), timeout=40).read()
        except Exception as e:
            err = e
            time.sleep(2 * (i + 1))
    raise err


def structure(rows, count):
    """قائمة العيوب في سورة، أو [] إن سلمت."""
    t = {r["ayah"]: (r["start_time"], r["end_time"]) for r in rows}
    bad = []
    missing = [a for a in range(1, count + 1) if a not in t]
    if missing:
        return [f"missing {missing[:5]} ({len(missing)})"]
    if any(a > count for a in t):
        bad.append(f"extra {max(t)}")
    prev = None
    for a in range(1, count + 1):
        s, e = t[a]
        if e - s < 300:
            bad.append(f"{a}: short {e - s}")
        if prev is not None and s < prev - 250:
            bad.append(f"{a}: overlap {prev - s}")
        if prev is not None and s - prev > MAX_GAP:
            bad.append(f"{a}: gap {s - prev}")
        prev = e
    return bad


def envelope(url):
    """طاقة الصوت كل 20 مللي ثانية، بالديسيبل."""
    with tempfile.NamedTemporaryFile(suffix=".mp3") as f:
        f.write(get(url))
        f.flush()
        raw = subprocess.run(["ffmpeg", "-v", "error", "-i", f.name, "-ac", "1", "-ar", "8000", "-f", "s16le", "-"], capture_output=True).stdout
    a = np.frombuffer(raw, dtype=np.int16).astype(np.float64)
    n = len(a) // 160
    return 10 * np.log10((a[: n * 160].reshape(n, 160) ** 2).mean(axis=1) + 1)


def dips(env, ms):
    """عمق أهدأ لحظة في نصف ثانية حول كل موضع، مقارنة بصوت الثواني حوله. الصدى يخفّف العمق ولا يمحوه."""
    out = []
    for m in ms:
        c = int(m / 20)
        near = env[max(0, c - 18): c + 8]
        wide = env[max(0, c - 200): c + 200]
        if len(near) and len(wide):
            out.append(np.percentile(wide, 60) - near.min())
    return np.array(out)


def audio(read, surah, rows):
    """نسبة بدايات الآيات الواقعة عند هبوط واضح، ومعها النسبة نفسها لمواضع مزاحة للمقارنة بالصدفة."""
    env = envelope(read["folder_url"] + f"{surah:03d}.mp3")
    st = [r["start_time"] for r in rows if r["ayah"] >= 2]
    shifted = [x + d for x in st for d in (-2300, -1500, 1500, 2300)]
    ref = np.percentile(dips(env, st), 50)
    cut = max(8.0, ref * 0.6)
    d, z = dips(env, st), dips(env, shifted)
    return {"starts": len(st), "near": int((d >= cut).sum()), "chance": round(float((z >= cut).mean()) * 100), "median_dip": round(float(ref), 1)}


def one(read):
    res = {"id": read["id"], "name": read["name"], "folder": read["folder_url"], "bad": {}, "audio": {}}
    for s in range(1, 115):
        try:
            rows = json.loads(get(f"{API}?surah={s}&read={read['id']}"))
            bad = structure(rows, AYAHS[s - 1])
            if bad:
                res["bad"][s] = bad[:4]
            if s in SAMPLE and not (bad and bad[0].startswith("missing")):
                res["audio"][s] = audio(read, s, rows)
        except Exception as e:
            res["bad"][s] = [f"error {e}"]
    n = sum(a["starts"] for a in res["audio"].values())
    res["match"] = round(100 * sum(a["near"] for a in res["audio"].values()) / n, 1) if n else 0
    print(f"{read['id']:>4} {read['name']:<32} bad={len(res['bad']):>3} match={res['match']}% chance={[a["chance"] for a in res["audio"].values()]} dip={[a["median_dip"] for a in res["audio"].values()]} {dict(list(res['bad'].items())[:6])}", flush=True)
    return res


if __name__ == "__main__":
    reads = [r for r in json.loads(get(API + "/reads")) if r["rewaya"].startswith("حفص") and r["soar_count"] == 114 and re.search(WANTED, r["name"].replace("عبد الباسط", "عبدالباسط"))]
    print(len(reads), "reads")
    with cf.ThreadPoolExecutor(6) as ex:
        out = list(ex.map(one, reads))
    json.dump(out, open("audit.json", "w"), ensure_ascii=False, indent=1)
