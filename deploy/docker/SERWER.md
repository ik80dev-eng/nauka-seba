# Serwer na laptopie (Windows + Docker Desktop)

Wynik: aplikacje pod adresem `https://<twoja-subdomena>.duckdns.org` w sieci domowej,
z prawdziwym certyfikatem (Let's Encrypt), panel rodzica pod `/admin`.
Wymagania: R-24, R-34; decyzje w `WYMAGANIA.md`, analiza A-01.

## 0. Szybka próba na samym laptopie (bez DuckDNS)

Potrzebne tylko **Docker Desktop** i **Git** (albo pobrany ZIP z GitHuba: *Code → Download ZIP*).
Javy ani Mavena nie trzeba instalować — budowanie odbywa się w kontenerze.

```powershell
git clone https://github.com/ik80dev-eng/nauka-seba.git
cd nauka-seba
docker build -f server/Dockerfile -t nauka-server .
docker run --rm -p 8080:8080 -e ADMIN_PASSWORD=dlugie-haslo-123 -e COOKIE_SECURE=false -v nauka-data:/data nauka-server
```

Pierwsze budowanie trwa kilka minut (pobieranie zależności). Potem w przeglądarce na laptopie:
`http://localhost:8080` (start ucznia) i `http://localhost:8080/admin` (login `rodzic`, hasło jak wyżej).
Zatrzymanie: Ctrl+C. Dane zostają w wolumenie `nauka-data`.
To tylko próba: bez HTTPS, z innych urządzeń w domu nie zadziała mikrofon, a hasło idzie otwartym tekstem.

## 1. Jednorazowe przygotowanie

1. **Stały adres laptopa w sieci domowej.** W panelu routera zrób rezerwację DHCP dla laptopa
   (np. `192.168.1.50`). Adres sprawdzisz w PowerShell: `ipconfig` → „Adres IPv4”.
2. **DuckDNS.** Zaloguj się na https://www.duckdns.org, utwórz subdomenę (np. `nauka-seba`)
   i w polu *current ip* wpisz **lokalny** adres laptopa z punktu 1 → *update ip*.
   Skopiuj **token** (u góry strony). Nikomu go nie wysyłaj.
3. **Sieć prywatna w Windows.** Ustawienia → Sieć i Internet → Wi-Fi/Ethernet → właściwości sieci
   → typ profilu: **Prywatna**.
4. **Zapora Windows** — PowerShell **jako administrator**:
   ```powershell
   New-NetFirewallRule -DisplayName "Nauka HTTPS" -Direction Inbound -Protocol TCP -LocalPort 80,443 -Action Allow -Profile Private
   ```
5. **Docker Desktop:** Settings → General → zaznacz *Start Docker Desktop when you sign in*.

## 2. Uruchomienie

```powershell
git clone https://github.com/ik80dev-eng/nauka-seba.git
cd nauka-seba\deploy\docker
copy .env.example .env
notepad .env        # uzupełnij DOMAIN, DUCKDNS_TOKEN, ACME_EMAIL, ADMIN_PASSWORD
docker compose up -d --build
```

Pierwsze uruchomienie trwa kilka minut (budowanie obrazu, wystawienie certyfikatu).
Postęp: `docker compose logs -f traefik` — szukaj braku błędów `acme`.

## 3. Sprawdzenie

- `https://<subdomena>.duckdns.org` → menu z aplikacjami, kłódka w przeglądarce bez ostrzeżeń.
- `https://<subdomena>.duckdns.org/api/health` → `{"status":"ok"}`
- `https://<subdomena>.duckdns.org/admin` → logowanie (login z `ADMIN_USERNAME`, hasło z `ADMIN_PASSWORD`).

## 4. Aktualizacja

```powershell
cd nauka-seba
git pull
cd deploy\docker
docker compose up -d --build
```
Baza (wolumen `data`) i certyfikat (wolumen `letsencrypt`) zostają.

## 5. Gdy coś nie działa

| Objaw | Przyczyna i rozwiązanie |
|---|---|
| Adres nie otwiera się w domu, a `nslookup <subdomena>.duckdns.org` nie zwraca adresu | Router/DNS operatora blokuje domeny wskazujące na adres lokalny (*DNS rebinding protection*). Dodaj wyjątek dla `duckdns.org` w routerze albo ustaw DNS np. 1.1.1.1. |
| Ostrzeżenie o certyfikacie | Traefik jeszcze nie dostał certyfikatu: `docker compose logs traefik`. Sprawdź token i `DOMAIN` w `.env`. |
| Strona nie odpowiada z tabletu, a na laptopie działa | Zapora (punkt 1.4) albo sieć oznaczona jako publiczna (punkt 1.3). |
| Nagle przestało działać | Laptop zmienił adres IP → rezerwacja DHCP; albo laptop uśpiony (R-36). |
| `no match for platform in manifest` przy budowaniu | Stara wersja repozytorium (Java 21 nie ma obrazów dla 32-bitowego ARM): `git pull` i budowanie jeszcze raz. |
| `app` restartuje się w kółko | Brak lub za krótkie `ADMIN_PASSWORD` (min. 8 znaków): `docker compose logs app`. |
| `502 Bad Gateway` | Aplikacja jeszcze startuje (na malince do 2–3 minut) albo się zawiesiła. `docker compose ps` pokazuje stan zdrowia (`healthy` / `unhealthy`). Zawieszoną aplikację usługa `autoheal` restartuje sama w ciągu kilku minut. Szczegóły: `docker compose logs --tail 100 app`. |

## 6. Instalacja na tablecie i praca bez serwera

Otwórz adres serwera w Chrome (Android) albo Safari (iPad) i wybierz „Zainstaluj aplikację” / „Dodaj do ekranu głównego”. Aplikacja dostaje własną ikonę i otwiera się na pełnym ekranie.

Po pierwszym otwarciu przeglądarka zapisuje stronę startową i wszystkie aplikacje. Gdy serwer jest wyłączony, aplikacja otwiera się z tej pamięci i działa na ostatnio pobranym materiale, a odpowiedzi wysyła, gdy serwer wróci. To działa tylko przez HTTPS (adres DuckDNS) albo na `localhost`, nie przez zwykły adres IP.

## 7. Kopie zapasowe bazy

Serwer sam robi kopię bazy codziennie o 3:17 i przy starcie, jeśli ostatnia kopia ma ponad dobę. Trzyma 14 ostatnich kopii automatycznych w `/data/kopie` (w wolumenie `data`). Kopie, pobieranie i przywracanie są w panelu rodzica, w zakładce **Serwer**.

Kopie w wolumenie leżą na tej samej karcie SD co baza, więc awaria karty zabierze jedno i drugie. Dlatego:
- co jakiś czas pobierz kopię z panelu na inny komputer;
- albo podmontuj w `compose.yml` pendrive lub dysk sieciowy jako katalog kopii, na przykład w usłudze `app` dodaj wolumen `- /media/pendrive/nauka-kopie:/data/kopie` (katalog musi mieć prawo zapisu dla użytkownika o UID 10001: `sudo chown 10001 /media/pendrive/nauka-kopie`).

Przywrócenie (z listy albo z pliku) najpierw zapisuje kopię bieżącego stanu („sprzed przywrócenia”), więc pomyłkę da się cofnąć. Wgrane obrazki (`/data/obrazy`) nie wchodzą do kopii bazy.

## 8. Później: przeniesienie na Raspberry Pi

Ten sam `compose.yml` na malince (Raspberry Pi OS 64-bit albo 32-bit + Docker), nowy adres IP wpisany w DuckDNS,
przeniesiony wolumen `data`. Architekturę sprawdzisz poleceniem `dpkg --print-architecture`
(`arm64` = 64-bit, `armhf` = 32-bit); serwer działa na obu (Java 17).
Na malince komendy Dockera zwykle wymagają `sudo`. Pierwsze budowanie trwa kilkanaście minut.
