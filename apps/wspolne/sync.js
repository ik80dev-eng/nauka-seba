/* Wspólny moduł aplikacji: rozmowa z serwerem (R-25, R-36, R-38).
 * Działa tylko, gdy aplikacja jest otwarta z serwera. Bez serwera (GitHub Pages, plik z dysku)
 * aplikacje działają jak dotąd, a odpowiedzi czekają w kolejce w przeglądarce i są wysyłane,
 * gdy serwer wróci. Zdarzenie ma własne id, więc ponowne wysłanie niczego nie dubluje.
 */
(function () {
  const QUEUE = "nauka-kolejka-v1", CACHE = "nauka-cache-v1:";
  const at = location.pathname.indexOf("/apps/");
  const root = at >= 0 ? location.pathname.slice(0, at + 1) : location.pathname.replace(/[^/]*$/, "");
  const url = p => root + p.replace(/^\//, "");
  const isServer = location.protocol === "http:" || location.protocol === "https:";

  const load = (k, d) => { try { const v = JSON.parse(localStorage.getItem(k)); return v == null ? d : v; } catch (e) { return d; } };
  const store = (k, v) => { try { localStorage.setItem(k, JSON.stringify(v)); } catch (e) {} };
  const uid = () => (window.crypto && crypto.randomUUID) ? crypto.randomUUID()
    : Date.now().toString(36) + "-" + Math.random().toString(36).slice(2, 10) + Math.random().toString(36).slice(2, 10);
  const csrf = () => decodeURIComponent((document.cookie.split("; ").find(c => c.startsWith("XSRF-TOKEN=")) || "").split("=")[1] || "");

  async function getJSON(path) {
    if (!isServer) throw new Error("brak serwera");
    try {
      const r = await fetch(url(path), { credentials: "same-origin", cache: "no-store" });
      if (!r.ok) throw new Error("HTTP " + r.status);
      const ct = r.headers.get("content-type") || "";
      if (!ct.includes("json")) throw new Error("to nie jest serwer aplikacji");
      const data = await r.json();
      store(CACHE + path, data);
      return { data, offline: false };
    } catch (e) {
      const cached = load(CACHE + path, null);
      if (cached != null) return { data: cached, offline: true };
      throw e;
    }
  }

  async function post(path, body) {
    if (!csrf()) await fetch(url("api/health"), { credentials: "same-origin", cache: "no-store" });
    const r = await fetch(url(path), {
      method: "POST", credentials: "same-origin",
      headers: { "Content-Type": "application/json", "X-XSRF-TOKEN": csrf() },
      body: JSON.stringify(body)
    });
    if (!r.ok) throw new Error("HTTP " + r.status);
    return r.json();
  }

  let flushing = false, timer = null;
  async function flush() {
    if (!isServer || flushing) return;
    const q = load(QUEUE, { events: [], sessions: [] });
    if (!q.events.length && !q.sessions.length) return;
    flushing = true;
    try {
      if (q.events.length) {
        const batch = q.events.slice(0, 500);
        await post("api/events", batch);
        const now = load(QUEUE, { events: [], sessions: [] });
        const sent = new Set(batch.map(e => e.id));
        now.events = now.events.filter(e => !sent.has(e.id));
        store(QUEUE, now);
      }
      const q2 = load(QUEUE, { events: [], sessions: [] });
      for (const s of q2.sessions.slice()) {
        await post("api/sessions", s);
        const now = load(QUEUE, { events: [], sessions: [] });
        now.sessions = now.sessions.filter(x => x.id !== s.id);
        store(QUEUE, now);
      }
    } catch (e) { /* serwer niedostępny: spróbujemy później */ }
    finally { flushing = false; }
    const left = load(QUEUE, { events: [], sessions: [] });
    if (left.events.length || left.sessions.length) schedule(30000);
  }
  function schedule(ms) { clearTimeout(timer); timer = setTimeout(flush, ms); }

  // learned: ta odpowiedź zamknęła serię dobrych pod rząd w trybie nauki (R-39)
  function answer(setId, itemKey, correct, learned) {
    const q = load(QUEUE, { events: [], sessions: [] });
    const e = { id: uid(), setId, itemKey, correct: !!correct, at: new Date().toISOString() };
    if (learned) e.learned = true;
    q.events.push(e);
    store(QUEUE, q);
    schedule(1500);
  }
  function session(s) {
    const q = load(QUEUE, { events: [], sessions: [] });
    q.sessions.push(Object.assign({ id: uid(), endedAt: new Date().toISOString() }, s));
    store(QUEUE, q);
    schedule(500);
  }
  const pending = () => { const q = load(QUEUE, { events: [], sessions: [] }); return q.events.length + q.sessions.length; };

  window.addEventListener("online", () => flush());
  document.addEventListener("visibilitychange", () => { if (document.visibilityState === "hidden") flush(); });
  if (isServer) setTimeout(flush, 1000);

  window.NaukaSync = { isServer, url, getJSON, post, answer, session, flush, pending, param: n => new URLSearchParams(location.search).get(n) };
})();
