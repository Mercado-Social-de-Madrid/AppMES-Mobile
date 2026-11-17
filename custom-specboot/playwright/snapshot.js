// Capture one or more pages: aria snapshot (.txt) + screenshot (.png) in out/.
// Usage: node snapshot.js [--full-page] [--no-login] <target> <name> [<target> <name> ...]
//   <target> starting with http(s):// — absolute URL, works with no .env at all
//   <target> starting with /          — route resolved against BASE_URL (.env)
// The project login hook only runs when the FIRST target is the project's own
// app (a /route, or an absolute URL under BASE_URL); --no-login forces it off.
// Examples:
//   node snapshot.js https://example.com home
//   node snapshot.js --full-page https://example.com/docs docs-full
//   node snapshot.js /login login /dashboard dash

const { withBrowser, capture } = require('./helper');

const args = process.argv.slice(2);
const opts = {};
let fullPage = false;
while (args[0] === '--full-page' || args[0] === '--no-login') {
  if (args[0] === '--full-page') fullPage = true;
  else opts.login = false;
  args.shift();
}
if (args.length < 2 || args.length % 2 !== 0) {
  console.error('Usage: node snapshot.js [--full-page] [--no-login] <url-or-route> <name> [<url-or-route> <name> ...]');
  process.exit(2);
}

const pairs = [];
for (let i = 0; i < args.length; i += 2) pairs.push([args[i], args[i + 1]]);

withBrowser(
  pairs[0][0],
  async (page, { goto }) => {
    for (let i = 0; i < pairs.length; i++) {
      const [target, name] = pairs[i];
      if (i > 0) await goto(target); // first target already loaded by withBrowser
      await page.waitForTimeout(1500);
      console.log(`${name} → ${page.url()}`);
      await capture(page, name, { fullPage });
    }
  },
  opts
).catch((e) => {
  console.error('ERROR:', e.message);
  process.exit(1);
});
