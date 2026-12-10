// Aplikacja „Angielski do skutku” (E1, działa bez serwera, postęp w przeglądarce).
const path = require("path");
const { test, expect } = require("./fixtury");

const APP = "/apps/angielski/";

/** Otwiera aplikację z czystą pamięcią przeglądarki. */
async function otworz(page, url = APP) {
  await page.goto(url);
  await page.evaluate(() => localStorage.clear());
  await page.reload();
  await expect(page.locator("#setList .set").first()).toBeVisible();
}

/** Ustawienia: ile razy z rzędu, rodzaj zadań, czytanie na głos. */
async function ustaw(page, { need, mode, speak }) {
  await page.click("#setBtn");
  if (need) await page.locator("#need").evaluate((el, v) => { el.value = v; el.dispatchEvent(new Event("input", { bubbles: true })); }, String(need));
  if (mode) await page.selectOption("#mode", mode);
  if (speak != null) await page.selectOption("#speakMode", speak);
  await page.click("#setBtn");
}

/** Dodaje zestaw w edytorze (R-01). */
async function dodajZestaw(page, nazwa, tekst, odwrotnie = false) {
  await page.click("#newBtn");
  await page.fill("#edName", nazwa);
  await page.fill("#edText", tekst);
  if (odwrotnie) await page.check("#edRev");
  await page.click("#edSave");
  await expect(page.locator("#scrHome")).toBeVisible();
}

const zestaw = (page, nazwa) => page.locator("#setList .set", { has: page.locator("b", { hasText: nazwa }) });

/** Czeka na nowe pytanie i zwraca jego treść (null = koniec rundy). */
async function pytanie(page) {
  // nowe pytanie = pusty komunikat pod pytaniem
  await expect(page.locator("#scrPlay:not(.hide) #msg:empty, #scrRes:not(.hide)").first()).toBeAttached();
  if (await page.locator("#scrRes").isVisible()) return null;
  return (await page.locator("#q").innerText()).trim();
}

/** Wpisuje odpowiedź i czeka, aż aplikacja ją oceni. */
async function wpisz(page, v) {
  await page.fill("#ans", v);
  await page.press("#ans", "Enter");
}

/** Odpowiada dobrze, aż do ekranu wyniku. */
async function doKonca(page, odp) {
  for (let i = 0; i < 60; i++) {
    const q = await pytanie(page);
    if (q === null) return;
    if (await page.locator("#scrPlay .opt").first().isVisible()) await page.locator("#scrPlay .opt", { hasText: odp[q] }).first().click();
    else await wpisz(page, odp[q]);
    await expect(page.locator("#msg.ok")).toBeVisible();
  }
  throw new Error("Runda się nie skończyła");
}

const ZWIERZETA = "kot = cat\npies = dog";
const ODP = { kot: "cat", pies: "dog" };

