---
name: quarkus4-debugging
description: Use when diagnosing build, startup, runtime, or test failures in a Quarkus 4 project, especially after upgrading from Quarkus 3, or when errors mention Jackson packages, database version checks, import.sql, OTLP/4318, gRPC port 9000, removed config keys, EntityNotFoundException, quarkus-junit5, or missing extensions. Make sure to use this whenever a Quarkus upgrade or "it worked on 3.x" problem is reported, even if the user does not mention Quarkus 4 explicitly.
argument-hint: [description of the problem]
---

# Quarkus 4 Debugging Guide

## Quick diagnostic checklist

Work through these in order; most upgrade problems are in the first few.

1. **Which Quarkus version actually resolves?** Check `quarkus.platform.version` and the resolved dependency tree. A mixed 3.x / 4.x classpath (e.g. an old Quarkiverse extension built for 3.x) gives confusing errors.
2. **Is the JDK 21+?** Java 17 is not supported.
3. **Read the FIRST error or warning of the build.** Quarkus reports removed / unused config keys at build time.
4. **Was the project migrated with `quarkus update --stream=4.0`?** If not, run it on a clean git state and review the diff; it handles the items marked with a check mark in the migration guide.
5. **Find the matching section in the migration guide** (Jackson, Persistence, Observability, gRPC, Security, ...): https://github.com/quarkusio/quarkus/wiki/Migration-Guide-4.0
6. **Does every extension have a Quarkus 4 release?** Not all Platform / Quarkiverse extensions were ready at launch.

## Symptom -> cause -> fix

### Build / compile

| Symptom | Cause | Fix |
|---|---|---|
| `package com.fasterxml.jackson.databind does not exist`, `cannot find symbol ObjectMapperCustomizer` | Jackson 3 | Imports to `tools.jackson.databind` / `tools.jackson.core`; annotations stay in `com.fasterxml.jackson.annotation`; `JsonMapperBuilderCustomizer` with `JsonMapper.Builder` |
| `cannot find symbol managedBlocking()` / `statelessBlocking()`, or package `io.quarkus.data.hibernate.stateless` missing | Quarkus Data renames | `managed()`, `record()`, `recordReactive()`; package `io.quarkus.data.hibernate.record`; recompile with `quarkus-data-processor` |
| `QueryHints` class not found | Removed in Hibernate ORM 8 | `HibernateHints` / `SpecHints` |
| Mutation via `@NamedQuery` fails | Selection vs mutation split | `@NamedStatement` / `@NamedNativeStatement` |
| Build fails: both `import.sql` and `schema.sql`/`data.sql` present, or new and deprecated `sql-load-script` keys set | Ambiguous SQL init | Rename `import.sql` to `schema.sql` and/or `data.sql`; remove the deprecated key. Or set `quarkus.hibernate-orm.sql-load-script=no-file` to keep `import.sql` only as a stray file |
| Build fails on `@Blocking` / `@NonBlocking` on a fault-tolerance guarded method | SmallRye Fault Tolerance 7 | Remove `@NonBlocking`; use `@Asynchronous` instead of `@Blocking` |
| Build fails on `@ConfigurationProperties` interface | Spring Boot properties layer reworked | Use a class, or `@io.smallrye.config.ConfigMapping` |
| Build fails: duplicate or unknown Elytron realm | Default realm rules | Give every realm a unique name; set `quarkus.security.elytron.default-realm-name` |
| Artifact `quarkus-junit5` warning, or other relocation gone | Dropped relocations | `quarkus-junit`, `quarkus-junit-mockito`, `quarkus-web-dependency-locator`, `quarkus-data-hibernate` |
| Many "unrecognized configuration key" warnings | Deprecated keys removed (e.g. `quarkus.log.console.enable`, `quarkus.hibernate-orm.database.generation`, `quarkus.package.jar.appcds.*`, `quarkus.rest-client.proxy-address`) | Use the replacement from the migration guide's "Config" table (usually `...enabled`, `schema-management.strategy`, `package.jar.aot.*`, `proxy-configuration-name`) |

### Startup

