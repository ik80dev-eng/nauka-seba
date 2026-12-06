// Generuje apps/obrazy/europa.svg z world-atlas (Natural Earth 1:50m), rzut azymutalny równopolowy Lamberta.
// Użycie: npm pack world-atlas@2.0.2 topojson-client@3.1.0, rozpakuj do <geo>/x-world-atlas-2.0.2 i <geo>/x-topojson-client-3.1.0,
// potem: node tools/europa-svg.js <geo> apps/obrazy/europa.svg
const [,, geoDir, out] = process.argv;
const tj = require(geoDir + "/x-topojson-client-3.1.0/package/dist/topojson-client.js");
const w = require(geoDir + "/x-world-atlas-2.0.2/package/countries-50m.json");
const fs = require("fs");
const CODES = { "Albania":"al","Andorra":"ad","Austria":"at","Belarus":"by","Belgium":"be","Bosnia and Herz.":"ba","Bulgaria":"bg",
 "Croatia":"hr","Cyprus":"cy","N. Cyprus":"cy","Czechia":"cz","Denmark":"dk","Estonia":"ee","Finland":"fi","Åland":"fi","France":"fr",
 "Germany":"de","Greece":"gr","Hungary":"hu","Iceland":"is","Ireland":"ie","Italy":"it","Kosovo":"xk","Latvia":"lv","Liechtenstein":"li",
 "Lithuania":"lt","Luxembourg":"lu","Malta":"mt","Moldova":"md","Monaco":"mc","Montenegro":"me","Netherlands":"nl","Macedonia":"mk",
 "North Macedonia":"mk","Norway":"no","Poland":"pl","Portugal":"pt","Romania":"ro","Russia":"ru","San Marino":"sm","Serbia":"rs",
 "Slovakia":"sk","Slovenia":"si","Spain":"es","Sweden":"se","Switzerland":"ch","Ukraine":"ua","United Kingdom":"gb","Vatican":"va",
 "Turkey":"tr","Georgia":"ge","Armenia":"am","Azerbaijan":"az","Kazakhstan":"kz" };
