# REST API

The application starts an embedded Tomcat on port `8080`.
All examples use `http://localhost:8080`.

## Authentication

Log in with a username and password to get an access token:

```bash
curl -i -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "John_Smith", "password": "u1eg#UEoOe"}'
```

```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 900
}
```

`expiresIn` is the token lifetime in seconds. Every call except login and registration needs the token in the
`Authorization` header. The examples below read it from the `TOKEN` variable:

```bash
TOKEN=eyJhbGciOiJIUzI1NiJ9...
```

`/trainees/**` and `GET /trainings/training-types` calls need a trainee token; `/trainers/**` and
`POST /trainings` calls need a trainer token. Calls that change a profile also check that the token belongs to
the user of that profile.

A token stops working when it expires, and immediately when its user logs out, changes the password, or is
deactivated or deleted. After a password change, log in again.

### Log out

`POST /auth/logout` → `204 No Content`

Stops all tokens of the user, so it logs the user out on every device. Any valid token works.

```bash
curl -i -X POST http://localhost:8080/auth/logout \
  -H "Authorization: Bearer $TOKEN"
```

### Failed logins

After `security.max-failed-attempts` wrong passwords, each within `security.attempt-window` of the previous one,
the user cannot log in for `security.lock-duration`. Login returns the same `401` for a wrong username, a wrong
password, a locked user and an inactive user.