test("[R-01][R-02][R-03][R-04] import zestawu: format linijki, podgląd z błędami, edycja i usunięcie", async ({ page }) => {
  await otworz(page);
  const przed = await page.locator("#setList .set").count();
  await page.click("#newBtn");
  await page.fill("#edName", "Sprawdzian");
  await page.fill("#edText", [
    "She ___ happy. = is | am, are ; ona jest szczęśliwa",
    "// komentarz",
    "kolor = colour / color",
    "bez znaku równości",
    "pies = dog",
  ].join("\n"));
  // R-03: podgląd przed zapisem — liczba pytań i linijki z błędem
  await expect(page.locator("#prevInfo")).toHaveText("3 pytań, 1 linijek do poprawy");
  await expect(page.locator("#prev .bad")).toHaveText("Linia 4: brak znaku „=” → bez znaku równości");
  // R-02: luka, błędne odpowiedzi do przycisków, podpowiedź, kilka dobrych odpowiedzi
  await expect(page.locator("#prev")).toContainText("She ___ happy. → is");
  await expect(page.locator("#prev")).toContainText("przyciski: is, am, are");
  await expect(page.locator("#prev")).toContainText("ona jest szczęśliwa");
  await expect(page.locator("#prev")).toContainText("kolor → colour / color");
  // odwrotnie: słówka bez luki dochodzą w drugą stronę
  await page.check("#edRev");
  await expect(page.locator("#prevInfo")).toHaveText("5 pytań, 1 linijek do poprawy");
  await page.uncheck("#edRev");
  await page.click("#edSave");
  // R-04: wiele zestawów
  await expect(page.locator("#setList .set")).toHaveCount(przed + 1);
  await expect(zestaw(page, "Sprawdzian")).toContainText("3 pytań · opanowane 0%");

  // pusty zestaw nie zapisuje się
  await page.click("#newBtn");
  await page.fill("#edText", "bez sensu");
  await page.click("#edSave");
  await expect(page.locator("#prevInfo")).toContainText("Dodaj przynajmniej jedno pytanie");
  await page.click("#edCancel");

  // edycja
  await zestaw(page, "Sprawdzian").getByRole("button", { name: "Edytuj" }).click();
  await expect(page.locator("#edTitle")).toHaveText("Edytuj zestaw");
  await page.fill("#edName", "Sprawdzian 2");
  await page.click("#edSave");
  await expect(zestaw(page, "Sprawdzian 2")).toBeVisible();

  // usunięcie wymaga dwóch kliknięć
  await zestaw(page, "Sprawdzian 2").getByRole("button", { name: "Edytuj" }).click();
  await page.click("#edDel");
  await expect(page.locator("#edDel")).toHaveText("Na pewno? Kliknij jeszcze raz");
  await page.click("#edDel");
  await expect(page.locator("#setList .set")).toHaveCount(przed);
});

test("[R-06][R-07][R-08][R-09][R-12][R-14][R-19] runda do skutku: seria, błąd zeruje, poprawka, klocki i podsumowanie", async ({ page }) => {
  await otworz(page);
  await ustaw(page, { need: 2, mode: "type", speak: "0" });
  await dodajZestaw(page, "Zoo", ZWIERZETA);
  await zestaw(page, "Zoo").getByRole("button", { name: "Ćwicz" }).click();

  // R-12: widoczny postęp
  await expect(page.locator("#progTxt")).toHaveText("Opanowane: 0 z 2");
  const q1 = await pytanie(page);
  await expect(page.locator("#lvlTxt")).toContainText("(0/5)");

  // R-08: błąd → trzeba samemu wpisać dobrą odpowiedź
  await wpisz(page, "zła");
  await expect(page.locator("#msg.bad")).toContainText(`Poprawnie: ${ODP[q1]}`);
  await expect(page.locator("#errTxt")).toHaveText("Pomyłki: 1");
  await expect(page.locator("#ans")).toHaveAttribute("placeholder", ODP[q1]);
  await wpisz(page, "dalej zła");
  await expect(page.locator("#msg.bad")).toBeVisible();   // nadal trzeba poprawić
  await wpisz(page, ODP[q1]);
  await expect(page.locator("#msg.ok")).toHaveText("Teraz dobrze! To pytanie wróci za chwilę.");

  // R-06, R-07, R-19: dobra odpowiedź +1 poziom i kropka serii; błąd zeruje serię i obniża poziom
  const q2 = await pytanie(page);
  expect(q2).not.toBe(q1);   // błędne pytanie wraca po innych
  await wpisz(page, ODP[q2]);
  await expect(page.locator("#msg.ok")).toContainText("(1/2)");
  await expect(page.locator("#lvlTxt")).toContainText("(1/5)");
  await expect(page.locator("#dots i.on")).toHaveCount(1);

  const q3 = await pytanie(page);
  expect(q3).toBe(q1);
  await wpisz(page, ODP[q3]);
  await expect(page.locator("#msg.ok")).toContainText("(1/2)");

  await pytanie(page);
  await wpisz(page, ODP[q2]);
  // R-06: zaliczone dopiero po 2 dobrych z rzędu → klocek
  await expect(page.locator("#msg.ok")).toContainText("Zaliczone! Nowy klocek");
  await expect(page.locator("#tower .brick")).toHaveCount(1);
  await expect(page.locator("#progTxt")).toHaveText("Opanowane: 1 z 2");

  // R-09: runda trwa, dopóki wszystkie nie są zaliczone
  await doKonca(page, ODP);
  // R-14: podsumowanie
  await expect(page.locator("#resTitle")).toHaveText("Wszystko opanowane!");
  await expect(page.locator("#resInfo")).toContainText("2 pytań, każde zaliczone 2 razy z rzędu");
  await expect(page.locator("#resInfo")).toContainText("pomyłki: 1");
  await expect(page.locator("#hard")).toContainText(`pomyłki: 1`);

  // drugi raz bez błędu → rekord zestawu
  await page.click("#againBtn");
  await doKonca(page, ODP);
  await expect(page.locator("#resTitle")).toHaveText("Bez ani jednej pomyłki!");
  await expect(page.locator("#hardInfo")).toHaveText("Nic! Wszystko za pierwszym razem.");
  await page.click("#homeBtn");
  await expect(zestaw(page, "Zoo")).toContainText("ukończony 2×");
});

