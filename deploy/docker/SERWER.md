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

## 6. Raspberry Pi („malinka”)

Malinka niczego nie buduje — na Raspberry Pi 2 (1 GB RAM) Maven szedłby bardzo długo. Gotowy obraz dla
32-bitowego ARM buduje GitHub Actions po każdej zmianie w `main` i wystawia go jako
`ghcr.io/ik80dev-eng/nauka-server:latest`. Malinka go tylko pobiera.

### 6.1. Jednorazowo

1. **Docker** (Raspberry Pi OS 32-bit, `dpkg --print-architecture` → `armhf`):
   ```bash
   sudo apt update
   sudo apt install -y docker.io docker-compose git
   sudo usermod -aG docker $USER      # potem wyloguj się i zaloguj, żeby działało bez sudo
   docker compose version             # jeśli „unknown command”, używaj `docker-compose` zamiast `docker compose`
   ```
2. **Repozytorium i ustawienia:**
   ```bash
   git clone https://github.com/ik80dev-eng/nauka-seba.git
   cd nauka-seba/deploy/docker
   cp .env.example .env
   nano .env    # DOMAIN, DUCKDNS_TOKEN, ACME_EMAIL, ADMIN_PASSWORD; odkomentuj JAVA_TOOL_OPTIONS
   ```
3. **Adres:** rezerwacja DHCP dla malinki w routerze i jej **lokalny** adres wpisany w DuckDNS (jak w punkcie 1.1–1.2).
4. **Dane z laptopa** (opcjonalnie, żeby nie stracić postępu Sebastiana) — na laptopie:
   ```powershell
   docker run --rm -v docker_data:/data -v ${PWD}:/out alpine tar czf /out/nauka-data.tgz -C /data .
   scp nauka-data.tgz uirek@printsrv:~/
   ```
   Nazwę wolumenu sprawdzisz przez `docker volume ls` (zwykle `docker_data`). Na malince, **przed** pierwszym startem:
   ```bash
   docker volume create docker_data
   docker run --rm -v docker_data:/data -v ~/:/in alpine tar xzf /in/nauka-data.tgz -C /data
   ```
   Wyłącz potem serwer na laptopie (`docker compose down`), żeby dwa serwery nie walczyły o ten sam adres.

### 6.2. Uruchomienie i aktualizacja

```bash
cd ~/nauka-seba/deploy/docker
git pull                       # nowy compose.yml i instrukcje
docker compose pull            # nowy obraz z GitHuba
docker compose up -d --no-build
docker compose logs -f app     # start Javy na Pi 2 trwa ok. 1–2 minut
```

Sprawdzenie jak w punkcie 3. Jeśli `pull` kończy się błędem `unauthorized` albo `denied`, pakiet na GitHubie jest
prywatny: GitHub → profil → *Packages* → `nauka-server` → *Package settings* → *Change visibility* → **Public** (jednorazowo).

### 6.3. Samouczki do Scratcha: limit wielkości plików w nginx

Nginx domyślnie przyjmuje pliki do 1 MB. Filmy z instrukcjami mogą mieć do 300 MB, więc w bloku `server` z `listen 443 ssl;`
w `/etc/nginx/sites-enabled/nauka` ustaw (zamiast wcześniejszego `5m`):

```nginx
    client_max_body_size 300m;
    proxy_request_buffering off;   # duży plik idzie od razu do aplikacji, bez kopii w /var/lib/nginx
```

Potem `sudo nginx -t && sudo systemctl reload nginx`.

### 6.4. Kopia zapasowa (baza, obrazki, samouczki)

Wszystko jest w wolumenie `docker_data`. Kopia do pliku z datą w katalogu domowym:

```bash
sudo docker run --rm -v docker_data:/data -v ~/:/out alpine tar czf /out/nauka-$(date +%F).tgz -C /data .
```

Odtworzenie (serwer zatrzymany: `sudo docker compose down`):

```bash
sudo docker run --rm -v docker_data:/data -v ~/:/in alpine sh -c "rm -rf /data/* && tar xzf /in/nauka-RRRR-MM-DD.tgz -C /data"
```

### 6.5. Gdy coś nie działa

| Objaw | Przyczyna i rozwiązanie |
|---|---|
| `no matching manifest for linux/arm/v7` | Obraz jeszcze się nie zbudował dla ARM — sprawdź zakładkę *Actions* na GitHubie (zadanie `image`). |
| `app` restartuje się, w logach `OutOfMemoryError` albo system mocno zwalnia | Za dużo pamięci dla Javy albo jej brak: ustaw `JAVA_TOOL_OPTIONS` w `.env` (np. `-Xmx256m -XX:+UseSerialGC`), `docker compose up -d --no-build`. |
| Porty 80/443 zajęte | Inny serwer WWW na malince: `sudo ss -ltnp | grep -E ':80|:443'`. |
| Dysk USB znika (`dmesg` → `under-voltage`) | Za słaby zasilacz dla Pi i SSD — aktywny hub USB z własnym zasilaniem. |
