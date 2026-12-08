/*
 * Panel rodzica, zakładka „Samouczki” (R-61, R-65): kategorie, samouczki i ich pliki.
 * Komponenty Preact + htm bez budowania (R-59).
 */
import { html, render, useState, useEffect } from "/apps/wspolne/vendor/preact-htm.js";
import { stars, ile } from "/apps/wspolne/ui.js";
import { csrf } from "/apps/wspolne/api.js";

const RODZAJE = [
  { kind: "instrukcja", tytul: "📄 Instrukcja", accept: ".pdf,.png,.jpg,.jpeg,.webp,.gif,.mp4",
    opis: "PDF, obrazki (PNG, JPG) albo film MP4. Sebastian otworzy je w przeglądarce." },
  { kind: "start", tytul: "🐱 Projekt startowy", accept: ".sb3",
    opis: "Plik .sb3 ze Scratcha, od którego Sebastian zaczyna. Pobierze go jednym przyciskiem." },
  { kind: "rozwiazanie", tytul: "✅ Rozwiązanie", accept: ".sb3",
    opis: "Gotowy projekt .sb3. Sebastian go nie widzi (później: po zrobieniu samouczka, R-63)." }
];
const PLIKI = ["plik", "pliki", "plików"], SAMOUCZKI = ["samouczek", "samouczki", "samouczków"];
const rozmiar = b => b >= 1048576 ? (b / 1048576).toFixed(1).replace(".", ",") + " MB" : Math.max(1, Math.round(b / 1024)) + " KB";

/** Wgranie pliku z paskiem postępu (duże filmy idą na malinkę kilkadziesiąt sekund). */
function wgraj(tutorialId, kind, file, onProgress) {
  return new Promise((resolve, reject) => {
    const fd = new FormData();
    fd.append("kind", kind);
    fd.append("file", file);
    const x = new XMLHttpRequest();
    x.open("POST", `/api/samouczki/${tutorialId}/pliki`);
    x.setRequestHeader("X-XSRF-TOKEN", csrf());
    x.setRequestHeader("Accept", "application/json");
    x.upload.onprogress = e => e.lengthComputable && onProgress(Math.round(e.loaded * 100 / e.total));
    x.onload = () => {
      let d = null; try { d = JSON.parse(x.responseText); } catch (e) { /* np. 413 z nginx */ }
      if (x.status >= 200 && x.status < 300) resolve(d);
      else reject(new Error((d && (d.message || d.error)) || (x.status === 413 ? "Plik za duży dla serwera (nginx: client_max_body_size)" : "błąd " + x.status)));
    };
    x.onerror = () => reject(new Error("Brak połączenia z serwerem"));
    x.send(fd);
  });
}

/* ---------- pliki jednego rodzaju ---------- */
function Pliki({ t, r, api, odswiez }) {
  const [post, setPost] = useState(null), [err, setErr] = useState("");
  const lista = t.files.filter(f => f.kind === r.kind);
  async function wybrano(e) {
    const files = [...e.currentTarget.files]; e.currentTarget.value = "";
    setErr("");
    for (const f of files) {
      try { setPost(0); await wgraj(t.id, r.kind, f, setPost); }
      catch (x) { setErr(`${f.name}: ${x.message}`); }
    }
    setPost(null); odswiez();
  }
  async function usun(f) {
    if (!confirm(`Usunąć plik „${f.name}”?`)) return;
    try { await api("DELETE", `/api/samouczki/pliki/${f.id}`); odswiez(); } catch (x) { setErr(x.message); }
  }
  return html`<div class="tfiles">
    <h5>${r.tytul}</h5>
    ${lista.map(f => html`<div class="tfile">
      <a href=${f.url} target="_blank" rel="noopener">${f.name}</a> <span class="soft">${rozmiar(f.size)}</span>
      <button class="warn" title="Usuń plik" aria-label=${"Usuń " + f.name} onClick=${() => usun(f)}>✕</button></div>`)}
    <label class="up">${post == null ? "➕ Dodaj plik" : `Wgrywanie… ${post}%`}
      <input type="file" accept=${r.accept} multiple=${r.kind === "instrukcja"} disabled=${post != null}
        data-kind=${r.kind} onChange=${wybrano} /></label>
    <span class="soft">${r.opis}</span>
    ${err && html`<div class="msg err">${err}</div>`}
  </div>`;
}

