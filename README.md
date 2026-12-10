# nauka-seba

Aplikacje do nauki dla Sebastiana (angielski, matematyka), docelowo hostowane na Raspberry Pi w sieci domowej.

- `WYMAGANIA.md` — rejestr wymagań (R-nn), wersjonowany w Git
- `apps/angielski/` — **Angielski do skutku** (etap E1): zestawy materiału, nauka do skutku, poziomy 0–5, tryb błędów, postęp, powtórka dnia
- `apps/podzielnosc/` — **Cechy podzielności** (2, 3, 4, 5, 6, 9, 10, 25, 100): tryb nauki z wyjaśnieniami błędów, tryb testu, opanowanie materiału
- `apps/cwicz/` — ćwiczenie celu z serwera: angielski, tabliczka, zamiana jednostek, data i czas (tarcza zegara, ustawianie wskazówek), kierunki świata (mapka)
- `apps/tabliczka/`, `apps/he-she-it/` — wcześniejsze aplikacje
- `deploy/windows/` — instalator na Windows (instrukcja w `CZYTAJ.txt`)
- `server/` — serwer Spring Boot (etap E2): aplikacje, API, panel rodzica `/admin`
- `deploy/docker/` — `compose.yml` (Traefik + DuckDNS + serwer) i instrukcja `SERWER.md` (Windows + Docker Desktop, później Raspberry Pi)

Każda aplikacja to jeden plik HTML bez zależności: można go też po prostu otworzyć w przeglądarce.

## Pokrycie testami

<!-- pokrycie:start -->
![wymagania z testami](https://img.shields.io/endpoint?url=https://raw.githubusercontent.com/ik80dev-eng/nauka-seba/pokrycie/odznaki/wymagania.json) ![kod Java](https://img.shields.io/endpoint?url=https://raw.githubusercontent.com/ik80dev-eng/nauka-seba/pokrycie/odznaki/java.json) ![kod JavaScript](https://img.shields.io/endpoint?url=https://raw.githubusercontent.com/ik80dev-eng/nauka-seba/pokrycie/odznaki/javascript.json) ![kod razem](https://img.shields.io/endpoint?url=https://raw.githubusercontent.com/ik80dev-eng/nauka-seba/pokrycie/odznaki/razem.json)

Cel: **100%** wymagań z testami i 100% kodu wykonanego w testach. Odznaki aktualizują się same po każdej zmianie na `main` (GitHub Actions, skrypt `tools/pokrycie.js`).

**[Pełny raport: wymagania wg obszaru, każde wymaganie z jego testami, pokrycie kodu wg części i niepokryte linie →](https://github.com/ik80dev-eng/nauka-seba/blob/pokrycie/POKRYCIE.md)**

Wymaganie jest pokryte, gdy ma test, który przeszedł, z jego numerem w nazwie — `@DisplayName("[R-66] …")` w Javie, `test("[R-66] …")` w testach end-to-end. Liczą się wymagania wdrożone (status „zrobione” albo „w toku”).
<!-- pokrycie:koniec -->
