# DataVoice Call Recording Manager

A full-stack application for managing call recordings ingested from a telephony system via events, with media upload/playback, role-based search and filtering, and tag management.

## Technology Stack

### Backend
- Java 21
- Spring Boot 3.2.5
- Spring Security with JWT (jjwt)
- Spring Data JPA with Hibernate
- PostgreSQL
- Flyway migrations
- Maven

### Frontend
- Angular 17 with standalone components
- Angular Material
- OpenLayers for maps
- HTML5 audio playback

## Getting Started

### Prerequisites
- Java 21
- Maven 3.9+
- Node.js 18+
- Docker & Docker Compose

### 1. Start PostgreSQL

Run these commands from the repository root. The Compose file starts PostgreSQL only; Spring Boot and Angular run locally.

```bash
docker compose -f compose.yaml up -d
docker compose -f compose.yaml ps
```

The database uses a persistent named volume and a health check. Local development defaults are database `recording_manager`, user `postgres`, password `postgres`, and port `5432`; set `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, or `POSTGRES_PORT` before starting Compose to override them. If you change these values, set the matching `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` for the backend. These defaults are for local development only, not production.

### 2. Run the Backend

In a new terminal from the repository root:

```bash
cd backend
mvn spring-boot:run
```

The backend starts on `http://localhost:8080`. `application.yaml` defaults to the local Compose database and allows overrides through `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`. Set `JWT_SECRET` to a private, random secret of at least 32 bytes and optionally set `JWT_EXPIRATION_MS` outside local development; never use the checked-in development secret for production.

### 3. Run the Frontend

In another terminal from the repository root:

```bash
cd frontend
npm install
npm start
```

The frontend starts on `http://localhost:4200`.

## Default Credentials

| Username | Password | Role | Agent ID |
|----------|----------|------|----------|
| admin | Admin123! | ADMIN | null |
| agent1 | Agent123! | AGENT | a-42 |

These seeded credentials are for local assessment/development only. Change or replace them before any non-local deployment.

## API Endpoints

### Authentication
- `POST /api/auth/login` — Login with username/password

### Events
- `POST /api/events` — Ingest START/STOP events from telephony system

### Recordings
- `GET /api/recordings` — Search recordings with date range, agent, caller/callee filters, and pagination (page starts at 0; size is 1–100)
- `GET /api/recordings/{id}` — Get recording details
- `POST /api/recordings/{id}/tags` — Add tag (ADMIN only)
- `DELETE /api/recordings/{id}/tags/{tagId}` — Remove tag (ADMIN only)

### Media
- `POST /api/recordings/{id}/media` — Upload audio file
- `GET /api/recordings/{id}/media` — Return the audio file for playback/download

## Complete Sample Flow

The following shell flow logs in as the seeded ADMIN, posts a START event with location, posts STOP with a second location, finds the resulting recording ID, and uploads a small local audio file. It requires `curl` and Python 3; set `AUDIO_FILE` to an existing small `.wav`, `.mp3`, `.m4a`, or `.ogg` file before running it.

