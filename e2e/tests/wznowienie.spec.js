// R-66: test przerwany na tablecie dokończony na komputerze; nauka w międzyczasie kasuje przerwany test.
const { test, expect } = require("./fixtury");
const h = require("./pomocnicze");

test("[R-66] przerwany test → dokończenie na innym urządzeniu; nauka kasuje przerwany test", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.ustawCel(rodzic, { nazwa: "E2E wznowienie", obszar: "angielski", zestawy: ["be"], pytan: 3, powtorek: 1,
    nauka: "wpisywanie", test: "wpisywanie", testOdRazu: true });

  // tablet: zaczyna test i odpowiada na jedno pytanie
  const tablet = await (await browser.newContext()).newPage();
  let karta = await h.startUcznia(tablet, "Sebastian", "E2E wznowienie");
  const ans = await h.odpowiedzi(tablet, h.goalIdZ(await karta.locator("a.go").getAttribute("href")));
  await karta.getByText("Zrób test").click();
  await expect(tablet.locator("#typeIn:enabled")).toBeVisible();
  const key = await tablet.locator("#quiz").getAttribute("data-item");
  const zapis = tablet.waitForResponse(r => r.url().includes("/api/wznowienie") && r.request().method() === "PUT");
  await tablet.fill("#typeIn", ans.get(key));
  await tablet.press("#typeIn", "Enter");
  expect((await zapis).ok()).toBeTruthy();

  // komputer: ten sam uczeń, test do dokończenia od pytania 2
  const komputer = await (await browser.newContext()).newPage();
  karta = await h.startUcznia(komputer, "Sebastian", "E2E wznowienie");
  await expect(karta.getByText("↩️ Dokończ test (1 z 3)")).toBeVisible();
  await karta.getByText("↩️ Dokończ test (1 z 3)").click();
  await expect(komputer.locator("#resumeNote")).toContainText("Dokończ test: 1 z 3");
  await expect(komputer.locator("#status")).toHaveText("Test: pytanie 2 z 3");
  await expect(komputer.locator("#typeIn:enabled")).toBeVisible();
  expect(await komputer.locator("#quiz").getAttribute("data-item")).not.toBe(key);   // pierwsze pytanie się nie powtarza
  await h.odpowiadajDoKonca(komputer, ans);
  await expect(komputer.locator("#endScore")).toHaveText("100%");
  await komputer.click("#homeBtn"); await komputer.waitForURL(/\/$/);
  karta = await h.startUcznia(komputer, "Sebastian", "E2E wznowienie");
  await expect(karta).toContainText("Wynik testu: 100%");
  await expect(karta.getByText("Zrób test")).toBeVisible();

  // tablet: nowy test, jedno pytanie, potem nauka na komputerze → przerwany test przepada
  karta = await h.startUcznia(tablet, "Sebastian", "E2E wznowienie");
  await karta.getByText("Zrób test").click();
  await expect(tablet.locator("#typeIn:enabled")).toBeVisible();
  const key2 = await tablet.locator("#quiz").getAttribute("data-item");
  const zapis2 = tablet.waitForResponse(r => r.url().includes("/api/wznowienie") && r.request().method() === "PUT");
  await tablet.fill("#typeIn", ans.get(key2));
  await tablet.press("#typeIn", "Enter");
  await zapis2;
  karta = await h.startUcznia(komputer, "Sebastian", "E2E wznowienie");
  await expect(karta.getByText("↩️ Dokończ test (1 z 3)")).toBeVisible();
  const nauka = komputer.waitForResponse(r => r.url().includes("/api/wznowienie") && r.request().method() === "PUT");
  await karta.locator("a.go").click();
  await nauka;
  karta = await h.startUcznia(komputer, "Sebastian", "E2E wznowienie");
  await expect(karta.getByText("Zrób test")).toBeVisible();
  await expect(karta).not.toContainText("Dokończ test");
});

// Błąd z 1.14.0: po dokończeniu rundy wznowionej z serwera „Następna runda” wczytywała tę samą, już zaliczoną rundę
// (aplikacja trzymała w pamięci stan z serwera sprzed wejścia na stronę), więc druga runda nie dawała nowych pytań.
test("[R-53][R-66] runda dokończona na innym urządzeniu → „Następna runda” jest nowa; zapisy stanu docierają po kolei", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.nowyZestaw(rodzic, "e2e-wznowienie", "jeden = one\ndwa = two\ntrzy = three");
  await h.ustawCel(rodzic, { nazwa: "E2E następna runda", obszar: "angielski", zestawy: ["e2e-wznowienie"], powtorek: 1, nauka: "wpisywanie" });

  // tablet: zaczyna rundę i ją przerywa po dwóch krokach „Poznaj”; pierwszy zapis stanu dociera z opóźnieniem
  const tablet = await (await browser.newContext()).newPage();
  let karta = await h.startUcznia(tablet, "Sebastian", "E2E następna runda");
  const goalId = h.goalIdZ(await karta.locator("a.go").getAttribute("href"));
  const ans = await h.odpowiedzi(tablet, goalId);
  let pierwszy = true;
  await tablet.route("**/api/wznowienie", async r => {
    if (r.request().method() === "PUT" && pierwszy) { pierwszy = false; await new Promise(ok => setTimeout(ok, 1500)); }
    await r.continue();
  });
  await karta.locator("a.go").click();
  await tablet.locator("#introNext").click();
  await expect(tablet.locator("#introCount")).toHaveText("nowe pytanie 2 z 3");
  // na serwerze ma zostać najnowszy stan (drugie pytanie „Poznaj”), nie starszy, który doszedł później
  await expect.poll(async () => {
    const r = await (await tablet.request.get("/api/wznowienie?goal=" + goalId)).json();
    return r.runda && r.runda.introAt;
  }, { timeout: 10_000 }).toBe(1);
  await tablet.waitForTimeout(2000);
  expect((await (await tablet.request.get("/api/wznowienie?goal=" + goalId)).json()).runda.introAt).toBe(1);

  // komputer: wznawia, kończy rundę, „Następna runda” zaczyna od zera
  const komputer = await (await browser.newContext()).newPage();
  karta = await h.startUcznia(komputer, "Sebastian", "E2E następna runda");
  await karta.locator("a.go").click();
  await expect(komputer.locator("#resumeNote")).toContainText("Wracasz do przerwanej rundy");
  await expect(komputer.locator("#introCount")).toHaveText("nowe pytanie 2 z 3");
  await h.odpowiadajDoKonca(komputer, ans);
  await komputer.locator("#againBtn").click();
  await expect(komputer.locator("#scrPlay")).toBeVisible();
  await expect(komputer.locator("#resumeNote")).toBeHidden();
  await expect(komputer.locator("#status")).toContainText("Runda: zaliczone 0 z");
});
