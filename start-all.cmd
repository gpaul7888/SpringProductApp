@echo off
REM ============================================================================
REM FILE ROLE: Windows one-click launcher for all 4 services + Angular frontend.
REM WHY IT EXISTS: Mirrors start-all.sh on Windows by opening one terminal per
REM service in startup order so Eureka (:8761) is ready before clients register.
REM CONNECTIONS: Uses mvnw.cmd for discovery-server, auth-service,
REM product-service, api-gateway, and `npm start` in frontend/.
REM ============================================================================
REM Starts the whole platform, each part in its own window.
REM Prerequisite: PostgreSQL running on localhost:5432 with databases product_db and auth_db.
REM Switch working directory to the folder containing this script.
cd /d "%~dp0"

REM Launch Eureka registry first so clients can register once ready.
start "discovery-server :8761" cmd /k mvnw.cmd -pl discovery-server spring-boot:run
echo Waiting 20 seconds for the discovery server...
REM Pause 20 seconds without letting stray keypresses skip the wait.
timeout /t 20 /nobreak >nul

REM Launch auth-service, product-service, api-gateway, and Angular dev server in parallel windows.
start "auth-service :8082"    cmd /k mvnw.cmd -pl auth-service spring-boot:run
start "product-service :8081" cmd /k mvnw.cmd -pl product-service spring-boot:run
start "api-gateway :8090"     cmd /k mvnw.cmd -pl api-gateway spring-boot:run
start "frontend :4200"        cmd /k "cd frontend && npm start"

echo.
echo All parts are starting in separate windows.
echo Open http://localhost:4200 in about 30 seconds.
echo To stop everything, close those windows (or press Ctrl+C in each).
