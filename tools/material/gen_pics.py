"""Obrazki: mapa i flagi Europy, słówka z obrazków, zegary.

Uruchom: python3 tools/material/gen_pics.py — nadpisuje swoje zestawy w material/ (pozostałych nie rusza)."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import lib
import json, sys, random
random.seed(7)

def L(q, answers, wrong=(), hint=""):
    assert "=" not in q, q
    for x in list(answers) + list(wrong):
        assert not any(c in x for c in "=|;,/"), x
    w = [x for x in dict.fromkeys(wrong) if x not in answers][:3]
    return f"{q} = {' / '.join(answers)}" + (f" | {', '.join(w)}" if w else "") + (f" ; {hint}" if hint else "")

# ---------- Europa ----------
# kod: (nazwy, stolica, sąsiedzi do mapy, podobne flagi, opis flagi)
K = {
 "pl": (["Polska"], "Warszawa", "de cz sk ua by lt", "mc id at", "biało-czerwona: biały na górze"),
 "de": (["Niemcy"], "Berlin", "pl cz at ch fr nl be dk", "be be at", "czarny, czerwony, złoty — poziomo"),
 "cz": (["Czechy","Republika Czeska"], "Praga", "pl de at sk", "sk ru si", "niebieski trójkąt przy maszcie"),
 "sk": (["Słowacja"], "Bratysława", "pl cz at hu ua", "si ru cz", "biały, niebieski, czerwony + herb z krzyżem"),
 "ua": (["Ukraina"], "Kijów", "pl sk hu ro md by ru", "se ro ee", "niebieski nad żółtym — niebo nad polem zboża"),
 "by": (["Białoruś"], "Mińsk", "pl lt lv ru ua", "lt ru ua", "czerwony i zielony z wzorem przy maszcie"),
 "lt": (["Litwa"], "Wilno", "lv by pl ru", "ee lv by", "żółty, zielony, czerwony — poziomo"),
 "lv": (["Łotwa"], "Ryga", "ee lt by ru", "at pl lt", "ciemnoczerwona z białym paskiem"),
 "ee": (["Estonia"], "Tallin", "lv ru fi", "lt lv fi", "niebieski, czarny, biały — poziomo"),
 "ru": (["Rosja"], "Moskwa", "ua by ee lv fi", "si sk rs", "biały, niebieski, czerwony — bez herbu"),
 "fi": (["Finlandia"], "Helsinki", "se no ru ee", "se is dk", "niebieski krzyż na białym"),
 "se": (["Szwecja"], "Sztokholm", "no fi dk", "fi dk no", "żółty krzyż na niebieskim"),
 "no": (["Norwegia"], "Oslo", "se fi dk", "is dk fi", "niebiesko-biały krzyż na czerwonym"),
 "dk": (["Dania"], "Kopenhaga", "de se no", "no ch se", "biały krzyż na czerwonym"),
 "is": (["Islandia"], "Reykjavik", "no gb ie", "no fi se", "czerwono-biały krzyż na niebieskim"),
 "gb": (["Wielka Brytania","Zjednoczone Królestwo"], "Londyn", "ie fr nl no", "is no fr", "Union Jack: krzyże na niebieskim"),
 "ie": (["Irlandia"], "Dublin", "gb is fr", "it fr be", "zielony, biały, pomarańczowy — pionowo"),
 "fr": (["Francja"], "Paryż", "es be de ch it lu", "nl lu it", "niebieski, biały, czerwony — pionowo"),
 "es": (["Hiszpania"], "Madryt", "pt fr ad", "pt ad it", "czerwony, szeroki żółty, czerwony + herb"),
 "pt": (["Portugalia"], "Lizbona", "es fr ad", "es it ie", "zielony i czerwony + tarcza herbowa"),
 "it": (["Włochy"], "Rzym", "fr ch at si sm", "ie fr hu", "zielony, biały, czerwony — pionowo"),
 "nl": (["Holandia","Niderlandy"], "Amsterdam", "be de lu", "lu fr ru", "czerwony, biały, niebieski — poziomo"),
 "be": (["Belgia"], "Bruksela", "nl fr de lu", "de ro fr", "czarny, żółty, czerwony — pionowo"),
 "lu": (["Luksemburg"], "Luksemburg", "be fr de nl", "nl fr ru", "jak Holandia, ale niebieski jaśniejszy"),
 "ch": (["Szwajcaria"], "Berno", "fr de at it li", "dk at mt", "biały krzyż na czerwonym — kwadratowa"),
 "at": (["Austria"], "Wiedeń", "de cz sk hu si it ch", "lv pl dk", "czerwony, biały, czerwony — poziomo"),
 "hu": (["Węgry"], "Budapeszt", "at sk ua ro rs hr si", "it bg ie", "czerwony, biały, zielony — poziomo"),
 "si": (["Słowenia"], "Lublana", "it at hu hr", "sk ru rs", "biały, niebieski, czerwony + herb z górami"),
 "hr": (["Chorwacja"], "Zagrzeb", "si hu rs ba me", "rs sk nl", "czerwony, biały, niebieski + szachownica"),
 "ba": (["Bośnia i Hercegowina","Bośnia"], "Sarajewo", "hr rs me", "xk ua se", "niebieska z żółtym trójkątem i gwiazdkami"),
 "rs": (["Serbia"], "Belgrad", "hu ro bg mk xk me ba hr", "ru sk si", "czerwony, niebieski, biały + herb z orłem"),
 "me": (["Czarnogóra"], "Podgorica", "hr ba rs xk al", "al mk rs", "czerwona ze złotą ramką i orłem"),
 "xk": (["Kosowo"], "Prisztina", "rs me al mk", "ba se ua", "niebieska z żółtym konturem kraju"),
 "al": (["Albania"], "Tirana", "me xk mk gr", "me mk ch", "czarny dwugłowy orzeł na czerwonym"),
 "mk": (["Macedonia Północna","Macedonia"], "Skopje", "rs xk al gr bg", "me al es", "żółte słońce z promieniami na czerwonym"),
 "gr": (["Grecja"], "Ateny", "al mk bg tr", "fi cy is", "niebiesko-białe paski + biały krzyż"),
 "bg": (["Bułgaria"], "Sofia", "ro rs mk gr", "hu it ru", "biały, zielony, czerwony — poziomo"),
 "ro": (["Rumunia"], "Bukareszt", "hu ua md bg rs", "md be fr", "niebieski, żółty, czerwony — pionowo"),
 "md": (["Mołdawia"], "Kiszyniów", "ro ua", "ro be ad", "jak Rumunia, ale z herbem pośrodku"),
 "cy": (["Cypr"], "Nikozja", "gr tr mt", "xk gr mt", "biała z miedzianym kształtem wyspy"),
 "mt": (["Malta"], "Valletta", "it gr cy", "pl mc ch", "biało-czerwona pionowo + krzyż w rogu"),
 "mc": (["Monako"], "Monako", "fr it", "pl mt at", "czerwono-biała: czerwony na górze"),
 "ad": (["Andora"], "Andora", "fr es", "md ro be", "niebieski, żółty, czerwony + herb"),
 "li": (["Liechtenstein"], "Vaduz", "ch at", "ad ro ht", "niebieski nad czerwonym + złota korona"),
 "sm": (["San Marino"], "San Marino", "it", "va ua ar", "biały nad błękitnym + herb"),
 "va": (["Watykan"], "Watykan", "it sm", "sm ua mc", "żółto-biała, kwadratowa, z kluczami"),
}
GR1 = "gb ie fr es pt de nl be lu ch at it dk no se fi is mt mc ad li sm va".split()
GR2 = "pl cz sk hu si hr ba rs me xk al mk gr bg ro md ua by lt lv ee ru cy".split()
assert set(GR1) | set(GR2) == set(K) and not set(GR1) & set(GR2)
name = lambda c: K[c][0][0]

def wrongs(c, pool):
    ws = [name(x) for x in pool.split() if x in K and x != c]
    while len(ws) < 3:
        x = random.choice(sorted(K))
        if x != c and name(x) not in ws: ws.append(name(x))
    return ws[:3]

def mapa(grp):
    return [L(f"[europa {c}] Jaki kraj jest zaznaczony na mapie?", K[c][0], wrongs(c, K[c][2]), f"stolica: {K[c][1]}") for c in grp]
def flagi(grp):
    return [L(f"[obraz flagi/{c}.svg] Czyja to flaga?", K[c][0], wrongs(c, K[c][3]), K[c][4]) for c in grp]

# ---------- angielski z obrazków ----------
A = lambda e: f"[obraz ang/{e}.svg]"
def art(w): return ("an " if w[0] in "aeiou" else "a ") + w
przed_l = [("1f4d6","book"),("1f58a","pen"),("270f","pencil"),("1fa91","chair"),("1f6cf","bed"),("2615","cup"),("26bd","ball"),
  ("2602","umbrella"),("1f511","key"),("1f4f1","phone"),("1f4bb","computer"),("1f392","schoolbag"),("2702","scissors"),("1f453","glasses"),
  ("1f3a9","hat"),("1f45f","shoe"),("1f697","car"),("1f6b2","bike"),("1f6aa","door"),("1fa9f","window"),("1f34e","apple"),
  ("1f9f8","teddy bear"),("1f4cf","ruler"),("1f3b8","guitar"),("231a","watch"),("1faa5","toothbrush"),("1fa81","kite"),("1f3e0","house"),
  ("1f455","T-shirt"),("1f9e6","socks"),("1f382","cake"),("1f36d","lollipop")]
PL = {"book":"książka","pen":"długopis","pencil":"ołówek","chair":"krzesło","bed":"łóżko","cup":"kubek","ball":"piłka","umbrella":"parasol",
 "key":"klucz","phone":"telefon","computer":"komputer","schoolbag":"tornister","scissors":"nożyczki","glasses":"okulary","hat":"kapelusz",
 "shoe":"but","car":"samochód","bike":"rower","door":"drzwi","window":"okno","apple":"jabłko","teddy bear":"miś","ruler":"linijka",
 "guitar":"gitara","watch":"zegarek","toothbrush":"szczoteczka do zębów","kite":"latawiec","house":"dom","T-shirt":"koszulka",
 "socks":"skarpetki","cake":"tort","lollipop":"lizak"}
PLURAL = {"scissors","glasses","socks"}
SIM = {"pen":"pencil ruler","pencil":"pen ruler","ruler":"pencil pen","chair":"bed door","bed":"chair house","cup":"cake apple",
 "phone":"computer watch","computer":"phone window","watch":"phone key","hat":"T-shirt shoe","shoe":"socks hat","socks":"shoe T-shirt",
 "car":"bike house","bike":"car kite","door":"window house","window":"door computer","book":"schoolbag pen","schoolbag":"book ruler"}
przed = []
words = [w for _, w in przed_l]
for e, w in przed_l:
    if w in PLURAL:
        q, ans = f"{A(e)} What are these? They're ___.", [w]
        wr = [x for x in (SIM.get(w, "").split() or random.sample(words, 4)) if x != w]
    else:
        q, ans = f"{A(e)} What is it? It's ___.", [art(w), w]
        wr = [art(x) if x not in PLURAL else x for x in (SIM.get(w, "").split() or [])]
        wr += [art(x) for x in random.sample([x for x in words if x not in PLURAL and x != w], 3)]
    przed.append(L(q, ans, wr, PL[w]))

czyn_l = [("1f3ca","swimming","pływam"),("1f6b4","riding a bike","jadę na rowerze"),("1f3c3","running","biegam"),("1f3a8","painting","maluję"),
 ("1f3a4","singing","śpiewam"),("1f483","dancing","tańczę"),("1f634","sleeping","śpię"),("1f9d7","climbing","wspinam się"),
 ("26f7","skiing","jeżdżę na nartach"),("26f8","skating","jeżdżę na łyżwach"),("1f3a3","fishing","łowię ryby"),("270d","writing","piszę"),
 ("1f3ae","playing computer games","gram w gry komputerowe"),("26bd","playing football","gram w piłkę nożną"),("1f6c0","having a bath","biorę kąpiel"),
 ("1f9f9","cleaning","sprzątam"),("1f3c4","surfing","surfuję"),("1f9d8","doing yoga","ćwiczę jogę"),("1f4da","reading","czytam"),
 ("1f3b9","playing the piano","gram na pianinie"),("1f6b6","walking","spaceruję"),("1f9d1-200d-1f373","cooking","gotuję"),
 ("1f37d","eating","jem"),("1f3b8","playing the guitar","gram na gitarze")]
cw = [w for _, w, _ in czyn_l]
CSIM = {"swimming":"surfing running","surfing":"swimming skiing","skiing":"skating surfing","skating":"skiing dancing","running":"walking dancing",
 "walking":"running climbing","painting":"writing reading","writing":"reading painting","reading":"writing sleeping","singing":"dancing playing the piano",
 "playing the piano":"playing the guitar singing","playing the guitar":"playing the piano singing","cooking":"eating cleaning","eating":"cooking sleeping"}
czyn = []
for e, w, pl in czyn_l:
    wr = (CSIM.get(w, "").split(" ") if False else [])
    sim = [x for x in cw if x in CSIM.get(w, "")]
    wr = sim + random.sample([x for x in cw if x != w and x not in sim], 3)
    czyn.append(L(f"{A(e)} What are you doing? I'm ___.", [w], wr, pl))

KOL = [("#E53935","red","czerwony"),("#1E88E5","blue","niebieski"),("#43A047","green","zielony"),("#FDD835","yellow","żółty"),
 ("#FB8C00","orange","pomarańczowy"),("#EC407A","pink","różowy"),("#8E24AA","purple","fioletowy"),("#6D4C41","brown","brązowy"),
 ("#111111","black","czarny"),("#FFFFFF","white","biały"),("#9E9E9E","grey","szary")]
kn = [n for _, n, _ in KOL]
KSIM = {"red":"pink orange","pink":"red purple","orange":"yellow red","yellow":"orange green","blue":"purple green","purple":"pink blue",
 "brown":"orange black","black":"grey brown","white":"grey yellow","grey":"black white","green":"blue yellow"}
def kans(n): return [n, "gray"] if n == "grey" else [n]
kol = [L(f"[kolor {h}] What colour is it? It's ___.", kans(n), KSIM[n].split() + [x for x in kn if x != n][:1], pl) for h, n, pl in KOL]
for e, thing, pl, n in [("1f34c","banana","banan","yellow"),("1f353","strawberry","truskawka","red"),("1f438","frog","żaba","green"),
                        ("1f418","elephant","słoń","grey"),("1f955","carrot","marchewka","orange"),("2601","cloud","chmura","white"),
                        ("1f342","leaf","liść","brown")]:
    kol.append(L(f"{A(e)} What colour is the {thing}? It's ___.", kans(n), KSIM[n].split() + ["blue" if n != "blue" else "red"], f"{pl} — kolor po angielsku"))

PORY = {"winter":("zima",["26c4","2744","1f3bf"]),"spring":("wiosna",["1f337","1f338","1f423"]),
        "summer":("lato",["2600","1f3d6","1f349"]),"autumn":("jesień",["1f342","1f341","1f344"])}
pory = []
for s, (pl, es) in PORY.items():
    ans = [s, "fall"] if s == "autumn" else [s]
    for e in es:
        pory.append(L(f"{A(e)} What season is it? It's ___.", ans, [x for x in PORY if x != s], pl))
pory += [
 L("It's cold and there is snow. It's ___.", ["winter"], ["summer","autumn","spring"], "zimno i śnieg — zima"),
 L("It's hot and we go to the beach. It's ___.", ["summer"], ["winter","spring","autumn"], "gorąco, plaża — lato"),
 L("Leaves are falling from the trees. It's ___.", ["autumn","fall"], ["spring","summer","winter"], "liście spadają — jesień"),
 L("Flowers grow and birds come back. It's ___.", ["spring"], ["autumn","winter","summer"], "kwiaty, ptaki wracają — wiosna"),
 L("December January and February are in ___.", ["winter"], ["summer","spring","autumn"], "grudzień–luty — zima"),
 L("June July and August are in ___.", ["summer"], ["winter","spring","autumn"], "czerwiec–sierpień — lato"),
]

# ---------- zegary: ile minęło, która będzie ----------
def mins(a, b):
    ha, ma = map(int, a.split(":")); hb, mb = map(int, b.split(":"))
    return (hb * 60 + mb - ha * 60 - ma) % 720
def plus(a, m):
    h, mm = map(int, a.split(":")); t = (h * 60 + mm + m) % 720; h2 = t // 60
    return f"{h2 or 12}:{t % 60:02d}"
zeg = []
for a, b in [("8:00","8:30"),("3:15","3:45"),("9:00","10:30"),("7:30","8:15"),("2:45","3:20"),("10:10","11:00"),("5:40","6:25"),("11:30","1:00"),("4:00","6:45"),("12:15","1:35")]:
    d = mins(a, b)
    ans = [f"{d}"] + ([f"{d // 60} h {d % 60} min" if d % 60 else f"{d // 60} h"] if d >= 60 else [])
    wr = [str(d + 15), str(d - 10), str(d + 60)]
    zeg.append(L(f"[zegary {a} {b}] Ile minut minęło między pierwszym a drugim zegarem? ___ min", ans, wr,
                 f"pierwszy: {a}, drugi: {b} — licz do pełnej godziny, potem dalej"))
for a, m in [("8:20",30),("2:45",15),("6:10",50),("11:40",35),("9:55",20),("1:30",90),("4:15",45),("7:05",25)]:
    end = plus(a, m)
    h, mm = map(int, end.split(":")); alt = f"{h + 12}:{mm:02d}" if h != 12 else "0:" + f"{mm:02d}"
    zeg.append(L(f"[zegar {a}] Jest godzina jak na zegarze. Która będzie za {m} min? ___", [end, alt],
                 [plus(a, m + 10), plus(a, m - 10) if m > 10 else plus(a, m + 60), plus(a, m + 60)], f"{a} + {m} min"))

sets = [("eu-mapa-zach","europa","Mapa: Europa Zachodnia i Północna",mapa(GR1)),
        ("eu-mapa-wsch","europa","Mapa: Europa Środkowa, Wschodnia i Bałkany",mapa(GR2)),
        ("eu-flagi-zach","europa","Flagi: Europa Zachodnia i Północna",flagi(GR1)),
        ("eu-flagi-wsch","europa","Flagi: Europa Środkowa, Wschodnia i Bałkany",flagi(GR2)),
        ("ob-przedmioty","obrazki","Things: przedmioty (What is it?)",przed),
        ("ob-czynnosci","obrazki","Activities: czynności (What are you doing?)",czyn),
        ("ob-kolory","obrazki","Colours: kolory",kol),
        ("ob-pory","obrazki","Seasons: pory roku",pory),
        ("cz-zegary","czas","Zegary: ile minęło, która będzie",zeg)]
lib.write_sets(sets)