```bash
TOKEN="$(curl --fail --silent --show-error \
  -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"Admin123!"}' \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["token"])')"
SESSION_ID="${SESSION_ID:-sess-$(date +%s)}"
AUDIO_FILE="${AUDIO_FILE:-./sample.wav}"
test -f "${AUDIO_FILE}" || { printf 'Audio file not found: %s\n' "${AUDIO_FILE}"; exit 1; }
EVENT_TIMES="$(python3 -c 'from datetime import datetime,timedelta,timezone; t=datetime.now(timezone.utc).replace(microsecond=0); print(t.strftime("%Y-%m-%dT%H:%M:%SZ"), (t+timedelta(minutes=8)).strftime("%Y-%m-%dT%H:%M:%SZ"))')"
START_TIME="${EVENT_TIMES%% *}"
STOP_TIME="${EVENT_TIMES#* }"

curl --fail --silent --show-error \
  -X POST http://localhost:8080/api/events \
  -H 'Content-Type: application/json' \
  -d "{\"type\":\"START\",\"sessionId\":\"${SESSION_ID}\",\"agentId\":\"a-42\",\"caller\":\"+12025550123\",\"callee\":\"+12025559876\",\"timestamp\":\"${START_TIME}\",\"location\":{\"lat\":-33.934,\"lon\":18.861}}"

curl --fail --silent --show-error \
  -X POST http://localhost:8080/api/events \
  -H 'Content-Type: application/json' \
  -d "{\"type\":\"STOP\",\"sessionId\":\"${SESSION_ID}\",\"timestamp\":\"${STOP_TIME}\",\"location\":{\"lat\":-33.937,\"lon\":18.865}}"

RECORDING_ID="$(curl --fail --silent --show-error --get \
  --data-urlencode 'agentId=a-42' \
  --data-urlencode "startDate=${START_TIME}" \
  --data-urlencode "endDate=${START_TIME}" \
  --data-urlencode 'page=0' \
  --data-urlencode 'size=100' \
  --data-urlencode 'sort=startTime,desc' \
  http://localhost:8080/api/recordings \
  -H "Authorization: Bearer ${TOKEN}" \
  | python3 -c 'import json,sys; print(next(r["id"] for r in json.load(sys.stdin)["content"] if r["sessionId"] == sys.argv[1]))' "${SESSION_ID}")"
curl --fail --silent --show-error \
  -X POST "http://localhost:8080/api/recordings/${RECORDING_ID}/media" \
  -H "Authorization: Bearer ${TOKEN}" \
  -F "file=@${AUDIO_FILE}"

# Optional: download the recording through the authenticated simple GET endpoint.
curl --fail --silent --show-error \
  "http://localhost:8080/api/recordings/${RECORDING_ID}/media" \
  -H "Authorization: Bearer ${TOKEN}" \
  -o "downloaded-${RECORDING_ID}.audio"
```

Event ingestion is idempotent by `sessionId`, event type, and event timestamp. Repeated deliveries do not create duplicate recordings or location points, and a retry can add a location that was absent from the first delivery. A STOP received first creates an incomplete record that a later chronological START enriches; contradictory START/STOP timestamps are rejected. Duration is set only when the resulting times are chronological. Media is stored under `backend/media-files` when the backend is launched as shown; only its generated relative filename is stored in SQL.

## Project Structure

```
CallRecoderManager/
├── build.gradle
├── compose.yaml
├── gradlew
├── gradlew.bat
├── settings.gradle
├── backend/
│   ├── src/main/java/org/datavoice/recordingmanager/
│   │   ├── controller/      # REST controllers
│   │   ├── service/         # Business logic
│   │   ├── repository/      # Data access layer
│   │   ├── entity/          # JPA entities
│   │   ├── dto/             # Request/Response DTOs
│   │   ├── mapper/          # Entity-to-DTO mappers
│   │   ├── security/        # JWT auth & Spring Security
│   │   ├── exception/       # Custom exceptions & global handler
│   │   └── configuration/   # Data seeding config
│   ├── src/main/resources/
│   │   ├── application.yaml
│   │   └── db/migration/    # Flyway SQL migrations
│   └── pom.xml
├── frontend/
│   ├── src/app/
│   │   ├── core/            # Auth, guards, interceptors, services
│   │   ├── features/        # Login, recordings, recording-detail
│   │   └── shared/          # Models/interfaces
│   ├── package.json
│   └── angular.json
└── README.md
```

## Key Design Decisions

### Event Processing
- **Idempotent**: Duplicate START/STOP events are handled gracefully
- **Out-of-order**: STOP before START creates an INCOMPLETE recording; later START enriches it
- **Duration**: Calculated only when both start and end times are present and chronological

### Authorization
- **ADMIN**: Full access to all recordings, can manage tags
- **AGENT**: Can only access their own recordings (enforced at backend)
- JWT tokens contain role and agentId claims

### Media Storage
- Files stored on local filesystem in `./media-files`
- UUID-based safe filenames prevent path traversal
- Format validation: mp3, wav, m4a, ogg (max 50MB)
