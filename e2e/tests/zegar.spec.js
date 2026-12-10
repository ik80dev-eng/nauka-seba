// R-67: uczeń ustawia wskazówki zegara — nauka z błędem i poprawką, potem test.
const { test, expect } = require("./fixtury");
const h = require("./pomocnicze");

test.describe.configure({ mode: "serial" });

/** Minuty na tarczy 12-godzinnej: "16:20" → 260. */
const naTarczy = s => { const [g, m] = s.split(":").map(Number); return (g % 12) * 60 + m; };

/** Ustawia zegar przyciskami „+1 h” i „+5 min” na godzinę z odpowiedzi. */
async function ustaw(page, godzina) {
  const teraz = naTarczy(await page.locator("#clockBox").getAttribute("data-value"));
  const roznica = ((naTarczy(godzina) - teraz) % 720 + 720) % 720;
  for (let i = 0; i < Math.floor(roznica / 60); i++) await page.click('#clockBtns button[data-d="60"]');
  for (let i = 0; i < (roznica % 60) / 5; i++) await page.click('#clockBtns button[data-d="5"]');
  await expect(page.locator("#clockBox")).toHaveAttribute("data-value", new RegExp("^" + (Math.floor(naTarczy(godzina) / 60) || 12) + ":"));
}

/** Odpowiada zegarem aż do ekranu końcowego (wszystkie pytania zestawu są typu „ustaw”). */
async function ustawiajDoKonca(page, ans) {
  for (let n = 0; n < 100; n++) {
    await expect(page.locator("#introNext:visible, #clockOk:enabled:visible, #scrEnd:visible").first()).toBeVisible();
    if (await page.locator("#scrEnd").isVisible()) return;
    if (await page.locator("#introNext").isVisible()) { await page.locator("#introNext").click(); continue; }
    await ustaw(page, ans.get(await page.locator("#quiz").getAttribute("data-item")));
    await page.click("#clockOk");
    await expect(page.locator("#nextBtn")).toBeInViewport();   // „Dalej” widać bez przewijania (telefon)
    await page.locator("#nextBtn").click();
  }
  throw new Error("Ćwiczenie się nie skończyło");
}

test("[R-67][R-43] ustaw zegar: zła godzina → poprawny zegar i poprawka → test 100%", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.ustawCel(rodzic, { nazwa: "E2E zegar", obszar: "matematyka", zestawy: ["cz-ustaw"], pytan: 2, powtorek: 1,
    nauka: "wpisywanie", test: "wpisywanie" });

  const uczen = await (await browser.newContext()).newPage();
  let karta = await h.startUcznia(uczen, "Sebastian", "E2E zegar");
  const ans = await h.odpowiedzi(uczen, h.goalIdZ(await karta.locator("a.go").getAttribute("href")));
  await karta.locator("a.go").click();

  // „Poznaj” pokazuje poprawną godzinę na tarczy
  await expect(uczen.locator("#introQ svg.clock").last()).toBeVisible();
  while (await uczen.locator("#introNext").isVisible()) await uczen.locator("#introNext").click();

  // pytanie odpowiada się zegarem, mimo że cel ma „wpisywanie”
  await expect(uczen.locator("#clockForm")).toBeVisible();
  await expect(uczen.locator("#typeForm")).toBeHidden();
  const dobra = ans.get(await uczen.locator("#quiz").getAttribute("data-item"));

  // celowo godzina za dużo → poprawna odpowiedź i mały zegar, zegar dalej do ustawienia
  await ustaw(uczen, `${Math.floor(naTarczy(dobra) / 60) + 1}:${dobra.split(":")[1]}`);
  await uczen.click("#clockOk");
  await expect(uczen.locator("#fb")).toContainText("Poprawnie: " + dobra);
  await expect(uczen.locator("#fb svg.clock")).toBeVisible();
  await expect(uczen.locator("#clockOk")).toBeEnabled();
  await expect(uczen.locator("#fb")).toBeInViewport();   // podpowiedź widać bez przewijania

  // poprawka
  await ustaw(uczen, dobra);
  await uczen.click("#clockOk");
  await expect(uczen.locator("#fb")).toContainText("teraz dobrze");
  await expect(uczen.locator("#clockOk")).toBeDisabled();
  // na telefonie wynik i „Dalej” są pod dużym zegarem — strona sama do nich przewija
  await expect(uczen.locator("#nextBtn")).toBeInViewport();
  await expect(uczen.locator("#fb")).toBeInViewport();
  await uczen.locator("#nextBtn").click();

  await ustawiajDoKonca(uczen, ans);
  await uczen.click("#homeBtn"); await uczen.waitForURL(/\/$/);

  // test: też zegarem
  karta = await h.startUcznia(uczen, "Sebastian", "E2E zegar");
  await karta.getByText("Zrób test").click();
  await ustawiajDoKonca(uczen, ans);
  await expect(uczen.locator("#endScore")).toHaveText("100%");
});
