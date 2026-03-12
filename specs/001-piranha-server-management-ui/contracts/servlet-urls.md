# Servlet URL Contracts

**Module**: `piranha-webapp-server-admin`  
**Context path**: `/piranha-server-admin`  
**Generated**: 2026-03-12

All URLs below are relative to the context root `/piranha-server-admin`.
All protected paths require an authenticated session (see `LoginFilter`).

---

## Public Endpoints (no authentication required)

### GET /login

Renders the login form.

**Response**: `login.jsp` — HTML form with fields `username` and `password`.

---

### POST /login

Submits login credentials.

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| `username` | form field | yes | Administrator username |
| `password` | form field | yes | Administrator password (plain text over HTTPS) |

**Responses**:
- `302 /piranha-server-admin/` — credentials valid; session created
- `302 /piranha-server-admin/login?error=1` — credentials invalid
- `302 /piranha-server-admin/login?expired=1` — redirected here after session expiry

---

### GET /logout

Invalidates the current session and redirects to login.

**Response**: `302 /piranha-server-admin/login`

---

## Protected Endpoints (authenticated session required)

### GET /

Renders the application dashboard.

**Request attributes set by `DashboardServlet`**:
- `webApplications` — `List<WebApplicationInfo>` sorted by `contextPath`

**Response**: `dashboard.jsp`

---

### POST /apps/start

Starts a stopped web application.

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| `contextPath` | form field | yes | Context path of the application to start (e.g. `/myapp`) |

**Responses**:
- `302 /piranha-server-admin/` — success or no-op (already running)
- `302 /piranha-server-admin/?error=start` — start operation threw an exception; original state preserved

---

### POST /apps/stop

Stops a running web application.

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| `contextPath` | form field | yes | Context path of the application to stop (e.g. `/myapp`) |

**Responses**:
- `302 /piranha-server-admin/` — success or no-op (already stopped)
- `302 /piranha-server-admin/?error=stop` — stop operation threw an exception; original state preserved

---

### GET /memory

Renders the JVM memory statistics view.

**Request attributes set by `MemoryServlet`**:
- `memoryStats` — `MemoryStats` record / POJO

**Response**: `memory.jsp`

---

### GET /deploy

Renders the deploy form.

**Response**: `deploy.jsp` — HTML form with file upload and `contextPath` field.

---

### POST /deploy

Deploys a WAR file.

Content-Type: `multipart/form-data`

| Part name | Content-Type | Required | Description |
|-----------|-------------|----------|-------------|
| `warFile` | `application/octet-stream` or `application/zip` | yes | WAR archive |
| `contextPath` | text | yes | Desired context path (must start with `/`) |

**Responses**:
- `302 /piranha-server-admin/` — deployment succeeded; app is Running
- `302 /piranha-server-admin/deploy?error=notwar` — uploaded file is not a `.war`
- `302 /piranha-server-admin/deploy?error=duplicate` — context path already in use
- `302 /piranha-server-admin/deploy?error=failed` — deployment threw; no partial state left

---

### POST /undeploy

Undeploys an existing web application.

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| `contextPath` | form field | yes | Context path of the application to undeploy |
| `confirm` | form field | yes | Must equal `"yes"` (confirmation guard) |

**Responses**:
- `302 /piranha-server-admin/` — undeploy succeeded; app removed
- `302 /piranha-server-admin/?error=self` — attempt to undeploy the management console itself (403)
- `302 /piranha-server-admin/?error=undeploy` — undeployment threw; original state preserved

---

## Error Query Parameters (used by JSP for user feedback)

| Parameter | Value | Meaning |
|-----------|-------|---------|
| `error` | `1` | Invalid login credentials |
| `expired` | `1` | Session expired; re-authentication needed |
| `error` | `start` | Start operation failed |
| `error` | `stop` | Stop operation failed |
| `error` | `undeploy` | Undeploy operation failed |
| `error` | `self` | Cannot undeploy the management UI itself |
| `error` | `notwar` | Uploaded file is not a WAR |
| `error` | `duplicate` | Context path already exists |
| `error` | `failed` | Deploy operation failed |
