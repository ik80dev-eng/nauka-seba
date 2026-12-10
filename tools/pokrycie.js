#!/usr/bin/env node
// Pokrycie testami: wymagania (R-nn) i kod (Java — JaCoCo, JavaScript — testy end-to-end).
// Wymaganie jest pokryte, gdy ma co najmniej jeden test, który przeszedł, z jego numerem w nazwie:
//   Java: @DisplayName("[R-66] …"), Playwright: test("[R-66] …").
// Użycie: node tools/pokrycie.js [--readme README.md] [--summary plik.md] [--katalog DIR] [--niepokryte] [--sprawdz 100]
//   katalogi z wynikami (domyślnie jak po `mvn verify` i `npx playwright test`):
//   --surefire server/target/surefire-reports --jacoco server/target/site/jacoco/jacoco.csv
//   --e2e e2e/wyniki-e2e.json --js e2e/pokrycie-js/coverage-summary.json
// Bez wyników któregoś rodzaju testów dana kolumna jest pusta (np. lokalnie bez Dockera).
const fs = require("fs");
const path = require("path");

const ROOT = path.resolve(__dirname, "..");
const arg = (n, d) => { const i = process.argv.indexOf("--" + n); return i > 0 ? process.argv[i + 1] : d; };
const P = {
  wymagania: path.join(ROOT, "WYMAGANIA.md"),
  surefire: path.resolve(arg("surefire", path.join(ROOT, "server/target/surefire-reports"))),
  jacoco: path.resolve(arg("jacoco", path.join(ROOT, "server/target/site/jacoco/jacoco.csv"))),
  e2e: path.resolve(arg("e2e", path.join(ROOT, "e2e/wyniki-e2e.json"))),
  js: path.resolve(arg("js", path.join(ROOT, "e2e/pokrycie-js/coverage-summary.json"))),
};
const czytaj = f => { try { return fs.readFileSync(f, "utf8"); } catch (e) { return null; } };
const ids = s => [...new Set((s.match(/R-\d{2,}/g) || []))];

