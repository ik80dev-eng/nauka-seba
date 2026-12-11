// R-58: wspólne moduły frontendu (apps/wspolne/) wczytywane przez przeglądarkę bez budowania; typy sprawdzane bez kompilacji.
const path = require("path");
const { execFileSync } = require("child_process");
const { test, expect } = require("./fixtury");
const h = require("./pomocnicze");

test("[R-58] wspólne moduły działają w przeglądarce bez budowania: odmiana, gwiazdki, escape", async ({ page }) => {
  await page.goto("/apps/info/");
  const w = await page.evaluate(async () => {
    const ui = await import("/apps/wspolne/ui.js");
    const p = ui.SLOWA.pytanie;
    return {
      odmiana: [1, 2, 5, 12, 22, 25, 101].map(n => ui.ile(n, p)),
      gwiazdki: [ui.stars(0), ui.stars(3), ui.stars(9)],
      esc: ui.esc('<b a="1">&</b>'),
      czesc: [ui.czesc(80, 12), ui.czesc(100, 7), ui.czesc(50, 5)],
    };
  });
  expect(w.odmiana).toEqual(["1 pytanie", "2 pytania", "5 pytań", "12 pytań", "22 pytania", "25 pytań", "101 pytań"]);
  expect(w.gwiazdki).toEqual(["☆☆☆☆☆", "★★★☆☆", "★★★★★"]);
  expect(w.esc).toBe("&lt;b a=&quot;1&quot;&gt;&amp;&lt;/b&gt;");
  expect(w.czesc).toEqual([10, 7, 3]);   // „co najmniej 80% z 12” = 10 pytań
});

test("[R-58] typy wspólnych modułów (tsc) i nazwy w skryptach stron są poprawne", () => {
  const e2e = path.resolve(__dirname, "..");
  const tsc = path.join(e2e, "node_modules", "typescript", "bin", "tsc");
  execFileSync(process.execPath, [tsc, "-p", path.join(e2e, "..", "jsconfig.json")], { stdio: "pipe" });
  const out = execFileSync(process.execPath, [path.join(e2e, "nazwy.js")], { encoding: "utf8" });
  expect(out).toContain("Nazwy w skryptach stron: OK");
});

/** Wygląd strony: motyw klocki i bloki (R-72) albo zwykły. */
async function wyglad(page) {
  return page.evaluate(() => {
    const arkusz = [...document.styleSheets].find(x => x.href && x.href.endsWith("/apps/wspolne/motyw.css"));
    const b = getComputedStyle(document.body), g = getComputedStyle(document.body, "::after");
    const card = document.querySelector(".card");
    return { klasa: document.documentElement.classList.contains("klocki"), wczytany: !!arkusz && arkusz.cssRules.length > 0,
      niebo: b.backgroundImage, ziemia: g.backgroundImage, pozycja: g.position, rog: card ? getComputedStyle(card).borderTopLeftRadius : "10px" };
  });
}
const APKI = ["/apps/cwicz/", "/apps/tabliczka/", "/apps/podzielnosc/", "/apps/angielski/", "/apps/he-she-it/", "/apps/info/", "/apps/scratch/"];

test("[R-72][R-79] motyw „klocki i bloki” tylko u ucznia, który go ma: niebo z chmurami, ziemia z bloków, karty z wypustkami", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  const imie = "Klocek" + Array.from({ length: 5 }, () => "abcdefghijklmnoprstuwyz"[Math.floor(Math.random() * 23)]).join("");   // imię: same litery
  await rodzic.fill("#stNew", imie);
  await rodzic.click("#stAdd");
  await expect(rodzic.locator("#stMsg")).toHaveText("Dodano: " + imie);
  const ja = (await (await rodzic.request.get("/api/students")).json()).find(x => x.name === imie);
  expect(ja.theme).toBe("zwykly");                                   // nowy uczeń: zwykły wygląd
  try {
    // uczeń bez motywu: aplikacje wyglądają zwyczajnie
    const zwykly = await (await browser.newContext()).newPage();
    // uczeń zapamiętany na urządzeniu (jak ze starszej wersji — bez motywu); skrypt działa przy każdym wejściu, więc tylko gdy pusto
    await zwykly.addInitScript(w => { if (!localStorage.getItem("nauka-uczen")) localStorage.setItem("nauka-uczen", JSON.stringify(w)); }, { id: ja.id, name: imie });
    for (const url of ["/", ...APKI]) {
      await zwykly.goto(url);
      const s = await wyglad(zwykly);
      expect(s.wczytany, url).toBe(true);
      expect(s.klasa, url).toBe(false);
      expect(s.niebo, url).not.toContain("data:image/svg+xml");
    }
    // rodzic włącza motyw w panelu
    await rodzic.locator(`#stList input[data-motyw="${ja.id}"]`).check();
    await expect(rodzic.locator("#stMsg")).toHaveText(`${imie}: motyw klocki i bloki`);
    // strona startowa pobiera ucznia z serwera i zapamiętuje motyw — potem wszystkie aplikacje go mają
    await zwykly.goto("/");
    await expect(zwykly.locator("html.klocki")).toHaveCount(1);
    for (const url of APKI) {
      await zwykly.goto(url);
      const s = await wyglad(zwykly);
      expect(s.klasa, url).toBe(true);
      expect(s.niebo, url).toContain("data:image/svg+xml");   // kanciaste chmury
      expect(s.ziemia, url).toContain("data:image/svg+xml");  // pas trawy i ziemi
      expect(s.pozycja, url).toBe("fixed");
      expect(s.rog, url).toBe("10px");                         // karta jak klocek
    }
    // i wyłącza
    await rodzic.locator(`#stList input[data-motyw="${ja.id}"]`).uncheck();
    await expect(rodzic.locator("#stMsg")).toHaveText(`${imie}: zwykły wygląd`);
    await zwykly.goto("/");
    await expect(zwykly.locator("html.klocki")).toHaveCount(0);
    // zła wartość
    expect((await h.apiRodzica(rodzic, "PUT", `/api/students/${ja.id}/motyw`, { theme: "kosmos" })).status()).toBe(400);
  } finally {
    await h.apiRodzica(rodzic, "DELETE", "/api/students/" + ja.id);
  }
  // panel rodzica zostaje bez motywu
  const fs = require("fs");
  expect(fs.readFileSync(path.join(__dirname, "..", "..", "server", "src", "main", "resources", "static", "admin", "index.html"), "utf8")).not.toContain("motyw.css");
});
