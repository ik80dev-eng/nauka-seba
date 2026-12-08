// R-58: wyłapuje nieznane nazwy (np. funkcję usuniętą przy przenoszeniu do modułu) w skryptach <script type="module">
// stron serwera. Zwykłe sprawdzanie typów (jsconfig.json) obejmuje tylko pliki .js, a te skrypty siedzą w HTML.
const fs = require("fs"), path = require("path"), os = require("os"), ts = require("typescript");
const ROOT = path.resolve(__dirname, "..");
const STRONY = ["index.html", "apps/cwicz/index.html", "apps/scratch/index.html", "server/src/main/resources/static/admin/index.html"];
const tmp = fs.mkdtempSync(path.join(os.tmpdir(), "nazwy-"));
let bledy = 0;
for (const s of STRONY) {
  const html = fs.readFileSync(path.join(ROOT, s), "utf8");
  const m = html.match(/<script type="module">([\s\S]*?)<\/script>/);
  if (!m) continue;
  const importy = [...m[1].matchAll(/import \{([^}]*)\} from/g)].flatMap(x => x[1].split(",").map(n => n.trim()));
  const kod = m[1].replace(/^import .*$/gm, "");
  const plik = path.join(tmp, s.replace(/[\/.]/g, "_") + ".js");
  fs.writeFileSync(plik, "export {};\n" + importy.map(n => `/** @type {any} */ var ${n};\n`).join("") + kod);
  const prog = ts.createProgram([plik], { allowJs: true, checkJs: true, noEmit: true, target: ts.ScriptTarget.ES2022,
    module: ts.ModuleKind.ES2022, lib: ["lib.es2022.d.ts", "lib.dom.d.ts", "lib.dom.iterable.d.ts"] });
  for (const d of ts.getPreEmitDiagnostics(prog)) {
    if (d.code !== 2304 && d.code !== 2552) continue;   // „Cannot find name”
    const { line } = d.file.getLineAndCharacterOfPosition(d.start);
    console.error(`${s}: linia skryptu ${line - importy.length}: ${ts.flattenDiagnosticMessageText(d.messageText, " ")}`);
    bledy++;
  }
}
if (bledy) { console.error(`Nieznane nazwy: ${bledy}`); process.exit(1); }
console.log("Nazwy w skryptach stron: OK");
