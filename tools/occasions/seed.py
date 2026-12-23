"""يضيف إلى مجموعة occasions ما ينقصها من القائمة المعتمدة (بقرار صاحب المنتج 2026-12-23).

لا يعدّل ولا يحذف شيئاً موجوداً. يتخطى ما يطابق اسمه (بعد التطبيع) اسماً موجوداً، أو يوافق يوماً محدداً موجوداً،
أو يحتوي أحد الاسمين الآخر (نفس منطق Occasions.seedCandidates)، ويكتب بمعرّف المستند من الملف (create يفشل إن وُجد).
الاستخدام: seed.py <file> <expected_sha256> [--write]
"""
import hashlib, json, re, sys
from google.cloud import firestore

path, expected = sys.argv[1], sys.argv[2]
write = "--write" in sys.argv
skip_ids = set(next((a.split("=",1)[1].split(",") for a in sys.argv if a.startswith("--skip=")), []))
raw = open(path, "rb").read()
digest = hashlib.sha256(raw).hexdigest()
if digest != expected:
    sys.exit(f"fingerprint mismatch: {digest}")
seed = json.loads(raw)

def norm(n):
    n = re.sub(r"[\u064B-\u065F\u0670\u0640\s()\u2014\-«»]", "", n).replace("ال", "")
    for a, b in (("أ", "ا"), ("إ", "ا"), ("آ", "ا"), ("ٱ", "ا"), ("ة", "ه"), ("ى", "ي")):
        n = n.replace(a, b)
    return n

db = firestore.Client()
existing = [d.to_dict() | {"_id": d.id} for d in db.collection("occasions").stream()]
print(f"existing: {len(existing)}")
for e in sorted(existing, key=lambda e: (e.get("hijriMonth", 0), e.get("hijriDay") or 0)):
    print(f"  {e['_id']}: {e.get('hijriDay')}/{e.get('hijriMonth')} {e.get('name')}")
names = [norm(e.get("name", "")) for e in existing]
added, skipped = [], []
for o in seed:
    if o["id"] in skip_ids:
        skipped.append(o["name"] + " (covered by a combined monthly entry)"); continue
    n = norm(o["name"])
    dup = n in names or any(x and (x in n or n in x) for x in names) or (
        o.get("hijriDay") and any(e.get("hijriMonth") == o["hijriMonth"] and e.get("hijriDay") == o["hijriDay"] for e in existing))
    if dup:
        skipped.append(o["name"]); continue
    fields = {k: v for k, v in o.items() if k != "id"}
    if write:
        fields["createdAt"] = firestore.SERVER_TIMESTAMP
        db.collection("occasions").document(o["id"]).create(fields)
    added.append(o["name"])
print(("added" if write else "would add") + f" {len(added)}: " + " | ".join(added))
print(f"skipped as present/similar {len(skipped)}: " + " | ".join(skipped))
