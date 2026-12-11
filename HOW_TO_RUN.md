# WorkPulse – How to Run (Windows / Mac / Linux)

## Prerequisites

1. **JDK 26** – Check: `java -version` and `mvn -v` (both must show 26)
   - Do **not** use JDK 27 or newer: Lombok 1.18.46 supports up to JDK 26 and fails on newer JDKs
     with `ExceptionInInitializerError: TypeTag :: UNKNOWN`.
   - The code is compiled to Java 17 bytecode (`release 17`) and runs on JDK 26.
   - Download: https://adoptium.net/
2. **Maven 3.8+** – Check: `mvn -v` (the "Java version" line must show 26)
3. **Node.js 18+** (with npm) – Check: `node -v` and `npm -v`
4. **PostgreSQL 14+**, or Docker

---

## Step 1: Start PostgreSQL

With Docker (easiest):

```bash
docker run -d --name wp-pg \
  -e POSTGRES_USER=workpulse \
  -e POSTGRES_PASSWORD=CHANGE_ME_LOCALLY \
  -e POSTGRES_DB=workpulse \
  -p 5432:5432 postgres:16
```

With a local PostgreSQL installation:

```sql
CREATE USER workpulse WITH PASSWORD 'CHANGE_ME_LOCALLY';
CREATE DATABASE workpulse OWNER workpulse;
```

---

## Step 2: Start the backend

```bash
cd workpulse/backend
mvn clean package -DskipTests
java -jar target/workpulse-1.0.0.jar
# or: mvn spring-boot:run
```

Backend URL: **http://localhost:8000**
Health check: http://localhost:8000/actuator/health → `{"status":"UP"}`

> Always confirm the health check returns `UP` before using the frontend.

---

## Step 3: Start the frontend (new terminal)

```bash
cd workpulse/frontend
cp .env.example .env          # Windows: copy .env.example .env
npm install
npm run dev
```

Frontend URL: **http://localhost:5173**

---

## Login credentials (dev seed data)

| Role     | Email                    | Password      |
|----------|--------------------------|---------------|
| Admin    | admin@workpulse.local    | [SET_LOCAL_ADMIN_PASSWORD]     |
| Employee | aarav@workpulse.local    | [SET_LOCAL_EMPLOYEE_PASSWORD]  |

---

## Troubleshooting

### 1. "Unable to connect to the server" on Sign in / Sign up
The browser received no response from the API. Check, in order:
1. `http://localhost:8000/actuator/health` opens and shows `UP` (if not, the backend is not running – see the errors below).
2. `frontend/.env` contains `VITE_API_BASE_URL=http://localhost:8000/api`; restart `npm run dev` after any `.env` change.
3. Open the app at `http://localhost:5173` (`127.0.0.1:5173` and `5174` are also allowed in the dev profile). Any other origin is blocked by CORS.

### 2. `ExceptionInInitializerError: TypeTag :: UNKNOWN` / `release version 17 not supported`
Maven is using the wrong JDK (for example 27 or newer). Install JDK 26 and point `JAVA_HOME` to it:
```bash
# Windows (PowerShell)
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-26..."
# Mac/Linux
export JAVA_HOME=/path/to/jdk-26
```
Then run `mvn -v` and confirm the Java version before rebuilding.

### 3. `cannot find symbol getName() / getId()` (Lombok)
Enable the Lombok plugin in IntelliJ/VS Code, or build from the command line with `mvn clean package -DskipTests`.

### 4. `password authentication failed` / `Connection refused` (database)
PostgreSQL must be running on port 5432 with user `workpulse` / your configured database password and database `workpulse`.
To use other credentials, set `DB_URL`, `DB_USER` and `DB_PASSWORD` environment variables.

### 5. Port already in use
```bash
# Windows
netstat -ano | findstr :8000
# Mac/Linux
lsof -i :8000
```

---

## Run everything with Docker (optional)

```bash
cd workpulse/backend
docker compose up --build
```

This starts PostgreSQL and the backend. Run the frontend separately with `npm run dev`.

---

## Demo checklist

1. Backend UP → http://localhost:8000/actuator/health
2. Frontend open → http://localhost:5173
3. Admin login → Dashboard, Employees, Logs, Reports, Settings
4. Employee login → Submit daily log, History, Profile
5. Approve/Reject a log, export Excel/PDF (Reports page)

