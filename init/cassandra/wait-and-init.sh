#!/bin/sh
set -eu

HOST="${CASSANDRA_HOST:-cassandra}"
PORT="${CASSANDRA_PORT:-9042}"
INIT_FILE="${INIT_FILE:-/init/init.cql}"

echo "Waiting for Cassandra at ${HOST}:${PORT}..."
until cqlsh "$HOST" "$PORT" -e "DESCRIBE KEYSPACES" >/dev/null 2>&1; do
  sleep 3
done

echo "Applying Cassandra initialization script: ${INIT_FILE}"
cqlsh "$HOST" "$PORT" -f "$INIT_FILE"
echo "Cassandra init complete."
