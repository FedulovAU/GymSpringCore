# Gym Spring Core

A gym management application on Spring Boot and plain Hibernate (`SessionFactory`): trainees,
trainers and trainings, stored in PostgreSQL.

## Requirements

- JDK 27
- Maven 3.9+
- Docker with Docker Compose

Run all commands from the project root folder.

## Launch

The application is packaged as an executable jar with embedded Tomcat and runs in Docker, next to
the database.

1. Build the jar:

   ```bash
   mvn package
   ```

2. Build the application image with the jar, then start the database and the application:

   ```bash
   docker compose up -d --build --wait
   ```

3. Stop everything when you are done:

   ```bash
   docker compose down
   ```

## REST API

The application serves a REST API on `http://localhost:8080`. See [REST.md](REST.md) for
authentication, errors, and every endpoint with a request and response example.

## Database

### Connection

`compose.yaml` starts PostgreSQL in the `gym-db` container. Its database name, user, password
and port come from `.env`:

| Variable | Value |
|---|---|
| `DB_NAME` | `gym` |
| `DB_USER` | `gym_user` |
| `DB_PASSWORD` | `gym_pass` |
| `DB_PORT` | `5432` |
| `SERVER_PORT` | `8080` |
| `DEBUG_PORT` | `5005` |

`DB_PORT`, `SERVER_PORT` and `DEBUG_PORT` are the ports published on `localhost`.

The application reads the `DB_*` variables from its environment and falls back to the values
above when they are not set. `compose.yaml` passes them to the `gym-app` container. It sets
`DB_HOST=postgres` and `DB_PORT=5432` there, so the application reaches the database over the
Compose network.

To run the application outside Docker, start only the database and run the jar on the host:

```bash
docker compose up -d --wait postgres
java -jar target/gym.jar
```

### Schema and data

The database container creates the schema and loads the seed data itself. `compose.yaml` mounts
the `db/` folder into the container's `/docker-entrypoint-initdb.d/`, and PostgreSQL runs the
scripts there in alphabetical order:

| File | Contents |
|---|---|
| `01_schema.sql` | Creates the tables and the training types `FITNESS`, `BODY_BUILDING`, `CROSSFIT`. |
| `02_data.sql` | Seed users, trainees, trainers and trainings. |

PostgreSQL runs these scripts only when the container starts with an empty database. If a
script fails, the container doesn't start. Restarting the application keeps the data. To reset
the database to the seed state, recreate the container:

```bash
docker compose down
docker compose up -d --wait
```

`docker compose stop` and `docker compose start` keep the existing data.

Hibernate doesn't change the schema. On start it checks that the entities match the tables
(`hibernate.database-action: validate`) and fails if they don't.

## Configuration

`src/main/resources/application.yaml`. Spring Boot binds each section to a record annotated
with `@ConfigurationProperties` in `gym.configuration`. `@ConfigurationPropertiesScan` on
`GymApplication` registers these records as beans. Any property can also be set by an
environment variable, e.g. `SERVER_PORT` sets `server.port`.

| Property | Default value | Meaning |
|---|---|---|
| `server.port` | `${SERVER_PORT:8080}` | Port of the embedded Tomcat. |
| `spring.datasource.*` | see file | Database connection, built from the `DB_*` variables above. |
| `validation.training-duration-minutes-min` | `15` | Shortest allowed training, in minutes. |
| `validation.schedule-gap-minutes-min` | `15` | How many minutes from now a training can start at the earliest. |
| `validation.min-trainee-age` | `5` | Youngest allowed trainee age, in years. |
| `validation.password-min-length` | `10` | Shortest allowed password. |
| `validation.password-max-length` | `64` | Longest allowed password. |
| `problem-detail.type-base-uri` | `http://localhost:8080/problems/` | Base of the `type` URI in error responses. |
| `hibernate.entity-package` | `gym.data` | Package scanned for entities. |
| `hibernate.database-action` | `validate` | What Hibernate does with the schema on start. |
| `hibernate.physical-naming-strategy` | snake case | How Hibernate maps entity and field names to tables and columns. |

Embedded Tomcat is configured with `server.*` properties (for example
`server.tomcat.threads.max`). Spring Boot binds them to `ServerProperties` and applies them to
Tomcat before it starts.

`RequestValidationTest` doesn't read this file: it sets the same limits in code. If you change a
`validation.*` value, change it in the test too.

## Logging

Application logs go to the console (`docker logs gym-app`) and to `logs/gym.log`. Hibernate
SQL statements go only to `logs/gym.log`. Logging is configured in
`src/main/resources/logback.xml`.

`compose.yaml` mounts the project's `logs/` folder as the application's `logs/` folder.

## Build

Compile, run the tests and package the executable jar:

```bash
mvn package
```

The jar is written to `target/gym.jar`. It contains all dependencies and embedded Tomcat.

Build without running the tests:

```bash
mvn package -DskipTests
```

## Tests

The tests are unit tests and don't need the database.

Run all tests:

```bash
mvn test
```

Run one test class:

```bash
mvn test -Dtest=TraineeServiceTest
```

Run one test method:

```bash
mvn test -Dtest=TraineeServiceTest#switchActive_activeUser_deactivates
```

Test reports are written to `target/surefire-reports/`.

## Debug

Any JVM debugger that supports remote attach works.

Application: in Docker the JVM starts with a JDWP agent (`JAVA_TOOL_OPTIONS` in `compose.yaml`)
and always listens for a debugger on port **5005** (`DEBUG_PORT`). It doesn't wait for one.
Attach to `localhost:5005` while the containers are running.

Tests: this command waits until a debugger attaches on port **5005**. Stop the `gym-app`
container first, or change `DEBUG_PORT`, because both use the same port.

```bash
mvn test -Dmaven.surefire.debug
```
