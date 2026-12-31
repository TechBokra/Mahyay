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
    # النظام قد يحاول تشغيل النسخة المحذوفة لحظة حذفها فتنهار عمليتها؛ ننتظرها ثم نمسح السجل.
    sh(f"am force-stop {PKG}")
    if "Success" in adb("uninstall", PKG, check=False):
        time.sleep(20)
    adb("install", "-r", "-g", apk)
    time.sleep(5)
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


def sh(cmd):
    return adb("shell", cmd, check=False)


def playing():
    return "isForeground=true" in sh(f"dumpsys activity services {PKG}/com.mahyay.app.adhan.AdhanService")


def volume_down():
    """ضغطة من جهاز الإدخال نفسه. «input keyevent» والشاشة مقفولة يذهب إلى التطبيق لا إلى النظام، فلا يشبه الزر الحقيقي."""
    dev = None
    for block in sh("getevent -pl").split("add device")[1:]:
        if "KEY_VOLUMEDOWN" in block:
            dev = re.search(r"/dev/input/event\d+", block).group(0)
            break
    if not dev:
        raise SystemExit("لا جهاز فيه زر الصوت")
    sh(f"sendevent {dev} 1 114 1; sendevent {dev} 0 0 0; sleep 0.05; sendevent {dev} 1 114 0; sendevent {dev} 0 0 0")
    time.sleep(0.4)


def full_adhan():
    """الأذان الكامل للظهر: التكبير ثماني ثوانٍ، تنتهي قبل أن تكتمل الضغطات على المحاكي."""
    f = f"/data/user_de/0/{PKG}/shared_prefs/mahyay_adhan.xml"
    sh(f"am force-stop {PKG}")
    sh(f"sed -i -e '/mode_DHUHR/d' -e 's#</map>#<string name=\"mode_DHUHR\">FULL</string></map>#' {f}")
    if "FULL" not in sh(f"cat {f}"):
        raise SystemExit("لم يُضبط الأذان الكامل: " + sh(f"cat {f}"))


def adhan(name, screen_on):
    """أذان حقيقي من مستقبِله، ثم زر خفض الصوت حتى الإيقاف. لا يتغير صوت المنبّه في الهاتف."""
    # المنبّه والوسائط: كلاهما يعود كما كان بعد الأذان.
    alarm = lambda: [re.search(rf"STREAM_{s}:.*?streamVolume:(\d+)", sh("dumpsys audio"), re.S).group(1) for s in ("ALARM", "MUSIC")]
    sh("logcat -c")
    sh(f"am start -n {ACT}"); time.sleep(3)
    before = alarm()
    sh(f"am broadcast -n {PKG}/com.mahyay.app.AthanAlarmReceiver -a com.mahyay.app.ACTION_PLAY_ATHAN --es mahyay.v2.prayer DHUHR --ez mahyay.v2.test true")
    time.sleep(1)
    if not playing():
        raise SystemExit("الأذان لم يبدأ: " + sh("logcat -d -s AdhanService AthanAlarmReceiver"))
    if not screen_on:
        sh("input keyevent 223"); time.sleep(1)
    for _ in range(3):
        volume_down()
    mid = playing()
    for _ in range(2):
        volume_down()
    time.sleep(1)
    steps = re.findall(r"volume (\d)/5", sh("logcat -d -s AdhanService"))
    sh("input keyevent 224"); sh("wm dismiss-keyguard"); time.sleep(1)
    print(f"الأذان {name}: درجات {steps}، بعد 3 ضغطات يعمل={mid}، توقف={not playing()}، صوت المنبّه والوسائط {before}→{alarm()}", flush=True)
    crashed()
    if not steps or playing() or alarm() != before:
        raise SystemExit("زر الصوت لا يتحكم في الأذان")


def preview():
    """تجربة صوت الأذان من الإعدادات: يعمل، ثم يقف بزره."""
    tap("الصلاة", last=True); time.sleep(2)
    def scroll_to(label):
        for _ in range(12):
            if find(label, exact=False):
                return
            sh("input swipe 540 1700 540 900 400"); time.sleep(1)
        raise SystemExit(f"لم أجد بالتمرير: {label}")
    scroll_to("إعدادات الصلاة والأذان"); tap("إعدادات الصلاة والأذان", last=True); time.sleep(2)
    scroll_to("استمع: تكبير"); shot("15-voices")
    active = lambda: "USAGE_ALARM" in "".join(l for l in sh("dumpsys audio").splitlines() if "state:started" in l)
    tap("استمع: بيروت", exact=False); time.sleep(3)
    on = active(); shot("16-voice-playing")
    tap("أوقف: بيروت", exact=False); time.sleep(1)
    print("تجربة الصوت: يعمل", on, "توقف", not active(), flush=True)
    if not on or active():
        raise SystemExit("تجربة صوت الأذان لا تعمل")
    back()


