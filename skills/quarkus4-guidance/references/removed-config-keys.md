# Config keys removed in Quarkus 4.0 (all were deprecated before 3.33)

Source: Migration Guide 4.0, "Config" section. `quarkus update` handles these automatically. If any is still set (application.properties, env, system properties, pom.xml), Quarkus 4 reports it as an unrecognized/unused key and the setting has no effect. Check every ConfigSource.

Contents: Core/native/logging/packaging, Hibernate ORM, Hibernate Search, OIDC/Keycloak, REST client and proxies, Redis/Infinispan/Mongo/mailer, Micrometer/health/swagger, HTTP/Vert.x/Kubernetes/misc.

## Core, native, logging, packaging

| Removed | Replacement |
|---|---|
| `quarkus.debug.dump-build-metrics` | `quarkus.builder.metrics.enabled` |
| `quarkus.snapstart.enable` | `quarkus.snapstart.enabled` |
| `quarkus.native.enable-vm-inspection` | `quarkus.native.monitoring.*` |
| `quarkus.native.resources.excludes` | `reachability-metadata.json` (Mandrel/GraalVM) |
| `quarkus.log.{console,file,syslog,socket}.enable` | `quarkus.log.{console,file,syslog,socket}.enabled` |
| `quarkus.log.{console,file,syslog}.async` | `quarkus.log.{console,file,syslog}.async.enabled` |
| `quarkus.log.console.json` | `quarkus.log.console.json.enabled` |
| `quarkus.package.create-appcds` | `quarkus.package.jar.aot.enabled` |
| `quarkus.package.appcds-builder-image` | `quarkus.package.jar.aot.builder-image` |
| `quarkus.package.appcds-use-container` | `quarkus.package.jar.aot.use-container` |
| `quarkus.package.jar.appcds.enabled` / `.use-aot` | `quarkus.package.jar.aot.enabled` |
| `quarkus.package.jar.appcds.builder-image` | `quarkus.package.jar.aot.builder-image` |
| `quarkus.package.jar.appcds.use-container` | `quarkus.package.jar.aot.use-container` |

## Hibernate ORM

| Removed | Replacement |
|---|---|
| `quarkus.hibernate-orm.database.generation` | `quarkus.hibernate-orm.schema-management.strategy` |
| `...database.generation.create-schemas` | `...schema-management.create-schemas` |
| `...database.generation.halt-on-error` | `...schema-management.halt-on-error` |
| `...database.globally-quoted-identifiers` | `...quote-identifiers.strategy` |
| `...batch-fetch-size` | `...fetch.batch-size` |
| `...max-fetch-depth` | `...fetch.max-depth` |
| `...metadata-builder-contributor` | `TypeContributor`, `FunctionContributor` or `AdditionalMappingContributor` |
| `...multitenant-schema-datasource` | `...datasource` |
| `...dialect.storage-engine` | `...dialect.mysql.storage-engine` or `...dialect.mariadb.storage-engine` |
| `...validation.enabled` | `...validation.mode` |
| `...log.bind-param` | `...log.bind-parameters` |
| `...log-session-metrics` | none; use log category `org.hibernate.session.metrics` (DEBUG) |
| `...sql-load-script` (deprecated, not removed) | `...schema-management.init-script` + `...data-management.init-script` |

## Hibernate Search

| Removed | Replacement |
|---|---|
| `quarkus.hibernate-search-orm.automatic-indexing.synchronization.strategy` | `quarkus.hibernate-search-orm.indexing.plan.synchronization.strategy` |
| `quarkus.hibernate-search-orm.automatic-indexing.enable-dirty-check` | none |

## OIDC and Keycloak

