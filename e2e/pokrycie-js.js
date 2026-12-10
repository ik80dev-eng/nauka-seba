// Pokrycie kodu JavaScript w testach end-to-end (V8 → raport monocart).
// Adresy z serwera mapowane na pliki w repozytorium, żeby raport wskazywał prawdziwe pliki.
const path = require("path");
const MCR = require("monocart-coverage-reports");

const OUT = path.join(__dirname, "pokrycie-js");
const opcje = {
  name: "Pokrycie JavaScript (testy end-to-end)",
  outputDir: OUT,
  reports: ["json-summary", "lcovonly", "console-summary", ["v8", { outputFile: "index.html" }]],
  // tylko nasz kod: aplikacje, panel rodzica, strona startowa; bez bibliotek z vendor/
  entryFilter: e => /\/(apps\/|admin\/|index\.html|$)/.test(new URL(e.url).pathname) && !e.url.includes("/vendor/") && !e.url.includes("/obrazy/"),
  sourcePath: (p, info) => {
    const u = info && info.url ? new URL(info.url) : null;
    let f = u ? decodeURIComponent(u.pathname) : p;
    if (f.endsWith("/")) f += "index.html";
    f = f.replace(/^\//, "");
    if (u && u.protocol === "file:") f = f.replace(/^.*?(?=apps\/)/, "");   // aplikacja otwarta z pliku (R-16)
    if (f.startsWith("admin/")) f = "server/src/main/resources/static/" + f;
    return f;
  },
  cleanCache: false,
};

const mcr = () => MCR(opcje);

/** Dopisuje wynik z jednej strony (lista z page.coverage.stopJSCoverage). */
async function zbierz(lista) {
  if (lista && lista.length) await mcr().add(lista);
}

module.exports = { zbierz, mcr, OUT, opcje };
