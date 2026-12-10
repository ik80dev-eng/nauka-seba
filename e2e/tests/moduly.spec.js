// R-58: wspólne moduły frontendu (apps/wspolne/) wczytywane przez przeglądarkę bez budowania; typy sprawdzane bez kompilacji.
const path = require("path");
const { execFileSync } = require("child_process");
const { test, expect } = require("./fixtury");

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

test("[R-72] motyw „klocki i bloki” w aplikacjach ucznia: niebo z chmurami, ziemia z bloków, karty z wypustkami", async ({ page }) => {
  for (const url of ["/", "/apps/cwicz/", "/apps/tabliczka/", "/apps/podzielnosc/", "/apps/angielski/", "/apps/he-she-it/", "/apps/info/", "/apps/scratch/"]) {
    await page.goto(url);
    const s = await page.evaluate(() => {
      const arkusz = [...document.styleSheets].find(x => x.href && x.href.endsWith("/apps/wspolne/motyw.css"));
      const b = getComputedStyle(document.body), g = getComputedStyle(document.body, "::after");
      const card = document.querySelector(".card");
      return { wczytany: !!arkusz && arkusz.cssRules.length > 0, niebo: b.backgroundImage, ziemia: g.backgroundImage, pozycja: g.position, rog: card ? getComputedStyle(card).borderTopLeftRadius : "10px" };
    });
    expect(s.wczytany, url).toBe(true);
    expect(s.niebo, url).toContain("data:image/svg+xml");   // kanciaste chmury
    expect(s.ziemia, url).toContain("data:image/svg+xml");  // pas trawy i ziemi
    expect(s.pozycja, url).toBe("fixed");
    expect(s.rog, url).toBe("10px");                         // karta jak klocek
  }
  // panel rodzica zostaje bez motywu
  const fs = require("fs");
  expect(fs.readFileSync(path.join(__dirname, "..", "..", "server", "src", "main", "resources", "static", "admin", "index.html"), "utf8")).not.toContain("motyw.css");
});
