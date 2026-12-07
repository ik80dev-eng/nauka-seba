// Ścieżki ucznia i rodzica w prawdziwej przeglądarce (R-61). Testy idą po kolei na jednej, świeżej bazie.
const { test, expect } = require("@playwright/test");

const ADMIN_PASSWORD = process.env.E2E_ADMIN_PASSWORD || "ci-haslo-123";

test.describe.configure({ mode: "serial" });

let admin, kid;   // dwie osobne przeglądarki: rodzic (zalogowany) i tablet dziecka

/** Lektor na niby: zapisuje, co i w jakim języku miało być przeczytane (w CI nie ma głosów). */
function fakeSpeech() {
  window.__said = [];
  const fake = {
    speak: u => { window.__said.push([u.lang, u.text]); setTimeout(() => u.onend && u.onend(), 30); },
    cancel() {}, getVoices: () => [], onvoiceschanged: null
  };
  Object.defineProperty(window, "speechSynthesis", { value: fake, configurable: true });
}

/** Zapytanie do API jako rodzic (sesja + token CSRF z ciasteczka). */
async function api(method, path, body) {
  return admin.evaluate(async ([method, path, body]) => {
    const csrf = decodeURIComponent((document.cookie.split("; ").find(c => c.startsWith("XSRF-TOKEN=")) || "").split("=")[1] || "");
    const r = await fetch(path, { method, headers: { "Content-Type": "application/json", "X-XSRF-TOKEN": csrf }, body: body && JSON.stringify(body) });
    if (!r.ok) throw new Error(method + " " + path + " → " + r.status + " " + await r.text());
    return r.json();
  }, [method, path, body]);
}

/** Pytania celu, tak jak widzi je uczeń. */
const goalItems = (page, id) => page.evaluate(async id => {
  const who = JSON.parse(localStorage.getItem("nauka-uczen") || "{}");
  return (await fetch("/api/goals/" + id + "/items", { headers: { "X-Student": String(who.id) } })).json();
}, id);

const squash = s => s.replace(/\s+/g, " ").trim();

/** Dobra odpowiedź na bieżące pytanie: po treści (luka „___” wyświetla się jako „?”), w dyktandzie — po tekście nagrania. */
async function rightAnswer(page, items) {
  const q = squash(await page.textContent("#q"));
  const tr = page.locator("#q .transcript");
  if (await tr.count()) {   // dyktando / słuchanie: tekst nagrania jest w ukrytym polu
    const t = squash(await tr.textContent());
    const it = items.find(it => it.question.includes("[dyktuj " + t + "]") || it.question.includes("[słuchaj " + t + "]"));
    expect(it, "nagranie „" + t + "” z materiału").toBeTruthy();
    return it.answers[0];
  }
  const it = items.find(it => squash(it.question.replace(/___/g, "?")) === q);
  expect(it, "pytanie „" + q + "” z materiału").toBeTruthy();
  return it.answers[0];
}

async function reply(page, text) {
  if (await page.isVisible("#choices button")) await page.locator(`#choices button[data-v="${text}"]`).click();
  else { await page.fill("#typeIn", text); await page.press("#typeIn", "Enter"); }
}

async function skipIntro(page) {
  await expect(page.locator("#intro, #quiz").locator("visible=true").first()).toBeVisible();
  while (await page.isVisible("#introNext")) await page.click("#introNext");
  await expect(page.locator("#quiz")).toBeVisible();
}

test.beforeAll(async ({ browser }) => {
  admin = await (await browser.newContext()).newPage();
  const kc = await browser.newContext({ viewport: { width: 420, height: 900 } });
  await kc.addInitScript(fakeSpeech);
  kid = await kc.newPage();
  for (const p of [admin, kid]) p.on("pageerror", e => { throw e; });
});

test("pierwsze uruchomienie: uczeń podaje imię", async () => {
  await kid.goto("./");
  await expect(kid.locator("#nameCard")).toBeVisible();
  await kid.fill("#nameIn", "Seba");
  await kid.press("#nameIn", "Enter");
  await expect(kid.locator("#h")).toHaveText("Cześć, Seba! Co dziś ćwiczymy?");
  await expect(kid.locator("#goals")).toContainText("Poproś rodzica");
  await expect(kid.locator("#ver")).toContainText("Wersja");
});

let goalBe;
test("rodzic loguje się i ustawia cel", async () => {
  await admin.goto("admin/");
  await expect(admin).toHaveURL(/login/);
  await admin.fill("#username", "rodzic");
  await admin.fill("#password", ADMIN_PASSWORD);
  await Promise.all([admin.waitForURL(/admin/), admin.click("button[type=submit]")]);
  const g = await api("POST", "/api/goals", { areaId: "angielski", name: "E2E: to be", setIds: ["be"], need: 1, targets: { masteredPct: 80 } });
  goalBe = g.goal.id;
  await admin.reload();
  await expect(admin.locator("#tab-goals")).toContainText("E2E: to be");
});