The seed users and their passwords are listed in [README.md](README.md#seed-users).

## Tracing

Send `X-Request-Id` to set the trace id of a call; otherwise the application generates a UUID.
Every log line of the call contains it. Only error responses return it, as `traceId` in the body.

## CORS

Browsers can call the API only from the origins in `cors.allowed-origins`, by default `http://localhost:3000`.
Requests from other origins get `403`. Clients that are not browsers, such as curl or Postman, are not affected.

## Errors

Errors are returned as `application/problem+json`:

```json
{
  "type": "http://localhost:8080/problems/authentication-required",
  "title": "Authentication Required",
  "status": 401,
  "detail": "A valid access token is required.",
  "instance": "/trainees",
  "traceId": "5130ce0d-9d30-47c3-9296-312f816c8792"
}
```

| Status | When |
|---|---|
| `400 Bad Request` | A path or query parameter is missing or malformed, or the body is not valid JSON or fails validation. `detail` lists all violations. Also returned when the current password is incorrect. |
| `401 Unauthorized` | The token is missing, invalid, expired or revoked, or the login was rejected. |
| `403 Forbidden` | The token has the wrong role, or belongs to another profile. Also returned, with a plain text body, when a browser calls from an origin that is not allowed. |
| `404 Not Found` | The trainee, trainer or training type does not exist. |
| `409 Conflict` | The training cannot be scheduled, or a trainee or trainer cannot be registered because of simultaneous registrations with the same name. |

## Endpoints

| Method | Path | Token | Description |
|---|---|---|---|
| `POST` | `/auth/login` | none | [Log in](#authentication) |
| `POST` | `/auth/logout` | any | [Log out](#log-out) |
| `POST` | `/trainees` | none | [Register a trainee](#register-a-trainee) |
| `GET` | `/trainees?username=` | trainee | [Get a trainee profile](#get-a-trainee-profile) |
| `PUT` | `/trainees/{id}` | trainee | [Update a trainee profile](#update-a-trainee-profile) |
| `DELETE` | `/trainees?username=` | trainee | [Delete a trainee profile](#delete-a-trainee-profile) |
| `PATCH` | `/trainees/{id}/password` | trainee | [Change a trainee password](#change-a-trainee-password) |
| `PATCH` | `/trainees/{id}/trainers` | trainee | [Update assigned trainers](#update-assigned-trainers) |
| `PATCH` | `/trainees/{id}/switch-active` | trainee | [Activate or deactivate a trainee](#activate-or-deactivate-a-trainee) |
| `POST` | `/trainees/trainings` | trainee | [Find trainee trainings](#find-trainee-trainings) |
| `POST` | `/trainers` | none | [Register a trainer](#register-a-trainer) |
| `GET` | `/trainers?username=` | trainer | [Get a trainer profile](#get-a-trainer-profile) |
| `PUT` | `/trainers/{id}` | trainer | [Update a trainer profile](#update-a-trainer-profile) |
| `PATCH` | `/trainers/{id}/password` | trainer | [Change a trainer password](#change-a-trainer-password) |
| `PATCH` | `/trainers/{id}/switch-active` | trainer | [Activate or deactivate a trainer](#activate-or-deactivate-a-trainer) |
| `GET` | `/trainers/not-assigned?traineeUsername=` | trainer | [Find trainers not assigned to a trainee](#find-trainers-not-assigned-to-a-trainee) |
| `POST` | `/trainers/trainings` | trainer | [Find trainer trainings](#find-trainer-trainings) |
| `POST` | `/trainings` | trainer | [Add a training](#add-a-training) |
| `GET` | `/trainings/training-types` | trainee | [List training types](#list-training-types) |

## Trainees

### Register a trainee

`POST /trainees` → `201 Created`

Creates a trainee and returns the profile. The username is
`FirstName_LastName`, with a numeric suffix if it is taken (`John_Smith_1`).
A random password is generated, but only its hash is stored and the response does not contain it,
so a newly registered user cannot log in yet.

| Field | Rules |
|---|---|
| `firstName`, `lastName` | Required, letters only. |
| `dateOfBirth` | Optional. The trainee must be at least `validation.min-trainee-age` years old. |
| `address` | Optional, not blank when present. |

```bash
curl -i -X POST http://localhost:8080/trainees \
  -H "Content-Type: application/json" \
  -d '{"firstName": "Emily", "lastName": "Carter", "dateOfBirth": "1999-04-12", "address": "9 Maple St"}'
```

```json
{
  "id": 5,
  "username": "Emily_Carter",
  "firstName": "Emily",
  "lastName": "Carter",
  "dateOfBirth": "1999-04-12",
  "address": "9 Maple St",
  "trainers": []
}
```

### Get a trainee profile

`GET /trainees?username={username}` → `200 OK`

Returns the trainee with the assigned trainers. Any trainee token works.

```bash
curl -i "http://localhost:8080/trainees?username=John_Smith" \
  -H "Authorization: Bearer $TOKEN"
```

```json
{
  "id": 1,
  "username": "John_Smith",
  "firstName": "John",
  "lastName": "Smith",
  "dateOfBirth": "1990-05-17",
  "address": "12 Oak St",
  "trainers": [
    {"id": 2, "username": "Anna_Lee", "firstName": "Anna", "lastName": "Lee",
     "specialization": "CROSSFIT", "trainees": null},
    {"id": 1, "username": "Mark_Brown", "firstName": "Mark", "lastName": "Brown",
     "specialization": "BODY_BUILDING", "trainees": null},
    {"id": 3, "username": "Leo_Stone", "firstName": "Leo", "lastName": "Stone",
     "specialization": "FITNESS", "trainees": null}
  ]
}
```

### Update a trainee profile

`PUT /trainees/{id}` → `200 OK`

Updates the trainee with this id; the token must belong to its user. `firstName` and
`lastName` are required, letters only. `dateOfBirth` and `address` keep their old values when
omitted. `address` must not be blank when present. The username does not change. Returns the updated profile, as in
[Get a trainee profile](#get-a-trainee-profile).

```bash
curl -i -X PUT http://localhost:8080/trainees/1 \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"firstName": "John", "lastName": "Smith", "address": "14 Oak St"}'
```

### Delete a trainee profile

`DELETE /trainees?username={username}` → `204 No Content`, empty body

Deletes the trainee, its trainings and trainer assignments. The token must belong to that
trainee.

```bash
curl -i -X DELETE "http://localhost:8080/trainees?username=Kate_Green" \
  -H "Authorization: Bearer $TOKEN"
```

### Change a trainee password

`PATCH /trainees/{id}/password` → `200 OK`, empty body

Sets a new password for the trainee with this id; the token must belong to its user.
`currentPassword` must be the current password.
`newPassword` must be between `validation.password-min-length` and `validation.password-max-length` characters long,
must contain an uppercase letter, a lowercase letter, a digit and a special character,
and must differ from the old password.

```bash
curl -i -X PATCH http://localhost:8080/trainees/1/password \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"currentPassword": "u1eg#UEoOe", "newPassword": "NewSecret123!"}'
```

### Update assigned trainers

`PATCH /trainees/{id}/trainers` → `200 OK`

Replaces the trainers assigned to the trainee with this id with `trainerIds`; the
token must belong to the trainee. An empty list removes all trainers. Each trainer id must be
not null and positive. Returns `404` if a
trainer id does not exist. Returns the new list of trainers.

```bash
curl -i -X PATCH http://localhost:8080/trainees/4/trainers \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"trainerIds": [2, 4]}'
```

```json
[
  {"id": 2, "username": "Anna_Lee", "firstName": "Anna", "lastName": "Lee",
   "specialization": "CROSSFIT", "trainees": null},
  {"id": 4, "username": "Sara_Connor", "firstName": "Sara", "lastName": "Connor",
   "specialization": "FITNESS", "trainees": null}
]
```

### Activate or deactivate a trainee

`PATCH /trainees/{id}/switch-active` → `200 OK`, empty body

Toggles the active flag of the trainee with this id; the token must belong to its user. An
inactive trainee cannot get new trainings.

```bash
curl -i -X PATCH http://localhost:8080/trainees/1/switch-active \
  -H "Authorization: Bearer $TOKEN"
```

### Find trainee trainings

`POST /trainees/trainings` → `200 OK`

Returns the trainings of a trainee. Only `traineeUsername` is required; other fields narrow the
result.

| Field | Rules |
|---|---|
| `traineeUsername` | Required. |
| `fromDate`, `toDate` | Optional, inclusive. `fromDate` must not be after `toDate`. |
| `trainerName` | Optional, letters only. Matches the trainer's first or last name. |
| `trainingType` | Optional. |

```bash
curl -i -X POST http://localhost:8080/trainees/trainings \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"traineeUsername": "John_Smith", "fromDate": "2026-12-01", "toDate": "2026-12-31", "trainerName": "Anna"}'
```

```json
[
  {
    "id": 3,
    "trainee": {"id": 1, "username": "John_Smith", "firstName": "John", "lastName": "Smith",
                "dateOfBirth": "1990-05-17", "address": "12 Oak St", "trainers": null},
    "trainer": {"id": 2, "username": "Anna_Lee", "firstName": "Anna", "lastName": "Lee",
                "specialization": "CROSSFIT", "trainees": null},
    "trainingName": "Morning WOD",
    "trainingType": "CROSSFIT",
    "trainingDate": "2026-12-01T09:00:00",
    "trainingDurationMinutes": 60
  }
]
```

## Trainers

### Register a trainer

`POST /trainers` → `201 Created`

Creates a trainer and returns the profile. The username and password are generated as for trainees.
`firstName` and `lastName` are required, letters only; `specialization` is required.

```bash
curl -i -X POST http://localhost:8080/trainers \
  -H "Content-Type: application/json" \
  -d '{"firstName": "Ryan", "lastName": "Walker", "specialization": "CROSSFIT"}'
```

```json
{
  "id": 5,
  "username": "Ryan_Walker",
  "firstName": "Ryan",
  "lastName": "Walker",
  "specialization": "CROSSFIT",
  "trainees": []
}
```

### Get a trainer profile

`GET /trainers?username={username}` → `200 OK`

Returns the trainer with the trainees assigned to it. Any trainer token works.

```bash
curl -i "http://localhost:8080/trainers?username=Sara_Connor" \
  -H "Authorization: Bearer $TOKEN"
```

```json
{
  "id": 4,
  "username": "Sara_Connor",
  "firstName": "Sara",
  "lastName": "Connor",
  "specialization": "FITNESS",
  "trainees": [
    {"id": 3, "username": "Mia_Wong", "firstName": "Mia", "lastName": "Wong",
     "dateOfBirth": "1995-03-02", "address": "7 Pine Ave", "trainers": null},
    {"id": 4, "username": "Kate_Green", "firstName": "Kate", "lastName": "Green",
     "dateOfBirth": "2001-07-21", "address": "3 Birch Ln", "trainers": null}
  ]
}
```

### Update a trainer profile

`PUT /trainers/{id}` → `200 OK`

Updates the trainer with this id; the token must belong to its user. `firstName` and
`lastName` are required, letters only. `specialization` keeps its old value when omitted.
The username does not change. Returns the updated profile, as in
[Get a trainer profile](#get-a-trainer-profile).

```bash
curl -i -X PUT http://localhost:8080/trainers/4 \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"firstName": "Sarah", "lastName": "Connor", "specialization": "CROSSFIT"}'
```

### Change a trainer password

`PATCH /trainers/{id}/password` → `200 OK`, empty body

Same as [Change a trainee password](#change-a-trainee-password), with a trainer token and
the trainer id in the path.

```bash
curl -i -X PATCH http://localhost:8080/trainers/2/password \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"currentPassword": "afJ8UpZ*uZ", "newPassword": "NewSecret123!"}'
```

### Activate or deactivate a trainer

`PATCH /trainers/{id}/switch-active` → `200 OK`, empty body

Toggles the active flag of the trainer with this id; the token must belong to its user. An
inactive trainer cannot get new trainings and is not listed as available.

```bash
curl -i -X PATCH http://localhost:8080/trainers/3/switch-active \
  -H "Authorization: Bearer $TOKEN"
```

### Find trainers not assigned to a trainee

`GET /trainers/not-assigned?traineeUsername={username}` → `200 OK`

Returns the active trainers that are not assigned to the trainee. Returns `404` if the trainee
does not exist.

```bash
curl -i "http://localhost:8080/trainers/not-assigned?traineeUsername=Kate_Green" \
  -H "Authorization: Bearer $TOKEN"
```

```json
[
  {"id": 2, "username": "Anna_Lee", "firstName": "Anna", "lastName": "Lee",
   "specialization": "CROSSFIT", "trainees": null},
  {"id": 1, "username": "Mark_Brown", "firstName": "Mark", "lastName": "Brown",
   "specialization": "BODY_BUILDING", "trainees": null}
]
```

### Find trainer trainings

`POST /trainers/trainings` → `200 OK`

Returns the trainings of a trainer, in the same format as
[Find trainee trainings](#find-trainee-trainings).

| Field | Rules |
|---|---|
| `trainerUsername` | Required. |
| `fromDate`, `toDate` | Optional, inclusive. `fromDate` must not be after `toDate`. |
| `traineeName` | Optional, letters only. Matches the trainee's first or last name. |

```bash
curl -i -X POST http://localhost:8080/trainers/trainings \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"trainerUsername": "Sara_Connor", "fromDate": "2026-12-01", "toDate": "2026-12-02"}'
```

```json
[
  {
    "id": 6,
    "trainee": {"id": 4, "username": "Kate_Green", "firstName": "Kate", "lastName": "Green",
                "dateOfBirth": "2001-07-21", "address": "3 Birch Ln", "trainers": null},
    "trainer": {"id": 4, "username": "Sara_Connor", "firstName": "Sara", "lastName": "Connor",
                "specialization": "FITNESS", "trainees": null},
    "trainingName": "Cardio",
    "trainingType": "FITNESS",
    "trainingDate": "2026-12-01T10:00:00",
    "trainingDurationMinutes": 60
  }
]
```

## Trainings

### Add a training

`POST /trainings` → `200 OK`, empty body

Schedules a training. Needs a trainer token. The training type is the trainer's
specialization.

| Field | Rules |
|---|---|
| `traineeId`, `trainerId` | Required. Both must be active, and the trainer must be assigned to the trainee. |
| `trainingName` | Required, not blank. |
| `trainingDate` | Required. At least `validation.schedule-gap-minutes-min` minutes from now. |
| `trainingDurationMinutes` | At least `validation.training-duration-minutes-min` minutes. |

Returns `409` if the trainee or trainer is inactive, the trainer is not assigned to the trainee,
or either of them already has a training at an overlapping time.

```bash
curl -i -X POST http://localhost:8080/trainings \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"traineeId": 1, "trainerId": 3, "trainingName": "Evening run", "trainingDate": "2026-12-20T18:00:00", "trainingDurationMinutes": 45}'
```

Example of a validation error:

```bash
curl -i -X POST http://localhost:8080/trainings \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"traineeId": 1, "trainerId": 3, "trainingName": "", "trainingDate": "2026-12-20T18:00:00", "trainingDurationMinutes": 5}'
```

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Training duration must be at least 15 minutes. Training name must not be blank.",
  "instance": "/trainings"
}
```

### List training types

`GET /trainings/training-types` → `200 OK`

```bash
curl -i http://localhost:8080/trainings/training-types \
  -H "Authorization: Bearer $TOKEN"
```

```json
[
  {"id": 1, "trainingType": "BODY_BUILDING"},
  {"id": 2, "trainingType": "CROSSFIT"},
  {"id": 3, "trainingType": "FITNESS"}
]
```
