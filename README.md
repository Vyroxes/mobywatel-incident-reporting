[![CI status on main](https://github.com/vyroxes/mobywatel-incident-reporting/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/vyroxes/mobywatel-incident-reporting/actions/workflows/ci.yml)

🇵🇱 [Polish version](README_PL.md)

# Incident Reporting for mObywatel

🏆 **3rd place at Hack4Green Świętokrzyskie, Kielce · 2 December 2026** · Team **NullPointerException**

This prototype lets residents report environmental incidents and road damage from a mock mObywatel app. A resident submits a photo and location. The backend uses local AI to classify the incident, checks public registers to identify the responsible authority, and routes the report. The authority can accept the case, return it for reassignment, or close it with an after photo. The resident tracks the outcome in the app.

## How it works

The Expo web app sends reports through the mock mObywatel backend. The mock obtains an OAuth token from Keycloak using `private_key_jwt` and DPoP, then calls the Spring Boot reports API. PostgreSQL stores the report and its status. Ollama runs Qwen 3.5 locally to classify the photo and generate a Polish summary. The backend selects 4B or 9B based on GPU memory. The reports API uses parcel, forest, protected-area, and road data to select the authority. Mailpit captures email and simulated e-delivery messages with signed case links.

All demo services run on one computer. Published ports are bound to `127.0.0.1`. Initial image, dependency, and model downloads need internet access. Live register lookups, address search, and maps also use external services.

## Requirements

- Docker Desktop in Linux container mode, or Docker Engine with Docker Compose v2.
- About 15 GB of free disk space, including roughly 3.3 GB for the AI model, and around 16 GB of RAM for Docker.
- Free host ports `1025`, `3000`, `5433`, `8025`, `8090`, `8097`, `8098`, `8181`, and `11435`.
- JDK 25 and Node.js 24 if running the development checks outside Docker.

## Configure and start

1. From the repository root, copy `.env.example` to `.env`. Set `DB_USERNAME`, `DB_PASSWORD`, `KEYCLOAK_ADMIN_USERNAME`, and `KEYCLOAK_ADMIN_PASSWORD`. Generate separate random values of at least 32 characters for `USER_ID_PEPPER` and `DELEGATION_LINK_SECRET`. Keep `MAIL_REDIRECT_TO` populated. For CPU inference, set `AI_TIMEOUT=300s`.
2. Build the stack and pull the model. The commands below use the CPU configuration. For an NVIDIA GPU configured for Docker, omit `-f compose.ai.cpu.yaml` consistently.

   ```sh
   docker compose -f compose.yaml -f compose.ai.yaml -f compose.ai.cpu.yaml -f e2e/compose.yaml up -d --build
   docker compose -f compose.yaml -f compose.ai.yaml -f compose.ai.cpu.yaml -f e2e/compose.yaml exec -T ollama ollama pull qwen3.5:4b-q4_K_M
   ```

3. Wait for the [API health endpoint](http://localhost:8090/actuator/health) to report `UP` and for [Keycloak discovery](http://localhost:8181/realms/mobywatel-incident-reporting/.well-known/openid-configuration) to return its configuration. Check that [Ollama's model list](http://localhost:11435/api/tags) includes the model. Open the [demo dashboard](http://localhost:8098/e2e.html).

| Service | Local address |
| --- | --- |
| Demo dashboard | [localhost:8098/e2e.html](http://localhost:8098/e2e.html) |
| Reports API and Swagger UI | [localhost:8090/swagger-ui.html](http://localhost:8090/swagger-ui.html) |
| Mock mObywatel backend | `localhost:3000` |
| Mailpit inbox and SMTP | [localhost:8025](http://localhost:8025), `localhost:1025` |
| Keycloak | [localhost:8181](http://localhost:8181) |
| PostgreSQL | `localhost:5433` |
| Ollama | `localhost:11435` |

The dashboard uses port `8097` for the inbox and the authority's case page in the same panel. The mObywatel app mock (`mobywatel-mock-app`, an Expo web build) has no port of its own and is served through the dashboard. Compose service names: `demo`, `backend`, `mobywatel-mock-backend`, `mobywatel-mock-app`, `mailpit`, `keycloak`, `postgres` and `ollama`.

### Generate the local environment file

Run one of the following from the repository root on a fresh checkout. These commands create or replace `.env`. For an existing installation, edit the existing file to preserve its credentials and signing secret.

```powershell
$secret = { [guid]::NewGuid().ToString("N") + [guid]::NewGuid().ToString("N") }
$lines = (Get-Content .env.example) `
  -replace '^DB_USERNAME=$', 'DB_USERNAME=reports' `
  -replace '^DB_PASSWORD=$', "DB_PASSWORD=$(& $secret)" `
  -replace '^KEYCLOAK_ADMIN_USERNAME=$', 'KEYCLOAK_ADMIN_USERNAME=admin' `
  -replace '^KEYCLOAK_ADMIN_PASSWORD=$', "KEYCLOAK_ADMIN_PASSWORD=$(& $secret)" `
  -replace '^USER_ID_PEPPER=$', "USER_ID_PEPPER=$(& $secret)" `
  -replace '^DELEGATION_LINK_SECRET=$', "DELEGATION_LINK_SECRET=$(& $secret)"
# Write UTF-8 without a BOM, including on Windows PowerShell 5.1.
[IO.File]::WriteAllLines("$PWD\.env", $lines)
```

**Bash**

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

`DELEGATION_LINK_TTL` defaults to `7d`. Each signed authority link expires seven days after its delegation is created unless you change this setting. An existing PostgreSQL volume keeps the account created at initialization. Update that account in PostgreSQL if you change its credentials.

### Ollama on Windows and NVIDIA

On Windows, you can start Ollama and download the model with `.\scripts\start-ollama.ps1`. It tries CUDA first, can attempt a WSL repair, and falls back to CPU when CUDA remains unavailable. Pass `-SkipWslRepair` to skip WSL changes or `-SkipModelPull` to skip model downloads. Use an NVIDIA driver with Docker Desktop's WSL 2 engine for CUDA. Use the same CPU or GPU Compose configuration when starting the rest of the stack. On CPU, set `AI_TIMEOUT=300s`. Docker Model Runner is unnecessary because the stack runs its own Ollama container.

On Linux, GPU mode requires the NVIDIA Container Toolkit. Use the CPU overlay on macOS and on machines without a GPU available to Docker. If port `11435` is already occupied by another Ollama instance, free it before starting the stack. Use `docker info --format '{{.MemTotal}}'` to check the RAM available inside Docker. A longer timeout cannot compensate for insufficient memory.

The GPU stack prefers `qwen3.5:9b-q4_K_M` when at least 8 GiB of VRAM was free when Ollama started and the model fits entirely on the GPU. Pull it with the same Compose command as the 4B model, replacing the tag. The Windows script pulls it automatically when eligible. The 4B model is used on smaller GPUs, on CPU, and when 9B is unavailable.

Uncertain results, invalid responses and possible false alarms go to manual review. The report stays in `NEEDS_REVIEW` and a known region’s demo fallback recipient receives it for triage. A first-pass result of `NONE` with confidence of at least 0.95 triggers a second check. Automatic rejection requires that check to confirm the photo is clearly unrelated with a `NONE` score of at least 0.99. The second check treats outdoor or potentially relevant scenes as uncertain.

### AMD on Windows with Ollama on the host

Install and run Ollama directly on Windows. Use ROCm on Radeon cards listed in the [Ollama hardware support guide](https://docs.ollama.com/gpu). On Windows, Ollama runs Radeon RX 9000 cards (for example the RX 9070 XT) through Vulkan; on Linux it uses ROCm 7. For experimental Vulkan, quit Ollama first and set `$env:OLLAMA_VULKAN = '1'` in the same PowerShell window that starts the server. Keep that window open.

```powershell
$env:OLLAMA_NO_CLOUD = '1'
ollama serve
```

Open another terminal at the repository root. Pull the model there, using the same developer account that runs Ollama. The default is 4B. To use 9B, pull `qwen3.5:9b-q4_K_M` instead and add `OLLAMA_MODEL=qwen3.5:9b-q4_K_M` to the project's `.env`.

```powershell
ollama pull qwen3.5:4b-q4_K_M
docker compose -f compose.yaml -f e2e/compose.yaml -f compose.ai.host.yaml up -d --build
```

The backend connects to `http://host.docker.internal:11434`. Use the host overlay in place of both container Ollama overlays. If changing an existing demo to host mode, stop its Ollama container first. After submitting a photo, run `ollama ps` on Windows and check for `100% GPU` in the `PROCESSOR` column. Model selection is manual in this mode. If Docker cannot connect, check Windows firewall rules and Ollama's listening address. Keep the Ollama API reachable only from the local machine and Docker, since it has no local authentication.

### Verify startup and rebuild the backend

You can poll both endpoints with PowerShell or Bash:

```powershell
foreach ($url in "http://localhost:8090/actuator/health", "http://localhost:8181/realms/mobywatel-incident-reporting/.well-known/openid-configuration") {
  $deadline = (Get-Date).AddMinutes(5)
  do {
    $ok = try { Invoke-RestMethod $url -TimeoutSec 5 | Out-Null; $true } catch { $false }
    if (!$ok) {
      if ((Get-Date) -ge $deadline) { throw "$url is unavailable. Check the app and keycloak logs." }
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
      echo "$url is unavailable. Check the app and keycloak logs." >&2
      exit 1
    fi
    sleep 5
  done
done
```

To rebuild just the backend, use the same Compose files as at startup:

```sh
docker compose -f compose.yaml -f compose.ai.yaml -f compose.ai.cpu.yaml -f e2e/compose.yaml build backend
docker compose -f compose.yaml -f compose.ai.yaml -f compose.ai.cpu.yaml -f e2e/compose.yaml up -d --no-deps backend
```

If you change backend values in `.env`, recreate `backend` using the command in Troubleshooting. Recreate `keycloak` as well if you change its container configuration.


## Try a report in the browser

1. In the phone mockup, open **Services → Environmental incident → Report an incident**. If the interface is in Polish, use **Usługi → Naruszenie środowiskowe → Zgłoś naruszenie**.
2. Select a photo of a visible incident. If the photo has no GPS data, search for an address or enter coordinates, select the location, and confirm it. Review the photo and location, then submit.
3. Wait for the case message in Mailpit. CPU inference may take longer than GPU inference. Open the case link and select **Przyjmuję** (Accept). Then select **Zamknij ze zdjęciem „po”** (Close with an after photo), upload an image, and confirm with **Zamknij sprawę** (Close case).
4. Open **My reports** in the phone mockup and check that the case is resolved.

The resident can replace the photo before submission while keeping the selected location. Coordinates are always recorded. Choosing a location through address search also records the returned address, which appears in the preview, report details, authority page, and message. A map pin or photo GPS alone supplies coordinates.

The authority can choose **To nie nasze** (Not ours) to send the case to the regional fallback recipient, or **Anuluj** (Cancel), enter a reason, and select **Wyślij odpowiedź** (Send response) to cancel the whole report. In **My reports**, the resident sees the current status, the timestamped status timeline, and the cancellation reason when applicable.

Fallback routing uses the incident’s two-digit voivodeship TERYT code. The local demo defines 16 test recipients in `config/institutions.yaml` and redirects their messages to Mailpit. The report stays in `NEEDS_REVIEW` when the region is unknown, the fallback recipient is missing or unavailable, or the recipient returns the case.

For an open case, the authority can select **Zmień kategorię** (Change category), preview the responsible authority and submit a reason. If the recipient changes, the system forwards the case. **My reports** supports sorting by date, category, status or authority, and selecting multiple categories, statuses or authorities as filters.

Both photo upload endpoints accept JPEG and PNG. By default, the backend accepts up to 20 MB per uploaded file, 12,000 pixels per side and 50 megapixels. The resident app converts the selected image to JPEG before upload, so the server checks the uploaded version. The authority can take an after photo with the camera or select a file.

## End-to-end API test

Use a JPEG or PNG showing a visible problem, such as dumped waste or a pothole. Set the test coordinates to the incident location when checking the routing decision. The sample coordinates below point to central Kielce. Use the same image as the after photo if you only want to test the workflow.

A successful classification and routing run reaches `DELEGATED` with a category and a decision other than `CLASSIFICATION_UNCERTAIN`. It produces a message in Mailpit. After accepting and closing the case, the report reaches `RESOLVED` with `hasAfterPhoto=true`.

**PowerShell**

```powershell
$photo = "C:\path\to\incident.jpg"       # photo showing a visible incident
$afterPhoto = $photo                     # after photo for closing the case
$lat = 50.8703; $lon = 20.6275           # central Kielce
$mobywatel = "http://localhost:3000"; $mailpit = "http://localhost:8025"; $api = "http://localhost:8090"

# 1. Submit through the mock mObywatel backend using a new reporter key.
$headers = @{ "X-Reporter-Key" = "e2e-" + [guid]::NewGuid().ToString("N") }
$body = @{
  zdjecie     = [Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path $photo)))
  lokalizacja = @{ latitude = $lat; longitude = $lon }
} | ConvertTo-Json -Depth 3
$report = Invoke-RestMethod -Method Post "$mobywatel/api/zgloszenia" -Headers $headers -ContentType "application/json" -Body $body

# 2. Wait for classification and routing.
$deadline = (Get-Date).AddMinutes(10)
do {
  Start-Sleep -Seconds 3
  $details = Invoke-RestMethod "$mobywatel/api/zgloszenia/$($report.id)" -Headers $headers
} while ($details.status -in "RECEIVED", "PROCESSING" -and (Get-Date) -lt $deadline)
$details | Select-Object number, status, category | Format-List
$details.decision | Select-Object outcome, reason | Format-List
$details.delegations | Select-Object institutionName, channel, status | Format-List

# 3. Find the case link in Mailpit.
if ($details.status -ne 'DELEGATED') { throw "Expected DELEGATED, got $($details.status) ($($details.decision.reason))." }
$mailDeadline = (Get-Date).AddSeconds(60)
do {
  $mail = (Invoke-RestMethod "$mailpit/api/v1/search?query=$($details.number)" -TimeoutSec 5).messages | Select-Object -First 1
  if (!$mail) { Start-Sleep -Seconds 2 }
} until ($mail -or (Get-Date) -ge $mailDeadline)
if (!$mail) { throw "No Mailpit message for $($details.number)." }
$text = (Invoke-RestMethod "$mailpit/api/v1/message/$($mail.ID)").Text
$token = [regex]::Match($text, 'token=([A-Za-z0-9._-]+)').Groups[1].Value
if (!$token) { throw 'No case link in the message.' }

# 4. Accept and close the case with an after photo.
(Invoke-RestMethod -Method Post "$api/api/delegations/$token/accept").status
curl.exe --fail --silent --show-error -X POST "$api/api/delegations/$token/close" -F "file=@$afterPhoto"
if ($LASTEXITCODE -ne 0) { throw 'Could not close the case.' }
$final = Invoke-RestMethod "$mobywatel/api/zgloszenia/$($report.id)" -Headers $headers
if ($final.status -ne 'RESOLVED' -or !$final.hasAfterPhoto) { throw 'Report did not reach RESOLVED with an after photo.' }
$final | Select-Object status, hasAfterPhoto
```

**Bash**

```bash
PHOTO=/path/to/incident.jpg      # photo showing a visible incident
AFTER_PHOTO=$PHOTO               # after photo for closing the case
LAT=50.8703; LON=20.6275         # central Kielce
MOBYWATEL=http://localhost:3000; MAILPIT=http://localhost:8025; API=http://localhost:8090
field() { grep -o "\"$1\":\"[^\"]*\"" | head -1 | cut -d'"' -f4; }

# 1. Submit through the mock mObywatel backend using a new reporter key.
KEY="e2e-$(date +%s)-$RANDOM$RANDOM"
BODY=$(mktemp)
{ printf '{"zdjecie":"'; base64 < "$PHOTO" | tr -d '\n'; printf '","lokalizacja":{"latitude":%s,"longitude":%s}}' "$LAT" "$LON"; } > "$BODY"
ID=$(curl -sf -X POST "$MOBYWATEL/api/zgloszenia" -H "X-Reporter-Key: $KEY" -H 'Content-Type: application/json' --data-binary @"$BODY" | field id)
rm -f "$BODY"; echo "id=$ID"   # an empty ID indicates a failed submission

# 2. Wait for classification and routing.
for _ in $(seq 200); do
  DETAILS=$(curl -sf "$MOBYWATEL/api/zgloszenia/$ID" -H "X-Reporter-Key: $KEY")
  STATUS=$(echo "$DETAILS" | field status)
  case "$STATUS" in RECEIVED|PROCESSING) sleep 3 ;; *) break ;; esac
done
NUMBER=$(echo "$DETAILS" | field number)
echo "$NUMBER status=$STATUS category=$(echo "$DETAILS" | field category) reason=$(echo "$DETAILS" | field reason)"
echo "$DETAILS" | grep -o '"institutionName":"[^"]*"\|"channel":"[^"]*"'

# 3. Find the case link in Mailpit.
if [ "$STATUS" != DELEGATED ]; then echo "Expected DELEGATED, got $STATUS." >&2; exit 1; fi
for _ in $(seq 30); do
  MAIL_ID=$(curl -sf --max-time 5 "$MAILPIT/api/v1/search?query=$NUMBER" | field ID)
  [ -n "$MAIL_ID" ] && break
  sleep 2
done
if [ -z "$MAIL_ID" ]; then echo "No Mailpit message for $NUMBER." >&2; exit 1; fi
TOKEN=$(curl -s "$MAILPIT/api/v1/message/$MAIL_ID" | grep -o 'token=[A-Za-z0-9._-]*' | head -1 | cut -d= -f2)
if [ -z "$TOKEN" ]; then echo 'No case link in the message.' >&2; exit 1; fi

# 4. Accept and close the case with an after photo.
curl -sf -X POST "$API/api/delegations/$TOKEN/accept" >/dev/null || exit 1
curl -sf -X POST "$API/api/delegations/$TOKEN/close" -F "file=@$AFTER_PHOTO" >/dev/null || exit 1
FINAL=$(curl -sf "$MOBYWATEL/api/zgloszenia/$ID" -H "X-Reporter-Key: $KEY") || exit 1
[ "$(echo "$FINAL" | field status)" = RESOLVED ] || exit 1
echo "$FINAL" | grep -o '"hasAfterPhoto":true' || exit 1
echo 'status=RESOLVED'
```

## Development checks

GitHub Actions runs the backend tests and TypeScript checks on pushes to main and on pull requests.

```sh
./mvnw verify
cd mobywatel/app
npm ci
npx tsc --noEmit
```

On Windows, run `.\mvnw.cmd verify` for the backend. The backend integration tests use PostgreSQL through Testcontainers and are skipped if Docker is unavailable. They replace AI, public register, and mail dependencies with test doubles. The browser and API smoke tests above exercise the running demo.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| Empty category or `CLASSIFICATION_UNCERTAIN` | Check that the model appears at `localhost:11435/api/tags`. Inspect the `backend` logs for an Ollama error or timeout. On CPU, set `AI_TIMEOUT=300s` and recreate `backend`. |
| `REJECTED` with `NO_PROBLEM_VISIBLE` | Both checks found the image clearly unrelated to an incident. |
| `FALLBACK_REGISTRY_UNAVAILABLE` | Check connectivity to the public registers. The case uses its regional fallback when the region is known. Without a region it stays in manual review. |
| Report submission returns 502 | Wait for the startup checks, then inspect `backend`, `mobywatel-mock-backend`, and `keycloak` logs. |
| Report submission returns 429 | The mock and the reports API apply submission limits. Check `REPORTS_PER_USER_LIMIT` and `REPORTS_PER_USER_WINDOW` for the API limit. |
| Compose stops on `MAIL_REDIRECT_TO` | Set a local test address such as `skrzynka-testowa@localhost`. |
| Missing or short `USER_ID_PEPPER` | Set a random secret of at least 32 characters and recreate `backend`. |
| PostgreSQL rejects updated credentials | Update the account in the existing PostgreSQL database before restarting the app. |
| A host port is already in use | Check the port list and stop the process using the port. |
| Docker reports a missing NVIDIA driver | Include the CPU overlay or configure GPU support for Docker. |

```sh
docker compose -f compose.yaml -f compose.ai.yaml -f compose.ai.cpu.yaml -f e2e/compose.yaml logs -f backend mobywatel-mock-backend keycloak ollama
docker compose -f compose.yaml -f compose.ai.yaml -f compose.ai.cpu.yaml -f e2e/compose.yaml up -d --no-deps --force-recreate backend
```

## Stop the demo

```sh
docker compose -f compose.yaml -f compose.ai.yaml -f compose.ai.cpu.yaml -f e2e/compose.yaml down
```

A regular shutdown keeps the database, logs, and downloaded models. Adding `-v` removes the declared volumes, including the PostgreSQL data, logs, and Ollama models. Report photos in `data/photos` and mock backend keys in `mobywatel/serwer-guis/dane/klucze` are stored on the host.

The Compose project is named `mobywatel-incident-reporting`, so Docker resources use that prefix: containers
`mobywatel-incident-reporting-<service>-1` (for example `-backend-1` and `-ollama-1`), images `mobywatel-incident-reporting-backend`
and `mobywatel-incident-reporting-mobywatel-mock-app`, the network `mobywatel-incident-reporting_default`, and volumes
`mobywatel-incident-reporting_postgres`, `_logs`, `_ollama-hardware` and `mobywatel-incident-reporting_ollama` (models).

## Performance tests

The `perf` folder holds a load test for the running stack. It covers the full report path (DPoP token, API, AI, registers,
rules, email), sends each report from a different pseudonym, and samples the GPU with `nvidia-smi` every 0.5 s.

```powershell
.\perf\run.ps1 -Label 9b-200 -N 200          # 200 reports at once
.\perf\run.ps1 -Label 9b-single -N 10 -Sequential
.\perf\run-all.ps1                           # full set: 9B, 4B and CPU (about 10 minutes)
```

Double-click `START-TESTY.bat` to run `run-all.ps1`. Results (`*.json`, GPU power `*-gpu.csv`, AI timings from `*-app.log`)
go to `perf/results`. During the run, `run-all.ps1` switches the model to 4B (`perf/compose.4b.yaml`) and Ollama to CPU, then
restores the GPU stack with automatic model selection.

Results from 10 December 2026 (RTX 4080 SUPER with Qwen 3.5 9B and 4B, CPU only, energy use) are in [perf/RESULTS.md](perf/RESULTS.md).

## Production deployment

This repository runs as a local prototype. Before a real deployment:

- **Keycloak**: replace `start-dev` with `start`, enable HTTPS, set the real public `KC_HOSTNAME` and use a separate
  database. Point `MOBYWATEL_JWKS_URL` to the keys of the real mObywatel instead of the mock.
- **HTTPS**: put a reverse proxy with TLS in front of the API, Keycloak and the case pages. Keep the database, Ollama
  and other internal ports closed to the network, as they are now.
- **Secrets**: generate new values for `DB_PASSWORD`, `KEYCLOAK_ADMIN_PASSWORD`, `USER_ID_PEPPER` and
  `DELEGATION_LINK_SECRET` and keep them in a secrets store, not in a file. Set `API_DOCS_ENABLED=false`.
- **Integrations**: connect the real e-Doręczenia and mObywatel. Remove `MAIL_REDIRECT_TO` only when messages should
  reach the real institutions. Remove the mocks, Mailpit and the demo page (`e2e/compose.yaml`).
- **Backups**: back up the PostgreSQL database and the photo folder, and test restoring them.
- **Personal data (GDPR)**: set how long reports and photos are kept, decide whether faces and number plates are
  blurred, and carry out a data protection impact assessment (DPIA).
- **Operations**: collect logs and metrics, add alerts for the API, Keycloak and Ollama, and plan a second GPU machine
  if the service must stay up during a failure.
- **Before launch**: a penetration test, a WCAG accessibility audit of the screens and a load test on the target
  hardware (`perf`).

Report security issues as described in [SECURITY.md](SECURITY.md).

## License

All rights reserved. See [LICENSE](LICENSE) for the terms of use for the original project materials.

## Authors

- Owidiusz Zieliński ([OwidiuszZielinski](https://github.com/OwidiuszZielinski))
- Michał Rusek ([Vyroxes](https://github.com/Vyroxes))
- Kacper Kwiatek ([vitalyi11](https://github.com/vitalyi11))
- Aleksandra Tworek ([abelxoo](https://github.com/abelxoo))
