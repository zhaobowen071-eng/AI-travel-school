#!/usr/bin/env bash
# ============================================================================
# Docker entrypoint script for Travel Platform Tomcat container.
#
# Responsibilities:
#   1. Wait for MySQL to accept TCP connections on port 3306
#   2. Launch Tomcat (catalina.sh run)
#
# Environment variables used:
#   DB_HOST  - MySQL hostname (default: mysql)
#   DB_PORT  - MySQL port     (default: 3306)
# ============================================================================

set -e

DB_HOST="${DB_HOST:-mysql}"
DB_PORT="${DB_PORT:-3306}"
WAIT_TIMEOUT="${WAIT_TIMEOUT:-120}"
WAIT_INTERVAL="${WAIT_INTERVAL:-3}"

echo "========================================"
echo "  Travel Platform - Docker Entrypoint"
echo "========================================"
echo "DB_HOST: ${DB_HOST}"
echo "DB_PORT: ${DB_PORT}"
echo "Waiting up to ${WAIT_TIMEOUT}s for MySQL to become available..."

elapsed=0
while [ ${elapsed} -lt ${WAIT_TIMEOUT} ]; do
    if (echo > "/dev/tcp/${DB_HOST}/${DB_PORT}") 2>/dev/null; then
        echo "[OK] MySQL is reachable at ${DB_HOST}:${DB_PORT} (waited ${elapsed}s)"
        break
    fi
    sleep "${WAIT_INTERVAL}"
    elapsed=$((elapsed + WAIT_INTERVAL))
done

if [ ${elapsed} -ge ${WAIT_TIMEOUT} ]; then
    echo "[WARN] Could not connect to MySQL at ${DB_HOST}:${DB_PORT} after ${WAIT_TIMEOUT}s."
    echo "       Starting Tomcat anyway. The application will retry on first request."
fi

echo "Starting Tomcat..."
exec "$@"
