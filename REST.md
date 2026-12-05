# REST API

The application starts an embedded Tomcat on port `8080` (set `SERVER_PORT` to change it).
All examples use `http://localhost:8080` and the seed data from `db/02_data.sql`.

## Conventions

- Request and response bodies are JSON. Send `Content-Type: application/json` with a body.
- Dates are `yyyy-MM-dd`, date-times are `yyyy-MM-ddTHH:mm:ss`.
- Training types: `BODY_BUILDING`, `CROSSFIT`, `FITNESS`.
- Limits named `validation.*` are set in `application.properties`, see
  [Configuration](README.md#configuration).
- Ids in paths and bodies (`id`, `userId`, `traineeId`, `trainerId`) are trainee or trainer ids,
  not `users` table ids.
- Fields that are not loaded are `null`: a trainer inside a trainee has `"trainees": null`, and the
  other way around.

## Authentication

Every call except registration needs the caller's credentials in two headers:

| Header | Value |
|---|---|
| `X-Username` | Username, e.g. `John_Smith` |
| `X-Password` | Password, e.g. `u1egUEoOeN` |

`/trainees/**` calls need trainee credentials; `/trainers/**` and `/trainings` calls need trainer
credentials. Calls that change a profile also check that the credentials belong to that profile.

## Tracing

Send `X-Request-Id` to set the trace id of a call; otherwise the application generates a UUID.
The response always returns the trace id in `X-Request-Id`, and every log line of the call
contains it.

## Errors

Errors are returned as `application/problem+json`:

```json
{
  "type": "about:blank",
  "title": "Unauthorized",
  "status": 401,
  "detail": "Invalid trainee credentials.",
  "instance": "/trainees/John_Smith"
}
```

| Status | When |
|---|---|
| `400 Bad Request` | The body is not valid JSON or fails validation. `detail` lists all violations. |
| `401 Unauthorized` | Wrong credentials, or the credentials belong to another profile. |
| `404 Not Found` | The trainee, trainer or training type does not exist. |
| `409 Conflict` | The training cannot be scheduled. |

## Endpoints

| Method | Path | Credentials | Description |
|---|---|---|---|
| `POST` | `/trainees` | none | [Register a trainee](#register-a-trainee) |
| `GET` | `/trainees/{username}` | trainee | [Get a trainee profile](#get-a-trainee-profile) |
| `PUT` | `/trainees` | trainee | [Update a trainee profile](#update-a-trainee-profile) |
| `DELETE` | `/trainees/{username}` | trainee | [Delete a trainee profile](#delete-a-trainee-profile) |
| `PUT` | `/trainees/password` | trainee | [Change a trainee password](#change-a-trainee-password) |
| `PUT` | `/trainees/trainers` | trainee | [Update assigned trainers](#update-assigned-trainers) |
| `PATCH` | `/trainees/{id}/switch-active` | trainee | [Activate or deactivate a trainee](#activate-or-deactivate-a-trainee) |
| `POST` | `/trainees/trainings` | trainee | [Find trainee trainings](#find-trainee-trainings) |
| `GET` | `/trainees/training-types` | trainee | [List training types](#list-training-types) |
| `POST` | `/trainers` | none | [Register a trainer](#register-a-trainer) |
| `GET` | `/trainers/{username}` | trainer | [Get a trainer profile](#get-a-trainer-profile) |
| `PUT` | `/trainers` | trainer | [Update a trainer profile](#update-a-trainer-profile) |
| `PUT` | `/trainers/password` | trainer | [Change a trainer password](#change-a-trainer-password) |
| `PATCH` | `/trainers/{id}/switch-active` | trainer | [Activate or deactivate a trainer](#activate-or-deactivate-a-trainer) |
| `GET` | `/trainers/not-assigned/{traineeUsername}` | trainer | [Find trainers not assigned to a trainee](#find-trainers-not-assigned-to-a-trainee) |
| `POST` | `/trainers/trainings` | trainer | [Find trainer trainings](#find-trainer-trainings) |
| `GET` | `/trainers/training-types` | trainer | [List training types](#list-training-types) |
| `POST` | `/trainings` | trainer | [Add a training](#add-a-training) |

## Trainees

### Register a trainee

`POST /trainees` → `201 Created`

Creates a trainee and returns the profile with the generated credentials. The username is
`FirstName_LastName`, with a numeric suffix if it is taken (`John_Smith_1`). The password is
10 random letters and digits.

| Field | Rules |
|---|---|
| `firstName`, `lastName` | Required, letters only. |
| `dateOfBirth` | Optional. The trainee must be at least `validation.min-trainee-age` years old. |
| `address` | Optional. |

```bash
curl -i -X POST http://localhost:8080/trainees \
  -H "Content-Type: application/json" \
  -d '{"firstName": "Olga", "lastName": "Petrova", "dateOfBirth": "1999-04-12", "address": "9 Maple St"}'
```

```json
{
  "trainee": {
    "id": 5,
    "username": "Olga_Petrova",
    "firstName": "Olga",
    "lastName": "Petrova",
    "dateOfBirth": "1999-04-12",
    "address": "9 Maple St",
    "trainers": []
  },
  "credentials": {
    "username": "Olga_Petrova",
    "password": "x7Kp2QmLz9"
  }
}
```

### Get a trainee profile

`GET /trainees/{username}` → `200 OK`

Returns the trainee with the assigned trainers. Any valid trainee credentials work.

```bash
curl -i http://localhost:8080/trainees/John_Smith \
  -H "X-Username: John_Smith" -H "X-Password: u1egUEoOeN"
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
    {"id": 1, "username": "Anna_Lee", "firstName": "Anna", "lastName": "Lee",
     "specialization": "CROSSFIT", "trainees": null},
    {"id": 2, "username": "Mark_Brown", "firstName": "Mark", "lastName": "Brown",
     "specialization": "BODY_BUILDING", "trainees": null},
    {"id": 4, "username": "Leo_Stone", "firstName": "Leo", "lastName": "Stone",
     "specialization": "FITNESS", "trainees": null}
  ]
}
```

### Update a trainee profile

`PUT /trainees` → `200 OK`

Updates the trainee with id `userId`; the credentials must belong to it. `firstName` and
`lastName` are required, letters only. `dateOfBirth` and `address` keep their old values when
omitted. The username does not change. Returns the updated profile, as in
[Get a trainee profile](#get-a-trainee-profile).

```bash
curl -i -X PUT http://localhost:8080/trainees \
  -H "X-Username: John_Smith" -H "X-Password: u1egUEoOeN" \
  -H "Content-Type: application/json" \
  -d '{"userId": 1, "firstName": "John", "lastName": "Smith", "address": "14 Oak St"}'
```

### Delete a trainee profile

`DELETE /trainees/{username}` → `200 OK`, empty body

Deletes the trainee, its trainings and trainer assignments. The credentials must belong to that
trainee.

```bash
curl -i -X DELETE http://localhost:8080/trainees/Kate_Green \
  -H "X-Username: Kate_Green" -H "X-Password: 0AoHAs1VFO"
```

### Change a trainee password

`PUT /trainees/password` → `200 OK`, empty body

Sets a new password for the trainee with id `userId`; the credentials must belong to it.
`newPassword` must be at least `validation.password-min-length` characters long.

```bash
curl -i -X PUT http://localhost:8080/trainees/password \
  -H "X-Username: John_Smith" -H "X-Password: u1egUEoOeN" \
  -H "Content-Type: application/json" \
  -d '{"userId": 1, "newPassword": "NewSecret123"}'
```

### Update assigned trainers

`PUT /trainees/trainers` → `200 OK`

Replaces the trainers assigned to the trainee with id `traineeId` with `trainerIds`; the
credentials must belong to the trainee. An empty list removes all trainers. Returns `404` if a
trainer id does not exist. Returns the new list of trainers.

```bash
curl -i -X PUT http://localhost:8080/trainees/trainers \
  -H "X-Username: Kate_Green" -H "X-Password: 0AoHAs1VFO" \
  -H "Content-Type: application/json" \
  -d '{"traineeId": 4, "trainerIds": [1, 3]}'
```

```json
[
  {"id": 1, "username": "Anna_Lee", "firstName": "Anna", "lastName": "Lee",
   "specialization": "CROSSFIT", "trainees": null},
  {"id": 3, "username": "Sara_Connor", "firstName": "Sara", "lastName": "Connor",
   "specialization": "FITNESS", "trainees": null}
]
```

### Activate or deactivate a trainee

`PATCH /trainees/{id}/switch-active` → `200 OK`, empty body

Toggles the active flag of the trainee with this id; the credentials must belong to it. An
inactive trainee cannot get new trainings.

```bash
curl -i -X PATCH http://localhost:8080/trainees/1/switch-active \
  -H "X-Username: John_Smith" -H "X-Password: u1egUEoOeN"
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
  -H "X-Username: John_Smith" -H "X-Password: u1egUEoOeN" \
  -H "Content-Type: application/json" \
  -d '{"traineeUsername": "John_Smith", "fromDate": "2026-12-01", "toDate": "2026-12-31", "trainerName": "Anna"}'
```

```json
[
  {
    "id": 1,
    "trainee": {"id": 1, "username": "John_Smith", "firstName": "John", "lastName": "Smith",
                "dateOfBirth": "1990-05-17", "address": "12 Oak St", "trainers": null},
    "trainer": {"id": 1, "username": "Anna_Lee", "firstName": "Anna", "lastName": "Lee",
                "specialization": "CROSSFIT", "trainees": null},
    "trainingName": "Morning WOD",
    "trainingType": "CROSSFIT",
    "trainingDate": "2026-12-01T09:00:00",
    "trainingDurationMinutes": 60
  }
]
```

### List training types

`GET /trainees/training-types` with trainee credentials, or `GET /trainers/training-types` with
trainer credentials → `200 OK`

```bash
curl -i http://localhost:8080/trainees/training-types \
  -H "X-Username: John_Smith" -H "X-Password: u1egUEoOeN"
```

```json
[
  {"id": 1, "trainingType": "BODY_BUILDING"},
  {"id": 2, "trainingType": "CROSSFIT"},
  {"id": 3, "trainingType": "FITNESS"}
]
```

## Trainers

### Register a trainer

`POST /trainers` → `201 Created`

Creates a trainer and returns the profile with the generated credentials. Usernames and
passwords are generated as for trainees. `firstName` and `lastName` are required, letters only;
`specialization` is required.

```bash
curl -i -X POST http://localhost:8080/trainers \
  -H "Content-Type: application/json" \
  -d '{"firstName": "Ivan", "lastName": "Orlov", "specialization": "CROSSFIT"}'
```

```json
{
  "trainer": {
    "id": 5,
    "username": "Ivan_Orlov",
    "firstName": "Ivan",
    "lastName": "Orlov",
    "specialization": "CROSSFIT",
    "trainees": []
  },
  "credentials": {
    "username": "Ivan_Orlov",
    "password": "Rt5bN8wQe2"
  }
}
```

### Get a trainer profile

`GET /trainers/{username}` → `200 OK`

Returns the trainer with the trainees assigned to it. Any valid trainer credentials work.

```bash
curl -i http://localhost:8080/trainers/Sara_Connor \
  -H "X-Username: Sara_Connor" -H "X-Password: Jb0k5nOSLQ"
```

```json
{
  "id": 3,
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

`PUT /trainers` → `200 OK`

Updates the trainer with id `userId`; the credentials must belong to it. `firstName` and
`lastName` are required, letters only. `specialization` keeps its old value when omitted.
The username does not change. Returns the updated profile, as in
[Get a trainer profile](#get-a-trainer-profile).

```bash
curl -i -X PUT http://localhost:8080/trainers \
  -H "X-Username: Sara_Connor" -H "X-Password: Jb0k5nOSLQ" \
  -H "Content-Type: application/json" \
  -d '{"userId": 3, "firstName": "Sarah", "lastName": "Connor", "specialization": "CROSSFIT"}'
```

### Change a trainer password

`PUT /trainers/password` → `200 OK`, empty body

Same as [Change a trainee password](#change-a-trainee-password), with trainer credentials and
the trainer id in `userId`.

```bash
curl -i -X PUT http://localhost:8080/trainers/password \
  -H "X-Username: Anna_Lee" -H "X-Password: afJVUpZxuZ" \
  -H "Content-Type: application/json" \
  -d '{"userId": 1, "newPassword": "NewSecret123"}'
```

### Activate or deactivate a trainer

`PATCH /trainers/{id}/switch-active` → `200 OK`, empty body

Toggles the active flag of the trainer with this id; the credentials must belong to it. An
inactive trainer cannot get new trainings and is not listed as available.

```bash
curl -i -X PATCH http://localhost:8080/trainers/4/switch-active \
  -H "X-Username: Leo_Stone" -H "X-Password: Qm7tRv2XpL"
```

### Find trainers not assigned to a trainee

`GET /trainers/not-assigned/{traineeUsername}` → `200 OK`

Returns the active trainers that are not assigned to the trainee. Returns `404` if the trainee
does not exist.

```bash
curl -i http://localhost:8080/trainers/not-assigned/Kate_Green \
  -H "X-Username: Anna_Lee" -H "X-Password: afJVUpZxuZ"
```

```json
[
  {"id": 1, "username": "Anna_Lee", "firstName": "Anna", "lastName": "Lee",
   "specialization": "CROSSFIT", "trainees": null},
  {"id": 2, "username": "Mark_Brown", "firstName": "Mark", "lastName": "Brown",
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
  -H "X-Username: Sara_Connor" -H "X-Password: Jb0k5nOSLQ" \
  -H "Content-Type: application/json" \
  -d '{"trainerUsername": "Sara_Connor", "fromDate": "2026-12-01", "toDate": "2026-12-02"}'
```

```json
[
  {
    "id": 5,
    "trainee": {"id": 4, "username": "Kate_Green", "firstName": "Kate", "lastName": "Green",
                "dateOfBirth": "2001-07-21", "address": "3 Birch Ln", "trainers": null},
    "trainer": {"id": 3, "username": "Sara_Connor", "firstName": "Sara", "lastName": "Connor",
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

Schedules a training. Needs trainer credentials. The training type is the trainer's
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
  -H "X-Username: Leo_Stone" -H "X-Password: Qm7tRv2XpL" \
  -H "Content-Type: application/json" \
  -d '{"traineeId": 1, "trainerId": 4, "trainingName": "Evening run", "trainingDate": "2026-12-20T18:00:00", "trainingDurationMinutes": 45}'
```

Example of a validation error:

```bash
curl -i -X POST http://localhost:8080/trainings \
  -H "X-Username: Leo_Stone" -H "X-Password: Qm7tRv2XpL" \
  -H "Content-Type: application/json" \
  -d '{"traineeId": 1, "trainerId": 4, "trainingName": "", "trainingDate": "2026-12-20T18:00:00", "trainingDurationMinutes": 5}'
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
