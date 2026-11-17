// [FILL IN] Project auth hook — PROJECT LAYER: `specboot update` never touches
// this file. Implement how YOUR app logs in, or keep the no-op for apps
// without login (web capture of public pages never authenticates).
//
// CONTRACT (frozen): loginIfNeeded(page, cfg) — invoked by helper.js after the
// initial navigation, with exactly these two arguments. `page` is the live
// Playwright page; `cfg` comes from loadEnv() — read your .env keys with
// cfg.get('MY_KEY') (see .env.template). Return normally when logged in (or
// when no login was needed); throw if the login failed so the run aborts
// loudly instead of "verifying" an error page.

module.exports = {
  async loginIfNeeded(page, cfg) {
    // [FILL IN] — worked examples below; delete what you don't use.
  },
};

/* Example 1 — single-page login form:

  async loginIfNeeded(page, cfg) {
    if (!page.url().includes('/login')) return; // already authenticated
    await page.fill('#username', cfg.get('UI_USER'));
    await page.fill('#password', cfg.get('UI_PASSWORD'));
    await page.click('button[type="submit"]');
    await page.waitForLoadState('networkidle');
    if (page.url().includes('/login')) {
      throw new Error('Login failed: still on the login page.');
    }
  }
*/

/* Example 2 — two-step OIDC theme (e.g. Keycloak: username page → submit →
   password page; also handles the single-page variant of the same form):

  async loginIfNeeded(page, cfg) {
    if (!page.url().includes('keycloak')) return; // not redirected to the IdP
    await page.fill('#username', cfg.get('UI_USER'));
    if (!(await page.locator('#password').count())) {
      await page.click('#kc-login');
      await page.waitForSelector('#password', { timeout: 15000 });
    }
    await page.fill('#password', cfg.get('UI_PASSWORD'));
    await page.click('#kc-login');
    await page.waitForLoadState('networkidle', { timeout: 30000 });
    if (page.url().includes('keycloak')) {
      throw new Error('Login failed: still on the IdP after submitting credentials.');
    }
  }
*/
