[CmdletBinding()]
param(
    [switch]$SkipWslRepair,
    [switch]$SkipModelPull
)

$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
$repo = Split-Path -Parent $PSScriptRoot
$gpuCompose = @('compose', '-f', (Join-Path $repo 'compose.yaml'), '-f', (Join-Path $repo 'compose.ai.yaml'))
$cpuCompose = $gpuCompose + @('-f', (Join-Path $repo 'compose.ai.cpu.yaml'))
$cudaPrerequisiteFailure = $false

function Start-Ollama {
    param([string[]]$Compose, [switch]$Cuda)

    $ErrorActionPreference = 'Continue'
    $startup = & docker @Compose up -d --pull missing ollama 2>&1
    $startupExitCode = $LASTEXITCODE
    $startup | Out-Host
    if ($startupExitCode -ne 0) {
        if ($Cuda -and ($startup -match 'nvidia|libcuda|gpu driver|capabilities:.*gpu')) {
            $script:cudaPrerequisiteFailure = $true
        }
        return $false
    }

    $container = & docker @Compose ps -q ollama
    if ($LASTEXITCODE -ne 0 -or !$container) { return $false }
    $startedAt = & docker inspect --format '{{.State.StartedAt}}' $container
    if ($LASTEXITCODE -ne 0 -or !$startedAt) { return $false }

    $deadline = (Get-Date).AddSeconds(60)
    do {
        & docker @Compose exec -T ollama ollama list 2>$null | Out-Null
        if ($LASTEXITCODE -eq 0) {
            if (!$Cuda) { return $true }
            $logs = & docker logs --since $startedAt $container 2>&1
            if ($logs -match 'inference compute.*library="?cuda\b') { return $true }
            if ($logs -match 'inference compute.*library="?cpu\b') {
                $script:cudaPrerequisiteFailure = $true
                return $false
            }
        }
        Start-Sleep -Seconds 2
    } while ((Get-Date) -lt $deadline)
    return $false
}

function Repair-Wsl {
    if ($SkipWslRepair -or $env:OS -ne 'Windows_NT' -or !(Get-Command wsl.exe -ErrorAction SilentlyContinue)) {
        return $false
    }

    $dockerEndpoint = $env:DOCKER_HOST
    if (!$dockerEndpoint) { $dockerEndpoint = & docker context inspect --format '{{.Endpoints.docker.Host}}' }
    if ($dockerEndpoint -notmatch '^npipe://') { return $false }

    $nvidia = Get-CimInstance Win32_VideoController -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -match 'NVIDIA' } | Select-Object -First 1
    if (!$nvidia -and !(Get-Command nvidia-smi.exe -ErrorAction SilentlyContinue)) { return $false }

    $ErrorActionPreference = 'Continue'
    & wsl.exe --version 2>$null | Out-Null
    if ($LASTEXITCODE -ne 0) {
        Write-Host 'Instalowanie WSL bez dodatkowej dystrybucji Linuksa.'
        & wsl.exe --install --no-distribution | Out-Host
    } else {
        Write-Host 'Aktualizowanie WSL do ponownej próby CUDA.'
        & wsl.exe --update | Out-Host
    }
    if ($LASTEXITCODE -ne 0) {
        Write-Warning 'Nie udało się przygotować WSL. Sprawdź uprawnienia administratora i ewentualny restart Windows.'
        return $false
    }

    if ($script:dockerKernel -notmatch 'WSL2') {
        Write-Warning 'Docker Desktop nie używa silnika WSL 2. Włącz go w ustawieniach Docker Desktop, odczekaj restart i uruchom skrypt ponownie.'
    }
    return $true
}

if (!(Get-Command docker -ErrorAction SilentlyContinue)) { throw 'Zainstaluj Docker z Compose i uruchom jego silnik.' }
$dockerInfo = & docker info --format '{{.KernelVersion}} {{.MemTotal}}'
if ($LASTEXITCODE -ne 0) { throw 'Silnik Dockera jest niedostępny. Uruchom Docker Desktop lub usługę Docker.' }
$dockerKernel, $dockerMemory = $dockerInfo -split ' ', 2
if ([long]$dockerMemory -lt 8GB) {
    Write-Warning ('Docker ma {0:N1} GiB RAM. Modele mogą się nie załadować, szczególnie na CPU.' -f ([long]$dockerMemory / 1GB))
}

Write-Host 'Sprawdzanie Ollamy w trybie NVIDIA CUDA.'
$cudaReady = Start-Ollama -Compose $gpuCompose -Cuda
if (!$cudaReady -and $cudaPrerequisiteFailure -and (Repair-Wsl)) {
    Write-Host 'Ponowna próba NVIDIA CUDA.'
    $cudaReady = Start-Ollama -Compose $gpuCompose -Cuda
}

$activeCompose = $gpuCompose
if ($cudaReady) {
    Write-Host 'Ollama wykryła CUDA. Tryb: CUDA.'
} else {
    Write-Warning 'Ollama nie wykryła działającej CUDA. Uruchamiam tryb CPU.'
    $activeCompose = $cpuCompose
    if (!(Start-Ollama -Compose $activeCompose)) { throw 'Ollama nie wystartowała również na CPU. Sprawdź port 11435 i logi kontenera.' }
    Write-Host 'Ollama działa. Tryb: CPU. W .env ustaw AI_TIMEOUT=300s.'
}

if (!$SkipModelPull) {
    & docker @activeCompose exec -T ollama ollama pull qwen3.5:4b-q4_K_M
    if ($LASTEXITCODE -ne 0) { throw 'Nie udało się pobrać modelu qwen3.5:4b-q4_K_M.' }
    $freeMib = & docker @activeCompose exec -T ollama cat /run/ollama-hardware/free-mib
    if ($cudaReady -and ($freeMib -match '^\d+$') -and [int]$freeMib -ge 8192) {
        & docker @activeCompose exec -T ollama ollama pull qwen3.5:9b-q4_K_M
        if ($LASTEXITCODE -ne 0) { Write-Warning 'Nie udało się pobrać 9B. Aplikacja użyje 4B.' }
    }
}
& docker @activeCompose exec -T ollama ollama list
if ($LASTEXITCODE -ne 0) { throw 'Nie udało się odczytać listy modeli Ollamy.' }
