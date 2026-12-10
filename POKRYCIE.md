# Pokrycie testami

Stan z 2026-12-10 19:49 UTC, commit `702756b` na main.

![wymagania z testami: 36/63 (57,1%)](https://img.shields.io/badge/wymagania%20z%20testami-36%2F63%20(57%2C1%25)-orange) ![kod Java: 95,9%](https://img.shields.io/badge/kod%20Java-95%2C9%25-brightgreen) ![kod JavaScript: —](https://img.shields.io/badge/kod%20JavaScript-%E2%80%94-lightgrey) ![kod razem: —](https://img.shields.io/badge/kod%20razem-%E2%80%94-lightgrey)

Cel: **100%** wymagań z testami i 100% kodu wykonanego w testach. Liczone automatycznie po każdej zmianie (GitHub Actions); wymaganie jest pokryte, gdy ma test, który przeszedł, z jego numerem w nazwie — `@DisplayName("[R-66] …")` w Javie, `test("[R-66] …")` w testach end-to-end. Liczą się wymagania wdrożone (status „zrobione” albo „w toku”, także gdy w historii jest „w toku”).

| Co | Pokrycie | |
|---|---|---|
| Wymagania z testami | **36 z 63** (57,1%) | 🟩🟩🟩🟩🟩🟩⬜⬜⬜⬜ |
| Kod Java (serwer, testy JUnit) — linie | 95,9% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Kod JavaScript (aplikacje i panel, testy end-to-end) — linie | — |  |

<details open><summary><b>Wymagania wg obszaru</b></summary>

| Obszar | Z testami | |
|---|---|---|
| Dźwięk | 0 z 1 | ⬜⬜⬜⬜⬜⬜⬜⬜⬜⬜ |
| Motywacja | 0 z 4 | ⬜⬜⬜⬜⬜⬜⬜⬜⬜⬜ |
| Technika | 0 z 4 | ⬜⬜⬜⬜⬜⬜⬜⬜⬜⬜ |
| Zadania | 0 z 1 | ⬜⬜⬜⬜⬜⬜⬜⬜⬜⬜ |
| Nauka | 3 z 10 | 🟩🟩🟩⬜⬜⬜⬜⬜⬜⬜ |
| Matematyka | 3 z 8 | 🟩🟩🟩🟩⬜⬜⬜⬜⬜⬜ |
| Platforma | 5 z 7 | 🟩🟩🟩🟩🟩🟩🟩⬜⬜⬜ |
| Materiał | 3 z 4 | 🟩🟩🟩🟩🟩🟩🟩🟩⬜⬜ |
| Rodzic | 10 z 12 | 🟩🟩🟩🟩🟩🟩🟩🟩⬜⬜ |
| Angielski | 2 z 2 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Logika | 1 z 1 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Przyroda | 2 z 2 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Scratch | 3 z 3 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Uczeń | 3 z 3 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Wymowa | 1 z 1 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |

</details>

<details><summary><b>Wszystkie wymagania i ich testy</b></summary>

| ID | Wymaganie | Status | Testy Java | Testy e2e | |
|---|---|---|---|---|---|
| [R-01](WYMAGANIA.md#r-01) | Import zestawu przez wklejenie tekstu | zrobione | 2 |  | ✅ |
| [R-02](WYMAGANIA.md#r-02) | Rozszerzony format linijki | zrobione | 2 |  | ✅ |
| [R-03](WYMAGANIA.md#r-03) | Podgląd przed zapisem | zrobione | 2 |  | ✅ |
| [R-04](WYMAGANIA.md#r-04) | Wiele zestawów | zrobione |  |  | ⬜ brak testu |
| [R-05](WYMAGANIA.md#r-05) | Zestaw ze zdjęcia podręcznika | zatwierdzone |  |  | ➖ nie wdrożone |
| [R-06](WYMAGANIA.md#r-06) | Zaliczenie po N poprawnych z rzędu | zrobione |  |  | ⬜ brak testu |
| [R-07](WYMAGANIA.md#r-07) | Błąd zeruje serię | zrobione |  |  | ⬜ brak testu |
| [R-08](WYMAGANIA.md#r-08) | Poprawienie po błędzie | zrobione |  |  | ⬜ brak testu |
| [R-09](WYMAGANIA.md#r-09) | Runda do skutku | zrobione |  |  | ⬜ brak testu |
| [R-10](WYMAGANIA.md#r-10) | Wybór i wpisywanie | zrobione |  |  | ⬜ brak testu |
| [R-11](WYMAGANIA.md#r-11) | Dyktando i układanie zdań | zatwierdzone |  |  | ➖ nie wdrożone |
| [R-12](WYMAGANIA.md#r-12) | Widoczny postęp | zrobione |  |  | ⬜ brak testu |
| [R-13](WYMAGANIA.md#r-13) | Przerwa bez utraty postępu | zrobione |  |  | ⬜ brak testu |
| [R-14](WYMAGANIA.md#r-14) | Podsumowanie rundy | zrobione |  |  | ⬜ brak testu |
| [R-15](WYMAGANIA.md#r-15) | Czytanie odpowiedzi | zrobione |  |  | ⬜ brak testu |
| [R-16](WYMAGANIA.md#r-16) | Działa na Windowsie offline | zrobione |  |  | ⬜ brak testu |
| [R-17](WYMAGANIA.md#r-17) | Powtórka następnego dnia | zrobione |  |  | ⬜ brak testu |
| [R-18](WYMAGANIA.md#r-18) | Raport dla rodzica | zrobione | 1 |  | ✅ |
| [R-19](WYMAGANIA.md#r-19) | Poziom opanowania 0–5 | zrobione | 1 |  | ✅ |
| [R-20](WYMAGANIA.md#r-20) | Słabe pytania częściej | zrobione |  |  | ⬜ brak testu |
| [R-21](WYMAGANIA.md#r-21) | Tryb „tylko moje błędy” | zrobione |  |  | ⬜ brak testu |
| [R-22](WYMAGANIA.md#r-22) | Ekran postępów | zrobione |  |  | ⬜ brak testu |
| [R-23](WYMAGANIA.md#r-23) | Wiele modułów | zrobione |  |  | ⬜ brak testu |
| [R-24](WYMAGANIA.md#r-24) | Hosting w kontenerze Docker (laptop, potem malinka) | zrobione | 1 |  | ✅ |
| [R-25](WYMAGANIA.md#r-25) | Wspólny postęp | zrobione | 2 |  | ✅ |
| [R-26](WYMAGANIA.md#r-26) | Panel rodzica | zrobione |  |  | ⬜ brak testu |
| [R-27](WYMAGANIA.md#r-27) | Sprawdzanie wymowy (rozpoznawanie mowy) | zrobione | 1 |  | ✅ |
| [R-28](WYMAGANIA.md#r-28) | Punktowa ocena wymowy | zatwierdzone |  |  | ➖ nie wdrożone |
| [R-29](WYMAGANIA.md#r-29) | Moduł: cechy podzielności | zrobione |  |  | ⬜ brak testu |
| [R-30](WYMAGANIA.md#r-30) | Wyjaśnienie błędu | zrobione |  |  | ⬜ brak testu |
| [R-31](WYMAGANIA.md#r-31) | Tryb nauki | zrobione |  |  | ⬜ brak testu |
| [R-32](WYMAGANIA.md#r-32) | Tryb testu | zrobione |  |  | ⬜ brak testu |
| [R-33](WYMAGANIA.md#r-33) | Opanowanie materiału | zrobione |  |  | ⬜ brak testu |
| [R-34](WYMAGANIA.md#r-34) | Logowanie administratora i ustawienia ucznia | w toku | 7 |  | ✅ |
| [R-35](WYMAGANIA.md#r-35) | Tymczasowy tryb rodzica z PIN-em (bez serwera) | wyłączone |  |  | ➖ nie wdrożone |
| [R-36](WYMAGANIA.md#r-36) | Praca bez serwera i synchronizacja | zrobione | 2 |  | ✅ |
| [R-37](WYMAGANIA.md#r-37) | Cel nauki i wskaźniki | zrobione | 3 |  | ✅ |
| [R-38](WYMAGANIA.md#r-38) | Ekran startowy tylko z bieżącym celem | zrobione | 1 |  | ✅ |
| [R-39](WYMAGANIA.md#r-39) | Najpierw cały materiał w trybie nauki, potem test | zrobione | 2 |  | ✅ |
| [R-40](WYMAGANIA.md#r-40) | Zamiana jednostek | zrobione | 1 |  | ✅ |
| [R-41](WYMAGANIA.md#r-41) | Data i czas: zegar, upływ czasu, kalendarz | zrobione | 1 |  | ✅ |
| [R-42](WYMAGANIA.md#r-42) | Kierunki świata | zrobione | 1 |  | ✅ |
| [R-43](WYMAGANIA.md#r-43) | Obrazki i rysunki w pytaniach | zrobione | 3 |  | ✅ |
| [R-44](WYMAGANIA.md#r-44) | Europa: kraj na mapie i flagi | zrobione | 1 |  | ✅ |
| [R-45](WYMAGANIA.md#r-45) | Słówka z obrazków: przedmioty, czynności, kolory, pory roku | zrobione | 1 |  | ✅ |
| [R-46](WYMAGANIA.md#r-46) | Rozumienie ze słuchu | zrobione | 1 |  | ✅ |
| [R-47](WYMAGANIA.md#r-47) | Wyszukiwarka celów | zrobione |  |  | ⬜ brak testu |
| [R-48](WYMAGANIA.md#r-48) | Wersja, „Co nowego” i lista funkcji | zrobione | 1 |  | ✅ |
| [R-49](WYMAGANIA.md#r-49) | Imię ucznia | zrobione | 1 |  | ✅ |
| [R-50](WYMAGANIA.md#r-50) | Statystyki ucznia dla całego materiału | zrobione | 1 |  | ✅ |
| [R-51](WYMAGANIA.md#r-51) | Kilku uczniów | zrobione | 1 |  | ✅ |
| [R-52](WYMAGANIA.md#r-52) | Zadania logiczne jak w testach Mensa | zrobione | 1 |  | ✅ |
| [R-53](WYMAGANIA.md#r-53) | Przerwana runda wraca w tym samym miejscu | zrobione | 1 |  | ✅ |
| [R-54](WYMAGANIA.md#r-54) | Cel ustawiany suwakami; próg opanowania i wymóg nauki przed testem w celu | zrobione | 30 |  | ✅ |
| [R-55](WYMAGANIA.md#r-55) | Kolejność pytań i długość rundy oraz testu w celu | zrobione | 30 |  | ✅ |
| [R-56](WYMAGANIA.md#r-56) | Sposób odpowiadania i zasady sprawdzania wpisanej odpowiedzi w celu | zrobione | 30 |  | ✅ |
| [R-57](WYMAGANIA.md#r-57) | Testy end-to-end w prawdziwej przeglądarce | zrobione |  |  | ⬜ brak testu |
| [R-58](WYMAGANIA.md#r-58) | Wspólne moduły frontendu i sprawdzanie typów bez kompilacji | zrobione |  |  | ⬜ brak testu |
| [R-59](WYMAGANIA.md#r-59) | Panel rodzica na komponentach (Preact + htm, bez budowania) | w toku |  |  | ⬜ brak testu |
| [R-60](WYMAGANIA.md#r-60) | Jedno źródło zasad celu: zakresy i wartości domyślne z serwera | zatwierdzone |  |  | ➖ nie wdrożone |
| [R-61](WYMAGANIA.md#r-61) | Samouczki: kategorie i wgrywanie (rodzic) | zrobione | 3 |  | ✅ |
| [R-62](WYMAGANIA.md#r-62) | Samouczki: przeglądanie i pobieranie (uczeń) | zrobione | 1 |  | ✅ |
| [R-63](WYMAGANIA.md#r-63) | Kolejność samouczków i „zrobione” | zatwierdzone |  |  | ➖ nie wdrożone |
| [R-64](WYMAGANIA.md#r-64) | Projekty ucznia do sprawdzenia przez rodzica | zatwierdzone |  |  | ➖ nie wdrożone |
| [R-65](WYMAGANIA.md#r-65) | Pliki samouczków na malince: typy, limity, kopia zapasowa | zrobione | 2 |  | ✅ |
| [R-66](WYMAGANIA.md#r-66) | Dokończenie przerwanego testu i rundy na innym urządzeniu | zrobione | 1 |  | ✅ |
| [R-67](WYMAGANIA.md#r-67) | Data i czas: uczeń ustawia wskazówki zegara (godzina, za ile, ile temu) | zrobione | 1 |  | ✅ |
| [R-68](WYMAGANIA.md#r-68) | Nazwa celu układa się z zaznaczonych zestawów i terminu | zrobione |  |  | ⬜ brak testu |
| [R-69](WYMAGANIA.md#r-69) | Efekty dźwiękowe przy dobrej i złej odpowiedzi, włączane w celu | zrobione | 1 |  | ✅ |
| [R-70](WYMAGANIA.md#r-70) | Cel z pytań wg trudności 1–100 z wybranych tematów obszaru | zrobione | 7 |  | ✅ |

</details>

<details><summary><b>Pokrycie kodu wg części</b></summary>

| Część | Linie | Gałęzie | |
|---|---|---|---|
| Java `(główny)` | 90,9% (60/66) | 66,7% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| Java `resume` | 92,6% (50/54) | 76,7% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| Java `material` | 92,9% (184/198) | 78,3% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| Java `goal` | 95,2% (218/229) | 85,5% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Java `progress` | 95,7% (45/47) | 92,2% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Java `stats` | 96% (97/101) | 71,2% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Java `images` | 96,4% (80/83) | 55,4% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Java `tutorials` | 99,5% (183/184) | 80,1% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Java `app` | 100% (56/56) | 76,7% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Java `difficulty` | 100% (90/90) | 89,2% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |

</details>

<details><summary><b>Niepokryte linie</b></summary>

| Plik | Linie |
|---|---|
| `server/src/main/java/pl/nauka/tutorials/TutorialService.java` | 107, 112, 135, 165–166, 183, 190, 199, 227, 232, 242 |
| `server/src/main/java/pl/nauka/PageController.java` | 13, 18, 23 |
| `server/src/main/java/pl/nauka/NaukaApplication.java` | 10–11 |
| `server/src/main/java/pl/nauka/SecurityConfig.java` | 76 |
| `server/src/main/java/pl/nauka/stats/StatsService.java` | 50, 101, 135, 151–153, 157, 167, 172, 178, 182, 187, 191 |
| `server/src/main/java/pl/nauka/app/StudentService.java` | 49–50, 54, 70 |
| `server/src/main/java/pl/nauka/goal/GoalController.java` | 94 |
| `server/src/main/java/pl/nauka/goal/GoalService.java` | 104, 116, 130, 134, 162, 165, 195, 199, 247, 249, 259, 273, 278, 286, 291–293, 300–301, 308–309, 315–317, 324–325 |
| `server/src/main/java/pl/nauka/progress/ProgressController.java` | 63–64 |
| `server/src/main/java/pl/nauka/material/MaterialService.java` | 64, 83, 128, 134–136, 143–144 |
| `server/src/main/java/pl/nauka/material/SetParser.java` | 33, 64 |
| `server/src/main/java/pl/nauka/material/SeedLoader.java` | 72, 107–108, 111–112, 115–116, 119–120, 124–125 |
| `server/src/main/java/pl/nauka/material/MaterialController.java` | 42, 48–50, 54–55 |
| `server/src/main/java/pl/nauka/images/MissingImages.java` | 41, 48, 54 |
| `server/src/main/java/pl/nauka/images/ImageResources.java` | 25, 38 |
| `server/src/main/java/pl/nauka/images/ImageController.java` | 55, 65–67, 69, 79, 88, 90, 97, 104–105, 116, 122–123 |
| `server/src/main/java/pl/nauka/difficulty/DifficultyService.java` | 43, 69, 124, 141 |
| `server/src/main/java/pl/nauka/resume/ResumeController.java` | 49, 52, 58–59 |
| `server/src/main/java/pl/nauka/resume/ResumeService.java` | 64–65, 76 |

</details>
