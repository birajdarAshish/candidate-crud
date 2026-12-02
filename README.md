# Candidate Command

Candidate Command is a Spring Boot REST service for creating, reading, updating, and deleting candidate profiles. Candidate data is stored in SQLite; candidate skills are shared records connected to candidates through a many-to-many relationship.

## Technology

- Java 17
- Spring Boot 4.2
- Spring MVC, Jakarta Bean Validation, and Spring Data JPA
- SQLite
- Redis for candidate-by-ID caching
- RabbitMQ for publishing candidate events through an outbox
- Maven Wrapper

## Requirements

- Java 17 or newer
- A reachable Redis instance
- A reachable RabbitMQ broker
- Docker, if running the Testcontainers-backed application context test

SQLite is file-backed by default and does not require a separate database server.

## Configuration

Application settings are in `src/main/resources/application.properties`.

| Setting | Default / purpose |
| --- | --- |
| SQLite URL | `jdbc:sqlite:candidate-command.db` |
| Redis | Candidate cache; configure `spring.data.redis.*` |
| RabbitMQ host | `localhost` |
| RabbitMQ AMQP port | `5672` |
| RabbitMQ exchange | `candidate.events` |
| Document queue | `candidate.document.creation` |

RabbitMQ's management UI commonly uses port `15672`; the application connects using the AMQP port, usually `5672`. The host property must be a hostname such as `localhost`, not a URL with `http://`.

Spring Boot environment variables can override configuration. For example:

```bash
SPRING_RABBITMQ_HOST=localhost \
SPRING_RABBITMQ_PORT=5672 \
SPRING_RABBITMQ_USERNAME=guest \
SPRING_RABBITMQ_PASSWORD=guest \
./mvnw spring-boot:run
```

Set Redis connection details for your environment as well. Keep real credentials out of source control; prefer environment variables or a local, untracked configuration file.

## Run

On macOS or Linux:

```bash
./mvnw spring-boot:run
```

On Windows:

```bat
mvnw.cmd spring-boot:run
```

The API is available at `http://localhost:8080`. Build/package the application with:

```bash
./mvnw clean package
```

## REST API

All candidate endpoints are under `/api/candidates`. Request and response bodies use JSON.

| Method | Path | Success | Description |
| --- | --- | --- | --- |
| `POST` | `/api/candidates` | `201 Created` | Create a candidate; response includes a `Location` header |
| `GET` | `/api/candidates/{id}` | `200 OK` | Get a candidate by UUID |
| `GET` | `/api/candidates` | `200 OK` | List candidates |
| `PUT` | `/api/candidates/{id}` | `200 OK` | Replace candidate fields and skills |
| `DELETE` | `/api/candidates/{id}` | `204 No Content` | Delete a candidate |

### Create candidate

```bash
curl -i -X POST http://localhost:8080/api/candidates \
  -H 'Content-Type: application/json' \
  -d '{
    "fullName": "Taylor Candidate",
    "email": "taylor@example.com",
    "phone": "+1 555 123 4567",
    "location": "Seattle",
    "currentTitle": "Software Engineer",
    "currentCompany": "Example Corp",
    "yearsOfExperience": 5.0,
    "noticePeriodDays": 30,
    "expectedSalary": 125000.00,
    "currency": "USD",
    "summary": "Backend engineer with Java and Spring experience.",
    "skills": ["Java", "Spring Boot", "SQL"]
  }'
```

The response contains the candidate UUID and timestamps. Use the UUID in the `Location` header for subsequent requests.

### Request validation

`fullName` and `email` are required. Other profile fields may be omitted or set to `null`.

- `fullName`: at most 150 characters
- `email`: valid email address, at most 150 characters
- `phone`: at most 30 characters
- `location`, `currentTitle`, `currentCompany`: at most 120 characters each
- `yearsOfExperience`: non-negative, up to 3 integer digits and 1 fractional digit
- `noticePeriodDays`: non-negative integer
- `expectedSalary`: non-negative, up to 12 integer digits and 2 fractional digits
- `currency`: at most 10 characters
- `summary`: at most 5,000 characters
- `skills`: at most 50 entries; each skill must be nonblank and at most 100 characters

The same validation applies to `POST` and `PUT`. Invalid requests return `400 Bad Request`. Duplicate email addresses return `409 Conflict`; missing candidate IDs return `404 Not Found`.

### Skills

Skills are submitted as names. The service trims names, reuses an existing skill when its name matches case-insensitively, and creates a skill record otherwise. Candidate responses include skill names.

## RabbitMQ events

Candidate changes are recorded in the `outbox_events` table in the same transaction as the candidate change. A scheduled publisher checks pending and failed outbox records every second (up to 100 per batch) and sends them to RabbitMQ.

The application declares a durable direct exchange named `candidate.events`, a durable queue named `candidate.document.creation`, and a binding from routing key `candidate.created` to that queue. RabbitAdmin declares these when it connects to RabbitMQ.

The created-event body is the candidate response JSON. Message metadata includes the event type, aggregate ID, and outbox event ID. The publisher also emits `candidate.updated` and `candidate.deleted` routing keys; the document queue is currently bound only to `candidate.created`.

This service publishes events; a downstream consumer (for example, Candidate Query) must consume the queue and process them. A `PUBLISHED` outbox status means the send call completed without a synchronous error; it does not mean a downstream consumer has processed the event.

## Caching

Candidate reads by ID are cached in Redis for 10 minutes. Creating and updating refresh the corresponding cache entry; deleting a candidate evicts it.

## Tests

Run the API and validation unit tests without starting the application or external services:

```bash
./mvnw -Dtest=CandidateControllerTests,CandidateRequestValidationTests test
```

The full test suite includes a Spring application-context test configured with Testcontainers for Redis and Kafka, so Docker must be available:

```bash
./mvnw test
```

## Bruno collection

The Bruno requests and local environment are in the `bruno/` directory. Open that directory in Bruno, select the `local` environment, and run the requests against `http://localhost:8080`.
