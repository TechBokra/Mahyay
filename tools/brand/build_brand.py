#!/usr/bin/env python3
"""يبني كل صور الشعار من الأصل docs/brand/mahyay-logo-512.png (شعار صاحب المنتج كما في صفحة Play، بخلفية شفافة).

لا يُعاد رسم الشعار ولا تُغيَّر ألوانه: قص وتحجيم فقط، ونسخة ظلّية للأيقونة أحادية اللون في أندرويد 13+.
التشغيل: python3 tools/brand/build_brand.py
"""
import pathlib
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parents[2]
WEB = ROOT / "webApp/src/wasmJsMain/resources"
RES = ROOT / "app/src/main/res/drawable-nodpi"
src = Image.open(ROOT / "docs/brand/mahyay-logo-512.png").convert("RGBA")
logo = src.crop(src.getchannel("A").getbbox())


def on(size, share, bg=None):
    """الشعار في وسط مربع، عرضه [share] من الضلع."""
    w = round(size * share)
    h = round(w * logo.height / logo.width)
    out = Image.new("RGBA", (size, size), bg or (0, 0, 0, 0))
    small = logo.resize((w, h), Image.LANCZOS)
    out.alpha_composite(small, ((size - w) // 2, (size - h) // 2))
    return out


def rounded(img, r):
    from PIL import ImageDraw
    big = Image.new("L", (img.width * 4, img.height * 4), 0)
    ImageDraw.Draw(big).rounded_rectangle((0, 0, big.width - 1, big.height - 1), r * 4, fill=255)
    img.putalpha(big.resize(img.size, Image.LANCZOS))
    return img


WHITE = (255, 255, 255, 255)
RES.mkdir(parents=True, exist_ok=True)
on(512, 0.96).save(ROOT / "shared/ui/src/commonMain/composeResources/drawable/mahyay_logo.png", optimize=True)
# أيقونة أندرويد التكيفية: المنطقة الآمنة دائرة قطرها 66 من 108.
fg = on(432, 0.56)
fg.save(RES / "ic_launcher_logo.png", optimize=True)
mono = Image.new("RGBA", fg.size, (0, 0, 0, 0))
mono.paste((255, 255, 255, 255), mask=fg.getchannel("A"))
mono.save(RES / "ic_launcher_logo_mono.png", optimize=True)
rounded(on(192, 0.82, WHITE), 40).save(WEB / "icon-192.png", optimize=True)
rounded(on(512, 0.82, WHITE), 108).save(WEB / "icon-512.png", optimize=True)
on(512, 0.62, WHITE).convert("RGB").save(WEB / "icon-maskable-512.png", optimize=True)
rounded(on(64, 0.92, WHITE), 14).save(WEB / "favicon.png", optimize=True)
