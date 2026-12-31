"""python3 -m unittest tools/push/test_scheduled_push.py — بلا شبكة."""
import datetime as dt
import json
import pathlib
import sys
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import scheduled_push as p


class R:
    def __init__(self, code, body=None):
        self.status_code, self.body, self.ok = code, body, code < 400

    def json(self):
        return self.body


class Store:
    """مستند واحد بشرط updateTime كما في Firestore."""

    def __init__(self, conflicts=0):
        self.doc, self.conflicts, self.patches = None, conflicts, 0

    def get(self, url, timeout):
        return R(200, self.doc) if self.doc else R(404)

    def post(self, url, json, timeout):
        self.patches += 1
        w = json["writes"][0]
        assert w["update"]["name"].startswith("projects/") and w["update"]["name"].endswith(p.INBOX)
        if self.conflicts:
            self.conflicts -= 1
            return R(409)
        assert w["currentDocument"] == ({"updateTime": self.doc["updateTime"]} if self.doc else {"exists": False})
        self.doc = {"fields": w["update"]["fields"], "updateTime": str(self.patches)}
        return R(200)


class WaitTest(unittest.TestCase):
    now = dt.datetime(2026, 12, 31, 12, tzinfo=dt.timezone.utc)

    def doc(self, hours, title="ع"):
        return {"fields": {"title": {"stringValue": title}, "body": {"stringValue": "ن"}, "sendAt": {"timestampValue": p.iso(self.now + dt.timedelta(hours=hours))}}}

    def test_nearest_within_horizon(self):
        self.assertEqual(p.upcoming([self.doc(8), self.doc(2), self.doc(30)], self.now), self.now + dt.timedelta(hours=2))
        self.assertIsNone(p.upcoming([self.doc(30), self.doc(-1)], self.now))

    def test_incomplete_never_keeps_it_waiting(self):
        self.assertFalse(p.complete(self.doc(1, " ")))
        self.assertFalse(p.complete({"fields": {}}))
        self.assertTrue(p.complete(self.doc(1)))


    def test_notice_already_on_phones(self):
        f = self.doc(1)["fields"]
        self.assertFalse(p.on_phones(f))
        self.assertTrue(p.on_phones({**f, "phonesAt": f["sendAt"]}))
        # تكرار: بعد تقديم الموعد يعود الإرسال إلى الخادم.
        self.assertFalse(p.on_phones({**f, "phonesAt": self.doc(-23)["fields"]["sendAt"]}))
        self.assertFalse(p.on_phones({**f, "phonesAt": {"nullValue": None}}))


class InboxTest(unittest.TestCase):
    now = dt.datetime(2026, 12, 29, 12, tzinfo=dt.timezone.utc)

    def items(self, s):
        return json.loads(s.doc["fields"]["json"]["stringValue"])

    def test_creates_then_prepends(self):
        s = Store()
        self.assertTrue(p.add_to_inbox(s, "a", "أول", "نص", self.now))
        self.assertTrue(p.add_to_inbox(s, "b", "ثان", "نص", self.now + dt.timedelta(hours=1)))
        self.assertEqual([x["title"] for x in self.items(s)], ["ثان", "أول"])
        self.assertEqual(set(self.items(s)[0]), {"id", "title", "body", "at"})

    def test_retries_on_conflict_and_gives_up(self):
        self.assertTrue(p.add_to_inbox(Store(conflicts=2), "a", "t", "b", self.now))
        self.assertFalse(p.add_to_inbox(Store(conflicts=9), "a", "t", "b", self.now))

    def test_caps_by_count_and_age(self):
        ms = 100 * 24 * 3600 * 1000
        old = [{"id": str(i), "at": ms - i} for i in range(60)] + [{"id": "z", "at": 0}]
        out = p.inbox_items(json.dumps(old), {"id": "n", "at": ms}, ms)
        self.assertEqual(len(out), p.INBOX_MAX)
        self.assertNotIn("z", [x["id"] for x in out])
        self.assertEqual(p.inbox_items("{bad", {"id": "n", "at": ms}, ms), [{"id": "n", "at": ms}])


if __name__ == "__main__":
    unittest.main()
