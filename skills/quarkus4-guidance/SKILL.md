---
name: quarkus4-guidance
description: Use whenever writing, reviewing, or answering questions about Quarkus code, pom.xml / build.gradle, application.properties, tests, Qute templates, or Quarkus extensions in a project that is on Quarkus 4.x (4.0 released 2026-11-25, 4.0.2 on 2026-12-10). Quarkus 4 changes the Java baseline, Jackson, Hibernate, Panache/Quarkus Data, CDI, gRPC, config keys, OpenTelemetry defaults and more. Your training data is most likely Quarkus 3, so consult this skill BEFORE generating any Quarkus code, choosing a Quarkus dependency or config key, or suggesting an upgrade, even if the user never mentions the version.
---

# Quarkus 4 Guidance

Quarkus 4.0 was released on 2026-11-25; 4.0.1 and 4.0.2 (2026-12-10, bugfixes) followed. Most of what you know about Quarkus is 3.x. Where this skill and your memory disagree, this skill wins. Where neither covers something, check the docs instead of guessing (see "Verify, don't guess").

Sources: the official Migration Guide 4.0 and the 4.0 release blog. Items not found in either are marked *(unverified)*.

## Step 0: confirm the project is on Quarkus 4

Check `quarkus.platform.version` / the BOM in `pom.xml` (or Gradle properties). If it is 3.x, do NOT apply the substitutions below (3.40 LTS is supported until end of Sept 2027, 3.33 LTS until end of March 2027). Other Quarkus 4 signs: Java 21+ toolchain, `tools.jackson` imports, `quarkus-junit` (no "5"), `quarkus-data-hibernate`.

## Baseline

- **Java 21 minimum, Java 25 recommended.** Java 17 is not supported. Never emit `maven.compiler.release=17`.
- Container images default to UBI 10.
- **Vert.x 5 + Netty 4.2.** `Future` is the only async abstraction; callback-style Vert.x APIs are gone. Plain Vert.x code and Mutiny Vert.x bindings may break; gRPC and reactive SQL clients are the most affected.
- **CDI 5.0, Jakarta REST 4 (RESTEasy 7, partial support in Quarkus REST), Jakarta Persistence 4.0, Jakarta Data 1.1, SmallRye Config 4.**
- **Hibernate ORM 8.0, Hibernate Reactive 5.1, Hibernate Search 9.0, Hibernate Validator 9.2, Flyway 13, Kubernetes Client 8** (the last two on Jackson 3).
- Upgrade tooling: `quarkus update --stream=4.0`. Maven without the CLI: `./mvnw io.quarkus.platform:quarkus-maven-plugin:<4.0.x>:update -N -Dstream=4.0`. Gradle: `./gradlew -PquarkusPluginVersion=<4.0.x> quarkusUpdate --stream=4.0`.

## Quarkus 3 habit -> Quarkus 4 replacement

