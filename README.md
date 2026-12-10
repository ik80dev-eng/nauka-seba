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
Wskaźniki pojawią się tu automatycznie po pierwszym przebiegu testów na `main` (zadanie „pokrycie” w GitHub Actions, skrypt `tools/pokrycie.js`).
<!-- pokrycie:koniec -->