| Symptom | Cause | Fix |
|---|---|---|
| `Persistence unit '<default>' was configured to run with a database version of at least '16', but the actual version is '15.x'` | Higher default minimum DB versions (PG 16, MySQL 8.4, MariaDB 11.4, SQL Server 2022, Oracle 23, Db2 12.1) | Upgrade the DB, or rebuild with `quarkus.datasource.db-version=<actual>` (build-time). Last resort: `quarkus.hibernate-orm.database.version-check.enabled=false` |
| `data.sql` runs in dev/test against a Flyway-managed schema and duplicates rows | `data.sql` runs whenever `data-management.strategy=create` (dev/test default) | Make it idempotent, or `quarkus.hibernate-orm.data-management.strategy=none` |
| `data.sql` not executed in prod | Strategy defaults to dev/test only | `%prod.quarkus.hibernate-orm.data-management.strategy=create` |
| Unwanted `schema.sql` executed in prod | Default file name picked up | `%prod.quarkus.hibernate-orm.schema-management.init-script=no-file` |
| `java.lang.SecurityException` during Avro deserialization | Avro 1.12.2 class validation | Build-time `quarkus.avro.trusted-classes` / `quarkus.avro.trusted-packages`. In `@QuarkusIntegrationTest`, the test JVM needs its own trust setting |

### Runtime behavior

| Symptom | Cause | Fix |
|---|---|---|
| JSON that used to parse is now rejected (trailing tokens, `null` into a primitive) | Jackson 3 defaults | Fix the payload, or `quarkus.jackson.fail-on-trailing-tokens=false` / `quarkus.jackson.fail-on-null-for-primitives=false` |
| `EntityNotFoundException` where `null` was returned | `get()` semantics (ORM and Reactive) | Use `find()` if absence is expected |
| Query now fails on result type | Stricter result type checking | Fix the projection or the result class |
| Different SQL statement order, constraint violations on flush | Graph-based flushing | Review mappings. Temporary opt-out: `quarkus.hibernate-orm.unsupported-properties."hibernate.flush.queue.type"=legacy` |
| `Failed to export spans ... Connection refused: localhost/127.0.0.1:4318` | OTLP default is now `http/protobuf` on 4318 | Point the collector at 4318, or set `quarkus.otel.exporter.otlp.protocol=grpc` and `...endpoint=http://localhost:4317` |
| Only ~10% of traces show up | New default sampler `parentbased_traceidratio` with `0.1d` (dev mode excluded) | `quarkus.otel.traces.sampler.arg=1.0d` (runtime), or `quarkus.otel.traces.sampler=parentbased_always_on` (build-time) |
| Build warning "Redundant metrics collection detected" | OTel metrics now on by default alongside a Micrometer registry | `quarkus.otel.metrics.enabled=false`, or drop one of the two |
| Dashboards / alerts broke | Prometheus client v1 renames (e.g. `http_server_requests_duration_seconds` -> `http_server_requests_seconds`, counters are integers); OTel semconv renames (`rpc.system` -> `rpc.system.name`, `rpc.grpc.status_code` -> `rpc.response.status_code` as a string) | Update queries; see migration guide "OpenTelemetry Semantic Convention Updates" |
| gRPC client cannot connect on port 9000 | No separate gRPC server any more | Target `${quarkus.http.port}` (or `${quarkus.http.ssl-port}` for TLS); server TLS via `quarkus.http.ssl.*` with filesystem paths, not classpath resources |
| Query `a=1;b=2` yields one parameter | `;` is no longer a delimiter | `quarkus.http.use-semicolon-as-query-param-delimiter=true` (and `quarkus.management....` for the management interface) |
| A config value with `${...}` behaves differently | SmallRye Config 4 escaping | `\${my.prop}` is a literal; unescaped `${my.prop}` is an expression |
| WebSocket client connects to `/endpoint` and the server expects `/endpoint/` | `BasicWebSocketConnector` no longer appends a trailing slash | Add the slash to the base URI you pass |
| Endpoint returning a REST Client `Response` is rejected | Security precaution | Map the data into your own response |

## Useful commands

- Resolved dependency tree: `./mvnw dependency:tree` (look for stray `com.fasterxml.jackson.core:jackson-databind`, `io.vertx` 4.x, or `quarkus-junit5`).
- Upgrade helper: `quarkus update --stream=4.0`.
- Dev mode logs show config warnings and Dev Services startup. The Dev UI has an Observability section in dev mode.

## Instructions for Claude

1. **Ask for the Quarkus version first** (`quarkus.platform.version`) and the JDK version.
2. **Ask for the first error or warning** of the build/startup log, not just the last stack trace.
3. Match the symptom to the tables above, then confirm against the migration guide section before proposing a fix.
4. Prefer the official replacement over a compatibility switch. Offer the switch (`fail-on-trailing-tokens=false`, `db-version`, legacy flush queue) as a stopgap and label it as one.
5. Remember build-time vs runtime properties: build-time ones (`quarkus.datasource.db-version`, `quarkus.otel.traces.sampler`, `quarkus.avro.trusted-*`, `quarkus.rest.blocking.signatures.execution.mode`) need a rebuild.
6. If an extension has no Quarkus 4 release, say so and suggest opening an issue in its repository, instead of forcing a 3.x version in.
7. Don't recommend downgrading to Quarkus 3 unless asked.
