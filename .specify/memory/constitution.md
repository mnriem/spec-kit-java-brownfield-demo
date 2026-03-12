<!--
Sync Impact Report
- Version change: N/A → 1.0.0 (initial ratification)
- Added principles:
  - I. API-Implementation Separation
  - II. Code Quality Standards
  - III. Testing Discipline
  - IV. User Experience Consistency
  - V. Performance & Concurrency
  - VI. Modular Extension Architecture
  - VII. Versioning & Release Cadence
- Added sections:
  - Quality Gates
  - Development Workflow
  - Governance
- Removed sections: none (initial constitution)
- Templates requiring updates:
  - .specify/templates/plan-template.md ✅ aligned (Constitution Check section present)
  - .specify/templates/spec-template.md ✅ aligned (no constitution-specific sections needed)
  - .specify/templates/tasks-template.md ✅ aligned (phase structure compatible)
- Follow-up TODOs: none
-->
# Piranha Project Constitution

## Core Principles

### I. API-Implementation Separation

Every module MUST maintain a strict boundary between its public API
and its implementation:

- API modules (`*-api`) contain ONLY interfaces, enums, constants,
  and default method implementations. They MUST NOT contain concrete
  classes with business logic.
- Implementation modules (`*-impl`) provide concrete classes that
  follow the `Default` + InterfaceName naming convention
  (e.g., `DefaultWebApplication` implements `WebApplication`).
- JPMS module declarations MUST use `exports` and `opens` for their
  primary package. API dependencies MUST use `requires transitive`
  so consumers inherit them automatically.
- New functionality MUST be introduced as an interface in the API
  module before any implementation is written.
- Circular dependencies between modules are prohibited. The
  dependency chain MUST flow: impl → api → upstream api.

**Rationale**: Clean separation enables multiple implementations
(e.g., six HTTP server backends), independent testability per module,
and binary compatibility verification via Clirr.

### II. Code Quality Standards (NON-NEGOTIABLE)

All source files MUST comply with the project's enforced quality
rules. The build MUST fail on violations:

- **Copyright header**: Every `.java` file MUST begin with the
  BSD-3-Clause copyright header (`Copyright (c) 2002-20XX
  Manorrock.com. All Rights Reserved.`).
- **Javadoc**: All public methods, fields, and classes MUST have
  Javadoc. `@param` tags MUST use descriptive sentences, not
  cryptic abbreviations. `@return` tag descriptions are enforced
  by Checkstyle when present.
- **Imports**: Star imports (`import foo.*`) are prohibited. Unused
  imports MUST be removed.
- **Declaration order**: Fields → Constructors → Methods. Overloaded
  methods MUST be grouped together.
- **Naming conventions**:
  - Variables MUST be named after what they represent, not their
    role (`callerPermissions`, not `rvalue` or `result`).
  - Collections use the plural of the element type (`users`, not
    `usrLst`). Loop variables use the singular (`user`, not
    `curUsr`).
  - No Hungarian notation for any variable.
  - Constants MUST use `UPPER_SNAKE_CASE`.
- **Conditional blocks**: Guard clauses MUST handle error cases
  early (`if (x == null) throw ...`) instead of wrapping the happy
  path in a deep `if` block. Consecutive `if` blocks that return
  MUST NOT use `else`.
- **Defaults**: Instance variables MUST NOT be initialized to their
  Java default values (`0`, `null`, `false`).
- **Formatting**: Spaces only (no tabs), 4-space indentation,
  160-character max line width, 120-character max comment width.
- **Annotations**: `@Override` MUST be present on every overriding
  method. `@Deprecated` MUST be accompanied by `@deprecated`
  Javadoc tag.

**Rationale**: Checkstyle 10.x enforcement on every build ensures
uniform readability across 50+ modules contributed by multiple
developers.

### III. Testing Discipline

Every module MUST maintain test coverage enforced by JaCoCo with
build-breaking thresholds:

- **Framework**: JUnit 5 (Jupiter) is the sole test framework.
  Assertions MUST use `org.junit.jupiter.api.Assertions` static
  methods. Third-party assertion libraries (AssertJ, Hamcrest) are
  not used.
- **No mocking frameworks**: Tests MUST create real object instances
  using builders (`DefaultWebApplicationBuilder`,
  `EmbeddedPiranhaBuilder`) or direct instantiation. Test fixtures
  MUST be static inner classes named `Test` + purpose + type
  (e.g., `TestAddFilterServlet`).
- **Test naming**: Classes follow `[ClassName]Test.java` (unit) or
  `[ClassName]IT.java` (integration). Methods follow
  `test[FeatureName]()` with numbered variants for multiple
  scenarios (`testAddFilter()`, `testAddFilter2()`).
- **Coverage thresholds** (JaCoCo, build fails on violation):
  - Critical modules (embedded, single, datasource, policy,
    welcomefile): ≥99% instruction coverage, 0 missed classes.
  - Core implementation: ≥69% instruction, ≥57% branch coverage.
  - Extension modules: Per-module thresholds, never below the
    configured minimum.