| Removed | Replacement |
|---|---|
| `quarkus.oidc.tls.verification`, `.trust-store-file`, `.trust-store-password`, `.trust-store-cert-alias`, `.trust-store-file-type`, `.trust-store-provider`, `.key-store-file`, `.key-store-file-type`, `.key-store-provider`, `.key-store-password`, `.key-store-key-alias`, `.key-store-key-password` | TLS Registry (https://quarkus.io/guides/tls-registry-reference/) |
| `quarkus.oidc.proxy.host` / `.port` / `.username` / `.password` | `quarkus.oidc.proxy.proxy-configuration-name` |
| `quarkus.oidc.authentication.pkce-secret` | `quarkus.oidc.authentication.state-secret` |
| `quarkus.keycloak.policy-enforcer.enable` | `quarkus.keycloak.policy-enforcer.enabled` |
| `quarkus.keycloak.policy-enforcer.paths.*.path` | `quarkus.keycloak.policy-enforcer.paths.*.paths` |

## REST client and proxies

| Removed | Replacement |
|---|---|
| `quarkus.rest-client.proxy-address`, `.proxy-user`, `.proxy-password`, `.non-proxy-hosts`, `.proxy-connect-timeout`, `*/mp-rest/proxyAddress` | `quarkus.rest-client.proxy-configuration-name` (per client: `quarkus.rest-client.*.proxy-configuration-name`) |
| `quarkus.rest-client.multipart.max-chunk-size` | `quarkus.rest-client.max-chunk-size` |
| `quarkus.rest.qute.template-instance-non-blocking-type` | none |
| `quarkus.smallrye-graphql-client.*.proxy-host` / `-port` / `-username` / `-password` | `quarkus.smallrye-graphql-client.*.proxy-configuration-name` |
| `quarkus.redis.*.proxy.host` / `.port` / `.username` / `.password`, `quarkus.redis.*.net.non-proxy-hosts` | `quarkus.redis.*.proxy-configuration-name` |

## Data stores, mail, cache

| Removed | Replacement |
|---|---|
| `quarkus.infinispan-client.server-list` | `quarkus.infinispan-client.hosts` |
| `quarkus.infinispan-client.auth-username` / `auth-password` | `quarkus.infinispan-client.username` / `password` |
| `quarkus.infinispan-client.near-cache-max-entries` | per-cache near cache configuration |
| `quarkus.infinispan-client.devservices.tracing.enabled`, `...tracing.exporter.otlp.endpoint` | Infinispan config files |
| `quarkus.mailer.ssl` | `quarkus.mailer.tls` |
| `quarkus.mailer.trust-all`, `.key-store`, `.key-store-password` | TLS Registry |
| `quarkus.mongodb.tls-insecure` | TLS Registry |
| `quarkus.mongodb.native.dns.use-vertx-dns-resolver` | none (resolver always used) |
| `quarkus.transaction-manager.unsafe-multiple-last-resources` | none (not recommended) |
| `quarkus.cache.redis.ttl` | `quarkus.cache.redis.expire-after-write` |

## Micrometer, health, swagger

| Removed | Replacement |
|---|---|
| `quarkus.micrometer.binder.vertx.match-patterns` / `ignore-patterns` | `quarkus.micrometer.binder.http-server.match-patterns` / `ignore-patterns` |
| `quarkus.smallrye-health.enable` | `quarkus.smallrye-health.enabled` |
| `quarkus.smallrye-health.context-propagation` | none (context always propagated) |
| `quarkus.swagger-ui.enable` | `quarkus.swagger-ui.enabled` |

## HTTP, Vert.x, Kubernetes

| Removed | Replacement |
|---|---|
| `quarkus.http.ssl.certificate.key-store-key-alias` | `quarkus.http.ssl.certificate.key-store-alias` |
| `quarkus.http.ssl.certificate.key-store-key-password` | `quarkus.http.ssl.certificate.key-store-alias-password` |
| `quarkus.http.ssl.certificate.key-store-key-password-key` | `quarkus.http.ssl.certificate.key-store-alias-password-key` |
| `quarkus.vertx.worker-pool-size` | `quarkus.vertx.event-loops-pool-size` or Vert.x defaults |
| `quarkus.kubernetes.init-task.image` | `quarkus.kubernetes.init-task-defaults.wait-for-container.image` |
| `quarkus.grpc.server.port` | `quarkus.http.port` |
| `quarkus.grpc.server.use-separate-server` | none (always embedded) |
| `quarkus.grpc.server.ssl.certificate` / `.key` | `quarkus.http.ssl.certificate.files` / `.key-files` |
| `quarkus.spring-boot-properties.configuration-properties-naming-strategy` | `@ConfigMapping(namingStrategy = ...)` on the class |

Also changed (not removed): `quarkus.vertx.use-async-dns` is now build-time.
