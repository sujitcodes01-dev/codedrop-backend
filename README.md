# CodeDrop

CodeDrop is a temporary source-code sharing backend. A user pastes code into a
Monaco editor on the frontend, picks a language and an expiration time, and
gets back a short, shareable access code (e.g. `A7X92K`). Anyone with that
code can retrieve the snippet until it expires — after which it's gone for
good, both from the API and from the database.

This repository contains **only the backend**. It's built to be dropped
straight into a React + Vite + Monaco frontend with no surprises.

## Features

- Temporary code sharing with a short (6-character), human-shareable access code
- Configurable expiration, from 1 minute up to 24 hours
- PostgreSQL persistence via Spring Data JPA
- Response shape designed for direct use with Monaco Editor (`content` + `language`)
- Request validation with clear, frontend-friendly error messages
- Automatic background cleanup of expired snippets every 5 minutes
- Expired snippets are also deleted immediately on access, so they never leak out

## Technology Stack

- Java 21
- Spring Boot 3.3.4
- Maven
- Spring Web, Spring Data JPA, Spring Validation
- Hibernate
- PostgreSQL
- Lombok
- ModelMapper
- Spring Scheduling
- JUnit 5, Mockito, Spring Boot Test, MockMvc

## Project Structure

```
com.sujitCodes01.CodeDrop
│
├── CodeDropApplication.java
│
├── Config
│   ├── CorsConfig.java
│   └── ModelMapperConfig.java
│
├── Controller
│   └── CodeController.java
│
├── Dto
│   ├── ApiErrorDto.java
│   ├── CodeResponseDto.java
│   ├── CreateCodeRequestDto.java
│   └── CreateCodeResponseDto.java
│
├── Entity
│   └── Code.java
│
├── Exception
│   ├── CodeExpiredException.java
│   ├── CodeNotFoundException.java
│   └── GlobalExceptionHandler.java
│
├── Repository
│   └── CodeRepository.java
│
└── Service
    ├── CodeService.java
    └── Impl
        └── CodeServiceImpl.java
```

## Database Setup

Create the PostgreSQL database before starting the app:

```sql
CREATE DATABASE code;
```

Hibernate's `ddl-auto=update` will create the `codes` table automatically on
first run. This is convenient for an MVP but should be replaced with proper
migrations (Flyway/Liquibase) before production use.

## Environment Variables

| Variable          | Default                                          | Description                        |
|-------------------|---------------------------------------------------|-------------------------------------|
| `DB_URL`          | `jdbc:postgresql://localhost:5432/code`           | JDBC connection string              |
| `DB_USERNAME`     | `postgres`                                         | Database username                   |
| `DB_PASSWORD`     | `Manager`                                          | Database password                   |
| `FRONTEND_ORIGIN` | `http://localhost:5173`                            | Allowed CORS origin for the frontend|

Set these in your shell, an `.env` file loaded by your process manager, or
your deployment platform's secrets manager. **Never commit real credentials.**

## Running the Application

```bash
# Run tests
mvn test

# Run the app (uses local defaults if no env vars are set)
mvn spring-boot:run

# Or build a jar and run it
mvn clean package
java -jar target/CodeDrop-0.0.1-SNAPSHOT.jar
```

The API will be available at `http://localhost:8080`.

## API Documentation

### Create a code snippet

```
POST /api/codes
Content-Type: application/json
```

Request:

```json
{
  "content": "console.log('Hello World');",
  "language": "javascript",
  "expirationMinutes": 30
}
```

Response — `201 Created`:

```json
{
  "accessCode": "A7X92K",
  "content": "console.log('Hello World');",
  "language": "javascript",
  "createdAt": "2026-08-08T06:00:00Z",
  "expiresAt": "2026-08-08T06:30:00Z"
}
```

### Retrieve a code snippet

```
GET /api/codes/{accessCode}
```

Response — `200 OK`:

```json
{
  "content": "console.log('Hello World');",
  "language": "javascript",
  "createdAt": "2026-08-08T06:00:00Z",
  "expiresAt": "2026-08-08T06:30:00Z"
}
```

## Error Responses

All errors share the same shape:

```json
{
  "timestamp": "2026-08-08T06:30:00Z",
  "status": 410,
  "error": "Code Expired",
  "message": "This code has expired and is no longer available: A7X92K"
}
```

| Status | Meaning                          | When it happens                              |
|--------|-----------------------------------|-----------------------------------------------|
| `400`  | Bad Request / Validation Failed   | Missing/invalid `content`, `language`, or `expirationMinutes` |
| `404`  | Code Not Found                    | The access code doesn't exist                 |
| `410`  | Code Expired (Gone)               | The access code existed but has expired        |
| `500`  | Internal Server Error             | Unexpected server-side failure                 |

The frontend can switch on the HTTP status to show something like "Invalid
code request", "Code not found", or "This code has expired" — no need to
parse error strings.

## Monaco Integration

The response from `GET /api/codes/{accessCode}` maps directly onto Monaco's
editor options:

```javascript
const response = await fetch(`/api/codes/${accessCode}`).then(r => r.json());

monaco.editor.create(document.getElementById("editor"), {
  value: response.content,
  language: response.language,
  theme: "vs-dark",
  readOnly: true
});
```

Because `language` is normalized to lowercase on the backend and left
otherwise unrestricted, any language identifier Monaco recognizes (`java`,
`javascript`, `typescript`, `python`, `cpp`, `c`, `csharp`, `html`, `css`,
`json`, `sql`, `xml`, `markdown`, `plaintext`, and future additions) will
work without backend changes.

## Security / Production Notes

This is an MVP with no authentication — anyone with an access code can read
that snippet, by design. Before a public production deployment, consider
adding:

- Rate limiting and abuse prevention
- Stricter request-size limits (beyond the current 500 KB content cap)
- HTTPS termination
- Database migrations (Flyway/Liquibase) instead of `ddl-auto=update`
- Monitoring and structured logging
- Proper secret management (never rely on the defaults in `application.properties`)
- CAPTCHA or similar abuse controls if the endpoint is exposed publicly

None of these are implemented here — they're intentionally out of scope for
this MVP.
