// R-70: cel z pytań wg trudności 1–100 z wybranych tematów (domyślnie wszystkich).
const { test, expect } = require("./fixtury");
const h = require("./pomocnicze");

test("[R-70] rodzic układa cel wg trudności: przedział, tematy, podgląd i nazwa; uczeń dostaje te pytania", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await rodzic.selectOption("#gArea", "angielski");
  await rodzic.check("input[name=gWybor][value=trudnosc]");
  await expect(rodzic.locator("#gSets")).toHaveCount(0);

  // domyślnie 1–10 i wszystkie tematy
  await expect(rodzic.locator("#gDiffMinOut")).toHaveText("1 · bardzo łatwe");
  await expect(rodzic.locator("#gDiff .now")).toContainText(/^Pasuje \d+ pyta/);
  await expect(rodzic.locator("#gTopics input:checked")).toHaveCount(4);
  await expect(rodzic.locator("#gName")).toHaveValue("Angielski: bardzo łatwe (1–10)");
  await expect(rodzic.locator("#gDiffEx li").first()).toContainText("·");

  // przedział 5–30: „do” nie może być mniejsze niż „od”
  await h.suwak(rodzic, "#gDiffMax", 30);
  await h.suwak(rodzic, "#gDiffMin", 40);
  await expect(rodzic.locator("#gDiffMaxOut")).toHaveText("40 · średnie");
  await h.suwak(rodzic, "#gDiffMin", 5);
  await h.suwak(rodzic, "#gDiffMax", 30);
  await expect(rodzic.locator("#gName")).toHaveValue("Angielski: bardzo łatwe – średnie (5–30)");
  await expect(rodzic.locator("#gDiff .now")).toContainText("o trudności 5–30");

  // tylko „Słówka”
  for (const t of ["czasowniki", "obrazki", "sluchanie"]) await rodzic.locator(`#gTopics input[value=${t}]`).uncheck();
  await expect(rodzic.locator("#gName")).toHaveValue("Angielski: bardzo łatwe – średnie (5–30): Słówka");
  // żaden temat → nic nie pasuje i nie da się zapisać
  await rodzic.locator("#gTopics input[value=slowka]").uncheck();
  await expect(rodzic.locator("#gDiff .now")).toHaveText("Żadne pytanie nie pasuje — zmień trudność albo tematy.");
  await rodzic.click("#gSave");
  await expect(rodzic.locator("#gMsg")).toHaveText("Żadne pytanie nie pasuje — zmień trudność albo tematy");
  // wszystkie tematy, 1–20
  for (const t of ["slowka", "czasowniki", "obrazki", "sluchanie"]) await rodzic.locator(`#gTopics input[value=${t}]`).check();
  await h.suwak(rodzic, "#gDiffMin", 1);
  await h.suwak(rodzic, "#gDiffMax", 20);
  await expect(rodzic.locator("#gName")).toHaveValue("Angielski: bardzo łatwe – łatwe (1–20)");
  await expect(rodzic.locator("#gDiff .now")).toContainText("o trudności 1–20");   // podgląd przeliczony dla nowego przedziału
  const ile = +(await rodzic.locator("#gDiff .now").innerText()).match(/Pasuje (\d+)/)[1];
  expect(ile).toBeGreaterThan(20);
  await rodzic.fill("#gName", "E2E wg trudności");
  await rodzic.click("#gSave");
  await expect(rodzic.locator("#gMsg")).toHaveText("Cel ustawiony");
  const cel = rodzic.locator("#goalList .goal", { has: rodzic.locator("h3", { hasText: "E2E wg trudności" }) });
  await expect(cel).toContainText("trudność 1–20 (od najłatwiejszych)");

  // uczeń: pula z celu, tyle pytań, ile pokazał podgląd
  const u = await (await browser.newContext()).newPage();
  const karta = await h.startUcznia(u, "Sebastian", "E2E wg trudności");
  const ans = await h.odpowiedzi(u, h.goalIdZ(await karta.locator("a.go").getAttribute("href")));
  expect(ans.size).toBe(ile);
  await karta.locator("a.go").click();
  await expect(u.locator("#introNext:visible, #typeIn:visible, #choices button.choice").first()).toBeVisible();
});
