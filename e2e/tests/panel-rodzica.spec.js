// Panel rodzica: wyszukiwarka celów, statystyki, materiał i obrazki, kilku uczniów, wersja.
const { test, expect } = require("./fixtury");
const h = require("./pomocnicze");

test.describe.configure({ mode: "serial" });

test("[R-47][R-37] wyszukiwarka celów: bez polskich znaków, kilka słów, filtr stanu i obszaru; zmiana stanu celu", async ({ page }) => {
  await h.zalogujRodzica(page);
  await h.ustawCel(page, { nazwa: "Żółwie E2E szukaj", obszar: "angielski", zestawy: ["be"], pytan: 2 });
  await h.nowyFormularz(page);
  await h.ustawCel(page, { nazwa: "Tabliczka E2E szukaj", obszar: "matematyka", zestawy: ["tab"], pytan: 2 });
  const cel = nazwa => page.locator("#goalList .goal", { has: page.locator("h3", { hasText: nazwa }) });

  await page.fill("#gQ", "zolwie szukaj");   // bez polskich znaków
  await expect(page.locator("#gCount")).toHaveText(/^Pokazano 1 z \d+ celów$/);
  await expect(cel("Żółwie E2E szukaj").locator("h3 mark")).toHaveText(["Żółwie", "szukaj"]);
  await page.fill("#gQ", "żółwie");
  await expect(cel("Żółwie E2E szukaj").locator("h3 mark")).toHaveText(["Żółwie"]);
  // nazwa zestawu też jest przeszukiwana
  await page.fill("#gQ", "e2e szukaj am is are");
  await expect(page.locator("#goalList .goal")).toHaveCount(1);

  // zakończenie celu: znika z „Bieżących”, jest w „Zakończonych”
  await page.fill("#gQ", "e2e szukaj");
  await expect(page.locator("#goalList .goal")).toHaveCount(2);
  await cel("Żółwie E2E szukaj").locator('button[data-st="zakończony"]').click();
  await expect(page.locator("#goalList .goal")).toHaveCount(1);
  await page.selectOption("#gFStatus", "zakończony");
  await expect(cel("Żółwie E2E szukaj").locator(".badge")).toHaveText("zakończony");
  await cel("Żółwie E2E szukaj").locator('button[data-st="aktywny"]').click();
  await page.selectOption("#gFStatus", "");
  await page.selectOption("#gFArea", "matematyka");
  await expect(page.locator("#goalList .goal")).toHaveCount(1);
  await expect(cel("Tabliczka E2E szukaj")).toBeVisible();
  await cel("Tabliczka E2E szukaj").locator('button[data-st="osiągnięty"]').click();
  await page.selectOption("#gFStatus", "osiągnięty");
  await expect(cel("Tabliczka E2E szukaj").locator(".badge")).toHaveText("osiągnięty");
  // wskaźniki celu na liście
  await expect(cel("Tabliczka E2E szukaj").locator("table tr").first()).toContainText("Wskaźnik");
  await page.fill("#gQ", "nie ma takiego celu xyz");
  await expect(page.locator("#goalList")).toContainText("Żaden cel nie pasuje");
});

test("[R-18][R-50] statystyki w panelu: kafelki, tabela opanowania z filtrami, pytania do powtórki, testy", async ({ page }) => {
  await h.zalogujRodzica(page);
  await page.click('nav [data-tab="stats"]');
  await expect(page.locator("#stTiles")).not.toBeEmpty();
  await expect(page.locator("#stTable tr").first()).toBeVisible();
  for (const f of ["", "do-powtorki", "cwiczone"]) {
    await page.click(`#stFilter [data-f="${f}"]`);
    await expect(page.locator(`#stFilter [data-f="${f}"]`)).toHaveAttribute("aria-pressed", "true");
  }
  await expect(page.locator("#stTests")).toContainText("%");
  await page.click("#stRefresh");
  await expect(page.locator("#stTiles")).not.toBeEmpty();
});

test("[R-01][R-03][R-04][R-26] rodzic dodaje zestaw w panelu: zapis, pominięte linijki, zestaw na liście", async ({ page }) => {
  await h.zalogujRodzica(page);
  await page.click('nav [data-tab="material"]');
  await page.click("#newSet");
  await page.fill("#seId", "e2e-kolory");
  await page.selectOption("#seTopic", { index: 0 });
  await page.fill("#seName", "E2E kolory");
  await page.fill("#seText", "czerwony = red\nto nie jest pytanie\nniebieski = blue | green ; kolor nieba");
  await page.click("#seSave");
  await expect(page.locator("#seMsg")).toHaveText("Zapisano: 2 pytania");
  await expect(page.locator("#seErrors")).toContainText("linia 2: to nie jest pytanie");
  await expect(page.locator("#setTree button", { hasText: "E2E kolory" })).toContainText("2 pytania");
  // otwarcie istniejącego zestawu do edycji; zestaw generowany jest tylko do odczytu
  await page.locator("#setTree button", { hasText: "E2E kolory" }).click();
  await expect(page.locator("#seId")).toBeDisabled();
  await expect(page.locator("#seText")).toHaveValue(/niebieski = blue/);
  await page.locator('#setTree button[data-set="pdz"]').click();
  await expect(page.locator("#seText")).toHaveAttribute("readonly", "");
  await expect(page.locator("#seGen")).toBeVisible();
});

