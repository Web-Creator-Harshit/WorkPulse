@echo off
REM Starts PostgreSQL in Docker (user/password/db = workpulse, matching backend\.env).
cd /d "%~dp0"
docker start wp-pg >nul 2>&1 && (echo Started the existing "wp-pg" container. & goto done)
docker compose up -d db
:done
echo.
echo If Docker reported an error, make sure Docker Desktop is running, then run this file again.
pause
