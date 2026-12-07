"""Zamiana jednostek (matematyka/jednostki).

Uruchom: python3 tools/material/gen_units.py — nadpisuje swoje zestawy w material/ (pozostałych nie rusza)."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import lib
import json, sys
from fractions import Fraction as F

def fmt(x):
    x = F(x)
    if x.denominator == 1: return str(x.numerator)
    s = f"{float(x):.3f}".rstrip("0").rstrip(".")
    return s.replace(".", ",")

def wrongs(ans):
    a = F(ans); out = []
    for w in (a * 10, a / 10, a * 100, a / 100):
        if w != a and w.denominator in (1, 2, 4, 5, 10) and 0 < w < 10**7 and "," not in fmt(w):
            out.append(fmt(w))
    return [w for w in dict.fromkeys(out)][:3]

def line(q, ans, hint):
    w = wrongs(ans)
    return f"{q} = {fmt(ans)}" + (f" | {', '.join(w)}" if w else "") + f" ; {hint}"

L = {"mm": 1, "cm": 10, "dm": 100, "m": 1000, "km": 1000000}
M = {"g": 1, "dag": 10, "kg": 1000, "t": 1000000}
T = {"s": 1, "min": 60, "h": 3600, "doba": 86400}
BASE = {
 ("cm","mm"):"1 cm to 10 mm", ("dm","cm"):"1 dm to 10 cm", ("m","cm"):"1 m to 100 cm", ("m","dm"):"1 m to 10 dm",
 ("km","m"):"1 km to 1000 m", ("m","mm"):"1 m to 1000 mm", ("dm","mm"):"1 dm to 100 mm",
 ("dag","g"):"1 dag to 10 g", ("kg","dag"):"1 kg to 100 dag", ("kg","g"):"1 kg to 1000 g", ("t","kg"):"1 t to 1000 kg",
 ("min","s"):"1 min to 60 s", ("h","min"):"1 h to 60 min", ("doba","h"):"1 doba to 24 h", ("h","s"):"1 h to 3600 s",
}
def hint(big, small): return BASE[(big, small)]

def conv(table, n, a, b, plural=None):
    """n jednostek a → ile b"""
    val = F(n) * table[a] / table[b]
    big, small = (a, b) if table[a] > table[b] else (b, a)
    unit_a = plural.get((a, n), a) if plural else a
    unit_b = plural.get((b, 0), b) if plural else b
    return line(f"{fmt(n)} {unit_a} to ___ {unit_b}", val, hint(big, small))

dl = [conv(L,*x) for x in [
 (1,"cm","mm"),(3,"cm","mm"),(1,"dm","cm"),(4,"dm","cm"),(1,"m","cm"),(2,"m","cm"),(1,"m","dm"),(5,"m","dm"),
 (1,"km","m"),(3,"km","m"),(1,"m","mm"),(50,"mm","cm"),(300,"cm","m"),(4000,"m","km"),(70,"cm","dm"),(F(1,2),"m","cm"),
 (F(3,2),"km","m"),(2,"dm","mm")]]
ms = [conv(M,*x) for x in [
 (1,"dag","g"),(5,"dag","g"),(1,"kg","dag"),(3,"kg","dag"),(1,"kg","g"),(2,"kg","g"),(1,"t","kg"),(4,"t","kg"),
 (60,"g","dag"),(500,"dag","kg"),(3000,"g","kg"),(2000,"kg","t"),(F(1,2),"kg","g"),(F(5,2),"kg","g")]]
DOBA = {("doba",2):"doby",("doba",3):"doby",("doba",0):"h"}
def tconv(n, a, b):
    val = F(n) * T[a] / T[b]
    big, small = (a, b) if T[a] > T[b] else (b, a)
    ua = {1:"doba",2:"doby",3:"doby"}.get(n, "dób") if a == "doba" else a
    ub = "dób" if b == "doba" else b
    return line(f"{fmt(n)} {ua} to ___ {ub}", val, hint(big, small))
cz = [tconv(*x) for x in [
 (1,"min","s"),(2,"min","s"),(1,"h","min"),(3,"h","min"),(1,"doba","h"),(2,"doba","h"),(120,"s","min"),(180,"min","h"),
 (48,"h","doba"),(F(1,2),"h","min"),(F(3,2),"h","min"),(1,"h","s"),(90,"s","min")]]
cz = [c.replace("90 s to ___ min = 1,5", "90 s to ___ min = 1,5") for c in cz]

def mixed(a, ua, b, ub, target, table, hint_):
    val = (F(a) * table[ua] + F(b) * table[ub]) / table[target]
    return line(f"{a} {ua} {b} {ub} to ___ {target}", val, hint_)
mx = [
 mixed(2,"m",35,"cm","cm",L,"2 m = 200 cm, 200 + 35"),
 mixed(1,"m",5,"cm","cm",L,"1 m = 100 cm, 100 + 5"),
 mixed(3,"cm",4,"mm","mm",L,"3 cm = 30 mm, 30 + 4"),
 mixed(1,"km",250,"m","m",L,"1 km = 1000 m, 1000 + 250"),
 mixed(4,"dm",2,"cm","cm",L,"4 dm = 40 cm, 40 + 2"),
 mixed(2,"kg",30,"dag","dag",M,"2 kg = 200 dag, 200 + 30"),
 mixed(1,"kg",200,"g","g",M,"1 kg = 1000 g, 1000 + 200"),
 mixed(3,"dag",5,"g","g",M,"3 dag = 30 g, 30 + 5"),
 mixed(2,"t",500,"kg","kg",M,"2 t = 2000 kg, 2000 + 500"),
 mixed(1,"h",15,"min","min",T,"1 h = 60 min, 60 + 15"),
 mixed(2,"min",10,"s","s",T,"2 min = 120 s, 120 + 10"),
 mixed(1,"doba",6,"h","h",T,"1 doba = 24 h, 24 + 6"),
 line("3 zł 50 gr to ___ gr", 350, "1 zł to 100 gr, 300 + 50"),
 line("1 zł 5 gr to ___ gr", 105, "1 zł to 100 gr, 100 + 5"),
 line("250 gr to ___ zł", F(5,2), "1 zł to 100 gr"),
 line("700 gr to ___ zł", 7, "1 zł to 100 gr"),
]
sets = [
 ("jd-dlugosc", "Długość: mm, cm, dm, m, km", dl),
 ("jd-masa", "Masa: g, dag, kg, t", ms),
 ("jd-czas", "Czas: s, min, h, doba", cz),
 ("jd-mieszane", "Mieszane i pieniądze (np. 2 m 35 cm, 3 zł 50 gr)", mx),
]
lib.write_sets([(sid, "jednostki", name, lines) for sid, name, lines in sets])