- **Integration testing**: `*IT.java` tests run via Maven Failsafe
  in the `integration-test` phase. Integration tests use
  `java.net.http.HttpClient` for HTTP assertions and
  `FreePortFinder` for dynamic port allocation.
- **TCK compliance**: Jakarta EE TCK tests run via Arquillian
  managed containers under the `test` and `external` Maven
  profiles. TCK failures are release blockers.
- **Structure**: Tests follow Arrange-Act-Assert. Builder pattern
  MUST be used for complex test setup. `throws Exception` on
  method signatures is acceptable for test simplicity.

**Rationale**: Real-object testing catches integration bugs that mocks
hide. TCK compliance ensures Jakarta EE specification conformance,
which is the project's core value proposition.

### IV. User Experience Consistency

All distribution models (Embedded, Micro, Single, Server) MUST
provide a consistent, predictable developer experience:

- **Builder API**: Every distribution MUST expose a fluent builder
  implementing `PiranhaBuilder<T>` with method chaining. Builders
  MUST be the primary entry point for programmatic configuration.
- **Configuration consistency**: `PiranhaConfiguration` MUST be the
  single configuration abstraction across all distributions. Type-
  safe accessors (`getBoolean`, `getInteger`, `getString`) MUST be
  used instead of raw string maps.
- **Lifecycle predictability**: `WebApplication` MUST follow the
  defined state machine: `SETUP → DECLARED → INITIALIZED →
  SERVICING → ERROR`. State transitions MUST be enforced; illegal
  transitions MUST throw.
- **Extension transparency**: Extensions MUST be discoverable via
  `ServiceLoader<WebApplicationExtension>` or explicit programmatic
  registration. Extension ordering MUST be deterministic (explicit
  composition via `WebApplicationExtensionContext.add()`).
- **Error reporting**: Error pages MUST be resolvable by status
  code and exception type with hierarchical exception matching
  (walking the superclass chain). `ServletException` root causes
  MUST be unwrapped automatically.
- **Minimal startup**: The simplest use case
  (`java -jar piranha-dist-XXX.jar --war-file app.war`) MUST work
  without additional configuration.

**Rationale**: Users choose between Embedded, Micro, and Server
distributions for different deployment contexts. Consistent APIs
across distributions reduce cognitive overhead and migration cost.

### V. Performance & Concurrency

Code MUST be designed for concurrent, cloud-native execution:

- **Thread safety**: Shared mutable state MUST use
  `ConcurrentHashMap` (not `HashMap`) for servlet mappings,
  sessions, and attributes. Request-scoped isolation MUST use
  `InheritableThreadLocal`. Synchronized blocks MUST be used
  sparingly and only where concurrent collections are insufficient
  (e.g., session creation/destruction).
- **Virtual threads**: Virtual thread support (`VirtualHttpServer`)
  MUST remain a first-class option. New HTTP server features MUST
  NOT assume platform threads. Blocking operations in request
  processing MUST NOT pin virtual threads (avoid `synchronized` in
  hot paths; prefer `ReentrantLock` where locking is required).
- **HTTP server abstraction**: The `HttpServer` interface MUST
  remain implementation-agnostic. New HTTP backends (Netty, Grizzly,
  Undertow, JDK, Virtual) MUST implement the same `HttpServer`,
  `HttpServerRequest`, and `HttpServerResponse` interfaces without
  leaking backend-specific APIs.
- **Lazy initialization**: Features and modules MUST be created on
  first access where startup cost is non-trivial. Module reference
  caching MUST be used to avoid repeated descriptor resolution.
- **Resource management**: Server sockets MUST have
  `SO_TIMEOUT` configured (default 60s) to prevent indefinite
  thread hangs. Thread pools MUST be shut down during server stop.

**Rationale**: Piranha targets cloud deployments where startup time,
memory footprint, and concurrent request handling directly impact
cost and user experience.

### VI. Modular Extension Architecture

Extensions MUST follow the established SPI-based composition model:

- **Extension contract**: Every extension MUST implement
  `WebApplicationExtension` with optional `extend(context)` and
  `configure(webApplication)` methods. Default (no-op)
  implementations are inherited from the interface.
- **Composition over inheritance**: Composite extensions (e.g.,
  `ServletExtension`) MUST register sub-extensions via
  `context.add()` rather than using class inheritance. Ordering of
  sub-extensions MUST be explicit and deterministic.
- **Discovery**: Extensions are discovered via
  `META-INF/services/cloud.piranha.core.api.WebApplicationExtension`
  for classpath deployments, or via reflection-based instantiation
  for modular (JPMS) deployments.
- **Module boundaries**: Each extension MUST be a separate Maven
  module with its own `pom.xml`, `module-info.java`, and test
  suite. Extensions MUST declare only the dependencies they
  actually require.
