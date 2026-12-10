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
