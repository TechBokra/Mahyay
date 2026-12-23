"""لقطات واجهة الويب للمراجعة: يفتح النسخة المبنية محلياً بحجم موبايل ويصوّر الأقسام الخمسة (فاتح وداكن)."""
import asyncio, sys
from playwright.async_api import async_playwright

URL = sys.argv[1]
W, H = 412, 915

async def shoot(page, name):
    await page.wait_for_timeout(1500)
    await page.screenshot(path=f"shots/{name}.png")

async def run(scheme):
    async with async_playwright() as p:
        b = await p.chromium.launch()
        page = await b.new_page(viewport={"width": W, "height": H}, device_scale_factor=2, color_scheme=scheme, locale="ar-EG", timezone_id="Africa/Cairo")
        await page.goto(URL)
        await page.wait_for_timeout(9000)
        await shoot(page, f"{scheme}-today-1")
        for i in range(2, 5):
            await page.mouse.move(W / 2, H / 2)
            await page.mouse.wheel(0, 700)
            await shoot(page, f"{scheme}-today-{i}")
        if scheme == "dark":
            await b.close(); return
        # الشريط السفلي RTL: اليوم أقصى اليمين.
        y = H - 40
        for idx, name in enumerate(["today", "quran", "prayer", "worship", "more"]):
            x = W - (W / 5) * (idx + 0.5)
            await page.mouse.click(x, y)
            await shoot(page, f"tab-{name}")
            if name == "prayer":
                for k in range(2, 4):
                    await page.mouse.move(W / 2, H / 2)
                    await page.mouse.wheel(0, 700)
                    await shoot(page, f"tab-prayer-{k}")
        # التقويم من «المزيد»
        await b.close()

asyncio.run(run("light"))
asyncio.run(run("dark"))
