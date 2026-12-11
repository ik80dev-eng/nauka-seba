// Aplikacja „Ćwicz” (cel od rodzica): wymowa, praca bez serwera, kolejność i długość rundy, sprawdzanie odpowiedzi, słuchanie.
const { test, expect } = require("./fixtury");
const h = require("./pomocnicze");

test.describe.configure({ mode: "serial" });

/** Uczeń w nowym kontekście przeglądarki (osobne urządzenie); mowa = lektor i mikrofon na niby. */
async function uczen(browser, { mowa } = {}) {
  const ctx = await browser.newContext();
  if (mowa) await ctx.addInitScript(h.mowaNaNiby);
  return ctx.newPage();
}
/** Plan rozpoznawania mowy na kolejne próby (przeżywa przejście na inną stronę w tej samej karcie). */
const planMowy = (page, plan) => page.evaluate(p => sessionStorage.setItem("__plan", JSON.stringify(p)), plan);

test("[R-27] wymóg wymowy: „Dalej” czeka na rozpoznane zdanie, po N nieudanych próbach można iść dalej", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.nowyZestaw(rodzic, "e2e-wymowa", "I ___ happy. = am | is, are ; ja jestem szczęśliwy");
  await h.ustawCel(rodzic, { nazwa: "E2E wymowa", obszar: "angielski", zestawy: ["e2e-wymowa"], pytan: 1, powtorek: 1, nauka: "wpisywanie", wymowa: 2 });

  const u = await uczen(browser, { mowa: true });
  const karta = await h.startUcznia(u, "Sebastian", "E2E wymowa");
  const ans = await h.odpowiedzi(u, h.goalIdZ(await karta.locator("a.go").getAttribute("href")));
  // „Poznaj”: najpierw źle, potem dobrze; po odpowiedzi: dwa razy źle → można iść dalej
  await planMowy(u, ["zle", "dobrze", "zle", "zle"]);
  await karta.locator("a.go").click();
  await expect(u.locator("#intro .saycount")).toHaveText("Wymowa rozpoznana ✓ Możesz iść dalej.");
  await expect(u.locator("#introNext")).toBeEnabled();
  await u.locator("#introNext").click();

  const key = await u.locator("#quiz").getAttribute("data-item");
  await u.fill("#typeIn", ans.get(key));
  await u.press("#typeIn", "Enter");
  await expect(u.locator("#quiz .saycount")).toHaveText("Nie udało się rozpoznać w 2 próbach — możesz iść dalej.");
  expect(await u.evaluate(() => window.__proby)).toEqual(["zle", "dobrze", "zle", "zle"]);
  await u.locator("#nextBtn").click();
  await expect(u.locator("#endInfo")).toContainText("Wymowa: rozpoznane 1 z 2 zdań, po 2 próbach dalej: 1.");
});

