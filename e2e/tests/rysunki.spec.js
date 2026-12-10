// „Ćwicz”: rysunki w pytaniach (mapy, zegary, figury), przeciąganie wskazówek, błędy mikrofonu, blokada testu przed nauką.
const { test, expect } = require("./fixtury");
const h = require("./pomocnicze");

test.describe.configure({ mode: "serial" });

/** Rodzic ustawia cel z jednym zestawem (1 pytanie, 1 powtórka). */
async function cel(browser, nazwa, obszar, zestaw, o = {}) {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.ustawCel(rodzic, Object.assign({ nazwa, obszar, zestawy: [zestaw], pytan: 1, powtorek: 1, nauka: "wpisywanie" }, o));
  return rodzic;
}
/** Uczeń otwiera cel; zwraca stronę, odpowiedzi i id celu. */
async function uczen(browser, nazwa, { mowa, bezMikrofonu } = {}) {
  const ctx = await browser.newContext();
  if (mowa || bezMikrofonu) await ctx.addInitScript(h.mowaNaNiby);
  if (bezMikrofonu) await ctx.addInitScript(() => {
    for (const n of ["SpeechRecognition", "webkitSpeechRecognition"]) Object.defineProperty(window, n, { value: undefined, configurable: true });
  });
  const u = await ctx.newPage();
  const karta = await h.startUcznia(u, "Sebastian", nazwa);
  const goalId = h.goalIdZ(await karta.locator("a.go").getAttribute("href"));
  return { u, karta, goalId, ans: await h.odpowiedzi(u, goalId) };
}
/** Odpowiada do końca rundy: wpisując albo przyciskiem; pierwsza odpowiedź celowo zła. */
async function przejdz(u, ans, { zla = true } = {}) {
  let pierwsza = zla;
  for (let n = 0; n < 60; n++) {
    await expect(u.locator("#introNext:visible, #typeIn:enabled:visible, #choices button.choice:enabled, #scrEnd:visible").first()).toBeVisible();
    if (await u.locator("#scrEnd").isVisible()) return;
    if (await u.locator("#introNext").isVisible()) { await u.locator("#introNext").click(); continue; }
    const dobra = ans.get(await u.locator("#quiz").getAttribute("data-item"));
    if (await u.locator("#typeIn").isVisible()) {
      await u.fill("#typeIn", pierwsza ? "zupełnie źle" : dobra);
      await u.press("#typeIn", "Enter");
    } else {
      const v = pierwsza ? (await u.locator("#choices button.choice").evaluateAll((bs, d) => bs.map(b => b.dataset.v).find(x => x !== d), dobra)) : dobra;
      await u.locator(`#choices button.choice[data-v="${v}"]`).click();
    }
    await expect(u.locator(pierwsza ? "#fb.no" : "#fb.ok")).toBeVisible();
    if (pierwsza) {
      // po błędzie trzeba samemu podać dobrą odpowiedź, dopiero potem „Dalej”
      if (await u.locator("#typeIn:enabled").isVisible()) { await u.fill("#typeIn", dobra); await u.press("#typeIn", "Enter"); }
      else await u.locator(`#choices button.choice[data-v="${dobra}"]`).click();
      await expect(u.locator("#fb.ok")).toContainText("teraz dobrze");
    }
    pierwsza = false;
    await u.locator("#nextBtn").click();
  }
  throw new Error("Runda się nie skończyła");
}

test("[R-44][R-45][R-41] rysunki w pytaniach: mapa kierunków, mapa Europy, dwa zegary; miniatury na liście do powtórki", async ({ browser }) => {
  // mapa kierunków (siatka 3×3 z opisem stron świata)
  await cel(browser, "E2E mapa kierunków", "przyroda", "kr-mapa");
  let s = await uczen(browser, "E2E mapa kierunków");
  await s.karta.locator("a.go").click();
  await expect(s.u.locator("#introQ .map .cell")).toHaveCount(9);
  await expect(s.u.locator("#introQ .map")).toContainText("północ");
  await przejdz(s.u, s.ans);
  await expect(s.u.locator("#endMistakes .map.sm")).toHaveCount(1);

  // mapa Europy z zaznaczonym krajem
  await cel(browser, "E2E mapa Europy", "przyroda", "eu-mapa-zach");
  s = await uczen(browser, "E2E mapa Europy");
  await s.karta.locator("a.go").click();
  await expect(s.u.locator("#introQ svg.eu")).toBeVisible();
  expect(await s.u.locator("#introQ svg.eu .hit").count()).toBeGreaterThan(0);
  await przejdz(s.u, s.ans);
  await expect(s.u.locator("#endMistakes .map.sm")).toHaveCount(1);

  // dwa zegary: ile czasu minęło
  // własny zestaw: w cz-zegary są też pytania z jednym zegarem
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.nowyZestaw(rodzic, "e2e-zegary", "[zegary 8:00 8:30] Ile minut minęło między pierwszym a drugim zegarem? ___ min = 30 | 45, 15, 60", "czas");
  await h.ustawCel(rodzic, { nazwa: "E2E dwa zegary", obszar: "matematyka", zestawy: ["e2e-zegary"], powtorek: 1, nauka: "wpisywanie" });
  s = await uczen(browser, "E2E dwa zegary");
  await s.karta.locator("a.go").click();
  await expect(s.u.locator("#introQ .clocks svg.clock")).toHaveCount(2);
  await przejdz(s.u, s.ans);
  await expect(s.u.locator("#endMistakes")).toContainText("→");
});

