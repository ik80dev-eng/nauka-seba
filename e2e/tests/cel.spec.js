// R-57: najważniejsze scenariusze od rodzica do ucznia, w prawdziwej przeglądarce.
const { test, expect } = require("./fixtury");
const h = require("./pomocnicze");

test.describe.configure({ mode: "serial" });

test("[R-25][R-37][R-38][R-39][R-49][R-50][R-54][R-57][R-59] cel → nauka całego materiału → test → wynik na starcie i w statystykach", async ({ browser }) => {
  // rodzic ustawia cel suwakami: 3 pytania, zaliczenie po 1 dobrej odpowiedzi, odpowiedzi wpisywane
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.ustawCel(rodzic, { nazwa: "E2E nauka", obszar: "angielski", zestawy: ["be"], pytan: 3, powtorek: 1,
    nauka: "wpisywanie", test: "wpisywanie" });

  // uczeń: pierwsze wejście, imię, cel na starcie, test jeszcze zablokowany
  const uczen = await (await browser.newContext()).newPage();
  let karta = await h.startUcznia(uczen, "Sebastian", "E2E nauka");
  await expect(karta).toContainText("Poznane w trybie nauki: 0 z 3");
  await expect(karta).toContainText("Test po przejściu całego materiału");

  const goalId = h.goalIdZ(await karta.locator("a.go").getAttribute("href"));
  const ans = await h.odpowiedzi(uczen, goalId);

  // nauka: „Poznaj” i trzy pytania wpisane dobrze
  await karta.locator("a.go").click();
  await h.odpowiadajDoKonca(uczen, ans);
  await uczen.click("#homeBtn"); await uczen.waitForURL(/\/$/);

  // cały materiał poznany → test odblokowany
  karta = await h.startUcznia(uczen, "Sebastian", "E2E nauka");
  await expect(karta).toContainText("Poznane w trybie nauki: 3 z 3");
  await karta.getByText("Zrób test").click();
  await h.odpowiadajDoKonca(uczen, ans);
  await expect(uczen.locator("#endScore")).toHaveText("100%");
  await uczen.click("#homeBtn"); await uczen.waitForURL(/\/$/);

  // wynik testu od razu na ekranie startowym (błąd z 1.12.0) …
  karta = await h.startUcznia(uczen, "Sebastian", "E2E nauka");
  await expect(karta).toContainText("Wynik testu: 100%");

  // … i w statystykach rodzica
  const st = await (await rodzic.request.get("/api/stats?student=1")).json();
  expect(st.tests.length).toBeGreaterThan(0);
  expect(st.tests[0].pct).toBe(100);
});

test("[R-56] wielkie litery liczą się, gdy rodzic tak ustawi → podpowiedź „Prawie!”", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.ustawCel(rodzic, { nazwa: "E2E litery", obszar: "angielski", zestawy: ["be"], pytan: 1, powtorek: 1,
    nauka: "wpisywanie", wielkieLitery: false });

  const uczen = await (await browser.newContext()).newPage();
  const karta = await h.startUcznia(uczen, "Sebastian", "E2E litery");
  const ans = await h.odpowiedzi(uczen, h.goalIdZ(await karta.locator("a.go").getAttribute("href")));
  await karta.locator("a.go").click();

  // „Poznaj” tylko wtedy, gdy wylosowane pytanie nie jest jeszcze poznane (inne testy mogły je poznać)
  await expect(uczen.locator("#introNext:visible, #typeIn:visible").first()).toBeVisible();
  if (await uczen.locator("#introNext").isVisible()) await uczen.locator("#introNext").click();
  await expect(uczen.locator("#typeIn")).toBeVisible();
  const key = await uczen.locator("#quiz").getAttribute("data-item");
  const dobra = ans.get(key);
  await uczen.fill("#typeIn", dobra.toUpperCase());
  await uczen.press("#typeIn", "Enter");
  await expect(uczen.locator("#fb")).toContainText("Zwróć uwagę na wielkie i małe litery");

  // poprawka dokładnie tak, jak w materiale
  await uczen.fill("#typeIn", dobra);
  await uczen.press("#typeIn", "Enter");
  await expect(uczen.locator("#fb")).toContainText("teraz dobrze");
});