| Quarkus 3 habit | Quarkus 4 |
|---|---|
| `com.fasterxml.jackson.databind.*`, `com.fasterxml.jackson.core.*` | `tools.jackson.databind.*`, `tools.jackson.core.*`. **Annotations do NOT move**: still `com.fasterxml.jackson.annotation.*` |
| `ObjectMapperCustomizer.customize(ObjectMapper)` | `JsonMapperBuilderCustomizer.customize(JsonMapper.Builder)`; also `JsonFactoryBuilderCustomizer`. Kubernetes: `KubernetesClientJsonMapperBuilderCustomizer` |
| Expecting an `ObjectMapper` bean | Quarkus produces a `JsonMapper` bean. Injecting `ObjectMapper` still works (`JsonMapper extends ObjectMapper`); exact-type programmatic lookup may need changes |
| `quarkus-junit5`, `-junit5-mockito`, `-junit5-component` | `quarkus-junit`, `-junit-mockito`, `-junit-component`. The `quarkus-junit5` relocation still works for now but will be dropped in a later 4.x |
| `quarkus-hibernate-panache-next` | `quarkus-data-hibernate` |
| `quarkus-webjars-locator` | `quarkus-web-dependency-locator` |
| `quarkus-hibernate-search-orm-coordination-outbox-polling` | `quarkus-hibernate-search-orm-outbox-polling` |
| `@io.quarkus.arc.DefaultBean` | `@jakarta.enterprise.inject.Reserve` (add `@Priority(0)` if the bean has none). `InjectableBean.isDefaultBean()` -> `Bean.isReserve()` |
| `@Startup` on plain eager beans | `@jakarta.enterprise.context.Eager` is the spec form, but `@Startup` is NOT deprecated and covers more cases: leave existing `@Startup` alone |
| `import.sql` | `schema.sql` (schema init) and/or `data.sql` (data). Never keep `import.sql` next to them |
| `quarkus.hibernate-orm.sql-load-script` | Deprecated. Use `quarkus.hibernate-orm.schema-management.init-script` and `...data-management.init-script` |
| `quarkus.hibernate-orm.database.generation` | `quarkus.hibernate-orm.schema-management.strategy` |
| `quarkus.hibernate-orm.log-session-metrics` | Removed. Use log category `org.hibernate.session.metrics` at DEBUG (see Persistence) |
| `org.hibernate.jpa.QueryHints` | `org.hibernate.jpa.HibernateHints` / `org.hibernate.jpa.SpecHints` |
| `@NamedQuery` / `@NamedNativeQuery` for INSERT/UPDATE/DELETE | `@NamedStatement` / `@NamedNativeStatement` |
| `H2DatabaseTestResource` | Dev Services for H2 (`quarkus.datasource.db-kind=h2`, no JDBC URL) |
| `@Blocking` / `@NonBlocking` on fault-tolerance guarded methods | Build fails. Remove `@NonBlocking`; use MicroProfile `@Asynchronous` instead of `@Blocking` (compatible mode: `@AsynchronousNonBlocking` instead of `@NonBlocking`) |
| `new OidcTenantConfig()` + setters/getters | `OidcTenantConfig.builder()...build()`, `builder(existing)` to copy, accessors like `config.tenantId()` |
| `io.quarkus.oidc.client.OidcClientConfig` | `io.quarkus.oidc.client.runtime.OidcClientConfig.builder()` |
| RESTEasy `io.quarkus.oidc.client.filter.OidcClientRequestFilter` | `@OidcClientFilter`, or `io.quarkus.oidc.client.resteasy.filter.OidcClientRequestFilter` |
| gRPC server on port 9000 | gRPC runs on the main HTTP server (see gRPC) |
| `io.micrometer.prometheus.PrometheusMeterRegistry` | `io.micrometer.prometheusmetrics.PrometheusMeterRegistry` |
| `quarkus.log.console.enable` etc. | `...enabled`. Many deprecated keys were removed: see `references/removed-config-keys.md` |

## Jackson 3

- Jackson 3.1. Everything changed except annotations. For anything not listed here read https://github.com/FasterXML/jackson/blob/main/jackson3/MIGRATING_TO_JACKSON_3.md
- `quarkus.jackson.*` defaults: `fail-on-trailing-tokens=true`, `fail-on-null-for-primitives=true`, `default-view-inclusion=false`, `use-getters-as-setters=false` follow Jackson 3. `fail-on-empty-beans=true` and `write-durations-as-timestamps=true` deliberately keep Jackson 2 behavior.
- Flyway 13.10 moved to Jackson 3; artifact `flyway-database-mongodb` is now `flyway-database-nc-mongodb`.

## Persistence

