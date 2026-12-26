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
        await page.add_init_script("""
            localStorage.setItem('mahyay.lat','30.0444'); localStorage.setItem('mahyay.lng','31.2357');
            localStorage.setItem('mahyay.city','eg-cairo'); localStorage.setItem('mahyay.ui.mushaf.page','5'); localStorage.setItem('mahyay.ui.mushaf.tafsirOpens','9'); localStorage.setItem('mahyay.country','EG');
        """)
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
        for idx, name in enumerate(["today", "quran", "prayer", "adhkar", "more"]):
            x = W - (W / 5) * (idx + 0.5)
            await page.mouse.click(x, y)
            await shoot(page, f"tab-{name}")
            if name == "quran":
                await page.mouse.click(W * 0.73, 260)
                await page.wait_for_timeout(6000)
                await shoot(page, "mushaf-page")
                await page.mouse.click(W * 0.5, H * 0.45)
                await shoot(page, "mushaf-selected")
                await page.mouse.click(W - 50, 40)
                await shoot(page, "mushaf-back")
            if name == "prayer":
                for k in range(2, 6):
                    await page.mouse.move(W / 2, H / 2)
                    await page.mouse.wheel(0, 700)
                    await shoot(page, f"tab-prayer-{k}")
        # التقويم: من «اليوم» بطاقة التاريخ
        await page.mouse.click(W - (W / 5) * 0.5, y)
        await page.wait_for_timeout(800)
        await page.mouse.click(W / 2, 330)
        await shoot(page, "calendar")
        await b.close()

asyncio.run(run("light"))
asyncio.run(run("dark"))
