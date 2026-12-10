**🇬🇧 [English version](RESULTS.md)**

# Wyniki pomiarów wydajności

Pomiar z 10 grudnia 2026 r. skryptem `run-all.ps1` na żywym stosie w Docker Desktop (Windows): API, Keycloak z DPoP,
Ollama, PostgreSQL i Mailpit. Każde zgłoszenie przechodzi pełną drogę: token DPoP, przyjęcie, klasyfikacja zdjęcia przez
AI, rejestry, reguły i e-mail do instytucji. Wszystkie zgłoszenia używają tego samego zdjęcia (`wrak.jpg`) i współrzędnych
lasu w Kielcach (50.856412, 20.596837), więc rejestry odpowiadają z pamięci podręcznej; nowe miejsce dokłada 0,2–0,6 s.
Wynik na godzinę liczony jest od wysłania pierwszego zgłoszenia do chwili, gdy ostatnie ma status `DELEGATED`.

Sprzęt: NVIDIA GeForce RTX 4080 SUPER 16 GB (sterownik 621.47, limit mocy 320 W), CUDA.

## Przepustowość i czasy

| Konfiguracja | Seria | Zgłoszeń na godzinę | Poprawnie | AI, jedno zdjęcie (mediana) | Od zdjęcia do e-maila |
|---|---|---|---|---|---|
| RTX 4080 SUPER, Qwen 3.5 9B (wybór automatyczny) | 200 naraz | 3 881 | 200/200 | 0,97 s | 1,6 s |
| RTX 4080 SUPER, Qwen 3.5 9B | 40 naraz | 3 477 | 40/40 | | |
| RTX 4080 SUPER, Qwen 3.5 4B | 200 naraz | 6 413 | 200/200 | 0,62 s | 1,1 s |
| RTX 4080 SUPER, Qwen 3.5 4B | 40 naraz | 5 090 | 40/40 | | |
| Procesor, bez karty, Qwen 3.5 4B | 8 naraz | 738 | 8/8 | 4,7 s | 5,3 s |

„AI, jedno zdjęcie” i „Od zdjęcia do e-maila” zmierzono na 10 zgłoszeniach wysyłanych po kolei (procesor: 3), po
załadowaniu modelu. Przy 4 zgłoszeniach przetwarzanych równolegle (pula wątków aplikacji) klasyfikacja trwa średnio 3,6 s
(9B) i 2,1 s (4B). Przyjęcie zgłoszeń przez API: 200 żądań w 1,4 s (95% poniżej 1,31 s), przy 40 naraz 95% poniżej
0,37 s. Pamięć karty: 8,4 GB (9B) i 5,9 GB (4B) z 16 GB.

## Zużycie energii przez kartę

| Konfiguracja | Średnia moc w serii | Energia na zgłoszenie |
|---|---|---|
| RTX 4080 SUPER, Qwen 3.5 9B, 200 naraz | 197,9 W przez 185,5 s | 0,051 Wh |
| RTX 4080 SUPER, Qwen 3.5 4B, 200 naraz | 167,5 W przez 112,3 s | 0,026 Wh |
| Karta w spoczynku, model załadowany | 21,5 W | — |

Moc karty odczytywana przez `nvidia-smi` co 0,5 s. Mierzona jest sama karta; procesor, pamięć i zasilacz nie są
uwzględnione. Na procesorze zużycia nie mierzono.

## Porównanie z wcześniejszą wersją

Pomiar z 26 listopada 2026 r. na RTX 3070 Ti 8 GB, wcześniejsza wersja aplikacji z dwoma modelami (qwen2.5vl:3b
i Bielik 4.5B), które nie mieściły się razem w pamięci karty: 1 093 zgłoszenia na godzinę (200 naraz), klasyfikacja
8–10 s, od zdjęcia do e-maila ok. 9 s, 0,138 Wh na zgłoszenie.

## Jak powtórzyć

```powershell
.\perf\run-all.ps1          # albo dwuklik START-TESTY.bat; ok. 10 minut
```

Wyniki trafiają do `perf/results` (poza Gitem). Szczegóły w [README](../README_PL.md#8-pomiar-wydajności).
