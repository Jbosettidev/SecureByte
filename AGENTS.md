# AGENTS.md — SecureByte

Instructions for coding agents working in this repository.

## 1. Source-first workflow

- **Inspect the actual source code before proposing or changing anything.** Start with the relevant classes, package structure, tests, `pom.xml`, and related configuration or migrations. Trace callers and relationships when needed.
- Treat the checked-out source and active configuration as the only source of truth. Do not rely on assumptions, memory, README badges, or external examples.
- Verify class names, methods, fields, routes, dependencies, and versions. Never invent project APIs or structure.
- Make the smallest change that meets the request. Preserve unrelated behavior, contracts, and naming.
- Do not assume existing code is wrong or change unrelated behavior. Report potential issues separately; modify them only when requested or within the task's scope.
- Clearly distinguish what was inspected, changed, and tested. Never claim success without evidence.

## 2. Architecture

- Base package: `com.example.demo`.
- Preserve domain names: `usuario`, `quiz`, `questao`, `fase`, `medalha`, `progresso`.
- Keep each domain in its own package. Follow the existing `Entity`, `Controller`, `Service`, and `Repository` organization; do not centralize entities or introduce a parallel architecture.
- Keep controllers focused on HTTP, services on business rules, and repositories on data access.
- Reuse existing classes. Before adding a class or package, explain why it is needed and why existing code cannot handle the responsibility.
- Avoid speculative abstractions, unnecessary dependencies, and unrelated refactors.

## 3. Security and privacy

Apply these rules when implementing or reviewing security-related work:

- Treat client input as untrusted. Validate it on the backend; frontend validation is supplementary.
- Enforce authorization on the server. Authentication alone does not grant access. For nested resources, verify the authenticated user may access the parent and child, and that their IDs are related.
- Never trust client-supplied ownership, roles, permissions, password hashes, internal status, score, level, or progress fields. Restrict updates to explicitly allowed fields.
- Inspect the current Spring Security configuration before changing access rules. Do not use broad `permitAll`, remove filters, disable CSRF, weaken sessions, or expose protected routes just to bypass an error.
- Never store plain-text passwords. Follow the configured password encoder and verify compatibility before changing it.
- Never return or log passwords, hashes, tokens, cookies, authorization headers, private keys, or secrets. Do not expose stack traces, SQL, internal paths, or infrastructure details to API clients.
- Keep credentials out of source code, commits, logs, tests, and documentation. Use the project's configuration approach and fake data in tests.
- Minimize personal data collected, stored, returned, and logged. Prevent access to another user's data unless explicitly authorized.
- Use parameterized queries. Do not concatenate untrusted input into SQL; allowlist dynamic sort and filter fields.
- Do not make storage buckets public to solve access problems. For uploads, validate file type and size and use least-privilege access.
- Do not add authentication flows, integrations, tracking, telemetry, or caching without a request and clear need.

## Security requirements for API changes

- New API routes require authentication by default. Public access must be an explicit exception for registration, login, and static assets.
- Resolve the active user from Spring Security `Authentication`; never accept a user ID from the client to choose the account being changed.
- Use request records/DTOs whenever binding a JPA entity would permit changing identity, credentials, roles, ownership, scores, progress, or other server-owned fields.
- Administrative writes require an explicit `ADMIN` authority. Add boundary tests for anonymous, regular-user, and admin requests.

## 4. Relationships, persistence, and JSON

- N:N without relationship data: use `@ManyToMany` and `@JoinTable` when suitable for the existing model.
- N:N with its own data (e.g. status, date, progress): use an association entity. Preserve `UsuarioMedalha` for the user-medal relationship and place it in the most relevant existing domain package.
- Review foreign keys, nullability, uniqueness, and data integrity when changing mappings.
- Avoid bidirectional JSON recursion. Follow the existing Jackson pattern; where `@JsonIgnoreProperties` is used, include `hibernateLazyInitializer` and `handler` when applicable.
- Jackson annotations do not provide authorization. Check that responses exclude sensitive or unauthorized fields.
- Avoid indiscriminate Lombok `@Data` on JPA entities; generated methods may traverse relationships or expose data.

### DTOs

- Do not introduce DTOs by default or refactor the whole API to use them.
- Use input/output DTOs when needed to prevent data exposure, mass assignment, or coupling the API to JPA entities. Explain the specific reason.
- Do not bind unrestricted request bodies to entities when clients could change IDs, credentials, roles, ownership, permissions, or server-controlled fields.
- Preserve direct entity responses when they are safe and consistent with the existing code.

## 5. REST conventions

- Use plural, lowercase resource names; no verbs in URLs. The HTTP method defines the operation.

```http
GET    /usuarios
GET    /usuarios/{id}
POST   /usuarios
PUT    /usuarios/{id}
DELETE /usuarios/{id}
GET    /usuarios/{usuarioId}/medalhas
GET    /usuarios/{usuarioId}/medalhas/{medalhaId}
```

- Use `/{id}` for a specific resource and `ResponseEntity` for controller responses.
- Preserve existing routes and response contracts unless the task requires a change.
- Use appropriate HTTP status codes. Verify a nested resource belongs to the specified parent.
- Never put passwords, tokens, or secrets in URLs.

## 6. Build and configuration

- Use Maven. Inspect `pom.xml`, the Maven wrapper, and active configuration to identify Java, Spring Boot, plugin, and dependency versions. Do not infer versions from badges or documentation.
- Do not add, remove, or upgrade dependencies, Java/Spring versions, plugins, or global configuration without a request or a necessary, explained reason.
- Before proposing a dependency, explain why existing libraries are insufficient and note relevant maintenance and security impact.
- Explain migration steps and data-loss risks before changing schemas or deleting data.

## 7. Testing and feasibility

**Test every code change before reporting it complete.**

- Run relevant tests and a Maven build/verification using the repository wrapper when available.
- Add or update tests for changed behavior. For security work, test relevant boundaries such as invalid input, missing resources, authorization failures, cross-user access, server-controlled fields, and sensitive response data.
- Never weaken or remove tests to get a passing build. Never use production data or credentials in tests.
- If tests cannot run, state exactly what was skipped and why. Static review is not a test.

For every proposed or supplied code snippet, report feasibility:

- **Feasible:** verified against the current source, dependencies, and configuration.
- **Feasible with caveats:** depends on stated changes, assumptions, or checks.
- **Not feasible:** conflicts with the implementation or creates an unacceptable technical or security risk.

Verify imports, signatures, versions, and dependencies before presenting code as ready to use. Inspect the repository first and label any remaining assumptions.

## 8. Completion report

Keep reports concise and factual:

```text
Changes: files changed and why.
Feasibility: Feasible / Feasible with caveats / Not feasible, with reason.
Tests: commands run, results, and anything skipped with reason.
Security: relevant controls applied and remaining risks.
```

Do not claim completion when relevant tests or builds fail. State the failure and remaining work.
