# Zgłoszenia środowiskowe w mObywatelu — uruchomienie i test e2e

Obywatel robi zdjęcie w aplikacji mObywatel (makieta). System sam ustala, czego dotyczy zgłoszenie i która instytucja ma
się nim zająć, a potem przekazuje jej sprawę: przez e-Doręczenia (symulowane) albo e-mailem. Instytucja odpowiada przez
podpisany link. Może przyjąć sprawę, odesłać ją albo zamknąć zdjęciem „po”, a obywatel widzi status w aplikacji.

```
aplikacja (Expo: web albo telefon)
  → makieta backendu mObywatela :3000   token OAuth z Keycloaka :8181 (private_key_jwt + DPoP)
  → API zgłoszeń, Spring Boot :8090
      → lokalne LLM w Ollamie :11435     qwen2.5vl:3b opisuje zdjęcie, Bielik 4.5B wybiera kategorię
      → rejestry publiczne               działki (ULDK), lasy (BDL), ochrona przyrody (GDOŚ), drogi (OSM Overpass)
      → reguły wyboru instytucji
  → e-Doręczenia / e-mail → Mailpit :8025 (łapie każdą wiadomość, nic nie wychodzi na zewnątrz)
  → strona sprawy dla instytucji: /delegation.html?token=…
```

## Skrót dla agenta

Uruchamiasz projekt po świeżym `git clone`? Wykonaj kroki po kolei. Szczegóły są w rozdziałach niżej.