/* ---------- jeden samouczek ---------- */
function Samouczek({ t, kat, api, odswiez, przesun }) {
  const [otwarty, setOtwarty] = useState(false);
  const [f, setF] = useState(t), [msg, setMsg] = useState(null);
  useEffect(() => setF(t), [t]);
  const zmien = p => setF(x => Object.assign({}, x, p));
  async function zapisz(patch) {
    try {
      await api("PUT", `/api/samouczki/${t.id}`, patch || { title: f.title, description: f.description, level: f.level,
        hidden: f.hidden, needsProject: f.needsProject });
      setMsg({ ok: true, t: "Zapisano" }); odswiez();
    } catch (e) { setMsg({ ok: false, t: e.message }); }
  }
  async function usun() {
    if (!confirm(`Usunąć samouczek „${t.title}” razem z plikami?`)) return;
    try { await api("DELETE", `/api/samouczki/${t.id}`); odswiez(); } catch (e) { setMsg({ ok: false, t: e.message }); }
  }
  return html`<div class=${"tut" + (t.hidden ? " ukryty" : "")} data-tut=${t.title}>
    <div class="tuthead">
      <button class="warn" aria-expanded=${otwarty} onClick=${() => setOtwarty(!otwarty)}>${otwarty ? "▾" : "▸"}</button>
      <b>${t.title}</b> <span class="lvl" title=${"Poziom " + t.level}>${"★".repeat(t.level)}${"☆".repeat(3 - t.level)}</span>
      ${t.hidden && html`<span class="tag">ukryty</span>`} ${t.needsProject && html`<span class="tag">projekt do sprawdzenia</span>`}
      <span class="soft">${ile(t.files.length, PLIKI)}</span>
      <span class="grow"></span>
      ${t.hidden
        ? html`<button class="go" onClick=${() => zapisz({ hidden: false })}>Pokaż Sebastianowi</button>`
        : html`<button class="warn" onClick=${() => zapisz({ hidden: true })}>Ukryj</button>`}
      <button class="warn" title="Wyżej" aria-label="Przesuń wyżej" onClick=${() => przesun(-1)}>↑</button>
      <button class="warn" title="Niżej" aria-label="Przesuń niżej" onClick=${() => przesun(1)}>↓</button>
    </div>
    ${otwarty && html`<div class="tutbody">
      <div class="grid">
        <div><label>Tytuł</label><input value=${f.title} onInput=${e => zmien({ title: e.currentTarget.value })} /></div>
        <div><label>Poziom</label>
          <div class="slider"><input type="range" min="1" max="3" value=${f.level} aria-label="Poziom trudności"
            onInput=${e => zmien({ level: +e.currentTarget.value })} /><output>${"★".repeat(f.level)}${"☆".repeat(3 - f.level)}</output></div></div>
      </div>
      <label>Opis dla Sebastiana</label>
      <textarea class="opis" rows="4" placeholder="Co zrobi w tym samouczku, czego się nauczy"
        value=${f.description} onInput=${e => zmien({ description: e.currentTarget.value })}></textarea>
      <label class="chk"><input type="checkbox" checked=${f.hidden} onChange=${e => zmien({ hidden: e.currentTarget.checked })} />Ukryty (szkic — Sebastian go nie widzi)</label>
      <label class="chk"><input type="checkbox" checked=${f.needsProject} onChange=${e => zmien({ needsProject: e.currentTarget.checked })} />Wymaga projektu do sprawdzenia (zacznie działać z R-64)</label>
      <div class="row"><button class="go" onClick=${() => zapisz()}>Zapisz</button>
        <button class="warn" onClick=${usun}>Usuń samouczek</button>
        ${msg && html`<span class=${"msg " + (msg.ok ? "ok" : "err")}>${msg.t}</span>`}</div>
      ${RODZAJE.map(r => html`<${Pliki} t=${t} r=${r} api=${api} odswiez=${odswiez} />`)}
    </div>`}
  </div>`;
}

