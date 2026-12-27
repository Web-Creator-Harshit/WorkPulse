# WorkPulse – How to Run (Windows / Mac / Linux)

## Prerequisites
1. **JDK 26** – `java -version` and `mvn -v` must both show 26 (JDK 27+ breaks Lombok: `TypeTag :: UNKNOWN`).
2. **Maven 3.8+**
3. **Node.js 18+**
4. **Docker Desktop** (for PostgreSQL) – or a local PostgreSQL 14+

## 1. Start PostgreSQL
Windows: double-click `backend\start-db.bat` (Mac/Linux: `backend/start-db.sh`).
It starts a Postgres container with user / password / database = `workpulse`, matching `backend/.env`.

## 2. Start the backend
Windows: double-click `backend\start-backend.bat` (Mac/Linux: `backend/start-backend.sh`), or:

```bash
cd backend
mvn spring-boot:run
```

Wait for `Started WorkPulseApplication`, then open **http://localhost:8000/actuator/health** – it must show `{"status":"UP"}`.
**Do not use the frontend until this page shows UP** – otherwise you get "Unable to reach the server".

`backend/.env` is already filled in for local development (git-ignored). For anything real, create a new one from `.env.example` with your own secrets.

## 3. Start the frontend (new terminal)
```bash
cd frontend
npm install
npm run dev
```
Open **http://localhost:5173**.

## 4. Sign in / sign up
| Who | How |
|---|---|
| First admin (local dev) | `admin@workpulse.local` / `Admin@12345` (you must set a new password at first login) |
| Demo employees (local dev) | e.g. `aarav@workpulse.local` / `Employee@123` |
| New user | **Sign up** tab → name, email, **role** (IT Admin, HR, Customer Support, Software Developer, …) and password → *Request access*. The account does **not** exist until an administrator opens **Sign-up requests**, picks a department and clicks **Approve**. Until then, signing in shows "awaiting admin approval". |

Every approved account is an *Employee*. The role chosen at sign-up is only a job title; admin rights are granted separately in Employees → Edit.

> Seed users are created only when the `users` table is empty. If you ran an older version before, your database already has users: sign in with those (old seed: `admin@workpulse.local` / `Admin@123`), or reset the database (see below).

## Troubleshooting

### "Can't reach the server" / "Unable to reach the server" on the login page
The browser got no answer from `http://localhost:8000`. Work through this list:
1. **Is the backend running?** The `start-backend` window must be open and end with `Started WorkPulseApplication`. If it closed or shows an error, read the error (below).
2. **Is the health page UP?** http://localhost:8000/actuator/health
3. **Is PostgreSQL running?** `docker ps` should list `wp-pg` (or the compose `db`). If not, run `start-db.bat`.
4. **Which address did you open?** Use `http://localhost:5173` (`127.0.0.1:5173` and `:5174` are also allowed). Another origin is blocked by CORS: add it to `CORS_ALLOWED_ORIGINS` in `backend/.env` and restart the backend.
5. **Changed `frontend/.env`?** Restart `npm run dev`.

The login page checks the backend itself and shows an amber banner with these steps when it is unreachable.

### Backend errors
| Message in the backend window | Fix |
|---|---|
| `ExceptionInInitializerError: TypeTag :: UNKNOWN` | Maven is using the wrong JDK (e.g. 27). Install JDK 26, set `JAVA_HOME`, check `mvn -v`. |
| `password authentication failed for user "workpulse"` | The database password differs from `DB_PASSWORD` in `backend/.env`. Make them equal (or recreate the container). |
| `Connection refused` / `Connection to localhost:5432 refused` | PostgreSQL is not running – run `start-db.bat`. |
| `Could not resolve placeholder 'DB_PASSWORD'` | Run the backend from the `backend` folder so `backend/.env` is found, or set the variables in your environment. |
| `JWT_SECRET is too weak` | Use 32+ random characters (`openssl rand -hex 32`); no placeholder text. |
| `Port 8000 was already in use` | `netstat -ano \| findstr :8000` (Windows) / `lsof -i :8000`, stop that process. |
| `Migration checksum mismatch` | Database from an older, modified version: reset it (below). |

### Reset the database (deletes all data, re-creates the seed users)
```bash
docker exec -it wp-pg psql -U workpulse -d workpulse -c "DROP SCHEMA public CASCADE; CREATE SCHEMA public;"
```
Then restart the backend.

## Docker for the backend (optional)
`cd backend && docker compose up --build` – needs `DB_PASSWORD` and `JWT_SECRET` in `backend/.env`. Run the frontend with `npm run dev`.

## Quick checklist
1. Health page shows `UP`  2. http://localhost:5173 loads the animated sign-in page, no amber banner  3. Admin signs in, changes password  4. Employees → add or approve people  5. Reports → export Excel/PDF
