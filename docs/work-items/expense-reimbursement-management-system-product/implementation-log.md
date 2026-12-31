# Implementation log

## T1 — Project skeleton and common web plumbing

```text
Reference: Expense Reimbursement Management System – Product Requirement Document (PRD) (space ~kislay_kaushal@epam.com)
Stage/Task: T1
Scope/Revision: T1 as described in impl-plan.md
Decision: approved — "APPPROVE ALL AND START THE WORK" (read as starting the only dependency-ready task)
Date: 2026-12-31
```

**Status (2026-12-31):** implemented; `mvn -f backend/pom.xml -B verify` passes. Not yet code-reviewed, accepted or committed.

### Versions (checked 2026-12-31)

| Item | Pinned | Source and what it showed |
|---|---|---|
| `spring-boot-starter-parent` | 4.2.1 | `https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-starter-parent/maven-metadata.xml` (lastUpdated 20261217154120): highest release without `-M`, `-RC`, `-SNAPSHOT` |
| Support for 4.2.x | GA, current | `https://api.spring.io/projects/spring-boot/releases` and `/generations`: open-source support to 2027-12-31, commercial to 2028-12-31 |
| Java and Maven compatibility | Java 17 to 27; Maven 3.6.3 or later | `https://docs.spring.io/spring-boot/system-requirements.html`; local Java 21.0.8 and Maven 3.9.11 are in range |
| `jacoco-maven-plugin` | 0.8.16 | `https://repo.maven.apache.org/maven2/org/jacoco/jacoco-maven-plugin/maven-metadata.xml` (lastUpdated 20261026104307): highest release |
| JaCoCo Java support | Java 21 official since 0.8.11; 0.8.16 up to Java 27 | `https://www.jacoco.org/jacoco/trunk/doc/changes.html` |

Managed by the parent (from `spring-boot-dependencies-4.2.1.pom` and `dependency:tree`): Spring Framework 7.1.1, Hibernate 7.4.18.Final, H2 2.5.252, Tomcat 11.0.30, Jackson 3.1.9, JUnit Jupiter 6.1.3.

### Files

Created under `backend/`:
- `pom.xml`
- `src/main/java/com/example/expense/ExpenseApplication.java`
- `src/main/java/com/example/expense/common/`: `ApiException`, `ApiExceptionHandler`, `CorrelationIdFilter`, `ErrorCode`, `ETags`, `Paging`, `ProblemErrorController`, `Problems`, `TimeConfig`
- `src/main/resources/`: `application.yml`, `application-local.yml`
- `src/test/java/com/example/expense/common/`: `ApplicationSetupTest`, `CorrelationIdFilterTest`, `ErrorHandlingTest`, `H2ConsoleDisabledTest`, `H2ConsoleLocalProfileTest`, `PagingTest`, `ProblemErrorControllerTest`, `ProbeController` (test-only endpoints)

Changed: `.gitignore` (added `backend/target/`; existing lines kept).

### Commands and results

| Command | Result |
|---|---|
| `curl` of Maven Central and Spring pages | First attempts failed with `Could not resolve host`; succeeded on retry |
| `mvn -f backend/pom.xml -B dependency:tree` | exit 0 |
| `mvn -f backend/pom.xml -B dependency:resolve` | exit 0 |
| `mvn -f backend/pom.xml -B verify`, first two runs | **Failed** before compiling: compiler-plugin dependencies not downloaded |
| `mvn -f backend/pom.xml -B -X compile` | **Failed**; root cause `java.net.UnknownHostException` for `repo.maven.apache.org` |
| `mvn -f backend/pom.xml -B verify`, next run (bounded retry loop) | passed: 39 tests, 0 failures, 0 errors, 0 skipped |
| `mvn -f backend/pom.xml -B test "-Dtest=com/example/expense/common/**/*Test"` | passed: 39 tests |
| `mvn -f backend/pom.xml -B verify`, final (finished 12:32:22+05:30) | **BUILD SUCCESS**: 39 tests, 0 failures, 0 errors, 0 skipped; "All coverage checks have been met" |

Coverage from `target/site/jacoco/jacoco.csv`: lines 96/99 = 96.97%; branches 35/43 = 81.40% (not gated).

Gate checks, run in a temporary copy outside the repository, then removed:
- Uncovered class in a `claim.domain` package: build failed (`ratio is 0.00, but expected minimum is 0.90`).
- Uncovered bulk class in `common`: build failed (`ratio is 0.59, but expected minimum is 0.80`).
- Failing `@Tag("perf")` test: not run by `verify`; run and failed with `test -Pperf`.

Smoke run of the packaged jar with no profile: started; `GET /h2-console/` returned 404 `application/problem+json` with `code` and `correlationId`; no WARN or ERROR log lines.

