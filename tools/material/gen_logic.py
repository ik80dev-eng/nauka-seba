"""Logika: matryce, ciągi, analogie, zagadki (w stylu testów Mensa).

Uruchom: python3 tools/material/gen_logic.py — nadpisuje swoje zestawy w material/ (pozostałych nie rusza)."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import lib
import json, sys, random
random.seed(52)

def L(q, answers, wrong=(), hint=""):
    assert "=" not in q, q
    answers = [str(a) for a in answers]; wrong = [str(w) for w in wrong]
    for x in answers + wrong:
        assert not any(c in x for c in "=|;,/"), x
    hint = hint.replace(";", " —")
    w = [x for x in dict.fromkeys(wrong) if x not in answers][:3]
    assert len(w) == 3, (q, w)
    return f"{q} = {' / '.join(answers)} | {', '.join(w)}" + (f" ; {hint}" if hint else "")

SH = {"o": "koło", "s": "kwadrat", "t": "trójkąt", "d": "romb", "x": "gwiazdka"}
SHP = {"o": "koła", "s": "kwadraty", "t": "trójkąty", "d": "romby", "x": "gwiazdki"}
FL = {"f": "pełne", "e": "puste", "h": "szare"}
F = lambda c: f"[figura {c}]"
def fig(shape, n, fill): return f"{shape}{n}{fill}"
def variants(correct, alts):
    """3 błędne figury: każda różni się od dobrej jedną cechą (kształt / liczba / wypełnienie)."""
    out = []
    for a in alts:
        if a != correct and a not in out: out.append(a)
    return out[:3]

# ---------- matryce 3×3 ----------
mat = []
def add_matrix(grid, hint):
    """grid: 3×3 kodów; ostatnia komórka to odpowiedź."""
    ans = grid[2][2]
    sh, n, fl = ans[0], ans[1], ans[2]
    others_sh = [x for x in "ostd" if x != sh]
    others_n = [x for x in "123" if x != n] + ["4"]
    others_fl = [x for x in "feh" if x != fl]
    alts = [others_sh[0] + n + fl, sh + others_n[0] + fl, sh + n + others_fl[0], others_sh[1] + n + fl, sh + others_n[1] + fl]
    random.shuffle(alts)
    rows = [" ".join(r) for r in grid]; rows[2] = " ".join(grid[2][:2] + ["?"])
    mat.append(L(f"[matryca {' / '.join(rows)}] Która figura pasuje w miejsce znaku zapytania?", [F(ans)], [F(a) for a in variants(ans, alts)], hint))

shapes = list("ostd"); fills = list("feh")
for _ in range(5):   # A: liczba rośnie w wierszu, kształt w wierszu stały
    s3 = random.sample(shapes, 3); f = random.choice(fills)
    add_matrix([[fig(s3[r], c + 1, f) for c in range(3)] for r in range(3)], f"w każdym wierszu figur przybywa: 1, 2, 3 — a każdy wiersz ma swój kształt")
for _ in range(5):   # B: kwadrat łaciński kształtów, liczba wg kolumny
    s3 = random.sample(shapes, 3); f = random.choice(fills); k = random.choice([1, 2])
    add_matrix([[fig(s3[(r + c * k) % 3 if False else (c + r) % 3], c + 1, f) for c in range(3)] for r in range(3)],
               f"w każdym wierszu i kolumnie jest raz {SH[s3[0]]}, raz {SH[s3[1]]} i raz {SH[s3[2]]} — liczba figur zależy od kolumny")
for _ in range(5):   # C: wypełnienie wg kolumny, kształt wg wiersza, liczba stała
    s3 = random.sample(shapes, 3); f3 = random.sample(fills, 3); n = random.choice([1, 2, 3])
    add_matrix([[fig(s3[r], n, f3[c]) for c in range(3)] for r in range(3)],
               f"kolumna mówi, jakie wypełnienie ({FL[f3[0]]}, {FL[f3[1]]}, {FL[f3[2]]}), a wiersz — jaki kształt")
for _ in range(5):   # D: kwadrat łaciński wypełnień i liczb, kształt stały
    sh = random.choice(shapes); f3 = random.sample(fills, 3)
    add_matrix([[fig(sh, (r + c) % 3 + 1, f3[(2 * r + c) % 3]) for c in range(3)] for r in range(3)],
               f"w każdym wierszu i kolumnie jest raz 1, raz 2 i raz 3 figury, i każde wypełnienie po jednym razie")
# E: strzałki obracają się o 90° zgodnie z zegarem, czytając wiersz po wierszu
DIRS = "NESW"; NAZ = {"N": "do góry", "E": "w prawo", "S": "w dół", "W": "w lewo"}
for start in range(4):
    for step, opis in ((1, "o ćwierć obrotu zgodnie z ruchem wskazówek zegara"), (3, "o ćwierć obrotu przeciwnie do ruchu wskazówek zegara")):
        if (start + step) % 2: continue
        g = [[f"a{DIRS[(start + (3 * r + c) * step) % 4]}{'f' if r == 1 else 'e'}" for c in range(3)] for r in range(3)]
        ans = g[2][2]
        alts = [f"a{d}e" for d in DIRS if f"a{d}e" != ans] + [ans[:2] + "f"]
        rows = [" ".join(r) for r in g]; rows[2] = " ".join(g[2][:2] + ["?"])
        mat.append(L(f"[matryca {' / '.join(rows)}] Która strzałka pasuje w miejsce znaku zapytania?", [F(ans)], [F(a) for a in alts],
                     f"czytaj wiersz po wierszu: każda następna strzałka obraca się {opis}, a środkowy wiersz jest pełny"))

# ---------- ciągi figur ----------
fseq = []
def add_seq(items, ans, wrong, hint, q="Co będzie dalej?"):
    fseq.append(L(f"[ciag {' '.join(items)} ?] {q}", [F(ans)], [F(w) for w in wrong], hint))
add_seq(["aNe", "aEe", "aSe", "aWe"], "aNe", ["aEe", "aSe", "aNf"], "strzałka obraca się w prawo: góra, prawo, dół, lewo — i znowu góra")
add_seq(["aNf", "aSf", "aNf", "aSf"], "aNf", ["aSf", "aEf", "aNe"], "na zmianę: w górę, w dół")
add_seq(["aEe", "aEe", "aSe", "aSe", "aWe"], "aWe", ["aNe", "aSe", "aEe"], "każdy kierunek dwa razy, obrót w prawo")
add_seq(["o1e", "o2e", "o3e"], "o4e", ["o3e", "o1e", "o4f"], "za każdym razem o jedno koło więcej")
add_seq(["s1f", "s1e", "s1f", "s1e"], "s1f", ["s1e", "s1h", "o1f"], "na zmianę pełny i pusty")
add_seq(["t1e", "t2h", "t3f", "t1e", "t2h"], "t3f", ["t3e", "t1e", "t2f"], "powtarza się trójka: 1 pusty, 2 szare, 3 pełne")
add_seq(["o1f", "s1f", "t1f", "o1f", "s1f"], "t1f", ["o1f", "d1f", "t1e"], "powtarza się: koło, kwadrat, trójkąt")
add_seq(["d4f", "d3f", "d2f"], "d1f", ["d4f", "d2f", "d1e"], "za każdym razem o jeden romb mniej")
add_seq(["o1e", "s2e", "t3e"], "d4e", ["o4e", "d3e", "t4e"], "kształt się zmienia (koło, kwadrat, trójkąt, romb), a figur przybywa o jedną")
add_seq(["x1e", "x1h", "x1f", "x2e", "x2h"], "x2f", ["x3e", "x2e", "x1f"], "wypełnienie: puste, szare, pełne — po pełnym przybywa gwiazdka")
add_seq(["aNe", "aNf", "aEe", "aEf", "aSe"], "aSf", ["aSe", "aWe", "aWf"], "każdy kierunek najpierw pusty, potem pełny; potem obrót w prawo")
add_seq(["s1e", "s1e", "s2e", "s2e", "s3e"], "s3e", ["s4e", "s2e", "s3f"], "każda liczba kwadratów pojawia się dwa razy")

# ---------- ciągi liczbowe ----------
num = []
def seq(xs, nxt, hint, extra=()):
    near = [nxt + 1, nxt - 1, nxt + 2, nxt - 2, nxt + 10] + list(extra)
    wr = [w for w in dict.fromkeys(near) if w != nxt and w > 0]
    random.shuffle(wr)
    wr = list(extra) + wr
    num.append(L(f"Jaka liczba będzie następna? {', '.join(map(str, xs))}, ___", [nxt], wr, hint))
seq([3, 7, 11, 15], 19, "za każdym razem +4")
seq([50, 44, 38, 32], 26, "za każdym razem −6")
seq([2, 4, 8, 16], 32, "za każdym razem razy 2", [24, 18])
seq([1, 3, 9, 27], 81, "za każdym razem razy 3", [54, 36])
seq([96, 48, 24, 12], 6, "za każdym razem połowa", [10, 3])
seq([1, 4, 9, 16, 25], 36, "kwadraty liczb: 1·1, 2·2, 3·3, 4·4, 5·5, 6·6", [30, 34])
seq([1, 2, 4, 7, 11], 16, "różnice rosną: +1, +2, +3, +4, +5", [15, 14])
seq([1, 1, 2, 3, 5, 8], 13, "każda liczba to suma dwóch poprzednich (ciąg Fibonacciego)", [11, 16])
seq([1, 3, 7, 15, 31], 63, "razy 2 i dodaj 1 (albo: różnice się podwajają 2, 4, 8, 16, 32)", [47, 62])
seq([2, 3, 5, 7, 11], 13, "liczby pierwsze — dzielą się tylko przez 1 i przez siebie", [15, 12])
seq([5, 8, 7, 10, 9], 12, "na zmianę: +3, −1", [11, 8])
seq([2, 10, 4, 9, 6, 8], 8, "dwa ciągi przeplatane: 2, 4, 6, 8 i 10, 9, 8", [7, 10])
seq([100, 91, 82, 73], 64, "za każdym razem −9", [63, 65])
seq([1, 8, 27, 64], 125, "sześciany: 1·1·1, 2·2·2, 3·3·3, 4·4·4, 5·5·5", [100, 81])
seq([3, 6, 5, 10, 9], 18, "na zmianę: razy 2, minus 1", [17, 13])
seq([1, 2, 6, 24], 120, "razy 2, razy 3, razy 4, razy 5", [48, 96])
seq([0, 3, 8, 15, 24], 35, "różnice: +3, +5, +7, +9, +11 (albo: kwadrat minus 1)", [33, 32])
seq([7, 14, 21, 28], 35, "tabliczka przez 7", [32, 42])
seq([81, 27, 9, 3], 1, "za każdym razem dzielimy przez 3", [0, 2])
seq([4, 6, 9, 13, 18], 24, "różnice rosną: +2, +3, +4, +5, +6", [23, 22])
seq([10, 20, 15, 30, 25], 50, "na zmianę: razy 2, minus 5", [35, 45])
seq([1, 4, 2, 8, 3, 12], 4, "dwa ciągi przeplatane: 1, 2, 3, 4 i 4, 8, 12", [16, 5])
seq([11, 22, 33, 44], 55, "wielokrotności 11", [54, 66])
seq([2, 5, 11, 23], 47, "razy 2 i dodaj 1", [46, 35])

# ---------- litery i szyfry ----------
AB = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
let = []
def lseq(xs, ans, wrong, hint):
    let.append(L(f"Co będzie dalej? {' '.join(xs)} ___ (alfabet: A B C D E … Z)", [ans], wrong, hint))
lseq(list("ACEG"), "I", ["H", "J", "K"], "co druga litera: A (b) C (d) E (f) G (h) I")
lseq(list("BEHK"), "N", ["M", "L", "O"], "co trzecia litera: B +3 E +3 H +3 K +3 N")
lseq(list("ZXVT"), "R", ["S", "Q", "U"], "od końca alfabetu, co druga litera")
lseq(list("ABDGK"), "P", ["O", "N", "M"], "odstępy rosną: +1, +2, +3, +4, +5")
lseq(["AZ", "BY", "CX"], "DW", ["DX", "EW", "DV"], "pierwsza litera idzie od początku alfabetu, druga od końca")
lseq(["A1", "C3", "E5"], "G7", ["F6", "G6", "H8"], "co druga litera i jej numer w alfabecie: A=1, C=3, E=5, G=7")
lseq(list("AABBBC"), "C", ["D", "B", "A"], "A dwa razy, B trzy razy, C… powinno być cztery razy")
lseq(["AB", "CD", "EF"], "GH", ["FG", "GI", "HI"], "pary kolejnych liter")
lseq(list("MNMOMP"), "M", ["Q", "N", "O"], "co druga litera to M, pomiędzy: N, O, P…")
lseq(["KOT", "LPU"], "MQV", ["MPV", "LQV", "MQU"], "każda litera przesuwa się o jedną dalej w alfabecie")
let += [
 L("Szyfr: każdą literę zamieniamy na następną w alfabecie (A→B, B→C…). KOT → LPU. Jak zaszyfrujesz PIES?", ["QJFT"], ["QJET", "OHDR", "PJFT"], "P→Q, I→J, E→F, S→T"),
 L("Szyfr: A→1, B→2, C→3… Jakie słowo to 4 15 7?", ["DOG"], ["CAT", "DOT", "BOG"], "4=D, 15=O, 7=G"),
 L("Szyfr: A→1, B→2, C→3… Ile wynosi suma liter słowa CAB?", [6], [5, 7, 312], "C=3, A=1, B=2 → 3+1+2"),
 L("Szyfr: słowa piszemy od tyłu. LOK to KOL. Jak zaszyfrować LAS?", ["SAL"], ["ASL", "LSA", "SLA"], "czytamy od końca: S, A, L"),
]

# ---------- analogie ----------
ana = [
 L("Ptak : gniazdo tak jak pszczoła : ___", ["ul"], ["mrowisko", "nora", "kwiat"], "gdzie mieszka"),
 L("Ręka : rękawiczka tak jak stopa : ___", ["skarpetka", "but"], ["kapelusz", "szalik", "pasek"], "co zakładamy na tę część ciała"),
 L("Gorący : zimny tak jak wysoki : ___", ["niski"], ["duży", "szeroki", "długi"], "przeciwieństwa"),
 L("Pies : szczeniak tak jak kot : ___", ["kocię", "kociak", "kotek"], ["piesek", "źrebię", "cielę"], "dorosłe zwierzę i jego młode"),
 L("Lekarz : szpital tak jak nauczyciel : ___", ["szkoła"], ["biblioteka", "sklep", "poczta"], "gdzie pracuje"),
 L("Ryba : woda tak jak ptak : ___", ["powietrze"], ["gniazdo", "drzewo", "ziemia"], "w czym się porusza"),
 L("Nożyczki : ciąć tak jak ołówek : ___", ["pisać", "rysować"], ["gumka", "czytać", "liczyć"], "do czego służy"),
 L("Dzień : noc tak jak lato : ___", ["zima"], ["jesień", "wiosna", "słońce"], "przeciwieństwa"),
 L("3 : 9 tak jak 4 : ___", [16], [12, 8, 20], "liczba razy ona sama: 3·3 = 9, 4·4 = 16"),
 L("2 : 6 tak jak 5 : ___", [15], [10, 25, 11], "razy 3"),
 L("Kwadrat : sześcian tak jak koło : ___", ["kula"], ["walec", "stożek", "okrąg"], "figura płaska i bryła"),
 L("Minuta : godzina tak jak dzień : ___", ["tydzień"], ["sekunda", "noc", "poranek"], "część i większa całość"),
 L("Oko : widzieć tak jak ucho : ___", ["słyszeć"], ["mówić", "patrzeć", "czuć"], "do czego służy"),
 L("Malarz : pędzel tak jak pisarz : ___", ["pióro", "długopis"], ["książka", "farba", "obraz"], "narzędzie pracy"),
 L("Krowa : mleko tak jak kura : ___", ["jajko", "jajka"], ["pióro", "kurczak", "ziarno"], "co daje"),
 L("Wróbel : ptak tak jak karp : ___", ["ryba"], ["rzeka", "płetwa", "staw"], "do jakiej grupy należy"),
 L("Polska : Warszawa tak jak Francja : ___", ["Paryż"], ["Berlin", "Londyn", "Rzym"], "stolica"),
 L("Temperatura : termometr tak jak czas : ___", ["zegar"], ["waga", "linijka", "kompas"], "czym mierzymy"),
 L("Lewo : prawo tak jak góra : ___", ["dół"], ["bok", "szczyt", "przód"], "przeciwieństwa"),
 L("Litera : słowo tak jak słowo : ___", ["zdanie"], ["litera", "alfabet", "głoska"], "z czego się składa"),
 L("Mały : malutki tak jak duży : ___", ["ogromny", "olbrzymi"], ["mały", "średni", "wysoki"], "to samo, tylko bardziej"),
 L("10 : 5 tak jak 8 : ___", [4], [3, 6, 16], "połowa"),
]

# ---------- co nie pasuje ----------
odd = []
def O(items, ans, hint):
    odd.append(L(f"Co nie pasuje? {', '.join(items)}", [ans], [x for x in items if x != ans], hint))
O(["jabłko", "gruszka", "marchewka", "śliwka"], "marchewka", "marchewka to warzywo, reszta to owoce")
O(["2", "4", "7", "8"], "7", "7 jest nieparzysta")
O(["9", "16", "20", "25"], "20", "20 nie jest kwadratem liczby (3·3, 4·4, 5·5)")
O(["11", "13", "15", "17"], "15", "15 = 3·5, pozostałe to liczby pierwsze")
O(["trójkąt", "kwadrat", "sześcian", "prostokąt"], "sześcian", "sześcian to bryła, reszta to figury płaskie")
O(["Wisła", "Odra", "Bałtyk", "Warta"], "Bałtyk", "Bałtyk to morze, reszta to rzeki")
O(["pies", "kot", "wróbel", "chomik"], "wróbel", "wróbel to ptak, reszta to ssaki")
O(["styczeń", "luty", "czerwiec", "wtorek"], "wtorek", "wtorek to dzień tygodnia")
O(["skrzypce", "gitara", "bęben", "wiolonczela"], "bęben", "bęben nie ma strun")
O(["kilogram", "metr", "gram", "tona"], "metr", "metr mierzy długość, reszta to masa")
O(["21", "35", "49", "54"], "54", "54 nie dzieli się przez 7")
O(["Mars", "Księżyc", "Jowisz", "Wenus"], "Księżyc", "Księżyc nie jest planetą")
O(["biegać", "skakać", "szybki", "pływać"], "szybki", "szybki to przymiotnik, reszta to czynności")
O(["ołówek", "kredka", "długopis", "gumka"], "gumka", "gumką się nie pisze")
O(["rower", "hulajnoga", "samochód", "deskorolka"], "samochód", "samochód ma silnik")
O(["oko", "ucho", "nos", "kolano"], "kolano", "kolano nie jest na głowie")
O(["Kraków", "Gdańsk", "Warszawa", "Praga"], "Praga", "Praga leży w Czechach")
O(["RADAR", "KAJAK", "KOTEK", "ANNA"], "KOTEK", "pozostałe czyta się tak samo od tyłu")
O(["8", "27", "64", "100"], "100", "pozostałe to sześciany: 2·2·2, 3·3·3, 4·4·4")
O(["wieloryb", "rekin", "delfin", "foka"], "rekin", "rekin to ryba, reszta to ssaki")

# ---------- zagadki logiczne ----------
zag = [
 L("Ala jest wyższa od Basi. Basia jest wyższa od Celiny. Kto jest najniższy?", ["Celina"], ["Ala", "Basia", "nie wiadomo"], "Ala > Basia > Celina"),
 L("Tomek jest starszy od Jacka, a Jacek jest starszy od Piotra. Kto jest najstarszy?", ["Tomek"], ["Jacek", "Piotr", "nie wiadomo"], "Tomek > Jacek > Piotr"),
 L("Wszystkie koty mają wąsy. Mruczek jest kotem. Czy Mruczek ma wąsy?", ["tak"], ["nie", "nie wiadomo", "tylko czasem"], "skoro każdy kot ma wąsy, to Mruczek też"),
 L("Wszystkie róże są kwiatami. Niektóre kwiaty szybko więdną. Czy z tego wynika, że wszystkie róże szybko więdną?", ["nie"], ["tak", "tylko czerwone", "tylko zimą"], "„niektóre kwiaty” to nie muszą być róże"),
 L("W klasie jest 12 dziewczynek i dwa razy więcej chłopców. Ilu uczniów jest w klasie?", [36], [24, 14, 48], "chłopców 24, razem 12 + 24"),
 L("Tata ma 40 lat, a syn 10. Za ile lat tata będzie 3 razy starszy od syna?", [5], [10, 3, 20], "za 5 lat: 45 i 15, a 45 = 3·15"),
 L("Jeśli wczoraj był poniedziałek, to jaki dzień będzie pojutrze?", ["czwartek"], ["środa", "piątek", "wtorek"], "dziś wtorek, jutro środa, pojutrze czwartek"),
 L("Ślimak wspina się na słup wysokości 5 m. W dzień wchodzi 3 m, w nocy zsuwa się 2 m. Którego dnia dotrze na szczyt?", [3, "trzeciego"], [5, 4, 2], "po 1. dniu i nocy: 1 m, po 2.: 2 m, 3. dnia: 2 + 3 = 5 m — szczyt, zanim zsunie się w nocy"),
 L("W szufladzie są 4 czerwone i 4 niebieskie skarpetki. Ile trzeba wyjąć po ciemku, żeby mieć na pewno dwie w tym samym kolorze?", [3], [2, 5, 8], "dwie mogą być różne, ale trzecia na pewno pasuje do jednej z nich"),
 L("Mama ma trzy córki, a każda córka ma jednego brata. Ile dzieci ma mama?", [4], [6, 3, 5], "wszystkie córki mają tego samego brata"),
 L("Cegła waży 1 kg i jeszcze pół cegły. Ile kilogramów waży cała cegła?", [2], ["1.5", 1, 3], "pół cegły = 1 kg, więc cała = 2 kg"),
 L("Ile nóg mają razem 3 kury i 2 psy?", [14], [10, 12, 20], "3·2 + 2·4"),
 L("A mówi: „B kłamie”. B mówi: „C kłamie”. C mówi: „A i B kłamią”. Kto mówi prawdę?", ["B"], ["A", "C", "nikt"], "gdyby C mówił prawdę, A kłamałby, więc B mówiłby prawdę — sprzeczność. Więc C kłamie, B mówi prawdę, A kłamie"),
 L("Ania, Bartek i Celina siedzą w rzędzie. Bartek nie siedzi na końcu. Kto siedzi w środku?", ["Bartek"], ["Ania", "Celina", "nie wiadomo"], "jeśli nie na końcu, to w środku"),
 L("Liczba dwucyfrowa: suma cyfr to 9, a pierwsza cyfra jest 2 razy większa od drugiej. Jaka to liczba?", [63], [36, 72, 81], "6 + 3 = 9 i 6 = 2·3"),
 L("Pięć maszyn robi pięć zabawek w pięć minut. Ile minut potrzebuje 100 maszyn na 100 zabawek?", [5], [100, 20, 1], "jedna maszyna robi jedną zabawkę w 5 minut"),
 L("Ola stoi w kolejce piąta od początku i piąta od końca. Ile osób stoi w kolejce?", [9], [10, 8, 11], "4 przed nią + Ola + 4 za nią"),
 L("Zosia przeczytała połowę książki i jeszcze 20 stron. Zostało jej 30 stron. Ile stron ma książka?", [100], [50, 80, 60], "druga połowa = 20 + 30 = 50 stron"),
 L("Trzy koty łapią trzy myszy w trzy minuty. Ile myszy złapie 6 kotów w 6 minut?", [12], [6, 9, 36], "1 kot łapie 1 mysz w 3 minuty → w 6 minut 2 myszy, 6 kotów: 12"),
 L("Kasia ma tyle samo braci, co sióstr. Jej brat ma dwa razy więcej sióstr niż braci. Ile dzieci jest w rodzinie?", [7], [6, 5, 8], "4 dziewczynki i 3 chłopców: Kasia ma 3 siostry i 3 braci, brat ma 4 siostry i 2 braci"),
 L("Pociąg ma 6 wagonów. Ile wagonów jest między wagonem 2 a wagonem 5?", [2], [3, 4, 1], "między nimi są wagony 3 i 4"),
 L("Z kranu kapie i co minutę poziom wody w wannie się podwaja. Wanna jest pełna po 10 minutach. Po ilu minutach była pełna w połowie?", [9], [5, 8, 2], "minutę przed pełną — bo potem się podwoiło"),
 L("Ile jest prostokątów na tablicy szachowej 2×1 (dwa kwadraty obok siebie)?", [3], [2, 1, 4], "dwa małe kwadraty i jeden duży prostokąt z obu"),
 L("Jestem liczbą. Jeśli mnie podwoisz i dodasz 4, wyjdzie 20. Jaka to liczba?", [8], [12, 10, 6], "20 − 4 = 16, 16 : 2 = 8"),
]

sets = [("lg-matryce", "mensa-figury", "Matryce 3×3: co w miejsce znaku zapytania?", mat),
        ("lg-ciagi-figur", "mensa-figury", "Ciągi figur: co dalej?", fseq),
        ("lg-ciagi-liczb", "mensa-liczby", "Ciągi liczbowe", num),
        ("lg-litery", "mensa-liczby", "Ciągi liter i szyfry", let),
        ("lg-analogie", "mensa-slowa", "Analogie: A ma się do B tak jak C do …", ana),
        ("lg-nie-pasuje", "mensa-slowa", "Co nie pasuje?", odd),
        ("lg-zagadki", "mensa-zagadki", "Zagadki logiczne", zag)]
lib.write_sets(sets, dedupe=True)