test("[R-10] wybór z przycisków i wpisywanie; tryb mieszany: najpierw wybór, potem wpisywanie", async ({ page }) => {
  await otworz(page);
  await ustaw(page, { need: 2, mode: "mixed", speak: "0" });
  await dodajZestaw(page, "Luka", "I ___ happy. = am | is, are");
  await zestaw(page, "Luka").getByRole("button", { name: "Ćwicz" }).click();
  // pierwszy raz: przyciski (luka uzupełnia się po dobrej odpowiedzi)
  await expect(page.locator("#scrPlay .opt")).toHaveCount(3);
  await expect(page.locator("#typ")).toBeHidden();
  await page.locator("#scrPlay .opt", { hasText: "is" }).click();
  await expect(page.locator("#scrPlay .opt.bad")).toHaveText(/is/);
  await expect(page.locator("#scrPlay .opt.need")).toHaveText(/am/);
  await page.locator("#scrPlay .opt", { hasText: "am" }).click();   // poprawka
  // po pomyłce seria = 0 → znowu przyciski; klawisz 1–3 wybiera odpowiedź
  await expect(page.locator("#scrPlay .opt:not(.ok):not(.bad):not(.need)")).toHaveCount(3);
  const nr = await page.locator("#scrPlay .opt").evaluateAll(bs => bs.findIndex(b => b.dataset.v === "am") + 1);
  await page.keyboard.press(String(nr));
  await expect(page.locator("#gap.ok")).toHaveText("am");
  // seria 1 → wpisywanie
  await expect(page.locator("#ans:visible")).toBeVisible();
  await expect(page.locator("#opts")).toBeHidden();
  await wpisz(page, "AM.");   // wielkość liter i kropka na końcu bez znaczenia
  await expect(page.locator("#scrRes")).toBeVisible();

  // tylko przyciski
  await page.click("#homeBtn");
  await ustaw(page, { mode: "choice" });
  await zestaw(page, "Luka").getByRole("button", { name: "Ćwicz" }).click();
  await expect(page.locator("#scrPlay .opt")).toHaveCount(3);
  await page.locator("#scrPlay .opt", { hasText: "am" }).click();
  await expect(page.locator("#scrPlay .opt:not(.ok)")).toHaveCount(3);
  await expect(page.locator("#typ")).toBeHidden();
});

test("[R-13] przerwa bez utraty postępu, także po zamknięciu strony", async ({ page }) => {
  await otworz(page);
  await ustaw(page, { need: 2, mode: "type", speak: "0" });
  await dodajZestaw(page, "Zoo", ZWIERZETA);
  await zestaw(page, "Zoo").getByRole("button", { name: "Ćwicz" }).click();
  const q = await pytanie(page);
  await wpisz(page, ODP[q]);
  await expect(page.locator("#msg.ok")).toBeVisible();
  await page.click("#pauseBtn");
  await expect(page.locator("#resumeTxt")).toHaveText("Przerwa: „Zoo”, zostało 2 z 2.");
  await page.reload();
  await expect(page.locator("#resume")).toBeVisible();
  await page.click("#resumeBtn");
  await expect(page.locator("#progTxt")).toHaveText("Opanowane: 0 z 2");
  // seria pytania zostaje: po jeszcze jednej dobrej odpowiedzi jest zaliczone
  for (let i = 0; i < 4; i++) {
    const p = await pytanie(page);
    await wpisz(page, ODP[p]);
    await expect(page.locator("#msg.ok")).toBeVisible();
    if (p === q) break;
  }
  await expect(page.locator("#tower .brick")).toHaveCount(1);
  // porzucenie przerwy
  await page.click("#pauseBtn");
  await page.click("#dropBtn");
  await expect(page.locator("#resume")).toBeHidden();
});

