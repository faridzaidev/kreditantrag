# Design decisions

## Optimistic locking

Loan applications carry a JPA `@Version`, and every `PUT` and transition must send the version the client last read. The entity compares it with its own version before changing anything, which catches edits based on an outdated screen; Hibernate's version check in the `UPDATE` statement catches the remaining race where two requests read the same row at the same moment. Both cases end as `409 STALE_VERSION`, and the frontend offers to reload. Pessimistic locks were not needed: conflicts are rare and a clear error is better than a blocked request.

## Transitions in the domain model

The workflow is defined once, in `LoanApplicationStatus.next(action)`, and the rules about who may run an action (role, creator, four-eyes principle, comment on reject) live in `LoanApplication` and `WorkflowAction`. This keeps the rules testable as plain unit tests without Spring and makes it impossible for a controller or service to bypass them. Five states and four actions do not justify a workflow engine or Spring Statemachine, which would add configuration that is harder to read than a `switch`.

## Liquibase with `ddl-auto=validate`

Liquibase owns the schema, with reviewed, versioned changesets that each have a rollback; Hibernate only validates at startup that the entities match. This avoids surprises from Hibernate generating DDL and lets the database enforce check constraints, the foreign key and the sequence for application numbers as a second line of defence. A Testcontainers test rolls back all changesets and applies them again. Since Spring Boot 4, Liquibase needs `spring-boot-starter-liquibase`; `liquibase-core` alone would no longer run at startup.

## Testcontainers instead of H2

Integration tests run against the same PostgreSQL major version as Docker Compose. H2 behaves differently in exactly the areas this project relies on: `timestamptz`, check constraints, sequences, `gen_random_uuid()` and locking under concurrent transactions. The concurrency test, in particular, is only meaningful against a real database. The cost is a running Docker daemon for `./mvnw verify`, which CI provides.

## Stateless security with two profiles

The API is stateless: no session and no cookies, so every request carries its credentials and CSRF protection can safely be disabled (a CSRF attack relies on the browser adding credentials automatically, which it does not do for an `Authorization` header set by our code). Profile `demo` uses HTTP Basic with in-memory users so the project runs without external services; profile `entra` validates Entra ID access tokens, including issuer and audience, and maps the `roles` claim. The authorization rules are shared by both profiles, and the application refuses to start unless exactly one is active, so demo users can never exist next to the real login. A 401 deliberately has no `WWW-Authenticate` header so browsers do not show their own login dialog.

## `allowedActions` from the server

Every response contains the actions the current user may run right now (and whether they may edit), computed by the same domain code that enforces the rules. The frontend simply renders one button per entry, so the four-eyes principle and the role rules are not duplicated in TypeScript and cannot drift apart. The server still checks every request; `allowedActions` only drives the UI.
