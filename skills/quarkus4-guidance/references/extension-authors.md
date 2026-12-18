# Quarkus 4 changes for extension and tooling authors

Only relevant when writing a Quarkus extension, deployment build step, or tooling plugin. Typical application developers are not affected. Source: Migration Guide 4.0, "For extension and Quarkus developers".

## Core (`io.quarkus.deployment`, `io.quarkus.runtime`)

| Removed / changed | Use instead |
|---|---|
| `CodeGenProvider.inputExtension()` | Override `inputExtensions()` and return `new String[] { "acme" }` |
| `Capability.SMALLRYE_REACTIVE_MESSAGING` | `Capability.MESSAGING` |
| `PackageTypeBuildItem`, `LegacyJarRequiredBuildItem`, `UberJarRequiredBuildItem` | A config customizer setting `quarkus.package.jar.type` (`legacy-jar` / `uber-jar`) plus a build-step validation |
| `LocaleProcessor.nativeImageUserLanguage()` / `nativeImageUserCountry()` (now private) | `LocalesBuildTimeConfig.defaultLocale()` |
| `io.quarkus.deployment.util.ExecUtil` | `smallrye-common-process` API |
| `MemorySize(BigInteger)` constructor, `MemorySizeConverter` | `MemorySize.of(...)` factory methods, `MemorySize.of(String)` |
| `TestWatchedFiles.setWatchedFilePaths(Map)`, `setWatchedFilesListener(Consumer)` | `setWatchedFilePaths(Map, List)`, `setWatchedFilesListener(BiConsumer)` |
| (new) Avro trust | Depend on `io.quarkus:quarkus-avro-spi` and produce `AvroTrustedClassBuildItem` for classes deserialized through Avro. No effect if `quarkus-avro` is absent |
| Vert.x callbacks | Vert.x 5 is `Future`-only. Prefer the new `ContextLocal` API over SmallRye Common's context storage |
| Dev UI modules | `quarkus-vertx-http-dev-ui-spi` -> `quarkus-devui-deployment-spi`; `quarkus-vertx-http-dev-ui-tests` -> `quarkus-devui-test-spi` |
| `quarkus-hibernate-panache-next-deployment`, `quarkus-webjars-locator-deployment`, `quarkus-junit5-config`, `quarkus-junit5-internal`, `quarkus-junit5-mockito-config`, `io.quarkus.junit5:junit5-virtual-threads` | `quarkus-data-hibernate-deployment`, `quarkus-web-dependency-locator-deployment`, `quarkus-junit-config`, `quarkus-junit-internal`, `quarkus-junit-mockito-config`, `io.quarkus.junit:junit-virtual-threads` (package `io.quarkus.test.junit.virtual`) |

Extensions can ship coding-agent guidance by adding a `quarkus-skill.md` file to their deployment module.

## Independent projects (bootstrap, devtools, ArC)

| Removed | Use instead |
|---|---|
| `QuarkusBootstrap.builder(Path)` | `QuarkusBootstrap.builder().setApplicationRoot(PathList.of(path))` |
| `AdditionalDependency.getArchivePath()` | `getResolvedPaths()` (returns `PathCollection`) |
| `CapabilityContract.providesCapabilities(String, String)`, `CapabilityContract(String, Collection)` | `CapabilityContract.of(extension, provides, requires)` and the 3-arg constructor |
| `ArtifactKey.gac(...)`, `gact(...)` | `ArtifactKey.of(groupId, artifactId, classifier, type)` (`null` type for gac) |
| `BootstrapDebug.DEBUG_CLASSES_DIR` / `DEBUG_TRANSFORMED_CLASSES_DIR` / `DEBUG_SOURCES_DIR` | `debugClassesDir()`, `transformedClassesDir()`, `debugSourcesDir()` |
| `CreateProject.quarkusMavenPluginVersion()` / `quarkusGradlePluginVersion()` | `quarkusPluginVersion(String)` |
| `QuarkusCodestartTestBuilder.standaloneExtensionCatalog(...)` | `withQuarkusBom(...)` / `setupStandaloneExtensionTest()` |
| `ObserverInfo.getId()` | `getUserId()` |

## Devtools (Maven plugin helpers)

`QuarkusBootstrapMojo.repositorySystem()` / `remoteRepositoryManager()` and `QuarkusBootstrapProvider.repositorySystem()` / `remoteRepositoryManager()` were removed. Use `repositorySystemSession()` where still available; there is no direct replacement for the others.
