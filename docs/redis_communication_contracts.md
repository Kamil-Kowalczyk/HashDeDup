# Kontrakty komunikacyjne Redis (Central Hub <-> Workery)

## 1. Zlecenie obliczenia skrótu (`TaskRequestDto`)

**Kierunek:** `Central Hub -> Redis -> Worker`  
**Opis:** Pojedyncze zadanie obliczenia funkcji skrótu dla wskazanego pliku z Shared Storage.

### Przykład JSON

```json
{
  "jobId": "550e8400-e29b-41d4-a716-446655440000",
  "algorithm": "SHA256",
  "taskId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
  "filePath": "job-550e8400-e29b-41d4-a716-446655440000/docs/raport.pdf"
}
```

### Opis pól

| Pole | Typ | Wymagane | Opis                                                                                     |
| :--- | :--- | :---: |:-----------------------------------------------------------------------------------------|
| `jobId` | `string` (UUID) | Tak | Identyfikator całego procesu. Służy do grupowania wyników po stronie Huba.               |
| `taskId` | `string` (UUID) | Tak | Unikalny identyfikator pojedynczego zadania (konkretnego pliku w ramach danego `jobId`). |
| `algorithm` | `string` (Enum) | Tak | Algorytm funkcji skrótu do użycia. Dozwolone wartości: `MD5`, `SHA1`, `SHA256`.          |
| `filePath` | `string` | Tak | Ścieżka do pliku wewnątrz współdzielonego wolumenu.                                      |

---

## 2. Wynik obliczeń (`TaskResponseDto`)

**Kierunek:** `Worker -> Redis -> Central Hub`  
**Opis:** Odpowiedź workera po zakończeniu przetwarzania pojedynczego pliku. Zawiera wyliczony hash, informacje o workerze oraz metryki czasowe.

### Przykład JSON (sukces)

```json
{
  "jobId": "550e8400-e29b-41d4-a716-446655440000",
  "taskId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
  "status": "SUCCESS",
  "workerInfo": {
    "workerId": "csharp-worker-01",
    "language": "CSHARP"
  },
  "result": {
    "filePath": "job-550e8400-e29b-41d4-a716-446655440000/docs/raport.pdf",
    "hash": "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
    "fileSizeBytes": 2048576
  },
  "metrics": {
    "startedAtMonotonicNs": 14500000,
    "finishedAtMonotonicNs": 16500000,
    "cpuTimeNs": 11200000
  },
  "errorMessage": null
}
```

### Przykład JSON (błąd przetwarzania)

W przypadku błędu (np. brak pliku na dysku, nieobsługiwany algorytm) pole `status` przyjmuje wartość `ERROR`, sekcje `result` i `metrics` mogą mieć wartość `null`, a powód trafia do `errorMessage`.

```json
{
  "jobId": "550e8400-e29b-41d4-a716-446655440000",
  "taskId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
  "status": "ERROR",
  "workerInfo": {
    "workerId": "csharp-worker-01",
    "language": "CSHARP"
  },
  "result": null,
  "metrics": null,
  "errorMessage": "File not found: job-550e8400-e29b-41d4-a716-446655440000/docs/raport.pdf"
}
```

### Opis pól głównych

| Pole | Typ | Wymagane | Opis |
| :--- | :--- | :---: | :--- |
| `jobId` | `string` (UUID) | Tak | Przepisany identyfikator procesu z `TaskRequestDto`. |
| `taskId` | `string` (UUID) | Tak | Przepisany identyfikator zadania z `TaskRequestDto`. |
| `status` | `string` (Enum) | Tak | Status wykonania zadania: `SUCCESS` lub `ERROR`. |
| `workerInfo` | `object` | Tak | Metadane instancji workera, która przetworzyła zadanie. |
| `result` | `object` / `null` | Dla `SUCCESS` | Dane wynikowe obliczeń (hash i metadane pliku). `null` w przypadku błędu. |
| `metrics` | `object` / `null` | Dla `SUCCESS` | Surowe pomiary czasowe w nanosekundach. `null` w przypadku błędu. |
| `errorMessage` | `string` / `null` | Dla `ERROR` | Czytelny opis błędu. `null`, gdy `status` to `SUCCESS`. |

### Opis obiektu `workerInfo`

| Pole | Typ | Opis |
| :--- | :--- | :--- |
| `workerId` | `string` | Unikalna nazwa/identyfikator instancji kontenera (np. `csharp-worker-01`, `go-worker-01`). |
| `language` | `string` (Enum) | Język implementacji workera: `JAVA`, `CSHARP`, `GO`. |

### Opis obiektu `result`

| Pole | Typ | Opis                                                                                                                                           |
| :--- | :--- |:-----------------------------------------------------------------------------------------------------------------------------------------------|
| `filePath` | `string` | Względna ścieżka przetworzonego pliku (przepisana z zadania).                                                                                  |
| `hash` | `string` | Obliczona suma kontrolna w formacie szesnastkowym.                                                                                             |
| `fileSizeBytes` | `long` | Faktyczny rozmiar przetworzonego pliku w bajtach (używany do wyliczenia przepustowości w MB/s oraz zaoszczędzonego miejsca przy deduplikacji). |

### Opis obiektu `metrics`

| Pole | Typ | Opis                                                                                                                |
| :--- | :--- |:--------------------------------------------------------------------------------------------------------------------|
| `startedAtMonotonicNs` | `long` | Znacznik czasu z zegara monotonicznego w nanosekundach zarejestrowany w momencie rozpoczęcia przetwarzania zadania. |
| `finishedAtMonotonicNs` | `long` | Znacznik czasu z zegara monotonicznego w nanosekundach zarejestrowany w momencie zakończenia przetwarzania zadania. |
| `cpuTimeNs` | `long` | Czysty czas obliczeń funkcji skrótu w nanosekundach.                                                                |