test("[R-36] bez serwera: odpowiedzi czekają w kolejce i wysyłają się po powrocie; start działa na ostatnio pobranym materiale", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.nowyZestaw(rodzic, "e2e-offline", "kot = cat\npies = dog");
  await h.ustawCel(rodzic, { nazwa: "E2E offline", obszar: "angielski", zestawy: ["e2e-offline"], pytan: 2, powtorek: 1, nauka: "wpisywanie" });

  const u = await uczen(browser);
  let karta = await h.startUcznia(u, "Sebastian", "E2E offline");
  const ans = await h.odpowiedzi(u, h.goalIdZ(await karta.locator("a.go").getAttribute("href")));

  // serwer nie przyjmuje odpowiedzi (laptop uśpiony) — ćwiczenie działa dalej
  const nie = r => r.abort();
  await u.route("**/api/events", nie);
  await u.route("**/api/sessions", nie);
  await karta.locator("a.go").click();
  await h.odpowiadajDoKonca(u, ans);
  const kolejka = await u.evaluate(() => JSON.parse(localStorage.getItem("nauka-kolejka-v1")));
  expect(kolejka.events.length).toBeGreaterThanOrEqual(2);
  expect(kolejka.sessions.length).toBe(1);

  // serwer wraca: powrót na start najpierw wysyła kolejkę
  await u.unroute("**/api/events", nie);
  await u.unroute("**/api/sessions", nie);
  await u.click("#homeBtn"); await u.waitForURL(/\/$/);
  karta = await h.startUcznia(u, "Sebastian", "E2E offline");
  await expect(karta).toContainText("Poznane w trybie nauki: 2 z 2");
  expect(await u.evaluate(() => JSON.parse(localStorage.getItem("nauka-kolejka-v1")).events.length)).toBe(0);

  // serwer niedostępny: start pokazuje ostatnio pobrany cel z informacją
  await u.route("**/api/**", nie);
  await u.reload();
  await expect(u.locator("#goals .note")).toContainText("Serwer jest niedostępny");
  await expect(u.locator("section.goal", { hasText: "E2E offline" })).toBeVisible();
  await u.unroute("**/api/**", nie);
});

test("[R-55] po kolei: nowe pytania i runda w kolejności materiału, długość rundy, długość i kolejność testu", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.nowyZestaw(rodzic, "e2e-kolejnosc", "jeden = one\ndwa = two\ntrzy = three\ncztery = four");
  await h.ustawCel(rodzic, { nazwa: "E2E kolejność", obszar: "angielski", zestawy: ["e2e-kolejnosc"], pytan: 4, powtorek: 1, nauka: "wpisywanie", test: "wpisywanie",
    kolejnosc: "kolejno", runda: 2, testPytan: 3, kolejnoscTestu: "kolejno", testOdRazu: true });

  const u = await uczen(browser);
  let karta = await h.startUcznia(u, "Sebastian", "E2E kolejność");
  const goalId = h.goalIdZ(await karta.locator("a.go").getAttribute("href"));
  const ans = await h.odpowiedzi(u, goalId);
  const kolejnosc = [...ans.keys()];

  await karta.locator("a.go").click();
  await expect(u.locator("#introCount")).toHaveText("nowe pytanie 1 z 2");
  await u.locator("#introNext").click();
  await u.locator("#introNext").click();
  await expect(u.locator("#status")).toHaveText("Runda: zaliczone 0 z 2 pytań. Pytanie jest zaliczone po pierwszej dobrej odpowiedzi. Pozostałe nowe (2) — w następnej rundzie.");
  const widziane = [];
  for (let i = 0; i < 2; i++) {
    const key = await u.locator("#quiz").getAttribute("data-item");
    widziane.push(key);
    await u.fill("#typeIn", ans.get(key)); await u.press("#typeIn", "Enter");
    await u.locator("#nextBtn").click();
  }
  expect(widziane).toEqual(kolejnosc.slice(0, 2));
  await expect(u.locator("#endInfo")).toContainText("Poznane w trybie nauki: 2 z 4");
  await u.click("#homeBtn"); await u.waitForURL(/\/$/);

  // test: 3 pytania po kolei jak w materiale
  karta = await h.startUcznia(u, "Sebastian", "E2E kolejność");
  await karta.getByText("Zrób test").click();
  const wTescie = [];
  for (let i = 1; i <= 3; i++) {
    await expect(u.locator("#status")).toHaveText(`Test: pytanie ${i} z 3`);
    const key = await u.locator("#quiz").getAttribute("data-item");
    wTescie.push(key);
    await u.fill("#typeIn", ans.get(key)); await u.press("#typeIn", "Enter");
    await u.locator("#nextBtn").click();
  }
  expect(wTescie).toEqual(kolejnosc.slice(0, 3));
  await expect(u.locator("#endScore")).toHaveText("100%");
});

