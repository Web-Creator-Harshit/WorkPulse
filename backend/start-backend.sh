#!/usr/bin/env bash
# Starts the WorkPulse backend on http://localhost:8000 (needs JDK 26, Maven and a running PostgreSQL)
cd "$(dirname "$0")" || exit 1
java -version 2>&1 | head -1
command -v mvn >/dev/null || { echo "Maven not found. Install Maven 3.8+ first."; exit 1; }
[ -f .env ] || { cp .env.example .env; echo "Created .env from .env.example - edit backend/.env, then run again."; exit 1; }
exec mvn spring-boot:run
