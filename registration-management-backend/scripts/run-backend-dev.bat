@echo off
REM Script to run the backend in development mode on Windows

echo ===================================
echo Starting Registration Management Backend
echo ===================================

REM Load environment variables from infra
if exist "%~dp0..\..\infra\.env.local" (
    echo Loading environment from infra\.env.local...
    for /f "tokens=1,2 delims==" %%a in ('findstr /v "^#" "%~dp0..\..\infra\.env.local"') do (
        set "%%a=%%b"
    )
) else (
    echo Warning: infra\.env.local not found.
    echo Using default values. Run infra\scripts\start-local.bat first for full setup.
)

REM Set Spring Boot environment variables
set SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/regdb
if "%POSTGRES_USER%"=="" set POSTGRES_USER=reguser
if "%POSTGRES_PASSWORD%"=="" set POSTGRES_PASSWORD=regpass
set SPRING_DATASOURCE_USERNAME=%POSTGRES_USER%
set SPRING_DATASOURCE_PASSWORD=%POSTGRES_PASSWORD%
set SPRING_JPA_HIBERNATE_DDL_AUTO=update
set SPRING_JPA_SHOW_SQL=true

REM MinIO configuration
set MINIO_ENDPOINT=http://localhost:9000
if "%MINIO_ACCESS_KEY%"=="" set MINIO_ACCESS_KEY=minioadmin
if "%MINIO_SECRET_KEY%"=="" set MINIO_SECRET_KEY=minioadmin
set MINIO_BUCKET_NAME=registration-docs

REM RabbitMQ configuration
set SPRING_RABBITMQ_HOST=localhost
set SPRING_RABBITMQ_PORT=5672
if "%RABBITMQ_DEFAULT_USER%"=="" set RABBITMQ_DEFAULT_USER=rmquser
if "%RABBITMQ_DEFAULT_PASS%"=="" set RABBITMQ_DEFAULT_PASS=rmqpass
set SPRING_RABBITMQ_USERNAME=%RABBITMQ_DEFAULT_USER%
set SPRING_RABBITMQ_PASSWORD=%RABBITMQ_DEFAULT_PASS%

REM Redis configuration
set SPRING_REDIS_HOST=localhost
set SPRING_REDIS_PORT=6379

REM OpenSearch configuration
set OPENSEARCH_HOST=localhost
set OPENSEARCH_PORT=9200

REM Server configuration
set SERVER_PORT=8080

echo Environment configured:
echo   Database: PostgreSQL at localhost:5432
echo   MinIO: S3 storage at localhost:9000
echo   RabbitMQ: Message queue at localhost:5672
echo   Redis: Cache at localhost:6379
echo   OpenSearch: Search engine at localhost:9200
echo.

REM Navigate to the actual Spring Boot project directory
cd /d "%~dp0..\registration-management-backend"

REM Check if Maven wrapper exists
if exist "mvnw.cmd" (
    echo Starting Spring Boot application with Maven...
    call mvnw.cmd -DskipTests spring-boot:run
) else if exist "gradlew.bat" (
    echo Starting Spring Boot application with Gradle...
    call gradlew.bat bootRun
) else (
    echo Error: No Maven or Gradle wrapper found.
    exit /b 1
)