The `domain` rule matches no classes yet, so in this repository it passes with nothing to measure until a `domain` package exists.

### Deviations from the plan and architecture

1. `spring-boot-starter-webmvc` is used for "Spring Boot web": `spring-boot-starter-web` is deprecated in 4.2.1.
2. Added `spring-boot-h2console`: Boot 4 moved the H2 console auto-configuration into this module.
3. `spring-boot-starter-webmvc-test` is declared instead of `spring-boot-starter-test`, which it includes; Boot 4 moved MockMvc support there.
4. Added beyond the T1 step list: `ProblemErrorController` (same error format for failures outside controllers, NFR-06), `spring-boot-maven-plugin` (runnable jar), and the `perf` Surefire exclusion and profile (convention PL2).
5. No `application-test.yml` yet: T1 has no test-profile settings.
6. T1 status is recorded here only; `impl-plan.md` was left untouched as instructed.

No dependency outside architecture §1 was added (items 1 to 3 are Boot 4 module names for listed capabilities), and no architecture change was needed.

### Notes for later tasks

- T2: `Problems` is package-private. Security 401/403 handlers in `security` will need it made public or an equivalent in `common`.
- T2: `ApiExceptionHandler` catches `Exception`, so a Spring Security `AccessDeniedException` thrown from a controller or service would become 500. PL5 keeps role rules in the filter chain; any other use needs its own handler.
- T2: `H2ConsoleDisabledTest` runs with no profile, so it will need a test signing key once startup requires one.
- T2/T3: once entities exist, check that Hibernate's SQL error logging does not write stored values to the log (NFR-02). The 500 handler also logs full exception messages.

## T2 — Identity, authentication and audit core

```text
Reference: Expense Reimbursement Management System – Product Requirement Document (PRD) (space ~kislay_kaushal@epam.com)
Stage/Task: T2
Scope/Revision: T2 as described in impl-plan.md, including test and review fixes within its scope (task loop)
Decision: approved — "/sdlc-loop T2"
Date: 2026-12-31
```

T1 review findings 1 and 3-6 were outside T2; they were later approved for fixing (see "T1 — review fixes" below). Finding 2 (exception messages in logs) falls within T2 NFR-02.

**Status (2026-12-31):** implemented; `mvn -f backend/pom.xml -B verify` passes. Not yet code-reviewed, accepted or committed.

### What was built

- `POST /api/v1/auth/token` (BCrypt check, HS256 token, 30 minutes); the user is loaded on every request; 401 and 403 use the common problem format.
- `User` (version, unique `usernameKey`), seed users, immutable `AuditEntry`, finder-only repository, `AuditRecorder` (`MANDATORY`), `GET /api/v1/audit` (Auditor, paged, oldest first).
- Every log line passes through `common.logging.SanitisingLogFormatter`, which removes exception messages (types and frames kept) and then writes the built-in ECS JSON.

### Configuration needed to run

| Variable | Required in |
|---|---|
| `APP_JWT_SIGNING_KEY` (at least 32 bytes) | every profile except `local` and `test`, which generate a key per start |
| `APP_SEED_PASSWORD` | `local` and `test` |
| `APP_BOOTSTRAP_ADMIN_USERNAME`, `APP_BOOTSTRAP_ADMIN_PASSWORD` | every other profile |

Seed usernames in `local`/`test`: `admin`, `manager`, `employee`, `finance1`, `finance2`, `auditor`. Test-only passwords are in `src/test/resources/config/application.yml`; no signing key is committed.

### Files

Created under `backend/src/main/java/com/example/expense/`:
- `common/`: `CurrentUser`, `DevelopmentProfiles`, `MaxUtf8Bytes`, `MaxUtf8BytesValidator`, `PageResponse`, `Role`; `logging/` (`LogSanitiser`, `SanitisedEvent`, `SanitisedThrowable`, `SanitisingLogFormatter`); `seed/` (`SeedProperties`, `UserSeeder`)
- `org/`: `User`, `UserRepository`
- `audit/`: `AuditAction`, `AuditActor`, `AuditController`, `AuditEntry`, `AuditEntryRepository`, `AuditEntryResponse`, `AuditEvent`, `AuditQueryService`, `AuditRecordType`, `AuditRecorder`
- `security/`: `CurrentUserAuthentication`, `CurrentUserAuthenticationConverter`, `JwtProperties`, `ProblemSecurityHandler`, `SecurityConfig`, `SigningKeys`, `TokenController`, `TokenRequest`, `TokenResponse`, `TokenService`

Changed: `pom.xml`; `application.yml`; `common/ApiExceptionHandler`, `common/ErrorCode` (`UNAUTHORIZED`, `FORBIDDEN`), `common/Problems` (now public).

