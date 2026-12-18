# GymSpringCore

Gym management app: trainees, trainers, trainings.
Spring Boot 4 (embedded Tomcat), Spring Data JPA (Hibernate 7), PostgreSQL, JDK 27, Lombok, Maven.

- Build the executable jar: `mvn package`
- Run unit tests: `mvn test`
- Run unit and integration tests (needs Docker): `mvn verify`
- Run app (DB + app jar in Docker): `docker compose up -d --build --wait`

## Common rules

1. No defensive null checks.
2. Max line length is 120. Break long lines by extracting named local variables
   (`var request = new UpdateTrainer(...)`, then use `request`).
3. No comments in code (Java, SQL, config).
4. Mapping logic goes into a method of the appropriate mapper class.
   Validation goes into annotations on the DTO.
   Do not add private mapping or validation helpers to services.
5. Always ask before creating a new mapper class.
6. Never use wildcard imports, including static ones.
7. Constructor injection with `final` fields. Never `@Autowired`.
8. Group configuration properties into a `@ConfigurationProperties` record
   (see `ValidationConfigurationProperties`). No scattered `@Value` fields.
9. Never log private information (passwords, usernames, names, addresses, dates of birth).
   Log mostly ids.
10. CRUD operations work by id, unless explicitly stated otherwise.

## Persistence

1. The DDL in `db/01_schema.sql` is the source of truth. Hibernate entities must match it exactly.
2. State everything explicitly in mappings: table names, column names, join columns, join tables,
   unique constraints, foreign keys, and all constraint names.
3. Do not state `fetch = FetchType.EAGER` or `LAZY` when it equals the default for that relation. Omit it.
4. Entities are plain, no logic in entities except equals and hashcode.


## REST
1. Don't return trace id in responses. Only in Error details.

## Authorization

There is no admin role yet, only `TRAINEE` and `TRAINER`. Update this section when one is introduced.

1. Every service method behind a trainee, trainer or training endpoint, except registration,
   has `@PreAuthorize("hasRole('...')")`.
2. Only the owner can change or delete a profile. The controller passes `@CurrentUserId long userId` to the service,
   which compares it with the profile's `user.id` (see `getOwnedTrainee`, `getOwnedTrainer`)
   and throws `ProfileAccessDeniedException`.
3. `{id}` in a path is the trainee or trainer id, not the user id from the token. Never compare the two directly.
4. Profile and training lookups, `POST /trainings` and `GET /trainers/not-assigned` check only the role, not the owner.

## Project patterns

- Layers:
  - services coordinate the steps;
  - mappers convert between DTOs and entities. They only copy values, no business logic:
    the service computes new values (e.g. `user.getTokenVersion() + 1`) and passes them as arguments;
  - repositories are Spring Data interfaces extending `JpaRepository`:
    derived queries for simple lookups, `@Query` with JPQL for joins and fetches,
    `Specification`s for optional filters (see `TrainingSpecifications`).
- DTOs are records: requests in `gym.dto.request`, responses in `gym.dto.response`.
- Entities are in `gym.data` with the `*Entity` suffix.
- Updates build a copy of the entity in the mapper (`toUpdatedTrainee`, `toUpdatedUser`) and save it.
  Exception: entity collections are changed in place (`retainAll` / `addAll`),
  so Hibernate does not delete and reinsert all rows.
- Service method order:
  1. load the entity, or `orElseThrow(() -> new ProfileNotFoundException(...))`
  2. map, then save
  3. one `log.info("<method> completed, <name>Id={}.", ...)`
  4. return a response DTO
- Every service method is `@Transactional`; read-only methods use `readOnly = true`.
- Errors are custom `RuntimeException`s in `gym.service.exception`.
  Messages are full sentences ending with a period.
- Use `var` when the type is obvious from the right-hand side.

## Test rules

1. Tests are not exhaustive: usually one success case and one error case per method.
2. Every `when` has a matching `verify`, at least checking the call did or did not happen.
3. Inline `when` and `verify`. Do not extract them into helper methods.
4. A separate method for preparing a mock is fine when it is used a lot.
5. Never use `lenient()` or stubs a test path does not reach.
   Leave the stub out and assert with `verifyNoInteractions(...)` instead.
6. Check complex arguments with an `ArgumentCaptor` or `argThat(...)`.
7. Name tests `method_condition_expectedResult`,
   e.g. `changePassword_idOfOtherTrainee_throwsAndUpdatesNothing`.
8. Use `@ExtendWith(MockitoExtension.class)`. Mock collaborators;
   create real mapper instances in `@BeforeEach`.
9. Build test data from `private static final` constants and static factory methods (`trainee()`, `user()`).

### Integration tests

1. Name classes `*IT` and put them in the package of the class they test. Shared setup is in `gym.integration`.
2. Annotate with `@RepositoryIT` (rolls back) or `@ControllerIT` (real commits, tables cleaned before each test).
3. No mocks. Create data in the test with `TestEntities`; never rely on `db/02_data.sql`.
4. After a write request, check the result in the database.
