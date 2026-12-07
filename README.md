# nauka-seba

Aplikacje do nauki dla Sebastiana (angielski, matematyka), docelowo hostowane na Raspberry Pi w sieci domowej.

- `WYMAGANIA.md` — rejestr wymagań (R-nn), wersjonowany w Git
- `apps/angielski/` — **Angielski do skutku** (etap E1): zestawy materiału, nauka do skutku, poziomy 0–5, tryb błędów, postęp, powtórka dnia
- `apps/podzielnosc/` — **Cechy podzielności** (2, 3, 4, 5, 6, 9, 10, 25, 100): tryb nauki z wyjaśnieniami błędów, tryb testu, opanowanie materiału
- `apps/cwicz/` — ćwiczenie celu z serwera: angielski, matematyka, przyroda, logika, polski (ortografia, dyktando); codzienna powtórka (`?powtorka=1`)
- `apps/tabliczka/`, `apps/he-she-it/` — wcześniejsze aplikacje
- `deploy/windows/` — instalator na Windows (instrukcja w `CZYTAJ.txt`)
- `material/` — **cały materiał** (jedyne źródło prawdy, R-68): `struktura.json` (obszary → tematy → kolejność zestawów) i jeden plik na zestaw `<obszar>/<temat>/<zestaw>.txt`:
  ```
  # nazwa: to be: am / is / are
  # poziom: A1            (opcjonalnie)
  # tagi: gramatyka       (opcjonalnie)
  I ___ happy. = am | is, are ; ja jestem szczęśliwy
  ```
  Po zmianie pliku i aktualizacji serwera (`git pull` + przebudowa) serwer sam wczytuje nowe i zmienione zestawy; postęp ucznia przechodzi na poprawione pytania (R-69). Nowy zestaw: plik + jego id w `struktura.json`.
- `tools/material/` — generatory zestawów (`python3 tools/material/gen_logic.py` itd.) i wspólne `lib.py`; zestawy własne z panelu (eksport) można przenieść do repozytorium, zapisując pole `file` z eksportu jako plik w `material/`
- `server/` — serwer Spring Boot (etap E2): aplikacje, API, panel rodzica `/admin`
- `e2e/` — testy w przeglądarce (Playwright), uruchamiane w CI na obrazie Dockera; lokalnie: serwer na świeżej bazie, potem `cd e2e && npm ci && E2E_ADMIN_PASSWORD=… npx playwright test`
- `deploy/docker/` — `compose.yml` (Traefik + DuckDNS + serwer) i instrukcja `SERWER.md` (Windows + Docker Desktop, później Raspberry Pi)

Każda aplikacja to jeden plik HTML bez zależności: można go też po prostu otworzyć w przeglądarce.