- **Match what the project already uses.** Classic Hibernate ORM (with Panache), plain ORM, and the new **Quarkus Data** (`quarkus-data-hibernate`, Jakarta Data repositories, `ManagedEntity` / `RecordEntity`) all exist. Do not migrate between them unprompted or mix styles in one module.
- Quarkus Data: annotation processor `quarkus-data-processor` replaces `hibernate-processor`. Renames: package `io.quarkus.data.hibernate.stateless` -> `...record`; `managedBlocking()` -> `managed()`, `statelessBlocking()` -> `record()`, `statelessReactive()` -> `recordReactive()`; `managedReactive()` unchanged.
- Quarkus assumes newer minimum DB versions at build time: PostgreSQL 16, MySQL 8.4, MariaDB 11.4, SQL Server 2022 (16), Oracle 23, Db2 12.1. For older DBs set `quarkus.datasource.db-version=<actual>` (build-time).
- **SQL init scripts**: `schema.sql` runs only when Hibernate creates the schema. `data.sql` runs whenever `data-management.strategy=create` (dev/test default only, even with Flyway/Liquibase), so keep it idempotent. In prod set `%prod.quarkus.hibernate-orm.data-management.strategy=create` explicitly if you need data loading. `no-file` disables either default file. Having `import.sql` together with `schema.sql`/`data.sql` fails the build.
- **Session metrics**: `quarkus.hibernate-orm.log-session-metrics` is removed. Enable with `quarkus.log.category."org.hibernate.session.metrics".level=DEBUG` and `.min-level=DEBUG`.
- **java.time**: vanilla ORM 8 passes `java.time` values directly to JDBC, but Quarkus overrides this to stay backward compatible. Do not set `quarkus.hibernate-orm.mapping.java-time.use-direct-jdbc=true` unless the user asks and has read Hibernate's migration notes (it interacts with `jdbc.timezone` and `mapping.timezone.default-storage`).
- Hibernate ORM 8 API: `Session.replicate()` / `ReplicationMode` removed (use `StatelessSession.upsert()`); `StatelessSession.insert()` no longer returns the id; `org.hibernate.transform` removed (use `TupleTransformer`, constructor expressions, `@ConstructorResult`); `@GenericGenerator` changed form; `AvailableHints.getDefinedHints()` replaces `QueryHints.getDefinedHints()`. OpenRewrite recipes exist for the `QueryHints` migration.
- Behavior: query result types checked more strictly; flushing is graph-based so SQL order can change (temporary opt-out: `quarkus.hibernate-orm.unsupported-properties."hibernate.flush.queue.type"=legacy`); `@ManyToOne`/`@OneToOne` are nulled when `@SQLRestriction` or `@FilterDef(applyToLoadByKey = true)` hides the target; unique constraints for sets with nullable elements may change in generated DDL (review before applying to an existing DB). `get()`-style lookups throw `EntityNotFoundException` (use `find()` for null), relevant mainly when upgrading from Quarkus <= 3.23.
- Validation constraints (`@NotNull`, `@Size`) still affect DDL only with `quarkus.hibernate-orm.validation.mode=ddl` (or auto with a Bean Validation provider). No extra setting needed.
- Hibernate Reactive: query-level `setFlushMode(...)` takes `jakarta.persistence.QueryFlushMode` (e.g. `NO_FLUSH`); `Mutiny/Stage.Session.currentTransaction()` now also detects externally started transactions, so don't assume non-null means `withTransaction()`.
- Hibernate Search 9: `automaticIndexingSynchronizationStrategy(...)` -> `indexingPlanSynchronizationStrategy(...)` (and `AutomaticIndexingSynchronizationStrategy` -> `IndexingPlanSynchronizationStrategy`); config `quarkus.hibernate-search-orm.indexing.plan.synchronization.strategy` (standalone: `quarkus.hibernate-search-standalone.indexing...`); `Search.toOrmQuery()` / `toJpaQuery()` removed; `automatic-indexing.enable-dirty-check` removed with no replacement; exceptions from property getters/constructors no longer wrapped the same way. Existing indexes need no reindex.
- Hibernate Validator 9.2 adds constraints such as `@PasswordPolicy`, `@PasswordStrength`, `@NotCompromised`, `@IBAN`, `@BIC`, `@NullOrNotBlank`, `@NullOrNotEmpty`.
- Redis: `RedisHostsProvider.getHosts()` now returns `Collection<URI>` (source compatible).

## Config

- Property expressions are escaped with a backslash: `\${my.prop}` is a literal, not an expression.
- `quarkus.vertx.use-async-dns` is now build-time.
- Removed deprecated keys show up as "unrecognized configuration key" warnings. Full old -> new list: `references/removed-config-keys.md`. Never invent property names.

## HTTP, REST, WebSockets

