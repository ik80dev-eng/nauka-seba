// Wspólne kroki testów end-to-end (R-57).
const { expect } = require("@playwright/test");

const ADMIN = { user: process.env.ADMIN_USERNAME || "rodzic", pass: process.env.ADMIN_PASSWORD || "ci-haslo-123" };

/** Loguje rodzica i otwiera panel. */
async function zalogujRodzica(page) {
  await page.goto("/admin");
  await page.fill("#username", ADMIN.user);
  await page.fill("#password", ADMIN.pass);
  await page.locator("button[type=submit]").click();
  await expect(page).toHaveURL(/\/admin/);
  await expect(page.locator("#gArea option").first()).toBeAttached();
}

/** Suwak (input type=range): Playwright nie umie go „wypełnić”, więc ustawiamy wartość jak przeciągnięcie. */
async function suwak(page, sel, v) {
  await page.locator(sel).evaluate((el, v) => {
    el.value = v;
    el.dispatchEvent(new Event("input", { bubbles: true }));
    el.dispatchEvent(new Event("change", { bubbles: true }));
  }, String(v));
}

/**
 * Ustawia cel w panelu rodzica tak, jak robi to rodzic: suwaki, przełączniki, przycisk „Ustaw cel”.
 * o: { nazwa, obszar, zestawy[], pytan, powtorek, nauka, test, wielkieLitery, polskieLitery, literowka,
 *      kolejnosc (kolejno|mieszane|losowo), runda, testPytan, kolejnoscTestu (kolejno|losowo), wymowa (liczba prób), testOdRazu,
 *      dzwieki (false = wyłączone) }
 */
async function ustawCel(page, o) {
  await page.selectOption("#gArea", o.obszar);
  for (const z of o.zestawy) await page.check(`#gSets input[value="${z}"]`);
  if (o.pytan) await suwak(page, "#gPool", o.pytan);
  if (o.powtorek) await suwak(page, "#gNeed", o.powtorek);
  if (o.nauka) await page.check(`input[name=gAnsLearn][value=${o.nauka}]`);
  if (o.test) await page.check(`input[name=gAnsTest][value=${o.test}]`);
  if (o.wielkieLitery === false) await page.uncheck("#mCase");
  if (o.polskieLitery === false) await page.uncheck("#mPolish");
  if (o.literowka) await page.check("#mTypo");
  if (o.kolejnosc) await page.check(`input[name=gOrder][value=${o.kolejnosc}]`);
  if (o.runda) await suwak(page, "#gRound", o.runda);
  if (o.testPytan) await suwak(page, "#gTestLen", o.testPytan);
  if (o.kolejnoscTestu) await page.check(`input[name=gTestOrder][value=${o.kolejnoscTestu}]`);
  if (o.dzwieki === false) await page.uncheck("#gSounds");
  if (o.wymowa) { await page.check("#gSayOn"); await suwak(page, "#gSay", o.wymowa); }
  if (o.testOdRazu) await page.uncheck("#gLearnFirst");
  await page.fill("#gName", o.nazwa);
  await page.click("#gSave");
  await expect(page.locator("#gMsg")).toHaveText("Cel ustawiony");
}

/** Świeży formularz celu w panelu (po zapisie formularz zostaje z poprzednimi zaznaczeniami). */
async function nowyFormularz(page) {
  await page.reload();
  await expect(page.locator("#gArea option").first()).toBeAttached();
}

/** Ekran startowy ucznia; przy pierwszym wejściu podaje imię. Zwraca kartę celu o tej nazwie. */
async function startUcznia(page, imie, cel) {
  await page.goto("/");
  const imieIn = page.locator("#nameIn");
  const karta = page.locator("section.goal", { has: page.locator("h3", { hasText: cel }) });
  await expect(page.locator("#nameIn:visible").or(karta).first()).toBeVisible();
  if (await imieIn.isVisible()) {
    await imieIn.fill(imie);
    await imieIn.press("Enter");
  }
  await expect(karta).toBeVisible();
  return karta;
}

/** Odpowiedzi do pytań celu z serwera: "zestaw|klucz" → pierwsza dobra odpowiedź. */
async function odpowiedzi(page, goalId) {
  const r = await page.request.get(`/api/goals/${goalId}/items`);
  expect(r.ok()).toBeTruthy();
  return new Map((await r.json()).map(it => [it.setId + "|" + it.key, it.answers[0]]));
}

const goalIdZ = href => new URL(href, "http://x").searchParams.get("goal");