const R = Math.PI / 180, L0 = 15 * R, P0 = 52 * R, S = 1000;
function proj([lon, lat]) {
  const l = lon * R - L0, p = lat * R;
  const k = Math.sqrt(2 / (1 + Math.sin(P0) * Math.sin(p) + Math.cos(P0) * Math.cos(p) * Math.cos(l)));
  return [S * k * Math.cos(p) * Math.sin(l), -S * k * (Math.cos(P0) * Math.sin(p) - Math.sin(P0) * Math.cos(p) * Math.cos(l))];
}
// okno: od Islandii i Portugalii po Ural, od Krety po Nordkapp
const box = [];
for (let lon = -24; lon <= 44; lon += 2) box.push(proj([lon, 34.6]), proj([lon, 71.3]));
for (let lat = 34.6; lat <= 71.3; lat += 2) box.push(proj([-24, lat]), proj([44, lat]));
let [x0, y0, x1, y1] = [Math.min(...box.map(p => p[0])), Math.min(...box.map(p => p[1])), Math.max(...box.map(p => p[0])), Math.max(...box.map(p => p[1]))];
const W = 1000, sc = W / (x1 - x0), H = Math.round((y1 - y0) * sc);
const toView = p => [(p[0] - x0) * sc, (p[1] - y0) * sc];
function clip(ring, m = 4) {   // Sutherland–Hodgman do prostokąta okna
  const edges = [[p => p[0] >= -m, (a, b) => cut(a, b, 0, -m)], [p => p[0] <= W + m, (a, b) => cut(a, b, 0, W + m)],
                 [p => p[1] >= -m, (a, b) => cut(a, b, 1, -m)], [p => p[1] <= H + m, (a, b) => cut(a, b, 1, H + m)]];
  function cut(a, b, i, v) { const t = (v - a[i]) / (b[i] - a[i]); return [a[0] + t * (b[0] - a[0]), a[1] + t * (b[1] - a[1])]; }
  for (const [inside, inter] of edges) {
    const res = [];
    for (let j = 0; j < ring.length; j++) {
      const a = ring[j], b = ring[(j + 1) % ring.length];
      if (inside(b)) { if (!inside(a)) res.push(inter(a, b)); res.push(b); } else if (inside(a)) res.push(inter(a, b));
    }
    ring = res; if (!ring.length) break;
  }
  return ring;
}
function dp(pts, eps) {        // Douglas–Peucker
  if (pts.length < 3) return pts;
  let idx = 0, dmax = 0; const [a, b] = [pts[0], pts[pts.length - 1]];
  const dx = b[0] - a[0], dy = b[1] - a[1], len = Math.hypot(dx, dy) || 1;
  for (let i = 1; i < pts.length - 1; i++) {
    const d = Math.abs(dy * pts[i][0] - dx * pts[i][1] + b[0] * a[1] - b[1] * a[0]) / len;
    if (d > dmax) { dmax = d; idx = i; }
  }
  return dmax > eps ? dp(pts.slice(0, idx + 1), eps).slice(0, -1).concat(dp(pts.slice(idx), eps)) : [a, b];
}
const fc = tj.feature(w, w.objects.countries);
const byCode = new Map();
for (const f of fc.features) {
  const g = f.geometry; if (!g) continue;
  const polys = g.type === "Polygon" ? [g.coordinates] : g.coordinates;
  const code0 = CODES[f.properties.name] || "x" + (f.id || f.properties.name.toLowerCase().replace(/[^a-z]/g, ""));
  for (const poly of polys) {
   // Krym: w polskiej szkole — Ukraina
   const lons = poly[0].map(c => c[0]), lats = poly[0].map(c => c[1]);
   const crimea = code0 === "ru" && Math.min(...lons) > 32 && Math.max(...lons) < 36.8 && Math.min(...lats) > 44 && Math.max(...lats) < 46.3;
   const code = crimea ? "ua" : code0;
   for (const ring of poly) {
    let r = clip(ring.map(c => toView(proj(c))));
    if (r.length < 3) continue;
    const all = r;
    { const m = r.length >> 1; r = dp(r.slice(0, m + 1), 0.35).slice(0, -1).concat(dp(r.slice(m).concat([r[0]]), 0.35).slice(0, -1)); }
    if (r.length < 3) r = all.slice(0, 3);
    const e = byCode.get(code) || { d: "", pts: [] };
    e.d += "M" + r.map(p => p[0].toFixed(1) + " " + p[1].toFixed(1)).join("L") + "Z";
    if (CODES[f.properties.name]) e.pts.push(...all);
    byCode.set(code, e);
  }}
}
let svg = `<svg class="eu" viewBox="0 0 ${W} ${H}" xmlns="http://www.w3.org/2000/svg" role="img" aria-label="mapa Europy">`;
let rings = "";
for (const [c, e] of byCode) {
  svg += `<path data-c="${c}" fill-rule="evenodd" d="${e.d}"/>`;
  if (e.pts.length) {
    const xs = e.pts.map(p => p[0]), ys = e.pts.map(p => p[1]);
    const [ax, bx, ay, by] = [Math.min(...xs), Math.max(...xs), Math.min(...ys), Math.max(...ys)];
    if ((Math.max(bx - ax, by - ay) < 16 || ["lu", "mt", "cy"].includes(c)) && ax > 0 && bx < W)
      rings += `<circle class="ring" data-r="${c}" cx="${((ax + bx) / 2).toFixed(1)}" cy="${((ay + by) / 2).toFixed(1)}" r="${c === "cy" ? 26 : 14}"/>`;
  }
}
svg += rings + `</svg>\n`;
fs.writeFileSync(out, svg);
console.log("W", W, "H", H, "kb", (svg.length / 1024).toFixed(0), "rings", (rings.match(/data-r="(\w+)"/g) || []).join(" "));
