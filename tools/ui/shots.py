"""لقطات الشاشات الداخلية للمراجعة (ويب، حجم موبايل)."""
import asyncio, sys
from playwright.async_api import async_playwright

URL = sys.argv[1]
W, H = 412, 915
INIT = """
localStorage.setItem('mahyay.lat','30.0444'); localStorage.setItem('mahyay.lng','31.2357');
localStorage.setItem('mahyay.city','eg-cairo'); localStorage.setItem('mahyay.country','EG');
"""
def tab_x(i): return W - (W / 5) * (i + 0.5)
R, L = 300, 110
SCREENS = [
    ("home", 0, None),
    ("mushaf", 1, (R, 190)), ("listen", 1, (L, 190)), ("hifz", 1, (R, 355)), ("khatma", 1, (L, 355)),
    ("adhkar", 3, (R, 190)), ("nawafil", 3, (L, 190)), ("stats", 3, (R, 355)),
    ("settings", 4, (R, 190)), ("qibla", 2, (70, 100)),
]

async def main():
    async with async_playwright() as p:
        b = await p.chromium.launch()
        for name, tab, pos in SCREENS:
            page = await b.new_page(viewport={"width": W, "height": H}, device_scale_factor=2, locale="ar-EG", timezone_id="Africa/Cairo")
            await page.add_init_script(INIT)
            await page.goto(URL)
            await page.wait_for_timeout(8000)
            await page.mouse.click(tab_x(tab), H - 40)
            await page.wait_for_timeout(1200)
            if pos:
                await page.mouse.click(*pos)
                await page.wait_for_timeout(5000)
            await page.screenshot(path=f"shots/{name}-1.png")
            await page.mouse.move(W / 2, H / 2)
            await page.mouse.wheel(0, 800)
            await page.wait_for_timeout(1500)
            await page.screenshot(path=f"shots/{name}-2.png")
            await page.close()
        await b.close()

asyncio.run(main())
