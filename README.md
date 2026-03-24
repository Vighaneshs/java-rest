# restlearn

A Spring Boot REST API that converts pipe-delimited (`|`) flat files to CSV format, persisting an audit record of each conversion to an embedded H2 database.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Runtime | Java 17 |
| Framework | Spring Boot 4.0.4 (spring-boot-starter-webmvc) |
| Persistence | Spring Data JPA + H2 (file-backed) |
| Build | Maven (Maven Wrapper included) |
| Utilities | Lombok (annotation processing only, excluded from fat JAR) |

---

## Architecture

```
src/main/java/com/example/restlearn/
├── RestlearnApplication.java          # @SpringBootApplication entry point
├── Controller/
│   └── ConversionController.java      # REST endpoints
├── model/
│   └── ConversionRecord.java          # JPA entity — conversion audit log
├── repository/
│   └── ConversionRecordRepository.java # JpaRepository<ConversionRecord, Long>
└── service/
    ├── DataParser.java                # Parses pipe-delimited MultipartFile → List<String[]>
    └── CSVWriter.java                 # Renders List<String[]> → comma-delimited String
```

### Request / Processing Pipeline

```
Client
  │
  │  POST /convert  (multipart/form-data, field name: "file")
  ▼
ConversionController
  │
  ├─► DataParser.parse()
  │     └─ BufferedReader over MultipartFile.getInputStream()
  │        line.split("\\|")  →  String[]  per line
  │        returns List<String[]>
  │
  ├─► CSVWriter.csvString()
  │     └─ Stream: String.join(",", row)  joined by "\n"
  │        returns raw CSV String
  │
  ├─► ConversionRecordRepository.save()
  │     └─ Persists fileName, numberOfRows, status ("SUCCESS" | "FAILED")
  │
  └─► ResponseEntity<byte[]>
        Content-Disposition: attachment; filename="convertedCsv.csv"
        Content-Type: text/plain
        Body: CSV bytes (UTF-8)
```

---

## API Reference

### `POST /convert`

Converts an uploaded pipe-delimited file to CSV.

**Request**

| Parameter | Type | Required | Description |
|---|---|---|---|
| `file` | `multipart/form-data` | Yes | Pipe-delimited text file (max 10 MB) |

**Responses**

| Status | Condition | Body |
|---|---|---|
| `200 OK` | Conversion succeeded | CSV bytes; `Content-Disposition: attachment; filename="convertedCsv.csv"` |
| `400 Bad Request` | `file` param is null | empty |
| `500 Internal Server Error` | `CSVWriter` returns null | empty |

**Example — curl**

```bash
curl -X POST http://localhost:8080/convert \
  -F "file=@data.psv" \
  -o convertedCsv.csv
```

**Input file (`data.psv`)**

```
Alice|30|Engineer
Bob|25|Designer
```

**Output (`convertedCsv.csv`)**

```
Alice,30,Engineer
Bob,25,Designer
```

> Side effect: a `ConversionRecord` row is written to the H2 database with `status = "SUCCESS"` or `"FAILED"`, the original filename, and the row count.

---

### `GET /conversions/{id}`

Retrieves the audit record for a past conversion.

**Path parameter**

| Parameter | Type | Description |
|---|---|---|
| `id` | `Long` | Auto-generated primary key of the `ConversionRecord` |

**Responses**

| Status | Condition | Body |
|---|---|---|
| `200 OK` | Record found | JSON serialization of `ConversionRecord` |
| `404 Not Found` | No record with that ID | empty |

**Example**

```bash
curl http://localhost:8080/conversions/1
```

```json
{
  "uniqueId": 1,
  "fileName": "data.psv",
  "timeStamp": null,
  "numberOfRows": 2,
  "status": "SUCCESS"
}
```

> Note: `timeStamp` is persisted as a column but is not set in the current constructor — it will be `null`.

---

## Data Model

### `ConversionRecord` (JPA Entity)

| Column | Java Type | Constraint | Description |
|---|---|---|---|
| `unique_id` | `Long` | PK, `@GeneratedValue` | Auto-incremented surrogate key |
| `file_name` | `String` | `NOT NULL` | Original uploaded filename |
| `time_stamp` | `String` | nullable | Not populated by current code |
| `number_of_rows` | `int` | — | Count of lines parsed from the input file |
| `status` | `String` | — | `"SUCCESS"` or `"FAILED"` |

**Repository extras**

```java
List<ConversionRecord> findByStatus(String status);
// Spring Data derived query — filters all records by status value
```

---

## Configuration (`application.properties`)

| Property | Value | Notes |
|---|---|---|
| `spring.datasource.url` | `jdbc:h2:file:~/test` | File-backed H2 at `~/test.mv.db`; `AUTO_SERVER=TRUE` enables multi-process access |
| `spring.datasource.driverClassName` | `org.h2.Driver` | |
| `spring.jpa.database-platform` | `org.hibernate.dialect.H2Dialect` | |
| `spring.h2.console.enabled` | `true` | H2 web console at `http://localhost:8080/h2-console` |
| `spring.servlet.multipart.max-file-size` | `10MB` | Hard cap on uploaded file size |
| `spring.jpa.hibernate.ddl-auto` | `update` | Schema is created/migrated automatically on startup |

---

## Running Locally

**Prerequisites:** JDK 17+, Maven 3.x (or use the included wrapper)

```bash
# Build
./mvnw clean package

# Run
./mvnw spring-boot:run
```

Server starts on `http://localhost:8080` by default.

**H2 Console**

Navigate to `http://localhost:8080/h2-console` and connect with:

```
JDBC URL:  jdbc:h2:file:~/test
User:      sa
Password:  (empty)
```

---

## Limitations & Known Gaps

- **Delimiter is hardcoded** to `|` in `DataParser` (`line.split("\\|")`). Fields containing a literal `|` will be split incorrectly.
- **No CSV escaping** — `CSVWriter` does a raw `String.join(",", ...)`. Fields containing commas, quotes, or newlines will produce malformed CSV.
- **`timeStamp` is never set** — the `ConversionRecord` constructor does not populate the field.
- **Error logging** is via `System.out.println` / `e.printStackTrace()` rather than a structured logger (SLF4J/Logback is available transitively through the Spring Boot parent).
- **`DB_CLOSE_DELAY=-1`** keeps the H2 JVM connection open indefinitely; combined with `AUTO_SERVER=TRUE`, a stale server process can prevent clean reconnect.