def entry_text():
    """التكبير ثوانٍ: نص الصلاة بتخريجه يظهر معه، ويبقى بعده."""
    start(); sh("logcat -c")
    sh(f"am broadcast -n {PKG}/com.mahyay.app.AthanAlarmReceiver -a com.mahyay.app.ACTION_PLAY_ATHAN --es mahyay.v2.prayer ASR --ez mahyay.v2.test true")
    time.sleep(2)
    during = "رواه البخاري" in sh("dumpsys notification --noredact")
    time.sleep(13)
    n = sh("dumpsys notification --noredact")
    after = "رواه البخاري" in n and not playing()
    sh("cmd statusbar expand-notifications"); time.sleep(2); shot("35-entry-text"); sh("cmd statusbar collapse")
    print("نص الصلاة في الإشعار: مع الأذان", during, "وبعده", after, flush=True)
    crashed()
    if not during or not after:
        raise SystemExit("نص الصلاة لا يظهر\n" + sh("logcat -d -s PrayerEntryText AdhanService AthanAlarmReceiver")[-2000:])


def after_prayer():
    """تذكير ما بعد الصلاة: يُضبط، ويظهر، وضغطه يفتح بابه."""
    prefs = f"/data/data/{PKG}/shared_prefs/mahyay_ui.xml"
    sh(f"am force-stop {PKG}"); sh("logcat -c")
    sh(f"sed -i 's#</map>#<string name=\"adhkar.after\">1</string></map>#' {prefs}")
    start(); time.sleep(5)
    now = int(sh("date +%s")) * 1000
    sh(f"am broadcast -n {PKG}/com.mahyay.app.adhan.AfterPrayerReceiver --es prayer ASR --el at {now}")
    time.sleep(3)
    planned = re.findall(r"next (\w+) at (\S+)", sh("logcat -d -s AfterPrayer"))
    shown = "الأذكار بعد صلاة العصر" in sh("dumpsys notification --noredact")
    sh("input keyevent 3"); sh("cmd statusbar expand-notifications"); time.sleep(2); shot("41-after-prayer")
    tap("الأذكار بعد صلاة العصر"); time.sleep(5); shot("42-after-chapter")
    opened = bool(find("ابدأ من جديد")) and bool(find("الأذكار بعد الصلاة"))
    print("تذكير ما بعد الصلاة: ظهر", shown, "فتح بابه", opened, "والقادم", planned, flush=True)
    crashed()
    if not (shown and opened and planned):
        raise SystemExit("تذكير ما بعد الصلاة لا يعمل")


def my_location():
    """«استخدم موقعي»: يُحفظ الموقع وتُعرف الدولة بلا اتصال (توقيت المحاكي UTC، فمن أقرب مدينة)."""
    sh("settings put secure location_mode 3"); adb("emu", "geo", "fix", "31.2357", "30.0444", check=False)
    start(); time.sleep(3)
    tap("الصلاة", last=True); time.sleep(2)
    for _ in range(12):
        if find("إعدادات الصلاة والأذان"):
            break
        sh("input swipe 540 1700 540 900 400"); time.sleep(1)
    tap("إعدادات الصلاة والأذان", last=True); time.sleep(2)
    tap("استخدم موقعي")
    store = ""
    for _ in range(40):
        adb("emu", "geo", "fix", "31.2357", "30.0444", check=False); time.sleep(3)
        store = sh(f"cat /data/user_de/0/{PKG}/shared_prefs/mahyay_adhan.xml")
        if ">EG<" in store:
            break
    shot("36-location")
    print("تحديد الموقع:", ">EG<" in store, flush=True)
    crashed()
    if ">EG<" not in store:
        raise SystemExit("لم يُحفظ الموقع أو الدولة\n" + store[-1500:])


def next_prayer():
    prefs = f"/data/data/{PKG}/shared_prefs/mahyay_ui.xml"
    sh(f"am force-stop {PKG}")
    sh(f"sed -i 's#</map>#<string name=\"notif.next\">1</string></map>#' {prefs}")
    start(); time.sleep(5)
    n = sh("dumpsys notification --noredact")
    ok = "channel=next_prayer" in n
    print("الإشعار الثابت:", ok, re.findall(r"android\.(?:title|text)=String \(([^)]*)\)", n)[:4], flush=True)
    sh("cmd statusbar expand-notifications"); time.sleep(2); shot("40-next-prayer"); sh("cmd statusbar collapse")
    if not ok:
        raise SystemExit("الإشعار الثابت لم يظهر")


