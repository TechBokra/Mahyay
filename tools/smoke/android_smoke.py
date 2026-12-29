"""يشغّل نسخة التجربة على محاكي أندرويد كما يفعل المستخدم: البداية، ثم الأقسام والمصحف والتفسير والبحث والدخول.
يفشل عند أي انهيار، ويحفظ صورة لكل شاشة وزمن الفتح البارد.
الاستخدام: python3 tools/smoke/android_smoke.py <مجلد الصور> <apk> [apk للمقارنة]"""
import re, statistics, subprocess, sys, time, xml.etree.ElementTree as ET

PKG = "com.mahyay.app.dev"
ACT = f"{PKG}/com.mahyay.app.MainActivity"
out, apks = sys.argv[1], sys.argv[2:]


def adb(*a, text=True, check=True):
    return subprocess.run(["adb", *a], capture_output=True, text=text, check=check, timeout=120).stdout


def nodes():
    for _ in range(6):
        adb("shell", "uiautomator", "dump", "/sdcard/u.xml", check=False)
        raw = adb("exec-out", "cat", "/sdcard/u.xml", check=False)
        try:
            return list(ET.fromstring(raw).iter("node"))
        except ET.ParseError:
            time.sleep(1)
    return []


def find(label, exact=True):
    hits = []
    for n in nodes():
        for v in (n.get("text"), n.get("content-desc")):
            if v and (v == label if exact else label in v):
                x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", n.get("bounds")))
                if x2 > x1 and y2 > y1:
                    hits.append(((x1 + x2) // 2, (y1 + y2) // 2))
    return hits


def tap(label, exact=True, last=False, tries=12):
    for _ in range(tries):
        h = find(label, exact)
        if h:
            x, y = max(h, key=lambda p: p[1]) if last else h[0]
            adb("shell", "input", "tap", str(x), str(y))
            time.sleep(2)
            return
        time.sleep(1)
    shot("fail")
    seen = [n.get("text") or n.get("content-desc") for n in nodes()]
    raise SystemExit(f"لم أجد: {label}\nالظاهر: {[s for s in seen if s]}")


def shot(name):
    with open(f"{out}/{name}.png", "wb") as f:
        f.write(adb("exec-out", "screencap", "-p", text=False))
    crashed()


def crashed():
    log = adb("logcat", "-d", "-b", "crash")
    if PKG in log or "com.mahyay" in log:
        print(log)
        raise SystemExit("انهيار")


def back():
    adb("shell", "input", "keyevent", "4")
    time.sleep(1.5)


def start():
    adb("shell", "am", "force-stop", PKG)
    time.sleep(2)
    return int(re.search(r"TotalTime: (\d+)", adb("shell", "am", "start", "-W", "-n", ACT)).group(1))


def install(apk):
    adb("uninstall", PKG, check=False)
    adb("install", "-r", "-g", apk)
    adb("logcat", "-b", "all", "-c", check=False)
    adb("shell", "am", "start", "-W", "-n", ACT)
    time.sleep(5)


def onboard():
    tap("رجل")
    tap("المتابعة كضيف")
    time.sleep(4)


def sign_in_wrong():
    """دخول ببيانات غير موجودة: رسالة الخطأ من الخادم تثبت أن Firebase Auth يعمل بعد الضغط."""
    tap("البريد الإلكتروني"); adb("shell", "input", "text", "smoke-nobody@example.com")
    tap("كلمة المرور"); adb("shell", "input", "text", "wrong-pass-123")
    adb("shell", "input", "keyevent", "111"); time.sleep(2)
    tap("دخول"); time.sleep(6); shot("03b-wrong-login")
    if not find("غير صحيحة", exact=False):
        raise SystemExit(f"رد الدخول غير متوقع: {[n.get('text') for n in nodes() if n.get('text')]}")


def fcm(name):
    """الاشتراك في إعلانات الإدارة. خدمات Google تتأخر على محاكٍ جديد، فتُعاد المحاولة مع كل فتح."""
    for n in range(1, 9):
        log = adb("logcat", "-d", "-s", "FirebaseMessaging", "Announcements")
        if "ok=true" in log:
            print(f"FCM {name}: اشترك، المحاولة {n}", flush=True)
            return
        print(f"FCM {name} {n}: {[l[31:200] for l in log.splitlines() if ' E ' in l or 'ok=' in l][-1:]}", flush=True)
        time.sleep(15); start(); time.sleep(8)
    raise SystemExit("لم يشترك في الإعلانات")


def measure(name):
    t = [start() for _ in range(8)][1:]
    print(f"الفتح البارد {name}: وسيط {statistics.median(t):.0f} م.ث — {t}", flush=True)


install(apks[0])
shot("01-onboard")
tap("رجل"); shot("02-account")
tap("سجّل الدخول أو أنشئ حساباً"); shot("03-form")
sign_in_wrong()
tap("المتابعة كضيف"); time.sleep(4); shot("04-today")
for i, tab in enumerate(["القرآن", "الصلاة", "الأذكار", "عباداتي", "المزيد"]):
    tap(tab, last=True); time.sleep(2); shot(f"1{i}-tab")
tap("القرآن", last=True)
tap("المصحف"); time.sleep(4); shot("20-mushaf")
tap("عن السورة"); time.sleep(2); shot("21-surah-info"); tap("إغلاق")
tap("استكمل من صفحة", exact=False); time.sleep(3); shot("22-page"); back()
adb("shell", "am", "start", "-n", ACT); time.sleep(2)
fcm("R8")
measure("نسخة التجربة (R8)")
shot("30-reopen")
for apk in apks[1:]:
    install(apk); onboard(); fcm("بلا R8"); measure("نسخة التطوير بلا R8")
crashed()
print("سليم")