Tests created: `audit/AuditApiTest`, `audit/AuditRecorderTest`, `common/SecretsInLogsTest`, `common/logging/LogSanitiserTest`, `common/seed/DevelopmentSeedTest`, `org/UserPersistenceTest`, `security/AuthenticationTest`, `security/SigningKeysTest`, `security/StartupRequirementsTest`, and `src/test/resources/config/application.yml`.

T1 tests changed because every path now needs a token:
- `ErrorHandlingTest`, `PagingTest`, `CorrelationIdFilterTest`: run as a mock user.
- `ProblemErrorControllerTest`: the failing filter runs ahead of the security filters.
- `H2ConsoleDisabledTest`: supplies a random key; now expects 401 anonymously and 404 with a token; also checks that only the bootstrap Admin is seeded.
- `ErrorHandlingTest`: the log assertion used to require the exception message; it now requires the type and a stack frame and forbids the message.

### Commands and results

| Command | Result |
|---|---|
| `mvn -f backend/pom.xml -B -q dependency:resolve` | First attempt **failed** (hostname resolution for `repo.maven.apache.org`); second succeeded |
| `mvn -f backend/pom.xml -B test`, after the main code, before test updates | **Failed**: 39 tests, 17 failures, 1 error (401s and the missing key) |
| `mvn -f backend/pom.xml -B test`, with the new tests | **Failed**: 124 tests, 1 failure (the new container-log test also matched an INFO line; test corrected) |
| `mvn -f backend/pom.xml -B test "-Dtest=com/example/expense/<package>/**/*Test"` | passed: `security` 53, `org` 2, `audit` 12, `common` 57 |
| `mvn -f backend/pom.xml -B verify`, final (finished 15:05:34+05:30) | **BUILD SUCCESS**: 124 tests, 0 failures, 0 errors, 0 skipped; "All coverage checks have been met" |

Coverage from `target/site/jacoco/jacoco.csv`: lines 431/453 = 95.14%; branches 95/119 = 79.83% (not gated). The `domain` rule still matches no classes.

Smoke run of the packaged jar: without a profile or key it exited 1 and logged the reason; with `local` and a generated password, token and `GET /audit` returned 200, an anonymous call returned 401, and the log held no WARN or ERROR lines, no password, no token and only JSON lines.

### Deviations from the plan and architecture

1. Boot 4 module names: `spring-boot-starter-security-oauth2-resource-server`, and `spring-boot-starter-security-test` for `spring-security-test`. No dependency outside architecture §1.
2. Logging still uses the built-in ECS JSON, now behind a custom formatter class (architecture §8).
3. Added `GET /audit` paging response `{items, page, size, totalElements}` in `common.PageResponse`; the architecture does not define a list body.
4. `impl-plan.md` was left untouched as instructed; status is recorded here.

### Limits and notes for later tasks

- Exception messages are absent from all logs, including for diagnosis. Code that refuses to start must log its reason before throwing, as `SigningKeys` and `UserSeeder` do.
- The sanitiser finds exception text that belongs to an attached exception, is written as `package.TypeException: message`, or comes from Tomcat's servlet error line or Hibernate's JDBC loggers. A message logged on its own as plain text (for example `log.warn(ex.getMessage())`) is not detected: do not write that.
- A request to `POST /auth/token` that also carries an invalid bearer token gets 401.
- T3: password fields use `@MaxUtf8Bytes(MaxUtf8Bytes.PASSWORD)`; request records holding passwords must mask `toString`; role exclusivity (P6) and username uniqueness errors are not yet enforced beyond the database constraint.
- New audit actions and record types are added to `AuditAction` and `AuditRecordType`.

## T1 — review fixes

```text
Reference: Expense Reimbursement Management System – Product Requirement Document (PRD) (space ~kislay_kaushal@epam.com)
Stage/Task: T1
Scope/Revision: fix T1 review findings 1 and 3-6 (page upper bound, correlation id on filter failures, open-in-view test control, tab leak assertion, H2 console enforcement) plus any later findings in T1 scope (task loop)
Decision: approved — "/sdlc-loop T1 T2"
Date: 2026-12-31
```

T2 is already approved above by "/sdlc-loop T2" and was dispatched before this command; its fixes are covered by both.

**Status (2026-12-31):** fix round 1 implemented; `mvn -f backend/pom.xml -B verify` passes. The fixes are not yet re-reviewed, accepted or committed.

| Finding | Fix (under `common/`) | Test |
|---|---|---|
| 1 Page upper bound | `Paging` refuses `(long) page * size > Integer.MAX_VALUE` with `VALIDATION_FAILED` | `PagingTest` |
| 3 Uncorrelated ERROR line | `CorrelationIdFilter` leaves the id on the thread when the chain fails; new `CorrelationIdCleanup` request listener removes it | `ProblemErrorControllerTest`, including a failure after the response is committed |
| 4 `open-in-view` control | Test only | new `OpenInViewControlTest` |
| 5 Tab leak assertion | Test only: looks for the JSON-escaped form | `ErrorHandlingTest` |
| 6 H2 console enforcement | new `H2ConsoleGuard`: logs the reason and fails startup when the console is enabled without `local`, also under lazy initialisation | new `H2ConsoleGuardTest` |

