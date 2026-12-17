---
name: quarkus4-guidance
description: Use whenever writing, reviewing, or answering questions about Quarkus code, pom.xml / build.gradle, application.properties, tests, or Quarkus extensions in a project that is on Quarkus 4.x (4.0 released 2026-11-25). Quarkus 4 changes the Java baseline, Jackson, Hibernate, Panache/Quarkus Data, CDI, config keys, OpenTelemetry defaults and more. Your training data is most likely Quarkus 3, so consult this skill BEFORE generating any Quarkus code, even if the user never mentions the version.
---

# Quarkus 4 Guidance

Quarkus 4.0 was released on 2026-11-25 (4.0.1 followed). Most of what you know about Quarkus is Quarkus 3.x. Where this skill and your memory disagree, this skill wins. Where neither covers something, check the docs instead of guessing (see "Verify, don't guess").

## Step 0: confirm the project is on Quarkus 4

Check `quarkus.platform.version` / the BOM in `pom.xml` (or the Gradle properties). If it is 3.x, do NOT apply the substitutions below (3.40 and 3.33 are LTS lines and still maintained). Other Quarkus 4 signs: Java 21+ toolchain, `tools.jackson` imports, `quarkus-junit` (no "5"), `quarkus-data-hibernate`.

## Baseline

- **Java 21 is the minimum, Java 25 is recommended.** Java 17 is not supported. Never emit `maven.compiler.release=17`.
- Container images default to UBI 10.
- **Vert.x 5 + Netty 4.2.** `Future` is the only async abstraction; Vert.x callback-style APIs are gone. Plain Vert.x code and SmallRye Mutiny Vert.x bindings code may break. gRPC and reactive SQL clients are the most affected.
- **CDI 5.0, Jakarta REST 4 (RESTEasy 7), Jakarta Persistence 4.0, Jakarta Data 1.1.**
- **Hibernate ORM 8.0, Hibernate Reactive 5.1, Hibernate Search 9.0, Hibernate Validator 9.2.**
- **SmallRye Config 4.**
- Migration tooling: `quarkus update --stream=4.0` (CLI). Maven: `./mvnw io.quarkus.platform:quarkus-maven-plugin:4.0.1:update -N -Dstream=4.0`.

## Quarkus 3 habit -> Quarkus 4 replacement

| Quarkus 3 habit | Quarkus 4 |
|---|---|
| `com.fasterxml.jackson.databind.*`, `com.fasterxml.jackson.core.*` | `tools.jackson.databind.*`, `tools.jackson.core.*`. **Annotations do NOT move**: still `com.fasterxml.jackson.annotation.*` |
| `ObjectMapperCustomizer.customize(ObjectMapper)` | `JsonMapperBuilderCustomizer.customize(JsonMapper.Builder)` (also `JsonFactoryBuilderCustomizer`) |
| Expecting an `ObjectMapper` bean | Quarkus produces a `JsonMapper` bean. Injecting `ObjectMapper` still works (`JsonMapper extends ObjectMapper`); exact-type programmatic lookup may need changes |
| `quarkus-junit5`, `-junit5-mockito`, `-junit5-component` | `quarkus-junit`, `-junit-mockito`, `-junit-component`. The old `quarkus-junit5` relocation still works for now but will be dropped in a later 4.x |
| `quarkus-hibernate-panache-next` | `quarkus-data-hibernate` |
| `quarkus-webjars-locator` | `quarkus-web-dependency-locator` |
| `quarkus-hibernate-search-orm-coordination-outbox-polling` | `quarkus-hibernate-search-orm-outbox-polling` |
| `@io.quarkus.arc.DefaultBean` | `@jakarta.enterprise.inject.Reserve` (add `@Priority(0)` if the bean has no priority) |
| `@Startup` for plain eager beans | `@jakarta.enterprise.context.Eager` is the spec form. `@Startup` is NOT deprecated and covers more cases, so leave existing `@Startup` alone |
| `import.sql` | `schema.sql` (schema init) and/or `data.sql` (data loading). Never keep `import.sql` next to them |
| `quarkus.hibernate-orm.sql-load-script` | Deprecated. Use `quarkus.hibernate-orm.schema-management.init-script` and `quarkus.hibernate-orm.data-management.init-script` |
| `quarkus.hibernate-orm.database.generation` | `quarkus.hibernate-orm.schema-management.strategy` |
| `org.hibernate.jpa.QueryHints` | `org.hibernate.jpa.HibernateHints` / `org.hibernate.jpa.SpecHints` |
| `@NamedQuery` / `@NamedNativeQuery` for INSERT/UPDATE/DELETE | `@NamedStatement` / `@NamedNativeStatement` |
| `H2DatabaseTestResource` | Dev Services for H2 (set `quarkus.datasource.db-kind=h2`, no JDBC URL) |
| `@Blocking` / `@NonBlocking` on fault-tolerance guarded methods | Not recognized any more (build fails). Remove `@NonBlocking`; use MicroProfile `@Asynchronous` instead of `@Blocking` |
| `new OidcTenantConfig()` + setters | `OidcTenantConfig.builder()...build()`, read with accessors like `config.tenantId()` |
| `io.quarkus.oidc.client.OidcClientConfig` | `io.quarkus.oidc.client.runtime.OidcClientConfig.builder()` |
| Separate gRPC server on port 9000 | gRPC runs on the main HTTP server. Use `quarkus.http.port` / `quarkus.http.ssl-port`, TLS via `quarkus.http.ssl.*` |
| `quarkus.log.console.enable` (and `file`/`syslog`/`socket`) | `...enabled`. Many deprecated keys were removed, see the debugging skill |