- `;` is no longer a query-parameter delimiter (`a=1;b=2` is one parameter). Restore with `quarkus.http.use-semicolon-as-query-param-delimiter=true` (management interface: `quarkus.management.use-semicolon-as-query-param-delimiter=true`).
- A REST Client `Response` / `RestResponse` can no longer be returned from a server endpoint. `SseEventSink.close()` now throws `IOException`.
- New in Jakarta REST 4: better `EntityPart` support, `UriInfo.getMatchedResourceTemplate()`, `MediaType.APPLICATION_JSON_PATCH_JSON` and `APPLICATION_MERGE_PATCH_JSON`.
- WebSockets Next: `BasicWebSocketConnector` no longer appends a trailing slash to the base URI; per-connection pending messages are limited (default 256, `quarkus.websockets-next.server|client.max-pending-messages`).
- **gRPC** now runs on the main HTTP server; the separate server and port 9000 are gone. Clients target `${quarkus.http.port}` (TLS: `${quarkus.http.ssl-port}`). Removed: `quarkus.grpc.server.port` -> `quarkus.http.port`; `...use-separate-server` (always embedded); `...ssl.certificate` -> `quarkus.http.ssl.certificate.files`; `...ssl.key` -> `quarkus.http.ssl.certificate.key-files`. Certificates must be filesystem paths (not classpath) and are not embedded in native executables.

## Qute and web UI (server-rendered HTML apps)

- `quarkus-webjars-locator` is now `quarkus-web-dependency-locator`.
- `quarkus.rest.qute.template-instance-non-blocking-type` was removed (no replacement).
- Quarkus Qute Web 3.4 is a Platform member for 4.0. The Quarkiverse Web Bundler has a 4.x line (4.0.0 on Maven Central) *(unverified for every 4.0.x patch)*: pin an explicit version and check the extension's release notes before upgrading Quarkus.
- npm packages via mvnpm use `org.mvnpm:<npm-name>` with `provided` scope when bundled.

## Observability

- OpenTelemetry metrics and logs are stable and ON by default when `quarkus-opentelemetry` or `quarkus-micrometer-opentelemetry` is present. With another Micrometer registry you get a build warning; disable one side with `quarkus.otel.metrics.enabled=false` (build-time). Micrometer remains the recommended instrumentation for automatic metrics.
- OTLP default is `http/protobuf` on **4318** (was gRPC on 4317). Protocol and port must match the collector.
- Default trace sampling is **10%** in prod/test (`parentbased_traceidratio`, arg `0.1d`; dev mode stays 100%). Back to 100%: `quarkus.otel.traces.sampler=parentbased_always_on` (build-time) or `quarkus.otel.traces.sampler.arg=1.0d` (runtime).
- `quarkus.otel.traces.enabled=false` now truly disables tracing (no spans, no propagation, no MDC data). The old "generate but don't export" behavior is `quarkus.otel.traces.exporter=none`.
- Semantic-convention renames: `rpc.system` -> `rpc.system.name`; `rpc.grpc.status_code` (long) -> `rpc.response.status_code` (string); `rpc.service` removed and `rpc.method` is now `service/method`; `db.connection_string` and `db.user` no longer emitted; `enduser.role` -> `user.roles` (array); resource `deployment.environment` -> `deployment.environment.name` (update `quarkus.otel.resource.attributes`).
- Micrometer-OpenTelemetry bridge: default time unit of `http.server.request.duration` / `http.client.request.duration` is now seconds.
- Prometheus client v1: counters are integers; reserved words renamed metrics (`jvm_info_total` -> `jvm_total`, `http_server_requests_duration_seconds` -> `http_server_requests_seconds`); trailing commas in tags removed; you can no longer create a metric with both SLOs and percentiles.
- `http.server.requests` is always registered with the same tags (Micrometer warns on mismatching tag names).

## Security

- Use builders for `OidcTenantConfig` / `OidcClientConfig` (see table). Removed OIDC TLS keys (`quarkus.oidc.tls.*`) and proxy keys: use the TLS Registry and `proxy-configuration-name`.
- Elytron: with multiple realms enabled the default realm is named `Quarkus`; override with `quarkus.security.elytron.default-realm-name`; every realm needs a unique name or the build fails.
- New: post-quantum key exchange via TLS registry (`quarkus.tls.key-exchange-groups`, `quarkus.tls.pqc-enforcement-policy`, `quarkus.tls.ssl-engine`), experimental SPIFFE client extension, new OIDC client auth options.

## Spring Boot properties compatibility

`@ConfigurationProperties` is now bound via SmallRye `@ConfigMapping`. Interfaces are rejected (use a class or `@ConfigMapping`); names are kebab-case by default (naming-strategy property removed: use `@ConfigMapping(namingStrategy = ...)`); fields are written directly and setters are not called; primitive fields without an initializer are now required; classes need a no-arg constructor; nested types bind as property groups (no custom `Converter`, no inline `host: x, port: y` values); one instance per class+prefix; `ignoreUnknownFields=false` now fails startup on unmapped properties under the prefix.

