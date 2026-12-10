// Wcześniejsze aplikacje bez serwera: „Tabliczka mnożenia” i „English: he, she, it” (R-23: wiele modułów).
const { test, expect } = require("./fixtury");

async function otworz(page, url) {
  await page.goto(url);
  await page.evaluate(() => localStorage.clear());
  await page.reload();
}

/* ---------- tabliczka ---------- */
const wynik = async page => { const [a, b] = (await page.locator("#qTxt").innerText()).split("×").map(x => +x.trim()); return a * b; };
async function wpiszLiczbe(page, n) {
  for (const c of String(n)) await page.click(`#pad button[data-k="${c}"]`);
  await page.click('#pad button[data-k="ok"]');
}
/** Czeka na nowe pytanie (pole odpowiedzi „?”) albo ekran wyniku. */
const pytanieTab = page => expect(page.locator("#scrPlay:not(.hide) #ansBox.ans:not(.ok):not(.bad), #scrRes:not(.hide)").first()).toBeVisible();

test("[R-23] tabliczka mnożenia: trening 20 pytań, błędne wracają, poprawa błędów, mapa opanowania", async ({ page }) => {
  await otworz(page, "/apps/tabliczka/");
  await page.click("#noneBtn");
  await expect(page.locator("#goBtn")).toBeDisabled();
  await page.click('#chips .chip[data-n="2"]');
  await page.click("#goBtn");
  // pierwsza odpowiedź zła (poprawianie klawiszem ⌫), potem same dobre
  await page.click('#pad button[data-k="9"]');
  await page.click('#pad button[data-k="9"]');
  await page.click('#pad button[data-k="del"]');
  await expect(page.locator("#ansBox")).toHaveText("9");
  const dobra = await wynik(page);
  await wpiszLiczbe(page, dobra === 99 ? 98 : 99);
  await expect(page.locator("#msg.bad")).toContainText(`= ${dobra}. Wróci za chwilę!`);
  for (let i = 0; i < 25; i++) {
    await pytanieTab(page);
    if (await page.locator("#scrRes").isVisible()) break;
    await expect(page.locator("#progTxt")).toContainText("z 20");
    if (i % 2) await wpiszLiczbe(page, await wynik(page));
    else { await page.keyboard.type(String(await wynik(page))); await page.keyboard.press("Enter"); }   // klawiatura fizyczna
  }
  await expect(page.locator("#resInfo")).toHaveText(/^20 dobrze, 1 pomyłek\. Najdłuższa seria: \d+\.$/);
  await expect(page.locator("#mistList span")).toHaveCount(1);
  await expect(page.locator("#mapRes .c3, #mapRes .c2, #mapRes .c1").first()).toBeVisible();
  // poprawa błędów: to samo działanie w obie strony
  await page.click("#fixBtn");
  for (let i = 0; i < 2; i++) { await pytanieTab(page); await wpiszLiczbe(page, await wynik(page)); }
  await expect(page.locator("#scrRes")).toBeVisible();
  await expect(page.locator("#resTitle")).toHaveText("Mistrzowsko!");
  await page.click("#menuBtn");
  await page.click("#allBtn");
  await expect(page.locator('#chips .chip[aria-pressed="true"]')).toHaveCount(10);
  await page.click("#sndBtn");
  await expect(page.locator("#sndBtn")).toHaveText("🔇 Cisza");
});

test("[R-23] tabliczka mnożenia: na czas 60 s i rekord", async ({ page }) => {
  await page.clock.install();
  await otworz(page, "/apps/tabliczka/");
  await page.click('.mode[data-mode="czas"]');
  await page.click("#goBtn");
  await wpiszLiczbe(page, await wynik(page));
  await page.clock.runFor(700);
  await expect(page.locator("#progTxt")).toHaveText("Dobrze: 1");
  await page.clock.runFor(61_000);
  await expect(page.locator("#resTitle")).toHaveText("Nowy rekord!");
  await page.click("#menuBtn");
  await expect(page.locator("#recordTxt")).toHaveText("Rekord w trybie „Na czas”: 1 klocków w 60 s.");
  // przerwanie przyciskiem „Stop”
  await page.click('.mode[data-mode="trening"]');
  await page.click("#goBtn");
  await page.click("#stopBtn");
  await expect(page.locator("#scrRes")).toBeVisible();
});

