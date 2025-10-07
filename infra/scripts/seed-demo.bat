@echo off
REM Script to seed demo data on Windows

echo ===================================
echo Seeding Demo Data
echo ===================================

REM Load environment variables
if not exist "%~dp0..\.env.local" (
    echo Error: .env.local not found. Run start-local.bat first.
    exit /b 1
)

REM Seed PostgreSQL with demo data
echo Seeding PostgreSQL database...
cd /d "%~dp0.."

(
echo -- Create demo tables if they don't exist
echo CREATE TABLE IF NOT EXISTS registrations ^(
echo     id SERIAL PRIMARY KEY,
echo     name VARCHAR^(255^) NOT NULL,
echo     email VARCHAR^(255^) UNIQUE NOT NULL,
echo     registration_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
echo ^);
echo.
echo -- Insert demo data
echo INSERT INTO registrations ^(name, email^) VALUES 
echo     ^('John Doe', 'john.doe@example.com'^),
echo     ^('Jane Smith', 'jane.smith@example.com'^),
echo     ^('Bob Johnson', 'bob.johnson@example.com'^)
echo ON CONFLICT ^(email^) DO NOTHING;
echo.
echo SELECT COUNT^(*^) as total_registrations FROM registrations;
) | docker compose exec -T postgres psql -U reguser -d regdb

echo PostgreSQL seeded with demo data
echo.

REM Setup MinIO bucket
echo Setting up MinIO bucket...
echo.
echo Note: MinIO client (mc) setup requires manual installation.
echo To complete MinIO setup:
echo   1. Install mc from: https://min.io/docs/minio/windows/reference/minio-mc.html
echo   2. Run: mc alias set local-minio http://localhost:9000 minioadmin minioadmin
echo   3. Run: mc mb local-minio/registration-docs --ignore-existing
echo   4. Upload sample files as needed
echo.
echo Alternatively, use the MinIO Console at http://localhost:9001
echo.

echo ===================================
echo Demo data seeded successfully!
echo ===================================
