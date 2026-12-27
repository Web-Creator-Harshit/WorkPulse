@echo off
REM Starts the WorkPulse backend on http://localhost:8000  (needs JDK 26, Maven and a running PostgreSQL)
cd /d "%~dp0"
echo ---- Java ----
java -version 2>&1 | findstr /i "version"
where mvn >nul 2>&1
if errorlevel 1 (
  echo Maven was not found. Install Maven 3.8+ and add it to PATH, then run this file again.
  pause
  exit /b 1
)
if not exist ".env" (
  copy ".env.example" ".env" >nul
  echo Created .env from .env.example. Edit backend\.env with real values, then run this file again.
  pause
  exit /b 1
)
echo ---- Starting backend (wait for "Started WorkPulseApplication") ----
mvn spring-boot:run
pause