test("nauka: Poznaj, poprawa błędu, przerwana runda wraca, runda zaliczona", async () => {
  await kid.goto("./");
  await expect(kid.locator(".goal h3")).toHaveText("E2E: to be");
  await kid.click(".goal a.go");
  const items = await goalItems(kid, goalBe);
  expect(items).toHaveLength(12);
  await skipIntro(kid);

  // pierwsza odpowiedź zła → trzeba poprawić
  const right = await rightAnswer(kid, items);
  const wrong = items.flatMap(i => i.wrong).find(w => w !== right) || "xyz";
  await reply(kid, wrong);
  await expect(kid.locator("#fb")).toContainText("Poprawnie");
  await reply(kid, right);
  await expect(kid.locator("#fb")).toContainText("teraz dobrze");
  await kid.click("#nextBtn");

  // dwie dobre i przerwa (zamknięcie / odświeżenie)
  for (let i = 0; i < 2; i++) {
    await reply(kid, await rightAnswer(kid, items));
    await kid.click("#nextBtn");
  }
  await kid.reload();
  await expect(kid.locator("#resumeNote")).toContainText("Wracasz do przerwanej rundy");

  for (let n = 0; n < 40 && !(await kid.isVisible("#scrEnd")); n++) {
    await expect(kid.locator("#quiz")).toBeVisible();
    await reply(kid, await rightAnswer(kid, items));
    await kid.click("#nextBtn");
  }
  await expect(kid.locator("#endTitle")).toContainText("Runda zaliczona, Seba");
  await expect(kid.locator("#endScore")).toHaveText("8 / 12");
});

test("start: seria dni i postęp celu", async () => {
  await kid.goto("./");
  await expect(kid.locator(".streak")).toContainText("1");
  await expect(kid.locator(".streak")).toContainText("dzień nauki z rzędu");
  await expect(kid.locator(".goal").last()).toContainText("Poznane w trybie nauki: 8 z 12");
});

test("polski: dyktando czytane po polsku, pisownia co do litery", async () => {
  const g = await api("POST", "/api/goals", { areaId: "polski", name: "E2E: dyktando", setIds: ["pl-dyktando-slowa"], need: 1, targets: { masteredPct: 80 } });
  await kid.goto("apps/cwicz/?goal=" + g.goal.id);
  const items = await goalItems(kid, g.goal.id);
  await skipIntro(kid);
  const word = await rightAnswer(kid, items);
  // lektor czyta to słowo po polsku
  await expect.poll(() => kid.evaluate(() => window.__said.slice(-1)[0] || [])).toEqual(["pl-PL", word]);
  await expect(kid.locator("#q .transcript")).toBeHidden();   // słowa nie widać, zanim uczeń napisze
  // bez ogonków i wielką literą — to błąd w polskim
  const bad = word[0].toUpperCase() + word.slice(1).normalize("NFD").replace(/[̀-ͯ]/g, "").replace(/ł/g, "l");
  await reply(kid, bad);
  await expect(kid.locator("#fb")).toContainText("Napisane: " + bad);
  await reply(kid, word);
  await expect(kid.locator("#fb")).toContainText("teraz dobrze");
});

test("rodzic: co uczeń robi teraz, czas nauki i etap celu", async () => {
  await kid.evaluate(() => NaukaSync.flush());   // odpowiedzi z dyktanda mogą jeszcze czekać w kolejce tabletu
  await admin.goto("admin/");
  await expect(admin.locator("#nowHead")).toContainText("Uczy się teraz");
  await expect(admin.locator("#nowHead")).toContainText("E2E: dyktando");
  await expect(admin.locator("#nowList .sit")).toHaveCount(1);
  await expect(admin.locator("#nowTiles")).toContainText("Czas nauki dziś");
  await expect(admin.locator("#goalList")).toContainText("Etap 1 z 3: nauka");
  await expect(admin.locator("#goalList")).toContainText("Czas nauki nad tym celem");
  await admin.screenshot({ path: "test-results/panel-co-ostatnio.png", fullPage: true });
});

test("rodzic: statystyki z serią i kopia zapasowa", async () => {
  await admin.goto("admin/");
  await admin.click("nav [data-tab=stats]");
  await expect(admin.locator("#stTiles")).toContainText("Seria dni z rzędu");
  await expect(admin.locator("#stTiles")).toContainText("🔥 1");
  await expect(admin.locator("#stTime svg")).toBeVisible();
  await admin.click("nav [data-tab=server]");
  await expect(admin.locator("#srvTiles")).toContainText(/Wersja|wersja/);
  await admin.click("#bkNow");
  await expect(admin.locator("#bkList")).toContainText("ręczna");
});