test("[R-56][R-10] literówka i odpowiedź bez polskich liter zaliczone z pokazaniem pisowni; „zawsze wybór”", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.ustawCel(rodzic, { nazwa: "E2E pisownia", obszar: "angielski", zestawy: ["zw"], powtorek: 1, nauka: "wpisywanie", literowka: true });

  const u = await uczen(browser);
  let karta = await h.startUcznia(u, "Sebastian", "E2E pisownia");
  const ans = await h.odpowiedzi(u, h.goalIdZ(await karta.locator("a.go").getAttribute("href")));
  await karta.locator("a.go").click();
  const bezOgonkow = s => s.normalize("NFD").replace(/[̀-ͯ]/g, "").replace(/ł/g, "l");
  let polskie = 0, literowki = 0;
  for (let n = 0; n < 40; n++) {
    await expect(u.locator("#introNext:visible, #typeIn:enabled:visible, #scrEnd:visible").first()).toBeVisible();
    if (await u.locator("#scrEnd").isVisible()) break;
    if (await u.locator("#introNext").isVisible()) { await u.locator("#introNext").click(); continue; }
    const dobra = ans.get(await u.locator("#quiz").getAttribute("data-item"));
    let wpis = dobra;
    if (bezOgonkow(dobra) !== dobra) { wpis = bezOgonkow(dobra); polskie++; }
    else if (dobra.length >= 4) { wpis = dobra.slice(0, -2) + dobra.at(-1) + dobra.at(-2); literowki++; }   // dwie litery zamienione miejscami
    await u.fill("#typeIn", wpis); await u.press("#typeIn", "Enter");
    await expect(u.locator("#fb.ok")).toBeVisible();
    if (wpis !== dobra) await expect(u.locator("#fb")).toContainText(`Pisze się: ${dobra}`);
    await u.locator("#nextBtn").click();
  }
  expect(polskie).toBeGreaterThan(0);
  expect(literowki).toBeGreaterThan(0);

  // „zawsze wybór”: przyciski zamiast pola do wpisywania
  await h.nowyZestaw(rodzic, "e2e-wybor", "He ___ tall. = is | am, are");
  await h.ustawCel(rodzic, { nazwa: "E2E wybór", obszar: "angielski", zestawy: ["e2e-wybor"], pytan: 1, powtorek: 1, nauka: "wybor" });
  await u.goto("/");
  karta = await h.startUcznia(u, "Sebastian", "E2E wybór");
  await karta.locator("a.go").click();
  await u.locator("#introNext").click();
  await expect(u.locator("#choices button.choice")).toHaveCount(3);
  await expect(u.locator("#typeForm")).toBeHidden();
});

test("[R-46] rozumienie ze słuchu: tekst czytany, ukryty do odpowiedzi, odpowiedź obrazkiem", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.ustawCel(rodzic, { nazwa: "E2E słuchanie", obszar: "angielski", zestawy: ["sl-slowa"], pytan: 1, powtorek: 1 });

  const u = await uczen(browser, { mowa: true });
  const karta = await h.startUcznia(u, "Sebastian", "E2E słuchanie");
  const ans = await h.odpowiedzi(u, h.goalIdZ(await karta.locator("a.go").getAttribute("href")));
  await karta.locator("a.go").click();
  // „Poznaj”: tekst nagrania widoczny i czytany
  await expect(u.locator("#introQ")).toContainText("Co słyszysz?");
  await expect.poll(() => u.evaluate(() => window.__lektor.length)).toBeGreaterThan(0);
  await u.locator("#introNext").click();
  // pytanie: tekst ukryty, wybór obrazka
  await expect(u.locator("#q .transcript")).toBeHidden();
  const key = await u.locator("#quiz").getAttribute("data-item");
  await expect(u.locator("#choices button.choice")).toHaveCount(4);
  await expect(u.locator("#choices img").first()).toBeVisible();
  await u.locator(`#choices button.choice[data-v="${ans.get(key)}"]`).click();
  await expect(u.locator("#fb.ok")).toBeVisible();
  await expect(u.locator("#q .transcript")).toBeVisible();
});

