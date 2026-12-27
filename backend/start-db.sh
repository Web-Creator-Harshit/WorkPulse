#!/usr/bin/env bash
# Starts PostgreSQL in Docker (user/password/db = workpulse, matching backend/.env)
cd "$(dirname "$0")" || exit 1
docker start wp-pg >/dev/null 2>&1 && { echo "Started the existing wp-pg container."; exit 0; }
docker compose up -d db