## Misc

- The Scala 2 extension was dropped from core (use the Quarkiverse Scala 3 extension).
- Avro 1.12.2 validates classes on deserialization: Avro-generated classes are trusted automatically; others need build-time `quarkus.avro.trusted-classes` / `quarkus.avro.trusted-packages`. `quarkus-messaging-pulsar` now depends on `quarkus-avro`.
- Structured access logs in ECS format are now properly ECS-formatted with the JSON logging extension.

## New in Quarkus 4 worth using when relevant

- `quarkus-http3` (opt-in HTTP/3 on the HTTPS port; also REST Client).
- One property to run blocking REST endpoints on virtual threads: `quarkus.rest.blocking.signatures.execution.mode=virtual-thread` (build-time; explicit `@Blocking` / `@NonBlocking` / `@RunOnVirtualThread` still win).
- `quarkus-observation` with `@Observed` (metrics and traces from one instrumentation).
- CDI 5: `@Reserve`, `@Eager`, `@AutoClose`.
- Dev UI Observability dashboard (dev mode, no config); configurable native transport (epoll / kqueue / io_uring).
- Quarkus Signals now integrates with OpenTelemetry, Micrometer and Security.
- `@CacheResult` supports Kotlin `suspend` functions. REST Client supports Unix domain sockets and JFR events.

## Ecosystem caveat

Not everything has a 4.x release yet. At the 4.0 release these Platform members were missing: Camel Quarkus, Quarkus Flow, Quarkus Google Cloud Services, Quarkus Operator SDK, Blaze-Persistence, Quarkus HTTP Problem. By 4.0.2 (2026-12-10) Camel Quarkus 4.0.0, Operator SDK 8.0.0, HTTP Problem 4.0.0 and MCP Server 3.0.0.Alpha1 are back; Flow, Google Cloud Services and Blaze-Persistence were still being migrated. Platform members at 4.0 included CXF 4.0, LangChain4j 2.0, Amazon Services 4.0, Vault 5.0, JMS 0.4, Qute Web 3.4. Quarkiverse extensions are being released for 4.0 gradually: before adding one, check it has a Quarkus 4 compatible release. Never pin a 3.x-era extension version. This list changes fast, so check the Platform BOM / extension page when it matters.

## Extension and tooling authors

Only read `references/extension-authors.md` when the task is writing a Quarkus extension, build step, or tooling plugin (removed `CodeGenProvider.inputExtension()`, `ExecUtil`, `ArtifactKey.gac()` and similar).

## Verify, don't guess

- Docs: `https://quarkus.io/guides/...` (latest). Avoid `/version/3.x/` URLs and pre-November-2026 blog posts or Stack Overflow answers for API details.
- Migration guide: https://github.com/quarkusio/quarkus/wiki/Migration-Guide-4.0
- Release notes: https://quarkus.io/blog/quarkus-4-0-released/
- If the Quarkus Agent MCP server is available, use its `search_docs` (version-aware docs search for the project's Quarkus version) and `get_skills` tools. Extensions can ship their own skills via `quarkus-skill.md`.

## Instructions for Claude

1. Confirm the Quarkus version first (Step 0). If unknown, ask or read the build file.
2. Target Java 21+ syntax and build settings (Java 25 for new projects).
3. Use `tools.jackson.*` imports, keeping `com.fasterxml.jackson.annotation.*` for annotations.
4. Use `quarkus-junit*` artifacts in tests, never `quarkus-junit5*` in new code.
5. Use `schema.sql` / `data.sql`, never `import.sql`; use the `schema-management` / `data-management` config keys.
6. Use `@Reserve`, not `@DefaultBean`, in new code. Leave existing `@Startup` alone.
7. Don't invent config keys or artifact names. Verify against the docs or the migration guide; for old keys check `references/removed-config-keys.md`.
8. Before suggesting an extension, check it has a Quarkus 4 release.
9. To upgrade a project, use `quarkus update --stream=4.0` on a clean git state and review the diff, rather than hand-editing versions.
10. For startup or build errors after an upgrade, load the `quarkus4-debugging` skill.
11. Don't suggest downgrading to 3.x as a fix unless the user wants it.