test("[R-46] „Posłuchaj” na Androidzie: gdy wybrany głos zawodzi — druga próba bez niego; gdy cisza — podpowiedź i tekst", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.ustawCel(rodzic, { nazwa: "E2E słuchanie głos", obszar: "angielski", zestawy: ["sl-slowa"], pytan: 1, powtorek: 1 });

  /** Lektor na niby: tryb "glos-zawodzi" — błąd przy wskazanym głosie; "cisza" — błąd zawsze. */
  const lektor = () => {
    const tryb = window.__tryb;
    window.__lektor = [];
    window.SpeechSynthesisUtterance = function (t) { this.text = t; };
    Object.defineProperty(window, "speechSynthesis", { value: {
      speaking: false, pending: false,
      getVoices: () => [{ name: "Google UK English Female (online)", lang: "en-GB" }], cancel() {}, resume() {},
      speak(u) {
        window.__lektor.push({ text: u.text, voice: u.voice ? u.voice.name : null });
        setTimeout(() => {
          if (tryb === "cisza" || (tryb === "glos-zawodzi" && u.voice)) { if (u.onerror) u.onerror({ error: "synthesis-failed" }); return; }
          if (u.onstart) u.onstart(); if (u.onend) u.onend();
        }, 20);
      }, onvoiceschanged: null } });
  };
  for (const tryb of ["glos-zawodzi", "cisza"]) {
    const ctx = await browser.newContext();
    await ctx.addInitScript(t => { window.__tryb = t; }, tryb);
    await ctx.addInitScript(lektor);
    const u = await ctx.newPage();
    const karta = await h.startUcznia(u, "Sebastian", "E2E słuchanie głos");
    await karta.locator("a.go").click();
    await expect(u.locator("#introQ .lis").first()).toBeVisible();
    await u.locator("#introQ .lis").first().click();
    if (tryb === "glos-zawodzi") {
      // pierwsza próba z wybranym głosem, potem ten sam tekst bez wskazanego głosu (sam język) — i gra
      await expect.poll(() => u.evaluate(() => window.__lektor.some(x => x.voice === null))).toBe(true);
      await expect(u.locator("#introQ .lisErr")).toHaveCount(0);
    } else {
      await expect(u.locator("#introQ .lisErr")).toContainText("Podgłośnij multimedia");
      await expect(u.locator("#introQ .lisErr")).toContainText("synthesis-failed");
      await expect(u.locator("#introQ .transcript")).toBeVisible();
    }
    await ctx.close();
  }
});

test("[R-55] runda do 30 pytań: cel z 24 pytaniami w jednej rundzie, bez dopisku o następnej", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  const tekst = Array.from({ length: 24 }, (_, i) => `slowo${i + 1} = word${i + 1}`).join("\n");
  await h.nowyZestaw(rodzic, "e2e-runda24", tekst);
  await expect(rodzic.locator("#gRound")).toHaveAttribute("max", "30");
  await h.ustawCel(rodzic, { nazwa: "E2E runda 24", obszar: "angielski", zestawy: ["e2e-runda24"], powtorek: 1, nauka: "wpisywanie", runda: 24 });

  const u = await uczen(browser);
  const karta = await h.startUcznia(u, "Sebastian", "E2E runda 24");
  await karta.locator("a.go").click();
  await expect(u.locator("#introCount")).toHaveText("nowe pytanie 1 z 24");
  await expect(u.locator("#status")).toHaveText("Runda: zaliczone 0 z 24 pytań. Pytanie jest zaliczone po pierwszej dobrej odpowiedzi.");
});

