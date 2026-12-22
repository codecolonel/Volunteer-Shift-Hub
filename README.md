# Volunteer Shift Hub

Spring Boot Lab 02 project: a directory of organizers (`OrganizerProfile`) and the volunteer shifts they list (`VolunteerShift`).

## Tech Stack
- Java 21
- Spring Boot 3.4.1 (Web, Data JPA, Validation)
- H2 File-based Relational Database (`./data/volunteershifthub`)

## Setup & Run
```bash
mvn spring-boot:run
```

Run tests:
```bash
mvn test
```

## DTO & Update Decisions
- Separate `CreateRequest`, `ReplaceRequest`, `PatchRequest`, and `Response` DTOs in `edu.sst.volunteershifthub.dto`.
- **PUT** requires all editable fields and replaces the full state.
- **PATCH** treats `null` fields as "not provided" and preserves existing values; non-null fields are validated (cannot be blank/empty) and updated.

## Endpoints
### Organizer Profiles (`/api/profiles`)
- `POST /api/profiles` (201 Created, 400 Invalid, 409 Duplicate Email)
- `GET /api/profiles` (200 OK)
- `GET /api/profiles/{id}` (200 OK, 404 Not Found)
- `PUT /api/profiles/{id}` (200 OK, 400 Invalid, 404 Not Found, 409 Duplicate Email)
- `PATCH /api/profiles/{id}` (200 OK, 400 Invalid, 404 Not Found, 409 Duplicate Email)
- `GET /api/profiles/search?tag={tag}` (200 OK, case-insensitive)

### Volunteer Shifts (`/api/listings`)
- `POST /api/listings` (201 Created, 400 Invalid, 404 Owner Not Found)
- `GET /api/listings` (200 OK)
- `GET /api/listings/{id}` (200 OK, 404 Not Found)
- `PUT /api/listings/{id}` (200 OK, 400 Invalid, 404 Not Found)
- `PATCH /api/listings/{id}` (200 OK, 400 Invalid, 404 Not Found)
- `GET /api/listings/search?tag={tag}` (200 OK, case-insensitive)
- `GET /api/listings/by-owner/{ownerId}` (200 OK, 404 Owner Not Found)