test("[R-43] obrazki: rodzic wgrywa w panelu, kopiuje znacznik, usuwa", async ({ page }) => {
  await h.zalogujRodzica(page);
  await page.click('nav [data-tab="material"]');
  // najmniejszy poprawny PNG (1×1)
  const png = Buffer.from("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNkYAAAAAYAAjCB0C8AAAAASUVORK5CYII=", "base64");
  await page.setInputFiles("#imgFile", { name: "e2e-kropka.png", mimeType: "image/png", buffer: png });
  const fig = page.locator("#imgList figure", { has: page.locator("code", { hasText: "e2e-kropka" }) });
  await expect(fig).toBeVisible();
  await expect(fig.locator("code")).toHaveText(/^\[obraz e2e-kropka.*\.png\]$/);
  page.once("dialog", d => d.accept());
  await fig.locator("button[data-del]").click();
  await expect(fig).toHaveCount(0);
});

test("[R-51][R-49] kilku uczniów: rodzic dodaje ucznia, start pyta „kto się uczy”, uczeń zmienia imię", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await rodzic.fill("#stNew", "Ola");
  await rodzic.click("#stAdd");
  await expect(rodzic.locator("#stMsg")).toHaveText("Dodano: Ola");
  await expect(rodzic.locator("#who option", { hasText: "Ola" })).toHaveCount(1);
  const ola = (await (await rodzic.request.get("/api/students")).json()).find(s => s.name === "Ola");
  try {
    // imię musi być unikalne
    await rodzic.fill("#stNew", "ola");
    await rodzic.click("#stAdd");
    await expect(rodzic.locator("#stMsg.err")).toBeVisible();
    // nowe urządzenie: wybór ucznia
    const u = await (await browser.newContext()).newPage();
    await u.goto("/");
    await expect(u.locator("#pick")).toBeVisible();
    await u.locator("#pickList button", { hasText: "Ola" }).click();
    await expect(u.locator("#h")).toHaveText("Cześć, Ola! Co dziś ćwiczymy?");
    await expect(u.locator("#goals")).toContainText("Poproś rodzica o ustawienie materiału");
    // R-49: zmiana imienia przez ucznia
    await u.click("#rename");
    await u.fill("#nameIn", "Ola Nowa");
    await u.press("#nameIn", "Enter");
    await expect(u.locator("#h")).toHaveText("Cześć, Ola Nowa! Co dziś ćwiczymy?");
    // „To nie ja”
    await u.click("#switch");
    await expect(u.locator("#pickList button", { hasText: "Sebastian" })).toBeVisible();
    await u.locator("#pickList button", { hasText: "Sebastian" }).click();
    await expect(u.locator("#h")).toContainText("Sebastian");
  } finally {
    // jeden uczeń, jak w pozostałych testach
    rodzic.once("dialog", d => d.accept());
    await rodzic.reload();
    await rodzic.locator(`#stList button[data-del="${ola.id}"]`).click();
    await expect(rodzic.locator("#stMsg")).toContainText("Usunięto");
  }
});

test("[R-48] wersja: stopka, „Nowa wersja” raz po aktualizacji, strona „O aplikacji”, wersja w panelu", async ({ page }) => {
  const v = await (await page.request.get("/api/version")).json();
  await page.goto("/");
  await expect(page.locator("#ver")).toContainText(`Wersja ${v.version}`);
  // urządzenie widziało starszą wersję → karta „Nowa wersja”
  await page.evaluate(old => localStorage.setItem("nauka-wersja", old), v.versions[1].version);
  await page.reload();
  await expect(page.locator("#news")).toContainText(`Nowa wersja ${v.version}`);
  await expect(page.locator("#news")).toContainText(v.versions[0].title);
  await page.click("#newsOk");
  await expect(page.locator("#news")).toBeHidden();
  await page.reload();
  await expect(page.locator("#ver")).toBeVisible();
  await expect(page.locator("#news")).toBeHidden();
  // „O aplikacji”
  await page.goto("/apps/info/");
  await expect(page.locator("#now")).toContainText(v.version);
  await expect(page.locator("#log")).toContainText(v.versions[1].version);
  await expect(page.locator("#feat")).not.toBeEmpty();
  await expect(page.locator("#mat")).toContainText("Angielski");
  // panel rodzica
  await h.zalogujRodzica(page);
  await expect(page.locator("#appVer")).toContainText(v.version);
});

