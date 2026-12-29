"""إرسال إشعارات الإدارة المجدولة.

يقرأ admin_push_schedule من Firestore (active == true)، ويرسل ما حان موعده إلى موضوع FCM all_users
على قناة announcements، ثم يقدّم الموعد للتكرار (daily/weekly) أو يوقف الإشعار (none).
موعد فات بأكثر من MAX_LATE لا يُرسل متأخراً: يُتخطّى إلى الموعد القادم، أو يُوقف إن لم يكن متكرراً.
كل تحديث مشروط بـ updateTime الذي قُرئ، فلا يُرسل الإشعار مرتين لو تداخل تشغيلان.

البيئة: GOOGLE_APPLICATION_CREDENTIALS (ملف حساب الخدمة)، DRY_RUN=1 للعرض دون إرسال أو كتابة.
"""
import datetime as dt
import json
import os
import sys

import requests

PROJECT = "mahyay-445fd"
COLLECTION = "admin_push_schedule"
TOPIC = "all_users"
CHANNEL = "announcements_v2"
INBOX = "appSettings/v2_inbox"
INBOX_MAX = 40
INBOX_KEEP_MS = 30 * 24 * 3600 * 1000
MAX_LATE = dt.timedelta(hours=6)
PERIOD = {"daily": dt.timedelta(days=1), "weekly": dt.timedelta(days=7)}
SCOPES = ["https://www.googleapis.com/auth/datastore", "https://www.googleapis.com/auth/firebase.messaging"]
DOCS = f"https://firestore.googleapis.com/v1/projects/{PROJECT}/databases/(default)/documents"


def session():
    import google.auth.transport.requests
    from google.oauth2 import service_account

    creds = service_account.Credentials.from_service_account_file(os.environ["GOOGLE_APPLICATION_CREDENTIALS"], scopes=SCOPES)
    creds.refresh(google.auth.transport.requests.Request())
    s = requests.Session()
    s.headers["Authorization"] = f"Bearer {creds.token}"
    return s


def ts(value: str) -> dt.datetime:
    return dt.datetime.fromisoformat(value.replace("Z", "+00:00"))


def iso(t: dt.datetime) -> str:
    return t.astimezone(dt.timezone.utc).isoformat().replace("+00:00", "Z")


def due_docs(s):
    body = {"structuredQuery": {
        "from": [{"collectionId": COLLECTION}],
        "where": {"fieldFilter": {"field": {"fieldPath": "active"}, "op": "EQUAL", "value": {"booleanValue": True}}},
    }}
    r = s.post(f"{DOCS}:runQuery", json=body, timeout=30)
    r.raise_for_status()
    return [x["document"] for x in r.json() if "document" in x]


def send(s, title, text):
    msg = {"message": {
        "topic": TOPIC,
        "notification": {"title": title, "body": text},
        # يصل مع اللمسة إلى MainActivity فيفتح صندوق الإشعارات.
        "data": {"nav.open": "inbox"},
        "android": {"priority": "high", "notification": {"channel_id": CHANNEL, "default_sound": True}},
    }}
    r = s.post(f"https://fcm.googleapis.com/v1/projects/{PROJECT}/messages:send", json=msg, timeout=30)
    r.raise_for_status()
    return r.json().get("name")


def inbox_items(raw, item, now_ms):
    """آخر ما أُرسل أولاً: ٤٠ إشعاراً و٣٠ يوماً على الأكثر."""
    try:
        old = json.loads(raw) if raw else []
    except ValueError:
        old = []
    keep = [x for x in old if x.get("id") != item["id"] and now_ms - x.get("at", 0) < INBOX_KEEP_MS]
    return ([item] + keep)[:INBOX_MAX]


