# Test obciążenia na żywym stosie z pomiarem karty (nvidia-smi co 0,5 s).
# Przykład: .\perf\run.ps1 -Label 9b-200 -N 200
param(
    [Parameter(Mandatory)][string]$Label,
    [int]$N = 10,
    [int]$Concurrency = 0,
    [switch]$Sequential,
    [switch]$Cpu,
    [switch]$Force4B
)
$ErrorActionPreference = 'Stop'
$repo = Split-Path -Parent $PSScriptRoot
Set-Location $repo
$files = @('-f', 'compose.yaml', '-f', 'compose.ai.yaml')
if ($Cpu) { $files += @('-f', 'compose.ai.cpu.yaml') }
$files += @('-f', 'e2e/compose.yaml')
if ($Force4B) { $files += @('-f', 'perf/compose.4b.yaml') }
$results = Join-Path $repo 'perf\results'
New-Item -ItemType Directory -Force $results | Out-Null

$app = docker compose @files ps -q backend
if (!$app) { throw 'Kontener backend nie działa. Uruchom stos.' }
$network = docker inspect -f '{{range $k, $v := .NetworkSettings.Networks}}{{$k}}{{end}}' $app

$gpuCsv = Join-Path $results "$Label-gpu.csv"
$smi = $null
if (!$Cpu -and (Get-Command nvidia-smi -ErrorAction SilentlyContinue)) {
    $smi = Start-Process nvidia-smi -ArgumentList '--query-gpu=timestamp,power.draw,utilization.gpu,memory.used,memory.total --format=csv,noheader,nounits -lms 500' `
        -RedirectStandardOutput $gpuCsv -NoNewWindow -PassThru
}
$since = (Get-Date).ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ssZ')
$runArgs = @('--n', $N, '--label', $Label)
if ($Concurrency -gt 0) { $runArgs += @('--concurrency', $Concurrency) }
if ($Sequential) { $runArgs += '--sequential' }
try {
    docker run --rm --network $network `
        -v "${repo}\perf:/perf" -v "${repo}\mobywatel\serwer-guis\dane\klucze:/keys:ro" `
        node:24-alpine node /perf/loadtest.mjs @runArgs
} finally {
    if ($smi) { Start-Sleep -Seconds 1; Stop-Process -Id $smi.Id -ErrorAction SilentlyContinue }
}
docker compose @files logs --no-log-prefix --since $since backend 2>&1 |
    Select-String -Pattern 'AI suggested|AI gave no suggestion|AI did not answer|routed in|Ollama' |
    ForEach-Object { $_.Line } | Set-Content -Encoding utf8 (Join-Path $results "$Label-app.log")
docker compose @files exec -T ollama ollama ps | Set-Content -Encoding utf8 (Join-Path $results "$Label-ollama-ps.txt")
Write-Host "Wyniki: perf\results\$Label.json, $Label-gpu.csv, $Label-app.log"