test("[R-73] laboratorium tokenów: token w kolorach, rozbiór z opisami, kroki weryfikacji, ataki odrzucone, JWKS", async ({ page }) => {
  await h.zalogujRodzica(page);
  await page.getByRole("link", { name: "🔐 Tokeny" }).click();
  await expect(page).toHaveURL(/\/admin\/tokeny\.html$/);
  await page.click("#wydaj");
  await expect(page.locator("#token .h")).toBeVisible();
  await expect(page.locator("#token .s")).not.toBeEmpty();
  await expect(page.locator("#werdykt")).toHaveText(/^Przyjęty/);
  await expect(page.locator("#analiza")).toContainText("Audience — dla kogo");   // opis claimu „aud”
  await expect(page.locator("#analiza")).toContainText("64 bajty = dwie liczby r i s");
  await expect(page.locator("#analiza ol.kroki li")).toHaveCount(10);
  await expect(page.locator("#analiza ol.kroki li", { hasText: "❌" })).toHaveCount(0);

  // atak alg=none: zatrzymany na kroku „Algorytm”
  await page.click('#eksperymenty button[data-rodzaj="alg-none"]');
  await expect(page.locator("#werdykt")).toHaveText(/^Odrzucony/);
  const krok = nazwa => page.locator("#analiza ol.kroki li").filter({ has: page.locator("b", { hasText: new RegExp("^" + nazwa + "$") }) });
  await expect(krok("Algorytm")).toContainText("❌");
  await expect(page.locator("#analiza")).toContainText("Pusty — token bez podpisu");
  // podmieniona treść: zatrzymana na podpisie
  await page.click('#eksperymenty button[data-rodzaj="podmieniony"]');
  await expect(krok("Podpis")).toContainText("❌");
  await expect(page.locator("#werdykt")).toHaveText(/^Odrzucony/);

  // JWKS z opisami pól; rotacja dodaje klucz poprzedni
  await expect(page.locator("#jwks")).toContainText("Klucz bieżący (podpisuje)");
  await expect(page.locator("#jwks")).toContainText("Krzywa: P-256");
  await page.click("#rotacja");
  await expect(page.locator("#rotMsg")).toHaveText(/^Nowy kid: /);
  await expect(page.locator("#jwks")).toContainText("Poprzedni klucz (tylko sprawdza)");
});

test("[R-83] rodzic zmienia ustawienia istniejącego celu: powtórki, runda, test, sprawdzanie, termin", async ({ page }) => {
  await h.zalogujRodzica(page);
  await h.ustawCel(page, { nazwa: "E2E ustawienia", obszar: "angielski", zestawy: ["be"], powtorek: 3 });
  const cel = () => page.locator("#goalList .goal", { hasText: "E2E ustawienia" });
  await cel().locator("summary", { hasText: "Zmień ustawienia celu" }).click();
  const f = cel().locator("form[data-ust-form]");
  await expect(f.locator('input[name="need"]')).toHaveValue("3");
  await f.locator('input[name="need"]').fill("2");
  await f.locator('input[name="roundSize"]').fill("25");
  await f.locator('input[name="allowTypo"]').check();
  await f.locator('input[name="dueDate"]').fill("2027-01-31");
  await f.locator('input[name="name"]').fill("E2E ustawienia zmienione");
  await f.getByRole("button", { name: "Zapisz ustawienia" }).click();
  await expect(f.locator(".ust-msg")).toHaveText("Zapisano ✓");
  const nowy = page.locator("#goalList .goal", { hasText: "E2E ustawienia zmienione" });
  await expect(nowy).toContainText("runda 25");
  await expect(nowy).toContainText("literówka dozwolona");
  // błędna wartość: komunikat, nic się nie zmienia
  await nowy.locator("summary").click();
  await nowy.locator('input[name="roundSize"]').fill("40");
  await nowy.getByRole("button", { name: "Zapisz ustawienia" }).click();
  await expect(nowy.locator(".ust-msg")).toContainText("Pytań w rundzie: 2–30");
});

test("[R-84] panel: pobranie bazy do apki na Androida", async ({ page }) => {
  await h.zalogujRodzica(page);
  const link = page.locator("#bazaPobierz");
  await expect(link).toHaveText("⬇️ Pobierz bazę do telefonu");
  const [plik] = await Promise.all([page.waitForEvent("download"), link.click()]);
  expect(plik.suggestedFilename()).toMatch(/^nauka-\d{4}-\d{2}-\d{2}\.db$/);
  const fs = require("fs");
  const bajty = fs.readFileSync(await plik.path());
  expect(bajty.subarray(0, 15).toString("ascii")).toBe("SQLite format 3");
});
