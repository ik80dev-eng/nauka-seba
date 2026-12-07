/* Service worker (R-57): aplikacja otwiera się także wtedy, gdy serwer (laptop, malinka) jest wyłączony.
 *
 * - Strony i skrypty: najpierw sieć (świeża wersja, gdy serwer działa), a gdy sieć nie odpowie w 4 s albo jej nie ma —
 *   kopia z pamięci przeglądarki. Każda udana odpowiedź odświeża kopię.
 * - Obrazki: najpierw pamięć (rzadko się zmieniają), w tle odświeżenie.
 * - API (/api/), panel rodzica i logowanie nie przechodzą przez pamięć: dane offline trzyma sync.js (R-36).
 * Przy instalacji pobieramy powłokę: start, wszystkie aplikacje i wspólne pliki, żeby działały, nawet jeśli
 * uczeń nie otworzył jeszcze danej aplikacji.
 */
const CACHE = "nauka-v1";
const SHELL = [
  "./", "index.html", "manifest.webmanifest",
  "apps/wspolne/sync.js", "apps/wspolne/ikony/ikona-192.png", "apps/wspolne/ikony/ikona-512.png",
  "apps/cwicz/", "apps/info/", "apps/angielski/", "apps/tabliczka/", "apps/he-she-it/", "apps/podzielnosc/",
  "apps/obrazy/europa.svg"
];
const TIMEOUT_MS = 4000;
const base = new URL("./", self.location).pathname;   // katalog, w którym leży sw.js (zwykle „/”)

self.addEventListener("install", e => {
  e.waitUntil(caches.open(CACHE).then(c => Promise.all(SHELL.map(p =>
    fetch(p, { cache: "no-store" }).then(r => r.ok ? c.put(p, r) : null).catch(() => null)))).then(() => self.skipWaiting()));
});

self.addEventListener("activate", e => {
  e.waitUntil(caches.keys().then(keys => Promise.all(keys.filter(k => k.startsWith("nauka-") && k !== CACHE).map(k => caches.delete(k))))
    .then(() => self.clients.claim()));
});

const bypass = path => {
  const p = path.slice(base.length - 1);   // ścieżka względem katalogu aplikacji, z „/” na początku
  return p.startsWith("/api/") || p === "/admin" || p.startsWith("/admin/") || p.startsWith("/login") || p.startsWith("/logout")
    || p === "/sw.js";
};

function networkFirst(req) {
  return caches.open(CACHE).then(cache => new Promise(resolve => {
    let done = false;
    const fromCache = () => cache.match(req, { ignoreSearch: true }).then(hit => hit
      || (req.mode === "navigate" ? cache.match("./", { ignoreSearch: true }) : null));
    const timer = setTimeout(() => {
      fromCache().then(hit => { if (hit && !done) { done = true; resolve(hit); } });
    }, TIMEOUT_MS);
    fetch(req).then(res => {
      clearTimeout(timer);
      if (res.ok && res.type === "basic") cache.put(stripSearch(req), res.clone());
      if (!done) { done = true; resolve(res); }
    }).catch(() => {
      clearTimeout(timer);
      fromCache().then(hit => { if (!done) { done = true; resolve(hit || offlinePage()); } });
    });
  }));
}

function cacheFirst(req) {
  return caches.open(CACHE).then(cache => cache.match(req).then(hit => {
    const net = fetch(req).then(res => { if (res.ok && res.type === "basic") cache.put(req, res.clone()); return res; });
    return hit || net.catch(() => new Response("", { status: 504 }));
  }));
}

/* Strona z ?goal=5 i bez parametru to ten sam plik: trzymamy jedną kopię. */
const stripSearch = req => { const u = new URL(req.url); u.search = ""; return u.toString(); };

const offlinePage = () => new Response(
  "<!DOCTYPE html><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'><title>Bez połączenia</title>" +
  "<body style='font:20px system-ui;padding:32px;background:#BFE3FF;color:#1B2A4A'><h1>Brak połączenia z serwerem</h1>" +
  "<p>Ta strona nie była jeszcze otwierana na tym urządzeniu, więc nie ma jej w pamięci. Spróbuj, gdy serwer będzie włączony.</p>" +
  "<p><a href='" + base + "'>Wróć na start</a></p>",
  { status: 503, headers: { "Content-Type": "text/html; charset=utf-8" } });

self.addEventListener("fetch", e => {
  const req = e.request;
  if (req.method !== "GET") return;
  const url = new URL(req.url);
  if (url.origin !== self.location.origin || !url.pathname.startsWith(base) || bypass(url.pathname)) return;
  if (/\.(png|jpe?g|gif|webp|svg)$/i.test(url.pathname)) { e.respondWith(cacheFirst(req)); return; }
  e.respondWith(networkFirst(req));
});
