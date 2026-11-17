// Browser-navigation core (harness layer — overwritten by `specboot update`).
// Usage: const { withBrowser, capture, loadEnv } = require('./helper');
//
// Config in .env (next to this file, git-ignored; see .env.template):
//   BASE_URL             optional — needed only to resolve /relative routes.
//                        Sub-path bases (https://host/app) are honored.
//   IGNORE_HTTPS_ERRORS  own-app targets: default 1 (accept self-signed certs,
//                        dev/prepro reality). Third-party absolute URLs:
//                        default strict — captures are dated evidence, an
//                        invalid cert should fail loudly; set 1 to override.
// Real environment variables override .env values. A missing .env is fine as
// long as the invocation only uses absolute http(s) URLs.
//
// Project auth hook (project layer, never touched by update): if login.js
// exists next to this file and exports loginIfNeeded, it is invoked after the
// initial navigation — but ONLY when the starting target is the project's own
// app (a /route, or an absolute URL under BASE_URL). Third-party captures
// never trigger the hook, so project credentials cannot leak into someone
// else's login form. Callers can force either way with opts.login.
// CONTRACT (frozen): loginIfNeeded(page, cfg) — exactly two arguments. Future
// helper.js changes must keep this contract; anything new travels inside cfg,
// so filled-in login.js files keep working.
//
// Token discipline: verify from out/<name>.txt (aria snapshot, hundreds of
// tokens); read out/<name>.png only when visual appearance matters.

const fs = require('fs');
const path = require('path');

let chromium;
try {
  ({ chromium } = require('playwright'));
} catch {
  console.error('Playwright is not installed (node_modules missing or incomplete).');
  console.error(`Fix: bash <harness>/setup.sh   — or:   cd ${__dirname} && npm install && npx playwright install chromium`);
  process.exit(3);
}

const OUT_DIR = path.join(__dirname, 'out');

function loadEnv() {
  const envPath = path.join(__dirname, '.env');
  const env = {};
  if (fs.existsSync(envPath)) {
    for (const line of fs.readFileSync(envPath, 'utf8').split('\n')) {
      const m = line.match(/^([A-Za-z_][A-Za-z0-9_]*)=(.*)$/);
      if (m) env[m[1]] = m[2].trim().replace(/^(["'])(.*)\1$/, '$2');
    }
  }
  const get = (key, dflt) => process.env[key] ?? env[key] ?? dflt;
  return {
    baseUrl: get('BASE_URL'),
    ignoreHttpsErrorsRaw: get('IGNORE_HTTPS_ERRORS'), // undefined = unset
    get, // projects read their own keys (credentials, …) through this
  };
}

// A target is "own app" when it is a /route, or an absolute URL under BASE_URL.
function isOwnApp(target, cfg) {
  if (target.startsWith('/')) return true;
  return !!cfg.baseUrl && target.startsWith(cfg.baseUrl.replace(/\/+$/, ''));
}

// Absolute http(s) targets pass through; /routes join onto BASE_URL preserving
// any sub-path in it (new URL() would silently drop it). Throws with an
// actionable message — callers print e.message and exit non-zero.
function resolveTarget(target, cfg) {
  if (/^https?:\/\//.test(target)) return target;
  if (target.startsWith('/')) {
    if (!cfg.baseUrl) {
      throw new Error(
        `Cannot resolve route '${target}': BASE_URL is not set.\n` +
          'Copy .env.template to .env next to helper.js and set BASE_URL,\n' +
          'or pass an absolute http(s) URL instead.'
      );
    }
    return cfg.baseUrl.replace(/\/+$/, '') + target;
  }
  throw new Error(
    `Invalid target '${target}': must start with http(s):// (absolute URL) or / (route under BASE_URL).`
  );
}

// Launch headless Chromium, navigate to startTarget, run the project's auth
// hook if applicable (see header), then fn(page, { cfg, capture, goto }).
// One complete flow per call: authenticated sessions rarely survive a browser
// restart (session cookies, tokens in sessionStorage).
// opts.login: force the auth hook on (true) or off (false); default is the
// own-app heuristic.
async function withBrowser(startTarget, fn, opts = {}) {
  const cfg = loadEnv();
  const startUrl = resolveTarget(startTarget, cfg); // fail before launching
  const ownApp = isOwnApp(startTarget, cfg);
  const useLogin = opts.login ?? ownApp;
  // Own app: ignore TLS errors unless explicitly disabled. Third party:
  // strict unless explicitly enabled (captures are evidence).
  const ignoreHTTPSErrors = ownApp
    ? cfg.ignoreHttpsErrorsRaw !== '0'
    : cfg.ignoreHttpsErrorsRaw === '1';
  const browser = await chromium.launch({ headless: true });
  const ctx = await browser.newContext({
    ignoreHTTPSErrors,
    viewport: { width: 1280, height: 800 },
  });
  const page = await ctx.newPage();
  const goto = (t) =>
    page.goto(resolveTarget(t, cfg), { waitUntil: 'networkidle', timeout: 30000 });
  try {
    await page.goto(startUrl, { waitUntil: 'networkidle', timeout: 30000 });
    const loginPath = path.join(__dirname, 'login.js');
    if (useLogin && fs.existsSync(loginPath)) {
      const login = require(loginPath);
      if (typeof login.loginIfNeeded === 'function') {
        await login.loginIfNeeded(page, cfg); // frozen contract: (page, cfg)
      }
    }
    return await fn(page, { cfg, capture, goto });
  } finally {
    await browser.close();
  }
}

// Save an aria snapshot (primary, cheap) and a PNG screenshot (secondary).
// opts.fullPage captures the whole scroll height (long pages, documentation).
async function capture(page, name, opts = {}) {
  if (!fs.existsSync(OUT_DIR)) fs.mkdirSync(OUT_DIR, { recursive: true });
  const txtPath = path.join(OUT_DIR, `${name}.txt`);
  const pngPath = path.join(OUT_DIR, `${name}.png`);
  const snap = await page.locator('body').ariaSnapshot();
  fs.writeFileSync(txtPath, snap);
  await page.screenshot({ path: pngPath, fullPage: !!opts.fullPage });
  const rel = (p) => path.relative(process.cwd(), p);
  console.log(`CAPTURE ${name}: ${rel(txtPath)} (${snap.length} chars, read this first) + ${rel(pngPath)}`);
}

module.exports = { withBrowser, capture, loadEnv, resolveTarget, isOwnApp };