test("[R-75] diagram w wyjaśnieniu („Poznaj” i po błędzie), kod na obrazku w pytaniu", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.nowyZestaw(rodzic, "e2e-diagram",
    "[obraz it/kod-docker-run.svg] Kto połączy się z portem 8080? = tylko host | cały internet, sieć domowa, nikt ; 127.0.0.1 = tylko lokalnie [obraz it/docker-porty.svg]",
    "it-docker");
  await h.ustawCel(rodzic, { nazwa: "E2E diagram", obszar: "it", zestawy: ["e2e-diagram"], powtorek: 1, nauka: "wybor" });
  const u = await uczen(browser);
  const karta = await h.startUcznia(u, "Sebastian", "E2E diagram");
  await karta.locator("a.go").click();
  // „Poznaj”: kod w pytaniu, diagram w wyjaśnieniu — oba wczytane
  const kod = u.locator('#introQ img.pic[src$="it/kod-docker-run.svg"]');
  const diagram = u.locator('#introHint img.diag[src$="it/docker-porty.svg"]');
  await expect(kod).toBeVisible();
  await expect(diagram).toBeVisible();
  await expect(u.locator("#introHint")).toContainText("127.0.0.1 = tylko lokalnie");
  expect(await diagram.evaluate(i => i.naturalWidth)).toBeGreaterThan(0);
  await u.locator("#introNext").click();
  // pytanie: kod tak, diagramu (podpowiedzi) jeszcze nie
  await expect(u.locator('#q img.pic[src$="it/kod-docker-run.svg"]')).toBeVisible();
  await expect(u.locator("#fb img.diag")).toHaveCount(0);
  await u.locator('#choices button.choice[data-v="nikt"]').click();
  await expect(u.locator('#fb img.diag[src$="it/docker-porty.svg"]')).toBeVisible();   // po błędzie wyjaśnienie z diagramem
});

test("[R-81] rozwinięcia skrótów pod pytaniem w IT; skrót, o który pytanie pyta, dopiero po odpowiedzi", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.nowyZestaw(rodzic, "e2e-skroty",
    "Co oznacza skrót WAF? = Web Application Firewall | Wide Area Filter, Web Access File, Wireless Area Firewall ; chroni aplikację przed atakami jak XSS\n"
    + "Na czym stoi VIP w klastrze? = na aktywnym serwerze | na DNS, na każdym serwerze, na CDN ; przejmuje go zapasowy przez VRRP", "it-sieci");
  await h.ustawCel(rodzic, { nazwa: "E2E skróty", obszar: "it", zestawy: ["e2e-skroty"], powtorek: 1, nauka: "wybor" });
  const u = await uczen(browser);
  const karta = await h.startUcznia(u, "Sebastian", "E2E skróty");
  await karta.locator("a.go").click();
  // „Poznaj” pokazuje odpowiedź — więc wszystkie skróty; potem pytania (kolejność dowolna)
  const widziane = new Set();
  for (let krok = 0; krok < 8 && widziane.size < 2; krok++) {
    await expect(u.locator("#introNext:visible, #choices button.choice:visible").first()).toBeVisible();
    if (await u.locator("#introNext").isVisible()) {
      await expect(u.locator("#introSkroty")).toContainText(/WAF — Web Application Firewall|VIP — Virtual IP/);
      await u.locator("#introNext").click();
      continue;
    }
    const s = u.locator("#qSkroty");
    if ((await u.locator("#q").innerText()).includes("WAF")) {
      await expect(s).not.toContainText("WAF —");            // nie zdradza odpowiedzi
      await u.locator('#choices button.choice[data-v="Web Application Firewall"]').click();
      await expect(s).toContainText("WAF — Web Application Firewall");
      await expect(s).toContainText("XSS — Cross-Site Scripting");   // z wyjaśnienia
      widziane.add("WAF");
    } else {
      await expect(s).toContainText("VIP — Virtual IP");
      await expect(s).toContainText("DNS — Domain Name System");     // z odpowiedzi do wyboru
      await u.locator('#choices button.choice[data-v="na aktywnym serwerze"]').click();
      await expect(s).toContainText("VRRP — Virtual Router Redundancy Protocol");
      widziane.add("VIP");
    }
    await u.locator("#nextBtn").click();
  }
  expect(widziane.size).toBe(2);
});

