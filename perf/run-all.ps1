# Pełny zestaw pomiarów do prezentacji: Qwen 3.5 9B i 4B na GPU (CUDA), potem 4B na CPU.
# Wyniki: perf\results. Postęp: perf\results\STATUS.txt
$ErrorActionPreference = 'Stop'
$repo = Split-Path -Parent $PSScriptRoot
Set-Location $repo
$results = Join-Path $repo 'perf\results'
New-Item -ItemType Directory -Force $results | Out-Null
Start-Transcript -Path (Join-Path $results 'run-all.log') -Append | Out-Null
function Status($text) { "$(Get-Date -Format 'HH:mm:ss') $text" | Tee-Object -FilePath (Join-Path $results 'STATUS.txt') -Append | Write-Host }
$gpu = @('-f', 'compose.yaml', '-f', 'compose.ai.yaml', '-f', 'e2e/compose.yaml')
$gpu4b = $gpu + @('-f', 'perf/compose.4b.yaml')
$cpu = @('-f', 'compose.yaml', '-f', 'compose.ai.yaml', '-f', 'compose.ai.cpu.yaml', '-f', 'e2e/compose.yaml')
$run = Join-Path $PSScriptRoot 'run.ps1'

function WaitApp {
    for ($i = 0; $i -lt 90; $i++) {
        try { Invoke-WebRequest -UseBasicParsing -TimeoutSec 3 http://localhost:8090/actuator/health | Out-Null; return } catch {
            try { $r = Invoke-WebRequest -UseBasicParsing -TimeoutSec 3 http://localhost:8090/swagger-ui.html; return } catch { Start-Sleep 2 } }
    }
    throw 'API nie wstało w 3 minuty'
}

try {
    Status 'START'
    docker version --format '{{.Server.Version}}' | Out-Null
    nvidia-smi --query-gpu=name,driver_version,memory.total,power.limit --format=csv | Set-Content (Join-Path $results 'gpu-info.csv')

    Status 'Stos GPU: build i start (może potrwać)'
    docker compose @gpu up -d --build
    Status 'Pobieranie modeli 4B i 9B (jeśli brak)'
    docker compose @gpu exec -T ollama ollama pull qwen3.5:4b-q4_K_M
    docker compose @gpu exec -T ollama ollama pull qwen3.5:9b-q4_K_M
    docker compose @gpu restart ollama
    Start-Sleep 10
    docker compose @gpu up -d --force-recreate --no-deps backend
    WaitApp; Start-Sleep 15

    # ---------- 9B ----------
    Status '9B: rozgrzewka'
    & $run -Label 9b-warmup -N 2 -Sequential
    Status '9B: pojedyncze zgłoszenia (10 po kolei)'
    & $run -Label 9b-single -N 10 -Sequential
    Status '9B: pobór w spoczynku (60 s)'
    & (Join-Path $PSScriptRoot 'idle.ps1'); Rename-Item -Force (Join-Path $results 'idle-gpu.csv') '9b-idle-gpu.csv'
    Status '9B: 40 naraz'
    & $run -Label 9b-40 -N 40
    Status '9B: 200 naraz'
    & $run -Label 9b-200 -N 200

    # ---------- 4B ----------
    Status '4B: przełączenie'
    docker compose @gpu exec -T ollama ollama stop qwen3.5:9b-q4_K_M
    docker compose @gpu4b up -d --force-recreate --no-deps backend
    WaitApp; Start-Sleep 15
    & $run -Label 4b-warmup -N 2 -Sequential -Force4B
    Status '4B: pojedyncze zgłoszenia (10 po kolei)'
    & $run -Label 4b-single -N 10 -Sequential -Force4B
    Status '4B: 40 naraz'
    & $run -Label 4b-40 -N 40 -Force4B
    Status '4B: 200 naraz'
    & $run -Label 4b-200 -N 200 -Force4B

    # ---------- CPU ----------
    Status 'CPU: przełączenie Ollamy na CPU'
    docker compose @cpu up -d --force-recreate ollama
    Start-Sleep 15
    docker compose @cpu up -d --force-recreate --no-deps backend
    WaitApp; Start-Sleep 15
    & $run -Label cpu-warmup -N 1 -Sequential -Cpu
    Status 'CPU: pojedyncze zgłoszenia (3 po kolei)'
    & $run -Label cpu-single -N 3 -Sequential -Cpu
    Status 'CPU: 8 naraz'
    & $run -Label cpu-8 -N 8 -Cpu
    Status 'GOTOWE (pomiary)'
} catch {
    Status "BŁĄD: $($_.Exception.Message)"
} finally {
    Status 'Przywracanie stosu GPU z automatycznym wyborem modelu'
    try {
        docker compose @gpu up -d --force-recreate ollama
        Start-Sleep 10
        docker compose @gpu up -d --force-recreate --no-deps backend
    } catch { Status "BŁĄD przy przywracaniu: $($_.Exception.Message)" }
    Status 'KONIEC'
    Stop-Transcript | Out-Null
}
