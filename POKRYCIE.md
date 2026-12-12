# Pokrycie testami

Stan z 2026-12-12 14:11 UTC, commit `d3be7eb` na main.

![wymagania z testami: 78/81 (96,3%)](https://img.shields.io/badge/wymagania%20z%20testami-78%2F81%20(96%2C3%25)-brightgreen) ![kod Java: 94,9%](https://img.shields.io/badge/kod%20Java-94%2C9%25-brightgreen) ![kod JavaScript: 97,5%](https://img.shields.io/badge/kod%20JavaScript-97%2C5%25-brightgreen) ![kod razem: 96,4%](https://img.shields.io/badge/kod%20razem-96%2C4%25-brightgreen)

Cel: **100%** wymagań z testami i 100% kodu wykonanego w testach. Liczone automatycznie po każdej zmianie (GitHub Actions); wymaganie jest pokryte, gdy ma test, który przeszedł, z jego numerem w nazwie — `@DisplayName("[R-66] …")` w Javie, `test("[R-66] …")` w testach end-to-end. Liczą się wymagania wdrożone (status „zrobione” albo „w toku”, także gdy w historii jest „w toku”).

| Co | Pokrycie | |
|---|---|---|
| Wymagania z testami | **78 z 81** (96,3%) | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Kod Java (serwer, testy JUnit) — linie | 94,9% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| Kod JavaScript (aplikacje i panel, testy end-to-end) — linie | 97,5% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |

<details open><summary><b>Wymagania wg obszaru</b></summary>

| Obszar | Z testami | |
|---|---|---|
| Materiał | 10 z 13 | 🟩🟩🟩🟩🟩🟩🟩🟩⬜⬜ |
| Angielski | 2 z 2 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Aplikacja | 3 z 3 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Dźwięk | 1 z 1 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Logika | 1 z 1 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Matematyka | 8 z 8 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Motywacja | 4 z 4 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Nauka | 10 z 10 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Panel rodzica | 3 z 3 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Platforma | 7 z 7 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Przyroda | 2 z 2 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Rodzic | 12 z 12 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Scratch | 3 z 3 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| System | 2 z 2 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Technika | 4 z 4 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Uczeń | 4 z 4 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Wymowa | 1 z 1 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Zadania | 1 z 1 | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |

</details>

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
| [R-18](WYMAGANIA.md#r-18) | Raport dla rodzica | zrobione | 1 | 1 | ✅ |
| [R-19](WYMAGANIA.md#r-19) | Poziom opanowania 0–5 | zrobione | 1 | 1 | ✅ |
| [R-20](WYMAGANIA.md#r-20) | Słabe pytania częściej | zrobione |  | 1 | ✅ |
| [R-21](WYMAGANIA.md#r-21) | Tryb „tylko moje błędy” | zrobione |  | 1 | ✅ |
| [R-22](WYMAGANIA.md#r-22) | Ekran postępów | zrobione |  | 1 | ✅ |
| [R-23](WYMAGANIA.md#r-23) | Wiele modułów | zrobione |  | 4 | ✅ |
| [R-24](WYMAGANIA.md#r-24) | Hosting w kontenerze Docker (laptop, potem malinka) | zrobione | 1 |  | ✅ |
| [R-25](WYMAGANIA.md#r-25) | Wspólny postęp | zrobione | 2 | 1 | ✅ |
| [R-26](WYMAGANIA.md#r-26) | Panel rodzica | zrobione |  | 1 | ✅ |
| [R-27](WYMAGANIA.md#r-27) | Sprawdzanie wymowy (rozpoznawanie mowy) | zrobione | 1 | 2 | ✅ |
| [R-28](WYMAGANIA.md#r-28) | Punktowa ocena wymowy | zatwierdzone |  |  | ➖ nie wdrożone |
| [R-29](WYMAGANIA.md#r-29) | Moduł: cechy podzielności | zrobione |  | 1 | ✅ |
| [R-30](WYMAGANIA.md#r-30) | Wyjaśnienie błędu | zrobione |  | 1 | ✅ |
| [R-31](WYMAGANIA.md#r-31) | Tryb nauki | zrobione |  | 1 | ✅ |
| [R-32](WYMAGANIA.md#r-32) | Tryb testu | zrobione |  | 1 | ✅ |
| [R-33](WYMAGANIA.md#r-33) | Opanowanie materiału | zrobione |  | 1 | ✅ |
| [R-34](WYMAGANIA.md#r-34) | Logowanie administratora i ustawienia ucznia | w toku | 7 | 1 | ✅ |
| [R-35](WYMAGANIA.md#r-35) | Tymczasowy tryb rodzica z PIN-em (bez serwera) | wyłączone |  |  | ➖ nie wdrożone |
| [R-36](WYMAGANIA.md#r-36) | Praca bez serwera i synchronizacja | zrobione | 2 | 1 | ✅ |
| [R-37](WYMAGANIA.md#r-37) | Cel nauki i wskaźniki | zrobione | 3 | 2 | ✅ |
| [R-38](WYMAGANIA.md#r-38) | Ekran startowy tylko z bieżącym celem | zrobione | 1 | 1 | ✅ |
| [R-39](WYMAGANIA.md#r-39) | Najpierw cały materiał w trybie nauki, potem test | zrobione | 3 | 2 | ✅ |
| [R-40](WYMAGANIA.md#r-40) | Zamiana jednostek | zrobione | 1 |  | ✅ |
| [R-41](WYMAGANIA.md#r-41) | Data i czas: zegar, upływ czasu, kalendarz | zrobione | 1 | 1 | ✅ |
| [R-42](WYMAGANIA.md#r-42) | Kierunki świata | zrobione | 1 |  | ✅ |
| [R-43](WYMAGANIA.md#r-43) | Obrazki i rysunki w pytaniach | zrobione | 4 | 3 | ✅ |
| [R-44](WYMAGANIA.md#r-44) | Europa: kraj na mapie i flagi | zrobione | 1 | 1 | ✅ |
| [R-45](WYMAGANIA.md#r-45) | Słówka z obrazków: przedmioty, czynności, kolory, pory roku | zrobione | 1 | 1 | ✅ |
| [R-46](WYMAGANIA.md#r-46) | Rozumienie ze słuchu | zrobione | 1 | 2 | ✅ |
| [R-47](WYMAGANIA.md#r-47) | Wyszukiwarka celów | zrobione |  | 1 | ✅ |
| [R-48](WYMAGANIA.md#r-48) | Wersja, „Co nowego” i lista funkcji | zrobione | 1 | 1 | ✅ |
| [R-49](WYMAGANIA.md#r-49) | Imię ucznia | zrobione | 1 | 2 | ✅ |
| [R-50](WYMAGANIA.md#r-50) | Statystyki ucznia dla całego materiału | zrobione | 1 | 2 | ✅ |
| [R-51](WYMAGANIA.md#r-51) | Kilku uczniów | zrobione | 1 | 1 | ✅ |
| [R-52](WYMAGANIA.md#r-52) | Zadania logiczne jak w testach Mensa | zrobione | 1 | 1 | ✅ |
| [R-53](WYMAGANIA.md#r-53) | Przerwana runda wraca w tym samym miejscu | zrobione | 2 | 1 | ✅ |
| [R-54](WYMAGANIA.md#r-54) | Cel ustawiany suwakami; próg opanowania i wymóg nauki przed testem w celu | zrobione | 30 | 1 | ✅ |
| [R-55](WYMAGANIA.md#r-55) | Kolejność pytań i długość rundy oraz testu w celu | zrobione | 31 | 2 | ✅ |
| [R-56](WYMAGANIA.md#r-56) | Sposób odpowiadania i zasady sprawdzania wpisanej odpowiedzi w celu | zrobione | 32 | 2 | ✅ |
| [R-57](WYMAGANIA.md#r-57) | Testy end-to-end w prawdziwej przeglądarce | zrobione |  | 1 | ✅ |
| [R-58](WYMAGANIA.md#r-58) | Wspólne moduły frontendu i sprawdzanie typów bez kompilacji | zrobione |  | 2 | ✅ |
| [R-59](WYMAGANIA.md#r-59) | Panel rodzica na komponentach (Preact + htm, bez budowania) | w toku |  | 2 | ✅ |
| [R-60](WYMAGANIA.md#r-60) | Jedno źródło zasad celu: zakresy i wartości domyślne z serwera | zatwierdzone |  |  | ➖ nie wdrożone |
| [R-61](WYMAGANIA.md#r-61) | Samouczki: kategorie i wgrywanie (rodzic) | zrobione | 3 | 2 | ✅ |
| [R-62](WYMAGANIA.md#r-62) | Samouczki: przeglądanie i pobieranie (uczeń) | zrobione | 1 | 1 | ✅ |
| [R-63](WYMAGANIA.md#r-63) | Kolejność samouczków i „zrobione” | zatwierdzone |  |  | ➖ nie wdrożone |
| [R-64](WYMAGANIA.md#r-64) | Projekty ucznia do sprawdzenia przez rodzica | zatwierdzone |  |  | ➖ nie wdrożone |
| [R-65](WYMAGANIA.md#r-65) | Pliki samouczków na malince: typy, limity, kopia zapasowa | zrobione | 2 |  | ✅ |
| [R-66](WYMAGANIA.md#r-66) | Dokończenie przerwanego testu i rundy na innym urządzeniu | zrobione | 1 | 2 | ✅ |
| [R-67](WYMAGANIA.md#r-67) | Data i czas: uczeń ustawia wskazówki zegara (godzina, za ile, ile temu) | zrobione | 2 | 2 | ✅ |
| [R-68](WYMAGANIA.md#r-68) | Nazwa celu układa się z zaznaczonych zestawów i terminu | zrobione |  | 1 | ✅ |
| [R-69](WYMAGANIA.md#r-69) | Efekty dźwiękowe przy dobrej i złej odpowiedzi, włączane w celu | zrobione | 1 | 2 | ✅ |
| [R-70](WYMAGANIA.md#r-70) | Cel z pytań wg trudności 1–100 z wybranych tematów obszaru | zrobione | 7 | 1 | ✅ |
| [R-71](WYMAGANIA.md#r-71) | Cała funkcjonalność przez REST API: nauka i test liczone na serwerze, OpenAPI | w toku | 6 |  | ✅ |
| [R-72](WYMAGANIA.md#r-72) | Wygląd „klocki i bloki”: niebo z kanciastymi chmurami, ziemia z bloków, karty i przyciski jak klocki | zrobione |  | 1 | ✅ |
| [R-73](WYMAGANIA.md#r-73) | Tokeny JWT (JWS ES256) dla skryptów, JWKS z rotacją i laboratorium tokenów w panelu | zrobione | 4 | 1 | ✅ |
| [R-74](WYMAGANIA.md#r-74) | Moduły „IT dla taty”: Docker, Spring, JWT/JWS/JWE i SD-JWT, OAuth i OpenID, AI — po 3 poziomy | zrobione | 2 |  | ✅ |
| [R-75](WYMAGANIA.md#r-75) | Diagramy w wyjaśnieniach pytań IT i przykłady konfiguracji (Dockerfile, compose, Spring) z kodem na obrazku | zrobione | 4 | 1 | ✅ |
| [R-76](WYMAGANIA.md#r-76) | Moduł IT „Sieci”: DNS, proxy i reverse proxy, VIP, terminacja HTTPS, mTLS, WAF — 4 zestawy z diagramami i konfiguracją | zrobione | 1 |  | ✅ |
| [R-77](WYMAGANIA.md#r-77) | Moduł IT „Kryptografia, PKI i postkwantowa”: podstawy, PKI i PKCS, ML-KEM/ML-DSA i podpis elektroniczny, przykłady OpenSSL i Java | zrobione | 2 |  | ✅ |
| [R-78](WYMAGANIA.md#r-78) | Moduł IT „HTTP: protokół i nagłówki”: metody, kody, nagłówki, ciasteczka, cache, CORS, nagłówki bezpieczeństwa, HTTP/2 i HTTP/3 | zrobione | 1 |  | ✅ |
| [R-79](WYMAGANIA.md#r-79) | Motyw „klocki i bloki” osobno dla każdego ucznia (domyślnie tylko Sebastian); przełącznik w panelu rodzica | zrobione | 1 | 1 | ✅ |
| [R-80](WYMAGANIA.md#r-80) | Moduł IT „REST API”: zasoby i metody, kody, stronicowanie, Problem Details, idempotentność, blokada optymistyczna, wersjonowanie, HATEOAS, bezpieczeństwo API | zrobione | 1 |  | ✅ |
| [R-81](WYMAGANIA.md#r-81) | Rozwinięcia skrótów (VIP, WAF, JWT…) pod pytaniem w modułach IT | zrobione |  | 1 | ✅ |
| [R-82](WYMAGANIA.md#r-82) | Zmiana sposobu odpowiadania (wybór / wpisywanie) w istniejącym celu, bez utraty postępu | zrobione |  | 1 | ✅ |
| [R-83](WYMAGANIA.md#r-83) | Zmiana pozostałych ustawień istniejącego celu (powtórki, runda, test, sprawdzanie, wskaźniki, termin) bez utraty postępu | zrobione |  | 1 | ✅ |
| [R-85](WYMAGANIA.md#r-85) | Odświeżenie strony po końcu rundy lub testu nie zaczyna nowej — zostaje ekran końca | zrobione |  | 1 | ✅ |
| [R-84](WYMAGANIA.md#r-84) | Pobranie bazy do apki na Androida (nauka bez internetu) | zrobione | 2 | 1 | ✅ |
| [R-86](WYMAGANIA.md#r-86) | Moduł IT „TLS”: od podstaw po seniora (logi OpenSSL, tshark, Java, nginx, mTLS, incydenty) — uzgadnianie 1.3, ECDHE i PFS, klucze, wznowienie i 0-RTT, SNI i ECH, OCSP i CT, ataki, postkwantowe uzgadnianie, konfiguracje | zrobione |  |  | ⬜ brak testu |
| [R-87](WYMAGANIA.md#r-87) | Moduł IT „Spring: 5 najważniejszych modułów”: Core, Boot, Web MVC, Data JPA, Security — od podstaw po eksperta | zrobione |  |  | ⬜ brak testu |
| [R-88](WYMAGANIA.md#r-88) | Moduł IT „Kryptografia dla praktyka (senior)”: szyfry blokowe i strumieniowe, tryby, OTP, skróty, MAC/HMAC/Poly1305, DH, RSA, krzywe, postkwantowe, HOTP/TOTP, hasła, wydajność, kod Java i Python, logi błędów — z wektorami testowymi, historią i animacjami | zrobione |  |  | ⬜ brak testu |

</details>

<details><summary><b>Pokrycie kodu wg części</b></summary>

| Część | Linie | Gałęzie | |
|---|---|---|---|
| Java `token` | 87,4% (174/199) | 75,6% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| Java `material` | 90,9% (209/230) | 79,5% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| Java `resume` | 92,6% (50/54) | 76,7% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| Java `baza` | 93,8% (30/32) | 50% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| Java `(główny)` | 94,3% (100/106) | 72,7% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| Java `learn` | 95% (383/403) | 70,6% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Java `progress` | 95,7% (45/47) | 92,2% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Java `goal` | 96,1% (273/284) | 82,6% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Java `images` | 96,4% (80/83) | 55,4% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Java `tutorials` | 99,5% (183/184) | 80,1% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Java `difficulty` | 100% (90/90) | 89,2% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Java `stats` | 100% (101/101) | 73,1% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| Java `app` | 100% (62/62) | 77,8% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| JS `apps/info/index.html` | 89,5% (17/19) | 75% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| JS `server/src/main/resources/static/admin/index.html` | 91,4% (255/279) | 73,6% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| JS `apps/wspolne/skroty.js` | 93,8% (15/16) | 80% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| JS `server/src/main/resources/static/admin/samouczki.js` | 94,2% (81/86) | 83,5% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| JS `apps/scratch/index.html` | 94,3% (33/35) | 56,3% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| JS `server/src/main/resources/static/admin/tokeny.html` | 94,5% (52/55) | 67,6% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩⬜ |
| JS `index.html` | 97% (97/100) | 77,1% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| JS `apps/podzielnosc/index.html` | 97,6% (283/290) | 86,6% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| JS `apps/wspolne/sync.js` | 97,9% (95/97) | 71,9% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| JS `apps/cwicz/index.html` | 98,2% (615/626) | 79,1% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| JS `server/src/main/resources/static/admin/formularz-celu.js` | 98,8% (84/85) | 88,2% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| JS `apps/angielski/index.html` | 99,7% (317/318) | 83,9% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| JS `apps/he-she-it/index.html` | 100% (222/222) | 84,6% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| JS `apps/tabliczka/index.html` | 100% (168/168) | 82,6% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| JS `apps/wspolne/api.js` | 100% (11/11) | 60% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| JS `apps/wspolne/motyw.js` | 100% (4/4) | 100% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |
| JS `apps/wspolne/ui.js` | 100% (22/22) | 88,9% | 🟩🟩🟩🟩🟩🟩🟩🟩🟩🟩 |

</details>

<details><summary><b>Niepokryte linie</b></summary>

| Plik | Linie |
|---|---|
| `apps/angielski/index.html` | 340 |
| `apps/cwicz/index.html` | 184–185, 209, 211–213, 297, 299, 457, 483, 848 |
| `apps/info/index.html` | 19, 26 |
| `apps/podzielnosc/index.html` | 221, 253, 259, 318–320, 374 |
| `apps/scratch/index.html` | 62, 68 |
| `apps/wspolne/skroty.js` | 270 |
| `apps/wspolne/sync.js` | 79–80 |
| `index.html` | 82, 143, 148 |
| `server/src/main/resources/static/admin/formularz-celu.js` | 171 |
| `server/src/main/resources/static/admin/index.html` | 38, 78, 84, 90, 99, 211, 288–292, 298, 339–341, 426, 429–431, 437–439, 445, 458 |
| `server/src/main/resources/static/admin/samouczki.js` | 82, 130, 138, 145, 181 |
| `server/src/main/resources/static/admin/tokeny.html` | 56, 79, 101 |
| `server/src/main/java/pl/nauka/learn/LearnController.java` | 62 |
| `server/src/main/java/pl/nauka/learn/AnswerCheck.java` | 71, 116, 121–122, 128, 130 |
| `server/src/main/java/pl/nauka/learn/LearnService.java` | 112–113, 115, 167, 178, 195, 209, 225–227, 233–236, 266–267, 269, 271–272, 274, 276, 282–283, 309, 327–329, 346, 362, 388, 402–403, 420–421, 423, 425–426, 431–432, 440, 447–448, 452, 454, 479, 493, 499, 544–546, 558, 560–561, 568–569 |
| `server/src/main/java/pl/nauka/progress/ProgressController.java` | 63–64 |
| `server/src/main/java/pl/nauka/material/MaterialService.java` | 92, 97, 142, 148–150, 157–158 |
| `server/src/main/java/pl/nauka/material/SetParser.java` | 33, 64 |
| `server/src/main/java/pl/nauka/material/SeedLoader.java` | 74, 77, 95, 111, 128, 130–131, 135, 137–138, 142–143, 146–147, 150–151, 154–155, 159–160 |
| `server/src/main/java/pl/nauka/material/MaterialController.java` | 51–53, 57 |
| `server/src/main/java/pl/nauka/difficulty/DifficultyService.java` | 43, 69, 124, 141 |
| `server/src/main/java/pl/nauka/tutorials/TutorialService.java` | 107, 112, 135, 165–166, 183, 190, 199, 227, 232, 242 |
| `server/src/main/java/pl/nauka/PageController.java` | 13, 18, 23 |
| `server/src/main/java/pl/nauka/ApiDocs.java` | 23 |
| `server/src/main/java/pl/nauka/NaukaApplication.java` | 10–11 |
| `server/src/main/java/pl/nauka/SecurityConfig.java` | 140 |
| `server/src/main/java/pl/nauka/stats/StatsService.java` | 101, 135, 153, 157, 167, 172, 178, 182, 187, 191 |
| `server/src/main/java/pl/nauka/app/StudentService.java` | 57, 73 |
| `server/src/main/java/pl/nauka/app/StudentController.java` | 53 |
| `server/src/main/java/pl/nauka/goal/GoalController.java` | 103 |
| `server/src/main/java/pl/nauka/goal/GoalService.java` | 104, 116, 130–136, 138, 145, 177, 185, 192, 194, 209, 217, 245, 248, 278, 282, 330, 332, 342, 356, 361, 369, 374–376, 383–384, 391–392, 398–400, 407–408 |
| `server/src/main/java/pl/nauka/images/MissingImages.java` | 41, 48, 54 |
| `server/src/main/java/pl/nauka/images/ImageResources.java` | 25, 38 |
| `server/src/main/java/pl/nauka/images/ImageController.java` | 55, 65–67, 69, 79, 88, 90, 97, 104–105, 116, 122–123 |
| `server/src/main/java/pl/nauka/baza/BazaController.java` | 68, 72, 78–79 |
| `server/src/main/java/pl/nauka/resume/ResumeController.java` | 49, 52, 58–59 |
| `server/src/main/java/pl/nauka/resume/ResumeService.java` | 64–65, 76 |
| `server/src/main/java/pl/nauka/token/JwtKeys.java` | 90–93, 105–106, 117, 122–123 |
| `server/src/main/java/pl/nauka/token/TokenController.java` | 40 |
| `server/src/main/java/pl/nauka/token/TokenLab.java` | 88, 98–99, 108–109, 120, 134–135, 144, 148, 151–152, 172–173, 179–180, 198–199, 211–212, 219–220 |
| `server/src/main/java/pl/nauka/token/TokenService.java` | 79–80 |

</details>