1. Sprawdź [wymagania](#wymagania) i to, czy porty są wolne.
2. Utwórz `.env` ([rozdział 1](#1-plik-env)).
3. Uruchom Ollamę i pobierz oba modele (~8,3 GB) ([rozdział 2](#2-lokalne-modele-językowe-ollama)).
4. Uruchom stos i poczekaj, aż wstanie ([rozdział 3](#3-uruchomienie-stosu)).
5. Uruchom test e2e ([rozdział 4](#4-automatyczny-test-e2e-dla-agenta)). Potrzebne jest zdjęcie, na którym widać problem.
   W repozytorium nie ma zdjęć testowych. Jeśli użytkownik nie podał ścieżki do zdjęcia, poproś go o nią.
6. Obieg zgłoszenia działa, gdy po routingu jest status `DELEGATED`, Mailpit ma wiadomość z numerem sprawy, a po
   zamknięciu pojawia się `RESOLVED` i zdjęcie „po”. Test AI wymaga dodatkowo kategorii i trasy bez `FALLBACK_NO_CATEGORY`.

Nie uruchamiaj usług `caddy`, `ngrok` ani `cloudflared`. To publiczny tunel, który wymaga tokenów, a do testu lokalnego
nie jest potrzebny.

## Wymagania

- Docker z Compose v2. Opis zakłada Docker Desktop (Windows, macOS). Na Linuksie przeczytaj uwagę w rozdziale 1.
- Przed pobraniem obrazów i modeli sprawdź, czy działa Compose i silnik Dockera, oraz ile pamięci widzą kontenery:

  ```bash
  docker compose version
  docker info --format 'RAM Dockera (bajty): {{.MemTotal}} | kernel: {{.KernelVersion}}'
  ```

  Na Windows z backendem Hyper-V limit pamięci ustawisz w Docker Desktop w **Settings → Resources → Advanced**.
  Silnik WSL 2 korzysta z limitu pamięci WSL. Przy około 2 GiB RAM w Dockerze w testach działał obieg zapasowy,
  ale Ollama nie ukończyła klasyfikacji nawet z `AI_TIMEOUT=300s`. Limit czasu nie zwiększa dostępnej pamięci.
- Internet. Potrzebny jest do pobrania obrazów i zależności (Maven, npm) przy budowaniu, a w czasie działania do
  rejestrów publicznych i katalogu JST. Modele językowe działają lokalnie.
- Około 15 GB wolnego miejsca (obrazy i ~8,3 GB modeli) i 16 GB RAM.
- Karta NVIDIA nie jest wymagana. Z nią AI odpowiada w kilka sekund, a całe zgłoszenie trwa około 10 s.
- Wolne porty: `5433`, `1025`, `8025`, `8181`, `8090`, `3000`, `8097`, `8098`, `11435`.
- Do testów z rozdziału 6: JDK 25 i Node 24. Sam stos ich nie potrzebuje, bo wszystko buduje się w Dockerze.

| Usługa      | Adres                                    | Co to jest                                                   |
|-------------|------------------------------------------|--------------------------------------------------------------|
| `e2e`       | http://localhost:8098/e2e.html           | strona pokazu: telefon z aplikacją, poczta i logi backendu    |
| `app`       | http://localhost:8090/swagger-ui.html    | API zgłoszeń (Spring Boot) i jego dokumentacja                |
| `mobywatel` | http://localhost:3000                    | makieta backendu mObywatela, przez nią idą zgłoszenia         |
| `mailpit`   | http://localhost:8025                    | skrzynka, do której trafia każda wysłana wiadomość            |
| `keycloak`  | http://localhost:8181                    | serwer autoryzacji, realm `zgloszenia`                        |
| `postgres`  | `localhost:5433`                         | baza `reports`                                                |
| Ollama      | http://localhost:11435                   | lokalne modele językowe                                       |

Port `8097` to okienko poczty na stronie e2e (Mailpit i strona sprawy pod jednym adresem). Usługa `mobywatel-web`
(aplikacja zbudowana na web) nie wystawia portu, widać ją tylko na stronie e2e.

## 1. Plik `.env`

Wszystkie usługi czytają konfigurację z pliku `.env` w katalogu głównym repozytorium. Git go ignoruje. Utwórz go
z `.env.example`, ustaw hasła i sekrety, a `OLLAMA_URL` przestaw na adres komputera widziany z kontenera:

PowerShell:

```powershell
$secret = { [guid]::NewGuid().ToString("N") + [guid]::NewGuid().ToString("N") }
$lines = (Get-Content .env.example) `
  -replace '^DB_USERNAME=$', 'DB_USERNAME=reports' `
  -replace '^DB_PASSWORD=$', "DB_PASSWORD=$(& $secret)" `
  -replace '^KEYCLOAK_ADMIN_USERNAME=$', 'KEYCLOAK_ADMIN_USERNAME=admin' `
  -replace '^KEYCLOAK_ADMIN_PASSWORD=$', "KEYCLOAK_ADMIN_PASSWORD=$(& $secret)" `
  -replace '^USER_ID_PEPPER=$', "USER_ID_PEPPER=$(& $secret)" `
  -replace '^DELEGATION_LINK_SECRET=$', "DELEGATION_LINK_SECRET=$(& $secret)" `
  -replace '^OLLAMA_URL=.*', 'OLLAMA_URL=http://host.docker.internal:11435'
# UTF-8 bez BOM. Set-Content w Windows PowerShell 5.1 zapisuje inne kodowanie i Compose źle czyta plik.
[IO.File]::WriteAllLines("$PWD\.env", $lines)
```

bash:

```bash
secret() { openssl rand -hex 32; }
sed -e "s|^DB_USERNAME=$|DB_USERNAME=reports|" \
    -e "s|^DB_PASSWORD=$|DB_PASSWORD=$(secret)|" \
    -e "s|^KEYCLOAK_ADMIN_USERNAME=$|KEYCLOAK_ADMIN_USERNAME=admin|" \
    -e "s|^KEYCLOAK_ADMIN_PASSWORD=$|KEYCLOAK_ADMIN_PASSWORD=$(secret)|" \
    -e "s|^USER_ID_PEPPER=$|USER_ID_PEPPER=$(secret)|" \
    -e "s|^DELEGATION_LINK_SECRET=$|DELEGATION_LINK_SECRET=$(secret)|" \
    -e "s|^OLLAMA_URL=.*|OLLAMA_URL=http://host.docker.internal:11435|" \
    .env.example > .env
```

| Zmienna                                            | Wartość                                                                                                                                                   |
|----------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------|
| `DB_USERNAME`, `DB_PASSWORD`                       | Dowolne. Postgres zakłada konto przy pierwszym starcie wolumenu. Po zmianie hasła trzeba usunąć wolumen (`down -v`, rozdział 7).                           |
| `KEYCLOAK_ADMIN_USERNAME`, `KEYCLOAK_ADMIN_PASSWORD` | Dowolne. Konto administratora Keycloaka.                                                                                                                  |
| `USER_ID_PEPPER`                                   | Losowy, co najmniej 32 znaki. Bez niego backend nie wystartuje.                                                                                            |
| `DELEGATION_LINK_SECRET`                           | Losowy, co najmniej 32 znaki. Krótszy backend zastępuje losowym przy każdym starcie, a wtedy linki z wcześniejszych maili przestają działać.             |
| `OLLAMA_URL`                                       | `http://host.docker.internal:11435`. Backend działa w kontenerze, więc `localhost` z `.env.example` wskazywałby na sam kontener.                          |
| `AI_TIMEOUT`                                       | Łączny czas na odpowiedź obu modeli. Domyślne `60s` wystarcza z kartą graficzną. Na CPU ustaw `300s`.                                                     |
| `MAIL_REDIRECT_TO`                                 | Zostaw niepuste. Każda wiadomość trafia wtedy na ten adres w Mailpicie, a nie do prawdziwej instytucji. Gdy jest puste, Compose odmówi startu.             |
| `NGROK_*`, `CLOUDFLARE_TUNNEL_TOKEN`               | Zostaw puste. Są potrzebne tylko do publicznego tunelu.                                                                                                   |

Pozostałe wartości z `.env.example` są gotowe do testu lokalnego.

**Linux (Docker Engine bez Docker Desktop).** Kontenery nie znają tam nazwy `host.docker.internal`. Ustaw w `.env`:
`MOBYWATEL_JWKS_URL=http://mobywatel:3000/jwks.json` (Keycloak i makieta są w jednej sieci Compose) oraz
`OLLAMA_URL=http://172.17.0.1:11435` (adres komputera w domyślnej sieci Dockera).

## 2. Lokalne modele językowe (Ollama)

Backend używa dwóch modeli:

- `qwen2.5vl:3b` (3,2 GB) to model wizyjny. Opisuje, co widać na zdjęciu.
- `hf.co/speakleash/Bielik-4.5B-v3.0-Instruct-GGUF:Q8_0` (5,1 GB) to Bielik. Na podstawie opisu wybiera kategorię
  i pisze po polsku jedno zdanie podsumowania dla obywatela.

### Windows (PowerShell)

W katalogu repozytorium uruchom:

```powershell
.\scripts\start-ollama.ps1
```

Skrypt pobiera obraz Ollamy, gdy go brakuje, i potwierdza w logach, że Ollama wykryła CUDA. Na Windows z kartą NVIDIA,
gdy nie działa dostęp do GPU, próbuje zainstalować lub zaktualizować WSL i ponawia próbę. Gdy CUDA nadal jest
niedostępna, uruchamia ten sam serwis na CPU, korzystając z tego samego wolumenu modeli. Po starcie pobiera oba modele.
`-SkipWslRepair` pomija instalację lub aktualizację WSL, a `-SkipModelPull` pomija pobieranie modeli.

CUDA do uruchomienia modeli jest w obrazie Ollamy. Windows potrzebuje aktualnego sterownika NVIDIA oraz włączonego
**Use the WSL 2 based engine** w ustawieniach Docker Desktop. Po instalacji WSL może być potrzebny restart Windows.
Skrypt nie zmienia silnika Docker Desktop ani sterownika karty. Po ich przygotowaniu uruchom go ponownie. Zobacz
[wymagania GPU w Docker Desktop](https://docs.docker.com/desktop/features/gpu/) i
[instrukcję uruchomienia silnika WSL 2](https://docs.docker.com/desktop/features/wsl/).

Jeśli wcześniej uruchomiono natywną Ollamę lub stary kontener `zgloszenia-ollama` na porcie `11435`, zatrzymaj
tę instancję przed uruchomieniem skryptu. Na CPU ustaw w `.env` `AI_TIMEOUT=300s`.

### Linux i macOS

Uruchom jeden wariant Ollamy na porcie `11435`:

```bash
# Linux z kartą NVIDIA i NVIDIA Container Toolkit
docker compose -f compose.ai.yaml up -d

# Bez karty NVIDIA: ta sama Ollama na CPU. W .env ustaw AI_TIMEOUT=300s.
docker compose -f compose.ai.yaml -f compose.ai.cpu.yaml up -d

# macOS: Docker nie używa tam karty graficznej, szybsza jest Ollama zainstalowana w systemie
OLLAMA_HOST=0.0.0.0:11435 ollama serve
```

Jeśli wariant NVIDIA zgłasza błąd sterownika albo brak `libnvidia-ml.so.1`, sprawdź
[konfigurację NVIDIA Container Toolkit](https://docs.nvidia.com/datacenter/cloud-native/container-toolkit/latest/install-guide.html)
lub uruchom wariant CPU. `docker compose -f compose.ai.yaml logs ollama` pokazuje, czy Ollama wykryła `library=CUDA`.

Jeśli skrypt nie pobrał modeli, pobierz je ręcznie. Ten sam sposób działa we wszystkich wariantach. Każde polecenie kończy się odpowiedzią
`{"status":"success"}`, a modele zostają w wolumenie `zgloszenia_ollama`.

PowerShell:

```powershell
foreach ($model in "qwen2.5vl:3b", "hf.co/speakleash/Bielik-4.5B-v3.0-Instruct-GGUF:Q8_0") {
  Invoke-RestMethod -Method Post http://localhost:11435/api/pull -TimeoutSec 7200 -Body (@{ model = $model; stream = $false } | ConvertTo-Json)
}
(Invoke-RestMethod http://localhost:11435/api/tags).models.name   # oba modele muszą być na liście
```

bash:

```bash
for model in qwen2.5vl:3b hf.co/speakleash/Bielik-4.5B-v3.0-Instruct-GGUF:Q8_0; do
  curl -s http://localhost:11435/api/pull -d "{\"model\":\"$model\",\"stream\":false}"; echo
done
curl -s http://localhost:11435/api/tags   # oba modele muszą być na liście
```

Backend nie pobiera modeli sam. Gdy któregoś brakuje, zgłoszenie i tak dochodzi do instytucji, ale bez kategorii, przez
odbiorcę zapasowego (powód `FALLBACK_NO_CATEGORY`).

## 3. Uruchomienie stosu

```bash
docker compose -f compose.yaml -f tunnel/compose.yaml -f e2e/compose.yaml up -d --build e2e
```

Polecenie składa stos z trzech plików:

- `compose.yaml`: Postgres, Mailpit i Keycloak (realm wczytywany z `keycloak/zgloszenia-realm.json`);
- `tunnel/compose.yaml`: backend `app` budowany z `Dockerfile`. Usługi tunelu z tego pliku nie startują, bo `e2e` od
  nich nie zależy;
- `e2e/compose.yaml`: makieta mObywatela (`mobywatel`), aplikacja zbudowana na web (`mobywatel-web`), strona pokazu
  (`e2e`) i wspólny wolumen z logami backendu.

Pierwsze budowanie trwa kilka minut (Maven, npm, eksport Expo). Kontenery mają `restart: unless-stopped`, więc po
restarcie Dockera wstają same. Przy pierwszym starcie makieta tworzy swoje klucze w `mobywatel/serwer-guis/dane/klucze`
(Git je ignoruje), a Keycloak pobiera z niej klucz publiczny.

Poczekaj, aż backend i Keycloak będą gotowe. Przy starcie backend pobiera katalog JST z gov.pl, więc może to potrwać
minutę lub dwie.

```powershell
foreach ($url in "http://localhost:8090/actuator/health", "http://localhost:8181/realms/zgloszenia/.well-known/openid-configuration") {
  $deadline = (Get-Date).AddMinutes(5)
  do {
    $ok = try { Invoke-RestMethod $url -TimeoutSec 5 | Out-Null; $true } catch { $false }
    if (!$ok) {
      if ((Get-Date) -ge $deadline) { throw "Nie działa $url. Sprawdź logi app i keycloak (polecenie niżej)." }
      Start-Sleep -Seconds 5
    }
  } until ($ok)
}
```

```bash
for url in http://localhost:8090/actuator/health http://localhost:8181/realms/zgloszenia/.well-known/openid-configuration; do
  deadline=$((SECONDS + 300))
  until curl -sf --max-time 5 -o /dev/null "$url"; do
    if (( SECONDS >= deadline )); then
      echo "Nie działa $url. Sprawdź logi app i keycloak (polecenie niżej)." >&2
      exit 1
    fi
    sleep 5
  done
done
```

Kolejne polecenia `docker compose` (`logs`, `build`, `down`) wydawaj z tymi samymi trzema plikami `-f`. Bez
`e2e/compose.yaml` backend traci wolumen z logami, a panel logów na stronie e2e przestaje się odświeżać.

```bash
# logi
docker compose -f compose.yaml -f tunnel/compose.yaml -f e2e/compose.yaml logs -f app mobywatel keycloak
# przebudowanie samego backendu po zmianie kodu (około 15 s przerwy)
docker compose -f compose.yaml -f tunnel/compose.yaml -f e2e/compose.yaml build app
docker compose -f compose.yaml -f tunnel/compose.yaml -f e2e/compose.yaml up -d --no-deps app
```

Po zmianie parametrów backendu w `.env`, np. `AI_TIMEOUT`, odtwórz `app` poleceniem
`up -d --no-deps --force-recreate app` z tymi samymi trzema plikami. Po zmianie ustawień Keycloak odtwórz również
`keycloak`. Zmiana danych logowania istniejącej bazy wymaga aktualizacji konta w PostgreSQL.

## 4. Automatyczny test e2e (dla agenta)

Test idzie tą samą drogą co aplikacja. Makieta mObywatela pobiera token DPoP z Keycloaka. Backend opisuje zdjęcie
modelami z Ollamy, sprawdza rejestry, wybiera instytucję i wysyła do niej sprawę, która trafia do Mailpita. Potem test
gra instytucję: bierze link z wiadomości, przyjmuje sprawę i zamyka ją zdjęciem „po”.

Potrzebne jest zdjęcie JPEG albo PNG, na którym widać problem, np. dym z komina, śmieci w lesie, zanieczyszczoną rzekę,
wycięte drzewo albo dziurę w drodze. W repozytorium nie ma zdjęć testowych. Współrzędne w skryptach to centrum Kielc.

PowerShell (Windows PowerShell 5.1 i PowerShell 7):

```powershell
$photo = "C:\sciezka\do\zdjecia.jpg"   # zdjęcie z widocznym problemem
$afterPhoto = $photo                     # zdjęcie „po” do zamknięcia sprawy, może być to samo
$lat = 50.8703; $lon = 20.6275           # centrum Kielc
$mobywatel = "http://localhost:3000"; $mailpit = "http://localhost:8025"; $api = "http://localhost:8090"

# 1. Obywatel wysyła zgłoszenie przez makietę mObywatela. Nowy klucz urządzenia to nowy użytkownik.
$headers = @{ "X-Reporter-Key" = "e2e-" + [guid]::NewGuid().ToString("N") }
$body = @{
  zdjecie     = [Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path $photo)))
  lokalizacja = @{ latitude = $lat; longitude = $lon }
} | ConvertTo-Json -Depth 3
$report = Invoke-RestMethod -Method Post "$mobywatel/api/zgloszenia" -Headers $headers -ContentType "application/json" -Body $body

# 2. Czekamy, aż AI, rejestry i reguły ustalą instytucję
$deadline = (Get-Date).AddMinutes(10)
do {
  Start-Sleep -Seconds 3
  $details = Invoke-RestMethod "$mobywatel/api/zgloszenia/$($report.id)" -Headers $headers
} while ($details.status -in "RECEIVED", "PROCESSING" -and (Get-Date) -lt $deadline)
$details | Select-Object number, status, category | Format-List
$details.decision | Select-Object outcome, reason | Format-List
$details.delegations | Select-Object institutionName, channel, status | Format-List

# 3. Wiadomość do instytucji w Mailpicie i token z linku do sprawy
if ($details.status -ne 'DELEGATED') { throw "Oczekiwano DELEGATED, otrzymano $($details.status)." }
$mailDeadline = (Get-Date).AddSeconds(60)
do {
  $mail = (Invoke-RestMethod "$mailpit/api/v1/search?query=$($details.number)" -TimeoutSec 5).messages | Select-Object -First 1
  if (!$mail) { Start-Sleep -Seconds 2 }
} until ($mail -or (Get-Date) -ge $mailDeadline)
if (!$mail) { throw "Brak wiadomości w Mailpicie dla $($details.number)." }
$text = (Invoke-RestMethod "$mailpit/api/v1/message/$($mail.ID)").Text
$token = [regex]::Match($text, 'token=([A-Za-z0-9._-]+)').Groups[1].Value
if (!$token) { throw 'Brak linku delegacji w wiadomości.' }

# 4. Instytucja przyjmuje sprawę i zamyka ją zdjęciem „po” (curl.exe, bo PowerShell 5.1 nie wysyła formularzy z plikiem)
(Invoke-RestMethod -Method Post "$api/api/delegations/$token/accept").status
curl.exe -s -X POST "$api/api/delegations/$token/close" -F "file=@$afterPhoto"
Invoke-RestMethod "$mobywatel/api/zgloszenia/$($report.id)" -Headers $headers | Select-Object status, hasAfterPhoto
```

W Windows PowerShell 5.1 polskie znaki w odpowiedziach (np. nazwa urzędu) mogą wyświetlić się błędnie. To problem
samego wyświetlania. Kody statusów i kategorii są zawsze poprawne.

bash (Linux, macOS, Git Bash):

```bash
PHOTO=/sciezka/do/zdjecia.jpg   # zdjęcie z widocznym problemem
AFTER_PHOTO=$PHOTO               # zdjęcie „po” do zamknięcia sprawy, może być to samo
LAT=50.8703; LON=20.6275         # centrum Kielc
MOBYWATEL=http://localhost:3000; MAILPIT=http://localhost:8025; API=http://localhost:8090
field() { grep -o "\"$1\":\"[^\"]*\"" | head -1 | cut -d'"' -f4; }

# 1. Obywatel wysyła zgłoszenie przez makietę mObywatela. Nowy klucz urządzenia to nowy użytkownik.
KEY="e2e-$(date +%s)-$RANDOM$RANDOM"
BODY=$(mktemp)
{ printf '{"zdjecie":"'; base64 < "$PHOTO" | tr -d '\n'; printf '","lokalizacja":{"latitude":%s,"longitude":%s}}' "$LAT" "$LON"; } > "$BODY"
ID=$(curl -sf -X POST "$MOBYWATEL/api/zgloszenia" -H "X-Reporter-Key: $KEY" -H 'Content-Type: application/json' --data-binary @"$BODY" | field id)
rm -f "$BODY"; echo "id=$ID"   # puste id: zgłoszenie odrzucone, zobacz „Rozwiązywanie problemów”

# 2. Czekamy, aż AI, rejestry i reguły ustalą instytucję
for _ in $(seq 200); do
  DETAILS=$(curl -sf "$MOBYWATEL/api/zgloszenia/$ID" -H "X-Reporter-Key: $KEY")
  STATUS=$(echo "$DETAILS" | field status)
  case "$STATUS" in RECEIVED|PROCESSING) sleep 3 ;; *) break ;; esac
done
NUMBER=$(echo "$DETAILS" | field number)
echo "$NUMBER status=$STATUS category=$(echo "$DETAILS" | field category) reason=$(echo "$DETAILS" | field reason)"
echo "$DETAILS" | grep -o '"institutionName":"[^"]*"\|"channel":"[^"]*"'

# 3. Wiadomość do instytucji w Mailpicie i token z linku do sprawy
if [ "$STATUS" != DELEGATED ]; then echo "Oczekiwano DELEGATED, otrzymano $STATUS." >&2; exit 1; fi
for _ in $(seq 30); do
  MAIL_ID=$(curl -sf --max-time 5 "$MAILPIT/api/v1/search?query=$NUMBER" | field ID)
  [ -n "$MAIL_ID" ] && break
  sleep 2
done
if [ -z "$MAIL_ID" ]; then echo "Brak wiadomości w Mailpicie dla $NUMBER." >&2; exit 1; fi
TOKEN=$(curl -s "$MAILPIT/api/v1/message/$MAIL_ID" | grep -o 'token=[A-Za-z0-9._-]*' | head -1 | cut -d= -f2)
if [ -z "$TOKEN" ]; then echo 'Brak linku delegacji w wiadomości.' >&2; exit 1; fi

# 4. Instytucja przyjmuje sprawę i zamyka ją zdjęciem „po”
curl -sf -X POST "$API/api/delegations/$TOKEN/accept" | field status
curl -sf -X POST "$API/api/delegations/$TOKEN/close" -F "file=@$AFTER_PHOTO" | field status
curl -sf "$MOBYWATEL/api/zgloszenia/$ID" -H "X-Reporter-Key: $KEY" | grep -o '"status":"[^"]*"\|"hasAfterPhoto":[a-z]*' | head -2
```

Oczekiwany wynik:

| Krok              | Poprawnie                                                                                                         |
|-------------------|-------------------------------------------------------------------------------------------------------------------|
| status po routingu | `DELEGATED`                                                                                                      |
| `category`        | ustawiona, np. `AIR`, `WASTE`. Pusta oznacza, że AI nie odpowiedziało.                                            |
| `decision.reason` | konkretny powód, np. `AIR_POLLUTION`, `WASTE_ON_OTHER_LAND`, a nie `FALLBACK_NO_CATEGORY`                          |
| delegacja         | `institutionName` np. `Urząd Miasta Kielce`, `channel` `E_DELIVERY` albo `EMAIL`, `status` `SENT`                 |
| Mailpit           | wiadomość z numerem sprawy w temacie, np. `[e-Doręczenia → AE:PL-…] Zgłoszenie ZGL-…: zanieczyszczenie powietrza…` |
| po `accept`       | `ACCEPTED`                                                                                                        |
| po `close`        | delegacja `CLOSED`, zgłoszenie `RESOLVED`, `hasAfterPhoto` `true`                                                 |

Przykład: zdjęcie dymu z komina w centrum Kielc daje kategorię `AIR` i powód `AIR_POLLUTION`. Sprawa trafia do Urzędu
Miasta Kielce przez e-Doręczenia. Z Ollamą na karcie graficznej trwa to około 10 s.

Każde uruchomienie dodaje zgłoszenie do bazy i wiadomość do Mailpita. Wiadomości można usunąć w interfejsie Mailpita.

## 5. Ręczny test e2e na stronie pokazu

Otwórz http://localhost:8098/e2e.html. Po lewej jest telefon z aplikacją, po prawej skrzynka Mailpit i logi backendu na
żywo. Licznik nad telefonem mierzy czas od wysłania zgłoszenia do wiadomości do instytucji.

1. W telefonie otwórz zakładkę **Usługi**, potem **Naruszenie środowiskowe** i **Zgłoś naruszenie**.
2. Kliknij **Biblioteka** i wybierz zdjęcie (albo zrób je kamerą).
3. Jeśli zdjęcie nie ma GPS, na ekranie **Miejsce zdarzenia** wpisz adres albo współrzędne i kliknij **Szukaj** lub
   dotknij mapy. Następnie kliknij **Potwierdź miejsce**. Na ekranie **Podgląd zgłoszenia** sprawdź zdjęcie i pinezkę,
   popraw miejsce w razie potrzeby i kliknij **Wyślij zgłoszenie**.
4. Po kilku sekundach w skrzynce pojawi się wiadomość do instytucji, a licznik się zatrzyma.
5. Otwórz wiadomość i kliknij link do sprawy. Strona instytucji otworzy się w tym samym okienku. Kliknij **Przyjmuję**,
   a potem **Zamknij ze zdjęciem „po”**. Przycisk **To nie nasze** przekazuje sprawę odbiorcy zapasowemu.
6. W telefonie, w sekcji **Moje zgłoszenia**, status zmienia się kolejno: Przekazane → Przyjęte przez służbę →
   Załatwione.

Aplikację można też uruchomić na prawdziwym telefonie w Expo Go. Telefon musi być w tej samej sieci co komputer i mieć
dostęp do jego portu `3000`:

```bash
cd mobywatel/app
npm ci
npx expo start --lan
```

Gdy działają kontenery, nie używaj `mobywatel/START.bat`. Uruchamia on drugą makietę na porcie `3000`, który zajmuje
już kontener `mobywatel`.

## 6. Testy automatyczne (jak w CI)

```bash
./mvnw verify            # Windows: mvnw.cmd verify; wymaga JDK 25
cd mobywatel/app
npm ci
npx tsc --noEmit
```

Testy integracyjne backendu (m.in. `ReportLifecycleApiTest`, czyli cała droga zgłoszenia na poziomie API) uruchamiają
Postgresa przez Testcontainers, więc potrzebują Dockera. Bez Dockera są pomijane, a nie oblane. AI, rejestry i poczta
są w nich zastąpione atrapami, więc nie potrzebują Ollamy ani internetu, poza pobraniem zależności.

## 7. Zatrzymanie i czyszczenie

```bash
docker compose -f compose.yaml -f tunnel/compose.yaml -f e2e/compose.yaml down      # dane w bazie zostają
docker compose -f compose.yaml -f tunnel/compose.yaml -f e2e/compose.yaml down -v   # usuwa też bazę i logi
docker compose -f compose.ai.yaml down                                              # Ollama z compose.ai.yaml
docker compose -f compose.ai.yaml -f compose.ai.cpu.yaml down                       # Ollama na CPU
docker volume rm zgloszenia_ollama                                                  # modele (~8,3 GB)
```

Zdjęcia zgłoszeń leżą w `data/photos`, a klucze makiety w `mobywatel/serwer-guis/dane/klucze`. Oba katalogi są poza Gitem.

## Rozwiązywanie problemów

| Objaw                                                                  | Przyczyna i rozwiązanie                                                                                                                                                                                                                           |
|------------------------------------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `category` puste, `reason` `FALLBACK_NO_CATEGORY`                      | AI nie odpowiedziało. W logach `app` jest `AI did not answer within` albo `AI classification failed`. Sprawdź `OLLAMA_URL` w `.env` i to, czy oba modele są na liście `/api/tags`. Na CPU zwiększ `AI_TIMEOUT`. Potem odtwórz `app` (rozdział 3). |
| status `REJECTED`, `reason` `NO_PROBLEM_VISIBLE`                       | AI działa, ale na zdjęciu nie widać problemu. Użyj innego zdjęcia.                                                                                                                                                                                |
| `reason` `FALLBACK_REGISTRY_UNAVAILABLE`                               | Rejestry publiczne nie odpowiedziały (brak internetu albo awaria usługi), więc sprawa poszła do odbiorcy zapasowego.                                                                                                                              |
| zgłoszenie odrzucone z 502 „Serwer autoryzacji…”                       | Keycloak nie wydał tokenu. Albo jeszcze startuje, albo nie pobrał klucza makiety z `MOBYWATEL_JWKS_URL` (na Linuksie zobacz rozdział 1). Sprawdź `logs keycloak mobywatel`.                                                                       |
| zgłoszenie odrzucone z 502 „API zgłoszeń nie odpowiada”                | Backend jeszcze startuje albo padł. Sprawdź `logs app`.                                                                                                                                                                                           |
| zgłoszenie odrzucone z 429                                             | Limit zgłoszeń: makieta przyjmuje 30 na minutę z jednego adresu, backend `REPORTS_PER_USER_LIMIT` na użytkownika (`.env`).                                                                                                                       |
| `app` nie startuje, w logach `USER_ID_PEPPER must be set…`             | Brak sekretu albo jest krótszy niż 32 znaki (rozdział 1).                                                                                                                                                                                         |
| `app` nie łączy się z bazą po zmianie `DB_PASSWORD`                    | Postgres ma konto z pierwszego startu. `down -v` usuwa bazę razem z danymi.                                                                                                                                                                       |
| `compose up` przerywa się na `MAIL_REDIRECT_TO`                        | Zmienna jest pusta w `.env`. Ustaw dowolny adres, np. `skrzynka-testowa@localhost`.                                                                                                                                                               |
| `could not select device driver "nvidia"` lub brak `libnvidia-ml.so.1` | Docker nie udostępnia GPU kontenerowi. Na Windows sprawdź sterownik NVIDIA, silnik WSL 2 i uruchom skrypt z rozdziału 2. Jeśli CUDA nadal jest niedostępna, stos może działać na CPU. |
| port zajęty przy `up`                                                  | Inna usługa używa jednego z portów z listy wymagań. Zatrzymaj ją albo zmień mapowanie portów w plikach Compose.                                                                                                                                   |

---

## 🇵🇱 **Polska Wersja**

# Hack4Green – Repozytorium Zespołu

Witamy w oficjalnym repozytorium zespołu biorącego udział w hackathonie **Hack4Green**.  
To repozytorium służy jako główne miejsce przechowywania **całego kodu, dokumentacji oraz zasobów** tworzonych podczas wydarzenia.

---

## 📁 Informacje ogólne o repozytorium

- Każdy zespół posiada **dedykowane repozytorium** oraz **indywidualny Access Token**.
- Access Token służy do wykonywania operacji `push`, `pull` i zarządzania kodem.
- Tokeny są ważne **do godziny 06:00**, kiedy zostaną automatycznie wycofane.
- Wszelkie prace projektowe muszą być przechowywane w tym repozytorium.

---

## 🔀 Struktura pracy i zasady dotyczące branchy

- Głównym, ocenianym branchem jest **master**.
- Tylko zawartość znajdująca się na branchu **master** będzie brana pod uwagę podczas oceny.
- Można tworzyć dodatkowe branche (np. `feature/...`, `fix/...`, `dev`), jednak:
  - wszystkie finalne zmiany muszą zostać zmergowane do **master** przed 06:00,
  - merge requesty lub merge bezpośredni zależą od wewnętrznych ustaleń zespołu.

---

## ⏱️ Częstotliwość commitów i aktywność repozytorium

Aby umożliwić organizatorom monitorowanie postępów:

- Każdy zespół musi wykonywać **co najmniej jeden push co 2 godziny**.
- Zalecenie: push **o pełnych parzystych godzinach** (np. 20:00, 22:00, 00:00, 02:00...).
- Regularne pushowanie:
  - minimalizuje ryzyko utraty pracy,
  - dokumentuje postępy zespołu,
  - ułatwia rozwiązywanie konfliktów merge.

---

## 🛠️ Technologie i narzędzia

- Uczestnicy mogą korzystać z **dowolnych technologii, języków programowania, frameworków i narzędzi**.
- Dozwolone są rozwiązania open source oraz komercyjne (zgodnie z licencją).
- Wybór technologii pozostaje całkowicie w gestii zespołu.

---

## ⏰ Ramy czasowe Hackathonu

- Start wydarzenia: **18:00**
- Koniec wydarzenia: **06:00 (następnego dnia)**
- O godzinie **06:00 wszystkie Access Tokeny zostaną wycofane**.
- Cała praca musi być umieszczona na branchu **master** przed godziną 06:00.

---

## 🌟 Dobre praktyki – zalecenia

### Jakość kodu
- Stosuj standardy kodowania odpowiednie dla wybranego języka (PEP8, PSR-12, Google Style Guide itd.).
- Używaj czytelnych i znaczących nazw zmiennych, funkcji, klas i plików.
- Komentuj złożoną logikę.
- Dziel projekt na moduły, unikaj jednego monolitycznego pliku.

### Dobre praktyki dla repozytorium
- Twórz przejrzyste komunikaty commitów (np. „Dodano moduł logowania”, „Naprawiono błąd uwierzytelniania API”).
- Wykorzystuj `.gitignore`, aby nie umieszczać w repo plików tymczasowych, logów, artefaktów buildów itp.
- Jeśli projekt wymaga instalacji lub konfiguracji, dodaj instrukcję uruchamiania (README lub `INSTALL.md`).

### Praca zespołowa
- Podziel role wewnątrz zespołu (backend, frontend, testy, dokumentacja itp.).
- Komunikuj problemy na bieżąco — hackathon to szybkie środowisko pracy.
- Ustal workflow Gita (np. dev → master, feature branches).

### Dobre praktyki techniczne
- Waliduj dane wejściowe.
- Obsługuj błędy i sytuacje wyjątkowe.
- Jeśli tworzycie API — dodajcie chociaż podstawową dokumentację (OpenAPI/Swagger lub opis w Markdown).
- Rozważcie dodanie logowania, jeśli ma to znaczenie dla projektu.

---

## 📞 Kontakt z organizatorami

W przypadku problemów technicznych (repozytoria, dostęp, tokeny), prosimy o kontakt poprzez oficjalne kanały komunikacyjne hackathonu **Hack4Green**.

---

**Powodzenia i świetnej zabawy! 🚀**  
Niech wygra najlepszy projekt!


## 🇬🇧 **English Version**

# Hack4Green – Team Repository

Welcome to the official repository for your team participating in the **Hack4Green Hackathon**.  
This repository serves as the main storage for **all code, documentation, and project resources** created during the event.

---

## 📁 General Repository Information

- Each team receives a **dedicated repository** and an **individual Access Token**.
- Use your Access Token to perform `push`, `pull`, and manage your code.
- All Access Tokens are valid **until 06:00**, when they will be automatically revoked.
- All project work, results, and final code must be stored exclusively in this repository.

---

## 🔀 Branch Structure and Rules

- The main branch for evaluation is **master**.
- Only the content located in the **master** branch will be assessed by the organizers.
- You may create additional branches (e.g., `feature/...`, `fix/...`, `dev`), but:
  - all final changes must be merged into **master** before 06:00,
  - use merge requests or direct merges depending on team workflow.

---

## ⏱️ Commit Frequency and Repository Activity

To help organizers track progress:

- Each team must perform **at least one push every 2 hours**.
- Recommended practice: push **at every second full hour** (e.g., 20:00, 22:00, 00:00, 02:00...).
- Regular pushing:
  - reduces the risk of losing work,
  - helps document team progress,
  - makes it easier to handle merge conflicts.

---

## 🛠️ Technologies and Tools

- You are free to use **any technology, programming language, framework, or tool**.
- Both open-source and commercial tools are allowed, as long as licensing is respected.
- Technology selection is entirely up to your team.

---

## ⏰ Hackathon Timeline

- Hackathon start: **18:00**
- Hackathon end: **06:00 (next day)**
- At **06:00**, all Access Tokens will be revoked.
- All final work must be pushed to the **master** branch before 06:00.

---

## 🌟 Best Practices – Technical and Organizational Guidelines

### Code Quality
- Follow language-specific style guides (PEP8, PSR-12, Google Style Guide, etc.).
- Use clear and meaningful names for variables, functions, and modules.
- Comment complex logic when needed.
- Split the code base into logical modules — avoid monolithic files.

### Repository Good Practices
- Write clean commit messages (e.g., “Add login module”, “Fix API authentication bug”).
- Use `.gitignore` to exclude temporary files, logs, and build artifacts.
- Provide installation or run instructions if needed (README section or `INSTALL.md`).

### Teamwork Practices
- Assign internal roles (backend, frontend, documentation, testing, etc.).
- Communicate frequently — this is a fast-paced event.
- Agree on Git workflow rules (e.g., dev → master, feature branches).

### Technical Good Practices
- Validate input data.
- Handle errors properly.
- If building an API, include minimal documentation (OpenAPI/Swagger or Markdown).
- Add logging if relevant and helpful.

---

## 📞 Contact with Organizers

For repository or access issues, please contact the organizers through the official **Hack4Green** communication channels.

---

**Good luck and have fun! 🚀**  
May the best project win!