test("[R-17][R-21][R-22] powtórka następnego dnia, ekran postępów i trening tylko błędów", async ({ page }) => {
  await page.clock.setFixedTime(new Date("2026-12-01T10:00:00"));
  await otworz(page);
  await ustaw(page, { need: 2, mode: "type", speak: "0" });
  await dodajZestaw(page, "Zoo", ZWIERZETA);
  await zestaw(page, "Zoo").getByRole("button", { name: "Ćwicz" }).click();
  const q = await pytanie(page);
  await wpisz(page, "zła");
  await expect(page.locator("#msg.bad")).toBeVisible();
  await wpisz(page, ODP[q]);
  await doKonca(page, ODP);
  await page.click("#homeBtn");
  // ten sam dzień: bez powtórki
  await expect(page.locator("#review")).toBeHidden();

  // R-22: ekran postępów
  await zestaw(page, "Zoo").getByRole("button", { name: "Postęp" }).click();
  // po rundzie z serią 2 oba pytania mają poziom 2 (dobra +1, błąd −2) → jeszcze nieopanowane
  await expect(page.locator("#pgPct")).toHaveText("0%");
  await expect(page.locator("#pgInfo")).toHaveText("opanowane: 0 z 2 pytań (poziom 3–5) · ćwiczone: 2");
  await expect(page.locator("#pgLevels .lv").nth(2).locator("em")).toHaveText("2");
  await expect(page.locator("#pgWeak")).toContainText(`${q} = ${ODP[q]}`);
  await expect(page.locator("#pgWeak")).toContainText("✗1");
  await expect(page.locator("#pgErr")).toHaveText("Trenuj tylko błędy (1)");

  // R-21: tylko błędy
  await page.click("#pgErr");
  await expect(page.locator("#progTxt")).toHaveText("Opanowane: 0 z 1");
  expect(await pytanie(page)).toBe(q);
  await page.click("#pauseBtn");
  await page.click("#dropBtn");
  await expect(zestaw(page, "Zoo").getByRole("button", { name: "Błędy (1)" })).toBeEnabled();

  // R-17: następnego dnia propozycja powtórki
  await page.clock.setFixedTime(new Date("2026-12-02T10:00:00"));
  await page.reload();
  await expect(page.locator("#reviewTxt")).toHaveText("Powtórka dnia: 1 pytanie, które wcześniej sprawiały kłopot.");
  await page.click("#reviewBtn");
  await expect(page.locator("#progTxt")).toHaveText("Opanowane: 0 z 1");
  expect(await pytanie(page)).toBe(q);

  // wyzerowanie postępu zestawu (dwa kliknięcia)
  await page.click("#pauseBtn");
  await page.click("#dropBtn");
  await zestaw(page, "Zoo").getByRole("button", { name: "Postęp" }).click();
  await page.click("#pgReset");
  await page.click("#pgReset");
  await expect(page.locator("#pgPct")).toHaveText("0%");
  await expect(page.locator("#pgWeakInfo")).toHaveText("Jeszcze nic nie ćwiczone.");
  await page.click("#pgBack");
});