/* ---------- kategoria ---------- */
function Kategoria({ k, wszystkie, api, odswiez }) {
  const [nazwa, setNazwa] = useState(k.name), [ikona, setIkona] = useState(k.icon), [nowy, setNowy] = useState(""), [msg, setMsg] = useState(null);
  useEffect(() => { setNazwa(k.name); setIkona(k.icon); }, [k.name, k.icon]);
  const blad = e => setMsg({ ok: false, t: e.message });
  const zapisz = patch => api("PUT", `/api/samouczki/kategorie/${k.id}`, patch).then(odswiez, blad);
  async function dodaj() {
    if (!nowy.trim()) return setMsg({ ok: false, t: "Wpisz tytuł samouczka" });
    try { await api("POST", "/api/samouczki", { categoryId: k.id, title: nowy.trim(), hidden: true }); setNowy(""); setMsg(null); odswiez(); }
    catch (e) { blad(e); }
  }
  /** Zamiana miejscami z sąsiadem: numeruje całą kategorię od nowa (1, 2, 3…). */
  async function przesunSamouczek(i, d) {
    const l = k.tutorials.slice(), j = i + d;
    if (j < 0 || j >= l.length) return;
    [l[i], l[j]] = [l[j], l[i]];
    try { for (let n = 0; n < l.length; n++) if (l[n].sort !== n + 1) await api("PUT", `/api/samouczki/${l[n].id}`, { sort: n + 1 }); odswiez(); }
    catch (e) { blad(e); }
  }
  async function przesunKategorie(d) {
    const l = wszystkie.slice(), i = l.findIndex(x => x.id === k.id), j = i + d;
    if (j < 0 || j >= l.length) return;
    [l[i], l[j]] = [l[j], l[i]];
    try { for (let n = 0; n < l.length; n++) if (l[n].sort !== n + 1) await api("PUT", `/api/samouczki/kategorie/${l[n].id}`, { sort: n + 1 }); odswiez(); }
    catch (e) { blad(e); }
  }
  async function usun() {
    if (!confirm(`Usunąć kategorię „${k.name}”?`)) return;
    try { await api("DELETE", `/api/samouczki/kategorie/${k.id}`); odswiez(); } catch (e) { blad(e); }
  }
  return html`<section class="card kat" data-kat=${k.name}>
    <div class="row" style="margin-top:0">
      <input class="ikona" value=${ikona} maxlength="4" aria-label="Ikonka kategorii" onInput=${e => setIkona(e.currentTarget.value)} />
      <input class="kname" value=${nazwa} aria-label="Nazwa kategorii" onInput=${e => setNazwa(e.currentTarget.value)} />
      ${(nazwa !== k.name || ikona !== k.icon) && html`<button class="go" onClick=${() => zapisz({ name: nazwa, icon: ikona })}>Zapisz</button>`}
      <button class="warn" aria-label="Kategoria wyżej" onClick=${() => przesunKategorie(-1)}>↑</button>
      <button class="warn" aria-label="Kategoria niżej" onClick=${() => przesunKategorie(1)}>↓</button>
      ${!k.tutorials.length && html`<button class="warn" onClick=${usun}>Usuń</button>`}
    </div>
    <label class="chk"><input type="checkbox" checked=${k.sequential} onChange=${e => zapisz({ sequential: e.currentTarget.checked })} />
      Po kolei: następny samouczek odblokuje się po zrobieniu poprzedniego (zacznie działać z R-63)</label>
    <p class="soft">${ile(k.tutorials.length, SAMOUCZKI)}${k.tutorials.some(t => t.hidden) ? `, w tym ukryte: ${k.tutorials.filter(t => t.hidden).length}` : ""}</p>
    ${k.tutorials.map((t, i) => html`<${Samouczek} key=${t.id} t=${t} kat=${k} api=${api} odswiez=${odswiez} przesun=${d => przesunSamouczek(i, d)} />`)}
    <div class="row">
      <input class="nowy" placeholder="Tytuł nowego samouczka, np. Kot chodzi w kółko" value=${nowy}
        onInput=${e => setNowy(e.currentTarget.value)} onKeyDown=${e => e.key === "Enter" && dodaj()} />
      <button class="go" onClick=${dodaj}>➕ Dodaj samouczek</button>
    </div>
    ${msg && html`<div class=${"msg " + (msg.ok ? "ok" : "err")}>${msg.t}</div>`}
  </section>`;
}

/* ---------- zakładka ---------- */
function Samouczki({ api }) {
  const [kat, setKat] = useState(null), [err, setErr] = useState(""), [nowa, setNowa] = useState({ name: "", icon: "" });
  const odswiez = () => api("GET", "/api/samouczki/wszystkie").then(setKat, e => setErr(e.message));
  useEffect(() => { odswiez(); }, []);
  async function dodajKategorie() {
    if (!nowa.name.trim()) return setErr("Wpisz nazwę kategorii");
    try { await api("POST", "/api/samouczki/kategorie", { name: nowa.name.trim(), icon: nowa.icon.trim() || null }); setNowa({ name: "", icon: "" }); setErr(""); odswiez(); }
    catch (e) { setErr(e.message); }
  }
  return html`
    <section class="card">
      <h2>Samouczki do Scratcha</h2>
      <div class="how"><b>Jak to działa:</b> kategorie (np. Pętle, Listy, Gra w duszki) zawierają samouczki w ustalonej kolejności.
        Nowy samouczek jest najpierw <b>ukryty</b>: dodaj opis i pliki, a potem kliknij „Pokaż Sebastianowi”.
        Sebastian otwiera samouczki z kafelka „Scratch” na ekranie startowym: czyta instrukcję i pobiera projekt startowy.
        Limity: PDF i .sb3 do 50 MB, obrazki do 10 MB, film MP4 do 300 MB.</div>
      <div class="row">
        <input class="ikona" placeholder="🔁" maxlength="4" aria-label="Ikonka nowej kategorii" value=${nowa.icon}
          onInput=${e => setNowa(Object.assign({}, nowa, { icon: e.currentTarget.value }))} />
        <input id="katNowa" placeholder="Nowa kategoria, np. Pętle" value=${nowa.name}
          onInput=${e => setNowa(Object.assign({}, nowa, { name: e.currentTarget.value }))} onKeyDown=${e => e.key === "Enter" && dodajKategorie()} />
        <button class="go" id="katDodaj" onClick=${dodajKategorie}>➕ Dodaj kategorię</button>
      </div>
      ${err && html`<div class="msg err">${err}</div>`}
    </section>
    ${kat == null ? html`<p class="soft">Wczytywanie…</p>`
      : kat.map(k => html`<${Kategoria} key=${k.id} k=${k} wszystkie=${kat} api=${api} odswiez=${odswiez} />`)}`;
}

/** Wstawia zakładkę „Samouczki” w element. */
export function pokazSamouczki(el, api) {
  render(html`<${Samouczki} api=${api} />`, el);
}