/* ---------- he, she, it ---------- */
const TRZECIA = ["He", "She", "It", "My dad", "My mum", "Anna", "My cat"];
const BE = { I: "am", You: "are", We: "are", They: "are", "Tom and Anna": "are", "My friends": "are" };
const zS = b => /[^aeiou]y$/.test(b) ? b.slice(0, -1) + "ies" : /(s|sh|ch|x|o)$/.test(b) ? b + "es" : b + "s";
/** Dobra odpowiedź z treści zadania: rodzaj, podmiot, opcje, polskie tłumaczenie. */
async function poprawna(page) {
  const kind = await page.locator("#kind").innerText();
  const kto = (await page.locator("#sent").innerText()).split("?")[0].trim();
  const opts = await page.locator("#opts .opt").evaluateAll(bs => bs.map(b => b.dataset.v));
  const trzecia = TRZECIA.includes(kto);
  if (kind === "to be") return trzecia ? "is" : BE[kto];
  if (kind === "have czy has?") return trzecia ? "has" : "have";
  if (kind === "play czy plays?") { const [x, y] = opts.sort((a, b) => a.length - b.length); return trzecia ? y : x; }
  const baza = (await page.locator("#pl").innerText()).match(/\((\w+)\)$/)[1];
  return zS(baza);
}
const pytanieHsi = page => expect(page.locator("#scrPlay:not(.hide) #msg:empty, #scrRes:not(.hide)").first()).toBeAttached();

test("[R-23] he, she, it: wszystkie rodzaje zadań, wyjaśnienie błędu, poprawa błędów, czytanie na głos", async ({ page }) => {
  await page.addInitScript(() => {
    window.__mowa = [];
    window.SpeechSynthesisUtterance = function (t) { this.text = t; };
    Object.defineProperty(window, "speechSynthesis", { value: {
      getVoices: () => [{ name: "Microsoft David", lang: "en-US" }, { name: "Google UK English Male", lang: "en-GB" }],
      cancel() {}, speak(u) { window.__mowa.push(u.text); }, onvoiceschanged: null } });
  });
  await otworz(page, "/apps/he-she-it/");
  // ustawienia głosu
  await page.click("#voiceSetBtn");
  await expect(page.locator("#voiceSel option").first()).toHaveText("★ Google UK English Male (en-GB)");
  await page.click("#vtest");
  await page.locator(".seg button").first().click();
  await page.selectOption("#voiceSel", "Microsoft David");
  await page.click("#voiceSetBtn");
  // wszystkie tematy
  for (const t of await page.locator(".topic").all()) if ((await t.getAttribute("aria-pressed")) !== "true") await t.click();
  await page.click("#goBtn");
  await pytanieHsi(page);
  const dobra = await poprawna(page);
  const zla = (await page.locator("#opts .opt").evaluateAll(bs => bs.map(b => b.dataset.v))).find(v => v !== dobra);
  await page.locator(`#opts .opt[data-v="${zla}"]`).click();
  await expect(page.locator("#msg.bad")).toContainText("Poprawnie:");
  await page.click("#sayBtn");
  const rodzaje = new Set();
  for (let i = 0; i < 30; i++) {
    await pytanieHsi(page);
    if (await page.locator("#scrRes").isVisible()) break;
    rodzaje.add(await page.locator("#kind").innerText());
    const v = await poprawna(page);
    if (i % 2) await page.locator(`#opts .opt[data-v="${v}"]`).click();
    else await page.keyboard.press(String(await page.locator("#opts .opt").evaluateAll((bs, v) => bs.findIndex(b => b.dataset.v === v) + 1, v)));
    await expect(page.locator("#msg.ok")).toBeVisible();
  }
  expect(rodzaje.size).toBe(4);
  await expect(page.locator("#resInfo")).toContainText("20 dobrze, 1 pomyłek");
  await expect(page.locator("#mistList > div")).toHaveCount(1);
  expect(await page.evaluate(() => window.__mowa.length)).toBeGreaterThan(5);
  // poprawa błędów, potem czytanie wyłączone
  await page.click("#voiceBtn");
  await expect(page.locator("#voiceBtn")).toHaveText("🤐 Bez czytania");
  await page.click("#fixBtn");
  for (let i = 0; i < 2; i++) { await pytanieHsi(page); await page.locator(`#opts .opt[data-v="${await poprawna(page)}"]`).click(); }
  await expect(page.locator("#resTitle")).toHaveText("Fantastic!");
  await page.click("#menuBtn");
  await expect(page.locator("#rulesStart .rule")).toHaveCount(8);
  await page.click("#sndBtn");
  await expect(page.locator("#sndBtn")).toHaveText("🔇 Cisza");
});

test("[R-23] he, she, it: na czas 60 s i rekord", async ({ page }) => {
  await page.clock.install();
  await otworz(page, "/apps/he-she-it/");
  await page.click('.mode[data-mode="czas"]');
  await page.click("#goBtn");
  await page.locator(`#opts .opt[data-v="${await poprawna(page)}"]`).click();
  await page.clock.runFor(1200);
  await expect(page.locator("#progTxt")).toHaveText("Dobrze: 1");
  await page.clock.runFor(61_000);
  await expect(page.locator("#resTitle")).toHaveText("New record!");
  await page.click("#menuBtn");
  await expect(page.locator("#recordTxt")).toHaveText("Rekord „Na czas”: 1 klocków w 60 s.");
  await page.click("#goBtn");
  await page.click("#stopBtn");
  await expect(page.locator("#scrRes")).toBeVisible();
});
