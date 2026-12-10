// R-69: efekty dźwiękowe przy dobrej i złej odpowiedzi, ustawiane w celu (domyślnie włączone).
const { test, expect } = require("./fixtury");
const h = require("./pomocnicze");

test.describe.configure({ mode: "serial" });

const DOBRA = [660, 880], ZLA = [300, 220];
async function uczen(browser, nazwa) {
  const ctx = await browser.newContext();
  await ctx.addInitScript(h.dzwiekiNaNiby);
  const u = await ctx.newPage();
  const karta = await h.startUcznia(u, "Sebastian", nazwa);
  return { u, karta, ans: await h.odpowiedzi(u, h.goalIdZ(await karta.locator("a.go").getAttribute("href"))) };
}
const tony = u => u.evaluate(() => window.__tony);

test("[R-69] „Ćwicz”: dźwięk przy złej i dobrej odpowiedzi (domyślnie włączony), cisza po wyłączeniu w celu", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.nowyZestaw(rodzic, "e2e-dzwieki", "kot = cat");
  await expect(rodzic.locator("#gSounds")).toBeChecked();   // domyślnie włączone
  await h.ustawCel(rodzic, { nazwa: "E2E dźwięki", obszar: "angielski", zestawy: ["e2e-dzwieki"], powtorek: 1, nauka: "wpisywanie" });

  let s = await uczen(browser, "E2E dźwięki");
  await s.karta.locator("a.go").click();
  await s.u.locator("#introNext").click();
  await s.u.fill("#typeIn", "dog"); await s.u.press("#typeIn", "Enter");
  await expect(s.u.locator("#fb.no")).toBeVisible();
  expect(await tony(s.u)).toEqual(ZLA);
  await s.u.fill("#typeIn", "cat"); await s.u.press("#typeIn", "Enter");   // poprawka
  await expect(s.u.locator("#fb.ok")).toBeVisible();
  expect(await tony(s.u)).toEqual([...ZLA, ...DOBRA]);

  // rodzic wyłącza dźwięki w nowym celu
  await h.nowyZestaw(rodzic, "e2e-cisza", "pies = dog");
  await rodzic.locator("#gSounds").uncheck();
  await expect(rodzic.locator("#gSoundBox")).toContainText("Bez dźwięków przy odpowiedziach.");
  await rodzic.locator("#gSounds").check();
  await expect(rodzic.locator("#gSoundBox")).toContainText("wesoły przy dobrej, niski przy złej");
  await h.ustawCel(rodzic, { nazwa: "E2E cisza", obszar: "angielski", zestawy: ["e2e-cisza"], powtorek: 1, nauka: "wpisywanie", dzwieki: false });
  s = await uczen(browser, "E2E cisza");
  await s.karta.locator("a.go").click();
  await s.u.locator("#introNext").click();
  await s.u.fill("#typeIn", "cat"); await s.u.press("#typeIn", "Enter");
  await expect(s.u.locator("#fb.no")).toBeVisible();
  await s.u.fill("#typeIn", "dog"); await s.u.press("#typeIn", "Enter");
  await expect(s.u.locator("#fb.ok")).toBeVisible();
  expect(await tony(s.u)).toEqual([]);
});

test("[R-69] „Cechy podzielności” z celu: dźwięk domyślnie, a po wyłączeniu przez rodzica cisza i zablokowany przycisk", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  for (const [nazwa, dzwieki] of [["E2E podzielność z dźwiękiem", true], ["E2E podzielność cisza", false]]) {
    await h.nowyFormularz(rodzic);
    await h.ustawCel(rodzic, { nazwa, obszar: "matematyka", zestawy: ["pdz"], powtorek: 1, dzwieki });
    const ctx = await browser.newContext();
    await ctx.addInitScript(h.dzwiekiNaNiby);
    const u = await ctx.newPage();
    const karta = await h.startUcznia(u, "Sebastian", nazwa);
    await karta.locator("a.go").click();
    await expect(u.locator("#goalInfo")).toContainText("Cel od rodzica");
    await expect(u.locator("#sndBtn")).toHaveText(dzwieki ? "🔊 Dźwięk" : "🔇 Bez dźwięków (ustawienie rodzica)");
    await expect(u.locator("#sndBtn")).toBeEnabled({ enabled: dzwieki });
    await u.click("#goBtn");
    await u.getByRole("button", { name: "Rozumiem, ćwiczymy!" }).click();
    await u.locator("#opts .opt").first().click();
    await expect(u.locator("#explain .ok, #explain .bad").first()).toBeVisible();
    const t = await u.evaluate(() => window.__tony);
    if (dzwieki) expect([DOBRA, ZLA].map(String)).toContain(String(t));
    else expect(t).toEqual([]);
  }
});
