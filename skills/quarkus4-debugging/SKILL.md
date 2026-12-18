---
name: quarkus4-debugging
description: Use when diagnosing build, startup, runtime, or test failures in a Quarkus 4 project, especially after upgrading from Quarkus 3, or when errors mention Jackson packages, database version checks, import.sql, OTLP/4318, missing traces or metrics, gRPC port 9000, removed or unrecognized config keys, EntityNotFoundException, quarkus-junit5, SecurityException from Avro, or missing extensions. Make sure to use this whenever a Quarkus upgrade or "it worked on 3.x" problem is reported, even if the user does not mention Quarkus 4 explicitly.
---

# Quarkus 4 Debugging Guide

Sources: Migration Guide 4.0 (https://github.com/quarkusio/quarkus/wiki/Migration-Guide-4.0) and the 4.0 release blog. For the correct Quarkus 4 way of writing code, load `quarkus4-guidance`.

## Quick diagnostic checklist

Work through these in order; most upgrade problems are in the first few.

1. **Which Quarkus version actually resolves?** Check `quarkus.platform.version` and the resolved dependency tree (`./mvnw dependency:tree`). A mixed 3.x / 4.x classpath (e.g. an old Quarkiverse extension built for 3.x) gives confusing errors. Look for stray `com.fasterxml.jackson.core:jackson-databind`, `io.vertx` 4.x, `quarkus-junit5`.
2. **Is the JDK 21+?** Java 17 is not supported.
3. **Read the FIRST error or warning of the build.** Quarkus reports removed / unused config keys at build time.
4. **Was the project migrated with `quarkus update --stream=4.0`?** If not, run it on a clean git state and review the diff. It handles the items marked with a check mark in the migration guide (notably removed config keys).
5. **Find the matching section in the migration guide** (Jackson, Persistence, Observability, gRPC, Security, Spring Boot Properties, ...).
6. **Does every extension have a Quarkus 4 release?** Not all Platform / Quarkiverse extensions were ready at launch.
7. **Is the property build-time or runtime?** Build-time ones need a rebuild: `quarkus.datasource.db-version`, `quarkus.otel.traces.sampler`, `quarkus.otel.metrics.enabled`, `quarkus.avro.trusted-*`, `quarkus.rest.blocking.signatures.execution.mode`, `quarkus.vertx.use-async-dns`.

## Symptom -> cause -> fix

### Build / compile

| Symptom | Cause | Fix |
|---|---|---|
| `package com.fasterxml.jackson.databind does not exist`, `cannot find symbol ObjectMapperCustomizer` | Jackson 3 | Imports to `tools.jackson.databind` / `tools.jackson.core`; annotations stay in `com.fasterxml.jackson.annotation`; use `JsonMapperBuilderCustomizer` with `JsonMapper.Builder` |
| `cannot find symbol managedBlocking()` / `statelessBlocking()`, or package `io.quarkus.data.hibernate.stateless` missing | Quarkus Data renames | `managed()`, `record()`, `recordReactive()`; package `io.quarkus.data.hibernate.record`; recompile with `quarkus-data-processor` |
| `QueryHints` class not found | Removed in Hibernate ORM 8 | `HibernateHints` / `SpecHints`; `AvailableHints.getDefinedHints()` |
| `Session.replicate()` / `ReplicationMode` missing | Removed in ORM 8 | `StatelessSession.upsert()` where appropriate |
| `org.hibernate.transform` missing | Removed in ORM 8 | `TupleTransformer`, constructor expressions, `@ConstructorResult` |
| `@GenericGenerator(name=..., strategy=...)` fails | Changed form in ORM 8 | Update to the new form (Hibernate ORM 8 migration guide) |
| Mutation via `@NamedQuery` fails | Selection vs mutation split | `@NamedStatement` / `@NamedNativeStatement` |
| `Search.toJpaQuery()` / `toOrmQuery()` or `automaticIndexingSynchronizationStrategy` missing | Hibernate Search 9 | Use the Search query DSL; `indexingPlanSynchronizationStrategy(...)` |
| Build fails: both `import.sql` and `schema.sql`/`data.sql` present, or new and deprecated `sql-load-script` keys set | Ambiguous SQL init | Rename `import.sql` to `schema.sql` and/or `data.sql`; remove the deprecated key. Or set `quarkus.hibernate-orm.sql-load-script=no-file` to keep `import.sql` only as a stray file |
| Build fails on `@Blocking` / `@NonBlocking` on a fault-tolerance guarded method | SmallRye Fault Tolerance 7 | Remove `@NonBlocking`; use `@Asynchronous` instead of `@Blocking` (compatible mode: `@AsynchronousNonBlocking`) |
| Build fails on `@ConfigurationProperties` interface | Spring Boot properties layer reworked | Use a class, or `@io.smallrye.config.ConfigMapping` |
| `@ConfigurationProperties` field now required / setter not called / nested converter ignored | Binding now uses `@ConfigMapping` | Add initializers to primitive fields (or use wrappers/`Optional`); don't rely on setters; use nested property names (`servers.one.host=...`); add a no-arg constructor; for non-kebab names use `@ConfigMapping(namingStrategy = ...)` |
| Build fails: duplicate or unknown Elytron realm | Default realm rules | Give every realm a unique name; set `quarkus.security.elytron.default-realm-name` (default realm is `Quarkus`) |
| `new OidcTenantConfig()` / `new OidcClientConfig()` or its setters not found | Builders only | `OidcTenantConfig.builder()...build()`; `io.quarkus.oidc.client.runtime.OidcClientConfig.builder()` |
| `io.quarkus.oidc.client.filter.OidcClientRequestFilter` not found (RESTEasy) | Class removed | `@OidcClientFilter`, or `io.quarkus.oidc.client.resteasy.filter.OidcClientRequestFilter` |
| `io.micrometer.prometheus.PrometheusMeterRegistry` not found | Prometheus client v1 | `io.micrometer.prometheusmetrics.PrometheusMeterRegistry` |
| Artifact `quarkus-junit5` warning, or other relocation gone | Dropped relocations | `quarkus-junit`, `quarkus-junit-mockito`, `quarkus-junit-component`, `quarkus-web-dependency-locator`, `quarkus-data-hibernate`, `quarkus-hibernate-search-orm-outbox-polling` |
| Build error: Flyway MongoDB artifact missing | Renamed | `flyway-database-nc-mongodb` |
| Many "unrecognized configuration key" warnings | Deprecated keys removed (log `enable`, `database.generation`, `appcds.*`, `rest-client.proxy-*`, OIDC `tls.*`, ...) | Look up the key in `quarkus4-guidance/references/removed-config-keys.md` (usually `...enabled`, `schema-management.strategy`, `package.jar.aot.*`, `proxy-configuration-name`, TLS Registry) |
| `quarkus.hibernate-orm.log-session-metrics` warning | Removed | Log category `org.hibernate.session.metrics` at DEBUG (and `min-level=DEBUG`) |
| Extension author: `CodeGenProvider.inputExtension()`, `ExecUtil`, `ArtifactKey.gac()` missing | Deprecated APIs removed | See `quarkus4-guidance/references/extension-authors.md` |

### Startup

| Symptom | Cause | Fix |
|---|---|---|
| `Persistence unit '<default>' was configured to run with a database version of at least '16', but the actual version is '15.x'` | Higher default minimum DB versions (PG 16, MySQL 8.4, MariaDB 11.4, SQL Server 2022, Oracle 23, Db2 12.1) | Upgrade the DB, or rebuild with `quarkus.datasource.db-version=<actual>` (build-time). Last resort: `quarkus.hibernate-orm.database.version-check.enabled=false` |
| `data.sql` runs in dev/test against a Flyway/Liquibase-managed schema and duplicates rows | `data.sql` runs whenever `data-management.strategy=create` (dev/test default) | Make it idempotent, or `quarkus.hibernate-orm.data-management.strategy=none` |
| `data.sql` not executed in prod | Strategy defaults to dev/test only | `%prod.quarkus.hibernate-orm.data-management.strategy=create` |
| Unwanted `schema.sql` executed in prod | Default file name picked up | `%prod.quarkus.hibernate-orm.schema-management.init-script=no-file` |
| Generated DDL differs (unique constraints on sets with nullable elements) | Hibernate ORM 8 DDL change | Review generated schema before applying to an existing DB |
| `java.lang.SecurityException` during Avro deserialization | Avro 1.12.2 class validation | Build-time `quarkus.avro.trusted-classes` / `quarkus.avro.trusted-packages` (nested classes with `$`). In `@QuarkusIntegrationTest`, the test JVM needs its own trust (`org.apache.avro.SERIALIZABLE_PACKAGES` in Failsafe, or `ClassSecurityValidator.setGlobal(...)`) |
| Startup fails on configured default Elytron realm | No enabled realm has that name | Fix `quarkus.security.elytron.default-realm-name` |
| `@ConfigurationProperties` startup failure on unknown property | `ignoreUnknownFields=false` now means "fail on unmapped properties under the prefix" | Remove the stray property or set `ignoreUnknownFields=true` |

### Runtime behavior

| Symptom | Cause | Fix |
|---|---|---|
| JSON that used to parse is now rejected (trailing tokens, `null` into a primitive) | Jackson 3 defaults | Fix the payload, or `quarkus.jackson.fail-on-trailing-tokens=false` / `fail-on-null-for-primitives=false` (stopgap) |
| `@JsonView` response now omits un-annotated properties; collection getter no longer used as setter | Jackson 3 defaults | `quarkus.jackson.default-view-inclusion=true` / `use-getters-as-setters=true` (stopgap) |
| Programmatic lookup of `ObjectMapper` bean fails | Bean is now `JsonMapper` | Inject `ObjectMapper` (works) or look up `JsonMapper` |
| `EntityNotFoundException` where `null` was returned | `get()` semantics (ORM and Reactive) | Use `find()` if absence is expected |
| `@ManyToOne` / `@OneToOne` now `null` | ORM 8 nulls associations hidden by `@SQLRestriction` or `@FilterDef(applyToLoadByKey = true)` | Review the restriction/filter; it no longer throws or leaks the target |
| Query now fails on result type | Stricter result type checking | Fix the projection or the result class |
| Different SQL statement order, constraint violations on flush | Graph-based flushing | Review mappings. Temporary opt-out: `quarkus.hibernate-orm.unsupported-properties."hibernate.flush.queue.type"=legacy` |
| `java.time` / timezone storage behaves differently | You enabled `mapping.java-time.use-direct-jdbc` | Quarkus keeps backward-compatible behavior by default; remove the setting unless you followed Hibernate's migration notes |
| Reactive `currentTransaction()` non-null but no `withTransaction()` | Now detects externally started transactions | Review code that treats non-null as "started by me" |
| Hibernate Search tests assert a specific wrapped `SearchException` | Property getter/constructor exceptions no longer wrapped the same way | Update exception handling and assertions |
| `Failed to export spans ... Connection refused: localhost/127.0.0.1:4318` | OTLP default is now `http/protobuf` on 4318 | Point the collector at 4318, or set `quarkus.otel.exporter.otlp.protocol=grpc` and `...endpoint=http://localhost:4317` (per signal: `quarkus.otel.exporter.otlp.traces|metrics|logs.protocol/endpoint`) |
| Only ~10% of traces show up | New default sampler `parentbased_traceidratio` with `0.1d` (dev mode excluded) | `quarkus.otel.traces.sampler.arg=1.0d` (runtime), or `quarkus.otel.traces.sampler=parentbased_always_on` (build-time) |
| No trace IDs in logs / no context propagation with `quarkus.otel.traces.enabled=false` | A disabled tracer now does no work | Use `quarkus.otel.traces.exporter=none` to keep propagation and MDC without exporting |
| Build warning "Redundant metrics collection detected" | OTel metrics now on by default alongside a Micrometer registry | `quarkus.otel.metrics.enabled=false` (build-time), or drop one of the two |
| Dashboards / alerts broke | Prometheus client v1 renames (`http_server_requests_duration_seconds` -> `http_server_requests_seconds`, `jvm_info_total` -> `jvm_total`, integer counters); OTel semconv renames (`rpc.system` -> `rpc.system.name`, `rpc.grpc.status_code` -> `rpc.response.status_code` as a string, `rpc.method` now `service/method`, `enduser.role` -> `user.roles`, `deployment.environment` -> `deployment.environment.name`, `db.connection_string`/`db.user` gone) | Update queries (e.g. Tempo `span.rpc.system.name = "grpc"`) |
| OTel HTTP request duration values look 1000x smaller | Micrometer-OTel bridge now reports seconds, not ms | Adjust units in dashboards |
| gRPC client cannot connect on port 9000 | No separate gRPC server any more | Target `${quarkus.http.port}` (or `${quarkus.http.ssl-port}` for TLS); server TLS via `quarkus.http.ssl.certificate.files` / `key-files` with filesystem paths, not classpath resources |
| Query `a=1;b=2` yields one parameter | `;` is no longer a delimiter | `quarkus.http.use-semicolon-as-query-param-delimiter=true` (management interface: `quarkus.management.use-semicolon-as-query-param-delimiter=true`) |
| A config value with `${...}` behaves differently | SmallRye Config 4 escaping | `\${my.prop}` is a literal; unescaped `${my.prop}` is an expression |
| WebSocket client connects to `/endpoint` and the server expects `/endpoint/` | `BasicWebSocketConnector` no longer appends a trailing slash | Add the slash to the base URI you pass |
| WebSocket messages seem throttled | New per-connection limit of pending messages (default 256) | `quarkus.websockets-next.server|client.max-pending-messages` |
| Endpoint returning a REST Client `Response` is rejected | Security precaution | Map the data into your own response |
| `SseEventSink.close()` compile error about `IOException` | Now throws `IOException` | Handle or declare it |

## Useful commands

- Resolved dependency tree: `./mvnw dependency:tree`.
- Upgrade helper: `quarkus update --stream=4.0`.
- Dev mode logs show config warnings and Dev Services startup; the Dev UI has an Observability section in dev mode.

## Instructions for Claude

1. **Ask for the Quarkus version first** (`quarkus.platform.version`) and the JDK version.
2. **Ask for the first error or warning** of the build/startup log, not just the last stack trace.
3. Match the symptom to the tables above, then confirm against the migration guide section before proposing a fix.
4. Prefer the official replacement over a compatibility switch. Offer the switch (`fail-on-trailing-tokens=false`, `db-version`, legacy flush queue) as a stopgap and label it as one.
5. Remember build-time vs runtime properties (checklist item 7): build-time changes need a rebuild.
6. If an extension has no Quarkus 4 release, say so and suggest opening an issue in its repository (the Quarkus team asks to ping @gsmet there), instead of forcing a 3.x version in.
7. Don't recommend downgrading to Quarkus 3 unless asked (3.40 LTS is supported until end of Sept 2027).
