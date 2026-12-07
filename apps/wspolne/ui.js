// @ts-check
/**
 * Wspólne drobiazgi interfejsu (R-58): moduł ES, przeglądarka wczytuje go bez budowania.
 * Używają: ekran startowy, „Ćwicz”, panel rodzica. Aplikacje offline (angielski, podzielność,
 * tabliczka, he-she-it) mają własne kopie, bo z pliku (file://) moduły się nie wczytują (R-16).
 */

/** @param {string} id */
export const $ = id => /** @type {HTMLElement} */ (document.getElementById(id));

/** Tekst bezpieczny do wstawienia w HTML. @param {unknown} s */
export const esc = s => String(s ?? "").replace(/[&<>"]/g, c => /** @type {Record<string, string>} */ ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" })[c]);

export const MAX_GWIAZDEK = 5;

/** Poziom opanowania jako gwiazdki: 3 → ★★★☆☆ (R-54). @param {number} n */
export const stars = n => "★".repeat(Math.max(0, Math.min(MAX_GWIAZDEK, n))) + "☆".repeat(MAX_GWIAZDEK - Math.max(0, Math.min(MAX_GWIAZDEK, n)));

/**
 * Polska odmiana po liczebniku: odmiana(1, ["pytanie", "pytania", "pytań"]) → "pytanie",
 * 3 → "pytania", 5 → "pytań", 12 → "pytań", 22 → "pytania".
 * @param {number} n
 * @param {[string, string, string]} formy jedna, kilka (2–4), wiele
 */
export function odmiana(n, [jedna, kilka, wiele]) {
  if (n === 1) return jedna;
  const d = n % 10, s = n % 100;
  return d >= 2 && d <= 4 && (s < 12 || s > 14) ? kilka : wiele;
}

/** Liczba z odmienionym słowem: ile(3, ["pytanie", "pytania", "pytań"]) → "3 pytania". @param {number} n @param {[string, string, string]} formy */
export const ile = (n, formy) => `${n} ${odmiana(n, formy)}`;

/** Najczęstsze słowa w opisach celu. */
export const SLOWA = {
  /** @type {[string, string, string]} */ pytanie: ["pytanie", "pytania", "pytań"],
  /** @type {[string, string, string]} */ gwiazdke: ["gwiazdkę", "gwiazdki", "gwiazdek"],
  /** @type {[string, string, string]} */ proba: ["próba", "próby", "prób"],
  /** @type {[string, string, string]} */ probe: ["próbę", "próby", "prób"],
  /** @type {[string, string, string]} */ runda: ["runda", "rundy", "rund"],
  /** @type {[string, string, string]} */ dzien: ["dzień", "dni", "dni"],
};

/** Ile sztuk to co najmniej pct% z n (zaokrąglone w górę): czesc(80, 12) → 10. @param {number} pct @param {number} n */
export const czesc = (pct, n) => Math.ceil(pct * n / 100 - 1e-9);
