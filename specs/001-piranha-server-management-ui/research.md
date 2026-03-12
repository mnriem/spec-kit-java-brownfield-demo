# Research: Piranha Server Management UI

**Generated**: 2026-03-12  
**Phase**: 0 — Resolve NEEDS CLARIFICATION items from Technical Context

---

## 1. WAR Module Location and Parent POM

**Decision**: `webapp/server-admin/` with a new `webapp/pom.xml` parent.

**Rationale**: Follows the established directory-per-concern pattern already used
by `extension/`, `feature/`, `http/`, `test/`, etc. A `webapp/` parent isolates
deployable web applications from internal library modules. The user explicitly
requested this path.

**Alternatives considered**:
- `test/server/` — rejected; that directory is for integration tests, not
  production artifacts.
- Root-level `server-admin/` — rejected; flat layout becomes unwieldy as more
  webapp modules are added.

---

## 2. MultiPiranha — Global Server Accessor

**Decision**: Add `static getInstance()` directly to the existing `MultiPiranha`
class. `MultiPiranha.run()` assigns `instance = this` after `webAppsFeature.start()`
and before `httpFeature.start()`.

**Rationale**:
- No new class, no naming debate — the accessor lives on the class that already
  owns `HttpWebApplicationServer` and `WebAppsFeature`.
- Management servlets call `MultiPiranha.getInstance()` which is maximally
  discoverable: one import, one method, no separate holder class.
- The WAR declares `piranha-multi` as a `provided` dependency; at runtime Piranha
  Server's classloader provides the class.

**Additions to `MultiPiranha`**:
```java
// new static field
private static MultiPiranha instance;

// new static accessor
public static MultiPiranha getInstance() { return instance; }

// convenience getters used by management servlets
public HttpWebApplicationServer getWebApplicationServer() {
    return webAppsFeature.getHttpWebApplicationServer();
}
public File getWebAppsDirectory() {
    return webAppsFeature.getWebAppsDir();
}

// in run(), after webAppsFeature.start(), before httpFeature construction:
instance = this;
```

**Alternatives considered**:
- Separate `ServerPiranha` holder class — rejected; pattern-suffix naming
  (`Singleton`) is an anti-pattern; adding a class just to hold a reference to
  another class provides no value when `MultiPiranha` itself is the right home.
- `ServletContext` attribute — rejected; coupling to string key conventions,
  fragile across refactors.
- JNDI — rejected; adds a dependency on a naming extension not present in all
  Piranha distributions.

---

## 3. Authentication Mechanism

**Decision**: Servlet `Filter`-based session authentication (form login backed by
`PiranhaConfiguration`-stored credentials).

**Rationale**:
- Piranha Server does not mandate Jakarta Security or Soteria for the management
  WAR — keeping authentication self-contained in a `LoginFilter` + `LoginServlet`
  avoids pulling in the Soteria extension.
- Credentials are stored in `piranha.properties` (existing config file read by
  `PiranhaConfiguration`) under keys `admin.username` / `admin.password.hash`
  (SHA-256 hex).
- Session created via `HttpSession`; `JSESSIONID` cookie scope tied to
  `/piranha-server-admin` context path.
- Idle timeout configurable via `web.xml` `<session-timeout>` (default 30 min).

**Alternatives considered**:
- Soteria / Jakarta Security — rejected because it requires `piranha-extension-security`
  or `piranha-extension-soteria`, adding deployment-time complexity with no benefit
  for a single-admin console.
- HTTP Basic Auth — rejected; credentials transmitted in every request header;
  poor UX; no logout mechanism.
- Client certificates — rejected; overkill for local administration.

---

## 4. JSP Engine Availability

**Decision**: Rely on `piranha-extension-wasp` already wired into the
`piranha-extension-servlet` composite extension, which is applied by `WebAppsFeature`
to every deployed web application.

**Rationale**:
- The WaSP extension (`cloud.piranha.extension.wasp`) registers a `WaspJspManager`
  and the `WaspServlet` mapped to `*.jsp` on every `WebApplication` it extends.
