# Rezerwacja sal 


## Technologie

- Java 21, Spring Boot 4.2.1 (Web MVC, Data JPA, Validation)
- PostgreSQL 17, migracje Flyway
- JUnit, Mockito, MockMvc, Testcontainers
- Maven Wrapper (nie trzeba instalować Mavena)

## Uruchomienie

Wymagane jest JDK 21, a zmienna `JAVA_HOME` musi na nie wskazywać. Polecenia wykonuje się w katalogu `codepred`. Przykłady są dla PowerShell; w systemach Linux i macOS zamiast `.\mvnw.cmd` należy użyć `./mvnw`.

### Wariant 1: baza w Dockerze, bez konfiguracji

```powershell
.\mvnw.cmd spring-boot:test-run
```

Kontener PostgreSQL uruchamia się automatycznie. Dane znikają po zatrzymaniu aplikacji.

### Wariant 2: własny PostgreSQL

Dane są trwałe. Należy utworzyć pustą bazę `room_reservation` i podać hasło:

```powershell
$env:DB_PASSWORD = "<hasło>"
.\mvnw.cmd spring-boot:run
```

| Zmienna | Wartość domyślna |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/room_reservation` |
| `DB_USERNAME` | `postgres` |
| `DB_PASSWORD` | brak, trzeba ustawić |

Tabele tworzy Flyway przy starcie. Użytkownik bazy musi mieć prawo do utworzenia rozszerzenia `btree_gist` (właściciel bazy je ma).

API działa pod adresem `http://localhost:8080/api/reservations`.

## Testy

```powershell
.\mvnw.cmd test
```

Wymagany jest uruchomiony Docker, ponieważ testy integracyjne działają na prawdziwym PostgreSQL.

- `ReservationServiceTest` – testy jednostkowe serwisu (Mockito)
- `ReservationApiTest` – testy integracyjne od żądania HTTP do bazy, w tym wszystkie scenariusze wymagane w zadaniu

## Struktura

```
com.zad.codepred
├── controller   żądania HTTP, walidacja pól, kody odpowiedzi
├── service      reguły biznesowe i transakcje
├── repository   zapytania do bazy
├── entity       model danych
├── dto          format żądań i odpowiedzi
└── exception    wyjątki i ich zamiana na odpowiedzi API
```

Zależności idą w jedną stronę: `controller → service → repository`. Schemat bazy opisują migracje w `src/main/resources/db/migration`.

## API

| Metoda | Ścieżka | Działanie | Sukces | Błędy |
|---|---|---|---|---|
| POST | `/api/reservations` | utworzenie | 201 | 400, 409 |
| GET | `/api/reservations/{id}` | pobranie | 200 | 400, 404 |
| GET | `/api/reservations?roomName=` | lista, filtr opcjonalny | 200 | – |
| PATCH | `/api/reservations/{id}/cancel` | anulowanie | 200 | 400, 404 |

Gotowe żądania znajdują się w pliku [`codepred/requests.http`](codepred/requests.http).

Utworzenie rezerwacji:

```json
{
  "roomName": "Sala A",
  "reservedBy": "Jan Testowy",
  "startTime": "2027-01-15T10:00:00",
  "endTime": "2027-01-15T11:00:00"
}
```

Odpowiedź `201 Created`:

```json
{
  "id": 1,
  "roomName": "Sala A",
  "reservedBy": "Jan Testowy",
  "startTime": "2027-01-15T10:00:00",
  "endTime": "2027-01-15T11:00:00",
  "status": "ACTIVE"
}
```

Błędy mają wspólny format `ProblemDetail`. Konflikt terminów, `409 Conflict`:

```json
{
  "title": "Reservation conflict",
  "status": 409,
  "detail": "Room 'Sala A' is already reserved in this period"
}
```

Błędy walidacji, `400 Bad Request`, zawierają dodatkowo listę pól:

```json
{
  "title": "Validation failed",
  "status": 400,
  "detail": "Request contains invalid fields",
  "errors": {
    "roomName": "must not be blank"
  }
}
```

## Notatka

### Decyzje projektowe

- **Konflikt terminów sprawdzany w dwóch miejscach.** Serwis zwraca czytelny błąd w typowej sytuacji. Ograniczenie `EXCLUDE` w bazie chroni przed dwoma równoczesnymi żądaniami, które przeszły sprawdzenie w serwisie. W obu przypadkach API zwraca 409.
- **Przedziały stykające się nie kolidują.** Po rezerwacji 10:00–11:00 można zarezerwować 11:00–12:00.
- **Wielkość liter w nazwie sali nie ma znaczenia.** „Sala A” i „sala a” to ta sama sala.
- **Anulowanie przez `PATCH`, a nie `DELETE`.** Rekord zostaje w bazie, zmienia się tylko status. Ponowne anulowanie zwraca 200.
- **Brak tabeli sal.** Zadanie wymaga tylko nazwy, więc można podać salę, która nie istnieje.
- **`LocalDateTime` bez strefy czasowej.** Zakładam jedno biuro. Daty z przeszłości są dozwolone, bo zadanie ich nie wyklucza.
- **Testcontainers zamiast H2.** Testy korzystają z tej samej bazy co aplikacja, a H2 nie obsługuje `EXCLUDE`. Kosztem jest wymagany Docker.

### Co było najtrudniejsze

Równoczesne żądania. Samo sprawdzenie w Javie nie wystarcza, bo między sprawdzeniem a zapisem inne żądanie może zająć termin. Przy próbie z 10 jednoczesnymi żądaniami PostgreSQL zgłaszał nie tylko naruszenie ograniczenia, ale też zakleszczenia (deadlock), dlatego serwis obsługuje oba przypadki. Zapisywała się zawsze dokładnie jedna rezerwacja, ale wykrycie każdego zakleszczenia trwa około sekundy.

### Co poprawiłbym przy większej ilości czasu

- tabela sal i sprawdzanie, czy sala istnieje
- stronicowanie listy i filtr po dacie
- blokada na poziomie sali, aby uniknąć zakleszczeń przy wielu równoczesnych żądaniach
- automatyczny test równoczesnych żądań
- logowanie użytkowników i dokumentacja OpenAPI

## Wykorzystanie AI

Korzystałem z Claude Code. Na podstawie planu architektury narzędzie wygenerowało kod aplikacji(dto,repository, migrację V1,V2,testy,exception) plik `requests.http` oraz README. Posłużyło też do uruchomienia testów i ręcznego sprawdzenia API.
