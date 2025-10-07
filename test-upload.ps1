# PowerShell script to test document upload flow

Write-Host "=== Document Upload Flow Test ===" -ForegroundColor Cyan

# Step 1: Check Docker containers
Write-Host "`n1. Checking Docker containers..." -ForegroundColor Yellow
$minioRunning = docker ps --format "table {{.Names}}" | Select-String "minio"
$postgresRunning = docker ps --format "table {{.Names}}" | Select-String "postgres"

if (-not $minioRunning) {
    Write-Host "MinIO is not running! Starting infrastructure..." -ForegroundColor Red
    Set-Location infra
    docker compose up -d
    Start-Sleep -Seconds 5
    Set-Location ..
} else {
    Write-Host "MinIO is running ✓" -ForegroundColor Green
}

if (-not $postgresRunning) {
    Write-Host "PostgreSQL is not running!" -ForegroundColor Red
} else {
    Write-Host "PostgreSQL is running ✓" -ForegroundColor Green
}

# Step 2: Compile Backend
Write-Host "`n2. Compiling backend..." -ForegroundColor Yellow
Set-Location registration-management-backend\registration-management-backend
./mvnw clean compile -DskipTests
if ($LASTEXITCODE -eq 0) {
    Write-Host "Backend compiled successfully ✓" -ForegroundColor Green
} else {
    Write-Host "Backend compilation failed!" -ForegroundColor Red
    exit 1
}

# Step 3: Package Backend
Write-Host "`n3. Packaging backend..." -ForegroundColor Yellow
./mvnw package -DskipTests
if ($LASTEXITCODE -eq 0) {
    Write-Host "Backend packaged successfully ✓" -ForegroundColor Green
} else {
    Write-Host "Backend packaging failed!" -ForegroundColor Red
    exit 1
}

Write-Host "`n=== Setup Complete ===" -ForegroundColor Cyan
Write-Host "To start the backend, run:" -ForegroundColor Yellow
Write-Host "  java -jar target/registration-management-backend-0.0.1-SNAPSHOT.jar" -ForegroundColor White

Write-Host "`nTo start the frontend, run:" -ForegroundColor Yellow
Write-Host "  cd registration-management-frontend" -ForegroundColor White
Write-Host "  ng serve --configuration=local" -ForegroundColor White

Write-Host "`nThen navigate to:" -ForegroundColor Yellow
Write-Host "  http://localhost:4200/demo-uploader" -ForegroundColor White

Set-Location ..\..
