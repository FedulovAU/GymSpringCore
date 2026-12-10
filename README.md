# Gym Spring Core

A gym management application on Spring Core (no Spring Boot) and plain Hibernate: trainees,
trainers and trainings, stored in PostgreSQL.

## Requirements

- JDK 27
- Maven 3.9+
- Docker with Docker Compose

Run all commands from the project root folder.

## Launch

The application is packaged as a WAR and runs in Tomcat 11 in Docker, next to the database.

1. Build the WAR:

   ```bash
   mvn package
   ```

2. This step builds the Tomcat image with the WAR, then start the database and Tomcat:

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
above when they are not set. `compose.yaml` passes them to the Tomcat container. It sets
`DB_HOST=postgres` and `DB_PORT=5432` there, so Tomcat reaches the database over the
Compose network.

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
(`hibernate.hbm2ddl.database-action=validate`) and fails if they don't.

## Configuration

`src/main/resources/application.properties`. All properties are required: the app fails
to start if one is missing.

| Property | Default value | Meaning |
|---|---|---|
| `validation.training-duration-minutes-min` | `15` | Shortest allowed training, in minutes. |
| `validation.schedule-gap-minutes-min` | `15` | How many minutes from now a training can start at the earliest. |
| `validation.min-trainee-age` | `5` | Youngest allowed trainee age, in years. |
| `validation.password-min-length` | `10` | Shortest allowed password. |
| `db.driver`, `db.url`, `db.user`, `db.password` | see file | Database connection, built from the variables above. |
| `hibernate.entity-package` | `gym.data` | Package scanned for entities. |
| `hibernate.hbm2ddl.database-action` | `validate` | What Hibernate does with the schema on start. |
| `hibernate.physical-naming-strategy` | snake case | How Hibernate maps entity and field names to tables and columns. |

The port and the path prefix aren't application properties. Tomcat owns them: the port is
published by `compose.yaml` (`SERVER_PORT`), and the path is empty because the WAR is `ROOT.war`.

`RequestValidationTest` doesn't read this file: it sets the same limits in code. If you change a
`validation.*` value, change it in the test too.

## Logging

Application logs go to the console (`docker logs gym-tomcat`) and to `logs/gym.log`. Hibernate
SQL statements go only to `logs/gym.log`. Logging is configured in
`src/main/resources/logback.xml`.

`compose.yaml` mounts the project's `logs/` folder as Tomcat's `logs/` folder. That folder holds
`gym.log` and Tomcat's own logs: `catalina.<date>.log`, `localhost.<date>.log` and the access log.

## Build

Compile, run the tests and package the WAR:

```bash
mvn package
```

The WAR is written to `target/ROOT.war`. Its dependencies are in `WEB-INF/lib`, except the
Servlet API, which Tomcat provides (`provided` scope). The application has no `main` method and
no `web.xml`. It runs only in a servlet container.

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

Application: Tomcat runs with `catalina.sh jpda run` and always listens for a debugger on port
**5005** (`DEBUG_PORT`). It doesn't wait for one. Attach to `localhost:5005` while the
containers are running.

Tests: this command waits until a debugger attaches on port **5005**. Stop the Tomcat
container first, or change `DEBUG_PORT`, because both use the same port.

```bash
mvn test -Dmaven.surefire.debug
```
