"""Data i czas, kierunki świata.

Uruchom: python3 tools/material/gen_time.py — nadpisuje swoje zestawy w material/ (pozostałych nie rusza)."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import lib
import json, sys, datetime as dt

def L(q, answers, wrong=(), hint=""):
    assert "=" not in q, q
    for x in list(answers) + list(wrong):
        assert not any(c in x for c in "=|;,/"), x
    w = [x for x in dict.fromkeys(wrong) if x not in answers][:3]
    return f"{q} = {' / '.join(answers)}" + (f" | {', '.join(w)}" if w else "") + (f" ; {hint}" if hint else "")

def hm(h, m): return f"{h}:{m:02d}"
def both(h, m):
    h12 = h % 12 or 12
    return [hm(h12, m)] + ([hm(h12 + 12, m)] if h12 != 12 else [])

# --- Zegar (analogowy) ---
zegar = []
for h, m in [(3,0),(6,30),(9,15),(12,45),(7,20),(10,50),(4,5),(1,35),(11,40),(2,10),(8,25),(5,55),(6,0),(12,30)]:
    wrong = [hm(h % 12 + 1, m), hm((h - 2) % 12 + 1, m)]
    if m: wrong.insert(1, hm(h, (60 - m) % 60))
    if m == 30: wrong.insert(0, hm(h % 12 + 1, 30))
    if m == 0: wrong.insert(0, hm(12 if h == 12 else h, 0).replace(f"{h}:00", f"12:{h*5:02d}"))
    hint = ("duża wskazówka na 12 — pełna godzina" if m == 0 else
            f"duża wskazówka na {m // 5 or 12} → {m} min; mała wskazówka minęła {h}")
    zegar.append(L(f"[zegar {hm(h, m)}] Która godzina?", both(h, m), wrong, hint))

# --- Godziny: zegar 24-godzinny i słowa ---
GEN = {1:"pierwszej",2:"drugiej",3:"trzeciej",4:"czwartej",5:"piątej",6:"szóstej",7:"siódmej",8:"ósmej",9:"dziewiątej",10:"dziesiątej",11:"jedenastej",12:"dwunastej"}
NOM = {1:"pierwsza",2:"druga",3:"trzecia",4:"czwarta",5:"piąta",6:"szósta",7:"siódma",8:"ósma",9:"dziewiąta",10:"dziesiąta",11:"jedenasta",12:"dwunasta"}
godz = [
 L("Wpół do czwartej to ___", both(3,30), ["4:30","3:00"], "wpół do czwartej = pół godziny przed czwartą"),
 L("Wpół do ósmej to ___", both(7,30), ["8:30","7:00"], "wpół do ósmej = pół godziny przed ósmą"),
 L("Kwadrans po ósmej to ___", both(8,15), ["8:45","7:15"], "kwadrans = 15 minut, po ósmej = 8 + 15 min"),
 L("Za kwadrans dziewiąta to ___", both(8,45), ["9:15","9:45"], "15 minut przed dziewiątą"),
 L("Za pięć dwunasta to ___", ["11:55","23:55"], ["12:05","12:55"], "5 minut przed dwunastą"),
 L("Dziesięć po siódmej to ___", both(7,10), ["7:50","6:10"], "7 + 10 minut"),
 L("Za dwadzieścia trzecia to ___", both(2,40), ["3:20","3:40"], "20 minut przed trzecią"),
 L("17:00 to godzina ___ po południu", ["5","piąta"], ["7","3"], "17 − 12 = 5"),
 L("21:00 to godzina ___ wieczorem", ["9","dziewiąta"], ["11","8"], "21 − 12 = 9"),
 L("14:30 to wpół do ___ po południu", ["trzeciej","3"], ["drugiej","czwartej"], "14:30 = 2:30, pół godziny przed trzecią"),
 L("Ósma wieczorem na zegarze 24-godzinnym to ___", ["20:00"], ["8:00","18:00"], "8 + 12 = 20"),
 L("Szósta rano na zegarze 24-godzinnym to ___", ["6:00","06:00"], ["18:00","16:00"], "rano — bez dodawania 12"),
 L("Trzecia po południu na zegarze 24-godzinnym to ___", ["15:00"], ["13:00","3:00"], "3 + 12 = 15"),
 L("Północ na zegarze 24-godzinnym to ___", ["0:00","00:00","24:00"], ["12:00"], "północ = koniec i początek doby"),
 L("Południe na zegarze 24-godzinnym to ___", ["12:00"], ["0:00","24:00"], "południe = środek dnia"),
 L("Ile minut ma kwadrans? ___", ["15"], ["25","30"], "kwadrans = ćwierć godziny"),
 L("Ile minut ma pół godziny? ___", ["30"], ["50","15"], "60 : 2"),
]

# --- Upływ czasu ---
def t(s): h, m = map(int, s.split(":")); return dt.datetime(2025,1,1,h,m)
def mins(a, b):
    d = (t(b) - t(a)).total_seconds() // 60
    return int(d % (24*60))
def plus(a, mm): x = t(a) + dt.timedelta(minutes=mm); return hm(x.hour, x.minute)
def naive(a, b): return str(int(b.replace(":","")) - int(a.replace(":","")))
upl = []
for a, b in [("8:15","9:40"),("7:50","8:20"),("10:45","11:30"),("14:40","16:05"),("12:20","13:05")]:
    d = mins(a, b)
    upl.append(L(f"Od {a} do {b} mija ___ min", [str(d)], [naive(a, b), str(d + 10), str(d - 10)],
                 f"do pełnej godziny i dalej: {a} → {plus(a, 60 - t(a).minute)} → {b}"))
for start, dur, what in [("8:00",45,"Lekcja zaczyna się o 8:00 i trwa 45 min"),("18:30",105,"Film zaczyna się o 18:30 i trwa 1 h 45 min"),
                         ("17:00",90,"Mecz zaczyna się o 17:00 i trwa 90 min"),("9:40",35,"Wycieczka rowerowa zaczyna się o 9:40 i trwa 35 min")]:
    end = plus(start, dur)
    upl.append(L(f"{what}. Kończy się o ___", [end], [plus(start, dur + 60), plus(start, dur - 30), f"{t(start).hour}:{t(start).minute + dur % 60}" if t(start).minute + dur % 60 >= 60 else plus(start, dur + 10)],
                 f"{start} + {dur // 60} h {dur % 60} min" if dur >= 60 else f"{start} + {dur} min"))
upl += [
 L("Przerwa trwa 10 min i kończy się o 9:55. Zaczęła się o ___", ["9:45"], ["10:05","9:50"], "9:55 − 10 min"),
 L("Jest 11:50. Za 25 min będzie ___", [plus("11:50",25)], ["11:75","12:25"], "11:50 + 10 min = 12:00, + 15 min"),
 L("Jest 15:10. 40 min temu była ___", [plus("15:10",-40)], ["14:70","15:50"], "15:10 − 10 min = 15:00, − 30 min"),
 L("Od 21:00 do 7:00 rano mija ___ h", [str(mins("21:00","7:00")//60)], ["14","8"], "21 → 24 to 3 h, 0 → 7 to 7 h"),
 L("Seba zasypia o 21:30 i wstaje o 7:00. Śpi ___", ["9 h 30 min","9 h 30","570 min"], ["10 h 30 min","8 h 30 min"], "21:30 → 24:00 to 2 h 30 min, plus 7 h"),
 L("Od 22:30 do 6:30 rano mija ___ h", [str(mins("22:30","6:30")//60)], ["16","9"], "22:30 → 0:30 to 2 h, potem 6 h"),
]

# --- Kalendarz ---
DNI = ["poniedziałek","wtorek","środa","czwartek","piątek","sobota","niedziela"]
MIES = ["stycznia","lutego","marca","kwietnia","maja","czerwca","lipca","sierpnia","września","października","listopada","grudnia"]
MIES_M = ["styczeń","luty","marzec","kwiecień","maj","czerwiec","lipiec","sierpień","wrzesień","październik","listopad","grudzień"]
def day(i): return DNI[i % 7]
kal = []
for d0, off, txt in [(0,1,"Jutro będzie"),(0,2,"Pojutrze będzie"),(4,1,"Jutro będzie"),(5,2,"Pojutrze będzie"),
                     (2,-1,"Wczoraj był dzień:"),(0,-2,"Przedwczoraj był dzień:"),(6,1,"Jutro będzie"),(2,3,"Za 3 dni będzie"),
                     (4,7,"Za tydzień będzie"),(3,-3,"3 dni temu był dzień:")]:
    ans = day(d0 + off)
    kal.append(L(f"Dziś jest {DNI[d0]}. {txt} ___", [ans], [day(d0 + off + 1), day(d0 + off - 1), day(d0 - off)],
                 {1:"jutro = 1 dzień później",2:"pojutrze = 2 dni później",-1:"wczoraj = 1 dzień wcześniej",-2:"przedwczoraj = 2 dni wcześniej",7:"tydzień ma 7 dni"}.get(off, "policz dni po kolei")))
kal.append(L("Wczoraj był piątek. Jutro będzie ___", ["niedziela"], ["sobota","poniedziałek"], "dziś jest sobota"))
kal.append(L("Pojutrze będzie środa. Dziś jest ___", ["poniedziałek"], ["wtorek","piątek"], "2 dni przed środą"))
def dfmt(x): return f"{x.day} {MIES[x.month-1]}"
for (m, d), off, txt, extra in [((4,30),1,"Jutro będzie",["31 kwietnia","1 kwietnia"]),((12,31),1,"Jutro będzie",["32 grudnia","1 grudnia"]),
                                ((2,28),2,"Pojutrze będzie",["30 lutego","1 marca"]),((6,30),2,"Pojutrze będzie",["32 czerwca","1 lipca"]),
                                ((3,1),-1,"Wczoraj był",["30 lutego","31 lutego"])]:
    x = dt.date(2025, m, d); y = x + dt.timedelta(days=off)
    kal.append(L(f"Dziś jest {dfmt(x)}{' (rok nie jest przestępny)' if m in (2,3) else ''}. {txt} ___", [dfmt(y)], extra,
                 "luty ma 28 dni" if off < 0 else f"{MIES_M[m-1]} ma {(dt.date(2025, m % 12 + 1, 1) - dt.timedelta(days=1)).day if m != 12 else 31} dni"))
for mi in [3,4,8,10,6]:
    n = ((dt.date(2025, mi + 2, 1) if mi < 11 else dt.date(2026, 1, 1)) - dt.timedelta(days=1)).day
    kal.append(L(f"Ile dni ma {MIES_M[mi]}? ___", [str(n)], [str(30 if n == 31 else 31), "28"], "knykcie: miesiąc na knykciu ma 31 dni"))
kal.append(L("Ile dni ma luty w roku, który nie jest przestępny? ___", ["28"], ["29","30"], "w roku przestępnym 29"))
for (m1,d1),(m2,d2) in [((5,3),(5,10)),((3,25),(4,2)),((12,20),(12,24)),((1,28),(2,3))]:
    a = dt.date(2025,m1,d1); b = dt.date(2025,m2,d2); n = (b - a).days
    kal.append(L(f"Ile dni mija od {dfmt(a)} do {dfmt(b)}? ___", [str(n)], [str(n+1), str(n-1)], "policz, ile razy przejdziesz do następnego dnia"))
kal += [
 L("Ile dni ma tydzień? ___", ["7"], ["5","10"]),
 L("Ile tygodni to 21 dni? ___", ["3"], ["2","4"], "21 : 7"),
 L("Ile miesięcy ma rok? ___", ["12"], ["10","4"]),
 L("Jaki miesiąc jest po październiku? ___", ["listopad"], ["wrzesień","grudzień"]),
 L("Teraz jest listopad. Za 3 miesiące będzie ___", ["luty"], ["styczeń","marzec"], "listopad → grudzień → styczeń → luty"),
 L("Teraz jest marzec. 2 miesiące temu był ___", ["styczeń"], ["luty","maj"], "marzec → luty → styczeń"),
]

# --- Kierunki świata ---
NAZWY = {"🏠":("dom","domu"),"🏫":("szkoła","szkoły"),"🌳":("park","parku"),"⛪":("kościół","kościoła"),"🏪":("sklep","sklepu"),
         "⚽":("boisko","boiska"),"🦆":("staw","stawu"),"📮":("poczta","poczty"),"🏥":("szpital","szpitala")}
DIR = {(0,-1):"północ",(0,1):"południe",(1,0):"wschód",(-1,0):"zachód",(1,-1):"północny wschód",(-1,-1):"północny zachód",(1,1):"południowy wschód",(-1,1):"południowy zachód"}
NEIGH = {"północ":["południe","północny wschód","północny zachód"],"południe":["północ","południowy wschód","południowy zachód"],
         "wschód":["zachód","północny wschód","południowy wschód"],"zachód":["wschód","północny zachód","południowy zachód"],
         "północny wschód":["południowy zachód","północny zachód","wschód"],"północny zachód":["południowy wschód","północny wschód","zachód"],
         "południowy wschód":["północny zachód","południowy zachód","wschód"],"południowy zachód":["północny wschód","południowy wschód","zachód"]}
ABBR = {"północ":"N","południe":"S","wschód":"E","zachód":"W","północny wschód":"NE","północny zachód":"NW","południowy wschód":"SE","południowy zachód":"SW"}
def sign(v): return (v > 0) - (v < 0)
podst = [
 L("Na mapie północ jest zwykle na ___", ["górze","u góry"], ["dole","prawo"], "na mapie: góra = północ"),
 L("Na mapie południe jest na ___", ["dole","u dołu"], ["górze","lewo"], "przeciwnie do północy"),
 L("Na mapie wschód jest po ___ stronie", ["prawej"], ["lewej"], "N u góry → E po prawej"),
 L("Na mapie zachód jest po ___ stronie", ["lewej"], ["prawej"], "N u góry → W po lewej"),
 L("Słońce wschodzi na ___", ["wschodzie"], ["zachodzie","północy"], "wschód — tam słońce wschodzi"),
 L("Słońce zachodzi na ___", ["zachodzie"], ["wschodzie","południu"], "zachód — tam słońce zachodzi"),
 L("W Polsce w południe Słońce jest na ___", ["południu"], ["północy","wschodzie"], "stąd nazwa: południe"),
 L("Igła kompasu wskazuje ___", ["północ"], ["południe","wschód"], "czerwony koniec igły → północ"),
 L("Przeciwny kierunek do północy to ___", ["południe"], ["wschód","zachód"]),
 L("Przeciwny kierunek do wschodu to ___", ["zachód"], ["północ","południe"]),
 L("Skrót N oznacza ___", ["północ"], ["południe","zachód"], "N = North"),
 L("Skrót S oznacza ___", ["południe"], ["północ","wschód"], "S = South"),
 L("Skrót E oznacza ___", ["wschód"], ["zachód","północ"], "E = East"),
 L("Skrót W oznacza ___", ["zachód"], ["wschód","południe"], "W = West"),
 L("Kierunek między północą a wschodem to ___", ["północny wschód"], ["północny zachód","południowy wschód"], "NE"),
 L("Kierunek między południem a zachodem to ___", ["południowy zachód"], ["południowy wschód","północny zachód"], "SW"),
 L("Skrót NW oznacza ___", ["północny zachód"], ["północny wschód","południowy zachód"], "N + W"),
 L("Skrót SE oznacza ___", ["południowy wschód"], ["południowy zachód","północny wschód"], "S + E"),
]
TURN = ["północ","wschód","południe","zachód"]
for face in TURN:
    i = TURN.index(face)
    podst.append(L(f"Stoisz twarzą na {face}. Po prawej ręce masz ___", [TURN[(i+1)%4]], [TURN[(i+3)%4], TURN[(i+2)%4]], "zgodnie ze wskazówkami zegara: N → E → S → W"))
for face in ["północ","wschód"]:
    i = TURN.index(face)
    podst.append(L(f"Stoisz twarzą na {face}. Po lewej ręce masz ___", [TURN[(i+3)%4]], [TURN[(i+1)%4], TURN[(i+2)%4]], "w lewo = przeciwnie do wskazówek zegara"))
    podst.append(L(f"Stoisz twarzą na {face}. Za plecami masz ___", [TURN[(i+2)%4]], [TURN[(i+1)%4], TURN[(i+3)%4]], "za plecami = kierunek przeciwny"))
for go, turn in [("północ","prawo"),("zachód","lewo"),("południe","prawo"),("wschód","lewo")]:
    i = TURN.index(go); j = (i + (1 if turn == "prawo" else 3)) % 4
    podst.append(L(f"Idziesz na {go} i skręcasz w {turn}. Teraz idziesz na ___", [TURN[j]], [TURN[(j+2)%4], TURN[(i+2)%4] if (i+2)%4 != j else TURN[i]], "w prawo: N → E → S → W" if turn == "prawo" else "w lewo: N → W → S → E"))
podst.append(L("Idziesz na zachód i zawracasz. Teraz idziesz na ___", ["wschód"], ["północ","zachód"], "zawrócić = iść w przeciwną stronę"))

MAPY = [
 ["🏫 · 🌳", "· 🏠 ·", "⛪ · 🏪"],
 ["⚽ 🦆 ·", "📮 🏠 🏫", "· · 🏥"],
 ["· 🏪 ·", "🌳 🏫 ⚽", "🏠 · ⛪"],
 ["🦆 · 📮", "· 🌳 ·", "🏥 🏠 ·"],
]
mapa_q = []; mapa_co = []
for rows in MAPY:
    grid = [r.split() for r in rows]
    pos = {c:(x,y) for y,r in enumerate(grid) for x,c in enumerate(r) if c != "·"}
    marker = "[mapa " + "/".join(rows) + "]"
    center = grid[1][1] if grid[1][1] != "·" else "🏠"
    ref = center if center != "·" else list(pos)[0]
    rx, ry = pos[ref]
    for c,(x,y) in pos.items():
        if c == ref: continue
        d = DIR[(sign(x-rx), sign(y-ry))]
        mapa_q.append(L(f"{marker} {NAZWY[c][0].capitalize()} jest na ___ od {NAZWY[ref][1]}", [d, ABBR[d]], NEIGH[d], "na mapie: góra = N, dół = S, prawo = E, lewo = W"))
    # odwrotnie: X względem innych
    others = [c for c in pos if c != ref]
    a, b = others[0], others[-1]
    (ax, ay), (bx, by) = pos[a], pos[b]
    d = DIR[(sign(ax-bx), sign(ay-by))]
    mapa_q.append(L(f"{marker} {NAZWY[a][0].capitalize()} jest na ___ od {NAZWY[b][1]}", [d, ABBR[d]], NEIGH[d], "patrz od drugiego obiektu"))
    for c,(x,y) in pos.items():
        if c == ref: continue
        if abs(x-rx) <= 1 and abs(y-ry) <= 1:
            d = DIR[(x-rx, y-ry)]
            wrong = [NAZWY[o][0] for o in pos if o not in (c, ref)]
            mapa_co.append(L(f"{marker} Co jest na {d} od {NAZWY[ref][1]}? ___", [NAZWY[c][0]], wrong, f"od {NAZWY[ref][1]} idź w stronę: {d}"))

sets = [("cz-zegar","czas","Zegar: która godzina?",zegar),("cz-godziny","czas","Godziny: wpół do, kwadrans, zegar 24-godzinny",godz),
        ("cz-uplyw","czas","Upływ czasu: ile minut, o której",upl),("cz-kalendarz","czas","Kalendarz: jutro, pojutrze, ile dni",kal),
        ("kr-podstawy","kierunki","Kierunki: kompas, Słońce, prawa i lewa ręka",podst),("kr-mapa","kierunki","Na mapie: X jest na ___ od Y",mapa_q),
        ("kr-co","kierunki","Na mapie: co jest na ___ od Y?",mapa_co)]
lib.write_sets(sets)
