# Wymagania: Aplikacje do nauki dla Sebastiana

Wersja: **0.1** (2026-12-05) · Statusy: `propozycja` / `zatwierdzone` / `wyłączone` / `zrobione` · Priorytety: MUSI / POWINNA / MOŻE · Etapy: E1 (pierwsza wersja), E2, E3

## Zasady prowadzenia rejestru

1. Każde wymaganie ma stały identyfikator `R-nn`. Numer nadany raz nie jest nigdy używany ponownie.
2. Nowe wymaganie dostaje kolejny wolny numer.
3. Wymagań się nie usuwa. Rezygnacja = status `wyłączone` z powodem w historii.
4. Zmiana treści = edycja na miejscu + wpis w historii wymagania (data, co zmieniono). Pełna historia jest też w commitach Gita.
5. Aplikację buduje się z wymagań o statusie `zatwierdzone` dla danego etapu.

## Podsumowanie

| ID | Obszar | Wymaganie | Priorytet | Etap | Status |
|---|---|---|---|---|---|
| [R-01](#r-01) | Materiał | Import zestawu przez wklejenie tekstu | MUSI | E1 | propozycja |
| [R-02](#r-02) | Materiał | Rozszerzony format linijki | MUSI | E1 | propozycja |
| [R-03](#r-03) | Materiał | Podgląd przed zapisem | MUSI | E1 | propozycja |
| [R-04](#r-04) | Materiał | Wiele zestawów | MUSI | E1 | propozycja |
| [R-05](#r-05) | Materiał | Zestaw ze zdjęcia podręcznika | POWINNA | E2 | propozycja |
| [R-06](#r-06) | Nauka | Zaliczenie po N poprawnych z rzędu | MUSI | E1 | propozycja |
| [R-07](#r-07) | Nauka | Błąd zeruje serię | MUSI | E1 | propozycja |
| [R-08](#r-08) | Nauka | Poprawienie po błędzie | MUSI | E1 | propozycja |
| [R-09](#r-09) | Nauka | Runda do skutku | MUSI | E1 | propozycja |
| [R-10](#r-10) | Zadania | Wybór i wpisywanie | MUSI | E1 | propozycja |
| [R-11](#r-11) | Zadania | Dyktando i układanie zdań | MOŻE | E3 | propozycja |
| [R-12](#r-12) | Motywacja | Widoczny postęp | MUSI | E1 | propozycja |
| [R-13](#r-13) | Motywacja | Przerwa bez utraty postępu | MUSI | E1 | propozycja |
| [R-14](#r-14) | Motywacja | Podsumowanie rundy | POWINNA | E2 | propozycja |
| [R-15](#r-15) | Dźwięk | Czytanie odpowiedzi | POWINNA | E1 | propozycja |
| [R-16](#r-16) | Technika | Działa na Windowsie offline | MUSI | E1 | propozycja |
| [R-17](#r-17) | Nauka | Powtórka następnego dnia | POWINNA | E2 | propozycja |
| [R-18](#r-18) | Rodzic | Raport dla rodzica | MOŻE | E3 | propozycja |
| [R-19](#r-19) | Nauka | Poziom opanowania 0–5 | MUSI | E1 | propozycja |
| [R-20](#r-20) | Nauka | Słabe pytania częściej | MUSI | E1 | propozycja |
| [R-21](#r-21) | Nauka | Tryb „tylko moje błędy” | MUSI | E1 | propozycja |
| [R-22](#r-22) | Motywacja | Ekran postępów | MUSI | E1 | propozycja |
| [R-23](#r-23) | Platforma | Wiele modułów | MUSI | E2 | propozycja |
| [R-24](#r-24) | Platforma | Hosting na malince | MUSI | E2 | propozycja |
| [R-25](#r-25) | Platforma | Wspólny postęp | MUSI | E2 | propozycja |
| [R-26](#r-26) | Platforma | Panel rodzica | POWINNA | E2 | propozycja |
| [R-27](#r-27) | Wymowa | Sprawdzanie wymowy (rozpoznawanie mowy) | POWINNA | E2 | propozycja |
| [R-28](#r-28) | Wymowa | Punktowa ocena wymowy | MOŻE | E3 | propozycja |

## Szczegóły

### R-01

**Import zestawu przez wklejenie tekstu**

- Obszar: Materiał
- Priorytet: MUSI
- Etap: E1
- Status: propozycja

Rodzic dodaje zestaw, wklejając tekst; jedna linijka to jedno pytanie w formacie `pytanie = odpowiedź`.

Historia:
- 2026-12-05: utworzone

### R-02

**Rozszerzony format linijki**

- Obszar: Materiał
- Priorytet: MUSI
- Etap: E1
- Status: propozycja

Format obsługuje: zdanie z luką `___`, błędne odpowiedzi do przycisków po `|`, podpowiedź po polsku po `;`, kilka poprawnych odpowiedzi rozdzielonych `/`.

Historia:
- 2026-12-05: utworzone

### R-03

**Podgląd przed zapisem**

- Obszar: Materiał
- Priorytet: MUSI
- Etap: E1
- Status: propozycja

Przed zapisem aplikacja pokazuje liczbę wczytanych pytań i wskazuje linijki z błędami.

Historia:
- 2026-12-05: utworzone

### R-04

**Wiele zestawów**

- Obszar: Materiał
- Priorytet: MUSI
- Etap: E1
- Status: propozycja

Aplikacja przechowuje wiele zestawów; każdy można edytować i usunąć.

Historia:
- 2026-12-05: utworzone

### R-05

**Zestaw ze zdjęcia podręcznika**

- Obszar: Materiał
- Priorytet: POWINNA
- Etap: E2
- Status: propozycja

Zdjęcie strony z podręcznika można zamienić na zestaw w formacie R-01/R-02 (wykonuje Claude, poza aplikacją).

Historia:
- 2026-12-05: utworzone

### R-06

**Zaliczenie po N poprawnych z rzędu**

- Obszar: Nauka
- Priorytet: MUSI
- Etap: E1
- Status: propozycja

Pytanie jest zaliczone dopiero po N poprawnych odpowiedziach z rzędu (domyślnie 3, rodzic ustawia 2–5).

Historia:
- 2026-12-05: utworzone

### R-07

**Błąd zeruje serię**

- Obszar: Nauka
- Priorytet: MUSI
- Etap: E1
- Status: propozycja

Błędna odpowiedź zeruje serię dla pytania, a pytanie wraca po 2–3 innych.

Historia:
- 2026-12-05: utworzone

### R-08

**Poprawienie po błędzie**

- Obszar: Nauka
- Priorytet: MUSI
- Etap: E1
- Status: propozycja

Po błędzie dziecko musi samo podać poprawną odpowiedź, zanim przejdzie dalej.

Historia:
- 2026-12-05: utworzone

### R-09

**Runda do skutku**

- Obszar: Nauka
- Priorytet: MUSI
- Etap: E1
- Status: propozycja

Runda kończy się dopiero, gdy wszystkie pytania zestawu są zaliczone.

Historia:
- 2026-12-05: utworzone

### R-10

**Wybór i wpisywanie**

- Obszar: Zadania
- Priorytet: MUSI
- Etap: E1
- Status: propozycja

Dostępne są zadania z wyborem z przycisków i z wpisywaniem z klawiatury; tryb mieszany: najpierw wybór, potem wpisywanie.

Historia:
- 2026-12-05: utworzone

### R-11

**Dyktando i układanie zdań**

- Obszar: Zadania
- Priorytet: MOŻE
- Etap: E3
- Status: propozycja

Zadania typu dyktando (słuchasz i wpisujesz) oraz układanie zdania z rozsypanych słów.

Historia:
- 2026-12-05: utworzone

### R-12

**Widoczny postęp**

- Obszar: Motywacja
- Priorytet: MUSI
- Etap: E1
- Status: propozycja

W trakcie rundy widać „opanowane X z Y” i rosnącą wieżę z klocków.

Historia:
- 2026-12-05: utworzone

### R-13

**Przerwa bez utraty postępu**

- Obszar: Motywacja
- Priorytet: MUSI
- Etap: E1
- Status: propozycja

Dziecko może w każdej chwili zrobić przerwę i wrócić bez utraty postępu.

Historia:
- 2026-12-05: utworzone

### R-14

**Podsumowanie rundy**

- Obszar: Motywacja
- Priorytet: POWINNA
- Etap: E2
- Status: propozycja

Po rundzie: czas, liczba pomyłek, najtrudniejsze pytania, rekord zestawu.

Historia:
- 2026-12-05: utworzone

### R-15

**Czytanie odpowiedzi**

- Obszar: Dźwięk
- Priorytet: POWINNA
- Etap: E1
- Status: propozycja

Poprawna odpowiedź jest czytana na głos po angielsku; rodzic wybiera głos (najlepsze oznaczone).

Historia:
- 2026-12-05: utworzone

### R-16

**Działa na Windowsie offline**

- Obszar: Technika
- Priorytet: MUSI
- Etap: E1
- Status: propozycja

Aplikacja działa na komputerze Sebastiana (Windows), także bez internetu; postęp zapisany lokalnie.

Historia:
- 2026-12-05: utworzone

### R-17

**Powtórka następnego dnia**

- Obszar: Nauka
- Priorytet: POWINNA
- Etap: E2
- Status: propozycja

Następnego dnia aplikacja proponuje powtórkę najtrudniejszych pytań.

Historia:
- 2026-12-05: utworzone

### R-18

**Raport dla rodzica**

- Obszar: Rodzic
- Priorytet: MOŻE
- Etap: E3
- Status: propozycja

Raport: ile dziecko ćwiczyło i co sprawia mu trudność.

Historia:
- 2026-12-05: utworzone

### R-19

**Poziom opanowania 0–5**

- Obszar: Nauka
- Priorytet: MUSI
- Etap: E1
- Status: propozycja

Każde pytanie ma poziom opanowania 0–5; dobra odpowiedź podnosi poziom, błąd obniża.

Historia:
- 2026-12-05: utworzone

### R-20

**Słabe pytania częściej**

- Obszar: Nauka
- Priorytet: MUSI
- Etap: E1
- Status: propozycja

Pytania na niskim poziomie pojawiają się częściej niż opanowane.

Historia:
- 2026-12-05: utworzone

### R-21

**Tryb „tylko moje błędy”**

- Obszar: Nauka
- Priorytet: MUSI
- Etap: E1
- Status: propozycja

Osobny tryb treningu wyłącznie słabych pytań (niski poziom lub ostatnie błędy).

Historia:
- 2026-12-05: utworzone

### R-22

**Ekran postępów**

- Obszar: Motywacja
- Priorytet: MUSI
- Etap: E1
- Status: propozycja

Ekran postępów: procent opanowanego materiału, poziomy pytań, lista do przećwiczenia.

Historia:
- 2026-12-05: utworzone

### R-23

**Wiele modułów**

- Obszar: Platforma
- Priorytet: MUSI
- Etap: E2
- Status: propozycja

Platforma z wieloma modułami (angielski, tabliczka mnożenia, podzielność liczb…); dziecko wybiera moduł z menu.

Historia:
- 2026-12-05: utworzone

### R-24

**Hosting na malince**

- Obszar: Platforma
- Priorytet: MUSI
- Etap: E2
- Status: propozycja

Aplikacja jest hostowana na Raspberry Pi w sieci domowej i dostępna z komputera, tabletu i telefonu bez instalacji.

Historia:
- 2026-12-05: utworzone

### R-25

**Wspólny postęp**

- Obszar: Platforma
- Priorytet: MUSI
- Etap: E2
- Status: propozycja

Postęp zapisuje się na malince, więc jest wspólny dla wszystkich urządzeń.

Historia:
- 2026-12-05: utworzone

### R-26

**Panel rodzica**

- Obszar: Platforma
- Priorytet: POWINNA
- Etap: E2
- Status: propozycja

Prosty panel rodzica na malince do wgrywania nowych wersji modułów i materiałów.

Historia:
- 2026-12-05: utworzone

### R-27

**Sprawdzanie wymowy (rozpoznawanie mowy)**

- Obszar: Wymowa
- Priorytet: POWINNA
- Etap: E2
- Status: propozycja

Dziecko mówi zdanie do mikrofonu, aplikacja sprawdza, czy zostało rozpoznane poprawnie (rozpoznawanie mowy w przeglądarce). Wymaga HTTPS na malince.

Historia:
- 2026-12-05: utworzone

### R-28

**Punktowa ocena wymowy**

- Obszar: Wymowa
- Priorytet: MOŻE
- Etap: E3
- Status: propozycja

Ocena wymowy z punktami za dokładność i płynność (np. Azure Pronunciation Assessment).

Historia:
- 2026-12-05: utworzone