- **Feature composition**: Higher-level features
  (`HttpFeature`, `WebAppFeature`) compose extensions and
  lifecycle hooks. Feature selection happens at runtime via class
  name configuration, enabling distribution-specific profiles.

**Rationale**: 37+ extensions demonstrate the pattern works at scale.
Explicit composition prevents ordering surprises that plague
annotation-scanning and auto-configuration approaches.

### VII. Versioning & Release Cadence

The project follows calendar-based versioning with monthly releases:

- **Version format**: `YY.M.PATCH-SNAPSHOT` during development
  (e.g., `25.4.0-SNAPSHOT`). Releases drop the `-SNAPSHOT` suffix.
- **Release cadence**: Monthly on the 11th (branch cut) and 13th
  (release). Patch releases follow the same process against the
  release branch without delay.
- **API compatibility**: Clirr MUST be configured to detect binary
  incompatible changes in API modules. Breaking changes to public
  interfaces MUST be documented in release notes.
- **Dependency management**: All dependency versions MUST be
  declared in the root `pom.xml` properties section. BOM
  (`bom/pom.xml`) MUST be maintained for consumer dependency
  management.
- **Build reproducibility**: Maven Enforcer requires Maven ≥3.8.7
  and Java ≥21. Source encoding is UTF-8.
  `project.build.sourceEncoding` MUST remain `UTF-8`.
- **Snapshot discipline**: The `current` branch always contains the
  next SNAPSHOT version. Version bumps on `current` MUST happen
  immediately after branch cut.

**Rationale**: Calendar versioning communicates freshness. Monthly
cadence provides predictable delivery while the patch process
enables urgent fixes without waiting.

## Quality Gates

Build-time quality gates that MUST pass before any merge or release:

- **Checkstyle** (validate phase): Enforced on every module except
  `module-info.java`. Rules include copyright header, Javadoc
  completeness, import discipline, declaration order, naming
  conventions, and modifier ordering. Violations fail the build.
- **JaCoCo** (verify phase): Per-module coverage thresholds. Build
  fails if instruction or branch coverage falls below the configured
  minimum. Critical modules require ≥99% coverage.
- **Clirr** (binary compatibility): Configured for API modules to
  detect backward-incompatible changes.
- **Maven Enforcer**: Requires minimum Maven 3.8.7 and Java 21.
  Prevents builds with unsupported toolchains.
- **Surefire** (test phase): All `*Test.java` unit tests MUST pass.
- **Failsafe** (integration-test/verify phase): All `*IT.java`
  integration tests MUST pass.
- **TCK profiles** (`test`, `external`): Jakarta EE TCK compliance
  tests. Failures are release blockers.

## Development Workflow

Workflow rules that guide contribution and review:

- **Build command**: `mvn clean install` runs all unit tests.
  `mvn -P test clean install` includes complex integration tests.
  `mvn -P external clean install` includes TCK tests.
- **Branch model**: Development on `current` branch. Release
  branches (`release-X.Y.Z`) are cut on the 11th of each month.
  Fixes from release branches are back-merged to `current`.
- **Pull requests**: All contributions MUST pass the full CI build
  (Checkstyle + tests + JaCoCo). Contributions MUST follow
  `CODE_CONVENTIONS.md` for style and naming.
- **Commit discipline**: Fixes from release branches MUST have a
  corresponding GitHub issue. Release notes MUST credit
  contributors.
- **Test profile usage**: The `test` profile MUST NOT be included
  in release artifacts. Test modules exist solely for validation.
- **JPMS compatibility**: All modules MUST include
  `module-info.java`. IDE workarounds for JPMS gaps are acceptable
  but MUST be documented.

## Governance

This constitution is the authoritative source for technical standards
and implementation guidance in the Piranha project. It supersedes
informal conventions except where `CODE_CONVENTIONS.md` provides
more specific formatting rules (in which case both apply).

- **Compliance verification**: All pull requests and code reviews
  MUST verify adherence to these principles. Automated enforcement
  (Checkstyle, JaCoCo, Enforcer) is the primary compliance
  mechanism; manual review covers areas automation cannot reach
  (naming quality, architectural decisions, extension design).
- **Amendment process**: Changes to this constitution require:
  1. A proposal documenting the change and its rationale.
  2. Verification that the change does not invalidate existing
     compliant code without a migration path.
  3. Update of related templates (`plan-template.md`,
     `spec-template.md`, `tasks-template.md`) if principles are
     added, removed, or renamed.
  4. Version increment following semantic versioning (MAJOR for
     principle removal/redefinition, MINOR for additions, PATCH
     for clarifications).
- **Conflict resolution**: When a principle conflicts with a Jakarta
  EE specification requirement, the specification takes precedence.
  The conflict MUST be documented as an exception in this file.
- **Guidance file**: `CODE_CONVENTIONS.md` serves as the runtime
  development style guide. This constitution governs architectural
  and process decisions.

**Version**: 1.0.0 | **Ratified**: 2026-03-11 | **Last Amended**: 2026-03-11
