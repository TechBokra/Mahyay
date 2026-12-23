"""يحوّل privacy.html وterms.html المنشورتين إلى كتل نصية يعرضها التطبيق داخلياً (النص نفسه بلا تعديل).
المصدر الوحيد هو ملفات HTML في webApp؛ يتحقق سير الويب من تطابق الملفين المولّدين. الاستخدام: python3 tools/legal/gen.py"""
import json, re, sys
from html.parser import HTMLParser

class Blocks(HTMLParser):
    def __init__(self):
        super().__init__(); self.out = []; self.cur = None; self.skip = 0
    def handle_starttag(self, t, a):
        if t in ("script", "style", "nav", "footer"): self.skip += 1
        if self.skip: return
        cls = dict(a).get("class", "")
        if t in ("h1", "h2", "h3", "p", "li") or (t == "div" and "meta" in cls):
            self.cur = [t, ""]
    def handle_endtag(self, t):
        if t in ("script", "style", "nav", "footer"): self.skip -= 1; return
        if self.cur and t == self.cur[0]:
            s = re.sub(r"\s+", " ", self.cur[1]).strip()
            kind = {"h3": "h2", "div": "meta"}.get(self.cur[0], self.cur[0])
            if s and not (kind == "meta" and "آخر تحديث" not in s):
                self.out.append({"t": kind, "s": s})
            self.cur = None
    def handle_data(self, d):
        if self.cur and not self.skip: self.cur[1] += d

for name in ("privacy", "terms"):
    p = Blocks(); p.feed(open(f"webApp/src/wasmJsMain/resources/{name}.html", encoding="utf-8").read())
    # سطر لكل كتلة: النوع ثم «|» ثم النص (المسافات مطوية فلا أسطر داخل النص).
    open(f"shared/ui/src/commonMain/composeResources/files/legal/{name}.txt", "w", encoding="utf-8").write(
        "".join(f"{b['t']}|{b['s']}\n" for b in p.out))
    print(name, len(p.out))
