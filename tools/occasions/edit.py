"""تعديل محدد بقرار صاحب المنتج (2026-12-23): إبقاء الجزء المتفق عليه من مدخلين في 1.3.1. --write للكتابة."""
import json, sys
from google.cloud import firestore
EDITS = {
    "sV347ZAJnJa7gfciuBjo": {"name": "وصول النبي ﷺ إلى المدينة"},
    "DDjjyAIC8dSEstDEIiTp": {"name": "تحويل القبلة", "hijriDay": firestore.DELETE_FIELD},
}
db = firestore.Client()
for doc_id, change in EDITS.items():
    ref = db.collection("occasions").document(doc_id)
    print("BEFORE", doc_id, json.dumps(ref.get().to_dict(), ensure_ascii=False, default=str))
    d = ref.get().to_dict()["description"]
    if doc_id == "sV347ZAJnJa7gfciuBjo":
        change["description"] = d[d.index("ربيع الأول – السنة"):]
    else:
        change["description"] = d[:d.index("\r\n\r\nليلة النصف")]
    print("NEWDESC", doc_id, json.dumps(change["description"], ensure_ascii=False))
    if "--write" in sys.argv:
        ref.update(change)
        print("AFTER ", doc_id, json.dumps(ref.get().to_dict(), ensure_ascii=False, default=str))
