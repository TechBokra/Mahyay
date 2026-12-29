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

API = "https://www.mp3quran.net/api/v3/ayat_timing"
AYAHS = [int(x) for x in open("tools/audio/ayah_counts.txt").read().split()]
SAMPLE = [1, 18, 36, 55, 67, 78, 85, 99]
MAX_GAP = 6000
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


def silences(url):
    with tempfile.NamedTemporaryFile(suffix=".mp3") as f:
        f.write(get(url))
        f.flush()
        out = subprocess.run(["ffmpeg", "-hide_banner", "-i", f.name, "-af", "silencedetect=noise=-32dB:d=0.18", "-f", "null", "-"], capture_output=True, text=True).stderr
    st = [float(x) * 1000 for x in re.findall(r"silence_start: (-?[\d.]+)", out)]
    en = [float(x) * 1000 for x in re.findall(r"silence_end: ([\d.]+)", out)]
    return list(zip(st, en + [st[-1] + 5000] if len(en) < len(st) and st else en))


def audio(read, surah, rows):
    sil = silences(read["folder_url"] + f"{surah:03d}.mp3")
    starts = [r["start_time"] for r in rows if r["ayah"] >= 2]
    near = [min((0 if s <= x <= e else min(abs(x - s), abs(x - e)) for s, e in sil), default=9e9) for x in starts]
    ok = sum(1 for n in near if n <= 350)
    return {"starts": len(starts), "near": ok, "worst": round(max(near, default=0))}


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
    print(f"{read['id']:>4} {read['name']:<32} bad={len(res['bad']):>3} match={res['match']}% {read['folder_url']} {dict(list(res['bad'].items())[:6])}", flush=True)
    return res


if __name__ == "__main__":
    reads = [r for r in json.loads(get(API + "/reads")) if r["rewaya"].startswith("حفص") and r["soar_count"] == 114 and re.search(WANTED, r["name"].replace("عبد الباسط", "عبدالباسط"))]
    print(len(reads), "reads")
    with cf.ThreadPoolExecutor(6) as ex:
        out = list(ex.map(one, reads))
    json.dump(out, open("audit.json", "w"), ensure_ascii=False, indent=1)
