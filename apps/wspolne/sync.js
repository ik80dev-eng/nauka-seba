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
  // R-51: uczeń wybrany na tym urządzeniu — wysyłany w nagłówku X-Student, osobna pamięć offline
  const WHO = "nauka-uczen";
  const who = () => load(WHO, null);                       // {id, name} albo null
  const sid = () => { const w = who(); return w && w.id != null ? String(w.id) : ""; };
  const setStudent = st => { if (st) store(WHO, { id: st.id, name: st.name }); else { try { localStorage.removeItem(WHO); } catch (e) {} } };
  const headers = (extra, id) => { const h = Object.assign({}, extra); const s = id === undefined ? sid() : id; if (s) h["X-Student"] = s; return h; };
  const ckey = path => CACHE + (sid() || "1") + ":" + path;
  const csrf = () => decodeURIComponent((document.cookie.split("; ").find(c => c.startsWith("XSRF-TOKEN=")) || "").split("=")[1] || "");

  async function getJSON(path) {
    if (!isServer) throw new Error("brak serwera");
    try {
      const r = await fetch(url(path), { credentials: "same-origin", cache: "no-store", headers: headers({}) });
      if (r.status === 404 && /^api\/(home|student)\b/.test(path)) { const e = new Error("nieznany uczeń"); e.unknownStudent = true; throw e; }
      if (!r.ok) throw new Error("HTTP " + r.status);
      const ct = r.headers.get("content-type") || "";
      if (!ct.includes("json")) throw new Error("to nie jest serwer aplikacji");
      const data = await r.json();
      store(ckey(path), data);
      return { data, offline: false };
    } catch (e) {
      if (e.unknownStudent) throw e;
      const cached = load(ckey(path), null);
      if (cached != null) return { data: cached, offline: true };
      throw e;
    }
  }

  /** id: uczeń, w imieniu którego wysyłamy (domyślnie wybrany na urządzeniu; "" = bez nagłówka). */
  async function send(method, path, body, id) {
    if (!csrf()) await fetch(url("api/health"), { credentials: "same-origin", cache: "no-store" });
    const r = await fetch(url(path), {
      method, credentials: "same-origin",
      headers: headers({ "Content-Type": "application/json", "X-XSRF-TOKEN": csrf() }, id),
      body: JSON.stringify(body)
    });
    if (!r.ok) {
      const d = await r.json().catch(() => null);
      const e = new Error((d && d.message) || "HTTP " + r.status); e.status = r.status; throw e;
    }
    return r.json();
  }
  const post = (path, body, id) => send("POST", path, body, id);

  let flushing = false, timer = null, flushP = null;
  /** 400 = serwer odrzucił dane jako błędne; ponawianie nic nie da, a zablokowałoby resztę kolejki. */
  function dropIfRejected(e) {
    if (e && e.status === 400) { console.warn("Serwer odrzucił dane z kolejki:", e.message); return; }
    throw e;
  }
  /** Jedno wysyłanie naraz; kto woła w trakcie, czeka na to samo. */
  function flush() {
    if (!flushP) flushP = doFlush().finally(() => { flushP = null; });
    return flushP;
  }
  async function doFlush() {
    if (!isServer || flushing) return;
    const q = load(QUEUE, { events: [], sessions: [] });
    if (!q.events.length && !q.sessions.length) return;
    flushing = true;
    try {
      // odpowiedzi wysyłamy w imieniu ucznia, który ich udzielił (sid zapisany przy odpowiedzi; brak = uczeń 1)
      while (true) {
        const cur = load(QUEUE, { events: [], sessions: [] }).events;
        if (!cur.length) break;
        const who0 = cur[0].sid || "";
        const batch = cur.filter(e => (e.sid || "") === who0).slice(0, 500);
        await post("api/events", batch.map(({ sid: _, ...e }) => e), who0).catch(dropIfRejected);
        const now = load(QUEUE, { events: [], sessions: [] });
        const sent = new Set(batch.map(e => e.id));
        now.events = now.events.filter(e => !sent.has(e.id));
        store(QUEUE, now);
      }
      const q2 = load(QUEUE, { events: [], sessions: [] });
      for (const s of q2.sessions.slice()) {
        const { sid: who1, ...body } = s;
        await post("api/sessions", body, who1 || "").catch(dropIfRejected);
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
    const e = { id: uid(), setId, itemKey, correct: !!correct, at: new Date().toISOString(), sid: sid() };
    if (learned) e.learned = true;
    q.events.push(e);
    store(QUEUE, q);
    schedule(1500);
  }
  function session(s) {
    const q = load(QUEUE, { events: [], sessions: [] });
    q.sessions.push(Object.assign({ id: uid(), endedAt: new Date().toISOString(), sid: sid() }, s));
    store(QUEUE, q);
    schedule(500);
  }
  const pending = () => { const q = load(QUEUE, { events: [], sessions: [] }); return q.events.length + q.sessions.length; };

  window.addEventListener("online", () => flush());
  document.addEventListener("visibilitychange", () => { if (document.visibilityState === "hidden") flush(); });
  if (isServer) setTimeout(flush, 1000);

  /** Wysyła kolejkę teraz i czeka na koniec, ale najwyżej ms (serwer niedostępny nie blokuje ekranu). */
  const flushSoon = ms => Promise.race([flush().catch(() => {}), new Promise(r => setTimeout(r, ms))]);

  window.NaukaSync = { isServer, url, getJSON, post, put: (p, b) => send("PUT", p, b), student: who, studentId: sid, setStudent,
    studentKey: k => sid() ? k + ":" + sid() : k, answer, session, flush, flushSoon, pending, param: n => new URLSearchParams(location.search).get(n) };
})();
