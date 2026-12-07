"""Wspólne funkcje do materiału (R-68).

Materiał leży w katalogu material/ w repozytorium — to jedyne źródło prawdy:
  material/struktura.json                      obszary → tematy → kolejność zestawów
  material/<obszar>/<temat>/<zestaw>.txt       zestaw tekstowy: nagłówek „# klucz: wartość”, potem pytania
  material/<obszar>/<temat>/<zestaw>.json      zestaw generowany (gotowe pytania, np. cechy podzielności)

Format pytania (jedna linijka):  pytanie = odp1 / odp2 | błędna1, błędna2 ; podpowiedź
Nagłówek zestawu tekstowego:
  # nazwa: to be: am / is / are
  # w-obie-strony: tak          (opcjonalnie; słówka także z angielskiego na polski)
  # poziom: A1                  (opcjonalnie; klasa „kl. 5” albo poziom A1–B2)
  # tagi: gramatyka, czasowniki (opcjonalnie)

Generatory w tym katalogu (gen_*.py) zapisują swoje zestawy przez write_text_set(); serwer wczytuje
material/ przy starcie i aktualizuje zmienione zestawy (z zachowaniem postępu ucznia).
"""
import json
import os

ROOT = os.path.normpath(os.path.join(os.path.dirname(__file__), "..", "..", "material"))
STRUKTURA = os.path.join(ROOT, "struktura.json")
BAD = set(",/|;=")


def load():
    if not os.path.exists(STRUKTURA):
        return {"areas": []}
    with open(STRUKTURA, encoding="utf-8") as f:
        return json.load(f)


def save(st):
    os.makedirs(ROOT, exist_ok=True)
    with open(STRUKTURA, "w", encoding="utf-8") as f:
        json.dump(st, f, ensure_ascii=False, indent=2)
        f.write("\n")


def area(st, area_id, name=None):
    for a in st["areas"]:
        if a["id"] == area_id:
            return a
    if name is None:
        raise KeyError("nie ma obszaru " + area_id)
    a = {"id": area_id, "name": name, "topics": []}
    st["areas"].append(a)
    return a


def topic(st, area_id, topic_id, name=None, app="cwicz", area_name=None):
    a = area(st, area_id, area_name)
    for t in a["topics"]:
        if t["id"] == topic_id:
            return t
    if name is None:
        raise KeyError("nie ma tematu " + topic_id)
    t = {"id": topic_id, "name": name, "app": app, "sets": []}
    a["topics"].append(t)
    return t


def set_path(area_id, topic_id, set_id, ext="txt"):
    return os.path.join(ROOT, area_id, topic_id, f"{set_id}.{ext}")


def header(name, reverse=False, level=None, tags=None):
    h = [f"# nazwa: {name}"]
    if reverse:
        h.append("# w-obie-strony: tak")
    if level:
        h.append(f"# poziom: {level}")
    if tags:
        h.append("# tagi: " + ", ".join(tags))
    return h


def write_text_set(area_id, topic_id, set_id, name, lines, reverse=False, level=None, tags=None,
                   topic_name=None, app="cwicz", area_name=None, st=None):
    """Zapisuje zestaw tekstowy i dopisuje go do struktury (na końcu tematu, jeśli go tam nie było)."""
    own = st is None
    st = st or load()
    t = topic(st, area_id, topic_id, topic_name, app, area_name)
    if set_id not in t["sets"]:
        t["sets"].append(set_id)
    body = "\n".join(lines) if isinstance(lines, list) else lines
    p = set_path(area_id, topic_id, set_id)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8") as f:
        f.write("\n".join(header(name, reverse, level, tags)) + "\n" + body.rstrip("\n") + "\n")
    if own:
        save(st)
    return p


def write_generated_set(area_id, topic_id, set_id, name, items, topic_name=None, app="cwicz", st=None):
    own = st is None
    st = st or load()
    t = topic(st, area_id, topic_id, topic_name, app)
    if set_id not in t["sets"]:
        t["sets"].append(set_id)
    p = set_path(area_id, topic_id, set_id, "json")
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8") as f:
        json.dump({"name": name, "items": items}, f, ensure_ascii=False, indent=2)
        f.write("\n")
    if own:
        save(st)
    return p


def line(q, ans, wrong=(), hint=""):
    """Jedna linijka zestawu ze sprawdzeniem formatu."""
    ans = ans if isinstance(ans, list) else [ans]
    wrong = [w for w in dict.fromkeys(wrong) if w not in ans]
    for x in ans + wrong:
        assert x and not (set(x) & BAD), f"niedozwolony znak w odpowiedzi: {x!r}"
    assert "=" not in q and ";" not in q and "|" not in q, f"niedozwolony znak w pytaniu: {q!r}"
    assert ";" not in hint and "|" not in hint, f"niedozwolony znak w podpowiedzi: {hint!r}"
    s = q + " = " + " / ".join(ans)
    if wrong:
        s += " | " + ", ".join(wrong)
    if hint:
        s += " ; " + hint
    return s


def write_sets(sets, dedupe=False):
    """sets: lista (id, temat, nazwa, linijki). Temat musi być już w struktura.json. Zwraca liczbę pytań."""
    st = load()
    where = {t["id"]: a["id"] for a in st["areas"] for t in a["topics"]}
    total = 0
    for sid, tid, name, lines in sets:
        if dedupe:
            lines = list({l.split(" = ")[0]: l for l in lines}.values())
        qs = [l.split(" = ")[0] for l in lines]
        assert len(set(qs)) == len(qs), ("powtórzone pytanie", sid, [q for q in qs if qs.count(q) > 1][:3])
        write_text_set(where[tid], tid, sid, name, lines, st=st)
        total += len(lines)
        print(f"{sid:18} {len(lines):3}  {lines[0][:100]}")
    save(st)
    print("razem", total)
    return total