/* ---------- wymagania ---------- */
function wymagania() {
  const md = czytaj(P.wymagania);
  const out = [];
  for (const m of md.matchAll(/^\| \[(R-\d+)\]\(#r-\d+\) \| ([^|]+) \| ([^|]+) \| ([^|]+) \| ([^|]+) \| ([^|]+) \|$/gm)) {
    const [, id, obszar, nazwa, prio, etap, status] = m.map(x => x && x.trim());
    const od = md.indexOf(`### ${id}\n`), sekcja = od < 0 ? "" : md.slice(od, md.indexOf("\n### ", od + 5) >>> 0);
    // wdrożone = zrobione / w toku albo w historii jest „w toku” (praca zaczęta, status w tabeli nie nadąża)
    const wdrozone = status === "zrobione" || status === "w toku" || /^- \d{4}-\d{2}-\d{2}: w toku/m.test(sekcja);
    out.push({ id, obszar, nazwa, prio, etap, status, wdrozone: wdrozone && status !== "wyłączone" });
  }
  return out;
}

/* ---------- wyniki testów ---------- */
/** [{ nazwa, rodzaj: "java"|"e2e", ok }] */
function testy() {
  const out = [];
  let java = false, e2e = false;
  if (fs.existsSync(P.surefire)) {
    for (const f of fs.readdirSync(P.surefire).filter(f => /^TEST-.*\.xml$/.test(f))) {
      java = true;
      const xml = fs.readFileSync(path.join(P.surefire, f), "utf8");
      for (const m of xml.matchAll(/<testcase\b([^>]*?)(\/>|>([\s\S]*?)<\/testcase>)/g)) {
        const name = (m[1].match(/\bname="([^"]*)"/) || [])[1] || "";
        const body = m[3] || "";
        out.push({ nazwa: dekoduj(name), rodzaj: "java", ok: !/<(failure|error|skipped)\b/.test(body) });
      }
    }
  }
  const raport = czytaj(P.e2e);
  if (raport) {
    e2e = true;
    const chodz = (s, pref) => {
      for (const sp of s.specs || []) {
        const res = (sp.tests || []).flatMap(t => t.results || []);
        out.push({ nazwa: [...pref, sp.title].join(" › "), rodzaj: "e2e", ok: sp.ok && res.length > 0 && res.every(r => r.status === "passed") });
      }
      for (const c of s.suites || []) chodz(c, [...pref, c.title]);
    };
    for (const s of JSON.parse(raport).suites || []) chodz(s, []);
  }
  return { lista: out, java, e2e };
}
const dekoduj = s => s.replace(/&quot;/g, '"').replace(/&apos;/g, "'").replace(/&lt;/g, "<").replace(/&gt;/g, ">").replace(/&amp;/g, "&");

/* ---------- pokrycie kodu ---------- */
function java() {
  const csv = czytaj(P.jacoco);
  if (!csv) return null;
  const pakiety = new Map();
  for (const l of csv.trim().split("\n").slice(1)) {
    const c = l.split(",");
    const p = c[1].replace(/^pl\.nauka\.?/, "") || "(główny)";
    const x = pakiety.get(p) || { linie: [0, 0], galezie: [0, 0] };
    x.linie[0] += +c[8]; x.linie[1] += +c[7] + +c[8];
    x.galezie[0] += +c[6]; x.galezie[1] += +c[5] + +c[6];
    pakiety.set(p, x);
  }
  return pakiety;
}
function js() {
  const s = czytaj(P.js);
  if (!s) return null;
  const d = JSON.parse(s), pliki = new Map();
  for (const [f, v] of Object.entries(d)) if (f !== "total") pliki.set(f, { linie: [v.lines.covered, v.lines.total], galezie: [v.branches.covered, v.branches.total] });
  // pliki aplikacji, których żaden test nie otworzył, liczą się jako 0%
  for (const f of plikiJs()) if (!pliki.has(f)) pliki.set(f, { linie: [0, liniiKodu(f)], galezie: [0, 0], brak: true });
  return pliki;
}
/** Nasz kod JS: aplikacje (index.html ze skryptem, moduły .js) i panel rodzica; bez bibliotek. */
function plikiJs() {
  const out = ["index.html"];
  const apps = path.join(ROOT, "apps");
  for (const a of fs.readdirSync(apps)) {
    const dir = path.join(apps, a);
    if (!fs.statSync(dir).isDirectory()) continue;
    for (const f of fs.readdirSync(dir)) if (/\.(js|html)$/.test(f)) out.push(`apps/${a}/${f}`);
  }
  const admin = "server/src/main/resources/static/admin";
  for (const f of fs.readdirSync(path.join(ROOT, admin))) if (/\.(js|html)$/.test(f)) out.push(`${admin}/${f}`);
  return out.filter(f => /<script|\.js$/.test(f.endsWith(".js") ? ".js" : czytaj(path.join(ROOT, f)) || ""));
}
/** Przybliżona liczba linii kodu w pliku (dla plików bez pokrycia): niepuste linie skryptu. */
function liniiKodu(f) {
  const s = czytaj(path.join(ROOT, f)) || "";
  const kod = f.endsWith(".js") ? s : [...s.matchAll(/<script(?![^>]*\bsrc=)[^>]*>([\s\S]*?)<\/script>/g)].map(m => m[1]).join("\n");
  return kod.split("\n").filter(l => l.trim() && !/^\s*(\/\/|\/?\*)/.test(l)).length;
}

/* ---------- niepokryte linie (do podsumowania w CI) ---------- */
const zakresy = ns => {
  const out = [];
  for (const n of ns.sort((a, b) => a - b)) {
    const z = out[out.length - 1];
    if (z && n === z[1] + 1) z[1] = n; else out.push([n, n]);
  }
  return out.map(([a, b]) => a === b ? `${a}` : `${a}–${b}`).join(", ");
};
function niepokryte() {
  const out = [];
  const lcov = czytaj(path.join(path.dirname(P.js), "lcov.info"));
  if (lcov) for (const blok of lcov.split("end_of_record")) {
    const sf = (blok.match(/^SF:(.*)$/m) || [])[1];
    const ns = [...blok.matchAll(/^DA:(\d+),0$/gm)].map(m => +m[1]);
    if (sf && ns.length) out.push([sf, zakresy(ns)]);
  }
  const xml = czytaj(path.join(path.dirname(P.jacoco), "jacoco.xml"));
  if (xml) for (const pk of xml.matchAll(/<package name="([^"]+)">([\s\S]*?)<\/package>/g))
    for (const sf of pk[2].matchAll(/<sourcefile name="([^"]+)">([\s\S]*?)<\/sourcefile>/g)) {
      const ns = [...sf[2].matchAll(/<line nr="(\d+)" mi="(\d+)"/g)].filter(m => +m[2] > 0).map(m => +m[1]);
      if (ns.length) out.push([`server/src/main/java/${pk[1]}/${sf[1]}`, zakresy(ns)]);
    }
  return out;
}

/* ---------- raport ---------- */
const pct = ([a, b]) => b ? Math.round(1000 * a / b) / 10 : null;
const suma = m => [...m.values()].reduce((s, x) => [s[0] + x.linie[0], s[1] + x.linie[1]], [0, 0]);
const kolor = p => p == null ? "lightgrey" : p >= 90 ? "brightgreen" : p >= 75 ? "green" : p >= 60 ? "yellowgreen" : p >= 40 ? "orange" : "red";
const esc = s => encodeURIComponent(s.replace(/-/g, "--").replace(/_/g, "__"));
const odznaka = (label, p, tekst) => `![${label}: ${tekst}](https://img.shields.io/badge/${esc(label)}-${esc(tekst)}-${kolor(p)})`;
const fmt = p => p == null ? "—" : `${String(p).replace(".", ",")}%`;
const pasek = p => p == null ? "" : "🟩".repeat(Math.round(p / 10)) + "⬜".repeat(10 - Math.round(p / 10));

function raport() {
  const W = wymagania(), T = testy(), J = java(), S = js();
  const doTestu = W.filter(w => w.wdrozone);
  const wiersze = W.map(w => {
    const t = T.lista.filter(x => ids(x.nazwa).includes(w.id));
    const ok = t.filter(x => x.ok), zle = t.filter(x => !x.ok);
    return { ...w, java: ok.filter(x => x.rodzaj === "java").length, e2e: ok.filter(x => x.rodzaj === "e2e").length, zle: zle.length };
  });
  const pokryte = wiersze.filter(w => w.wdrozone && w.java + w.e2e > 0 && !w.zle);
  const pW = doTestu.length ? Math.round(1000 * pokryte.length / doTestu.length) / 10 : null;
  const pJ = J ? pct(suma(J)) : null, pS = S ? pct(suma(S)) : null;
  const razem = J && S ? pct([suma(J)[0] + suma(S)[0], suma(J)[1] + suma(S)[1]]) : null;
  const L = [];
  L.push(odznaka("wymagania z testami", pW, `${pokryte.length}/${doTestu.length} (${fmt(pW)})`) + " " +
    odznaka("kod Java", pJ, fmt(pJ)) + " " + odznaka("kod JavaScript", pS, fmt(pS)) + " " + odznaka("kod razem", razem, fmt(razem)));
  L.push("");
  L.push(`Cel: **100%** wymagań z testami i 100% kodu wykonanego w testach. Liczone automatycznie po każdej zmianie (GitHub Actions); ` +
    `wymaganie jest pokryte, gdy ma test, który przeszedł, z jego numerem w nazwie — \`@DisplayName("[R-66] …")\` w Javie, \`test("[R-66] …")\` w testach end-to-end. ` +
    `Liczą się wymagania wdrożone (status „zrobione” albo „w toku”, także gdy w historii jest „w toku”).`);
  L.push("");
  L.push("| Co | Pokrycie | |");
  L.push("|---|---|---|");
  L.push(`| Wymagania z testami | **${pokryte.length} z ${doTestu.length}** (${fmt(pW)}) | ${pasek(pW)} |`);
  L.push(`| Kod Java (serwer, testy JUnit) — linie | ${fmt(pJ)} | ${pasek(pJ)} |`);
  L.push(`| Kod JavaScript (aplikacje i panel, testy end-to-end) — linie | ${fmt(pS)} | ${pasek(pS)} |`);
  L.push("");

  // wymagania wg obszaru
  const obszary = new Map();
  for (const w of wiersze.filter(w => w.wdrozone)) {
    const o = obszary.get(w.obszar) || [0, 0];
    o[1]++; if (pokryte.includes(w)) o[0]++;
    obszary.set(w.obszar, o);
  }
  L.push("<details open><summary><b>Wymagania wg obszaru</b></summary>\n");
  L.push("| Obszar | Z testami | |");
  L.push("|---|---|---|");
  for (const [o, [a, b]] of [...obszary].sort((x, y) => pct(x[1]) - pct(y[1]) || x[0].localeCompare(y[0], "pl")))
    L.push(`| ${o} | ${a} z ${b} | ${pasek(pct([a, b]))} |`);
  L.push("\n</details>\n");

  L.push("<details><summary><b>Wszystkie wymagania i ich testy</b></summary>\n");
  L.push("| ID | Wymaganie | Status | Testy Java | Testy e2e | |");
  L.push("|---|---|---|---|---|---|");
  for (const w of wiersze) {
    const znak = !w.wdrozone ? "➖ nie wdrożone" : w.zle ? `❌ ${w.zle} nie przechodzi` : w.java + w.e2e ? "✅" : "⬜ brak testu";
    L.push(`| [${w.id}](WYMAGANIA.md#${w.id.toLowerCase()}) | ${w.nazwa} | ${w.status} | ${w.java || ""} | ${w.e2e || ""} | ${znak} |`);
  }
  L.push("\n</details>\n");

  if (J || S) {
    L.push("<details><summary><b>Pokrycie kodu wg części</b></summary>\n");
    L.push("| Część | Linie | Gałęzie | |");
    L.push("|---|---|---|---|");
    const wiersz = (n, x) => `| ${n}${x.brak ? " (żaden test jej nie otwiera)" : ""} | ${fmt(pct(x.linie))} (${x.linie[0]}/${x.linie[1]}) | ${fmt(pct(x.galezie))} | ${pasek(pct(x.linie))} |`;
    if (J) for (const [p, x] of [...J].sort((a, b) => pct(a[1].linie) - pct(b[1].linie))) L.push(wiersz(`Java \`${p}\``, x));
    if (S) for (const [f, x] of [...S].sort((a, b) => pct(a[1].linie) - pct(b[1].linie))) L.push(wiersz(`JS \`${f}\``, x));
    L.push("\n</details>");
  }
  const brakuje = wiersze.filter(w => w.wdrozone && !pokryte.includes(w));
  const odznaki = {
    wymagania: { label: "wymagania z testami", message: `${pokryte.length}/${doTestu.length} (${fmt(pW)})`, color: kolor(pW) },
    java: { label: "kod Java", message: fmt(pJ), color: kolor(pJ) },
    javascript: { label: "kod JavaScript", message: fmt(pS), color: kolor(pS) },
    razem: { label: "kod razem", message: fmt(razem), color: kolor(razem) },
  };
  return { md: L.join("\n"), pW, pJ, pS, brakuje, T, odznaki };
}

const r = raport();
const readme = arg("readme");
if (readme) {
  const f = path.resolve(readme), s = czytaj(f);
  const A = "<!-- pokrycie:start -->", B = "<!-- pokrycie:koniec -->";
  const blok = `${A}\n${r.md}\n${B}`;
  const nowy = s.includes(A) ? s.slice(0, s.indexOf(A)) + blok + s.slice(s.indexOf(B) + B.length) : s.trimEnd() + "\n\n## Pokrycie testami\n\n" + blok + "\n";
  fs.writeFileSync(f, nowy);
}
// --katalog DIR: pełny raport (POKRYCIE.md) i odznaki dla shields.io (DIR/odznaki/*.json) — gałąź „pokrycie” w CI
const katalog = arg("katalog");
if (katalog) {
  fs.mkdirSync(path.join(katalog, "odznaki"), { recursive: true });
  const n = niepokryte(), kiedy = new Date().toISOString().slice(0, 16).replace("T", " ");
  fs.writeFileSync(path.join(katalog, "POKRYCIE.md"), `# Pokrycie testami\n\nStan z ${kiedy} UTC, commit \`${(process.env.GITHUB_SHA || "lokalnie").slice(0, 7)}\` na main.\n\n` + r.md +
    (n.length ? "\n\n<details><summary><b>Niepokryte linie</b></summary>\n\n| Plik | Linie |\n|---|---|\n" + n.map(([f, z]) => `| \`${f}\` | ${z} |`).join("\n") + "\n\n</details>\n" : "\n"));
  for (const [k, v] of Object.entries(r.odznaki)) fs.writeFileSync(path.join(katalog, "odznaki", k + ".json"), JSON.stringify(Object.assign({ schemaVersion: 1 }, v)) + "\n");
}
const summary = arg("summary");
if (summary) {
  const n = niepokryte();
  fs.appendFileSync(summary, "## Pokrycie testami\n\n" + r.md + "\n" + (n.length ? "\n<details><summary><b>Niepokryte linie</b></summary>\n\n| Plik | Linie |\n|---|---|\n" +
    n.map(([f, z]) => `| \`${f}\` | ${z} |`).join("\n") + "\n\n</details>\n" : ""));
}
if (process.argv.includes("--niepokryte")) for (const [f, z] of niepokryte()) console.log(`NIEPOKRYTE ${f}: ${z}`);
if (!readme && !summary && !katalog) console.log(r.md);
console.error(`Wymagania z testami: ${fmt(r.pW)}, Java: ${fmt(r.pJ)}, JavaScript: ${fmt(r.pS)}` +
  (r.brakuje.length ? `\nBez testu: ${r.brakuje.map(w => w.id).join(", ")}` : ""));
const prog = arg("sprawdz");
if (prog && (r.pW == null || r.pW < +prog)) { console.error(`Pokrycie wymagań poniżej ${prog}%`); process.exit(1); }
