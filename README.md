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
![wymagania z testami: 58/58 (100%)](https://img.shields.io/badge/wymagania%20z%20testami-58%2F58%20(100%25)-brightgreen) ![kod Java: 94,5%](https://img.shields.io/badge/kod%20Java-94%2C5%25-brightgreen) ![kod JavaScript: 92,2%](https://img.shields.io/badge/kod%20JavaScript-92%2C2%25-brightgreen) ![kod razem: 92,9%](https://img.shields.io/badge/kod%20razem-92%2C9%25-brightgreen)

Cel: **100%** wymagań z testami i 100% kodu wykonanego w testach. Liczone automatycznie po każdej zmianie (GitHub Actions); wymaganie jest pokryte, gdy ma test, który przeszedł, z jego numerem w nazwie — `@DisplayName("[R-66] …")` w Javie, `test("[R-66] …")` w testach end-to-end. Liczą się wymagania wdrożone (status „zrobione” albo „w toku”, także gdy w historii jest „w toku”).

| Co | Pokrycie | |
|---|---|---|
| Wymagania z testami | **58 z 58** (100%) | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Kod Java (serwer, testy JUnit) — linie | 94,5% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| Kod JavaScript (aplikacje i panel, testy end-to-end) — linie | 92,2% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |

<details open><summary><b>Wymagania wg obszaru</b></summary>

| Obszar | Z testami | |
|---|---|---|
| Angielski | 2 z 2 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Dźwięk | 1 z 1 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Logika | 1 z 1 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Matematyka | 8 z 8 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Materiał | 4 z 4 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Motywacja | 4 z 4 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Nauka | 10 z 10 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Platforma | 5 z 5 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Przyroda | 2 z 2 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Rodzic | 9 z 9 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Scratch | 3 z 3 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Technika | 4 z 4 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Uczeń | 3 z 3 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Wymowa | 1 z 1 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Zadania | 1 z 1 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |

</details>

Wymagania z testami: 100%, Java: 94,5%, JavaScript: 92,2%
<details><summary><b>Wszystkie wymagania i ich testy</b></summary>

| ID | Wymaganie | Status | Testy Java | Testy e2e | |
|---|---|---|---|---|---|
| [R-01](WYMAGANIA.md#r-01) | Import zestawu przez wklejenie tekstu | zrobione | 2 | 2 | ✅ |
| [R-02](WYMAGANIA.md#r-02) | Rozszerzony format linijki | zrobione | 2 | 1 | ✅ |
| [R-03](WYMAGANIA.md#r-03) | Podgląd przed zapisem | zrobione | 2 | 2 | ✅ |
| [R-04](WYMAGANIA.md#r-04) | Wiele zestawów | zrobione |  | 2 | ✅ |
| [R-05](WYMAGANIA.md#r-05) | Zestaw ze zdjęcia podręcznika | zatwierdzone |  |  | ➖ nie wdrożone |
| [R-06](WYMAGANIA.md#r-06) | Zaliczenie po N poprawnych z rzędu | zrobione |  | 1 | ✅ |
| [R-07](WYMAGANIA.md#r-07) | Błąd zeruje serię | zrobione |  | 1 | ✅ |
| [R-08](WYMAGANIA.md#r-08) | Poprawienie po błędzie | zrobione |  | 1 | ✅ |
| [R-09](WYMAGANIA.md#r-09) | Runda do skutku | zrobione |  | 1 | ✅ |
| [R-10](WYMAGANIA.md#r-10) | Wybór i wpisywanie | zrobione |  | 2 | ✅ |
| [R-11](WYMAGANIA.md#r-11) | Dyktando i układanie zdań | zatwierdzone |  |  | ➖ nie wdrożone |
| [R-12](WYMAGANIA.md#r-12) | Widoczny postęp | zrobione |  | 1 | ✅ |
| [R-13](WYMAGANIA.md#r-13) | Przerwa bez utraty postępu | zrobione |  | 1 | ✅ |
| [R-14](WYMAGANIA.md#r-14) | Podsumowanie rundy | zrobione |  | 1 | ✅ |
| [R-15](WYMAGANIA.md#r-15) | Czytanie odpowiedzi | zrobione |  | 1 | ✅ |
| [R-16](WYMAGANIA.md#r-16) | Działa na Windowsie offline | zrobione |  | 1 | ✅ |
| [R-17](WYMAGANIA.md#r-17) | Powtórka następnego dnia | zrobione |  | 1 | ✅ |
| [R-18](WYMAGANIA.md#r-18) | Raport dla rodzica | zatwierdzone |  |  | ➖ nie wdrożone |
| [R-19](WYMAGANIA.md#r-19) | Poziom opanowania 0–5 | zrobione | 1 | 1 | ✅ |
| [R-20](WYMAGANIA.md#r-20) | Słabe pytania częściej | zrobione |  | 1 | ✅ |
| [R-21](WYMAGANIA.md#r-21) | Tryb „tylko moje błędy” | zrobione |  | 1 | ✅ |
| [R-22](WYMAGANIA.md#r-22) | Ekran postępów | zrobione |  | 1 | ✅ |
| [R-23](WYMAGANIA.md#r-23) | Wiele modułów | zatwierdzone |  | 4 | ➖ nie wdrożone |
| [R-24](WYMAGANIA.md#r-24) | Hosting w kontenerze Docker (laptop, potem malinka) | zatwierdzone | 1 |  | ✅ |
| [R-25](WYMAGANIA.md#r-25) | Wspólny postęp | zatwierdzone | 2 | 1 | ✅ |
| [R-26](WYMAGANIA.md#r-26) | Panel rodzica | zatwierdzone |  | 1 | ➖ nie wdrożone |
| [R-27](WYMAGANIA.md#r-27) | Sprawdzanie wymowy (rozpoznawanie mowy) | zatwierdzone | 1 | 1 | ✅ |
| [R-28](WYMAGANIA.md#r-28) | Punktowa ocena wymowy | zatwierdzone |  |  | ➖ nie wdrożone |
| [R-29](WYMAGANIA.md#r-29) | Moduł: cechy podzielności | zrobione |  | 1 | ✅ |
| [R-30](WYMAGANIA.md#r-30) | Wyjaśnienie błędu | zrobione |  | 1 | ✅ |
| [R-31](WYMAGANIA.md#r-31) | Tryb nauki | zrobione |  | 1 | ✅ |
| [R-32](WYMAGANIA.md#r-32) | Tryb testu | zrobione |  | 1 | ✅ |
| [R-33](WYMAGANIA.md#r-33) | Opanowanie materiału | zrobione |  | 1 | ✅ |
| [R-34](WYMAGANIA.md#r-34) | Logowanie administratora i ustawienia ucznia | zatwierdzone | 7 | 1 | ✅ |
| [R-35](WYMAGANIA.md#r-35) | Tymczasowy tryb rodzica z PIN-em (bez serwera) | zatwierdzone |  |  | ➖ nie wdrożone |
| [R-36](WYMAGANIA.md#r-36) | Praca bez serwera i synchronizacja | zatwierdzone | 2 | 1 | ✅ |
| [R-37](WYMAGANIA.md#r-37) | Cel nauki i wskaźniki | zatwierdzone | 3 | 2 | ✅ |
| [R-38](WYMAGANIA.md#r-38) | Ekran startowy tylko z bieżącym celem | zatwierdzone | 1 | 1 | ✅ |
| [R-39](WYMAGANIA.md#r-39) | Najpierw cały materiał w trybie nauki, potem test | zrobione | 2 | 1 | ✅ |
| [R-40](WYMAGANIA.md#r-40) | Zamiana jednostek | zrobione | 1 |  | ✅ |
| [R-41](WYMAGANIA.md#r-41) | Data i czas: zegar, upływ czasu, kalendarz | zrobione | 1 |  | ✅ |
| [R-42](WYMAGANIA.md#r-42) | Kierunki świata | zrobione | 1 |  | ✅ |
| [R-43](WYMAGANIA.md#r-43) | Obrazki i rysunki w pytaniach | zrobione | 2 | 2 | ✅ |
| [R-44](WYMAGANIA.md#r-44) | Europa: kraj na mapie i flagi | zrobione | 1 |  | ✅ |
| [R-45](WYMAGANIA.md#r-45) | Słówka z obrazków: przedmioty, czynności, kolory, pory roku | zrobione | 1 |  | ✅ |
| [R-46](WYMAGANIA.md#r-46) | Rozumienie ze słuchu | zrobione | 1 | 1 | ✅ |
| [R-47](WYMAGANIA.md#r-47) | Wyszukiwarka celów | zrobione |  | 1 | ✅ |
| [R-48](WYMAGANIA.md#r-48) | Wersja, „Co nowego” i lista funkcji | zrobione | 1 | 1 | ✅ |
| [R-49](WYMAGANIA.md#r-49) | Imię ucznia | zrobione | 1 | 2 | ✅ |
| [R-50](WYMAGANIA.md#r-50) | Statystyki ucznia dla całego materiału | zrobione | 1 | 2 | ✅ |
| [R-51](WYMAGANIA.md#r-51) | Kilku uczniów | zrobione | 1 | 1 | ✅ |
| [R-52](WYMAGANIA.md#r-52) | Zadania logiczne jak w testach Mensa | zrobione | 1 |  | ✅ |
| [R-53](WYMAGANIA.md#r-53) | Przerwana runda wraca w tym samym miejscu | zrobione | 1 | 1 | ✅ |
| [R-54](WYMAGANIA.md#r-54) | Cel ustawiany suwakami; próg opanowania i wymóg nauki przed testem w celu | zrobione | 30 | 1 | ✅ |
| [R-55](WYMAGANIA.md#r-55) | Kolejność pytań i długość rundy oraz testu w celu | zrobione | 30 | 1 | ✅ |
| [R-56](WYMAGANIA.md#r-56) | Sposób odpowiadania i zasady sprawdzania wpisanej odpowiedzi w celu | zrobione | 30 | 2 | ✅ |
| [R-57](WYMAGANIA.md#r-57) | Testy end-to-end w prawdziwej przeglądarce | zrobione |  | 1 | ✅ |
| [R-58](WYMAGANIA.md#r-58) | Wspólne moduły frontendu i sprawdzanie typów bez kompilacji | zrobione |  | 2 | ✅ |
| [R-59](WYMAGANIA.md#r-59) | Panel rodzica na komponentach (Preact + htm, bez budowania) | w toku |  | 2 | ✅ |
| [R-60](WYMAGANIA.md#r-60) | Jedno źródło zasad celu: zakresy i wartości domyślne z serwera | zatwierdzone |  |  | ➖ nie wdrożone |
| [R-61](WYMAGANIA.md#r-61) | Samouczki: kategorie i wgrywanie (rodzic) | zrobione | 1 | 1 | ✅ |
| [R-62](WYMAGANIA.md#r-62) | Samouczki: przeglądanie i pobieranie (uczeń) | zrobione | 1 | 1 | ✅ |
| [R-63](WYMAGANIA.md#r-63) | Kolejność samouczków i „zrobione” | zatwierdzone |  |  | ➖ nie wdrożone |
| [R-64](WYMAGANIA.md#r-64) | Projekty ucznia do sprawdzenia przez rodzica | zatwierdzone |  |  | ➖ nie wdrożone |
| [R-65](WYMAGANIA.md#r-65) | Pliki samouczków na malince: typy, limity, kopia zapasowa | zrobione | 1 |  | ✅ |
| [R-66](WYMAGANIA.md#r-66) | Dokończenie przerwanego testu i rundy na innym urządzeniu | zrobione | 1 | 2 | ✅ |
| [R-67](WYMAGANIA.md#r-67) | Data i czas: uczeń ustawia wskazówki zegara (godzina, za ile, ile temu) | zrobione | 1 | 1 | ✅ |
| [R-68](WYMAGANIA.md#r-68) | Nazwa celu układa się z zaznaczonych zestawów i terminu | zrobione |  | 1 | ✅ |

</details>

<details><summary><b>Pokrycie kodu wg części</b></summary>

| Część | Linie | Gałęzie | |
|---|---|---|---|
| Java `(główny)` | 90,8% (59/65) | 66,7% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| Java `tutorials` | 92,4% (170/184) | 52,7% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| Java `resume` | 92,6% (50/54) | 76,7% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| Java `material` | 93,7% (178/190) | 78,1% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| Java `progress` | 95,7% (45/47) | 92,2% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Java `goal` | 95,9% (186/194) | 85,3% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Java `stats` | 96% (97/101) | 71,2% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Java `images` | 96,5% (55/57) | 47,9% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Java `app` | 100% (56/56) | 76,7% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| JS `server/src/main/resources/static/admin/samouczki.js` | 69,8% (60/86) | 49,4% | 🟩🟩🟩🟩🟩🟩🟩⬜⬜⬜ |
| JS `apps/cwicz/index.html` | 84,2% (465/552) | 62,1% | 🟩🟩🟩🟩🟩🟩🟩🟩⬜⬜ |
| JS `server/src/main/resources/static/admin/index.html` | 88,5% (215/243) | 69,5% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| JS `apps/info/index.html` | 89,5% (17/19) | 75% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| JS `apps/podzielnosc/index.html` | 93,4% (267/286) | 81,2% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| JS `apps/scratch/index.html` | 94,3% (33/35) | 53,1% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| JS `apps/wspolne/sync.js` | 96,8% (92/95) | 71,8% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| JS `index.html` | 97% (97/100) | 75% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| JS `server/src/main/resources/static/admin/formularz-celu.js` | 98,3% (57/58) | 87,3% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| JS `apps/angielski/index.html` | 99,7% (317/318) | 83,9% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| JS `apps/he-she-it/index.html` | 100% (222/222) | 84% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| JS `apps/tabliczka/index.html` | 100% (168/168) | 82,6% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| JS `apps/wspolne/api.js` | 100% (11/11) | 60% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| JS `apps/wspolne/ui.js` | 100% (11/11) | 90% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |

</details>
<!-- pokrycie:koniec -->
