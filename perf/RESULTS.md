🇵🇱 [Polish version](RESULTS_PL.md)

# Performance test results

Measured on 10 December 2026 with `run-all.ps1` against the live stack in Docker Desktop on Windows: API, Keycloak with
DPoP, Ollama, PostgreSQL and Mailpit. Each report takes the full path: DPoP token, intake, AI photo classification,
register lookups, routing rules and the email to the authority. All reports use the same photo (`wrak.jpg`) and the
coordinates of a forest in Kielce (50.856412, 20.596837), so the registers answer from cache; a new location adds
0.2–0.6 s. Reports per hour are counted from the first submission until the last report reaches `DELEGATED`.

Hardware: NVIDIA GeForce RTX 4080 SUPER 16 GB (driver 621.47, 320 W power limit), CUDA.

## Throughput and latency

| Configuration | Batch | Reports per hour | Correct | AI, one photo (median) | Photo to email |
|---|---|---|---|---|---|
| RTX 4080 SUPER, Qwen 3.5 9B (selected automatically) | 200 at once | 3,881 | 200/200 | 0.97 s | 1.6 s |
| RTX 4080 SUPER, Qwen 3.5 9B | 40 at once | 3,477 | 40/40 | | |
| RTX 4080 SUPER, Qwen 3.5 4B | 200 at once | 6,413 | 200/200 | 0.62 s | 1.1 s |
| RTX 4080 SUPER, Qwen 3.5 4B | 40 at once | 5,090 | 40/40 | | |
| CPU only, no GPU, Qwen 3.5 4B | 8 at once | 738 | 8/8 | 4.7 s | 5.3 s |

"AI, one photo" and "Photo to email" were measured on 10 reports sent one after another (CPU: 3), after the model had
loaded. With 4 reports processed in parallel (the application's worker pool), classification takes 3.6 s on average
(9B) and 2.1 s (4B). API intake: 200 requests in 1.4 s (95% under 1.31 s); with 40 at once, 95% under 0.37 s. GPU
memory: 8.4 GB (9B) and 5.9 GB (4B) out of 16 GB.

## GPU energy use

| Configuration | Average power during the batch | Energy per report |
|---|---|---|
| RTX 4080 SUPER, Qwen 3.5 9B, 200 at once | 197.9 W for 185.5 s | 0.051 Wh |
| RTX 4080 SUPER, Qwen 3.5 4B, 200 at once | 167.5 W for 112.3 s | 0.026 Wh |
| Idle GPU, model loaded | 21.5 W | — |

GPU power is read with `nvidia-smi` every 0.5 s. Only the GPU is measured; CPU, memory and power supply are not included.
Energy use on the CPU-only setup was not measured.

## Comparison with the earlier version

Measured on 26 November 2026 on an RTX 3070 Ti 8 GB with an earlier version of the application that used two models
(qwen2.5vl:3b and Bielik 4.5B), which did not fit in GPU memory together: 1,093 reports per hour (200 at once),
classification 8–10 s, photo to email about 9 s, 0.138 Wh per report.

## How to repeat

```powershell
.\perf\run-all.ps1          # or double-click START-TESTY.bat; about 10 minutes
```

Results go to `perf/results` (not tracked by Git). See the [README](../README.md#performance-tests) for details.