## Jackson 3

- Quarkus 4 uses Jackson 3.1. Everything changed except annotations. Read the Jackson 3 migration guide for anything not listed here.
- Quarkus-level defaults that differ from Jackson 2 (properties under `quarkus.jackson.*`):
  - `fail-on-trailing-tokens=true`, `fail-on-null-for-primitives=true`, `default-view-inclusion=false`, `use-getters-as-setters=false` follow Jackson 3.
  - `fail-on-empty-beans` and `write-durations-as-timestamps` deliberately keep the Jackson 2 behavior.
- Flyway 13 and Kubernetes Client 8 also moved to Jackson 3. The Kubernetes customizer is now `KubernetesClientJsonMapperBuilderCustomizer`.

## Persistence

- **Match what the project already uses.** Classic Hibernate ORM with Panache, plain Hibernate ORM, and the new **Quarkus Data** (`quarkus-data-hibernate`, Jakarta Data repositories, `ManagedEntity` / `RecordEntity`) all exist. Do not migrate between them unprompted, and do not mix styles in one module.
- Quarkus Data: annotation processor is `quarkus-data-processor` (replaces `hibernate-processor`). Renames: package `io.quarkus.data.hibernate.stateless` -> `io.quarkus.data.hibernate.record`; `managedBlocking()` -> `managed()`, `statelessBlocking()` -> `record()`, `statelessReactive()` -> `recordReactive()`; `managedReactive()` is unchanged.
- Quarkus now assumes newer minimum DB versions at build time: PostgreSQL 16, MySQL 8.4, MariaDB 11.4, SQL Server 2022 (16), Oracle 23, Db2 12.1. For an older DB set `quarkus.datasource.db-version=<actual>` (build-time).
- Hibernate ORM 8 API changes: `Session.replicate()` / `ReplicationMode` removed; `StatelessSession.insert()` no longer returns the id; `org.hibernate.transform` removed (use `TupleTransformer`, constructor expressions, `@ConstructorResult`); `@GenericGenerator` changed form.
- Behavior: `get()` style lookups throw `EntityNotFoundException` when missing (use `find()` if you expect `null`, including in Hibernate Reactive); query result types are checked more strictly; flushing is graph-based, so SQL statement order can change.
- Hibernate Reactive: `query.setFlushMode(...)` takes `jakarta.persistence.QueryFlushMode` (e.g. `QueryFlushMode.NO_FLUSH`).
- Hibernate Search 9: `automaticIndexingSynchronizationStrategy(...)` -> `indexingPlanSynchronizationStrategy(...)`; `Search.toOrmQuery()` / `toJpaQuery()` removed.

