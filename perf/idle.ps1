# Pobór karty w spoczynku (model załadowany, brak zgłoszeń), 60 s.
$results = Join-Path (Split-Path -Parent $PSScriptRoot) 'perf\results'
New-Item -ItemType Directory -Force $results | Out-Null
$p = Start-Process nvidia-smi -ArgumentList '--query-gpu=timestamp,power.draw,utilization.gpu,memory.used,memory.total --format=csv,noheader,nounits -lms 500' -RedirectStandardOutput (Join-Path $results 'idle-gpu.csv') -NoNewWindow -PassThru
Start-Sleep -Seconds 60; Stop-Process -Id $p.Id
nvidia-smi --query-gpu=name,driver_version,memory.total,power.limit --format=csv | Set-Content (Join-Path $results 'gpu-info.csv')
