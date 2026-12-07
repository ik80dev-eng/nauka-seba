# Wymagania: Aplikacje do nauki dla Sebastiana

Wersja: **0.12** (2026-12-07) · implementacja E1: `apps/angielski/`, `apps/podzielnosc/` · Statusy: `propozycja` / `zatwierdzone` / `w toku` / `wyłączone` / `zrobione` · Priorytety: MUSI / POWINNA / MOŻE · Etapy: E1 (pierwsza wersja), E2, E3

## Zasady prowadzenia rejestru

1. Każde wymaganie ma stały identyfikator `R-nn`. Numer nadany raz nie jest nigdy używany ponownie.
2. Nowe wymaganie dostaje kolejny wolny numer.
3. Wymagań się nie usuwa. Rezygnacja = status `wyłączone` z powodem w historii.
4. Zmiana treści = edycja na miejscu + wpis w historii wymagania (data, co zmieniono). Pełna historia jest też w commitach Gita.
5. Aplikację buduje się z wymagań o statusie `zatwierdzone` dla danego etapu.

## Podsumowanie

| ID | Obszar | Wymaganie | Priorytet | Etap | Status |
|---|---|---|---|---|---|
| [R-01](#r-01) | Materiał | Import zestawu przez wklejenie tekstu | MUSI | E1 | zrobione |
| [R-02](#r-02) | Materiał | Rozszerzony format linijki | MUSI | E1 | zrobione |
| [R-03](#r-03) | Materiał | Podgląd przed zapisem | MUSI | E1 | zrobione |
| [R-04](#r-04) | Materiał | Wiele zestawów | MUSI | E1 | zrobione |
| [R-05](#r-05) | Materiał | Zestaw ze zdjęcia podręcznika | POWINNA | E2 | zatwierdzone |
| [R-06](#r-06) | Nauka | Zaliczenie po N poprawnych z rzędu | MUSI | E1 | zrobione |
| [R-07](#r-07) | Nauka | Błąd zeruje serię | MUSI | E1 | zrobione |
| [R-08](#r-08) | Nauka | Poprawienie po błędzie | MUSI | E1 | zrobione |
| [R-09](#r-09) | Nauka | Runda do skutku | MUSI | E1 | zrobione |
| [R-10](#r-10) | Zadania | Wybór i wpisywanie | MUSI | E1 | zrobione |
| [R-11](#r-11) | Zadania | Dyktando i układanie zdań | MOŻE | E3 | w toku |
| [R-12](#r-12) | Motywacja | Widoczny postęp | MUSI | E1 | zrobione |
| [R-13](#r-13) | Motywacja | Przerwa bez utraty postępu | MUSI | E1 | zrobione |
| [R-14](#r-14) | Motywacja | Podsumowanie rundy | POWINNA | E2 | zrobione |
| [R-15](#r-15) | Dźwięk | Czytanie odpowiedzi | POWINNA | E1 | zrobione |
| [R-16](#r-16) | Technika | Działa na Windowsie offline | MUSI | E1 | zrobione |
| [R-17](#r-17) | Nauka | Powtórka następnego dnia | POWINNA | E2 | zrobione |
| [R-18](#r-18) | Rodzic | Raport dla rodzica | MOŻE | E3 | zatwierdzone |
| [R-19](#r-19) | Nauka | Poziom opanowania 0–5 | MUSI | E1 | zrobione |
| [R-20](#r-20) | Nauka | Słabe pytania częściej | MUSI | E1 | zrobione |
| [R-21](#r-21) | Nauka | Tryb „tylko moje błędy” | MUSI | E1 | zrobione |
| [R-22](#r-22) | Motywacja | Ekran postępów | MUSI | E1 | zrobione |
| [R-23](#r-23) | Platforma | Wiele modułów | MUSI | E2 | zrobione |
| [R-24](#r-24) | Platforma | Hosting w kontenerze Docker (laptop, potem malinka) | MUSI | E2 | zrobione |
| [R-25](#r-25) | Platforma | Wspólny postęp | MUSI | E2 | zrobione |
| [R-26](#r-26) | Platforma | Panel rodzica | POWINNA | E2 | zrobione |
| [R-27](#r-27) | Wymowa | Sprawdzanie wymowy (rozpoznawanie mowy) | POWINNA | E2 | zrobione |
| [R-28](#r-28) | Wymowa | Punktowa ocena wymowy | MOŻE | E3 | zatwierdzone |
| [R-29](#r-29) | Matematyka | Moduł: cechy podzielności | MUSI | E1 | zrobione |
| [R-30](#r-30) | Matematyka | Wyjaśnienie błędu | MUSI | E1 | zrobione |
| [R-31](#r-31) | Matematyka | Tryb nauki | MUSI | E1 | zrobione |
| [R-32](#r-32) | Matematyka | Tryb testu | MUSI | E1 | zrobione |
| [R-33](#r-33) | Matematyka | Opanowanie materiału | MUSI | E1 | zrobione |
| [R-34](#r-34) | Rodzic | Logowanie administratora i ustawienia ucznia | MUSI | E2 | zrobione |
| [R-35](#r-35) | Rodzic | Tymczasowy tryb rodzica z PIN-em (bez serwera) | POWINNA | E1 | wyłączone |
| [R-36](#r-36) | Platforma | Praca bez serwera i synchronizacja | MUSI | E2 | w toku |
| [R-37](#r-37) | Rodzic | Cel nauki i wskaźniki | MUSI | E2 | zrobione |
| [R-38](#r-38) | Uczeń | Ekran startowy tylko z bieżącym celem | MUSI | E2 | zrobione |
| [R-39](#r-39) | Uczeń | Najpierw cały materiał w trybie nauki, potem test | MUSI | E2 | zrobione |
| [R-40](#r-40) | Matematyka | Zamiana jednostek | POWINNA | E2 | zrobione |
| [R-41](#r-41) | Matematyka | Data i czas: zegar, upływ czasu, kalendarz | POWINNA | E2 | zrobione |
| [R-42](#r-42) | Przyroda | Kierunki świata | POWINNA | E2 | zrobione |
| [R-43](#r-43) | Rodzic | Obrazki i rysunki w pytaniach | POWINNA | E2 | zrobione |
| [R-44](#r-44) | Przyroda | Europa: kraj na mapie i flagi | POWINNA | E2 | zrobione |
| [R-45](#r-45) | Angielski | Słówka z obrazków: przedmioty, czynności, kolory, pory roku | POWINNA | E2 | zrobione |
| [R-46](#r-46) | Angielski | Rozumienie ze słuchu | POWINNA | E2 | zrobione |
| [R-47](#r-47) | Rodzic | Wyszukiwarka celów | POWINNA | E2 | zrobione |
| [R-48](#r-48) | Platforma | Wersja, „Co nowego” i lista funkcji | POWINNA | E2 | zrobione |
| [R-49](#r-49) | Uczeń | Imię ucznia | POWINNA | E2 | zrobione |
| [R-50](#r-50) | Rodzic | Statystyki ucznia dla całego materiału | MUSI | E2 | zrobione |
| [R-51](#r-51) | Platforma | Kilku uczniów | MUSI | E2 | zrobione |
| [R-52](#r-52) | Logika | Zadania logiczne jak w testach Mensa | POWINNA | E2 | zrobione |
| [R-53](#r-53) | Nauka | Przerwana runda wraca w tym samym miejscu | MUSI | E2 | zrobione |
| [R-54](#r-54) | Platforma | Kopie zapasowe bazy | MUSI | E2 | zrobione |
| [R-55](#r-55) | Platforma | Stan serwera i samoczynny restart | POWINNA | E2 | zrobione |
| [R-56](#r-56) | Platforma | Wszystkie aplikacje zapisują postęp na serwerze | MUSI | E2 | zrobione |
| [R-57](#r-57) | Platforma | Aplikacja otwiera się bez serwera i da się ją zainstalować | MUSI | E2 | zrobione |
| [R-58](#r-58) | Nauka | Codzienna powtórka w odstępach | POWINNA | E2 | zrobione |
| [R-59](#r-59) | Motywacja | Seria dni nauki | POWINNA | E2 | zrobione |
| [R-60](#r-60) | Polski | Ortografia | POWINNA | E2 | zrobione |
| [R-61](#r-61) | Technika | Testy przeglądarkowe w CI | POWINNA | E2 | zrobione |
| [R-62](#r-62) | Angielski | Phrasal verbs: zdania, znaczenia, obrazki | POWINNA | E2 | zrobione |
| [R-63](#r-63) | Angielski | Zdania warunkowe z rysunkiem | POWINNA | E2 | zrobione |
| [R-64](#r-64) | Angielski | Czasy na osi czasu | POWINNA | E2 | zrobione |
| [R-65](#r-65) | Angielski | Słownictwo: IT, AI, Java, Spring | MOŻE | E2 | zrobione |
| [R-66](#r-66) | Angielski | Słowa o podobnej wymowie | POWINNA | E2 | zrobione |
| [R-67](#r-67) | Panel rodzica | Co uczeń robi teraz, czas nauki, etap celu | POWINNA | E2 | zrobione |
| [R-68](#r-68) | Materiał | Materiał jako pliki w repozytorium | MUSI | E2 | zrobione |
| [R-69](#r-69) | Materiał | Postęp ucznia zostaje przy poprawkach treści | MUSI | E2 | zrobione |
| [R-70](#r-70) | Cele | Kolejka celów (ścieżka nauki) | POWINNA | E2 | zrobione |
| [R-71](#r-71) | Cele | Cel z wybranych pytań, kopia celu dla innego ucznia | POWINNA | E2 | zrobione |
| [R-72](#r-72) | Cele | Plan dzienny do terminu | POWINNA | E2 | zrobione |
| [R-73](#r-73) | Panel rodzica | Podpowiedzi z danych ucznia | MOŻE | E2 | zrobione |
| [R-74](#r-74) | Materiał | Biblioteka pytań i wygodny edytor zestawu | POWINNA | E2 | zrobione |
| [R-75](#r-75) | Materiał | Lista pytań do poprawy | POWINNA | E2 | zrobione |

## Szczegóły

### R-01

**Import zestawu przez wklejenie tekstu**

- Obszar: Materiał
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

Rodzic dodaje zestaw, wklejając tekst; jedna linijka to jedno pytanie w formacie `pytanie = odpowiedź`.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zrobione w `apps/angielski`

### R-02

**Rozszerzony format linijki**

- Obszar: Materiał
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

Format obsługuje: zdanie z luką `___`, błędne odpowiedzi do przycisków po `|`, podpowiedź po polsku po `;`, kilka poprawnych odpowiedzi rozdzielonych `/`.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zrobione w `apps/angielski`

### R-03

**Podgląd przed zapisem**

- Obszar: Materiał
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

Przed zapisem aplikacja pokazuje liczbę wczytanych pytań i wskazuje linijki z błędami.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zrobione w `apps/angielski`

### R-04

**Wiele zestawów**

- Obszar: Materiał
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

Aplikacja przechowuje wiele zestawów; każdy można edytować i usunąć.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zrobione w `apps/angielski`

### R-05

**Zestaw ze zdjęcia podręcznika**

- Obszar: Materiał
- Priorytet: POWINNA
- Etap: E2
- Status: zatwierdzone

Zdjęcie strony z podręcznika można zamienić na zestaw w formacie R-01/R-02 (wykonuje Claude, poza aplikacją).

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2) — proces poza aplikacją: rodzic wysyła zdjęcie, Claude zwraca listę w formacie R-02

### R-06

**Zaliczenie po N poprawnych z rzędu**

- Obszar: Nauka
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

Pytanie jest zaliczone dopiero po N poprawnych odpowiedziach z rzędu (domyślnie 3, rodzic ustawia 2–5).

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zrobione w `apps/angielski`

### R-07

**Błąd zeruje serię**

- Obszar: Nauka
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

Błędna odpowiedź zeruje serię dla pytania, a pytanie wraca po 2–3 innych.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zrobione w `apps/angielski`

### R-08

**Poprawienie po błędzie**

- Obszar: Nauka
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

Po błędzie dziecko musi samo podać poprawną odpowiedź, zanim przejdzie dalej.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zrobione w `apps/angielski`

### R-09

**Runda do skutku**

- Obszar: Nauka
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

Runda kończy się dopiero, gdy wszystkie pytania zestawu są zaliczone.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zrobione w `apps/angielski`

### R-10

**Wybór i wpisywanie**

- Obszar: Zadania
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

Dostępne są zadania z wyborem z przycisków i z wpisywaniem z klawiatury; tryb mieszany: najpierw wybór, potem wpisywanie.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zrobione w `apps/angielski`

### R-11

**Dyktando i układanie zdań**

- Obszar: Zadania
- Priorytet: MOŻE
- Etap: E3
- Status: w toku

Zadania typu dyktando (słuchasz i wpisujesz) oraz układanie zdania z rozsypanych słów.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-07: dyktando realizowane w ramach R-60; układanie zdań nadal czeka
- 2026-12-07: dyktando zrobione (wersja 1.16.0): znacznik [dyktuj …], polski lektor, zestawy pl-dyktando-slowa i pl-dyktando-zdania; układanie zdań jeszcze nie

### R-12

**Widoczny postęp**

- Obszar: Motywacja
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

W trakcie rundy widać „opanowane X z Y” i rosnącą wieżę z klocków.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zrobione w `apps/angielski`

### R-13

**Przerwa bez utraty postępu**

- Obszar: Motywacja
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

Dziecko może w każdej chwili zrobić przerwę i wrócić bez utraty postępu.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zrobione w `apps/angielski`

### R-14

**Podsumowanie rundy**

- Obszar: Motywacja
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Po rundzie: czas, liczba pomyłek, najtrudniejsze pytania, rekord zestawu.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zrobione w `apps/angielski`

### R-15

**Czytanie odpowiedzi**

- Obszar: Dźwięk
- Priorytet: POWINNA
- Etap: E1
- Status: zrobione

Poprawna odpowiedź jest czytana na głos po angielsku; rodzic wybiera głos (najlepsze oznaczone).

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zrobione w `apps/angielski`

### R-16

**Działa na Windowsie offline**

- Obszar: Technika
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

Aplikacja działa na komputerze Sebastiana (Windows), także bez internetu; postęp zapisany lokalnie.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zrobione w `apps/angielski` — aplikacja offline w jednym pliku HTML; instalator: deploy/windows (Edge w trybie aplikacji)

### R-17

**Powtórka następnego dnia**

- Obszar: Nauka
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Następnego dnia aplikacja proponuje powtórkę najtrudniejszych pytań.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zrobione w `apps/angielski` — karta „Powtórka dnia” na ekranie startowym: do 20 pytań z pomyłkami (poziom ≤ 3) ćwiczonych przed dzisiaj

### R-18

**Raport dla rodzica**

- Obszar: Rodzic
- Priorytet: MOŻE
- Etap: E3
- Status: zatwierdzone

Raport: ile dziecko ćwiczyło i co sprawia mu trudność.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)

### R-19

**Poziom opanowania 0–5**

- Obszar: Nauka
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

Każde pytanie ma poziom opanowania 0–5; dobra odpowiedź podnosi poziom, błąd obniża.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zrobione w `apps/angielski` — poziom: dobra odpowiedź +1, błąd −2; „opanowane” = poziom 3–5

### R-20

**Słabe pytania częściej**

- Obszar: Nauka
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

Pytania na niskim poziomie pojawiają się częściej niż opanowane.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zrobione w `apps/angielski` — losowanie z wagą 6 − poziom (+2, jeśli dziś był błąd)

### R-21

**Tryb „tylko moje błędy”**

- Obszar: Nauka
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

Osobny tryb treningu wyłącznie słabych pytań (niski poziom lub ostatnie błędy).

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zrobione w `apps/angielski` — przycisk „Błędy (n)”: pytania z pomyłkami i poziomem ≤ 3

### R-22

**Ekran postępów**

- Obszar: Motywacja
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

Ekran postępów: procent opanowanego materiału, poziomy pytań, lista do przećwiczenia.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zrobione w `apps/angielski`

### R-23

**Wiele modułów**

- Obszar: Platforma
- Priorytet: MUSI
- Etap: E2
- Status: zrobione

Platforma z wieloma modułami (angielski, tabliczka mnożenia, podzielność liczb…); dziecko wybiera moduł z menu.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-07: status uporządkowany: zrobione wcześniej (wersje 1.0–1.11), rejestr nie był zaktualizowany

### R-24

**Hosting w kontenerze Docker (laptop, potem malinka)**

- Obszar: Platforma
- Priorytet: MUSI
- Etap: E2
- Status: zrobione

Serwer i aplikacje działają w kontenerze Docker w sieci domowej i są dostępne z komputera, tabletu i telefonu bez instalacji. Etap 1: kontener na laptopie rodzica. Docelowo: ten sam obraz na Raspberry Pi (obraz wieloarchitekturowy amd64 + arm64, uruchamiany przez docker compose).

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zmiana: hosting najpierw na laptopie rodzica w kontenerze Docker, docelowo na malince
- 2026-12-05: w toku — szkielet: `server/` (Spring Boot), `deploy/docker/compose.yml` (Traefik + DuckDNS), instrukcja `deploy/docker/SERWER.md`
- 2026-12-07: status uporządkowany: zrobione wcześniej (wersje 1.0–1.11), rejestr nie był zaktualizowany

### R-25

**Wspólny postęp**

- Obszar: Platforma
- Priorytet: MUSI
- Etap: E2
- Status: zrobione

Postęp zapisuje się na serwerze (kontener Docker, R-24), więc jest wspólny dla wszystkich urządzeń. Baza w wolumenie Dockera, żeby przetrwała aktualizację kontenera.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zmiana: hosting najpierw na laptopie rodzica w kontenerze Docker, docelowo na malince
- 2026-12-05: w toku — baza SQLite: postęp uczeń × pytanie, zdarzenia odpowiedzi, sesje; API `POST /api/events`, `POST /api/sessions`, `GET /api/progress`; aplikacje jeszcze nie wysyłają postępu
- 2026-12-05: `apps/cwicz/` i `apps/podzielnosc/` (w trybie celu) wysyłają odpowiedzi i sesje na serwer (`apps/wspolne/sync.js`)
- 2026-12-07: status uporządkowany: zrobione wcześniej (wersje 1.0–1.11), rejestr nie był zaktualizowany

### R-26

**Panel rodzica**

- Obszar: Platforma
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Prosty panel rodzica na serwerze (R-24) do wgrywania nowych wersji modułów i materiałów.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zmiana: hosting najpierw na laptopie rodzica w kontenerze Docker, docelowo na malince
- 2026-12-07: status uporządkowany: panel rodzica (cele, materiał, obrazki, uczniowie, statystyki, serwer). Nowe wersje aplikacji wgrywa się przez git pull + docker compose, nie przez panel

### R-27

**Sprawdzanie wymowy (rozpoznawanie mowy)**

- Obszar: Wymowa
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Dziecko mówi zdanie do mikrofonu, aplikacja sprawdza, czy zostało rozpoznane poprawnie (rozpoznawanie mowy w przeglądarce). Wymaga HTTPS na serwerze (R-24).

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)
- 2026-12-05: zmiana: hosting najpierw na laptopie rodzica w kontenerze Docker, docelowo na malince
- 2026-12-06: w toku — `apps/cwicz/`: zdanie czytane na głos (etap „Poznaj” i po odpowiedzi, przycisk 🔊) oraz przycisk 🎤 „Powiedz” (rozpoznawanie mowy w przeglądarce, porównanie z poprawnym zdaniem; nie wpływa na postęp). Mikrofon działa tylko przez HTTPS albo na `localhost`, w przeglądarkach z rozpoznawaniem mowy (Chrome, Edge); do sprawdzenia na tablecie po uruchomieniu HTTPS
- 2026-12-06: na prośbę rodzica: **wymóg wymowy** — ustawienie celu „Wymagaj wymowy” z najwyższą liczbą prób (`sayTries`, 1–10, domyślnie 5; 0 = bez wymogu, jak dotąd tylko dobrowolny przycisk 🎤). Panel rodzica: przy tworzeniu celu i przy istniejącym celu. W trybie nauki wymóg działa tam, gdzie najwięcej daje: (1) etap „Poznaj” — najpierw lektor, potem uczeń powtarza; (2) po poprawieniu błędu i (3) gdy pytanie zostaje zaliczone (ostatnia z `need` dobrych odpowiedzi) — uczeń mówi najpierw sam, lektor czyta wzór dopiero po próbie (przywołanie z pamięci zamiast echa). Po pozostałych dobrych odpowiedziach 🎤 jest dobrowolne. Do rozpoznania „Dalej” jest zablokowane; licznik „próba X z N”; po nieudanej próbie lektor czyta wzór i mikrofon włącza się znowu. Próbą jest każde zakończone słuchanie (źle rozpoznane albo cisza). Po N nieudanych próbach „Dalej” się odblokowuje („Nie udało się rozpoznać w N próbach — możesz iść dalej”), bo rozpoznawanie bywa zawodne. Zdanie jest rozpoznane, gdy któraś wersja z rozpoznawania zawiera całe zdanie. Bez mikrofonu (brak HTTPS, przeglądarka bez rozpoznawania mowy, odmowa dostępu) wymóg jest pomijany z komunikatem. W teście wymogu nie ma. Koniec rundy: „Wymowa: rozpoznane X z Y zdań”
- 2026-12-07: status uporządkowany: zrobione wcześniej (wersje 1.0–1.11), rejestr nie był zaktualizowany

### R-28

**Punktowa ocena wymowy**

- Obszar: Wymowa
- Priorytet: MOŻE
- Etap: E3
- Status: zatwierdzone

Ocena wymowy z punktami za dokładność i płynność (np. Azure Pronunciation Assessment).

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.2)

### R-29

**Moduł: cechy podzielności**

- Obszar: Matematyka
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

Moduł do nauki cech podzielności przez 2, 3, 4, 5, 6, 9, 10, 25 i 100; trzy rodzaje zadań: „czy dzieli się?” (tak/nie), „która liczba dzieli się?”, „wstaw brakującą cyfrę”.

Historia:
- 2026-12-05: utworzone i zatwierdzone (v0.3)
- 2026-12-05: zrobione w `apps/podzielnosc` — zadania generowane losowo; poprawność sprawdzona automatycznie na 39 000 pytań i wszystkich liczbach 10–2999

### R-30

**Wyjaśnienie błędu**

- Obszar: Matematyka
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

Po błędzie aplikacja wyjaśnia na konkretnej liczbie, dlaczego jest tak, a nie inaczej (np. suma cyfr, dwie ostatnie cyfry), a dziecko musi potwierdzić przeczytanie („Rozumiem, dalej”).

Historia:
- 2026-12-05: utworzone i zatwierdzone (v0.3)
- 2026-12-05: zrobione w `apps/podzielnosc`

### R-31

**Tryb nauki**

- Obszar: Matematyka
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

Tryb nauki: przy pierwszym spotkaniu cechy pokazuje regułę z przykładem, ma przycisk „Przypomnij regułę”, natychmiastową informację zwrotną i trwa do skutku (każda wybrana cecha 3 razy z rzędu).

Historia:
- 2026-12-05: utworzone i zatwierdzone (v0.3)
- 2026-12-05: zrobione w `apps/podzielnosc` — „do skutku” = 3 dobre odpowiedzi z rzędu dla każdej wybranej cechy

### R-32

**Tryb testu**

- Obszar: Matematyka
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

Tryb testu: 10/20/30 pytań z wybranych cech, bez podpowiedzi i bez informacji w trakcie; na końcu wynik w %, wynik dla każdej cechy i omówienie każdego błędu.

Historia:
- 2026-12-05: utworzone i zatwierdzone (v0.3)
- 2026-12-05: zrobione w `apps/podzielnosc`

### R-33

**Opanowanie materiału**

- Obszar: Matematyka
- Priorytet: MUSI
- Etap: E1
- Status: zrobione

Ekran startowy pokazuje, jaka część materiału jest opanowana: procent ogółem, poziom 0–5 każdej cechy i historię ostatnich testów.

Historia:
- 2026-12-05: utworzone i zatwierdzone (v0.3)
- 2026-12-05: zrobione w `apps/podzielnosc` — opanowanie ogółem = suma poziomów / (9 cech × 5); cecha opanowana przy poziomie ≥ 3

### R-34

**Logowanie administratora i ustawienia ucznia**

- Obszar: Rodzic
- Priorytet: MUSI
- Etap: E2
- Status: zrobione

Rodzic (administrator) loguje się hasłem i ustawia dla ucznia: materiał (zestawy angielskiego, cechy podzielności), zakres aktywnych zestawów/cech, liczbę powtórek do zaliczenia, rodzaj zadań, długość testu i opcjonalnie termin sprawdzianu. Uczeń widzi tylko ustawiony materiał i nie może zmieniać ustawień. Ustawienia obowiązują na wszystkich urządzeniach ucznia. Rozszerza R-26; zależy od R-24 i R-25. Analiza: A-01.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.7)
- 2026-12-05: w toku — szkielet: logowanie admina (Spring Security, BCrypt, CSRF), `GET/PUT /api/settings`, panel `/admin` (edycja JSON); brakuje: formularza ustawień, limitu prób logowania, użycia ustawień w aplikacjach
- 2026-12-05: panel `/admin`: zakładki Cele (formularz celu, lista ze wskaźnikami, zmiana statusu) i Materiał (lista zestawów, edycja i dodawanie w formacie importu z listą pominiętych linijek)
- 2026-12-07: status uporządkowany: zrobione wcześniej (wersje 1.0–1.11), rejestr nie był zaktualizowany

### R-35

**Tymczasowy tryb rodzica z PIN-em (bez serwera)**

- Obszar: Rodzic
- Priorytet: POWINNA
- Etap: E1
- Status: wyłączone

Do czasu uruchomienia malinki: edycja zestawów i ustawienia (powtórki, tryb, zakres) są ukryte za 4-cyfrowym PIN-em rodzica na danym urządzeniu. Zabezpieczenie tylko przed przypadkową zmianą przez dziecko, nie przed kimś, kto zna przeglądarkę. Analiza: A-01.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.7)
- 2026-12-07: wyłączone: tymczasowe rozwiązanie bez serwera nie jest potrzebne, bo serwer z logowaniem rodzica (R-34) działa

### R-36

**Praca bez serwera i synchronizacja**

- Obszar: Platforma
- Priorytet: MUSI
- Etap: E2
- Status: zrobione toku

Gdy serwer jest niedostępny (laptop wyłączony lub uśpiony), aplikacje działają dalej na ostatnio pobranym materiale i ustawieniach, a postęp zapisują lokalnie. Po ponownym połączeniu postęp jest wysyłany na serwer i scalany (bez utraty odpowiedzi z żadnego urządzenia).

Historia:
- 2026-12-05: utworzone (wynika z hostingu na laptopie, R-24)
- 2026-12-05: zatwierdzone (v0.7)
- 2026-12-05: w toku — kolejka odpowiedzi w przeglądarce, wysyłanie po powrocie serwera (ponowienie co 30 s), ostatnio pobrany cel i pytania z pamięci przeglądarki
- 2026-12-07: kolejka odpowiedzi i ostatnio pobrany materiał działają; brakuje otwierania aplikacji bez serwera — R-57
- 2026-12-07: zrobione razem z R-57 (wersja 1.14.0): aplikacja otwiera się bez serwera

### R-37

**Cel nauki i wskaźniki**

- Obszar: Rodzic
- Priorytet: MUSI
- Etap: E2
- Status: zrobione

Rodzic ustawia dla bieżącego zakresu materiału **cel** i sprawdza, jak daleko do niego jest uczeń. Cel ma:
- zakres: wybrane zestawy / cechy (bieżący materiał, z R-34),
- ilość: ile pytań z zakresu ma być w puli (np. wszystkie albo 30 losowych),
- wymagane przećwiczenie: ile razy każde pytanie ma być poprawnie powtórzone,
- wskaźniki do osiągnięcia, np. odsetek pytań opanowanych (poziom ≥ 3), wynik testu (np. ≥ 90%), liczba dni ćwiczeń przed terminem, maksymalny odsetek błędów w ostatnim tygodniu,
- termin (opcjonalnie, np. data sprawdzianu).

Uczeń widzi pasek postępu do celu; rodzic w panelu widzi stan każdego wskaźnika (osiągnięty / brakuje X) i trend dzień po dniu. Po osiągnięciu celu aplikacja to pokazuje, a rodzic może ustawić następny. Rozszerza R-34 i R-18; zależy od R-25. Struktura danych: A-02.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.10)
- 2026-12-05: w toku — baza i API celów ze wskaźnikami (`/api/goals`); brakuje formularza w panelu rodzica
- 2026-12-05: formularz celu w panelu rodzica (zakres, liczba pytań, powtórki, termin, 5 wskaźników z progami); nowy cel zastępuje poprzedni w obszarze
- 2026-12-07: status uporządkowany: zrobione wcześniej (wersje 1.0–1.11), rejestr nie był zaktualizowany

### R-38

**Ekran startowy tylko z bieżącym celem**

- Obszar: Uczeń
- Priorytet: MUSI
- Etap: E2
- Status: zrobione

Po wejściu do aplikacji uczeń od razu widzi **tylko to, co rodzic ustawił jako bieżące**, bez szukania i wybierania:
- widoczne są wyłącznie aktywne obszary (np. angielski i matematyka; zwykle 1–2), pozostałe obszary, tematy i zestawy są ukryte,
- każdy aktywny obszar to jedna duża karta: nazwa bieżącego celu, pasek postępu do celu (R-37) i jeden przycisk „Ćwicz”, który od razu uruchamia sesję w ustawionym zakresie i trybie,
- przy jednym aktywnym obszarze sesję można zacząć jednym kliknięciem,
- uczeń nie wybiera zestawów, trybu ani liczby powtórek (to ustawia rodzic, R-34); edytor i import materiału są tylko w panelu rodzica.
Bez ustawionego celu aplikacja pokazuje komunikat „Poproś rodzica o ustawienie materiału”. Zależy od R-34, R-37; przy braku serwera działa na ostatnio pobranych ustawieniach (R-36).

Historia:
- 2026-12-05: utworzone
- 2026-12-05: zatwierdzone (v0.10)
- 2026-12-05: w toku — API `GET /api/home` (karty aktywnych obszarów z postępem) i `GET /api/goals/{id}/items`; brakuje ekranu ucznia
- 2026-12-05: strona startowa z serwera pokazuje tylko karty bieżących celów (postęp, wskaźniki, „Ćwicz”, „Zrób test”); bez celu: „Poproś rodzica o ustawienie materiału”; na GitHub Pages bez zmian (lista aplikacji). Ćwiczenie celu: `apps/cwicz/` (angielski, tabliczka, he/she/it), podzielność w `apps/podzielnosc/?goal=`
- 2026-12-06: „Zrób test” zależy od R-39 (zablokowany, dopóki cały materiał nie jest poznany w trybie nauki)
- 2026-12-07: status uporządkowany: zrobione wcześniej (wersje 1.0–1.11), rejestr nie był zaktualizowany

### R-39

**Najpierw cały materiał w trybie nauki, potem test**

- Obszar: Uczeń
- Priorytet: MUSI
- Etap: E2
- Status: zrobione

Kolejność pracy z celem: **nauka → sprawdzenie pokrycia → test**.
- Tryb nauki prowadzi przez cały materiał celu: najpierw pytania jeszcze niepoznane, po kolei, w rundach po 8.
- Każde nowe pytanie jest najpierw pokazane w etapie „Poznaj” (pytanie z poprawną odpowiedzią, podpowiedź; w angielskim zdanie czytane na głos i przycisk 🎤, R-27), potem ćwiczone do skutku.
- Pytanie jest **poznane**, gdy w trybie nauki zostało zaliczone `need` razy pod rząd (ustawienie celu, domyślnie 3). Poznanie zapisuje się na serwerze i nie cofa się po późniejszych błędach.
- Aplikacja pokazuje pokrycie: „Poznane w trybie nauki: X z Y” (ekran ucznia, ćwiczenie, panel rodzica).
- Test celu jest zablokowany, dopóki wszystkie pytania z puli celu nie są poznane; potem odblokowuje się automatycznie.
- Podzielność: pytaniem jest cecha; cecha poznana = zaliczona w trybie nauki 3 razy z rzędu (R-31).

Zależy od R-37, R-38. Dane: tabela `learned` (A-02).

Historia:
- 2026-12-06: utworzone na prośbę rodzica: „najpierw tryb nauki całości, potem ocena, czy cały materiał jest pokryty, dopiero potem test”
- 2026-12-06: zrobione w `apps/cwicz/` i `apps/podzielnosc/`; serwer: zdarzenie odpowiedzi z polem `learned`, `GET /api/progress` zwraca `learned`, cel zwraca `learned` i `testUnlocked`

### R-40

**Zamiana jednostek**

- Obszar: Matematyka
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Temat „Zamiana jednostek” (ćwiczenie w `apps/cwicz/`), zestawy: długość (mm, cm, dm, m, km), masa (g, dag, kg, t), czas (s, min, h, doba), mieszane i pieniądze (np. 2 m 35 cm, 3 zł 50 gr). Pytanie „1 m to ___ cm”, podpowiedź z zależnością między jednostkami, błędne odpowiedzi typowe dla pomyłki o zero (×10, :10). Odpowiedź liczbowa może być wpisana ze spacją lub kropką (2 500 = 2500, 1.5 = 1,5).

Historia:
- 2026-12-06: utworzone i zrobione na prośbę rodzica

### R-41

**Data i czas: zegar, upływ czasu, kalendarz**

- Obszar: Matematyka
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Temat „Data i czas”, zestawy:
- Zegar — tarcza zegara rysowana w pytaniu (`[zegar 3:15]` w tekście pytania), „Która godzina?”; dobra odpowiedź w zapisie 12- i 24-godzinnym, błędne: pomylona mała wskazówka, odwrócone minuty, zamienione wskazówki.
- Godziny — „wpół do”, „kwadrans po”, „za pięć”, zegar 24-godzinny, północ i południe.
- Upływ czasu — ile minut od–do, o której się skończy / zaczęło, przez północ; typowy błąd „odejmowania jak liczb” (9:40 − 8:15 = 125) jako błędna odpowiedź.
- Kalendarz — jutro, pojutrze, wczoraj, przedwczoraj, za tydzień; daty na przełomie miesięcy, liczba dni w miesiącu, ile dni od–do.
Godzina może być wpisana jako 3:15, 03:15 albo 3.15.

Historia:
- 2026-12-06: utworzone i zrobione na prośbę rodzica

### R-42

**Kierunki świata**

- Obszar: Przyroda (nowy obszar — cel z kierunków może być bieżący równolegle z celem z matematyki, R-38)
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Temat „Kierunki świata”, zestawy:
- Podstawy — północ na mapie u góry, Słońce (wschód, zachód, południe), kompas, kierunki przeciwne, skróty N/S/E/W i pośrednie (NE, NW, SE, SW), co mam po prawej / lewej / za plecami, skręty w prawo i w lewo.
- Na mapie: X jest na ___ od Y — mapka 3×3 z obiektami (dom, szkoła, park, …) i różą kierunków (`[mapa …]` w tekście pytania), 8 kierunków; można wpisać nazwę albo skrót.
- Na mapie: co jest na ___ od Y?

Historia:
- 2026-12-06: utworzone i zrobione na prośbę rodzica: „rozwiń dla Sebastiana tak, żeby mógł opanować dobrze kierunki świata, co gdzie jest”

### R-43

**Obrazki i rysunki w pytaniach**

- Obszar: Rodzic (materiał), Uczeń (ćwiczenie)
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Pytanie może zawierać znacznik, który ćwiczenie zamienia na obrazek lub rysunek:
- `[obraz nazwa.png]` — obrazek wgrany przez rodzica albo dołączony do aplikacji (`flagi/pl.svg`, `ang/1f4d6.svg`, katalog `apps/obrazy/`);
- `[europa pl]` — mapa Europy z zaznaczonym krajem (małe kraje dodatkowo w kółku);
- `[zegar 3:15]` — tarcza zegara, `[zegary 8:15 9:40]` — dwa zegary ze strzałką;
- `[kolor #e53935]` — kolorowy prostokąt;
- `[mapa …]` — plan 3×3 z kierunkami świata (R-42).

Rodzic wgrywa obrazki w zakładce Materiał → Obrazki (PNG, JPG, GIF, WEBP, do 3 MB; serwer sprawdza zawartość pliku, nie przyjmuje SVG) i kopiuje znacznik do pytania. Obrazki leżą w `IMAGES_DIR` (w Dockerze `/data/obrazy`, razem z bazą — przetrwają aktualizację). Uczeń widzi obrazki bez logowania (`/obrazy/…`). Znaczniki nie są czytane na głos. Odpowiedź wpisana bez polskich znaków („Wlochy”) jest zaliczana, ćwiczenie pokazuje pisownię.

Do zadań z czasem dodano zestaw „Zegary: ile minęło, która będzie” (dwa zegary, zegar + ile minut później).

Historia:
- 2026-12-06: utworzone i zrobione na prośbę rodzica: „niektóre pytania będą wymagały obrazka”, „do zadań z czasem będzie można dodać obrazy zegara”

### R-44

**Europa: kraj na mapie i flagi**

- Obszar: Przyroda
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Temat „Europa: kraje na mapie i flagi”, 46 krajów w dwóch grupach (Zachodnia i Północna; Środkowa, Wschodnia i Bałkany):
- Mapa — zaznaczony kontur kraju, pytanie „Jaki kraj jest zaznaczony na mapie?”, błędne odpowiedzi to sąsiedzi, podpowiedź — stolica.
- Flagi — „Czyja to flaga?”, błędne odpowiedzi to podobne flagi (Polska/Monako, Rumunia/Mołdawia, Irlandia/Włochy, krzyże skandynawskie …), podpowiedź — opis flagi.

Mapa: Natural Earth 1:50m (domena publiczna) przez world-atlas, rzut azymutalny równopolowy; Krym zaznaczony jako Ukraina. Flagi: flag-icons (MIT). Licencje: `apps/obrazy/LICENCJE.md`.

Historia:
- 2026-12-06: utworzone i zrobione na prośbę rodzica: „na mapie Europy będzie zaznaczony kontur danego kraju i Seba musi odpowiedzieć, jaki to kraj, dodatkowo test z flagami Europy”

### R-45

**Słówka z obrazków: przedmioty, czynności, kolory, pory roku**

- Obszar: Angielski
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Temat „Słówka z obrazków”, zestawy: Things (What is it? It's a book.), Activities (What are you doing? I'm swimming.), Colours (prostokąt koloru i owoce/zwierzęta), Seasons (obrazki i opisy). Uczeń odpowiada słowem; „a book” i „book” są dobre, „grey/gray”, „autumn/fall”. Zdanie z odpowiedzią można odsłuchać i powiedzieć (R-27). Obrazki: Twemoji (CC-BY 4.0).

Historia:
- 2026-12-06: utworzone i zrobione na prośbę rodzica: „test z angielskiego, ale na podstawie obrazków: przedmioty, aktywności, kolory, pory roku”

### R-46

**Rozumienie ze słuchu**

- Obszar: Angielski
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Aplikacja czyta tekst po angielsku (lektor przeglądarki), uczeń zaznacza odpowiedź: słowo, zdanie albo obrazek. Znacznik w pytaniu: `[słuchaj tekst]`; odpowiedź-obrazek: `[ang kod]` lub `[flaga kod]`.
- Tekst czytany od razu po pokazaniu pytania; przyciski „🔊 Posłuchaj” i „🐢 Wolniej” — można słuchać dowolnie wiele razy.
- Tekst nagrania jest ukryty do odpowiedzi; pokazuje się po odpowiedzi (dobrej lub złej) i w etapie „Poznaj”.
- Zawsze wybór z 4 odpowiedzi (także w teście); bez wymogu wymowy.
- Dłuższe teksty czytane zdanie po zdaniu. Gdy przeglądarka nie ma lektora, tekst jest widoczny od razu.

Temat „Rozumienie ze słuchu”, zestawy od najkrótszych: słowa → obrazek (30), krótkie zdania (20), dialogi (12), dłuższe teksty z kilkoma pytaniami do każdego (5 tekstów, 23 pytania).

Historia:
- 2026-12-06: utworzone i zrobione na prośbę rodzica: „rozumienie ze słuchu, czyli apka wypowiada tekst po ang, a dziecko musi zaznaczyć odpowiedź w postaci zdania, obrazka lub konkretnego słowa; teksty dłuższe i krótsze”

### R-47

**Wyszukiwarka celów**

- Obszar: Rodzic
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Nad listą celów: pole wyszukiwania (nazwa celu, obszar, nazwy i identyfikatory zestawów; bez rozróżniania polskich znaków, kilka słów naraz), filtr stanu (domyślnie „Bieżące”) i obszaru. Licznik „Pokazano X z Y celów”, trafienia podświetlone. Bieżące cele na górze, dalej od najnowszych.

Historia:
- 2026-12-06: utworzone i zrobione na prośbę rodzica: „dodaj wyszukiwarkę aktywnych celów, bo robi się ich sporo”

### R-48

**Wersja, „Co nowego” i lista funkcji**

- Obszar: Platforma
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

- Jedno źródło: `server/src/main/resources/wersje.json` — wersje (numer, data, tytuł, zmiany; najnowsza pierwsza) i funkcje aplikacji w grupach. `GET /api/version` (publiczne).
- Numer wersji w `pom.xml` musi być taki sam jak pierwszy wpis w `wersje.json` (pilnuje test). Nowa wersja = nowy wpis na początku listy + zmiana w `pom.xml`.
- Ekran startowy: „Wersja X · co nowego?” w stopce. Po aktualizacji jednorazowo karta „🎁 Nowa wersja” ze zmianami od wersji ostatnio widzianej na tym urządzeniu (pamiętana w przeglądarce); przy pierwszym uruchomieniu nie pokazuje się.
- Strona „O aplikacji” (`apps/info/`): aktualna wersja i zmiany względem poprzedniej, historia wszystkich wersji, co potrafi aplikacja, materiał do nauki (obszary, tematy, liczba pytań — z bazy).
- Panel rodzica: numer wersji w nagłówku.

Historia:
- 2026-12-06: utworzone i zrobione na prośbę rodzica: „wyświetlać aktualną wersję i zmiany w stosunku do wersji poprzedniej, wyświetlić ficzery, jakie ma aplikacja”

### R-49

**Imię ucznia**

- Obszar: Uczeń
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Przed rozpoczęciem nauki ekran startowy pyta „Jak masz na imię?” (dopóki imię nie jest ustawione). Imię zapisuje się na serwerze (`student.name`, `GET /api/student`, `POST /api/student/name`; same litery, spacja, kropka, apostrof i myślnik, do 30 znaków, pierwsza litera wielka). Aplikacja wita ucznia („Cześć, Seba! Co dziś ćwiczymy?”) i chwali po imieniu na koniec rundy. Uczeń może zmienić imię linkiem „Zmień imię”, rodzic — w panelu (sekcja Uczeń). Kilku uczniów — R-51.

Historia:
- 2026-12-06: utworzone i zrobione na prośbę rodzica: „uczeń przed rozpoczęciem nauki mógłby podawać swoje imię”

### R-50

**Statystyki ucznia dla całego materiału**

- Obszar: Rodzic
- Priorytet: MUSI
- Etap: E2
- Status: zrobione

Każda odpowiedź ucznia jest zapisywana na serwerze (zdarzenie z czasem, poziom pytania 0–5, poznanie w trybie nauki, sesje i testy — R-36, R-39). Panel rodzica, zakładka „Statystyki” (`GET /api/stats?student=N`, tylko rodzic; wybór ucznia, gdy jest ich kilku):
- Kafelki: opanowane i przećwiczone pytania z całego materiału, odpowiedzi i skuteczność w 7 dni, dni z nauką w 30 dni, ostatnia nauka; liczba zestawów w każdym stanie (kliknięcie filtruje tabelę).
- Wykres „Aktywność — ostatnie 30 dni”: słupki dobrych i błędnych odpowiedzi dzień po dniu (czas polski), szczegóły po najechaniu.
- Tabela „Opanowanie materiału”: obszar → temat → zestaw, pasek (opanowane / w trakcie / nie ćwiczone), skuteczność, błędy w 7 dni, ostatnia nauka, stan zestawu. Filtr: ćwiczone (domyślnie), wszystko, do powtórki, odświeżyć, opanowane, nie ćwiczone.
- Stan zestawu: **opanowany** — ≥ 80% pytań na poziomie ≥ 3 i ≤ 20% błędów w ostatnim tygodniu; **warto odświeżyć** — opanowany, ale nie ćwiczony od 21 dni; **do powtórki** — ćwiczony, ale nie spełnia progu; **nie ćwiczony**. Obszar i temat pokazują, ile zestawów jest w każdym stanie.
- „Pytania do powtórki”: do 40 pytań z błędami poniżej poziomu 3, najsłabsze na górze (pytanie z miniaturą obrazka, dobra odpowiedź, zestaw, błędy/dobre, poziom).
- „Testy”: ostatnie 15 testów z wynikiem.
Liczone są tylko pytania, które są teraz w materiale (po edycji zestawu stare pytania nie zaniżają wyniku). Kolory stanu zawsze z ikoną i podpisem.

Historia:
- 2026-12-06: utworzone i zrobione na prośbę rodzica: „rejestrowanie statystyk dla każdego ucznia per cały materiał, wyraźne tabele/wykresy w panelu rodzica, który materiał już jest dobrze opanowany, a który należy jeszcze powtarzać”

### R-51

**Kilku uczniów**

- Obszar: Platforma (uczeń, rodzic, serwer)
- Priorytet: MUSI
- Etap: E2
- Status: zrobione

Każdy uczeń ma osobne cele (jeden bieżący cel na obszar — dla każdego ucznia osobno), postęp, odpowiedzi, poznane pytania, testy i statystyki.
- **Ekran startowy:** urządzenie pamięta wybranego ucznia. Gdy uczniów jest kilku i urządzenie nikogo nie pamięta — „Kto się dziś uczy?” z kafelkami uczniów i „➕ Jestem tu nowy / nowa” (podaje imię, powstaje nowy uczeń). Link „To nie ja — zmień ucznia”. Pierwsze uruchomienie po instalacji — jak w R-49 (imię dla ucznia z instalacji); gdy uczeń jest jeden — wybrany od razu.
- **Imiona:** same litery, do 30 znaków, bez powtórzeń (bez względu na wielkość liter) — przy powtórce aplikacja prosi o wybór z listy. Najwyżej 20 uczniów.
- **Panel rodzica:** wybór ucznia w nagłówku — dotyczy zakładek Cele i Statystyki („Nowy cel dla: Ola”, „Cele: Ola”); domyślnie pierwszy uczeń, panel pamięta ostatni wybór. Sekcja „Uczniowie”: dodaj, zmień imię, usuń (z potwierdzeniem; usuwa też cele, postęp, odpowiedzi i testy ucznia; jedynego ucznia nie można usunąć).
- **Serwer:** uczeń w nagłówku `X-Student` (bez nagłówka — uczeń 1, zgodność ze starszą wersją). `GET/POST /api/students`, `PUT /api/students/{id}` (publiczne), `DELETE /api/students/{id}` (rodzic), `GET /api/goals?student=N`, `POST /api/goals` z `studentId`. Nieznany uczeń → 404, aplikacja pokazuje wybór ucznia.
- **Offline:** pamięć podręczna osobno dla każdego ucznia; odpowiedź w kolejce zapamiętuje ucznia i jest wysyłana w jego imieniu, nawet jeśli w międzyczasie na urządzeniu wybrano innego. Odpowiedzi usuniętego ucznia są przyjmowane i pomijane (kolejka się nie zatyka). Ustawienia aplikacji „Cechy podzielności” osobno dla każdego ucznia.

Historia:
- 2026-12-06: utworzone i zrobione na prośbę rodzica: „zmieniłem imię na innego ucznia i nie ma podziału na różnych uczniów w aplikacji, należy to dorobić”

### R-52

**Zadania logiczne jak w testach Mensa**

- Obszar: Logika (nowy obszar materiału)
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Obszar „Logika” z czterema tematami (aplikacja „Ćwicz”) i 7 zestawami, razem 139 zadań:
- **Figury:** matryce 3×3 (23 zadania: liczba figur, kształt, wypełnienie, obroty strzałek) i ciągi figur „co dalej?” (12). Każda błędna odpowiedź różni się od dobrej jedną cechą.
- **Liczby i litery:** ciągi liczbowe (24: arytmetyczne, mnożenie, kwadraty, sześciany, Fibonacci, liczby pierwsze, ciągi przeplatane) oraz ciągi liter i szyfry (14).
- **Słowa:** analogie „A ma się do B tak jak C do …” (22) i „Co nie pasuje?” (20).
- **Zagadki logiczne** (24): kolejność, wnioskowanie, „kto kłamie”, zadania z haczykiem (ślimak, skarpetki, maszyny).

Każde zadanie ma podpowiedź z rozumowaniem, którą uczeń widzi po błędzie.

Znaczniki rysowane w przeglądarce (bez plików obrazków):
- `[matryca a b c / d e f / g h ?]` — matryca 3×3;
- `[ciag a b c ?]` — ciąg figur;
- `[figura kod]` — figura jako odpowiedź, wyświetlana w siatce 2×2.

Kod figury to kształt, liczba i wypełnienie:
- kształt: `o` koło, `s` kwadrat, `t` trójkąt, `d` romb, `x` gwiazdka;
- liczba: od 1 do 4;
- wypełnienie: `f` pełne, `e` puste, `h` szare.

Na przykład `t3e` to trzy puste trójkąty, a `aNf` to pełna strzałka w górę (kierunki strzałek: `aN`, `aE`, `aS`, `aW`).

Historia:
- 2026-12-06: utworzone i zrobione na prośbę rodzica: „Dorzuć do apki materiał pozwalający ćwiczyć testy na inteligencję, logiczne itp., tematyka Mensa”

### R-53

**Przerwana runda wraca w tym samym miejscu**

- Obszar: Nauka (aplikacja „Ćwicz”)
- Priorytet: MUSI
- Etap: E2
- Status: zrobione

Postęp pojedynczych pytań (poziom, „poznane”) od początku zapisuje się na serwerze po każdej odpowiedzi, a bez internetu czeka w kolejce. Dodatkowo urządzenie pamięta stan bieżącej rundy w trybie nauki, osobno dla każdego ucznia i celu:
- które pytania są w rundzie;
- ile razy pod rząd każde z nich zostało zaliczone;
- miejsce w etapie „Poznaj”;
- liczniki odpowiedzi i pomyłek.

Stan zapisuje się po każdej odpowiedzi i każdym kroku „Poznaj”. Po zamknięciu aplikacji, odświeżeniu strony albo wyjściu na start uczeń wraca do tej samej rundy i widzi komunikat „↩️ Wracasz do przerwanej rundy: zaliczone X z 8 pytań”.

Zapamiętana runda jest pomijana i usuwana, gdy:
- runda została ukończona;
- minęło 14 dni;
- materiał celu się zmienił (pytania zniknęły z zestawów).

Test (tryb sprawdzania) nie jest wznawiany.

Historia:
- 2026-12-06: utworzone i zrobione na prośbę rodzica: „przy wielu zdaniach i powtórzeniach dobrze byłoby zachować postęp”

### R-54

**Kopie zapasowe bazy**

- Obszar: Platforma
- Priorytet: MUSI
- Etap: E2
- Status: zrobione

Serwer robi kopię bazy automatycznie: codziennie o 3:17 (czas polski) i przy starcie, gdy ostatnia kopia automatyczna ma ponad dobę (malinka bywa wyłączona w nocy). Kopia to spójny plik SQLite zrobiony w trakcie pracy serwera. Trzymamy 14 ostatnich kopii automatycznych; kopie ręczne i „sprzed przywrócenia” zostają, aż rodzic je usunie.

Panel rodzica, zakładka „Serwer”:
- „Zrób kopię teraz”;
- lista kopii z datą, rodzajem i rozmiarem: pobierz, przywróć, usuń;
- „Przywróć z pliku…” — wgranie pobranej wcześniej kopii.

Przywrócenie sprawdza, że plik jest bazą tej aplikacji, najpierw zapisuje kopię bieżącego stanu („sprzed przywrócenia”), potem podmienia bazę bez restartu i dokłada tabele, kolumny i materiał z nowszej wersji aplikacji. Wgrane obrazki (R-43) nie wchodzą do kopii.

Katalog kopii: `BACKUP_DIR` (w Dockerze `/data/kopie`), można podmontować pendrive lub dysk sieciowy (`deploy/docker/SERWER.md`). API (rodzic): `GET/POST /api/admin/backups`, `GET/DELETE /api/admin/backups/{nazwa}`, `POST /api/admin/backups/restore`.

Historia:
- 2026-12-07: utworzone i zatwierdzone na prośbę rodzica: „Realizuj zakres z rekomendacji” (przegląd wymagań z 2026-12-07)
- 2026-12-07: zrobione (wersja 1.12.0)

### R-55

**Stan serwera i samoczynny restart**

- Obszar: Platforma
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

- **Healthcheck** w obrazie Dockera: co minutę zapytanie o `/api/health` (bez curla — bash i `/dev/tcp`), 3 nieudane z rzędu = `unhealthy`; na start 3 minuty (malinka).
- **Autoheal** w `compose.yml` restartuje aplikację w stanie `unhealthy` (sam Docker restartuje tylko po zakończeniu procesu).
- **Stan serwera** w panelu rodzica (zakładka „Serwer”): wersja, czas pracy, rozmiar bazy, liczba uczniów i odpowiedzi, wolne miejsce na dysku (ostrzeżenie poniżej 10%), ostatnia kopia (ostrzeżenie, gdy starsza niż 2 dni). API: `GET /api/admin/status`.

Historia:
- 2026-12-07: utworzone i zatwierdzone na prośbę rodzica: „Realizuj zakres z rekomendacji” (przegląd wymagań z 2026-12-07)
- 2026-12-07: zrobione (wersja 1.12.0)

### R-56

**Wszystkie aplikacje zapisują postęp na serwerze**

- Obszar: Platforma
- Priorytet: MUSI
- Etap: E2
- Status: zrobione

Aplikacje sprzed serwera („Angielski do skutku”, „Tabliczka mnożenia”, „English: he, she, it”) zapisują odpowiedzi na serwerze dla wybranego ucznia (R-51), tak jak „Ćwicz” i „Cechy podzielności”. Ich wyniki są w statystykach rodzica (R-50), a ustawienia i postęp lokalny są osobne dla każdego ucznia.

Historia:
- 2026-12-07: utworzone i zatwierdzone na prośbę rodzica: „Realizuj zakres z rekomendacji” (przegląd wymagań z 2026-12-07)
- 2026-12-07: zrobione (wersja 1.13.0): tabliczka → zestaw „tab”, he/she/it → zestaw generowany „hsi-reguly” (reguły gry), angielski → te same zestawy i klucze co materiał serwera, podzielność także poza celem; pamięć aplikacji osobno dla ucznia (NaukaSync.appKey)

### R-57

**Aplikacja otwiera się bez serwera i da się ją zainstalować**

- Obszar: Platforma
- Priorytet: MUSI
- Etap: E2
- Status: zrobione

Service worker zapisuje w przeglądarce stronę startową, aplikacje, wspólne skrypty i obrazki. Gdy serwer (laptop, malinka) jest wyłączony, aplikacja otwiera się z pamięci i działa na ostatnio pobranym materiale (R-36); odpowiedzi czekają w kolejce. Manifest i ikona pozwalają dodać aplikację do ekranu głównego tabletu lub telefonu („Zainstaluj”). Po nowej wersji serwera przeglądarka pobiera świeże pliki.

Historia:
- 2026-12-07: utworzone i zatwierdzone na prośbę rodzica: „Realizuj zakres z rekomendacji” (przegląd wymagań z 2026-12-07)
- 2026-12-07: zrobione (wersja 1.14.0): sw.js (sieć najpierw z limitem 4 s, potem pamięć; obrazki z pamięci), powłoka pobierana przy instalacji, manifest i ikony; API, panel i logowanie omijają pamięć

### R-58

**Codzienna powtórka w odstępach**

- Obszar: Nauka
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Opanowane pytania wracają do powtórki po coraz dłuższych przerwach (1, 3, 7, 14, 30 dni — zależnie od poziomu). Na ekranie startowym karta „Codzienna powtórka”: do 10 pytań, które dziś przypadają do powtórki, ze wszystkich aktywnych celów ucznia. Odpowiedzi liczą się do postępu jak w zwykłej nauce.

Historia:
- 2026-12-07: utworzone i zatwierdzone na prośbę rodzica: „Realizuj zakres z rekomendacji” (przegląd wymagań z 2026-12-07)
- 2026-12-07: zrobione (wersja 1.15.0): GET /api/review — pytania z puli aktywnych celów, którym minął odstęp zależny od poziomu (1, 1, 3, 7, 14, 30 dni), najbardziej zaległe pierwsze, do 10; karta „Codzienna powtórka” na starcie i tryb apps/cwicz/?powtorka=1

### R-59

**Seria dni nauki**

- Obszar: Motywacja
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Ekran startowy pokazuje serię: ile dni z rzędu uczeń ćwiczył („🔥 5 dni z rzędu”) i najdłuższą serię. Dzień liczy się, gdy uczeń udzieli choć jednej odpowiedzi. Rodzic widzi serię w statystykach.

Historia:
- 2026-12-07: utworzone i zatwierdzone na prośbę rodzica: „Realizuj zakres z rekomendacji” (przegląd wymagań z 2026-12-07)
- 2026-12-07: zrobione (wersja 1.15.0): GET /api/streak — seria dni z co najmniej jedną odpowiedzią (dzień wg czasu polskiego), rekord; plakietka 🔥 na starcie i kafelek w statystykach rodzica

### R-60

**Ortografia**

- Obszar: Polski
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Nowy obszar „Polski” z zestawami ortograficznymi: ó/u, rz/ż, ch/h, wielka i mała litera, „nie” z różnymi częściami mowy. Zadania: wybór poprawnej pisowni, uzupełnienie luki w słowie i dyktando (R-11) — lektor czyta słowo lub zdanie, uczeń je wpisuje.

Historia:
- 2026-12-07: utworzone i zatwierdzone na prośbę rodzica: „Realizuj zakres z rekomendacji” (przegląd wymagań z 2026-12-07)
- 2026-12-07: zrobione (wersja 1.16.0): obszar Polski, zestawy pl-o-u, pl-rz-z, pl-ch-h, pl-wielka, pl-nie z regułą w podpowiedzi; w obszarze Polski odpowiedź musi się zgadzać co do litery (ogonki, wielkość liter)

### R-61

**Testy przeglądarkowe w CI**

- Obszar: Technika
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Na każdym wypchnięciu CI uruchamia serwer i testy Playwright najważniejszych ścieżek: start i wybór ucznia, runda nauki z „Poznaj”, wznowienie przerwanej rundy, test, panel rodzica (logowanie, cel, statystyki, kopie).

Historia:
- 2026-12-07: utworzone i zatwierdzone na prośbę rodzica: „Realizuj zakres z rekomendacji” (przegląd wymagań z 2026-12-07)

### R-62

**Phrasal verbs: zdania, znaczenia, obrazki**

- Obszar: Angielski
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Phrasal verbs w wielu zdaniach, także w różnych znaczeniach tego samego czasownika (take off: ubranie / samolot, turn up: głośniej / przyjść). Zestawy: pv-zdania (luka w zdaniu), pv-znaczenia (polski → angielski), pv-obrazki (obrazek + zdanie).

Historia:
- 2026-12-07: dodane i zrobione na prośbę rodzica (wersja 1.17.0)

### R-63

**Zdania warunkowe z rysunkiem**

- Obszar: Angielski
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Zero, First, Second i Third Conditional, dużo przykładów. Każde pytanie ma rysunek [warunek N]: oś czasu z zaznaczeniem, kiedy i jak bardzo prawdziwe (fakt zawsze, realna przyszłość, wymyślone teraz, wymyślona przeszłość) i wzór. Zestaw „Który to tryb?”.

Historia:
- 2026-12-07: dodane i zrobione na prośbę rodzica (wersja 1.17.0)

### R-64

**Czasy na osi czasu**

- Obszar: Angielski
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Czasy angielskie z rysunkiem osi [os …]: kropka — jednorazowo, pasek / fala — trwa, strzałka do „teraz” — skutek teraz, kropki wzdłuż osi — zwykle. Zestawy: teraźniejszy, przeszły, Present Perfect, przyszły i „Która oś / jaki czas?” (osie jako odpowiedzi do wyboru).

Historia:
- 2026-12-07: dodane i zrobione na prośbę rodzica (wersja 1.17.0)

### R-65

**Słownictwo: IT, AI, Java, Spring**

- Obszar: Angielski
- Priorytet: MOŻE
- Etap: E2
- Status: zrobione

Słówka branżowe z polskiego na angielski, z przykładowym zdaniem po angielsku w podpowiedzi. Zestawy: it-ogolne, it-ai, it-java, it-spring.

Historia:
- 2026-12-07: dodane i zrobione na prośbę rodzica (wersja 1.17.0)

### R-66

**Słowa o podobnej wymowie**

- Obszar: Angielski
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Pary minimalne do słuchania (ship / sheep, three / tree, fifteen / fifty …) — lektor czyta zdanie, uczeń wybiera słowo; homofony w zdaniach (hear / here, write / right, their / there / they're …).

Historia:
- 2026-12-07: dodane i zrobione na prośbę rodzica (wersja 1.17.0)

### R-67

**Co uczeń robi teraz, czas nauki, etap celu**

- Obszar: Panel rodzica
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Karta „Co ostatnio” w zakładce Cele: „uczy się teraz” (odświeżane co minutę) albo kiedy i co ćwiczył ostatnio; czas nauki dziś, 7 i 30 dni, średnio na dzień nauki; ostatnie podejścia (godziny, cel i zestawy, czas, odpowiedzi, % dobrze, runda skończona / przerwana). Przy każdym celu etap jednym zdaniem (nauka → test → dopracowanie → osiągnięty) i czas nauki nad celem. W statystykach kafelek czasu i wykres minut dzień po dniu. Czas liczony z odpowiedzi: każda odpowiedź to czas od poprzedniej, najwyżej 5 minut (dłuższa przerwa kończy podejście), pierwsza w podejściu — 20 s.

Historia:
- 2026-12-07: dodane i zrobione na prośbę rodzica (wersja 1.18.0): GET /api/stats/time

### R-68

**Materiał jako pliki w repozytorium**

- Obszar: Materiał
- Priorytet: MUSI
- Etap: E2
- Status: zrobione

Jedno źródło prawdy dla materiału: katalog material/ w repozytorium — struktura.json (obszary, tematy, kolejność zestawów) i jeden plik na zestaw (&lt;obszar&gt;/&lt;temat&gt;/&lt;zestaw&gt;.txt z nagłówkiem „# nazwa:”, opcjonalnie „# w-obie-strony:”, „# poziom:”, „# tagi:”; zestawy generowane jako .json). Generatory zestawów w tools/material/ (wspólna biblioteka lib.py). Serwer przy starcie dodaje nowe zestawy, aktualizuje zmienione (skrót pliku), a usunięte z repozytorium zostawia jako własne. Zestawy z repozytorium w panelu są tylko do odczytu; rodzic robi „własną kopię”. Zestawy własne żyją w bazie, z eksportem do pliku i importem (eksport zawiera gotowe pliki do katalogu material/).

Historia:
- 2026-12-07: zatwierdzone po analizie zarządzania treścią; zrobione w wersji 1.19.0

### R-69

**Postęp ucznia zostaje przy poprawkach treści**

- Obszar: Materiał
- Priorytet: MUSI
- Etap: E2
- Status: zrobione

Klucz pytania to „pytanie→pierwsza odpowiedź”, więc poprawka literówki zmieniała klucz i gubiła postęp. Przy zapisie zestawu (z panelu albo z repozytorium) stare pytania dopasowuje się do nowych: ten sam klucz; to samo pytanie po ujednoliceniu; to samo pytanie z inną odpowiedzią; ta sama odpowiedź i podobne pytanie (≥ 60%); to samo miejsce i podobne (≥ 40%). Postęp, poznane pytania i historia odpowiedzi przechodzą na nowy klucz. Podgląd przed zapisem pokazuje: bez zmian, poprawione (stare → nowe), nowe, usunięte i ile wpisów postępu by przepadło.

Historia:
- 2026-12-07: zatwierdzone po analizie zarządzania treścią; zrobione w wersji 1.19.0 (POST /api/sets/{id}/preview)

### R-70

**Kolejka celów (ścieżka nauki)**

- Obszar: Cele
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Nowy cel można dodać „do kolejki” obszaru zamiast od razu jako bieżący. Gdy bieżący cel zostanie osiągnięty (wszystkie wskaźniki spełnione) albo rodzic go zakończy, pierwszy cel z kolejki startuje sam (czas i wskaźniki liczą się od startu). W panelu: miejsce w kolejce, przesuwanie ↑ ↓, „Zacznij teraz”, „Usuń z kolejki”. Uczeń widzi tylko bieżące cele.

Historia:
- 2026-12-07: zatwierdzone po analizie zarządzania treścią; zrobione w wersji 1.20.0

### R-71

**Cel z wybranych pytań, kopia celu dla innego ucznia**

- Obszar: Cele
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Cel może obejmować wybrane pytania zamiast całych zestawów: zaznaczone w bibliotece pytań albo najsłabsze pytania ucznia (z podpowiedzi). Klucze pytań w celu idą za poprawkami treści (R-69). Każdy cel można skopiować dla innego ucznia — od razu jako bieżący albo do jego kolejki; postęp liczy się osobno.

Historia:
- 2026-12-07: zatwierdzone po analizie zarządzania treścią; zrobione w wersji 1.20.0

### R-72

**Plan dzienny do terminu**

- Obszar: Cele
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Dla celu z terminem: ile dni zostało (z dzisiejszym), ile pytań do poznania i ile nowych dziennie, żeby zdążyć (ostatni dzień zostaje na test, jeśli cel go wymaga). Obecne tempo (poznane pytania na dzień od startu celu), ocena „zdąży / nie zdąży” i szacunek minut dziennie z dotychczasowego czasu nauki. Uczeń widzi na ekranie startowym „Na dziś: poznaj jeszcze N nowych pytań” albo „Dzisiejsza porcja zrobiona”.

Historia:
- 2026-12-07: zatwierdzone po analizie zarządzania treścią; zrobione w wersji 1.20.0

### R-73

**Podpowiedzi z danych ucznia**

- Obszar: Panel rodzica
- Priorytet: MOŻE
- Etap: E2
- Status: zrobione

Karta „Podpowiedzi” w zakładce Cele: przerwa w nauce (≥ 2 dni), zaległe powtórki (≥ 10), cel gotowy do testu, zagrożony albo miniony termin, osiągnięty cel bez następnego w kolejce, najsłabsze pytania (≥ 5 w obszarze — przycisk „Utwórz cel z tych pytań”), zestawy do odświeżenia.

Historia:
- 2026-12-07: zatwierdzone po analizie zarządzania treścią; zrobione w wersji 1.20.0 (GET /api/stats/suggestions)

### R-74

**Biblioteka pytań i wygodny edytor zestawu**

- Obszar: Materiał
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Zakładka Materiał: wyszukiwarka wszystkich pytań (treść, odpowiedzi, podpowiedzi) z filtrami obszar, temat, poziom, tag, pochodzenie; zaznaczanie pytań i cel z zaznaczonych. Edytor zestawu: poziom i tagi, pasek wstawiania znaczników, podgląd na żywo (jak aplikacja odczyta każdą linijkę, z ostrzeżeniami), podgląd zmian przed zapisem (R-69), wklejanie z arkusza (Excel, Arkusze Google) i wczytywanie CSV, własna kopia zestawu z repozytorium, usuwanie, eksport i import zestawów własnych.

Historia:
- 2026-12-07: zatwierdzone po analizie zarządzania treścią; zrobione w wersji 1.20.0 (GET /api/material/items)

### R-75

**Lista pytań do poprawy**

- Obszar: Materiał
- Priorytet: POWINNA
- Etap: E2
- Status: zrobione

Filtr „Tylko do poprawy” w bibliotece: pytanie powtórzone w innym zestawie, to samo pytanie kilka razy z różnymi odpowiedziami, błędna odpowiedź równa poprawnej, nieznany znacznik, kilka luk ___, pytania z ≥ 60% błędnych odpowiedzi (co najmniej 5 odpowiedzi), błędne linijki zestawów własnych.

Historia:
- 2026-12-07: zatwierdzone po analizie zarządzania treścią; zrobione w wersji 1.20.0; od razu poprawione dwa pytania z podwójną luką w zestawie don't / doesn't

## Analizy
- 2026-12-07: zrobione (wersja 1.16.1): e2e/ z Playwright — pierwsze uruchomienie, rodzic i cel, runda nauki z poprawą błędu i wznowieniem, seria dni, dyktando, statystyki i kopia; w CI na kontenerze z obrazu. Testy od razu wykryły dwa błędy postępu po przerwie (poprawione)

### A-01

**Co jest potrzebne do spełnienia R-34 (logowanie administratora)**

1. **Dlaczego nie da się tego zrobić na obecnym hostingu.** GitHub Pages serwuje tylko pliki statyczne. Bez serwera hasło i ustawienia musiałyby leżeć w kodzie strony albo w przeglądarce, więc każdy mógłby je podejrzeć lub zmienić. Ustawienia nie dotarłyby też na inne urządzenia ucznia. Prawdziwe logowanie wymaga serwera (R-24): na początku kontener Docker na laptopie rodzica, docelowo malinka.
2. **Serwer (kontener Docker):**
   - konta: administrator (rodzic) i uczeń; hasła przechowywane jako skrót (bcrypt/argon2), nigdy jawnie,
   - sesja w ciasteczku `HttpOnly` + `Secure`, wygasanie sesji, ograniczenie liczby prób logowania,
   - HTTPS w sieci domowej — **decyzja (2026-12-05): DuckDNS + Let's Encrypt + Traefik**:
     - darmowa subdomena DuckDNS (np. `nauka-seba.duckdns.org`) z rekordem A na **lokalny** adres serwera (np. 192.168.x.x) — niedostępna z internetu,
     - certyfikat Let's Encrypt metodą DNS-01 przez token DuckDNS (bez otwierania portów w routerze),
     - Traefik jako reverse proxy w osobnym kontenerze: wbudowana obsługa DuckDNS, automatyczne odnawianie certyfikatu,
     - zaufany certyfikat — nic nie trzeba instalować na urządzeniach ucznia; mikrofon (R-27) działa,
     - ryzyka: ochrona przed DNS rebinding w routerze/DNS operatora (wtedy wyjątek dla `duckdns.org`), zmiana lokalnego IP laptopa (rezerwacja DHCP),
     - token DuckDNS tylko w pliku `.env` poza repozytorium (nie commitować),
   - API: logowanie/wylogowanie, ustawienia ucznia (odczyt dla ucznia, zapis tylko dla admina), zestawy materiału (CRUD tylko admin), postęp (R-25),
   - baza: SQLite (jeden plik, łatwa kopia zapasowa).
3. **Zmiany w aplikacjach:** aplikacje czytają ustawienia i zestawy z serwera zamiast z przeglądarki; edytor zestawów i ustawienia przenoszą się do panelu administratora; uczeń widzi tylko przypisany materiał. W trybie offline aplikacja używa ostatnio pobranej kopii.
4. **Panel administratora (rozszerzenie R-26):** lista zestawów i modułów, przypisywanie do ucznia, liczba powtórek, rodzaj zadań, długość testu, termin sprawdzianu, podgląd postępów ucznia (łączy się z R-18).
5. **Technologia serwera — decyzja: Java** (2026-12-05). Framework: **Spring Boot** (2026-12-05): Spring Security (logowanie, sesje, BCrypt), Spring Data JPA, Flyway (migracje bazy). Do pracy na Raspberry Pi: JDK 17 (ARM64 i 32-bitowy ARMv7 — obrazy Javy 21 nie mają wersji 32-bit; zmiana 2026-12-06), SQLite przez JDBC, uruchamianie jako usługa systemd.
6. **Zależności i kolejność:** R-24 (hosting) → R-25 (postęp na serwerze) + R-36 (praca offline) → R-34 + R-26 (logowanie i panel) → R-27 (wymowa, wymaga HTTPS).
8. **Hosting na laptopie — konsekwencje (decyzja 2026-12-05):**
   - aplikacja działa tylko, gdy laptop jest włączony i nieuśpiony → stąd R-36 (praca bez serwera i synchronizacja),
   - stały adres w sieci domowej: rezerwacja DHCP w routerze (adres wpisany w DuckDNS),
   - port w zaporze laptopa otwarty tylko dla sieci domowej (nie publikować do internetu),
   - przeniesienie na malinkę = ten sam `docker compose` + przeniesienie wolumenu z bazą.
9. **Laptop: Windows + Docker Desktop (2026-12-05):**
   - kontenery linuksowe przez WSL2; porty 80/443 publikowane przez Docker Desktop na adresie laptopa,
   - reguła Zapory Windows dla portów 80 i 443 tylko w profilu sieci **prywatnej**; sieć domowa musi być oznaczona w Windows jako prywatna,
   - Docker Desktop: „Start Docker Desktop when you sign in”; kontenery z `restart: unless-stopped`,
   - uśpienie laptopa zatrzymuje serwer → R-36.
7. **Wariant przejściowy:** R-35 — PIN rodzica na urządzeniu, do zrobienia od razu na obecnej wersji.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: decyzja: serwer w Javie
- 2026-12-05: decyzja: Spring Boot
- 2026-12-05: decyzja: hosting najpierw na laptopie w Dockerze; dodano punkt 8 i R-36
- 2026-12-05: decyzja: HTTPS przez DuckDNS + Let's Encrypt + Traefik (zamiast Caddy z własnym CA)
- 2026-12-05: laptop: Windows + Docker Desktop (punkt 9)

### A-02

**Struktura danych na serwerze (propozycja)**

Dotyczy: R-23, R-25, R-34, R-36, R-37, R-18. Status: propozycja.

1. **Obszary i tematy** — `obszar` (angielski, matematyka), `temat` (np. „czasownik be”, „cechy podzielności”).
2. **Materiał** — `zestaw` (należy do tematu, nazwa, wersja) i `pytanie` (treść, odpowiedzi, błędne odpowiedzi, podpowiedź; dla modułów generowanych jak podzielność — reguła zamiast listy pytań). Materiał = „co w ogóle można ćwiczyć”.
3. **Ustawienia ucznia** — aktywne zestawy, rodzaj zadań, liczba powtórek, długość testu. Ustawienia = „co uczeń ćwiczy teraz” (R-34).
4. **Cel** — obszar, zakres, ilość, wymagane przećwiczenie, wskaźniki z progami, termin; status: aktywny / osiągnięty / zakończony (R-37). Ekran ucznia pokazuje tylko obszary z aktywnym celem (R-38).
5. **Postęp** — dla każdej pary uczeń–pytanie: poziom 0–5, dobre, złe, ostatnio ćwiczone (R-19, R-25).
6. **Sesje i testy** — data, tryb, liczba pytań, wynik; z nich liczone wskaźniki i trend (R-18, R-37).
7. **Konta** — rodzic (administrator), uczeń; struktura od razu pozwala na więcej niż jednego ucznia.
8. **Synchronizacja (R-36)** — każda zmiana postępu ma identyfikator i czas; aplikacja offline zbiera zmiany i wysyła je po powrocie serwera, serwer łączy je bez dublowania.

Zasada: materiał oddzielony od ustawień i celu, więc ten sam zestaw można włączyć innemu uczniowi lub w innym celu bez kopiowania.

Historia:
- 2026-12-05: utworzone
- 2026-12-05: punkt 4 — aktywny cel decyduje o tym, co widzi uczeń (R-38)
- 2026-12-05: zrealizowane w bazie (`server/src/main/resources/schema.sql`); materiał z aplikacji przeniesiony do bazy (`seed/materials.json`): angielski be, s, es, zwierzęta, Do/Does, Zrób pytanie, don't/doesn't, he/she/it; tabliczka 1–10; cechy podzielności
- 2026-12-06: tabela `learned` — pytania poznane w trybie nauki (R-39)
- 2026-12-06: materiał startowy dokładany przy każdym starcie serwera — brakujące obszary, tematy i zestawy trafiają też do istniejącej bazy, zmiany rodzica zostają (R-40, R-41, R-42)
- 2026-12-06: kolumna `goal.say_tries` — wymóg wymowy, najwyższa liczba prób (R-27); w istniejącej bazie dodawana przy starcie serwera