## Config

- Property expressions are escaped with a backslash: `\${my.prop}` is a literal value, not an expression.
- Quarkus warns about unused config keys. After a 3 -> 4 move, a flood of "unrecognized configuration key" warnings usually means a removed deprecated key.
- Never invent property names. If unsure, search the docs.

## HTTP, REST, observability defaults

- A semicolon is no longer a query-parameter delimiter (`a=1;b=2` is one parameter). Restore with `quarkus.http.use-semicolon-as-query-param-delimiter=true`.
- A Quarkus REST Client `Response` / `RestResponse` can no longer be returned from a server endpoint.
- **OpenTelemetry**: metrics and logs are stable and on by default. Default OTLP protocol is `http/protobuf` on port **4318** (was gRPC on 4317). Default trace sampling is **10%** in prod/test (`parentbased_traceidratio`, arg `0.1d`; dev mode stays 100%). Several semantic-convention attribute names changed (e.g. `rpc.system` -> `rpc.system.name`, `deployment.environment` -> `deployment.environment.name`).
- Micrometer + OpenTelemetry both active gives a build warning about redundant metrics. Micrometer is still the recommended metrics instrumentation. Disable OTel metrics with `quarkus.otel.metrics.enabled=false` if you don't want both.
- `quarkus-micrometer-registry-prometheus` uses the Prometheus client v1.x (some metric names changed, e.g. `http_server_requests_duration_seconds` -> `http_server_requests_seconds`).

## New in Quarkus 4 worth using when relevant

- `quarkus-http3` extension (opt-in HTTP/3, also REST Client).
- All blocking REST endpoints on virtual threads: `quarkus.rest.blocking.signatures.execution.mode=virtual-thread` (build-time).
- `@Observed` / Observation API via `quarkus-observation` (metrics and traces from one instrumentation).
- CDI 5: `@Reserve`, `@Eager`, `@AutoClose`.
- Dev UI Observability dashboard (dev mode, no config).
- Native transport is configurable (epoll / kqueue / io_uring).

## Ecosystem caveat

Not everything has a 4.x release yet. As of 2026-11-25 these Platform members were still being migrated: Camel Quarkus, Quarkus Flow, Quarkus Google Cloud Services, Quarkus Operator SDK, Blaze-Persistence, Quarkus HTTP Problem. Quarkiverse extensions are being released for 4.0 gradually. Before adding a Quarkiverse extension, check that it has a Quarkus 4 compatible release. Never pin a 3.x-era extension version. Available for 4.0 at release: CXF 4.0, LangChain4j 2.0, MCP Server 2.0, Amazon Services 4.0, Vault 5.0, JMS 0.4, among others.

## Verify, don't guess

- Docs: `https://quarkus.io/guides/...` (latest). Avoid `/version/3.x/` URLs and pre-November-2026 blog posts or Stack Overflow answers for API details.
- Migration guide: https://github.com/quarkusio/quarkus/wiki/Migration-Guide-4.0
- Release notes: https://quarkus.io/blog/quarkus-4-0-released/
- If the Quarkus Agent MCP server is available, use its `search_docs` (version-aware RAG over the project's Quarkus version) and `get_skills` tools.

## Instructions for Claude

1. Confirm the Quarkus version first (Step 0). If unknown, ask or read the build file.
2. Target Java 21+ syntax and build settings.
3. Use `tools.jackson.*` imports, keeping `com.fasterxml.jackson.annotation.*` for annotations.
4. Use `quarkus-junit*` artifacts in tests, never `quarkus-junit5*` in new code.
5. Use `schema.sql` / `data.sql`, never `import.sql`; use the `schema-management` / `data-management` config keys.
6. Do not use `@DefaultBean` in new code; use `@Reserve`.
7. Don't invent config keys or artifact names. Verify against the docs or the migration guide.
8. Before suggesting an extension, check it has a Quarkus 4 release.
9. When fixing a startup or build error after an upgrade, load the `quarkus4-debugging` skill.
10. Don't suggest downgrading to 3.x as a fix unless the user wants it (3.40 LTS is supported until the end of September 2027).