def add_to_inbox(s, doc_id, title, text, now):
    """يضيف الإعلان إلى المستند العام الذي يقرؤه صندوق التطبيق. لا يمنع الإرسال إن تعذّر."""
    ms = int(now.timestamp() * 1000)
    url = f"{DOCS}/{INBOX}"
    for _ in range(3):
        r = s.get(url, timeout=30)
        if r.status_code not in (200, 404):
            break
        cur = r.json() if r.status_code == 200 else {}
        raw = cur.get("fields", {}).get("json", {}).get("stringValue")
        items = inbox_items(raw, {"id": f"{doc_id}-{ms}", "title": title, "body": text, "at": ms}, ms)
        # الشرط في جسم commit: لو كتب غيرنا المستند بين القراءة والكتابة يُعاد من جديد.
        w = s.post(f"{DOCS}:commit", json={"writes": [{
            "update": {"name": url.split("/v1/", 1)[1], "fields": {"json": {"stringValue": json.dumps(items, ensure_ascii=False)}}},
            "updateMask": {"fieldPaths": ["json"]},
            "currentDocument": {"updateTime": cur["updateTime"]} if cur else {"exists": False},
        }]}, timeout=30)
        if w.ok:
            return True
        if w.status_code not in (400, 409, 412):
            break
    print("  warning: inbox not updated", file=sys.stderr)
    return False


def update(s, doc, fields):
    mask = "&".join(f"updateMask.fieldPaths={k}" for k in fields)
    pre = f"currentDocument.updateTime={doc['updateTime']}"
    values = {}
    for k, v in fields.items():
        if isinstance(v, bool):
            values[k] = {"booleanValue": v}
        elif isinstance(v, dt.datetime):
            values[k] = {"timestampValue": iso(v)}
        else:
            values[k] = {"stringValue": str(v)}
    r = s.patch(f"https://firestore.googleapis.com/v1/{doc['name']}?{mask}&{pre}", json={"fields": values}, timeout=30)
    if r.status_code in (400, 409, 412):
        print(f"  skipped: document changed meanwhile ({r.status_code})")
        return False
    r.raise_for_status()
    return True


def main():
    dry = os.environ.get("DRY_RUN") == "1"
    now = dt.datetime.now(dt.timezone.utc)
    s = session()
    docs = due_docs(s)
    print(f"{len(docs)} active notice(s); now {iso(now)}; dry_run={dry}")
    sent = 0
    for doc in docs:
        f = doc.get("fields", {})
        title = f.get("title", {}).get("stringValue", "").strip()
        text = f.get("body", {}).get("stringValue", "").strip()
        repeat = f.get("repeat", {}).get("stringValue", "none")
        at_raw = f.get("sendAt", {}).get("timestampValue")
        doc_id = doc["name"].rsplit("/", 1)[-1]
        if not (title and text and at_raw):
            print(f"- {doc_id}: incomplete, ignored")
            continue
        at = ts(at_raw)
        if at > now:
            continue
        late = now - at
        period = PERIOD.get(repeat)
        fire = late <= MAX_LATE
        changes = {}
        if period:
            nxt = at
            while nxt <= now:
                nxt += period
            changes["sendAt"] = nxt
        else:
            changes["active"] = False
        if fire:
            changes["lastSentAt"] = now
        print(f"- {doc_id}: due {iso(at)} (late {late}), repeat={repeat}, {'send' if fire else 'too late, skip'} → {changes}")
        if dry:
            continue
        # التحديث أولاً (مشروطاً)، ثم الإرسال: إن فشل التحديث لتغيّر المستند لا يُرسل شيء.
        if not update(s, doc, changes):
            continue
        if fire:
            name = send(s, title, text)
            add_to_inbox(s, doc_id, title, text, now)
            sent += 1
            print(f"  sent: {name}")
    print(f"done: {sent} sent")


if __name__ == "__main__":
    try:
        main()
    except requests.HTTPError as e:
        print(f"HTTP error: {e.response.status_code} {e.response.text[:500]}", file=sys.stderr)
        sys.exit(1)