test("[R-82] rodzic zmienia w bieżącym celu sposób odpowiadania — bez wpisywania, postęp zostaje", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.nowyZestaw(rodzic, "e2e-odpowiadanie", "Pełne zdanie po angielsku: Lubię koty. = I like cats. | I likes cats., I am like cats., I liking cats.", "it-docker");
  await h.ustawCel(rodzic, { nazwa: "E2E odpowiadanie", obszar: "it", zestawy: ["e2e-odpowiadanie"], powtorek: 1, nauka: "wpisywanie" });
  const wiersz = rodzic.locator("#goalList .goal", { hasText: "E2E odpowiadanie" });
  await expect(wiersz.locator('select[data-odp="answerLearn"]')).toHaveValue("wpisywanie");
  await wiersz.locator('select[data-odp="answerLearn"]').selectOption("wybor");
  await expect(rodzic.locator("#goalList .goal", { hasText: "E2E odpowiadanie" }).locator('select[data-odp="answerLearn"]')).toHaveValue("wybor");
  const u = await uczen(browser);
  const karta = await h.startUcznia(u, "Sebastian", "E2E odpowiadanie");
  await karta.locator("a.go").click();
  await expect(u.locator("#introNext:visible, #choices button.choice:visible, #typeForm:visible").first()).toBeVisible();
  if (await u.locator("#introNext").isVisible()) await u.locator("#introNext").click();
  await expect(u.locator("#choices button.choice")).toHaveCount(4);   // wybór z listy zamiast wpisywania zdania
  await expect(u.locator("#typeForm")).toBeHidden();
});

test("[R-85] po końcu rundy odświeżenie strony pokazuje ten sam ekran końca — nowa runda dopiero po kliknięciu", async ({ browser }) => {
  const rodzic = await (await browser.newContext()).newPage();
  await h.zalogujRodzica(rodzic);
  await h.nowyZestaw(rodzic, "e2e-koniec", "pierwsze koniec = jeden\ndrugie koniec = dwa", "it-docker");
  await h.ustawCel(rodzic, { nazwa: "E2E koniec rundy", obszar: "it", zestawy: ["e2e-koniec"], powtorek: 1, nauka: "wpisywanie" });
  const u = await uczen(browser);
  const karta = await h.startUcznia(u, "Sebastian", "E2E koniec rundy");
  await karta.locator("a.go").click();
  await h.odpowiadajDoKonca(u, new Map([["pierwsze koniec→jeden", "jeden"], ["drugie koniec→dwa", "dwa"]]));
  const tytul = await u.locator("#endTitle").innerText();
  const url = u.url();
  await u.reload();
  await expect(u.locator("#scrEnd")).toBeVisible();
  await expect(u.locator("#endTitle")).toHaveText(tytul);
  await expect(u.locator("#scrPlay")).toBeHidden();
  await expect(u.locator("#testBtn")).toBeVisible();                 // cały materiał poznany → przycisk testu zostaje
  await u.reload();                                                    // drugie odświeżenie — dalej koniec
  await expect(u.locator("#scrEnd")).toBeVisible();
  await u.locator("#againBtn").click();                                // dopiero kliknięcie zaczyna nową rundę
  await expect(u.locator("#scrPlay")).toBeVisible();
  await expect(u.locator("#scrEnd")).toBeHidden();
  // nowe wejście (nie odświeżenie) po końcu → od razu runda
  await h.odpowiadajDoKonca(u, new Map([["pierwsze koniec→jeden", "jeden"], ["drugie koniec→dwa", "dwa"]]));
  await u.goto(url);
  await expect(u.locator("#scrPlay")).toBeVisible();
});
