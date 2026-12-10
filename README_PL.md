[![Status CI dla main](https://github.com/vyroxes/mobywatel-incident-reporting/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/vyroxes/mobywatel-incident-reporting/actions/workflows/ci.yml)

**🇬🇧 [English version](README.md)**

# Zgłaszanie incydentów w mObywatelu

🏆 **3. miejsce na Hack4Green Świętokrzyskie w Kielcach · 02.12.2026** · Drużyna **NullPointerException**

Obywatel robi zdjęcie w aplikacji mObywatel (makieta). System sam ustala, czego dotyczy zgłoszenie i która instytucja ma
się nim zająć, a potem przekazuje jej sprawę: przez e-Doręczenia (symulowane) albo e-mailem. Instytucja odpowiada przez
podpisany link. Może przyjąć sprawę, odesłać ją albo zamknąć zdjęciem „po”, a obywatel widzi status w aplikacji.

```
aplikacja (makieta Expo w przeglądarce)
  → makieta backendu mObywatela :3000    token OAuth z Keycloaka :8181 (private_key_jwt + DPoP)
  → API zgłoszeń, Spring Boot :8090
      → lokalne LLM w Ollamie :11435     Qwen 3.5 4B lub 9B klasyfikuje zdjęcie
      → rejestry publiczne               działki (ULDK), lasy (BDL), ochrona przyrody (GDOŚ), drogi (OSM Overpass)
      → reguły wyboru instytucji
  → e-Doręczenia / e-mail → Mailpit :8025 (łapie każdą wiadomość, nic nie wychodzi na zewnątrz)
  → strona sprawy dla instytucji: /delegation.html?token=…
```

## Skrót dla agenta

Uruchamiasz projekt po świeżym `git clone`? Wykonaj kroki po kolei. Szczegóły są w rozdziałach niżej.

1. Sprawdź [wymagania](#wymagania) i to, czy porty są wolne.
2. Utwórz `.env` ([rozdział 1](#1-plik-env)).
3. Uruchom Ollamę i pobierz model (~3,3 GB) ([rozdział 2](#2-lokalne-modele-językowe-ollama)).
4. Uruchom stos i poczekaj, aż wstanie ([rozdział 3](#3-uruchomienie-stosu)).
5. Uruchom test e2e ([rozdział 4](#4-automatyczny-test-e2e-przez-api)). Potrzebne jest zdjęcie, na którym widać problem.
   W repozytorium nie ma zdjęć testowych. W skrypcie podaj ścieżkę do własnego zdjęcia.
6. Obieg zgłoszenia działa, gdy po routingu jest status `DELEGATED`, Mailpit ma wiadomość z numerem sprawy, a po
   zamknięciu pojawia się `RESOLVED` i zdjęcie „po”. Test AI wymaga dodatkowo kategorii i trasy bez `CLASSIFICATION_UNCERTAIN`.

## Wymagania

- Docker Desktop lub Docker Engine z Compose v2.
- Przed pobraniem obrazów i modeli sprawdź, czy działa Compose i silnik Dockera, oraz ile pamięci widzą kontenery:

  ```bash
  docker compose version
  docker info --format 'RAM Dockera (bajty): {{.MemTotal}} | kernel: {{.KernelVersion}}'
  ```

  Na Windows z backendem Hyper-V limit pamięci ustawisz w Docker Desktop w **Settings → Resources → Advanced**.
  Silnik WSL 2 korzysta z limitu pamięci WSL. Przy około 2 GiB RAM w Dockerze w testach działał obieg zapasowy,
  ale Ollama nie ukończyła klasyfikacji nawet z `AI_TIMEOUT=300s`. Limit czasu nie zwiększa dostępnej pamięci.
- Internet. Potrzebny jest do pobrania obrazów i zależności (Maven, npm) przy budowaniu, a w czasie działania do
  rejestrów publicznych, wyszukiwania adresów i map. Modele językowe działają lokalnie.
- Około 15 GB wolnego miejsca (obrazy i ~3,3 GB na model) i 16 GB RAM.
- Stos działa na CPU lub karcie NVIDIA udostępnionej Dockerowi. Na CPU ustaw `AI_TIMEOUT=300s`.
- Wolne porty: `5433`, `1025`, `8025`, `8181`, `8090`, `3000`, `8097`, `8098`, `11435`.
- Do testów z rozdziału 6: JDK 25 i Node 24. Sam stos ich nie potrzebuje, bo wszystko buduje się w Dockerze.

| Usługa                   | Adres                                 | Co to jest                                                 |
|--------------------------|---------------------------------------|------------------------------------------------------------|
| `demo`                   | http://localhost:8098/e2e.html        | strona pokazu: telefon z aplikacją, poczta i logi backendu |
| `backend`                | http://localhost:8090/swagger-ui.html | API zgłoszeń (Spring Boot) i jego dokumentacja             |
| `mobywatel-mock-backend` | http://localhost:3000                 | makieta backendu mObywatela, przez nią idą zgłoszenia      |
| `mobywatel-mock-app`     | bez portu, tylko na stronie pokazu    | makieta aplikacji mObywatel zbudowana na web               |
| `mailpit`                | http://localhost:8025                 | skrzynka, do której trafia każda wysłana wiadomość         |
| `keycloak`               | http://localhost:8181                 | serwer autoryzacji, realm `mobywatel-incident-reporting`   |
| `postgres`               | `localhost:5433`                      | baza `reports`                                             |
| `ollama`                 | http://localhost:11435                | lokalne modele językowe                                    |

Port `8097` to okienko poczty na stronie pokazu (Mailpit i strona sprawy pod jednym adresem).

## 1. Plik `.env`

Konfiguracja stosu korzysta z pliku `.env` w katalogu głównym repozytorium. Git go ignoruje. Utwórz go
z `.env.example` i ustaw hasła oraz sekrety. Poniższe polecenia tworzą lub nadpisują `.env`. W istniejącej instalacji edytuj plik, aby zachować dane logowania i sekret linków.

PowerShell:

```powershell
$secret = { [guid]::NewGuid().ToString("N") + [guid]::NewGuid().ToString("N") }
$lines = (Get-Content .env.example) `
  -replace '^DB_USERNAME=$', 'DB_USERNAME=reports' `
  -replace '^DB_PASSWORD=$', "DB_PASSWORD=$(& $secret)" `
  -replace '^KEYCLOAK_ADMIN_USERNAME=$', 'KEYCLOAK_ADMIN_USERNAME=admin' `
  -replace '^KEYCLOAK_ADMIN_PASSWORD=$', "KEYCLOAK_ADMIN_PASSWORD=$(& $secret)" `
  -replace '^USER_ID_PEPPER=$', "USER_ID_PEPPER=$(& $secret)" `
  -replace '^DELEGATION_LINK_SECRET=$', "DELEGATION_LINK_SECRET=$(& $secret)"
# UTF-8 bez BOM. Set-Content w Windows PowerShell 5.1 zapisuje inne kodowanie i Compose źle czyta plik.
[IO.File]::WriteAllLines("$PWD\.env", $lines)
```

Bash:

```bash
secret() { openssl rand -hex 32; }
sed -e "s|^DB_USERNAME=$|DB_USERNAME=reports|" \
    -e "s|^DB_PASSWORD=$|DB_PASSWORD=$(secret)|" \
    -e "s|^KEYCLOAK_ADMIN_USERNAME=$|KEYCLOAK_ADMIN_USERNAME=admin|" \
    -e "s|^KEYCLOAK_ADMIN_PASSWORD=$|KEYCLOAK_ADMIN_PASSWORD=$(secret)|" \
    -e "s|^USER_ID_PEPPER=$|USER_ID_PEPPER=$(secret)|" \
    -e "s|^DELEGATION_LINK_SECRET=$|DELEGATION_LINK_SECRET=$(secret)|" \
    .env.example > .env
```

| Zmienna                                            | Wartość                                                                                                                                                   |
|----------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------|
| `DB_USERNAME`, `DB_PASSWORD`                       | Dowolne. Postgres zakłada konto przy pierwszym starcie wolumenu. Zmiana danych logowania istniejącej bazy wymaga aktualizacji konta w PostgreSQL.                           |
| `KEYCLOAK_ADMIN_USERNAME`, `KEYCLOAK_ADMIN_PASSWORD` | Dowolne. Konto administratora Keycloaka.                                                                                                                  |
| `USER_ID_PEPPER`                                   | Losowy, co najmniej 32 znaki. Bez niego backend nie wystartuje.                                                                                            |
| `DELEGATION_LINK_SECRET`                           | Losowy, co najmniej 32 znaki. Krótszy backend zastępuje losowym przy każdym starcie, a wtedy linki z wcześniejszych maili przestają działać.             |
| `AI_TIMEOUT`                                       | Czas na odpowiedź modelu. Domyślne `60s` wystarcza z kartą graficzną. Na CPU ustaw `300s`.                                                     |
| `MAIL_REDIRECT_TO`                                 | Zostaw niepuste. Każda wiadomość trafia wtedy na ten adres w Mailpicie, a nie do prawdziwej instytucji. Gdy jest puste, Compose odmówi startu.             |

Pozostałe wartości z `.env.example` są gotowe do testu lokalnego. `DELEGATION_LINK_TTL` ma domyślną wartość `7d`. Każdy podpisany link wygasa po siedmiu dniach od utworzenia przekazania, chyba że zmienisz to ustawienie.

## 2. Lokalne modele językowe (Ollama)

Backend wybiera lokalnie Qwena 3.5 4B lub 9B zależnie od dostępnej pamięci GPU. Model wybiera kategorię i przygotowuje jedno zdanie podsumowania po polsku.

### Windows (PowerShell)

Projekt korzysta z własnego kontenera Ollamy. W katalogu repozytorium uruchom skrypt:

```powershell
.\scripts\start-ollama.ps1
```

Skrypt pobiera obraz Ollamy, gdy go brakuje, i potwierdza w logach, że Ollama wykryła CUDA. Na Windows z kartą NVIDIA,
gdy nie działa dostęp do GPU, próbuje zainstalować lub zaktualizować WSL i ponawia próbę. Gdy CUDA nadal jest
niedostępna, uruchamia ten sam serwis na CPU, korzystając z tego samego wolumenu modeli. Po starcie pobiera model.
`-SkipWslRepair` pomija instalację lub aktualizację WSL, a `-SkipModelPull` pomija pobieranie modeli.

CUDA do uruchomienia modeli jest w obrazie Ollamy. Windows potrzebuje aktualnego sterownika NVIDIA oraz włączonego
**Use the WSL 2 based engine** w ustawieniach Docker Desktop. Po instalacji WSL może być potrzebny restart Windows.
Skrypt nie zmienia silnika Docker Desktop ani sterownika karty. Po ich przygotowaniu uruchom go ponownie. Zobacz
[wymagania GPU w Docker Desktop](https://docs.docker.com/desktop/features/gpu/) i
[instrukcję uruchomienia silnika WSL 2](https://docs.docker.com/desktop/features/wsl/).

Jeśli port `11435` zajmuje inna instancja Ollamy (np. natywna), zatrzymaj
ją przed uruchomieniem skryptu. Na CPU ustaw w `.env` `AI_TIMEOUT=300s`.

### Linux i macOS

Uruchom jeden wariant Ollamy na porcie `11435`:

```bash
# Linux z kartą NVIDIA i NVIDIA Container Toolkit
docker compose -f compose.yaml -f compose.ai.yaml up -d ollama

# Bez karty NVIDIA: ta sama Ollama na CPU. W .env ustaw AI_TIMEOUT=300s.
docker compose -f compose.yaml -f compose.ai.yaml -f compose.ai.cpu.yaml up -d ollama
```

Jeśli wariant NVIDIA zgłasza błąd sterownika albo brak `libnvidia-ml.so.1`, sprawdź
[konfigurację NVIDIA Container Toolkit](https://docs.nvidia.com/datacenter/cloud-native/container-toolkit/latest/install-guide.html)
lub uruchom wariant CPU. `docker compose -f compose.yaml -f compose.ai.yaml logs ollama` pokazuje, czy Ollama wykryła `library=CUDA`.

Jeśli modelu brakuje, pobierz go po uruchomieniu Ollamy odpowiednim wariantem Compose:

```bash
docker compose -f compose.yaml -f compose.ai.yaml exec -T ollama ollama pull qwen3.5:4b-q4_K_M
```

Na CPU dodaj `-f compose.ai.cpu.yaml` przed `exec`. Jeśli przy starcie Ollamy karta ma co najmniej 8 GiB wolnej pamięci i 9B mieści się w całości na GPU, aplikacja wybiera `qwen3.5:9b-q4_K_M`. Pobierz go tym samym poleceniem z tagiem 9B. Skrypt Windows pobiera go automatycznie po spełnieniu warunku pamięci. Przy mniejszej ilości VRAM, na CPU lub gdy brakuje modelu 9B, aplikacja używa 4B.

Przy wątpliwym wyniku, błędzie lub możliwym fałszywym alarmie zgłoszenie otrzymuje status `NEEDS_REVIEW`. Dla znanego województwa odbiorca zapasowy dostaje sprawę do weryfikacji. Pierwszy wynik `NONE` z oceną co najmniej 0,95 uruchamia drugie sprawdzenie. Automatyczne odrzucenie wymaga, aby drugie sprawdzenie potwierdziło, że zdjęcie jest wyraźnie niezwiązane ze zgłoszeniem, zwracając `NONE` z oceną co najmniej 0,99. Drugie sprawdzenie traktuje zdjęcia terenu i sceny potencjalnie związane ze zgłoszeniem jako niejednoznaczne.

### AMD w Windows z Ollamą na hoście

Zainstaluj i uruchom Ollamę bezpośrednio w Windows. Na Radeonach z [listy wspieranych kart Ollamy](https://docs.ollama.com/gpu) użyj ROCm. Karty Radeon RX 9000 (np. RX 9070 XT) Ollama obsługuje w Windows przez Vulkan, a w Linuksie przez ROCm 7. Aby wypróbować eksperymentalny Vulkan, najpierw zamknij Ollamę i ustaw `$env:OLLAMA_VULKAN = '1'` w tym samym oknie PowerShell, w którym uruchomisz serwer. Pozostaw to okno otwarte.

```powershell
$env:OLLAMA_NO_CLOUD = '1'
ollama serve
```

Otwórz drugi terminal w katalogu repozytorium i pobierz model na tym samym koncie Windows, na którym działa Ollama. Domyślnie używany jest 4B. Aby użyć 9B, pobierz `qwen3.5:9b-q4_K_M` i dopisz `OLLAMA_MODEL=qwen3.5:9b-q4_K_M` w pliku `.env` projektu.

```powershell
ollama pull qwen3.5:4b-q4_K_M
docker compose -f compose.yaml -f e2e/compose.yaml -f compose.ai.host.yaml up -d --build
```

Backend łączy się z `http://host.docker.internal:11434`. Użyj wariantu hosta zamiast obu wariantów z Ollamą w kontenerze. Przy przełączaniu działającego demo najpierw zatrzymaj jego kontener Ollamy. Po przesłaniu zdjęcia uruchom `ollama ps` w Windows i sprawdź, czy kolumna `PROCESSOR` pokazuje `100% GPU`. W tym trybie model wybierasz ręcznie. Jeśli Docker nie może się połączyć, sprawdź zaporę Windows i adres nasłuchu Ollamy. Ogranicz dostęp do API Ollamy do komputera lokalnego i Dockera, ponieważ lokalne API nie wymaga uwierzytelnienia.

## 3. Uruchomienie stosu

```bash
docker compose -f compose.yaml -f compose.ai.yaml -f e2e/compose.yaml up -d --build demo
```

Polecenie składa stos z poniższych plików. Przy uruchomieniu na CPU dodaj `-f compose.ai.cpu.yaml` bezpośrednio po `-f compose.ai.yaml` do wszystkich poleceń dla stosu.

- `compose.yaml`: Postgres, Mailpit i Keycloak (realm wczytywany z `keycloak/mobywatel-incident-reporting-realm.json`);
- `compose.ai.yaml`: Ollama w tej samej sieci Compose;
- `e2e/compose.yaml`: backend systemu (`backend`), makieta backendu mObywatela (`mobywatel-mock-backend`), makieta aplikacji
  mObywatel zbudowana na web (`mobywatel-mock-app`), strona pokazu (`demo`) i wspólny wolumen z logami backendu.

Pierwsze budowanie trwa kilka minut (Maven, npm, eksport Expo). Kontenery aplikacji mają `restart: unless-stopped`, więc po
restarcie Dockera wstają same. Przy pierwszym starcie makieta tworzy swoje klucze w `mobywatel/serwer-guis/dane/klucze`
(Git je ignoruje), a Keycloak pobiera z niej klucz publiczny.

Poczekaj, aż backend i Keycloak będą gotowe.

```powershell
foreach ($url in "http://localhost:8090/actuator/health", "http://localhost:8181/realms/mobywatel-incident-reporting/.well-known/openid-configuration") {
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
for url in http://localhost:8090/actuator/health http://localhost:8181/realms/mobywatel-incident-reporting/.well-known/openid-configuration; do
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

Kolejne polecenia `docker compose` (`logs`, `build`, `down`) wydawaj z tymi samymi plikami `-f`. Plik e2e/compose.yaml definiuje backend i stronę pokazu.

```bash
# logi
docker compose -f compose.yaml -f compose.ai.yaml -f e2e/compose.yaml logs -f backend mobywatel-mock-backend keycloak
# przebudowanie samego backendu po zmianie kodu (około 15 s przerwy)
docker compose -f compose.yaml -f compose.ai.yaml -f e2e/compose.yaml build backend
docker compose -f compose.yaml -f compose.ai.yaml -f e2e/compose.yaml up -d --no-deps backend
```

Po zmianie parametrów backendu w `.env`, np. `AI_TIMEOUT`, odtwórz `backend` poleceniem
`up -d --no-deps --force-recreate backend` z tymi samymi plikami. Po zmianie ustawień Keycloak odtwórz również
`keycloak`. Zmiana danych logowania istniejącej bazy wymaga aktualizacji konta w PostgreSQL.

## 4. Automatyczny test e2e przez API

Test idzie tą samą drogą co aplikacja. Makieta mObywatela pobiera token DPoP z Keycloaka. Backend klasyfikuje zdjęcie modelem w Ollamie, sprawdza rejestry, wybiera instytucję i wysyła do niej sprawę, która trafia do Mailpita. Potem test
gra instytucję: bierze link z wiadomości, przyjmuje sprawę i zamyka ją zdjęciem „po”.

Potrzebne jest zdjęcie JPEG albo PNG, na którym widać problem, np. dym z komina, śmieci w lesie, zanieczyszczoną rzekę,
wycięte drzewo albo dziurę w drodze. W repozytorium nie ma zdjęć testowych. Współrzędne w skryptach to centrum Kielc.

PowerShell (Windows PowerShell 5.1 i PowerShell 7):

```powershell
$photo = "C:\sciezka\do\zdjecia.jpg"     # zdjęcie z widocznym problemem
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
if ($details.status -ne 'DELEGATED') { throw "Oczekiwano DELEGATED, otrzymano $($details.status) ($($details.decision.reason))." }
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
curl.exe --fail --silent --show-error -X POST "$api/api/delegations/$token/close" -F "file=@$afterPhoto"
if ($LASTEXITCODE -ne 0) { throw 'Nie udało się zamknąć sprawy.' }
$final = Invoke-RestMethod "$mobywatel/api/zgloszenia/$($report.id)" -Headers $headers
if ($final.status -ne 'RESOLVED' -or !$final.hasAfterPhoto) { throw 'Brak statusu RESOLVED lub zdjęcia po zamknięciu.' }
$final | Select-Object status, hasAfterPhoto
```

W Windows PowerShell 5.1 polskie znaki w odpowiedziach (np. nazwa urzędu) mogą wyświetlić się błędnie. To problem
samego wyświetlania. Kody statusów i kategorii są zawsze poprawne.

bash (Linux, macOS, Git Bash):

```bash
PHOTO=/sciezka/do/zdjecia.jpg     # zdjęcie z widocznym problemem
AFTER_PHOTO=$PHOTO                # zdjęcie „po” do zamknięcia sprawy, może być to samo
LAT=50.8703; LON=20.6275          # centrum Kielc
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
curl -sf -X POST "$API/api/delegations/$TOKEN/accept" >/dev/null || exit 1
curl -sf -X POST "$API/api/delegations/$TOKEN/close" -F "file=@$AFTER_PHOTO" >/dev/null || exit 1
FINAL=$(curl -sf "$MOBYWATEL/api/zgloszenia/$ID" -H "X-Reporter-Key: $KEY") || exit 1
[ "$(echo "$FINAL" | field status)" = RESOLVED ] || exit 1
echo "$FINAL" | grep -o '"hasAfterPhoto":true' || exit 1
echo 'status=RESOLVED'
```

Oczekiwany wynik:

| Krok              | Poprawnie                                                                                                         |
|-------------------|-------------------------------------------------------------------------------------------------------------------|
| status po routingu | `DELEGATED`                                                                                                      |
| `category`        | ustawiona, np. `AIR`, `WASTE`. Pusta oznacza brak ustalonej kategorii, np. przy niejednoznacznym wyniku AI.                                            |
| `decision.reason` | konkretny powód, np. `AIR_POLLUTION`, `WASTE_ON_OTHER_LAND`, a nie `CLASSIFICATION_UNCERTAIN`                          |
| delegacja         | `institutionName` np. `Urząd Miasta Kielce`, `channel` `E_DELIVERY` albo `EMAIL`, `status` `SENT`                 |
| Mailpit           | wiadomość z numerem sprawy w temacie, np. `[e-Doręczenia → AE:PL-…] Zgłoszenie ZGL-…: zanieczyszczenie powietrza…` |
| po `accept`       | `ACCEPTED`                                                                                                        |
| po `close`        | delegacja `CLOSED`, zgłoszenie `RESOLVED`, `hasAfterPhoto` `true`                                                 |

Przykład: zdjęcie dymu z komina w centrum Kielc daje kategorię `AIR` i powód `AIR_POLLUTION`. Sprawa trafia do Urzędu
Miasta Kielce przez symulowane e-Doręczenia.

Każde uruchomienie dodaje zgłoszenie do bazy i wiadomość do Mailpita. Wiadomości można usunąć w interfejsie Mailpita.

## 5. Ręczny test e2e na stronie pokazu

Otwórz http://localhost:8098/e2e.html. Po lewej jest telefon z aplikacją, po prawej skrzynka Mailpit i logi backendu na
żywo. Licznik nad telefonem mierzy czas od wysłania zgłoszenia do wiadomości do instytucji.

1. W telefonie otwórz zakładkę **Usługi**, potem **Naruszenie środowiskowe** i **Zgłoś naruszenie**.
2. Kliknij **Biblioteka** i wybierz zdjęcie (albo zrób je kamerą).
3. Jeśli zdjęcie nie ma GPS, na ekranie **Miejsce zdarzenia** wpisz adres albo współrzędne i kliknij **Szukaj** lub
   dotknij mapy. Następnie kliknij **Potwierdź miejsce**. Na ekranie **Podgląd zgłoszenia** sprawdź zdjęcie i pinezkę,
   popraw miejsce w razie potrzeby i kliknij **Wyślij zgłoszenie**.
4. Poczekaj na wiadomość do instytucji w skrzynce. Gdy się pojawi, licznik się zatrzyma.
5. Otwórz wiadomość i kliknij link do sprawy. Strona instytucji otworzy się w tym samym okienku. Kliknij **Przyjmuję**,
   a potem **Zamknij ze zdjęciem „po”**. Przycisk **To nie nasze** przekazuje sprawę odbiorcy zapasowemu.

Odbiorcę zapasowego wybiera dwucyfrowy kod TERYT województwa zdarzenia. W `config/institutions.yaml` jest 16 odbiorców demonstracyjnych, a wiadomości trafiają do Mailpita. Przy braku kodu, braku odbiorcy, nieudanej wysyłce lub odesłaniu sprawy przez odbiorcę zapasowego zgłoszenie pozostaje w statusie `NEEDS_REVIEW`.
6. W telefonie, w sekcji **Moje zgłoszenia**, status zmienia się kolejno: Przekazane → Przyjęte przez służbę →
   Załatwione.

Demo działa w przeglądarce na komputerze z Dockerem. Port makiety jest przypięty do localhost.

Przed wysłaniem wybierz **Zmień zdjęcie**, aby zastąpić zdjęcie z zachowaniem wybranego miejsca. Współrzędne są zapisywane zawsze. Wybór miejsca przez wyszukiwarkę adresów zapisuje również zwrócony adres, widoczny w podglądzie, szczegółach, na stronie służby i w wiadomości. Pinezka na mapie lub GPS ze zdjęcia dostarczają współrzędne.

Służba może wybrać **Anuluj**, wpisać powód i kliknąć **Wyślij odpowiedź**, aby anulować całe zgłoszenie. Mieszkaniec widzi w **Moich zgłoszeniach** aktualny status, oś czasu z datami i godzinami zmian oraz powód anulowania.

W otwartej sprawie służba może wybrać **Zmień kategorię**, sprawdzić właściwego odbiorcę i podać uzasadnienie. Jeśli odbiorca się zmieni, system przekazuje mu sprawę. W **Moich zgłoszeniach** można sortować po dacie, kategorii, statusie i urzędzie oraz zaznaczyć po kilka kategorii, statusów i urzędów w filtrach.

Oba punkty przesyłania zdjęć obsługują JPEG i PNG. Domyślne limity backendu to 20 MB na przesłany plik, 12 000 pikseli na bok i 50 megapikseli. Aplikacja mieszkańca przed wysłaniem konwertuje wybrane zdjęcie do JPEG, więc serwer sprawdza przesłaną wersję. Służba może zrobić zdjęcie „po” aparatem albo wybrać plik.

## 6. Testy automatyczne (jak w CI)

GitHub Actions uruchamia testy backendu i sprawdza TypeScript przy pushu na main i przy pull requestach.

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
docker compose -f compose.yaml -f compose.ai.yaml -f e2e/compose.yaml down      # zachowuje dane i modele
docker compose -f compose.yaml -f compose.ai.yaml -f e2e/compose.yaml down -v   # usuwa bazę, logi i modele
```

Zdjęcia zgłoszeń leżą w `data/photos`, a klucze makiety w `mobywatel/serwer-guis/dane/klucze`. Oba katalogi są poza Gitem.

Projekt Compose nazywa się `mobywatel-incident-reporting`, więc tak zaczynają się nazwy zasobów w Dockerze:
kontenery `mobywatel-incident-reporting-<usługa>-1` (np. `-backend-1`, `-ollama-1`), obrazy `mobywatel-incident-reporting-backend`
i `mobywatel-incident-reporting-mobywatel-mock-app`, sieć `mobywatel-incident-reporting_default` oraz wolumeny
`mobywatel-incident-reporting_postgres`, `_logs`, `_ollama-hardware` i `mobywatel-incident-reporting_ollama` (modele).

## 8. Pomiar wydajności

Katalog `perf` zawiera test obciążenia na działającym stosie: pełną drogę zgłoszenia (token DPoP, API, AI, rejestry,
reguły, e-mail), z każdym zgłoszeniem od innego pseudonimu i pomiarem karty przez `nvidia-smi` co 0,5 s.

```powershell
.\perf\run.ps1 -Label 9b-200 -N 200          # 200 zgłoszeń naraz
.\perf\run.ps1 -Label 9b-single -N 10 -Sequential
.\perf\run-all.ps1                           # cały zestaw: 9B, 4B i CPU (ok. 10 minut)
```

`START-TESTY.bat` uruchamia `run-all.ps1` podwójnym kliknięciem. Wyniki (`*.json`, moc karty `*-gpu.csv`, czasy AI
z logów `*-app.log`) trafiają do `perf/results`. Skrypt `run-all.ps1` na czas pomiaru przełącza model na 4B
(`perf/compose.4b.yaml`) i Ollamę na CPU, a na końcu przywraca stos GPU z automatycznym wyborem modelu.

Wyniki pomiarów z 10 grudnia 2026 r. (RTX 4080 SUPER: Qwen 3.5 9B i 4B, procesor, zużycie energii) są w [perf/RESULTS_PL.md](perf/RESULTS_PL.md).

## 9. Wdrożenie produkcyjne

Repozytorium działa jako prototyp na lokalnym komputerze. Przed prawdziwym wdrożeniem:

- **Keycloak**: zamiast `start-dev` uruchomić `start`, włączyć HTTPS, ustawić prawdziwy publiczny `KC_HOSTNAME`
  i osobną bazę. `MOBYWATEL_JWKS_URL` ma wskazywać klucze prawdziwego mObywatela, a nie makiety.
- **HTTPS**: przed API, Keycloakiem i stronami spraw postawić reverse proxy z TLS. Baza, Ollama i inne porty
  wewnętrzne zostają zamknięte dla sieci, tak jak teraz.
- **Sekrety**: wygenerować nowe `DB_PASSWORD`, `KEYCLOAK_ADMIN_PASSWORD`, `USER_ID_PEPPER` i `DELEGATION_LINK_SECRET`
  i trzymać je w magazynie sekretów, nie w pliku. Ustawić `API_DOCS_ENABLED=false`.
- **Integracje**: podłączyć prawdziwe e-Doręczenia i mObywatela. `MAIL_REDIRECT_TO` usunąć dopiero wtedy, gdy
  wiadomości mają trafiać do prawdziwych instytucji. Usunąć makiety, Mailpit i stronę pokazu (`e2e/compose.yaml`).
- **Kopie zapasowe**: bazy PostgreSQL i katalogu ze zdjęciami, ze sprawdzonym odtwarzaniem.
- **Dane osobowe (RODO)**: ustalić, jak długo przechowujemy zgłoszenia i zdjęcia, czy zamazujemy twarze i tablice
  rejestracyjne, oraz przeprowadzić ocenę skutków dla ochrony danych (DPIA).
- **Utrzymanie**: zbieranie logów i metryk, alerty dla API, Keycloaka i Ollamy oraz drugi komputer z GPU, jeśli usługa
  ma działać mimo awarii.
- **Przed startem**: test penetracyjny, audyt dostępności ekranów (WCAG) i test obciążenia na docelowym sprzęcie (`perf`).

Podatności zgłaszaj zgodnie z [SECURITY.md](SECURITY.md).

## Rozwiązywanie problemów

| Objaw                                                                  | Przyczyna i rozwiązanie                                                                                                                                                                                                                           |
|------------------------------------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `category` puste, `reason` `CLASSIFICATION_UNCERTAIN`                      | AI zwróciło niejednoznaczny wynik albo wystąpił błąd. W logach `backend` jest `AI did not answer within` albo `AI classification failed`. Sprawdź, czy model jest na liście `localhost:11435/api/tags`. Na CPU zwiększ `AI_TIMEOUT`. Potem odtwórz `backend` (rozdział 3). |
| status `REJECTED`, `reason` `NO_PROBLEM_VISIBLE`                       | Obie oceny wskazały z wysoką pewnością, że zdjęcie jest wyraźnie niezwiązane ze zgłoszeniem.                                                                                                                                                                                |
| `reason` `FALLBACK_REGISTRY_UNAVAILABLE`                               | Rejestry publiczne nie odpowiedziały (brak internetu albo awaria usługi). Jeśli region jest znany, sprawa trafia do jego odbiorcy zapasowego. W przeciwnym razie czeka na weryfikację.                                                                                                                              |
| zgłoszenie odrzucone z 502 „Serwer autoryzacji…”                       | Keycloak nie wydał tokenu. Albo jeszcze startuje, albo nie pobrał klucza makiety z `MOBYWATEL_JWKS_URL` pod adresem `http://mobywatel-mock-backend:3000/jwks.json` w sieci Compose. Sprawdź `logs keycloak mobywatel-mock-backend`.                                                                       |
| zgłoszenie odrzucone z 502 „API zgłoszeń nie odpowiada”                | Backend jeszcze startuje albo padł. Sprawdź `logs backend`.                                                                                                                                                                                           |
| zgłoszenie odrzucone z 429                                             | Limit zgłoszeń: makieta przyjmuje 30 na minutę z jednego adresu, backend `REPORTS_PER_USER_LIMIT` na użytkownika (`.env`).                                                                                                                       |
| `backend` nie startuje, w logach `USER_ID_PEPPER must be set…`             | Brak sekretu albo jest krótszy niż 32 znaki (rozdział 1).                                                                                                                                                                                         |
| `backend` nie łączy się z bazą po zmianie `DB_PASSWORD`                    | Postgres ma konto z pierwszego startu. `down -v` usuwa bazę razem z danymi.                                                                                                                                                                       |
| `compose up` przerywa się na `MAIL_REDIRECT_TO`                        | Zmienna jest pusta w `.env`. Ustaw dowolny adres, np. `skrzynka-testowa@localhost`.                                                                                                                                                               |
| `could not select device driver "nvidia"` lub brak `libnvidia-ml.so.1` | Docker nie udostępnia GPU kontenerowi. Na Windows sprawdź sterownik NVIDIA, silnik WSL 2 i uruchom skrypt z rozdziału 2. Jeśli CUDA nadal jest niedostępna, stos może działać na CPU. |
| port zajęty przy `up`                                                  | Inna usługa używa jednego z portów z listy wymagań. Zatrzymaj ją albo zmień mapowanie portów w plikach Compose.                                                                                                                                   |

## Licencja

Wszelkie prawa zastrzeżone. Zasady korzystania z oryginalnych materiałów projektu znajdują się w pliku [LICENSE](LICENSE).

## Autorzy

- Owidiusz Zieliński ([OwidiuszZielinski](https://github.com/OwidiuszZielinski))
- Michał Rusek ([Vyroxes](https://github.com/Vyroxes))
- Kacper Kwiatek ([vitalyi11](https://github.com/vitalyi11))
- Aleksandra Tworek ([abelxoo](https://github.com/abelxoo))
