// Wspólne kroki testów end-to-end (R-57).
const { expect } = require("@playwright/test");

const ADMIN = { user: process.env.ADMIN_USERNAME || "rodzic", pass: process.env.ADMIN_PASSWORD || "ci-haslo-123" };

/** Loguje rodzica i otwiera panel. */
async function zalogujRodzica(page) {
  await page.goto("/admin");
  await page.fill("#username", ADMIN.user);
  await page.fill("#password", ADMIN.pass);
  await page.locator("button[type=submit]").click();
  await expect(page).toHaveURL(/\/admin/);
  await expect(page.locator("#gArea option").first()).toBeAttached();
}

/** Suwak (input type=range): Playwright nie umie go „wypełnić”, więc ustawiamy wartość jak przeciągnięcie. */
async function suwak(page, sel, v) {
  await page.locator(sel).evaluate((el, v) => {
    el.value = v;
    el.dispatchEvent(new Event("input", { bubbles: true }));
    el.dispatchEvent(new Event("change", { bubbles: true }));
  }, String(v));
}

/**
 * Ustawia cel w panelu rodzica tak, jak robi to rodzic: suwaki, przełączniki, przycisk „Ustaw cel”.
 * o: { nazwa, obszar, zestawy[], pytan, powtorek, nauka, test, wielkieLitery }
 */
async function ustawCel(page, o) {
  await page.selectOption("#gArea", o.obszar);
  for (const z of o.zestawy) await page.check(`#gSets input[value="${z}"]`);
  if (o.pytan) await suwak(page, "#gPool", o.pytan);
  if (o.powtorek) await suwak(page, "#gNeed", o.powtorek);
  if (o.nauka) await page.check(`input[name=gAnsLearn][value=${o.nauka}]`);
  if (o.test) await page.check(`input[name=gAnsTest][value=${o.test}]`);
  if (o.wielkieLitery === false) await page.uncheck("#mCase");
  if (o.testOdRazu) await page.uncheck("#gLearnFirst");
  await page.fill("#gName", o.nazwa);
  await page.click("#gSave");
  await expect(page.locator("#gMsg")).toHaveText("Cel ustawiony");
}

/** Ekran startowy ucznia; przy pierwszym wejściu podaje imię. Zwraca kartę celu o tej nazwie. */
async function startUcznia(page, imie, cel) {
  await page.goto("/");
  const imieIn = page.locator("#nameIn");
  const karta = page.locator("section.goal", { has: page.locator("h3", { hasText: cel }) });
  await expect(page.locator("#nameIn:visible").or(karta).first()).toBeVisible();
  if (await imieIn.isVisible()) {
    await imieIn.fill(imie);
    await imieIn.press("Enter");
  }
  await expect(karta).toBeVisible();
  return karta;
}

/** Odpowiedzi do pytań celu z serwera: "zestaw|klucz" → pierwsza dobra odpowiedź. */
async function odpowiedzi(page, goalId) {
  const r = await page.request.get(`/api/goals/${goalId}/items`);
  expect(r.ok()).toBeTruthy();
  return new Map((await r.json()).map(it => [it.setId + "|" + it.key, it.answers[0]]));
}

const goalIdZ = href => new URL(href, "http://x").searchParams.get("goal");

/** Przechodzi przez „Poznaj” i odpowiada (wpisując) aż do ekranu końcowego. zmien: jak przerobić dobrą odpowiedź. */
async function odpowiadajDoKonca(page, ans, zmien = a => a) {
  for (let n = 0; n < 200; n++) {
    const intro = page.locator("#introNext"), wpisz = page.locator("#typeIn"), koniec = page.locator("#scrEnd");
    await expect(page.locator("#introNext:visible, #typeIn:enabled:visible, #scrEnd:visible").first()).toBeVisible();
    if (await koniec.isVisible()) return;
    if (await intro.isVisible()) { await intro.click(); continue; }
    const key = await page.locator("#quiz").getAttribute("data-item");
    expect(ans.has(key), `nieznane pytanie ${key}`).toBeTruthy();
    await wpisz.fill(zmien(ans.get(key)));
    await wpisz.press("Enter");
    await page.locator("#nextBtn").click();
  }
  throw new Error("Ćwiczenie się nie skończyło");
}

module.exports = { zalogujRodzica, ustawCel, startUcznia, odpowiedzi, goalIdZ, odpowiadajDoKonca };