test("[R-52] logika: matryce i ciągi figur rysowane w pytaniu i w przyciskach odpowiedzi", async ({ browser }) => {
  for (const [nazwa, zestaw, klasa] of [["E2E matryce", "lg-matryce", ".matrix"], ["E2E ciągi figur", "lg-ciagi-figur", ".figseq"]]) {
    await cel(browser, nazwa, "logika", zestaw);
    const s = await uczen(browser, nazwa);
    await s.karta.locator("a.go").click();
    await expect(s.u.locator(`#introQ ${klasa} .cell svg`).first()).toBeVisible();
    await expect(s.u.locator(`#introQ ${klasa} .cell.ask`)).toHaveCount(1);
    await s.u.locator("#introNext").click();
    await expect(s.u.locator("#choices .optfig svg").first()).toBeVisible();
    await przejdz(s.u, s.ans);
    await expect(s.u.locator("#endMistakes")).toContainText("🧩");
  }
});

test("[R-67] ustaw zegar: przeciąganie wskazówek, duża przez 12 przesuwa małą; druga zła odpowiedź przy poprawce", async ({ browser }) => {
  // własny zestaw: zegar od 12:00 (w cz-ustaw są też zegary od innej godziny)
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.nowyZestaw(rodzic, "e2e-ustaw", "[ustaw] Ustaw na zegarze godzinę 3:00. = 3:00 / 15:00", "czas");
  await h.ustawCel(rodzic, { nazwa: "E2E przeciąganie", obszar: "matematyka", zestawy: ["e2e-ustaw"], powtorek: 1, nauka: "wpisywanie" });
  const { u, karta } = await uczen(browser, "E2E przeciąganie");
  await karta.locator("a.go").click();
  await expect(u.locator("#introNext:visible, #clockForm:visible").first()).toBeVisible();
  while (await u.locator("#introNext").isVisible()) await u.locator("#introNext").click();
  await expect(u.locator("#clockForm")).toBeVisible();
  await expect(u.locator("#clockBox")).toHaveAttribute("data-value", "12:00");
  const svg = u.locator("#clockBox svg");
  /** Punkt na tarczy: kąt w stopniach od 12, odległość od środka 0–100. */
  const punkt = async (kat, d) => {
    const r = await svg.boundingBox(), a = kat * Math.PI / 180;
    return [r.x + (100 + d * Math.sin(a)) / 200 * r.width, r.y + (100 - d * Math.cos(a)) / 200 * r.height];
  };
  const przeciagnij = async (z, ...przez) => {
    await u.mouse.move(...await punkt(...z)); await u.mouse.down();
    for (const p of przez) await u.mouse.move(...await punkt(...p), { steps: 4 });
    await u.mouse.up();
  };
  // mała wskazówka (blisko środka) na 3
  await przeciagnij([0, 30], [45, 30], [90, 30]);
  await expect(u.locator("#clockBox")).toHaveAttribute("data-value", "3:00");
  // duża wskazówka (dalej od środka) na 30 min
  await przeciagnij([0, 80], [90, 80], [180, 80]);
  await expect(u.locator("#clockBox")).toHaveAttribute("data-value", "3:30");
  // duża przez 12 → mała idzie o godzinę dalej
  await przeciagnij([180, 80], [270, 80], [330, 80], [30, 80]);
  await expect(u.locator("#clockBox")).toHaveAttribute("data-value", "4:05");
  // poza tarczą: nic się nie dzieje
  await przeciagnij([90, 140], [180, 140]);
  await expect(u.locator("#clockBox")).toHaveAttribute("data-value", "4:05");
  // 4:05 to nie 3:00 → błąd, a ta sama zła godzina przy poprawce → „Jeszcze nie”
  await u.click("#clockOk");
  await expect(u.locator("#fb.no")).toContainText("Poprawnie:");
  await u.click("#clockOk");
  await expect(u.locator("#fb .again")).toBeVisible();
});

