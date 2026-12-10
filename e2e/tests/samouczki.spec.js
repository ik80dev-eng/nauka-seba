// R-61, R-62: rodzic wgrywa samouczek do Scratcha, Sebastian go znajduje i pobiera projekt.
const { test, expect } = require("./fixtury");
const h = require("./pomocnicze");

const PDF = Buffer.from("%PDF-1.4\n%e2e\n");
const SB3 = Buffer.from([0x50, 0x4b, 3, 4, 20, 0, 0, 0, 8, 0, 0, 0, 0, 0]);

test("[R-61][R-62] samouczek: rodzic wgrywa instrukcję i projekt → Sebastian otwiera i pobiera", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await rodzic.click("nav [data-tab=samouczki]");

  await rodzic.fill("#katNowa", "E2E Pętle");
  await rodzic.click("#katDodaj");
  const kat = rodzic.locator('section.kat[data-kat="E2E Pętle"]');
  await expect(kat).toBeVisible();

  await kat.locator("input.nowy").fill("Kot chodzi w kółko");
  await kat.getByText("➕ Dodaj samouczek").click();
  const tut = kat.locator('.tut[data-tut="Kot chodzi w kółko"]');
  await expect(tut).toContainText("ukryty");

  await tut.locator("button[aria-expanded]").click();
  await tut.locator("textarea.opis").fill("Użyj bloku „powtórz 10 razy”.");
  await tut.getByRole("button", { name: "Zapisz" }).click();
  await expect(tut.locator(".msg.ok")).toHaveText("Zapisano");

  await tut.locator("input[data-kind=instrukcja]").setInputFiles({ name: "instrukcja.pdf", mimeType: "application/pdf", buffer: PDF });
  await expect(tut.getByRole("link", { name: "instrukcja.pdf" })).toBeVisible();
  await tut.locator("input[data-kind=start]").setInputFiles({ name: "kot-start.sb3", mimeType: "application/octet-stream", buffer: SB3 });
  await expect(tut.getByRole("link", { name: "kot-start.sb3" })).toBeVisible();
  await tut.locator("input[data-kind=rozwiazanie]").setInputFiles({ name: "kot-gotowy.sb3", mimeType: "application/octet-stream", buffer: SB3 });
  await expect(tut.getByRole("link", { name: "kot-gotowy.sb3" })).toBeVisible();

  // ukryty samouczek: Sebastian jeszcze go nie widzi
  const uczen = await (await browser.newContext()).newPage();
  expect((await (await uczen.request.get("/api/samouczki")).json()).some(k => k.name === "E2E Pętle")).toBeFalsy();

  await tut.getByRole("button", { name: "Pokaż Sebastianowi" }).click();
  await expect(tut).not.toContainText("ukryty");

  // Sebastian: ekran startowy → Scratch → kategoria → samouczek
  await uczen.goto("/");
  await expect(uczen.locator("#nameIn:visible").or(uczen.locator("#scratch a:visible")).first()).toBeVisible();
  if (await uczen.locator("#nameIn").isVisible()) {
    await uczen.fill("#nameIn", "Sebastian");
    await uczen.press("#nameIn", "Enter");
  }
  await uczen.locator("#scratch a").click();
  await uczen.locator('.tile[data-kat="E2E Pętle"]').click();
  await uczen.getByText("Kot chodzi w kółko").click();
  await expect(uczen.locator(".opis")).toHaveText("Użyj bloku „powtórz 10 razy”.");
  const pdf = uczen.getByRole("link", { name: /Otwórz: instrukcja\.pdf/ });
  await expect(pdf).toBeVisible();
  const pobierz = uczen.getByRole("link", { name: /Pobierz kot-start\.sb3/ });
  await expect(pobierz).toBeVisible();
  await expect(uczen.getByText("kot-gotowy.sb3")).toHaveCount(0);   // rozwiązania nie widać

  const r = await uczen.request.get(await pobierz.getAttribute("href"));
  expect(r.status()).toBe(200);
  expect(r.headers()["content-disposition"]).toContain("attachment");
  expect(Buffer.from(await r.body()).equals(SB3)).toBeTruthy();
  const p = await uczen.request.get(await pdf.getAttribute("href"));
  expect(p.headers()["content-type"]).toContain("application/pdf");
});

