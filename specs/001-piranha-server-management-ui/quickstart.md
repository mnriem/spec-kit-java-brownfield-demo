# Quickstart: Piranha Server Management UI

**Module**: `webapp/server-admin`  
**Generated**: 2026-03-12

---

## Prerequisites

- Java 21
- Maven 3.8.7+
- Piranha Server distribution (`piranha-dist-server` or `piranha-multi` built locally)

---

## Build the Management WAR

```bash
# From repository root — builds only the management WAR module
mvn -pl webapp/server-admin install -DskipTests

# The WAR is produced at:
#   webapp/server-admin/target/piranha-webapp-server-admin.war
```

---

## Deploy Alongside Piranha Server

The management WAR must be deployed into the same Piranha Server instance it
manages. There are two ways to do this:

### Option A — Copy into webapps directory before starting the server

```bash
# Assuming the server is installed at ~/piranha-server/
cp webapp/server-admin/target/piranha-webapp-server-admin.war \
   ~/piranha-server/webapps/

# Start the server (management console auto-deploys at /piranha-server-admin)
java -jar ~/piranha-server/piranha-dist-server.jar
```

### Option B — Configure as a built-in application in MultiPiranha

When embedding `MultiPiranha` programmatically, register the management WAR
before starting:

```java
MultiPiranha piranha = new MultiPiranhaBuilder()
    .webAppsDir(new File("webapps"))
    .build();
piranha.start();
```

Place `piranha-webapp-server-admin.war` in the `webapps/` directory before
calling `start()`. `WebAppsFeature` picks it up automatically.

---

## Configure Admin Credentials

Add the following to `piranha.properties` (or the server's configuration file):

```properties
# Admin username (default: admin)
admin.username=admin

# SHA-256 hex of the password
# To generate: echo -n "yourpassword" | sha256sum
admin.password.hash=5e884898da28047151d0e56f8dc6292773603d0d6aabbdd62a11ef721d1542d8
```

The example hash above is SHA-256 of `password`. **Change this immediately on
first deployment.**

---

## Access the Console

1. Start Piranha Server.
2. Open a browser: `http://localhost:8080/piranha-server-admin/`
3. Log in with the credentials configured in `piranha.properties`.

---

## Key Operations

### Dashboard
Navigating to `/piranha-server-admin/` shows all deployed web applications with
their context paths and status (Running / Stopped). Use the Start / Stop buttons
to change application state.

### Memory Statistics
Click "Memory" in the navigation to view heap usage, non-heap usage, and
garbage collection counts. Usage above 80% of maximum is highlighted in amber.

### Deploy a WAR
1. Click "Deploy" in the navigation.
2. Select a `.war` file.
3. Enter the desired context path (e.g. `/myapp`).
4. Click "Deploy". The application appears in the dashboard as Running.

### Undeploy an Application
On the dashboard, click "Undeploy" next to the target application.
A confirmation prompt is shown. The management console itself cannot be
undeployed through this interface.

---

## Running Unit Tests

```bash
mvn -pl webapp/server-admin test
```

---

## Running Integration Tests

Integration tests start a real Piranha Server on a dynamically allocated port
using `FreePortFinder`:

```bash
mvn -pl webapp/server-admin verify
```
