#!/bin/sh
set -e

sed '/^CREATE DATABASE /d; /^\\c /d' /sql-src/database.sql | \
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB"

if [ -f /sql-src/migrations/V1__auth_security_events.sql ]; then
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" \
    -f /sql-src/migrations/V1__auth_security_events.sql
fi
