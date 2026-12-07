"""Polski: ortografia i dyktanda.

Uruchom: python3 tools/material/gen_polish.py — nadpisuje swoje zestawy w material/ (pozostałych nie rusza)."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import lib
import json, sys
BAD = set(",/|;=")
def L(q, ans, wrong=(), hint=""):
    ans = ans if isinstance(ans, list) else [ans]
    for x in ans + list(wrong): assert x and not (set(x) & BAD), x
    assert "=" not in q and ";" not in q and "|" not in q, q
    assert ";" not in hint and "?" not in hint, hint
    s = q + " = " + " / ".join(ans)
    if wrong: s += " | " + ", ".join(wrong)
    if hint: s += " ; " + hint
    return s
G = lambda word, a, b, hint: L(word, a, [b], hint)

ou = [
 G("st___ł", "ó", "u", "ó wymienia się na o: stół – stoły"),
 G("w___z", "ó", "u", "ó wymienia się na o: wóz – wozy"),
 G("r___g", "ó", "u", "ó wymienia się na o: róg – rogi"),
 G("n___ż", "ó", "u", "ó wymienia się na o: nóż – noże"),
 G("s___l", "ó", "u", "ó wymienia się na o: sól – solić"),
 G("l___d", "ó", "u", "ó wymienia się na o: lód – lody"),
 G("mr___z", "ó", "u", "ó wymienia się na o: mróz – mrozy"),
 G("ogr___d", "ó", "u", "ó wymienia się na o: ogród – ogrody"),
 G("samoch___d", "ó", "u", "ó wymienia się na o: samochód – samochody"),
 G("pszcz___łka", "ó", "u", "ó wymienia się na o: pszczółka – pszczoła"),
 G("k___zka", "ó", "u", "ó wymienia się na o: kózka – koza"),
 G("gł___wka", "ó", "u", "ó wymienia się na o: główka – głowa"),
 G("kot___w", "ó", "u", "końcówka -ów: kotów, psów, domów"),
 G("Krak___w", "ó", "u", "miasta na -ów: Kraków, Tarnów, Rzeszów"),
 G("ołówek", "ó", "u", "")[:0] or G("oł___wek", "ó", "u", "końcówka -ówek: ołówek, domówek"),
 G("g___ra", "ó", "u", "zapamiętaj: góra, górka, góry"),
 G("ż___łw", "ó", "u", "zapamiętaj: żółw, żółty"),
 G("c___rka", "ó", "u", "zapamiętaj: córka"),
 G("kr___l", "ó", "u", "zapamiętaj: król, królik, królowa"),
 G("___cho", "u", "ó", "na początku wyrazu piszemy u: ucho, ulica, uczeń"),
 G("___lica", "u", "ó", "na początku wyrazu piszemy u: ulica, ucho"),
 G("malu___e", "u", "ó", "końcówka -uje: maluje, rysuje, pracuje"),
 G("rys___nek", "u", "ó", "końcówka -unek: rysunek, opatrunek"),
 G("kwiat___szek", "u", "ó", "zdrobnienie -uszek: kwiatuszek, kożuszek"),
 G("mal___tki", "u", "ó", "zdrobnienie -utki: malutki, cieniutki"),
 G("las___", "u", "ó", "na końcu wyrazu piszemy u: lasu, domu, mu"),
 G("k___ra", "u", "ó", "zapamiętaj: kura, kurczak"),
 G("b___rza", "u", "ó", "zapamiętaj: burza"),
]
rzz = [
 G("g___yb", "rz", "ż", "po g piszemy rz: grzyb, grzeczny"),
 G("k___esło", "rz", "ż", "po k piszemy rz: krzesło, krzak"),
 G("p___yjaciel", "rz", "ż", "po p piszemy rz: przyjaciel, przez"),
 G("t___y", "rz", "ż", "po t piszemy rz: trzy, trzeba"),
 G("d___ewo", "rz", "ż", "po d piszemy rz: drzewo, drzwi"),
 G("ch___an", "rz", "ż", "po ch piszemy rz: chrzan, chrząszcz"),
 G("b___eg", "rz", "ż", "po b piszemy rz: brzeg, brzoza"),
 G("w___esień", "rz", "ż", "po w piszemy rz: wrzesień, wrzos"),
 G("mo___e (z falami i plażą)", "rz", "ż", "rz wymienia się na r: morze – morski"),
 G("dob___e", "rz", "ż", "rz wymienia się na r: dobrze – dobry"),
 G("ma___yć", "rz", "ż", "rz wymienia się na r: marzyć – mara"),
 G("leka___", "rz", "ż", "zawody na -arz: lekarz, piekarz, malarz"),
 G("kalenda___", "rz", "ż", "końcówka -arz: kalendarz, lekarz"),
 G("żołnie___", "rz", "ż", "końcówka -erz: żołnierz, rycerz"),
 G("___eka", "rz", "ż", "zapamiętaj: rzeka, rzecz"),
 G("mo___na", "ż", "rz", "ż wymienia się na g: można – mogę"),
 G("dró___ka", "ż", "rz", "ż wymienia się na g: dróżka – droga"),
 G("wa___ny", "ż", "rz", "ż wymienia się na g: ważny – waga"),
 G("odwa___ny", "ż", "rz", "ż wymienia się na g: odważny – odwaga"),
 G("ksią___ka", "ż", "rz", "ż wymienia się na g: książka – księga"),
 G("wo___ę", "ż", "rz", "ż wymienia się na z: wożę – wozić"),
 G("dru___yna", "ż", "rz", "ż wymienia się na h: drużyna – druh"),
 G("___aba", "ż", "rz", "zapamiętaj: żaba"),
 G("pla___a", "ż", "rz", "zapamiętaj: plaża"),
 G("___ółty", "ż", "rz", "zapamiętaj: żółty, żółw"),
 G("ło___ko", "ż", "rz", "zapamiętaj: łóżko"),
]
chh = [
 G("mu___a", "ch", "h", "ch wymienia się na sz: mucha – muszka"),
 G("u___o", "ch", "h", "ch wymienia się na sz: ucho – uszko"),
 G("da___", "ch", "h", "ch wymienia się na sz: dach – daszek"),
 G("me___", "ch", "h", "ch wymienia się na sz: mech – meszek"),
 G("du___", "ch", "h", "na końcu wyrazu piszemy ch: duch, dach, brzuch"),
 G("brzu___", "ch", "h", "na końcu wyrazu piszemy ch: brzuch, groch"),
 G("w lasa___", "ch", "h", "końcówka -ach: w lasach, w domach"),
 G("___leb", "ch", "h", "zapamiętaj: chleb"),
 G("ku___nia", "ch", "h", "zapamiętaj: kuchnia, kucharz"),
 G("___łopiec", "ch", "h", "zapamiętaj: chłopiec"),
 G("___omik", "ch", "h", "zapamiętaj: chomik"),
 G("___oinka", "ch", "h", "zapamiętaj: choinka"),
 G("___mura", "ch", "h", "zapamiętaj: chmura"),
 G("dru___", "h", "ch", "h wymienia się na ż: druh – drużyna"),
 G("___erbata", "h", "ch", "zapamiętaj: herbata"),
 G("___ipopotam", "h", "ch", "zapamiętaj: hipopotam"),
 G("___ulajnoga", "h", "ch", "zapamiętaj: hulajnoga"),
 G("___arcerz", "h", "ch", "zapamiętaj: harcerz"),
 G("___ałas", "h", "ch", "zapamiętaj: hałas"),
 G("bo___ater", "h", "ch", "zapamiętaj: bohater"),
 G("___otel", "h", "ch", "zapamiętaj: hotel"),
 G("___istoria", "h", "ch", "zapamiętaj: historia"),
 G("___amak", "h", "ch", "zapamiętaj: hamak"),
 G("wa___ać się", "h", "ch", "zapamiętaj: wahać się"),
]
W = "wielką literą"; M = "małą literą"
wl = [
 L("Mieszkam w ___. (stolica Polski)", "Warszawie", ["warszawie"], "nazwy miast piszemy " + W),
 L("Moja siostra ma na imię ___.", "Ola", ["ola"], "imiona piszemy " + W),
 L("Nasz pies wabi się ___.", "Burek", ["burek"], "imiona zwierząt piszemy " + W),
 L("Latem pojechaliśmy do ___. (państwo nad Adriatykiem)", "Chorwacji", ["chorwacji"], "nazwy państw piszemy " + W),
 L("Najdłuższa rzeka w Polsce to ___.", "Wisła", ["wisła"], "nazwy rzek piszemy " + W),
 L("Zimą jeździmy na narty w ___. (góry)", "Tatry", ["tatry"], "nazwy gór piszemy " + W)[:0] or L("Zimą jeździmy na narty w ___. (góry)", "Tatrach", ["tatrach"], "nazwy gór piszemy " + W),
 L("Żyjemy na planecie ___.", "Ziemia", ["ziemia"], "nazwy planet piszemy " + W),
 L("Mój tata jest ___. (mieszkaniec Polski)", "Polakiem", ["polakiem"], "mieszkańców państw piszemy " + W),
 L("W ___ idę na basen. (dzień tygodnia)", "poniedziałek", ["Poniedziałek"], "dni tygodnia piszemy " + M),
 L("Urodziny mam w ___. (miesiąc)", "maju", ["Maju"], "nazwy miesięcy piszemy " + M),
 L("W szkole uczę się języka ___.", "polskiego", ["Polskiego"], "nazwy języków piszemy " + M),
 L("Na obiad była ___ zupa. (z Polski)", "polska", ["Polska"], "przymiotniki od nazw państw piszemy " + M),
 L("Mieszkam przy ulicy ___. (nazwa ulicy)", "Długiej", ["długiej"], "nazwy ulic piszemy " + W + ", słowo „ulica” — " + M),
 L("Na ___ ubieramy choinkę. (święto)", "Boże Narodzenie", ["boże narodzenie"], "nazwy świąt piszemy " + W),
 L("___ świeci słońce. (dziś — na początku zdania)", "Dziś", ["dziś"], "zdanie zaczynamy " + W),
 L("Mój kot ma ___ futro. (kolor)", "rude", ["Rude"], "zwykłe przymiotniki piszemy " + M),
 L("Pani ___ uczy nas matematyki. (nazwisko)", "Kowalska", ["kowalska"], "nazwiska piszemy " + W),
 L("Latem pływałem w ___. (morze)", "Bałtyku", ["bałtyku"], "nazwy mórz piszemy " + W),
 L("Na drzewie siedział ___. (ptak)", "wróbel", ["Wróbel"], "nazwy zwierząt piszemy " + M + " (imiona — wielką)"),
 L("Jesienią liście są żółte, a zimą pada ___.", "śnieg", ["Śnieg"], "zwykłe rzeczowniki piszemy " + M),
]
nie = [
 L("Ja ___ szpinaku. (nie + lubię)", "nie lubię", ["nielubię"], "„nie” z czasownikami piszemy osobno"),
 L("Tomek ___ do szkoły. (nie + poszedł)", "nie poszedł", ["nieposzedł"], "„nie” z czasownikami piszemy osobno"),
 L("Ja ___ tego. (nie + wiem)", "nie wiem", ["niewiem"], "„nie” z czasownikami piszemy osobno"),
 L("W lodówce ___ mleka. (nie + ma)", "nie ma", ["niema"], "„nie ma” piszemy osobno"),
 L("Kot jest ___. (nie + duży)", "nieduży", ["nie duży"], "„nie” z przymiotnikami piszemy razem"),
 L("Ten pies jest ___. (nie + grzeczny)", "niegrzeczny", ["nie grzeczny"], "„nie” z przymiotnikami piszemy razem"),
 L("Zupa jest ___. (nie + smaczna)", "niesmaczna", ["nie smaczna"], "„nie” z przymiotnikami piszemy razem"),
 L("Sklep jest ___. (nie + daleko)", "niedaleko", ["nie daleko"], "„nie” z przysłówkami od przymiotników piszemy razem"),
 L("W pokoju był straszny ___. (nie + porządek)", "nieporządek", ["nie porządek"], "„nie” z rzeczownikami piszemy razem"),
 L("To było wielkie ___. (nie + szczęście)", "nieszczęście", ["nie szczęście"], "„nie” z rzeczownikami piszemy razem"),
 L("Mam ___ jabłka, tylko trzy. (nie + pięć)", "nie pięć", ["niepięć"], "„nie” z liczebnikami piszemy osobno"),
 L("Ten rower jest ___ od mojego. (nie + lepszy)", "nie lepszy", ["nielepszy"], "„nie” ze stopniem wyższym piszemy osobno"),
 L("Ola ___ pająków. (nie + cierpi)", "nie cierpi", ["niecierpi"], "„nie” z czasownikami piszemy osobno"),
 L("Mama się ___ o nas. (nie + pokoi)", "niepokoi", ["nie pokoi"], "wyjątek: niepokoić się piszemy razem (bez „nie” nie ma takiego słowa w tym znaczeniu)"),
 L("Zło ___. (nie + nawidzę)", "nienawidzę", ["nie nawidzę"], "wyjątek: nienawidzić piszemy razem — nie ma słowa „nawidzić”"),
 L("Ten zeszyt jest ___. (nie + mój)", "nie mój", ["niemój"], "„nie” z zaimkami piszemy osobno"),
 L("Dzisiaj jest ___. (nie + zimno)", "niezimno", ["nie zimno"], "„nie” z przysłówkami od przymiotników piszemy razem"),
 L("Ten chłopiec to ___. (nie + jadek)", "niejadek", ["nie jadek"], "„nie” z rzeczownikami piszemy razem"),
]
nie = [x for x in nie if not x.startswith("Zło")]
D = "Napisz słowo, które słyszysz."
dw = [("rzeka", "rz — zapamiętaj: rzeka"), ("żaba", "ż — zapamiętaj: żaba"), ("góra", "ó — zapamiętaj: góra"),
      ("chleb", "ch — zapamiętaj: chleb"), ("herbata", "h — zapamiętaj: herbata"), ("grzyb", "rz po g"),
      ("krzesło", "rz po k"), ("żółw", "ż i ó — zapamiętaj: żółw"), ("ogród", "ó i d, bo ogrody"),
      ("książka", "ż, bo księga"), ("hulajnoga", "h — zapamiętaj: hulajnoga"), ("chomik", "ch — zapamiętaj: chomik"),
      ("kuchnia", "ch — zapamiętaj: kuchnia"), ("ucho", "u na początku, ch bo uszko"), ("drzewo", "rz po d"),
      ("łóżko", "ó i ż — zapamiętaj: łóżko"), ("hałas", "h — zapamiętaj: hałas"), ("samochód", "ó, bo samochody"),
      ("żółty", "ż i ó — zapamiętaj: żółty"), ("rysunek", "u w końcówce -unek"), ("przyjaciel", "rz po p"),
      ("bohater", "h — zapamiętaj: bohater"), ("wrzesień", "rz po w"), ("pszczoła", "sz i cz — pszczółka")]
dict_words = [L(f"[dyktuj {w}] {D}", w, [], h) for w, h in dw]
dz = ["Ala ma kota.", "Żółw je sałatę.", "Na drzewie siedzi ptak.", "Mama piecze chleb.", "Hipopotam lubi wodę.",
      "W ogrodzie rosną róże.", "Tomek jedzie na hulajnodze.", "Kraków leży nad Wisłą.", "W maju jest ciepło.",
      "Chomik śpi w klatce.", "Babcia pije herbatę.", "Mój przyjaciel ma psa.", "Nie lubię burzy.", "Grzyby rosną w lesie.",
      "Wrzesień to początek szkoły.", "Królik je marchewkę."]
dict_sent = [L(f"[dyktuj {z}] Napisz zdanie, które słyszysz.", z, [], "zdanie zaczynamy wielką literą i kończymy kropką") for z in dz]

sets = [("pl-o-u", "ortografia", "ó czy u?", ou), ("pl-rz-z", "ortografia", "rz czy ż?", rzz), ("pl-ch-h", "ortografia", "ch czy h?", chh),
        ("pl-wielka", "ortografia", "Wielka czy mała litera?", wl), ("pl-nie", "ortografia", "„nie” razem czy osobno?", nie),
        ("pl-dyktando-slowa", "dyktando", "Dyktando: słowa", dict_words), ("pl-dyktando-zdania", "dyktando", "Dyktando: zdania", dict_sent)]
lib.write_sets(sets)
