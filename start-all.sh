#!/bin/bash
# ==============================================================================
# FILE ROLE: Linux/macOS one-command local launcher for the entire stack.
# WHY IT EXISTS: Starts Postgres (if DB_MODE=docker), all 4 Spring Boot services
# with -Xmx256m (for low-RAM machines), and the Angular dev server in dependency order.
# CONNECTIONS:
#   - Reads .env (copied from .env.example if missing) and sources env.sh.
#   - Calls compose.yaml (when DB_MODE=docker) and ./mvnw for backend modules.
#   - Runs `npm start` inside frontend/, using frontend/proxy.conf.json.
#   - Writes runtime logs to logs/<service>.log.
# STARTUP DATA FLOW: DB (:5432) -> discovery-server (:8761) ->
#   auth-service (:8082), product-service (:8081), api-gateway (:8090) -> frontend (:4200).
# ==============================================================================
# Starts DB (per DB_MODE in .env), all services, and the frontend. Ctrl+C stops everything.
# Exit immediately if any command returns a non-zero status.
set -e
# Switch to the repo root so relative paths (.env, ./mvnw, logs/) always work.
cd "$(dirname "$0")"
# Create .env from .env.example on first run.
[ -f .env ] || cp .env.example .env
# Temporarily auto-export variables while sourcing .env (DB_MODE, DB_PASSWORD).
set -a; . ./.env; set +a
# Activate project-local JDK 25 and Node 24 for this script process only.
source ./env.sh >/dev/null

# Choose whether to boot Docker Postgres or rely on a local Postgres install.
case "$DB_MODE" in
  docker)
    echo "DB_MODE=docker -> starting PostgreSQL container"
    # Start compose.yaml detached so the script can continue launching services.
    docker compose up -d ;;
  postgres)
    echo "DB_MODE=postgres -> using local PostgreSQL" ;;
  # Abort early on invalid DB_MODE values.
  *) echo "Unknown DB_MODE='$DB_MODE' in .env (use postgres or docker)"; exit 1 ;;
esac

# Poll TCP port 5432 up to 30 seconds until PostgreSQL accepts connections.
echo -n "Waiting for PostgreSQL on localhost:5432"
for i in $(seq 1 30); do (echo > /dev/tcp/localhost/5432) 2>/dev/null && break; echo -n .; sleep 1; done
# Fail fast if PostgreSQL never came up.
(echo > /dev/tcp/localhost/5432) 2>/dev/null || { echo " not reachable. Is PostgreSQL running?"; exit 1; }
echo " OK"

# Ensure the log output folder exists before redirecting stdout/stderr.
mkdir -p logs
# Cap each JVM heap at 256 MB so all 4 services fit on an 8 GB RAM machine.
JVM="-Dspring-boot.run.jvmArguments=-Xmx256m"
# Track background PIDs so Ctrl+C can stop every started process.
pids=()
# On Ctrl+C / SIGTERM, terminate all tracked background PIDs and exit.
trap 'echo; echo Stopping...; kill "${pids[@]}" 2>/dev/null; exit' INT TERM

# Helper: start one Maven module in the background, log to logs/<name>.log, record PID.
start() { echo "Starting $1 (log: logs/$1.log)"; ./mvnw -q -pl "$1" spring-boot:run "$JVM" > "logs/$1.log" 2>&1 & pids+=($!); }
# Helper: poll a TCP port every 2s (max ~4 min) until a service starts listening.
wait_port() { echo -n "  waiting for port $1"; for i in $(seq 1 120); do (echo > /dev/tcp/localhost/$1) 2>/dev/null && { echo " up"; return; }; echo -n .; sleep 2; done; echo " timeout (see logs/)"; }

# Start Eureka first and wait until port 8761 is open before launching clients.
start discovery-server; wait_port 8761
# Launch auth-service (:8082) in parallel.
start auth-service
# Launch product-service (:8081) in parallel.
start product-service
# Launch api-gateway (:8090) and wait until the edge port is listening.
start api-gateway;      wait_port 8090

# Launch the Angular dev server (:4200) in a subshell and track its PID.
echo "Starting frontend (log: logs/frontend.log)"
(cd frontend && npm start > ../logs/frontend.log 2>&1) & pids+=($!)
echo "All started. Open http://localhost:4200  —  Ctrl+C to stop all."
# Block until interrupted so the trap keeps managing child processes.
wait
