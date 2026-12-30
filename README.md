# Gym Spring Core

A gym management application on Spring Boot and Hibernate: trainees, trainers and trainings, stored in
PostgreSQL. The entity repositories use Spring Data JPA.

It runs as three services: the gym service itself, a Eureka discovery service, and an analytics service that
keeps monthly training totals per trainer. See [Modules](#modules) and [Training analytics](#training-analytics).

## Modules

Three Spring Boot applications in one repository:

| Module | Port | What it does |
|---|---|---|
| the repository root | 8080 | the gym service: trainees, trainers, trainings, authentication |
| `discovery-service/` | 8761 | Eureka service registry |
| `analytics-service/` | 8081 | monthly training totals per trainer, kept in memory |

The gym service keeps its sources at the repository root, where they have always been, so its history and its
diffs stay readable. `pom.xml` is therefore the gym service's own pom and not an aggregator, because Maven
refuses `<modules>` on a `jar` project. The aggregator lives in `all.xml` instead and names the three poms:

```xml
<modules>
    <module>pom.xml</module>
    <module>discovery-service</module>
    <module>analytics-service</module>
</modules>
```

An aggregator in a file other than `pom.xml`, whose module list names a pom file, is unusual but valid, and it
is what lets the gym sources stay in place. Build everything with `-f all.xml`; a plain `mvn` command still
builds only the gym service, exactly as before. In IntelliJ, add `all.xml` through
**Maven -> + -> Add Maven Project** to see all three modules at once.

The three services share no common module. Token validation, the trace id filter, the REST call log and the
problem-detail handler are duplicated in the analytics service on purpose, so that neither service depends on
the other's release.

## Requirements

- JDK 27
- Maven 3.9+
- Docker with Docker Compose

Run all commands from the project root folder.

## Launch

Each service is packaged as an executable jar with embedded Tomcat and runs in Docker, next to the database.
The jars are built inside the image, so Maven is not needed on the host to launch the application.

1. Build the three jars and the images, then start the database and the three services:

   ```bash
   docker compose up -d --build --wait
   ```

2. Stop everything when you are done:

   ```bash
   docker compose down
   ```

All three images come from the single `docker/Dockerfile`. Its first stage runs `mvn -f all.xml -DskipTests
package` on a `maven:3-eclipse-temurin-27` image; the three runtime stages, selected by `target:` in
`compose.yaml`, each copy one jar onto a `eclipse-temurin:27-jre` image. The stage is shared, so Maven runs once
per `--build`, and the local Maven repository is kept in a BuildKit cache mount, so later builds don't download
the dependencies again.

## REST API

The application serves a REST API on `http://localhost:8080`. Its documentation is generated from the code and is
available with the `local` and `dev` profiles, without a token:

| URL | Contents |
|---|---|
| `http://localhost:8080/swagger-ui.html` | Swagger UI: every endpoint with its rules, examples and errors. |
| `http://localhost:8080/v3/api-docs` | The same documentation as OpenAPI JSON. |

To call protected endpoints from Swagger UI:

1. Send `POST /auth/login` with the username and password of a [seed user](#seed-users).
2. Copy `accessToken` from the response.
3. Click **Authorize** and paste it, without the word `Bearer`.

The token decides which endpoints you can call (see [Access rules](#access-rules)).

To use the API in Postman, choose **Import** and paste the `/v3/api-docs` URL. Import again after the API changes.

### Access rules

Every user is either a trainee or a trainer. There is no admin role, so nobody can change another user's profile.

| Access | Endpoints |
|---|---|
| No token | `POST /auth/login`, `POST /trainees`, `POST /trainers` |
| Any token | `POST /auth/logout`, which logs out the token's user |
| Only the profile's owner | `DELETE /trainees` and every `/trainees/{id}` and `/trainers/{id}` endpoint |
| Any trainee | `GET /trainees`, `POST /trainees/trainings`, `GET /trainings/training-types` |
| Any trainer | `GET /trainers`, `GET /trainers/not-assigned`, `POST /trainers/trainings`, `POST /trainings` |

`{id}` is the id of the trainee or trainer profile, not the user id stored in the token. The application loads the
profile and compares its user with the token's user.

A token with the wrong role gets `403` with the problem type `access-denied`. A token of another user gets `403` with
the problem type `not-profile-owner`.

## Training analytics

The analytics service accumulates, per trainer, the total training minutes of every month. It never returns
them: there is no read endpoint, by design.

The gym service reports two things:

- `POST /trainings` succeeded: one `ADD` entry, to `POST /training-summaries`.
- `DELETE /trainees` succeeded: one `DELETE` entry per training the cascade removed, sent together to
  `POST /training-summaries/batch`. A trainee with no trainings reports nothing.

### When the call happens

The report is published as an application event inside the gym transaction and handled after that transaction
commits (`@TransactionalEventListener(phase = AFTER_COMMIT)`), on a task executor (`@Async`). So:

- the analytics service is never called for a transaction that rolled back;
- a failed call never rolls the gym transaction back and never becomes a 5xx for the gym's caller. The circuit
  breaker's fallback logs it as `AnalyticsUnavailableException`, by which time the request has already returned.

Because the call runs on a pool thread, everything request-scoped that it needs is captured into the event while
the transaction is still open: the trace id from the request attribute that `TraceIdFilter` sets, and the
access token from the authenticated principal (`@AuthenticationPrincipal Jwt`, whose `getTokenValue()` the
controller passes down). The listener puts the trace id back into the MDC of its own thread, so a single
`[traceId]` covers both services.

### Discovery and the circuit breaker

The client is a declarative HTTP interface, `AnalyticsClient`, with `@HttpExchange` and `@PostExchange`,
registered through `@ImportHttpServices`. Its base URL is `lb://analytics-service`: the `lb` scheme makes
`LoadBalancerRestClientHttpServiceGroupConfigurer` resolve the host with Spring Cloud LoadBalancer against
Eureka.

The circuit breaker is Spring Cloud CircuitBreaker over Resilience4J, configured as the `analytics` instance
under `resilience4j.circuitbreaker.instances`. Timeouts come from the client group itself
(`spring.http.serviceclient.analytics.read-timeout`) rather than from a Resilience4J time limiter, and
`spring.cloud.circuitbreaker.resilience4j.disable-thread-pool` is `true`, so the call stays on the thread that
holds the trace id instead of hopping to the breaker's own pool.

### Authentication

The analytics service validates the token the gym service forwards, with the same secret and the same
algorithm. It issues no tokens and has no login. Both `TRAINEE` and `TRAINER` are accepted, because the gym
service forwards whichever token its own caller sent: a trainer's for `POST /trainings`, a trainee's for
`DELETE /trainees`.

It cannot see revocation. `authentication_state` lives in the gym database, and the analytics service has no
access to it, so a token revoked by a logout, a password change, a deactivation or a deletion keeps working
there until it expires.

### Storage

`TrainerSummaryStorage` is a `ConcurrentHashMap` keyed by trainer username, holding `Year -> Month ->
AtomicLong` of minutes. `TrainerSummaryRepository` is a plain class over it. This is not a database:
everything is lost on restart, and it is meant to be replaced by a document store later. `ADD` adds the
duration to the month, `DELETE` subtracts it, and a `DELETE` for a trainer with no recorded summary is a `404`.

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
| `JWT_SECRET` | random value for local use |

`DB_PORT`, `SERVER_PORT` and `DEBUG_PORT` are the ports published on `localhost`.

The default configuration reads the `DB_*` variables from its environment and has no fallback values.
The `local` and `dev` profiles set the connection in their own files (see [Profiles](#profiles)).

`compose.yaml` runs the `gym-app` container with the `local` profile and sets `DB_HOST=postgres`, so the application
reaches the database over the Compose network. With this profile the application uses the hardcoded database name,
user, password and JWT secret, not the values from `.env`. If you change the `DB_*` values in `.env`, change
`application-local.yaml` too.

`JWT_SECRET` signs the access tokens and must be at least 32 characters long. Without a profile it has no default:
the application does not start without it. The value in `.env` is in the repository, so use it only for local development.

To run the application outside Docker, build the jar on the host, start only the database and run the jar with
the `local` profile:

```bash
mvn package
docker compose up -d --wait postgres
java -jar target/gym.jar --spring.profiles.active=local
```

### Schema and data

The database container creates the schema and loads the seed data itself. `compose.yaml` mounts
the `db/` folder into the container's `/docker-entrypoint-initdb.d/`, and PostgreSQL runs the
scripts there in alphabetical order:

| File | Contents |
|---|---|
| `01_schema.sql` | Creates the tables and the training types `FITNESS`, `BODY_BUILDING`, `CROSSFIT`. |
| `02_data.sql` | Seed users with their authentication state, trainees, trainers and trainings. |

The `authentication_state` table holds token versions and failed login attempts. It is deliberately separate from
`users`, as if it belonged to an external authentication service: `user_id` has no foreign key, and the application
creates and deletes the rows itself.

PostgreSQL runs these scripts only when the container starts with an empty database. If a
script fails, the container doesn't start. Restarting the application keeps the data. To reset
the database to the seed state, recreate the container:

```bash
docker compose down
docker compose up -d --wait
```

`docker compose stop` and `docker compose start` keep the existing data.

### Seed users

`02_data.sql` contains only BCrypt hashes. The passwords, for local use only:

| Username | Password | Role |
|---|---|---|
| `John_Smith` | `u1eg#UEoOe` | trainee |
| `John_Smith_1` | `6Zvz!FttA4` | trainee |
| `Mia_Wong` | `IJq7pIX@Ht` | trainee |
| `Kate_Green` | `0AoH%s1VFo` | trainee |
| `Anna_Lee` | `afJ8UpZ*uZ` | trainer |
| `Mark_Brown` | `HHK3fAZ-mb` | trainer |
| `Sara_Connor` | `Jb0k5n=SLq` | trainer |
| `Leo_Stone` | `Qm7t+v2XpL` | trainer |

### Schema validation

Hibernate doesn't change the schema. On start it checks that the entities match the tables
(`spring.jpa.hibernate.ddl-auto: validate`) and fails if they don't.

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
| `security.jwt-secret` | `${JWT_SECRET}` | Key that signs the access tokens. |
| `security.token-lifetime` | `15m` | How long an access token is valid. |
| `security.max-failed-attempts` | `3` | Wrong passwords in a row that lock the user and stop all the user's tokens. |
| `security.attempt-window` | `15m` | A failure later than this after the previous one starts the count again. |
| `security.lock-duration` | `5m` | How long a locked user cannot log in. Every login returns `429` during this time. |
| `security.public-post-paths` | see file | Paths that accept `POST` requests without a token. |
| `security.public-paths` | see file | Paths that accept any request without a token. |
| `spring.security.oauth2.resourceserver.jwt.authorities-claim-name` | `role` | Token claim that holds the user's role. Must match `TokenClaims.ROLE`. |
| `spring.security.oauth2.resourceserver.jwt.authority-prefix` | `ROLE_` | Prefix added to the role, so that `hasRole` finds it. |
| `cors.allowed-origins` | `${CORS_ALLOWED_ORIGINS}` | Websites that may call the API from a browser, separated by commas. |
| `cors.allowed-methods` | see file | HTTP methods allowed from those websites. |
| `cors.allowed-headers` | see file | Request headers allowed from those websites. |
| `problem-detail.type-base-uri` | `${PROBLEM_TYPE_BASE_URI}` | Base of the `type` URI in error responses. |
| `springdoc.*` | see file | API documentation. Off by default, on in the `local` and `dev` profiles. |
| `spring.datasource.hikari.connection-timeout` | `5000` | How long to wait for a database connection, in milliseconds. |
| `spring.jdbc.template.query-timeout` | `database-health.response-time-max` | Time limit for each health check query. |
| `database-health.response-time-max` | `1s` | Slowest database response that still counts as healthy. Use whole seconds. |
| `management.*` | see file | Which Actuator endpoints are exposed, how much detail they show, and support for `@Timed`. |
| `spring.jpa.open-in-view` | `false` | Keeps the Hibernate session inside the service transaction instead of the whole request. |
| `spring.jpa.hibernate.ddl-auto` | `validate` | What Hibernate does with the schema on start. |

Embedded Tomcat is configured with `server.*` properties (for example
`server.tomcat.threads.max`). Spring Boot binds them to `ServerProperties` and applies them to
Tomcat before it starts.

`RequestValidationTest` doesn't read this file: it sets the same limits in code. If you change a
`validation.*` value, change it in the test too.

### Profiles

`application.yaml` holds the defaults for stage and prod. They have no profile file: secrets, the database
connection, `CORS_ALLOWED_ORIGINS` and `PROBLEM_TYPE_BASE_URI` come from environment variables, and the
application does not start when one is missing. Health details are hidden.

`application-local.yaml` and `application-dev.yaml` override the defaults:

| Setting | `local` | `dev` | stage, prod |
|---|---|---|---|
| Database connection | `gym` as `gym_user`, hardcoded; host from `DB_HOST`, default `localhost` | `gym_dev` as `gym_dev_user`, hardcoded | `DB_*` variables |
| `security.jwt-secret` | hardcoded | hardcoded, different | `JWT_SECRET` |
| `security.token-lifetime` | `8h` | `15m` | `15m` |
| `security.attempt-window` | `1m` | `15m` | `15m` |
| `security.lock-duration` | `1m` | `5m` | `5m` |
| `cors.allowed-origins` | `http://localhost:3000` | `http://localhost:3000` | `CORS_ALLOWED_ORIGINS` |
| `problem-detail.type-base-uri` | `http://localhost:8080/problems/` | `http://localhost:8080/problems/` | `PROBLEM_TYPE_BASE_URI` |
| Health details | shown | shown | hidden |
| API documentation | on | on | off |
| Hibernate SQL in `logs/gym.log` | yes | yes | no |

Choose the profile with `--spring.profiles.active=local` or the `SPRING_PROFILES_ACTIVE` variable. There is no
default profile, so a forgotten setting never runs stage or prod with hardcoded secrets.

## Monitoring

Spring Boot Actuator exposes these endpoints. They don't require a token.

| Endpoint | Contents |
|---|---|
| `/actuator/health` | Overall status and the result of each check. Returns `503` when any check is `DOWN`. |
| `/actuator/metrics` | Names of all metrics. Add `/<name>` to see one. |
| `/actuator/prometheus` | All metrics in the Prometheus format. |

Custom health checks:

| Check | `DOWN` when |
|---|---|
| `databaseTables` | A table the application needs is missing. |
| `trainingTypes` | The `training_type` table has no rows. |
| `databaseResponseTime` | A simple query takes longer than `database-health.response-time-max`. |

When the database is unreachable, each database check waits for
`spring.datasource.hikari.connection-timeout`, so the endpoint answers after about 20 seconds.

Custom metrics, recorded while the application handles requests:

| Metric | Type | Labels | Meaning |
|---|---|---|---|
| `gym_registrations_total` | Counter | `role` | Registered trainees and trainers. |
| `gym_authentication_failures_total` | Counter | none | Rejected login attempts. |
| `gym_training_scheduling_seconds` | Timer | `class`, `method`, `exception` | Time taken to schedule a training. `exception` is `none` on success. |

`gym_training_scheduling_seconds` is recorded by the `@Timed` annotation on `TrainingService.addTraining`.

Each metric appears after its first event. Counters start from zero when the application restarts.

## Logging

Application logs go to the console (`docker logs gym-app`) and to `logs/gym.log`. Hibernate
SQL statements are logged only with the `local` and `dev` profiles, and only to `logs/gym.log`. Logging is
configured in `src/main/resources/logback-spring.xml`.

`compose.yaml` mounts the project's `logs/` folder as the application's `logs/` folder.

## Build

`docker compose up --build` builds the jars itself, so these commands are for running the tests or the jars on
the host.

Compile, run the tests and package all three executable jars:

```bash
mvn -f all.xml package
```

The jars are written to `target/gym.jar`, `discovery-service/target/discovery.jar` and
`analytics-service/target/analytics.jar`. Each contains all its dependencies and embedded Tomcat.

Build only the gym service, as before:

```bash
mvn package
```

Build without running the tests:

```bash
mvn -f all.xml package -DskipTests
```

## Tests

Unit tests are named `*Test` and don't need Docker or the database. Integration tests are named `*IT`.
The controller tests start the whole application with mocked repositories, so they don't need Docker or the
database. The repository tests need a running Docker, but not `docker compose`: Testcontainers starts temporary
`postgres:19` containers with the schema from `db/01_schema.sql` and removes them after the run.

The analytics service has no database, so none of its tests need Docker. The discovery service has no tests of
its own.

Run the unit tests of every service:

```bash
mvn -f all.xml test
```

Run the unit and integration tests of every service:

```bash
mvn -f all.xml verify
```

Run only the gym service's tests, as before:

```bash
mvn verify
```

Run one test class:

```bash
mvn test -Dtest=TraineeServiceTest
```

Run one integration test class, without the unit tests:

```bash
mvn verify -Dtest=NoUnitTests "-Dsurefire.failIfNoSpecifiedTests=false" "-Dit.test=TraineeControllerIT"
```

Run one test method:

```bash
mvn test -Dtest=TraineeServiceTest#switchActive_activeUser_deactivates
```

Test reports are written to `target/surefire-reports/` (unit tests) and `target/failsafe-reports/`
(integration tests).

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
