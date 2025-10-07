@echo off
REM Script to start local development environment on Windows

echo ===================================
echo Starting Local Development Environment
echo ===================================

REM Check if Docker is running
docker info >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo Error: Docker is not running. Please start Docker Desktop and try again.
    exit /b 1
)

REM Create .env.local from .env.example if it doesn't exist
if not exist "%~dp0..\.env.local" (
    echo Creating .env.local from .env.example...
    copy "%~dp0..\.env.example" "%~dp0..\.env.local" >nul
    echo Created .env.local
) else (
    echo Using existing .env.local
)

REM Start Docker Compose services
echo Starting Docker services...
cd /d "%~dp0.."
docker compose --env-file .env.local up -d

REM Wait for PostgreSQL to be ready
echo Waiting for PostgreSQL to be ready...
set MAX_ATTEMPTS=30
set ATTEMPT=0

:wait_loop
if %ATTEMPT% GEQ %MAX_ATTEMPTS% goto timeout
docker compose exec -T postgres pg_isready -U reguser -d regdb >nul 2>&1
if %ERRORLEVEL% EQU 0 goto success
echo .
timeout /t 2 /nobreak >nul
set /a ATTEMPT=%ATTEMPT%+1
goto wait_loop

:timeout
echo.
echo Error: PostgreSQL failed to start in time.
exit /b 1

:success
echo PostgreSQL is ready!
echo.
echo ===================================
echo Local environment started successfully!
echo ===================================
echo.
echo Service URLs:
echo   PostgreSQL:    postgres://reguser:regpass@localhost:5432/regdb
echo   MinIO Console: http://localhost:9001 (user: minioadmin, pass: minioadmin)
echo   MinIO S3 API:  http://localhost:9000
echo   RabbitMQ:      http://localhost:15672 (user: rmquser, pass: rmqpass)
echo   Redis:         redis://localhost:6379
echo   OpenSearch:    http://localhost:9200
echo   Adminer:       http://localhost:8081
echo.
echo Next steps:
echo   1. Backend:  cd ..\registration-management-backend ^&^& scripts\run-backend-dev.bat
echo   2. Frontend: cd ..\registration-management-frontend ^&^& scripts\run-frontend-dev.bat
echo.