test("[R-27] mikrofon: cisza i błąd liczą się jako próby, brak zgody pozwala iść dalej, urządzenie bez rozpoznawania mowy pomija wymowę", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.nowyZestaw(rodzic, "e2e-mikrofon", "You ___ my friend. = are | is, am");
  await h.ustawCel(rodzic, { nazwa: "E2E mikrofon", obszar: "angielski", zestawy: ["e2e-mikrofon"], powtorek: 1, nauka: "wpisywanie", wymowa: 3 });

  let s = await uczen(browser, "E2E mikrofon", { mowa: true });
  await s.u.evaluate(() => sessionStorage.setItem("__plan", JSON.stringify(["err:no-speech", "err:network", "dobrze", "err:not-allowed"])));
  await s.karta.locator("a.go").click();
  await expect(s.u.locator("#intro .saycount")).toHaveText("Wymowa rozpoznana ✓ Możesz iść dalej.");
  await s.u.locator("#introNext").click();
  await s.u.fill("#typeIn", "are"); await s.u.press("#typeIn", "Enter");
  await expect(s.u.locator("#quiz .saycount")).toHaveText("Bez mikrofonu nie sprawdzę wymowy — możesz iść dalej.");
  await expect(s.u.locator("#sayFb")).toContainText("Przeglądarka nie pozwala użyć mikrofonu");
  expect(await s.u.evaluate(() => window.__proby)).toEqual(["err:no-speech", "err:network", "dobrze", "err:not-allowed"]);

  // drugie urządzenie bez rozpoznawania mowy
  s = await uczen(browser, "E2E mikrofon", { bezMikrofonu: true });
  await s.karta.locator("a.go").click();
  // „Poznaj” bywa jeszcze raz, jeśli odpowiedzi z pierwszego urządzenia nie doszły jeszcze na serwer
  await expect(s.u.locator("#introNext:visible, #typeIn:enabled:visible").first()).toBeVisible();
  if (await s.u.locator("#introNext").isVisible()) {
    await expect(s.u.locator("#intro .saycount")).toHaveText("Mikrofon niedostępny na tym urządzeniu — wymowa pominięta.");
    await s.u.locator("#introNext").click();
  }
  await s.u.fill("#typeIn", "are"); await s.u.press("#typeIn", "Enter");
  await expect(s.u.locator("#quiz .saycount")).toHaveText("Mikrofon niedostępny na tym urządzeniu — wymowa pominięta.");
  await expect(s.u.locator("#nextBtn")).toBeEnabled();
});

test("[R-39] test zablokowany, dopóki cały materiał nie jest poznany w trybie nauki", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.nowyZestaw(rodzic, "e2e-blokada", "jeden = one\ndwa = two");
  await h.ustawCel(rodzic, { nazwa: "E2E blokada testu", obszar: "angielski", zestawy: ["e2e-blokada"], powtorek: 1, nauka: "wpisywanie" });
  const { u, goalId } = await uczen(browser, "E2E blokada testu");
  await u.goto(`/apps/cwicz/?goal=${goalId}&tryb=test`);
  await expect(u.locator("#loadMsg")).toHaveText("Test odblokuje się, gdy przejdziesz cały materiał w trybie nauki. Poznane: 0 z 2.");
  await u.locator("#loadAct a", { hasText: "Ćwicz w trybie nauki" }).click();
  await expect(u.locator("#introNext")).toBeVisible();
});

test("[R-43] brakujący obrazek: rodzic widzi listę w panelu, uczeń pytanie bez zepsutej ikonki", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.nowyZestaw(rodzic, "e2e-brak-obrazka", "[obraz e2e-nie-ma.png] He slipped on the ice and ___. = fell over | came back, turned on, got up");
  await expect(rodzic.locator("#imgMissing")).toContainText("[obraz e2e-nie-ma.png]");
  await expect(rodzic.locator("#imgMissing")).toContainText("uczeń widzi te pytania bez obrazka");
  await h.ustawCel(rodzic, { nazwa: "E2E brak obrazka", obszar: "angielski", zestawy: ["e2e-brak-obrazka"], powtorek: 1, nauka: "wybor" });
  const { u, goalId } = await uczen(browser, "E2E brak obrazka");
  await u.goto(`/apps/cwicz/?goal=${goalId}`);
  await expect(u.locator("#introQ")).toContainText("He slipped on the ice and");
  await expect(u.locator("#introQ img.pic")).toHaveCount(0);   // zepsuty obrazek usunięty
});