/** Przechodzi przez „Poznaj” i odpowiada (wpisując) aż do ekranu końcowego. zmien: jak przerobić dobrą odpowiedź. */
async function odpowiadajDoKonca(page, ans, zmien = a => a) {
  for (let n = 0; n < 200; n++) {
    const intro = page.locator("#introNext"), wpisz = page.locator("#typeIn"), koniec = page.locator("#scrEnd");
    await expect(page.locator("#introNext:visible, #typeIn:enabled:visible, #scrEnd:visible").first()).toBeVisible();
    if (await koniec.isVisible()) return;
    if (await intro.isVisible()) { await intro.click(); continue; }
    const key = await page.locator("#quiz").getAttribute("data-item");
    expect(ans.has(key), `nieznane pytanie ${key}`).toBeTruthy();
    await wpisz.fill(zmien(ans.get(key)));
    await wpisz.press("Enter");
    await page.locator("#nextBtn").click();
  }
  throw new Error("Ćwiczenie się nie skończyło");
}

/** Zapytanie rodzica do API z tokenem CSRF (np. sprzątanie po teście). */
async function apiRodzica(page, method, url, data) {
  const csrf = (await page.context().cookies()).find(c => c.name === "XSRF-TOKEN");
  return page.request.fetch(url, { method, data, headers: { "X-XSRF-TOKEN": csrf ? decodeURIComponent(csrf.value) : "" } });
}

/** Własny zestaw testu (świeże pytania, których żaden wcześniejszy test nie „poznał”); potem świeży formularz celu. */
async function nowyZestaw(page, id, tekst, topicId = "slowka") {
  const r = await apiRodzica(page, "PUT", "/api/sets/" + id, { topicId, name: id, reverse: false, text: tekst });
  expect(r.ok(), await r.text()).toBeTruthy();
  await nowyFormularz(page);
}

/** Dźwięk w przeglądarce na niby: window.__tony — częstotliwości zagranych tonów (dobra 660, 880; zła 300, 220). */
const dzwiekiNaNiby = () => {
  window.__tony = [];
  window.AudioContext = window.webkitAudioContext = class {
    constructor() { this.currentTime = 0; this.destination = {}; }
    createOscillator() { return { type: "", frequency: { set value(v) { window.__tony.push(v); } }, connect() {}, start() {}, stop() {} }; }
    createGain() { return { gain: { setValueAtTime() {}, exponentialRampToValueAtTime() {} }, connect() {} }; }
  };
};

/** Mowa w przeglądarce na niby: lektor kończy od razu, rozpoznawanie „słyszy” według planu
 *  window.__plan (kolejne próby: "dobrze" | "zle" | "cisza" | "err:<kod błędu>"; domyślnie "dobrze"). */
const mowaNaNiby = () => {
  window.__plan = JSON.parse(sessionStorage.getItem("__plan") || "[]"); window.__proby = []; window.__lektor = [];
  window.SpeechSynthesisUtterance = function (t) { this.text = t; };
  Object.defineProperty(window, "speechSynthesis", { value: {
    getVoices: () => [{ name: "Google UK English Female", lang: "en-GB" }], cancel() {},
    speak(u) { window.__lektor.push(u.text); setTimeout(() => u.onend && u.onend(), 20); }, onvoiceschanged: null } });
  class SR {
    start() {
      const cel = [...document.querySelectorAll(".fb")].map(e => e.textContent).find(t => t.startsWith("Powiedz po angielsku: "));
      const co = window.__plan.shift() || "dobrze";
      sessionStorage.setItem("__plan", JSON.stringify(window.__plan));
      window.__proby.push(co);
      this.t = setTimeout(() => {
        if (co.startsWith("err:")) { this.onerror({ error: co.slice(4) }); this.onend(); return; }   // np. err:not-allowed
        if (co !== "cisza") this.onresult({ results: [[{ transcript: co === "dobrze" ? (cel || "").slice(22) : "banana split" }]] });
        this.onend();
      }, 60);
    }
    abort() { clearTimeout(this.t); if (this.onerror) this.onerror({ error: "aborted" }); if (this.onend) this.onend(); }
  }
  window.SpeechRecognition = SR; window.webkitSpeechRecognition = SR;
};

module.exports = { suwak, dzwiekiNaNiby, nowyZestaw, nowyFormularz, apiRodzica, mowaNaNiby, zalogujRodzica, ustawCel, startUcznia, odpowiedzi, goalIdZ, odpowiadajDoKonca };
