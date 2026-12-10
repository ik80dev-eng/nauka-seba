// Wspólne fixtury testów end-to-end: pokrycie kodu JavaScript (V8) z każdej otwartej strony.
// Każdy test importuje `test` i `expect` stąd zamiast z @playwright/test.
const base = require("@playwright/test");
const { zbierz } = require("../pokrycie-js");

/** Włącza zbieranie pokrycia na stronie (przed pierwszym wejściem na adres). */
async function sledz(page, strony) {
  if (strony.has(page) || page.isClosed()) return;
  strony.add(page);
  await page.coverage.startJSCoverage({ resetOnNavigation: false });
  const close = page.close.bind(page);
  page.close = async opts => { await zakoncz(page, strony); return close(opts); };
}

/** Kończy zbieranie na stronie i dopisuje wynik do raportu. */
async function zakoncz(page, strony) {
  if (!strony.has(page)) return;
  strony.delete(page);
  if (page.isClosed()) return;
  try { await zbierz(await page.coverage.stopJSCoverage()); } catch (e) { /* strona zamknięta w trakcie */ }
}

const test = base.test.extend({
  // strony otwarte w teście (także w nowych kontekstach przeglądarki — tablet, komputer, rodzic)
  _strony: [async ({}, use) => { await use(new Set()); }, { scope: "test" }],

  page: async ({ page, _strony }, use) => {
    await sledz(page, _strony);
    await use(page);
    await zakoncz(page, _strony);
  },

  // nowe konteksty przeglądarki w teście (browser.newContext) też są śledzone
  // zależność od `context`: koniec zbierania przed automatycznym zamknięciem kontekstów testu
  _koniec: [async ({ browser, context, _strony }, use) => {
    const newContext = browser.newContext;
    browser.newContext = async (...args) => {
      const ctx = await newContext.apply(browser, args);
      const newPage = ctx.newPage.bind(ctx);
      ctx.newPage = async () => { const p = await newPage(); await sledz(p, _strony); return p; };
      return ctx;
    };
    try { await use(); } finally { browser.newContext = newContext; }
    for (const p of [..._strony]) await zakoncz(p, _strony);
  }, { scope: "test", auto: true }],
});

module.exports = { test, expect: base.expect };