For finding 3, the `sendError(500)` approach suggested by the review was not used: it would swallow the exception, could not handle a committed response, and would remove the container log line that T2's `SecretsInLogsTest` checks. A filter failure therefore still produces two ERROR lines, both with the id.

Results: **BUILD SUCCESS** (finished 15:12:28+05:30): 136 tests, 0 failures, 0 errors, 0 skipped; "All coverage checks have been met". Coverage: lines 448/470 = 95.32%; branches 103/127 = 81.10% (not gated).

Removal checks, in a temporary copy outside the repository: with each fix (or, for findings 4 and 5, the corrected assertion or bean name) undone, the matching test failed. Removing only the cleanup listener or only `@Lazy(false)` also failed a test.

## T1 — loop result (2026-12-31)

test-agent: PASS (136 tests, line coverage 95.32%). Code and security review of the fix round: no findings. Done, not yet accepted by the human.

## T2 — review fixes

```text
Reference: Expense Reimbursement Management System – Product Requirement Document (PRD) (space ~kislay_kaushal@epam.com)
Stage/Task: T2
Scope/Revision: fix round 1, two code review findings in audit/AuditApiTest (audit-trail snapshot; oldest-first ordering)
Decision: approved — "/sdlc-loop" (as relayed for this dispatch)
Date: 2026-12-31
```

**Status (2026-12-31):** implemented, test-only; no production defect found. Not yet re-reviewed, accepted or committed.

- `noRequestChangesTheAuditTrail` now compares every column of every entry and requires the table to be exactly unchanged.
- New `entriesAreSortedByTimeThenIdWhateverTheInsertionOrder` (US-13.AC1) inserts four entries by JDBC with ids out of time order, two at the same time, and rolls them back.

`mvn -f backend/pom.xml -B verify` (finished 15:33:33+05:30): **BUILD SUCCESS**, 137 tests, 0 failures, 0 errors, 0 skipped; "All coverage checks have been met". Coverage: lines 448/470 = 95.32%; branches 103/127 = 81.10% (not gated).

Mutation checks, in a temporary copy outside the repository, then removed:
- Ordering test failed with the sort set to `id`, to unsorted, and to `id` descending within equal times. Corrected in round 2: the claim that it also failed for `occurredAt` without the tie-break was not reliably true. test-agent saw that mutant fail 7 of 11 runs and pass 4, because SQL leaves tied rows unordered.
- Audit-trail test failed when a non-GET request appended an entry or changed `action`, `occurred_at`, `old_values` or `comment_text`. The `action` check first had to widen the column, which only permits `USER_CREATED` today.
- Control: with the previous id/username/new_values `containsAll` assertion, the `comment_text` mutant passed all 8 tests.

## T2 — review fixes, round 2

```text
Reference: Expense Reimbursement Management System – Product Requirement Document (PRD) (space ~kislay_kaushal@epam.com)
Stage/Task: T2
Scope/Revision: fix round 2, test-agent FAIL on the ordering test in audit/AuditApiTest (id tie-break not reliably caught)
Decision: approved — "/sdlc-loop" (as relayed for this dispatch)
Date: 2026-12-31
```

**Status (2026-12-31):** implemented, test-only; no production defect found. Not yet re-reviewed, accepted or committed.

- `entriesAreSortedByTimeThenIdWhateverTheInsertionOrder` keeps the row-order assertion and now also captures the `Pageable` passed to `AuditEntryRepository.findAll` (`@MockitoSpyBean`), requiring `occurredAt` ascending then `id` ascending.

`mvn -f backend/pom.xml -B verify` (finished 15:50:36+05:30): **BUILD SUCCESS**, 137 tests, 0 failures, 0 errors, 0 skipped; "All coverage checks have been met". Coverage: lines 448/470 = 95.32%; branches 103/127 = 81.10% (not gated).

Mutation checks (`-Dtest=AuditApiTest`), in a temporary copy outside the repository, then removed:
- Sort by `occurredAt` only: the ordering test failed 6 of 6 runs (in one run the rows came back in order and only the new sort assertion failed).
- Sort by `id` only: failed 6 of 6 runs.

## T2 — loop result (2026-12-31)

test-agent: PASS (137 tests, line coverage 95.32%; tie-break mutant caught in 5 of 5 runs). Code review of round 2: no findings. Two fix rounds used. Open Advisory and Info items are listed in the reviews. Done, not yet accepted by the human.
