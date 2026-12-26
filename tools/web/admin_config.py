"""يكتب hosting/public/admin/config.js بمفتاح المتصفح لمشروع Firebase قبل النشر.

المفتاح عام بطبيعته (يُرسل لكل متصفح) ومقيّد بخدمات Firebase، لكنه لا يُحفظ في المستودع.
يقرؤه حساب خدمة النشر (دور API Keys Viewer) من Google Cloud API Keys.
الاستخدام: GOOGLE_APPLICATION_CREDENTIALS=sa.json python tools/web/admin_config.py hosting/public/admin/config.js
"""
import json
import os
import sys

import google.auth.transport.requests
import requests
from google.oauth2 import service_account

PROJECT = "mahyay-445fd"


def main(out):
    creds = service_account.Credentials.from_service_account_file(
        os.environ["GOOGLE_APPLICATION_CREDENTIALS"], scopes=["https://www.googleapis.com/auth/cloud-platform"])
    creds.refresh(google.auth.transport.requests.Request())
    h = {"Authorization": f"Bearer {creds.token}"}
    base = f"https://apikeys.googleapis.com/v2/projects/{PROJECT}/locations/global/keys"
    resp = requests.get(base, headers=h, timeout=30)
    keys = resp.json().get("keys", []) if resp.ok else []
    if not resp.ok:
        print(f"list keys: HTTP {resp.status_code} {resp.text[:300]}", file=sys.stderr)
    browser = next((k for k in keys if "Browser key" in k.get("displayName", "")), None)
    if not browser:
        sys.exit("browser key not found among: " + ", ".join(k.get("displayName", "?") for k in keys))
    key = requests.get(f"https://apikeys.googleapis.com/v2/{browser['name']}/keyString", headers=h, timeout=30).json()["keyString"]
    cfg = {"apiKey": key, "authDomain": f"{PROJECT}.firebaseapp.com", "projectId": PROJECT}
    with open(out, "w", encoding="utf-8") as f:
        f.write("window.MAHYAY_FIREBASE = " + json.dumps(cfg) + ";\n")
    print("admin config written")


if __name__ == "__main__":
    main(sys.argv[1])