test("[R-61] rodzic porządkuje samouczki: edycja, kolejność, ukrywanie, złe i usuwane pliki, kategoria od dodania do usunięcia", async ({ page }) => {
  await h.zalogujRodzica(page);
  await page.click("nav [data-tab=samouczki]");
  page.on("dialog", d => d.accept());

  // pusta nazwa kategorii → komunikat
  await page.click("#katDodaj");
  await expect(page.locator(".msg.err").first()).toHaveText("Wpisz nazwę kategorii");
  await page.fill('input[aria-label="Ikonka nowej kategorii"]', "🧹");
  await page.fill("#katNowa", "E2E Porządek");
  await page.press("#katNowa", "Enter");
  let kat = page.locator('section.kat[data-kat="E2E Porządek"]');
  await expect(kat.locator("input.ikona")).toHaveValue("🧹");

  // samouczki: pusty tytuł, dwa dodane (przyciskiem i Enterem)
  await kat.getByText("➕ Dodaj samouczek").click();
  await expect(kat.locator(".msg.err")).toHaveText("Wpisz tytuł samouczka");
  await kat.locator("input.nowy").fill("Pierwszy");
  await kat.getByText("➕ Dodaj samouczek").click();
  await expect(kat.locator(".tut")).toHaveCount(1);
  await kat.locator("input.nowy").fill("Drugi");
  await kat.locator("input.nowy").press("Enter");
  await expect(kat.locator(".tut")).toHaveCount(2);
  await expect(kat.locator("p.soft")).toHaveText("2 samouczki, w tym ukryte: 2");
  const kolejnosc = () => kat.locator(".tut").evaluateAll(ts => ts.map(t => t.dataset.tut));
  expect(await kolejnosc()).toEqual(["Pierwszy", "Drugi"]);
  await kat.locator('.tut[data-tut="Drugi"]').getByRole("button", { name: "Przesuń wyżej" }).click();
  await expect.poll(kolejnosc).toEqual(["Drugi", "Pierwszy"]);
  await kat.locator('.tut[data-tut="Drugi"]').getByRole("button", { name: "Przesuń niżej" }).click();
  await expect.poll(kolejnosc).toEqual(["Pierwszy", "Drugi"]);
  await kat.locator('.tut[data-tut="Pierwszy"]').getByRole("button", { name: "Przesuń wyżej" }).click();   // już pierwszy: bez zmian
  expect(await kolejnosc()).toEqual(["Pierwszy", "Drugi"]);

  // edycja: tytuł, poziom, wymóg projektu, widoczność
  let tut = kat.locator('.tut[data-tut="Pierwszy"]');
  await tut.locator("button[aria-expanded]").click();
  await tut.locator(".tutbody .grid input").first().fill("Pierwszy poprawiony");
  await tut.locator('input[aria-label="Poziom trudności"]').evaluate(el => { el.value = "3"; el.dispatchEvent(new Event("input", { bubbles: true })); });
  await expect(tut.locator(".slider output")).toHaveText("★★★");
  await tut.getByText("Wymaga projektu do sprawdzenia").click();
  await tut.getByText("Ukryty (szkic").click();
  await tut.getByRole("button", { name: "Zapisz" }).click();
  tut = kat.locator('.tut[data-tut="Pierwszy poprawiony"]');
  await expect(tut.locator(".lvl")).toHaveText("★★★");
  await expect(tut).toContainText("projekt do sprawdzenia");
  await expect(tut).not.toContainText("ukryty");
  await tut.getByRole("button", { name: "Ukryj" }).click();
  await expect(tut.locator(".tag", { hasText: "ukryty" })).toBeVisible();

  // pliki: zły rodzaj odrzucony, dobry wgrany i usunięty (szczegóły zostają otwarte po zapisie)
  if (!(await tut.locator(".tutbody").isVisible())) await tut.locator("button[aria-expanded]").click();
  await tut.locator("input[data-kind=instrukcja]").setInputFiles({ name: "notatka.txt", mimeType: "text/plain", buffer: Buffer.from("tekst") });
  await expect(tut.locator(".tfiles .msg.err")).toContainText("notatka.txt:");
  await tut.locator("input[data-kind=instrukcja]").setInputFiles({ name: "porzadek.pdf", mimeType: "application/pdf", buffer: PDF });
  await expect(tut.getByRole("link", { name: "porzadek.pdf" })).toBeVisible();
  await expect(tut.locator(".tuthead .soft")).toHaveText("1 plik");
  await tut.getByRole("button", { name: "Usuń porzadek.pdf" }).click();
  await expect(tut.getByRole("link", { name: "porzadek.pdf" })).toHaveCount(0);

  // kategoria: nazwa i ikonka, „po kolei”, przesuwanie między kategoriami
  await kat.locator("input.kname").fill("E2E Porządek 2");
  await kat.locator("input.ikona").fill("🧽");
  await kat.getByRole("button", { name: "Zapisz", exact: true }).first().click();
  kat = page.locator('section.kat[data-kat="E2E Porządek 2"]');
  await expect(kat.locator("input.ikona")).toHaveValue("🧽");
  const poKolei = kat.getByText("Po kolei:").locator("input");
  const bylo = await poKolei.isChecked();
  await poKolei.click();
  await expect(poKolei).toBeChecked({ checked: !bylo });
  const kategorie = () => page.locator("section.kat").evaluateAll(ks => ks.map(k => k.dataset.kat));
  const przed = await kategorie();
  expect(przed.at(-1)).toBe("E2E Porządek 2");
  await kat.getByRole("button", { name: "Kategoria wyżej" }).click();
  await expect.poll(async () => (await kategorie()).indexOf("E2E Porządek 2")).toBe(przed.length - 2);
  await kat.getByRole("button", { name: "Kategoria niżej" }).click();
  await expect.poll(async () => (await kategorie()).indexOf("E2E Porządek 2")).toBe(przed.length - 1);

  // usuwanie: samouczki, potem pusta kategoria
  for (const t of ["Pierwszy poprawiony", "Drugi"]) {
    const x = kat.locator(`.tut[data-tut="${t}"]`);
    if (!(await x.locator(".tutbody").isVisible())) await x.locator("button[aria-expanded]").click();
    await x.getByRole("button", { name: "Usuń samouczek" }).click();
    await expect(x).toHaveCount(0);
  }
  await kat.getByRole("button", { name: "Usuń", exact: true }).click();
  await expect(page.locator('section.kat[data-kat="E2E Porządek 2"]')).toHaveCount(0);
});
