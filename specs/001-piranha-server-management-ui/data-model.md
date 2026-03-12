# Data Model: Piranha Server Management UI

**Generated**: 2026-03-12  
**Phase**: 1 — Design

The management WAR has no database. All state is either derived from the live JVM
(memory stats), from the `HttpWebApplicationServer` (deployed applications), or
from files on disk (WAR files in `webAppsDir`). The entities below represent the
in-memory view model that servlets assemble and JSP pages render.

---

## Entity: WebApplicationInfo

Represents a single deployed web application as seen by the management console.
Assembled by `DashboardServlet` from `HttpWebApplicationServer.webApplications`.

| Field | Type | Source | Validation |
|-------|------|--------|------------|
| `contextPath` | `String` | `WebApplication.getContextPath()` | Non-null, starts with `/` |
| `servletContextName` | `String` | `WebApplication.getServletContextName()` | May be null; fallback to contextPath |
| `status` | `WebApplicationStatus` | `WebApplication.getStatus()` | Enum: `RUNNING`, `STOPPED` |
| `isSelf` | `boolean` | Compared to `/piranha-server-admin` | Computed flag for UI guard |

**State transitions** (mirrors `WebApplication.Status` machine):

```
SETUP → DECLARED → INITIALIZED → SERVICING  ← labeled "Running"
                                 SERVICING → STOPPED (via stop())
                                 STOPPED → SERVICING (via start())
                                 any → ERROR
```

The dashboard collapses `SERVICING` → "Running" and all other non-ERROR states
→ "Stopped" for display purposes. ERROR state is shown with warning styling.

---

## Entity: MemoryStats

Snapshot of JVM memory at the time of the request. Assembled by `MemoryServlet`
from `ManagementFactory`.

| Field | Type | Source | Note |
|-------|------|--------|------|
| `heapUsed` | `long` | `MemoryMXBean.getHeapMemoryUsage().getUsed()` | Bytes |
| `heapCommitted` | `long` | `MemoryMXBean.getHeapMemoryUsage().getCommitted()` | Bytes |
| `heapMax` | `long` | `MemoryMXBean.getHeapMemoryUsage().getMax()` | Bytes; -1 if unlimited |
| `nonHeapUsed` | `long` | `MemoryMXBean.getNonHeapMemoryUsage().getUsed()` | Bytes |
| `nonHeapCommitted` | `long` | `MemoryMXBean.getNonHeapMemoryUsage().getCommitted()` | Bytes |
| `gcCounts` | `Map<String, Long>` | `GarbageCollectorMXBean.getCollectionCount()` keyed by GC name | Per-collector |
| `collectedAt` | `Instant` | `Instant.now()` at servlet dispatch time | For "last updated" display |
| `heapWarning` | `boolean` | Computed: `heapUsed / heapMax > 0.8` (only when `heapMax > 0`) | Drives visual alert |

---

## Entity: DeployRequest

Represents the input to `DeployServlet`. Populated from a multipart form POST.

| Field | Type | Source | Validation |
|-------|------|--------|------------|
| `contextPath` | `String` | Form field `contextPath` | Must start with `/`; must not be blank; must not duplicate an existing context path |
| `warFile` | `Part` | Multipart file part `warFile` | Must not be null; submitted filename must end with `.war` |

**Validation rules**:
1. Context path starts with exactly one `/` and contains no whitespace.
2. WAR file part submitted size > 0.
3. Submitted filename (from `Content-Disposition` header) ends with `.war`
   (case-insensitive).
4. No existing `WebApplication` registered under the same context path.

---

## Entity: AdminSession

HTTP session attributes stored after successful login. Session created by
`HttpServletRequest.getSession(true)` on authentication success.

| Attribute key | Type | Value |
|--------------|------|-------|
| `admin.authenticated` | `Boolean` | `true` — presence and truth denotes authenticated |

`LoginFilter` inspects `session.getAttribute("admin.authenticated")` and redirects
unauthenticated requests to `/piranha-server-admin/login`.

---

## Entity: ServerPiranha (singleton holder)

Lives in `cloud.piranha.multi.ServerPiranha`. Not a Jakarta EE entity — a plain
Java class.

| Field | Type | Set by | Accessed by |
|-------|------|--------|-------------|
| `instance` | `static ServerPiranha` | `MultiPiranha.run()` | All management servlets |
| `webApplicationServer` | `HttpWebApplicationServer` | Constructor / `MultiPiranha` | `DashboardServlet`, `AppLifecycleServlet`, `DeployServlet`, `UndeployServlet` |
| `webAppsDirectory` | `File` | Constructor / `MultiPiranha` | `DeployServlet`, `UndeployServlet` |

---

## Validation Summary

| Rule | Where enforced |
|------|---------------|
| Authentication required for all paths except `/login` | `LoginFilter` |
| Self-undeploy blocked | `UndeployServlet` — 403 if target == own context path |
| WAR file must end `.war` | `DeployServlet` — 400 if violated |
| Context path must not already exist | `DeployServlet` — 409 if duplicate |
| Start on already-running app or stop on already-stopped app | `AppLifecycleServlet` — no-op, returns informational message |
| Passwords compared as SHA-256 hex | `LoginServlet` — uses `MessageDigest.getInstance("SHA-256")` |
