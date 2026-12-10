// @ts-check
/**
 * Typy danych z serwera i wywołania panelu rodzica (R-58). Moduł ES bez budowania;
 * typy w JSDoc sprawdza `tsc --noEmit` w CI (jsconfig.json).
 */

/**
 * @typedef {{ masteredPct?: number|null, practicedPct?: number|null, testScore?: number|null,
 *             practiceDays?: number|null, maxErrorPct7d?: number|null }} Targets
 *
 * @typedef {"kolejno"|"mieszane"|"losowo"} KolejnoscNauki
 * @typedef {"kolejno"|"losowo"} KolejnoscTestu
 * @typedef {"mieszane"|"wybor"|"wpisywanie"} Odpowiadanie
 *
 * Ustawienia ćwiczenia w celu (R-55, R-56).
 * @typedef {{ learnOrder: KolejnoscNauki, roundSize: number, testOrder: KolejnoscTestu, testLen: number,
 *             answerLearn: Odpowiadanie, typeFromLevel: number, answerTest: Odpowiadanie,
 *             ignoreCase: boolean, ignorePunct: boolean, acceptNoPolish: boolean, allowTypo: boolean, sounds: boolean }} Options
 *
 * @typedef {{ id: number, studentId: number, areaId: string, name: string, setIds: string[], poolSize: number|null,
 *             need: number, targets: Targets, dueDate: string|null, status: string, createdAt: string,
 *             sayTries: number, masteredLevel: number, learnFirst: boolean, options: Options }} Goal
 *
 * @typedef {{ id: string, label: string, value: number|null, target: number, unit: string, met: boolean, fraction: number }} Metric
 *
 * @typedef {{ goal: Goal, poolSize: number, progressPct: number, achieved: boolean, metrics: Metric[],
 *             learned: number, testUnlocked: boolean }} GoalView
 *
 * Wpis ekranu startowego (GET /api/home).
 * @typedef {{ areaId: string, areaName: string, app: string, goal: GoalView }} HomeCard
 *
 * Pytanie z puli celu (GET /api/goals/{id}/items).
 * @typedef {{ setId: string, key: string, question: string, answers: string[], wrong: string[], hint: string|null, reversed: boolean }} PoolItem
 *
 * @typedef {{ id: number, name: string, named: boolean }} Student
 */

/** Ustawienia ćwiczenia, gdy cel ich nie ma (stare cele) — takie same jak w Javie (GoalService.Options.DEFAULT). */
/** @type {Options} */
export const DOMYSLNE_OPCJE = { learnOrder: "mieszane", roundSize: 8, testOrder: "losowo", testLen: 10, answerLearn: "mieszane",
  typeFromLevel: 2, answerTest: "mieszane", ignoreCase: true, ignorePunct: true, acceptNoPolish: true, allowTypo: false, sounds: true };

/** Ustawienia celu z uzupełnionymi brakami. @param {Partial<Options>|null|undefined} o @returns {Options} */
export const opcje = o => Object.assign({}, DOMYSLNE_OPCJE, o || {});

/** Token CSRF z ciasteczka (Spring Security, CookieCsrfTokenRepository). */
export const csrf = () => decodeURIComponent((document.cookie.split("; ").find(c => c.startsWith("XSRF-TOKEN=")) || "").split("=")[1] || "");

/**
 * Wywołanie API panelu rodzica (z sesją i CSRF). Wygasła sesja → strona logowania.
 * @param {"GET"|"POST"|"PUT"|"DELETE"} method
 * @param {string} path
 * @param {unknown} [body]
 * @returns {Promise<any>}
 */
export async function adminApi(method, path, body) {
  /** @type {Record<string, string>} */
  const headers = { "Accept": "application/json", "X-XSRF-TOKEN": csrf() };
  if (body !== undefined) headers["Content-Type"] = "application/json";
  const r = await fetch(path, { method, credentials: "same-origin", headers, body: body !== undefined ? JSON.stringify(body) : undefined });
  if (r.redirected && r.url.includes("/login")) { location.href = "/login"; throw new Error("zaloguj się"); }
  const data = await r.json().catch(() => null);
  if (!r.ok) throw new Error((data && (data.message || data.error)) || ("błąd " + r.status));
  return data;
}