test("[R-20] słabsze pytania pojawiają się częściej", async ({ page }) => {
  await otworz(page);
  await ustaw(page, { mode: "type", speak: "0" });
  await dodajZestaw(page, "Trzy", "jeden = one\ndwa = two\ntrzy = three");
  // poziomy: „jeden” 0, pozostałe 5 (waga 6 : 1 : 1)
  await page.evaluate(() => {
    const k = "angielski-do-skutku-v1", s = JSON.parse(localStorage.getItem(k));
    const id = s.sets.find(x => x.name === "Trzy").id;
    s.lv[id] = { "dwa→two": { l: 5, ok: 5, bad: 0, seen: "", err: "" }, "trzy→three": { l: 5, ok: 5, bad: 0, seen: "", err: "" } };
    localStorage.setItem(k, JSON.stringify(s));
  });
  await page.reload();
  let slabe = 0;
  const N = 30;
  for (let i = 0; i < N; i++) {
    await zestaw(page, "Trzy").getByRole("button", { name: "Ćwicz" }).click();
    if ((await pytanie(page)) === "jeden") slabe++;
    await page.click("#pauseBtn");
    await page.click("#dropBtn");
  }
  // oczekiwane 75% (6 z 8); równo losowane dałoby 33%
  expect(slabe).toBeGreaterThan(N * 0.5);
});

test("[R-15] poprawna odpowiedź czytana na głos; rodzic wybiera głos (najlepsze ze ★)", async ({ page }) => {
  await page.addInitScript(() => {
    window.__mowa = [];
    const glosy = [{ name: "Basic English", lang: "en-US" }, { name: "Google UK English Female", lang: "en-GB" }, { name: "Polski", lang: "pl-PL" }];
    window.SpeechSynthesisUtterance = function (t) { this.text = t; };
    Object.defineProperty(window, "speechSynthesis", { value: {
      getVoices: () => glosy, cancel() {}, speak(u) { window.__mowa.push({ text: u.text, voice: u.voice && u.voice.name }); }, onvoiceschanged: null } });
  });
  await otworz(page);
  await page.click("#setBtn");
  await expect(page.locator("#voiceSel option")).toHaveText(["★ Google UK English Female", "Basic English"]);
  await page.selectOption("#voiceSel", "Basic English");
  await page.click("#vtest");
  expect(await page.evaluate(() => window.__mowa.at(-1))).toEqual({ text: "She watches TV, and he plays football.", voice: "Basic English" });
  await page.click("#setBtn");
  await ustaw(page, { need: 2, mode: "type", speak: "1" });
  await dodajZestaw(page, "Luka", "I ___ happy. = am");
  await zestaw(page, "Luka").getByRole("button", { name: "Ćwicz" }).click();
  await pytanie(page);
  await wpisz(page, "am");
  await expect(page.locator("#msg.ok")).toBeVisible();
  expect(await page.evaluate(() => window.__mowa.at(-1).text)).toBe("I am happy.");
  // „Nie czytaj”
  await page.click("#pauseBtn");
  await ustaw(page, { speak: "0" });
  const ile = await page.evaluate(() => window.__mowa.length);
  await page.click("#resumeBtn");
  await pytanie(page);
  await wpisz(page, "am");
  await expect(page.locator("#scrRes")).toBeVisible();
  expect(await page.evaluate(() => window.__mowa.length)).toBe(ile);
  // dźwięk włącz/wyłącz
  await page.click("#homeBtn");
  await page.click("#sndBtn");
  await expect(page.locator("#sndBtn")).toHaveText("🔇 Cisza");
});

test("[R-16] działa z pliku, bez internetu, postęp zostaje po ponownym otwarciu", async ({ page, context }) => {
  const plik = "file://" + path.resolve(__dirname, "../../apps/angielski/index.html");
  await context.setOffline(true);
  await page.goto(plik);
  await page.evaluate(() => localStorage.clear());
  await page.reload();
  await ustaw(page, { need: 2, mode: "type", speak: "0" });
  await dodajZestaw(page, "Zoo", ZWIERZETA);
  await zestaw(page, "Zoo").getByRole("button", { name: "Ćwicz" }).click();
  await doKonca(page, ODP);
  await page.reload();
  await expect(zestaw(page, "Zoo")).toContainText("ukończony 1×");
  await expect(zestaw(page, "Zoo")).toContainText("opanowane 0%");
  await context.setOffline(false);
});
