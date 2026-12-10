// Aplikacja „Cechy podzielności” (E1, bez serwera).
const { test, expect } = require("./fixtury");

const APP = "/apps/podzielnosc/";

async function otworz(page) {
  await page.goto(APP);
  await page.evaluate(() => localStorage.clear());
  await page.reload();
  await expect(page.locator("#chips .chip")).toHaveCount(9);
}

/** Zaznacza tylko podane cechy. */
async function wybierz(page, ...ds) {
  await page.click("#noneBtn");
  for (const d of ds) await page.click(`#chips .chip[data-d="${d}"]`);
}

/** Dobra odpowiedź dla pytania na ekranie — liczona z treści pytania, bez zaglądania do aplikacji. */
async function dobra(page) {
  const q = await page.locator("#q").innerText();
  const d = +q.match(/przez (\d+)/)[1];
  const opts = await page.locator("#opts .opt").evaluateAll(bs => bs.map(b => b.dataset.v));
  if (q.startsWith("Czy")) return (+(await page.locator("#num").innerText()) % d === 0) ? "TAK" : "NIE";
  if (q.startsWith("Która")) return opts.find(v => +v % d === 0);
  const [a, b] = (await page.locator("#num").innerText()).split("?");
  return opts.find(c => +(a + c + b) % d === 0);
}
async function zla(page) {
  const ok = await dobra(page), q = await page.locator("#q").innerText(), d = +q.match(/przez (\d+)/)[1];
  const opts = await page.locator("#opts .opt").evaluateAll(bs => bs.map(b => b.dataset.v));
  if (q.startsWith("Jaką")) { const [a, b] = (await page.locator("#num").innerText()).split("?"); return opts.find(c => +(a + c + b) % d !== 0); }
  return opts.find(v => v !== ok);
}
const kliknij = (page, v) => page.locator(`#opts .opt[data-v="${v}"]`).click();
/** Czeka na nowe pytanie: przyciski bez zaznaczonej odpowiedzi. */
async function pytanie(page) {
  await expect(page.locator("#opts .opt").first()).toBeVisible();
  await expect(page.locator("#opts .opt.pick, #opts .opt.ok, #opts .opt.bad")).toHaveCount(0);
}

test("[R-29] trzy rodzaje zadań dla 9 cech; generator zawsze daje poprawne odpowiedzi", async ({ page }) => {
  await otworz(page);
  await expect(page.locator("#chips .chip")).toHaveText([/^2/, /^3/, /^4/, /^5/, /^6/, /^9/, /^10/, /^25/, /^100/]);
  const bledy = await page.evaluate(() => {
    const { makeQ, isRight, explainQ } = window.__pdz, out = [];
    for (const d of [2, 3, 4, 5, 6, 9, 10, 25, 100]) for (const type of ["yn", "which", "digit"]) for (let i = 0; i < 300; i++) {
      const q = makeQ(d, { type, test: i % 2 === 0 });
      if (q.type === "yn" && (q.n % d === 0) !== (q.ans === "TAK")) out.push(`${d} yn ${q.n}`);
      if (q.type === "which") {
        if (+q.ans % d !== 0) out.push(`${d} which dobra ${q.ans}`);
        if (q.opts.filter(v => +v % d === 0).length !== 1) out.push(`${d} which kilka dobrych ${q.opts}`);
      }
      if (q.type === "digit") {
        const full = c => +(q.s.slice(0, q.pos) + c + q.s.slice(q.pos + 1));
        for (const c of q.opts) if ((full(c) % d === 0) !== isRight(q, c)) out.push(`${d} digit ${q.s} ${q.pos} ${c}`);
      }
      if (!explainQ(q, q.opts[0])) out.push(`${d} brak wyjaśnienia`);
    }
    return out;
  });
  expect(bledy).toEqual([]);
});

