# MultiPiranha — Global Accessor Contract

**Class**: `cloud.piranha.multi.MultiPiranha` (extended)  
**Module**: `piranha-multi` (provided dependency for the management WAR)  
**Generated**: 2026-03-12

This document specifies the additions made to `MultiPiranha` that bridge the
management WAR to the running Piranha Server process.

---

## Additions to `MultiPiranha`

```java
// New static field (private)
private static MultiPiranha instance;

/**
 * Returns the running MultiPiranha instance.
 *
 * <p>
 * Set by {@link #run()} after web applications are initialized and before
 * the HTTP server starts. Returns {@code null} before server startup.
 * </p>
 *
 * @return the MultiPiranha instance, or null if not yet started
 */
public static MultiPiranha getInstance();

/**
 * Returns the HTTP web application server that manages deployed
 * web applications.
 *
 * @return the HttpWebApplicationServer
 */
public HttpWebApplicationServer getWebApplicationServer();

/**
 * Returns the directory from which web applications are loaded and
 * into which new WAR files are deployed.
 *
 * @return the web applications directory
 */
public File getWebAppsDirectory();
```

**Set in `run()`** (after `webAppsFeature.start()`, before HTTP server starts):
```java
instance = this;
```

**Cleared on stop** (defensive, at end of `run()`):
```java
instance = null;
```

---

## Lifecycle

| Event | Action |
|-------|--------|
| `webAppsFeature.start()` completes | `instance = this` — server ready for management requests |
| HTTP server starts | `MultiPiranha.getInstance()` is non-null; management WAR is live |
| `MultiPiranha` stops | `instance = null` (defensive) |
| Management servlet request | `MultiPiranha.getInstance()` called; must not be null in normal operation |

---

## Constraints

1. `getInstance()` returns `null` only before `run()` reaches the assignment point.
   Servlets MUST handle a null return with HTTP 503.
2. The `instance` field is written once on the server bootstrap thread before
   `HttpServer.start()` and read by servlet threads thereafter — no synchronization
   needed (safe publication via program-order happens-before).
3. `getWebApplicationServer()` returns the same `HttpWebApplicationServer`
   instance for the lifetime of the server; no defensive copy.
4. `getWebAppsDirectory()` delegates to `webAppsFeature.getWebAppsDir()`. It may
   return `null` if the server was started without a webapps directory.

---

## Usage in Management WAR

```java
MultiPiranha server = MultiPiranha.getInstance();
if (server == null) {
    response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE,
        "Server not initialized");
    return;
}
HttpWebApplicationServer webAppServer = server.getWebApplicationServer();
```

---

## Dependency Declaration in WAR `pom.xml`

```xml
<dependency>
    <groupId>cloud.piranha</groupId>
    <artifactId>piranha-multi</artifactId>
    <version>${project.version}</version>
    <scope>provided</scope>
</dependency>
```