def timed_notice():
    """إشعار إدارة بموعد بعد نصف دقيقة: يظهر والتطبيق مغلق (كما تحفظه رسالة لوحة التحكم)."""
    prefs = f"/data/data/{PKG}/shared_prefs/mahyay_ui.xml"
    sh(f"appops set {PKG} SCHEDULE_EXACT_ALARM allow"); sh(f"am force-stop {PKG}"); sh("logcat -c")
    now = int(sh("date +%s")) * 1000
    raw = f'[{{&quot;id&quot;:&quot;smoke&quot;,&quot;at&quot;:{now + 40000},&quot;rev&quot;:{now},&quot;title&quot;:&quot;SmokeNotice&quot;,&quot;body&quot;:&quot;x&quot;}}]'
    with open("/tmp/timed.sh", "w") as f:
        f.write(f"sed -i 's#</map>#<string name=\"push.timed\">{raw.replace('&', chr(92) + '&')}</string></map>#' {prefs}\n")
    adb("push", "/tmp/timed.sh", "/data/local/tmp/timed.sh"); sh("sh /data/local/tmp/timed.sh")
    start(); time.sleep(4)
    early = "SmokeNotice" in sh("dumpsys notification --noredact")
    sh("input keyevent 3"); time.sleep(1); sh(f"am kill {PKG}"); time.sleep(45)
    log = sh("logcat -d -s TimedNotices")
    ok = "SmokeNotice" in sh("dumpsys notification --noredact")
    print("الإشعار الثابت بموعد من الإدارة: قبل الموعد", early, "في الموعد", ok, re.findall(r"(?:late|exact)=\w+", log), flush=True)
    if early or not ok:
        raise SystemExit("إشعار الإدارة لم يظهر في موعده\n" + log + sh(f"cat {prefs}")[-1500:])


def locked_boot():
    """هاتف أُعيد تشغيله ولم يُفتح: يجب أن يبقى الأذان مجدولاً."""
    # force-stop يمنع أي بث حتى يُفتح التطبيق، وأندرويد يكتب «فُتح» على القرص بعد ثوانٍ؛ بلا هذا الانتظار يعود موقوفاً.
    start(); time.sleep(20)
    if "stopped=false" not in sh(f"dumpsys package {PKG}"):
        raise SystemExit("التطبيق موقوف قبل إعادة التشغيل")
    sh("locksettings set-pin 1234"); time.sleep(2)
    adb("reboot"); adb("wait-for-device")
    for _ in range(100):
        if sh("getprop sys.boot_completed").strip() == "1":
            break
        time.sleep(3)
    time.sleep(25)
    adb("root", check=False); time.sleep(4); adb("wait-for-device")
    log = sh("logcat -d -s AdhanScheduler AdhanSystemReceiver AndroidRuntime")
    n = len(re.findall(r"ACTION_PLAY_ATHAN", sh("dumpsys alarm")))
    print("قبل فتح القفل:", "locked-boot" in log, "منبّهات", n, flush=True)
    crashed()
    if "scheduleAll reason=locked-boot" not in log or not n:
        raise SystemExit("الأذان غير مجدول قبل فتح القفل\n" + log[-3000:])
    sh("locksettings clear --old 1234")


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
preview()
tap("القرآن", last=True)
tap("المصحف"); time.sleep(4); shot("20-mushaf")
tap("عن السورة"); time.sleep(2); shot("21-surah-info"); tap("إغلاق")
tap("استكمل من صفحة", exact=False); time.sleep(3); shot("22-page"); back()
adb("shell", "am", "start", "-n", ACT); time.sleep(2)
fcm("R8")
measure("نسخة التجربة (R8)")
shot("30-reopen")
adb("root", check=False); time.sleep(4); adb("wait-for-device")
entry_text()
full_adhan()
adhan("والشاشة مفتوحة", True)
adhan("والشاشة مقفولة", False)
my_location()
after_prayer()
next_prayer()
timed_notice()
for apk in apks[1:]:
    install(apk); onboard(); fcm("بلا R8"); measure("نسخة التطوير بلا R8")
# الأخيرة: إعادة التشغيل تترك شاشة القفل ظاهرة.
locked_boot()
crashed()
print("سليم")