- The spec states "Piranha Server already has JSP available as part of its runtime
  stack" — confirmed: `extension/servlet` → `extensionClass` → includes `WaspExtension`.
- The WAR does not need to bundle any JSP engine classes; `jakarta.servlet.jsp-api`
  is `provided`.

**Alternatives considered**:
- Thymeleaf or FreeMarker — rejected; require bundling a template engine in the WAR,
  contradicting the "minimal web dependencies" requirement.
- Static HTML + AJAX — rejected; requires a JavaScript fetch layer and CORS handling,
  more complexity than JSP form-submit pages.

---

## 5. WAR Deploy / Undeploy Mechanics

**Decision**: WAR upload writes to `ServerPiranha.getWebAppsDirectory()`; a new
`WebAppFeature` is created and registered with `HttpWebApplicationServer` for
deploy. For undeploy the `WebApplication.stop()` / `WebApplication.destroy()` are
called and the webapp is removed from `HttpWebApplicationServer.webApplications`
and its directory deleted.

**Rationale**:
- `WebAppsFeature.init()` already demonstrates the canonical pattern of scanning a
  directory, extracting WARs and wiring `WebAppFeature` instances — the deploy
  servlet replicates this pattern for a single WAR.
- `WebApplicationServer` exposes `addWebApplication(WebApplication)` publicly;
  removal goes through `getRequestMapper().removeMapping(contextPath)` and direct
  map access (internal to `HttpWebApplicationServer` — a helper method may need
  adding).

**Alternatives considered**:
- Reloading the entire `WebAppsFeature` — rejected; restarts all other deployed
  applications, violating the zero-downtime requirement.
- Symlink-based hot-deploy — rejected; platform-dependent.

---

## 6. JVM Memory Statistics Source

**Decision**: `java.lang.management.ManagementFactory` standard API:
`ManagementFactory.getMemoryMXBean()` and `ManagementFactory.getGarbageCollectorMXBeans()`.

**Rationale**:
- Available in every JVM with no external dependency.
- Provides `HeapMemoryUsage` and `NonHeapMemoryUsage` (used/committed/max), and GC
  bean `getCollectionCount()` per collector.
- No `provided` dependency needed — entirely in `java.management` module.

---

## 7. Context Path

**Decision**: Default context path `/piranha-server-admin`.

**Rationale**:
- Unique enough to avoid conflict with user-deployed applications named `admin` or
  `management`.
- Registered by `MultiPiranha` before `WebAppsFeature` processes user WARs.

---

## 8. Module Naming and Group ID

**Decision**:
- Group ID: `cloud.piranha.webapp`
- Parent artifact ID: `project` (matches the existing parent convention used in
  `cloud.piranha.extension`, `cloud.piranha.feature`, etc.)
- WAR artifact ID: `piranha-webapp-server-admin`
- JPMS module name: `cloud.piranha.webapp.serveradmin`

---

## 9. Management WAR Self-Protection (Undeploy Guard)

**Decision**: `UndeployServlet` checks the context path of the candidate and
rejects the request with HTTP 403 + error message if the context path matches
the management WAR's own context path (`/piranha-server-admin`).

**Rationale**: Spec User Story 5, acceptance scenario 3 explicitly requires this
guard. The check is a single string comparison on `request.getContextPath()` vs
the undeploy target.

---

## 10. Checkstyle / JaCoCo Configuration in New Module

**Decision**: Inherit Checkstyle and JaCoCo configuration from the root
`pom.xml` via the `webapp/pom.xml` parent. No custom thresholds — use the
project default.

**Rationale**: All new modules must comply with Code Quality Standards (Constitution
Principle II). The root Maven configuration already wires Checkstyle via
`maven-checkstyle-plugin` and JaCoCo via `jacoco-maven-plugin` with inherited
thresholds. The parent POM chain `webapp/pom.xml → root pom.xml` is sufficient.
