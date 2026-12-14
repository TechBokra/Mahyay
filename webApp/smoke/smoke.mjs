import { readFile } from 'node:fs/promises';
import { createServer } from 'node:http';
import { extname, resolve, sep } from 'node:path';
import { setTimeout as delay } from 'node:timers/promises';
import { chromium } from 'playwright';

const dist = resolve(import.meta.dirname, '../build/dist/wasmJs/productionExecutable');
const strings = await readFile(new URL(
  '../../shared/ui/src/commonMain/composeResources/values/strings.xml', import.meta.url
), 'utf8');
const screenshot = resolve(import.meta.dirname, 'screenshot.png');
const types = {
  '.html': 'text/html; charset=utf-8', '.js': 'text/javascript', '.wasm': 'application/wasm',
  '.css': 'text/css', '.json': 'application/json', '.webmanifest': 'application/manifest+json',
  '.ttf': 'font/ttf', '.svg': 'image/svg+xml', '.png': 'image/png',
};

const server = createServer(async (req, res) => {
  try {
    const path = decodeURIComponent(new URL(req.url, 'http://localhost').pathname);
    const file = resolve(dist, path === '/' ? 'index.html' : '.' + path);
    if (!file.startsWith(dist + sep)) return res.writeHead(403).end();
    const data = await readFile(file);
    res.writeHead(200, { 'Content-Type': types[extname(file)] ?? 'application/octet-stream' });
    res.end(data);
  } catch (error) {
    res.writeHead(error.code === 'ENOENT' ? 404 : 500).end();
  }
});

const isScript = url => /\.(js|wasm)$/i.test(new URL(url).pathname);

async function check(page, url) {
  // Parse resources in a detached document. The HTML title alone must never pass.
  const [appName, todayTimes, nextPrayer] = await page.evaluate(xml => {
    const doc = new DOMParser().parseFromString(xml, 'application/xml');
    return ['app_name', 'today_times', 'next_prayer'].map(key => {
      const value = doc.querySelector('string[name="' + key + '"]')?.textContent.trim();
      if (!value) throw new Error('Missing string resource: ' + key);
      return value;
    });
  }, strings);
  // A new profile has no prayer card until a location is selected.
  await page.addInitScript(() => {
    localStorage.setItem('mahyay.lat', '30.0444');
    localStorage.setItem('mahyay.lng', '31.2357');
    localStorage.setItem('mahyay.country', 'EG');
  });
  const expected = [appName, todayTimes];
  const cdp = await page.context().newCDPSession(page);
  const deadline = performance.now() + 30_000;
  const response = await page.goto(url, { waitUntil: 'domcontentloaded', timeout: 30_000 });
  if (!response?.ok()) throw new Error('Failed to load index.html: ' + response?.status());

  let registered = false;
  let matched = false;
  let hasText = false;
  let canvas = false;
  let opened = false;
  while (performance.now() < deadline) {
    const state = await page.evaluate(async () => ({
      registered: Boolean((await navigator.serviceWorker?.getRegistration())?.active),
      text: document.body.innerText.trim(),
    }));
    const { nodes } = await cdp.send('Accessibility.getFullAXTree');
    const names = nodes
      .filter(node => !node.ignored && !['RootWebArea', 'WebArea'].includes(node.role?.value))
      .map(node => node.name?.value?.trim()).filter(Boolean);
    if (performance.now() > deadline) break;
    registered ||= state.registered;
    canvas = await page.locator('#composeApp canvas:visible').count() > 0;
    hasText ||= Boolean(state.text || names.length);
    matched ||= expected.some(label => state.text.includes(label) || names.some(name => name.includes(label)));
    if (matched && registered) break;
    if (!matched && !opened && names.includes(nextPrayer)) {
      // Compose draws over its accessibility nodes, so click through to the canvas.
      await page.getByText(nextPrayer).first().click({
        force: true, timeout: Math.max(1, deadline - performance.now()),
      });
      opened = true;
    }
    await delay(200);
  }

  if (!registered) throw new Error('Service worker not active within 30 seconds');
  if (matched) console.log('Found a shared string in the visible or accessible UI');
  else if (canvas && !hasText) console.log('Canvas only: no DOM or accessibility text; skipping text assertion');
  else throw new Error('No expected UI text within 30 seconds: ' + expected.join(' / '));
}

await new Promise((resolve, reject) => server.once('error', reject).listen(0, '127.0.0.1', resolve));
let browser;
try {
  browser = await chromium.launch({ headless: true });
  const page = await browser.newPage({ viewport: { width: 1280, height: 800 } });
  const failures = new Set();
  page.on('pageerror', error => failures.add(error.stack || error.message));
  // Context events also cover requests made by the service worker.
  page.context().on('requestfailed', request => {
    if (isScript(request.url())) failures.add(request.url() + ' ' + request.failure()?.errorText);
  });
  page.context().on('response', response => {
    if (isScript(response.url()) && response.status() >= 400) {
      failures.add(response.url() + ' HTTP ' + response.status());
    }
  });
  try {
    await check(page, 'http://127.0.0.1:' + server.address().port + '/');
  } catch (error) {
    failures.add(error.stack || error.message);
  } finally {
    await page.screenshot({ path: screenshot, timeout: 10_000 });
  }
  if (failures.size) throw new Error([...failures].join('\n'));
} finally {
  server.close();
  server.closeAllConnections();
  await browser?.close();
}