test("[R-30][R-31] nauka: reguła przy pierwszym spotkaniu, wyjaśnienie błędu, przypomnienie reguły, do skutku 3 razy z rzędu", async ({ page }) => {
  await otworz(page);
  await wybierz(page, 10);
  await expect(page.locator("#goBtn")).toHaveText("Zacznij naukę");
  await page.click("#goBtn");
  // R-31: reguła z przykładem przy pierwszym spotkaniu
  await expect(page.locator("#q")).toHaveText("Nowa cecha! Najpierw reguła:");
  await expect(page.locator("#explain")).toContainText("Liczba dzieli się przez 10, gdy jej ostatnia cyfra to 0.");
  await expect(page.locator("#explain")).toContainText("Przykład: 2470");
  await page.getByRole("button", { name: "Rozumiem, ćwiczymy!" }).click();
  await pytanie(page);
  // „Przypomnij regułę”
  await page.click("#hintBtn");
  await expect(page.locator("#explain")).toContainText("ostatnia cyfra to 0");
  // R-30: po błędzie wyjaśnienie na konkretnej liczbie i „Rozumiem, dalej”
  await kliknij(page, await zla(page));
  await expect(page.locator("#explain .bad")).toContainText("Nie tym razem. Zobacz dlaczego:");
  await expect(page.locator("#explain .bad")).toContainText(/Ostatnia cyfra|Z cyfrą|Wybrałeś/);
  await expect(page.locator("#opts .opt.bad")).toHaveCount(1);
  await page.getByRole("button", { name: "Rozumiem, dalej" }).click();
  // 3 dobre z rzędu → cecha zaliczona
  for (let i = 1; i <= 3; i++) {
    await pytanie(page);
    await kliknij(page, await dobra(page));
    await expect(page.locator("#explain .ok")).toContainText(i < 3 ? `Dobrze! (${i}/3 z rzędu)` : "Cecha podzielności przez 10 zaliczona!");
  }
  await expect(page.locator("#resTitle")).toHaveText("Wszystkie wybrane cechy opanowane!");
  await expect(page.locator("#resInfo")).toContainText("Pomyłki: 1");
  await expect(page.locator("#mist")).toContainText("dzieli się przez 10");
  // drugi raz reguła się nie pokazuje
  await page.click("#againBtn");
  await pytanie(page);
  await expect(page.locator("#q")).not.toHaveText("Nowa cecha! Najpierw reguła:");
  await page.click("#stopBtn");
  await expect(page.locator("#scrStart")).toBeVisible();
});

test("[R-32][R-33] test: bez podpowiedzi, wynik w %, wynik każdej cechy, omówienie błędów; start pokazuje opanowanie i historię", async ({ page }) => {
  await otworz(page);
  await wybierz(page, 2, 5);
  await page.click('.mode[data-mode="test"]');
  await page.click('#lenSel button[data-n="10"]');
  await expect(page.locator("#goBtn")).toHaveText("Zacznij test");
  await page.click("#goBtn");
  await expect(page.locator("#hintBtn")).toBeHidden();
  for (let i = 1; i <= 10; i++) {
    await pytanie(page);
    await expect(page.locator("#progTxt")).toHaveText(`Pytanie ${i} z 10`);
    await kliknij(page, i === 1 ? await zla(page) : await dobra(page));
    await expect(page.locator("#explain")).toBeEmpty();   // bez informacji w trakcie
  }
  await expect(page.locator("#resScore")).toHaveText("90%");
  await expect(page.locator("#resInfo")).toContainText("9 z 10 dobrze");
  await expect(page.locator("#resRules .rl")).toHaveCount(2);
  await expect(page.locator("#mistTitle")).toHaveText("Omówienie błędów");
  await expect(page.locator("#mist > div")).toHaveCount(1);
  // R-33: ekran startowy — opanowanie ogółem, poziomy cech, historia testów
  await page.click("#homeBtn");
  await expect(page.locator("#hist")).toContainText("Ostatnie testy:");
  await expect(page.locator("#hist")).toContainText("90%");
  await expect(page.locator("#mRules .rl")).toHaveCount(9);
  expect(+(await page.locator("#mPct").innerText()).replace("%", "")).toBeGreaterThan(0);
  await expect(page.locator("#mInfo")).toContainText("z 9 (poziom 3–5 z 5)");
  // przerwanie testu po kilku pytaniach kończy go z wynikiem
  await page.click("#goBtn");
  await pytanie(page);
  await kliknij(page, await dobra(page));
  await page.click("#stopBtn");
  await expect(page.locator("#resScore")).toHaveText("100%");
  // wszystkie / żadna; bez cech nie da się zacząć
  await page.click("#homeBtn");
  await page.click("#noneBtn");
  await expect(page.locator("#goBtn")).toBeDisabled();
  await page.click("#allBtn");
  await expect(page.locator('#chips .chip[aria-pressed="true"]')).toHaveCount(9);
  await page.click("#sndBtn");
  await expect(page.locator("#sndBtn")).toHaveText("🔇 Cisza");
});
